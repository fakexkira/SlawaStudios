/**
 * "Automatisch": liest die Zuege des Gegners und waehlt daraus den passenden Spielstil.
 *
 * Gemessen wird jeder Zug des Menschen mit denselben Merkmalen wie im StyleScorer
 * (Schachs, Opfer, Koenigsangriff, Rueckzuege, Abtausch ...) und - wenn Stockfish laeuft -
 * wie viele Centipawns der Zug gegenueber der Erwartung gekostet hat.
 *
 *  - Gegner patzt oft            -> Taktiker (Fallen, Ragebait, bestrafen)
 *  - Gegner tauscht gern         -> Endspiel-Spezialist
 *  - Gegner greift wild an       -> Verteidiger (abfangen, tauschen, kontern)
 *  - Gegner spielt passiv        -> Aggressiv (volle Staerke) bzw. Mittelspiel-Kaempfer
 *  - Gegner spielt sehr genau    -> reine Engine
 *  - sonst                       -> Positionsspieler
 *  - im Endspiel                 -> Endspiel-Spezialist
 */
final class OpponentProfiler {
    private OpponentProfiler() {}

    /** Gesammelte Werte ueber die Zuege des Gegners. */
    static final class Profile {
        int moves;                 // ausgewertete Gegnerzuege
        double aggression;         // Schachs, Opfer, Koenigsangriff, fruehe Dame, Bauernsturm (je Zug)
        double passivity;          // Rueckzuege und ruhige Zuege ohne Ziel (je Zug)
        double trades;             // Abtausch-Neigung (je Zug)
        int measured;              // Zuege mit Engine-Bewertung
        double avgLoss;            // durchschnittlicher Verlust in Centipawns
        int blunders;              // Zuege mit >= 200 cp Verlust
        boolean endgame;           // aktuelle Stellung ist ein Endspiel

        @Override public String toString() {
            return String.format(java.util.Locale.ROOT, "n=%d A=%.2f P=%.2f T=%.2f m=%d loss=%.0f bl=%d end=%s",
                    moves, aggression, passivity, trades, measured, avgLoss, blunders, endgame);
        }
    }

    /** Ergebnis: gewaehlter Stil und kurze Begruendung fuer die Anzeige. */
    static final class Pick {
        final PlayStyle style;
        final String reason;
        Pick(PlayStyle style, String reason) { this.style = style; this.reason = reason; }
    }

    /** Mindestzahl an Gegnerzuegen, bevor sich der Stil festlegt. */
    static final int MIN_MOVES = 4;

