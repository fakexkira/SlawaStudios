/**
 * Verbindung zu Stockfish ueber das UCI-Protokoll.
 *
 * Neu gegenueber v0.0.1:
 * - Zeitmanagement nach Uhr (go wtime/btime/winc/binc) statt fester 3,5 s pro Zug
 *   (vorher konnte "Maximum" in 3-Minuten-Partien auf Zeit verlieren).
 * - MultiPV: mehrere Kandidatenzuege mit Bewertung fuer die Stil-Auswahl.
 * - Hintergrundanalyse (go infinite), die jederzeit gestoppt werden kann.
 * - Optionen (Threads, Hash, Elo) werden nur bei Aenderung neu gesetzt.
 */
final class StockfishEngine {
    /** Eine Kandidatenzeile aus "info ... multipv N score ... pv ...". */
    static final class Line {
        int multipv = 1, depth;
        boolean mate;
        int score;          // Centipawns oder Zuege bis Matt, aus Sicht der Seite am Zug
        int wdlWin = -1, wdlDraw = -1, wdlLoss = -1;
        String move = "", pv = "";
        long nodes;
        /** Vergleichbarer Wert in Centipawns (Matt = sehr gross). */
        int value() { return mate ? (score > 0 ? 100000 - score * 100 : -100000 - score * 100) : score; }
        Line copy() {
            Line l = new Line();
            l.multipv = multipv; l.depth = depth; l.mate = mate; l.score = score; l.move = move; l.pv = pv;
            l.wdlWin = wdlWin; l.wdlDraw = wdlDraw; l.wdlLoss = wdlLoss; l.nodes = nodes;
            return l;
        }
    }

    static final class Result {
        String bestMove;
        final java.util.List<Line> lines = new java.util.ArrayList<Line>();
    }

    interface Listener { void info(Line line); }

    private Process process;
    private java.io.BufferedReader input;
    private java.io.BufferedWriter output;
    private final Object writeLock = new Object();
    private final java.util.concurrent.locks.ReentrantLock engineLock = new java.util.concurrent.locks.ReentrantLock();
    private volatile String status = "Stockfish wurde noch nicht gestartet";
    private volatile String engineName = "Stockfish";
    private volatile int analysisGeneration;
    private boolean newGamePending = true;
    private String customPath = "";
    private int threads = Math.max(1, Math.min(8, Runtime.getRuntime().availableProcessors() - 1));
    private int hashMb = 256;
    // aktuell gesetzte Optionen (null = unbekannt)
    private final java.util.Map<String, String> applied = new java.util.HashMap<String, String>();

    // ====================================================================== Konfiguration

    synchronized void configure(String path, int threads, int hashMb) {
        boolean pathChanged = !(path == null ? "" : path).equals(customPath);
        this.customPath = path == null ? "" : path;
        this.threads = threads;
        this.hashMb = hashMb;
        if (pathChanged) close();
    }

    void newGame() { newGamePending = true; }

    // ====================================================================== Suche

    /**
     * Sucht in der Stellung. eloLimit <= 0 = volle Staerke, skill >= 0 = "Skill Level".
     * goArgs z.B. "movetime 2000" oder "wtime 60000 btime 60000 winc 0 binc 0".
     */
    Result search(GameState state, String goArgs, int multiPv, int eloLimit, int skill, Listener listener) throws java.io.IOException {
        analysisGeneration++;
        sendStop();
        engineLock.lock();
        try {
            if (!start()) return null;
            if (newGamePending) { send("ucinewgame"); newGamePending = false; }
            setOption("Threads", String.valueOf(threads));
            setOption("Hash", String.valueOf(hashMb));
            setOption("MultiPV", String.valueOf(Math.max(1, multiPv)));
            if (eloLimit > 0) {
                setOption("UCI_LimitStrength", "true");
                setOption("UCI_Elo", String.valueOf(Math.max(1320, Math.min(3190, eloLimit))));
                setOption("Skill Level", "20");
            } else if (skill >= 0) {
                setOption("UCI_LimitStrength", "false");
                setOption("Skill Level", String.valueOf(skill));
            } else {
                setOption("UCI_LimitStrength", "false");
                setOption("Skill Level", "20");
            }
            send("isready"); waitFor("readyok", 15000);
            send(state.uciPositionCommand());
            send("go " + goArgs);
            return readUntilBestmove(listener, multiPv);
        } catch (java.io.IOException ex) {
            status = "Stockfish-Fehler: " + ex.getMessage();
            closeQuietly();
            throw ex;
        } finally {
            engineLock.unlock();
        }
    }

