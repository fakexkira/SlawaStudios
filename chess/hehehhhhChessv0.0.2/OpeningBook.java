/**
 * Eroeffnungsbuch mit seltenen, aggressiven Gambits im Stil des Alien-Gambits:
 * fruehe Opfer, Fallen und Koenigsangriffe statt Hauptvarianten.
 *
 * Bewusst KEINE Standard-Gambits (Koenigsgambit, Evans, Stafford, Englund, Smith-Morra, ...).
 *
 * WILD  = objektiv fragwuerdig, aber gegen Menschen sehr gefaehrlich. Nur gegen Menschen.
 * SHARP = scharf und spielbar, auch gegen starke Engines vertretbar.
 *
 * Jede Linie wird beim Start gegen die Zuggenerierung geprueft (siehe ChessTests).
 */
final class OpeningBook {
    enum Soundness { SHARP, WILD }
    /** ALIEN = seltene Gambits (Aggressiv, Gambit-Chaos), CLASSIC = bekannte Anfaenger-Gambits und Fallen. */
    enum Family { ALIEN, CLASSIC, TROLL }

    static final class Line {
        final String name;
        final Side side;          // fuer welche Farbe die Linie gedacht ist
        final Soundness soundness;
        final String san;
        final Family family;
        final java.util.List<String> uci = new java.util.ArrayList<String>();
        String error;             // != null, wenn die Linie nicht legal ist

