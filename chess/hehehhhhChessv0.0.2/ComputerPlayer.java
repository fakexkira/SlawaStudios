/**
 * Entscheidet ueber den Zug der KI.
 *
 * Normalerweise rechnet alles die eigene Engine (EngineBrain: Buch, Stile, menschliche Elo-Stufen,
 * Aufgeben). Stockfish ist optional: In den Einstellungen "Stockfish verwenden" einschalten, dann
 * spielt Stockfish die Zuege ab 1320 Elo (mit denselben Regeln fuer Stil, Opfer und Aufgeben).
 */
final class ComputerPlayer {
    /** Laufende Bewertung fuer die Anzeige, immer aus Sicht von Weiss. */
    interface InfoListener extends EngineBrain.InfoListener {}

    private final EngineBrain brain = new EngineBrain();
    /** Eigene Instanz fuer Hinweise und die Bewertungsleiste (laeuft parallel zur Spiel-KI). */
    private final EngineBrain helper = new EngineBrain();
    private final StockfishEngine stockfish = new StockfishEngine();
    private final java.util.Random random = new java.util.Random();
    private volatile boolean cancelled;
    private volatile boolean useStockfish;
    private volatile boolean analysing;

    void configure(Settings s) {
        stockfish.configure(s.stockfishPath, s.threads, s.hashMb);
        useStockfish = s.useStockfish;
    }

    void newGame() {
        stockfish.newGame();
        brain.newGame();
    }

    /** Stil, den "Automatisch" zuletzt gewaehlt hat (null = noch keiner). */
    PlayStyle autoStyle() { return brain.autoStyle(); }

    /** Bricht die laufende Suche ab (z.B. bei "Zug zuruecknehmen"). */
    void cancel() {
        cancelled = true;
        stockfish.stopSearch();
        brain.cancel();
        helper.cancel();
    }

    /** Einstellungen -> Konfiguration der Zugwahl (inkl. Bedenkzeit aus der Uhr). */
    EngineBrain.Config config(Settings s, GameState state, long whiteMs, long blackMs, long incMs, boolean unlimited) {
        EngineBrain.Config c = new EngineBrain.Config();
        c.elo = s.elo();
        c.maximum = s.maximum();
        c.style = s.style;
        c.opponent = s.opponent;
        c.preferredGambit = s.preferredGambit;
        c.useBook = s.useBook;
        c.allowResign = s.allowResign;
        c.swindle = s.swindle;
        long t = internalTime(s, state, whiteMs, blackMs, incMs, unlimited);
        long own = state.getTurn() == Side.WHITE ? whiteMs : blackMs;
        c.timeMs = t;
        // Schwierige Zuege duerfen bis zum 2,5-fachen dauern, aber nie mehr als ein Achtel der Restzeit.
        c.hardMs = unlimited ? t * 5 / 2 : Math.max(t, Math.min(t * 5 / 2, own / 8));
        return c;
    }

    Decision choose(GameState state, Settings s, long whiteMs, long blackMs, long incMs, boolean unlimited,
                    InfoListener listener) {
        cancelled = false;
        long started = System.currentTimeMillis();
        EngineBrain.Config c = config(s, state, whiteMs, blackMs, incMs, unlimited);
        Decision d = null;
        // Der Comeback-Modus braucht die eigene Engine (Gegnermodell), auch wenn Stockfish an ist.
        if (useStockfish && !s.swindle && s.elo() >= 1320 && stockfish.isAvailable()) {
            try {
                d = chooseWithStockfish(state, s, c, whiteMs, blackMs, incMs, unlimited, listener);
            } catch (Exception ex) {
                d = null;    // weiter mit der eigenen Engine
            }
            if (cancelled) return d == null ? new Decision() : d;
        }
        if (d == null || d.move == null) d = brain.choose(state, c, listener);
        // Gefuehlte Bedenkzeit: klare Zuege kommen schnell, schwierige brauchen etwas (nie mehr als die Uhr erlaubt).
        if (d.feelMs > 0 && !cancelled) {
            long own = state.getTurn() == Side.WHITE ? whiteMs : blackMs;
            long cap = unlimited ? d.feelMs : Math.min(d.feelMs, own / 40);
            long wait = cap - (System.currentTimeMillis() - started);
            if (wait > 0) {
                try { Thread.sleep(wait); } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
            }
        }
        return d;
    }

    // ====================================================================== Stockfish (optional)

