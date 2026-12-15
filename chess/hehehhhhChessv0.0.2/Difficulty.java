/** Spielstaerken. Die eigene Engine spielt jede Stufe menschlich (EngineBrain); Stockfish ist optional. */
public enum Difficulty {
    BEGINNER_300("300 Elo - Anfaenger", 300),
    CASUAL_800("800 Elo - Gelegenheitsspieler", 800),
    CLUB_1200("1200 Elo - Clubspieler", 1200),
    STRONG_1600("1600 Elo - Starker Clubspieler", 1600),
    EXPERT_2000("2000 Elo - Experte", 2000),
    MASTER_2400("2400 Elo - Meister", 2400),
    GM_2800("2800 Elo - Weltklasse", 2800),
    MAXIMUM("Maximum - volle Engine-Staerke", 3600),
    CUSTOM("Eigene Elo (Einstellungen)", -1);

    public final String label;
    public final int elo;

    Difficulty(String label, int elo) {
        this.label = label;
        this.elo = elo;
    }

    /** Tatsaechliche Elo, bei CUSTOM aus den Einstellungen. */
    public int effectiveElo(int customElo) { return this == CUSTOM ? customElo : elo; }

    /** Volle Staerke ohne Begrenzung? */
    public boolean isMaximum(int customElo) { return effectiveElo(customElo) >= 3190; }

    @Override public String toString() { return label; }
}
