import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;

/** Spielerleiste ueber/unter dem Brett: Avatar, Name, geschlagene Figuren, Uhr. */
final class PlayerBar extends JComponent {
    String name = "", subtitle = "";
    boolean bot, thinking, clockActive, lowTime, showClock = true;
    String clockText = "";
    java.util.List<Piece> captured = new java.util.ArrayList<Piece>();
    int advantage;           // Materialvorsprung in Bauern (nur > 0 wird angezeigt)
    private int dots;
    /** Sprechblase (freche Sprueche der KI, Stilwechsel bei "Automatisch"). */
    private String speech;
    private long speechUntil;
    static final long SPEECH_MS = 4500;

    PlayerBar() {
        setPreferredSize(new Dimension(600, 54));
        new Timer(380, e -> { if (thinking) { dots = (dots + 1) % 4; repaint(); } }).start();
        new Timer(60, e -> {
            if (speech == null) return;
            long left = speechUntil - System.currentTimeMillis();
            if (left <= 0) { speech = null; repaint(); }
            else if (left < 420) repaint();          // nur waehrend des Ausblendens neu zeichnen
        }).start();
    }

    /** Zeigt eine Sprechblase fuer ein paar Sekunden (laengere Texte etwas laenger). */
    void say(String text) {
        speech = text == null || text.isEmpty() ? null : text;
        speechUntil = System.currentTimeMillis() + SPEECH_MS + (text == null ? 0 : text.length() * 25L);
        repaint();
    }

    void clearSpeech() { speech = null; repaint(); }

