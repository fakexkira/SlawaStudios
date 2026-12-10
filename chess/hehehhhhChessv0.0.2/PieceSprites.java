import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Fertig gerenderte Figuren als Bilder.
 *
 * Die Vektorfiguren (Verlaeufe, Schattierung, runde Konturen) sind teuer: 32 Figuren pro Bild
 * kosten ein Vielfaches eines einfachen Bildes. Jede Figur wird deshalb pro Satz, Farbe, Groesse,
 * Schatten und Bildschirm-Skalierung (z.B. 125 % unter Windows) nur einmal gezeichnet und danach
 * nur noch kopiert. Das Bild wird auf ganze Bildschirmpixel gesetzt und bleibt so gestochen scharf.
 */
final class PieceSprites {
    private PieceSprites() {}

    private static final int MAX_ENTRIES = 400;
    private static final java.util.Map<String, BufferedImage> CACHE =
            new java.util.LinkedHashMap<String, BufferedImage>(64, 0.75f, true) {
                @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, BufferedImage> e) { return size() > MAX_ENTRIES; }
            };

    static void draw(Graphics2D g, PieceType type, Side side, double x, double y, int size, boolean shadow, int set) {
        AffineTransform tx = g.getTransform();
        double sx = tx.getScaleX(), sy = tx.getScaleY();
        // Gedrehte, gespiegelte oder extrem skalierte Ausgabe (z.B. Druck): direkt zeichnen
        if (size <= 0 || tx.getShearX() != 0 || tx.getShearY() != 0 || sx <= 0 || sy <= 0 || Math.abs(sx - sy) > 1e-6 || sx > 4) {
            Ui.drawPieceDirect(g, type, side, x, y, size, shadow, set);
            return;
        }
        double scale = Math.round(sx * 100) / 100.0;
        int padPx = Math.max(2, (int) Math.ceil(size * 0.12 * scale));      // Rand in ganzen Bildschirmpixeln
        BufferedImage img = sprite(type, side, size, shadow, set, scale, padPx);
        // Zielposition in Bildschirmpixeln, auf ganze Pixel gerundet: 1:1-Kopie ohne Unschaerfe
        long devX = Math.round(sx * x + tx.getTranslateX()) - padPx, devY = Math.round(sy * y + tx.getTranslateY()) - padPx;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setTransform(AffineTransform.getTranslateInstance(devX, devY));
        g2.drawImage(img, 0, 0, null);
        g2.dispose();
    }

    private static BufferedImage sprite(PieceType type, Side side, int size, boolean shadow, int set, double scale, int padPx) {
        String key = set + ":" + type + ":" + side + ":" + size + ":" + shadow + ":" + scale;
        synchronized (CACHE) {
            BufferedImage img = CACHE.get(key);
            if (img != null) return img;
        }
        int px = (int) Math.ceil(size * scale) + 2 * padPx;
        BufferedImage img = new BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D ig = img.createGraphics();
        Ui.aa(ig);
        ig.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        ig.translate(padPx, padPx);
        ig.scale(scale, scale);
        Ui.drawPieceDirect(ig, type, side, 0, 0, size, shadow, set);
        ig.dispose();
        synchronized (CACHE) { CACHE.put(key, img); }
        return img;
    }

    /** Leert den Speicher (z.B. fuer Tests). */
    static void clear() { synchronized (CACHE) { CACHE.clear(); } }

    static int cached() { synchronized (CACHE) { return CACHE.size(); } }
}