    /** Zug von Stockfish, oder null, wenn der gemeinsame Kern zieht (Buch, Stufen unter 1320 Elo). */
    private Decision chooseWithStockfish(GameState state, Settings s, EngineBrain.Config c, long whiteMs, long blackMs, long incMs,
                                         boolean unlimited, InfoListener listener) throws java.io.IOException {
        java.util.List<Move> legal = state.legalMoves();
        if (legal.size() <= 1) return null;
        if (c.useBook && c.elo >= 1000
                && OpeningBook.choose(state, state.getTurn(), c.style, c.opponent, c.preferredGambit, random) != null) return null;
        Decision d = new Decision();
        c = brain.effectiveConfig(state, c, d);
        int elo = c.elo;
        boolean maximum = c.maximum;
        boolean styled = c.opponent == OpponentType.HUMAN && c.style != PlayStyle.SOLID;
        int multiPv = styled ? c.style.multiPv : 1;
        final Side side = state.getTurn();
        String go = goCommand(s, state, whiteMs, blackMs, incMs, unlimited);
        int eloLimit = maximum ? 0 : elo;

        final long budget = c.opponent == OpponentType.ENGINE ? -1 : budgetMs(s, state, whiteMs, blackMs, incMs, unlimited);
        final long started = System.currentTimeMillis();
        final int[] track = new int[3];
        final String[] lastBest = {""};
        StockfishEngine.Result result = stockfish.search(state, go, multiPv, eloLimit, -1, line -> {
            if (line.multipv != 1) return;
            if (listener != null) {
                int cp = side == Side.WHITE ? line.score : -line.score;
                Integer mate = line.mate ? Integer.valueOf(side == Side.WHITE ? line.score : -line.score) : null;
                listener.info(line.mate ? 0 : cp, mate, line.depth, line.pv);
            }
            if (budget <= 0 || track[2] != 0) return;
            if (line.depth > track[0]) {
                track[1] = line.move.equals(lastBest[0]) ? track[1] + 1 : 0;
                track[0] = line.depth;
                lastBest[0] = line.move;
            }
            long elapsed = System.currentTimeMillis() - started;
            boolean mateFound = line.mate && line.score > 0 && line.depth >= 8;
            boolean stable = track[0] >= 12 && track[1] >= 6 && elapsed >= budget * 3 / 10;
            if (mateFound || stable) { track[2] = 1; stockfish.stopSearch(); }
        });
        if (result == null || result.bestMove == null) return null;
        d.source = maximum ? stockfish.name() : stockfish.name() + " (" + elo + " Elo)";
        d.move = Move.fromUci(result.bestMove, state);
        StockfishEngine.Line bestLine = result.lines.isEmpty() ? null : result.lines.get(0);
        if (bestLine != null) {
            fill(d, bestLine);
            int value = bestLine.mate ? (bestLine.score > 0 ? 2000 : -2000) : Math.max(-2000, Math.min(2000, bestLine.score));
            if (c.opponent == OpponentType.HUMAN) brain.recordLoss(state, value);
            brain.checkResign(state, c, d, value);
        }

        if (styled && result.lines.size() > 1) {
            java.util.List<AggressionScorer.Candidate> candidates = new java.util.ArrayList<AggressionScorer.Candidate>();
            // Bei begrenzter Staerke ist der von Stockfish gewaehlte (geschwaechte) Zug der Massstab.
            StockfishEngine.Line anchor = null;
            if (!maximum) {
                for (StockfishEngine.Line l : result.lines) if (l.move.equals(result.bestMove)) anchor = l;
                if (anchor == null) { brain.remember(state, d); return d; }
            }
            if (anchor != null) {
                java.util.List<StockfishEngine.Line> ordered = new java.util.ArrayList<StockfishEngine.Line>();
                ordered.add(anchor);
                int cap = lineValue(anchor) + 30;
                for (StockfishEngine.Line l : result.lines) if (l != anchor && lineValue(l) <= cap) ordered.add(l);
                result.lines.clear(); result.lines.addAll(ordered);
            }
            for (StockfishEngine.Line l : result.lines) {
                Move m = Move.fromUci(l.move, state);
                if (m == null) continue;
                AggressionScorer.Candidate cand = new AggressionScorer.Candidate();
                cand.move = m; cand.engineCp = l.score; cand.mate = l.mate; cand.pv = l.pv;
                StringBuilder reason = new StringBuilder();
                cand.bonus = c.style.classic() ? AggressionScorer.bonus(state, m, c.style, reason)
                        : StyleScorer.bonus(state, m, c.style, l.mate ? (l.score > 0 ? 10000 : -10000) : l.score, reason);
                cand.reason = reason.toString();
                candidates.add(cand);
            }
            if (candidates.size() < 2) { brain.remember(state, d); return d; }
            EngineBrain.guardSacrifices(state, candidates);     // keine sinnlosen Opfer
            if (c.style == PlayStyle.TACTICIAN) {
                int mateIdx = EngineBrain.ragebaitMate(state, candidates);
                if (mateIdx >= 0) {
                    AggressionScorer.Candidate cand = candidates.get(mateIdx);
                    d.move = cand.move;
                    for (StockfishEngine.Line l : result.lines) if (l.move.equals(cand.move.toUci())) fill(d, l);
                    d.note = cand.reason;
                    brain.remember(state, d);
                    return d;
                }
            }
            int tolerance = c.style.toleranceCp;
            if (c.style == PlayStyle.TACTICIAN) {
                int best = Integer.MIN_VALUE;
                for (AggressionScorer.Candidate cand : candidates) if (!cand.mate) best = Math.max(best, cand.engineCp);
                if (best >= 400) tolerance = Math.max(tolerance, Math.min(350, (best - 300) / 2));
            }
            int idx = AggressionScorer.select(candidates, tolerance, random);
            if (idx >= 0) {
                AggressionScorer.Candidate chosen = candidates.get(idx);
                AggressionScorer.Candidate top = candidates.get(0);
                if (chosen.move != null && !chosen.move.toUci().equals(top.move.toUci())) {
                    d.move = chosen.move;
                    d.deviationCp = Math.max(0, top.engineCp - chosen.engineCp);
                    d.note = chosen.reason.isEmpty() ? "Stilzug" : chosen.reason;
                    for (StockfishEngine.Line l : result.lines) if (l.move.equals(chosen.move.toUci())) fill(d, l);
                } else if (!chosen.reason.isEmpty()) {
                    d.note = chosen.reason;
                }
            }
            if (c.style == PlayStyle.TACTICIAN) underpromote(state, d);
        }
        brain.remember(state, d);
        brain.finishForStockfish(state, c, d);
        return d;
    }

