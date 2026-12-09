import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GameState {
    private final Piece[][] board = new Piece[8][8];
    private Side turn = Side.WHITE;
    private int enPassantRow = -1, enPassantCol = -1;
    private boolean whiteKingSide = true, whiteQueenSide = true;
    private boolean blackKingSide = true, blackQueenSide = true;
    private int halfmoveClock, fullmoveNumber = 1;
    private final List<Piece> capturedByWhite = new ArrayList<Piece>();
    private final List<Piece> capturedByBlack = new ArrayList<Piece>();
    private final Map<String, Integer> repetitions = new HashMap<String, Integer>();
    private final List<String> moveHistory = new ArrayList<String>();
    private boolean fromInitialPosition = true;
    private String startFen = START_FEN;
    public static final String START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    public static GameState initial() {
        GameState s = new GameState();
        PieceType[] back = {PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP,
                PieceType.QUEEN, PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK};
        for (int c = 0; c < 8; c++) {
            s.board[0][c] = new Piece(back[c], Side.BLACK);
            s.board[1][c] = new Piece(PieceType.PAWN, Side.BLACK);
            s.board[6][c] = new Piece(PieceType.PAWN, Side.WHITE);
            s.board[7][c] = new Piece(back[c], Side.WHITE);
        }
        s.recordPosition();
        return s;
    }

    public GameState copy() {
        GameState s = new GameState();
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++)
            if (board[r][c] != null) s.board[r][c] = board[r][c].copy();
        s.turn = turn; s.enPassantRow = enPassantRow; s.enPassantCol = enPassantCol;
        s.whiteKingSide = whiteKingSide; s.whiteQueenSide = whiteQueenSide;
        s.blackKingSide = blackKingSide; s.blackQueenSide = blackQueenSide;
        s.halfmoveClock = halfmoveClock; s.fullmoveNumber = fullmoveNumber;
        for (Piece p : capturedByWhite) s.capturedByWhite.add(p.copy());
        for (Piece p : capturedByBlack) s.capturedByBlack.add(p.copy());
        s.repetitions.putAll(repetitions);
        s.moveHistory.addAll(moveHistory); s.fromInitialPosition = fromInitialPosition;
        s.startFen = startFen;
        return s;
    }

    public Piece get(int r, int c) { return inside(r, c) ? board[r][c] : null; }
    public Side getTurn() { return turn; }
    public int getEnPassantRow() { return enPassantRow; }
    public int getEnPassantCol() { return enPassantCol; }
    public int getHalfmoveClock() { return halfmoveClock; }
    public int getFullmoveNumber() { return fullmoveNumber; }
    public boolean canCastleWhiteKingSide() { return whiteKingSide; }
    public boolean canCastleWhiteQueenSide() { return whiteQueenSide; }
    public boolean canCastleBlackKingSide() { return blackKingSide; }
    public boolean canCastleBlackQueenSide() { return blackQueenSide; }
    public List<Piece> capturedByWhite() { return copyPieces(capturedByWhite); }
    public List<Piece> capturedByBlack() { return copyPieces(capturedByBlack); }

    private List<Piece> copyPieces(List<Piece> source) {
        List<Piece> result = new ArrayList<Piece>();
        for (Piece p : source) result.add(p.copy());
        return result;
    }

    public List<Move> legalMoves() {
        List<Move> pseudo = new ArrayList<Move>();
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = board[r][c];
            if (p != null && p.getSide() == turn) addPseudoMoves(r, c, pseudo);
        }
        List<Move> legal = new ArrayList<Move>();
        Side moving = turn;
        for (Move m : pseudo) {
            GameState next = copy();
            next.applyMove(m, false);
            if (!next.isInCheck(moving)) legal.add(m);
        }
        return legal;
    }

    public List<Move> legalMovesFrom(int row, int col) {
        List<Move> result = new ArrayList<Move>();
        for (Move m : legalMoves()) if (m.fromRow == row && m.fromCol == col) result.add(m);
        return result;
    }

    public void makeMove(Move move) { applyMove(move, true); }

    private void applyMove(Move m, boolean record) {
        Piece moving = board[m.fromRow][m.fromCol];
        if (moving == null) throw new IllegalArgumentException("Kein Stein auf dem Startfeld");
        Piece captured;
        int capturedRow = m.toRow, capturedCol = m.toCol;
        if (m.enPassant) {
            capturedRow = moving.getSide() == Side.WHITE ? m.toRow + 1 : m.toRow - 1;
            captured = board[capturedRow][capturedCol];
            board[capturedRow][capturedCol] = null;
        } else captured = board[m.toRow][m.toCol];

        updateCastlingRights(moving, m.fromRow, m.fromCol, captured, capturedRow, capturedCol);
        board[m.toRow][m.toCol] = moving;
        board[m.fromRow][m.fromCol] = null;
        if (m.castle) {
            int rookFrom = m.toCol == 6 ? 7 : 0, rookTo = m.toCol == 6 ? 5 : 3;
            board[m.toRow][rookTo] = board[m.toRow][rookFrom];
            board[m.toRow][rookFrom] = null;
        }
        if (m.promotion != null) moving.promoteTo(m.promotion);
        if (record && captured != null)
            (moving.getSide() == Side.WHITE ? capturedByWhite : capturedByBlack).add(captured.copy());

        boolean pawnMove = moving.getType() == PieceType.PAWN || m.promotion != null;
        halfmoveClock = pawnMove || captured != null ? 0 : halfmoveClock + 1;
        enPassantRow = enPassantCol = -1;
        if (moving.getType() == PieceType.PAWN && Math.abs(m.toRow - m.fromRow) == 2) {
            enPassantRow = (m.fromRow + m.toRow) / 2; enPassantCol = m.fromCol;
        }
        if (turn == Side.BLACK) fullmoveNumber++;
        turn = turn.opposite();
        if (record) { moveHistory.add(m.toUci()); recordPosition(); }
    }

    private void updateCastlingRights(Piece moving, int fr, int fc, Piece captured, int cr, int cc) {
        if (moving.getType() == PieceType.KING) {
            if (moving.getSide() == Side.WHITE) { whiteKingSide = false; whiteQueenSide = false; }
            else { blackKingSide = false; blackQueenSide = false; }
        }
        if (moving.getType() == PieceType.ROOK) removeRookRight(moving.getSide(), fr, fc);
        if (captured != null && captured.getType() == PieceType.ROOK) removeRookRight(captured.getSide(), cr, cc);
    }

    private void removeRookRight(Side side, int row, int col) {
        if (side == Side.WHITE && row == 7 && col == 0) whiteQueenSide = false;
        if (side == Side.WHITE && row == 7 && col == 7) whiteKingSide = false;
        if (side == Side.BLACK && row == 0 && col == 0) blackQueenSide = false;
        if (side == Side.BLACK && row == 0 && col == 7) blackKingSide = false;
    }

    public boolean isInCheck(Side side) {
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = board[r][c];
            if (p != null && p.getSide() == side && p.getType() == PieceType.KING)
                return isAttacked(r, c, side.opposite());
        }
        return true;
    }

    public boolean isAttacked(int row, int col, Side by) {
        int pawnRow = by == Side.WHITE ? row + 1 : row - 1;
        for (int dc : new int[]{-1, 1}) {
            Piece p = get(pawnRow, col + dc);
            if (p != null && p.getSide() == by && p.getType() == PieceType.PAWN) return true;
        }
        int[][] knight = {{1,2},{2,1},{2,-1},{1,-2},{-1,-2},{-2,-1},{-2,1},{-1,2}};
        for (int[] d : knight) {
            Piece p = get(row + d[0], col + d[1]);
            if (p != null && p.getSide() == by && p.getType() == PieceType.KNIGHT) return true;
        }
        for (int[] d : new int[][]{{1,1},{1,-1},{-1,1},{-1,-1}})
            if (rayAttacked(row, col, d[0], d[1], by, PieceType.BISHOP)) return true;
        for (int[] d : new int[][]{{1,0},{-1,0},{0,1},{0,-1}})
            if (rayAttacked(row, col, d[0], d[1], by, PieceType.ROOK)) return true;
        for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++) {
            if (dr == 0 && dc == 0) continue;
            Piece p = get(row + dr, col + dc);
            if (p != null && p.getSide() == by && p.getType() == PieceType.KING) return true;
        }
        return false;
    }

    private boolean rayAttacked(int row, int col, int dr, int dc, Side by, PieceType type) {
        row += dr; col += dc;
        while (inside(row, col)) {
            Piece p = board[row][col];
            if (p != null) return p.getSide() == by && (p.getType() == type || p.getType() == PieceType.QUEEN);
            row += dr; col += dc;
        }
        return false;
    }

    public GameResult result() {
        List<Move> legal = legalMoves();
        if (legal.isEmpty()) {
            if (isInCheck(turn)) return new GameResult(
                    turn == Side.WHITE ? GameResult.Kind.BLACK_WINS : GameResult.Kind.WHITE_WINS, "Schachmatt");
            return new GameResult(GameResult.Kind.DRAW, "Patt");
        }
        if (isDeadPosition()) return new GameResult(GameResult.Kind.DRAW, "Unzureichendes Mattmaterial");
        if (halfmoveClock >= 100) return new GameResult(GameResult.Kind.DRAW, "50-Zuege-Regel");
        Integer count = repetitions.get(positionKey());
        if (count != null && count >= 3)
            return new GameResult(GameResult.Kind.DRAW, "Dreifache Stellungswiederholung");
        return GameResult.ONGOING;
    }

    public boolean isDeadPosition() {
        List<int[]> bishops = new ArrayList<int[]>();
        int minors = 0;
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = board[r][c];
            if (p == null || p.getType() == PieceType.KING) continue;
            if (p.getType() == PieceType.PAWN || p.getType() == PieceType.ROOK || p.getType() == PieceType.QUEEN)
                return false;
            minors++;
            if (p.getType() == PieceType.BISHOP) bishops.add(new int[]{r, c});
        }
        if (minors <= 1) return true;
        if (bishops.size() == minors) {
            int color = (bishops.get(0)[0] + bishops.get(0)[1]) & 1;
            for (int[] square : bishops) if (((square[0] + square[1]) & 1) != color) return false;
            return true;
        }
        return false;
    }

    public boolean hasMatingMaterial(Side side) {
        int bishops = 0, knights = 0;
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            Piece p = board[r][c];
            if (p == null || p.getSide() != side) continue;
            if (p.getType() == PieceType.PAWN || p.getType() == PieceType.ROOK || p.getType() == PieceType.QUEEN)
                return true;
            if (p.getType() == PieceType.BISHOP) bishops++;
            if (p.getType() == PieceType.KNIGHT) knights++;
        }
        return bishops >= 2 || (bishops >= 1 && knights >= 1) || knights >= 3;
    }

    public String positionKey() {
        StringBuilder key = new StringBuilder();
        for (int r = 0; r < 8; r++) {
            int empty = 0;
            for (int c = 0; c < 8; c++) {
                Piece p = board[r][c];
                if (p == null) { empty++; continue; }
                if (empty > 0) { key.append(empty); empty = 0; }
                key.append(Fen.pieceChar(p));
            }
            if (empty > 0) key.append(empty);
            if (r < 7) key.append('/');
        }
        key.append(turn == Side.WHITE ? " w " : " b ").append(castlingText()).append(' ');
        key.append(hasEffectiveEnPassant() ? Move.square(enPassantRow, enPassantCol) : "-");
        return key.toString();
    }

    private boolean hasEffectiveEnPassant() {
        if (enPassantRow < 0) return false;
        int pawnRow = turn == Side.WHITE ? enPassantRow + 1 : enPassantRow - 1;
        for (int dc : new int[]{-1, 1}) {
            Piece p = get(pawnRow, enPassantCol + dc);
            if (p != null && p.getSide() == turn && p.getType() == PieceType.PAWN) return true;
        }
        return false;
    }

    public String castlingText() {
        String s = "";
        if (whiteKingSide) s += "K"; if (whiteQueenSide) s += "Q";
        if (blackKingSide) s += "k"; if (blackQueenSide) s += "q";
        return s.length() == 0 ? "-" : s;
    }

    /** FEN der Ausgangsstellung dieser Partie (Startstellung oder geladene FEN). */
    public String getStartFen() { return startFen; }
    /** Alle bisher gespielten Zuege in UCI-Notation. */
    public List<String> getMoveHistory() { return new ArrayList<String>(moveHistory); }
    public boolean isFromInitialPosition() { return fromInitialPosition; }
    public int plyCount() { return moveHistory.size(); }

    public String uciPositionCommand() {
        StringBuilder command = new StringBuilder(fromInitialPosition ? "position startpos" : "position fen " + startFen);
        if (!moveHistory.isEmpty()) {
            command.append(" moves");
            for (String move : moveHistory) command.append(' ').append(move);
        }
        return command.toString();
    }

    private void recordPosition() {
        String key = positionKey();
        Integer count = repetitions.get(key);
        repetitions.put(key, count == null ? 1 : count + 1);
    }

    private void addPseudoMoves(int row, int col, List<Move> out) {
        Piece p = board[row][col];
        if (p.getType() == PieceType.PAWN) addPawnMoves(row, col, out);
        else if (p.getType() == PieceType.KNIGHT) {
            int[][] d = {{1,2},{2,1},{2,-1},{1,-2},{-1,-2},{-2,-1},{-2,1},{-1,2}};
            for (int[] x : d) addStep(row, col, row + x[0], col + x[1], out);
        } else if (p.getType() == PieceType.BISHOP)
            addSlides(row, col, out, new int[][]{{1,1},{1,-1},{-1,1},{-1,-1}});
        else if (p.getType() == PieceType.ROOK)
            addSlides(row, col, out, new int[][]{{1,0},{-1,0},{0,1},{0,-1}});
        else if (p.getType() == PieceType.QUEEN)
            addSlides(row, col, out, new int[][]{{1,1},{1,-1},{-1,1},{-1,-1},{1,0},{-1,0},{0,1},{0,-1}});
        else {
            for (int dr = -1; dr <= 1; dr++) for (int dc = -1; dc <= 1; dc++)
                if (dr != 0 || dc != 0) addStep(row, col, row + dr, col + dc, out);
            addCastles(row, col, out);
        }
    }

    private void addPawnMoves(int row, int col, List<Move> out) {
        Piece pawn = board[row][col];
        int d = pawn.getSide() == Side.WHITE ? -1 : 1;
        int start = pawn.getSide() == Side.WHITE ? 6 : 1;
        int promotionRow = pawn.getSide() == Side.WHITE ? 0 : 7;
        if (inside(row + d, col) && get(row + d, col) == null) {
            addPawnMove(row, col, row + d, col, promotionRow, out);
            if (row == start && get(row + 2 * d, col) == null)
                out.add(new Move(row, col, row + 2 * d, col));
        }
        for (int dc : new int[]{-1, 1}) {
            int nr = row + d, nc = col + dc;
            Piece target = get(nr, nc);
            if (target != null && target.getSide() != pawn.getSide())
                addPawnMove(row, col, nr, nc, promotionRow, out);
            if (nr == enPassantRow && nc == enPassantCol)
                out.add(new Move(row, col, nr, nc, null, true, false));
        }
    }

    private void addPawnMove(int fr, int fc, int tr, int tc, int promotionRow, List<Move> out) {
        if (tr != promotionRow) { out.add(new Move(fr, fc, tr, tc)); return; }
        out.add(new Move(fr, fc, tr, tc, PieceType.QUEEN, false, false));
        out.add(new Move(fr, fc, tr, tc, PieceType.ROOK, false, false));
        out.add(new Move(fr, fc, tr, tc, PieceType.BISHOP, false, false));
        out.add(new Move(fr, fc, tr, tc, PieceType.KNIGHT, false, false));
    }

    private void addStep(int fr, int fc, int tr, int tc, List<Move> out) {
        if (!inside(tr, tc)) return;
        Piece target = board[tr][tc];
        if (target == null || target.getSide() != board[fr][fc].getSide())
            out.add(new Move(fr, fc, tr, tc));
    }

    private void addSlides(int row, int col, List<Move> out, int[][] directions) {
        for (int[] d : directions) {
            int nr = row + d[0], nc = col + d[1];
            while (inside(nr, nc)) {
                Piece target = board[nr][nc];
                if (target == null) out.add(new Move(row, col, nr, nc));
                else {
                    if (target.getSide() != board[row][col].getSide()) out.add(new Move(row, col, nr, nc));
                    break;
                }
                nr += d[0]; nc += d[1];
            }
        }
    }

    private void addCastles(int row, int col, List<Move> out) {
        Piece king = board[row][col];
        Side side = king.getSide();
        if (isInCheck(side)) return;
        boolean kingSide = side == Side.WHITE ? whiteKingSide : blackKingSide;
        boolean queenSide = side == Side.WHITE ? whiteQueenSide : blackQueenSide;
        if (kingSide && board[row][5] == null && board[row][6] == null
                && rookPresent(side, row, 7) && !isAttacked(row, 5, side.opposite())
                && !isAttacked(row, 6, side.opposite()))
            out.add(new Move(row, col, row, 6, null, false, true));
        if (queenSide && board[row][1] == null && board[row][2] == null && board[row][3] == null
                && rookPresent(side, row, 0) && !isAttacked(row, 3, side.opposite())
                && !isAttacked(row, 2, side.opposite()))
            out.add(new Move(row, col, row, 2, null, false, true));
    }

    private boolean rookPresent(Side side, int row, int col) {
        Piece p = board[row][col];
        return p != null && p.getSide() == side && p.getType() == PieceType.ROOK;
    }

    static boolean inside(int row, int col) { return row >= 0 && row < 8 && col >= 0 && col < 8; }

    void clearForFen() {
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) board[r][c] = null;
        capturedByWhite.clear(); capturedByBlack.clear(); repetitions.clear(); moveHistory.clear();
        fromInitialPosition = false;
    }
    void startFenForFen(String fen) { startFen = fen; }
    void putForFen(int row, int col, Piece piece) { board[row][col] = piece; }
    void metadataForFen(Side side, String castle, int epRow, int epCol, int half, int full) {
        turn = side; whiteKingSide = castle.contains("K"); whiteQueenSide = castle.contains("Q");
        blackKingSide = castle.contains("k"); blackQueenSide = castle.contains("q");
        enPassantRow = epRow; enPassantCol = epCol; halfmoveClock = half; fullmoveNumber = full;
        recordPosition();
    }
}
