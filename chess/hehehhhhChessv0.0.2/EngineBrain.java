/**
 * Zugwahl der KI ohne Stockfish. Reines Java ohne Fenster/Prozesse: laeuft genauso im Browser
 * (Handy-Version, siehe Ordner "handy").
 *
 *  1. Eroeffnungsbuch (Gambits passend zum Stil)
 *  2. "Automatisch": waehlt den Stil aus den Zuegen des Gegners
 *  3. Volle Staerke: eigene Engine mit mehreren Varianten (MultiPV). Stilzuege nur, wenn sie objektiv
 *     halten; Opfer nur, wenn die Engine danach klaren Vorteil sieht (und eine zweite, tiefere Pruefung zustimmt).
 *  4. Begrenzte Elo: menschliches Modell - begrenzte Rechentiefe, uebersehene (unauffaellige) Zuege und
 *     Zufall passend zur Spielstaerke. Fehler entstehen so wie bei Menschen: durch zu kurzes Rechnen
 *     und Uebersehen, nicht durch zufaellige Unsinnszuege.
 *  5. Aufgabe anbieten, wenn die Partie hoffnungslos ist. Lehnt der Gegner ab, sucht der Comeback-Modus
 *     (swindle) fuer den Rest der Partie nach Fallen, Patt- und Dauerschach-Chancen.
 *  6. Stil "Aggressiv" gegen Menschen: so schnell wie moeglich matt, mit Fallen je Spielstaerke (MateHunter).
 */
final class EngineBrain {
    /** Laufende Bewertung fuer die Anzeige, immer aus Sicht von Weiss. */
    interface InfoListener { void info(int whiteCp, Integer whiteMate, int depth, String pvUci); }

    /** Alles, was die Zugwahl wissen muss (unabhaengig von den Fenster-Einstellungen). */
    static final class Config {
        int elo = 3200;
        boolean maximum = true;
        PlayStyle style = PlayStyle.SOLID;
        OpponentType opponent = OpponentType.HUMAN;
        String preferredGambit = "";
        boolean useBook = true;
        boolean allowResign = true;
        /** Comeback-Modus: der Gegner hat die angebotene Aufgabe abgelehnt. */
        boolean swindle;
        /** Zielzeit und Obergrenze fuer diesen Zug in ms. */
        long timeMs = 1000, hardMs = 3000;

        Config copy() {
            Config c = new Config();
            c.elo = elo; c.maximum = maximum; c.style = style; c.opponent = opponent; c.preferredGambit = preferredGambit;
            c.useBook = useBook; c.allowResign = allowResign; c.swindle = swindle; c.timeMs = timeMs; c.hardMs = hardMs;
            return c;
        }
    }

    private final InternalEngine engine = new InternalEngine();
    private final java.util.Random random;
    private volatile boolean cancelled;

    // ---- Gegner lesen ("Automatisch") und Ragebait
    /** Erwartete Bewertung (Sicht der KI) nach dem Gegnerzug mit diesem Halbzug-Index. */
    private final java.util.Map<Integer, Integer> expected = new java.util.HashMap<Integer, Integer>();
    /** Tatsaechlicher Verlust des Gegnerzugs mit diesem Halbzug-Index. */
    private final java.util.Map<Integer, Integer> losses = new java.util.HashMap<Integer, Integer>();
    private PlayStyle autoStyle, autoPending;
    private int autoSincePly;
    private final Taunts taunts = new Taunts();
    /** Halbzug -> Stellung war fuer die KI hoffnungslos (fuer das Aufgeben). */
    private final java.util.Map<Integer, Boolean> hopeless = new java.util.HashMap<Integer, Boolean>();
    /** Aggressiv: spielt diese Partie Mattfallen (null = noch nicht entschieden). */
    private Boolean trapPlan;

    EngineBrain() { this(new java.util.Random()); }
    EngineBrain(java.util.Random random) { this.random = random; }

    void newGame() {
        engine.clearHash();
        synchronized (expected) { expected.clear(); losses.clear(); hopeless.clear(); }
        autoStyle = null; autoPending = null; autoSincePly = 0;
        trapPlan = null;
        taunts.reset();
    }

    void cancel() { cancelled = true; engine.stop(); }

    /** Stil, den "Automatisch" zuletzt gewaehlt hat (null = noch keiner). */
    PlayStyle autoStyle() { return autoStyle; }

    // ====================================================================== Zugwahl

    Decision choose(GameState state, Config c, InfoListener listener) {
        cancelled = false;
        Decision d = new Decision();
        java.util.List<Move> legal = state.legalMoves();
        if (legal.isEmpty()) return d;
        c = effectiveConfig(state, c, d);
        if (legal.size() == 1) {
            d.move = legal.get(0);
            d.source = "Einziger Zug";
            d.feelMs = 150;
            return d;
        }
        // ---------- 0. Comeback-Modus (Aufgabe abgelehnt)
        if (c.swindle) {
            swindle(state, c, listener, d);
            if (d.move == null) d.move = legal.get(0);
            finish(state, c, d);
            return d;
        }
        // ---------- 1a. Aggressiv gegen Menschen: Mattfallen passend zur Spielstaerke
        if (c.useBook && c.style == PlayStyle.AGGRESSIVE && c.opponent == OpponentType.HUMAN && !c.maximum) {
            int tier = MateHunter.tier(c.elo, false);
            if (trapPlan == null)
                trapPlan = state.getMoveHistory().size() <= 1 && random.nextDouble() < (tier == 1 ? 0.95 : tier == 2 ? 0.8 : 0);
            OpeningBook.Choice trap = trapPlan ? OpeningBook.chooseMateTrap(state, state.getTurn(), c.elo, random) : null;
            Move m = trap == null ? null : Move.fromUci(trap.uci, state);
            if (m != null) {
                d.move = m;
                d.source = "Buch";
                d.opening = trap.line.name;
                d.note = trap.line.san.endsWith("#") ? "Mattfalle (" + MateHunter.PLAN[tier] + ")" : MateHunter.PLAN[tier];
                d.feelMs = 200 + random.nextInt(250);
                finish(state, c, d);
                return d;
            }
        }
        // ---------- 1. Eroeffnungsbuch
        if (c.useBook && c.elo >= 1000) {
            OpeningBook.Choice choice = OpeningBook.choose(state, state.getTurn(), c.style, c.opponent, c.preferredGambit, random);
            if (choice != null) {
                Move m = Move.fromUci(choice.uci, state);
                if (m != null) {
                    d.move = m;
                    d.source = "Buch";
                    d.opening = choice.line.name;
                    d.note = bookNote(choice, c);
                    d.feelMs = 250 + random.nextInt(250);
                    finish(state, c, d);
                    return d;
                }
            }
        }
        // ---------- 2. Volle Staerke oder menschliches Modell
        if (c.maximum) strong(state, c, listener, d);
        else human(state, c, listener, d);
        if (d.move == null) d.move = legal.get(0);
        finish(state, c, d);
        return d;
    }