    /** Ragebait: Springer/Turm/Laeufer statt Dame, wenn die Stellung trotzdem klar gewonnen bleibt. */
    private void underpromote(GameState state, Decision d) {
        if (d.move == null || d.move.promotion != PieceType.QUEEN) return;
        boolean winning = (d.mateIn != null && d.mateIn > 0) || (d.scoreCp != null && d.scoreCp >= 600);
        if (!winning || cancelled) return;
        String base = d.move.toUci().substring(0, 4);
        java.util.List<String> order = new java.util.ArrayList<String>(java.util.Arrays.asList("r", "b"));
        java.util.Collections.shuffle(order, random);
        order.add(0, "n");                   // Springer ist am nervigsten
        for (String piece : order) {
            Move m = Move.fromUci(base + piece, state);
            if (m == null) continue;
            try {
                StockfishEngine.Result r = stockfish.search(state, "movetime 150 searchmoves " + m.toUci(), 1, 0, -1, null);
                if (r == null || r.lines.isEmpty() || cancelled) return;
                StockfishEngine.Line l = r.lines.get(0);
                if (!m.toUci().equals(l.move)) continue;
                if ((l.mate && l.score > 0) || (!l.mate && l.score >= 500)) {
                    d.move = m;
                    fill(d, l);
                    d.note = "Unterverwandlung" + (d.note == null || d.note.isEmpty() ? "" : ", " + d.note);
                    return;
                }
            } catch (Exception ex) {
                return;
            }
        }
    }

    /** Welche Figur setzt am Ende der Variante matt? (siehe EngineBrain) */
    static String mateFinisher(GameState state, String pv, int mateIn) { return EngineBrain.mateFinisher(state, pv, mateIn); }

    private static int lineValue(StockfishEngine.Line l) {
        return l.mate ? (l.score > 0 ? 100000 - l.score : -100000 - l.score) : l.score;
    }

    private static void fill(Decision d, StockfishEngine.Line l) {
        d.depth = l.depth;
        d.pv = l.pv;
        if (l.mate) { d.mateIn = l.score; d.scoreCp = l.score > 0 ? 100000 : -100000; }
        else { d.scoreCp = l.score; d.mateIn = null; }
    }

    // ====================================================================== Bedenkzeit

    /** UCI-"go"-Argumente: feste Bedenkzeit je Zug (schnell) oder im Turniermodus nach Uhr. */
    private String goCommand(Settings s, GameState state, long whiteMs, long blackMs, long incMs, boolean unlimited) {
        long budget = budgetMs(s, state, whiteMs, blackMs, incMs, unlimited);
        if (budget > 0) return "movetime " + budget;
        return "wtime " + Math.max(50, whiteMs) + " btime " + Math.max(50, blackMs) + " winc " + incMs + " binc " + incMs;
    }

