import javax.swing.*;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;
import java.awt.*;
import java.awt.geom.*;

/** Gemeinsames Aussehen: dunkles Farbschema, Schriften, flache Knoepfe, Vektor-Symbole, Figuren. */
final class Ui {
    private Ui() {}

    static final Color BG = new Color(0x1d1c1a), PANEL = new Color(0x262421), CARD = new Color(0x2f2d2a),
            CARD2 = new Color(0x3a3834), LINE = new Color(0x4a4742), TEXT = new Color(0xefeeea),
            MUTED = new Color(0xa9a69f), FAINT = new Color(0x77746e), ACCENT = new Color(0x81b64c),
            ACCENT_HOVER = new Color(0x95c75f), ACCENT_DARK = new Color(0x4f7a2c), DANGER = new Color(0xe0574f),
            GOLD = new Color(0xf2c55c), BLUE = new Color(0x5ea2e0);

    private static String family;

    static String family() {
        if (family != null) return family;
        java.util.Set<String> available = new java.util.HashSet<String>(java.util.Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[]{"Segoe UI", "Inter", "Noto Sans", "Ubuntu", "DejaVu Sans", "Helvetica Neue", "Arial"})
            if (available.contains(f)) return family = f;
        return family = "SansSerif";
    }

    static Font font(int style, float size) { return new Font(family(), style, Math.round(size)); }

    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    // ====================================================================== Look and Feel

