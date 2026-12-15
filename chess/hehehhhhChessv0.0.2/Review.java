import java.awt.Color;

/**
 * Partieanalyse wie "Game Review" auf chess.com:
 * jeder Zug wird bewertet (Brillant, Stark, Bester, Exzellent, Gut, Theorie, Ungenauigkeit,
 * Fehler, Verpasst, Patzer), dazu Genauigkeit pro Seite, geschaetzte Spielstaerke und Partiephasen.
 *
 * Grundlage ist der Verlust an Gewinnwahrscheinlichkeit ("Expected Points") gegenueber dem
 * besten Zug der Engine - so wie chess.com es beschreibt.
 */
final class Review {

    enum Kind {
        BRILLIANT("Brillant", "!!", new Color(0x1baca6)),
        GREAT("Starker Zug", "!", new Color(0x5c8bb0)),
        BEST("Bester Zug", "★", new Color(0x81b64c)),
        EXCELLENT("Exzellent", "✓", new Color(0x81b64c)),
        GOOD("Gut", "✓", new Color(0x95af8a)),
        BOOK("Theorie", "B", new Color(0xa88865)),
        FORCED("Erzwungen", "→", new Color(0x96a3a6)),
        INACCURACY("Ungenauigkeit", "?!", new Color(0xf7c631)),
        MISTAKE("Fehler", "?", new Color(0xffa459)),
        MISS("Chance verpasst", "✕", new Color(0xff7769)),
        BLUNDER("Patzer", "??", new Color(0xfa412d));

        final String label, symbol; final Color color;
        Kind(String label, String symbol, Color color) { this.label = label; this.symbol = symbol; this.color = color; }
        boolean bad() { return this == INACCURACY || this == MISTAKE || this == MISS || this == BLUNDER; }
        boolean great() { return this == BRILLIANT || this == GREAT; }
    }

    /** Ergebnis fuer einen Halbzug. */
    static final class PlyInfo {
        int ply;                     // 1-basiert
        Side mover;
        Move move;
        String san;
        GameState before, after;
        int bestValue;               // bester Wert vor dem Zug (Sicht des Ziehenden)
        int playedValue;             // Wert nach dem Zug (Sicht des Ziehenden)
        int whiteAfter;              // Bewertung nach dem Zug fuer Weiss
        double loss;                 // Verlust an Gewinnwahrscheinlichkeit 0..1
        double accuracy;             // 0..100
        String bestUci = "", bestSan = "", bestPv = "", refutationPv = "";
        Kind kind = Kind.GOOD;
        String headline = "", text = "";
        boolean book;
    }

    /** Zusammenfassung pro Seite. */
    static final class SideSummary {
        double accuracy;
        int estimatedElo;
        /** Unsicherheitsbereich der Schaetzung (eine Partie sagt wenig: grob +- eine Standardabweichung). */
        int eloLow, eloHigh;
        final java.util.EnumMap<Kind, Integer> counts = new java.util.EnumMap<Kind, Integer>(Kind.class);
        double[] phaseAccuracy = {-1, -1, -1};   // Eroeffnung, Mittelspiel, Endspiel (-1 = keine Zuege)
        int count(Kind k) { Integer v = counts.get(k); return v == null ? 0 : v; }
    }

    final GameState start;
    final java.util.List<Move> moves;
    final java.util.List<PlyInfo> plies = new java.util.ArrayList<PlyInfo>();
    final java.util.List<Analyzer.Eval> evals = new java.util.ArrayList<Analyzer.Eval>();
    final SideSummary white = new SideSummary(), black = new SideSummary();
    int[] phaseStart = {1, Integer.MAX_VALUE, Integer.MAX_VALUE};   // erster Halbzug von Mittelspiel/Endspiel
    boolean complete;

    Review(GameState start, java.util.List<Move> moves) {
        this.start = start.copy();
        this.moves = new java.util.ArrayList<Move>(moves);
    }

    SideSummary summary(Side s) { return s == Side.WHITE ? white : black; }

    interface Progress { void update(int done, int total); }

