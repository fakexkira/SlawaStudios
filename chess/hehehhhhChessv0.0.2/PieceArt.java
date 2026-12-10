import java.awt.*;
import java.awt.geom.*;

/**
 * Vektor-Figuren im Staunton-Stil.
 *
 * Die Umrisse folgen dem bekannten "cburnett"-Satz von Colin M. L. Burnett (Wikimedia Commons,
 * unter anderem unter BSD-Lizenz veroeffentlicht), auf einem 45x45-Raster. Jede Figur besteht aus
 * Teilen mit einer Rolle (Koerper, Umrisslinie, Detaillinie ...). Zwei Darstellungen:
 *
 *  NEO       - plastisch: Verlauf, Glanzkante, weicher Schatten (aehnlich chess.com)
 *  KLASSISCH - flach, klare Linien (aehnlich lichess)
 */
final class PieceArt {
    private PieceArt() {}

    enum Look { NEO, CLASSIC }

    /** Rolle eines Teils: bestimmt Fuellung und Linienfarbe je nach Figurenfarbe. */
    private enum Role {
        BODY,       // gefuellt mit Figurenfarbe, Umriss dunkel
        LINE,       // nur Linie in Umrissfarbe (z.B. Kreuz der Koenigskrone)
        DETAIL,     // Linie in Kontrastfarbe (dunkel auf weiss, hell auf schwarz)
        BDETAIL,    // wie DETAIL, aber nur bei schwarzen Figuren
        DOT,        // gefuellt in Kontrastfarbe (Auge, Nuester)
        BFILL       // nur bei Schwarz: helle Flaeche (Maehne des Springers)
    }

    private static final class Part {
        final Shape shape; final Role role; final float width;
        Part(Shape shape, Role role, float width) { this.shape = shape; this.role = role; this.width = width; }
    }

    private static final java.util.Map<PieceType, Part[]> PARTS = new java.util.EnumMap<PieceType, Part[]>(PieceType.class);
    private static final java.util.Map<PieceType, Area> SILHOUETTE = new java.util.EnumMap<PieceType, Area>(PieceType.class);

    // ====================================================================== Zeichnen

    static void draw(Graphics2D g0, PieceType type, Side side, double x, double y, int size, boolean shadow, Look look) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        double k = size / 45.0;
        g.scale(k, k);
        // Etwas groesser als das Original-Raster, damit die Figuren das Feld fuellen
        g.translate(22.5, 24);
        g.scale(1.07, 1.07);
        g.translate(-22.5, -24);
        Part[] parts = parts(type);
        boolean white = side == Side.WHITE;
        boolean neo = look == Look.NEO;

