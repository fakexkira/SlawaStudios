import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Eroeffnungstraining: eine Linie aussuchen, die Zuege der eigenen Seite selbst finden,
 * der Gegner antwortet automatisch mit der Theorie. Jeder Zug wird erklaert; falsche Zuege werden
 * von der Engine bewertet (Ungenauigkeit/Fehler/Patzer) und der richtige Theoriezug wird gezeigt.
 *
 * Lernen: Pfeil und Erklaerung vor jedem Zug.  Ueben: ohne Hilfe (Tipp auf Wunsch).
 */
final class TrainingView extends JPanel {

    interface Host {
        Analyzer analyzer();
        Settings settings();
        void continueFrom(GameState start, java.util.List<Move> moves, Side human);
    }

    private static final java.util.prefs.Preferences PREFS =
            java.util.prefs.Preferences.userNodeForPackage(TrainingView.class).node("training");
    private static final Color LEARN_ARROW = new Color(129, 182, 76, 200), HINT_ARROW = new Color(255, 170, 0, 190);

    private final Host host;
    private final BoardPanel board;
    private final ReviewUi.BoardFrame frame;
    private final ReviewUi.CoachCard coach = new ReviewUi.CoachCard(228);
    private final JLabel lineName = Ui.label("Eroeffnungstraining", Font.BOLD, 18, Ui.TEXT);
    private final JLabel idea = new JLabel(" ");
    private final JLabel progressLabel = new JLabel(" ");
    private final ReviewUi.Segmented mode = new ReviewUi.Segmented("Lernen (mit Pfeil)", "Ueben (ohne Hilfe)");
    private final ReviewUi.Segmented color = new ReviewUi.Segmented("Als Weiss", "Als Schwarz");
    private final ReviewUi.Segmented filter = new ReviewUi.Segmented("Theorie", "Fuer Weiss", "Fuer Schwarz", "Gambits");
    private final DefaultListModel<Object> model = new DefaultListModel<Object>();
    private final JList<Object> list = new JList<Object>(model);
    private final java.util.concurrent.ExecutorService worker = java.util.concurrent.Executors.newSingleThreadExecutor(ReviewUi.DAEMON);

    private OpeningTheory.Line line;
    private Side side = Side.WHITE;
    private GameState pos = GameState.initial();
    private final java.util.List<Move> played = new java.util.ArrayList<Move>();
    private int index, mistakes, wrongHere, generation;
    private boolean waiting, finished;
    private int sr = -1, sc = -1;

