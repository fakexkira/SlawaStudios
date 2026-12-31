/**
 * Eroeffnungsbuch mit seltenen, aggressiven Gambits im Stil des Alien-Gambits:
 * fruehe Opfer, Fallen und Koenigsangriffe statt Hauptvarianten.
 *
 * Dazu eine grosse, nach Stilen sortierte Gambit-Sammlung (GAMBIT): Koenigsgambit, Evans, Daenisch,
 * Smith-Morra, Blackmar-Diemer, Marshall, Albin, Englund, Benko und viele mehr, jeweils mit Stockfish geprueft.
 *
 * WILD  = objektiv fragwuerdig, aber gegen Menschen sehr gefaehrlich. Nur gegen Menschen.
 * SHARP = scharf und spielbar, auch gegen starke Engines vertretbar.
 *
 * Jede Linie wird beim Start gegen die Zuggenerierung geprueft (siehe ChessTests).
 */
final class OpeningBook {
    enum Soundness { SHARP, WILD }
    /** ALIEN = seltene Gambits (Aggressiv, Gambit-Chaos), CLASSIC = bekannte Anfaenger-Gambits und Fallen. */
    enum Family { ALIEN, CLASSIC, TROLL, GAMBIT, THEORY, MATE }

    static final class Line {
        final String name;
        final Side side;          // fuer welche Farbe die Linie gedacht ist
        final Soundness soundness;
        final String san;
        final Family family;
        final java.util.List<String> uci = new java.util.ArrayList<String>();
        String error;             // != null, wenn die Linie nicht legal ist
        /** Ein echtes Gambit (Material fuer Initiative), keine Theorie- oder Troll-Linie. */
        final boolean gambit;
        /** Stile, deren Repertoire diese Linie enthaelt (zusaetzlich zur Familie). */
        final java.util.Set<PlayStyle> styles = java.util.EnumSet.noneOf(PlayStyle.class);
        /** Sichere Antwort auf ein gegnerisches Gambit (fuer Verteidiger und Endspieler). */
        final boolean refutation;
        /** Nur fuer Mattfallen (Family.MATE): Spielstaerke, fuer die die Linie gedacht ist. */
        int minElo = 0, maxElo = 9999;

        Line(String name, Side side, Soundness soundness, String san, Family family) {
            this(name, side, soundness, san, family, "");
        }

        Line(String name, Side side, Soundness soundness, String san, Family family, String tags) {
            this.name = name; this.side = side; this.soundness = soundness; this.san = san; this.family = family;
            this.refutation = tags.indexOf('R') >= 0;
            this.gambit = (family == Family.ALIEN || family == Family.CLASSIC || family == Family.GAMBIT) && !refutation;
            if (family == Family.ALIEN) { styles.add(PlayStyle.AGGRESSIVE); styles.add(PlayStyle.GAMBIT_CHAOS); }
            if (family == Family.CLASSIC) styles.add(PlayStyle.BEGINNER_GAMBITS);
            addStyles(styles, tags);
            for (String[] extra : EXTRA_STYLES) if (extra[0].equals(name)) addStyles(styles, extra[1]);
        }
    }

    /** Ein moeglicher Buchzug mit der Linie, aus der er stammt. */
    static final class Choice {
        final String uci;
        final Line line;
        Choice(String uci, Line line) { this.uci = uci; this.line = line; }
    }

    private static final Side W = Side.WHITE, B = Side.BLACK;
    private static final Soundness SHARP = Soundness.SHARP, WILD = Soundness.WILD;