    /**
     * Startet eine Endlos-Analyse im Hintergrund (Gegnerzeit). Kehrt erst zurueck, wenn sie
     * durch stopAnalysis() oder eine neue Suche beendet wurde. Gedacht fuer einen eigenen Thread.
     */
    void analyze(GameState state, Listener listener) {
        int generation = ++analysisGeneration;
        engineLock.lock();
        try {
            if (generation != analysisGeneration || !start()) return;
            if (newGamePending) { send("ucinewgame"); newGamePending = false; }
            setOption("Threads", String.valueOf(threads));
            setOption("Hash", String.valueOf(hashMb));
            setOption("MultiPV", "1");
            setOption("UCI_LimitStrength", "false");
            setOption("Skill Level", "20");
            send("isready"); waitFor("readyok", 15000);
            if (generation != analysisGeneration) return;
            send(state.uciPositionCommand());
            send("go infinite");
            // Falls stopAnalysis() zwischen Pruefung und "go" kam:
            if (generation != analysisGeneration) sendStop();
            readUntilBestmove(listener, 1);
        } catch (Exception ex) {
            status = "Stockfish-Fehler: " + ex.getMessage();
            closeQuietly();
        } finally {
            engineLock.unlock();
        }
    }

    void stopAnalysis() {
        analysisGeneration++;
        sendStop();
    }

    /** Bricht jede laufende Suche ab; die Suche liefert dann sofort ihren besten Zug. */
    void stopSearch() { sendStop(); }

    private void sendStop() {
        try { if (process != null && process.isAlive()) send("stop"); } catch (Exception ignored) {}
    }

    private Result readUntilBestmove(Listener listener, int multiPv) throws java.io.IOException {
        Result result = new Result();
        Line[] latest = new Line[Math.max(1, multiPv) + 1];
        String line;
        while ((line = input.readLine()) != null) {
            if (line.startsWith("info ") && line.contains(" pv ")) {
                Line parsed = parseInfo(line);
                if (parsed != null && parsed.multipv < latest.length) {
                    latest[parsed.multipv] = parsed;
                    if (listener != null) listener.info(parsed.copy());
                }
            } else if (line.startsWith("bestmove")) {
                String[] parts = line.trim().split("\\s+");
                result.bestMove = parts.length > 1 && !parts[1].equals("(none)") ? parts[1] : null;
                for (int i = 1; i < latest.length; i++) if (latest[i] != null) result.lines.add(latest[i]);
                return result;
            }
        }
        throw new java.io.IOException("Stockfish wurde unerwartet beendet");
    }

