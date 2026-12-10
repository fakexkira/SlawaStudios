import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Puzzles wie auf chess.com: bewertete Aufgaben mit eigener Puzzle-Wertung, Ueben nach Thema,
 * Puzzle-Rush (3 Minuten, 3 Fehler) und Aufgaben aus den eigenen Partiefehlern.
 * Der Gegnerzug wird vorgespielt, danach findet man die Loesung; der Coach erklaert richtige und falsche Zuege.
 */
final class PuzzleView extends JPanel {

    interface Host { Analyzer analyzer(); Settings settings(); }

    private static final Color HINT_ARROW = new Color(255, 170, 0, 190), SOLUTION_ARROW = new Color(129, 182, 76, 200);
    private static final long RUSH_MS = 3 * 60 * 1000L;

    private final Host host;
    private final BoardPanel board;
    private final ReviewUi.BoardFrame frame;
    private final ReviewUi.CoachCard coach = new ReviewUi.CoachCard(228);
    private final ReviewUi.Segmented mode = new ReviewUi.Segmented("Bewertet", "Themen", "Rush", "Eigene");
    private final JComboBox<String> theme = new JComboBox<String>(Puzzles.THEMES);
    private final JLabel ratingLabel = Ui.label("1200", Font.BOLD, 30, Ui.TEXT);
    private final JLabel deltaLabel = Ui.label(" ", Font.BOLD, 16, Ui.ACCENT);
    private final JLabel statsLabel = Ui.label(" ", Font.PLAIN, 12, Ui.MUTED);
    private final JLabel turnLabel = Ui.label(" ", Font.BOLD, 16, Ui.TEXT);
    private final JLabel infoLabel = Ui.label(" ", Font.PLAIN, 12, Ui.MUTED);
    private final RushPanel rushPanel = new RushPanel();
    private final JPanel themeRow = new JPanel(new BorderLayout(8, 0));
    private final Ui.FlatButton nextButton, hintButton, solutionButton, retryButton;
    private final java.util.Random random = new java.util.Random();
    private final java.util.concurrent.ExecutorService worker = java.util.concurrent.Executors.newSingleThreadExecutor(ReviewUi.DAEMON);

    private Puzzles.Puzzle puzzle;
    private GameState pos;
    private int step, hintLevel, generation, streak;
    private boolean failed, solved, waiting, showingSolution;
    private int sr = -1, sc = -1;
    private Move lastPlayed;

    // Rush
    private boolean rushRunning;
    private long rushEnd;
    private int rushScore, rushStrikes;
    private final java.util.Set<String> rushSeen = new java.util.HashSet<String>();
    private final Timer rushTimer;

