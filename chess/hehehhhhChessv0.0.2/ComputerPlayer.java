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
        PlayStyle style;             // tatsaechlich gespielter Stil (bei "Automatisch" der gewaehlte)
        String styleReason;          // != null: "Automatisch" hat gerade den Stil gewechselt
        String taunt;                // freche Sprechblase (Ragebait-Taktiker)
        Integer opponentLossCp;      // so viel hat der letzte Gegnerzug gekostet (falls gemessen)
    }

    /** Laufende Bewertung fuer die Anzeige, immer aus Sicht von Weiss. */
    interface InfoListener { void info(int whiteCp, Integer whiteMate, int depth, String pvUci); }

    private final InternalEngine internal = new InternalEngine();
    private final StockfishEngine stockfish = new StockfishEngine();
    private final java.util.Random random = new java.util.Random();
    private volatile boolean cancelled;

    // ---- Gegner lesen ("Automatisch") und Ragebait
    /** Erwartete Bewertung (Sicht der KI) nach dem Gegnerzug mit diesem Halbzug-Index. */
    private final java.util.Map<Integer, Integer> expected = new java.util.HashMap<Integer, Integer>();
    /** Tatsaechlicher Verlust des Gegnerzugs mit diesem Halbzug-Index. */
    private final java.util.Map<Integer, Integer> losses = new java.util.HashMap<Integer, Integer>();
    private PlayStyle autoStyle, autoPending;
    private int autoSincePly;                  // Halbzug des letzten Stilwechsels
    private final Taunts taunts = new Taunts();

    void configure(Settings s) { stockfish.configure(s.stockfishPath, s.threads, s.hashMb); }

    void newGame() {
        stockfish.newGame();
        internal.clearHash();
        synchronized (expected) { expected.clear(); losses.clear(); }
        autoStyle = null; autoPending = null; autoSincePly = 0;
        taunts.reset();
    }

    /** Stil, den "Automatisch" zuletzt gewaehlt hat (null = noch keiner). */
    PlayStyle autoStyle() { return autoStyle; }

    /**
     * Bei "Automatisch" gegen Menschen den Stil aus den Gegnerzuegen bestimmen. Gewechselt wird erst,
     * wenn zwei Zuege in Folge denselben neuen Stil ergeben und seit dem letzten Wechsel mindestens
     * fuenf eigene Zuege vergangen sind (kein Hin und Her); das Endspiel gilt sofort.
     */
    private Settings effectiveSettings(GameState state, Settings s, Decision d) {
        d.style = s.style;
        if (s.style != PlayStyle.SOLID || s.opponent != OpponentType.HUMAN) return s;
        java.util.Map<Integer, Integer> snapshot;
        synchronized (expected) {
            for (java.util.Iterator<Integer> it = losses.keySet().iterator(); it.hasNext(); )
                if (it.next() >= state.plyCount()) it.remove();
            snapshot = new java.util.HashMap<Integer, Integer>(losses);
        }
        OpponentProfiler.Profile profile = OpponentProfiler.profile(state, state.getTurn(), snapshot);
        OpponentProfiler.Pick pick = OpponentProfiler.pick(profile, s.maximum());
        PlayStyle current = autoStyle == null ? PlayStyle.SOLID : autoStyle;
        if (pick.style != current) {
            boolean immediate = pick.style == PlayStyle.ENDGAME || autoStyle == null && profile.moves >= OpponentProfiler.MIN_MOVES;
            // sonst: zwei Zuege in Folge derselbe neue Stil und mindestens fuenf eigene Zuege seit dem letzten Wechsel
            boolean settled = pick.style == autoPending && state.plyCount() - autoSincePly >= 10;
            if (state.plyCount() < autoSincePly) settled = pick.style == autoPending;      // nach Zuruecknahme
            if (immediate || settled) {
                autoStyle = pick.style; autoPending = null; autoSincePly = state.plyCount();
                d.styleReason = pick.reason;
            } else {
                autoPending = pick.style;
            }
        } else {
            autoPending = null;
        }
        PlayStyle eff = autoStyle == null ? PlayStyle.SOLID : autoStyle;
        d.style = eff;
        if (eff == PlayStyle.SOLID) return s;
        Settings copy = s.copy();
        copy.style = eff;
        return copy;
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
        s = effectiveSettings(state, s, d);
        Decision result = chooseStyled(state, s, whiteMs, blackMs, incMs, unlimited, listener, d);
        if (result != null && result.move != null && s.opponent == OpponentType.HUMAN) {
            synchronized (expected) { result.opponentLossCp = losses.get(state.plyCount() - 1); }
            if (s.style == PlayStyle.TACTICIAN) result.taunt = taunts.pick(state, result);
            if (result.styleReason != null && result.taunt == null) result.taunt = result.styleReason;
        }
        return result;
    }

    private Decision chooseStyled(GameState state, Settings s, long whiteMs, long blackMs, long incMs, boolean unlimited,
                                  InfoListener listener, Decision d) {
        java.util.List<Move> legal = state.legalMoves();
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
                    d.note = choice.line.family == OpeningBook.Family.TROLL ? "Troll-Eroeffnung"
                            : s.style == PlayStyle.TACTICIAN && choice.line.family == OpeningBook.Family.CLASSIC ? "Fallen-Eroeffnung"
                            : s.style.book == PlayStyle.Book.THEORY ? "Theoriezug"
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
                if (sf != null && sf.move != null) {
                    sf.style = d.style; sf.styleReason = d.styleReason;
                    return sf;
                }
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
        if (s.opponent == OpponentType.HUMAN && !result.lines.isEmpty()) recordLoss(state, result.lines.get(0));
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
            if (candidates.size() < 2) { remember(state, d); return d; }
            if (s.style == PlayStyle.TACTICIAN) {
                int mateIdx = ragebaitMate(state, candidates);
                if (mateIdx >= 0) {
                    AggressionScorer.Candidate c = candidates.get(mateIdx);
                    d.move = c.move;
                    for (StockfishEngine.Line l : result.lines) if (l.move.equals(c.move.toUci())) fill(d, l);
                    d.note = c.reason;
                    remember(state, d);
                    return d;
                }
            }
            int tolerance = s.style.toleranceCp;
            if (s.style == PlayStyle.TACTICIAN) {
                // Klar gewonnen: den Sieg genuesslich in die Laenge ziehen (select haelt den Gewinn fest)
                int best = Integer.MIN_VALUE;
                for (AggressionScorer.Candidate c : candidates) if (!c.mate) best = Math.max(best, c.engineCp);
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
            if (s.style == PlayStyle.TACTICIAN) underpromote(state, d);
        }
        remember(state, d);
        return d;
    }

    /** Merkt sich die erwartete Bewertung nach der Antwort des Gegners (fuer den Gegner-Fehlerzaehler). */
    private void remember(GameState state, Decision d) {
        if (d.scoreCp == null) return;
        synchronized (expected) { expected.put(state.plyCount() + 1, clampCp(d)); }
    }

    /** Vergleicht die jetzige Bewertung mit der Erwartung vor dem letzten Gegnerzug. */
    private void recordLoss(GameState state, StockfishEngine.Line best) {
        int ply = state.plyCount() - 1;
        synchronized (expected) {
            Integer before = expected.get(ply);
            if (before == null) return;
            int now = best.mate ? (best.score > 0 ? 2000 : -2000) : Math.max(-2000, Math.min(2000, best.score));
            // Ueber +800 ist die Partie ohnehin entschieden: Schwankungen dort zaehlen kaum
            int loss = Math.min(now, 800) - Math.min(before, 800);
            losses.put(ply, Math.max(0, loss));
        }
    }

    private static int clampCp(Decision d) {
        if (d.mateIn != null) return d.mateIn > 0 ? 2000 : -2000;
        return Math.max(-2000, Math.min(2000, d.scoreCp));
    }

    /**
     * Ragebait-Matt: unter den Mattvarianten (hoechstens zwei Zuege laenger als die kuerzeste) die,
     * bei der ein Bauer, ein Springer oder eine Unterverwandlung das Matt setzt.
     */
    private int ragebaitMate(GameState state, java.util.List<AggressionScorer.Candidate> candidates) {
        int shortest = Integer.MAX_VALUE;
        for (AggressionScorer.Candidate c : candidates) if (c.mate && c.engineCp > 0) shortest = Math.min(shortest, c.engineCp);
        if (shortest == Integer.MAX_VALUE) return -1;
        int bestIdx = -1, bestRank = 0, bestLen = Integer.MAX_VALUE;
        for (int i = 0; i < candidates.size(); i++) {
            AggressionScorer.Candidate c = candidates.get(i);
            if (!c.mate || c.engineCp <= 0 || c.engineCp > shortest + 2) continue;
            String finisher = mateFinisher(state, c.pv, c.engineCp);
            int rank = finisher == null ? 0 : finisher.equals("Unterverwandlung") ? 4 : finisher.equals("Bauer") ? 3
                    : finisher.equals("Springer") ? 2 : finisher.equals("Koenig") ? 3 : 0;
            if (rank > bestRank || (rank == bestRank && rank > 0 && c.engineCp < bestLen)) {
                bestRank = rank; bestIdx = i; bestLen = c.engineCp;
                c.reason = finisher == null ? "Matt" : "Matt mit " + (finisher.equals("Unterverwandlung") ? "Unterverwandlung" : "dem " + finisher);
            }
        }
        return bestRank > 0 ? bestIdx : -1;
    }

    /** Welche Figur setzt am Ende der Variante matt? null, wenn die Variante unvollstaendig ist. */
    static String mateFinisher(GameState state, String pv, int mateIn) {
        if (pv == null || pv.isEmpty()) return null;
        String[] moves = pv.trim().split("\\s+");
        int plies = 2 * mateIn - 1;
        if (moves.length < plies) return null;
        GameState g = state.copy();
        for (int i = 0; i < plies; i++) {
            Move m = Move.fromUci(moves[i], g);
            if (m == null) return null;
            if (i == plies - 1) {
                GameState after = g.copy();
                after.makeMove(m);
                if (!after.legalMoves().isEmpty() || !after.isInCheck(after.getTurn())) return null;
                if (m.promotion != null && m.promotion != PieceType.QUEEN) return "Unterverwandlung";
                Piece p = g.get(m.fromRow, m.fromCol);
                if (p == null) return null;
                switch (p.getType()) {
                    case PAWN: return "Bauer";
                    case KNIGHT: return "Springer";
                    case KING: return "Koenig";
                    default: return "Rest";
                }
            }
            g.makeMove(m);
        }
        return null;
    }

    /** Ragebait: Springer/Turm/Laeufer statt Dame, wenn die Stellung trotzdem klar gewonnen bleibt. */
    private void underpromote(GameState state, Decision d) {
        if (d.move == null || d.move.promotion != PieceType.QUEEN) return;
        boolean winning = (d.mateIn != null && d.mateIn > 0) || (d.scoreCp != null && d.scoreCp >= 600);
        if (!winning || cancelled) return;
        String base = d.move.toUci().substring(0, 4);
        java.util.List<String> order = new java.util.ArrayList<String>(java.util.Arrays.asList("n", "r", "b"));
        java.util.Collections.shuffle(order, random);
        order.remove("n"); order.add(0, "n");                   // Springer ist am nervigsten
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