    /** Bedenkzeit in ms fuer diesen Zug, oder -1 = nach Uhr einteilen (Turnier). */
    long budgetMs(Settings s, GameState state, long whiteMs, long blackMs, long incMs, boolean unlimited) {
        long own = state.getTurn() == Side.WHITE ? whiteMs : blackMs;
        if (s.engineSeconds > 0) {
            long ms = s.engineSeconds * 1000L;
            return unlimited ? ms : Math.min(ms, Math.max(100, own / 12 + incMs / 2));
        }
        if (!s.maximum()) {
            // Begrenzte Stufen sind ohnehin schwaecher: zuegig ziehen.
            long ms = s.elo() < 1700 ? 250 : s.elo() < 2300 ? 500 : 800;
            return unlimited ? ms : Math.min(ms, Math.max(60, own / 25));
        }
        int cap = Settings.TEMPO_CAP_MS[Math.max(0, Math.min(Settings.TEMPO_CAP_MS.length - 1, s.tempo))];
        if (cap < 0) return unlimited ? 6000 : -1;
        if (unlimited) return cap;
        int movesLeft = Math.max(25, 50 - state.getFullmoveNumber() / 2);
        long share = own / movesLeft + incMs * 3 / 4;
        return Math.max(60, Math.min(cap, Math.min(share, own / 8)));
    }

    private long internalTime(Settings s, GameState state, long whiteMs, long blackMs, long incMs, boolean unlimited) {
        long budget = budgetMs(s, state, whiteMs, blackMs, incMs, unlimited);
        if (budget > 0) return budget;
        long own = state.getTurn() == Side.WHITE ? whiteMs : blackMs;
        int movesLeft = Math.max(20, 45 - state.getFullmoveNumber() / 2);
        return Math.max(50, Math.min(own / movesLeft + incMs * 3 / 4, own / 4));
    }

    // ====================================================================== Hinweis und Bewertungsleiste

    /** Hinweis fuer den Menschen: bester Zug in der Stellung (volle Staerke, kurze Zeit). */
    Decision hint(GameState state, long ms) {
        cancelled = false;
        Decision d = new Decision();
        if (state.legalMoves().isEmpty()) return d;
        if (useStockfish && stockfish.isAvailable()) {
            try {
                StockfishEngine.Result r = stockfish.search(state, "movetime " + ms, 1, 0, -1, null);
                if (r != null && r.bestMove != null) {
                    d.move = Move.fromUci(r.bestMove, state);
                    d.source = stockfish.name();
                    if (!r.lines.isEmpty()) fill(d, r.lines.get(0));
                    return d;
                }
            } catch (Exception ignored) {}
        }
        InternalEngine.Result r = helper.analyse(state, ms, 0, 1, null);
        d.move = r.move == 0 ? null : Move.fromUci(FastBoard.toUci(r.move), state);
        d.source = "Eigene Engine";
        d.scoreCp = r.score;
        d.depth = r.depth;
        d.pv = r.pv;
        return d;
    }

    /** Hintergrundanalyse fuer die Bewertungsleiste (blockiert, fuer eigenen Thread). */
    void analyze(GameState state, InfoListener listener) {
        if (useStockfish && stockfish.isAvailable()) {
            final Side side = state.getTurn();
            stockfish.analyze(state, line -> {
                int cp = side == Side.WHITE ? line.score : -line.score;
                Integer mate = line.mate ? Integer.valueOf(cp) : null;
                listener.info(line.mate ? 0 : cp, mate, line.depth, line.pv);
            });
            return;
        }
        if (state.legalMoves().isEmpty()) return;
        synchronized (helper) {
            analysing = true;
            try {
                helper.analyse(state, 20000, 30, 1, listener);   // bis Tiefe 30 oder 20 s, Abbruch mit stopAnalysis()
            } finally {
                analysing = false;
            }
        }
    }

    void stopAnalysis() {
        stockfish.stopAnalysis();
        if (analysing) helper.cancel();
    }

    boolean hasStockfish() { return stockfish.isAvailable(); }
    boolean usesStockfish() { return useStockfish && stockfish.isAvailable(); }
    String status() { return useStockfish ? stockfish.status() : "Eigene Engine (Stockfish aus)"; }
    void close() { cancel(); stockfish.close(); }
}
