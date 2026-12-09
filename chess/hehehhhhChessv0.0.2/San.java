/** Erzeugt und liest Zugnotation im SAN-Format (z.B. Nxf7+, O-O, e8=Q). */
final class San {
    private San() {}

    static String format(GameState before, Move move) {
        return suffix(before, move, core(before, move, before.legalMoves()));
    }

    /** SAN ohne Schach-/Mattzeichen; legal = alle legalen Zuege der Stellung (zur Eindeutigkeit). */
    static String core(GameState before, Move move, java.util.List<Move> legal) {
        Piece moving = before.get(move.fromRow, move.fromCol);
        if (move.castle) return move.toCol == 6 ? "O-O" : "O-O-O";
        boolean capture = before.get(move.toRow, move.toCol) != null || move.enPassant;
        StringBuilder text = new StringBuilder();
        if (moving.getType() != PieceType.PAWN) {
            text.append(moving.getType().sanLetter());
            boolean ambiguous = false, sameFile = false, sameRank = false;
            for (Move other : legal) {
                Piece p = before.get(other.fromRow, other.fromCol);
                if ((other.fromRow != move.fromRow || other.fromCol != move.fromCol) && p != null
                        && p.getType() == moving.getType() && other.toRow == move.toRow && other.toCol == move.toCol) {
                    ambiguous = true; sameFile |= other.fromCol == move.fromCol; sameRank |= other.fromRow == move.fromRow;
                }
            }
            if (ambiguous) {
                if (!sameFile) text.append((char)('a' + move.fromCol));
                else if (!sameRank) text.append((char)('8' - move.fromRow));
                else text.append((char)('a' + move.fromCol)).append((char)('8' - move.fromRow));
            }
        } else if (capture) text.append((char)('a' + move.fromCol));
        if (capture) text.append('x');
        text.append(Move.square(move.toRow, move.toCol));
        if (move.promotion != null) text.append('=').append(move.promotion.sanLetter());
        return text.toString();
    }

    private static String suffix(GameState before, Move move, String text) {
        GameState after = before.copy(); after.makeMove(move);
        if (!after.isInCheck(after.getTurn())) return text;
        return text + (after.legalMoves().isEmpty() ? "#" : "+");
    }

    /**
     * Liest einen Zug in SAN (auch "0-0", "exd5", "Nbd7", "e8Q", Anmerkungen wie "!?" werden ignoriert)
     * oder in UCI-Notation (e2e4). Liefert null, wenn der Zug nicht legal ist.
     */
    static Move parse(GameState state, String text) {
        String t = clean(text);
        if (t.isEmpty()) return null;
        java.util.List<Move> legal = state.legalMoves();
        for (Move m : legal) if (clean(core(state, m, legal)).equals(t)) return m;
        if (t.matches("[a-h][1-8][a-h][1-8][qrbnQRBN]?")) return Move.fromUci(t.toLowerCase(), state);
        // Bauernschlag ohne "x" (z.B. "ed5") oder Figurzug ohne Eindeutigkeit-Fehler tolerieren
        for (Move m : legal) if (clean(core(state, m, legal)).replace("x", "").equals(t.replace("x", ""))) return m;
        return null;
    }

    private static String clean(String s) {
        String t = s.trim().replace("0-0-0", "O-O-O").replace("0-0", "O-O");
        t = t.replace("e.p.", "").replaceAll("[+#!?]", "");
        // deutsche Figurenbuchstaben (S, L, T, D) akzeptieren
        if (t.length() > 1 && "SLTD".indexOf(t.charAt(0)) >= 0 && !t.startsWith("O")) {
            char c = t.charAt(0);
            t = (c == 'S' ? 'N' : c == 'L' ? 'B' : c == 'T' ? 'R' : 'Q') + t.substring(1);
        }
        // Umwandlung ohne "=" (e8Q) normalisieren
        if (t.matches(".*[a-h][18][QRBN]$") && !t.contains("=")) t = t.substring(0, t.length() - 1) + "=" + t.charAt(t.length() - 1);
        return t;
    }
}
