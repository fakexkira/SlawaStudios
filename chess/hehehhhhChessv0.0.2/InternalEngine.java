/**
 * Eigene Schach-Engine in reinem Java (Ersatz, falls Stockfish fehlt, und fuer niedrige Stufen).
 *
 * Suche: iterative Vertiefung, Aspirationsfenster, PVS/Alpha-Beta, Transpositionstabelle,
 * Nullzug, Late-Move-Reductions, Futility- und Late-Move-Pruning, Killer- und History-Heuristik,
 * Ruhesuche mit Delta-Pruning, Schachverlaengerung, Wiederholungs- und 50-Zuege-Erkennung.
 *
 * Bewertung: PeSTO-Figurentabellen (Mittel-/Endspiel ueberblendet), Mobilitaet, Koenigsangriff,
 * Bauernschild, Bauernstruktur (Freibauern, Doppel-, Isolani), Laeuferpaar, offene Linien.
 * "aggression" verstaerkt den eigenen Koenigsangriff und "contempt" vermeidet Remis.
 */
final class InternalEngine {
    static final int INF = 32000, MATE = 31000, MATE_BOUND = 30000, MAX_PLY = 96;

    /** Parameter einer Suche. */
    static final class Params {
        long timeMs = 3000;          // Zielzeit
        long hardTimeMs = 6000;      // absolute Obergrenze
        int maxDepth = 64;
        int noiseCp = 0;             // Zufallsrauschen in der Bewertung (schwaechere Stufen)
        int aggression = 0;          // 0..100: Gewicht des eigenen Koenigsangriffs
        int contempt = 0;            // Centipawns, um die Remis fuer die Engine schlechter bewertet wird
        int multiPv = 1;             // so viele beste Varianten werden exakt bewertet
        /** true: klare Zuege schneller, unklare laenger (Spiel). false: feste Zeit/Tiefe (Analyse). */
        boolean adaptive = false;
        /** != null: nur diese Wurzelzuege untersuchen (wie UCI "searchmoves"). */
        int[] searchMoves;
    }

    /** Eine Variante an der Wurzel (Bewertung aus Sicht der Seite am Zug). */
    static final class Line {
        int move;
        int score;
        int depth;
        String pv = "";
        boolean mate() { return Math.abs(score) >= MATE_BOUND; }
        /** Matt in n Zuegen (> 0: Seite am Zug setzt matt), sonst 0. */
        int mateIn() {
            if (!mate()) return 0;
            int plies = MATE - Math.abs(score);
            return (score > 0 ? 1 : -1) * ((plies + 1) / 2);
        }
    }

    /** Ergebnis einer Suche (Bewertung aus Sicht der Seite am Zug). */
    static final class Result {
        int move;
        int score;
        int depth;
        long nodes;
        long timeMs;
        String pv = "";
        /** Klarer Zug (alle Alternativen deutlich schlechter): wurde schneller gespielt. */
        boolean easy;
        /** Wie oft der beste Zug zwischen den Iterationen gewechselt hat (Mass fuer Komplexitaet). */
        int bestChanges;
        /** Bei multiPv > 1: die besten Varianten, sortiert. */
        final java.util.List<Line> lines = new java.util.ArrayList<Line>();
        boolean mate() { return Math.abs(score) >= MATE_BOUND; }
    }

    interface Listener { void info(Result partial); }

    private static final int TT_BITS = 20;
    private static final int TT_SIZE = 1 << TT_BITS;
    private static final int TT_EXACT = 0, TT_LOWER = 1, TT_UPPER = 2;
    private final long[] ttKey = new long[TT_SIZE];
    private final int[] ttMove = new int[TT_SIZE];
    private final int[] ttInfo = new int[TT_SIZE];

    private final int[][] moveBuf = new int[MAX_PLY + 8][256];
    private final int[][] scoreBuf = new int[MAX_PLY + 8][256];
    private final int[][] killers = new int[MAX_PLY + 8][2];
    private final int[][] historyTable = new int[16][64];
    private final int[][] pvTable = new int[MAX_PLY + 8][MAX_PLY + 8];
    private final int[] pvLen = new int[MAX_PLY + 8];
    private static final int[][] LMR = new int[64][64];

    private volatile boolean stop;
    private long nodes, startTime, softLimit, hardLimit;
    private int rootSide, contempt, aggression, noise;
    private final java.util.Random random = new java.util.Random();

    static {
        for (int d = 1; d < 64; d++) for (int m = 1; m < 64; m++)
            LMR[d][m] = (int) (0.75 + Math.log(d) * Math.log(m) / 2.25);
    }

    void stop() { stop = true; }
    void clearHash() {
        java.util.Arrays.fill(ttKey, 0);
        for (int[] h : historyTable) java.util.Arrays.fill(h, 0);
    }

    // ====================================================================== Oeffentliche API

    /** Waehlt einen Zug fuer eine Spielstaerke (Elo) ohne Stockfish. */
    Move choose(GameState state, int elo, long timeMs, int aggressionLevel, int contemptCp, Listener listener) {
        java.util.List<Move> legal = state.legalMoves();
        if (legal.isEmpty()) return null;
        if (elo < 600) return beginner(state, legal);
        Params p = new Params();
        p.aggression = aggressionLevel;
        p.contempt = contemptCp;
        if (elo < 1000) { p.maxDepth = 2; p.noiseCp = 140; }
        else if (elo < 1400) { p.maxDepth = 3; p.noiseCp = 70; }
        else if (elo < 1800) { p.maxDepth = 5; p.noiseCp = 35; }
        else if (elo < 2200) { p.maxDepth = 7; p.noiseCp = 12; }
        else if (elo < 2600) { p.maxDepth = 10; }
        p.timeMs = timeMs;
        p.hardTimeMs = Math.max(timeMs * 2, timeMs + 200);
        FastBoard board = FastBoard.fromGameState(state);
        Result r = think(board, p, listener);
        Move move = r.move == 0 ? null : board.toMove(r.move, state);
        return move != null ? move : legal.get(0);
    }

