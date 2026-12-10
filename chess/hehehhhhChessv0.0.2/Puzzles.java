/**
 * Puzzle-Sammlung: mitgelieferte Aufgaben (puzzles.txt, mit Stockfish erzeugt, siehe PuzzleGenerator),
 * eigene Aufgaben aus den Fehlern analysierter Partien, Puzzle-Wertung und geloeste Aufgaben.
 *
 * Format einer Zeile:  id;FEN;zuege;wertung;themen
 *   FEN   = Stellung VOR dem letzten Zug des Gegners
 *   zuege = UCI-Zuege: erst der Zug des Gegners, dann abwechselnd Loesung / Antwort, endet mit einem Loesungszug
 */
final class Puzzles {
    static final class Puzzle {
        String id = "", fen = "";
        final java.util.List<String> moves = new java.util.ArrayList<String>();
        int rating = 1200;
        final java.util.List<String> themes = new java.util.ArrayList<String>();
        boolean own;                     // aus eigenen Partien

        Side solver() { return Fen.decode(fen).getTurn().opposite(); }
        int solverMoves() { return moves.size() / 2; }

        String toLine() {
            return id + ";" + fen + ";" + String.join(" ", moves) + ";" + rating + ";" + String.join(",", themes);
        }

        static Puzzle parse(String line) {
            String[] f = line.split(";");
            if (f.length < 4) return null;
            Puzzle p = new Puzzle();
            p.id = f[0].trim(); p.fen = f[1].trim();
            for (String m : f[2].trim().split("\\s+")) if (!m.isEmpty()) p.moves.add(m);
            try { p.rating = Integer.parseInt(f[3].trim()); } catch (NumberFormatException e) { return null; }
            if (f.length > 4) for (String t : f[4].split(",")) if (!t.trim().isEmpty()) p.themes.add(t.trim());
            if (p.moves.size() < 2 || p.moves.size() % 2 != 0) return null;
            // pruefen, dass alle Zuege legal sind
            try {
                GameState s = Fen.decode(p.fen);
                for (String u : p.moves) { Move m = Move.fromUci(u, s); if (m == null) return null; s.makeMove(m); }
            } catch (Exception e) { return null; }
            return p;
        }
    }

    static final String[] THEMES = {"Matt in 1", "Matt in 2", "Matt in 3+", "Gabel", "Fesselung", "Abzugsschach",
            "Haengende Figur", "Opfer", "Dame gewinnen", "Umwandlung", "Grundreihe", "Endspiel", "Eroeffnung", "Kurz", "Lang"};

    private static java.util.List<Puzzle> builtIn;
    private static final java.util.prefs.Preferences PREFS = java.util.prefs.Preferences.userNodeForPackage(Puzzles.class).node("puzzles");

    /** Mitgelieferte Puzzles (puzzles.txt im Projektordner). */
    static synchronized java.util.List<Puzzle> builtIn() {
        if (builtIn != null) return builtIn;
        builtIn = new java.util.ArrayList<Puzzle>();
        java.io.InputStream in = Puzzles.class.getResourceAsStream("puzzles.txt");
        try {
            if (in == null) {
                java.io.File f = new java.io.File("puzzles.txt");
                if (f.exists()) in = new java.io.FileInputStream(f);
            }
            if (in != null) readInto(in, builtIn, false);
        } catch (Exception ignored) {}
        return builtIn;
    }

