/**
 * Stilbonus fuer die neuen Spielstile (Verteidiger, Positionsspieler, Taktiker, Theoretiker,
 * Mittelspiel-Kaempfer, Endspiel-Spezialist, Anfaenger-Gambits).
 *
 * Wie beim AggressionScorer waehlt die KI nur unter Engine-Kandidaten, die hoechstens
 * toleranceCp schlechter sind als der beste (bzw. bei begrenzter Staerke als der von Stockfish
 * gewaehlte) Zug. Der Stil entscheidet nur, WELCHEN der guten Zuege sie nimmt.
 *
 * Fuer "Aggressiv" und "Gambit-Chaos" wird unveraendert AggressionScorer benutzt.
 */
final class StyleScorer {
    private StyleScorer() {}

    /** Messbare Eigenschaften eines Zuges, alles aus Sicht des Ziehenden. */
    static final class Features {
        boolean check, castle, capture, queenTrade, evenTrade, bishopPairLost, weakensKing, earlyQueen, retreat;
        boolean endgame, opening;
        int sacrificeCp;        // angebotenes Material (>= 100 = Opfer)
        int kingAttack;         // Annaeherung + Angriffe auf Felder um den gegnerischen Koenig
        int replies;            // Anzahl gegnerischer Antworten (wenige = forcierend)
        int development;        // Leichtfigur verlaesst die Grundreihe in der Eroeffnung
        int center;             // Zentrumsbesetzung (Bauer 2, Figur 1)
        boolean outpost;        // Springer/Laeufer auf gesichertem Vorposten
        int defended;           // so viele bedrohte eigene Figuren sind danach sicher
        int doubledDelta, isolatedDelta;
        int passedRank;         // > 0: Zug eines Freibauern, 1..6 = wie weit vorgerueckt
        boolean kingActivates;  // Koenig zentralisiert sich im Endspiel
        boolean spaceGain;      // Bauernvorstoss in die gegnerische Haelfte
        // Ragebait-Merkmale (Taktiker)
        boolean queenHunt;      // billigere Figur greift die gegnerische Dame an
        int forkTargets;        // so viele lohnende Ziele greift die gezogene Figur an
        boolean pin;            // gezogene Langschrittlerin fesselt eine Figur
        boolean pawnGrab;       // schlaegt einen Bauern
        boolean harry;          // Rand-Bauer (a/h) marschiert
        boolean kingWalk;       // Koenig spaziert nach vorne (ohne Endspiel)
        boolean underpromotion; // Verwandlung in Springer, Laeufer oder Turm
    }