    static Profile profile(GameState state, Side bot, java.util.Map<Integer, Integer> lossByPly) {
        Profile p = new Profile();
        Side human = bot.opposite();
        java.util.List<String> history = state.getMoveHistory();
        GameState g;
        try {
            g = state.isFromInitialPosition() ? GameState.initial() : Fen.decode(state.getStartFen());
        } catch (Exception ex) {
            g = null;
        }
        double weightSum = 0, a = 0, pas = 0, tr = 0;
        if (g != null) {
            int humanIndex = 0, humanCount = 0;
            for (int i = 0; i < history.size(); i++) if ((g.getTurn() == human) == (i % 2 == 0)) humanCount++;
            for (String uci : history) {
                Move m = Move.fromUci(uci, g);
                if (m == null) break;
                if (g.getTurn() == human) {
                    StyleScorer.Features f = StyleScorer.features(g, m);
                    humanIndex++;
                    // juengere Zuege zaehlen staerker
                    double w = humanIndex > humanCount - 8 ? 1.5 : 1.0;
                    double agg = 0;
                    if (f.check) agg += 2;
                    if (f.sacrificeCp >= 100) agg += f.sacrificeCp >= 300 ? 4 : 2.5;
                    if (f.earlyQueen) agg += 2;
                    agg += f.kingAttack / 12.0;
                    if (f.spaceGain && !f.endgame) agg += 0.6;
                    if (f.weakensKing) agg += 0.8;
                    // Bauernsturm am Koenigsfluegel (g/h-Bauer auf die 4. Reihe und weiter)
                    if (!f.endgame && !f.capture && g.get(m.fromRow, m.fromCol).getType() == PieceType.PAWN
                            && (m.toCol == 6 || m.toCol == 7) && (human == Side.WHITE ? 7 - m.toRow : m.toRow) >= 3) agg += 1.0;
                    double ps = 0;
                    if (f.retreat) ps += 1.5;
                    boolean quiet = !f.check && !f.capture && f.kingAttack == 0 && !f.spaceGain && f.center == 0
                            && f.development == 0 && !f.castle && f.passedRank == 0;
                    if (quiet) ps += 1;
                    if (f.defended > 0) ps += 0.5;
                    // Tauschfreude: schlaegt Figuren (Dame doppelt), egal ob Abtausch oder Rueckschlag
                    Piece victim = g.get(m.toRow, m.toCol);
                    double t = victim == null || victim.getType() == PieceType.PAWN ? 0
                            : victim.getType() == PieceType.QUEEN ? 2 : 1;
                    a += w * agg; pas += w * ps; tr += w * t; weightSum += w;
                    p.moves++;
                }
                g.makeMove(m);
            }
        }
        if (weightSum > 0) { p.aggression = a / weightSum; p.passivity = pas / weightSum; p.trades = tr / weightSum; }

        // Engine-Verluste der Gegnerzuege
        double sum = 0;
        if (lossByPly != null) {
            for (java.util.Map.Entry<Integer, Integer> e : lossByPly.entrySet()) {
                if (e.getKey() >= history.size()) continue;      // nach Zuruecknahme ungueltig
                int loss = Math.max(0, Math.min(400, e.getValue()));
                sum += loss;
                p.measured++;
                if (loss >= 200) p.blunders++;
            }
        }
        if (p.measured > 0) p.avgLoss = sum / p.measured;
        p.endgame = endgame(state);
        return p;
    }

    static Pick pick(Profile p, boolean fullStrength) {
        if (p.endgame) return new Pick(PlayStyle.ENDGAME, "Endspiel erreicht - jetzt zaehlt Technik.");
        if (p.moves < MIN_MOVES) return new Pick(PlayStyle.SOLID, "Ich schaue mir erst an, wie du spielst ...");
        if (p.measured >= 3 && (p.avgLoss >= 80 || (p.blunders >= 2 && p.blunders * 5 >= p.measured)))
            return new Pick(PlayStyle.TACTICIAN, "Du patzt - Zeit fuer Fallen und Ragebait.");
        if (p.trades >= 0.3) return new Pick(PlayStyle.ENDGAME, "Du tauschst gern - ab ins Endspiel.");
        if (p.aggression >= 0.55) return new Pick(PlayStyle.DEFENSIVE, "Du greifst wild an - ich mauere und kontere.");
        if (p.passivity >= 0.65)
            return fullStrength ? new Pick(PlayStyle.AGGRESSIVE, "Du spielst passiv - ich reisse die Stellung auf.")
                    : new Pick(PlayStyle.MIDDLEGAME, "Du spielst passiv - ich mache Druck im Mittelspiel.");
        if (p.measured >= 5 && p.avgLoss <= 25) return new Pick(PlayStyle.SOLID, "Du spielst genau - volle Engine-Kraft.");
        return new Pick(PlayStyle.POSITIONAL, "Ruhiges Spiel - ich sammle kleine Vorteile.");
    }

    private static boolean endgame(GameState s) {
        int material = 0, queens = 0;
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p == null || p.getType() == PieceType.PAWN || p.getType() == PieceType.KING) continue;
            material += AggressionScorer.value(p.getType());
            if (p.getType() == PieceType.QUEEN) queens++;
        }
        return material <= 2600 || (queens == 0 && material <= 3300);
    }
}
