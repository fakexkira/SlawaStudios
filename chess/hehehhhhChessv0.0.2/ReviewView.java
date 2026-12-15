import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Partieanalyse wie "Game Review" auf chess.com:
 * Uebersicht mit Genauigkeit, geschaetzter Spielstaerke, Anzahl Brillant/Fehler/Patzer und Partiephasen,
 * danach Zug fuer Zug mit Coach-Erklaerung, bestem Zug als Pfeil, "Nochmal versuchen" und
 * eigenen Fehlern als Puzzles.
 */
final class ReviewView extends JPanel {

    /** Eine Partie zum Analysieren. */
    static final class Game {
        GameState start = GameState.initial();
        java.util.List<Move> moves = new java.util.ArrayList<Move>();
        String white = "Weiss", black = "Schwarz", result = "*";
        Side perspective;            // eigene Seite (null = beide gleich behandeln)
        boolean whiteBot, blackBot;
    }

    interface Host {
        Game currentGame();
        Analyzer analyzer();
        Settings settings();
        void continueFrom(GameState start, java.util.List<Move> moves, Side human);
        void loadPgnForReview();
    }

    private static final Color BEST_ARROW = new Color(129, 182, 76, 200), TRY_ARROW = new Color(90, 160, 255, 190);
    private static final Review.Kind[] LISTED = {
        Review.Kind.BRILLIANT, Review.Kind.GREAT, Review.Kind.BEST, Review.Kind.EXCELLENT, Review.Kind.GOOD, Review.Kind.BOOK,
        Review.Kind.INACCURACY, Review.Kind.MISTAKE, Review.Kind.MISS, Review.Kind.BLUNDER};

    private final Host host;
    private final BoardPanel board;
    private final ReviewUi.BoardFrame frame;
    private final MoveListPanel moveList;
    private final EvalGraph graph;
    private final ReviewUi.CoachCard coach = new ReviewUi.CoachCard(228);
    private final JLabel title = Ui.label("Partieanalyse", Font.BOLD, 19, Ui.TEXT);
    private final JLabel subtitle = Ui.label(" ", Font.PLAIN, 13, Ui.MUTED);
    private final JLabel opening = Ui.label(" ", Font.BOLD, 13, Ui.GOLD);
    private final ReviewUi.Segmented tabs = new ReviewUi.Segmented("Uebersicht", "Zuege");
    private final ReviewUi.Segmented depth = new ReviewUi.Segmented("Schnell (0,3 s/Zug)", "Gruendlich (1 s/Zug)");
    private final CardLayout pages = new CardLayout();
    private final JPanel pageHolder = new JPanel(pages);
    private final ReviewUi.Progress progress = new ReviewUi.Progress();
    private final JLabel progressText = Ui.label(" ", Font.BOLD, 14, Ui.TEXT);
    private final JLabel progressSub = Ui.label(" ", Font.PLAIN, 12, Ui.MUTED);
    private final SummaryPanel summary = new SummaryPanel();
    private final JPanel navRows = new JPanel();
    private Ui.FlatButton nextMistake, retry, continueBtn;

    private Game game;
    private Review review;
    private final java.util.List<GameState> states = new java.util.ArrayList<GameState>();
    private final java.util.List<String> sans = new java.util.ArrayList<String>();
    private int cursor, generation;
    private boolean analysing;
    private int retryPly = -1;            // "Nochmal versuchen" fuer diesen Halbzug
    private GameState retryState;
    private int sr = -1, sc = -1;
    private final java.util.concurrent.ExecutorService worker = java.util.concurrent.Executors.newSingleThreadExecutor(ReviewUi.DAEMON);

