/**
 * Eigene Analyse-Engine fuer Partieanalyse, Coach, Training und Puzzles.
 *
 * Standard: eigene Engine mit mehreren Varianten (MultiPV), eigene Instanz neben der Spiel-KI.
 * Ist "Stockfish verwenden" eingeschaltet, rechnet ein zweiter, unabhaengiger Stockfish-Prozess.
 *
 * Alle Bewertungen sind aus Sicht der Seite am Zug.
 */
final class Analyzer {
    /** Eine Kandidatenvariante. */
    static final class Line {
        String uci = "";
        int cp;              // Centipawns (bei Matt 0)
        Integer mate;        // > 0: Seite am Zug setzt matt in n, < 0: wird matt
        int depth;
        String pv = "";
        /** Vergleichbarer Wert in Centipawns (Matt = sehr gross). */
        int value() { return mate == null ? cp : (mate > 0 ? 100000 - mate * 100 : -100000 - mate * 100); }
    }

    /** Ergebnis einer Analyse: Varianten nach Staerke sortiert. Leer = keine legalen Zuege. */
    static final class Eval {
        final java.util.List<Line> lines = new java.util.ArrayList<Line>();
        boolean checkmated, stalemate;
        Line best() { return lines.isEmpty() ? null : lines.get(0); }
        Line second() { return lines.size() < 2 ? null : lines.get(1); }
        /** Wert der Stellung fuer die Seite am Zug. */
        int value() {
            if (checkmated) return -100000;
            if (stalemate || lines.isEmpty()) return 0;
            return lines.get(0).value();
        }
        Line find(String uci) { for (Line l : lines) if (l.uci.equals(uci)) return l; return null; }
    }

    private final StockfishEngine stockfish = new StockfishEngine();
    private final InternalEngine internal = new InternalEngine();
    private volatile boolean busy;
    private volatile boolean useStockfish;

    /** background = true: nur 1 Thread, damit die Spiel-KI nicht ausgebremst wird. */
    void configure(Settings s, boolean background) {
        useStockfish = s.useStockfish;
        stockfish.configure(s.stockfishPath, background ? 1 : Math.max(1, s.threads), background ? 64 : Math.max(64, s.hashMb));
    }

    boolean hasStockfish() { return useStockfish && stockfish.isAvailable(); }
    String engineName() { return hasStockfish() ? stockfish.name() : "Eigene Engine"; }

    /** Bewertet die Stellung (blockiert). multiPv = Anzahl Varianten. */
    synchronized Eval evaluate(GameState state, long ms, int multiPv) {
        return evaluateGo(state, "movetime " + Math.max(20, ms), multiPv, ms, 0);
    }

    /** Bewertung mit fester Tiefe (z.B. um die Schwierigkeit eines Puzzles zu schaetzen). */
    synchronized Eval evaluateDepth(GameState state, int depth, int multiPv) {
        return evaluateGo(state, "depth " + depth, multiPv, 20000, depth);
    }

    private Eval evaluateGo(GameState state, String go, int multiPv, long fallbackMs, int depth) {
        Eval e = new Eval();
        java.util.List<Move> legal = state.legalMoves();
        if (legal.isEmpty()) {
            if (state.isInCheck(state.getTurn())) e.checkmated = true; else e.stalemate = true;
            return e;
        }
        busy = true;
        try {
            if (hasStockfish()) {
                try {
                    StockfishEngine.Result r = stockfish.search(state, go, Math.min(multiPv, legal.size()), 0, -1, null);
                    if (r != null) {
                        java.util.Map<Integer, StockfishEngine.Line> byIndex = new java.util.TreeMap<Integer, StockfishEngine.Line>();
                        for (StockfishEngine.Line l : r.lines) byIndex.put(l.multipv, l);
                        for (StockfishEngine.Line l : byIndex.values()) {
                            if (l.move == null || l.move.isEmpty()) continue;
                            Line x = new Line();
                            x.uci = l.move; x.depth = l.depth; x.pv = l.pv;
                            if (l.mate) x.mate = l.score; else x.cp = l.score;
                            if (l.mate && l.score == 0) x.mate = null;
                            e.lines.add(x);
                        }
                        // sortieren (MultiPV ist zwar sortiert, nach Abbruch aber nicht immer)
                        java.util.Collections.sort(e.lines, (a, b) -> Integer.compare(b.value(), a.value()));
                        if (e.lines.isEmpty() && r.bestMove != null && !r.bestMove.equals("(none)")) {
                            Line x = new Line(); x.uci = r.bestMove; x.pv = r.bestMove; e.lines.add(x);
                        }
                        if (!e.lines.isEmpty()) return e;
                    }
                } catch (Exception ignored) {}
            }
            // Eigene Engine: mehrere Varianten exakt bewertet (MultiPV)
            FastBoard b = FastBoard.fromGameState(state);
            InternalEngine.Params p = new InternalEngine.Params();
            p.timeMs = Math.max(50, fallbackMs); p.hardTimeMs = p.timeMs;
            if (depth > 0) p.maxDepth = depth;
            p.multiPv = Math.max(1, Math.min(multiPv, legal.size()));
            InternalEngine.Result r = internal.think(b, p, null);
            if (!r.lines.isEmpty()) {
                for (InternalEngine.Line l : r.lines) e.lines.add(line(b, l.move, l.score, l.depth, l.pv));
            } else if (r.move != 0) {
                e.lines.add(line(b, r.move, r.score, r.depth, r.pv));
            }
            return e;
        } finally {
            busy = false;
        }
    }

    private static Line line(FastBoard b, int move, int score, int depth, String pv) {
        Line x = new Line();
        x.uci = b.toUci(move); x.depth = depth; x.pv = pv == null || pv.isEmpty() ? x.uci : pv;
        if (Math.abs(score) >= InternalEngine.MATE_BOUND) {
            int plies = InternalEngine.MATE - Math.abs(score);
            x.mate = score > 0 ? (plies + 1) / 2 : -((plies + 1) / 2);
        } else x.cp = score;
        return x;
    }

    /** Bricht eine laufende Bewertung ab (sie liefert dann sofort ihr bisheriges Ergebnis). */
    void cancel() { stockfish.stopSearch(); internal.stop(); }

    boolean isBusy() { return busy; }

    void close() { cancel(); stockfish.close(); }

    // ====================================================================== Hilfen

    /** Gewinnwahrscheinlichkeit 0..1 fuer einen Wert in Centipawns (Formel wie lichess). */
    static double winChance(int value) {
        if (value >= 50000) return 1.0;
        if (value <= -50000) return 0.0;
        return 1.0 / (1.0 + Math.exp(-0.00368208 * value));
    }

    /** Anzeige wie "+1.25", "-0.40", "M3", "-M2" fuer Weiss. */
    static String format(int whiteValue) {
        if (Math.abs(whiteValue) >= 50000) {
            int n = (100000 - Math.abs(whiteValue)) / 100;
            if (n <= 0) return "Matt";
            return (whiteValue > 0 ? "M" : "-M") + n;
        }
        return String.format(java.util.Locale.ROOT, "%+.2f", whiteValue / 100.0);
    }

    /** Stellung, in der die andere Seite am Zug waere (fuer "Was droht der Gegner?"). Null, wenn Schach. */
    static GameState nullMove(GameState s) {
        if (s.isInCheck(s.getTurn())) return null;
        String[] f = Fen.encode(s).split(" ");
        f[1] = f[1].equals("w") ? "b" : "w";
        f[3] = "-";
        try { return Fen.decode(String.join(" ", f)); } catch (Exception e) { return null; }
    }
}