    /**
     * Fuehrt die Analyse aus (blockiert). msPerPosition z.B. 300 (schnell) bis 1500 (gruendlich).
     * Liefert false, wenn abgebrochen wurde.
     */
    boolean run(Analyzer analyzer, long msPerPosition, Progress progress, java.util.function.BooleanSupplier cancelled) {
        java.util.List<GameState> states = new java.util.ArrayList<GameState>();
        GameState s = start.copy();
        states.add(s.copy());
        for (Move m : moves) { s.makeMove(m); states.add(s.copy()); }
        final int total = states.size();
        final Analyzer.Eval[] out = new Analyzer.Eval[total];
        // Eigene Engine: mehrere unabhaengige Instanzen parallel (Stockfish nutzt seine Threads selbst)
        int workers = analyzer.hasStockfish() ? 1 : Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
        final java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger();
        final java.util.concurrent.atomic.AtomicInteger done = new java.util.concurrent.atomic.AtomicInteger();
        final java.util.List<GameState> all = states;
        Thread[] threads = new Thread[workers];
        final Analyzer[] engines = new Analyzer[workers];
        for (int w = 0; w < workers; w++) {
            final Analyzer a = engines[w] = w == 0 ? analyzer : new Analyzer();
            threads[w] = new Thread(() -> {
                int i;
                while ((i = next.getAndIncrement()) < total) {
                    if (cancelled != null && cancelled.getAsBoolean()) return;
                    out[i] = a.evaluate(all.get(i), msPerPosition, 2);
                    if (progress != null) progress.update(done.incrementAndGet(), total);
                }
            }, "review-" + w);
            threads[w].setDaemon(true);
            threads[w].start();
        }
        try {
            for (Thread t : threads) t.join();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            for (Analyzer a : engines) a.cancel();
            return false;
        } finally {
            for (int w = 1; w < workers; w++) engines[w].close();
        }
        if (cancelled != null && cancelled.getAsBoolean()) return false;
        evals.clear();
        for (Analyzer.Eval e : out) { if (e == null) return false; evals.add(e); }
        classifyAll(states);
        complete = true;
        return true;
    }

    /** Klassifiziert alle Zuege, wenn die Bewertungen vorliegen (auch fuer Tests mit eigenen Bewertungen). */
    void classifyAll(java.util.List<GameState> states) {
        plies.clear();
        Kind previous = null;
        double previousLoss = 0;
        for (int i = 0; i < moves.size(); i++) {
            PlyInfo p = classify(states.get(i), moves.get(i), evals.get(i), evals.get(i + 1),
                    i > 0 ? moves.get(i - 1) : null, previous, previousLoss);
            p.ply = i + 1;
            plies.add(p);
            previous = p.kind;
            previousLoss = p.loss;
        }
        computePhases(states);
        summarize(white, Side.WHITE);
        summarize(black, Side.BLACK);
        for (PlyInfo p : plies) Coach.explain(p);
    }