    ReviewView(Host host) {
        super(new BorderLayout(14, 0));
        this.host = host;
        setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 14));
        board = new BoardPanel(GameState.initial(), host.settings(), new BoardPanel.SquareListener() {
            public void clicked(int r, int c) { squareClicked(r, c); }
            public void dropped(int fr, int fc, int tr, int tc) { tryMove(fr, fc, tr, tc); }
            public boolean canDrag(int r, int c) { return retryState != null && retryState.get(r, c) != null && retryState.get(r, c).getSide() == retryState.getTurn(); }
            public void rightClicked() { sr = sc = -1; board.clearSelection(); }
        });
        board.setInputEnabled(false);
        frame = new ReviewUi.BoardFrame(board);
        moveList = new MoveListPanel(this::goTo);
        graph = new EvalGraph(this::goTo);
        add(frame, BorderLayout.CENTER);
        add(createSidebar(), BorderLayout.EAST);
        showEmpty();
    }

    // ====================================================================== Aufbau

    private JPanel createSidebar() {
        JPanel side = new JPanel(new BorderLayout(0, 10)); side.setOpaque(false);
        side.setPreferredSize(new Dimension(400, 700));

        Ui.Card head = ReviewUi.column(Ui.PANEL, 13);
        head.add(ReviewUi.left(title)); head.add(Box.createVerticalStrut(3));
        head.add(ReviewUi.left(subtitle)); head.add(Box.createVerticalStrut(3));
        head.add(ReviewUi.left(opening)); head.add(Box.createVerticalStrut(10));
        head.add(ReviewUi.full(tabs, 36));
        tabs.onChange(i -> showPage(i == 0 ? "summary" : "moves"));
        side.add(head, BorderLayout.NORTH);

        pageHolder.setOpaque(false);
        pageHolder.add(emptyPage(), "empty");
        pageHolder.add(progressPage(), "progress");
        pageHolder.add(summaryPage(), "summary");
        pageHolder.add(movesPage(), "moves");
        side.add(pageHolder, BorderLayout.CENTER);

        navRows.setOpaque(false);
        navRows.setLayout(new BoxLayout(navRows, BoxLayout.Y_AXIS));
        navRows.add(ReviewUi.row(
                ReviewUi.button("", Ui.Glyph.FIRST, Ui.Kind.NORMAL, "Zum Anfang (Pos1)", e -> goTo(0)),
                ReviewUi.button("", Ui.Glyph.PREV, Ui.Kind.NORMAL, "Zurueck (Pfeil links)", e -> goTo(cursor - 1)),
                ReviewUi.button("", Ui.Glyph.NEXT, Ui.Kind.NORMAL, "Vor (Pfeil rechts)", e -> goTo(cursor + 1)),
                ReviewUi.button("", Ui.Glyph.LAST, Ui.Kind.NORMAL, "Zum Ende (Ende)", e -> goTo(states.size() - 1))));
        navRows.add(Box.createVerticalStrut(6));
        nextMistake = ReviewUi.button("Naechster Fehler", null, Ui.Kind.NORMAL, "Zum naechsten eigenen Fehler springen", e -> jumpToNextMistake());
        retry = ReviewUi.button("Nochmal", Ui.Glyph.UNDO, Ui.Kind.NORMAL, "Diesen Zug noch einmal selbst versuchen", e -> startRetry());
        continueBtn = ReviewUi.button("Weiterspielen", Ui.Glyph.PLAY, Ui.Kind.NORMAL, "Ab dieser Stellung gegen die KI weiterspielen", e -> continueHere());
        navRows.add(ReviewUi.row(nextMistake, retry, continueBtn));
        side.add(navRows, BorderLayout.SOUTH);
        return side;
    }

    private JPanel emptyPage() {
        Ui.Card c = ReviewUi.column(Ui.PANEL, 16);
        JLabel big = Ui.label("<html><body style='width:270px'>Lass deine Partie von der Engine pruefen: jeder Zug bekommt eine Bewertung "
                + "- von <b style='color:#1baca6'>Brillant</b> bis <b style='color:#fa412d'>Patzer</b> - mit Erklaerung, bestem Zug und "
                + "Genauigkeit wie auf chess.com.</body></html>", Font.PLAIN, 14, new Color(0xdedcd6));
        c.add(ReviewUi.left(big)); c.add(Box.createVerticalStrut(16));
        c.add(ReviewUi.left(Ui.label("GENAUIGKEIT DER ANALYSE", Font.BOLD, 11, Ui.MUTED))); c.add(Box.createVerticalStrut(6));
        c.add(ReviewUi.full(depth, 36)); c.add(Box.createVerticalStrut(16));
        c.add(ReviewUi.full(ReviewUi.button("Aktuelle Partie analysieren", Ui.Glyph.PLAY, Ui.Kind.PRIMARY, null, e -> analyseCurrent()), 48));
        c.add(Box.createVerticalStrut(8));
        c.add(ReviewUi.full(ReviewUi.button("PGN laden und analysieren ...", Ui.Glyph.PLUS, Ui.Kind.NORMAL, null, e -> host.loadPgnForReview()), 40));
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false); wrap.add(c, BorderLayout.NORTH);
        return wrap;
    }

    private JPanel progressPage() {
        Ui.Card c = ReviewUi.column(Ui.PANEL, 18);
        c.add(ReviewUi.left(progressText)); c.add(Box.createVerticalStrut(10));
        c.add(ReviewUi.full(progress, 10)); c.add(Box.createVerticalStrut(8));
        c.add(ReviewUi.left(progressSub)); c.add(Box.createVerticalStrut(14));
        c.add(ReviewUi.full(ReviewUi.button("Abbrechen", Ui.Glyph.CROSS, Ui.Kind.NORMAL, null, e -> cancel()), 38));
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false); wrap.add(c, BorderLayout.NORTH);
        return wrap;
    }

    private JPanel summaryPage() {
        JPanel p = new JPanel(new BorderLayout(0, 8)); p.setOpaque(false);
        Ui.Card card = new Ui.Card(new BorderLayout(), Ui.CARD);
        card.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
        JScrollPane sp = Ui.scroll(summary);
        sp.setOpaque(false);
        card.add(sp, BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);
        JPanel south = new JPanel(); south.setOpaque(false); south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.add(ReviewUi.full(ReviewUi.button("Zuege durchgehen", Ui.Glyph.PLAY, Ui.Kind.PRIMARY, "Zug fuer Zug mit Erklaerungen",
                e -> { tabs.select(1); showPage("moves"); goTo(firstInteresting()); }), 48));
        south.add(Box.createVerticalStrut(6));
        south.add(ReviewUi.row(
                ReviewUi.button("Fehler als Puzzles", Ui.Glyph.HINT, Ui.Kind.NORMAL, "Eigene Fehler als Puzzles speichern (Puzzles > Eigene)", e -> savePuzzles()),
                ReviewUi.button("Gruendlicher", Ui.Glyph.REDO, Ui.Kind.NORMAL, "Noch einmal mit 1 Sekunde pro Zug analysieren", e -> { depth.select(1); start(game); })));
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    private JPanel movesPage() {
        JPanel p = new JPanel(new BorderLayout(0, 8)); p.setOpaque(false);
        coach.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(coach, BorderLayout.NORTH);
        Ui.Card moves = new Ui.Card(new BorderLayout(), Ui.CARD);
        moves.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
        moves.add(Ui.scroll(moveList), BorderLayout.CENTER);
        p.add(moves, BorderLayout.CENTER);
        graph.setPreferredSize(new Dimension(300, 70));
        p.add(graph, BorderLayout.SOUTH);
        return p;
    }

    private void showPage(String name) { pages.show(pageHolder, name); }

    // ====================================================================== Analyse starten

    /** Aus dem Spiel-Modus: aktuelle Partie analysieren (bereits analysierte Partien werden nicht neu berechnet). */
    void open(Game g) {
        if (g == null || g.moves.isEmpty()) { game = g; showEmpty(); return; }
        if (review != null && game != null && sameGame(game, g) && review.complete) { game = g; showResult(); return; }
        start(g);
    }

    void openEmpty() { if (analysing) return; if (review == null) showEmpty(); }

    private static boolean sameGame(Game a, Game b) {
        if (!Fen.encode(a.start).equals(Fen.encode(b.start)) || a.moves.size() != b.moves.size()) return false;
        for (int i = 0; i < a.moves.size(); i++) if (!a.moves.get(i).toUci().equals(b.moves.get(i).toUci())) return false;
        return true;
    }

    private void analyseCurrent() {
        Game g = host.currentGame();
        if (g == null || g.moves.isEmpty()) { board.toast("Noch keine Zuege - erst spielen oder PGN laden"); return; }
        start(g);
    }

    private void showEmpty() {
        review = null; analysing = false;
        title.setText("Partieanalyse"); subtitle.setText("Noch keine Partie analysiert"); opening.setText(" ");
        tabs.setVisible(false); navRows.setVisible(false);
        board.setState(GameState.initial()); board.setLastMove(null); board.clearArrows(); board.clearBadge();
        frame.setFlipped(false);
        frame.bars(GameState.initial(), "Weiss", "", false, "Schwarz", "", false);
        frame.evalBar.reset();
        showPage("empty");
    }

    void start(Game g) {
        if (g == null || g.moves.isEmpty()) return;
        cancelRetry();
        game = g;
        final int gen = ++generation;
        analysing = true;
        states.clear(); sans.clear();
        GameState s = g.start.copy();
        states.add(s.copy());
        for (Move m : g.moves) { sans.add(San.format(s, m)); s.makeMove(m); states.add(s.copy()); }
        cursor = 0;
        review = new Review(g.start, g.moves);
        final Review r = review;
        final long ms = depth.selected() == 1 ? 1000 : 300;
        title.setText("Partieanalyse");
        subtitle.setText(g.white + " gegen " + g.black + "  ·  " + g.result);
        String id = OpeningTheory.identify(states.get(states.size() - 1));
        opening.setText(id.isEmpty() ? " " : id);
        tabs.setVisible(false); navRows.setVisible(false);
        frame.setFlipped(g.perspective == Side.BLACK);
        progress.set(0);
        progressText.setText("Analysiere " + g.moves.size() + " Halbzuege ...");
        progressSub.setText("Engine: " + host.analyzer().engineName());
        graph.clear();
        board.clearArrows(); board.clearBadge();
        updateBoard();
        showPage("progress");
        final long started = System.currentTimeMillis();
        worker.submit(() -> {
            boolean ok;
            try {
                ok = r.run(host.analyzer(), ms, (done, total) -> SwingUtilities.invokeLater(() -> {
                    if (gen != generation) return;
                    progress.set(done / (double) total);
                    long elapsed = System.currentTimeMillis() - started;
                    long left = done == 0 ? 0 : elapsed * (total - done) / done / 1000;
                    progressText.setText("Analysiere Stellung " + done + " von " + total);
                    progressSub.setText("Engine: " + host.analyzer().engineName() + (done > 1 ? "  ·  noch etwa " + left + " s" : ""));
                    if (done >= 1) {
                        Analyzer.Eval e = r.evals.get(done - 1);
                        int ply = done - 1;
                        int v = e.value();
                        graph.put(ply, clampWhite(states.get(ply).getTurn() == Side.WHITE ? v : -v));
                        graph.setRange(states.size() - 1, ply);
                    }
                }), () -> gen != generation);
            } catch (RuntimeException ex) { ok = false; }
            final boolean finished = ok;
            SwingUtilities.invokeLater(() -> {
                if (gen != generation) return;
                analysing = false;
                if (finished) showResult(); else showEmpty();
            });
        });
    }

    private void cancel() {
        generation++;
        analysing = false;
        host.analyzer().cancel();
        if (review != null && !review.complete) showEmpty();
    }

    private static int clampWhite(int v) { return Math.max(-3000, Math.min(3000, v)); }

    private void showResult() {
        tabs.setVisible(true); navRows.setVisible(true);
        tabs.select(0);
        summary.setReview(review, game);
        java.util.Map<Integer, Color> markers = new java.util.HashMap<Integer, Color>();
        graph.clear();
        for (int i = 0; i < review.evals.size() && i < states.size(); i++) {
            int v = review.evals.get(i).value();
            graph.put(i, clampWhite(states.get(i).getTurn() == Side.WHITE ? v : -v));
        }
        for (Review.PlyInfo p : review.plies)
            if (p.kind.bad() && p.kind != Review.Kind.INACCURACY || p.kind.great()) markers.put(p.ply, p.kind.color);
        graph.setMarkers(markers);
        java.util.List<Review.Kind> kinds = new java.util.ArrayList<Review.Kind>();
        for (Review.PlyInfo p : review.plies) kinds.add(p.kind);
        moveList.setKinds(kinds);
        cursor = 0;
        showPage("summary");
        updateBoard();
    }

    private int firstInteresting() {
        int m = review == null ? -1 : review.nextMistake(0, game.perspective);
        return m > 0 ? m : Math.min(1, states.size() - 1);
    }

    // ====================================================================== Blaettern

    void goTo(int ply) {
        if (states.isEmpty() || analysing) return;
        cancelRetry();
        cursor = Math.max(0, Math.min(states.size() - 1, ply));
        if (review != null && review.complete && tabs.selected() == 0) { tabs.select(1); showPage("moves"); }
        updateBoard();
    }

    void key(String name) {
        switch (name) {
            case "back": goTo(cursor - 1); break;
            case "forward": goTo(cursor + 1); break;
            case "start": goTo(0); break;
            case "end": goTo(states.size() - 1); break;
            case "escape": cancelRetry(); updateBoard(); break;
            default: break;
        }
    }

    private void jumpToNextMistake() {
        if (review == null || !review.complete) return;
        int n = review.nextMistake(cursor, game.perspective);
        if (n < 0) n = review.nextMistake(0, game.perspective);
        if (n < 0) { board.toast(game.perspective == null ? "Keine Fehler gefunden" : "Keine eigenen Fehler - stark gespielt!"); return; }
        goTo(n);
    }

    private void updateBoard() {
        if (states.isEmpty()) return;
        GameState s = states.get(cursor);
        board.setState(s);
        board.setLastMove(cursor == 0 ? null : game.moves.get(cursor - 1));
        board.clearArrows();
        board.clearBadge();
        board.clearSelection();
        board.setInputEnabled(false);
        sr = sc = -1;
        String wSub = game.whiteBot ? "KI" : "", bSub = game.blackBot ? "KI" : "";
        if (review != null && review.complete) {
            wSub = String.format("Genauigkeit %.1f", review.white.accuracy);
            bSub = String.format("Genauigkeit %.1f", review.black.accuracy);
        }
        frame.bars(s, game.white, wSub, game.whiteBot, game.black, bSub, game.blackBot);
        moveList.setData(sans, new java.util.ArrayList<Boolean>(), game.start.getFullmoveNumber(), game.start.getTurn() == Side.BLACK, cursor);
        graph.setRange(states.size() - 1, cursor);
        boolean done = review != null && review.complete;
        if (done && cursor < review.evals.size()) {
            int v = review.evals.get(cursor).value();
            frame.eval(s.getTurn() == Side.WHITE ? v : -v);
        }
        Review.PlyInfo p = done && cursor > 0 ? review.plies.get(cursor - 1) : null;
        retry.setEnabled(p != null && p.kind.bad());
        nextMistake.setEnabled(done);
        continueBtn.setEnabled(!s.result().isOver());
        if (!done) return;
        if (p == null) {
            coach.idle("Startstellung. Mit den Pfeiltasten oder einem Klick in die Zugliste gehst du durch die Partie. "
                    + "\"Naechster Fehler\" springt direkt zu den wichtigen Momenten.");
            coach.note(""); coach.actions();
            return;
        }
        board.setBadge(p.move.toRow, p.move.toCol, p.kind);
        coach.say(p.kind, p.headline, p.text);
        if (p.kind != Review.Kind.BOOK && p.kind != Review.Kind.FORCED && !p.bestUci.isEmpty() && !p.bestUci.equals(p.move.toUci())) {
            Move best = Move.fromUci(p.bestUci, p.before);
            if (best != null) board.addArrow(best, BEST_ARROW);
            String line = ReviewUi.pvSan(p.before, p.bestPv, 6);
            coach.note(p.kind.bad() ? "Bester Zug: " + p.bestSan + (line.isEmpty() ? "" : "   (" + line + ")") : "");
        } else coach.note("");
        if (p.kind.bad()) {
            coach.actions(ReviewUi.button("Nochmal", Ui.Glyph.UNDO, Ui.Kind.PRIMARY, "Diesen Zug selbst noch einmal versuchen", e -> startRetry()),
                    ReviewUi.button("Weiter", Ui.Glyph.NEXT, Ui.Kind.NORMAL, null, e -> goTo(cursor + 1)));
        } else coach.actions();
    }

    // ====================================================================== Nochmal versuchen

    private void startRetry() {
        if (review == null || !review.complete || cursor == 0) return;
        Review.PlyInfo p = review.plies.get(cursor - 1);
        retryPly = cursor;
        retryState = p.before.copy();
        board.setState(retryState);
        board.setLastMove(cursor >= 2 ? game.moves.get(cursor - 2) : null);
        board.clearArrows(); board.clearBadge();
        board.setInputEnabled(true);
        int v = review.evals.get(cursor - 1).value();
        frame.eval(retryState.getTurn() == Side.WHITE ? v : -v);
        coach.say(null, "Finde einen besseren Zug", "Im Spiel kam " + p.san + ". " + retryState.getTurn().displayName()
                + " ist am Zug - was ist hier staerker?");
        coach.note("");
        coach.actions(ReviewUi.button("Loesung", Ui.Glyph.HINT, Ui.Kind.NORMAL, "Besten Zug zeigen", e -> showSolution()),
                ReviewUi.button("Abbrechen", Ui.Glyph.CROSS, Ui.Kind.NORMAL, null, e -> { cancelRetry(); updateBoard(); }));
    }

    private void cancelRetry() { retryPly = -1; retryState = null; }

    private void showSolution() {
        if (retryPly < 0) return;
        Review.PlyInfo p = review.plies.get(retryPly - 1);
        Move best = Move.fromUci(p.bestUci, p.before);
        board.clearArrows();
        if (best != null) board.addArrow(best, BEST_ARROW);
        String why = Coach.bestReason(p.before, p.bestPv);
        coach.say(Review.Kind.BEST, p.bestSan + " war der beste Zug", why.isEmpty() ? "Variante: " + ReviewUi.pvSan(p.before, p.bestPv, 8) : Coach.capitalize(why) + ".");
        coach.note("Variante: " + ReviewUi.pvSan(p.before, p.bestPv, 8));
    }

    private void squareClicked(int r, int c) {
        if (retryState == null) return;
        Piece piece = retryState.get(r, c);
        if (sr >= 0 && (piece == null || piece.getSide() != retryState.getTurn())) { tryMove(sr, sc, r, c); return; }
        if (piece != null && piece.getSide() == retryState.getTurn()) {
            sr = r; sc = c; board.setSelection(r, c, retryState.legalMovesFrom(r, c));
        }
    }

    private void tryMove(int fr, int fc, int tr, int tc) {
        if (retryState == null) return;
        Move chosen = null;
        for (Move m : retryState.legalMovesFrom(fr, fc))
            if (m.toRow == tr && m.toCol == tc && (chosen == null || m.promotion == PieceType.QUEEN)) chosen = m;
        sr = sc = -1; board.clearSelection();
        if (chosen == null) return;
        final Move move = chosen;
        final int ply = retryPly;
        final Review.PlyInfo orig = review.plies.get(ply - 1);
        final GameState before = retryState.copy();
        GameState after = before.copy(); after.makeMove(move);
        board.setState(after); board.setLastMove(move); board.setInputEnabled(false); board.clearArrows();
        retryState = null;
        if (move.toUci().equals(orig.move.toUci())) {
            board.setBadge(move.toRow, move.toCol, orig.kind);
            coach.say(orig.kind, "Das war der Partiezug", "Genau das wurde gespielt - such einen anderen Zug.");
            resetRetryLater(ply, 1300);
            return;
        }
        coach.say(null, "Pruefe " + San.format(before, move) + " ...", "");
        final int gen = generation;
        final Analyzer.Eval evBefore = review.evals.get(ply - 1);
        worker.submit(() -> {
            Analyzer.Eval evAfter = host.analyzer().evaluate(after, 500, 2);
            Review.PlyInfo prev = ply >= 2 ? review.plies.get(ply - 2) : null;
            Review.PlyInfo info = Review.classify(before, move, evBefore, evAfter, prev == null ? null : prev.move,
                    prev == null ? null : prev.kind, prev == null ? 0 : prev.loss);
            Coach.explain(info);
            SwingUtilities.invokeLater(() -> {
                if (gen != generation || retryPly != ply) return;
                board.setBadge(move.toRow, move.toCol, info.kind);
                frame.eval(info.whiteAfter);
                if (!info.kind.bad()) {
                    coach.say(info.kind, "Richtig! " + info.headline, info.text);
                    coach.note("");
                    coach.actions(ReviewUi.button("Weiter", Ui.Glyph.NEXT, Ui.Kind.PRIMARY, "Weiter in der Partie", e -> goTo(ply)),
                            ReviewUi.button("Naechster Fehler", null, Ui.Kind.NORMAL, null, e -> { retryPly = -1; jumpToNextMistake(); }));
                } else {
                    coach.say(info.kind, info.headline, info.text);
                    coach.note("Versuch es noch einmal.");
                    resetRetryLater(ply, 2200);
                }
            });
        });
    }

    private void resetRetryLater(final int ply, int ms) {
        Timer t = new Timer(ms, e -> {
            if (retryPly != ply) return;
            Review.PlyInfo p = review.plies.get(ply - 1);
            retryState = p.before.copy();
            board.setState(retryState); board.clearBadge();
            board.setLastMove(ply >= 2 ? game.moves.get(ply - 2) : null);
            board.setInputEnabled(true);
            coach.actions(ReviewUi.button("Loesung", Ui.Glyph.HINT, Ui.Kind.NORMAL, "Besten Zug zeigen", ev -> showSolution()),
                    ReviewUi.button("Abbrechen", Ui.Glyph.CROSS, Ui.Kind.NORMAL, null, ev -> { cancelRetry(); updateBoard(); }));
        });
        t.setRepeats(false); t.start();
    }

    // ====================================================================== Aktionen

    private void continueHere() {
        if (game == null) return;
        Side human = game.perspective != null ? game.perspective : states.get(cursor).getTurn();
        host.continueFrom(game.start, new java.util.ArrayList<Move>(game.moves.subList(0, cursor)), human);
    }

    private void savePuzzles() {
        if (review == null || !review.complete) return;
        int added = 0, candidates = 0;
        for (Review.PlyInfo p : review.plies) {
            if (p.ply < 2) continue;
            if (game.perspective != null && p.mover != game.perspective) continue;
            if (p.kind != Review.Kind.MISTAKE && p.kind != Review.Kind.BLUNDER && p.kind != Review.Kind.MISS) continue;
            candidates++;
            Review.PlyInfo prev = review.plies.get(p.ply - 2);
            String id = "eigen-" + Integer.toHexString((Fen.encode(prev.before) + prev.move.toUci()).hashCode());
            Puzzles.Puzzle pz = Puzzles.fromOwnMistake(prev, review.evals.get(p.ply - 1), id);
            if (pz != null && Puzzles.addOwn(pz)) added++;
        }
        if (candidates == 0) board.toast("Keine Fehler zum Ueben - stark gespielt!");
        else if (added == 0) board.toast("Keine neuen eindeutigen Puzzles (schon gespeichert oder mehrdeutig)");
        else board.toast(added + (added == 1 ? " Puzzle" : " Puzzles") + " gespeichert - unter Puzzles > Eigene");
    }

    // ====================================================================== Uebersicht (gezeichnet)

    private static final class SummaryPanel extends JComponent implements Scrollable {
        private Review review;
        private Game game;

        void setReview(Review r, Game g) { review = r; game = g; revalidate(); repaint(); }

        public Dimension getPreferredSize() { return new Dimension(360, 534); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }

        protected void paintComponent(Graphics gr) {
            Graphics2D g = (Graphics2D) gr.create(); Ui.aa(g);
            int w = getWidth();
            g.setColor(Ui.CARD); g.fillRect(0, 0, w, getHeight());
            if (review == null) { g.dispose(); return; }
            int colW = 82, cW = w - 2 * colW - 18, cB = w - colW - 10;   // Spalten fuer Weiss/Schwarz (Mitte)
            int y = 16;
            // Namen
            g.setFont(Ui.font(Font.BOLD, 13));
            center(g, short20(game.white), cW + colW / 2, y + 12, Ui.TEXT);
            center(g, short20(game.black), cB + colW / 2, y + 12, Ui.TEXT);
            y += 26;
            // Genauigkeit
            g.setFont(Ui.font(Font.PLAIN, 13)); g.setColor(Ui.MUTED);
            g.drawString("Genauigkeit", 14, y + 26);
            box(g, cW + 6, y, colW - 12, 40, new Color(0xf1f0ea), new Color(0x1d1c1a), String.format("%.1f", review.white.accuracy));
            box(g, cB + 6, y, colW - 12, 40, new Color(0x45423d), Color.WHITE, String.format("%.1f", review.black.accuracy));
            y += 52;
            g.setFont(Ui.font(Font.PLAIN, 13)); g.setColor(Ui.MUTED);
            g.drawString("Spielstaerke (geschaetzt)", 14, y + 18);
            g.setFont(Ui.font(Font.BOLD, 16));
            center(g, String.valueOf(review.white.estimatedElo), cW + colW / 2, y + 19, Ui.TEXT);
            center(g, String.valueOf(review.black.estimatedElo), cB + colW / 2, y + 19, Ui.TEXT);
            g.setFont(Ui.font(Font.PLAIN, 11));
            center(g, review.white.eloLow + " - " + review.white.eloHigh, cW + colW / 2, y + 34, Ui.FAINT);
            center(g, review.black.eloLow + " - " + review.black.eloHigh, cB + colW / 2, y + 34, Ui.FAINT);
            y += 46;
            g.setColor(Ui.LINE); g.fillRect(12, y, w - 24, 1);
            y += 10;
            for (Review.Kind k : LISTED) {
                int cw = review.white.count(k), cb = review.black.count(k);
                g.setFont(Ui.font(Font.PLAIN, 14));
                g.setColor(cw + cb == 0 ? Ui.FAINT : new Color(0xdedcd6));
                g.drawString(k.label, 14, y + 19);
                g.setFont(Ui.font(Font.BOLD, 15));
                center(g, String.valueOf(cw), cW + colW / 2, y + 19, cw == 0 ? Ui.FAINT : k.color);
                center(g, String.valueOf(cb), cB + colW / 2, y + 19, cb == 0 ? Ui.FAINT : k.color);
                ReviewUi.badge(g, k, cW - 24, y + 4, 20);
                y += 25;
            }
            g.setColor(Ui.LINE); g.fillRect(12, y + 4, w - 24, 1);
            y += 16;
            String[] phases = {"Eroeffnung", "Mittelspiel", "Endspiel"};
            for (int i = 0; i < 3; i++) {
                double aw = review.white.phaseAccuracy[i], ab = review.black.phaseAccuracy[i];
                if (aw < 0 && ab < 0) continue;
                g.setFont(Ui.font(Font.PLAIN, 14)); g.setColor(new Color(0xdedcd6));
                g.drawString(phases[i], 14, y + 19);
                phase(g, aw, cW + colW / 2, y);
                phase(g, ab, cB + colW / 2, y);
                y += 30;
            }
            g.dispose();
        }

        private static String short20(String s) { return s.length() > 14 ? s.substring(0, 13) + "." : s; }

        private static void phase(Graphics2D g, double acc, int cx, int y) {
            if (acc < 0) { center(g, "-", cx, y + 19, Ui.FAINT); return; }
            ReviewUi.badge(g, Review.phaseGrade(acc), cx - 11, y + 3, 22);
        }

        private static void center(Graphics2D g, String s, int cx, int baseline, Color c) {
            g.setColor(c);
            g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, baseline);
        }

        private static void box(Graphics2D g, int x, int y, int w, int h, Color bg, Color fg, String text) {
            g.setColor(bg); g.fill(new RoundRectangle2D.Float(x, y, w, h, 10, 10));
            g.setFont(Ui.font(Font.BOLD, 19));
            center(g, text, x + w / 2, y + 27, fg);
        }
    }
}