        Line(String name, Side side, Soundness soundness, String san, Family family) {
            this.name = name; this.side = side; this.soundness = soundness; this.san = san; this.family = family;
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
        {"Alien-Gambit", W, WILD, "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Nf6 Ng5 h6 Nxf7 Kxf7 Bc4+ Be6 Bxe6+ Kxe6 Qe2+ Kf7 Nf3"},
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
        {"Jerome-Gambit", W, WILD, "e4 e5 Nf3 Nc6 Bc4 Bc5 Bxf7+ Kxf7 Nxe5+ Nxe5 d4 Bxd4 Qxd4 d6 f4"},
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
        {"Blackmar-Diemer-Gambit", W, WILD, "d4 d5 e4 dxe4 Nc3 Nf6 f3 exf3 Nxf3 e6 Bg5 Be7 Bd3 h6 Bxf6 Bxf6 O-O"},
        {"Blackmar-Diemer-Gambit", W, WILD, "d4 d5 e4 dxe4 Nc3 Nf6 f3 exf3 Nxf3 Bg4 h3 Bxf3 Qxf3 c6 Be3"},
        {"Staunton-Gambit", W, WILD, "d4 f5 e4 fxe4 Nc3 Nf6 Bg5 Nc6 d5 Ne5 Qd4"},
        {"Staunton-Gambit", W, WILD, "d4 f5 e4 fxe4 Nc3 Nf6 f3 exf3 Nxf3"},

        // ======================= Schwarz =======================
        {"Stafford-Gambit", B, WILD, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 d3 Bc5 Bg5 Nxe4 Bxd8 Bxf2+ Ke2 Bg4#"},
        {"Stafford-Gambit", B, WILD, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 d3 Bc5 Be2 h5 O-O Ng4"},
        {"Stafford-Gambit", B, WILD, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 e5 Ne4 d3 Bc5"},
        {"Stafford-Gambit", B, WILD, "e4 e5 Nf3 Nf6 Nxe5 Nc6 Nxc6 dxc6 Nc3 Bc5 Bc4 Ng4"},
        {"Blackburne-Shilling-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nd4 Nxe5 Qg5 Nxf7 Qxg2 Rf1 Qxe4+ Be2 Nf3#"},
        {"Blackburne-Shilling-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nd4 Nxd4 exd4 O-O Bc5"},
        {"Blackburne-Shilling-Gambit", B, WILD, "e4 e5 Nf3 Nc6 Bc4 Nd4 c3 Nxf3+ Qxf3 Nf6"},
        {"Lettisches Gambit", B, WILD, "e4 e5 Nf3 f5 Nxe5 Qf6 d4 d6 Nc4 fxe4 Nc3 Qg6"},
        {"Zweispringerspiel", B, SHARP, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Na5 Bb5+ c6 dxc6 bxc6 Be2 h6 Nf3 e4 Ne5 Bd6"},
        {"Zweispringerspiel", B, SHARP, "e4 e5 Nf3 Nc6 Bc4 Nf6 d3 Bc5 O-O d6 c3 O-O"},
        {"Koenigsgambit angenommen", B, SHARP, "e4 e5 f4 exf4 Nf3 g5 h4 g4 Ne5 Nf6 Bc4 d5 exd5 Bd6"},
        {"Daenisch abgelehnt", B, SHARP, "e4 e5 d4 exd4 c3 d5 exd5 Qxd5 cxd4 Nc6 Nf3 Bg4"},
        {"Englund-Gambit", B, WILD, "d4 e5 dxe5 Nc6 Nf3 Qe7 Bf4 Qb4+ Bd2 Qxb2 Bc3 Bb4 Qd2 Bxc3 Qxc3 Qc1#"},
        {"Englund-Gambit", B, WILD, "d4 e5 dxe5 Nc6 Nf3 Qe7 Qd5 f6 exf6 Nxf6"},
        {"Albin-Gegengambit", B, SHARP, "d4 d5 c4 e5 dxe5 d4 e3 Bb4+ Bd2 dxe3 Bxb4 exf2+ Ke2 fxg1=N+"},
        {"Albin-Gegengambit", B, SHARP, "d4 d5 c4 e5 dxe5 d4 Nf3 Nc6 g3 Be6 Nbd2 Qd7"},
        {"Budapester Gambit", B, SHARP, "d4 Nf6 c4 e5 dxe5 Ng4 Bf4 Nc6 Nf3 Bb4+ Nbd2 Qe7 e3 Ngxe5 Nxe5 Nxe5 Be2 O-O O-O"},
        {"Benko-Gambit", B, SHARP, "d4 Nf6 c4 c5 d5 b5 cxb5 a6 bxa6 Bxa6 Nc3 d6 e4 Bxf1 Kxf1 g6"},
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

    /** Klassische Fallen-Eroeffnungen, die der Ragebait-Taktiker zusaetzlich spielt. */
    private static final java.util.Set<String> TRAPS = new java.util.HashSet<String>(java.util.Arrays.asList(
            "Stafford-Gambit", "Englund-Gambit", "Blackburne-Shilling-Gambit", "Fried Liver", "Lettisches Gambit"));

    private static java.util.List<Line> lines;

    static synchronized java.util.List<Line> lines() {
        if (lines == null) {
            java.util.List<Line> result = new java.util.ArrayList<Line>();
            java.util.List<Object[]> all = new java.util.ArrayList<Object[]>();
            for (Object[] raw : RAW) all.add(new Object[]{raw[0], raw[1], raw[2], raw[3], Family.ALIEN});
            for (Object[] raw : CLASSIC) all.add(new Object[]{raw[0], raw[1], raw[2], raw[3], Family.CLASSIC});
            for (Object[] raw : TROLL) all.add(new Object[]{raw[0], raw[1], raw[2], raw[3], Family.TROLL});
            for (Object[] raw : all) {
                Line line = new Line((String) raw[0], (Side) raw[1], (Soundness) raw[2], (String) raw[3], (Family) raw[4]);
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
        for (Line l : lines()) if (l.error == null && (side == null || l.side == side) && !names.contains(l.name)) names.add(l.name);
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
        if (style.book != PlayStyle.Book.ALIEN && style.book != PlayStyle.Book.CLASSIC) return out;
        Family family = style.book == PlayStyle.Book.CLASSIC ? Family.CLASSIC : Family.ALIEN;
        java.util.List<String> history = state.getMoveHistory();
        for (Line l : lines()) {
            if (l.error != null || l.side != engineSide) continue;
            if (l.family != family && (preferred == null || !l.name.equals(preferred))) continue;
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
        if (style.book == PlayStyle.Book.THEORY) return chooseTheory(state, engineSide, style, random);
        java.util.List<Choice> candidates = candidates(state, engineSide, style, opponent, preferred);
        if (candidates.isEmpty()) return null;
        double total = 0;
        double[] weights = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            Line l = candidates.get(i).line;
            double w = 1.0;
            if (style == PlayStyle.AGGRESSIVE && l.soundness == Soundness.WILD) w = 0.35;
            if (style == PlayStyle.GAMBIT_CHAOS && l.soundness == Soundness.WILD) w = 2.0;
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

    // ====================================================================== Theorie-Repertoires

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
        Line wrapper = new Line(chosen.id(), engineSide, Soundness.SHARP, chosen.san, Family.CLASSIC);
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