    private static String bookNote(OpeningBook.Choice choice, Config c) {
        if (choice.line.family == OpeningBook.Family.TROLL) return "Troll-Eroeffnung";
        if (choice.line.family == OpeningBook.Family.MATE) return "Mattfalle";
        if (c.style == PlayStyle.TACTICIAN && choice.line.family == OpeningBook.Family.CLASSIC) return "Fallen-Eroeffnung";
        if (choice.line.gambit) return choice.line.soundness == OpeningBook.Soundness.WILD ? "wildes Gambit" : "Gambit";
        if (c.style.book == PlayStyle.Book.THEORY) return "Theoriezug";
        if (c.style.book == PlayStyle.Book.CLASSIC) return "klassisches Gambit";
        return choice.line.soundness == OpeningBook.Soundness.WILD ? "wildes Gambit gegen Menschen" : "scharfes Gambit";
    }

    /** Fuer Zuege, die Stockfish gewaehlt hat: dieselben Sprueche und Hinweise. */
    void finishForStockfish(GameState state, Config c, Decision d) { finish(state, c, d); }

    /** Sprueche, Stilwechsel-Hinweis und gemessener Gegnerfehler. */
    private void finish(GameState state, Config c, Decision d) {
        if (d.move == null || c.opponent != OpponentType.HUMAN) return;
        synchronized (expected) { d.opponentLossCp = losses.get(state.plyCount() - 1); }
        if (c.style == PlayStyle.TACTICIAN) d.taunt = taunts.pick(state, d);
        if (d.styleReason != null && d.taunt == null) d.taunt = d.styleReason;
    }

    // ====================================================================== Volle Staerke

    private void strong(GameState state, Config c, InfoListener listener, Decision d) {
        boolean vsHuman = c.opponent == OpponentType.HUMAN;
        boolean styled = vsHuman && c.style != PlayStyle.SOLID;
        int multi = styled ? Math.max(3, c.style.multiPv) : 1;
        InternalEngine.Params p = new InternalEngine.Params();
        p.timeMs = Math.max(30, c.timeMs);
        p.hardTimeMs = Math.max(p.timeMs, c.hardMs);
        p.adaptive = true;
        p.multiPv = multi;
        p.aggression = styled ? c.style.aggression : 0;
        p.contempt = vsHuman ? c.style.contempt : 10;
        FastBoard b = FastBoard.fromGameState(state);
        InternalEngine.Result r = engine.think(b, p, info(listener, state.getTurn()));
        if (r.move == 0) return;
        d.source = "Eigene Engine";
        fill(d, b, r.lines.isEmpty() ? null : r.lines.get(0), r);
        d.move = b.toMove(r.move, state);
        int best = d.mateIn != null ? (d.mateIn > 0 ? 2000 : -2000) : d.scoreCp;
        if (vsHuman) recordLoss(state, best);
        checkResign(state, c, d, best);

        if (styled && r.lines.size() > 1 && !cancelled) {
            java.util.List<AggressionScorer.Candidate> candidates = new java.util.ArrayList<AggressionScorer.Candidate>();
            java.util.Map<AggressionScorer.Candidate, InternalEngine.Line> lineOf = new java.util.HashMap<AggressionScorer.Candidate, InternalEngine.Line>();
            for (InternalEngine.Line l : r.lines) {
                Move m = b.toMove(l.move, state);
                if (m == null) continue;
                AggressionScorer.Candidate cand = new AggressionScorer.Candidate();
                cand.move = m; cand.mate = l.mate(); cand.engineCp = l.mate() ? l.mateIn() : l.score; cand.pv = l.pv;
                StringBuilder reason = new StringBuilder();
                cand.bonus = c.style.classic() ? AggressionScorer.bonus(state, m, c.style, reason)
                        : StyleScorer.bonus(state, m, c.style, l.mate() ? (l.score > 0 ? 10000 : -10000) : l.score, reason);
                if (c.style == PlayStyle.AGGRESSIVE) cand.bonus += MateHunter.bonus(b, l.move, 4, state.plyCount(), reason);
                cand.reason = reason.toString();
                candidates.add(cand);
                lineOf.put(cand, l);
            }
            if (candidates.size() >= 2) {
                guardSacrifices(state, candidates);
                if (c.style == PlayStyle.TACTICIAN) {
                    int mateIdx = ragebaitMate(state, candidates);
                    if (mateIdx >= 0) {
                        AggressionScorer.Candidate cand = candidates.get(mateIdx);
                        d.move = cand.move;
                        fill(d, b, lineOf.get(cand), null);
                        d.note = cand.reason;
                        remember(state, d);
                        return;
                    }
                }
                int tolerance = c.style.toleranceCp;
                if (c.style == PlayStyle.TACTICIAN) {
                    int top = Integer.MIN_VALUE;
                    for (AggressionScorer.Candidate cand : candidates) if (!cand.mate) top = Math.max(top, cand.engineCp);
                    if (top >= 400) tolerance = Math.max(tolerance, Math.min(350, (top - 300) / 2));
                }
                int idx = AggressionScorer.select(candidates, tolerance, random);
                if (idx >= 0) {
                    AggressionScorer.Candidate chosen = candidates.get(idx), top = candidates.get(0);
                    if (!chosen.move.toUci().equals(top.move.toUci())) {
                        boolean sac = StyleScorer.features(state, chosen.move).sacrificeCp >= 100;
                        if (!sac || verifySacrifice(state, chosen.move, c)) {
                            d.move = chosen.move;
                            d.deviationCp = Math.max(0, valueOf(top) - valueOf(chosen));
                            d.note = chosen.reason.isEmpty() ? "Stilzug" : chosen.reason;
                            fill(d, b, lineOf.get(chosen), null);
                        } else {
                            d.note = "Opfer verworfen (haelt nicht)";
                        }
                    } else if (!chosen.reason.isEmpty()) {
                        d.note = chosen.reason;
                    }
                }
                if (c.style == PlayStyle.TACTICIAN) underpromote(state, d, c);
            }
        }
        d.feelMs = 0;   // die Engine teilt ihre Zeit selbst ein (klare Zuege schnell)
        remember(state, d);
    }

