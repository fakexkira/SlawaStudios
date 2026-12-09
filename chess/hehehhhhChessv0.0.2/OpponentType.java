/**
 * Gegen wen spielt die KI?
 *
 * HUMAN:  Druck machen - Gambits, Opfer, Fallen, komplizierte Stellungen.
 * ENGINE: maximale Genauigkeit. Nur korrekte Eroeffnungen, keine bewussten Abweichungen
 *         vom besten Zug (z.B. gegen den Maximum-Bot von chess.com).
 */
public enum OpponentType {
    HUMAN("Mensch - Druck und Opfer"),
    ENGINE("Engine/Bot - maximale Genauigkeit");

    public final String label;

    OpponentType(String label) { this.label = label; }

    @Override public String toString() { return label; }
}
