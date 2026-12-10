/**
 * Der Coach: erklaert Zuege in Worten - fuer die Partieanalyse, den Live-Coach beim Spielen,
 * das Eroeffnungstraining und die Puzzles.
 *
 * Die Saetze werden aus Engine-Daten (beste Variante, Widerlegung, Bewertung) und erkannten
 * Mustern (haengende Figuren, Gabeln, Fesselungen, Entwicklung, Rochade, Zentrum) gebaut.
 * Alles offline und sofort.
 */
final class Coach {
    private Coach() {}

    /** Fuellt headline und text eines bewerteten Zuges. */
    static void explain(Review.PlyInfo p) {
        p.headline = p.san + " ist " + article(p.kind) + p.kind.label;
        if (p.kind == Review.Kind.BEST) p.headline = p.san + " ist der beste Zug";
        if (p.kind == Review.Kind.BOOK) p.headline = p.san + " ist ein Theoriezug";
        if (p.kind == Review.Kind.FORCED) p.headline = p.san + " war erzwungen";
        if (p.kind == Review.Kind.BRILLIANT) p.headline = p.san + " ist brillant!!";
        if (p.kind == Review.Kind.GREAT) p.headline = p.san + " ist ein starker Zug!";
        if (p.kind == Review.Kind.MISS) p.headline = p.san + ": Chance verpasst";
        if (p.kind == Review.Kind.EXCELLENT) p.headline = p.san + " ist exzellent";
        if (p.kind == Review.Kind.GOOD) p.headline = p.san + " ist gut";

        StringBuilder t = new StringBuilder();
        switch (p.kind) {
            case BRILLIANT: {
                Tactics.LineOutcome o = Tactics.playLine(p.after, p.refutationPv, 8);
                t.append("Ein starkes Opfer: Material wird bewusst hergegeben. ");
                if (o.mate) t.append("Wer es annimmt, wird mattgesetzt. ");
                else t.append("Die Initiative und der Angriff sind mehr wert als das Material. ");
                break;
            }
            case GREAT:
                t.append("Der einzige Zug, der ").append(Analyzer.winChance(p.playedValue) > 0.6 ? "den Vorteil behaelt" : "die Stellung haelt")
                 .append(" - fast alle anderen Zuege waeren deutlich schlechter gewesen. ");
                appendFeatures(t, p.before, p.move, true);
                break;
            case BEST: case EXCELLENT: case GOOD: {
                int len = t.length();
                appendFeatures(t, p.before, p.move, true);
                if (t.length() == len && p.kind == Review.Kind.BEST) t.append("Genau der Zug, den auch die Engine waehlt. ");
                if (p.kind != Review.Kind.BEST && !p.bestSan.isEmpty() && !p.bestSan.equals(p.san)) {
                    t.append("Noch etwas genauer war ").append(p.bestSan);
                    String why = bestReason(p.before, p.bestPv);
                    t.append(why.isEmpty() ? ". " : ": " + why + ". ");
                }
                break;
            }
            case BOOK: {
                String name = OpeningTheory.identify(p.after);
                t.append(name.isEmpty() ? "Ein bekannter Eroeffnungszug. " : "Theorie der Eroeffnung \"" + name + "\". ");
                appendFeatures(t, p.before, p.move, false);
                break;
            }
            case FORCED:
                t.append("Es gab nur diesen einen legalen Zug. ");
                break;
            default: {
                String why = whyBad(p);
                boolean tactical = !why.isEmpty() && !why.startsWith("Damit verschlechtert");
                if (!why.isEmpty()) t.append(why).append(' ');
                if (p.kind == Review.Kind.MISS) t.append("Der Gegner hatte gerade einen Fehler gemacht - den galt es zu bestrafen. ");
                if (!p.bestSan.isEmpty()) {
                    t.append("Besser war ").append(p.bestSan);
                    String reason = bestReason(p.before, p.bestPv);
                    t.append(reason.isEmpty() ? ". " : ": " + reason + ". ");
                }
                String tip = tactical || p.before.get(p.move.toRow, p.move.toCol) != null ? "" : principleTip(p.before, p.move);
                if (!tip.isEmpty()) t.append(tip).append(' ');
            }
        }
        t.append("(Bewertung ").append(Analyzer.format(p.whiteAfter)).append(")");
        p.text = t.toString().trim();
    }

    private static String article(Review.Kind k) {
        switch (k) {
            case INACCURACY: return "eine ";
            case BLUNDER: case MISTAKE: return "ein ";
            default: return "";
        }
    }

