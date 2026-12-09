/**
 * Spielstil der KI.
 *
 * toleranceCp: um wie viele Centipawns ein Zug schlechter als der objektiv beste sein darf,
 * wenn er dafuer angriffslustiger ist (nur gegen Menschen; gegen Engines wird nie abgewichen).
 */
public enum PlayStyle {
    SOLID("Solide - immer der objektiv beste Zug", 0, 1, 0, 0),
    AGGRESSIVE("Aggressiv - Angriff, Opfer, keine Damentausche", 35, 4, 45, 25),
    GAMBIT_CHAOS("Gambit-Chaos - wilde Gambits, Opfer um jeden Preis", 95, 5, 90, 60);

    public final String label;
    public final int toleranceCp;
    public final int multiPv;
    /** 0..100: Gewicht des Koenigsangriffs in der internen Engine. */
    public final int aggression;
    /** Centipawns: so sehr vermeidet die KI Remis. */
    public final int contempt;

    PlayStyle(String label, int toleranceCp, int multiPv, int aggression, int contempt) {
        this.label = label;
        this.toleranceCp = toleranceCp;
        this.multiPv = multiPv;
        this.aggression = aggression;
        this.contempt = contempt;
    }

    @Override public String toString() { return label; }
}
