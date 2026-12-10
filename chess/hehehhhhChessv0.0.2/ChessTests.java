/**
 * Selbsttests ohne externe Bibliotheken. Aufruf in BlueJ: GameResult.testsAusfuehren()
 * oder TestRunner.main. Wirft AssertionError beim ersten Fehler.
 */
final class ChessTests {
    private ChessTests() {}
    private static int passed;

    static void run() {
        passed = 0;
        long start = System.currentTimeMillis();
        gameStatePerft();
        fastBoardPerft();
        endings();
        fenRoundTrip();
        sanParsing();
        openingBook();
        pgnRoundTrip();
        clock();
        engineFindsMate();
        openingTheory();
        classification();
        puzzles();
        System.out.println("Alle " + passed + " Tests bestanden (" + (System.currentTimeMillis() - start) + " ms)");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("FEHLER: " + what);
        passed++;
    }

    private static long perft(GameState s, int depth) {
        if (depth == 0) return 1;
        long n = 0;
        for (Move m : s.legalMoves()) {
            if (depth == 1) { n++; continue; }
            GameState c = s.copy(); c.makeMove(m); n += perft(c, depth - 1);
        }
        return n;
    }

    private static long perft(FastBoard b, int depth) {
        int[] moves = new int[256];
        int count = b.generate(moves, false);
        long n = 0;
        for (int i = 0; i < count; i++) {
            if (!b.makeMove(moves[i])) continue;
            n += depth == 1 ? 1 : perft(b, depth - 1);
            b.unmakeMove();
        }
        return n;
    }

    private static void gameStatePerft() {
        GameState s = GameState.initial();
        check(perft(s, 1) == 20, "Perft 1");
        check(perft(s, 2) == 400, "Perft 2");
        check(perft(s, 3) == 8902, "Perft 3");
        GameState kiwi = Fen.decode("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1");
        check(perft(kiwi, 2) == 2039, "Kiwipete Perft 2 (GameState)");
    }