    /** Volle Suche auf einem FastBoard (eine Variante). */
    Result think(FastBoard b, Params p, Listener listener) {
        stop = false;
        nodes = 0;
        startTime = System.currentTimeMillis();
        softLimit = Math.max(20, p.timeMs);
        hardLimit = Math.max(softLimit, p.hardTimeMs);
        rootSide = b.side;
        contempt = p.contempt;
        aggression = p.aggression;
        noise = p.noiseCp;
        for (int[] k : killers) { k[0] = 0; k[1] = 0; }
        for (int[] h : historyTable) for (int i = 0; i < 64; i++) h[i] /= 4;

        Result result = new Result();
        int n = b.generateLegal(rootMoves);
        if (p.searchMoves != null) {
            int k = 0;
            for (int i = 0; i < n; i++) for (int sm : p.searchMoves) if (sm == rootMoves[i]) { rootMoves[k++] = rootMoves[i]; break; }
            n = k;
        }
        if (n == 0) return result;
        rootCount = n;
        // Startreihenfolge: Schlagzuege/Umwandlungen zuerst (wie in der Suche)
        scoreMoves(b, rootMoves, scoreBuf[0], n, 0, 0);
        for (int i = 0; i < n; i++) pickBest(rootMoves, scoreBuf[0], i, n);
        for (int i = 0; i < n; i++) { rootScore[i] = -INF; rootPrev[i] = 0; rootPvLen[i] = 0; }
        result.move = rootMoves[0];
        if (n == 1 && noise == 0 && p.searchMoves == null) { result.depth = 1; fillLines(result, 1, 0); return result; }
        int multi = Math.max(1, Math.min(p.multiPv, n));

        int lastBest = 0, stableIters = 0, prevScore = 0;
        double instability = 0;
        boolean easyChecked = false;
        for (int depth = 1; depth <= p.maxDepth && depth < MAX_PLY - 4; depth++) {
            int completedLines = 0;
            for (int pvIdx = 0; pvIdx < multi; pvIdx++) {
                int delta = 25, alpha = -INF, beta = INF;
                int center = rootPrev[pvIdx];
                if (depth >= 4 && Math.abs(center) < MATE_BOUND) { alpha = Math.max(-INF, center - delta); beta = Math.min(INF, center + delta); }
                while (true) {
                    int s = searchRoot(b, depth, alpha, beta, pvIdx);
                    if (stop) break;
                    sortRoot(pvIdx, n);
                    if (s <= alpha) { beta = (alpha + beta) / 2; alpha = Math.max(-INF, alpha - delta); delta += delta / 2 + 5; }
                    else if (s >= beta) { beta = Math.min(INF, beta + delta); delta += delta / 2 + 5; }
                    else break;
                    if (delta > 700) { alpha = -INF; beta = INF; }
                }
                if (stop) break;
                completedLines++;
                sortRoot(0, pvIdx + 1);
            }
            if (stop) {
                // Abgebrochene Iteration: neuer bester Zug nur, wenn er den alten vollstaendig geschlagen hat.
                if (completedLines == 0 && abortedBestMove != 0 && abortedBestMove != result.move) {
                    result.move = abortedBestMove;
                    result.pv = FastBoard.toUci(abortedBestMove);
                }
                break;
            }
            for (int i = 0; i < n; i++) rootPrev[i] = rootScore[i] > -INF ? rootScore[i] : (i < multi ? rootPrev[i] : -INF);
            int score = rootScore[0];
            if (depth > 1 && rootMoves[0] != lastBest) { instability += 1.0; result.bestChanges++; stableIters = 0; }
            else stableIters++;
            instability *= 0.6;
            lastBest = rootMoves[0];
            result.move = rootMoves[0];
            result.score = score;
            result.depth = depth;
            result.nodes = nodes;
            fillLines(result, multi, depth);
            if (listener != null) listener.info(result);
            long elapsed = System.currentTimeMillis() - startTime;
            if (Math.abs(score) >= MATE_BOUND && depth > 6 && multi == 1) break;
            if (p.maxDepth < 64 && depth >= p.maxDepth) break;

            double factor = 1.0;
            if (p.adaptive) {
                // Klarer Zug? Alle anderen Zuege mindestens 150 cp schlechter (bei MultiPV direkt ablesbar).
                if (!result.easy && depth >= 7 && stableIters >= 3 && Math.abs(score) < MATE_BOUND) {
                    if (multi > 1) {
                        result.easy = rootScore[1] < score - 150;
                    } else if (!easyChecked && n > 1) {
                        easyChecked = true;
                        result.easy = othersBelow(b, depth - 3, score - 150, n);
                        if (stop) break;
                    }
                }
                if (result.easy) factor *= 0.3;
                factor *= 1.0 + 0.6 * Math.min(2.5, instability);          // bester Zug wechselt: laenger rechnen
                int drop = prevScore - score;
                if (depth >= 5 && drop > 25) factor *= drop > 80 ? 1.9 : 1.4; // Bewertung faellt: genauer pruefen
            }
            prevScore = score;
            long target = Math.min(hardLimit * 9 / 10, (long) (softLimit * factor));
            if (elapsed > target * 55 / 100) break;  // naechste Iteration wuerde zu lange dauern
        }
        result.nodes = nodes;
        result.timeMs = System.currentTimeMillis() - startTime;
        if (result.lines.isEmpty()) fillLines(result, multi, result.depth);
        return result;
    }