    TrainingView(Host host) {
        super(new BorderLayout(14, 0));
        this.host = host;
        setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 14));
        board = new BoardPanel(GameState.initial(), host.settings(), new BoardPanel.SquareListener() {
            public void clicked(int r, int c) { squareClicked(r, c); }
            public void dropped(int fr, int fc, int tr, int tc) { tryMove(fr, fc, tr, tc); }
            public boolean canDrag(int r, int c) { return myTurn() && pos.get(r, c) != null && pos.get(r, c).getSide() == side; }
            public void rightClicked() { sr = sc = -1; board.clearSelection(); }
        });
        frame = new ReviewUi.BoardFrame(board);
        frame.showEval = false;
        add(frame, BorderLayout.CENTER);
        add(createSidebar(), BorderLayout.EAST);
        fillList();
        coach.idle("Waehle rechts eine Eroeffnung. Im Modus \"Lernen\" zeige ich dir jeden Zug mit Pfeil und Erklaerung, "
                + "im Modus \"Ueben\" findest du die Theorie selbst.");
        frame.bars(pos, "Du", "", false, "Theorie", "", true);
    }

    // ====================================================================== Aufbau

    private JPanel createSidebar() {
        JPanel side = new JPanel(new BorderLayout(0, 10)); side.setOpaque(false);
        side.setPreferredSize(new Dimension(400, 700));

        Ui.Card head = ReviewUi.column(Ui.PANEL, 13);
        idea.setFont(Ui.font(Font.PLAIN, 13)); idea.setForeground(Ui.MUTED);
        head.add(ReviewUi.left(lineName)); head.add(Box.createVerticalStrut(4));
        head.add(ReviewUi.left(idea)); head.add(Box.createVerticalStrut(10));
        head.add(ReviewUi.full(mode, 36)); head.add(Box.createVerticalStrut(6));
        head.add(ReviewUi.full(color, 36));
        mode.onChange(i -> restart());
        color.onChange(i -> { this.side = i == 0 ? Side.WHITE : Side.BLACK; restart(); });
        side.add(head, BorderLayout.NORTH);

        Ui.Card pick = new Ui.Card(new BorderLayout(0, 6), Ui.CARD);
        pick.setBorder(BorderFactory.createEmptyBorder(8, 6, 6, 6));
        filter.onChange(i -> fillList());
        pick.add(filter, BorderLayout.NORTH);
        list.setBackground(Ui.CARD);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new LineRenderer());
        list.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            Object v = list.getSelectedValue();
            if (v instanceof OpeningTheory.Line) choose((OpeningTheory.Line) v);
        });
        pick.add(Ui.scroll(list), BorderLayout.CENTER);
        side.add(pick, BorderLayout.CENTER);

        JPanel south = new JPanel(); south.setOpaque(false); south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        progressLabel.setFont(Ui.font(Font.PLAIN, 13));
        progressLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        coach.setAlignmentX(Component.LEFT_ALIGNMENT);
        Ui.Card prog = ReviewUi.column(Ui.PANEL, 10);
        prog.add(progressLabel);
        south.add(prog); south.add(Box.createVerticalStrut(8));
        south.add(coach); south.add(Box.createVerticalStrut(8));
        south.add(ReviewUi.row(
                ReviewUi.button("Neu", Ui.Glyph.UNDO, Ui.Kind.NORMAL, "Linie von vorne", e -> restart()),
                ReviewUi.button("Tipp", Ui.Glyph.HINT, Ui.Kind.NORMAL, "Den Theoriezug zeigen", e -> hint()),
                ReviewUi.button("Gegen KI", Ui.Glyph.PLAY, Ui.Kind.NORMAL, "Ab hier gegen die KI weiterspielen (mit Coach)", e -> playOn())));
        side.add(south, BorderLayout.SOUTH);
        return side;
    }

    private void fillList() {
        model.clear();
        int f = filter.selected();
        String group = null;
        for (OpeningTheory.Line l : OpeningTheory.lines()) {
            if (l.error != null) continue;
            if (f == 1 && (l.recommended != Side.WHITE || l.gambitBook)) continue;
            if (f == 2 && (l.recommended != Side.BLACK || l.gambitBook)) continue;
            if (f == 3 && !l.gambitBook) continue;
            if (f == 0 && l.gambitBook) continue;
            if (!l.group.equals(group)) { group = l.group; model.addElement(group); }
            model.addElement(l);
        }
    }

    private static String key(OpeningTheory.Line l) { return "l" + Integer.toHexString(l.id().hashCode()); }
    private static int progressOf(OpeningTheory.Line l) { return PREFS.getInt(key(l), 0); }

    /** Listeneintrag: Gruppenueberschrift oder Linie mit Fortschritt. */
    private static final class LineRenderer extends JComponent implements ListCellRenderer<Object> {
        private Object value; private boolean selected;
        public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean focus) {
            value = v; selected = sel && v instanceof OpeningTheory.Line;
            setPreferredSize(new Dimension(300, v instanceof String ? 30 : 46));
            return this;
        }
        protected void paintComponent(Graphics gr) {
            Graphics2D g = (Graphics2D) gr.create(); Ui.aa(g);
            int w = getWidth(), h = getHeight();
            if (value instanceof String) {
                g.setFont(Ui.font(Font.BOLD, 11)); g.setColor(Ui.MUTED);
                g.drawString(((String) value).toUpperCase(), 10, h - 9);
                g.dispose(); return;
            }
            OpeningTheory.Line l = (OpeningTheory.Line) value;
            if (selected) { g.setColor(new Color(0x4a4742)); g.fill(new RoundRectangle2D.Float(2, 2, w - 4, h - 4, 10, 10)); }
            int p = progressOf(l);
            Color dot = p == 2 ? Ui.ACCENT : p == 1 ? Ui.GOLD : Ui.LINE;
            g.setColor(dot); g.fill(new Ellipse2D.Float(12, h / 2f - 5, 10, 10));
            g.setFont(Ui.font(Font.BOLD, 14)); g.setColor(Ui.TEXT);
            g.drawString(l.name, 32, 20);
            g.setFont(Ui.font(Font.PLAIN, 12)); g.setColor(Ui.FAINT);
            String sub = (l.recommended == Side.WHITE ? "Weiss" : "Schwarz") + "  ·  " + l.uci.size() / 2 + " Zuege  ·  "
                    + String.join(" ", l.sans.subList(0, Math.min(6, l.sans.size())));
            g.drawString(sub, 32, 37);
            g.dispose();
        }
    }

    // ====================================================================== Ablauf

    private void choose(OpeningTheory.Line l) {
        line = l;
        side = l.recommended;
        color.select(side == Side.WHITE ? 0 : 1);
        restart();
    }

    private void restart() {
        if (line == null) return;
        generation++;
        pos = GameState.initial();
        played.clear();
        index = 0; mistakes = 0; wrongHere = 0; waiting = false; finished = false;
        lineName.setText(line.group + ": " + line.name);
        idea.setText("<html><body style='width:270px'>" + ReviewUi.esc(line.idea) + "</body></html>");
        frame.setFlipped(side == Side.BLACK);
        board.setState(pos); board.setLastMove(null); board.clearArrows(); board.clearBadge(); board.setHintSquare(null);
        coach.say(null, line.name, (side == Side.WHITE ? "Du spielst Weiss. " : "Du spielst Schwarz. ") + line.idea);
        coach.note(""); coach.actions();
        updateBars();
        next();
    }

    private boolean learn() { return mode.selected() == 0; }
    private boolean myTurn() { return line != null && !finished && !waiting && pos.getTurn() == side; }

    /** Naechster Schritt: Gegner zieht automatisch, oder der Trainierende ist dran. */
    private void next() {
        updateProgress();
        if (index >= line.uci.size()) { finish(); return; }
        if (pos.getTurn() != side) {
            waiting = true;
            final int gen = generation;
            Timer t = new Timer(index == 0 ? 600 : 450, e -> {
                if (gen != generation) return;
                Move m = Move.fromUci(line.uci.get(index), pos);
                if (m == null) return;
                GameState before = pos.copy();
                String san = San.format(before, m);
                play(m, () -> {
                    waiting = false;
                    coach.note("Gegner: " + san + " - " + Coach.bookMoveText(before, m));
                    next();
                });
            });
            t.setRepeats(false); t.start();
            board.setInputEnabled(false);
            return;
        }
        board.setInputEnabled(true);
        board.clearArrows();
        wrongHere = 0;
        Move m = Move.fromUci(line.uci.get(index), pos);
        if (learn() && m != null) {
            board.addArrow(m, LEARN_ARROW);
            coach.say(Review.Kind.BOOK, "Spiele " + line.sans.get(index), Coach.bookMoveText(pos, m));
        } else if (index > 0 || side == Side.WHITE) {
            coach.say(null, "Dein Zug", "Welcher Theoriezug kommt jetzt? (" + pos.getFullmoveNumber() + (side == Side.WHITE ? "." : "...") + ")");
        }
    }

    private void play(Move m, Runnable done) {
        Piece piece = pos.get(m.fromRow, m.fromCol).copy();
        boolean capture = pos.get(m.toRow, m.toCol) != null || m.enPassant;
        pos.makeMove(m);
        played.add(m);
        index++;
        board.setState(pos); board.setLastMove(m);
        if (host.settings().sound) Sound.play(capture ? Sound.Effect.CAPTURE : m.castle ? Sound.Effect.CASTLE : Sound.Effect.MOVE);
        updateBars();
        board.animate(piece, m, done);
    }

    private void squareClicked(int r, int c) {
        if (!myTurn()) return;
        Piece p = pos.get(r, c);
        if (sr >= 0 && (p == null || p.getSide() != side)) { tryMove(sr, sc, r, c); return; }
        if (p != null && p.getSide() == side) { sr = r; sc = c; board.setSelection(r, c, pos.legalMovesFrom(r, c)); }
    }

    private void tryMove(int fr, int fc, int tr, int tc) {
        if (!myTurn()) return;
        Move chosen = null;
        for (Move m : pos.legalMovesFrom(fr, fc))
            if (m.toRow == tr && m.toCol == tc && (chosen == null || m.promotion == PieceType.QUEEN)) chosen = m;
        sr = sc = -1; board.clearSelection();
        if (chosen == null) return;
        final Move move = chosen;
        final GameState before = pos.copy();
        final String uci = move.toUci(), expected = line.uci.get(index), expectedSan = line.sans.get(index);
        board.clearArrows(); board.setHintSquare(null);
        if (uci.equals(expected)) {
            final String text = Coach.bookMoveText(before, move);
            waiting = true;
            play(move, () -> {
                waiting = false;
                board.setBadge(move.toRow, move.toCol, Review.Kind.BOOK);
                coach.say(Review.Kind.BEST, "Richtig! " + expectedSan, text);
                next();
            });
            return;
        }
        // falscher Zug: zeigen, bewerten, zuruecknehmen
        GameState after = before.copy(); after.makeMove(move);
        final String san = San.format(before, move);
        waiting = true;
        board.setState(after); board.setLastMove(move);
        boolean otherTheory = OpeningTheory.isBook(before.getMoveHistory(), uci);
        if (otherTheory) {
            board.setBadge(move.toRow, move.toCol, Review.Kind.BOOK);
            coach.say(Review.Kind.BOOK, san + " ist auch Theorie", "Aber in der Linie \"" + line.name + "\" folgt " + expectedSan
                    + ". " + Coach.bookMoveText(before, Move.fromUci(expected, before)));
            takeBack(before, 1800);
            return;
        }
        mistakes++; wrongHere++;
        coach.say(null, san + " ist nicht die Theorie", "Ich pruefe den Zug ...");
        final int gen = generation;
        worker.submit(() -> {
            Analyzer a = host.analyzer();
            Analyzer.Eval evBefore = a.evaluate(before, 350, 2), evAfter = a.evaluate(after, 350, 1);
            Review.PlyInfo info = Review.classify(before, move, evBefore, evAfter, null, null, 0);
            String why = Coach.whyBad(info);
            SwingUtilities.invokeLater(() -> {
                if (gen != generation) return;
                Review.Kind k = info.kind.bad() ? info.kind : Review.Kind.INACCURACY;
                if (!info.kind.bad()) k = null;
                board.setBadge(move.toRow, move.toCol, k == null ? Review.Kind.MISS : k);
                StringBuilder t = new StringBuilder();
                if (k != null) t.append(san).append(" waere ").append(k == Review.Kind.INACCURACY ? "eine " : "ein ").append(k.label).append(". ");
                else t.append(san).append(" ist spielbar, aber nicht der Plan dieser Eroeffnung. ");
                if (k != null && !why.isEmpty()) t.append(why).append(' ');
                Move exp = Move.fromUci(expected, before);
                t.append("Theorie ist ").append(expectedSan).append(": ").append(exp == null ? "" : Coach.bookMoveText(before, exp));
                coach.say(k == null ? Review.Kind.MISS : k, san + " ist nicht die Theorie", t.toString());
                takeBack(before, 2600);
            });
        });
    }

    private void takeBack(final GameState before, int ms) {
        final int gen = generation;
        Timer t = new Timer(ms, e -> {
            if (gen != generation) return;
            board.setState(before); board.clearBadge();
            board.setLastMove(played.isEmpty() ? null : played.get(played.size() - 1));
            waiting = false;
            if (wrongHere >= 2 || learn()) {
                Move m = Move.fromUci(line.uci.get(index), pos);
                if (m != null) board.addArrow(m, learn() ? LEARN_ARROW : HINT_ARROW);
            }
            board.setInputEnabled(true);
        });
        t.setRepeats(false); t.start();
    }

    private void hint() {
        if (!myTurn()) return;
        Move m = Move.fromUci(line.uci.get(index), pos);
        if (m == null) return;
        board.clearArrows();
        board.addArrow(m, HINT_ARROW);
        coach.say(Review.Kind.BOOK, "Tipp: " + line.sans.get(index), Coach.bookMoveText(pos, m));
    }

    private void finish() {
        finished = true;
        board.setInputEnabled(false);
        int before = progressOf(line), now = mistakes == 0 && !learn() ? 2 : 1;
        if (now > before) PREFS.putInt(key(line), now);
        list.repaint();
        String head = mistakes == 0 ? "Linie gemeistert!" : "Linie geschafft";
        String body = mistakes == 0
                ? (learn() ? "Fehlerfrei gelernt. Jetzt im Modus \"Ueben\" ohne Pfeil wiederholen." : "Perfekt - jeder Zug sass. ")
                : mistakes + (mistakes == 1 ? " Fehler" : " Fehler") + " - einmal wiederholen festigt die Zuege.";
        body += " Spiel die Stellung jetzt gegen die KI weiter, der Coach erklaert dabei jeden Zug.";
        coach.say(mistakes == 0 ? Review.Kind.BRILLIANT : Review.Kind.GOOD, head, body);
        coach.actions(ReviewUi.button("Gegen KI", Ui.Glyph.PLAY, Ui.Kind.PRIMARY, null, e -> playOn()),
                ReviewUi.button("Nochmal", Ui.Glyph.UNDO, Ui.Kind.NORMAL, null, e -> restart()),
                ReviewUi.button("Naechste", Ui.Glyph.NEXT, Ui.Kind.NORMAL, null, e -> nextLine()));
        updateProgress();
    }

    private void nextLine() {
        int i = list.getSelectedIndex();
        for (int j = i + 1; j < model.size(); j++) if (model.get(j) instanceof OpeningTheory.Line) { list.setSelectedIndex(j); list.ensureIndexIsVisible(j); return; }
    }

    private void playOn() {
        if (line == null) return;
        host.continueFrom(GameState.initial(), new java.util.ArrayList<Move>(played), side);
    }

    private void updateProgress() {
        if (line == null) { progressLabel.setText(" "); return; }
        StringBuilder sb = new StringBuilder("<html><body style='width:280px'>");
        GameState s = GameState.initial();
        for (int i = 0; i < line.sans.size(); i++) {
            if (s.getTurn() == Side.WHITE) sb.append("<span style='color:#77746e'>").append(s.getFullmoveNumber()).append(".</span>");
            String col = i < index ? "#efeeea" : "#5f5b55";
            if (i == index && !finished) col = "#f2c55c";
            boolean mine = s.getTurn() == side;
            String shown = i < index || learn() || !mine ? line.sans.get(i) : "?";
            sb.append("<span style='color:").append(col).append(mine ? ";font-weight:bold" : "").append("'>")
              .append(ReviewUi.esc(shown)).append("</span> ");
            Move m = Move.fromUci(line.uci.get(i), s);
            if (m == null) break;
            s.makeMove(m);
        }
        sb.append("<br><span style='color:#a9a69f'>Zug ").append(Math.min(index, line.sans.size())).append(" von ")
          .append(line.sans.size()).append("  ·  Fehler: ").append(mistakes).append("</span></body></html>");
        progressLabel.setText(sb.toString());
    }

    private void updateBars() {
        frame.bars(pos, side == Side.WHITE ? "Du" : "Theorie", side == Side.WHITE ? "" : line == null ? "" : line.name, side != Side.WHITE,
                side == Side.BLACK ? "Du" : "Theorie", side == Side.BLACK ? "" : line == null ? "" : line.name, side != Side.BLACK);
    }

    void key(String name) { if (name.equals("escape")) { board.clearArrows(); } }

    /** Von aussen: eine bestimmte Linie auswaehlen (z.B. erste Linie beim ersten Oeffnen). */
    void activated() {
        if (list.getSelectedIndex() < 0) for (int j = 0; j < model.size(); j++) if (model.get(j) instanceof OpeningTheory.Line) { list.setSelectedIndex(j); break; }
    }
}
