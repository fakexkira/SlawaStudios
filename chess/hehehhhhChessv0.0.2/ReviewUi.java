import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;

/**
 * Gemeinsame Bausteine fuer Analyse, Coach, Training und Puzzles:
 * Bewertungs-Symbole (wie die farbigen Kreise auf chess.com), Coach-Sprechblase,
 * Brett mit Balken und Spielerleisten, Umschalter und Fortschrittsbalken.
 */
final class ReviewUi {
    private ReviewUi() {}

    // ====================================================================== Bewertungs-Symbol

    /** Farbiger Kreis mit Symbol (alles als Vektorgrafik, damit es mit jeder Schrift gleich aussieht). */
    static void badge(Graphics2D g0, Review.Kind k, double x, double y, double size) {
        if (k == null) return;
        Graphics2D g = (Graphics2D) g0.create(); Ui.aa(g);
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(x + size * 0.04, y + size * 0.08, size, size));
        g.setColor(k.color);
        g.fill(new Ellipse2D.Double(x, y, size, size));
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke((float) Math.max(1, size / 22)));
        g.draw(new Ellipse2D.Double(x + 0.5, y + 0.5, size - 1, size - 1));
        g.setColor(Color.WHITE);
        double u = size / 20.0, cx = x + size / 2, cy = y + size / 2;
        g.setStroke(new BasicStroke((float) (2.4 * u), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (k) {
            case BEST: {
                Path2D star = new Path2D.Double();
                for (int i = 0; i < 10; i++) {
                    double r = (i % 2 == 0 ? 7.2 : 3.0) * u, a = -Math.PI / 2 + i * Math.PI / 5;
                    double px = cx + Math.cos(a) * r, py = cy + 0.4 * u + Math.sin(a) * r;
                    if (i == 0) star.moveTo(px, py); else star.lineTo(px, py);
                }
                star.closePath(); g.fill(star);
                break;
            }
            case EXCELLENT: case GOOD: {
                Path2D p = new Path2D.Double();
                p.moveTo(x + 5.5 * u, y + 10.5 * u); p.lineTo(x + 8.8 * u, y + 13.8 * u); p.lineTo(x + 14.6 * u, y + 6.6 * u);
                g.draw(p);
                break;
            }
            case BOOK: {
                g.setStroke(new BasicStroke((float) (1.6 * u), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D l = new Path2D.Double(), r = new Path2D.Double();
                l.moveTo(cx, y + 6.5 * u); l.quadTo(x + 7 * u, y + 5 * u, x + 4.5 * u, y + 6 * u); l.lineTo(x + 4.5 * u, y + 14.5 * u);
                l.quadTo(x + 7 * u, y + 13.5 * u, cx, y + 15 * u); l.closePath();
                r.moveTo(cx, y + 6.5 * u); r.quadTo(x + 13 * u, y + 5 * u, x + 15.5 * u, y + 6 * u); r.lineTo(x + 15.5 * u, y + 14.5 * u);
                r.quadTo(x + 13 * u, y + 13.5 * u, cx, y + 15 * u); r.closePath();
                g.fill(l); g.fill(r);
                g.setColor(k.color); g.draw(new Line2D.Double(cx, y + 6.8 * u, cx, y + 14.6 * u));
                break;
            }
            case FORCED: {
                g.draw(new Line2D.Double(x + 5 * u, cy, x + 14 * u, cy));
                Path2D h = new Path2D.Double(); h.moveTo(x + 10.5 * u, y + 6 * u); h.lineTo(x + 14.8 * u, cy); h.lineTo(x + 10.5 * u, y + 14 * u);
                g.draw(h);
                break;
            }
            case MISS:
                g.draw(new Line2D.Double(x + 6.5 * u, y + 6.5 * u, x + 13.5 * u, y + 13.5 * u));
                g.draw(new Line2D.Double(x + 13.5 * u, y + 6.5 * u, x + 6.5 * u, y + 13.5 * u));
                break;
            default: {
                String s = k.symbol;
                float fs = (float) (size * (s.length() == 1 ? 0.66 : 0.56));
                g.setFont(Ui.font(Font.BOLD, fs));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(s, (float) (cx - fm.stringWidth(s) / 2.0), (float) (cy + (fm.getAscent() - fm.getDescent()) / 2.0));
            }
        }
        g.dispose();
    }

    static Icon badgeIcon(final Review.Kind k, final int size) {
        return new Icon() {
            public void paintIcon(Component c, Graphics g, int x, int y) { badge((Graphics2D) g, k, x, y, size - 1); }
            public int getIconWidth() { return size + 1; }
            public int getIconHeight() { return size + 1; }
        };
    }

    static String hex(Color c) { return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue()); }

    static String esc(String s) { return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    // ====================================================================== Coach-Sprechblase

    /** Karte mit Coach-Avatar, Ueberschrift (mit Bewertungssymbol), Erklaerung und optionalen Knoepfen. */
    static final class CoachCard extends Ui.Card {
        private final JLabel icon = new JLabel();
        private final JLabel headline = Ui.label(" ", Font.BOLD, 15, Ui.TEXT);
        private final JLabel text = new JLabel();
        private final JLabel note = new JLabel();
        private final JPanel actions = new JPanel(new GridLayout(1, 0, 6, 0));
        private final int textWidth;

        CoachCard(int textWidth) {
            super(new BorderLayout(12, 0), Ui.PANEL);
            this.textWidth = textWidth;
            setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            JComponent avatar = new JComponent() {
                { setPreferredSize(new Dimension(42, 42)); }
                protected void paintComponent(Graphics gr) {
                    Graphics2D g = (Graphics2D) gr.create(); Ui.aa(g);
                    g.setColor(new Color(0x3d5a26)); g.fill(new Ellipse2D.Float(0, 0, 42, 42));
                    Ui.drawPiece(g, PieceType.KNIGHT, Side.WHITE, 5, 4, 32, false);
                    g.dispose();
                }
            };
            JPanel west = new JPanel(new BorderLayout()); west.setOpaque(false);
            west.add(avatar, BorderLayout.NORTH);
            add(west, BorderLayout.WEST);
            JPanel body = new JPanel(); body.setOpaque(false);
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            JPanel head = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); head.setOpaque(false);
            icon.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 7));
            head.add(icon); head.add(headline);
            text.setFont(Ui.font(Font.PLAIN, 13)); text.setForeground(new Color(0xdedcd6));
            note.setFont(Ui.font(Font.PLAIN, 12)); note.setForeground(Ui.GOLD);
            actions.setOpaque(false);
            for (JComponent c : new JComponent[]{head, text, note, actions}) c.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(head); body.add(Box.createVerticalStrut(5)); body.add(text); body.add(Box.createVerticalStrut(4)); body.add(note);
            body.add(Box.createVerticalStrut(6)); body.add(actions);
            add(body, BorderLayout.CENTER);
            idle("Hallo! Ich kommentiere die Zuege.");
        }

        void say(Review.Kind kind, String head, String body) {
            icon.setIcon(kind == null ? null : badgeIcon(kind, 20));
            icon.setVisible(kind != null);
            headline.setText(head == null || head.isEmpty() ? " " : head);
            headline.setForeground(kind == null ? Ui.TEXT : kind.bad() ? kind.color : kind.great() ? kind.color : Ui.TEXT);
            text.setText(body == null || body.isEmpty() ? "" : "<html><body style='width:" + textWidth + "px'>" + esc(body) + "</body></html>");
            text.setVisible(body != null && !body.isEmpty());
            revalidate(); repaint();
        }

        void idle(String body) { say(null, "Coach", body); }

        void note(String s) {
            note.setText(s == null || s.isEmpty() ? "" : "<html><body style='width:" + textWidth + "px'>" + esc(s) + "</body></html>");
            note.setVisible(s != null && !s.isEmpty());
            revalidate(); repaint();
        }

        void actions(JComponent... buttons) {
            actions.removeAll();
            for (JComponent b : buttons) if (b != null) actions.add(b);
            actions.setVisible(actions.getComponentCount() > 0);
            actions.setMaximumSize(new Dimension(2000, 38));
            revalidate(); repaint();
        }
    }

    // ====================================================================== Brett mit Balken und Leisten

    /** Quadratisches Brett, optional Bewertungsbalken links und Spielerleisten oben/unten. */
    static final class BoardFrame extends JPanel {
        final BoardPanel board;
        final EvalBar evalBar = new EvalBar();
        final PlayerBar top = new PlayerBar(), bottom = new PlayerBar();
        boolean showEval = true, showBars = true;

        BoardFrame(BoardPanel board) {
            super(null);
            this.board = board;
            setOpaque(false);
            top.showClock = false; bottom.showClock = false;
            add(top); add(board); add(bottom); add(evalBar);
            setPreferredSize(new Dimension(740, 740));
        }

        public void doLayout() {
            int W = getWidth(), H = getHeight(), barH = showBars ? 54 : 0, gap = showBars ? 6 : 0;
            int evalW = showEval ? 34 : 0;
            int size = Math.min(W - evalW, H - 2 * (barH + gap));
            size = Math.max(160, size / 8 * 8) + 2;
            int x = evalW + (W - evalW - size) / 2;
            int y = (H - (size + 2 * (barH + gap))) / 2;
            top.setBounds(x, y, size, barH); top.setVisible(showBars);
            board.setBounds(x, y + barH + gap, size, size);
            bottom.setBounds(x, y + barH + gap + size + gap, size, barH); bottom.setVisible(showBars);
            evalBar.setBounds(x - evalW, y + barH + gap + 1, 24, size - 2);
            evalBar.setVisible(showEval);
        }

        void setFlipped(boolean f) { board.setFlipped(f); evalBar.setFlipped(f); }

        /** Spielerleisten fuellen: Namen und geschlagene Figuren der gezeigten Stellung. */
        void bars(GameState s, String whiteName, String whiteSub, boolean whiteBot, String blackName, String blackSub, boolean blackBot) {
            PlayerBar w = board.isFlipped() ? top : bottom, b = board.isFlipped() ? bottom : top;
            w.name = whiteName; w.subtitle = whiteSub == null ? "" : whiteSub; w.bot = whiteBot;
            b.name = blackName; b.subtitle = blackSub == null ? "" : blackSub; b.bot = blackBot;
            w.captured = s.capturedByWhite(); b.captured = s.capturedByBlack();
            int bal = 0;
            for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
                Piece p = s.get(r, c);
                if (p == null || p.getType() == PieceType.KING) continue;
                bal += p.getSide() == Side.WHITE ? p.getType().centipawns() : -p.getType().centipawns();
            }
            w.advantage = Math.max(0, (int) Math.round(bal / 100.0));
            b.advantage = Math.max(0, (int) Math.round(-bal / 100.0));
            w.repaint(); b.repaint();
        }

        /** Bewertung aus Sicht von Weiss in den Balken uebernehmen (Wert wie Analyzer.Line.value()). */
        void eval(int whiteValue) {
            Integer mate = Coach.mateFor(whiteValue);
            evalBar.setEval(mate == null ? whiteValue : 0, mate);
        }
    }

    // ====================================================================== Umschalter (Segmente)

    static final class Segmented extends JComponent {
        interface Listener { void changed(int index); }
        private final String[] options;
        private int selected, hover = -1;
        private Listener listener;

        Segmented(String... options) {
            this.options = options;
            setPreferredSize(new Dimension(300, 36));
            setMaximumSize(new Dimension(2000, 36));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter m = new MouseAdapter() {
                public void mousePressed(MouseEvent e) {
                    int i = indexAt(e.getX());
                    if (i >= 0 && i != selected) { selected = i; repaint(); if (listener != null) listener.changed(i); }
                }
                public void mouseMoved(MouseEvent e) { int i = indexAt(e.getX()); if (i != hover) { hover = i; repaint(); } }
                public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
            };
            addMouseListener(m); addMouseMotionListener(m);
        }

        void onChange(Listener l) { listener = l; }
        int selected() { return selected; }
        void select(int i) { selected = i; repaint(); }

        private int indexAt(int x) {
            int w = getWidth() / options.length;
            return w <= 0 ? -1 : Math.max(0, Math.min(options.length - 1, x / w));
        }

        protected void paintComponent(Graphics gr) {
            Graphics2D g = (Graphics2D) gr.create(); Ui.aa(g);
            int w = getWidth(), h = getHeight(), n = options.length, segW = w / n;
            g.setColor(Ui.CARD2); g.fill(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));
            g.setFont(Ui.font(Font.BOLD, 13));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < n; i++) {
                int x = i * segW;
                if (i == selected) { g.setColor(Ui.ACCENT_DARK); g.fill(new RoundRectangle2D.Float(x + 3, 3, segW - 6, h - 6, 10, 10)); }
                else if (i == hover) { g.setColor(new Color(0x47443f)); g.fill(new RoundRectangle2D.Float(x + 3, 3, segW - 6, h - 6, 10, 10)); }
                g.setColor(i == selected ? Color.WHITE : Ui.MUTED);
                g.drawString(options[i], x + (segW - fm.stringWidth(options[i])) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
            }
            g.dispose();
        }
    }

    // ====================================================================== Hauptnavigation

    /** Leiste oben: Spielen | Analyse | Training | Puzzles. */
    static final class ModeBar extends JComponent {
        interface Listener { void selected(int index); }
        private static final String[] NAMES = {"Spielen", "Analyse", "Training", "Puzzles"};
        private static final String[] TIPS = {"Gegen die KI spielen (mit Live-Coach)", "Partieanalyse: Brillant, Fehler, Patzer, Genauigkeit (Strg+R)",
                "Eroeffnungstraining mit Erklaerungen (Strg+T)", "Taktik-Puzzles, Puzzle-Rush und eigene Fehler (Strg+P)"};
        private final Rectangle[] rects = new Rectangle[NAMES.length];
        private int selected, hover = -1;
        private Listener listener;
        String status = "";

        ModeBar() {
            setPreferredSize(new Dimension(900, 52));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter m = new MouseAdapter() {
                public void mousePressed(MouseEvent e) { int i = at(e.getPoint()); if (i >= 0 && listener != null) listener.selected(i); }
                public void mouseMoved(MouseEvent e) {
                    int i = at(e.getPoint());
                    if (i != hover) { hover = i; setToolTipText(i >= 0 ? TIPS[i] : null); repaint(); }
                }
                public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
            };
            addMouseListener(m); addMouseMotionListener(m);
        }

        void onSelect(Listener l) { listener = l; }
        void select(int i) { selected = i; repaint(); }

        private int at(Point p) { for (int i = 0; i < rects.length; i++) if (rects[i] != null && rects[i].contains(p)) return i; return -1; }

        protected void paintComponent(Graphics gr) {
            Graphics2D g = (Graphics2D) gr.create(); Ui.aa(g);
            int w = getWidth(), h = getHeight();
            g.setColor(Ui.PANEL); g.fillRect(0, 0, w, h);
            g.setColor(Ui.LINE); g.fillRect(0, h - 1, w, 1);
            // Logo
            g.setColor(Ui.ACCENT); g.fill(new RoundRectangle2D.Float(14, 9, 34, 34, 10, 10));
            Ui.drawPiece(g, PieceType.KNIGHT, Side.WHITE, 16, 11, 30, false);
            g.setFont(Ui.font(Font.BOLD, 17)); g.setColor(Ui.TEXT);
            g.drawString("BlueJ Chess", 58, 32);
            int x = 58 + g.getFontMetrics().stringWidth("BlueJ Chess") + 28;
            g.setFont(Ui.font(Font.BOLD, 14));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < NAMES.length; i++) {
                int tw = fm.stringWidth(NAMES[i]) + 52;
                rects[i] = new Rectangle(x, 8, tw, h - 16);
                if (i == selected) { g.setColor(Ui.ACCENT_DARK); g.fill(new RoundRectangle2D.Float(x, 8, tw, h - 16, 12, 12)); }
                else if (i == hover) { g.setColor(Ui.CARD2); g.fill(new RoundRectangle2D.Float(x, 8, tw, h - 16, 12, 12)); }
                Color fg = i == selected ? Color.WHITE : Ui.MUTED;
                icon(g, i, x + 14, h / 2 - 9, fg);
                g.setColor(fg);
                g.drawString(NAMES[i], x + 38, h / 2 + (fm.getAscent() - fm.getDescent()) / 2);
                x += tw + 6;
            }
            if (status != null && !status.isEmpty()) {
                g.setFont(Ui.font(Font.PLAIN, 12)); g.setColor(Ui.FAINT);
                int sw = g.getFontMetrics().stringWidth(status);
                if (w - sw - 18 > x + 10) g.drawString(status, w - sw - 18, h / 2 + 4);
            }
            g.dispose();
        }

        private static void icon(Graphics2D g0, int i, int x, int y, Color c) {
            Graphics2D g = (Graphics2D) g0.create(); Ui.aa(g);
            g.translate(x, y); g.setColor(c);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (i) {
                case 0: { // Brett
                    for (int r = 0; r < 3; r++) for (int q = 0; q < 3; q++) if (((r + q) & 1) == 0) g.fillRect(q * 6, r * 6, 6, 6);
                    g.drawRect(0, 0, 18, 18);
                    break;
                }
                case 1: { // Verlauf mit Lupe
                    Path2D p = new Path2D.Float(); p.moveTo(0, 15); p.lineTo(5, 9); p.lineTo(9, 12); p.lineTo(15, 3);
                    g.draw(p);
                    g.draw(new Ellipse2D.Float(9, 8, 7, 7)); g.draw(new Line2D.Float(15, 14, 18, 17));
                    break;
                }
                case 2: { // Buch
                    g.draw(new RoundRectangle2D.Float(1, 2, 16, 14, 3, 3)); g.draw(new Line2D.Float(9, 2, 9, 16));
                    break;
                }
                default: { // Puzzleteil
                    Area a = new Area(new RoundRectangle2D.Float(1, 5, 13, 12, 3, 3));
                    a.add(new Area(new Ellipse2D.Float(5, 0, 6, 6)));
                    a.add(new Area(new Ellipse2D.Float(12, 8, 6, 6)));
                    g.fill(a);
                }
            }
            g.dispose();
        }
    }

    // ====================================================================== Fortschrittsbalken

    static final class Progress extends JComponent {
        private double value;
        Progress() { setPreferredSize(new Dimension(300, 10)); setMaximumSize(new Dimension(2000, 10)); }
        void set(double v) { value = Math.max(0, Math.min(1, v)); repaint(); }
        protected void paintComponent(Graphics gr) {
            Graphics2D g = (Graphics2D) gr.create(); Ui.aa(g);
            int w = getWidth(), h = getHeight();
            g.setColor(Ui.CARD2); g.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));
            g.setColor(Ui.ACCENT); g.fill(new RoundRectangle2D.Float(0, 0, Math.max(h, (float) (w * value)), h, h, h));
            g.dispose();
        }
    }

    // ====================================================================== Hilfen

    static Ui.FlatButton button(String text, Ui.Glyph glyph, Ui.Kind kind, String tip, ActionListener l) {
        Ui.FlatButton b = new Ui.FlatButton(text, glyph, kind, tip);
        if (l != null) b.addActionListener(l);
        return b;
    }

    /** Zeile mit gleich breiten Knoepfen. */
    static JPanel row(JComponent... items) {
        JPanel p = new JPanel(new GridLayout(1, items.length, 6, 0)); p.setOpaque(false);
        for (JComponent c : items) p.add(c);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(2000, 40));
        return p;
    }

    /** Karte mit vertikalem Inhalt. */
    static Ui.Card column(Color fill, int pad) {
        Ui.Card c = new Ui.Card(null, fill);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(BorderFactory.createEmptyBorder(pad, pad + 2, pad, pad + 2));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    static JLabel left(JLabel l) { l.setAlignmentX(Component.LEFT_ALIGNMENT); return l; }

    /** Wraps a component so BoxLayout gives it the full width. */
    static <T extends JComponent> T full(T c, int height) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(2000, height));
        return c;
    }

    /** Zugfolge (UCI) als SAN mit Zugnummern. */
    static String pvSan(GameState position, String pv, int max) {
        if (pv == null || pv.trim().isEmpty()) return "";
        GameState s = position.copy();
        StringBuilder out = new StringBuilder();
        int count = 0;
        for (String uci : pv.trim().split("\\s+")) {
            if (count >= max) { out.append(" ..."); break; }
            Move m = Move.fromUci(uci, s);
            if (m == null) break;
            if (s.getTurn() == Side.WHITE) out.append(s.getFullmoveNumber()).append(". ");
            else if (count == 0) out.append(s.getFullmoveNumber()).append("... ");
            out.append(San.format(s, m)).append(' ');
            s.makeMove(m);
            count++;
        }
        return out.toString().trim();
    }

    /** Einfacher Einzel-Thread fuer Engine-Auftraege (Ergebnis wird auf dem EDT verarbeitet). */
    static final java.util.concurrent.ThreadFactory DAEMON = r -> { Thread t = new Thread(r, "analyse"); t.setDaemon(true); return t; };
}
