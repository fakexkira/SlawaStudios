/**
 * Entscheidet ueber den Zug der KI:
 *  1. Eroeffnungsbuch (seltene Gambits passend zu Stil und Gegner)
 *  2. Stockfish (volle Staerke nach Uhr, mehrere Kandidaten fuer den Stil)
 *  3. Interne Engine (wenn Stockfish fehlt oder fuer Stufen unter 1320 Elo)
 */
final class ComputerPlayer {
    /** Ergebnis einer Zugwahl inklusive Erklaerung fuer die Anzeige. */
    static final class Decision {
        Move move;
        String source = "";          // "Buch", "Stockfish", "Interne Engine"
        String opening = "";         // Name der Buchlinie
        String note = "";            // z.B. "Figurenopfer, Koenigsangriff"
        Integer scoreCp;             // aus Sicht der KI (null = unbekannt)
        Integer mateIn;              // > 0: KI setzt matt, < 0: KI wird matt
        int depth;
        String pv = "";
        int deviationCp;             // wie viel schlechter als der beste Zug (Stil)
    }

    /** Laufende Bewertung fuer die Anzeige, immer aus Sicht von Weiss. */
    interface InfoListener { void info(int whiteCp, Integer whiteMate, int depth, String pvUci); }

    private final InternalEngine internal = new InternalEngine();
    private final StockfishEngine stockfish = new StockfishEngine();
    private final java.util.Random random = new java.util.Random();
    private volatile boolean cancelled;

    void configure(Settings s) { stockfish.configure(s.stockfishPath, s.threads, s.hashMb); }

    void newGame() {
        stockfish.newGame();
        internal.clearHash();
    }

    /** Bricht die laufende Suche ab (z.B. bei "Zug zuruecknehmen"). */
    void cancel() {
        cancelled = true;
        stockfish.stopSearch();
        internal.stop();
    }

    Decision choose(GameState state, Settings s, long whiteMs, long blackMs, long incMs, boolean unlimited,
                    InfoListener listener) {
        cancelled = false;
        Decision d = new Decision();
        java.util.List<Move> legal = state.legalMoves();
        if (legal.isEmpty()) return d;
        Side engineSide = state.getTurn();
        int elo = s.elo();
        if (legal.size() == 1) {           // nur ein legaler Zug: nicht nachdenken
            d.move = legal.get(0);
            d.source = "Einziger Zug";
            return d;
        }

        // ---------- 1. Eroeffnungsbuch
        if (s.useBook && elo >= 1000) {
            OpeningBook.Choice choice = OpeningBook.choose(state, engineSide, s.style, s.opponent, s.preferredGambit, random);
            if (choice != null) {
                Move m = Move.fromUci(choice.uci, state);
                if (m != null) {
                    d.move = m;
                    d.source = "Buch";
                    d.opening = choice.line.name;
                    d.note = s.style.book == PlayStyle.Book.THEORY ? "Theoriezug"
                            : s.style.book == PlayStyle.Book.CLASSIC ? "klassisches Gambit"
                            : choice.line.soundness == OpeningBook.Soundness.WILD ? "wildes Gambit gegen Menschen" : "scharfes Gambit";
                    sleepForHumanFeel(s, unlimited, whiteMs, blackMs, engineSide);
                    return d;
                }
            }
        }

        // ---------- 2. Stockfish
        boolean useStockfish = elo >= 1200 && stockfish.isAvailable();
        if (useStockfish) {
            try {
                Decision sf = chooseWithStockfish(state, s, whiteMs, blackMs, incMs, unlimited, listener);
                if (sf != null && sf.move != null) return sf;
            } catch (Exception ex) {
                // weiter mit der internen Engine
            }
            if (cancelled) return d;
        }

        // ---------- 3. Interne Engine
        long time = internalTime(s, state, whiteMs, blackMs, incMs, unlimited);
        final Side side = engineSide;
        Move m = internal.choose(state, elo, time, s.opponent == OpponentType.HUMAN ? s.style.aggression : 0,
                s.opponent == OpponentType.HUMAN ? s.style.contempt : 10, r -> {
                    if (listener != null) {
                        boolean mate = r.mate();
                        int cp = side == Side.WHITE ? r.score : -r.score;
                        Integer mateIn = null;
                        if (mate) {
                            int plies = InternalEngine.MATE - Math.abs(r.score);
                            int moves = (plies + 1) / 2;
                            mateIn = (cp > 0 ? 1 : -1) * moves;
                        }
                        listener.info(cp, mateIn, r.depth, r.pv);
                    }
                });
        d.move = m;
        d.source = elo < 600 ? "Anfaenger-Engine" : "Interne Engine";
        return d;
    }

