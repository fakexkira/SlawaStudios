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
        playStyles();
        ragebaitAndAuto();
        brainAndGambits();
        pieceArt();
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

    /** Neue Spielstile: Buecher, Repertoires und Stilbewertung. */
    private static void playStyles() {
        check(PlayStyle.values().length >= 10, "Mindestens 10 Spielstile");
        java.util.Random r = new java.util.Random(7);
        int classic = 0;
        for (OpeningBook.Line l : OpeningBook.lines()) if (l.family == OpeningBook.Family.CLASSIC) classic++;
        check(classic >= 30, "Klassisches Gambitbuch hat mindestens 30 Linien");
        for (PlayStyle ps : PlayStyle.values()) {
            check(ps.description != null && ps.description.length() > 20, "Beschreibung fuer " + ps);
            for (Side side : Side.values()) {
                // Eine Eroeffnung nach Buch durchspielen: jeder Buchzug muss legal sein
                GameState s = GameState.initial();
                for (int ply = 0; ply < 24; ply++) {
                    OpeningBook.Choice c = s.getTurn() == side
                            ? OpeningBook.choose(s, side, ps, OpponentType.HUMAN, "", r) : null;
                    Move m = c == null ? null : Move.fromUci(c.uci, s);
                    if (c != null) check(m != null, ps + ": Buchzug " + c.uci + " ist legal");
                    if (m == null) {
                        // Gegner (oder Buchende): Theoriezug, sonst erster legaler Zug
                        java.util.List<OpeningTheory.Line> cont = OpeningTheory.continuations(s.getMoveHistory());
                        m = cont.isEmpty() ? s.legalMoves().get(0) : Move.fromUci(cont.get(r.nextInt(cont.size())).uci.get(s.plyCount()), s);
                    }
                    s.makeMove(m);
                    if (s.legalMoves().isEmpty()) break;
                }
            }
        }
        check(OpeningBook.choose(GameState.initial(), Side.WHITE, PlayStyle.SOLID, OpponentType.HUMAN, "", r) == null, "Solide spielt ohne Buch");
        check(OpeningBook.choose(GameState.initial(), Side.WHITE, PlayStyle.OPENING_EXPERT, OpponentType.ENGINE, "", r) != null, "Theoretiker hat Buch auch gegen Engines");
        for (int i = 0; i < 200; i++) {
            OpeningBook.Choice c = OpeningBook.choose(GameState.initial(), Side.WHITE, PlayStyle.BEGINNER_GAMBITS, OpponentType.ENGINE, "", r);
            check(c == null || c.line.soundness == OpeningBook.Soundness.SHARP, "Anfaenger-Gambits gegen Engine nur korrekte Linien");
        }
        // Repertoire: Verteidiger als Schwarz gegen 1.e4 spielt meistens Caro-Kann / e5-Systeme, nie Gambits
        GameState e4 = GameState.initial(); e4.makeMove(San.parse(e4, "e4"));
        java.util.Map<String, Integer> replies = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < 300; i++) {
            OpeningBook.Choice c = OpeningBook.choose(e4, Side.BLACK, PlayStyle.DEFENSIVE, OpponentType.HUMAN, "", r);
            check(c != null, "Verteidiger kennt eine Antwort auf 1.e4");
            Integer n = replies.get(c.uci); replies.put(c.uci, n == null ? 1 : n + 1);
        }
        int solidReplies = (replies.containsKey("c7c6") ? replies.get("c7c6") : 0) + (replies.containsKey("e7e5") ? replies.get("e7e5") : 0);
        check(solidReplies > 240, "Verteidiger antwortet meist mit 1...c6 oder 1...e5 (" + replies + ")");
        // Klassisches Buch: Stafford-Gambit als Schwarz
        GameState pet = GameState.initial();
        for (String san : "e4 e5 Nf3".split(" ")) pet.makeMove(San.parse(pet, san));
        boolean nf6 = false;
        for (int i = 0; i < 60 && !nf6; i++) {
            OpeningBook.Choice c = OpeningBook.choose(pet, Side.BLACK, PlayStyle.BEGINNER_GAMBITS, OpponentType.HUMAN, "Stafford-Gambit", r);
            nf6 = c != null && c.uci.equals("g8f6");
        }
        check(nf6, "Bevorzugtes Stafford-Gambit spielt 2...Nf6");

        // Stilbewertung
        GameState it = GameState.initial();
        for (String san : "e4 e5 Nf3 Nc6 Bc4 Bc5".split(" ")) it.makeMove(San.parse(it, san));
        int castle = StyleScorer.bonus(it, San.parse(it, "O-O"), PlayStyle.DEFENSIVE, 20, null);
        int edge = StyleScorer.bonus(it, San.parse(it, "a3"), PlayStyle.DEFENSIVE, 20, null);
        check(castle > edge + 15, "Verteidiger bevorzugt die Rochade");
        int check1 = StyleScorer.bonus(it, San.parse(it, "Bxf7+"), PlayStyle.TACTICIAN, 0, null);
        int quiet = StyleScorer.bonus(it, San.parse(it, "d3"), PlayStyle.TACTICIAN, 0, null);
        check(check1 > quiet + 20, "Taktiker liebt Schach und Opfer");
        int dev = StyleScorer.bonus(it, San.parse(it, "Nc3"), PlayStyle.POSITIONAL, 0, null);
        int rook = StyleScorer.bonus(it, San.parse(it, "Rg1"), PlayStyle.POSITIONAL, 0, null);
        check(dev > rook, "Positionsspieler entwickelt Figuren");
        GameState q = Fen.decode("3qk3/8/8/3Q4/8/8/4PPPP/4K3 w - - 0 30");
        int trade = StyleScorer.bonus(q, San.parse(q, "Qxd8+"), PlayStyle.ENDGAME, 900, null);
        int keep = StyleScorer.bonus(q, San.parse(q, "Qxd8+"), PlayStyle.MIDDLEGAME, 900, null);
        check(trade > 0, "Endspiel-Spezialist mag Abtausch");
        GameState qt = Fen.decode("r2qk2r/ppp2ppp/2n5/3Q4/8/2N5/PPP2PPP/R3K2R w KQkq - 0 12");
        GameState qt2 = Fen.decode("r3k2r/ppp2ppp/2n5/3q4/3Q4/2N5/PPP2PPP/R3K2R w KQkq - 0 12");
        int endQ = StyleScorer.bonus(qt2, San.parse(qt2, "Qxd5"), PlayStyle.ENDGAME, 0, null);
        int midQ = StyleScorer.bonus(qt2, San.parse(qt2, "Qxd5"), PlayStyle.MIDDLEGAME, 0, null);
        check(endQ > 30 && midQ < -20, "Damentausch: Endspieler ja, Mittelspieler nein");
        GameState pp = Fen.decode("8/5k2/8/1P6/8/8/5K2/8 w - - 0 50");
        check(StyleScorer.bonus(pp, San.parse(pp, "b6"), PlayStyle.ENDGAME, 300, null) > 20, "Endspieler schiebt den Freibauern");
        check(StyleScorer.bonus(pp, San.parse(pp, "Ke3"), PlayStyle.ENDGAME, 300, null)
                > StyleScorer.bonus(pp, San.parse(pp, "Kg1"), PlayStyle.ENDGAME, 300, null), "Endspieler aktiviert den Koenig");
        // Die alten Stile benutzen unveraendert den AggressionScorer
        check(StyleScorer.bonus(it, San.parse(it, "Bxf7+"), PlayStyle.AGGRESSIVE, 0, null)
                == AggressionScorer.bonus(it, San.parse(it, "Bxf7+"), PlayStyle.AGGRESSIVE, null), "Aggressiv unveraendert");
        check(StyleScorer.bonus(it, San.parse(it, "Bxf7+"), PlayStyle.SOLID, 0, null) == 0, "Solide ohne Stilbonus");
    }

    /** Vektorfiguren: alle Pfade lesbar und innerhalb des 45er-Rasters. */
    private static GameState playSan(String moves) {
        GameState g = GameState.initial();
        for (String san : moves.trim().split("\\s+")) {
            Move m = San.parse(g, san);
            if (m == null) throw new IllegalStateException("illegal: " + san);
            g.makeMove(m);
        }
        return g;
    }

    private static void ragebaitAndAuto() {
        java.util.Random r = new java.util.Random(7);
        // Troll-Eroeffnungen: alle legal, nur gegen Menschen
        int troll = 0;
        for (OpeningBook.Line l : OpeningBook.lines()) if (l.family == OpeningBook.Family.TROLL) {
            troll++;
            check(l.error == null, "Troll-Linie legal: " + l.name + " " + l.error);
        }
        check(troll >= 15, "mindestens 15 Troll-Linien");
        GameState afterE5 = playSan("e4 e5");
        boolean bong = false;
        for (int i = 0; i < 40; i++) {
            OpeningBook.Choice c = OpeningBook.choose(afterE5, Side.WHITE, PlayStyle.TACTICIAN, OpponentType.HUMAN, "Bongcloud", r);
            if (c != null && c.uci.equals("e1e2")) bong = true;
        }
        check(bong, "Taktiker spielt den Bongcloud, wenn gewuenscht");
        for (int i = 0; i < 200; i++) {
            OpeningBook.Choice c = OpeningBook.choose(i % 2 == 0 ? GameState.initial() : afterE5, Side.WHITE,
                    PlayStyle.TACTICIAN, OpponentType.ENGINE, "", r);
            check(c == null || c.line.family != OpeningBook.Family.TROLL, "kein Troll gegen Engines");
        }
        GameState scholar = playSan("e4 e5 Qh5 Nc6 Bc4 Nf6");
        for (int i = 0; i < 20; i++) {
            OpeningBook.Choice c = OpeningBook.choose(scholar, Side.WHITE, PlayStyle.TACTICIAN, OpponentType.HUMAN, "", r);
            check(c != null && c.uci.equals("h5f7"), "Schaefermatt wird immer ausgefuehrt");
        }
        // Ragebait-Merkmale
        GameState fork = Fen.decode("r3k3/8/8/3N4/8/8/8/4K3 w - - 0 1");
        check(StyleScorer.features(fork, San.parse(fork, "Nc7+")).forkTargets >= 2, "Springergabel erkannt");
        GameState pin = Fen.decode("4k3/8/2n5/8/8/8/8/4KB2 w - - 0 1");
        check(StyleScorer.features(pin, San.parse(pin, "Bb5")).pin, "Fesselung erkannt");
        check(!StyleScorer.features(pin, San.parse(pin, "Bc4")).pin, "keine Fesselung ohne Linie");
        GameState promo = Fen.decode("8/P7/8/8/8/8/k7/4K3 w - - 0 1");
        check(StyleScorer.features(promo, San.parse(promo, "a8=N")).underpromotion, "Unterverwandlung erkannt");
        check(!StyleScorer.features(promo, San.parse(promo, "a8=Q")).underpromotion, "Damenumwandlung ist keine Unterverwandlung");
        GameState start = GameState.initial();
        check(StyleScorer.features(start, San.parse(start, "h4")).harry, "Harry der h-Bauer erkannt");
        check(StyleScorer.features(afterE5, San.parse(afterE5, "Ke2")).kingWalk, "Koenigsspaziergang erkannt");
        GameState hunt = playSan("e4 e5 Qh5");
        int huntBonus = StyleScorer.bonus(hunt, San.parse(hunt, "Nf6"), PlayStyle.TACTICIAN, 0, null);
        int quiet = StyleScorer.bonus(hunt, San.parse(hunt, "d6"), PlayStyle.TACTICIAN, 0, null);
        check(huntBonus > quiet + 15, "Damenjagd wird bevorzugt");
        GameState trade = playSan("e4 e5 Nf3 Nc6 Bb5 a6");
        check(StyleScorer.bonus(trade, San.parse(trade, "Bxc6"), PlayStyle.TACTICIAN, 400, null)
                < StyleScorer.bonus(trade, San.parse(trade, "Ba4"), PlayStyle.TACTICIAN, 400, null), "im Gewinn Tausch verweigern");
        check(StyleScorer.bonus(promo, San.parse(promo, "a8=N"), PlayStyle.TACTICIAN, 800, null) >= 60, "Unterverwandlung im Gewinn belohnt");
        // Mattfigur aus der Variante
        GameState smother = Fen.decode("6rk/6pp/8/6N1/8/8/8/6K1 w - - 0 1");
        check("Springer".equals(ComputerPlayer.mateFinisher(smother, "g5f7", 1)), "Erstickungsmatt mit dem Springer erkannt");
        GameState back = Fen.decode("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1");
        check("Rest".equals(ComputerPlayer.mateFinisher(back, "d1d8", 1)), "Grundreihenmatt mit dem Turm");
        check(ComputerPlayer.mateFinisher(back, "d1d7", 1) == null, "kein Matt -> keine Mattfigur");
        // Sprueche
        Decision md = new Decision();
        md.mateIn = 1; md.note = "Matt mit dem Springer";
        String t = new Taunts().pick(smother, md);
        check(t != null && t.contains("Springer"), "Matt-Spruch nennt den Springer");
        Decision quietD = new Decision();
        Taunts tt = new Taunts();
        int said = 0;
        GameState g = GameState.initial();
        for (int i = 0; i < 40; i++) if (tt.pick(g, quietD) != null) said++;
        check(said <= 1, "ruhige Zuege werden nicht staendig kommentiert");

        // Automatisch: Profil -> Stil
        GameState wild = playSan("e4 e5 f4 exf4 Bc4 Qh4+ Kf1 b5 Bxb5 Nf6 Nf3 Qh6 d3 Nh5 Nh4 Qg5 Nf5 c6 g4 Nf6 Rg1 cxb5 h4 Qg6 h5 Qg5");
        check(OpponentProfiler.pick(OpponentProfiler.profile(wild, Side.BLACK, null), true).style == PlayStyle.DEFENSIVE,
                "wilder Angreifer -> Verteidiger");
        GameState passive = playSan("e3 e5 Be2 d5 Nh3 Nf6 O-O Bd6 Kh1 O-O Ng1 c5 Nf3 Nc6 Ne1 Be6 Bf3 Qc7 Be2 Rad8 Nf3 h6 Ne1 Rfe8 Nf3");
        check(OpponentProfiler.pick(OpponentProfiler.profile(passive, Side.BLACK, null), true).style == PlayStyle.AGGRESSIVE,
                "passiver Gegner -> Aggressiv (volle Staerke)");
        check(OpponentProfiler.pick(OpponentProfiler.profile(passive, Side.BLACK, null), false).style == PlayStyle.MIDDLEGAME,
                "passiver Gegner -> Mittelspiel (begrenzte Staerke)");
        GameState normal = playSan("d4 d5 c4 e6 Nc3 Nf6 Bg5 Be7 e3 O-O Nf3 h6 Bh4 b6 cxd5 exd5 Bd3 Bb7 O-O Nbd7 Rc1 c5 Qe2");
        check(OpponentProfiler.pick(OpponentProfiler.profile(normal, Side.BLACK, null), true).style == PlayStyle.POSITIONAL,
                "normales Spiel -> Positionell");
        check(OpponentProfiler.pick(OpponentProfiler.profile(playSan("e4 e5"), Side.BLACK, null), true).style == PlayStyle.SOLID,
                "zu Beginn noch beobachten");
        java.util.Map<Integer, Integer> blunders = new java.util.HashMap<Integer, Integer>();
        for (int i = 0; i < 20; i += 2) blunders.put(i, i % 4 == 0 ? 300 : 20);
        check(OpponentProfiler.pick(OpponentProfiler.profile(normal, Side.BLACK, blunders), true).style == PlayStyle.TACTICIAN,
                "patzender Gegner -> Ragebait-Taktiker");
        java.util.Map<Integer, Integer> exact = new java.util.HashMap<Integer, Integer>();
        for (int i = 0; i < 20; i += 2) exact.put(i, 5);
        check(OpponentProfiler.pick(OpponentProfiler.profile(normal, Side.BLACK, exact), true).style == PlayStyle.SOLID,
                "genauer Gegner -> reine Engine");
        GameState ending = Fen.decode("8/5k2/8/3p4/3P4/8/5K2/3R4 w - - 0 40");
        check(OpponentProfiler.profile(ending, Side.BLACK, null).endgame, "Endspiel erkannt");
        check(PlayStyle.SOLID.shortName.equals("Automatisch") && PlayStyle.SOLID.book == PlayStyle.Book.NONE, "Automatisch ersetzt Solide");
    }

    /** Eigene Engine ohne Stockfish: MultiPV, menschliche Stufen, Aufgeben, Gambit-Sammlung je Stil. */
    private static void brainAndGambits() {
        // MultiPV: mehrere verschiedene Wurzelzuege, absteigend sortiert
        InternalEngine e = new InternalEngine();
        InternalEngine.Params p = new InternalEngine.Params();
        p.maxDepth = 6; p.multiPv = 4; p.timeMs = 5000; p.hardTimeMs = 5000;
        InternalEngine.Result r = e.think(FastBoard.fromGameState(GameState.initial()), p, null);
        check(r.lines.size() == 4, "MultiPV liefert 4 Varianten");
        java.util.Set<Integer> distinct = new java.util.HashSet<Integer>();
        boolean sorted = true;
        for (int i = 0; i < r.lines.size(); i++) {
            distinct.add(r.lines.get(i).move);
            if (i > 0 && r.lines.get(i).score > r.lines.get(i - 1).score) sorted = false;
        }
        check(distinct.size() == 4 && sorted, "MultiPV: verschiedene Zuege, sortiert");
        check(r.lines.get(0).move == r.move, "MultiPV: erste Variante = bester Zug");

        // Menschliches Modell: jede Stufe liefert legale Zuege; starke Stufen setzen matt
        GameState mate1 = Fen.decode("6k1/5ppp/8/8/8/8/8/3R2K1 w - - 0 1");
        int mates = 0;
        for (int i = 0; i < 6; i++) {
            EngineBrain brain = new EngineBrain(new java.util.Random(i));
            EngineBrain.Config c = brainConfig(i % 2 == 0 ? 400 : 1200);
            Decision d = brain.choose(GameState.initial(), c, null);
            boolean legalMove = false;
            if (d.move != null) for (Move lm : GameState.initial().legalMoves()) legalMove |= lm.toUci().equals(d.move.toUci());
            check(legalMove, "Menschliches Modell: legaler Zug");
            Decision m = new EngineBrain(new java.util.Random(i)).choose(mate1, brainConfig(2400), null);
            if (m.move != null && m.move.toUci().equals("d1d8")) mates++;
        }
        check(mates >= 5, "2400-Stufe findet Grundreihenmatt (" + mates + "/6)");
        check(EngineBrain.level(400).temperature > EngineBrain.level(2000).temperature, "Hoehere Elo streut weniger");
        check(EngineBrain.level(1000).blind < EngineBrain.level(800).blind && EngineBrain.level(1000).blind > EngineBrain.level(1200).blind,
                "Elo-Stufen werden interpoliert");

        // Aufgeben: drei hoffnungslose eigene Zuege in Folge, nicht wenn ausgeschaltet
        EngineBrain brain = new EngineBrain(new java.util.Random(3));
        EngineBrain.Config c = brainConfig(2000);
        GameState s = GameState.initial();
        boolean resigned = false;
        for (int i = 0; i < 6 && !resigned; i++) {
            Decision d = new Decision();
            if (s.getTurn() == Side.WHITE) { brain.checkResign(s, c, d, -1500); resigned = d.resign; }
            java.util.List<Move> legal = s.legalMoves();
            s.makeMove(legal.get(0));
        }
        check(resigned, "KI gibt nach drei hoffnungslosen Zuegen auf");
        EngineBrain calm = new EngineBrain(new java.util.Random(3));
        EngineBrain.Config noResign = brainConfig(2000); noResign.allowResign = false;
        s = GameState.initial();
        boolean any = false;
        for (int i = 0; i < 8; i++) {
            Decision d = new Decision();
            calm.checkResign(s, noResign, d, -3000);
            any |= d.resign;
            s.makeMove(s.legalMoves().get(0));
        }
        check(!any, "Aufgeben ausgeschaltet = nie aufgeben");

        // Comeback-Modus: nach abgelehnter Aufgabe nie wieder anbieten, legaler Zug in verlorener Stellung
        EngineBrain swindler = new EngineBrain(new java.util.Random(5));
        EngineBrain.Config sw = brainConfig(1200); sw.swindle = true; sw.timeMs = 200; sw.hardMs = 400;
        s = GameState.initial();
        boolean offered = false;
        for (int i = 0; i < 8; i++) {
            Decision d = new Decision();
            swindler.checkResign(s, sw, d, -3000);
            offered |= d.resign;
            s.makeMove(s.legalMoves().get(0));
        }
        check(!offered, "Comeback-Modus: keine zweite Aufgabe");
        GameState lost = Fen.decode("6k1/5ppp/8/8/8/8/1q3PPP/1Q2R1K1 b - - 0 1");       // Schwarz: Dame gegen Dame+Turm
        long t0 = System.currentTimeMillis();
        Decision sd = swindler.choose(lost, sw, null);
        check(sd.move != null && lost.legalMoves().stream().anyMatch(m -> m.toUci().equals(sd.move.toUci())), "Comeback-Modus: legaler Zug");
        check(sd.source.contains("Comeback"), "Comeback-Modus: Quelle angezeigt");
        check(System.currentTimeMillis() - t0 < 6000, "Comeback-Modus: Zeit eingehalten");
        // Wilder Turm: der Koenig ist eingesperrt, jedes Schlagen des Turms ist Patt - die KI sucht das Remis
        GameState crazy = Fen.decode("r6k/5Q2/8/8/8/8/6PP/6K1 b - - 0 1");
        Decision cd = swindler.choose(crazy, sw, null);
        check(cd.move != null && cd.move.toUci().equals("a8a1"), "Comeback-Modus: wilder Turm gibt Schach (" + (cd.move == null ? "-" : cd.move.toUci()) + ")");

        // Aggressiv: Mattfallen je Spielstaerke, kuerzestes Matt
        java.util.Random trapRnd = new java.util.Random(9);
        OpeningBook.Choice t1 = OpeningBook.chooseMateTrap(GameState.initial(), Side.WHITE, 500, trapRnd);
        check(t1 != null && t1.uci.equals("e2e4"), "Mattfallen: Stufe 1 beginnt mit e4");
        check(OpeningBook.chooseMateTrap(GameState.initial(), Side.WHITE, 2200, trapRnd) == null, "Mattfallen: nicht ab 2100 Elo");
        GameState sch = GameState.initial();
        for (String u : new String[]{"e2e4", "e7e5", "f1c4", "b8c6", "d1h5", "g8f6"}) sch.makeMove(Move.fromUci(u, sch));
        OpeningBook.Choice mateMove = OpeningBook.chooseMateTrap(sch, Side.WHITE, 500, trapRnd);
        check(mateMove != null && mateMove.uci.equals("h5f7"), "Schaefermatt wird gezogen");
        int quick = 0;
        for (int i = 0; i < 12; i++) {
            EngineBrain.Config ag = brainConfig(400); ag.style = PlayStyle.AGGRESSIVE;
            Decision d = new EngineBrain(new java.util.Random(i)).choose(sch, ag, null);
            if (d.move != null && d.move.toUci().equals("h5f7")) quick++;
        }
        check(quick == 12, "Aggressiv 400: nimmt das Matt immer (" + quick + "/12)");
        int fast = 0;
        GameState two = Fen.decode("6k1/5ppp/8/8/8/8/5PPP/3RR1K1 w - - 0 1");          // Matt in 1 (Rd8#) und laengere Matts
        for (int i = 0; i < 8; i++) {
            EngineBrain.Config ag = brainConfig(1600); ag.style = PlayStyle.AGGRESSIVE;
            Decision d = new EngineBrain(new java.util.Random(i)).choose(two, ag, null);
            if (d.move != null && (d.move.toUci().equals("d1d8") || d.move.toUci().equals("e1e8"))) fast++;
        }
        check(fast == 8, "Aggressiv: kuerzestes Matt (" + fast + "/8)");
        FastBoard threat = FastBoard.fromFen("r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/8/PPPP1PPP/RNBQK1NR w KQkq - 2 3");
        int qh5 = threat.parseUci("d1h5");
        StringBuilder why = new StringBuilder();
        check(MateHunter.bonus(threat, qh5, 1, 4, why) > 50 && why.indexOf("droht Matt") >= 0, "MateHunter: Qh5 droht Matt auf f7");

        // Gambit-Sammlung: die gewuenschten Gambits sind in Aggressiv und Gambit-Chaos
        String[] wanted = {"Koenigsgambit", "Evans-Gambit", "Daenisches Gambit", "Smith-Morra-Gambit", "Blackmar-Diemer-Gambit",
                "Marshall-Angriff", "Albin-Gegengambit", "Englund-Gambit"};
        for (PlayStyle ps : new PlayStyle[]{PlayStyle.AGGRESSIVE, PlayStyle.GAMBIT_CHAOS}) {
            for (String w : wanted) {
                boolean found = false;
                for (OpeningBook.Line l : OpeningBook.lines()) if (l.error == null && l.name.startsWith(w) && l.styles.contains(ps)) found = true;
                check(found, w + " im Stil " + ps.shortName);
            }
        }
        for (PlayStyle ps : PlayStyle.values()) {
            if (ps == PlayStyle.SOLID) continue;
            int lines = 0;
            for (OpeningBook.Line l : OpeningBook.lines()) if (l.error == null && l.styles.contains(ps)) lines++;
            check(lines >= 8, "Stil " + ps.shortName + " hat eigene Gambit-Linien (" + lines + ")");
        }
        // Widerlegungen erst als Antwort: Verteidiger beginnt mit Theorie, nicht mit einer Anti-Gambit-Linie
        java.util.Random rnd = new java.util.Random(5);
        for (int i = 0; i < 20; i++) {
            OpeningBook.Choice ch = OpeningBook.choose(GameState.initial(), Side.WHITE, PlayStyle.DEFENSIVE, OpponentType.HUMAN, "", rnd);
            check(ch == null || !ch.line.refutation, "Verteidiger: Widerlegung erst nach dem Gambit");
        }
        GameState englund = GameState.initial();
        for (String u : new String[]{"d2d4", "e7e5"}) englund.makeMove(Move.fromUci(u, englund));
        int refuted = 0;
        for (int i = 0; i < 20; i++) {
            OpeningBook.Choice ch = OpeningBook.choose(englund, Side.WHITE, PlayStyle.DEFENSIVE, OpponentType.HUMAN, "", rnd);
            if (ch != null && ch.uci.equals("d4e5")) refuted++;
        }
        check(refuted >= 14, "Verteidiger nimmt das Englund-Gambit sicher an (" + refuted + "/20)");

        // Analyse ohne Stockfish: zwei Varianten
        Analyzer a = new Analyzer();
        Analyzer.Eval ev = a.evaluate(GameState.initial(), 300, 2);
        check(ev.lines.size() == 2 && !ev.lines.get(0).uci.equals(ev.lines.get(1).uci), "Analyse ohne Stockfish: 2 Varianten");
    }

    private static EngineBrain.Config brainConfig(int elo) {
        EngineBrain.Config c = new EngineBrain.Config();
        c.elo = elo; c.maximum = false; c.style = PlayStyle.SOLID; c.opponent = OpponentType.HUMAN;
        c.useBook = false; c.allowResign = true; c.timeMs = 150; c.hardMs = 300;
        return c;
    }

    private static void pieceArt() {
        // Gecachte Figurenbilder muessen genauso aussehen wie direkt gezeichnete (auch bei 125 % Skalierung)
        for (double scale : new double[]{1.0, 1.25, 1.5}) for (int set = 0; set < 3; set++) for (int px = 16; px <= 17; px++) {
            int w = (int) Math.ceil(110 * scale);
            java.awt.image.BufferedImage direct = new java.awt.image.BufferedImage(w, w, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.image.BufferedImage cached = new java.awt.image.BufferedImage(w, w, java.awt.image.BufferedImage.TYPE_INT_RGB);
            for (java.awt.image.BufferedImage im : new java.awt.image.BufferedImage[]{direct, cached}) {
                java.awt.Graphics2D g = im.createGraphics();
                g.setColor(new java.awt.Color(0x769656)); g.fillRect(0, 0, w, w);
                g.scale(scale, scale); Ui.aa(g);
                if (im == direct) Ui.drawPieceDirect(g, PieceType.KNIGHT, Side.BLACK, px, 12, 80, true, set);
                else PieceSprites.draw(g, PieceType.KNIGHT, Side.BLACK, px, 12, 80, true, set);
                g.dispose();
            }
            long diff = 0;
            for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) {
                int p = direct.getRGB(x, y), q = cached.getRGB(x, y);
                diff += Math.abs(((p >> 16) & 255) - ((q >> 16) & 255)) + Math.abs(((p >> 8) & 255) - ((q >> 8) & 255)) + Math.abs((p & 255) - (q & 255));
            }
            // auf ganzen Bildschirmpixeln identisch; bei Viertelpixeln wird auf das naechste Pixel gerundet
            boolean whole = Math.abs(px * scale - Math.round(px * scale)) < 1e-9;
            check(diff / (double) (w * w * 3) < (whole ? 0.5 : 6), "Figurenbild = Vektorfigur (Satz " + set + ", Skalierung " + scale + ", x " + px + ")");
        }
        check(PieceSprites.cached() > 0, "Figurenbilder werden gespeichert");

        java.awt.geom.Rectangle2D b = PieceArt.path("M 1,2 L 3,4 h 2 v 2 c 1,1 2,2 3,3 z").getBounds2D();
        check(Math.abs(b.getMaxX() - 8) < 1e-9 && Math.abs(b.getMaxY() - 9) < 1e-9, "SVG-Pfad relativ/absolut");
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(90, 90, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int set = 0; set < 2; set++) for (PieceType t : PieceType.values()) for (Side side : Side.values()) {
            java.awt.Graphics2D g = img.createGraphics();
            g.setComposite(java.awt.AlphaComposite.Clear); g.fillRect(0, 0, 90, 90); g.setComposite(java.awt.AlphaComposite.SrcOver);
            PieceArt.draw(g, t, side, 0, 0, 90, true, set == 0 ? PieceArt.Look.NEO : PieceArt.Look.CLASSIC);
            g.dispose();
            int filled = 0, edge = 0;
            for (int y = 0; y < 90; y++) for (int x = 0; x < 90; x++) {
                if ((img.getRGB(x, y) >>> 24) > 128) { filled++; if (x == 0 || y == 0 || x == 89 || y == 89) edge++; }
            }
            check(filled > 600 && edge == 0, "Figur " + t + " " + side + " gezeichnet und im Feld (" + filled + ")");
        }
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