    String speech() { return speech; }

    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create(); Ui.aa(g);
        int h = getHeight(), w = getWidth();
        int av = 40, ay = (h - av) / 2;
        // Avatar
        g.setColor(bot ? new Color(0x4b4944) : Ui.ACCENT_DARK);
        g.fill(new RoundRectangle2D.Float(0, ay, av, av, 10, 10));
        (bot ? Ui.Glyph.ROBOT : Ui.Glyph.PERSON).paint(g, 8, ay + 8, 24, bot ? new Color(0xd8d6d0) : Color.WHITE);
        // Name
        int tx = av + 12;
        g.setFont(Ui.font(Font.BOLD, 15)); g.setColor(Ui.TEXT);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(name, tx, ay + 15);
        int after = tx + fm.stringWidth(name) + 8;
        if (!subtitle.isEmpty()) {
            g.setFont(Ui.font(Font.PLAIN, 12)); g.setColor(Ui.MUTED);
            g.drawString(subtitle, after, ay + 15);
            after += g.getFontMetrics().stringWidth(subtitle) + 8;
        }
        if (thinking) {
            g.setColor(Ui.GOLD);
            for (int i = 0; i < 3; i++) {
                float alpha = i < dots ? 1f : 0.3f;
                g.setColor(new Color(Ui.GOLD.getRed(), Ui.GOLD.getGreen(), Ui.GOLD.getBlue(), (int) (255 * alpha)));
                g.fill(new Ellipse2D.Float(after + i * 9, ay + 8, 6, 6));
            }
        }
        // Geschlagene Figuren, nach Wert sortiert und gruppiert
        java.util.List<Piece> sorted = new java.util.ArrayList<Piece>(captured);
        sorted.sort((a, b) -> b.getType().centipawns() - a.getType().centipawns());
        int px = tx - 2, py = ay + 21, ps = 19;
        PieceType last = null;
        for (Piece p : sorted) {
            if (last != null) px += p.getType() == last ? 9 : 15;
            Ui.drawPiece(g, p.getType(), p.getSide(), px, py, ps, false);
            last = p.getType();
        }
        int contentEnd = Math.max(after + (thinking ? 30 : 0), sorted.isEmpty() ? tx : px + ps);
        if (advantage > 0) {
            g.setFont(Ui.font(Font.BOLD, 12)); g.setColor(Ui.MUTED);
            int ax = px + (sorted.isEmpty() ? 2 : ps + 4);
            g.drawString("+" + advantage, ax, py + 14);
            contentEnd = Math.max(contentEnd, ax + g.getFontMetrics().stringWidth("+" + advantage));
        }
        int clockLeft = w;
        if (showClock) {
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 24));
            clockLeft = w - Math.max(128, g.getFontMetrics().stringWidth(clockText) + 32);
        }
        if (speech != null) paintSpeech(g, contentEnd + 14, clockLeft - 12, h);
        // Uhr
        if (showClock) {
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 24));
            fm = g.getFontMetrics();
            int cw = Math.max(128, fm.stringWidth(clockText) + 32), ch = 42;
            int cx = w - cw, cy = (h - ch) / 2;
            Color bg = clockActive ? (lowTime ? new Color(0xc0392b) : new Color(0xeeeeea)) : Ui.CARD2;
            Color fg = clockActive ? (lowTime ? Color.WHITE : new Color(0x1d1c1a)) : (lowTime ? new Color(0xff8a80) : Ui.MUTED);
            g.setColor(bg); g.fill(new RoundRectangle2D.Float(cx, cy, cw, ch, 10, 10));
            if (clockActive) { g.setColor(fg); g.fill(new Ellipse2D.Float(cx + 10, cy + ch / 2f - 3, 6, 6)); }
            g.setColor(fg);
            g.drawString(clockText, cx + cw - 14 - fm.stringWidth(clockText), cy + (ch + fm.getAscent() - fm.getDescent()) / 2);
        }
        g.dispose();
    }

    /** Sprechblase mit kleiner Spitze nach links, blendet am Ende aus; lange Texte zweizeilig. */
    private void paintSpeech(Graphics2D g, int x0, int x1, int h) {
        int avail = x1 - x0 - 8;
        if (avail < 90) return;
        long left = speechUntil - System.currentTimeMillis();
        float alpha = left >= 400 ? 1f : Math.max(0f, left / 400f);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        int pad = 14;
        String[] lines = {speech};
        g2.setFont(Ui.font(Font.BOLD, 13));
        FontMetrics fm = g2.getFontMetrics();
        if (fm.stringWidth(speech) + 2 * pad > avail) {
            g2.setFont(Ui.font(Font.BOLD, 12));
            fm = g2.getFontMetrics();
            if (fm.stringWidth(speech) + 2 * pad > avail) lines = wrap(speech);
            for (int i = 0; i < lines.length; i++) lines[i] = ellipsize(lines[i], fm, avail - 2 * pad);
        }
        int textW = 0;
        for (String l : lines) textW = Math.max(textW, fm.stringWidth(l));
        int lineH = fm.getAscent() + 1;
        int bw = textW + 2 * pad, bh = lines.length == 1 ? 32 : Math.min(h - 4, 2 * lineH + 12);
        int bx = x0 + 8, by = (h - bh) / 2;
        Path2D tail = new Path2D.Float();
        tail.moveTo(bx + 1, by + bh / 2f - 6);
        tail.lineTo(bx - 8, by + bh / 2f);
        tail.lineTo(bx + 1, by + bh / 2f + 6);
        tail.closePath();
        g2.setColor(new Color(0xf3e7c4));
        g2.fill(new RoundRectangle2D.Float(bx, by, bw, bh, 16, 16));
        g2.fill(tail);
        g2.setColor(new Color(0xc9a64a));
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Float(bx, by, bw, bh, 16, 16));
        g2.setColor(new Color(0x2b2416));
        int ty = by + (bh - lines.length * lineH) / 2 + fm.getAscent();
        for (String l : lines) { g2.drawString(l, bx + pad, ty); ty += lineH; }
        g2.dispose();
    }

    /** Teilt den Text an einem Leerzeichen moeglichst in der Mitte. */
    private static String[] wrap(String text) {
        int mid = text.length() / 2, best = -1;
        for (int i = 0; i < text.length(); i++)
            if (text.charAt(i) == ' ' && (best < 0 || Math.abs(i - mid) < Math.abs(best - mid))) best = i;
        if (best < 0) return new String[]{text};
        return new String[]{text.substring(0, best).trim(), text.substring(best + 1).trim()};
    }

    private static String ellipsize(String text, FontMetrics fm, int width) {
        if (fm.stringWidth(text) <= width) return text;
        while (text.length() > 3 && fm.stringWidth(text + "...") > width) text = text.substring(0, text.length() - 1);
        return text.trim() + "...";
    }
}

/** Zugliste im Stil grosser Schachseiten: Nr. | Weiss | Schwarz, aktueller Zug hervorgehoben. */
final class MoveListPanel extends JComponent implements Scrollable {
    interface Listener { void select(int ply); }

    private static final int ROW = 30, NUM_W = 46;
    private java.util.List<String> sans = new java.util.ArrayList<String>();
    private java.util.List<Boolean> marks = new java.util.ArrayList<Boolean>();
    private java.util.List<Review.Kind> kinds = new java.util.ArrayList<Review.Kind>();
    private int startNumber = 1, cursor;
    private boolean blackStarts;
    private int hoverPly = -1;
    private final Listener listener;