    private Decision chooseWithStockfish(GameState state, Settings s, long whiteMs, long blackMs, long incMs,
                                         boolean unlimited, InfoListener listener) throws java.io.IOException {
        int elo = s.elo();
        boolean maximum = s.maximum();
        // Die urspruenglichen Stile weichen nur bei voller Staerke ab (wie bisher). Die neuen Stile
        // formen das Spiel auf jeder Stockfish-Stufe ab 1320 Elo.
        boolean styled = s.opponent == OpponentType.HUMAN && s.style != PlayStyle.SOLID
                && (maximum || (!s.style.classic() && elo >= 1320));
        int multiPv = styled ? s.style.multiPv : 1;
        final Side side = state.getTurn();
        String go = goCommand(s, state, whiteMs, blackMs, incMs, unlimited);

        int eloLimit = maximum || elo < 1320 ? 0 : elo;
        int skill = elo < 1320 ? 0 : -1;
        // 1200er-Stufe: wie bisher gelegentlich ein Anfaengerzug
        if (elo < 1320 && random.nextInt(100) < 16) return null;

        // Fruehzeitig aufhoeren, wenn der beste Zug ueber viele Tiefen stabil ist (wie ein
        // Turnierspieler, der einen klaren Zug nicht minutenlang prueft).
        // Gegen Engines zaehlt jede Tiefe: dort die volle Bedenkzeit nutzen.
        final long budget = s.opponent == OpponentType.ENGINE ? -1 : budgetMs(s, state, whiteMs, blackMs, incMs, unlimited);
        final long started = System.currentTimeMillis();
        final int[] track = new int[3];          // [letzte Tiefe, stabile Tiefen, schon gestoppt]
        final String[] lastBest = {""};
        StockfishEngine.Result result = stockfish.search(state, go, multiPv, eloLimit, skill, line -> {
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
        Decision d = new Decision();
        d.source = maximum ? stockfish.name() : stockfish.name() + " (" + elo + " Elo)";
        d.move = Move.fromUci(result.bestMove, state);
        StockfishEngine.Line bestLine = result.lines.isEmpty() ? null : result.lines.get(0);
        if (bestLine != null) fill(d, bestLine);

        if (styled && result.lines.size() > 1) {
            java.util.List<AggressionScorer.Candidate> candidates = new java.util.ArrayList<AggressionScorer.Candidate>();
            // Bei begrenzter Staerke ist der von Stockfish gewaehlte (geschwaechte) Zug der Massstab:
            // Stilzuege duerfen nur wenig besser und hoechstens toleranceCp schlechter sein.
            StockfishEngine.Line anchor = null;
            if (!maximum) {
                for (StockfishEngine.Line l : result.lines) if (l.move.equals(result.bestMove)) anchor = l;
                if (anchor == null) return d;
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
                AggressionScorer.Candidate c = new AggressionScorer.Candidate();
                c.move = m; c.engineCp = l.score; c.mate = l.mate; c.pv = l.pv;
                StringBuilder reason = new StringBuilder();
                c.bonus = s.style.classic() ? AggressionScorer.bonus(state, m, s.style, reason)
                        : StyleScorer.bonus(state, m, s.style, l.mate ? (l.score > 0 ? 10000 : -10000) : l.score, reason);
                c.reason = reason.toString();
                candidates.add(c);
            }
            if (candidates.size() < 2) return d;
            int idx = AggressionScorer.select(candidates, s.style.toleranceCp, random);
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
        }
        return d;
    }

    private static int lineValue(StockfishEngine.Line l) {
        return l.mate ? (l.score > 0 ? 100000 - l.score : -100000 - l.score) : l.score;
    }

    private static void fill(Decision d, StockfishEngine.Line l) {
        d.depth = l.depth;
        d.pv = l.pv;
        if (l.mate) { d.mateIn = l.score; d.scoreCp = l.score > 0 ? 100000 : -100000; }
        else { d.scoreCp = l.score; d.mateIn = null; }
    }

    /** UCI-"go"-Argumente: feste Bedenkzeit je Zug (schnell) oder im Turniermodus nach Uhr. */
    private String goCommand(Settings s, GameState state, long whiteMs, long blackMs, long incMs, boolean unlimited) {
        long budget = budgetMs(s, state, whiteMs, blackMs, incMs, unlimited);
        if (budget > 0) return "movetime " + budget;
        return "wtime " + Math.max(50, whiteMs) + " btime " + Math.max(50, blackMs) + " winc " + incMs + " binc " + incMs;
    }

    /** Bedenkzeit in ms fuer diesen Zug, oder -1 = Stockfish teilt die Uhr selbst ein (Turnier). */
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

    /** Buchzuege nicht in 0 ms spielen (wirkt menschlicher), aber nie viel Zeit verschwenden. */
    private void sleepForHumanFeel(Settings s, boolean unlimited, long whiteMs, long blackMs, Side side) {
        long own = side == Side.WHITE ? whiteMs : blackMs;
        long ms = unlimited ? 150 : Math.min(150, own / 300);
        try { Thread.sleep(ms); } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
    }

    /** Hinweis fuer den Menschen: bester Zug in der Stellung (volle Staerke, kurze Zeit). */
    Decision hint(GameState state, long ms) {
        cancelled = false;
        Decision d = new Decision();
        if (state.legalMoves().isEmpty()) return d;
        if (stockfish.isAvailable()) {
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
        FastBoard b = FastBoard.fromGameState(state);
        InternalEngine.Params p = new InternalEngine.Params();
        p.timeMs = ms; p.hardTimeMs = ms * 2;
        InternalEngine.Result r = internal.think(b, p, null);
        d.move = r.move == 0 ? null : b.toMove(r.move, state);
        d.source = "Interne Engine";
        d.scoreCp = r.score;
        d.depth = r.depth;
        d.pv = r.pv;
        return d;
    }

    /** Hintergrundanalyse (blockiert, fuer eigenen Thread). */
    void analyze(GameState state, InfoListener listener) {
        if (!stockfish.isAvailable()) return;
        final Side side = state.getTurn();
        stockfish.analyze(state, line -> {
            int cp = side == Side.WHITE ? line.score : -line.score;
            Integer mate = line.mate ? Integer.valueOf(cp) : null;
            listener.info(line.mate ? 0 : cp, mate, line.depth, line.pv);
        });
    }

    void stopAnalysis() { stockfish.stopAnalysis(); }

    boolean hasStockfish() { return stockfish.isAvailable(); }
    String status() { return stockfish.status(); }
    void close() { cancel(); stockfish.close(); }
}
