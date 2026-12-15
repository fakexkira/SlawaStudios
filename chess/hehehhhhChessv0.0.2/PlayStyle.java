/**
 * Spielstil der KI.
 *
 * toleranceCp: um wie viele Centipawns ein Zug schlechter als der objektiv beste sein darf,
 * wenn er dafuer besser zum Stil passt (nur gegen Menschen; gegen Engines wird nie abgewichen).
 *
 * Die ersten drei Stile (Automatisch, Aggressiv, Gambit-Chaos) arbeiten wie bisher: Stilzuege nur bei
 * voller Staerke, Buch = seltene Gambits. Die neuen Stile formen das Spiel auf jeder Stockfish-Stufe
 * (ab 1320 Elo), haben ein eigenes Repertoire und eigene Vorlieben im Mittel- und Endspiel
 * (siehe StyleScorer).
 */
public enum PlayStyle {
    /** Automatisch: liest den Gegner und spielt mit dem passenden Stil (siehe OpponentProfiler). Gegen Engines reine Engine. */
    SOLID("Automatisch - liest deine Zuege und waehlt den passenden Stil", "Automatisch", "passt sich an",
            Book.NONE, 0, 1, 0, 0, true,
            "Beobachtet, wie du spielst, und stellt sich darauf ein: Wer wild angreift, bekommt den Verteidiger, "
            + "wer passiv mauert, den Angreifer, wer gern tauscht, den Endspiel-Spezialisten, wer patzt, den Ragebait-Taktiker, "
            + "und wer genau spielt, die reine Engine. Der aktuelle Stil steht unter dem Namen der KI. "
            + "Gegen Engines spielt er immer die objektiv besten Zuege."),
    AGGRESSIVE("Aggressiv - Angriff, Opfer, keine Damentausche", 35, 4, 45, 25),
    GAMBIT_CHAOS("Gambit-Chaos - die wildesten Gambits, Opfer nur wenn sie halten", 60, 5, 90, 60),

    BEGINNER_GAMBITS("Anfaenger-Gambits - Koenigsgambit, Fried Liver, Stafford und Co.", "Anfaenger", "Klassiker",
            Book.CLASSIC, 40, 4, 40, 20, false,
            "Spielt die bekannten Gambits und Fallen, die jeder Vereinsspieler kennt: Koenigsgambit, Daenisch, Evans, "
            + "Fried Liver, Smith-Morra, Blackmar-Diemer, Stafford, Englund, Albin, Budapester. Danach frisch drauflos angreifen."),
    DEFENSIVE("Verteidiger - sicherer Koenig, Festung, wenig Risiko", "Verteidiger", "Petrosjan",
            Book.THEORY, 25, 4, 0, -10, true,
            "Rochiert frueh, deckt bedrohte Figuren, tauscht in Vorteil ab und schwaecht nie die eigene Koenigsstellung. "
            + "Repertoire: Caro-Kann, Slawisch, Berliner, Petroff, Londoner System."),
    POSITIONAL("Positionsspieler - Struktur, Vorposten, langsamer Druck", "Positionell", "Karpow",
            Book.THEORY, 25, 4, 10, 15, true,
            "Entwickelt harmonisch, besetzt das Zentrum und Vorposten, behaelt das Laeuferpaar und vermeidet Bauernschwaechen. "
            + "Repertoire: Katalanisch, Spanisch, Englisch, Damenindisch, Nimzoindisch."),
    TACTICIAN("Taktiker - Ragebait: Fallen, Damenjagd, Troll-Zuege", "Taktiker", "Troll",
            Book.THEORY, 55, 6, 70, 60, false,
            "Spielt so nervig wie moeglich - aber gewinnt trotzdem: Bongcloud, Parham-Angriff mit Schaefermatt-Falle, "
            + "Grob, Stafford und Englund-Fallen, jagt deine Dame, gabelt, fesselt, schnappt Bauern, verweigert jeden Tausch, "
            + "schiebt den h-Bauern, verwandelt in Springer statt Dame und setzt am liebsten mit Bauer oder Springer matt. "
            + "Kommentiert seine Zuege frech. Gegen Engines spielt er normal stark."),
    OPENING_EXPERT("Theoretiker - lange Hauptvarianten, dann sauberes Spiel", "Theoretiker", "Eroeffnung",
            Book.THEORY, 10, 3, 10, 10, true,
            "Kennt jede Hauptvariante bis tief ins Mittelspiel (alle Theorie-Linien des Trainings) und spielt danach "
            + "praktisch fehlerfrei. Ideal, um Eroeffnungen gegen korrekte Theorie zu testen."),
    MIDDLEGAME("Mittelspiel-Kaempfer - Figuren behalten, Initiative, Raum", "Mittelspiel", "Kasparow",
            Book.THEORY, 35, 4, 45, 35, false,
            "Vermeidet fruehe Abtausche und Damentausch, gewinnt Raum im Zentrum und haelt die Initiative. "
            + "Repertoire: Koenigsindisch, Gruenfeld, offenes Sizilianisch, Spanisch."),
    ENDGAME("Endspiel-Spezialist - tauscht ab, Freibauern, aktiver Koenig", "Endspiel", "Capablanca",
            Book.THEORY, 30, 4, 0, 20, true,
            "Tauscht gern ab (besonders die Damen), wenn die Stellung nicht schlechter wird, schiebt Freibauern und "
            + "aktiviert den Koenig. Repertoire: Abtauschvarianten, Berliner Endspiel, Petroff, Slawisch.");