    /** Warum ist der Zug schlecht? Aus der besten Antwort des Gegners und haengenden Figuren. */
    static String whyBad(Review.PlyInfo p) {
        Tactics.LineOutcome o = Tactics.playLine(p.after, p.refutationPv, 8);
        String reply = o.sans.isEmpty() ? "" : o.sans.get(0);
        if (o.mate && o.mated == p.mover) {
            int n = (o.plies + 1) / 2;
            return "Danach kann der Gegner " + (n <= 1 ? "sofort mattsetzen" : "in " + n + " Zuegen mattsetzen")
                    + " (" + Tactics.lineText(p.after, p.refutationPv, Math.min(o.plies, 6)) + ").";
        }
        Integer mateAfter = mateFor(p.playedValue);
        if (mateAfter != null && mateAfter < 0)
            return "Danach ist ein Matt nicht mehr abzuwenden (" + Tactics.lineText(p.after, p.refutationPv, 4) + ").";
        // gezogene Figur haengt
        Piece moved = p.after.get(p.move.toRow, p.move.toCol);
        if (moved != null && moved.getType() != PieceType.PAWN && Tactics.hanging(p.after, p.move.toRow, p.move.toCol)
                && o.biggestLoss != null && Tactics.value(o.biggestLoss) >= Tactics.value(moved.getType()) - 1)
            return capitalize(Tactics.nom(moved.getType())) + " auf " + Tactics.sq(p.move.toRow, p.move.toCol)
                    + " steht ungeschuetzt und geht verloren (" + Tactics.lineText(p.after, p.refutationPv, 3) + ").";
        Tactics.LineOutcome four = Tactics.playLine(p.after, p.refutationPv, 4);
        int lost = four.materialDelta;   // aus Sicht des Gegners (am Zug): sein Gewinn = unser Verlust
        if (lost >= 1) {
            String what = Tactics.amount(lost, four.biggestGain);
            String fork = replyFork(p.after, p.refutationPv);
            if (!fork.isEmpty()) return "Das erlaubt " + fork + " und kostet " + what + ".";
            return "Nach " + reply + " kostet das " + what + " (" + Tactics.lineText(p.after, p.refutationPv, 4) + ").";
        }
        // vorher haengende eigene Figur nicht gerettet
        for (int[] h : Tactics.hangingPieces(p.after, p.mover)) {
            Piece x = p.after.get(h[0], h[1]);
            if (Tactics.value(x.getType()) >= 3)
                return capitalize(Tactics.nom(x.getType())) + " auf " + Tactics.sq(h[0], h[1]) + " bleibt angegriffen.";
        }
        int drop = (int) Math.round((Analyzer.winChance(p.bestValue) - Analyzer.winChance(p.playedValue)) * 100);
        if (!reply.isEmpty())
            return "Damit verschlechtert sich die Stellung spuerbar (Gewinnchance -" + drop + " %). Die beste Antwort waere " + reply + ".";
        return "";
    }

    /** Warum ist der beste Zug gut? (Matt, Materialgewinn, Gabel, Schach ...) */
    static String bestReason(GameState before, String bestPv) {
        if (bestPv == null || bestPv.isEmpty()) return "";
        Tactics.LineOutcome o = Tactics.playLine(before, bestPv, 9);
        if (o.mate && o.mated != before.getTurn()) {
            int n = (o.plies + 1) / 2;
            return n <= 1 ? "Schachmatt" : "setzt in " + n + " Zuegen matt";
        }
        Move first = Move.fromUci(bestPv.trim().split("\\s+")[0], before);
        if (first == null) return "";
        GameState after = before.copy(); after.makeMove(first);
        java.util.List<int[]> fork = Tactics.forkTargets(after, first.toRow, first.toCol);
        Tactics.LineOutcome four = Tactics.playLine(before, bestPv, 5);
        if (!fork.isEmpty() && four.materialDelta >= 2) return "eine Gabel gegen " + targets(after, fork) + ", die Material gewinnt";
        if (four.materialDelta >= 1) return "gewinnt " + Tactics.amount(four.materialDelta, four.biggestGain);
        String features = features(before, first, true);
        return features;
    }

    /** Beschreibung der Eigenschaften eines Zuges (fuer gute Zuege). */
    static void appendFeatures(StringBuilder t, GameState before, Move m, boolean threats) {
        String f = features(before, m, threats);
        if (!f.isEmpty()) t.append(capitalize(f)).append(". ");
    }