        if (shadow) {
            Area sil = silhouette(type);
            g.setColor(new Color(0, 0, 0, neo ? 40 : 34));
            g.fill(AffineTransform.getTranslateInstance(0.5, neo ? 1.4 : 1.0).createTransformedShape(sil));
            if (neo) {
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(0, 0, 0, 18));
                g.draw(AffineTransform.getTranslateInstance(0.5, 1.6).createTransformedShape(sil));
            }
        }

        Color outline = white ? (neo ? new Color(0x34322e) : Color.BLACK) : (neo ? new Color(0x0d0c0b) : Color.BLACK);
        Color contrast = white ? outline : (neo ? new Color(0xe9e5dc) : Color.WHITE);
        Paint body;
        if (neo) body = white ? new GradientPaint(0, 10, new Color(0xffffff), 0, 40, new Color(0xebe5d8))
                              : new GradientPaint(0, 8, new Color(0x5c5852), 0, 40, new Color(0x191816));
        else body = white ? Color.WHITE : Color.BLACK;

        for (Part p : parts) {
            switch (p.role) {
                case BODY:
                    g.setPaint(body);
                    g.fill(p.shape);
                    if (neo) shade(g, p.shape, white);
                    stroke(g, p.shape, outline, p.width);
                    break;
                case LINE: stroke(g, p.shape, outline, p.width); break;
                case DETAIL: stroke(g, p.shape, contrast, p.width); break;
                case BDETAIL: if (!white) stroke(g, p.shape, contrast, p.width); break;
                case DOT: g.setColor(contrast); g.fill(p.shape); stroke(g, p.shape, contrast, p.width); break;
                case BFILL: if (!white) { g.setColor(contrast); g.fill(p.shape); } break;
                default: break;
            }
        }
        g.dispose();
    }

    /** Plastische Schattierung: Glanz links, Schatten rechts, auf die Teilflaeche begrenzt. */
    private static void shade(Graphics2D g, Shape shape, boolean white) {
        Shape oldClip = g.getClip();
        g.clip(shape);
        Rectangle2D b = shape.getBounds2D();
        float x0 = (float) b.getMinX(), x1 = (float) b.getMaxX(), mid = (x0 + x1) / 2f;
        if (white) {
            g.setPaint(new GradientPaint(mid + 3, 0, new Color(0, 0, 0, 0), x1, 0, new Color(90, 70, 40, 34)));
            g.fill(b);
        } else {
            g.setPaint(new GradientPaint(x0 + 1, 0, new Color(255, 255, 255, 52), mid - 1, 0, new Color(255, 255, 255, 0)));
            g.fill(b);
            g.setPaint(new GradientPaint(mid + 2, 0, new Color(0, 0, 0, 0), x1, 0, new Color(0, 0, 0, 70)));
            g.fill(b);
        }
        g.setClip(oldClip);
    }

    private static void stroke(Graphics2D g, Shape s, Color c, float w) {
        g.setColor(c);
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(s);
    }

    private static synchronized Area silhouette(PieceType type) {
        Area a = SILHOUETTE.get(type);
        if (a == null) {
            a = new Area();
            for (Part p : parts(type)) if (p.role == Role.BODY) {
                a.add(new Area(p.shape));
                a.add(new Area(new BasicStroke(p.width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(p.shape)));
            }
            SILHOUETTE.put(type, a);
        }
        return a;
    }

    // ====================================================================== Formen

    private static synchronized Part[] parts(PieceType type) {
        Part[] p = PARTS.get(type);
        if (p == null) { p = build(type); PARTS.put(type, p); }
        return p;
    }

    private static Part body(String d) { return new Part(path(d), Role.BODY, 1.5f); }
    private static Part line(String d) { return new Part(path(d), Role.LINE, 1.5f); }
    private static Part detail(String d) { return new Part(path(d), Role.DETAIL, 1.5f); }
    private static Part bdetail(String d) { return new Part(path(d), Role.BDETAIL, 1.0f); }
    private static Part circle(double cx, double cy, double r) { return new Part(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r), Role.BODY, 1.5f); }

    private static Part[] build(PieceType type) {
        switch (type) {
            case PAWN: return new Part[]{
                body("m 22.5,9 c -2.21,0 -4,1.79 -4,4 0,0.89 0.29,1.71 0.78,2.38 C 17.33,16.5 16,18.59 16,21 c 0,2.03 0.94,3.84 2.41,5.03 "
                   + "C 15.41,27.09 11,31.58 11,39.5 H 34 C 34,31.58 29.59,27.09 26.59,26.03 28.06,24.84 29,23.03 29,21 "
                   + "29,18.59 27.67,16.5 25.72,15.38 26.21,14.71 26.5,13.89 26.5,13 c 0,-2.21 -1.79,-4 -4,-4 z")};
            case ROOK: return new Part[]{
                body("M 9,39 L 36,39 L 36,36 L 9,36 L 9,39 z"),
                body("M 12.5,32 L 14,29.5 L 31,29.5 L 32.5,32 L 12.5,32 z"),
                body("M 12,36 L 12,32 L 33,32 L 33,36 L 12,36 z"),
                body("M 14,29.5 L 14,16.5 L 31,16.5 L 31,29.5 L 14,29.5 z"),
                body("M 14,16.5 L 11,14 L 34,14 L 31,16.5 L 14,16.5 z"),
                body("M 11,14 L 11,9 L 15,9 L 15,11 L 20,11 L 20,9 L 25,9 L 25,11 L 30,11 L 30,9 L 34,9 L 34,14 L 11,14 z"),
                bdetail("M 12,35.5 L 33,35.5"), bdetail("M 13,31.5 L 32,31.5"), bdetail("M 14,29.5 L 31,29.5"),
                bdetail("M 14,16.5 L 31,16.5"), bdetail("M 11,14 L 34,14")};
            case KNIGHT: {
                Part eye = new Part(AffineTransform.getRotateInstance(Math.toRadians(30), 14.5, 15.5)
                        .createTransformedShape(new Ellipse2D.Double(14, 14, 1, 3)), Role.DOT, 1.5f);
                return new Part[]{
                    body("M 22,10 C 32.5,11 38.5,18 38,39 L 15,39 C 15,30 25,32.5 23,18"),
                    body("M 24,18 C 24.38,20.91 18.45,25.37 16,27 C 13,29 13.18,31.34 11,31 C 9.958,30.06 12.41,27.96 11,28 "
                       + "C 10,28 11.19,29.23 10,30 C 9,30 5.997,31 6,26 C 6,24 12,14 12,14 C 12,14 13.89,12.1 14,10.5 "
                       + "C 13.27,9.506 13.5,8.5 13.5,7.5 C 14.5,6.5 16.5,10 16.5,10 L 18.5,10 C 18.5,10 19.28,8.008 21,7 "
                       + "C 22,7 22,10 22,10"),
                    new Part(new Ellipse2D.Double(8.5, 25, 1, 1), Role.DOT, 1.5f),
                    eye,
                    new Part(path("M 24.55,10.4 L 24.1,11.85 L 24.6,12 C 27.75,13 30.25,14.49 32.5,18.75 C 34.75,23.01 35.75,29.06 35.25,39 "
                       + "L 35.2,39.5 L 37.45,39.5 L 37.5,39 C 38,28.94 36.62,22.15 34.25,17.66 C 31.88,13.17 28.46,11.02 25.06,10.5 "
                       + "L 24.55,10.4 z"), Role.BFILL, 0f)};
            }
            case BISHOP: return new Part[]{
                body("M 9,36 C 12.39,35.03 19.11,36.43 22.5,34 C 25.89,36.43 32.61,35.03 36,36 C 36,36 37.65,36.54 39,38 "
                   + "C 38.32,38.97 37.35,38.99 36,38.5 C 32.61,37.53 25.89,38.96 22.5,37.5 C 19.11,38.96 12.39,37.53 9,38.5 "
                   + "C 7.65,38.99 6.68,38.97 6,38 C 7.35,36.54 9,36 9,36 z"),
                body("M 15,32 C 17.5,34.5 27.5,34.5 30,32 C 30.5,30.5 30,30 30,30 C 30,27.5 27.5,26 27.5,26 "
                   + "C 33,24.5 33.5,14.5 22.5,10.5 C 11.5,14.5 12,24.5 17.5,26 C 17.5,26 15,27.5 15,30 C 15,30 14.5,30.5 15,32 z"),
                circle(22.5, 8, 2.5),
                detail("M 17.5,26 L 27.5,26 M 15,30 L 30,30 M 22.5,15.5 L 22.5,20.5 M 20,18 L 25,18")};
            case QUEEN: return new Part[]{
                body("M 9,26 C 17.5,24.5 30,24.5 36,26 L 38.5,13.5 L 31,25 L 30.7,10.9 L 25.5,24.5 L 22.5,10 L 19.5,24.5 "
                   + "L 14.3,10.9 L 14,25 L 6.5,13.5 L 9,26 z"),
                body("M 9,26 C 9,28 10.5,28 11.5,30 C 12.5,31.5 12.5,31 12,33.5 C 10.5,34.5 11,36 11,36 C 9.5,37.5 11,38.5 11,38.5 "
                   + "C 17.5,39.5 27.5,39.5 34,38.5 C 34,38.5 35.5,37.5 34,36 C 34,36 34.5,34.5 33,33.5 C 32.5,31 32.5,31.5 33.5,30 "
                   + "C 34.5,28 36,28 36,26 C 27.5,24.5 17.5,24.5 9,26 z"),
                circle(6, 12, 2), circle(14, 9, 2), circle(22.5, 8, 2), circle(31, 9, 2), circle(39, 12, 2),
                detail("M 11.5,30 C 15,29 30,29 33.5,30"),
                detail("M 12,33.5 C 18,32.5 27,32.5 33,33.5"),
                bdetail("M 11,36.2 C 18,35.2 27,35.2 34,36.2")};
            case KING: default: return new Part[]{
                line("M 22.5,11.63 L 22.5,6"),
                line("M 20,8 L 25,8"),
                body("M 22.5,25 C 22.5,25 27,17.5 25.5,14.5 C 25.5,14.5 24.5,12 22.5,12 C 20.5,12 19.5,14.5 19.5,14.5 "
                   + "C 18,17.5 22.5,25 22.5,25"),
                body("M 12.5,37 C 18,40.5 27,40.5 32.5,37 L 32.5,30 C 32.5,30 41.5,25.5 38.5,19.5 C 34.5,13 25,16 22.5,23.5 "
                   + "L 22.5,27 L 22.5,23.5 C 20,16 10.5,13 6.5,19.5 C 3.5,25.5 12.5,30 12.5,30 L 12.5,37"),
                detail("M 12.5,30 C 18,27 27,27 32.5,30"),
                detail("M 12.5,33.5 C 18,30.5 27,30.5 32.5,33.5"),
                detail("M 12.5,37 C 18,34 27,34 32.5,37"),
                bdetail("M 32,29.5 C 32,29.5 40.5,25.5 38.03,19.85 C 34.15,14 25,18 22.5,24.5 L 22.5,26.6 L 22.5,24.5 "
                      + "C 20,18 10.85,14 6.97,19.85 C 4.5,25.5 13,29.5 13,29.5")};
        }
    }

    // ====================================================================== SVG-Pfade

    /** Liest einen SVG-Pfad (M, L, H, V, C, S, Q, Z, jeweils absolut und relativ). */
    static Path2D path(String d) {
        Path2D.Double p = new Path2D.Double();
        java.util.List<String> tok = new java.util.ArrayList<String>();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("[MmLlHhVvCcSsQqZz]|-?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE]-?\\d+)?").matcher(d);
        while (m.find()) tok.add(m.group());
        int i = 0;
        char cmd = 'M';
        double cx = 0, cy = 0, sx = 0, sy = 0, lcx = 0, lcy = 0;
        char last = 0;
        while (i < tok.size()) {
            String t = tok.get(i);
            if (Character.isLetter(t.charAt(0))) { cmd = t.charAt(0); i++; }
            boolean rel = Character.isLowerCase(cmd);
            double ox = rel ? cx : 0, oy = rel ? cy : 0;
            switch (Character.toUpperCase(cmd)) {
                case 'M':
                    cx = ox + num(tok, i++); cy = oy + num(tok, i++);
                    p.moveTo(cx, cy); sx = cx; sy = cy;
                    cmd = rel ? 'l' : 'L';           // weitere Paare sind Linien
                    break;
                case 'L': cx = ox + num(tok, i++); cy = oy + num(tok, i++); p.lineTo(cx, cy); break;
                case 'H': cx = ox + num(tok, i++); p.lineTo(cx, cy); break;
                case 'V': cy = oy + num(tok, i++); p.lineTo(cx, cy); break;
                case 'C': {
                    double x1 = ox + num(tok, i++), y1 = oy + num(tok, i++), x2 = ox + num(tok, i++), y2 = oy + num(tok, i++);
                    cx = ox + num(tok, i++); cy = oy + num(tok, i++);
                    p.curveTo(x1, y1, x2, y2, cx, cy); lcx = x2; lcy = y2;
                    break;
                }
                case 'S': {
                    double x1 = (last == 'C' || last == 'S') ? 2 * cx - lcx : cx, y1 = (last == 'C' || last == 'S') ? 2 * cy - lcy : cy;
                    double x2 = ox + num(tok, i++), y2 = oy + num(tok, i++);
                    cx = ox + num(tok, i++); cy = oy + num(tok, i++);
                    p.curveTo(x1, y1, x2, y2, cx, cy); lcx = x2; lcy = y2;
                    break;
                }
                case 'Q': {
                    double x1 = ox + num(tok, i++), y1 = oy + num(tok, i++);
                    cx = ox + num(tok, i++); cy = oy + num(tok, i++);
                    p.quadTo(x1, y1, cx, cy);
                    break;
                }
                case 'Z': p.closePath(); cx = sx; cy = sy; break;
                default: i++; break;
            }
            last = Character.toUpperCase(cmd);
        }
        return p;
    }

    private static double num(java.util.List<String> tok, int i) { return Double.parseDouble(tok.get(i)); }
}