    /**
     * Keine sinnlosen Opfer: ein Kandidat, der Material hergibt, bleibt nur im Rennen, wenn er (fast) so gut
     * ist wie der beste Zug und die Engine danach klaren Vorteil (>= +0,60) sieht - oder Matt.
     */
    static void guardSacrifices(GameState state, java.util.List<AggressionScorer.Candidate> candidates) {
        int bestValue = Integer.MIN_VALUE;
        for (AggressionScorer.Candidate cand : candidates) bestValue = Math.max(bestValue, valueOf(cand));
        for (int i = 1; i < candidates.size(); i++) {
            AggressionScorer.Candidate cand = candidates.get(i);
            if (cand.mate && cand.engineCp > 0) continue;
            if (StyleScorer.features(state, cand.move).sacrificeCp < 100) continue;
            if (valueOf(cand) < bestValue - 15 || valueOf(cand) < 60) cand.bonus = -100000;
        }
    }

    /** Zweite, laengere Pruefung eines Opfers: nur spielen, wenn es tiefer gerechnet weiter Vorteil bringt. */
    private boolean verifySacrifice(GameState state, Move move, Config c) {
        if (cancelled) return false;
        FastBoard b = FastBoard.fromGameState(state);
        int m = b.parseUci(move.toUci());
        if (m == 0) return false;
        InternalEngine.Params p = new InternalEngine.Params();
        p.timeMs = Math.max(80, c.timeMs / 2);
        p.hardTimeMs = p.timeMs * 2;
        p.searchMoves = new int[]{m};
        InternalEngine.Result r = engine.think(b, p, null);
        if (cancelled || r.move != m) return false;
        return r.mate() ? r.score > 0 : r.score >= 40;
    }

    /** Ragebait: Springer/Turm/Laeufer statt Dame, wenn die Stellung trotzdem klar gewonnen bleibt. */
    private void underpromote(GameState state, Decision d, Config c) {
        if (d.move == null || d.move.promotion != PieceType.QUEEN || cancelled) return;
        boolean winning = (d.mateIn != null && d.mateIn > 0) || (d.scoreCp != null && d.scoreCp >= 600);
        if (!winning) return;
        String base = d.move.toUci().substring(0, 4);
        java.util.List<String> order = new java.util.ArrayList<String>(java.util.Arrays.asList("r", "b"));
        java.util.Collections.shuffle(order, random);
        order.add(0, "n");                   // Springer ist am nervigsten
        for (String piece : order) {
            Move m = Move.fromUci(base + piece, state);
            if (m == null) continue;
            FastBoard b = FastBoard.fromGameState(state);
            int fm = b.parseUci(m.toUci());
            if (fm == 0) continue;
            InternalEngine.Params p = new InternalEngine.Params();
            p.timeMs = 120; p.hardTimeMs = 250; p.searchMoves = new int[]{fm};
            InternalEngine.Result r = engine.think(b, p, null);
            if (cancelled) return;
            if (r.move == fm && (r.mate() ? r.score > 0 : r.score >= 500)) {
                d.move = m;
                fill(d, b, r.lines.isEmpty() ? null : r.lines.get(0), r);
                d.note = "Unterverwandlung" + (d.note == null || d.note.isEmpty() ? "" : ", " + d.note);
                return;
            }
        }
    }

    // ====================================================================== Menschliches Modell

    /**
     * Eine Spielstaerke-Stufe. Werte zwischen den Stufen werden interpoliert.
     *  depth: Wahrscheinlichkeiten fuer die Rechentiefe 0..11 Halbzuege (0 = "Hoffnungsschach": nur der eigene Zug zaehlt)
     *  temperature: wie stark die Wahl um den gefuehlt besten Zug streut, in Prozentpunkten Gewinnchance
     *               (kleine Ungenauigkeiten oft, grosse Patzer selten - die entstehen durch Uebersehen)
     *  blind: Grundwahrscheinlichkeit, einen unauffaelligen Zug gar nicht zu sehen
     */
    static final class Level {
        final int elo;
        final double temperature;
        final double blind;
        final double[] depth;
        Level(int elo, double temperature, double blind, double... depth) {
            this.elo = elo; this.temperature = temperature; this.blind = blind; this.depth = depth;
        }
    }

    /** Kalibriert mit Selbstpartien und der eigenen Partieanalyse (siehe README, "Elo-Stufen"). */
    static final Level[] LEVELS = {
        new Level(400, 9.0, 0.48, 0.55, 0.40, 0.05),
        new Level(800, 6.5, 0.30, 0.15, 0.50, 0.30, 0.05),
        new Level(1200, 4.2, 0.23, 0, 0.30, 0.45, 0.22, 0.03),
        new Level(1600, 3.0, 0.13, 0, 0, 0, 0.20, 0.35, 0.30, 0.15),
        new Level(2000, 2.0, 0.07, 0, 0, 0, 0, 0, 0.25, 0.35, 0.25, 0.15),
        new Level(2400, 1.0, 0.03, 0, 0, 0, 0, 0, 0, 0, 0.30, 0.40, 0.30),
        new Level(2800, 0.3, 0.0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0.30, 0.40, 0.30),
    };

    /** Interpolierte Stufe fuer eine beliebige Elo. */
    static Level level(int elo) {
        if (elo <= LEVELS[0].elo) return LEVELS[0];
        for (int i = 1; i < LEVELS.length; i++) {
            Level hi = LEVELS[i], lo = LEVELS[i - 1];
            if (elo <= hi.elo) {
                double f = (elo - lo.elo) / (double) (hi.elo - lo.elo);
                double[] dep = new double[12];
                for (int k = 0; k < 12; k++) {
                    double a = k < lo.depth.length ? lo.depth[k] : 0, z = k < hi.depth.length ? hi.depth[k] : 0;
                    dep[k] = a + f * (z - a);
                }
                return new Level(elo, lo.temperature + f * (hi.temperature - lo.temperature),
                        lo.blind + f * (hi.blind - lo.blind), dep);
            }
        }
        return LEVELS[LEVELS.length - 1];
    }

    private int sampleDepth(Level lv) {
        double sum = 0;
        for (double v : lv.depth) sum += v;
        double x = random.nextDouble() * sum;
        for (int k = 0; k < lv.depth.length; k++) { x -= lv.depth[k]; if (x <= 0) return k; }
        return lv.depth.length - 1;
    }

