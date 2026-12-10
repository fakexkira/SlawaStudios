import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;

/** "Neue Partie": Farbe, Staerke, Stil, Gegner, Bedenkzeit und KI-Tempo mit grossen Kacheln waehlen. */
final class NewGameDialog extends JDialog {
    /** Eine anklickbare Kachel; Kacheln einer Gruppe schliessen sich gegenseitig aus. */
    static final class Tile extends JComponent {
        final String title, subtitle;
        final Object value;
        boolean selected, hover;
        PieceType piece; Side pieceSide; boolean mixed; Ui.Glyph glyph;
        int prefWidth = 110;
        private final java.util.List<Tile> group;
        private Runnable onSelect;

        Tile(String title, String subtitle, Object value, java.util.List<Tile> group) {
            this.title = title; this.subtitle = subtitle; this.value = value; this.group = group;
            group.add(this);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mousePressed(MouseEvent e) { select(); }
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        void onSelect(Runnable r) { onSelect = r; }

        void select() {
            for (Tile t : group) { t.selected = t == this; t.repaint(); }
            if (onSelect != null) onSelect.run();
        }

        public Dimension getPreferredSize() {
            boolean big = piece != null || mixed || glyph != null;
            return new Dimension(prefWidth, big ? 96 : subtitle == null ? 42 : 62);
        }

        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create(); Ui.aa(g);
            int w = getWidth(), h = getHeight();
            g.setColor(selected ? new Color(0x3d5a26) : hover ? new Color(0x45423e) : Ui.CARD2);
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));
            if (selected) { g.setColor(Ui.ACCENT); g.setStroke(new BasicStroke(2f)); g.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 12, 12)); }
            int textY;
            if (piece != null || mixed || glyph != null) {
                int s = 44;
                if (mixed) {
                    Shape clip = g.getClip();
                    g.setClip(new Rectangle2D.Float(0, 0, w / 2f, h));
                    Ui.drawPiece(g, PieceType.KING, Side.WHITE, (w - s) / 2.0, 8, s, true);
                    g.setClip(new Rectangle2D.Float(w / 2f, 0, w / 2f, h));
                    Ui.drawPiece(g, PieceType.KING, Side.BLACK, (w - s) / 2.0, 8, s, true);
                    g.setClip(clip);
                } else if (piece != null) Ui.drawPiece(g, piece, pieceSide, (w - s) / 2.0, 8, s, true);
                else glyph.paint(g, (w - 34) / 2, 14, 34, Ui.TEXT);
                textY = h - 14;
            } else textY = subtitle == null ? h / 2 + 5 : 25;
            g.setFont(Ui.font(Font.BOLD, 14)); g.setColor(Ui.TEXT);
            FontMetrics fm = g.getFontMetrics();
            for (float size = 13; fm.stringWidth(title) > w - 10 && size >= 10; size -= 1) {
                g.setFont(Ui.font(Font.BOLD, size)); fm = g.getFontMetrics();
            }
            g.drawString(title, (w - fm.stringWidth(title)) / 2, textY);
            if (subtitle != null && piece == null && !mixed && glyph == null) {
                g.setFont(Ui.font(Font.PLAIN, 11)); g.setColor(Ui.MUTED);
                fm = g.getFontMetrics();
                String sub = subtitle;
                while (fm.stringWidth(sub) > w - 12 && sub.length() > 4) sub = sub.substring(0, sub.length() - 2);
                if (!sub.equals(subtitle)) sub = sub.trim() + "...";
                g.drawString(sub, (w - fm.stringWidth(sub)) / 2, textY + 19);
            }
            g.dispose();
        }
    }

    private final Settings settings;
    private boolean accepted;
    private Side chosenSide;
    private final java.util.List<Tile> colors = new java.util.ArrayList<Tile>(), styles = new java.util.ArrayList<Tile>(),
            opponents = new java.util.ArrayList<Tile>(), times = new java.util.ArrayList<Tile>();
    private final JSlider strength = new JSlider(0, Difficulty.values().length - 2);
    private final JLabel strengthLabel = Ui.label("", Font.BOLD, 16, Ui.TEXT);
    private final JComboBox<String> tempo = new JComboBox<String>(Settings.TEMPO_NAMES);
    private final JCheckBox coach = new JCheckBox("<html>Mit Coach spielen<br><span style='font-weight:normal;color:#a9a69f'>erklaert deine Zuege und warnt vor Drohungen</span></html>");

    static final int[][] TIME_CONTROLS = {{0, 0}, {1, 0}, {2, 1}, {3, 0}, {3, 2}, {5, 0}, {5, 3}, {10, 0}, {10, 5}, {15, 10}, {30, 0}, {60, 30}};

    NewGameDialog(Frame owner, Settings settings, Side currentHumanSide) {
        super(owner, "Neue Partie", true);
        this.settings = settings;
        JPanel root = new JPanel();
        root.setBackground(Ui.PANEL);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        root.add(heading("Neue Partie", 22));
        root.add(Box.createVerticalStrut(6));
        JPanel left = column(470), right = column(400);
        JPanel cols = new JPanel(); cols.setOpaque(false);
        cols.setLayout(new BoxLayout(cols, BoxLayout.X_AXIS));
        cols.add(left); cols.add(Box.createHorizontalStrut(26)); cols.add(right);
        cols.setAlignmentX(Component.LEFT_ALIGNMENT);
        root.add(cols);
        JPanel col = left;

        col.add(section("Deine Farbe"));
        JPanel colorRow = row(3);
        Tile w = new Tile("Weiss", null, Side.WHITE, colors); w.piece = PieceType.KING; w.pieceSide = Side.WHITE;
        Tile r = new Tile("Zufall", null, null, colors); r.mixed = true;
        Tile b = new Tile("Schwarz", null, Side.BLACK, colors); b.piece = PieceType.KING; b.pieceSide = Side.BLACK;
        colorRow.add(w); colorRow.add(r); colorRow.add(b);
        (currentHumanSide == Side.BLACK ? b : w).select();
        col.add(colorRow);

        col.add(section("Staerke der KI"));
        JPanel strengthPanel = new JPanel(new BorderLayout(12, 0)); strengthPanel.setOpaque(false);
        strength.setOpaque(false);
        strength.setSnapToTicks(true); strength.setMajorTickSpacing(1); strength.setPaintTicks(true);
        int idx = settings.difficulty == Difficulty.CUSTOM ? Difficulty.MAXIMUM.ordinal() : settings.difficulty.ordinal();
        strength.setValue(idx);
        strength.addChangeListener(e -> updateStrengthLabel());
        strengthPanel.add(strength, BorderLayout.CENTER);
        strengthLabel.setPreferredSize(new Dimension(230, 30));
        strengthPanel.add(strengthLabel, BorderLayout.EAST);
        strengthPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        strengthPanel.setMaximumSize(new Dimension(1000, 46));
        col.add(strengthPanel);
        updateStrengthLabel();

        col.add(section("Spielstil"));
        JPanel styleGrid = new JPanel(new GridLayout(2, 5, 7, 7)); styleGrid.setOpaque(false);
        styleGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        final JLabel styleInfo = Ui.label("", Font.PLAIN, 12, Ui.MUTED);
        styleInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        styleInfo.setBorder(BorderFactory.createEmptyBorder(9, 2, 0, 0));
        for (final PlayStyle ps : PlayStyle.values()) {
            Tile t = new Tile(ps.shortName, ps.persona, ps, styles);
            t.prefWidth = 86;
            t.setToolTipText("<html><body style='width:300px'><b>" + ps.label + "</b><br>" + ps.description + "</body></html>");
            t.onSelect(() -> styleInfo.setText(styleText(ps)));
            if (ps == settings.style) { t.selected = true; styleInfo.setText(styleText(ps)); }
            styleGrid.add(t);
        }
        col.add(styleGrid);
        col.add(styleInfo);

        col = right;
        col.add(section("Gegner"));
        JPanel oppRow = row(2);
        Tile human = new Tile("Mensch", "Druck, Opfer, seltene Gambits", OpponentType.HUMAN, opponents);
        Tile engine = new Tile("Engine / Bot", "Nur beste Zuege, korrekte Eroeffnungen", OpponentType.ENGINE, opponents);
        (settings.opponent == OpponentType.ENGINE ? engine : human).selected = true;
        oppRow.add(human); oppRow.add(engine);
        col.add(oppRow);

        col.add(section("Bedenkzeit"));
        JPanel timeGrid = new JPanel(new GridLayout(3, 4, 8, 8)); timeGrid.setOpaque(false);
        String[] cat = {"", "Bullet", "Bullet", "Blitz", "Blitz", "Blitz", "Blitz", "Schnell", "Schnell", "Schnell", "Klassisch", "Klassisch"};
        boolean any = false;
        for (int i = 0; i < TIME_CONTROLS.length; i++) {
            int[] tc = TIME_CONTROLS[i];
            Tile t = new Tile(tc[0] == 0 ? "Ohne Uhr" : tc[0] + " + " + tc[1], tc[0] == 0 ? "unbegrenzt" : cat[i], tc, times);
            if (tc[0] == settings.clockMinutes && tc[1] == settings.incrementSeconds) { t.selected = true; any = true; }
            timeGrid.add(t);
        }
        if (!any) {
            int[] own = {settings.clockMinutes, settings.incrementSeconds};
            times.get(7).selected = false;
            Tile t = new Tile(own[0] + " + " + own[1], "eigene", own, times); t.selected = true;
            timeGrid.setLayout(new GridLayout(4, 4, 8, 8)); timeGrid.add(t);
        }
        timeGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(timeGrid);

        col.add(section("KI-Tempo (bei voller Staerke)"));
        tempo.setSelectedIndex(Math.max(0, Math.min(Settings.TEMPO_NAMES.length - 1, settings.tempo)));
        tempo.setAlignmentX(Component.LEFT_ALIGNMENT);
        tempo.setMaximumSize(new Dimension(1000, 32));
        col.add(tempo);
        col.add(Box.createVerticalStrut(10));
        coach.setSelected(settings.coach);
        coach.setOpaque(false); coach.setForeground(Ui.TEXT); coach.setFont(Ui.font(Font.BOLD, 13));
        coach.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(coach);

        root.add(Box.createVerticalStrut(20));
        JPanel buttons = new JPanel(new BorderLayout(10, 0)); buttons.setOpaque(false);
        Ui.FlatButton cancel = new Ui.FlatButton("Abbrechen", null, Ui.Kind.NORMAL, null);
        cancel.setPreferredSize(new Dimension(130, 46));
        Ui.FlatButton play = new Ui.FlatButton("Spielen", Ui.Glyph.PLAY, Ui.Kind.PRIMARY, "Partie starten (Enter)");
        cancel.addActionListener(e -> dispose());
        play.addActionListener(e -> accept());
        buttons.add(cancel, BorderLayout.WEST); buttons.add(play, BorderLayout.CENTER);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(1000, 48));
        root.add(buttons);

        getRootPane().registerKeyboardAction(e -> accept(), KeyStroke.getKeyStroke("ENTER"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setContentPane(root);
        pack();
        setSize(Math.max(900, getWidth()), getHeight());
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void updateStrengthLabel() {
        Difficulty d = Difficulty.values()[strength.getValue()];
        String[] sp = d.label.split(" - ", 2);
        strengthLabel.setText("<html>" + sp[0] + (sp.length > 1 ? "<br><span style='font-size:9px;font-weight:normal;color:#a9a69f'>" + sp[1] + "</span>" : "") + "</html>");
    }

    private static String styleText(PlayStyle ps) {
        return "<html><body style='width:370px'><b style='color:#eeeeea'>" + ps.label.split(" - ")[0]
                + (ps.persona.isEmpty() || ps.classic() || ps.book != PlayStyle.Book.THEORY || ps == PlayStyle.OPENING_EXPERT ? "" : " (wie " + ps.persona + ")") + ":</b> " + ps.description + "</body></html>";
    }

    private static JPanel column(int width) {
        JPanel p = new JPanel(); p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setAlignmentY(Component.TOP_ALIGNMENT);
        p.setPreferredSize(null);
        p.setMaximumSize(new Dimension(width, 2000));
        p.setMinimumSize(new Dimension(width, 10));
        return p;
    }

    private static JComponent heading(String text, float size) {
        JLabel l = Ui.label(text, Font.BOLD, size, Ui.TEXT); l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }

    private static JComponent section(String text) {
        JLabel l = Ui.label(text.toUpperCase(), Font.BOLD, 11, Ui.MUTED);
        l.setBorder(BorderFactory.createEmptyBorder(14, 2, 7, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JPanel row(int n) {
        JPanel p = new JPanel(new GridLayout(1, n, 8, 0)); p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT); return p;
    }

    private static Object selected(java.util.List<Tile> group) {
        for (Tile t : group) if (t.selected) return t.value;
        return null;
    }

    private void accept() {
        Object color = null; boolean randomColor = true;
        for (Tile t : colors) if (t.selected) { color = t.value; randomColor = t.value == null; }
        chosenSide = randomColor ? (Math.random() < 0.5 ? Side.WHITE : Side.BLACK) : (Side) color;
        settings.difficulty = Difficulty.values()[strength.getValue()];
        Object st = selected(styles); if (st != null) settings.style = (PlayStyle) st;
        Object op = selected(opponents); if (op != null) settings.opponent = (OpponentType) op;
        Object tc = selected(times);
        if (tc != null) { settings.clockMinutes = ((int[]) tc)[0]; settings.incrementSeconds = ((int[]) tc)[1]; }
        settings.tempo = tempo.getSelectedIndex();
        settings.coach = coach.isSelected();
        settings.twoPlayers = false;
        accepted = true;
        dispose();
    }

    boolean accepted() { return accepted; }
    Side humanSide() { return chosenSide; }
}
