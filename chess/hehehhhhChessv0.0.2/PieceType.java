public enum PieceType {
    KING('K', 20000), QUEEN('Q', 900), ROOK('R', 500),
    BISHOP('B', 330), KNIGHT('N', 320), PAWN('P', 100);

    private final char sanLetter;
    private final int centipawns;

    PieceType(char sanLetter, int centipawns) {
        this.sanLetter = sanLetter;
        this.centipawns = centipawns;
    }

    public char sanLetter() { return sanLetter; }
    public int centipawns() { return centipawns; }
}