    private final int[] rootMoves = new int[256];
    private final int[] rootScore = new int[256];
    private final int[] rootPrev = new int[256];
    private final int[][] rootPv = new int[256][MAX_PLY + 8];
    private final int[] rootPvLen = new int[256];
    private int rootCount;
    private int abortedBestMove;

    /** Sucht die Wurzelzuege ab Index pvIdx (davor stehen die schon gefundenen besseren Varianten). */
    private int searchRoot(FastBoard b, int depth, int alpha, int beta, int pvIdx) {
        nodes++;
        pvLen[0] = 0;
        if (pvIdx == 0) abortedBestMove = 0;
        int best = -INF, origAlpha = alpha;
        boolean firstInWindow = false;
        for (int i = pvIdx; i < rootCount; i++) {
            int m = rootMoves[i];
            if (!b.makeMove(m)) continue;
            boolean givesCheck = b.inCheck();
            boolean quiet = b.lastCaptured() == 0 && FastBoard.promo(m) == 0 && FastBoard.flag(m) != FastBoard.FLAG_EP;
            int score;
            if (i == pvIdx) {
                score = -search(b, depth - 1, -beta, -alpha, 1, true);
                firstInWindow = score > origAlpha && score < beta;
            } else {
                int r = 0;
                int k = i - pvIdx;
                if (depth >= 3 && k >= 4 && quiet && !givesCheck) r = Math.max(0, Math.min(LMR[Math.min(depth, 63)][Math.min(k, 63)] - 1, depth - 2));
                score = -search(b, depth - 1 - r, -alpha - 1, -alpha, 1, true);
                if (score > alpha && r > 0) score = -search(b, depth - 1, -alpha - 1, -alpha, 1, true);
                if (score > alpha && score < beta) score = -search(b, depth - 1, -beta, -alpha, 1, true);
            }
            b.unmakeMove();
            if (stop) {
                return best;
            }
            if (i == pvIdx || score > alpha) {
                rootScore[i] = score;
                rootPv[i][0] = m;
                System.arraycopy(pvTable[1], 0, rootPv[i], 1, pvLen[1]);
                rootPvLen[i] = pvLen[1] + 1;
                if (i != pvIdx && pvIdx == 0 && firstInWindow) abortedBestMove = m;
            } else {
                rootScore[i] = -INF;
            }
            if (score > best) best = score;
            if (score > alpha) {
                alpha = score;
                if (score >= beta) break;
            }
        }
        return best;
    }

    /** Stabil nach Bewertung sortieren (Indexbereich from..to-1). */
    private void sortRoot(int from, int to) {
        for (int i = from + 1; i < to; i++) {
            int m = rootMoves[i], s = rootScore[i], pr = rootPrev[i], pl = rootPvLen[i];
            int[] pv = rootPv[i];
            int j = i - 1;
            while (j >= from && rootScore[j] < s) {
                rootMoves[j + 1] = rootMoves[j]; rootScore[j + 1] = rootScore[j]; rootPrev[j + 1] = rootPrev[j];
                rootPvLen[j + 1] = rootPvLen[j]; rootPv[j + 1] = rootPv[j];
                j--;
            }
            rootMoves[j + 1] = m; rootScore[j + 1] = s; rootPrev[j + 1] = pr; rootPvLen[j + 1] = pl; rootPv[j + 1] = pv;
        }
    }

    /** Sind alle anderen Wurzelzuege bei geringerer Tiefe schlechter als bound? (Test fuer klare Zuege) */
    private boolean othersBelow(FastBoard b, int depth, int bound, int n) {
        if (depth < 1) return false;
        int[] saved = pvTable[1].clone();
        int savedLen = pvLen[1];
        try {
            for (int i = 1; i < n; i++) {
                if (!b.makeMove(rootMoves[i])) continue;
                int s = -search(b, depth - 1, -bound, -bound + 1, 1, true);
                b.unmakeMove();
                if (stop) return false;
                if (s >= bound) return false;
            }
            return true;
        } finally {
            System.arraycopy(saved, 0, pvTable[1], 0, saved.length);
            pvLen[1] = savedLen;
        }
    }

    private void fillLines(Result result, int multi, int depth) {
        result.lines.clear();
        for (int i = 0; i < multi && i < rootCount; i++) {
            Line l = new Line();
            l.move = rootMoves[i];
            l.score = rootScore[i] > -INF ? rootScore[i] : rootPrev[i];
            l.depth = depth;
            StringBuilder pv = new StringBuilder();
            int len = rootPvLen[i] > 0 ? rootPvLen[i] : 1;
            for (int k = 0; k < len; k++) {
                int mv = rootPvLen[i] > 0 ? rootPv[i][k] : rootMoves[i];
                if (k > 0) pv.append(' ');
                pv.append(FastBoard.toUci(mv));
            }
            l.pv = pv.toString();
            result.lines.add(l);
        }
        if (!result.lines.isEmpty()) {
            result.pv = result.lines.get(0).pv;
            result.move = result.lines.get(0).move;
            if (depth > 0) result.score = result.lines.get(0).score;
        }
    }

    long elapsed() { return System.currentTimeMillis() - startTime; }

    // ====================================================================== Suche

    private int drawScore(FastBoard b) {
        return b.side == rootSide ? -contempt : contempt;
    }

