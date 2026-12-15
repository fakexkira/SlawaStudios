/** Ergebnis einer Zugwahl der KI inklusive Erklaerung fuer die Anzeige. */
final class Decision {
    Move move;
    String source = "";          // "Buch", "Eigene Engine", "Stockfish 16", ...
    String opening = "";         // Name der Buchlinie
    String note = "";            // z.B. "Figurenopfer, Koenigsangriff"
    Integer scoreCp;             // aus Sicht der KI (null = unbekannt)
    Integer mateIn;              // > 0: KI setzt matt, < 0: KI wird matt
    int depth;
    String pv = "";
    int deviationCp;             // wie viel schlechter als der beste Zug (Stil)
    PlayStyle style;             // tatsaechlich gespielter Stil (bei "Automatisch" der gewaehlte)
    String styleReason;          // != null: "Automatisch" hat gerade den Stil gewechselt
    String taunt;                // freche Sprechblase (Ragebait-Taktiker)
    Integer opponentLossCp;      // so viel hat der letzte Gegnerzug gekostet (falls gemessen)
    /** Die KI gibt auf (Stellung hoffnungslos). move ist trotzdem gesetzt. */
    boolean resign;
    /** So lange sollte der Zug insgesamt "gedacht" wirken (ms, 0 = egal). Klare Zuege kurz, schwierige laenger. */
    long feelMs;
}