    private static final Object[][] RAW = {
        // ======================= Weiss =======================
        // Caro-Kann
        {"Alien-Gambit", W, WILD, "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nf6 Ng5 h6 Nxf7 Kxf7 Bc4+ e6 Nf3"},
        {"Alien-Gambit", W, WILD, "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nf6 Ng5 h6 Nxf7 Kxf7 Bc4+ Kg6 Qf3"},
        {"Alien-Gambit", W, WILD, "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nf6 Ng5 Bf5 Bc4 e6 N1f3"},
        {"Alien-Gambit", W, WILD, "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nf6 Ng5 e5 dxe5 Qa5+ c3 Qxe5+ Be2"},
        // 1.e4 e5
        {"Frankenstein-Dracula", W, WILD, "e4 e5 Nc3 Nf6 Bc4 Nxe4 Qh5 Nd6 Bb3 Nc6 Nb5 g6 Qf3 f5 Qd5 Qe7 Nxc7+ Kd8 Nxa8 b6"},
        {"Frankenstein-Dracula", W, WILD, "e4 e5 Nc3 Nf6 Bc4 Nxe4 Qh5 Nd6 Bb3 Be7 Nf3 Nc6 Nxe5"},
        {"Halloween-Gambit", W, WILD, "e4 e5 Nf3 Nc6 Nc3 Nf6 Nxe5 Nxe5 d4 Nc6 d5 Ne5 f4 Ng6 e5 Ng8 d6"},
        {"Halloween-Gambit", W, WILD, "e4 e5 Nf3 Nc6 Nc3 Nf6 Nxe5 Nxe5 d4 Ng6 e5 Ng8 Bc4"},
        {"Halloween-Gambit", W, WILD, "e4 e5 Nf3 Nc6 Nc3 Nf6 Nxe5 Nxe5 d4 Nc6 d5 Nb8 e5 Ng8 d6"},
        {"Boden-Kieseritzky-Gambit", W, WILD, "e4 e5 Nf3 Nf6 Bc4 Nxe4 Nc3 Nxc3 dxc3 f6 O-O"},
        {"Boden-Kieseritzky-Gambit", W, WILD, "e4 e5 Nf3 Nf6 Bc4 Nxe4 Nc3 Nf6 Nxe5 d5 Bb3"},
        {"Goering-Gambit", W, SHARP, "e4 e5 Nf3 Nc6 d4 exd4 c3 dxc3 Nxc3 Bb4 Bc4 d6 O-O"},
        {"Goering-Gambit", W, SHARP, "e4 e5 Nf3 Nc6 d4 exd4 c3 d5 exd5 Qxd5 cxd4 Bg4 Be2"},
        {"Goering-Gambit", W, SHARP, "e4 e5 Nf3 Nc6 d4 exd4 c3 Nf6 e5 Nd5 cxd4"},
        // Sizilianisch
        {"Halasz-Gambit", W, WILD, "e4 c5 d4 cxd4 f4 e5 Nf3 exf4 Bc4"},
        {"Halasz-Gambit", W, WILD, "e4 c5 d4 cxd4 f4 Nc6 Nf3 e5 c3"},
        {"Sizilianisches Fluegelgambit", W, WILD, "e4 c5 b4 cxb4 a3 d5 exd5 Qxd5 Nf3 e5 axb4"},
        {"Sizilianisches Fluegelgambit", W, WILD, "e4 c5 b4 cxb4 a3 bxa3 Nxa3 d6 Bb5+"},
        // Franzoesisch
        {"Diemer-Duhm-Gambit", W, WILD, "e4 e6 d4 d5 c4 dxe4 Nc3 Nf6 f3 exf3 Nxf3"},
        {"Diemer-Duhm-Gambit", W, WILD, "e4 e6 d4 d5 c4 dxc4 Bxc4 Nf6 Nc3"},
        {"Franzoesisches Fluegelgambit", W, WILD, "e4 e6 d4 d5 e5 c5 b4 cxb4 a3"},
        // Skandinavisch, Aljechin, Pirc, Nimzowitsch
        {"Skandinavisches Fluegelgambit", W, WILD, "e4 d5 exd5 Qxd5 Nc3 Qa5 b4 Qxb4 Rb1 Qd6 Nf3"},
        {"Aljechin e6-Opfer", W, WILD, "e4 Nf6 Nc3 d5 e5 Nfd7 e6 fxe6 d4"},
        {"Aljechin e6-Opfer", W, WILD, "e4 Nf6 Nc3 d5 e5 Ne4 Nce2 d4 c3"},
        {"Pirc: Oesterreichischer Angriff", W, SHARP, "e4 d6 d4 Nf6 Nc3 g6 f4 Bg7 Nf3 c5 Bb5+"},
        {"Pirc: Oesterreichischer Angriff", W, SHARP, "e4 d6 d4 Nf6 Nc3 g6 f4 Bg7 Nf3 O-O e5"},
        {"Nimzowitsch-Falle", W, WILD, "e4 Nc6 Nf3 d6 d4 Bg4 d5 Ne5 Nxe5 Bxd1 Bb5+ c6 dxc6"},
        // Ueberraschung mit 1.b4
        {"Polnisch: Tartakower-Gambit", W, WILD, "b4 e5 Bb2 f6 e4 Bxb4 Bc4"},
        {"Polnisch: Bugajew-Angriff", W, WILD, "b4 e5 Bb2 Bxb4 Bxe5 Nf6 c4"},
        // Weitere seltene Opfer-Eroeffnungen im Alien-Stil (Springer-/Laeuferopfer auf f7, fruehe Bauernstuerme)
        {"Cochrane-Gambit", W, WILD, "e4 e5 Nf3 Nf6 Nxe5 d6 Nxf7 Kxf7 Nc3 c5 Bc4+ Be6 Bxe6+ Kxe6 d4"},
        {"Cochrane-Gambit", W, WILD, "e4 e5 Nf3 Nf6 Nxe5 d6 Nxf7 Kxf7 d4 g6 Nc3 Bg7 Bc4+"},
        {"Hector-Gambit", W, WILD, "e4 c6 Nc3 d5 Nf3 dxe4 Ng5 Nf6 Bc4 e6 Ngxe4"},
        {"Alapin-Gambit (Franzoesisch)", W, WILD, "e4 e6 d4 d5 Be3 dxe4 Nd2 Nf6 f3 exf3 Ngxf3"},
        {"Tal-Gambit (Grand Prix)", W, WILD, "e4 c5 Nc3 Nc6 f4 g6 Nf3 Bg7 Bc4 e6 f5 exf5 d3"},
        {"Modern: h-Bauernsturm", W, SHARP, "e4 g6 d4 Bg7 Nc3 d6 Be3 a6 h4 h5 Nf3"},

        // ======================= Schwarz =======================
        // gegen 1.e4
        {"Portugiesisches Gambit", B, WILD, "e4 d5 exd5 Nf6 d4 Bg4 f3 Bf5 c4 e6 dxe6 Nc6"},
        {"Portugiesisches Gambit", B, WILD, "e4 d5 exd5 Nf6 d4 Bg4 Nf3 Qxd5 Be2 Nc6"},
        {"Portugiesisches Gambit", B, WILD, "e4 d5 exd5 Nf6 Bb5+ Bd7 Bc4 Bg4"},
        {"Islaendisches Gambit", B, SHARP, "e4 d5 exd5 Nf6 c4 e6 dxe6 Bxe6"},
        {"Elefanten-Gambit", B, WILD, "e4 e5 Nf3 d5 exd5 e4 Qe2 Nf6 d3 Be7"},
        {"Elefanten-Gambit", B, WILD, "e4 e5 Nf3 d5 Nxe5 dxe4 Bc4 Qg5"},
        {"Elefanten-Gambit", B, WILD, "e4 e5 Nf3 d5 exd5 e4 Ne5 Nf6 Bb5+ c6"},
        {"Rousseau-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bc4 f5 d3 Nf6 Ng5 d5"},
        {"Rousseau-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bc4 f5 exf5 e4 Ng5 d5"},
        {"Brentano-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bb5 g5 d4 exd4 Nxg5 Bg7"},
        {"Brentano-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bb5 g5 O-O Bg7"},
        {"Brentano-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bb5 g5 Nxg5 Nd4"},
        {"Frankenstein-Dracula", B, WILD, "e4 e5 Nc3 Nf6 Bc4 Nxe4 Qh5 Nd6 Bb3 Nc6 Nb5 g6 Qf3 f5 Qd5 Qe7 Nxc7+ Kd8 Nxa8 b6"},
        {"Steinitz-Angriff Schottisch", B, WILD, "e4 e5 Nf3 Nc6 d4 exd4 Nxd4 Qh4"},
        {"Falkbeer-Gegengambit", B, SHARP, "e4 e5 f4 d5 exd5 e4"},
        // gegen 1.d4 / 1.c4 / 1.Nf3 / 1.f4
        {"Blumenfeld-Gambit", B, SHARP, "d4 Nf6 c4 e6 Nf3 c5 d5 b5"},
        {"Blumenfeld-Gambit", B, SHARP, "d4 Nf6 c4 e6 Nf3 c5 d5 b5 dxe6 fxe6 cxb5 d5"},
        {"Fajarowicz-Gambit", B, WILD, "d4 Nf6 c4 e5 dxe5 Ne4 Nf3 Nc6"},
        {"Fajarowicz-Gambit", B, WILD, "d4 Nf6 c4 e5 dxe5 Ne4 a3 b6"},
        {"Schara-Hennig-Gambit", B, SHARP, "d4 d5 c4 e6 Nc3 c5 cxd5 cxd4 Qa4+ Bd7 Qxd4 exd5 Qxd5 Nc6"},
        {"Schara-Hennig-Gambit", B, SHARP, "d4 d5 c4 e6 Nf3 c5 cxd5 cxd4 Nxd4 exd5"},
        {"London: Damenausfall", B, SHARP, "d4 Nf6 Bf4 c5 d5 Qb6"},
        {"Bellon-Gambit", B, WILD, "c4 e5 Nc3 Nf6 Nf3 e4 Ng5 b5"},
        {"Reti-Gegengambit 1...e5", B, WILD, "Nf3 e5 Nxe5 Nc6 Nxc6 dxc6"},
        {"From-Gambit", B, WILD, "f4 e5 fxe5 d6 exd6 Bxd6 Nf3 g5"},
        // Weitere seltene Gegengambits
        {"Traxler-Gegenangriff", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 Bc5 Nxf7 Bxf2+ Kxf2 Nxe4+"},
        {"Traxler-Gegenangriff", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 Bc5 Bxf7+ Ke7 Bb3 Rf8"},
        {"Ponziani-Gegengambit 3...f5", B, WILD, "e4 e5 Nf3 Nc6 c3 f5 d4 d6 d5 fxe4"},
        {"Lewis-Gegengambit", B, WILD, "e4 e5 Bc4 Bc5 c3 d5 Bxd5 Nf6 Qf3 O-O"},
        {"Hartlaub-Charlick-Gambit", B, WILD, "d4 e5 dxe5 d6 exd6 Bxd6 Nf3 Nf6 Bg5 Nc6"},
        {"Geier-Gambit (Vulture)", B, WILD, "d4 Nf6 c4 c5 d5 Ne4 Qc2 Qa5+"},
        {"Geier-Gambit (Vulture)", B, WILD, "d4 Nf6 c4 c5 d5 Ne4 Nf3 Qa5+"},
    };


    /**
     * Klassische Gambits und Fallen fuer den Stil "Anfaenger-Gambits": genau die Eroeffnungen,
     * die man in jedem Schachbuch fuer Einsteiger findet. Endet eine Linie mit Matt, ist es eine
     * bekannte Falle - der Gegner muss sie nicht hineinlaufen, dann spielt die Engine normal weiter.
     */
    private static final Object[][] CLASSIC = {
        // ======================= Weiss =======================
        {"Koenigsgambit", W, SHARP, "e4 e5 f4 exf4 Nf3 g5 h4 g4 Ne5 Nf6 Bc4 d5 exd5 Bd6 d4"},
        {"Koenigsgambit", W, SHARP, "e4 e5 f4 exf4 Nf3 d6 d4 g5 h4 g4 Ng1"},
        {"Koenigsgambit", W, SHARP, "e4 e5 f4 d5 exd5 exf4 Nf3 Nf6 Bc4"},
        {"Koenigsgambit", W, SHARP, "e4 e5 f4 Bc5 Nf3 d6 c3 Nf6 d4 exd4 cxd4 Bb4+ Bd2"},
        {"Daenisches Gambit", W, WILD, "e4 e5 d4 exd4 c3 dxc3 Bc4 cxb2 Bxb2 d5 Bxd5 Nf6 Bxf7+ Kxf7 Qxd8 Bb4+ Qd2 Bxd2+ Nxd2"},
        {"Daenisches Gambit", W, WILD, "e4 e5 d4 exd4 c3 d5 exd5 Qxd5 cxd4 Nc6 Nf3 Bg4 Be2"},
        {"Evans-Gambit", W, SHARP, "e4 e5 Nf3 Nc6 Bc4 Bc5 b4 Bxb4 c3 Ba5 d4 exd4 O-O Nge7 cxd4 d5 exd5 Nxd5"},
        {"Evans-Gambit", W, SHARP, "e4 e5 Nf3 Nc6 Bc4 Bc5 b4 Bb6 a4 a6 Nc3"},
        {"Moeller-Angriff", W, SHARP, "e4 e5 Nf3 Nc6 Bc4 Bc5 c3 Nf6 d4 exd4 cxd4 Bb4+ Nc3 Nxe4 O-O Bxc3 d5 Bf6 Re1 Ne7 Rxe4 d6 Bg5 Bxg5 Nxg5"},
        {"Schottisches Gambit", W, SHARP, "e4 e5 Nf3 Nc6 d4 exd4 Bc4 Bc5 c3 Nf6 cxd4 Bb4+ Bd2 Bxd2+ Nbxd2 d5"},
        {"Schottisches Gambit", W, SHARP, "e4 e5 Nf3 Nc6 d4 exd4 Bc4 Nf6 e5 d5 Bb5 Ne4 Nxd4"},
        {"Fried Liver", W, WILD, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Nxd5 Nxf7 Kxf7 Qf3+ Ke6 Nc3 Nb4 Qe4 c6 a3 Na6 d4"},
        {"Fried Liver", W, WILD, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Na5 Bb5+ c6 dxc6 bxc6 Qf3"},
        {"Smith-Morra-Gambit", W, SHARP, "e4 c5 d4 cxd4 c3 dxc3 Nxc3 Nc6 Nf3 d6 Bc4 e6 O-O Nf6 Qe2 Be7 Rd1 e5 h3"},
        {"Smith-Morra-Gambit", W, SHARP, "e4 c5 d4 cxd4 c3 Nf6 e5 Nd5 cxd4 d6 Nf3"},
        {"Blackmar-Diemer-Gambit", W, WILD, "d4 d5 e4 dxe4 Nc3 Nf6 f3 exf3 Nxf3 Bg4 h3 Bxf3 Qxf3 c6 Be3"},
        {"Staunton-Gambit", W, WILD, "d4 f5 e4 fxe4 Nc3 Nf6 Bg5 Nc6 d5 Ne5 Qd4"},
        {"Staunton-Gambit", W, WILD, "d4 f5 e4 fxe4 Nc3 Nf6 f3 exf3 Nxf3"},

        // ======================= Schwarz =======================
        {"Stafford-Gambit", B, WILD, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 d3 Bc5 Bg5 Nxe4 Bxd8 Bxf2+ Ke2 Bg4#"},
        {"Stafford-Gambit", B, WILD, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 d3 Bc5 Be2 h5 O-O Ng4"},
        {"Stafford-Gambit", B, WILD, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 e5 Ne4 d3 Bc5"},
        {"Stafford-Gambit", B, WILD, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 Nc3 Bc5 Bc4 Ng4"},
        {"Blackburne-Shilling-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nd4 Nxe5 Qg5 Nxf7 Qxg2 Rf1 Qxe4+ Be2 Nf3#"},
        {"Blackburne-Shilling-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nd4 c3 Nxf3+ Qxf3 Nf6"},
        {"Lettisches Gambit", B, WILD, "e4 e5 Nf3 f5 Nxe5 Qf6 d4 d6 Nc4 fxe4 Nc3 Qg6"},
        {"Zweispringerspiel", B, SHARP, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Na5 Bb5+ c6 dxc6 bxc6 Be2 h6 Nf3 e4 Ne5 Bd6"},
        {"Zweispringerspiel", B, SHARP, "e4 e5 Nf3 Nc6 Bc4 Nf6 d3 Bc5 O-O d6 c3 O-O"},
        {"Koenigsgambit angenommen", B, SHARP, "e4 e5 f4 exf4 Nf3 g5 h4 g4 Ne5 Nf6 Bc4 d5 exd5 Bd6"},
        {"Daenisch abgelehnt", B, SHARP, "e4 e5 d4 exd4 c3 d5 exd5 Qxd5 cxd4 Nc6 Nf3 Bg4"},
        {"Englund-Gambit", B, WILD, "d4 e5 dxe5 Nc6 Nf3 Qe7 Bf4 Qb4+ Bd2 Qxb2 Bc3 Bb4 Qd2 Bxc3 Qxc3 Qc1#"},
        {"Englund-Gambit", B, WILD, "d4 e5 dxe5 Nc6 Nf3 Qe7 Qd5 f6 exf6 Nxf6"},
        {"Albin-Gegengambit", B, WILD, "d4 d5 c4 e5 dxe5 d4 e3 Bb4+ Bd2 dxe3 Bxb4 exf2+ Ke2 fxg1=N+"},
        {"Albin-Gegengambit", B, WILD, "d4 d5 c4 e5 dxe5 d4 Nf3 Nc6 g3 Be6 Nbd2 Qd7"},
        {"Budapester Gambit", B, SHARP, "d4 Nf6 c4 e5 dxe5 Ng4 Bf4 Nc6 Nf3 Bb4+ Nbd2 Qe7 e3 Ngxe5 Nxe5 Nxe5 Be2 O-O O-O"},
        {"Benko-Gambit", B, SHARP, "d4 Nf6 c4 c5 d5 b5 cxb5 a6 bxa6 Bxa6 Nc3 d6 e4 Bxf1 Kxf1 g6"},
    };

    /**
     * Grosse Gambit-Sammlung, nach Stilen sortiert (5. Feld). Kuerzel:
     * A = Aggressiv, C = Gambit-Chaos, T = Taktiker, P = Positionsspieler, M = Mittelspiel-Kaempfer,
     * O = Theoretiker, B = Anfaenger-Gambits, D = Verteidiger, E = Endspiel-Spezialist.
     * R = Widerlegung eines Gambits (kein eigenes Opfer, sondern die sichere Antwort darauf).
     * Jede Endstellung wurde mit Stockfish (1,5 s je Stellung) geprueft: SHARP >= -1,0 Bauern fuer den
     * Gambitspieler (auch gegen Engines), WILD >= -1,8 (nur gegen Menschen). Schlechtere Linien sind nicht im Buch.
     */
    private static final Object[][] GAMBIT = {
        // ======================= Weiss: offene Spiele =======================
        {"Koenigsgambit: Kieseritzky", W, SHARP, "e4 e5 f4 exf4 Nf3 g5 h4 g4 Ne5 Nf6 d4 d6 Nd3 Nxe4 Bxf4 Bg7 c3", "ACTM"},
        {"Koenigsgambit: Kieseritzky", W, SHARP, "e4 e5 f4 exf4 Nf3 g5 h4 g4 Ne5 d6 Nxg4 Nf6 Nxf6+ Qxf6 Nc3", "ACT"},
        {"Koenigsgambit: Modern", W, SHARP, "e4 e5 f4 exf4 Nf3 d5 exd5 Nf6 Bb5+ c6 dxc6 bxc6 Bc4 Nd5 O-O", "AMO"},
        {"Koenigsgambit: Fischer abgelehnt", W, SHARP, "e4 e5 f4 exf4 Nf3 d6 d4 g5 h4 g4 Ng1 Bh6 Nc3 c6 Nge2", "AO"},
        {"Koenigsgambit: Cunningham", W, WILD, "e4 e5 f4 exf4 Nf3 Be7 Bc4 Nf6 e5 Ng4 O-O d5 Bb3", "AT"},
        {"Koenigsgambit: Laeufergambit", W, SHARP, "e4 e5 f4 exf4 Bc4 Nf6 Nc3 c6 Bb3 d5 exd5 cxd5 d4", "ACO"},
        {"Koenigsgambit: Laeufergambit", W, SHARP, "e4 e5 f4 exf4 Bc4 Qh4+ Kf1 d6 Nf3 Qh5 Nc3 Bg4 d4", "ACT"},
        {"Koenigsgambit: Allgaier", W, WILD, "e4 e5 f4 exf4 Nf3 g5 h4 g4 Ng5 h6 Nxf7 Kxf7 Bc4+ d5 Bxd5+ Kg7 d4", "C"},
        {"Koenigsgambit: Falkbeer abgelehnt", W, SHARP, "e4 e5 f4 d5 exd5 e4 d3 Nf6 dxe4 Nxe4 Nf3 Bc5 Qe2", "AR"},
        {"Wiener Gambit", W, SHARP, "e4 e5 Nc3 Nf6 f4 d5 fxe5 Nxe4 Nf3 Be7 d4 O-O Bd3 f5 exf6 Bxf6 O-O", "AMOT"},
        {"Wiener Gambit", W, SHARP, "e4 e5 Nc3 Nf6 f4 exf4 e5 Ng8 Nf3 d6 d4 dxe5 Qe2 Bb4 Qxe5+", "AT"},
        {"Wiener: Hamppe-Allgaier", W, WILD, "e4 e5 Nc3 Nc6 f4 exf4 Nf3 g5 h4 g4 Ng5 h6 Nxf7 Kxf7 d4 d5 exd5 Qe7+ Kf2", "C"},
        {"Wiener: Steinitz-Gambit", W, WILD, "e4 e5 Nc3 Nc6 f4 exf4 d4 Qh4+ Ke2 d5 exd5 Bg4+ Nf3 O-O-O dxc6 Bc5", "C"},
        {"Evans-Gambit", W, SHARP, "e4 e5 Nf3 Nc6 Bc4 Bc5 b4 Bxb4 c3 Ba5 d4 d6 Qb3 Qd7 dxe5 Bb6 Nbd2", "ACTMO"},
        {"Evans-Gambit", W, SHARP, "e4 e5 Nf3 Nc6 Bc4 Bc5 b4 Bxb4 c3 Be7 d4 Na5 Be2 exd4 Qxd4 Nf6 e5 Nc6 Qf4", "ACTO"},
        {"Daenisches Gambit", W, WILD, "e4 e5 d4 exd4 c3 dxc3 Bc4 cxb2 Bxb2 Bb4+ Nc3 Nf6 Ne2 Nxe4 O-O Nxc3 Nxc3 Bxc3 Bxc3", "ACT"},
        {"Daenisches Gambit", W, WILD, "e4 e5 d4 exd4 c3 dxc3 Bc4 d6 Nxc3 Nc6 Nf3 Be7 O-O Nf6 Qb3 O-O", "AC"},
        {"Schottisches Gambit: Max Lange", W, SHARP, "e4 e5 Nf3 Nc6 d4 exd4 Bc4 Nf6 O-O Bc5 e5 d5 exf6 dxc4 Re1+ Be6 Ng5 Qd5 Nc3 Qf5 Nce4", "ACTO"},
        {"Schottisches Gambit", W, SHARP, "e4 e5 Nf3 Nc6 d4 exd4 Bc4 Bc5 c3 Nf6 e5 d5 Bb5 Ne4 cxd4 Bb4+ Bd2", "ATM"},
        {"Urusov-Gambit", W, SHARP, "e4 e5 Bc4 Nf6 d4 exd4 Nf3 Nxe4 Qxd4 Nf6 Bg5 Be7 Nc3 c6 O-O-O d5 Rhe1", "ACT"},
        {"Urusov-Gambit", W, SHARP, "e4 e5 Bc4 Nf6 d4 exd4 Nf3 Nc6 O-O Nxe4 Re1 d5 Bxd5 Qxd5 Nc3 Qa5 Nxe4 Be6", "ACT"},
        {"Belgrader Gambit", W, SHARP, "e4 e5 Nf3 Nc6 Nc3 Nf6 d4 exd4 Nd5 Be7 Bf4 d6 Nxd4 Nxd5 exd5 Ne5 Be2", "AT"},
        {"Fried Liver", W, WILD, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Nxd5 Nxf7 Kxf7 Qf3+ Ke6 Nc3 Nb4 Qe4 c6 a3 Na6 d4", "CT"},
        {"Lolli-Angriff", W, SHARP, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Nxd5 d4 exd4 O-O Be7 Nxf7 Kxf7 Qf3+ Ke6 Re1+", "CT"},
        {"Ponziani: Jaenisch-Gegenangriff abgelehnt", W, SHARP, "e4 e5 Nf3 Nc6 c3 f5 d4 d6 d5 fxe4 Ng5 Nb8 Nxe4 Nf6 Bd3", "R"},
        {"Tennison-Gambit", W, WILD, "Nf3 d5 e4 dxe4 Ng5 Nf6 d3 exd3 Bxd3 h6 Nxf7 Kxf7 Bg6+", "CT"},
        {"Tennison-Gambit", W, WILD, "Nf3 d5 e4 dxe4 Ng5 e5 d3 exd3 Bxd3 Nf6 O-O Be7 Nc3", "C"},
        // ======================= Weiss: Sizilianisch, Franzoesisch, Caro-Kann =======================
        {"Smith-Morra-Gambit", W, SHARP, "e4 c5 d4 cxd4 c3 dxc3 Nxc3 Nc6 Nf3 e6 Bc4 a6 O-O Nge7 Bg5 h6 Be3", "ACTM"},
        {"Smith-Morra-Gambit", W, SHARP, "e4 c5 d4 cxd4 c3 dxc3 Nxc3 d6 Nf3 e6 Bc4 Nf6 O-O Be7 Qe2 O-O Rd1", "ACMO"},
        {"Smith-Morra-Gambit", W, SHARP, "e4 c5 d4 cxd4 c3 dxc3 Nxc3 Nc6 Nf3 d6 Bc4 Nf6 e5 dxe5 Qxd8+ Nxd8 Nb5", "ACT"},
        {"Smith-Morra abgelehnt", W, SHARP, "e4 c5 d4 cxd4 c3 d3 Bxd3 Nc6 Nf3 g6 c4 Bg7 Nc3 d6 O-O", "A"},
        {"Milner-Barry-Gambit", W, SHARP, "e4 e6 d4 d5 e5 c5 c3 Nc6 Nf3 Qb6 Bd3 cxd4 cxd4 Bd7 O-O Nxd4 Nxd4 Qxd4 Nc3", "AMT"},
        {"Franzoesisch: Aljechin-Chatard", W, SHARP, "e4 e6 d4 d5 Nc3 Nf6 Bg5 Be7 e5 Nfd7 h4 Bxg5 hxg5 Qxg5 Nh3 Qe7 Nf4", "AMO"},
        {"Caro-Kann: Fantasy-Gambit", W, SHARP, "e4 c6 d4 d5 f3 dxe4 fxe4 e5 Nf3 exd4 Bc4 Nf6 O-O Be7 e5", "AT"},
        // ======================= Weiss: Damenbauer =======================
        {"Blackmar-Diemer-Gambit", W, WILD, "d4 d5 e4 dxe4 Nc3 Nf6 f3 exf3 Nxf3 e6 Bg5 Be7 Bd3 Nc6 O-O Nxd4 Kh1", "ACT"},
        {"Blackmar-Diemer-Gambit", W, WILD, "d4 d5 e4 dxe4 Nc3 Nf6 f3 exf3 Nxf3 Bf5 Ne5 e6 g4 Bg6 h4 Bb4 h5", "ACT"},
        {"Blackmar-Diemer: Ryder", W, WILD, "d4 d5 e4 dxe4 Nc3 Nf6 f3 exf3 Qxf3 Qxd4 Be3 Qg4 Qf2 e5 h3 Qb4 O-O-O", "C"},
        {"Semi-Slawisch: Marshall-Gambit", W, SHARP, "d4 d5 c4 c6 Nc3 e6 e4 dxe4 Nxe4 Bb4+ Bd2 Qxd4 Bxb4 Qxe4+ Be2 Na6 Bd6", "AMO"},
        {"Damengambit angenommen: Zentrumsgambit", W, SHARP, "d4 d5 c4 dxc4 e4 e5 Nf3 exd4 Bxc4 Nc6 O-O Be6 Bxe6 fxe6 Qb3", "AMOP"},
        {"Slawisch: Geller-Gambit", W, SHARP, "d4 d5 c4 c6 Nf3 Nf6 Nc3 dxc4 e4 b5 e5 Nd5 a4 e6 axb5 Nxc3 bxc3 cxb5 Ng5", "MO"},
        {"Katalanisch: offenes Bauernopfer", W, SHARP, "d4 Nf6 c4 e6 g3 d5 Bg2 dxc4 Nf3 Be7 O-O O-O Qc2 a6 Qxc4 b5 Qc2 Bb7 Bd2", "PO"},
        {"Katalanisch: offenes Bauernopfer", W, SHARP, "d4 Nf6 c4 e6 Nf3 d5 g3 dxc4 Bg2 c5 O-O Nc6 Qa4 cxd4 Nxd4 Qxd4 Bxc6+ Bd7 Rd1", "PO"},
        {"Staunton-Gambit", W, WILD, "d4 f5 e4 fxe4 Nc3 Nf6 Bg5 Nc6 d5 Ne5 Qd4 Nf7 Bxf6 exf6 Nxe4", "AC"},
        {"Hollaendisch: Krejcik", W, WILD, "d4 f5 g4 fxg4 h3 g3 fxg3 Nf6 Nc3 d5 Bg2", "C"},
        // ======================= Schwarz gegen 1.e4 =======================
        {"Marshall-Angriff", B, SHARP, "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6 O-O Be7 Re1 b5 Bb3 O-O c3 d5 exd5 Nxd5 Nxe5 Nxe5 Rxe5 c6 d4 Bd6 Re1 Qh4 g3 Qh3 Be3 Bg4 Qd3 Rae8", "ACMOT"},
        {"Marshall-Angriff", B, SHARP, "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6 O-O Be7 Re1 b5 Bb3 O-O c3 d5 d4 exd4 e5 Ne4 cxd4 Bg4", "AMO"},
        {"Spanisch: Schliemann-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bb5 f5 Nc3 fxe4 Nxe4 d5 Nxe5 dxe4 Nxc6 Qg5 Qe2 Nf6 f4 Qxf4 Ne5+ c6 d4 Qh4+ g3 Qh3 Bc4 Be6 Bg5", "ACT"},
        {"Spanisch: Schliemann-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bb5 f5 d3 fxe4 dxe4 Nf6 O-O Bc5", "AC"},
        {"Spanisch: Schliemann-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bb5 f5 exf5 e4 Qe2 Qe7 Bxc6 dxc6 Nd4 Qe5 Nf3 Qxf5", "AC"},
        {"Lettisches Gambit", B, WILD, "e4 e5 Nf3 f5 Nxe5 Qf6 d4 d6 Nc4 fxe4 Nc3 Qg6 f3 exf3 Qxf3 Nc6", "CT"},
        {"Lettisches Gambit", B, WILD, "e4 e5 Nf3 f5 exf5 e4 Ne5 Nf6 Be2 d6 Bh5+ Ke7 Nf7 Qe8 Nxh8 Qxh5", "CT"},
        {"Philidor-Gegengambit", B, WILD, "e4 e5 Nf3 d6 d4 f5 Nc3 fxe4 Nxe4 d5 Ng3 e4 Ne5 Nf6 Be2 Be6", "C"},
        {"Philidor-Gegengambit", B, WILD, "e4 e5 Nf3 d6 d4 f5 dxe5 fxe4 Ng5 d5 e6 Bc5 Nc3 c6", "C"},
        {"Zweispringerspiel: Fritz", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Nd4 c3 b5 Bf1 Nxd5 cxd4 Qxg5 Bxb5+ Kd8", "CT"},
        {"Zweispringerspiel: Ulvestad", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 b5 Bf1 h6 Nxf7 Kxf7 dxc6 Bc5 Be2", "C"},
        {"Zweispringerspiel: Polerio", B, SHARP, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Na5 Bb5+ c6 dxc6 bxc6 Be2 h6 Nf3 e4 Ne5 Bd6 d4 exd3 Nxd3 Qc7", "AMOT"},
        {"Zweispringerspiel: Traxler", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 Bc5 Nxf7 Bxf2+ Kf1 Qe7 Nxh8 d5 exd5 Nd4", "CT"},
        {"Koenigsgambit: Falkbeer", B, SHARP, "e4 e5 f4 d5 exd5 e4 d3 Nf6 dxe4 Nxe4 Nf3 Bc5 Qe2 Bf5", "ACT"},
        {"Koenigsgambit: Nimzowitsch-Gegengambit", B, SHARP, "e4 e5 f4 d5 exd5 c6 Nc3 exf4 Nf3 Bd6 d4 Ne7 dxc6 Nbxc6", "AM"},
        {"Wiener: Frankenstein-Dracula", B, WILD, "e4 e5 Nc3 Nf6 Bc4 Nxe4 Qh5 Nd6 Bb3 Nc6 Nb5 g6 Qf3 f5 Qd5 Qe7 Nxc7+ Kd8 Nxa8 b6", "C"},
        {"Skandinavisch: Islaendisch", B, SHARP, "e4 d5 exd5 Nf6 c4 e6 dxe6 Bxe6 Nf3 Nc6 Be2 Bc5 O-O O-O d3 Qd7", "AM"},
        {"Skandinavisch: Portugiesisch", B, WILD, "e4 d5 exd5 Nf6 d4 Bg4 f3 Bf5 Bb5+ Nbd7 c4 e6 dxe6 Bxe6 d5 Bf5", "AC"},
        // ======================= Schwarz gegen 1.d4 / 1.c4 / sonstige =======================
        {"Albin-Gegengambit", B, WILD, "d4 d5 c4 e5 dxe5 d4 Nf3 Nc6 g3 Be6 Nbd2 Qd7 Bg2 O-O-O O-O Bh3", "ACMT"},
        {"Albin-Gegengambit", B, WILD, "d4 d5 c4 e5 dxe5 d4 Nf3 Nc6 a3 Be6 Nbd2 Qd7 g3 O-O-O", "ACMT"},
        {"Albin-Gegengambit", B, WILD, "d4 d5 c4 e5 dxe5 d4 e3 Bb4+ Bd2 dxe3 Bxb4 exf2+ Ke2 fxg1=N+ Rxg1 Bg4+", "ACT"},
        {"Englund-Gambit", B, WILD, "d4 e5 dxe5 Nc6 Nf3 Qe7 Bf4 Qb4+ Bd2 Qxb2 Bc3 Bb4 Qd2 Bxc3 Qxc3 Qc1#", "ACT"},
        {"Englund-Gambit", B, WILD, "d4 e5 dxe5 Nc6 Nf3 Qe7 Qd5 f6 exf6 Nxf6 Qb3 d5", "AC"},
        {"Englund-Gambit", B, WILD, "d4 e5 dxe5 Nc6 Nf3 Qe7 Nc3 Nxe5 e4 Nf6 Bg5 c6", "AC"},
        {"Budapester Gambit", B, SHARP, "d4 Nf6 c4 e5 dxe5 Ng4 Nf3 Bc5 e3 Nc6 Be2 Ngxe5 Nxe5 Nxe5 O-O d6", "AMT"},
        {"Budapester Gambit", B, SHARP, "d4 Nf6 c4 e5 dxe5 Ng4 Bf4 Nc6 Nf3 Bb4+ Nc3 Qe7 Qd5 Bxc3+ bxc3 Qa3", "ACT"},
        {"Budapester Gambit", B, SHARP, "d4 Nf6 c4 e5 dxe5 Ng4 e4 Nxe5 f4 Nec6 Be3 Bb4+ Nc3 Qh4+ g3 Qe7", "AT"},
        {"Benko-Gambit", B, SHARP, "d4 Nf6 c4 c5 d5 b5 cxb5 a6 bxa6 g6 Nc3 Bxa6 e4 Bxf1 Kxf1 d6 Nf3 Bg7 g3 O-O Kg2 Nbd7", "APMO"},
        {"Benko-Gambit", B, SHARP, "d4 Nf6 c4 c5 d5 b5 cxb5 a6 b6 d6 Nc3 Nbd7 a4 a5 e4 g6", "APM"},
        {"Benko-Gambit", B, WILD, "d4 Nf6 c4 c5 d5 b5 Nf3 g6 cxb5 a6 Qc2 Bg7 e4 O-O", "APM"},
        {"Blumenfeld-Gambit", B, SHARP, "d4 Nf6 c4 e6 Nf3 c5 d5 b5 Bg5 exd5 cxd5 h6 Bxf6 Qxf6 Qc2 d6", "AMT"},
        {"Semi-Slawisch: Botwinnik", B, SHARP, "d4 d5 c4 c6 Nf3 Nf6 Nc3 e6 Bg5 dxc4 e4 b5 e5 h6 Bh4 g5 Nxg5 hxg5 Bxg5 Nbd7 g3 Bb7 Bg2 Qb6", "MOT"},
        {"Hollaendisch: From-Gambit", B, WILD, "f4 e5 fxe5 d6 exd6 Bxd6 Nf3 g5 g3 g4 Nh4 Ne7 d4 Ng6", "C"},
        {"Englisch: Bellon-Gambit", B, WILD, "c4 e5 Nc3 Nf6 Nf3 e4 Ng5 b5 cxb5 Ng4", "C"},
        // ======================= Widerlegungen fuer Verteidiger und Endspieler =======================
        {"Gegen Englund: sicher", W, SHARP, "d4 e5 dxe5 Nc6 Nf3 Qe7 Bf4 Qb4+ Bd2 Qxb2 Nc3 Bb4 Rb1 Qa3 Rb3 Qa5 e3", "DER"},
        {"Gegen Englund: sicher", W, SHARP, "d4 e5 dxe5 Nc6 Nf3 Qe7 Qd5 f6 exf6 Nxf6 Qb3 d5 Nc3", "DER"},
        {"Gegen Stafford: sicher", W, SHARP, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 d3 Bc5 Be2 h5 c3 Ng4 d4 Bd6 h3", "DER"},
        {"Gegen Lettisch: sicher", W, SHARP, "e4 e5 Nf3 f5 Nxe5 Qf6 Nc4 fxe4 Nc3 Qf7 Ne3 c6 d3 exd3 Bxd3 d5 O-O", "DER"},
        {"Gegen Elefanten-Gambit: sicher", W, SHARP, "e4 e5 Nf3 d5 exd5 Bd6 d4 e4 Ne5 Nf6 Nc3 O-O Bc4", "DER"},
        {"Gegen Blackburne-Shilling: sicher", W, SHARP, "e4 e5 Nf3 Nc6 Bc4 Nd4 O-O Nxf3+ Qxf3 Qf6 Qg3 c6 d3", "DER"},
        {"Gegen Budapester: sicher", W, SHARP, "d4 Nf6 c4 e5 dxe5 Ng4 Bf4 Nc6 Nf3 Bb4+ Nbd2 Qe7 e3 Ngxe5 Nxe5 Nxe5 Be2 O-O O-O", "DER"},
        {"Gegen Albin: sicher", W, SHARP, "d4 d5 c4 e5 dxe5 d4 Nf3 Nc6 g3 Be6 Nbd2 Qd7 Bg2 O-O-O O-O", "DER"},
        {"Gegen Benko: ablehnen", W, SHARP, "d4 Nf6 c4 c5 d5 b5 Nf3 g6 cxb5 a6 Qc2 Bg7 e4 O-O Nc3", "DPER"},
        {"Gegen Schliemann: sicher", W, SHARP, "e4 e5 Nf3 Nc6 Bb5 f5 d3 fxe4 dxe4 Nf6 O-O Bc5 Nc3 d6 Bc4", "DER"},
        {"Gegen Marshall: Anti-Marshall", W, SHARP, "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6 O-O Be7 Re1 b5 Bb3 O-O a4 b4 d3 d6 a5", "DEPR"},
        {"Gegen Koenigsgambit: Fischer", B, SHARP, "e4 e5 f4 exf4 Nf3 d6 d4 g5 h4 g4 Ng1 Nf6", "DER"},
        {"Gegen Koenigsgambit: Modern", B, SHARP, "e4 e5 f4 exf4 Nf3 d5 exd5 Nf6 Bb5+ c6 dxc6 bxc6 Bc4 Nd5 O-O Bd6", "DER"},
        {"Gegen Daenisch: Schlechter", B, SHARP, "e4 e5 d4 exd4 c3 d5 exd5 Qxd5 cxd4 Nc6 Nf3 Bg4 Be2 Bb4+ Nc3 Bxf3 Bxf3 Qc4", "DER"},
        {"Gegen Smith-Morra: Aufbau", B, SHARP, "e4 c5 d4 cxd4 c3 Nf6 e5 Nd5 cxd4 d6 Nf3 Nc6 Bc4 Nb6 Bb5 dxe5", "DER"},
        {"Gegen Evans: sicher annehmen", B, SHARP, "e4 e5 Nf3 Nc6 Bc4 Bc5 b4 Bxb4 c3 Be7 d4 Na5 Be2 exd4 Qxd4 Nf6", "DER"},
        {"Gegen Blackmar-Diemer: Teichmann", B, SHARP, "d4 d5 e4 dxe4 Nc3 Nf6 f3 exf3 Nxf3 Bg4 h3 Bxf3 Qxf3 c6 Be3 e6 Bd3 Nbd7", "DER"},
        {"Gegen Staunton: sicher", B, SHARP, "d4 f5 e4 fxe4 Nc3 Nf6 Bg5 Nc6 d5 Ne5 Qd4 Nf7 Bxf6 exf6 Nxe4 f5", "DER"},
        {"Gegen Wiener Gambit: sicher", B, SHARP, "e4 e5 Nc3 Nf6 f4 d5 fxe5 Nxe4 Nf3 Be7 d4 O-O Bd3 f5", "DER"},
        {"Gegen Halloween: sicher", B, SHARP, "e4 e5 Nf3 Nc6 Nc3 Nf6 Nxe5 Nxe5 d4 Nc6 d5 Bb4 dxc6 Nxe4 Qd4 Qe7", "DER"},
        {"Gegen Jerome: sicher", B, SHARP, "e4 e5 Nf3 Nc6 Bc4 Bc5 Bxf7+ Kxf7 Nxe5+ Nxe5 d4 Bxd4 Qxd4 Qf6", "DER"},
        {"Gegen Fried Liver: Polerio", B, SHARP, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Na5 Bb5+ c6 dxc6 bxc6 Be2 h6 Nf3 e4 Ne5 Bd6", "DER"},
    };

    /** Zusaetzliche Stile fuer die aelteren Tabellen (Name -> Kuerzel wie bei GAMBIT). */
    private static final String[][] EXTRA_STYLES = {
        {"Koenigsgambit", "ACT"}, {"Daenisches Gambit", "AC"}, {"Evans-Gambit", "AT"}, {"Moeller-Angriff", "AT"},
        {"Schottisches Gambit", "AT"}, {"Fried Liver", "C"}, {"Smith-Morra-Gambit", "AT"}, {"Blackmar-Diemer-Gambit", "AC"},
        {"Staunton-Gambit", "AC"}, {"Stafford-Gambit", "C"}, {"Blackburne-Shilling-Gambit", "C"}, {"Lettisches Gambit", "C"},
        {"Englund-Gambit", "AC"}, {"Albin-Gegengambit", "AC"}, {"Budapester Gambit", "A"}, {"Benko-Gambit", "AP"},
        {"Goering-Gambit", "T"}, {"Blumenfeld-Gambit", "MP"}, {"Schara-Hennig-Gambit", "MP"}, {"Falkbeer-Gegengambit", "T"},
        {"Islaendisches Gambit", "M"}, {"Pirc: Oesterreichischer Angriff", "M"}, {"Modern: h-Bauernsturm", "M"},
    };

    /**
     * Troll-Eroeffnungen fuer den Ragebait-Taktiker: Bongcloud, Parham-Angriff mit Schaefermatt-Falle,
     * Grob, Angelruten-Falle, Borg. Objektiv schwach bis fragwuerdig, aber maximal nervig - nur gegen
     * Menschen und nur bei einer Staerke, bei der die KI trotzdem klar besser spielt.
     */
    private static final Object[][] TROLL = {
        {"Bongcloud", W, WILD, "e4 e5 Ke2 Nf6 d3 d5 Ke1"},
        {"Bongcloud", W, WILD, "e4 e5 Ke2 Nc6 Ke1"},
        {"Bongcloud", W, WILD, "e4 c5 Ke2 Nc6 Ke1"},
        {"Parham-Angriff", W, WILD, "e4 e5 Qh5 Nc6 Bc4 g6 Qf3 Nf6 Ne2 Bg7 Nbc3"},
        {"Parham-Angriff", W, WILD, "e4 e5 Qh5 Nc6 Bc4 Nf6 Qxf7#"},
        {"Parham-Angriff", W, WILD, "e4 e5 Qh5 Nc6 Bc4 Qe7 Nc3 Nf6 Qe2"},
        {"Parham-Angriff", W, WILD, "e4 e5 Qh5 d6 Bc4 Nf6 Qxf7#"},
        {"Parham-Angriff", W, WILD, "e4 e5 Qh5 Nf6 Qxe5+ Be7 Nc3"},
        {"Parham-Angriff", W, WILD, "e4 e5 Qh5 g6 Qf3 Nf6 Bc4"},
        {"Grob-Angriff", W, WILD, "g4 d5 Bg2 Bxg4 c4 c6 cxd5 cxd5 Qb3"},
        {"Grob-Angriff", W, WILD, "g4 e5 Bg2 d5 c4 dxc4 Bxb7"},
        {"Grob-Angriff", W, WILD, "g4 e5 Bg2 Nc6 c4"},
        {"Bongcloud-Spiegel", B, WILD, "e4 e5 Ke2 Ke7"},
        {"Angelruten-Falle", B, WILD, "e4 e5 Nf3 Nc6 Bb5 Nf6 O-O Ng4 h3 h5 hxg4 hxg4 Ne1 Qh4 f3 g3"},
        {"Angelruten-Falle", B, WILD, "e4 e5 Nf3 Nc6 Bb5 Nf6 O-O Ng4 h3 h5 hxg4 hxg4 Nxe5 Qh4 f3 g3"},
        {"Borg-Verteidigung", B, WILD, "e4 g5 d4 Bg7 Bxg5 c5"},
        {"Borg-Verteidigung", B, WILD, "d4 g5 Bxg5 c5"},
        {"Borg-Verteidigung", B, WILD, "d4 g5 e4 Bg7"},
    };

    /**
     * Stil "Aggressiv" gegen Menschen: Mattfallen je Spielstaerke {Name, Seite, Zuege, minElo, maxElo}.
     * Die Linien laufen nur weiter, solange der Gegner mitspielt; das Matt am Ende wird immer gezogen.
     * Stufe 1 (unter 900): Schaefermatt und Damenausfluege. Stufe 2 (900-1499): billige Fallen.
     */
    private static final Object[][] MATE = {
        // ---------------- Weiss, Stufe 1: Schaefermatt
        {"Schaefermatt", W, "e4 e5 Bc4 Nc6 Qh5 Nf6 Qxf7#", 0, 899},
        {"Schaefermatt", W, "e4 e5 Bc4 Nc6 Qh5 d6 Qxf7#", 0, 899},
        {"Schaefermatt", W, "e4 e5 Bc4 Nc6 Qh5 Nh6 d3", 0, 899},
        {"Schaefermatt", W, "e4 e5 Bc4 Nc6 Qh5 g6 Qf3 Nf6 Ne2", 0, 899},
        {"Schaefermatt", W, "e4 e5 Bc4 Nc6 Qh5 Qe7 Nc3", 0, 899},
        {"Schaefermatt", W, "e4 e5 Bc4 Nc6 Qh5 Qf6 Nf3", 0, 899},
        {"Schaefermatt", W, "e4 e5 Bc4 Bc5 Qh5 Nf6 Qxf7#", 0, 899},
        {"Schaefermatt", W, "e4 e5 Bc4 Bc5 Qh5 Qe7 Nf3", 0, 899},
        {"Schaefermatt", W, "e4 e5 Bc4 Bc5 Qh5 g6 Qf3 Nf6 Ne2", 0, 899},
        {"Damenausflug", W, "e4 e5 Qh5 Nc6 Bc4 Nf6 Qxf7#", 0, 899},
        {"Damenausflug", W, "e4 e5 Qh5 Nc6 Bc4 g6 Qf3 Nf6 Ne2", 0, 899},
        {"Damenausflug", W, "e4 e5 Qh5 d6 Bc4 Nf6 Qxf7#", 0, 899},
        {"Damenausflug", W, "e4 e5 Qh5 Nf6 Qxe5+ Be7 Nc3", 0, 899},
        // ---------------- Weiss, Stufe 1-2: Fallen
        {"Damiano-Falle", W, "e4 e5 Nf3 f6 Nxe5 fxe5 Qh5+ Ke7 Qxe5+ Kf7 Bc4+ d5 Bxd5+ Kg6 h4", 0, 1499},
        {"Damiano-Falle", W, "e4 e5 Nf3 f6 Nxe5 fxe5 Qh5+ g6 Qxe5+ Qe7 Qxh8", 0, 1499},
        {"Damiano-Falle", W, "e4 e5 Nf3 f6 Nxe5 Qe7 Nf3 Qxe4+ Be2", 0, 1499},
        {"Legal-Falle", W, "e4 e5 Nf3 d6 Bc4 Bg4 Nc3 g6 Nxe5 Bxd1 Bxf7+ Ke7 Nd5#", 600, 1499},
        {"Legal-Falle", W, "e4 e5 Nf3 d6 Bc4 Bg4 Nc3 g6 Nxe5 dxe5 Qxg4", 600, 1499},
        {"Legal-Falle", W, "e4 e5 Nf3 d6 Bc4 Bg4 Nc3 Nc6 h3 Bh5 Nxe5 Bxd1 Bxf7+ Ke7 Nd5#", 600, 1499},
        {"Legal-Falle", W, "e4 e5 Nf3 d6 Bc4 Bg4 Nc3 Nc6 h3 Bh5 Nxe5 Nxe5 Qxh5 Nxc4 Qb5+ c6 Qxc4", 600, 1499},
        {"Legal-Falle", W, "e4 e5 Nf3 d6 Bc4 Bg4 Nc3 Nc6 h3 Bh5 Nxe5 dxe5 Qxh5", 600, 1499},
        {"Petroff-Falle", W, "e4 e5 Nf3 Nf6 Nxe5 Nxe4 Qe2 Nf6 Nc6+", 600, 1499},
        {"Petroff-Falle", W, "e4 e5 Nf3 Nf6 Nxe5 Nxe4 Qe2 Qe7 Qxe4 d6 d4", 600, 1499},
        {"Petroff-Falle", W, "e4 e5 Nf3 Nf6 Nxe5 Nxe4 Qe2 d5 d3 Qe7 dxe4", 600, 1499},
        {"Erstickte Matt (Caro-Kann)", W, "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nd7 Qe2 Ngf6 Nd6#", 600, 1599},
        {"Erstickte Matt (Caro-Kann)", W, "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nd7 Qe2 Ndf6 Nxf6+ Nxf6 Nf3", 600, 1599},
        {"Philidor-Falle", W, "e4 e5 Nf3 d6 d4 Nd7 Bc4 Be7 dxe5 dxe5 Qd5", 900, 1599},
        {"Philidor-Falle", W, "e4 e5 Nf3 d6 d4 Nd7 Bc4 Be7 dxe5 Nxe5 Nxe5 dxe5 Qh5", 900, 1599},
        {"Fried Liver", W, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Nxd5 Nxf7 Kxf7 Qf3+ Ke6 Nc3", 600, 1599},
        {"Fried Liver", W, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Na5 Bb5+ c6 dxc6 bxc6 Be2", 600, 1599},
        // ---------------- Schwarz
        {"Blackburne-Shilling-Falle", B, "e4 e5 Nf3 Nc6 Bc4 Nd4 Nxe5 Qg5 Nxf7 Qxg2 Rf1 Qxe4+ Be2 Nf3#", 0, 1499},
        {"Blackburne-Shilling-Falle", B, "e4 e5 Nf3 Nc6 Bc4 Nd4 Nxe5 Qg5 Bxf7+ Kd8 O-O Qxe5", 0, 1499},
        {"Blackburne-Shilling-Falle", B, "e4 e5 Nf3 Nc6 Bc4 Nd4 Nxe5 Qg5 Ng4 d5 Bxd5 Bxg4", 0, 1499},
        {"Blackburne-Shilling-Falle", B, "e4 e5 Nf3 Nc6 Bc4 Nd4 c3 Nxf3+ Qxf3 Nf6", 0, 1499},
        {"Blackburne-Shilling-Falle", B, "e4 e5 Nf3 Nc6 Bc4 Nd4 Nxd4 exd4", 0, 1499},
        {"Englund-Falle", B, "d4 e5 dxe5 Nc6 Nf3 Qe7 Bf4 Qb4+ Bd2 Qxb2 Bc3 Bb4 Qd2 Bxc3 Qxc3 Qc1#", 0, 1499},
        {"Englund-Falle", B, "d4 e5 dxe5 Nc6 Nf3 Qe7 Qd5 f6 exf6 Nxf6 Qb3 d5", 0, 1499},
        {"Englund-Falle", B, "d4 e5 dxe5 Nc6 Nf3 Qe7 Nc3 Nxe5 e4 Nf6", 0, 1499},
        {"Stafford-Falle", B, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 d3 Bc5 Bg5 Nxe4 Bxd8 Bxf2+ Ke2 Bg4#", 600, 1499},
        {"Stafford-Falle", B, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 d3 Bc5 Be2 h5 O-O Ng4", 600, 1499},
        {"Stafford-Falle", B, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 Nc3 Bc5 Bc4 Ng4", 600, 1499},
        {"Angelruten-Falle", B, "e4 e5 Nf3 Nc6 Bb5 Nf6 O-O Ng4 h3 h5 hxg4 hxg4 Ne1 Qh4 f3 g3", 600, 1499},
        {"Angelruten-Falle", B, "e4 e5 Nf3 Nc6 Bb5 Nf6 O-O Ng4 h3 h5 hxg4 hxg4 Nxe5 Qh4 f3 g3", 600, 1499},
        {"Mortimer-Falle", B, "e4 e5 Nf3 Nc6 Bb5 Nf6 d3 Ne7 Nxe5 c6 Ba4 Qa5+", 900, 1599},
        {"Arche-Noah-Falle", B, "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 d6 d4 b5 Bb3 Nxd4 Nxd4 exd4 Qxd4 c5 Qd5 Be6 Qc6+ Bd7 Qd5 c4", 900, 1599},
        {"Lasker-Falle", B, "d4 d5 c4 e5 dxe5 d4 e3 Bb4+ Bd2 dxe3 Bxb4 exf2+ Ke2 fxg1=N+ Ke1 Qh4+", 900, 1599},
        {"Lasker-Falle", B, "d4 d5 c4 e5 dxe5 d4 e3 Bb4+ Bd2 dxe3 Bxb4 exf2+ Ke2 fxg1=N+ Rxg1 Bg4+", 900, 1599},
        {"Lasker-Falle", B, "d4 d5 c4 e5 dxe5 d4 Nf3 Nc6 g3 Bg4", 900, 1599},
        {"Kieninger-Falle", B, "d4 Nf6 c4 e5 dxe5 Ng4 Nf3 Nc6 Bf4 Bb4+ Nbd2 Qe7 a3 Ngxe5 axb4 Nd3#", 900, 1599},
        {"Kieninger-Falle", B, "d4 Nf6 c4 e5 dxe5 Ng4 Bf4 Nc6 Nf3 Bb4+ Nbd2 Qe7 a3 Ngxe5 axb4 Nd3#", 900, 1599},
        {"Kieninger-Falle", B, "d4 Nf6 c4 e5 dxe5 Ng4 e4 Nxe5 f4 Nec6", 900, 1599},
        {"Elefanten-Falle", B, "d4 d5 c4 e6 Nc3 Nf6 Bg5 Nbd7 cxd5 exd5 Nxd5 Nxd5 Bxd8 Bb4+ Qd2 Bxd2+ Kxd2 Kxd8", 900, 1599},
        {"Sibirische Falle", B, "e4 c5 d4 cxd4 c3 dxc3 Nxc3 Nc6 Nf3 e6 Bc4 Qc7 O-O Nf6 Qe2 Ng4 h3 Nd4 Nxd4 Qh2#", 900, 1599},
    };

    /** Klassische Fallen-Eroeffnungen, die der Ragebait-Taktiker zusaetzlich spielt. */
    private static final java.util.Set<String> TRAPS = new java.util.HashSet<String>(java.util.Arrays.asList(
            "Stafford-Gambit", "Englund-Gambit", "Blackburne-Shilling-Gambit", "Fried Liver", "Lettisches Gambit"));

    /** Kuerzel -> Stile (siehe GAMBIT). */
    static void addStyles(java.util.Set<PlayStyle> out, String tags) {
        for (char ch : tags.toCharArray()) {
            switch (ch) {
                case 'A': out.add(PlayStyle.AGGRESSIVE); break;
                case 'C': out.add(PlayStyle.GAMBIT_CHAOS); break;
                case 'T': out.add(PlayStyle.TACTICIAN); break;
                case 'P': out.add(PlayStyle.POSITIONAL); break;
                case 'M': out.add(PlayStyle.MIDDLEGAME); break;
                case 'O': out.add(PlayStyle.OPENING_EXPERT); break;
                case 'B': out.add(PlayStyle.BEGINNER_GAMBITS); break;
                case 'D': out.add(PlayStyle.DEFENSIVE); break;
                case 'E': out.add(PlayStyle.ENDGAME); break;
                default: break;
            }
        }
    }

    private static java.util.List<Line> lines;

    static synchronized java.util.List<Line> lines() {
        if (lines == null) {
            java.util.List<Line> result = new java.util.ArrayList<Line>();
            java.util.List<Object[]> all = new java.util.ArrayList<Object[]>();
            for (Object[] raw : RAW) all.add(new Object[]{raw[0], raw[1], raw[2], raw[3], Family.ALIEN, ""});
            for (Object[] raw : CLASSIC) all.add(new Object[]{raw[0], raw[1], raw[2], raw[3], Family.CLASSIC, ""});
            for (Object[] raw : GAMBIT) all.add(new Object[]{raw[0], raw[1], raw[2], raw[3], Family.GAMBIT, raw[4]});
            for (Object[] raw : TROLL) all.add(new Object[]{raw[0], raw[1], raw[2], raw[3], Family.TROLL, ""});
            for (Object[] raw : MATE) all.add(new Object[]{raw[0], raw[1], WILD, raw[2], Family.MATE, "", raw[3], raw[4]});
            for (Object[] raw : all) {
                Line line = new Line((String) raw[0], (Side) raw[1], (Soundness) raw[2], (String) raw[3], (Family) raw[4], (String) raw[5]);
                if (raw.length > 6) { line.minElo = (Integer) raw[6]; line.maxElo = (Integer) raw[7]; }
                GameState state = GameState.initial();
                for (String token : line.san.trim().split("\\s+")) {
                    Move move = San.parse(state, token);
                    if (move == null) { line.error = "Illegaler Zug '" + token + "'"; break; }
                    line.uci.add(move.toUci());
                    state.makeMove(move);
                }
                result.add(line);
            }
            lines = result;
        }
        return lines;
    }

    /** Alle Gambit-Namen fuer die Auswahl "Bevorzugtes Gambit". */
    static java.util.List<String> names(Side side) {
        java.util.List<String> names = new java.util.ArrayList<String>();
        for (Line l : lines()) if (l.error == null && l.family != Family.MATE && (side == null || l.side == side) && !names.contains(l.name)) names.add(l.name);
        return names;
    }

    /** Alle Buchzuege in dieser Stellung, die zum Stil und Gegner passen. */
    static java.util.List<Choice> candidates(GameState state, Side engineSide, PlayStyle style, OpponentType opponent) {
        return candidates(state, engineSide, style, opponent, "");
    }

    /**
     * Wie oben; zusaetzlich zaehlt die bevorzugte Linie ('preferred') auch dann, wenn sie aus der
     * anderen Familie stammt (z.B. Stafford-Gambit im Stil "Aggressiv").
     */
    static java.util.List<Choice> candidates(GameState state, Side engineSide, PlayStyle style, OpponentType opponent, String preferred) {
        java.util.List<Choice> out = new java.util.ArrayList<Choice>();
        if (!state.isFromInitialPosition() || state.getTurn() != engineSide) return out;
        if (style == PlayStyle.SOLID) return out;
        java.util.List<String> history = state.getMoveHistory();
        for (Line l : lines()) {
            if (l.error != null || l.side != engineSide || l.family == Family.TROLL || l.family == Family.THEORY || l.family == Family.MATE) continue;
            if (!l.styles.contains(style) && (preferred == null || !l.name.equals(preferred))) continue;
            if (l.refutation && history.size() < 2) continue;      // erst reagieren, wenn der Gegner gezogen hat
            if (l.soundness == Soundness.WILD && opponent == OpponentType.ENGINE) continue;
            if (history.size() >= l.uci.size()) continue;
            boolean match = true;
            for (int i = 0; i < history.size() && match; i++) match = history.get(i).equals(l.uci.get(i));
            if (match) out.add(new Choice(l.uci.get(history.size()), l));
        }
        return out;
    }

    /** Waehlt zufaellig (gewichtet) einen Buchzug, oder null, wenn die Stellung nicht im Buch ist. */
    static Choice choose(GameState state, Side engineSide, PlayStyle style, OpponentType opponent,
                         String preferred, java.util.Random random) {
        if (style == PlayStyle.TACTICIAN && opponent == OpponentType.HUMAN) {
            Choice troll = chooseTroll(state, engineSide, preferred, random);
            if (troll != null) return troll;
        }
        java.util.List<Choice> candidates = candidates(state, engineSide, style, opponent, preferred);
        if (style.book == PlayStyle.Book.THEORY) {
            // Theorie-Stile mischen ihre Gambits (und Widerlegungen) unter die Hauptvarianten:
            // laeuft die Partie schon in einer Gambit-Linie, bleibt sie meist dort.
            Choice theory = chooseTheory(state, engineSide, style, random);
            if (candidates.isEmpty()) return theory;
            boolean preferredHere = false;
            for (Choice c : candidates) if (preferred != null && !preferred.isEmpty() && c.line.name.equals(preferred)) preferredHere = true;
            boolean onLine = state.getMoveHistory().size() >= 2;
            double rate = preferredHere ? 1.0 : onLine ? 0.85 : gambitRate(style);
            if (theory != null && random.nextDouble() >= rate) return theory;
        }
        if (candidates.isEmpty()) return null;
        double total = 0;
        double[] weights = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            Line l = candidates.get(i).line;
            double w = 1.0;
            if (style == PlayStyle.AGGRESSIVE && l.soundness == Soundness.WILD) w = 0.35;
            if (style == PlayStyle.GAMBIT_CHAOS && l.soundness == Soundness.WILD) w = 2.0;
            // Neue Gambit-Sammlung: im Aggressiv-Stil etwas oefter als die exotischen Alien-Linien
            if (style == PlayStyle.AGGRESSIVE && l.family == Family.GAMBIT) w *= 1.5;
            if (preferred != null && !preferred.isEmpty() && l.name.equals(preferred)) w *= 60;
            // 1.b4 nur gelegentlich als Ueberraschung
            if (state.getMoveHistory().isEmpty() && candidates.get(i).uci.equals("b2b4")) w *= 0.25;
            weights[i] = w;
            total += w;
        }
        double pick = random.nextDouble() * total;
        for (int i = 0; i < candidates.size(); i++) {
            pick -= weights[i];
            if (pick <= 0) return candidates.get(i);
        }
        return candidates.get(candidates.size() - 1);
    }


    /** Ragebait: Troll-Eroeffnungen und klassische Fallen, solange die Partie einer davon folgt. */
    static Choice chooseTroll(GameState state, Side engineSide, String preferred, java.util.Random random) {
        if (!state.isFromInitialPosition() || state.getTurn() != engineSide) return null;
        java.util.List<String> history = state.getMoveHistory();
        java.util.List<Choice> out = new java.util.ArrayList<Choice>();
        for (Line l : lines()) {
            if (l.error != null || l.side != engineSide || history.size() >= l.uci.size()) continue;
            if (l.family != Family.TROLL && !(l.family == Family.CLASSIC && TRAPS.contains(l.name))) continue;
            boolean match = true;
            for (int i = 0; i < history.size() && match; i++) match = history.get(i).equals(l.uci.get(i));
            if (match) out.add(new Choice(l.uci.get(history.size()), l));
        }
        if (out.isEmpty()) return null;
        double total = 0;
        double[] w = new double[out.size()];
        for (int i = 0; i < out.size(); i++) {
            Choice c = out.get(i);
            w[i] = 1.0;
            if (preferred != null && !preferred.isEmpty() && c.line.name.equals(preferred)) w[i] *= 60;
            // Ein Matt im Buch (Schaefermatt, Englund-Falle ...) wird immer gespielt
            if (c.line.san.endsWith("#") && history.size() == c.line.uci.size() - 1) w[i] *= 10000;
            total += w[i];
        }
        double pick = random.nextDouble() * total;
        for (int i = 0; i < out.size(); i++) { pick -= w[i]; if (pick <= 0) return out.get(i); }
        return out.get(out.size() - 1);
    }

    /**
     * "Aggressiv" gegen Menschen: Mattfallen passend zur Spielstaerke, solange die Partie einer davon folgt.
     * Ein Matt im Buch wird immer gezogen.
     */
    static Choice chooseMateTrap(GameState state, Side engineSide, int elo, java.util.Random random) {
        if (!state.isFromInitialPosition() || state.getTurn() != engineSide) return null;
        java.util.List<String> history = state.getMoveHistory();
        java.util.List<Choice> out = new java.util.ArrayList<Choice>();
        for (Line l : lines()) {
            if (l.family != Family.MATE || l.error != null || l.side != engineSide || history.size() >= l.uci.size()) continue;
            if (elo < l.minElo || elo > l.maxElo) continue;
            boolean match = true;
            for (int i = 0; i < history.size() && match; i++) match = history.get(i).equals(l.uci.get(i));
            if (match) out.add(new Choice(l.uci.get(history.size()), l));
        }
        if (out.isEmpty()) return null;
        double total = 0;
        double[] w = new double[out.size()];
        for (int i = 0; i < out.size(); i++) {
            Choice c = out.get(i);
            w[i] = 1.0;
            if (c.line.san.endsWith("#")) w[i] *= 3;                                   // Mattlinien bevorzugt
            if (c.line.san.endsWith("#") && history.size() == c.line.uci.size() - 1) w[i] *= 10000;
            total += w[i];
        }
        double pick = random.nextDouble() * total;
        for (int i = 0; i < out.size(); i++) { pick -= w[i]; if (pick <= 0) return out.get(i); }
        return out.get(out.size() - 1);
    }

    // ====================================================================== Theorie-Repertoires

    /** Wie oft ein Theorie-Stil zu Beginn eine seiner Gambit-Linien statt der Hauptvariante waehlt. */
    static double gambitRate(PlayStyle style) {
        switch (style) {
            case TACTICIAN: return 0.6;
            case MIDDLEGAME: return 0.4;
            case OPENING_EXPERT: return 0.3;
            case POSITIONAL: return 0.3;
            case DEFENSIVE: case ENDGAME: return 0.9;   // Widerlegungen nur, wenn der Gegner ein Gambit spielt
            default: return 0.5;
        }
    }

    /** Lieblingslinien je Stil (Teilstrings von "Gruppe: Name" aus OpeningTheory). */
    static String[] repertoire(PlayStyle style) {
        switch (style) {
            case DEFENSIVE: return new String[]{"Caro-Kann: Hauptvariante", "Slawische", "Berliner", "Petroff", "Londoner",
                    "Abgelehntes", "Damenindisch", "Philidor", "Meraner", "Spanisch: Abtausch"};
            case POSITIONAL: return new String[]{"Katalanisch", "Geschlossene Variante", "Englisch", "Reti", "Damenindisch",
                    "Nimzoindisch", "Abgelehntes", "Caro-Kann: Hauptvariante", "Pianissimo", "Rossolimo", "Meraner", "Tarrasch"};
            case TACTICIAN: return new String[]{"Schottische", "Wiener", "Koenigsgambit", "Evans", "Najdorf", "Drachen",
                    "Zweispringer", "Benoni", "Wolga", "Smith-Morra", "Giuoco Piano", "Aljechin", "Pirc", "Winawer"};
            case MIDDLEGAME: return new String[]{"Koenigsindisch", "Gruenfeld", "Najdorf", "Sweschnikow", "Taimanow",
                    "Geschlossene Variante", "Leningrader", "Katalanisch", "Moderne", "Winawer", "Pianissimo"};
            case ENDGAME: return new String[]{"Abtauschvariante", "Berliner", "Petroff", "Slawische", "Vierspringer",
                    "Abgelehntes", "Londoner", "Caro-Kann: Hauptvariante", "Alapin", "Skandinavisch", "Angenommenes"};
            default: return new String[0];
        }
    }

    /** Ist die Theorie-Linie Teil des Repertoires dieses Stils? */
    static boolean inRepertoire(PlayStyle style, OpeningTheory.Line l) {
        for (String key : repertoire(style)) if (l.id().contains(key)) return true;
        return false;
    }

    /**
     * Theorie-Buch fuer die neuen Stile: folgt jeder passenden Hauptvariante aus OpeningTheory und
     * bevorzugt an Verzweigungen das Repertoire des Stils. Theorie ist korrekt, also auch gegen Engines.
     */
    static Choice chooseTheory(GameState state, Side engineSide, PlayStyle style, java.util.Random random) {
        if (!state.isFromInitialPosition() || state.getTurn() != engineSide) return null;
        java.util.List<String> history = state.getMoveHistory();
        java.util.List<OpeningTheory.Line> lines = new java.util.ArrayList<OpeningTheory.Line>();
        for (OpeningTheory.Line l : OpeningTheory.continuations(history)) if (!l.gambitBook) lines.add(l);
        if (lines.isEmpty()) return null;
        double[] weights = new double[lines.size()];
        double total = 0;
        for (int i = 0; i < lines.size(); i++) {
            OpeningTheory.Line l = lines.get(i);
            double w = style == PlayStyle.OPENING_EXPERT ? 1.0 + l.uci.size() / 10.0 : inRepertoire(style, l) ? 10.0 : 0.3;
            weights[i] = w; total += w;
        }
        double pick = random.nextDouble() * total;
        OpeningTheory.Line chosen = lines.get(lines.size() - 1);
        for (int i = 0; i < lines.size(); i++) { pick -= weights[i]; if (pick <= 0) { chosen = lines.get(i); break; } }
        Line wrapper = new Line(chosen.id(), engineSide, Soundness.SHARP, chosen.san, Family.THEORY);
        return new Choice(chosen.uci.get(history.size()), wrapper);
    }

    /** Name der Eroeffnung, falls die bisherigen Zuege einer Buchlinie folgen (fuer Anzeige/PGN). */
    static String identify(GameState state) {
        if (!state.isFromInitialPosition()) return "";
        java.util.List<String> history = state.getMoveHistory();
        String best = ""; int bestLen = 0;
        for (Line l : lines()) {
            if (l.error != null) continue;
            int n = 0;
            while (n < history.size() && n < l.uci.size() && history.get(n).equals(l.uci.get(n))) n++;
            // Mindestens 4 Halbzuege gemeinsam (sonst ist z.B. 1.e4 e5 noch kein Gambit)
            if (n >= Math.min(4, l.uci.size()) && n > bestLen) { best = l.name; bestLen = n; }
        }
        return best;
    }
}