    /** Stilbonus in Centipawns; reason sammelt kurze Begruendungen fuer die Anzeige. */
    static int bonus(GameState before, Move move, PlayStyle style, int engineCp, StringBuilder reason) {
        switch (style) {
            case SOLID: return 0;
            case AGGRESSIVE: case GAMBIT_CHAOS: return AggressionScorer.bonus(before, move, style, reason);
            case BEGINNER_GAMBITS: return AggressionScorer.bonus(before, move, PlayStyle.AGGRESSIVE, reason) * 3 / 4;
            default: break;
        }
        Features f = features(before, move);
        int b = 0;
        switch (style) {
            case DEFENSIVE:
                if (f.castle) { b += 30; note(reason, "Rochade"); }
                if (f.defended > 0) { b += 14 * f.defended; note(reason, "deckt Figur"); }
                if (f.weakensKing && !f.endgame) { b -= 25; note(reason, "(Koenigsstellung schwaechen vermeiden)"); }
                if (f.sacrificeCp >= 100) b -= 45;
                if (f.evenTrade) { b += engineCp >= 50 ? 18 : 4; if (engineCp >= 50) note(reason, "Abtausch im Vorteil"); }
                if (f.queenTrade) { b += engineCp >= 0 ? 20 : 8; note(reason, "Damentausch"); }
                b -= 10 * f.doubledDelta + 6 * f.isolatedDelta;
                if (f.retreat) b += 3;
                break;
            case POSITIONAL:
            case OPENING_EXPERT: {
                int p = 0;
                if (f.development > 0) { p += 10; note(reason, "Entwicklung"); }
                if (f.earlyQueen) p -= 10;
                if (f.castle) { p += 15; note(reason, "Rochade"); }
                if (f.center > 0) { p += 8 * f.center; note(reason, "Zentrum"); }
                if (f.outpost) { p += 18; note(reason, "Vorposten"); }
                if (f.bishopPairLost) { p -= 18; note(reason, "(Laeuferpaar behalten)"); }
                p -= 14 * f.doubledDelta + 10 * f.isolatedDelta;
                if (f.doubledDelta < 0 || f.isolatedDelta < 0) note(reason, "Bauernstruktur");
                if (f.sacrificeCp >= 100) p -= 20;
                if (f.spaceGain) { p += 6; note(reason, "Raumgewinn"); }
                if (f.defended > 0) p += 6 * f.defended;
                if (f.weakensKing && !f.endgame) p -= 12;
                if (f.queenTrade) p += 5;
                b += style == PlayStyle.OPENING_EXPERT ? p / 2 : p;
                break;
            }
            case TACTICIAN: {
                // Ragebait: maximal nervig, aber nur unter Zuegen, die die Engine fuer gut haelt
                boolean winning = engineCp >= 300;
                if (f.underpromotion && engineCp >= 500) { b += 80; note(reason, "Unterverwandlung"); }
                if (f.queenHunt) { b += 24; note(reason, "Damenjagd"); }
                if (f.forkTargets >= 2) { b += 18 + 8 * f.forkTargets; note(reason, "Gabel"); }
                if (f.pin) { b += 18; note(reason, "Fesselung"); }
                if (f.pawnGrab) { b += 10; note(reason, "Bauernraub"); }
                if (f.harry && !f.endgame) { b += 14; note(reason, move.toCol == 7 ? "Harry der h-Bauer" : "Randbauer marschiert"); }
                if (f.kingWalk && engineCp >= 450) { b += 22; note(reason, "Koenigsspaziergang"); }
                if (f.check) { b += 12; note(reason, "Schach"); }
                if (f.sacrificeCp >= 100) { b += Math.min(f.sacrificeCp / 6, 55); note(reason, f.sacrificeCp >= 300 ? "Figurenopfer" : "Bauernopfer"); }
                if (f.replies <= 3) { b += 10; note(reason, "forcierend"); } else if (f.replies <= 8) b += 4;
                if (f.kingAttack > 0) b += f.kingAttack * 8 / 10;
                // Tausch verweigern - im Gewinn erst recht: die Partie soll sich ziehen
                if (f.queenTrade) { b -= winning ? 60 : 35; note(reason, "(Tausch verweigert)"); }
                if (f.evenTrade) { b -= winning ? 30 : 15; note(reason, "(Tausch verweigert)"); }
                if (f.retreat) b -= 6;
                break;
            }
            case MIDDLEGAME:
                if (f.evenTrade && engineCp < 250) { b -= 20; note(reason, "(Abtausch vermeiden)"); }
                if (f.queenTrade && engineCp < 250) { b -= 40; note(reason, "(Damen bleiben drauf)"); }
                if (f.center > 0) { b += 6 * f.center; note(reason, "Zentrum"); }
                if (f.spaceGain) { b += 10; note(reason, "Raumgewinn"); }
                if (f.kingAttack > 0) b += f.kingAttack * 8 / 10;
                if (f.development > 0) b += 8;
                if (f.castle) b += 10;
                if (f.check) b += 6;
                if (f.retreat) b -= 6;
                if (f.sacrificeCp >= 100) b += Math.min(f.sacrificeCp / 10, 25);
                break;
            case ENDGAME:
                if (f.evenTrade) { b += engineCp >= -30 ? 22 : -10; if (engineCp >= -30) note(reason, "Abtausch Richtung Endspiel"); }
                if (f.queenTrade) { b += engineCp >= -30 ? 45 : -15; if (engineCp >= -30) note(reason, "Damentausch"); }
                if (f.passedRank > 0) { b += f.passedRank * (f.endgame ? 9 : 5); note(reason, "Freibauer"); }
                if (f.kingActivates) { b += 18; note(reason, "aktiver Koenig"); }
                b -= 8 * f.doubledDelta + 6 * f.isolatedDelta;
                if (f.sacrificeCp >= 100) b -= 20;
                break;
            default: break;
        }
        return b;
    }