    private int search(FastBoard b, int depth, int alpha, int beta, int ply, boolean allowNull) {
        pvLen[ply] = 0;
        if ((nodes & 2047) == 0 && System.currentTimeMillis() - startTime > hardLimit) stop = true;
        if (stop) return 0;
        boolean pvNode = beta - alpha > 1;

        if (ply > 0) {
            if (b.halfmove >= 100 || b.isRepetition() || insufficientMaterial(b)) return drawScore(b);
            alpha = Math.max(alpha, -MATE + ply);
            beta = Math.min(beta, MATE - ply - 1);
            if (alpha >= beta) return alpha;
        }
        boolean inCheck = b.inCheck();
        if (inCheck) depth++;
        if (depth <= 0) return quiesce(b, alpha, beta, ply, 0);
        if (ply >= MAX_PLY) return evaluate(b);
        nodes++;

        int idx = (int) (b.hash & (TT_SIZE - 1));
        int hashMove = 0;
        if (ttKey[idx] == b.hash) {
            hashMove = ttMove[idx];
            int info = ttInfo[idx];
            int ttDepth = (info >> 16) & 0xFF, ttFlag = (info >> 24) & 3;
            int ttScore = (short) (info & 0xFFFF);
            if (ttScore >= MATE_BOUND) ttScore -= ply; else if (ttScore <= -MATE_BOUND) ttScore += ply;
            if (!pvNode && ply > 0 && ttDepth >= depth) {
                if (ttFlag == TT_EXACT) return ttScore;
                if (ttFlag == TT_LOWER && ttScore >= beta) return ttScore;
                if (ttFlag == TT_UPPER && ttScore <= alpha) return ttScore;
            }
        }

        int staticEval = inCheck ? -INF : evaluate(b);
        if (!pvNode && !inCheck && ply > 0) {
            if (depth <= 6 && staticEval - 85 * depth >= beta && Math.abs(beta) < MATE_BOUND) return staticEval;
            if (allowNull && depth >= 3 && staticEval >= beta && b.hasNonPawnMaterial(b.side)) {
                int r = 3 + depth / 5 + Math.min(2, (staticEval - beta) / 200);
                b.makeNull();
                int s = -search(b, depth - 1 - r, -beta, -beta + 1, ply + 1, false);
                b.unmakeNull();
                if (stop) return 0;
                if (s >= beta) return s >= MATE_BOUND ? beta : s;
            }
        }
        // Interne iterative Vertiefung ohne Hashzug in PV-Knoten.
        if (pvNode && hashMove == 0 && depth >= 6) {
            search(b, depth - 4, alpha, beta, ply, false);
            if (stop) return 0;
            if (ttKey[idx] == b.hash) hashMove = ttMove[idx];
        }

        int[] moves = moveBuf[ply];
        int[] scores = scoreBuf[ply];
        int n = b.generate(moves, false);
        scoreMoves(b, moves, scores, n, hashMove, ply);

        int best = -INF, bestMove = 0, legal = 0, origAlpha = alpha, quietsTried = 0;
        boolean futile = !pvNode && !inCheck && depth <= 3 && staticEval + 110 * depth + 90 <= alpha;
        for (int i = 0; i < n; i++) {
            pickBest(moves, scores, i, n);
            int m = moves[i];
            int victim = b.sq[FastBoard.to(m)];
            boolean quiet = victim == 0 && FastBoard.flag(m) != FastBoard.FLAG_EP && FastBoard.promo(m) == 0;
            if (!b.makeMove(m)) continue;
            legal++;
            boolean givesCheck = b.inCheck();
            if (quiet && !givesCheck && legal > 1 && best > -MATE_BOUND) {
                if (futile) { b.unmakeMove(); continue; }
                if (!pvNode && !inCheck && depth <= 3 && quietsTried > 3 + depth * depth * 2) { b.unmakeMove(); continue; }
            }
            if (quiet) quietsTried++;

            int score;
            if (legal == 1) {
                score = -search(b, depth - 1, -beta, -alpha, ply + 1, true);
            } else {
                int r = 0;
                if (depth >= 3 && legal > 3 && quiet && !inCheck && !givesCheck) {
                    r = LMR[Math.min(depth, 63)][Math.min(legal, 63)];
                    if (pvNode) r--;
                    if (m == killers[ply][0] || m == killers[ply][1]) r--;
                    r = Math.max(0, Math.min(r, depth - 2));
                }
                score = -search(b, depth - 1 - r, -alpha - 1, -alpha, ply + 1, true);
                if (score > alpha && r > 0) score = -search(b, depth - 1, -alpha - 1, -alpha, ply + 1, true);
                if (score > alpha && score < beta) score = -search(b, depth - 1, -beta, -alpha, ply + 1, true);
            }
            b.unmakeMove();
            if (stop) return 0;

            if (score > best) {
                best = score;
                bestMove = m;
                if (score > alpha) {
                    alpha = score;
                    pvTable[ply][0] = m;
                    System.arraycopy(pvTable[ply + 1], 0, pvTable[ply], 1, pvLen[ply + 1]);
                    pvLen[ply] = pvLen[ply + 1] + 1;
                    if (score >= beta) {
                        if (quiet) {
                            if (killers[ply][0] != m) { killers[ply][1] = killers[ply][0]; killers[ply][0] = m; }
                            int piece = b.sq[FastBoard.from(m)];
                            historyTable[piece][FastBoard.to(m)] += depth * depth;
                            if (historyTable[piece][FastBoard.to(m)] > 1_000_000) for (int[] h : historyTable) for (int k = 0; k < 64; k++) h[k] /= 2;
                        }
                        break;
                    }
                }
            }
        }
        if (legal == 0) return inCheck ? -MATE + ply : drawScore(b);

        int flag = best >= beta ? TT_LOWER : best > origAlpha ? TT_EXACT : TT_UPPER;
        int stored = best;
        if (stored >= MATE_BOUND) stored += ply; else if (stored <= -MATE_BOUND) stored -= ply;
        ttKey[idx] = b.hash;
        ttMove[idx] = bestMove;
        ttInfo[idx] = (stored & 0xFFFF) | (Math.min(depth, 255) << 16) | (flag << 24);
        return best;
    }