    /** Bewertet einen einzelnen Zug (auch fuer den Live-Coach). */
    static PlyInfo classify(GameState before, Move move, Analyzer.Eval evBefore, Analyzer.Eval evAfter,
                            Move previousMove, Kind previousKind, double previousLoss) {
        PlyInfo p = new PlyInfo();
        p.before = before.copy();
        p.mover = before.getTurn();
        p.move = move;
        p.san = San.format(before, move);
        p.after = before.copy();
        p.after.makeMove(move);
        String uci = move.toUci();

        Analyzer.Line best = evBefore.best();
        p.bestValue = evBefore.value();
        if (best != null) { p.bestUci = best.uci; p.bestPv = best.pv; Move bm = Move.fromUci(best.uci, before); p.bestSan = bm == null ? best.uci : San.format(before, bm); }
        int after = -evAfter.value();                       // Sicht des Ziehenden
        Analyzer.Line same = evBefore.find(uci);
        if (uci.equals(p.bestUci)) after = Math.max(after, p.bestValue);   // gleiche Stellung, gleiche Bewertung
        else if (same != null) after = Math.min(after, same.value());
        p.playedValue = after;
        p.whiteAfter = p.mover == Side.WHITE ? after : -after;
        if (evAfter.best() != null) p.refutationPv = evAfter.best().pv;

        double wBefore = Analyzer.winChance(p.bestValue), wAfter = Analyzer.winChance(after);
        p.loss = Math.max(0, wBefore - wAfter);
        if (uci.equals(p.bestUci)) p.loss = 0;
        p.accuracy = accuracy(wBefore * 100, wAfter * 100);

        int legal = before.legalMoves().size();
        p.book = before.isFromInitialPosition() && OpeningTheory.isBook(before.getMoveHistory(), uci);
        boolean isBest = uci.equals(p.bestUci) || p.loss < 0.0005;

        if (legal == 1) { p.kind = Kind.FORCED; return p; }
        if (p.book && p.loss < 0.10) { p.kind = Kind.BOOK; return p; }

        // Brillant: (fast) bester Zug mit echtem Figurenopfer, Stellung danach nicht schlecht
        if (p.loss <= 0.02 && isSacrifice(before, move, p.after, p.refutationPv)
                && wBefore < 0.98 && wAfter >= 0.45) { p.kind = Kind.BRILLIANT; return p; }

        // Starker Zug: einziger guter Zug (der zweitbeste ist deutlich schlechter), keine einfache Rueckeroberung
        Analyzer.Line second = evBefore.second();
        if (isBest && second != null && wAfter > 0.30 && wBefore < 0.97) {
            double gap = Analyzer.winChance(best.value()) - Analyzer.winChance(second.value());
            boolean recapture = previousMove != null && move.toRow == previousMove.toRow && move.toCol == previousMove.toCol
                    && before.get(move.toRow, move.toCol) != null;
            if (gap >= 0.15 && !recapture) { p.kind = Kind.GREAT; return p; }
        }
        // Verpasst: der Gegner hat gerade einen Fehler gemacht und man nutzt ihn nicht
        if (previousKind != null && (previousKind == Kind.MISTAKE || previousKind == Kind.BLUNDER || previousLoss >= 0.10)
                && p.loss >= 0.10 && p.loss < 0.30) { p.kind = Kind.MISS; return p; }

        if (isBest) p.kind = Kind.BEST;
        else if (p.loss < 0.02) p.kind = Kind.EXCELLENT;
        else if (p.loss < 0.05) p.kind = Kind.GOOD;
        else if (p.loss < 0.10) p.kind = Kind.INACCURACY;
        else if (p.loss < 0.20) p.kind = Kind.MISTAKE;
        else p.kind = Kind.BLUNDER;
        return p;
    }

    /** Opfer: nach dem Zug haengt eine eigene Figur (mind. Leichtfigur) oder die beste Antwort gewinnt Material. */
    static boolean isSacrifice(GameState before, Move move, GameState after, String refutationPv) {
        Side me = before.getTurn();
        Piece moved = before.get(move.fromRow, move.fromCol);
        Piece captured = move.enPassant ? new Piece(PieceType.PAWN, me.opposite()) : before.get(move.toRow, move.toCol);
        int capturedValue = captured == null ? 0 : Tactics.value(captured.getType());
        // gezogene Figur steht danach gefaehrdet und war mehr wert als das Geschlagene
        if (moved != null && moved.getType() != PieceType.PAWN && moved.getType() != PieceType.KING) {
            Piece now = after.get(move.toRow, move.toCol);
            if (now != null && Tactics.hanging(after, move.toRow, move.toCol) && Tactics.value(now.getType()) - capturedValue >= 2) return true;
        }
        // Materialbilanz entlang der besten Gegenvariante (3 Halbzuege) faellt um mind. 2 Bauerneinheiten
        GameState probe = before.copy();
        int start = Tactics.material(probe, me);
        Tactics.LineOutcome o = Tactics.playLine(after, refutationPv, 3);
        int end = Tactics.material(o.end, me);
        return start - end >= 2 && !o.mate;
    }

    /** Genauigkeit eines Zuges nach der lichess-Formel (Gewinnchancen in Prozent). */
    static double accuracy(double winBefore, double winAfter) {
        double a = 103.1668 * Math.exp(-0.04354 * Math.max(0, winBefore - winAfter)) - 3.1669;
        return Math.max(0, Math.min(100, a));
    }

    private void computePhases(java.util.List<GameState> states) {
        phaseStart = new int[]{1, Integer.MAX_VALUE, Integer.MAX_VALUE};
        for (int i = 1; i < states.size(); i++) {
            GameState st = states.get(i);
            boolean bookMove = i - 1 < plies.size() && plies.get(i - 1).book;
            int pieces = Tactics.pieceMaterial(st);
            if (phaseStart[1] == Integer.MAX_VALUE && !bookMove && (i > 20 || pieces < 56)) phaseStart[1] = i;
            if (phaseStart[2] == Integer.MAX_VALUE && pieces <= 26) {
                phaseStart[2] = i;
                if (phaseStart[1] == Integer.MAX_VALUE) phaseStart[1] = i;
            }
        }
    }