    static Line parseInfo(String text) {
        String[] t = text.trim().split("\\s+");
        Line l = new Line();
        boolean hasScore = false;
        for (int i = 1; i < t.length; i++) {
            String k = t[i];
            try {
                if (k.equals("depth")) l.depth = Integer.parseInt(t[++i]);
                else if (k.equals("multipv")) l.multipv = Integer.parseInt(t[++i]);
                else if (k.equals("nodes")) l.nodes = Long.parseLong(t[++i]);
                else if (k.equals("score")) {
                    String kind = t[++i];
                    l.mate = kind.equals("mate");
                    l.score = Integer.parseInt(t[++i]);
                    hasScore = true;
                } else if (k.equals("lowerbound") || k.equals("upperbound")) return null;
                else if (k.equals("wdl")) {
                    l.wdlWin = Integer.parseInt(t[++i]); l.wdlDraw = Integer.parseInt(t[++i]); l.wdlLoss = Integer.parseInt(t[++i]);
                } else if (k.equals("pv")) {
                    StringBuilder pv = new StringBuilder();
                    for (int j = i + 1; j < t.length; j++) { if (pv.length() > 0) pv.append(' '); pv.append(t[j]); }
                    l.pv = pv.toString();
                    l.move = i + 1 < t.length ? t[i + 1] : "";
                    break;
                }
            } catch (RuntimeException ex) {
                return null;
            }
        }
        return hasScore && !l.move.isEmpty() ? l : null;
    }

    // ====================================================================== Prozess