    /** Dunkles Metal-Thema, damit auch Menues, Dialoge und Einstellungen zum Fenster passen. */
    static void install() {
        try {
            MetalLookAndFeel.setCurrentTheme(new DefaultMetalTheme() {
                public String getName() { return "BlueJ Chess Dark"; }
                protected ColorUIResource getPrimary1() { return new ColorUIResource(ACCENT_DARK); }
                protected ColorUIResource getPrimary2() { return new ColorUIResource(ACCENT); }
                protected ColorUIResource getPrimary3() { return new ColorUIResource(new Color(0x45652a)); }
                protected ColorUIResource getSecondary1() { return new ColorUIResource(new Color(0x5f5b55)); }
                protected ColorUIResource getSecondary2() { return new ColorUIResource(LINE); }
                protected ColorUIResource getSecondary3() { return new ColorUIResource(PANEL); }
                protected ColorUIResource getBlack() { return new ColorUIResource(TEXT); }
                protected ColorUIResource getWhite() { return new ColorUIResource(new Color(0x1a1917)); }
                public ColorUIResource getMenuSelectedBackground() { return new ColorUIResource(ACCENT_DARK); }
                public ColorUIResource getMenuSelectedForeground() { return new ColorUIResource(Color.WHITE); }
                public ColorUIResource getSystemTextColor() { return new ColorUIResource(TEXT); }
                public ColorUIResource getInactiveSystemTextColor() { return new ColorUIResource(FAINT); }
                public ColorUIResource getControlDisabled() { return new ColorUIResource(LINE); }
                public ColorUIResource getAcceleratorForeground() { return new ColorUIResource(MUTED); }
                public ColorUIResource getAcceleratorSelectedForeground() { return new ColorUIResource(Color.WHITE); }
                public javax.swing.plaf.FontUIResource getControlTextFont() { return new javax.swing.plaf.FontUIResource(font(Font.PLAIN, 13)); }
                public javax.swing.plaf.FontUIResource getMenuTextFont() { return new javax.swing.plaf.FontUIResource(font(Font.PLAIN, 13)); }
                public javax.swing.plaf.FontUIResource getUserTextFont() { return new javax.swing.plaf.FontUIResource(font(Font.PLAIN, 13)); }
                public javax.swing.plaf.FontUIResource getSystemTextFont() { return new javax.swing.plaf.FontUIResource(font(Font.PLAIN, 13)); }
                public javax.swing.plaf.FontUIResource getWindowTitleFont() { return new javax.swing.plaf.FontUIResource(font(Font.BOLD, 13)); }
                public javax.swing.plaf.FontUIResource getSubTextFont() { return new javax.swing.plaf.FontUIResource(font(Font.PLAIN, 11)); }
            });
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception ignored) {}
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        UIManager.put("ToolTip.background", CARD2);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 8, 5, 8));
        UIManager.put("MenuBar.border", BorderFactory.createMatteBorder(0, 0, 1, 0, LINE));
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(LINE));
        UIManager.put("TabbedPane.selected", CARD);
        UIManager.put("TabbedPane.contentAreaColor", PANEL);
        UIManager.put("OptionPane.background", PANEL);
        UIManager.put("Panel.background", PANEL);
        UIManager.put("Button.select", CARD2);
        UIManager.put("ScrollBar.width", 10);
    }

    /** Schlanke dunkle Bildlaufleiste. */
    static JScrollPane scroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(CARD);
        sp.getVerticalScrollBar().setUnitIncrement(28);
        sp.getVerticalScrollBar().setUI(new BasicScrollBarUI() {
            protected void configureScrollBarColors() { thumbColor = LINE; trackColor = CARD; }
            protected JButton createDecreaseButton(int o) { return zero(); }
            protected JButton createIncreaseButton(int o) { return zero(); }
            private JButton zero() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); return b; }
            protected void paintTrack(Graphics g, JComponent c, Rectangle r) { g.setColor(CARD); g.fillRect(r.x, r.y, r.width, r.height); }
            protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
                g2.setColor(isThumbRollover() ? new Color(0x66625c) : LINE);
                g2.fill(new RoundRectangle2D.Float(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8));
                g2.dispose();
            }
        });
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return sp;
    }

    static JLabel label(String text, int style, float size, Color color) {
        JLabel l = new JLabel(text); l.setFont(font(style, size)); l.setForeground(color); return l;
    }

    // ====================================================================== Karte (abgerundetes Panel)

    static class Card extends JPanel {
        private final Color fill;
        Card(LayoutManager layout, Color fill) { super(layout); this.fill = fill; setOpaque(false); }
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create(); aa(g);
            g.setColor(fill); g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
            g.dispose();
        }
    }

    // ====================================================================== Flache Knoepfe

    enum Kind { NORMAL, PRIMARY, DANGER, GHOST }

    static final class FlatButton extends JButton {
        private final Kind kind;
        private final Glyph glyph;

        FlatButton(String text, Glyph glyph, Kind kind, String tooltip) {
            super(text);
            this.kind = kind; this.glyph = glyph;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setFocusable(false);
            setRolloverEnabled(true); setOpaque(false);
            setFont(font(Font.BOLD, kind == Kind.PRIMARY ? 15 : 13));
            setForeground(kind == Kind.PRIMARY ? Color.WHITE : TEXT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (tooltip != null) setToolTipText(tooltip);
            setPreferredSize(new Dimension(Math.max(44, text.isEmpty() ? 44 : 60), kind == Kind.PRIMARY ? 46 : 38));
        }

        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create(); aa(g);
            ButtonModel m = getModel();
            Color base;
            switch (kind) {
                case PRIMARY: base = m.isPressed() ? ACCENT_DARK : m.isRollover() ? ACCENT_HOVER : ACCENT; break;
                case DANGER: base = m.isPressed() ? new Color(0x8e3833) : m.isRollover() ? new Color(0x6b3532) : CARD2; break;
                case GHOST: base = m.isPressed() ? CARD2 : m.isRollover() ? CARD : new Color(0, 0, 0, 0); break;
                default: base = m.isPressed() ? new Color(0x2a2825) : m.isRollover() ? new Color(0x4a4742) : CARD2;
            }
            if (!isEnabled()) base = new Color(0x2c2a27);
            int w = getWidth(), h = getHeight();
            if (kind == Kind.PRIMARY) { g.setColor(ACCENT_DARK); g.fill(new RoundRectangle2D.Float(0, 3, w, h - 3, 12, 12)); }
            g.setColor(base); g.fill(new RoundRectangle2D.Float(0, 0, w, kind == Kind.PRIMARY ? h - 4 : h, 12, 12));
            Color fg = !isEnabled() ? FAINT : getForeground();
            String text = getText();
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int iconSize = glyph == null ? 0 : (text.isEmpty() ? 20 : 17);
            int gap = glyph != null && !text.isEmpty() ? 7 : 0;
            int total = iconSize + gap + fm.stringWidth(text);
            int x = (w - total) / 2, cy = (kind == Kind.PRIMARY ? h - 4 : h) / 2;
            if (glyph != null) glyph.paint(g, x, cy - iconSize / 2, iconSize, fg);
            g.setColor(fg);
            g.drawString(text, x + iconSize + gap, cy + (fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    // ====================================================================== Vektor-Symbole

    enum Glyph {
        FIRST, PREV, NEXT, LAST, UNDO, REDO, FLIP, HINT, FLAG, HALF, PLUS, GEAR, ROBOT, PERSON, MENU, PLAY, CHECK, CROSS;

        void paint(Graphics2D g0, int x, int y, int s, Color color) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            g.translate(x, y);
            g.setColor(color);
            float u = s / 20f;
            g.setStroke(new BasicStroke(2.0f * u, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (this) {
                case FIRST: g.fill(tri(15 * u, 4 * u, 15 * u, 16 * u, 6 * u, 10 * u)); g.fill(new RoundRectangle2D.Float(3 * u, 4 * u, 2.4f * u, 12 * u, u, u)); break;
                case PREV: g.fill(tri(14 * u, 4 * u, 14 * u, 16 * u, 5 * u, 10 * u)); break;
                case NEXT: g.fill(tri(6 * u, 4 * u, 6 * u, 16 * u, 15 * u, 10 * u)); break;
                case LAST: g.fill(tri(5 * u, 4 * u, 5 * u, 16 * u, 14 * u, 10 * u)); g.fill(new RoundRectangle2D.Float(14.6f * u, 4 * u, 2.4f * u, 12 * u, u, u)); break;
                case UNDO: case REDO: {
                    if (this == REDO) { g.translate(s, 0); g.scale(-1, 1); }
                    g.draw(new Arc2D.Float(4 * u, 5 * u, 12 * u, 11 * u, 90, -235, Arc2D.OPEN));
                    g.fill(tri(2 * u, 6 * u, 9 * u, 2 * u, 9 * u, 10.5f * u));
                    break;
                }
                case FLIP:
                    g.draw(new Line2D.Float(7 * u, 4 * u, 7 * u, 16 * u)); g.fill(tri(3 * u, 8 * u, 11 * u, 8 * u, 7 * u, 3 * u));
                    g.draw(new Line2D.Float(13 * u, 4 * u, 13 * u, 16 * u)); g.fill(tri(9 * u, 12 * u, 17 * u, 12 * u, 13 * u, 17 * u));
                    break;
                case HINT:
                    g.draw(new Ellipse2D.Float(5 * u, 2 * u, 10 * u, 10 * u));
                    g.draw(new Line2D.Float(8 * u, 12 * u, 8 * u, 14.5f * u)); g.draw(new Line2D.Float(12 * u, 12 * u, 12 * u, 14.5f * u));
                    g.draw(new Line2D.Float(7.5f * u, 15 * u, 12.5f * u, 15 * u)); g.draw(new Line2D.Float(8.5f * u, 18 * u, 11.5f * u, 18 * u));
                    break;
                case FLAG: {
                    g.draw(new Line2D.Float(5 * u, 3 * u, 5 * u, 18 * u));
                    Path2D f = new Path2D.Float(); f.moveTo(5 * u, 3.5f * u); f.lineTo(16 * u, 3.5f * u); f.lineTo(13 * u, 7.5f * u);
                    f.lineTo(16 * u, 11.5f * u); f.lineTo(5 * u, 11.5f * u); f.closePath(); g.fill(f);
                    break;
                }
                case HALF: {
                    g.setFont(font(Font.BOLD, 15 * u)); FontMetrics fm = g.getFontMetrics();
                    g.drawString("½", (s - fm.stringWidth("½")) / 2f, s / 2f + (fm.getAscent() - fm.getDescent()) / 2f);
                    break;
                }
                case PLUS: g.draw(new Line2D.Float(10 * u, 4 * u, 10 * u, 16 * u)); g.draw(new Line2D.Float(4 * u, 10 * u, 16 * u, 10 * u)); break;
                case GEAR: {
                    Area a = new Area(new Ellipse2D.Float(4 * u, 4 * u, 12 * u, 12 * u));
                    for (int i = 0; i < 8; i++) {
                        Shape tooth = new RoundRectangle2D.Float(8.6f * u, 1.5f * u, 2.8f * u, 4 * u, u, u);
                        a.add(new Area(AffineTransform.getRotateInstance(Math.PI / 4 * i, 10 * u, 10 * u).createTransformedShape(tooth)));
                    }
                    a.subtract(new Area(new Ellipse2D.Float(7.3f * u, 7.3f * u, 5.4f * u, 5.4f * u)));
                    g.fill(a);
                    break;
                }
                case ROBOT: {
                    Area a = new Area(new RoundRectangle2D.Float(3 * u, 6 * u, 14 * u, 11 * u, 4 * u, 4 * u));
                    a.subtract(new Area(new Ellipse2D.Float(6 * u, 9.5f * u, 3 * u, 3 * u)));
                    a.subtract(new Area(new Ellipse2D.Float(11 * u, 9.5f * u, 3 * u, 3 * u)));
                    a.subtract(new Area(new Rectangle2D.Float(7.5f * u, 14 * u, 5 * u, 1.2f * u)));
                    g.fill(a);
                    g.draw(new Line2D.Float(10 * u, 6 * u, 10 * u, 3.5f * u)); g.fill(new Ellipse2D.Float(8.6f * u, 1.4f * u, 2.8f * u, 2.8f * u));
                    break;
                }
                case PERSON:
                    g.fill(new Ellipse2D.Float(6.5f * u, 2.5f * u, 7 * u, 7 * u));
                    g.fill(new Arc2D.Float(3 * u, 10.5f * u, 14 * u, 14 * u, 0, 180, Arc2D.CHORD));
                    break;
                case MENU:
                    for (int i = 0; i < 3; i++) g.fill(new Ellipse2D.Float(3 * u + i * 6 * u, 8.5f * u, 3 * u, 3 * u));
                    break;
                case PLAY: g.fill(tri(6 * u, 3 * u, 6 * u, 17 * u, 17 * u, 10 * u)); break;
                case CHECK: { Path2D p = new Path2D.Float(); p.moveTo(4 * u, 10.5f * u); p.lineTo(8.5f * u, 15 * u); p.lineTo(16 * u, 5.5f * u); g.draw(p); break; }
                case CROSS: g.draw(new Line2D.Float(5 * u, 5 * u, 15 * u, 15 * u)); g.draw(new Line2D.Float(15 * u, 5 * u, 5 * u, 15 * u)); break;
                default: break;
            }
            g.dispose();
        }

        private static Shape tri(float x1, float y1, float x2, float y2, float x3, float y3) {
            Path2D p = new Path2D.Float(); p.moveTo(x1, y1); p.lineTo(x2, y2); p.lineTo(x3, y3); p.closePath(); return p;
        }

        Icon icon(final int size, final Color color) {
            return new Icon() {
                public void paintIcon(Component c, Graphics g, int x, int y) { paint((Graphics2D) g, x, y, size, color); }
                public int getIconWidth() { return size; }
                public int getIconHeight() { return size; }
            };
        }
    }

    // ====================================================================== Figuren

    private static String pieceFamily;
    private static final java.util.Map<String, Shape> shapeCache = new java.util.HashMap<String, Shape>();

    private static String pieceFamily() {
        if (pieceFamily != null) return pieceFamily;
        String[] preferred = {"Segoe UI Symbol", "DejaVu Sans", "Noto Sans Symbols2", "Noto Sans Symbols", "Arial Unicode MS", "FreeSerif", "SansSerif"};
        java.util.Set<String> available = new java.util.HashSet<String>(java.util.Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : preferred)
            if (available.contains(f) && new Font(f, Font.PLAIN, 20).canDisplay('♚')) return pieceFamily = f;
        return pieceFamily = "SansSerif";
    }

    /** Umriss der (gefuellten) Figur, auf ein Quadrat der Groesse size zentriert, zwischengespeichert. */
    static Shape pieceShape(PieceType type, int size) {
        String key = type.name() + size;
        Shape cached = shapeCache.get(key);
        if (cached != null) return cached;
        if (shapeCache.size() > 400) shapeCache.clear();
        Font f = new Font(pieceFamily(), Font.PLAIN, Math.max(8, (int) (size * 0.80)));
        String symbol = new Piece(type, Side.BLACK).symbol();
        java.awt.font.FontRenderContext frc = new java.awt.font.FontRenderContext(null, true, true);
        java.awt.font.GlyphVector gv = f.createGlyphVector(frc, symbol);
        Rectangle2D b = gv.getVisualBounds();
        float px = (float) ((size - b.getWidth()) / 2 - b.getX());
        float py = (float) ((size - b.getHeight()) / 2 - b.getY() + size * 0.01);
        Shape shape = gv.getOutline(px, py);
        shapeCache.put(key, shape);
        return shape;
    }

    /** Figurensatz: 0 = Neo (plastisch), 1 = Klassisch (flach), 2 = Schrift (alt). Wird aus den Einstellungen gesetzt. */
    static volatile int pieceSet = 0;

    /** Zeichnet eine Figur im eingestellten Figurensatz. */
    static void drawPiece(Graphics2D g0, PieceType type, Side side, double x, double y, int size, boolean shadow) {
        PieceSprites.draw(g0, type, side, x, y, size, shadow, pieceSet);
    }

    /** Zeichnet die Figur direkt als Vektorgrafik (langsam; PieceSprites speichert das Ergebnis als Bild). */
    static void drawPieceDirect(Graphics2D g0, PieceType type, Side side, double x, double y, int size, boolean shadow, int pieceSet) {
        if (pieceSet == 0 || pieceSet == 1) {
            PieceArt.draw(g0, type, side, x, y, size, shadow, pieceSet == 0 ? PieceArt.Look.NEO : PieceArt.Look.CLASSIC);
            return;
        }
        drawFontPiece(g0, type, side, x, y, size, shadow);
    }

    /** Alter Figurensatz aus Schriftzeichen: weisse Fuellung mit dunklem Rand oder dunkle Fuellung. */
    static void drawFontPiece(Graphics2D g0, PieceType type, Side side, double x, double y, int size, boolean shadow) {
        Graphics2D g = (Graphics2D) g0.create(); aa(g);
        g.translate(x, y);
        Shape shape = pieceShape(type, size);
        if (shadow) {
            g.setColor(new Color(0, 0, 0, 55));
            g.fill(AffineTransform.getTranslateInstance(size * 0.02, size * 0.035).createTransformedShape(shape));
        }
        boolean white = side == Side.WHITE;
        if (white) {
            g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255), 0, size, new Color(222, 220, 212)));
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(70, 68, 64), 0, size, new Color(22, 21, 20)));
        }
        g.fill(shape);
        g.setStroke(new BasicStroke(Math.max(1.1f, size / 44f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(white ? new Color(30, 30, 28) : new Color(10, 10, 10));
        g.draw(shape);
        g.dispose();
    }
}