    MoveListPanel(Listener listener) {
        this.listener = listener;
        setOpaque(true);
        MouseAdapter m = new MouseAdapter() {
            public void mousePressed(MouseEvent e) { int p = plyAt(e.getX(), e.getY()); if (p > 0) MoveListPanel.this.listener.select(p); }
            public void mouseMoved(MouseEvent e) { int p = plyAt(e.getX(), e.getY()); if (p != hoverPly) { hoverPly = p; repaint(); } }
            public void mouseExited(MouseEvent e) { hoverPly = -1; repaint(); }
        };
        addMouseListener(m); addMouseMotionListener(m);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    void setData(java.util.List<String> sans, java.util.List<Boolean> marks, int startNumber, boolean blackStarts, int cursor) {
        this.sans = sans; this.marks = marks; this.startNumber = startNumber; this.blackStarts = blackStarts; this.cursor = cursor;
        revalidate(); repaint();
        if (cursor > 0) {
            int row = rowOf(cursor);
            SwingUtilities.invokeLater(() -> scrollRectToVisible(new Rectangle(0, Math.max(0, row * ROW - ROW), 10, ROW * 3)));
        }
    }

    /** Bewertungssymbole pro Halbzug (Eintraege duerfen null sein). */
    void setKinds(java.util.List<Review.Kind> kinds) { this.kinds = kinds == null ? new java.util.ArrayList<Review.Kind>() : kinds; repaint(); }

    private int rows() { int n = sans.size() + (blackStarts ? 1 : 0); return (n + 1) / 2; }
    private int rowOf(int ply) { return (ply - 1 + (blackStarts ? 1 : 0)) / 2; }
    private int colOf(int ply) { return (ply - 1 + (blackStarts ? 1 : 0)) % 2; }

    private int plyAt(int x, int y) {
        int row = y / ROW;
        if (x < NUM_W || row < 0 || row >= rows()) return -1;
        int colW = (getWidth() - NUM_W) / 2;
        int col = Math.min(1, (x - NUM_W) / Math.max(1, colW));
        int index = row * 2 + col - (blackStarts ? 1 : 0);
        return index >= 0 && index < sans.size() ? index + 1 : -1;
    }

    public Dimension getPreferredSize() { return new Dimension(300, Math.max(ROW * rows(), 60)); }

    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create(); Ui.aa(g);
        int w = getWidth();
        g.setColor(Ui.CARD); g.fillRect(0, 0, w, getHeight());
        if (sans.isEmpty()) {
            g.setFont(Ui.font(Font.PLAIN, 13)); g.setColor(Ui.FAINT);
            String t = "Noch keine Zuege - du bist dran.";
            g.drawString(t, (w - g.getFontMetrics().stringWidth(t)) / 2, 34);
            g.dispose(); return;
        }
        int colW = (w - NUM_W) / 2;
        Font num = Ui.font(Font.PLAIN, 13), move = Ui.font(Font.BOLD, 14);
        for (int r = 0; r < rows(); r++) {
            int y = r * ROW;
            g.setColor((r & 1) == 0 ? Ui.CARD : new Color(0x34322e)); g.fillRect(0, y, w, ROW);
            g.setFont(num); g.setColor(Ui.FAINT);
            g.drawString((startNumber + r) + ".", 14, y + 20);
        }
        g.setFont(move);
        for (int i = 0; i < sans.size(); i++) {
            int ply = i + 1, row = rowOf(ply), col = colOf(ply);
            int x = NUM_W + col * colW, y = row * ROW;
            if (ply == cursor || ply == hoverPly) {
                g.setColor(ply == cursor ? new Color(0x5b5853) : new Color(0x45423e));
                g.fill(new RoundRectangle2D.Float(x - 4, y + 3, Math.min(colW - 6, g.getFontMetrics().stringWidth(sans.get(i)) + 22), ROW - 6, 8, 8));
            }
            g.setColor(ply == cursor ? Color.WHITE : new Color(0xdcdad4));
            String text = sans.get(i);
            g.drawString(text, x + 6, y + 20);
            Review.Kind kind = i < kinds.size() ? kinds.get(i) : null;
            if (kind != null) {
                int tw = g.getFontMetrics().stringWidth(text);
                ReviewUi.badge(g, kind, Math.min(x + 12 + tw, x + colW - 22), y + 7, 16);
                g.setFont(move);
            } else if (i < marks.size() && Boolean.TRUE.equals(marks.get(i))) {
                g.setColor(Ui.GOLD);
                g.drawString("!?", x + 10 + g.getFontMetrics().stringWidth(text), y + 20);
            }
        }
        if (blackStarts) { g.setColor(Ui.FAINT); g.drawString("...", NUM_W + 6, 20); }
        g.dispose();
    }