    // ====================================================================== Merkmale

    static Features features(GameState before, Move move) {
        Features f = new Features();
        Side us = before.getTurn(), them = us.opposite();
        Piece mover = before.get(move.fromRow, move.fromCol);
        Piece victim = move.enPassant ? new Piece(PieceType.PAWN, them) : before.get(move.toRow, move.toCol);
        GameState after = before.copy();
        after.makeMove(move);
        PieceType type = mover.getType();
        int moverValue = AggressionScorer.value(type), victimValue = victim == null ? 0 : AggressionScorer.value(victim.getType());

        int material = nonPawn(before, Side.WHITE) + nonPawn(before, Side.BLACK);
        f.endgame = material <= 2600 || (count(before, PieceType.QUEEN) == 0 && material <= 3300);
        f.opening = before.getFullmoveNumber() <= 12;

        f.check = after.isInCheck(them);
        f.castle = move.castle;
        f.capture = victim != null;
        f.replies = after.legalMoves().size();
        boolean recapture = after.isAttacked(move.toRow, move.toCol, them);
        f.queenTrade = victim != null && type == PieceType.QUEEN && victim.getType() == PieceType.QUEEN;
        f.evenTrade = !f.queenTrade && victim != null && victimValue >= 300 && Math.abs(moverValue - victimValue) <= 50 && recapture;
        f.bishopPairLost = type == PieceType.BISHOP && victim != null && victim.getType() == PieceType.KNIGHT
                && count(before, us, PieceType.BISHOP) >= 2 && recapture;

        // Opfer (gleiche Naeherung wie AggressionScorer): gedeckte Figuren zaehlen nur, wenn ein
        // billigerer Angreifer (Bauer ~100, sonst ~300) sie schlagen kann.
        if (type != PieceType.KING && recapture) {
            int offered = moverValue - victimValue;
            boolean defended = after.isAttacked(move.toRow, move.toCol, us);
            int cheapest = cheapestAttacker(after, move.toRow, move.toCol, them, defended);
            if (offered >= 100 && cheapest >= 0 && (!defended || cheapest < moverValue)) f.sacrificeCp = offered;
        }

        // Koenigsangriff
        int[] enemyKing = king(after, them);
        if (enemyKing != null && type != PieceType.KING) {
            int d0 = dist(move.fromRow, move.fromCol, enemyKing[0], enemyKing[1]);
            int d1 = dist(move.toRow, move.toCol, enemyKing[0], enemyKing[1]);
            if (d1 < d0 && d1 <= 3) f.kingAttack += (4 - d1) * 4;
            if (type == PieceType.PAWN && Math.abs(move.toCol - enemyKing[1]) <= 1 && move.fromCol == move.toCol) f.kingAttack += 8;
        }

        // Rueckzug
        if (type != PieceType.PAWN && victim == null && !f.check && !f.castle)
            f.retreat = us == Side.WHITE ? move.toRow > move.fromRow : move.toRow < move.fromRow;

        // Entwicklung und Zentrum
        int home = us == Side.WHITE ? 7 : 0;
        if (f.opening && (type == PieceType.KNIGHT || type == PieceType.BISHOP) && move.fromRow == home && move.toRow != home) f.development = 1;
        f.earlyQueen = type == PieceType.QUEEN && before.getFullmoveNumber() <= 6 && victim == null;
        boolean central = move.toCol >= 2 && move.toCol <= 5 && move.toRow >= 2 && move.toRow <= 5;
        boolean core = move.toCol >= 3 && move.toCol <= 4 && move.toRow >= 3 && move.toRow <= 4;
        if (type == PieceType.PAWN && core) f.center = 2;
        else if (type == PieceType.PAWN && central && (move.toRow == 3 || move.toRow == 4)) f.center = 1;
        else if ((type == PieceType.KNIGHT || type == PieceType.BISHOP) && central && !f.retreat) f.center = 1;

        // Vorposten: in der gegnerischen Haelfte, von eigenem Bauern gedeckt, von keinem gegnerischen Bauern angreifbar
        if (type == PieceType.KNIGHT || type == PieceType.BISHOP) {
            boolean enemyHalf = us == Side.WHITE ? move.toRow <= 3 : move.toRow >= 4;
            if (enemyHalf && pawnAttacks(after, move.toRow, move.toCol, us) && !pawnCanChallenge(after, move.toRow, move.toCol, them))
                f.outpost = true;
        }

        // Bedrohte eigene Figuren: vorher haengend, danach gedeckt oder nicht mehr angegriffen
        f.defended = Math.max(0, hanging(before, us) - hanging(after, us));

        // Koenigsstellung: Bauernzug vor dem eigenen, rochierten Koenig
        int[] ownKing = king(before, us);
        if (type == PieceType.PAWN && ownKing != null && ownKing[0] == home && (ownKing[1] <= 2 || ownKing[1] >= 6)
                && Math.abs(move.fromCol - ownKing[1]) <= 1 && victim == null) f.weakensKing = true;

        // Bauernstruktur
        f.doubledDelta = doubled(after, us) - doubled(before, us);
        f.isolatedDelta = isolated(after, us) - isolated(before, us);

        // Freibauer
        if (type == PieceType.PAWN && isPassed(after, move.toRow, move.toCol, us))
            f.passedRank = us == Side.WHITE ? 7 - move.toRow : move.toRow;   // 2..7
        if (f.passedRank > 0) f.passedRank = Math.max(1, f.passedRank - 1);

        // Raumgewinn: Bauernvorstoss ueber die Mitte, ohne Schlagen
        if (type == PieceType.PAWN && victim == null) {
            int rel = us == Side.WHITE ? 7 - move.toRow : move.toRow;          // 3 = vierte Reihe
            f.spaceGain = rel >= 4 || (rel == 3 && move.toCol >= 2 && move.toCol <= 5 && !f.weakensKing);
        }

        // Ragebait-Merkmale
        f.underpromotion = move.promotion != null && move.promotion != PieceType.QUEEN;
        f.pawnGrab = victim != null && victim.getType() == PieceType.PAWN;
        if (type == PieceType.PAWN && victim == null && (move.toCol == 0 || move.toCol == 7)) {
            int rel = us == Side.WHITE ? 7 - move.toRow : move.toRow;
            f.harry = rel >= 3;
        }
        f.kingWalk = type == PieceType.KING && !move.castle && !f.endgame
                && (us == Side.WHITE ? move.toRow < move.fromRow : move.toRow > move.fromRow);
        Piece moved = after.get(move.toRow, move.toCol);
        if (moved != null && moved.getType() != PieceType.KING) {
            int movedValue = AggressionScorer.value(moved.getType());
            for (int[] sq : attacksFrom(after, move.toRow, move.toCol)) {
                Piece t = after.get(sq[0], sq[1]);
                if (t == null || t.getSide() != them) continue;
                int tv = t.getType() == PieceType.KING ? 10000 : AggressionScorer.value(t.getType());
                if (t.getType() == PieceType.QUEEN && moved.getType() != PieceType.QUEEN
                        && !(victim != null && victim.getType() == PieceType.QUEEN)) f.queenHunt = true;
                if (tv > movedValue || (tv >= 300 && !after.isAttacked(sq[0], sq[1], them))) f.forkTargets++;
            }
            if (f.forkTargets < 2) f.forkTargets = 0;
            f.pin = pins(after, move.toRow, move.toCol);
        }

        // Koenigsaktivitaet im Endspiel
        if (type == PieceType.KING && f.endgame && !move.castle) {
            double c0 = Math.abs(3.5 - move.fromRow) + Math.abs(3.5 - move.fromCol);
            double c1 = Math.abs(3.5 - move.toRow) + Math.abs(3.5 - move.toCol);
            f.kingActivates = c1 < c0;
        }
        return f;
    }

