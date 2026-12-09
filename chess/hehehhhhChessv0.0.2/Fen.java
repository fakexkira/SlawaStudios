/** Liest und schreibt Stellungen im FEN-Format. */
final class Fen {
    private Fen() {}
    static String encode(GameState s) {
        StringBuilder f = new StringBuilder();
        for (int r = 0; r < 8; r++) {
            int empty = 0;
            for (int c = 0; c < 8; c++) {
                Piece p = s.get(r, c);
                if (p == null) { empty++; continue; }
                if (empty > 0) { f.append(empty); empty = 0; }
                f.append(pieceChar(p));
            }
            if (empty > 0) f.append(empty);
            if (r < 7) f.append('/');
        }
        f.append(s.getTurn() == Side.WHITE ? " w " : " b ").append(s.castlingText()).append(' ');
        f.append(s.getEnPassantRow() < 0 ? "-" : Move.square(s.getEnPassantRow(), s.getEnPassantCol()));
        return f.append(' ').append(s.getHalfmoveClock()).append(' ').append(s.getFullmoveNumber()).toString();
    }
    static GameState decode(String fen) {
        String[] x = fen.trim().split("\\s+");
        if (x.length < 4) throw new IllegalArgumentException("Ungueltige FEN");
        GameState s = new GameState(); s.clearForFen(); s.startFenForFen(fen.trim()); String[] rows = x[0].split("/");
        if (rows.length != 8) throw new IllegalArgumentException("Ungueltige FEN");
        for (int r = 0; r < 8; r++) {
            int c = 0;
            for (int i = 0; i < rows[r].length(); i++) {
                char ch = rows[r].charAt(i);
                if (Character.isDigit(ch)) c += ch - '0'; else s.putForFen(r, c++, fromChar(ch));
            }
            if (c != 8) throw new IllegalArgumentException("Ungueltige FEN-Zeile");
        }
        int er = -1, ec = -1;
        if (!x[3].equals("-")) { ec = x[3].charAt(0) - 'a'; er = '8' - x[3].charAt(1); }
        s.metadataForFen(x[1].equals("w") ? Side.WHITE : Side.BLACK, x[2], er, ec,
                x.length > 4 ? Integer.parseInt(x[4]) : 0, x.length > 5 ? Integer.parseInt(x[5]) : 1);
        return s;
    }
    static char pieceChar(Piece p) {
        char ch;
        switch (p.getType()) {
            case KING: ch='k'; break; case QUEEN: ch='q'; break; case ROOK: ch='r'; break;
            case BISHOP: ch='b'; break; case KNIGHT: ch='n'; break; default: ch='p';
        }
        return p.getSide() == Side.WHITE ? Character.toUpperCase(ch) : ch;
    }
    private static Piece fromChar(char ch) {
        Side side = Character.isUpperCase(ch) ? Side.WHITE : Side.BLACK;
        switch (Character.toLowerCase(ch)) {
            case 'k': return new Piece(PieceType.KING, side); case 'q': return new Piece(PieceType.QUEEN, side);
            case 'r': return new Piece(PieceType.ROOK, side); case 'b': return new Piece(PieceType.BISHOP, side);
            case 'n': return new Piece(PieceType.KNIGHT, side); case 'p': return new Piece(PieceType.PAWN, side);
            default: throw new IllegalArgumentException("Ungueltige FEN-Figur");
        }
    }
}