    private int quiesce(FastBoard b, int alpha, int beta, int ply, int qply) {
        pvLen[ply] = 0;
        if ((nodes & 2047) == 0 && System.currentTimeMillis() - startTime > hardLimit) stop = true;
        if (stop) return 0;
        nodes++;
        if (ply >= MAX_PLY) return evaluate(b);
        boolean inCheck = qply < 4 && b.inCheck();
        int best;
        int stand = 0;
        if (inCheck) {
            best = -INF;
        } else {
            stand = evaluate(b);
            if (stand >= beta) return stand;
            if (stand > alpha) alpha = stand;
            best = stand;
        }
        int[] moves = moveBuf[ply];
        int[] scores = scoreBuf[ply];
        int n = b.generate(moves, !inCheck);
        scoreMoves(b, moves, scores, n, 0, ply);
        int legal = 0;
        for (int i = 0; i < n; i++) {
            pickBest(moves, scores, i, n);
            int m = moves[i];
            if (!inCheck) {
                int victim = b.sq[FastBoard.to(m)];
                int vVal = victim == 0 ? 100 : VALUE[FastBoard.type(victim)];
                if (FastBoard.promo(m) == 0 && stand + vVal + 180 < alpha) continue;
                int attacker = VALUE[FastBoard.type(b.sq[FastBoard.from(m)])];
                if (FastBoard.promo(m) == 0 && attacker > vVal + 60 && b.isAttacked(FastBoard.to(m), b.side ^ 1)) continue;
            }
            if (!b.makeMove(m)) continue;
            legal++;
            int score = -quiesce(b, -beta, -alpha, ply + 1, qply + 1);
            b.unmakeMove();
            if (stop) return 0;
            if (score > best) {
                best = score;
                if (score > alpha) {
                    alpha = score;
                    if (score >= beta) break;
                }
            }
        }
        if (inCheck && legal == 0) return -MATE + ply;
        return best;
    }

    private static final int[] VALUE = {0, 100, 320, 330, 500, 900, 2000};

    private void scoreMoves(FastBoard b, int[] moves, int[] scores, int n, int hashMove, int ply) {
        for (int i = 0; i < n; i++) {
            int m = moves[i];
            if (m == hashMove) { scores[i] = 10_000_000; continue; }
            int victim = b.sq[FastBoard.to(m)];
            int piece = b.sq[FastBoard.from(m)];
            int pr = FastBoard.promo(m);
            if (victim != 0 || FastBoard.flag(m) == FastBoard.FLAG_EP) {
                int v = victim == 0 ? 100 : VALUE[FastBoard.type(victim)];
                scores[i] = 5_000_000 + v * 10 - VALUE[FastBoard.type(piece)] / 10 + (pr == FastBoard.QUEEN ? 800 : 0);
            } else if (pr != 0) {
                scores[i] = pr == FastBoard.QUEEN ? 4_500_000 : -100;
            } else if (m == killers[ply][0]) {
                scores[i] = 4_000_000;
            } else if (m == killers[ply][1]) {
                scores[i] = 3_900_000;
            } else {
                scores[i] = historyTable[piece][FastBoard.to(m)];
            }
        }
    }

    private static void pickBest(int[] moves, int[] scores, int start, int n) {
        int bi = start;
        for (int j = start + 1; j < n; j++) if (scores[j] > scores[bi]) bi = j;
        if (bi != start) {
            int t = moves[start]; moves[start] = moves[bi]; moves[bi] = t;
            t = scores[start]; scores[start] = scores[bi]; scores[bi] = t;
        }
    }

    static boolean insufficientMaterial(FastBoard b) {
        int minors = 0;
        for (int s = 0; s < 64; s++) {
            int p = b.sq[s];
            if (p == 0) continue;
            int t = FastBoard.type(p);
            if (t == FastBoard.PAWN || t == FastBoard.ROOK || t == FastBoard.QUEEN) return false;
            if (t != FastBoard.KING && ++minors > 1) return false;
        }
        return true;
    }

    // ====================================================================== Bewertung (PeSTO)

    private static final int[] MG_VALUE = {0, 82, 337, 365, 477, 1025, 0};
    private static final int[] EG_VALUE = {0, 94, 281, 297, 512, 936, 0};
    private static final int[] PHASE_INC = {0, 0, 1, 1, 2, 4, 0};