    public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return ROW; }
    public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return ROW * 6; }
    public boolean getScrollableTracksViewportWidth() { return true; }
    public boolean getScrollableTracksViewportHeight() { return getParent() != null && getParent().getHeight() > getPreferredSize().height; }
}

/** Verlauf der Bewertung ueber die Partie (Weiss oben), anklickbar zum Springen. */
final class EvalGraph extends JComponent {
    interface Listener { void select(int ply); }
    private final java.util.Map<Integer, Integer> evals = new java.util.HashMap<Integer, Integer>();
    private final java.util.Map<Integer, Color> markers = new java.util.HashMap<Integer, Color>();
    private int plies, cursor;
    private final Listener listener;

    EvalGraph(Listener listener) {
        this.listener = listener;
        setPreferredSize(new Dimension(300, 74));
        setToolTipText("Bewertungsverlauf - klicken, um zu dieser Stellung zu springen");
        addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                if (plies <= 0) return;
                int p = (int) Math.round(e.getX() / (double) Math.max(1, getWidth() - 1) * plies);
                EvalGraph.this.listener.select(Math.max(0, Math.min(plies, p)));
            }
        });
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    void clear() { evals.clear(); markers.clear(); plies = 0; cursor = 0; repaint(); }
    /** Farbige Punkte fuer besondere Zuege (Fehler, Brillant ...). */
    void setMarkers(java.util.Map<Integer, Color> m) { markers.clear(); if (m != null) markers.putAll(m); repaint(); }
    void put(int ply, int whiteCp) { evals.put(ply, whiteCp); repaint(); }
    void truncate(int maxPly) { evals.keySet().removeIf(k -> k > maxPly); }
    void setRange(int plies, int cursor) { this.plies = plies; this.cursor = cursor; repaint(); }

    private static double share(int cp) { return 1.0 / (1.0 + Math.exp(-cp / 300.0)); }

    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create(); Ui.aa(g);
        int w = getWidth(), h = getHeight();
        g.setClip(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));
        g.setColor(new Color(0x403e3a)); g.fillRect(0, 0, w, h);
        int n = Math.max(1, plies);
        Path2D area = new Path2D.Double();
        area.moveTo(0, h);
        Integer last = 0;
        for (int p = 0; p <= plies; p++) {
            Integer v = evals.get(p);
            if (v == null) v = last; else last = v;
            double x = p / (double) n * (w - 1), y = h - share(v) * h;
            area.lineTo(x, y);
        }
        if (plies == 0) area.lineTo(w, h - share(last) * h);
        area.lineTo(plies == 0 ? w : (w - 1), h);
        area.closePath();
        g.setColor(new Color(0xe9e7e1)); g.fill(area);
        g.setColor(new Color(255, 255, 255, 40)); g.drawLine(0, h / 2, w, h / 2);
        for (java.util.Map.Entry<Integer, Color> e : markers.entrySet()) {
            int p = e.getKey();
            if (p < 0 || p > plies) continue;
            Integer v = null;
            for (int q = p; q >= 0 && v == null; q--) v = evals.get(q);
            double mx = p / (double) n * (w - 1), my = h - share(v == null ? 0 : v) * h;
            my = Math.max(5, Math.min(h - 5, my));
            g.setColor(new Color(0, 0, 0, 90)); g.fill(new Ellipse2D.Double(mx - 4.5, my - 3.5, 9, 9));
            g.setColor(e.getValue()); g.fill(new Ellipse2D.Double(mx - 4, my - 4, 8, 8));
        }
        if (plies > 0) {
            int cx = (int) Math.round(cursor / (double) n * (w - 1));
            g.setColor(Ui.ACCENT); g.setStroke(new BasicStroke(2f)); g.drawLine(cx, 0, cx, h);
        } else {
            g.setFont(Ui.font(Font.PLAIN, 12)); g.setColor(Ui.FAINT);
            String t = "Bewertungsverlauf";
            g.drawString(t, (w - g.getFontMetrics().stringWidth(t)) / 2, h / 2 - 8);
        }
        g.dispose();
    }
}