    PuzzleView(Host host) {
        super(new BorderLayout(14, 0));
        this.host = host;
        setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 14));
        board = new BoardPanel(GameState.initial(), host.settings(), new BoardPanel.SquareListener() {
            public void clicked(int r, int c) { squareClicked(r, c); }
            public void dropped(int fr, int fc, int tr, int tc) { tryMove(fr, fc, tr, tc); }
            public boolean canDrag(int r, int c) { return myTurn() && pos.get(r, c) != null && pos.get(r, c).getSide() == pos.getTurn(); }
            public void rightClicked() { sr = sc = -1; board.clearSelection(); }
        });
        frame = new ReviewUi.BoardFrame(board);
        frame.showEval = false;
        frame.showBars = false;
        nextButton = ReviewUi.button("Naechstes Puzzle", Ui.Glyph.NEXT, Ui.Kind.PRIMARY, "Naechste Aufgabe (Enter)", e -> nextPuzzle());
        hintButton = ReviewUi.button("Tipp", Ui.Glyph.HINT, Ui.Kind.NORMAL, "1. Klick: Figur zeigen, 2. Klick: Zug zeigen", e -> hint());
        solutionButton = ReviewUi.button("Loesung", Ui.Glyph.PLAY, Ui.Kind.NORMAL, "Loesung vorspielen", e -> showSolution());
        retryButton = ReviewUi.button("Nochmal", Ui.Glyph.UNDO, Ui.Kind.NORMAL, "Aufgabe neu beginnen (ohne Wertung)", e -> retry());
        rushTimer = new Timer(200, e -> tickRush());
        add(frame, BorderLayout.CENTER);
        add(createSidebar(), BorderLayout.EAST);
        updateStats();
    }

    // ====================================================================== Aufbau

    private JPanel createSidebar() {
        JPanel side = new JPanel(new BorderLayout(0, 10)); side.setOpaque(false);
        side.setPreferredSize(new Dimension(400, 700));

        Ui.Card head = ReviewUi.column(Ui.PANEL, 13);
        JPanel ratingRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); ratingRow.setOpaque(false);
        JLabel t = Ui.label("Puzzles  ", Font.BOLD, 19, Ui.TEXT);
        ratingRow.add(t);
        ratingRow.add(Box.createHorizontalStrut(80));
        ratingRow.add(ratingLabel); ratingRow.add(Box.createHorizontalStrut(8)); ratingRow.add(deltaLabel);
        ratingRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(ratingRow);
        head.add(ReviewUi.left(statsLabel)); head.add(Box.createVerticalStrut(10));
        head.add(ReviewUi.full(mode, 36));
        mode.onChange(i -> modeChanged());
        themeRow.setOpaque(false);
        themeRow.add(Ui.label("Thema", Font.BOLD, 13, Ui.MUTED), BorderLayout.WEST);
        themeRow.add(theme, BorderLayout.CENTER);
        theme.addActionListener(e -> { if (mode.selected() == 1) nextPuzzle(); });
        themeRow.setVisible(false);
        head.add(Box.createVerticalStrut(8));
        head.add(ReviewUi.full(themeRow, 32));
        side.add(head, BorderLayout.NORTH);

        JPanel center = new JPanel(); center.setOpaque(false); center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        rushPanel.setVisible(false);
        center.add(ReviewUi.full(rushPanel, 120));
        Ui.Card status = ReviewUi.column(Ui.PANEL, 13);
        status.add(ReviewUi.left(turnLabel)); status.add(Box.createVerticalStrut(4)); status.add(ReviewUi.left(infoLabel));
        center.add(Box.createVerticalStrut(0));
        center.add(status); center.add(Box.createVerticalStrut(10));
        coach.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(coach);
        JPanel centerWrap = new JPanel(new BorderLayout()); centerWrap.setOpaque(false);
        centerWrap.add(center, BorderLayout.NORTH);
        side.add(centerWrap, BorderLayout.CENTER);

        JPanel south = new JPanel(); south.setOpaque(false); south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.add(ReviewUi.row(hintButton, solutionButton, retryButton));
        south.add(Box.createVerticalStrut(8));
        south.add(ReviewUi.full(nextButton, 48));
        side.add(south, BorderLayout.SOUTH);
        coach.idle("Klicke auf \"Naechstes Puzzle\". Erst zieht der Gegner - dann findest du den besten Zug. "
                + "Bewertete Puzzles veraendern deine Puzzle-Wertung.");
        return side;
    }

    private void modeChanged() {
        stopRush(false);
        themeRow.setVisible(mode.selected() == 1);
        rushPanel.setVisible(mode.selected() == 2);
        puzzle = null;
        if (mode.selected() == 2) {
            nextButton.setText("Rush starten");
            coach.idle("Puzzle-Rush: so viele Aufgaben wie moeglich in 3 Minuten. Sie werden immer schwerer, nach 3 Fehlern ist Schluss. "
                    + "Bestleistung: " + Puzzles.bestRush());
            turnLabel.setText("Puzzle-Rush"); infoLabel.setText(" ");
            board.setState(GameState.initial()); board.clearArrows(); board.clearBadge(); board.setLastMove(null);
            rushPanel.repaint();
        } else {
            nextButton.setText("Naechstes Puzzle");
            nextPuzzle();
        }
        revalidate(); repaint();
    }

    void activated() { if (puzzle == null && mode.selected() != 2) nextPuzzle(); updateStats(); }

    // ====================================================================== Aufgaben laden

    private java.util.List<Puzzles.Puzzle> pool() { return mode.selected() == 3 ? Puzzles.own() : Puzzles.builtIn(); }

    private void nextPuzzle() {
        if (mode.selected() == 2 && !rushRunning) { startRush(); return; }
        java.util.List<Puzzles.Puzzle> pool = pool();
        if (pool.isEmpty()) {
            puzzle = null;
            board.setState(GameState.initial()); board.clearArrows(); board.clearBadge();
            turnLabel.setText(mode.selected() == 3 ? "Noch keine eigenen Puzzles" : "Keine Puzzles gefunden");
            infoLabel.setText(" ");
            coach.idle(mode.selected() == 3
                    ? "Analysiere eine Partie (Analyse) und klicke auf \"Fehler als Puzzles\": deine eigenen Fehler werden hier zu Aufgaben."
                    : "Die Datei puzzles.txt fehlt. Sie liegt normalerweise im Projektordner.");
            return;
        }
        Puzzles.Puzzle p;
        if (mode.selected() == 2) {
            int target = 500 + rushScore * 70;
            java.util.List<Puzzles.Puzzle> fresh = new java.util.ArrayList<Puzzles.Puzzle>();
            for (Puzzles.Puzzle q : pool) if (!rushSeen.contains(q.id)) fresh.add(q);
            p = Puzzles.next(fresh.isEmpty() ? pool : fresh, target, null, random, null);
        } else {
            String th = mode.selected() == 1 ? (String) theme.getSelectedItem() : null;
            p = Puzzles.next(pool, Puzzles.rating(), th, random, puzzle == null ? null : puzzle.id);
            if (p == null) { board.toast("Keine Puzzles mit diesem Thema"); return; }
        }
        load(p);
    }

    private void load(Puzzles.Puzzle p) {
        generation++;
        puzzle = p;
        if (rushRunning) rushSeen.add(p.id);
        pos = Fen.decode(p.fen);
        step = 0; hintLevel = 0; failed = false; solved = false; showingSolution = false; waiting = true;
        sr = sc = -1;
        deltaLabel.setText(" ");
        Side solver = p.solver();
        frame.setFlipped(solver == Side.BLACK);
        board.setState(pos); board.setLastMove(null); board.clearArrows(); board.clearBadge(); board.setHintSquare(null);
        board.clearSelection(); board.setInputEnabled(false);
        turnLabel.setText((solver == Side.WHITE ? "Weiss" : "Schwarz") + " am Zug");
        turnLabel.setIcon(sideIcon(solver));
        infoLabel.setText(rushRunning ? "Puzzle-Rush  ·  Aufgabe " + (rushScore + rushStrikes + 1)
                : mode.selected() == 0 ? "Bewertetes Puzzle" : mode.selected() == 3 ? "Aus deiner Partie" : "Ueben: " + theme.getSelectedItem());
        coach.say(null, "Finde den besten Zug", "Der Gegner hat gerade gezogen. " + (p.solverMoves() > 1 ? "Die Loesung ist eine Zugfolge." : ""));
        coach.note(""); coach.actions();
        buttons();
        final int gen = generation;
        Timer t = new Timer(rushRunning ? 250 : 550, e -> {
            if (gen != generation) return;
            playMove(p.moves.get(0), () -> { waiting = false; board.setInputEnabled(true); buttons(); });
        });
        t.setRepeats(false); t.start();
    }

    private static Icon sideIcon(final Side s) {
        return new Icon() {
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create(); Ui.aa(g);
                g.setColor(s == Side.WHITE ? new Color(0xf1f0ea) : new Color(0x1d1c1a));
                g.fill(new RoundRectangle2D.Float(x, y + 1, 16, 16, 5, 5));
                g.setColor(Ui.LINE); g.draw(new RoundRectangle2D.Float(x, y + 1, 16, 16, 5, 5));
                g.dispose();
            }
            public int getIconWidth() { return 24; }
            public int getIconHeight() { return 18; }
        };
    }

    private void playMove(String uci, Runnable done) {
        Move m = Move.fromUci(uci, pos);
        if (m == null) { done.run(); return; }
        Piece piece = pos.get(m.fromRow, m.fromCol).copy();
        boolean capture = pos.get(m.toRow, m.toCol) != null || m.enPassant;
        pos.makeMove(m);
        step++;
        lastPlayed = m;
        board.setState(pos); board.setLastMove(m);
        if (host.settings().sound) Sound.play(pos.isInCheck(pos.getTurn()) ? Sound.Effect.CHECK : capture ? Sound.Effect.CAPTURE : Sound.Effect.MOVE);
        board.animate(piece, m, done);
    }

    // ====================================================================== Loesen

    private boolean myTurn() { return puzzle != null && !waiting && !solved && !showingSolution && step < puzzle.moves.size() && step % 2 == 1; }

    private void squareClicked(int r, int c) {
        if (!myTurn()) return;
        Piece p = pos.get(r, c);
        if (sr >= 0 && (p == null || p.getSide() != pos.getTurn())) { tryMove(sr, sc, r, c); return; }
        if (p != null && p.getSide() == pos.getTurn()) { sr = r; sc = c; board.setSelection(r, c, pos.legalMovesFrom(r, c)); }
    }

    private void tryMove(int fr, int fc, int tr, int tc) {
        if (!myTurn()) return;
        Move chosen = null;
        for (Move m : pos.legalMovesFrom(fr, fc))
            if (m.toRow == tr && m.toCol == tc && (chosen == null || m.promotion == PieceType.QUEEN)) chosen = m;
        sr = sc = -1; board.clearSelection();
        if (chosen == null) return;
        final Move move = chosen;
        board.clearArrows(); board.setHintSquare(null);
        String expected = puzzle.moves.get(step);
        if (chosen.promotion != null) {   // Unterverwandlung im Loesungszug beachten
            for (Move m : pos.legalMovesFrom(fr, fc)) if (m.toUci().equals(expected)) chosen = m;
        }
        final Move played = chosen.toUci().equals(expected) ? chosen : move;
        if (Puzzles.accepts(pos, played, expected)) correct(played);
        else wrong(played);
    }

    private void correct(Move m) {
        final GameState before = pos.copy();
        waiting = true;
        board.setInputEnabled(false);
        playMove(m.toUci(), () -> {
            board.setBadge(m.toRow, m.toCol, Review.Kind.BEST);
            boolean mate = pos.legalMoves().isEmpty() && pos.isInCheck(pos.getTurn());
            if (mate || step >= puzzle.moves.size()) { finishSolved(before, m); return; }
            coach.say(Review.Kind.BEST, "Richtig! Weiter so", Coach.bookMoveText(before, m).replace("Der Theoriezug.", "Guter Zug."));
            final int gen = generation;
            Timer t = new Timer(380, e -> {
                if (gen != generation) return;
                board.clearBadge();
                playMove(puzzle.moves.get(step), () -> { waiting = false; board.setInputEnabled(true); buttons(); });
            });
            t.setRepeats(false); t.start();
        });
    }

    private void finishSolved(GameState before, Move last) {
        solved = true; waiting = false;
        board.setInputEnabled(false);
        String text;
        GameState start = Fen.decode(puzzle.fen);
        Move setup = Move.fromUci(puzzle.moves.get(0), start);
        if (setup != null) start.makeMove(setup);
        String reason = Coach.bestReason(start, String.join(" ", puzzle.moves.subList(1, puzzle.moves.size())));
        text = reason.isEmpty() ? "Sauber geloest." : Coach.capitalize(reason) + ".";
        if (!failed) {
            streak++;
            int delta = Puzzles.record(puzzle, true, streak, rated());
            showDelta(delta);
            if (rushRunning) { rushScore++; rushPanel.repaint(); }
            coach.say(Review.Kind.BRILLIANT, "Geloest!", text);
        } else {
            coach.say(Review.Kind.GOOD, "Geschafft - diesmal mit Hilfe", text);
        }
        if (host.settings().sound) Sound.play(Sound.Effect.END);
        revealInfo();
        buttons();
        if (rushRunning) {
            final int gen = generation;
            Timer t = new Timer(500, e -> { if (gen == generation && rushRunning) nextPuzzle(); });
            t.setRepeats(false); t.start();
        }
    }

    private void wrong(Move m) {
        final GameState before = pos.copy();
        final GameState after = before.copy(); after.makeMove(m);
        final String san = San.format(before, m);
        board.setState(after); board.setLastMove(m);
        board.setBadge(m.toRow, m.toCol, Review.Kind.MISS);
        if (host.settings().sound) Sound.play(Sound.Effect.ILLEGAL);
        waiting = true;
        board.setInputEnabled(false);
        boolean firstFail = !failed;
        if (firstFail) {
            failed = true;
            streak = 0;
            int delta = Puzzles.record(puzzle, false, 0, rated());
            showDelta(delta);
            if (rushRunning) { rushStrikes++; rushPanel.repaint(); }
        }
        coach.say(Review.Kind.MISS, san + " ist leider falsch", "Ich schaue, was dagegen spricht ...");
        coach.note(rushRunning ? "" : "Du kannst es weiter versuchen (ohne Wertung) oder dir die Loesung zeigen lassen.");
        final int gen = generation;
        worker.submit(() -> {
            Analyzer a = host.analyzer();
            Analyzer.Eval evBefore = a.evaluate(before, 250, 2), evAfter = a.evaluate(after, 250, 1);
            Review.PlyInfo info = Review.classify(before, m, evBefore, evAfter, null, null, 0);
            String why = Coach.whyBad(info);
            final String text = why.isEmpty() ? "Damit verpasst du die Pointe der Stellung." : why;
            SwingUtilities.invokeLater(() -> {
                if (gen != generation) return;
                coach.say(Review.Kind.MISS, san + " ist leider falsch", text);
                buttons();
            });
        });
        Timer t = new Timer(rushRunning ? 900 : 1400, e -> {
            if (gen != generation) return;
            if (rushRunning) {
                if (rushStrikes >= 3) stopRush(true); else nextPuzzle();
                return;
            }
            pos = before;
            board.setState(pos); board.clearBadge();
            board.setLastMove(lastPlayed);
            waiting = false;
            board.setInputEnabled(true);
            buttons();
        });
        t.setRepeats(false); t.start();
    }

    private boolean rated() { return mode.selected() == 0 && !rushRunning && hintLevel == 0; }

    private void hint() {
        if (!myTurn()) return;
        Move m = Move.fromUci(puzzle.moves.get(step), pos);
        if (m == null) return;
        if (!failed && mode.selected() == 0) {   // Tipp im bewerteten Modus zaehlt als nicht geloest
            failed = true; streak = 0;
            showDelta(Puzzles.record(puzzle, false, 0, true));
        }
        hintLevel++;
        if (hintLevel == 1) {
            board.setHintSquare(new int[]{m.fromRow, m.fromCol});
            coach.say(null, "Tipp", "Diese Figur macht den entscheidenden Zug.");
        } else {
            board.setHintSquare(null);
            board.clearArrows();
            board.addArrow(m, HINT_ARROW);
            coach.say(null, "Tipp", "Spiele " + San.format(pos, m) + ".");
        }
        buttons();
    }

    private void showSolution() {
        if (puzzle == null || solved || waiting) return;
        if (!failed) { failed = true; streak = 0; showDelta(Puzzles.record(puzzle, false, 0, rated())); }
        showingSolution = true;
        board.setInputEnabled(false);
        board.setHintSquare(null); board.clearArrows();
        final int gen = generation;
        final GameState before = pos.copy();
        coach.say(null, "Loesung", ReviewUi.pvSan(before, String.join(" ", puzzle.moves.subList(step, puzzle.moves.size())), 12));
        Timer t = new Timer(700, null);
        t.addActionListener(e -> {
            if (gen != generation) { t.stop(); return; }
            if (step >= puzzle.moves.size() || waiting) { if (step >= puzzle.moves.size()) { t.stop(); solvedBySolution(before); } return; }
            waiting = true;
            String uci = puzzle.moves.get(step);
            Move m = Move.fromUci(uci, pos);
            if (m != null && step % 2 == 1) board.addArrow(m, SOLUTION_ARROW);
            playMove(uci, () -> waiting = false);
        });
        t.start();
        buttons();
    }

    private void solvedBySolution(GameState before) {
        waiting = false;
        String reason = Coach.bestReason(before, String.join(" ", puzzle.moves.subList(1, puzzle.moves.size())));
        coach.say(Review.Kind.BEST, "Das war die Loesung", reason.isEmpty() ? "Schau dir die Zugfolge in Ruhe an und versuch es dann noch einmal."
                : Coach.capitalize(reason) + ".");
        revealInfo();
        buttons();
    }

    private void retry() {
        if (puzzle == null || rushRunning) return;
        boolean wasFailed = failed || solved;
        load(puzzle);
        failed = wasFailed;          // zweiter Versuch zaehlt nicht mehr fuer die Wertung
        infoLabel.setText("Wiederholung - ohne Wertung");
    }

    private void revealInfo() {
        infoLabel.setText("Puzzle-Wertung " + puzzle.rating + "  ·  " + String.join(", ", puzzle.themes));
    }

    private void showDelta(int delta) {
        updateStats();
        if (!rated() && delta == 0) { deltaLabel.setText(" "); return; }
        deltaLabel.setText(delta >= 0 ? "+" + delta : String.valueOf(delta));
        deltaLabel.setForeground(delta >= 0 ? Ui.ACCENT : Ui.DANGER);
    }

    private void updateStats() {
        ratingLabel.setText(String.valueOf(Puzzles.rating()));
        statsLabel.setText("Geloest " + Puzzles.solvedCount() + " von " + Puzzles.attemptedCount() + "  ·  Serie " + streak
                + "  ·  Beste Serie " + Puzzles.bestStreak() + "  ·  " + Puzzles.builtIn().size() + " Aufgaben");
    }

    private void buttons() {
        boolean active = puzzle != null && !solved && !showingSolution;
        hintButton.setEnabled(active && myTurn() && !rushRunning);
        solutionButton.setEnabled(active && !waiting && !rushRunning);
        retryButton.setEnabled(puzzle != null && !rushRunning);
        nextButton.setEnabled(!rushRunning);
    }

    // ====================================================================== Rush

    private void startRush() {
        rushRunning = true;
        rushScore = 0; rushStrikes = 0; rushSeen.clear();
        rushEnd = System.currentTimeMillis() + RUSH_MS;
        rushTimer.start();
        nextButton.setText("Rush laeuft ...");
        nextPuzzle();
    }

    private void tickRush() {
        if (!rushRunning) return;
        rushPanel.repaint();
        if (System.currentTimeMillis() >= rushEnd) stopRush(true);
    }

    private void stopRush(boolean showResult) {
        if (!rushRunning) return;
        rushRunning = false;
        rushTimer.stop();
        generation++;
        waiting = false;
        board.setInputEnabled(false);
        int best = Puzzles.bestRush();
        Puzzles.setBestRush(rushScore);
        nextButton.setText("Neuer Rush");
        buttons();
        rushPanel.repaint();
        if (showResult) {
            boolean record = rushScore > best;
            board.showResult(rushScore + (rushScore == 1 ? " Puzzle" : " Puzzles"), record ? "Neuer Rekord!" : "Rekord: " + Math.max(best, rushScore),
                    new String[]{"Neuer Rush", "Schliessen"}, i -> { if (i == 0) startRush(); });
            coach.say(record ? Review.Kind.BRILLIANT : Review.Kind.GOOD, "Rush beendet: " + rushScore,
                    record ? "Neue Bestleistung!" : "Deine Bestleistung bleibt " + best + ". Gleich nochmal?");
        }
    }

    private final class RushPanel extends JComponent {
        RushPanel() { setPreferredSize(new Dimension(380, 110)); }
        protected void paintComponent(Graphics gr) {
            Graphics2D g = (Graphics2D) gr.create(); Ui.aa(g);
            int w = getWidth(), h = getHeight() - 10;
            g.setColor(Ui.PANEL); g.fill(new RoundRectangle2D.Float(0, 0, w, h, 14, 14));
            long left = rushRunning ? Math.max(0, rushEnd - System.currentTimeMillis()) : RUSH_MS;
            String time = String.format("%d:%02d", left / 60000, (left / 1000) % 60);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 34));
            g.setColor(rushRunning && left < 20000 ? Ui.DANGER : Ui.TEXT);
            g.drawString(time, 18, 50);
            g.setFont(Ui.font(Font.BOLD, 40)); g.setColor(Ui.ACCENT);
            String sc = String.valueOf(rushScore);
            g.drawString(sc, w - 24 - g.getFontMetrics().stringWidth(sc), 52);
            g.setFont(Ui.font(Font.PLAIN, 12)); g.setColor(Ui.MUTED);
            g.drawString("Zeit", 20, 74);
            g.drawString("Rekord " + Puzzles.bestRush(), w - 24 - g.getFontMetrics().stringWidth("Rekord " + Puzzles.bestRush()), 74);
            for (int i = 0; i < 3; i++) {
                double bx = w / 2.0 - 40 + i * 30;
                if (i < rushStrikes) ReviewUi.badge(g, Review.Kind.MISS, bx, 26, 22);
                else { g.setColor(Ui.LINE); g.setStroke(new BasicStroke(2f)); g.draw(new Ellipse2D.Double(bx + 1, 27, 20, 20)); }
            }
            g.dispose();
        }
    }

    void key(String name) {
        if (name.equals("confirm") && (solved || puzzle == null) && !rushRunning) nextPuzzle();
        if (name.equals("escape")) { board.clearArrows(); board.setHintSquare(null); board.hideResult(); }
    }
}