    private static final int[][] MG_PST = new int[7][];
    private static final int[][] EG_PST = new int[7][];
    static {
        MG_PST[1] = new int[]{
              0,   0,   0,   0,   0,   0,  0,   0,
             98, 134,  61,  95,  68, 126, 34, -11,
             -6,   7,  26,  31,  65,  56, 25, -20,
            -14,  13,   6,  21,  23,  12, 17, -23,
            -27,  -2,  -5,  12,  17,   6, 10, -25,
            -26,  -4,  -4, -10,   3,   3, 33, -12,
            -35,  -1, -20, -23, -15,  24, 38, -22,
              0,   0,   0,   0,   0,   0,  0,   0};
        EG_PST[1] = new int[]{
              0,   0,   0,   0,   0,   0,   0,   0,
            178, 173, 158, 134, 147, 132, 165, 187,
             94, 100,  85,  67,  56,  53,  82,  84,
             32,  24,  13,   5,  -2,   4,  17,  17,
             13,   9,  -3,  -7,  -7,  -8,   3,  -1,
              4,   7,  -6,   1,   0,  -5,  -1,  -8,
             13,   8,   8,  10,  13,   0,   2,  -7,
              0,   0,   0,   0,   0,   0,   0,   0};
        MG_PST[2] = new int[]{
            -167, -89, -34, -49,  61, -97, -15, -107,
             -73, -41,  72,  36,  23,  62,   7,  -17,
             -47,  60,  37,  65,  84, 129,  73,   44,
              -9,  17,  19,  53,  37,  69,  18,   22,
             -13,   4,  16,  13,  28,  19,  21,   -8,
             -23,  -9,  12,  10,  19,  17,  25,  -16,
             -29, -53, -12,  -3,  -1,  18, -14,  -19,
            -105, -21, -58, -33, -17, -28, -19,  -23};
        EG_PST[2] = new int[]{
            -58, -38, -13, -28, -31, -27, -63, -99,
            -25,  -8, -25,  -2,  -9, -25, -24, -52,
            -24, -20,  10,   9,  -1,  -9, -19, -41,
            -17,   3,  22,  22,  22,  11,   8, -18,
            -18,  -6,  16,  25,  16,  17,   4, -18,
            -23,  -3,  -1,  15,  10,  -3, -20, -22,
            -42, -20, -10,  -5,  -2, -20, -23, -44,
            -29, -51, -23, -15, -22, -18, -50, -64};
        MG_PST[3] = new int[]{
            -29,   4, -82, -37, -25, -42,   7,  -8,
            -26,  16, -18, -13,  30,  59,  18, -47,
            -16,  37,  43,  40,  35,  50,  37,  -2,
             -4,   5,  19,  50,  37,  37,   7,  -2,
             -6,  13,  13,  26,  34,  12,  10,   4,
              0,  15,  15,  15,  14,  27,  18,  10,
              4,  15,  16,   0,   7,  21,  33,   1,
            -33,  -3, -14, -21, -13, -12, -39, -21};
        EG_PST[3] = new int[]{
            -14, -21, -11,  -8, -7,  -9, -17, -24,
             -8,  -4,   7, -12, -3, -13,  -4, -14,
              2,  -8,   0,  -1, -2,   6,   0,   4,
             -3,   9,  12,   9, 14,  10,   3,   2,
             -6,   3,  13,  19,  7,  10,  -3,  -9,
            -12,  -3,   8,  10, 13,   3,  -7, -15,
            -14, -18,  -7,  -1,  4,  -9, -15, -27,
            -23,  -9, -23,  -5, -9, -16,  -5, -17};
        MG_PST[4] = new int[]{
             32,  42,  32,  51, 63,  9,  31,  43,
             27,  32,  58,  62, 80, 67,  26,  44,
             -5,  19,  26,  36, 17, 45,  61,  16,
            -24, -11,   7,  26, 24, 35,  -8, -20,
            -36, -26, -12,  -1,  9, -7,   6, -23,
            -45, -25, -16, -17,  3,  0,  -5, -33,
            -44, -16, -20,  -9, -1, 11,  -6, -71,
            -19, -13,   1,  17, 16,  7, -37, -26};
        EG_PST[4] = new int[]{
            13, 10, 18, 15, 12,  12,   8,   5,
            11, 13, 13, 11, -3,   3,   8,   3,
             7,  7,  7,  5,  4,  -3,  -5,  -3,
             4,  3, 13,  1,  2,   1,  -1,   2,
             3,  5,  8,  4, -5,  -6,  -8, -11,
            -4,  0, -5, -1, -7, -12,  -8, -16,
            -6, -6,  0,  2, -9,  -9, -11,  -3,
            -9,  2,  3, -1, -5, -13,   4, -20};
        MG_PST[5] = new int[]{
            -28,   0,  29,  12,  59,  44,  43,  45,
            -24, -39,  -5,   1, -16,  57,  28,  54,
            -13, -17,   7,   8,  29,  56,  47,  57,
            -27, -27, -16, -16,  -1,  17,  -2,   1,
             -9, -26,  -9, -10,  -2,  -4,   3,  -3,
            -14,   2, -11,  -2,  -5,   2,  14,   5,
            -35,  -8,  11,   2,   8,  15,  -3,   1,
             -1, -18,  -9,  10, -15, -25, -31, -50};
        EG_PST[5] = new int[]{
             -9,  22,  22,  27,  27,  19,  10,  20,
            -17,  20,  32,  41,  58,  25,  30,   0,
            -20,   6,   9,  49,  47,  35,  19,   9,
              3,  22,  24,  45,  57,  40,  57,  36,
            -18,  28,  19,  47,  31,  34,  39,  23,
            -16, -27,  15,   6,   9,  17,  10,   5,
            -22, -23, -30, -16, -16, -23, -36, -32,
            -33, -28, -22, -43,  -5, -32, -20, -41};
        MG_PST[6] = new int[]{
            -65,  23,  16, -15, -56, -34,   2,  13,
             29,  -1, -20,  -7,  -8,  -4, -38, -29,
             -9,  24,   2, -16, -20,   6,  22, -22,
            -17, -20, -12, -27, -30, -25, -14, -36,
            -49,  -1, -27, -39, -46, -44, -33, -51,
            -14, -14, -22, -46, -44, -30, -15, -27,
              1,   7,  -8, -64, -43, -16,   9,   8,
            -15,  36,  12, -54,   8, -28,  24,  14};
        EG_PST[6] = new int[]{
            -74, -35, -18, -18, -11,  15,   4, -17,
            -12,  17,  14,  17,  17,  38,  23,  11,
             10,  17,  23,  15,  20,  45,  44,  13,
             -8,  22,  24,  27,  26,  33,  26,   3,
            -18,  -4,  21,  24,  27,  23,   9, -11,
            -19,  -3,  11,  21,  23,  16,   7,  -9,
            -27, -11,   4,  13,  14,   4,  -5, -17,
            -53, -34, -21, -11, -28, -14, -24, -43};
    }