    // ====================================================================== Hilfen

    private static final int[][] KNIGHT = {{1,2},{2,1},{-1,2},{-2,1},{1,-2},{2,-1},{-1,-2},{-2,-1}};
    private static final int[][] DIAG = {{1,1},{1,-1},{-1,1},{-1,-1}};
    private static final int[][] ORTHO = {{1,0},{-1,0},{0,1},{0,-1}};

    /** Felder, die die Figur auf (r,c) angreift (bei Langschrittlern bis einschliesslich der ersten Figur). */
    static java.util.List<int[]> attacksFrom(GameState s, int r, int c) {
        java.util.List<int[]> out = new java.util.ArrayList<int[]>();
        Piece p = s.get(r, c);
        if (p == null) return out;
        switch (p.getType()) {
            case PAWN: {
                int dr = p.getSide() == Side.WHITE ? -1 : 1;
                for (int dc = -1; dc <= 1; dc += 2) if (on(r + dr, c + dc)) out.add(new int[]{r + dr, c + dc});
                break;
            }
            case KNIGHT:
                for (int[] d : KNIGHT) if (on(r + d[0], c + d[1])) out.add(new int[]{r + d[0], c + d[1]});
                break;
            case KING:
                for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++)
                    if ((dr != 0 || dc != 0) && on(r + dr, c + dc)) out.add(new int[]{r + dr, c + dc});
                break;
            default:
                for (int[] d : directions(p.getType())) {
                    int rr = r + d[0], cc = c + d[1];
                    while (on(rr, cc)) {
                        out.add(new int[]{rr, cc});
                        if (s.get(rr, cc) != null) break;
                        rr += d[0]; cc += d[1];
                    }
                }
        }
        return out;
    }

    /**
     * Wert des billigsten gegnerischen Schlagenden auf (r,c), -1 = keiner. Der Koenig zaehlt nur,
     * wenn das Feld nicht gedeckt ist (dann mit Wert 0).
     */
    private static int cheapestAttacker(GameState s, int r, int c, Side by, boolean defended) {
        int best = -1;
        for (int rr = 0; rr < 8; rr++) for (int cc = 0; cc < 8; cc++) {
            Piece p = s.get(rr, cc);
            if (p == null || p.getSide() != by) continue;
            boolean hits = false;
            for (int[] sq : attacksFrom(s, rr, cc)) if (sq[0] == r && sq[1] == c) { hits = true; break; }
            if (!hits) continue;
            int v = p.getType() == PieceType.KING ? (defended ? -1 : 0) : AggressionScorer.value(p.getType());
            if (v >= 0 && (best < 0 || v < best)) best = v;
        }
        return best;
    }

    /** Fesselt die Langschrittlerin auf (r,c) eine gegnerische Figur vor einer wertvolleren? */
    private static boolean pins(GameState s, int r, int c) {
        Piece p = s.get(r, c);
        if (p == null) return false;
        for (int[] d : directions(p.getType())) {
            int rr = r + d[0], cc = c + d[1];
            Piece first = null;
            while (on(rr, cc)) {
                Piece q = s.get(rr, cc);
                if (q != null) {
                    if (q.getSide() == p.getSide()) break;
                    if (first == null) {
                        if (q.getType() == PieceType.KING || q.getType() == PieceType.PAWN) break;   // nur Figuren fesseln
                        first = q;
                    }
                    else {
                        int behind = q.getType() == PieceType.KING ? 10000 : AggressionScorer.value(q.getType());
                        if (behind > AggressionScorer.value(first.getType())) return true;
                        break;
                    }
                }
                rr += d[0]; cc += d[1];
            }
        }
        return false;
    }

    private static int[][] directions(PieceType t) {
        if (t == PieceType.BISHOP) return DIAG;
        if (t == PieceType.ROOK) return ORTHO;
        if (t == PieceType.QUEEN) return new int[][]{{1,1},{1,-1},{-1,1},{-1,-1},{1,0},{-1,0},{0,1},{0,-1}};
        return new int[0][];
    }

    private static boolean on(int r, int c) { return r >= 0 && r < 8 && c >= 0 && c < 8; }

    private static void note(StringBuilder reason, String text) {
        if (reason == null || reason.indexOf(text) >= 0) return;
        if (reason.length() > 0) reason.append(", ");
        reason.append(text);
    }

    private static int nonPawn(GameState s, Side side) {
        int sum = 0;
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p != null && p.getSide() == side && p.getType() != PieceType.PAWN && p.getType() != PieceType.KING)
                sum += AggressionScorer.value(p.getType());
        }
        return sum;
    }

    private static int count(GameState s, PieceType t) { return count(s, Side.WHITE, t) + count(s, Side.BLACK, t); }

    private static int count(GameState s, Side side, PieceType t) {
        int n = 0;
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p != null && p.getSide() == side && p.getType() == t) n++;
        }
        return n;
    }

    private static int[] king(GameState s, Side side) {
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p != null && p.getSide() == side && p.getType() == PieceType.KING) return new int[]{r, c};
        }
        return null;
    }

    private static int dist(int r1, int c1, int r2, int c2) { return Math.max(Math.abs(r1 - r2), Math.abs(c1 - c2)); }

    /** Greift ein Bauer der Seite 'by' das Feld an? */
    static boolean pawnAttacks(GameState s, int row, int col, Side by) {
        int pr = by == Side.WHITE ? row + 1 : row - 1;
        for (int dc = -1; dc <= 1; dc += 2) {
            Piece p = s.get(pr, col + dc);
            if (p != null && p.getSide() == by && p.getType() == PieceType.PAWN) return true;
        }
        return false;
    }

    /** Kann ein Bauer von 'by' spaeter das Feld angreifen (Bauer auf Nachbarlinie hinter dem Feld)? */
    private static boolean pawnCanChallenge(GameState s, int row, int col, Side by) {
        for (int dc = -1; dc <= 1; dc += 2) {
            int c = col + dc;
            if (c < 0 || c > 7) continue;
            for (int r = 0; r < 8; r++) {
                Piece p = s.get(r, c);
                if (p == null || p.getSide() != by || p.getType() != PieceType.PAWN) continue;
                // Schwarze Bauern ziehen nach unten (Reihe steigt), weisse nach oben
                if (by == Side.BLACK ? r < row : r > row) return true;
            }
        }
        return false;
    }

    private static boolean isPassed(GameState s, int row, int col, Side us) {
        for (int c = col - 1; c <= col + 1; c++) {
            if (c < 0 || c > 7) continue;
            for (int r = 0; r < 8; r++) {
                Piece p = s.get(r, c);
                if (p == null || p.getSide() == us || p.getType() != PieceType.PAWN) continue;
                boolean ahead = us == Side.WHITE ? r < row : r > row;
                if (ahead) return false;
            }
        }
        return true;
    }

    /** Eigene Figuren (ohne Bauern/Koenig), die angegriffen und nicht gedeckt sind. */
    private static int hanging(GameState s, Side us) {
        int n = 0;
        Side them = us.opposite();
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = s.get(r, c);
            if (p == null || p.getSide() != us || p.getType() == PieceType.PAWN || p.getType() == PieceType.KING) continue;
            if (s.isAttacked(r, c, them) && (!s.isAttacked(r, c, us) || pawnAttacks(s, r, c, them))) n++;
        }
        return n;
    }

    private static int doubled(GameState s, Side us) {
        int n = 0;
        for (int c = 0; c < 8; c++) {
            int k = 0;
            for (int r = 0; r < 8; r++) { Piece p = s.get(r, c); if (p != null && p.getSide() == us && p.getType() == PieceType.PAWN) k++; }
            if (k > 1) n += k - 1;
        }
        return n;
    }

    private static int isolated(GameState s, Side us) {
        int[] files = new int[8];
        for (int c = 0; c < 8; c++) for (int r = 0; r < 8; r++) {
            Piece p = s.get(r, c);
            if (p != null && p.getSide() == us && p.getType() == PieceType.PAWN) files[c]++;
        }
        int n = 0;
        for (int c = 0; c < 8; c++)
            if (files[c] > 0 && (c == 0 || files[c - 1] == 0) && (c == 7 || files[c + 1] == 0)) n += files[c];
        return n;
    }
}
