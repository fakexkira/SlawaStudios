import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;

/**
 * Das Schachbrett.
 *  - Ziehen per Klick-Klick oder Drag and Drop, Vorzuege (Premoves) werden rot markiert.
 *  - Rechte Maustaste: ziehen = Pfeil, klicken = Feld markieren (wie auf lichess). Linksklick loescht sie.
 *  - Umwandlungsauswahl, Partie-Ende-Karte und kurze Hinweise werden direkt auf dem Brett gezeichnet.
 */
final class BoardPanel extends JPanel {
    interface SquareListener {
        void clicked(int row, int col);
        void dropped(int fromRow, int fromCol, int toRow, int toCol);
        boolean canDrag(int row, int col);
        /** Rechtsklick (ohne Ziehen): z.B. Vorzug oder Auswahl aufheben. */
        void rightClicked();
    }

    private GameState state;
    private final SquareListener listener;
    private Settings settings;
    private int selectedRow = -1, selectedCol = -1;
    private java.util.List<Move> targets = new java.util.ArrayList<Move>();
    private Move lastMove;
    private boolean flipped, inputEnabled = true;

    // Animation
    private Piece animatedPiece;
    private int animFromRow, animFromCol, animToRow, animToCol;
    private double animationProgress;
    private Timer animationTimer;
    private Runnable animationDone;

    // Ziehen mit der Maus
    private int dragRow = -1, dragCol = -1, dragX, dragY, pressX, pressY;
    private boolean dragging;
    private int[] hoverSquare;

    // Pfeile: Engine/Tipp (programmatisch) und eigene Markierungen (rechte Maustaste)
    private final java.util.List<int[]> arrows = new java.util.ArrayList<int[]>();
    private final java.util.List<Color> arrowColors = new java.util.ArrayList<Color>();
    private final java.util.List<int[]> userArrows = new java.util.ArrayList<int[]>();
    private final java.util.Set<Integer> userMarks = new java.util.HashSet<Integer>();
    private int[] rightPress, rightCurrent;

    private int[] pendingHighlight, premove;

    // Bewertungssymbol (Analyse/Coach/Puzzle) und Tipp-Feld
    private int badgeRow = -1, badgeCol = -1; private Review.Kind badgeKind;
    private int[] hintSquare;
    private static final Color HINT = new Color(90, 160, 255, 150);

    // Overlays
    private int promoRow = -1, promoCol = -1; private Side promoSide;
    private java.util.function.Consumer<PieceType> promoCallback;
    private String overlayTitle, overlaySubtitle; private String[] overlayButtons; private java.util.function.IntConsumer overlayCallback;
    /** Frage-Overlay: verschwindet nur ueber einen der Knoepfe. */
    private boolean overlayModal;
    private Rectangle[] overlayButtonRects = new Rectangle[0];
    private String toast; private long toastUntil; private Timer toastTimer;

    private static final Color LAST_MOVE = new Color(255, 236, 90, 115), SELECTED = new Color(255, 236, 90, 150),
            PREMOVE = new Color(220, 60, 60, 120), PENDING = new Color(90, 160, 255, 140), USER_ARROW = new Color(21, 120, 27, 200),
            USER_MARK = new Color(21, 120, 27, 210);

