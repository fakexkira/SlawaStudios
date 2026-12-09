/**
 * Schnelles Brett fuer die interne Engine.
 *
 * Felder: 0 = a8 ... 63 = h1 (gleiche Reihenfolge wie GameState: Zeile * 8 + Spalte).
 * Figuren: Typ (1..6) | Farbe << 3  (Farbe 0 = Weiss, 1 = Schwarz).
 * Zuege sind ints: von | nach << 6 | Umwandlung << 12 | Flag << 15.
 *
 * Anders als GameState wird hier nichts kopiert: Zuege werden ausgefuehrt und
 * wieder zurueckgenommen (make/unmake). Das macht die Suche etwa 50-100x schneller.
 */
final class FastBoard {
    static final int PAWN = 1, KNIGHT = 2, BISHOP = 3, ROOK = 4, QUEEN = 5, KING = 6;
    static final int WHITE = 0, BLACK = 1;
    static final int FLAG_NONE = 0, FLAG_EP = 1, FLAG_CASTLE = 2, FLAG_DOUBLE = 3;
    static final int CASTLE_WK = 1, CASTLE_WQ = 2, CASTLE_BK = 4, CASTLE_BQ = 8;
    static final int MAX_STACK = 1024;

    final int[] sq = new int[64];
    int side;
    int castle;
    int ep = -1;
    int halfmove;
    int fullmove = 1;
    long hash;
    final int[] kingSq = new int[2];

    private final int[] stMove = new int[MAX_STACK];
    private final int[] stCaptured = new int[MAX_STACK];
    private final int[] stCastle = new int[MAX_STACK];
    private final int[] stEp = new int[MAX_STACK];
    private final int[] stHalf = new int[MAX_STACK];
    private final long[] stHash = new long[MAX_STACK];
    /** Hashes aller bisherigen Stellungen (Partie + Suchpfad) fuer Wiederholungen. */
    final long[] history = new long[MAX_STACK];
    int histLen;
    private int sp;

    // ------------------------------------------------------------------ Tabellen
    static final int[][] KNIGHT_TARGETS = new int[64][];
    static final int[][] KING_TARGETS = new int[64][];
    /** RAYS[feld][richtung]: Felder entlang der Richtung. 0-3 gerade, 4-7 diagonal. */
    static final int[][][] RAYS = new int[64][8][];
    /** PAWN_ATTACKERS[farbe][feld]: Felder, von denen ein Bauer dieser Farbe das Feld angreift. */
    static final int[][][] PAWN_ATTACKERS = new int[2][64][];
    static final int[] CASTLE_MASK = new int[64];
    static final long[][] Z_PIECE = new long[16][64];
    static final long[] Z_CASTLE = new long[16];
    static final long[] Z_EP = new long[8];
    static final long Z_SIDE;

