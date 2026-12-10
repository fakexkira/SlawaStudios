/**
 * Einfache taktische Mustererkennung fuer Coach, Partieanalyse und Puzzle-Themen:
 * Angreifer und Verteidiger, haengende Figuren, Gabeln, Fesselungen, Material entlang einer Variante.
 * Bewusst einfach gehalten: die eigentliche Bewertung kommt immer von der Engine.
 */
final class Tactics {
    private Tactics() {}

    static final int[][] KNIGHT = {{-2, -1}, {-2, 1}, {-1, -2}, {-1, 2}, {1, -2}, {1, 2}, {2, -1}, {2, 1}};
    static final int[][] KING = {{-1, -1}, {-1, 0}, {-1, 1}, {0, -1}, {0, 1}, {1, -1}, {1, 0}, {1, 1}};
    static final int[][] ROOK_DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    static final int[][] BISHOP_DIRS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    /** Materialwert in Bauerneinheiten (Koenig zaehlt nicht). */
    static int value(PieceType t) {
        switch (t) {
            case PAWN: return 1;
            case KNIGHT: case BISHOP: return 3;
            case ROOK: return 5;
            case QUEEN: return 9;
            default: return 0;
        }
    }

    /** Wert fuer "billigster Angreifer" (Koenig = sehr teuer). */
    static int attackerValue(PieceType t) { return t == PieceType.KING ? 100 : value(t); }