    private static final int[] PASSED_MG = {0, 0, 5, 10, 18, 30, 50, 0};
    private static final int[] PASSED_EG = {0, 0, 15, 25, 45, 75, 120, 0};
    private static final int[] ATTACK_WEIGHT = {0, 0, 2, 2, 3, 5, 0};
    private static final int[] MOBILITY_MG = {0, 0, 4, 5, 2, 1, 0};
    private static final int[] MOBILITY_EG = {0, 0, 4, 5, 4, 2, 0};
    private static final int[] MOBILITY_BASE = {0, 0, 4, 6, 6, 12, 0};

    // Wiederverwendete Puffer der Bewertung (eine Engine-Instanz sucht nie parallel).
    private final int[] evMg = new int[2], evEg = new int[2], evPawnCount = new int[16];
    private final int[] evWhiteMaxRow = new int[8], evBlackMinRow = new int[8];
    private final int[] evBishops = new int[2], evAttackUnits = new int[2], evAttackers = new int[2];
    private final boolean[] evHasQueen = new boolean[2];
    private final long[] evZone = new long[2];

    /** Reine Stellungsbewertung ohne Suche, ohne Stil und Rauschen (Sicht der Seite am Zug). */
    int staticEval(FastBoard b) {
        int a = aggression, nz = noise, rs = rootSide;
        aggression = 0; noise = 0; rootSide = b.side;
        try { return evaluate(b); } finally { aggression = a; noise = nz; rootSide = rs; }
    }

