/**
 * Erzeugt Puzzles mit Stockfish (so wurde puzzles.txt erstellt):
 *  1. Stockfish spielt gegen sich selbst mit begrenzter Staerke (1350-2100 Elo), damit Fehler passieren.
 *  2. Nach jedem Zug wird geprueft, ob die andere Seite jetzt einen eindeutig besten, gewinnenden Zug hat
 *     (Matt oder klarer Materialgewinn, der zweitbeste Zug ist deutlich schlechter).
 *  3. Kandidaten werden mit mehr Rechenzeit bestaetigt; die Loesung wird verlaengert, solange jeder
 *     weitere Zug ebenfalls eindeutig ist.
 *  4. Schwierigkeit: Laenge, ruhiger erster Zug, und ob Stockfish den Zug schon bei geringer Tiefe findet.
 *
 * Aufruf: PuzzleGenerator.main(new String[]{"500", "puzzles.txt", "4"}) = Anzahl, Datei, parallele Threads.
 * Neue Puzzles werden an die Datei angehaengt; doppelte Stellungen werden uebersprungen.
 */
final class PuzzleGenerator {
    private static final java.util.Set<String> seen = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
    private static final java.util.concurrent.atomic.AtomicInteger found = new java.util.concurrent.atomic.AtomicInteger();
    private static final java.util.concurrent.atomic.AtomicInteger games = new java.util.concurrent.atomic.AtomicInteger();