    private void human(GameState state, Config c, InfoListener listener, Decision d) {
        Level lv = level(c.elo);
        boolean vsHuman = c.opponent == OpponentType.HUMAN;
        FastBoard b = FastBoard.fromGameState(state);

        // a) Die "Wahrheit" (fuer Anzeige, Aufgeben und den Fehlerzaehler): kurze normale Suche.
        InternalEngine.Params tp = new InternalEngine.Params();
        tp.timeMs = Math.max(40, Math.min(c.timeMs / 2, 400));
        tp.hardTimeMs = tp.timeMs * 2;
        tp.adaptive = true;
        tp.contempt = vsHuman ? c.style.contempt : 10;
        InternalEngine.Result truth = engine.think(b, tp, info(listener, state.getTurn()));
        if (cancelled || truth.move == 0) { if (truth.move != 0) d.move = b.toMove(truth.move, state); return; }
        int truthValue = truth.mate() ? (truth.score > 0 ? 2000 : -2000) : truth.score;
        if (vsHuman) recordLoss(state, truthValue);

        // b) Was der "Mensch" rechnet: alle Zuege bis zur gewuerfelten Tiefe.
        int depth = sampleDepth(lv);
        int[] moves = new int[256];
        int n = b.generateLegal(moves);
        int[] perceived = new int[n];
        if (depth == 0) {
            for (int i = 0; i < n; i++) {
                b.makeMove(moves[i]);
                perceived[i] = -engine.staticEval(b);
                if (b.inCheck() && b.generateLegal(new int[256]) == 0) perceived[i] = InternalEngine.MATE;
                b.unmakeMove();
            }
        } else {
            InternalEngine.Params pp = new InternalEngine.Params();
            pp.maxDepth = depth;
            pp.multiPv = depth <= 4 ? n : depth <= 7 ? Math.min(n, 8) : Math.min(n, 5);
            pp.timeMs = Math.max(60, c.hardMs * 2 / 3);
            pp.hardTimeMs = Math.max(pp.timeMs, c.hardMs);
            pp.contempt = tp.contempt;
            pp.aggression = vsHuman && c.style != PlayStyle.SOLID ? c.style.aggression : 0;
            InternalEngine.Result r = engine.think(b, pp, null);
            if (cancelled) { d.move = b.toMove(truth.move, state); return; }
            int floor = Integer.MAX_VALUE;
            java.util.Map<Integer, Integer> byMove = new java.util.HashMap<Integer, Integer>();
            for (InternalEngine.Line l : r.lines) { byMove.put(l.move, l.score); floor = Math.min(floor, l.score); }
            for (int i = 0; i < n; i++) {
                Integer v = byMove.get(moves[i]);
                perceived[i] = v != null ? v : floor - 60;        // nicht unter den Kandidaten: wirkt schwach
            }
        }

        // c) Uebersehen: unauffaellige Zuege werden manchmal gar nicht in Betracht gezogen.
        boolean[] seen = new boolean[n];
        int seenCount = 0, mostSalient = 0;
        double minBlind = 9;
        Move last = lastMove(state);
        boolean hunter = vsHuman && c.style == PlayStyle.AGGRESSIVE;     // Aggressiv: sucht immer zuerst das Matt
        int tier = MateHunter.tier(c.elo, false);
        for (int i = 0; i < n; i++) {
            double pb = lv.blind * blindFactor(b, moves[i], last);
            if (hunter && perceived[i] >= InternalEngine.MATE_BOUND) pb = 0;
            if (pb < minBlind) { minBlind = pb; mostSalient = i; }
            seen[i] = random.nextDouble() >= Math.min(0.9, pb);
            if (seen[i]) seenCount++;
        }
        if (seenCount == 0) seen[mostSalient] = true;

        // d) Wahl: gefuehlt beste Zuege bevorzugt, Streuung nach Spielstaerke, Stil als kleiner Bonus.
        double[] weight = new double[n];
        double top = -1e9;
        int[] utility = new int[n];
        boolean styled = vsHuman && c.style != PlayStyle.SOLID;
        for (int i = 0; i < n; i++) {
            if (!seen[i]) continue;
            int u = perceived[i];
            if (styled && Math.abs(u) < InternalEngine.MATE_BOUND) {
                Move m = b.toMove(moves[i], state);
                if (m != null) {
                    int bonus = c.style.classic() ? AggressionScorer.bonus(state, m, c.style, null)
                            : StyleScorer.bonus(state, m, c.style, u, null);
                    if (hunter) bonus += MateHunter.bonus(b, moves[i], tier, state.plyCount(), null);
                    // auch Menschen opfern nicht, wenn sie es nicht fuer gut halten
                    if (StyleScorer.features(state, m).sacrificeCp >= 100 && u < 40) bonus = Math.min(bonus, 0);
                    int cap = hunter ? MateHunter.cap(tier) : 60;
                    u += Math.max(-cap, Math.min(cap, hunter ? bonus * 3 / 4 : bonus / 2));
                }
            }
            utility[i] = u;
            top = Math.max(top, u);
        }
        double sum = 0;
        for (int i = 0; i < n; i++) {
            if (!seen[i]) continue;
            // Gewinnchance allein waere in klaren Stellungen fast flach (dann laege freies Material herum und die
            // Partie wuerde endlos gezogen); ein Anteil nach Centipawns haelt die Wahl auch dort zielstrebig.
            double t = Math.max(0.2, lv.temperature);
            double dWin = (winPercent(utility[i]) - winPercent(top)) / t;
            double dCp = (clampCp(utility[i]) - clampCp(top)) / (10.9 * t);
            double diff = 0.6 * dWin + 0.4 * dCp;
            // Ein Mensch spielt nicht wissentlich einen Zug, den er fuer klar schlechter haelt:
            // grobe Fehler entstehen nur durch Uebersehen und zu kurzes Rechnen (oben), nicht durch Wuerfeln.
            boolean knowinglyBad = winPercent(top) - winPercent(utility[i]) > 12 || clampCp(top) - clampCp(utility[i]) > 220;
            if (top >= InternalEngine.MATE_BOUND && utility[i] >= InternalEngine.MATE_BOUND) {
                // Mehrere Matts gesehen: das kuerzere ist "offensichtlicher"; Aggressiv nimmt immer das kuerzeste.
                double extraPlies = top - utility[i];
                diff = hunter ? (extraPlies > 0 ? -99 : 0) : -1.2 * extraPlies;
                knowinglyBad = false;
            }
            weight[i] = diff < -30 || knowinglyBad ? 0 : Math.exp(diff);
            sum += weight[i];
        }
        int pick = mostSalient;
        double x = random.nextDouble() * sum;
        for (int i = 0; i < n; i++) {
            if (weight[i] <= 0) continue;
            x -= weight[i];
            if (x <= 0) { pick = i; break; }
        }

        d.move = b.toMove(moves[pick], state);
        d.source = "Eigene Engine (" + c.elo + " Elo)";
        d.depth = truth.depth;
        d.pv = truth.pv;
        if (truth.mate()) { InternalEngine.Line l = new InternalEngine.Line(); l.score = truth.score; d.mateIn = l.mateIn(); d.scoreCp = truth.score > 0 ? 100000 : -100000; }
        else d.scoreCp = truth.score;
        if (moves[pick] != truth.move) {
            d.pv = FastBoard.toUci(moves[pick]);
            d.note = depth == 0 ? "rechnet nicht voraus" : "rechnet " + depth + (depth == 1 ? " Halbzug" : " Halbzuege") + " voraus";
        }
        checkResign(state, c, d, truthValue);

        // e) Gefuehlte Bedenkzeit: klare Zuege schnell, viele gleichwertige Moeglichkeiten langsam.
        int close = 0;
        for (int i = 0; i < n; i++) if (seen[i] && utility[i] >= top - 40) close++;
        boolean obvious = close <= 1 || (last != null && isRecapture(state, d.move, last));
        long feel = obvious ? 250 + random.nextInt(250) : 500 + 220L * Math.min(5, close - 1) + random.nextInt(400);
        if (truth.bestChanges > 1) feel += 400;
        d.feelMs = Math.min(feel, Math.max(150, c.hardMs));
        remember(state, d);
    }