    /** Welches Eroeffnungsbuch der Stil nutzt. */
    enum Book { NONE, ALIEN, CLASSIC, THEORY }

    public final String label;
    /** Kurzname fuer Kacheln und Anzeige. */
    public final String shortName;
    /** Untertitel: Vorbild oder Schwerpunkt. */
    public final String persona;
    public final String description;
    public final Book book;
    public final int toleranceCp;
    public final int multiPv;
    /** 0..100: Gewicht des Koenigsangriffs in der internen Engine. */
    public final int aggression;
    /** Centipawns: so sehr vermeidet die KI Remis. */
    public final int contempt;
    /** Nimmt ein Remisangebot in ausgeglichener Stellung an (wie "Solide"). */
    public final boolean drawFriendly;

    PlayStyle(String label, int toleranceCp, int multiPv, int aggression, int contempt) {
        this(label, label.split(" - ")[0],
                label.startsWith("Solide") ? "Engine pur" : label.startsWith("Aggressiv") ? "Alien-Stil" : "wilde Opfer",
                label.contains("Gambit") || label.startsWith("Aggressiv") ? Book.ALIEN : Book.NONE,
                toleranceCp, multiPv, aggression, contempt, false,
                label.startsWith("Solide") ? "Spielt immer den objektiv besten Zug der Engine, ohne Buch und ohne Stilabweichung."
                : label.startsWith("Aggressiv") ? "Koenigsgambit, Evans, Daenisch, Smith-Morra, Blackmar-Diemer, Marshall, Albin, Englund, "
                + "Benko und seltene Alien-Gambits - danach Koenigsangriff, keine Damentausche, Opfer nur wenn sie halten."
                : "Die wildesten Gambits aus dem Buch (Allgaier, Hamppe-Allgaier, Lettisch, Traxler, Fritz, Halloween, Englund, "
                + "Blackmar-Diemer ...), danach maximaler Koenigsangriff. Opfer nur, wenn die Engine sie nachgerechnet hat.");
    }

    PlayStyle(String label, String shortName, String persona, Book book, int toleranceCp, int multiPv,
              int aggression, int contempt, boolean drawFriendly, String description) {
        this.label = label; this.shortName = shortName; this.persona = persona; this.book = book;
        this.toleranceCp = toleranceCp; this.multiPv = multiPv; this.aggression = aggression; this.contempt = contempt;
        this.drawFriendly = drawFriendly || "Solide".equals(shortName); this.description = description;
    }

    /** Die drei urspruenglichen Stile (Verhalten unveraendert: Stilzuege nur bei voller Staerke). */
    boolean classic() { return this == SOLID || this == AGGRESSIVE || this == GAMBIT_CHAOS; }

    @Override public String toString() { return label; }
}