    BoardPanel(GameState state, Settings settings, SquareListener listener) {
        this.state = state; this.settings = settings; this.listener = listener;
        setOpaque(false);
        setPreferredSize(new Dimension(720, 720));
        MouseAdapter mouse = new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                if (handleOverlayClick(e)) return;
                int[] sq = squareAt(e.getX(), e.getY());
                if (SwingUtilities.isRightMouseButton(e)) {
                    rightPress = sq; rightCurrent = sq;
                    dragRow = dragCol = -1; dragging = false;
                    return;
                }
                if (!userArrows.isEmpty() || !userMarks.isEmpty()) { userArrows.clear(); userMarks.clear(); repaint(); }
                if (!inputEnabled || sq == null) return;
                pressX = e.getX(); pressY = e.getY();
                if (BoardPanel.this.listener.canDrag(sq[0], sq[1])) {
                    dragRow = sq[0]; dragCol = sq[1]; dragX = e.getX(); dragY = e.getY(); dragging = false;
                }
                BoardPanel.this.listener.clicked(sq[0], sq[1]);
            }
            public void mouseDragged(MouseEvent e) {
                if (rightPress != null) {
                    int[] sq = squareAt(e.getX(), e.getY());
                    if (sq != null && (rightCurrent == null || sq[0] != rightCurrent[0] || sq[1] != rightCurrent[1])) { rightCurrent = sq; repaint(); }
                    return;
                }
                if (dragRow < 0) return;
                if (!dragging && Math.abs(e.getX() - pressX) + Math.abs(e.getY() - pressY) < 5) return;
                dragging = true; dragX = e.getX(); dragY = e.getY();
                hoverSquare = squareAt(e.getX(), e.getY());
                repaint();
            }
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e) && rightPress != null) {
                    int[] from = rightPress, to = squareAt(e.getX(), e.getY());
                    rightPress = rightCurrent = null;
                    if (from != null && to != null) {
                        if (from[0] == to[0] && from[1] == to[1]) {
                            Integer key = from[0] * 8 + from[1];
                            if (!userMarks.remove(key)) userMarks.add(key);
                            BoardPanel.this.listener.rightClicked();
                        } else toggleUserArrow(new int[]{from[0], from[1], to[0], to[1]});
                    }
                    repaint();
                    return;
                }
                if (dragRow < 0) return;
                int fr = dragRow, fc = dragCol;
                boolean wasDragging = dragging;
                dragRow = dragCol = -1; dragging = false; hoverSquare = null;
                repaint();
                if (!wasDragging || !inputEnabled) return;
                int[] sq = squareAt(e.getX(), e.getY());
                if (sq != null && (sq[0] != fr || sq[1] != fc)) BoardPanel.this.listener.dropped(fr, fc, sq[0], sq[1]);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    private void toggleUserArrow(int[] a) {
        for (int i = 0; i < userArrows.size(); i++)
            if (java.util.Arrays.equals(userArrows.get(i), a)) { userArrows.remove(i); return; }
        userArrows.add(a);
    }

    // ====================================================================== Zustand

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
    void setPremove(int[] p) { premove = p; repaint(); }
    void clearArrows() { arrows.clear(); arrowColors.clear(); repaint(); }
    /** Bewertungssymbol oben rechts auf einem Feld (null = keins). */
    void setBadge(int row, int col, Review.Kind kind) { badgeRow = row; badgeCol = col; badgeKind = kind; repaint(); }
    void clearBadge() { badgeKind = null; repaint(); }
    /** Feld blau hervorheben (Tipp im Puzzle), null = aus. */
    void setHintSquare(int[] sq) { hintSquare = sq; repaint(); }
    void clearUserMarks() { userArrows.clear(); userMarks.clear(); repaint(); }
    void addArrow(Move m, Color color) {
        if (m == null) return;
        arrows.add(new int[]{m.fromRow, m.fromCol, m.toRow, m.toCol});
        arrowColors.add(color);
        repaint();
    }

    // ====================================================================== Overlays

    void showPromotion(int row, int col, Side side, java.util.function.Consumer<PieceType> callback) {
        promoRow = row; promoCol = col; promoSide = side; promoCallback = callback; repaint();
    }

    void showResult(String title, String subtitle, String[] buttons, java.util.function.IntConsumer callback) {
        overlayTitle = title; overlaySubtitle = subtitle; overlayButtons = buttons; overlayCallback = callback; repaint();
    }

    /** Wie showResult, aber nur ueber einen Knopf zu schliessen (z.B. "KI bietet Aufgabe an"). */
    void showQuestion(String title, String subtitle, String[] buttons, java.util.function.IntConsumer callback) {
        showResult(title, subtitle, buttons, callback);
        overlayModal = true;
    }

    void hideResult() { overlayTitle = null; overlayButtons = null; overlayCallback = null; overlayModal = false; overlayButtonRects = new Rectangle[0]; repaint(); }
    boolean resultVisible() { return overlayTitle != null; }

    void toast(String text) {
        toast = text; toastUntil = System.currentTimeMillis() + 1900;
        if (toastTimer == null) {
            toastTimer = new Timer(40, e -> { if (System.currentTimeMillis() > toastUntil + 300) { toast = null; toastTimer.stop(); } repaint(); });
        }
        toastTimer.restart();
        repaint();
    }

    private static final PieceType[] PROMO = {PieceType.QUEEN, PieceType.KNIGHT, PieceType.ROOK, PieceType.BISHOP};

    private boolean handleOverlayClick(MouseEvent e) {
        if (promoCallback != null) {
            int size = squarePixels(), x = boardLeft() + displayCol(promoCol) * size;
            int dir = displayRow(promoRow) == 0 ? 1 : -1, y0 = boardTop() + displayRow(promoRow) * size;
            PieceType chosen = null;
            for (int i = 0; i < 4; i++) {
                int y = y0 + dir * i * size;
                if (new Rectangle(x, y, size, size).contains(e.getPoint())) chosen = PROMO[i];
            }
            java.util.function.Consumer<PieceType> cb = promoCallback;
            promoCallback = null; promoRow = promoCol = -1; repaint();
            cb.accept(chosen);
            return true;
        }
        if (overlayTitle != null) {
            for (int i = 0; i < overlayButtonRects.length; i++) {
                if (overlayButtonRects[i] != null && overlayButtonRects[i].contains(e.getPoint())) {
                    java.util.function.IntConsumer cb = overlayCallback;
                    hideResult();
                    if (cb != null) cb.accept(i);
                    return true;
                }
            }
            if (!overlayModal) hideResult();
            return true;
        }
        return false;
    }

    // ====================================================================== Animation

    /** Bricht eine laufende Animation ab, ohne ihren Abschluss-Callback auszufuehren. */
    void cancelAnimation() {
        if (animationTimer != null) { animationTimer.stop(); animationTimer = null; }
        animatedPiece = null; animationDone = null; repaint();
    }

    void animate(Piece piece, Move move, final Runnable finished) {
        cancelAnimation();
        final int duration = settings == null ? 190 : settings.animationMs;
        if (duration <= 0) { repaint(); finished.run(); return; }
        animatedPiece = piece; animFromRow = move.fromRow; animFromCol = move.fromCol;
        animToRow = move.toRow; animToCol = move.toCol; animationProgress = 0;
        animationDone = finished;
        final long started = System.currentTimeMillis();
        final Timer timer = new Timer(10, null);
        animationTimer = timer;
        repaint();                // Startbild: Ausgangsfeld leer, letzte Zug-Markierung
        timer.addActionListener(event -> {
            double before = animationProgress;
            animationProgress = Math.min(1.0, (System.currentTimeMillis() - started) / (double) duration);
            // Nur den Streifen neu zeichnen, den die Figur gerade ueberstreicht
            Rectangle dirty = animationRect(before);
            dirty.add(animationRect(animationProgress));
            repaint(dirty);
            if (animationProgress >= 1.0 && animationTimer == timer) {
                timer.stop(); animationTimer = null; animatedPiece = null; repaint();
                Runnable done = animationDone; animationDone = null;
                if (done != null) done.run();
            }
        });
        timer.start();
    }

    // ====================================================================== Geometrie

    /** Bereich der animierten Figur (mit Rand fuer Schatten) beim Fortschritt t. */
    private Rectangle animationRect(double t) {
        int size = squarePixels(), left = boardLeft(), top = boardTop();
        double eased = 1 - Math.pow(1 - t, 3);
        int fromX = left + displayCol(animFromCol) * size, fromY = top + displayRow(animFromRow) * size;
        int toX = left + displayCol(animToCol) * size, toY = top + displayRow(animToRow) * size;
        int x = (int) Math.floor(fromX + (toX - fromX) * eased), y = (int) Math.floor(fromY + (toY - fromY) * eased);
        int pad = size / 5 + 3;
        return new Rectangle(x - pad, y - pad, size + 2 * pad, size + 2 * pad);
    }

    private int squarePixels() { return Math.max(10, (Math.min(getWidth(), getHeight()) - 2) / 8); }
    private int boardLeft() { return (getWidth() - squarePixels() * 8) / 2; }
    private int boardTop() { return (getHeight() - squarePixels() * 8) / 2; }
    private int displayRow(int modelRow) { return flipped ? 7 - modelRow : modelRow; }
    private int displayCol(int modelCol) { return flipped ? 7 - modelCol : modelCol; }

    private int[] squareAt(int x, int y) {
        int size = squarePixels();
        if (x < boardLeft() || y < boardTop()) return null;
        int col = (x - boardLeft()) / size, row = (y - boardTop()) / size;
        if (col < 0 || col > 7 || row < 0 || row > 7) return null;
        return new int[]{flipped ? 7 - row : row, flipped ? 7 - col : col};
    }

    private static boolean on(int[] a, int r, int c) { return a != null && ((a[0] == r && a[1] == c) || (a[2] == r && a[3] == c)); }

    // ====================================================================== Zeichnen

    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create(); Ui.aa(g);
        int size = squarePixels(), left = boardLeft(), top = boardTop(), full = size * 8;
        Color[] theme = Settings.THEMES[settings == null ? 0 : Math.max(0, Math.min(Settings.THEMES.length - 1, settings.theme))];
        Color light = theme[0], dark = theme[1];
        boolean showLast = settings == null || settings.showLastMove;
        boolean showTargets = settings == null || settings.showLegalMoves;

        // Schatten, abgerundetes Brett und Felder: einmal als Bild gerendert und danach nur kopiert
        drawBackground(g, left, top, size, light, dark);
        Shape boardClip = new RoundRectangle2D.Float(left, top, full, full, 10, 10);
        Shape oldClip = g.getClip();
        g.clip(boardClip);       // nur fuer die Markierungen (abgerundete Ecken)

        int[] kingInCheck = state.isInCheck(state.getTurn()) ? findKing(state.getTurn()) : null;
        for (int mr = 0; mr < 8; mr++) for (int mc = 0; mc < 8; mc++) {
            int x = left + displayCol(mc) * size, y = top + displayRow(mr) * size;
            if (showLast && lastMove != null && ((lastMove.fromRow == mr && lastMove.fromCol == mc) || (lastMove.toRow == mr && lastMove.toCol == mc))) {
                g.setColor(LAST_MOVE); g.fillRect(x, y, size, size);
            }
            if (on(pendingHighlight, mr, mc)) { g.setColor(PENDING); g.fillRect(x, y, size, size); }
            if (hintSquare != null && hintSquare[0] == mr && hintSquare[1] == mc) { g.setColor(HINT); g.fillRect(x, y, size, size); }
            if (on(premove, mr, mc)) { g.setColor(PREMOVE); g.fillRect(x, y, size, size); }
            if (selectedRow == mr && selectedCol == mc) { g.setColor(SELECTED); g.fillRect(x, y, size, size); }
            if (kingInCheck != null && kingInCheck[0] == mr && kingInCheck[1] == mc) {
                RadialGradientPaint glow = new RadialGradientPaint(new Point2D.Float(x + size / 2f, y + size / 2f), size * 0.7f,
                        new float[]{0f, 0.45f, 1f}, new Color[]{new Color(255, 20, 20, 235), new Color(230, 20, 20, 160), new Color(230, 20, 20, 0)});
                Paint old = g.getPaint(); g.setPaint(glow); g.fillRect(x, y, size, size); g.setPaint(old);
            }
            if (hoverSquare != null && dragging && hoverSquare[0] == mr && hoverSquare[1] == mc) {
                g.setColor(new Color(255, 255, 255, 160));
                g.setStroke(new BasicStroke(Math.max(3f, size / 18f)));
                float inset = size / 36f + 1.5f;
                g.draw(new Rectangle2D.Float(x + inset, y + inset, size - 2 * inset, size - 2 * inset));
            }
        }
        g.setClip(oldClip);      // Rest ohne Formen-Clip: der ist in Java2D sehr langsam
        if (settings == null || settings.showCoordinates) drawCoordinates(g, left, top, size, light, dark);

        // Ziele der ausgewaehlten Figur
        if (showTargets) for (Move move : targets) {
            int x = left + displayCol(move.toCol) * size, y = top + displayRow(move.toRow) * size;
            boolean capture = state.get(move.toRow, move.toCol) != null || move.enPassant;
            g.setColor(new Color(0, 0, 0, 40));
            if (capture) {
                Area donut = new Area(new Ellipse2D.Float(x + 1, y + 1, size - 2, size - 2));
                donut.subtract(new Area(new Ellipse2D.Float(x + size * 0.1f, y + size * 0.1f, size * 0.8f, size * 0.8f)));
                g.fill(donut);
            } else {
                float d = size * 0.32f;
                g.fill(new Ellipse2D.Float(x + (size - d) / 2, y + (size - d) / 2, d, d));
            }
        }

        // Figuren
        for (int mr = 0; mr < 8; mr++) for (int mc = 0; mc < 8; mc++) {
            Piece p = state.get(mr, mc);
            if (p == null) continue;
            if (animatedPiece != null && mr == animToRow && mc == animToCol) continue;
            if (promoCallback != null && mr == promoRow && mc == promoCol) continue;
            int x = left + displayCol(mc) * size, y = top + displayRow(mr) * size;
            boolean ghost = dragging && mr == dragRow && mc == dragCol;
            if (ghost) {
                Composite old = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
                Ui.drawPiece(g, p.getType(), p.getSide(), x, y, size, false);
                g.setComposite(old);
            } else Ui.drawPiece(g, p.getType(), p.getSide(), x, y, size, true);
        }

        // Eigene Feldmarkierungen
        g.setStroke(new BasicStroke(Math.max(2.5f, size / 16f)));
        for (Integer key : userMarks) {
            int r = key / 8, c = key % 8;
            int x = left + displayCol(c) * size, y = top + displayRow(r) * size;
            g.setColor(USER_MARK);
            float inset = size * 0.06f;
            g.draw(new Ellipse2D.Float(x + inset, y + inset, size - 2 * inset, size - 2 * inset));
        }
        for (int i = 0; i < arrows.size(); i++) drawArrow(g, arrows.get(i), arrowColors.get(i), left, top, size);
        for (int[] a : userArrows) drawArrow(g, a, USER_ARROW, left, top, size);
        if (rightPress != null && rightCurrent != null && (rightPress[0] != rightCurrent[0] || rightPress[1] != rightCurrent[1]))
            drawArrow(g, new int[]{rightPress[0], rightPress[1], rightCurrent[0], rightCurrent[1]}, new Color(21, 120, 27, 140), left, top, size);

        // Bewertungssymbol am Zielfeld (erst nach der Animation)
        if (badgeKind != null && animatedPiece == null && badgeRow >= 0) {
            double bs = Math.max(16, size * 0.36);
            double bx = left + displayCol(badgeCol) * size + size - bs * 0.72, by = top + displayRow(badgeRow) * size - bs * 0.28;
            bx = Math.min(bx, left + full - bs + 2); by = Math.max(by, top - 2);
            ReviewUi.badge(g, badgeKind, bx, by, bs);
        }

        // Bewegte Figuren
        if (animatedPiece != null) {
            double t = animationProgress, eased = 1 - Math.pow(1 - t, 3);
            int fromX = left + displayCol(animFromCol) * size, fromY = top + displayRow(animFromRow) * size;
            int toX = left + displayCol(animToCol) * size, toY = top + displayRow(animToRow) * size;
            Ui.drawPiece(g, animatedPiece.getType(), animatedPiece.getSide(), fromX + (toX - fromX) * eased,
                    fromY + (toY - fromY) * eased, size, true);
        }
        if (dragging && dragRow >= 0) {
            Piece p = state.get(dragRow, dragCol);
            int s = (int) (size * 1.1);
            if (p != null) Ui.drawPiece(g, p.getType(), p.getSide(), dragX - s / 2.0, dragY - s / 2.0, s, true);
        }

        if (promoCallback != null) drawPromotion(g, left, top, size, full);
        if (overlayTitle != null) drawResult(g, left, top, full);
        if (toast != null) drawToast(g, left, top, full);
        g.dispose();
    }

    private java.awt.image.BufferedImage background;
    private String backgroundKey;

    /** Brettschatten und Felder mit runden Ecken, gecacht pro Groesse, Farben und Bildschirm-Skalierung. */
    private void drawBackground(Graphics2D g, int left, int top, int size, Color light, Color dark) {
        int full = size * 8, pad = 8;
        java.awt.geom.AffineTransform tx = g.getTransform();
        double scale = tx.getScaleX();
        boolean simple = tx.getShearX() == 0 && tx.getShearY() == 0 && scale > 0 && Math.abs(scale - tx.getScaleY()) < 1e-6 && scale <= 4;
        if (!simple) { paintBackground(g, left, top, size, light, dark); return; }
        scale = Math.round(scale * 100) / 100.0;
        String key = size + ":" + light.getRGB() + ":" + dark.getRGB() + ":" + scale;
        if (background == null || !key.equals(backgroundKey)) {
            int px = (int) Math.ceil((full + 2 * pad) * scale);
            background = new java.awt.image.BufferedImage(px, px, java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D bg = background.createGraphics();
            Ui.aa(bg);
            bg.scale(scale, scale);
            paintBackground(bg, pad, pad, size, light, dark);
            bg.dispose();
            backgroundKey = key;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setTransform(java.awt.geom.AffineTransform.getTranslateInstance(
                Math.round(scale * (left - pad) + tx.getTranslateX()), Math.round(scale * (top - pad) + tx.getTranslateY())));
        g2.drawImage(background, 0, 0, null);
        g2.dispose();
    }

    private static void paintBackground(Graphics2D g, int left, int top, int size, Color light, Color dark) {
        int full = size * 8;
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new RoundRectangle2D.Float(left + 2, top + 5, full, full, 12, 12));
        Graphics2D c = (Graphics2D) g.create();
        c.clip(new RoundRectangle2D.Float(left, top, full, full, 10, 10));
        // Farbe haengt nur von (Reihe + Linie) ab und ist beim Drehen gleich
        for (int r = 0; r < 8; r++) for (int col = 0; col < 8; col++) {
            c.setColor(((r + col) & 1) == 0 ? light : dark);
            c.fillRect(left + col * size, top + r * size, size, size);
        }
        c.dispose();
    }

    private void drawPromotion(Graphics2D g, int left, int top, int size, int full) {
        g.setColor(new Color(0, 0, 0, 120)); g.fill(new RoundRectangle2D.Float(left, top, full, full, 10, 10));
        int x = left + displayCol(promoCol) * size;
        int dir = displayRow(promoRow) == 0 ? 1 : -1, y0 = top + displayRow(promoRow) * size;
        for (int i = 0; i < 4; i++) {
            int y = y0 + dir * i * size;
            g.setColor(i == 0 ? new Color(0xf4f3ee) : new Color(0xe2e0d9));
            g.fill(new Ellipse2D.Float(x + 3, y + 3, size - 6, size - 6));
            Ui.drawPiece(g, PROMO[i], promoSide, x + size * 0.1, y + size * 0.1, (int) (size * 0.8), false);
        }
    }

    private void drawResult(Graphics2D g, int left, int top, int full) {
        g.setColor(new Color(0, 0, 0, 110)); g.fill(new RoundRectangle2D.Float(left, top, full, full, 10, 10));
        int cw = Math.min(full - 40, 360), ch = 190;
        int cx = left + (full - cw) / 2, cy = top + (full - ch) / 2;
        g.setColor(new Color(0, 0, 0, 90)); g.fill(new RoundRectangle2D.Float(cx + 3, cy + 6, cw, ch, 18, 18));
        g.setColor(Ui.PANEL); g.fill(new RoundRectangle2D.Float(cx, cy, cw, ch, 18, 18));
        g.setColor(Ui.ACCENT_DARK); g.fill(new RoundRectangle2D.Float(cx, cy, cw, 66, 18, 18));
        g.fillRect(cx, cy + 40, cw, 26);
        g.setFont(Ui.font(Font.BOLD, 24)); g.setColor(Color.WHITE);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(overlayTitle, cx + (cw - fm.stringWidth(overlayTitle)) / 2, cy + 42);
        g.setFont(Ui.font(Font.PLAIN, 14)); g.setColor(Ui.MUTED);
        fm = g.getFontMetrics();
        if (overlaySubtitle != null) g.drawString(overlaySubtitle, cx + (cw - fm.stringWidth(overlaySubtitle)) / 2, cy + 96);
        int n = overlayButtons == null ? 0 : overlayButtons.length;
        overlayButtonRects = new Rectangle[n];
        int bw = n == 0 ? 0 : (cw - 40 - (n - 1) * 10) / n, bh = 42, by = cy + ch - bh - 22;
        g.setFont(Ui.font(Font.BOLD, 14));
        fm = g.getFontMetrics();
        for (int i = 0; i < n; i++) {
            int bx = cx + 20 + i * (bw + 10);
            overlayButtonRects[i] = new Rectangle(bx, by, bw, bh);
            g.setColor(i == 0 ? Ui.ACCENT : Ui.CARD2);
            g.fill(new RoundRectangle2D.Float(bx, by, bw, bh, 12, 12));
            g.setColor(Color.WHITE);
            g.drawString(overlayButtons[i], bx + (bw - fm.stringWidth(overlayButtons[i])) / 2, by + 27);
        }
    }

    private void drawToast(Graphics2D g, int left, int top, int full) {
        long remaining = toastUntil - System.currentTimeMillis();
        float alpha = remaining > 0 ? 1f : Math.max(0f, 1f + remaining / 300f);
        if (alpha <= 0) return;
        g.setFont(Ui.font(Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(toast) + 36, h = 38;
        int x = left + (full - w) / 2, y = top + full - h - 18;
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.setColor(new Color(20, 20, 18, 225)); g.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
        g.setColor(Color.WHITE); g.drawString(toast, x + 18, y + 24);
        g.setComposite(old);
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
        double head = size * 0.42, width = size * 0.17;
        double start = size * 0.28, len = Math.hypot(x2 - x1, y2 - y1) - head * 0.35;
        Path2D path = new Path2D.Double();
        path.moveTo(start, -width / 2); path.lineTo(len - head * 0.7, -width / 2); path.lineTo(len - head * 0.7, -head / 2);
        path.lineTo(len + head * 0.3, 0); path.lineTo(len - head * 0.7, head / 2); path.lineTo(len - head * 0.7, width / 2);
        path.lineTo(start, width / 2); path.closePath();
        AffineTransform t = new AffineTransform(); t.translate(x1, y1); t.rotate(angle);
        g.setColor(color);
        g.fill(t.createTransformedShape(path));
    }

    /** Koordinaten innen am Rand, jeweils in der Farbe des anderen Feldes. */
    private void drawCoordinates(Graphics2D g, int left, int top, int size, Color light, Color dark) {
        g.setFont(Ui.font(Font.BOLD, Math.max(10, size / 7f)));
        FontMetrics fm = g.getFontMetrics();
        for (int d = 0; d < 8; d++) {
            int modelCol = flipped ? 7 - d : d, modelRow = flipped ? 7 - d : d;
            String file = String.valueOf((char) ('a' + modelCol));
            String rank = String.valueOf((char) ('8' - modelRow));
            int bottomModelRow = flipped ? 0 : 7, leftModelCol = flipped ? 7 : 0;
            g.setColor(((bottomModelRow + modelCol) & 1) == 0 ? dark : light);
            g.drawString(file, left + d * size + size - fm.stringWidth(file) - size / 16, top + 8 * size - size / 16 - fm.getDescent() + 1);
            g.setColor(((modelRow + leftModelCol) & 1) == 0 ? dark : light);
            g.drawString(rank, left + size / 16 + 1, top + d * size + fm.getAscent() + size / 32);
        }
    }
}

/** Bewertungsbalken: weisser Anteil = Gewinnchance fuer Weiss, gleitet weich zum neuen Wert. */
final class EvalBar extends JComponent {
    private double target = 0.5, shown = 0.5;
    private String text = "0.0";
    private boolean flipped;
    private final Timer timer;

    EvalBar() {
        setPreferredSize(new Dimension(24, 400));
        setToolTipText("Bewertung (Engine)");
        timer = new Timer(16, e -> {
            double diff = target - shown;
            if (Math.abs(diff) < 0.002) { shown = target; ((Timer) e.getSource()).stop(); }
            else shown += diff * 0.18;
            repaint();
        });
    }

    void setFlipped(boolean f) { flipped = f; repaint(); }

    /** cp aus Sicht von Weiss; mate != null: Zuege bis Matt (positiv = Weiss setzt matt). */
    void setEval(int cp, Integer mate) {
        if (mate != null) {
            target = mate > 0 ? 1.0 : mate < 0 ? 0.0 : 0.5;
            text = mate == 0 ? "#" : "M" + Math.abs(mate);
        } else {
            target = 1.0 / (1.0 + Math.exp(-cp / 250.0));
            double pawns = Math.abs(cp) / 100.0;
            text = pawns >= 10 ? String.format("%.0f", pawns) : String.format("%.1f", pawns);
        }
        if (!timer.isRunning()) timer.start();
    }

    void reset() { target = 0.5; text = "0.0"; if (!timer.isRunning()) timer.start(); }

    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create(); Ui.aa(g);
        int w = getWidth(), h = getHeight();
        g.setClip(new RoundRectangle2D.Float(0, 0, w, h, 8, 8));
        g.setColor(new Color(0x403d39)); g.fillRect(0, 0, w, h);
        int whiteH = (int) Math.round(h * shown);
        g.setColor(new Color(0xf1f0ea));
        if (!flipped) g.fillRect(0, h - whiteH, w, whiteH); else g.fillRect(0, 0, w, whiteH);
        g.setColor(new Color(0, 0, 0, 50)); g.fillRect(0, h / 2, w, 1);
        g.setFont(Ui.font(Font.BOLD, 10));
        FontMetrics fm = g.getFontMetrics();
        boolean whiteAhead = target >= 0.5;
        boolean textAtBottom = whiteAhead != flipped;
        int ty = textAtBottom ? h - 6 : fm.getAscent() + 4;
        g.setColor(whiteAhead ? new Color(0x403d39) : new Color(0xf1f0ea));
        g.drawString(text, (w - fm.stringWidth(text)) / 2, ty);
        g.dispose();
    }
}