    static String features(GameState before, Move m, boolean threats) {
        java.util.List<String> parts = new java.util.ArrayList<String>();
        Piece moved = before.get(m.fromRow, m.fromCol);
        if (moved == null) return "";
        Side me = moved.getSide();
        GameState after = before.copy(); after.makeMove(m);
        Piece captured = m.enPassant ? new Piece(PieceType.PAWN, me.opposite()) : before.get(m.toRow, m.toCol);
        boolean check = after.isInCheck(me.opposite());
        if (after.legalMoves().isEmpty() && check) return "Schachmatt";
        if (m.castle) parts.add("bringt den Koenig in Sicherheit und den Turm ins Spiel");
        if (m.promotion != null) parts.add("wandelt in " + (m.promotion == PieceType.QUEEN ? "eine Dame" : Tactics.indefinite(m.promotion)) + " um");
        if (captured != null) {
            boolean recapture = !before.getMoveHistory().isEmpty()
                    && before.getMoveHistory().get(before.getMoveHistory().size() - 1).substring(2, 4).equals(Move.square(m.toRow, m.toCol));
            parts.add((recapture ? "nimmt zurueck" : "schlaegt " + Tactics.acc(captured.getType())));
        }
        if (Tactics.discoveredCheck(after, m)) parts.add("gibt Abzugsschach");
        else if (check) parts.add("gibt Schach");
        if (threats) {
            java.util.List<int[]> fork = Tactics.forkTargets(after, m.toRow, m.toCol);
            if (!fork.isEmpty()) parts.add("greift mit einer Gabel " + targets(after, fork) + " an");
            else {
                int[] pin = Tactics.pin(after, m.toRow, m.toCol);
                if (pin != null && after.get(pin[0], pin[1]).getType() == PieceType.PAWN && after.get(pin[2], pin[3]).getType() != PieceType.KING) pin = null;
                if (pin != null) {
                    Piece pinned = after.get(pin[0], pin[1]), behind = after.get(pin[2], pin[3]);
                    parts.add("fesselt " + Tactics.acc(pinned.getType()) + " auf " + Tactics.sq(pin[0], pin[1])
                            + (behind.getType() == PieceType.KING ? " an den Koenig" : " an " + Tactics.acc(behind.getType())));
                } else if (!check && captured == null) {
                    for (int[] a : Tactics.attacks(after, m.toRow, m.toCol)) {
                        Piece t = after.get(a[0], a[1]);
                        if (t != null && t.getSide() != me && t.getType() != PieceType.KING && t.getType() != PieceType.PAWN
                                && Tactics.hanging(after, a[0], a[1])) {
                            parts.add("greift " + Tactics.acc(t.getType()) + " auf " + Tactics.sq(a[0], a[1]) + " an");
                            break;
                        }
                    }
                }
            }
            // Figur in Sicherheit gebracht?
            if (moved.getType() != PieceType.PAWN && Tactics.hanging(before, m.fromRow, m.fromCol) && !Tactics.hanging(after, m.toRow, m.toCol))
                parts.add("bringt " + Tactics.acc(moved.getType()) + " in Sicherheit");
        }
        if (parts.isEmpty()) {
            int fullmove = before.getFullmoveNumber();
            boolean backRank = m.fromRow == (me == Side.WHITE ? 7 : 0);
            if (fullmove <= 12 && backRank && (moved.getType() == PieceType.KNIGHT || moved.getType() == PieceType.BISHOP))
                parts.add("entwickelt " + Tactics.acc(moved.getType()) + " auf ein aktives Feld");
            else if (moved.getType() == PieceType.PAWN && m.toCol >= 2 && m.toCol <= 5 && (m.toRow == 3 || m.toRow == 4) && fullmove <= 15)
                parts.add("kaempft um das Zentrum");
            else if (moved.getType() == PieceType.PAWN && passed(after, m.toRow, m.toCol))
                parts.add("treibt den Freibauern voran");
            else if (moved.getType() == PieceType.PAWN && pawnStorm(after, m, me))
                parts.add("startet einen Bauernsturm gegen den gegnerischen Koenig");
            else if (moved.getType() == PieceType.ROOK && openFile(after, m.toCol))
                parts.add("besetzt die offene Linie");
            else if (moved.getType() != PieceType.PAWN && moved.getType() != PieceType.KING
                    && Tactics.attacks(after, m.toRow, m.toCol).size() > Tactics.attacks(before, m.fromRow, m.fromCol).size() + 1)
                parts.add("aktiviert " + Tactics.acc(moved.getType()));
        }
        return String.join(" und ", parts);
    }

    private static boolean passed(GameState s, int r, int c) {
        Piece p = s.get(r, c);
        if (p == null || p.getType() != PieceType.PAWN) return false;
        int dir = p.getSide() == Side.WHITE ? -1 : 1;
        for (int rr = r + dir; rr >= 0 && rr < 8; rr += dir)
            for (int cc = c - 1; cc <= c + 1; cc++) {
                Piece x = s.get(rr, cc);
                if (x != null && x.getType() == PieceType.PAWN && x.getSide() != p.getSide()) return false;
            }
        return true;
    }