    int phaseOf(int ply) { return ply >= phaseStart[2] ? 2 : ply >= phaseStart[1] ? 1 : 0; }

    private void summarize(SideSummary sum, Side side) {
        java.util.List<Double> acc = new java.util.ArrayList<Double>();
        double[][] phase = new double[3][2];
        for (PlyInfo p : plies) {
            if (p.mover != side) continue;
            sum.counts.merge(p.kind, 1, Integer::sum);
            double a = p.kind == Kind.BOOK || p.kind == Kind.FORCED ? Math.max(p.accuracy, 98) : p.accuracy;
            acc.add(a);
            int ph = phaseOf(p.ply);
            phase[ph][0] += a; phase[ph][1]++;
        }
        if (acc.isEmpty()) { sum.accuracy = 0; sum.estimatedElo = 0; return; }
        double mean = 0, harmonic = 0;
        for (double a : acc) { mean += a; harmonic += 1.0 / Math.max(1, a); }
        mean /= acc.size();
        harmonic = acc.size() / harmonic;
        sum.accuracy = (mean + harmonic) / 2;
        for (int i = 0; i < 3; i++) sum.phaseAccuracy[i] = phase[i][1] == 0 ? -1 : phase[i][0] / phase[i][1];
        sum.estimatedElo = estimateElo(sum.accuracy, acc.size());
        int[] range = eloRange(sum.estimatedElo, acc.size());
        sum.eloLow = range[0]; sum.eloHigh = range[1];
    }

    /**
     * Grobe Schaetzung der Spielstaerke aus der Genauigkeit (wie chess.com "Partie-Elo").
     * Stuetzpunkte: typische Genauigkeit nach Wertungszahl auf lichess (400 ~58 %, 800 ~66 %, 1200 ~73 %,
     * 1600 ~78 %, 2000 ~82 %, 2400 ~85 %); darueber Engine-Niveau.
     */
    static int estimateElo(double accuracy, int moves) {
        double[][] t = {{0, 100}, {45, 200}, {55, 300}, {58, 400}, {62, 600}, {66, 800}, {70, 1000}, {73, 1200},
                        {76, 1400}, {78, 1600}, {80, 1800}, {82, 2000}, {84, 2250}, {85, 2400}, {87, 2600},
                        {90, 2800}, {93, 3000}, {96, 3200}, {100, 3300}};
        double elo = t[t.length - 1][1];
        for (int i = 1; i < t.length; i++) if (accuracy <= t[i][0]) {
            double f = (accuracy - t[i - 1][0]) / (t[i][0] - t[i - 1][0]);
            elo = t[i - 1][1] + f * (t[i][1] - t[i - 1][1]);
            break;
        }
        if (moves < 15) elo = 0.6 * elo + 0.4 * 1500;     // kurze Partien sagen wenig aus
        return (int) Math.round(elo / 50.0) * 50;
    }

    /**
     * Bereich um die Schaetzung: Die Genauigkeit einer einzelnen Partie streut bei gleich starken Spielern
     * stark (grob +-300 Elo bei 25 Zuegen, +-200 bei 60 Zuegen).
     */
    static int[] eloRange(int elo, int moves) {
        double sd = Math.max(150, 1550 / Math.sqrt(Math.max(1, moves)));
        int lo = (int) Math.round(Math.max(100, elo - sd) / 50.0) * 50;
        int hi = (int) Math.round(Math.min(3300, elo + sd) / 50.0) * 50;
        return new int[]{lo, hi};
    }

    /** Symbol/Farbe fuer eine Phasen-Note. */
    static Kind phaseGrade(double accuracy) {
        if (accuracy < 0) return null;
        if (accuracy >= 95) return Kind.BEST;
        if (accuracy >= 85) return Kind.EXCELLENT;
        if (accuracy >= 75) return Kind.GOOD;
        if (accuracy >= 60) return Kind.INACCURACY;
        if (accuracy >= 45) return Kind.MISTAKE;
        return Kind.BLUNDER;
    }

    /** Index (1-basiert) des naechsten Fehlers dieser Seite nach 'from', oder -1. */
    int nextMistake(int from, Side side) {
        for (PlyInfo p : plies) if (p.ply > from && (side == null || p.mover == side) && (p.kind == Kind.MISTAKE || p.kind == Kind.BLUNDER || p.kind == Kind.MISS)) return p.ply;
        return -1;
    }
}