    static {
        int[][] kn = {{1,2},{2,1},{2,-1},{1,-2},{-1,-2},{-2,-1},{-2,1},{-1,2}};
        int[][] dirs = {{-1,0},{1,0},{0,1},{0,-1},{-1,-1},{-1,1},{1,-1},{1,1}};
        for (int s = 0; s < 64; s++) {
            int r = s >> 3, c = s & 7;
            int[] tmp = new int[8]; int n = 0;
            for (int[] d : kn) { int rr = r + d[0], cc = c + d[1]; if (in(rr, cc)) tmp[n++] = rr * 8 + cc; }
            KNIGHT_TARGETS[s] = java.util.Arrays.copyOf(tmp, n);
            n = 0;
            for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                if (in(r + dr, c + dc)) tmp[n++] = (r + dr) * 8 + c + dc;
            }
            KING_TARGETS[s] = java.util.Arrays.copyOf(tmp, n);
            for (int d = 0; d < 8; d++) {
                int[] ray = new int[8]; int m = 0;
                int rr = r + dirs[d][0], cc = c + dirs[d][1];
                while (in(rr, cc)) { ray[m++] = rr * 8 + cc; rr += dirs[d][0]; cc += dirs[d][1]; }
                RAYS[s][d] = java.util.Arrays.copyOf(ray, m);
            }
            // Weisser Bauer auf p greift p-9 / p-7 an  ->  Angreifer von s stehen eine Reihe tiefer (r+1).
            n = 0;
            if (in(r + 1, c - 1)) tmp[n++] = (r + 1) * 8 + c - 1;
            if (in(r + 1, c + 1)) tmp[n++] = (r + 1) * 8 + c + 1;
            PAWN_ATTACKERS[WHITE][s] = java.util.Arrays.copyOf(tmp, n);
            n = 0;
            if (in(r - 1, c - 1)) tmp[n++] = (r - 1) * 8 + c - 1;
            if (in(r - 1, c + 1)) tmp[n++] = (r - 1) * 8 + c + 1;
            PAWN_ATTACKERS[BLACK][s] = java.util.Arrays.copyOf(tmp, n);
            CASTLE_MASK[s] = 15;
        }
        CASTLE_MASK[56] &= ~CASTLE_WQ; CASTLE_MASK[63] &= ~CASTLE_WK; CASTLE_MASK[60] &= ~(CASTLE_WK | CASTLE_WQ);
        CASTLE_MASK[0] &= ~CASTLE_BQ; CASTLE_MASK[7] &= ~CASTLE_BK; CASTLE_MASK[4] &= ~(CASTLE_BK | CASTLE_BQ);
        java.util.Random rnd = new java.util.Random(0x5EEDC0FFEEL);
        for (int p = 0; p < 16; p++) for (int s = 0; s < 64; s++) Z_PIECE[p][s] = rnd.nextLong();
        for (int i = 0; i < 16; i++) Z_CASTLE[i] = rnd.nextLong();
        for (int i = 0; i < 8; i++) Z_EP[i] = rnd.nextLong();
        Z_SIDE = rnd.nextLong();
    }

    private static boolean in(int r, int c) { return r >= 0 && r < 8 && c >= 0 && c < 8; }

    static int type(int piece) { return piece & 7; }
    static int color(int piece) { return piece >> 3; }
    static int make(int type, int color) { return type | (color << 3); }

    static int from(int m) { return m & 63; }
    static int to(int m) { return (m >> 6) & 63; }
    static int promo(int m) { return (m >> 12) & 7; }
    static int flag(int m) { return (m >> 15) & 3; }
    static int encode(int from, int to, int promo, int flag) { return from | (to << 6) | (promo << 12) | (flag << 15); }

    // ------------------------------------------------------------------ Aufbau
    static FastBoard fromFen(String fen) {
        FastBoard b = new FastBoard();
        String[] x = fen.trim().split("\\s+");
        int s = 0;
        for (int i = 0; i < x[0].length(); i++) {
            char ch = x[0].charAt(i);
            if (ch == '/') continue;
            if (Character.isDigit(ch)) { s += ch - '0'; continue; }
            int color = Character.isUpperCase(ch) ? WHITE : BLACK;
            int t = "pnbrqk".indexOf(Character.toLowerCase(ch)) + 1;
            b.sq[s] = make(t, color);
            if (t == KING) b.kingSq[color] = s;
            s++;
        }
        b.side = x.length > 1 && x[1].equals("b") ? BLACK : WHITE;
        String c = x.length > 2 ? x[2] : "-";
        if (c.contains("K")) b.castle |= CASTLE_WK;
        if (c.contains("Q")) b.castle |= CASTLE_WQ;
        if (c.contains("k")) b.castle |= CASTLE_BK;
        if (c.contains("q")) b.castle |= CASTLE_BQ;
        if (x.length > 3 && !x[3].equals("-")) b.ep = ('8' - x[3].charAt(1)) * 8 + (x[3].charAt(0) - 'a');
        b.halfmove = x.length > 4 ? Integer.parseInt(x[4]) : 0;
        b.fullmove = x.length > 5 ? Integer.parseInt(x[5]) : 1;
        b.hash = b.computeHash();
        b.history[b.histLen++] = b.hash;
        return b;
    }

    /** Uebernimmt Stellung und Zugfolge (fuer Wiederholungserkennung) aus einem GameState. */
    static FastBoard fromGameState(GameState state) {
        FastBoard b = fromFen(state.getStartFen());
        for (String uci : state.getMoveHistory()) {
            int m = b.parseUci(uci);
            if (m == 0) return fromFen(Fen.encode(state));
            b.makeMove(m);
        }
        // Stack fuer die Suche wieder freigeben, Historie behalten.
        b.sp = 0;
        return b;
    }

    long computeHash() {
        long h = 0;
        for (int s = 0; s < 64; s++) if (sq[s] != 0) h ^= Z_PIECE[sq[s]][s];
        h ^= Z_CASTLE[castle];
        if (ep >= 0) h ^= Z_EP[ep & 7];
        if (side == BLACK) h ^= Z_SIDE;
        return h;
    }

    // ------------------------------------------------------------------ Angriffe
    boolean isAttacked(int s, int by) {
        for (int p : PAWN_ATTACKERS[by][s]) if (sq[p] == make(PAWN, by)) return true;
        int knight = make(KNIGHT, by);
        for (int t : KNIGHT_TARGETS[s]) if (sq[t] == knight) return true;
        int king = make(KING, by);
        for (int t : KING_TARGETS[s]) if (sq[t] == king) return true;
        int rook = make(ROOK, by), bishop = make(BISHOP, by), queen = make(QUEEN, by);
        int[][] rays = RAYS[s];
        for (int d = 0; d < 4; d++) {
            for (int t : rays[d]) {
                int p = sq[t];
                if (p != 0) { if (p == rook || p == queen) return true; break; }
            }
        }
        for (int d = 4; d < 8; d++) {
            for (int t : rays[d]) {
                int p = sq[t];
                if (p != 0) { if (p == bishop || p == queen) return true; break; }
            }
        }
        return false;
    }

    boolean inCheck() { return isAttacked(kingSq[side], side ^ 1); }
    boolean inCheck(int color) { return isAttacked(kingSq[color], color ^ 1); }

    // ------------------------------------------------------------------ Zuggenerierung
    /** Pseudo-legale Zuege; capturesOnly fuer die Ruhesuche. Rueckgabe: Anzahl. */
    int generate(int[] out, boolean capturesOnly) {
        int n = 0, us = side, them = us ^ 1;
        int forward = us == WHITE ? -8 : 8;
        int startRow = us == WHITE ? 6 : 1, promoRow = us == WHITE ? 0 : 7;
        for (int s = 0; s < 64; s++) {
            int p = sq[s];
            if (p == 0 || color(p) != us) continue;
            int t = type(p);
            if (t == PAWN) {
                int r = s >> 3, c = s & 7;
                int one = s + forward;
                int oneRow = one >> 3;
                if (sq[one] == 0) {
                    if (oneRow == promoRow) {
                        n = addPromos(out, n, s, one, capturesOnly);
                    } else if (!capturesOnly) {
                        out[n++] = encode(s, one, 0, FLAG_NONE);
                        if (r == startRow && sq[one + forward] == 0) out[n++] = encode(s, one + forward, 0, FLAG_DOUBLE);
                    }
                }
                for (int dc = -1; dc <= 1; dc += 2) {
                    int cc = c + dc;
                    if (cc < 0 || cc > 7) continue;
                    int target = one + dc;
                    int victim = sq[target];
                    if (victim != 0 && color(victim) == them) {
                        if (oneRow == promoRow) n = addPromos(out, n, s, target, false);
                        else out[n++] = encode(s, target, 0, FLAG_NONE);
                    } else if (target == ep) {
                        out[n++] = encode(s, target, 0, FLAG_EP);
                    }
                }
            } else if (t == KNIGHT) {
                for (int to : KNIGHT_TARGETS[s]) n = addStep(out, n, s, to, them, capturesOnly);
            } else if (t == KING) {
                for (int to : KING_TARGETS[s]) n = addStep(out, n, s, to, them, capturesOnly);
                if (!capturesOnly) n = addCastles(out, n, s);
            } else {
                int d0 = t == BISHOP ? 4 : 0, d1 = t == ROOK ? 4 : 8;
                for (int d = d0; d < d1; d++) {
                    for (int to : RAYS[s][d]) {
                        int v = sq[to];
                        if (v == 0) { if (!capturesOnly) out[n++] = encode(s, to, 0, FLAG_NONE); }
                        else { if (color(v) == them) out[n++] = encode(s, to, 0, FLAG_NONE); break; }
                    }
                }
            }
        }
        return n;
    }

    private static int addPromos(int[] out, int n, int from, int to, boolean queenOnly) {
        out[n++] = encode(from, to, QUEEN, FLAG_NONE);
        if (!queenOnly) {
            out[n++] = encode(from, to, KNIGHT, FLAG_NONE);
            out[n++] = encode(from, to, ROOK, FLAG_NONE);
            out[n++] = encode(from, to, BISHOP, FLAG_NONE);
        }
        return n;
    }

    private int addStep(int[] out, int n, int from, int to, int them, boolean capturesOnly) {
        int v = sq[to];
        if (v == 0) { if (!capturesOnly) out[n++] = encode(from, to, 0, FLAG_NONE); }
        else if (color(v) == them) out[n++] = encode(from, to, 0, FLAG_NONE);
        return n;
    }

    private int addCastles(int[] out, int n, int k) {
        int us = side, them = us ^ 1;
        if (us == WHITE && k == 60) {
            if ((castle & CASTLE_WK) != 0 && sq[61] == 0 && sq[62] == 0 && sq[63] == make(ROOK, WHITE)
                    && !isAttacked(60, them) && !isAttacked(61, them))
                out[n++] = encode(60, 62, 0, FLAG_CASTLE);
            if ((castle & CASTLE_WQ) != 0 && sq[59] == 0 && sq[58] == 0 && sq[57] == 0 && sq[56] == make(ROOK, WHITE)
                    && !isAttacked(60, them) && !isAttacked(59, them))
                out[n++] = encode(60, 58, 0, FLAG_CASTLE);
        } else if (us == BLACK && k == 4) {
            if ((castle & CASTLE_BK) != 0 && sq[5] == 0 && sq[6] == 0 && sq[7] == make(ROOK, BLACK)
                    && !isAttacked(4, them) && !isAttacked(5, them))
                out[n++] = encode(4, 6, 0, FLAG_CASTLE);
            if ((castle & CASTLE_BQ) != 0 && sq[3] == 0 && sq[2] == 0 && sq[1] == 0 && sq[0] == make(ROOK, BLACK)
                    && !isAttacked(4, them) && !isAttacked(3, them))
                out[n++] = encode(4, 2, 0, FLAG_CASTLE);
        }
        return n;
    }

    /** Nur legale Zuege (fuer Wurzel, Tests und Umrechnung). */
    int generateLegal(int[] out) {
        int[] tmp = new int[256];
        int n = generate(tmp, false), k = 0;
        for (int i = 0; i < n; i++) {
            if (makeMove(tmp[i])) { unmakeMove(); out[k++] = tmp[i]; }
        }
        return k;
    }

    // ------------------------------------------------------------------ Ausfuehren
    /** Fuehrt einen pseudo-legalen Zug aus. Liefert false (und nimmt ihn zurueck), wenn er illegal war. */
    boolean makeMove(int m) {
        int from = from(m), to = to(m), fl = flag(m), pr = promo(m);
        int piece = sq[from], us = side, them = us ^ 1;
        int capSq = fl == FLAG_EP ? (us == WHITE ? to + 8 : to - 8) : to;
        int captured = sq[capSq];

        stMove[sp] = m; stCaptured[sp] = captured; stCastle[sp] = castle; stEp[sp] = ep;
        stHalf[sp] = halfmove; stHash[sp] = hash; sp++;

        long h = hash;
        if (ep >= 0) h ^= Z_EP[ep & 7];
        h ^= Z_CASTLE[castle];
        if (captured != 0) { h ^= Z_PIECE[captured][capSq]; sq[capSq] = 0; }
        h ^= Z_PIECE[piece][from];
        sq[from] = 0;
        int placed = pr != 0 ? make(pr, us) : piece;
        sq[to] = placed;
        h ^= Z_PIECE[placed][to];
        if (type(piece) == KING) kingSq[us] = to;
        if (fl == FLAG_CASTLE) {
            int rf, rt;
            if (to == 62) { rf = 63; rt = 61; } else if (to == 58) { rf = 56; rt = 59; }
            else if (to == 6) { rf = 7; rt = 5; } else { rf = 0; rt = 3; }
            int rook = sq[rf];
            sq[rf] = 0; sq[rt] = rook;
            h ^= Z_PIECE[rook][rf] ^ Z_PIECE[rook][rt];
        }
        castle &= CASTLE_MASK[from] & CASTLE_MASK[to];
        h ^= Z_CASTLE[castle];
        ep = -1;
        if (fl == FLAG_DOUBLE) { ep = (from + to) >> 1; h ^= Z_EP[ep & 7]; }
        halfmove = (type(piece) == PAWN || captured != 0) ? 0 : halfmove + 1;
        if (us == BLACK) fullmove++;
        side = them;
        h ^= Z_SIDE;
        hash = h;
        history[histLen++] = h;
        if (isAttacked(kingSq[us], them)) { unmakeMove(); return false; }
        return true;
    }

    void unmakeMove() {
        sp--;
        histLen--;
        int m = stMove[sp];
        int from = from(m), to = to(m), fl = flag(m), pr = promo(m);
        side ^= 1;
        int us = side;
        int piece = sq[to];
        if (pr != 0) piece = make(PAWN, us);
        sq[from] = piece;
        sq[to] = 0;
        if (type(piece) == KING) kingSq[us] = from;
        int captured = stCaptured[sp];
        if (captured != 0) {
            int capSq = fl == FLAG_EP ? (us == WHITE ? to + 8 : to - 8) : to;
            sq[capSq] = captured;
        }
        if (fl == FLAG_CASTLE) {
            int rf, rt;
            if (to == 62) { rf = 63; rt = 61; } else if (to == 58) { rf = 56; rt = 59; }
            else if (to == 6) { rf = 7; rt = 5; } else { rf = 0; rt = 3; }
            sq[rf] = sq[rt]; sq[rt] = 0;
        }
        castle = stCastle[sp]; ep = stEp[sp]; halfmove = stHalf[sp]; hash = stHash[sp];
        if (us == BLACK) fullmove--;
    }

    void makeNull() {
        stMove[sp] = 0; stCaptured[sp] = 0; stCastle[sp] = castle; stEp[sp] = ep;
        stHalf[sp] = halfmove; stHash[sp] = hash; sp++;
        long h = hash;
        if (ep >= 0) h ^= Z_EP[ep & 7];
        ep = -1;
        side ^= 1;
        h ^= Z_SIDE;
        hash = h;
        halfmove++;
        history[histLen++] = h;
    }

    void unmakeNull() {
        sp--; histLen--;
        side ^= 1;
        castle = stCastle[sp]; ep = stEp[sp]; halfmove = stHalf[sp]; hash = stHash[sp];
    }

    int lastCaptured() { return sp > 0 ? stCaptured[sp - 1] : 0; }

    /** Wiederholung seit dem letzten unumkehrbaren Zug (ein Vorkommen reicht in der Suche). */
    boolean isRepetition() {
        int stop = Math.max(0, histLen - 1 - halfmove);
        for (int i = histLen - 3; i >= stop; i -= 2) if (history[i] == hash) return true;
        return false;
    }

    boolean hasNonPawnMaterial(int color) {
        for (int s = 0; s < 64; s++) {
            int p = sq[s];
            if (p != 0 && color(p) == color) {
                int t = type(p);
                if (t != PAWN && t != KING) return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ UCI
    static String toUci(int m) {
        String s = Move.square(from(m) >> 3, from(m) & 7) + Move.square(to(m) >> 3, to(m) & 7);
        int p = promo(m);
        if (p != 0) s += " nbrq".charAt(p - 1);
        return s;
    }

    int parseUci(String uci) {
        int[] moves = new int[256];
        int n = generateLegal(moves);
        for (int i = 0; i < n; i++) if (toUci(moves[i]).equals(uci)) return moves[i];
        return 0;
    }

    Move toMove(int m, GameState state) { return Move.fromUci(toUci(m), state); }
}