    private static boolean pawnStorm(GameState s, Move m, Side me) {
        int[] k = Tactics.kingSquare(s, me.opposite());
        if (k == null || Math.abs(k[1] - m.toCol) > 2) return false;
        int advanced = me == Side.WHITE ? 6 - m.toRow : m.toRow - 1;
        return advanced >= 2;
    }

    private static boolean openFile(GameState s, int c) {
        for (int r = 0; r < 8; r++) { Piece x = s.get(r, c); if (x != null && x.getType() == PieceType.PAWN) return false; }
        return true;
    }

    private static String replyFork(GameState after, String pv) {
        if (pv == null || pv.isEmpty()) return "";
        Move r = Move.fromUci(pv.trim().split("\\s+")[0], after);
        if (r == null) return "";
        GameState s = after.copy(); String san = San.format(s, r); s.makeMove(r);
        java.util.List<int[]> fork = Tactics.forkTargets(s, r.toRow, r.toCol);
        return fork.isEmpty() ? "" : san + " mit einer Gabel gegen " + targets(s, fork);
    }

    static String targets(GameState s, java.util.List<int[]> squares) {
        java.util.List<String> names = new java.util.ArrayList<String>();
        for (int[] q : squares) {
            Piece p = s.get(q[0], q[1]);
            if (p != null) names.add(Tactics.acc(p.getType()) + " (" + Tactics.sq(q[0], q[1]) + ")");
        }
        if (names.size() <= 1) return String.join("", names);
        return String.join(", ", names.subList(0, names.size() - 1)) + " und " + names.get(names.size() - 1);
    }

    /** Eroeffnungsprinzipien als Zusatz-Tipp bei schwachen Zuegen in der Eroeffnung. */
    static String principleTip(GameState before, Move m) {
        if (before.getFullmoveNumber() > 12) return "";
        Piece moved = before.get(m.fromRow, m.fromCol);
        if (moved == null) return "";
        Side me = moved.getSide();
        int home = me == Side.WHITE ? 7 : 0;
        int undeveloped = 0;
        for (int c : new int[]{1, 2, 5, 6}) {
            Piece p = before.get(home, c);
            if (p != null && p.getSide() == me && (p.getType() == PieceType.KNIGHT || p.getType() == PieceType.BISHOP)) undeveloped++;
        }
        if (moved.getType() == PieceType.QUEEN && undeveloped >= 2)
            return "Tipp: Die Dame nicht zu frueh herausbringen - sie wird leicht mit Tempo angegriffen. Erst Springer und Laeufer entwickeln.";
        if (moved.getType() == PieceType.KING && !m.castle)
            return "Tipp: Den Koenig in der Eroeffnung nicht bewegen, sondern rochieren.";
        if (moved.getType() == PieceType.PAWN && (m.fromCol == 5 || m.fromCol == 6 || m.fromCol == 7) && undeveloped >= 2)
            return "Tipp: Bauernzuege vor dem eigenen Koenig schwaechen ihn. Besser Figuren entwickeln.";
        if (moved.getType() != PieceType.PAWN && m.fromRow != home && undeveloped >= 2)
            return "Tipp: Dieselbe Figur zweimal zu ziehen kostet Zeit - erst alle Figuren entwickeln.";
        return "";
    }

    /** Was droht der Gegner? Text fuer den Live-Coach (leer = nichts Besonderes). */
    static String threatText(GameState position, Analyzer.Eval threatEval) {
        if (threatEval == null || threatEval.best() == null) return "";
        GameState nm = Analyzer.nullMove(position);
        if (nm == null) return "";
        Analyzer.Line l = threatEval.best();
        Tactics.LineOutcome o = Tactics.playLine(nm, l.pv, 5);
        Move m = Move.fromUci(l.uci, nm);
        if (m == null) return "";
        String san = San.format(nm, m);
        if (l.mate != null && l.mate > 0) return "Achtung: Der Gegner droht " + (l.mate == 1 ? "Matt mit " + san : "Matt in " + l.mate + " (" + san + ")") + ".";
        if (o.materialDelta >= 2) return "Achtung: Der Gegner droht " + san + " und gewinnt " + Tactics.amount(o.materialDelta, o.biggestGain) + ".";
        return "";
    }

    /** Integer-Matt aus einem Wert (oder null). */
    static Integer mateFor(int value) {
        if (Math.abs(value) < 50000) return null;
        int n = (100000 - Math.abs(value)) / 100;
        return value > 0 ? n : -n;
    }

    static String capitalize(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    /** Kurze Erklaerung eines Theoriezugs fuer das Eroeffnungstraining. */
    static String bookMoveText(GameState before, Move m) {
        String f = features(before, m, true);
        return f.isEmpty() ? "Der Theoriezug." : capitalize(f) + ".";
    }
}