    private static double clampCp(double cp) { return Math.max(-1500, Math.min(1500, cp)); }

    /** Gewinnchance in Prozent (Formel wie lichess); Matt = 0 oder 100. */
    static double winPercent(double cp) {
        if (cp >= InternalEngine.MATE_BOUND) return 100;
        if (cp <= -InternalEngine.MATE_BOUND) return 0;
        return 100.0 / (1.0 + Math.exp(-0.00368208 * cp));
    }

    /** Wie leicht wird dieser Zug uebersehen? (1 = normal, kleiner = auffaellig, groesser = unauffaellig) */
    private static double blindFactor(FastBoard b, int m, Move last) {
        int from = FastBoard.from(m), to = FastBoard.to(m);
        int piece = b.sq[from], victim = b.sq[to];
        int type = FastBoard.type(piece), color = FastBoard.color(piece);
        double f = 1.0;
        if (victim != 0 || FastBoard.flag(m) == FastBoard.FLAG_EP) {
            f *= 0.35;
            if (last != null && to == last.toRow * 8 + last.toCol) f *= 0.15;   // gerade gezogene Figur schlagen
        }
        if (FastBoard.promo(m) != 0) f *= 0.2;
        if (FastBoard.flag(m) == FastBoard.FLAG_CASTLE) f *= 0.3;
        if (b.makeMove(m)) {
            if (b.inCheck()) f *= 0.5;
            b.unmakeMove();
        }
        int fr = from >> 3, tr = to >> 3, fc = from & 7, tc = to & 7;
        int forward = color == FastBoard.WHITE ? fr - tr : tr - fr;          // Zeile 0 = Reihe 8
        if (type != FastBoard.PAWN && type != FastBoard.KING && forward < 0) f *= 1.8;   // Rueckzug
        int dist = Math.max(Math.abs(fr - tr), Math.abs(fc - tc));
        if ((type == FastBoard.BISHOP || type == FastBoard.QUEEN || type == FastBoard.ROOK) && dist >= 4) f *= 1.4;
        if (type == FastBoard.KNIGHT && (tc == 0 || tc == 7)) f *= 1.3;
        // eigene angegriffene Figur wegziehen faellt auf
        if (type != FastBoard.PAWN && type != FastBoard.KING && b.isAttacked(from, color ^ 1)) f *= 0.5;
        return f;
    }

    private static Move lastMove(GameState state) {
        java.util.List<String> h = state.getMoveHistory();
        if (h.isEmpty()) return null;
        String u = h.get(h.size() - 1);
        if (u.length() < 4) return null;
        Move m = new Move(8 - (u.charAt(1) - '0'), u.charAt(0) - 'a', 8 - (u.charAt(3) - '0'), u.charAt(2) - 'a');
        return m;
    }

    private static boolean isRecapture(GameState state, Move m, Move last) {
        return m != null && m.toRow == last.toRow && m.toCol == last.toCol && state.get(m.toRow, m.toCol) != null;
    }

    // ====================================================================== Comeback-Modus

    /** Sprueche im Comeback-Modus (nicht bei jedem Zug). */
    private static final String[] COMEBACK_TAUNTS = {
        "Noch ist nichts entschieden.", "Ein falscher Zug - und es kippt.", "Siehst du es?", "Vorsicht...",
        "Ich gebe nicht auf.", "Bist du sicher?", "Jetzt wird es eng.", "Patt waere auch schoen, oder?",
    };

    /**
     * Comeback-Modus: die Stellung ist verloren und der Gegner hat die Aufgabe abgelehnt. Gesucht wird nicht der
     * objektiv beste Zug, sondern der mit den groessten Rettungschancen gegen einen Menschen:
     *
     *  1. Volle Suche mit mehreren Varianten (bis zu sechs Kandidaten), objektive Bewertung je Kandidat.
     *  2. Fuer jeden Kandidaten: die "natuerlichen" Antworten des Gegners - das, was eine kurze Suche
     *     (zwei Halbzuege, wie ein Mensch, der nur das Naheliegende sieht) fuer gut haelt - plus die objektiv
     *     beste Antwort (ein guter Gegner findet sie).
     *  3. Jede dieser Antworten wird tief nachgerechnet. Erwartete Gewinnchance = Mittel ueber die Antworten.
     *     Patt und Dauerschach zaehlen als Remis (50 %) - aus verlorener Stellung ein riesiger Gewinn.
     *  4. Gewaehlt wird der Zug mit der besten Mischung aus erwarteter (70 %) und objektiver Chance (30 %).
     *
     * Haelt die Stellung wieder (Bewertung ueber -1,50), spielt die KI einfach den besten Zug.
     */
    // Gegnermodell. Gemessen mit Selbstpartien gegen das menschliche Modell aus verlorenen Stellungen (siehe README):
    // naheliegende Antworten bei Rechentiefe d und d+1 (Gewicht W1/W2), die beste Antwort (OBJ); MIX mischt die
    // erwartete mit der objektiven Chance; abgewichen wird erst ab DEV Prozentpunkten, und nur Umschwuenge ab
    // SWING Prozentpunkten zaehlen als Falle.
    static final double SW_W1 = 0.4, SW_W2 = 0.3, SW_OBJ = 0.3, SW_MIX = 0.7, SW_DEV = 0.5, SW_SWING = 12, SW_ROOT = 0.2;
    static final int SW_PV = 5;

