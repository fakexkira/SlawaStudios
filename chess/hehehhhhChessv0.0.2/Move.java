public final class Move {
    public final int fromRow, fromCol, toRow, toCol;
    public final PieceType promotion;
    public final boolean enPassant;
    public final boolean castle;

    public Move(int fromRow, int fromCol, int toRow, int toCol) {
        this(fromRow, fromCol, toRow, toCol, null, false, false);
    }

    public Move(int fromRow, int fromCol, int toRow, int toCol,
                PieceType promotion, boolean enPassant, boolean castle) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.promotion = promotion;
        this.enPassant = enPassant;
        this.castle = castle;
    }

    public String toUci() {
        String text = square(fromRow, fromCol) + square(toRow, toCol);
        if (promotion != null) text += Character.toLowerCase(promotion.sanLetter());
        return text;
    }

    public static String square(int row, int col) {
        return "" + (char) ('a' + col) + (char) ('8' - row);
    }

    public static Move fromUci(String uci, GameState state) {
        if (uci == null || uci.length() < 4) return null;
        int fc = uci.charAt(0) - 'a';
        int fr = '8' - uci.charAt(1);
        int tc = uci.charAt(2) - 'a';
        int tr = '8' - uci.charAt(3);
        PieceType promotion = null;
        if (uci.length() >= 5) {
            char p = Character.toLowerCase(uci.charAt(4));
            promotion = p == 'r' ? PieceType.ROOK : p == 'b' ? PieceType.BISHOP
                    : p == 'n' ? PieceType.KNIGHT : PieceType.QUEEN;
        }
        for (Move move : state.legalMoves()) {
            if (move.fromRow == fr && move.fromCol == fc && move.toRow == tr
                    && move.toCol == tc && move.promotion == promotion) return move;
        }
        return null;
    }

    @Override public String toString() { return toUci(); }
}