    public static void main(String[] args) throws Exception {
        final int target = args.length > 0 ? Integer.parseInt(args[0]) : 300;
        final java.io.File file = new java.io.File(args.length > 1 ? args[1] : "puzzles.txt");
        int workers = args.length > 2 ? Integer.parseInt(args[2]) : Math.max(1, Runtime.getRuntime().availableProcessors() - 1);
        if (file.exists()) {
            for (String line : java.nio.file.Files.readAllLines(file.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                Puzzles.Puzzle p = Puzzles.Puzzle.parse(line);
                if (p != null) { seen.add(key(p.fen, p.moves.get(0))); found.incrementAndGet(); }
            }
        }
        final int startCount = found.get();
        System.out.println("Vorhanden: " + startCount + ", Ziel: " + target);
        final java.io.Writer out = new java.io.OutputStreamWriter(new java.io.FileOutputStream(file, true), java.nio.charset.StandardCharsets.UTF_8);
        java.util.List<Thread> threads = new java.util.ArrayList<Thread>();
        final long seedBase = System.nanoTime();
        for (int w = 0; w < workers; w++) {
            final int id = w;
            Thread t = new Thread(() -> {
                Settings s = new Settings();
                Analyzer analyzer = new Analyzer();
                analyzer.configure(s, true);
                StockfishEngine player = new StockfishEngine();
                player.configure(s.stockfishPath, 1, 16);
                java.util.Random random = new java.util.Random(seedBase + id * 7919L);
                try {
                    while (found.get() < target) {
                        playGame(analyzer, player, random, out, target);
                        games.incrementAndGet();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally { analyzer.close(); player.close(); }
            }, "miner-" + w);
            t.start();
            threads.add(t);
        }
        for (Thread t : threads) t.join();
        out.close();
        System.out.println("Fertig: " + (found.get() - startCount) + " neue Puzzles aus " + games.get() + " Partien.");
    }

    private static String key(String fen, String firstMove) {
        String[] f = fen.split(" ");
        return f[0] + " " + f[1] + " " + firstMove;
    }

    private static void playGame(Analyzer analyzer, StockfishEngine player, java.util.Random random, java.io.Writer out, int target) throws Exception {
        GameState state = GameState.initial();
        // abwechslungsreiche Eroeffnung: Teil einer Theorielinie plus ein paar Zufallszuege
        java.util.List<OpeningTheory.Line> lines = OpeningTheory.lines();
        OpeningTheory.Line line = lines.get(random.nextInt(lines.size()));
        int bookPlies = Math.min(line.uci.size(), 2 + random.nextInt(9));
        for (int i = 0; i < bookPlies; i++) state.makeMove(Move.fromUci(line.uci.get(i), state));
        if (random.nextInt(3) == 0) {
            java.util.List<Move> legal = state.legalMoves();
            if (!legal.isEmpty()) state.makeMove(legal.get(random.nextInt(legal.size())));
        }
        int eloWhite = 1350 + random.nextInt(750), eloBlack = 1350 + random.nextInt(750);
        player.newGame();
        GameState previous = null;
        Move previousMove = null;
        Analyzer.Eval previousEval = null;
        int cooldown = 0;
        for (int ply = 0; ply < 160 && !state.result().isOver(); ply++) {
            Analyzer.Eval ev = analyzer.evaluate(state, 50, 2);
            if (cooldown > 0) cooldown--;
            else if (previous != null && previousEval != null && state.plyCount() >= 6 && quickCandidate(ev, previousEval)) {
                Puzzles.Puzzle p = build(analyzer, previous, previousMove, state);
                if (p != null && seen.add(key(p.fen, p.moves.get(0)))) {
                    cooldown = 6;
                    int n = found.incrementAndGet();
                    synchronized (out) { out.write(p.toLine() + "\n"); out.flush(); }
                    System.out.println(n + "/" + target + "  " + p.rating + "  " + p.themes + "  " + p.moves);
                    if (n >= target) return;
                }
            }
            int elo = state.getTurn() == Side.WHITE ? eloWhite : eloBlack;
            StockfishEngine.Result r = player.search(state, "movetime 40", 1, elo, -1, null);
            Move m = r == null || r.bestMove == null ? null : Move.fromUci(r.bestMove, state);
            if (m == null) break;
            previous = state.copy();
            previousMove = m;
            previousEval = ev;
            state.makeMove(m);
        }
    }

    /** Schnelle Vorauswahl: der Gegner hat gerade klar verschlechtert, und es gibt einen eindeutigen Gewinnzug. */
    private static boolean quickCandidate(Analyzer.Eval ev, Analyzer.Eval previousEval) {
        Analyzer.Line best = ev.best();
        if (best == null) return false;
        if (best.mate != null && best.mate > 0 && best.mate <= 4 && unique(ev)) {
            Analyzer.Line prevBest = previousEval.best();
            // Matt war schon vorher da (Fortsetzung derselben Mattfolge)? Dann nicht noch einmal.
            return prevBest == null || prevBest.mate == null || prevBest.mate > 0 || -prevBest.mate > best.mate + 1;
        }
        int beforeForSolver = -previousEval.value();
        if (beforeForSolver > 350) return false;                    // war schon vorher klar gewonnen
        if (!unique(ev)) return false;
        return best.value() - beforeForSolver >= 200;
    }

    /** Eindeutig: Matt, das kein anderer Zug hat, oder deutlicher Abstand zum zweitbesten Zug. */
    private static boolean unique(Analyzer.Eval ev) {
        Analyzer.Line best = ev.best(), second = ev.second();
        if (best == null) return false;
        if (best.mate != null && best.mate > 0) return second == null || second.mate == null || second.mate <= 0 || second.mate > best.mate + 2;
        if (best.value() < 200) return false;
        if (second == null) return true;
        return Analyzer.winChance(best.value()) - Analyzer.winChance(second.value()) >= 0.20 && second.value() < 400;
    }

    /** Bestaetigt mit mehr Rechenzeit und baut die Loesung. */
    private static Puzzles.Puzzle build(Analyzer analyzer, GameState before, Move opponentMove, GameState start) {
        Analyzer.Eval ev = analyzer.evaluate(start, 900, 2);
        if (!unique(ev)) return null;
        Analyzer.Line first = ev.best();
        Side solver = start.getTurn();
        Puzzles.Puzzle p = new Puzzles.Puzzle();
        p.fen = Fen.encode(before);
        p.moves.add(opponentMove.toUci());
        p.moves.add(first.uci);
        boolean mate = first.mate != null && first.mate > 0;
        GameState s = start.copy();
        s.makeMove(Move.fromUci(first.uci, s));
        int solverMoves = 1;
        while (!s.result().isOver() && solverMoves < (mate ? 6 : 4)) {
            Analyzer.Eval reply = analyzer.evaluate(s, 350, 1);
            if (reply.best() == null) break;
            GameState t = s.copy();
            Move rm = Move.fromUci(reply.best().uci, t);
            if (rm == null) break;
            t.makeMove(rm);
            if (t.result().isOver()) break;
            Analyzer.Eval next = analyzer.evaluate(t, 700, 2);
            boolean ok = mate ? next.best() != null && next.best().mate != null && next.best().mate > 0 : unique(next);
            if (!ok) break;
            if (!mate) {
                // nur verlaengern, wenn der naechste Zug wirklich noetig ist (Material holen, Schach oder Matt)
                Analyzer.Line nb = next.best();
                boolean forcing = nb.mate != null && nb.mate > 0;
                Move nm = Move.fromUci(nb.uci, t);
                GameState u = t.copy(); u.makeMove(nm);
                boolean capture = t.get(nm.toRow, nm.toCol) != null || nm.enPassant;
                if (!forcing && !capture && !u.isInCheck(u.getTurn())) break;
            }
            p.moves.add(rm.toUci());
            p.moves.add(next.best().uci);
            s = t;
            s.makeMove(Move.fromUci(next.best().uci, s));
            solverMoves++;
        }
        if (mate && !(s.result().isOver() && s.isInCheck(s.getTurn()))) {
            // Mattfolge nicht bis zum Ende eindeutig -> nur behalten, wenn mindestens klar gewonnen
            if (first.mate > 3) return null;
        }
        rate(analyzer, p, start, first, mate);
        return Puzzles.Puzzle.parse(p.toLine()) == null ? null : p;
    }

    private static void rate(Analyzer analyzer, Puzzles.Puzzle p, GameState start, Analyzer.Line first, boolean mate) {
        Side solver = start.getTurn();
        Move m1 = Move.fromUci(first.uci, start);
        GameState after1 = start.copy(); after1.makeMove(m1);
        boolean capture = start.get(m1.toRow, m1.toCol) != null || m1.enPassant;
        boolean check = after1.isInCheck(after1.getTurn());
        int solverMoves = p.solverMoves();
        int r = 900 + (solverMoves - 1) * 260;
        if (!capture && !check) r += 280;
        if (check) r -= 40;
        if (capture && Tactics.hanging(start, m1.toRow, m1.toCol)) r -= 200;
        Analyzer.Eval shallow = analyzer.evaluateDepth(start, 3, 1);
        if (shallow.best() == null || !shallow.best().uci.equals(first.uci)) r += 250;
        Analyzer.Eval mid = analyzer.evaluateDepth(start, 7, 1);
        if (mid.best() == null || !mid.best().uci.equals(first.uci)) r += 250;
        if (mate && first.mate == 1) r = Math.min(r, 750) - (check ? 0 : 0);
        r += new java.util.Random(p.fen.hashCode()).nextInt(120) - 60;
        p.rating = Math.max(400, Math.min(2800, r));

        // Themen
        if (mate) p.themes.add(first.mate == 1 ? "Matt in 1" : first.mate == 2 ? "Matt in 2" : "Matt in 3+");
        GameState s = start.copy();
        int startMaterial = Tactics.material(s, solver), minMaterial = startMaterial;
        boolean fork = false, pin = false, discovered = false, promotion = false, queenWon = false;
        for (int i = 1; i < p.moves.size(); i++) {
            Move m = Move.fromUci(p.moves.get(i), s);
            boolean solverMove = i % 2 == 1;
            Piece victim = s.get(m.toRow, m.toCol);
            if (!solverMove && victim == null) { s.makeMove(m); continue; }
            s.makeMove(m);
            minMaterial = Math.min(minMaterial, Tactics.material(s, solver));
            if (!solverMove) continue;
            if (victim != null && victim.getType() == PieceType.QUEEN) queenWon = true;
            if (m.promotion != null) promotion = true;
            if (!Tactics.forkTargets(s, m.toRow, m.toCol).isEmpty()) fork = true;
            int[] pn = Tactics.pin(s, m.toRow, m.toCol);
            if (pn != null && s.get(pn[0], pn[1]).getType() != PieceType.PAWN) pin = true;
            if (Tactics.discoveredCheck(s, m)) discovered = true;
        }
        if (fork) p.themes.add("Gabel");
        if (pin) p.themes.add("Fesselung");
        if (discovered) p.themes.add("Abzugsschach");
        if (capture && Tactics.hanging(start, m1.toRow, m1.toCol) && solverMoves == 1) p.themes.add("Haengende Figur");
        if (startMaterial - minMaterial >= 2) p.themes.add("Opfer");
        if (queenWon) p.themes.add("Dame gewinnen");
        if (promotion) p.themes.add("Umwandlung");
        if (mate && s.result().isOver()) {
            int[] k = Tactics.kingSquare(s, s.getTurn());
            if (k != null && k[0] == (s.getTurn() == Side.WHITE ? 7 : 0)) p.themes.add("Grundreihe");
        }
        if (Tactics.pieceMaterial(start) <= 26) p.themes.add("Endspiel");
        else if (start.getFullmoveNumber() <= 12) p.themes.add("Eroeffnung");
        if (solverMoves == 1) p.themes.add("Kurz"); else if (solverMoves >= 3) p.themes.add("Lang");
        p.id = Integer.toHexString((p.fen + p.moves).hashCode() & 0x7fffffff);
    }
}