    private void swindle(GameState state, Config c, InfoListener listener, Decision d) {
        boolean vsHuman = c.opponent == OpponentType.HUMAN;
        FastBoard b = FastBoard.fromGameState(state);
        // 1. Volle normale Suche (wie bei voller Staerke): bester Zug und objektive Bewertung.
        InternalEngine.Params p0 = new InternalEngine.Params();
        p0.timeMs = Math.max(100, c.timeMs);
        p0.hardTimeMs = Math.max(p0.timeMs, c.hardMs);
        p0.adaptive = true;
        p0.contempt = 0;                      // Remis ist aus verlorener Stellung willkommen
        InternalEngine.Result r0 = engine.think(b, p0, info(listener, state.getTurn()));
        if (r0.move == 0 || cancelled) { if (r0.move != 0) d.move = b.toMove(r0.move, state); return; }
        // 2. Kandidaten fuer die Fallensuche (die Suche oben hat die Hashtabelle schon gefuellt);
        //    danach bekommt die Fallensuche noch einmal etwa so viel Zeit wie die normale Suche.
        int best0 = r0.mate() ? (r0.score > 0 ? 2000 : -2000) : r0.score;
        if (best0 > -150) {
            d.source = "Eigene Engine (Comeback-Modus)";
            d.move = b.toMove(r0.move, state);
            fill(d, b, r0.lines.isEmpty() ? null : r0.lines.get(0), r0);
            if (vsHuman) recordLoss(state, best0);
            d.feelMs = 0;
            d.note = "Comeback-Modus: die Stellung haelt wieder";
            remember(state, d);
            return;
        }
        long budget = Math.max(600, Math.min(9000, c.timeMs * 3 / 2));
        long started = System.currentTimeMillis();
        InternalEngine.Params p = new InternalEngine.Params();
        p.timeMs = Math.max(60, (long) (budget * SW_ROOT));
        p.hardTimeMs = p.timeMs;
        p.multiPv = SW_PV;
        p.contempt = 0;
        InternalEngine.Result r = engine.think(b, p, null);
        // Der Hauptzug der normalen Suche steht an erster Stelle. Verglichen wird aber mit den Bewertungen dieser
        // Suche (alle gleich tief) - tiefe gegen flache Bewertungen zu vergleichen, wuerde schlechtere Zuege
        // bevorzugen, weil flache Bewertungen oft zu optimistisch sind.
        int mainIdx = -1;
        for (int i = 0; i < r.lines.size(); i++) if (r.lines.get(i).move == r0.move) mainIdx = i;
        boolean comparable = r.move != 0 && mainIdx >= 0 && r.lines.size() >= 2;
        if (comparable) r.lines.add(0, r.lines.remove(mainIdx));
        InternalEngine.Line mainDeep = r0.lines.isEmpty() ? null : r0.lines.get(0);
        d.source = "Eigene Engine (Comeback-Modus)";
        d.move = b.toMove(r0.move, state);
        fill(d, b, mainDeep, r0);
        if (vsHuman) recordLoss(state, best0);
        d.feelMs = 0;
        if (!comparable || cancelled) { d.note = "Comeback-Modus: haelt so lange wie moeglich"; remember(state, d); return; }

        // Wie tief rechnet der Gegner? Geschaetzt aus der eingestellten Spielstaerke (man waehlt meist eine KI
        // in der Naehe der eigenen Staerke): 400-800 sieht 1-2 Halbzuege, 1600 etwa 4-5, 2400 fast alles.
        int oppDepth = opponentDepth(c.maximum ? 2400 : c.elo);
        int k = r.lines.size();
        Candidate[] cands = new Candidate[k];
        int[] buf = new int[256];
        long phaseEnd = started + budget * 80 / 100;
        for (int i = 0; i < k && !cancelled; i++) {
            InternalEngine.Line l = r.lines.get(i);
            Candidate cd = new Candidate();
            cands[i] = cd;
            cd.objective = winPercent(l.score);
            long perCandidate = Math.max(30, (phaseEnd - System.currentTimeMillis()) / (k - i));
            if (!b.makeMove(l.move)) { cands[i] = null; continue; }
            int nOpp = b.generateLegal(buf);
            if (nOpp == 0) {
                cd.terminal = b.inCheck() ? 100 : 50;                    // Matt oder Patt
            } else {
                // a) Was ein Mensch naheliegend findet: kurze Suchen aus Sicht des Gegners
                long shallowMs = Math.max(10, perCandidate / 12);
                naturalReplies(b, oppDepth, SW_W1, nOpp, shallowMs, cd.replies, cd.weights);
                naturalReplies(b, oppDepth + 1, SW_W2, nOpp, shallowMs, cd.replies, cd.weights);
                // b) Die objektiv beste Antwort (zweiter Zug der Hauptvariante) - ein guter Gegner findet sie
                String[] pv = l.pv == null ? new String[0] : l.pv.trim().split("\\s+");
                cd.objectiveReply = pv.length >= 2 ? b.parseUci(pv[1]) : 0;
                boolean merged = false;
                for (int j = 0; j < cd.replies.size(); j++)
                    if (cd.replies.get(j)[0] == cd.objectiveReply) { cd.weights.set(j, cd.weights.get(j) + SW_OBJ); merged = true; }
                if (!merged) { cd.replies.add(new int[]{cd.objectiveReply}); cd.weights.add(SW_OBJ); }
                // c) Jede andere Antwort tief nachrechnen
                long perReply = Math.max(20, (perCandidate - 2 * shallowMs) / cd.replies.size());
                cd.values = new double[cd.replies.size()];
                for (int j = 0; j < cd.replies.size() && !cancelled; j++)
                    cd.values[j] = replyValue(b, cd.replies.get(j)[0], cd, perReply, buf);
            }
            b.unmakeMove();
        }
        if (cancelled || cands[0] == null) return;

        // Auswahl: nur fuer eine echte Chance vom besten Zug abweichen
        int bestIdx = 0;
        double base = cands[0].score(), bestScore = base;
        for (int i = 1; i < k; i++) {
            if (cands[i] == null) continue;
            if (cands[i].score() > bestScore + SW_DEV) { bestScore = cands[i].score(); bestIdx = i; }
        }
        // Gegenprobe: die Fallen des gewaehlten Zugs noch einmal deutlich tiefer rechnen (kurze Suchen streuen,
        // und der zufaellig beste Ausreisser waere sonst eine eingebildete Falle).
        if (bestIdx != 0 && !cancelled) {
            Candidate cd = cands[bestIdx];
            long verifyMs = Math.max(60, (started + budget - System.currentTimeMillis()) / Math.max(1, cd.trapCount()));
            if (b.makeMove(r.lines.get(bestIdx).move)) {
                for (int j = 0; j < cd.replies.size() && !cancelled; j++)
                    if (cd.isTrap(j)) cd.values[j] = replyValue(b, cd.replies.get(j)[0], cd, verifyMs, buf);
                b.unmakeMove();
            }
            if (cancelled) return;
            if (cd.score() <= base + SW_DEV) bestIdx = 0;
        }

        Candidate chosenC = cands[bestIdx];
        InternalEngine.Line chosen = bestIdx == 0 && mainDeep != null ? mainDeep : r.lines.get(bestIdx);
        Move m = b.toMove(chosen.move, state);
        if (m == null) return;
        d.move = m;
        fill(d, b, chosen, null);
        int pct = (int) Math.round(chosenC.trapChance() * 100);
        if (chosenC.terminal == 50) d.note = "Comeback-Modus: erzwingt Patt";
        else if (pct < 10) d.note = "Comeback-Modus: haelt so lange wie moeglich";
        else if (chosenC.drawTrap()) d.note = "Comeback-Modus: Patt-/Remisfalle (" + pct + "% Chance)";
        else d.note = "Comeback-Modus: Falle (" + pct + "% Chance, dass du danebengreifst)";
        if (vsHuman && pct >= 25 && random.nextInt(3) > 0) d.taunt = COMEBACK_TAUNTS[random.nextInt(COMEBACK_TAUNTS.length)];
        remember(state, d);
    }

