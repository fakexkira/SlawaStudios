/**
 * Bewertet, wie "aggressiv" bzw. unangenehm ein Zug fuer einen menschlichen Gegner ist.
 *
 * Die KI waehlt nie blind einen schlechten Zug: Sie bekommt von der Engine mehrere Kandidaten
 * mit Bewertung und darf nur unter den Zuegen waehlen, die hoechstens toleranceCp schlechter
 * als der beste sind. Unter diesen gewinnt der Zug mit dem hoechsten Wert aus
 *   Engine-Bewertung + Aggressionsbonus.
 */
final class AggressionScorer {
    private AggressionScorer() {}

    /** Ein bewerteter Kandidat. */
    static final class Candidate {
        Move move;
        int engineCp;       // Bewertung aus Sicht der KI
        boolean mate;
        int bonus;          // Aggressionsbonus in Centipawns
        String reason = "";
        String pv = "";
    }

    /** Aggressionsbonus eines Zuges (positiv = angriffslustiger). */
    static int bonus(GameState before, Move move, PlayStyle style, StringBuilder reason) {
        Side us = before.getTurn(), them = us.opposite();
        Piece mover = before.get(move.fromRow, move.fromCol);
        Piece victim = move.enPassant ? new Piece(PieceType.PAWN, them) : before.get(move.toRow, move.toCol);
        GameState after = before.copy();
        after.makeMove(move);
        int[] enemyKing = findKing(after, them);
        int bonus = 0;

        boolean check = after.isInCheck(them);
        if (check) { bonus += 14; note(reason, "Schach"); }

        // Opfer: Zielfeld wird vom Gegner angegriffen und der Ziehende ist mehr wert als der Gewinn.
        int moverValue = value(mover.getType());
        int victimValue = victim == null ? 0 : value(victim.getType());
        if (mover.getType() != PieceType.KING && after.isAttacked(move.toRow, move.toCol, them)) {
            boolean defended = isDefended(after, move.toRow, move.toCol, us);
            int offered = moverValue - victimValue;
            if (!defended) offered = moverValue - victimValue;
            if (offered >= 100 && !(defended && cheapestAttacker(after, move.toRow, move.toCol, them) >= moverValue)) {
                int sac = Math.min(offered / 8, style == PlayStyle.GAMBIT_CHAOS ? 70 : 40);
                bonus += sac;
                note(reason, offered >= 300 ? "Figurenopfer" : "Bauernopfer");
            }
        }

        // Annaeherung an den gegnerischen Koenig
        if (enemyKing != null && mover.getType() != PieceType.KING) {
            int before1 = distance(move.fromRow, move.fromCol, enemyKing[0], enemyKing[1]);
            int after1 = distance(move.toRow, move.toCol, enemyKing[0], enemyKing[1]);
            if (after1 < before1 && after1 <= 3) { bonus += (4 - after1) * 4; note(reason, "Koenigsangriff"); }
            // Bauernsturm vor dem gegnerischen Koenig
            if (mover.getType() == PieceType.PAWN && Math.abs(move.toCol - enemyKing[1]) <= 1
                    && Math.abs(move.toRow - move.fromRow) >= 1 && move.fromCol == move.toCol) {
                bonus += 8; note(reason, "Bauernsturm");
            }
            // Angriffe auf Felder rund um den Koenig
            bonus += 3 * attacksAroundKing(after, move.toRow, move.toCol, enemyKing);
        }

        // Gegen Menschen die Damen auf dem Brett lassen
        if (victim != null && victim.getType() == PieceType.QUEEN && mover.getType() == PieceType.QUEEN) {
            bonus -= 25; note(reason, "(Damentausch vermeiden)");
        }
        // Linien oeffnen: Bauernschlag Richtung Zentrum
        if (mover.getType() == PieceType.PAWN && victim != null && Math.abs(3.5 - move.toCol) < Math.abs(3.5 - move.fromCol)) bonus += 3;
        // Wenige Antwortmoeglichkeiten = forcierend
        int replies = after.legalMoves().size();
        if (replies <= 3) { bonus += 10; note(reason, "forcierend"); }
        else if (replies <= 8) bonus += 4;
        // Passive Rueckzuege leicht bestrafen
        if (mover.getType() != PieceType.PAWN && victim == null && !check) {
            boolean retreat = us == Side.WHITE ? move.toRow > move.fromRow : move.toRow < move.fromRow;
            if (retreat) bonus -= 6;
        }
        if (style == PlayStyle.GAMBIT_CHAOS) bonus = bonus * 3 / 2;
        return bonus;
    }

