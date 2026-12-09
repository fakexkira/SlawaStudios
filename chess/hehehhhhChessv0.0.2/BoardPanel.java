import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;

/** Zeichnet das Brett. Zuege per Klick-Klick oder Ziehen und Loslassen (Drag and Drop). */
final class BoardPanel extends JPanel {
    interface SquareListener {
        void clicked(int row, int col);
        /** Figur wurde von (fr,fc) nach (tr,tc) gezogen. */
        void dropped(int fromRow, int fromCol, int toRow, int toCol);
        /** Darf die Figur auf diesem Feld gezogen werden? */
        boolean canDrag(int row, int col);
    }

    private GameState state;
    private final SquareListener listener;
    private int selectedRow = -1, selectedCol = -1;
    private java.util.List<Move> targets = new java.util.ArrayList<Move>();
    private Move lastMove;
    private boolean flipped, inputEnabled = true;
    private Piece animatedPiece;
    private int animFromRow, animFromCol, animToRow, animToCol;
    private double animationProgress;
    private Timer animationTimer;
    private Runnable animationDone;

    // Ziehen mit der Maus
    private int dragRow = -1, dragCol = -1, dragX, dragY;
    private boolean dragging;
    private int pressX, pressY;

    // Pfeile: [fromRow, fromCol, toRow, toCol] mit Farbe
    private final java.util.List<int[]> arrows = new java.util.ArrayList<int[]>();
    private final java.util.List<Color> arrowColors = new java.util.ArrayList<Color>();
    private int[] pendingHighlight;   // Zug wartet auf Bestaetigung

    private Settings settings;