    /** Ein Kandidat im Comeback-Modus: objektive Chance und die Chancen nach den naheliegenden Antworten. */
    private static final class Candidate {
        double objective;                 // Gewinnchance (%) bei bestem Spiel des Gegners
        double terminal = -1;             // >= 0: Partie ist nach dem Zug vorbei (100 Matt, 50 Patt)
        int objectiveReply;
        final java.util.List<int[]> replies = new java.util.ArrayList<int[]>();
        final java.util.List<Double> weights = new java.util.ArrayList<Double>();
        double[] values = new double[0];
        boolean[] draws = new boolean[8];

        /** Nur grosse Umschwuenge zaehlen; kleine Abweichungen sind Rauschen der kurzen Suchen. */
        double effective(int j) {
            double v = values[j];
            return v >= objective + SW_SWING ? v : Math.min(v, objective);
        }
        boolean isTrap(int j) { return replies.get(j)[0] != objectiveReply && values[j] >= objective + SW_SWING; }
        int trapCount() { int n = 0; for (int j = 0; j < values.length; j++) if (isTrap(j)) n++; return n; }
        double totalWeight() { double t = 0; for (double w : weights) t += w; return t; }
        double expected() {
            if (terminal >= 0) return terminal;
            double t = totalWeight(), e = 0;
            for (int j = 0; j < values.length; j++) e += weights.get(j) / t * effective(j);
            return e;
        }
        double trapChance() {
            if (terminal >= 0) return terminal >= 50 ? 1 : 0;
            double t = totalWeight(), c = 0;
            for (int j = 0; j < values.length; j++) if (isTrap(j)) c += weights.get(j) / t;
            return c;
        }
        boolean drawTrap() { for (int j = 0; j < values.length && j < draws.length; j++) if (isTrap(j) && draws[j]) return true; return false; }
        double score() { return terminal >= 0 ? terminal : SW_MIX * expected() + (1 - SW_MIX) * objective; }
    }

    /** Typische Rechentiefe eines Menschen dieser Staerke (Mittelwert der Tiefen im menschlichen Modell). */
    static int opponentDepth(int elo) {
        Level lv = level(elo);
        double sum = 0, mean = 0;
        for (int k = 0; k < lv.depth.length; k++) { sum += lv.depth[k]; mean += k * lv.depth[k]; }
        return Math.max(1, Math.min(9, (int) Math.round(mean / Math.max(1e-9, sum))));
    }

    /** Gewinnchance (%) fuer uns nach der Antwort 'reply' des Gegners (b: Gegner am Zug). */
    private double replyValue(FastBoard b, int reply, Candidate cd, long ms, int[] buf) {
        if (reply == 0 || reply == cd.objectiveReply) return cd.objective;   // schon tief gerechnet
        if (!b.makeMove(reply)) return cd.objective;
        double v;
        int idx = -1;
        for (int j = 0; j < cd.replies.size(); j++) if (cd.replies.get(j)[0] == reply) idx = j;
        if (b.generateLegal(buf) == 0) {
            v = b.inCheck() ? 0 : 50;
            if (!b.inCheck() && idx >= 0 && idx < cd.draws.length) cd.draws[idx] = true;
        } else {
            InternalEngine.Params e = new InternalEngine.Params();
            e.timeMs = ms;
            e.hardTimeMs = ms * 3 / 2;
            e.contempt = 0;
            InternalEngine.Result er = engine.think(b, e, null);
            v = winPercent(er.score);
            if (idx >= 0 && idx < cd.draws.length) cd.draws[idx] = er.score == 0 && er.depth >= 4;
        }
        b.unmakeMove();
        return v;
    }

    // ====================================================================== Aufgeben

    /** Antworten, die eine kurze Suche (depth Halbzuege) fuer den Gegner gut findet, gewichtet zum Anteil share. */
    private void naturalReplies(FastBoard b, int depth, double share, int nOpp, long ms,
                                java.util.List<int[]> replies, java.util.List<Double> weights) {
        InternalEngine.Params q = new InternalEngine.Params();
        q.maxDepth = depth;
        q.multiPv = Math.min(nOpp, 8);
        q.timeMs = ms;
        q.hardTimeMs = ms * 2;
        q.contempt = 0;
        InternalEngine.Result o = engine.think(b, q, null);
        if (o.lines.isEmpty()) return;
        int oppBest = o.lines.get(0).score;
        java.util.List<InternalEngine.Line> picked = new java.util.ArrayList<InternalEngine.Line>();
        double sum = 0;
        for (InternalEngine.Line ol : o.lines) {
            if (ol.score < oppBest - 90 || picked.size() >= 3) continue;
            picked.add(ol);
            sum += Math.exp((ol.score - oppBest) / 40.0);
        }
        for (InternalEngine.Line ol : picked) {
            double w = share * Math.exp((ol.score - oppBest) / 40.0) / sum;
            boolean merged = false;
            for (int j = 0; j < replies.size(); j++)
                if (replies.get(j)[0] == ol.move) { weights.set(j, weights.get(j) + w); merged = true; }
            if (!merged) { replies.add(new int[]{ol.move}); weights.add(w); }
        }
    }

    /**
     * Hoffnungslos in drei eigenen Zuegen in Folge (oder Matt in Sicht) -> Aufgabe anbieten (d.resign).
     * Die Oberflaeche fragt den Gegner; lehnt er ab, laeuft der Rest der Partie im Comeback-Modus.
     */
    void checkResign(GameState state, Config c, Decision d, int value) {
        if (!c.allowResign || c.swindle) return;
        int threshold = c.elo >= 1800 || c.maximum ? -700 : c.elo >= 1200 ? -900 : -1300;
        boolean mateSoon = d.mateIn != null && d.mateIn < 0 && d.mateIn >= -4;
        boolean bad = value <= threshold || (d.mateIn != null && d.mateIn < 0);
        int ply = state.plyCount();
        int streak = 1;
        synchronized (expected) {
            hopeless.put(ply, bad);
            if (!bad) return;
            for (int k = ply - 2; k >= ply - 4; k -= 2) { Boolean bb = hopeless.get(k); if (bb != null && bb) streak++; else break; }
        }
        if (streak >= 3 || (mateSoon && streak >= 2 && c.elo >= 1000)) d.resign = true;
    }