    private static void readInto(java.io.InputStream in, java.util.List<Puzzle> out, boolean own) throws java.io.IOException {
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                Puzzle p = Puzzle.parse(line);
                if (p != null) { p.own = own; out.add(p); }
            }
        }
    }

    static java.io.File ownFile() {
        java.io.File dir = new java.io.File(System.getProperty("user.home"), ".bluej-chess");
        dir.mkdirs();
        return new java.io.File(dir, "eigene-puzzles.txt");
    }

    /** Puzzles aus den eigenen Fehlern. */
    static synchronized java.util.List<Puzzle> own() {
        java.util.List<Puzzle> out = new java.util.ArrayList<Puzzle>();
        java.io.File f = ownFile();
        if (f.exists()) try { readInto(new java.io.FileInputStream(f), out, true); } catch (Exception ignored) {}
        return out;
    }

    static synchronized boolean addOwn(Puzzle p) {
        for (Puzzle q : own()) if (q.fen.equals(p.fen) && q.moves.equals(p.moves)) return false;
        try (java.io.Writer w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(ownFile(), true), java.nio.charset.StandardCharsets.UTF_8)) {
            w.write(p.toLine() + "\n");
            return true;
        } catch (Exception e) { return false; }
    }

    // ====================================================================== Wertung und Fortschritt

    static int rating() { return PREFS.getInt("rating", 1200); }
    static void setRating(int r) { PREFS.putInt("rating", Math.max(100, Math.min(3500, r))); }
    static int solvedCount() { return PREFS.getInt("solved", 0); }
    static int attemptedCount() { return PREFS.getInt("attempted", 0); }
    static int bestStreak() { return PREFS.getInt("bestStreak", 0); }
    static int bestRush() { return PREFS.getInt("bestRush", 0); }
    static void setBestRush(int n) { if (n > bestRush()) PREFS.putInt("bestRush", n); }

    static boolean isSolved(String id) { return PREFS.getBoolean("s." + id, false); }

    /** Ergebnis eintragen; gibt die Aenderung der Wertung zurueck. */
    static int record(Puzzle p, boolean solved, int streak, boolean rated) {
        PREFS.putInt("attempted", attemptedCount() + 1);
        if (solved) { PREFS.putInt("solved", solvedCount() + 1); PREFS.putBoolean("s." + p.id, true); }
        if (streak > bestStreak()) PREFS.putInt("bestStreak", streak);
        if (!rated) return 0;
        int r = rating();
        double expected = 1.0 / (1.0 + Math.pow(10, (p.rating - r) / 400.0));
        int k = attemptedCount() < 20 ? 40 : 20;
        int delta = (int) Math.round(k * ((solved ? 1 : 0) - expected));
        setRating(r + delta);
        return delta;
    }

    /** Naechstes Puzzle: ungeloest, passend zur Wertung (und zum Thema). */
    static Puzzle next(java.util.List<Puzzle> pool, int rating, String theme, java.util.Random random, String excludeId) {
        java.util.List<Puzzle> candidates = new java.util.ArrayList<Puzzle>();
        for (Puzzle p : pool) if ((theme == null || p.themes.contains(theme)) && !p.id.equals(excludeId)) candidates.add(p);
        if (candidates.isEmpty()) return null;
        java.util.List<Puzzle> fresh = new java.util.ArrayList<Puzzle>();
        for (Puzzle p : candidates) if (!isSolved(p.id)) fresh.add(p);
        if (!fresh.isEmpty()) candidates = fresh;
        for (int window = 150; window <= 3000; window *= 2) {
            java.util.List<Puzzle> near = new java.util.ArrayList<Puzzle>();
            for (Puzzle p : candidates) if (Math.abs(p.rating - rating) <= window) near.add(p);
            if (near.size() >= 3 || window >= 3000) {
                if (near.isEmpty()) near = candidates;
                return near.get(random.nextInt(near.size()));
            }
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    /** Ist der Zug eine richtige Loesung? Genau der Loesungszug, oder ein anderes Matt in 1. */
    static boolean accepts(GameState s, Move m, String expected) {
        if (m.toUci().equals(expected)) return true;
        GameState t = s.copy(); t.makeMove(m);
        return t.legalMoves().isEmpty() && t.isInCheck(t.getTurn());
    }

    // ====================================================================== Puzzle aus Partiefehlern

    /**
     * Puzzle aus der eigenen Partie: die Stellung, in der man daneben gegriffen hat.
     * Startzug = der Zug des Gegners davor, Loesung = der beste Zug der Engine (plus Fortsetzung).
     * evBeforeMistake = Bewertung der Stellung vor dem eigenen Fehler.
     */
    static Puzzle fromOwnMistake(Review.PlyInfo opponentMove, Analyzer.Eval evBeforeMistake, String id) {
        if (opponentMove == null) return null;
        return fromPosition(opponentMove.before, opponentMove.move, opponentMove.after, evBeforeMistake, id);
    }

    /** Puzzle "Bestrafe den Fehler": Stellung vor dem Fehler des Gegners, Fehler als Startzug. */
    static Puzzle fromMistake(Review.PlyInfo mistake, Analyzer.Eval afterEval, String id) {
        return fromPosition(mistake.before, mistake.move, mistake.after, afterEval, id);
    }

    /** setupBefore + setupMove = Startzug; eval = Bewertung danach (Sicht des Loesers). */
    static Puzzle fromPosition(GameState setupBefore, Move setupMove, GameState setupAfter, Analyzer.Eval eval, String id) {
        if (eval == null || eval.best() == null) return null;
        Analyzer.Line best = eval.best();
        boolean mate = best.mate != null && best.mate > 0;
        if (!mate && best.value() < 150) return null;
        Analyzer.Line second = eval.second();
        if (!mate && second != null && Analyzer.winChance(best.value()) - Analyzer.winChance(second.value()) < 0.15) return null;
        if (mate && second != null && second.mate != null && second.mate > 0 && second.mate <= best.mate) {
            // zwei gleich schnelle Matts: nur Matt in 1 ist dann trotzdem eindeutig genug (jedes Matt zaehlt)
            if (best.mate > 1) return null;
        }
        Puzzle p = new Puzzle();
        p.id = id; p.own = true;
        p.fen = Fen.encode(setupBefore);
        p.moves.add(setupMove.toUci());
        String[] pv = best.pv.trim().split("\\s+");
        int take = mate ? Math.min(pv.length, best.mate * 2 - 1) : 1;
        if (!mate && pv.length >= 3) {
            // weitere Zuege mitnehmen, solange sie Material gewinnen (max. 3 Loesungszuege)
            Tactics.LineOutcome one = Tactics.playLine(setupAfter, best.pv, 1), three = Tactics.playLine(setupAfter, best.pv, 3);
            if (three.materialDelta > one.materialDelta) take = 3;
        }
        for (int i = 0; i < take && i < pv.length; i++) p.moves.add(pv[i]);
        if (p.moves.size() % 2 != 0) p.moves.remove(p.moves.size() - 1);
        if (p.moves.size() < 2) return null;
        p.rating = 900 + (p.solverMoves() - 1) * 300 + (mate ? 0 : 150);
        if (mate) p.themes.add(best.mate == 1 ? "Matt in 1" : best.mate == 2 ? "Matt in 2" : "Matt in 3+");
        p.themes.add("Eigene Partie");
        return Puzzle.parse(p.toLine()) == null ? null : p;
    }
}