    private boolean start() throws java.io.IOException {
        if (process != null && process.isAlive()) return true;
        java.io.File executable = locate();
        if (executable == null) {
            status = "Stockfish fehlt - interne Engine aktiv. Lege stockfish.exe in den BlueJ-Projektordner.";
            return false;
        }
        java.io.File launchExecutable = prepareExecutable(executable);
        ProcessBuilder builder = new ProcessBuilder(launchExecutable.getAbsolutePath());
        builder.directory(launchExecutable.getParentFile());
        process = builder.redirectErrorStream(true).start();
        input = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()));
        output = new java.io.BufferedWriter(new java.io.OutputStreamWriter(process.getOutputStream()));
        applied.clear();
        send("uci");
        String line;
        long deadline = System.currentTimeMillis() + 10000;
        while (System.currentTimeMillis() < deadline && (line = input.readLine()) != null) {
            if (line.startsWith("id name ")) engineName = line.substring(8).trim();
            if (line.startsWith("uciok")) break;
        }
        send("setoption name Move Overhead value 60");
        send("setoption name UCI_ShowWDL value true");
        send("isready"); waitFor("readyok", 15000);
        status = engineName + " aktiv (" + threads + " Threads, " + hashMb + " MB Hash)";
        newGamePending = true;
        return true;
    }

    private void setOption(String name, String value) throws java.io.IOException {
        if (value.equals(applied.get(name))) return;
        send("setoption name " + name + " value " + value);
        applied.put(name, value);
        if (name.equals("Threads") || name.equals("Hash")) status = engineName + " aktiv (" + threads + " Threads, " + hashMb + " MB Hash)";
    }

    private java.io.File prepareExecutable(java.io.File source) throws java.io.IOException {
        java.io.File engineDir = new java.io.File(System.getProperty("java.io.tmpdir"), "BlueJChessEngine");
        if (!engineDir.isDirectory() && !engineDir.mkdirs())
            throw new java.io.IOException("Temporaerer Engine-Ordner konnte nicht erstellt werden: " + engineDir);
        String name = System.getProperty("os.name", "").toLowerCase().contains("win")
                ? "stockfish-bluej.exe" : "stockfish-bluej";
        java.io.File target = new java.io.File(engineDir, name);
        try {
            if (!target.isFile() || target.length() != source.length() || target.lastModified() < source.lastModified())
                java.nio.file.Files.copy(source.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException ex) {
            // Datei ist evtl. noch von einem alten Prozess belegt: dann direkt das Original starten.
            if (source.canExecute() || source.setExecutable(true)) return source;
            throw ex;
        }
        if (!target.setExecutable(true) && !target.canExecute())
            throw new java.io.IOException("Stockfish ist nicht ausfuehrbar: " + target);
        return target;
    }

    private java.io.File locate() {
        if (customPath != null && !customPath.isEmpty() && new java.io.File(customPath).isFile()) return new java.io.File(customPath);
        String env = System.getenv("STOCKFISH_PATH");
        if (env != null && new java.io.File(env).isFile()) return new java.io.File(env);
        String property = System.getProperty("stockfish.path");
        if (property != null && new java.io.File(property).isFile()) return new java.io.File(property);
        java.util.LinkedHashSet<java.io.File> roots = new java.util.LinkedHashSet<java.io.File>();
        roots.add(new java.io.File(System.getProperty("user.dir", ".")));
        try {
            java.net.URL location = StockfishEngine.class.getProtectionDomain().getCodeSource().getLocation();
            java.io.File codeRoot = new java.io.File(location.toURI());
            roots.add(codeRoot.isFile() ? codeRoot.getParentFile() : codeRoot);
        } catch (Exception ignored) {}
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        for (java.io.File root : roots) {
            java.io.File current = root;
            for (int level = 0; current != null && level < 4; level++, current = current.getParentFile()) {
                for (String name : new String[]{"stockfish.exe", "stockfish", "stockfish/stockfish.exe", "stockfish/stockfish"}) {
                    java.io.File candidate = new java.io.File(current, name);
                    if (candidate.isFile() && (windows || !name.endsWith(".exe"))) return candidate;
                }
                java.io.File found = findStockfish(new java.io.File(current, "stockfish"), 2);
                if (found != null) return found;
            }
        }
        if (!windows) {
            for (String p : new String[]{"/usr/games/stockfish", "/usr/bin/stockfish", "/usr/local/bin/stockfish", "/opt/homebrew/bin/stockfish"})
                if (new java.io.File(p).isFile()) return new java.io.File(p);
        }
        return null;
    }

    private java.io.File findStockfish(java.io.File directory, int depth) {
        if (directory == null || !directory.isDirectory() || depth < 0) return null;
        java.io.File[] files = directory.listFiles();
        if (files == null) return null;
        for (java.io.File file : files) {
            String name = file.getName().toLowerCase();
            if (file.isFile() && name.contains("stockfish") && (name.endsWith(".exe") || !name.contains("."))) return file;
        }
        for (java.io.File file : files) if (file.isDirectory()) {
            java.io.File found = findStockfish(file, depth - 1);
            if (found != null) return found;
        }
        return null;
    }

    private void send(String command) throws java.io.IOException {
        synchronized (writeLock) {
            if (output == null) throw new java.io.IOException("Stockfish laeuft nicht");
            output.write(command); output.newLine(); output.flush();
        }
    }

    private void waitFor(String token, long timeoutMillis) throws java.io.IOException {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            if (input.ready()) {
                String line = input.readLine();
                if (line == null) break;
                if (line.contains(token)) return;
            } else {
                if (process == null || !process.isAlive())
                    throw new java.io.IOException("Stockfish wurde unerwartet beendet");
                try { Thread.sleep(5); }
                catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new java.io.IOException("Stockfish-Start wurde unterbrochen", ex);
                }
            }
        }
        throw new java.io.IOException("Zeitueberschreitung beim Warten auf " + token);
    }

    boolean isAvailable() {
        if (process != null && process.isAlive()) return true;
        engineLock.lock();
        try { return start(); }
        catch (Exception e) { status = "Stockfish-Fehler: " + e.getMessage(); return false; }
        finally { engineLock.unlock(); }
    }

    String status() { return status; }
    String name() { return engineName; }

    private void closeQuietly() {
        try { if (process != null) process.destroy(); } catch (Exception ignored) {}
        process = null; input = null; output = null; applied.clear();
    }

    void close() {
        analysisGeneration++;
        try { if (output != null) { send("stop"); send("quit"); } } catch (Exception ignored) {}
        Process p = process;
        if (p != null) {
            try { if (!p.waitFor(500, java.util.concurrent.TimeUnit.MILLISECONDS)) p.destroy(); }
            catch (InterruptedException ex) { p.destroy(); Thread.currentThread().interrupt(); }
        }
        if (engineLock.tryLock()) {
            try { process = null; input = null; output = null; applied.clear(); }
            finally { engineLock.unlock(); }
        } else {
            process = null;
        }
        status = "Stockfish beendet";
    }
}
