public final class Piece {
    private PieceType type;
    private final Side side;

    public Piece(PieceType type, Side side) {
        this.type = type;
        this.side = side;
    }

    public PieceType getType() { return type; }
    public Side getSide() { return side; }
    public void promoteTo(PieceType newType) { type = newType; }
    public Piece copy() { return new Piece(type, side); }

    public String symbol() {
        String white = "♔♕♖♗♘♙";
        String black = "♚♛♜♝♞♟";
        int i;
        switch (type) {
            case KING: i = 0; break;
            case QUEEN: i = 1; break;
            case ROOK: i = 2; break;
            case BISHOP: i = 3; break;
            case KNIGHT: i = 4; break;
            default: i = 5;
        }
        return String.valueOf((side == Side.WHITE ? white : black).charAt(i));
    }
}