    // ====================================================================== "Automatisch"

    /**
     * Bei "Automatisch" gegen Menschen den Stil aus den Gegnerzuegen bestimmen. Gewechselt wird erst,
     * wenn zwei Zuege in Folge denselben neuen Stil ergeben und seit dem letzten Wechsel mindestens
     * fuenf eigene Zuege vergangen sind; das Endspiel gilt sofort.
     */
    Config effectiveConfig(GameState state, Config c, Decision d) {
        d.style = c.style;
        if (c.style != PlayStyle.SOLID || c.opponent != OpponentType.HUMAN) return c;
        java.util.Map<Integer, Integer> snapshot;
        synchronized (expected) {
            for (java.util.Iterator<Integer> it = losses.keySet().iterator(); it.hasNext(); )
                if (it.next() >= state.plyCount()) it.remove();
            snapshot = new java.util.HashMap<Integer, Integer>(losses);
        }
        OpponentProfiler.Profile profile = OpponentProfiler.profile(state, state.getTurn(), snapshot);
        OpponentProfiler.Pick pick = OpponentProfiler.pick(profile, c.maximum);
        PlayStyle current = autoStyle == null ? PlayStyle.SOLID : autoStyle;
        if (pick.style != current) {
            boolean immediate = pick.style == PlayStyle.ENDGAME || autoStyle == null && profile.moves >= OpponentProfiler.MIN_MOVES;
            boolean settled = pick.style == autoPending && state.plyCount() - autoSincePly >= 10;
            if (state.plyCount() < autoSincePly) settled = pick.style == autoPending;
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
        if (eff == PlayStyle.SOLID) return c;
        Config copy = c.copy();
        copy.style = eff;
        return copy;
    }

    /** Merkt sich die erwartete Bewertung nach der Antwort des Gegners (fuer den Gegner-Fehlerzaehler). */
    void remember(GameState state, Decision d) {
        if (d.scoreCp == null) return;
        int v = d.mateIn != null ? (d.mateIn > 0 ? 2000 : -2000) : Math.max(-2000, Math.min(2000, d.scoreCp));
        synchronized (expected) { expected.put(state.plyCount() + 1, v); }
    }

    /** Vergleicht die jetzige Bewertung (Sicht der KI) mit der Erwartung vor dem letzten Gegnerzug. */
    void recordLoss(GameState state, int nowValue) {
        int ply = state.plyCount() - 1;
        synchronized (expected) {
            Integer before = expected.get(ply);
            if (before == null) return;
            int now = Math.max(-2000, Math.min(2000, nowValue));
            int loss = Math.min(now, 800) - Math.min(before, 800);
            losses.put(ply, Math.max(0, loss));
        }
    }

    // ====================================================================== Ragebait-Matt

    /**
     * Unter den Mattvarianten (hoechstens zwei Zuege laenger als die kuerzeste) die, bei der ein Bauer,
     * ein Springer, der Koenig oder eine Unterverwandlung das Matt setzt.
     */
    static int ragebaitMate(GameState state, java.util.List<AggressionScorer.Candidate> candidates) {
        int shortest = Integer.MAX_VALUE;
        for (AggressionScorer.Candidate cand : candidates) if (cand.mate && cand.engineCp > 0) shortest = Math.min(shortest, cand.engineCp);
        if (shortest == Integer.MAX_VALUE) return -1;
        int bestIdx = -1, bestRank = 0, bestLen = Integer.MAX_VALUE;
        for (int i = 0; i < candidates.size(); i++) {
            AggressionScorer.Candidate cand = candidates.get(i);
            if (!cand.mate || cand.engineCp <= 0 || cand.engineCp > shortest + 2) continue;
            String finisher = mateFinisher(state, cand.pv, cand.engineCp);
            int rank = finisher == null ? 0 : finisher.equals("Unterverwandlung") ? 4 : finisher.equals("Bauer") ? 3
                    : finisher.equals("Springer") ? 2 : finisher.equals("Koenig") ? 3 : 0;
            if (rank > bestRank || (rank == bestRank && rank > 0 && cand.engineCp < bestLen)) {
                bestRank = rank; bestIdx = i; bestLen = cand.engineCp;
                cand.reason = finisher == null ? "Matt" : "Matt mit " + (finisher.equals("Unterverwandlung") ? "Unterverwandlung" : "dem " + finisher);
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

    // ====================================================================== Analyse und Hinweis

    /** Beste Zuege einer Stellung (fuer Hinweis, Analyse, Handy). Bewertung aus Sicht der Seite am Zug. */
    InternalEngine.Result analyse(GameState state, long ms, int maxDepth, int multiPv, InfoListener listener) {
        cancelled = false;
        FastBoard b = FastBoard.fromGameState(state);
        InternalEngine.Params p = new InternalEngine.Params();
        p.timeMs = Math.max(20, ms);
        p.hardTimeMs = p.timeMs;
        if (maxDepth > 0) p.maxDepth = maxDepth;
        p.multiPv = Math.max(1, multiPv);
        return engine.think(b, p, info(listener, state.getTurn()));
    }

    // ====================================================================== Hilfen

    private static InternalEngine.Listener info(final InfoListener listener, final Side side) {
        if (listener == null) return null;
        return r -> {
            int cp = side == Side.WHITE ? r.score : -r.score;
            Integer mateIn = null;
            if (r.mate()) {
                int plies = InternalEngine.MATE - Math.abs(r.score);
                mateIn = (cp > 0 ? 1 : -1) * ((plies + 1) / 2);
            }
            listener.info(cp, mateIn, r.depth, r.pv);
        };
    }

    private static void fill(Decision d, FastBoard b, InternalEngine.Line l, InternalEngine.Result r) {
        if (l == null && r == null) return;
        int score = l != null ? l.score : r.score;
        d.depth = l != null ? l.depth : r.depth;
        d.pv = l != null ? l.pv : r.pv;
        if (Math.abs(score) >= InternalEngine.MATE_BOUND) {
            int plies = InternalEngine.MATE - Math.abs(score);
            d.mateIn = (score > 0 ? 1 : -1) * ((plies + 1) / 2);
            d.scoreCp = score > 0 ? 100000 : -100000;
        } else {
            d.scoreCp = score;
            d.mateIn = null;
        }
    }

    private static int valueOf(AggressionScorer.Candidate cand) {
        return cand.mate ? (cand.engineCp > 0 ? 100000 - cand.engineCp : -100000 - cand.engineCp) : cand.engineCp;
    }
}