    /** Material von side minus Material des Gegners. */
    static int material(GameState s, Side side) {
        int sum = 0;
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p == null) continue;
            sum += p.getSide() == side ? value(p.getType()) : -value(p.getType());
        }
        return sum;
    }

    /** Summe der Figuren ohne Bauern und Koenige (beide Seiten), fuer die Partiephase. */
    static int pieceMaterial(GameState s) {
        int sum = 0;
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p != null && p.getType() != PieceType.PAWN) sum += value(p.getType());
        }
        return sum;
    }

    /** Felder aller Figuren von 'by', die (r,c) angreifen (Fesselungen werden ignoriert). */
    static java.util.List<int[]> attackers(GameState s, int r, int c, Side by) {
        java.util.List<int[]> out = new java.util.ArrayList<int[]>();
        int pawnDir = by == Side.WHITE ? 1 : -1;   // Bauer von 'by' steht eine Reihe "hinter" dem Feld
        for (int dc : new int[]{-1, 1}) {
            Piece p = s.get(r + pawnDir, c + dc);
            if (p != null && p.getSide() == by && p.getType() == PieceType.PAWN) out.add(new int[]{r + pawnDir, c + dc});
        }
        for (int[] d : KNIGHT) {
            Piece p = s.get(r + d[0], c + d[1]);
            if (p != null && p.getSide() == by && p.getType() == PieceType.KNIGHT) out.add(new int[]{r + d[0], c + d[1]});
        }
        for (int[] d : KING) {
            Piece p = s.get(r + d[0], c + d[1]);
            if (p != null && p.getSide() == by && p.getType() == PieceType.KING) out.add(new int[]{r + d[0], c + d[1]});
        }
        slide(s, r, c, by, ROOK_DIRS, PieceType.ROOK, out);
        slide(s, r, c, by, BISHOP_DIRS, PieceType.BISHOP, out);
        return out;
    }

    private static void slide(GameState s, int r, int c, Side by, int[][] dirs, PieceType kind, java.util.List<int[]> out) {
        for (int[] d : dirs) {
            int rr = r + d[0], cc = c + d[1];
            while (GameState.inside(rr, cc)) {
                Piece p = s.get(rr, cc);
                if (p != null) {
                    if (p.getSide() == by && (p.getType() == kind || p.getType() == PieceType.QUEEN)) out.add(new int[]{rr, cc});
                    break;
                }
                rr += d[0]; cc += d[1];
            }
        }
    }

    /** Felder, die die Figur auf (r,c) angreift. */
    static java.util.List<int[]> attacks(GameState s, int r, int c) {
        java.util.List<int[]> out = new java.util.ArrayList<int[]>();
        Piece p = s.get(r, c);
        if (p == null) return out;
        switch (p.getType()) {
            case PAWN: {
                int dir = p.getSide() == Side.WHITE ? -1 : 1;
                for (int dc : new int[]{-1, 1}) if (GameState.inside(r + dir, c + dc)) out.add(new int[]{r + dir, c + dc});
                break;
            }
            case KNIGHT: for (int[] d : KNIGHT) if (GameState.inside(r + d[0], c + d[1])) out.add(new int[]{r + d[0], c + d[1]}); break;
            case KING: for (int[] d : KING) if (GameState.inside(r + d[0], c + d[1])) out.add(new int[]{r + d[0], c + d[1]}); break;
            default: {
                java.util.List<int[]> dirs = new java.util.ArrayList<int[]>();
                if (p.getType() != PieceType.BISHOP) java.util.Collections.addAll(dirs, ROOK_DIRS);
                if (p.getType() != PieceType.ROOK) java.util.Collections.addAll(dirs, BISHOP_DIRS);
                for (int[] d : dirs) {
                    int rr = r + d[0], cc = c + d[1];
                    while (GameState.inside(rr, cc)) {
                        out.add(new int[]{rr, cc});
                        if (s.get(rr, cc) != null) break;
                        rr += d[0]; cc += d[1];
                    }
                }
            }
        }
        return out;
    }

    /** Ist die Figur auf (r,c) gefaehrdet? (angegriffen und ungedeckt, oder von billigerer Figur angegriffen) */
    static boolean hanging(GameState s, int r, int c) {
        Piece p = s.get(r, c);
        if (p == null || p.getType() == PieceType.KING) return false;
        java.util.List<int[]> att = attackers(s, r, c, p.getSide().opposite());
        if (att.isEmpty()) return false;
        int cheapest = 1000;
        for (int[] a : att) cheapest = Math.min(cheapest, attackerValue(s.get(a[0], a[1]).getType()));
        if (cheapest < value(p.getType())) return true;
        return attackers(s, r, c, p.getSide()).isEmpty();
    }

    /** Alle gefaehrdeten Figuren einer Seite (wertvollste zuerst). */
    static java.util.List<int[]> hangingPieces(GameState s, Side side) {
        java.util.List<int[]> out = new java.util.ArrayList<int[]>();
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p != null && p.getSide() == side && hanging(s, r, c)) out.add(new int[]{r, c});
        }
        out.sort((a, b) -> value(s.get(b[0], b[1]).getType()) - value(s.get(a[0], a[1]).getType()));
        return out;
    }

    /**
     * Gabel: die Figur auf (r,c) greift mindestens zwei wertvolle gegnerische Ziele an
     * (Koenig, oder Figuren, die mehr wert oder ungedeckt sind). Gibt die Ziele zurueck.
     */
    static java.util.List<int[]> forkTargets(GameState s, int r, int c) {
        java.util.List<int[]> out = new java.util.ArrayList<int[]>();
        Piece me = s.get(r, c);
        if (me == null) return out;
        for (int[] sq : attacks(s, r, c)) {
            Piece t = s.get(sq[0], sq[1]);
            if (t == null || t.getSide() == me.getSide()) continue;
            if (t.getType() == PieceType.KING) { out.add(sq); continue; }
            if (t.getType() == PieceType.PAWN) continue;
            boolean defended = !attackers(s, sq[0], sq[1], t.getSide()).isEmpty();
            if (value(t.getType()) > value(me.getType()) || !defended) out.add(sq);
        }
        return out.size() >= 2 ? out : new java.util.ArrayList<int[]>();
    }

    /**
     * Fesselungen, die die Figur auf (r,c) (Laeufer, Turm, Dame) gegen eine wertvollere Figur
     * dahinter erzeugt. Rueckgabe: {gefesselte Figur r,c, Figur dahinter r,c} oder null.
     */
    static int[] pin(GameState s, int r, int c) {
        Piece me = s.get(r, c);
        if (me == null) return null;
        java.util.List<int[]> dirs = new java.util.ArrayList<int[]>();
        if (me.getType() == PieceType.ROOK || me.getType() == PieceType.QUEEN) java.util.Collections.addAll(dirs, ROOK_DIRS);
        if (me.getType() == PieceType.BISHOP || me.getType() == PieceType.QUEEN) java.util.Collections.addAll(dirs, BISHOP_DIRS);
        for (int[] d : dirs) {
            int rr = r + d[0], cc = c + d[1];
            int[] first = null;
            while (GameState.inside(rr, cc)) {
                Piece p = s.get(rr, cc);
                if (p != null) {
                    if (p.getSide() == me.getSide()) break;
                    if (first == null) first = new int[]{rr, cc};
                    else {
                        Piece a = s.get(first[0], first[1]);
                        boolean behindValuable = p.getType() == PieceType.KING || value(p.getType()) > value(a.getType());
                        if (behindValuable && a.getType() != PieceType.KING) return new int[]{first[0], first[1], rr, cc};
                        break;
                    }
                }
                rr += d[0]; cc += d[1];
            }
        }
        return null;
    }

    /** Abzugsschach: nach dem Zug steht der Gegner im Schach, aber nicht durch die gezogene Figur. */
    static boolean discoveredCheck(GameState after, Move m) {
        Side opp = after.getTurn();
        if (!after.isInCheck(opp)) return false;
        int[] k = kingSquare(after, opp);
        if (k == null) return false;
        for (int[] a : attackers(after, k[0], k[1], opp.opposite()))
            if (a[0] != m.toRow || a[1] != m.toCol) return true;
        return false;
    }

    static int[] kingSquare(GameState s, Side side) {
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p != null && p.getSide() == side && p.getType() == PieceType.KING) return new int[]{r, c};
        }
        return null;
    }

    // ====================================================================== Varianten

    /** Ergebnis, wenn man eine Variante (UCI-Zuege) ausspielt. */
    static final class LineOutcome {
        int materialDelta;          // Materialaenderung fuer die Seite am Zug zu Beginn
        boolean mate;               // Variante endet mit Matt
        Side mated;
        int plies;
        PieceType biggestLoss;      // wertvollste Figur, die die Startseite verliert
        PieceType biggestGain;      // wertvollste Figur, die die Startseite gewinnt
        GameState end;
        final java.util.List<String> sans = new java.util.ArrayList<String>();
    }

    static LineOutcome playLine(GameState start, String pvUci, int maxPlies) {
        LineOutcome o = new LineOutcome();
        Side me = start.getTurn();
        GameState s = start.copy();
        int before = material(s, me);
        if (pvUci != null && !pvUci.trim().isEmpty()) {
            for (String u : pvUci.trim().split("\\s+")) {
                if (o.plies >= maxPlies) break;
                Move m = Move.fromUci(u, s);
                if (m == null) break;
                Piece victim = m.enPassant ? new Piece(PieceType.PAWN, s.getTurn().opposite()) : s.get(m.toRow, m.toCol);
                if (victim != null) {
                    if (victim.getSide() == me) { if (o.biggestLoss == null || value(victim.getType()) > value(o.biggestLoss)) o.biggestLoss = victim.getType(); }
                    else if (o.biggestGain == null || value(victim.getType()) > value(o.biggestGain)) o.biggestGain = victim.getType();
                }
                o.sans.add(San.format(s, m));
                s.makeMove(m);
                o.plies++;
            }
        }
        o.materialDelta = material(s, me) - before;
        if (s.legalMoves().isEmpty() && s.isInCheck(s.getTurn())) { o.mate = true; o.mated = s.getTurn(); }
        o.end = s;
        return o;
    }

    /** "1. e4 e5 2. Sf3" - kurze SAN-Darstellung einer UCI-Variante. */
    static String lineText(GameState start, String pvUci, int maxPlies) {
        if (pvUci == null || pvUci.trim().isEmpty()) return "";
        GameState s = start.copy();
        StringBuilder out = new StringBuilder();
        int n = 0;
        for (String u : pvUci.trim().split("\\s+")) {
            if (n >= maxPlies) break;
            Move m = Move.fromUci(u, s);
            if (m == null) break;
            if (s.getTurn() == Side.WHITE) out.append(s.getFullmoveNumber()).append(". ");
            else if (n == 0) out.append(s.getFullmoveNumber()).append("... ");
            out.append(San.format(s, m)).append(' ');
            s.makeMove(m);
            n++;
        }
        return out.toString().trim();
    }

    // ====================================================================== Texte

    static String nom(PieceType t) {
        switch (t) {
            case KING: return "der Koenig";
            case QUEEN: return "die Dame";
            case ROOK: return "der Turm";
            case BISHOP: return "der Laeufer";
            case KNIGHT: return "der Springer";
            default: return "der Bauer";
        }
    }

    static String acc(PieceType t) {
        switch (t) {
            case KING: return "den Koenig";
            case QUEEN: return "die Dame";
            case ROOK: return "den Turm";
            case BISHOP: return "den Laeufer";
            case KNIGHT: return "den Springer";
            default: return "den Bauern";
        }
    }

    static String indefinite(PieceType t) {
        switch (t) {
            case QUEEN: return "die Dame";
            case ROOK: return "einen Turm";
            case BISHOP: return "einen Laeufer";
            case KNIGHT: return "einen Springer";
            case PAWN: return "einen Bauern";
            default: return "den Koenig";
        }
    }

    static String sq(int r, int c) { return Move.square(r, c); }

    /** Beschreibt eine Materialmenge in Bauerneinheiten. */
    static String amount(int units, PieceType hint) {
        if (hint != null && value(hint) >= units - 1 && value(hint) > 1) return indefinite(hint);
        if (units >= 9) return "die Dame";
        if (units >= 5) return "einen Turm";
        if (units >= 3) return "eine Figur";
        if (units == 2) return "zwei Bauern";
        return "einen Bauern";
    }
}