    /** Bewertung aus Sicht der Seite am Zug, in Centipawns. */
    int evaluate(FastBoard b) {
        int[] s = b.sq;
        int[] mg = evMg, eg = evEg, pawnCount = evPawnCount, whiteMaxRow = evWhiteMaxRow, blackMinRow = evBlackMinRow;
        int[] bishops = evBishops, attackUnits = evAttackUnits, attackers = evAttackers;
        boolean[] hasQueen = evHasQueen;
        long[] zone = evZone;
        mg[0] = mg[1] = eg[0] = eg[1] = bishops[0] = bishops[1] = 0;
        attackUnits[0] = attackUnits[1] = attackers[0] = attackers[1] = 0;
        hasQueen[0] = hasQueen[1] = false;
        java.util.Arrays.fill(pawnCount, 0);
        java.util.Arrays.fill(whiteMaxRow, -1);
        java.util.Arrays.fill(blackMinRow, 8);
        int phase = 0;

        for (int i = 0; i < 64; i++) {
            int p = s[i];
            if (p == 0) continue;
            int t = FastBoard.type(p), c = FastBoard.color(p);
            int idx = c == FastBoard.WHITE ? i : (i ^ 56);
            mg[c] += MG_VALUE[t] + MG_PST[t][idx];
            eg[c] += EG_VALUE[t] + EG_PST[t][idx];
            phase += PHASE_INC[t];
            if (t == FastBoard.PAWN) {
                int f = i & 7, r = i >> 3;
                pawnCount[c * 8 + f]++;
                if (c == FastBoard.WHITE) whiteMaxRow[f] = Math.max(whiteMaxRow[f], r);
                else blackMinRow[f] = Math.min(blackMinRow[f], r);
            } else if (t == FastBoard.BISHOP) bishops[c]++;
            else if (t == FastBoard.QUEEN) hasQueen[c] = true;
        }

        // Koenigszonen
        for (int c = 0; c < 2; c++) {
            int k = b.kingSq[c];
            long z = 1L << k;
            for (int t : FastBoard.KING_TARGETS[k]) z |= 1L << t;
            // ein Feld weiter nach vorne
            int fr = (k >> 3) + (c == FastBoard.WHITE ? -2 : 2);
            if (fr >= 0 && fr < 8) for (int dc = -1; dc <= 1; dc++) {
                int fc = (k & 7) + dc;
                if (fc >= 0 && fc < 8) z |= 1L << (fr * 8 + fc);
            }
            zone[c] = z;
        }

        for (int i = 0; i < 64; i++) {
            int p = s[i];
            if (p == 0) continue;
            int t = FastBoard.type(p), c = FastBoard.color(p), them = c ^ 1;
            int f = i & 7, r = i >> 3;
            if (t == FastBoard.PAWN) {
                int own = c * 8;
                if (pawnCount[own + f] > 1) { mg[c] -= 8; eg[c] -= 18; }
                boolean leftOwn = f > 0 && pawnCount[own + f - 1] > 0, rightOwn = f < 7 && pawnCount[own + f + 1] > 0;
                if (!leftOwn && !rightOwn) { mg[c] -= 10; eg[c] -= 14; }
                boolean passed = true;
                for (int ff = Math.max(0, f - 1); ff <= Math.min(7, f + 1) && passed; ff++) {
                    if (c == FastBoard.WHITE) { if (blackMinRow[ff] < r) passed = false; }
                    else { if (whiteMaxRow[ff] > r) passed = false; }
                }
                if (passed) {
                    int adv = c == FastBoard.WHITE ? 7 - r : r;   // 1..6
                    mg[c] += PASSED_MG[adv];
                    eg[c] += PASSED_EG[adv];
                    int front = c == FastBoard.WHITE ? i - 8 : i + 8;
                    if (front >= 0 && front < 64 && s[front] != 0 && FastBoard.color(s[front]) == them) eg[c] -= PASSED_EG[adv] / 3;
                }
                // Bauernangriffe auf die Koenigszone
                int fwd = c == FastBoard.WHITE ? -1 : 1;
                int ar = r + fwd;
                if (ar >= 0 && ar < 8) {
                    if (f > 0 && ((zone[them] >>> (ar * 8 + f - 1)) & 1) != 0) attackUnits[c] += 1;
                    if (f < 7 && ((zone[them] >>> (ar * 8 + f + 1)) & 1) != 0) attackUnits[c] += 1;
                }
                continue;
            }
            if (t == FastBoard.KING) {
                // Bauernschild (nur Mittelspiel relevant)
                int dir = c == FastBoard.WHITE ? -1 : 1;
                int shield = 0;
                for (int dc = -1; dc <= 1; dc++) {
                    int fc = f + dc;
                    if (fc < 0 || fc > 7) continue;
                    for (int dr = 1; dr <= 2; dr++) {
                        int rr = r + dir * dr;
                        if (rr < 0 || rr > 7) continue;
                        if (s[rr * 8 + fc] == FastBoard.make(FastBoard.PAWN, c)) { shield += dr == 1 ? 12 : 6; break; }
                    }
                    if (pawnCount[c * 8 + fc] == 0) mg[c] -= 14;           // halboffene Linie am eigenen Koenig
                    if (pawnCount[them * 8 + fc] == 0 && pawnCount[c * 8 + fc] == 0) mg[c] -= 10;
                }
                mg[c] += shield;
                continue;
            }
            int mob = 0, zoneHits = 0;
            if (t == FastBoard.KNIGHT) {
                for (int to : FastBoard.KNIGHT_TARGETS[i]) {
                    int v = s[to];
                    if (v == 0 || FastBoard.color(v) != c) mob++;
                    if (((zone[them] >>> to) & 1) != 0) zoneHits++;
                }
            } else {
                int d0 = t == FastBoard.BISHOP ? 4 : 0, d1 = t == FastBoard.ROOK ? 4 : 8;
                for (int d = d0; d < d1; d++) {
                    for (int to : FastBoard.RAYS[i][d]) {
                        int v = s[to];
                        if (((zone[them] >>> to) & 1) != 0) zoneHits++;
                        if (v == 0) { mob++; continue; }
                        if (FastBoard.color(v) != c) mob++;
                        break;
                    }
                }
            }
            mg[c] += (mob - MOBILITY_BASE[t]) * MOBILITY_MG[t];
            eg[c] += (mob - MOBILITY_BASE[t]) * MOBILITY_EG[t];
            if (zoneHits > 0) { attackers[c]++; attackUnits[c] += ATTACK_WEIGHT[t] * zoneHits; }
            if (t == FastBoard.ROOK) {
                if (pawnCount[c * 8 + f] == 0) {
                    if (pawnCount[them * 8 + f] == 0) { mg[c] += 25; eg[c] += 10; } else { mg[c] += 12; eg[c] += 5; }
                }
                int seventh = c == FastBoard.WHITE ? 1 : 6;
                if (r == seventh) { mg[c] += 10; eg[c] += 20; }
            }
        }
        for (int c = 0; c < 2; c++) {
            if (bishops[c] >= 2) { mg[c] += 30; eg[c] += 50; }
            if (attackers[c] >= 2 || (attackers[c] >= 1 && hasQueen[c])) {
                int u = Math.min(attackUnits[c], 40);
                int bonus = u * u * 3 / 2;
                if (!hasQueen[c]) bonus /= 2;
                if (c == rootSide && aggression > 0) bonus = bonus * (100 + aggression) / 100;
                mg[c] += Math.min(bonus, 900);
            }
        }
        if (phase > 24) phase = 24;
        int mgScore = mg[0] - mg[1], egScore = eg[0] - eg[1];
        // Endspiele ohne Bauern mit nur kleinem Materialvorteil sind meist remis.
        if (egScore > 0 && whitePawnsCount(pawnCount, 0) == 0 && egScore < 400) egScore /= 4;
        if (egScore < 0 && whitePawnsCount(pawnCount, 1) == 0 && egScore > -400) egScore /= 4;
        int score = (mgScore * phase + egScore * (24 - phase)) / 24;
        if (noise > 0) {
            long h = b.hash * 0x9E3779B97F4A7C15L;
            score += (int) ((h >>> 40) % (2 * noise + 1)) - noise;
        }
        score += b.side == FastBoard.WHITE ? 12 : -12;  // Anzugsvorteil
        return b.side == FastBoard.WHITE ? score : -score;
    }

    private static int whitePawnsCount(int[] pawnCount, int color) {
        int n = 0;
        for (int f = 0; f < 8; f++) n += pawnCount[color * 8 + f];
        return n;
    }

    // ====================================================================== Anfaengerstufe

    private Move beginner(GameState state, java.util.List<Move> moves) {
        java.util.List<Move> mates = new java.util.ArrayList<Move>();
        for (Move m : moves) {
            GameState n = state.copy(); n.makeMove(m);
            if (n.isInCheck(n.getTurn()) && n.legalMoves().isEmpty()) mates.add(m);
        }
        if (!mates.isEmpty()) return mates.get(random.nextInt(mates.size()));
        if (random.nextInt(100) < 62) return moves.get(random.nextInt(moves.size()));
        Move best = moves.get(0); int bestScore = -999999;
        for (Move m : moves) {
            Piece victim = state.get(m.toRow, m.toCol);
            int score = victim == null ? random.nextInt(90) : victim.getType().centipawns() + random.nextInt(140);
            GameState n = state.copy(); n.makeMove(m);
            if (n.isInCheck(n.getTurn())) score += 120;
            if (m.promotion != null) score += 700;
            if (score > bestScore) { bestScore = score; best = m; }
        }
        return best;
    }
}