    private static void fastBoardPerft() {
        check(perft(FastBoard.fromFen(GameState.START_FEN), 4) == 197281, "FastBoard Perft 4");
        FastBoard kiwi = FastBoard.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1");
        long before = kiwi.hash;
        check(perft(kiwi, 3) == 97862, "FastBoard Kiwipete Perft 3");
        check(kiwi.hash == before, "Zobrist-Hash nach make/unmake unveraendert");
        check(perft(FastBoard.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1"), 4) == 43238, "FastBoard Stellung 3");
        check(perft(FastBoard.fromFen("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8"), 3) == 62379, "FastBoard Stellung 5");
        // Gleiche Stellung ueber Zugfolge und ueber FEN
        GameState s = GameState.initial();
        for (String u : new String[]{"e2e4", "c7c6", "d2d4", "d7d5", "b1c3", "d5e4"}) s.makeMove(Move.fromUci(u, s));
        check(FastBoard.fromGameState(s).hash == FastBoard.fromFen(Fen.encode(s)).hash, "FastBoard aus Zugfolge = aus FEN");
    }

    private static void endings() {
        GameState mate = Fen.decode("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3");
        check(mate.result().kind == GameResult.Kind.BLACK_WINS, "Narrenmatt erkannt");
        GameState stalemate = Fen.decode("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1");
        check(stalemate.result().kind == GameResult.Kind.DRAW, "Patt erkannt");
        GameState dead = Fen.decode("8/8/4k3/8/8/3NK3/8/8 w - - 0 1");
        check(dead.result().kind == GameResult.Kind.DRAW, "Totes Remis (K+S gegen K)");
        GameState rep = GameState.initial();
        for (int i = 0; i < 2; i++)
            for (String u : new String[]{"g1f3", "g8f6", "f3g1", "f6g8"}) rep.makeMove(Move.fromUci(u, rep));
        check(rep.result().kind == GameResult.Kind.DRAW, "Dreifache Stellungswiederholung");
    }

    private static void fenRoundTrip() {
        String[] fens = {
            GameState.START_FEN,
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
            "rnbqkbnr/ppp1p1pp/8/3pPp2/8/8/PPPP1PPP/RNBQKBNR w KQkq f6 0 3",
            "8/8/8/8/8/8/6k1/4K2R w K - 12 60",
        };
        for (String f : fens) check(Fen.encode(Fen.decode(f)).equals(f), "FEN-Rundreise " + f);
        GameState s = Fen.decode(fens[1]);
        check(s.uciPositionCommand().startsWith("position fen " + fens[1]), "UCI-Kommando nach FEN");
        s.makeMove(San.parse(s, "Qxf6"));
        check(s.uciPositionCommand().endsWith("moves f3f6"), "UCI-Kommando behaelt Zuege nach FEN");
    }

    private static void sanParsing() {
        GameState s = GameState.initial();
        check("e2e4".equals(San.parse(s, "e4").toUci()), "SAN e4");
        check("g1f3".equals(San.parse(s, "Nf3").toUci()), "SAN Nf3");
        check("g1f3".equals(San.parse(s, "Sf3").toUci()), "SAN deutsch Sf3");
        check("g1f3".equals(San.parse(s, "g1f3").toUci()), "UCI-Eingabe");
        check(San.parse(s, "e5") == null, "Illegaler Zug wird abgelehnt");
        GameState c = Fen.decode("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");
        check("e1g1".equals(San.parse(c, "0-0").toUci()), "Rochade 0-0");
        check("O-O-O".equals(San.format(c, San.parse(c, "O-O-O"))), "SAN-Ausgabe O-O-O");
        GameState p = Fen.decode("7k/4P3/8/8/8/8/8/4K3 w - - 0 1");
        check(San.parse(p, "e8=N").promotion == PieceType.KNIGHT, "Umwandlung e8=N");
        check("e8=Q+".equals(San.format(p, San.parse(p, "e8Q"))), "Umwandlung mit Schach");
    }

    private static void openingBook() {
        int count = 0;
        for (OpeningBook.Line l : OpeningBook.lines()) {
            check(l.error == null, "Buchlinie '" + l.name + "' (" + l.san + "): " + l.error);
            count++;
        }
        check(count >= 30, "Mindestens 30 Buchlinien");
        // Gegen Engines nur SHARP-Linien
        java.util.Random r = new java.util.Random(1);
        for (int i = 0; i < 200; i++) {
            OpeningBook.Choice c = OpeningBook.choose(GameState.initial(), Side.WHITE, PlayStyle.GAMBIT_CHAOS, OpponentType.ENGINE, "", r);
            check(c == null || c.line.soundness == OpeningBook.Soundness.SHARP, "Gegen Engine nur scharfe Linien");
        }
        check(OpeningBook.choose(GameState.initial(), Side.WHITE, PlayStyle.SOLID, OpponentType.HUMAN, "", r) == null, "Solide = kein Buch");
        GameState alien = GameState.initial();
        for (String san : "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nf6".split(" ")) alien.makeMove(San.parse(alien, san));
        boolean found = false;
        for (int i = 0; i < 50 && !found; i++) {
            OpeningBook.Choice c = OpeningBook.choose(alien, Side.WHITE, PlayStyle.GAMBIT_CHAOS, OpponentType.HUMAN, "Alien-Gambit", r);
            found = c != null && c.uci.equals("e4g5");
        }
        check(found, "Alien-Gambit spielt 5.Ng5");
        check(OpeningBook.identify(alien).length() > 0, "Eroeffnung wird erkannt");
    }

    private static void pgnRoundTrip() {
        GameState s = GameState.initial();
        java.util.List<String> sans = new java.util.ArrayList<String>();
        for (String u : "e4 e5 Nf3 Nc6 Bc4 Nd4 Nxe5 Qg5 Nxf7 Qxg2 Rf1 Qxe4+ Be2 Nf3#".split(" ")) {
            Move m = San.parse(s, u);
            sans.add(San.format(s, m));
            s.makeMove(m);
        }
        String pgn = PgnWriter.create(GameState.initial(), sans, "A", "B", s.result(), "");
        check(pgn.contains("Nf3#") && pgn.contains("0-1"), "PGN enthaelt Matt und Ergebnis");
        GameState[] start = new GameState[1];
        java.util.List<Move> moves = PgnWriter.parse(pgn, start);
        check(moves.size() == sans.size(), "PGN-Rundreise Zuganzahl");
        GameState fenStart = Fen.decode("4k3/8/8/8/8/8/4P3/4K3 b - - 0 40");
        java.util.List<String> two = java.util.Arrays.asList("Kd7", "e4");
        String pgn2 = PgnWriter.create(fenStart, two, "A", "B", GameResult.ONGOING, "");
        check(pgn2.contains("[FEN") && pgn2.contains("40... Kd7 41. e4"), "PGN mit FEN und Schwarz am Zug: " + pgn2);
        check(PgnWriter.parse(pgn2, start).size() == 2 && start[0].getTurn() == Side.BLACK, "PGN mit FEN einlesen");
    }

    private static void clock() {
        ChessClock c = new ChessClock(60000);
        c.reset(60000, 2000);
        c.start();
        c.moveMade(Side.WHITE);
        check(c.get(Side.WHITE) >= 61900 && c.get(Side.WHITE) <= 62000, "Inkrement wird gutgeschrieben");
        c.reset(0, 0);
        check(c.isUnlimited() && c.flagged() == null, "Unbegrenzte Uhr faellt nie");
    }

    private static void engineFindsMate() {
        InternalEngine e = new InternalEngine();
        GameState s = Fen.decode("r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4");
        Move m = e.choose(s, 3000, 1500, 0, 0, null);
        check(m != null && m.toUci().equals("h5f7"), "Interne Engine findet Qxf7#");
        GameState back = Fen.decode("6k1/5ppp/8/8/8/8/8/3R2K1 w - - 0 1");
        check("d1d8".equals(e.choose(back, 3000, 1000, 0, 0, null).toUci()), "Interne Engine findet Grundreihenmatt");
    }
    private static void openingTheory() {
        for (OpeningTheory.Line l : OpeningTheory.lines())
            check(l.error == null, "Eroeffnungslinie legal: " + l.id() + (l.error == null ? "" : " - " + l.error));
        GameState s = GameState.initial();
        for (String san : "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6".split(" ")) s.makeMove(San.parse(s, san));
        check(OpeningTheory.identify(s).contains("Najdorf"), "Najdorf erkannt (" + OpeningTheory.identify(s) + ")");
        GameState t = GameState.initial(); t.makeMove(San.parse(t, "e4")); t.makeMove(San.parse(t, "e5"));
        check(OpeningTheory.isBook(t.getMoveHistory(), "g1f3"), "Nf3 ist Theorie nach 1.e4 e5");
        check(!OpeningTheory.isBook(t.getMoveHistory(), "h2h4"), "h4 ist keine Theorie nach 1.e4 e5");
        check(OpeningTheory.identify(t).equals("Offene Spiele"), "1.e4 e5 = Offene Spiele (" + OpeningTheory.identify(t) + ")");
    }

    /** Bewertung mit festen Werten (uci, cp, uci, cp ...) fuer Tests ohne Engine. */
    private static Analyzer.Eval ev(Object... uciCp) {
        Analyzer.Eval e = new Analyzer.Eval();
        for (int i = 0; i < uciCp.length; i += 2) {
            Analyzer.Line l = new Analyzer.Line();
            l.uci = (String) uciCp[i]; l.cp = (Integer) uciCp[i + 1]; l.pv = l.uci;
            e.lines.add(l);
        }
        return e;
    }

    private static void classification() {
        GameState s = Fen.decode("r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4");
        Analyzer.Eval before = ev("e1g1", 30, "d2d3", 25);
        Review.Kind best = Review.classify(s, Move.fromUci("e1g1", s), before, ev("d7d6", -30), null, null, 0).kind;
        check(best == Review.Kind.BEST, "Bester Zug erkannt (" + best + ")");
        Review.Kind exc = Review.classify(s, Move.fromUci("d2d3", s), before, ev("f8c5", -25), null, null, 0).kind;
        check(exc == Review.Kind.EXCELLENT, "Fast gleich guter Zug = Exzellent (" + exc + ")");
        Review.Kind mistake = Review.classify(s, Move.fromUci("f3g5", s), before, ev("d7d5", 150), null, null, 0).kind;
        check(mistake == Review.Kind.MISTAKE, "Verlust von ~16 % = Fehler (" + mistake + ")");
        Review.Kind blunder = Review.classify(s, Move.fromUci("c4f7", s), before, ev("e8f7", 500), null, null, 0).kind;
        check(blunder == Review.Kind.BLUNDER, "Figur weg = Patzer (" + blunder + ")");
        GameState forcedPos = Fen.decode("7k/8/8/8/8/8/6q1/7K w - - 0 1");
        Review.Kind forced = Review.classify(forcedPos, forcedPos.legalMoves().get(0), ev(forcedPos.legalMoves().get(0).toUci(), -900),
                ev("g2g1", 900), null, null, 0).kind;
        check(forced == Review.Kind.FORCED, "Einziger Zug = Erzwungen (" + forced + ")");
        check(Review.accuracy(60, 60) > 99 && Review.accuracy(60, 20) < 30, "Genauigkeit pro Zug");
        check(Analyzer.winChance(0) > 0.49 && Analyzer.winChance(0) < 0.51 && Analyzer.winChance(800) > 0.9, "Gewinnchance-Formel");
        check(Analyzer.format(150).equals("+1.50") && Analyzer.format(-100000 + 300).equals("-M3"), "Bewertungstext (" + Analyzer.format(-100000 + 300) + ")");
        GameState hang = Fen.decode("4k3/8/8/3n4/8/8/8/3QK3 w - - 0 1");
        check(Tactics.hanging(hang, 3, 3), "Ungedeckter Springer wird erkannt");
    }

    private static void puzzles() {
        Puzzles.Puzzle p = Puzzles.Puzzle.parse("t1;6k1/5ppp/8/8/8/8/5PPP/3R2K1 b - - 0 1;g8h8 d1d8;800;Matt in 1,Grundreihe");
        check(p != null && p.solver() == Side.WHITE && p.solverMoves() == 1, "Puzzle-Zeile wird gelesen");
        check(Puzzles.Puzzle.parse("t2;6k1/5ppp/8/8/8/8/5PPP/3R2K1 b - - 0 1;g8h8 d1d9;800;x") == null, "Illegale Puzzle-Zeile wird abgelehnt");
        GameState s = Fen.decode(p.fen); s.makeMove(Move.fromUci("g8h8", s));
        check(Puzzles.accepts(s, Move.fromUci("d1d8", s), "d1d8"), "Loesungszug wird akzeptiert");
        check(!Puzzles.accepts(s, Move.fromUci("d1d7", s), "d1d8"), "Falscher Zug wird abgelehnt");
        java.util.List<Puzzles.Puzzle> all = Puzzles.builtIn();
        if (all.isEmpty()) { System.out.println("Hinweis: puzzles.txt nicht gefunden - Puzzle-Sammlung nicht geprueft"); return; }
        java.util.Set<String> ids = new java.util.HashSet<String>();
        for (Puzzles.Puzzle q : all) {
            check(ids.add(q.id), "Puzzle-ID eindeutig: " + q.id);
            check(q.moves.size() >= 2 && q.moves.size() % 2 == 0, "Puzzle " + q.id + " endet mit einem Loesungszug");
        }
    }
}
