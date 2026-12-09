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

    static final class Line {
        final String name;
        final Side side;          // fuer welche Farbe die Linie gedacht ist
        final Soundness soundness;
        final String san;
        final java.util.List<String> uci = new java.util.ArrayList<String>();
        String error;             // != null, wenn die Linie nicht legal ist

        Line(String name, Side side, Soundness soundness, String san) {
            this.name = name; this.side = side; this.soundness = soundness; this.san = san;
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

    private static java.util.List<Line> lines;

    static synchronized java.util.List<Line> lines() {
        if (lines == null) {
            java.util.List<Line> result = new java.util.ArrayList<Line>();
            for (Object[] raw : RAW) {
                Line line = new Line((String) raw[0], (Side) raw[1], (Soundness) raw[2], (String) raw[3]);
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
        java.util.List<Choice> out = new java.util.ArrayList<Choice>();
        if (!state.isFromInitialPosition() || state.getTurn() != engineSide || style == PlayStyle.SOLID) return out;
        java.util.List<String> history = state.getMoveHistory();
        for (Line l : lines()) {
            if (l.error != null || l.side != engineSide) continue;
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
        java.util.List<Choice> candidates = candidates(state, engineSide, style, opponent);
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