    BoardPanel(GameState state, Settings settings, SquareListener listener) {
        this.state = state; this.settings = settings; this.listener = listener;
        setBackground(new Color(38, 37, 34));
        setPreferredSize(new Dimension(720, 720));
        MouseAdapter mouse = new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                if (!inputEnabled || SwingUtilities.isRightMouseButton(e)) return;
                int[] square = squareAt(e.getX(), e.getY());
                if (square == null) return;
                pressX = e.getX(); pressY = e.getY();
                if (BoardPanel.this.listener.canDrag(square[0], square[1])) {
                    dragRow = square[0]; dragCol = square[1]; dragX = e.getX(); dragY = e.getY(); dragging = false;
                }
                BoardPanel.this.listener.clicked(square[0], square[1]);
            }
            public void mouseDragged(MouseEvent e) {
                if (dragRow < 0) return;
                if (!dragging && Math.abs(e.getX() - pressX) + Math.abs(e.getY() - pressY) < 6) return;
                dragging = true; dragX = e.getX(); dragY = e.getY(); repaint();
            }
            public void mouseReleased(MouseEvent e) {
                if (dragRow < 0) return;
                int fr = dragRow, fc = dragCol;
                boolean wasDragging = dragging;
                dragRow = dragCol = -1; dragging = false;
                repaint();
                if (!wasDragging || !inputEnabled) return;
                int[] square = squareAt(e.getX(), e.getY());
                if (square != null && (square[0] != fr || square[1] != fc))
                    BoardPanel.this.listener.dropped(fr, fc, square[0], square[1]);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void setSettings(Settings s) { settings = s; repaint(); }
    void setState(GameState newState) { state = newState; repaint(); }
    void setInputEnabled(boolean enabled) { inputEnabled = enabled; if (!enabled) { dragRow = dragCol = -1; dragging = false; } }
    void setLastMove(Move move) { lastMove = move; repaint(); }
    void setSelection(int row, int col, java.util.List<Move> moves) {
        selectedRow = row; selectedCol = col; targets = new java.util.ArrayList<Move>(moves); repaint();
    }
    void clearSelection() { selectedRow = selectedCol = -1; targets.clear(); repaint(); }
    void flip() { flipped = !flipped; repaint(); }
    void setFlipped(boolean flipped) { this.flipped = flipped; repaint(); }
    boolean isFlipped() { return flipped; }
    void setPendingHighlight(Move m) { pendingHighlight = m == null ? null : new int[]{m.fromRow, m.fromCol, m.toRow, m.toCol}; repaint(); }

    void clearArrows() { arrows.clear(); arrowColors.clear(); repaint(); }
    void addArrow(Move m, Color color) {
        if (m == null) return;
        arrows.add(new int[]{m.fromRow, m.fromCol, m.toRow, m.toCol});
        arrowColors.add(color);
        repaint();
    }

    void stopAnimation() {
        if (animationTimer != null) {
            animationTimer.stop();
            animationTimer = null;
            animatedPiece = null;
            Runnable done = animationDone;
            animationDone = null;
            repaint();
            if (done != null) done.run();
        }
    }

    /** Bricht eine laufende Animation ab, ohne ihren Abschluss-Callback auszufuehren. */
    void cancelAnimation() {
        if (animationTimer != null) { animationTimer.stop(); animationTimer = null; }
        animatedPiece = null; animationDone = null; repaint();
    }

    void animate(Piece piece, Move move, final Runnable finished) {
        stopAnimation();
        final int duration = settings == null ? 190 : settings.animationMs;
        if (duration <= 0) { repaint(); finished.run(); return; }
        animatedPiece = piece; animFromRow = move.fromRow; animFromCol = move.fromCol;
        animToRow = move.toRow; animToCol = move.toCol; animationProgress = 0;
        animationDone = finished;
        final long started = System.currentTimeMillis();
        final Timer timer = new Timer(15, null);
        animationTimer = timer;
        timer.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent event) {
                animationProgress = Math.min(1.0, (System.currentTimeMillis() - started) / (double) duration);
                repaint();
                if (animationProgress >= 1.0 && animationTimer == timer) {
                    timer.stop(); animationTimer = null; animatedPiece = null; repaint();
                    Runnable done = animationDone; animationDone = null;
                    if (done != null) done.run();
                }
            }
        });
        timer.start();
    }

    private int boardPixels() { return Math.max(80, Math.min(getWidth(), getHeight()) - 54); }
    private int squarePixels() { return boardPixels() / 8; }
    private int boardLeft() { return (getWidth() - squarePixels() * 8) / 2; }
    private int boardTop() { return (getHeight() - squarePixels() * 8) / 2; }
    private int displayRow(int modelRow) { return flipped ? 7 - modelRow : modelRow; }
    private int displayCol(int modelCol) { return flipped ? 7 - modelCol : modelCol; }

    private int[] squareAt(int x, int y) {
        int size = squarePixels(), col = (x - boardLeft()) / size, row = (y - boardTop()) / size;
        if (x < boardLeft() || y < boardTop() || col < 0 || col > 7 || row < 0 || row > 7) return null;
        return new int[]{flipped ? 7 - row : row, flipped ? 7 - col : col};
    }

    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int size = squarePixels(), left = boardLeft(), top = boardTop();
        Color[] theme = Settings.THEMES[settings == null ? 0 : settings.theme];
        Color light = theme[0], dark = theme[1];
        boolean showLast = settings == null || settings.showLastMove;
        boolean showTargets = settings == null || settings.showLegalMoves;
        int[] kingInCheck = null;
        if (state.isInCheck(state.getTurn())) kingInCheck = findKing(state.getTurn());
        for (int modelRow = 0; modelRow < 8; modelRow++) for (int modelCol = 0; modelCol < 8; modelCol++) {
            int row = displayRow(modelRow), col = displayCol(modelCol);
            int x = left + col * size, y = top + row * size;
            g.setColor(((modelRow + modelCol) & 1) == 0 ? light : dark); g.fillRect(x, y, size, size);
            if (showLast && lastMove != null && ((lastMove.fromRow == modelRow && lastMove.fromCol == modelCol)
                    || (lastMove.toRow == modelRow && lastMove.toCol == modelCol))) {
                g.setColor(new Color(246, 246, 105, 125)); g.fillRect(x, y, size, size);
            }
            if (pendingHighlight != null && ((pendingHighlight[0] == modelRow && pendingHighlight[1] == modelCol)
                    || (pendingHighlight[2] == modelRow && pendingHighlight[3] == modelCol))) {
                g.setColor(new Color(90, 160, 255, 140)); g.fillRect(x, y, size, size);
            }
            if (selectedRow == modelRow && selectedCol == modelCol) {
                g.setColor(new Color(255, 215, 55, 130)); g.fillRect(x, y, size, size);
            }
            if (kingInCheck != null && kingInCheck[0] == modelRow && kingInCheck[1] == modelCol) {
                RadialGradientPaint glow = new RadialGradientPaint(new Point2D.Float(x + size / 2f, y + size / 2f), size * 0.62f,
                        new float[]{0f, 1f}, new Color[]{new Color(255, 30, 30, 200), new Color(255, 30, 30, 0)});
                Paint old = g.getPaint(); g.setPaint(glow); g.fillRect(x, y, size, size); g.setPaint(old);
            }
            if (showTargets) for (Move move : targets) if (move.toRow == modelRow && move.toCol == modelCol) {
                boolean capture = state.get(modelRow, modelCol) != null || move.enPassant;
                g.setColor(new Color(32, 32, 32, 95));
                if (capture) { g.setStroke(new BasicStroke(Math.max(4, size / 12))); g.drawOval(x + 5, y + 5, size - 10, size - 10); }
                else { int d = size / 4; g.fillOval(x + (size - d) / 2, y + (size - d) / 2, d, d); }
            }
            Piece p = state.get(modelRow, modelCol);
            boolean hiddenByAnimation = animatedPiece != null && modelRow == animToRow && modelCol == animToCol;
            boolean hiddenByDrag = dragging && modelRow == dragRow && modelCol == dragCol;
            if (p != null && !hiddenByAnimation) {
                if (hiddenByDrag) {
                    Composite old = g.getComposite();
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
                    drawPiece(g, p, x, y, size);
                    g.setComposite(old);
                } else drawPiece(g, p, x, y, size);
            }
        }
        if (settings == null || settings.showCoordinates) drawCoordinates(g, left, top, size);
        for (int i = 0; i < arrows.size(); i++) drawArrow(g, arrows.get(i), arrowColors.get(i), left, top, size);
        if (animatedPiece != null) {
            double eased = animationProgress * animationProgress * (3 - 2 * animationProgress);
            int fromX = left + displayCol(animFromCol) * size, fromY = top + displayRow(animFromRow) * size;
            int toX = left + displayCol(animToCol) * size, toY = top + displayRow(animToRow) * size;
            drawPiece(g, animatedPiece, (int)(fromX + (toX - fromX) * eased),
                    (int)(fromY + (toY - fromY) * eased), size);
        }
        if (dragging && dragRow >= 0) {
            Piece p = state.get(dragRow, dragCol);
            if (p != null) drawPiece(g, p, dragX - size / 2, dragY - size / 2, (int) (size * 1.08));
        }
        g.dispose();
    }

    private int[] findKing(Side side) {
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = state.get(r, c);
            if (p != null && p.getSide() == side && p.getType() == PieceType.KING) return new int[]{r, c};
        }
        return null;
    }

    private void drawArrow(Graphics2D g, int[] a, Color color, int left, int top, int size) {
        double x1 = left + displayCol(a[1]) * size + size / 2.0, y1 = top + displayRow(a[0]) * size + size / 2.0;
        double x2 = left + displayCol(a[3]) * size + size / 2.0, y2 = top + displayRow(a[2]) * size + size / 2.0;
        double angle = Math.atan2(y2 - y1, x2 - x1);
        double head = size * 0.42, width = size * 0.16;
        double len = Math.hypot(x2 - x1, y2 - y1) - head * 0.55;
        Path2D path = new Path2D.Double();
        path.moveTo(0, -width / 2); path.lineTo(len - head * 0.4, -width / 2); path.lineTo(len - head * 0.4, -head / 2);
        path.lineTo(len + head * 0.45, 0); path.lineTo(len - head * 0.4, head / 2); path.lineTo(len - head * 0.4, width / 2);
        path.lineTo(0, width / 2); path.closePath();
        AffineTransform t = new AffineTransform(); t.translate(x1, y1); t.rotate(angle);
        g.setColor(color);
        g.fill(t.createTransformedShape(path));
    }

    private void drawCoordinates(Graphics2D g, int left, int top, int size) {
        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(12, size / 6)));
        g.setColor(new Color(210, 210, 205));
        FontMetrics fm = g.getFontMetrics();
        for (int d = 0; d < 8; d++) {
            int modelCol = flipped ? 7 - d : d, modelRow = flipped ? 7 - d : d;
            String file = String.valueOf((char)('a' + modelCol));
            String rank = String.valueOf((char)('8' - modelRow));
            int x = left + d * size + (size - fm.stringWidth(file)) / 2;
            g.drawString(file, x, top + size * 8 + fm.getAscent() + 5);
            int y = top + d * size + (size + fm.getAscent()) / 2 - 2;
            g.drawString(rank, left - fm.stringWidth(rank) - 9, y);
        }
    }

    private static Font pieceFont;
    private static int pieceFontSize = -1;

    private void drawPiece(Graphics2D g, Piece piece, int x, int y, int size) {
        int fontSize = Math.max(28, (int)(size * .78));
        if (pieceFont == null || pieceFontSize != fontSize) {
            pieceFont = new Font(pickFontFamily(), Font.PLAIN, fontSize);
            pieceFontSize = fontSize;
        }
        // Immer die gefuellte Figurform nehmen und selbst einfaerben: weisse Figuren bekommen eine
        // weisse Fuellung mit dunklem Rand (die hohlen Weiss-Zeichen sehen in vielen Schriften blass aus).
        String symbol = new Piece(piece.getType(), Side.BLACK).symbol();
        java.awt.font.GlyphVector gv = pieceFont.createGlyphVector(g.getFontRenderContext(), symbol);
        java.awt.Rectangle bounds = gv.getVisualBounds().getBounds();
        float px = x + (size - bounds.width) / 2f - bounds.x;
        float py = y + (size - bounds.height) / 2f - bounds.y;
        Shape shape = gv.getOutline(px, py);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(java.awt.geom.AffineTransform.getTranslateInstance(2, 3).createTransformedShape(shape));
        boolean white = piece.getSide() == Side.WHITE;
        g.setColor(white ? new Color(252, 252, 248) : new Color(32, 32, 30));
        g.fill(shape);
        g.setStroke(new BasicStroke(Math.max(1.2f, size / 48f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(white ? new Color(25, 25, 25) : new Color(110, 110, 105));
        g.draw(shape);
        g.setStroke(new BasicStroke(1f));
    }

    private static String family;
    private static String pickFontFamily() {
        if (family != null) return family;
        String[] preferred = {"Segoe UI Symbol", "DejaVu Sans", "Noto Sans Symbols2", "Arial Unicode MS", "SansSerif"};
        java.util.Set<String> available = new java.util.HashSet<String>(java.util.Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : preferred) if (available.contains(f) && new Font(f, Font.PLAIN, 20).canDisplay('♚')) { family = f; return f; }
        family = "SansSerif";
        return family;
    }
}

/** Bewertungsbalken: weisser Anteil = Gewinnchance fuer Weiss. */
final class EvalBar extends JComponent {
    private double whiteShare = 0.5;
    private String text = "0.0";
    private boolean flipped;

    EvalBar() { setPreferredSize(new Dimension(26, 400)); setToolTipText("Bewertung (Engine)"); }

    void setFlipped(boolean f) { flipped = f; repaint(); }

    /** cp aus Sicht von Weiss; mate != null: Zuege bis Matt (positiv = Weiss setzt matt). */
    void setEval(int cp, Integer mate) {
        if (mate != null) {
            whiteShare = mate > 0 ? 1.0 : mate < 0 ? 0.0 : 0.5;
            text = mate == 0 ? "#" : "M" + Math.abs(mate);
        } else {
            whiteShare = 1.0 / (1.0 + Math.exp(-cp / 250.0));
            double pawns = Math.abs(cp) / 100.0;
            text = pawns >= 10 ? String.format("%.0f", pawns) : String.format("%.1f", pawns);
        }
        repaint();
    }

    void reset() { whiteShare = 0.5; text = "0.0"; repaint(); }

    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight(), margin = 27;
        int barH = Math.max(10, h - 2 * margin);
        int whiteH = (int) Math.round(barH * whiteShare);
        g.setColor(new Color(40, 40, 38)); g.fillRect(3, margin, w - 6, barH);
        g.setColor(new Color(240, 240, 236));
        if (!flipped) g.fillRect(3, margin + barH - whiteH, w - 6, whiteH);
        else g.fillRect(3, margin, w - 6, whiteH);
        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        FontMetrics fm = g.getFontMetrics();
        boolean whiteAhead = whiteShare >= 0.5;
        boolean textAtBottom = whiteAhead != flipped;
        int ty = textAtBottom ? margin + barH - 4 : margin + fm.getAscent() + 2;
        g.setColor(whiteAhead ? new Color(40, 40, 38) : new Color(240, 240, 236));
        g.drawString(text, (w - fm.stringWidth(text)) / 2, ty);
        g.dispose();
    }
}