    /**
     * Waehlt unter den Engine-Kandidaten. bestFirst: candidates[0] ist der beste Zug der Engine.
     * Liefert den Index des gewaehlten Kandidaten.
     */
    static int select(java.util.List<Candidate> candidates, int toleranceCp, java.util.Random random) {
        if (candidates.isEmpty()) return -1;
        Candidate best = candidates.get(0);
        for (Candidate c : candidates) if (value(c) > value(best)) best = c;
        if (toleranceCp <= 0) return candidates.indexOf(best);
        // Matt immer nehmen, und nie ein eigenes Matt zulassen
        if (best.mate && best.engineCp > 0) return candidates.indexOf(best);
        int chosen = candidates.indexOf(best);
        double chosenScore = Double.NEGATIVE_INFINITY;
        int bestValue = value(best);
        for (int i = 0; i < candidates.size(); i++) {
            Candidate c = candidates.get(i);
            if (c.mate && c.engineCp < 0) continue;
            int loss = bestValue - value(c);
            if (loss > toleranceCp) continue;
            // Nicht in eine klar verlorene Stellung opfern, wenn die beste Variante noch haelt
            if (value(c) < -180 && bestValue >= -180) continue;
            // Gewonnene Stellungen nicht zu leichtfertig hergeben
            if (bestValue > 300 && value(c) < 150) continue;
            double score = value(c) + c.bonus + random.nextInt(6);
            if (score > chosenScore) { chosenScore = score; chosen = i; }
        }
        return chosen;
    }

    private static int value(Candidate c) {
        return c.mate ? (c.engineCp > 0 ? 100000 - c.engineCp : -100000 - c.engineCp) : c.engineCp;
    }

    private static void note(StringBuilder reason, String text) {
        if (reason == null || reason.indexOf(text) >= 0) return;
        if (reason.length() > 0) reason.append(", ");
        reason.append(text);
    }

    static int value(PieceType t) {
        switch (t) {
            case PAWN: return 100;
            case KNIGHT: return 320;
            case BISHOP: return 330;
            case ROOK: return 500;
            case QUEEN: return 900;
            default: return 0;
        }
    }

    private static int[] findKing(GameState s, Side side) {
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p != null && p.getSide() == side && p.getType() == PieceType.KING) return new int[]{r, c};
        }
        return null;
    }

    private static int distance(int r1, int c1, int r2, int c2) { return Math.max(Math.abs(r1 - r2), Math.abs(c1 - c2)); }

    private static boolean isDefended(GameState s, int row, int col, Side by) {
        // Die eigene Figur steht auf dem Feld: kurz entfernen waere aufwendig, isAttacked reicht als Naeherung.
        return s.isAttacked(row, col, by);
    }

    /** Wert des billigsten gegnerischen Angreifers (Naeherung ueber Bauernangriffe). */
    private static int cheapestAttacker(GameState s, int row, int col, Side by) {
        int pawnRow = by == Side.WHITE ? row + 1 : row - 1;
        for (int dc = -1; dc <= 1; dc += 2) {
            Piece p = s.get(pawnRow, col + dc);
            if (p != null && p.getSide() == by && p.getType() == PieceType.PAWN) return 100;
        }
        return 300;
    }

    private static int attacksAroundKing(GameState s, int row, int col, int[] king) {
        Piece p = s.get(row, col);
        if (p == null) return 0;
        int hits = 0;
        for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
            int r = king[0] + dr, c = king[1] + dc;
            if (r < 0 || r > 7 || c < 0 || c > 7) continue;
            if (attacks(s, row, col, p, r, c)) hits++;
        }
        return Math.min(hits, 4);
    }

    private static boolean attacks(GameState s, int fr, int fc, Piece p, int tr, int tc) {
        int dr = tr - fr, dc = tc - fc;
        switch (p.getType()) {
            case PAWN: return dr == (p.getSide() == Side.WHITE ? -1 : 1) && Math.abs(dc) == 1;
            case KNIGHT: return (Math.abs(dr) == 1 && Math.abs(dc) == 2) || (Math.abs(dr) == 2 && Math.abs(dc) == 1);
            case KING: return Math.max(Math.abs(dr), Math.abs(dc)) == 1;
            default:
                boolean straight = dr == 0 || dc == 0, diagonal = Math.abs(dr) == Math.abs(dc);
                if (dr == 0 && dc == 0) return false;
                if (p.getType() == PieceType.ROOK && !straight) return false;
                if (p.getType() == PieceType.BISHOP && !diagonal) return false;
                if (p.getType() == PieceType.QUEEN && !straight && !diagonal) return false;
                int sr = Integer.signum(dr), sc = Integer.signum(dc), r = fr + sr, c = fc + sc;
                while (r != tr || c != tc) {
                    if (s.get(r, c) != null) return false;
                    r += sr; c += sc;
                }
                return true;
        }
    }
}
