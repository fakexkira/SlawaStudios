public final class GameResult {
    public enum Kind { ONGOING, WHITE_WINS, BLACK_WINS, DRAW }

    public static final GameResult ONGOING = new GameResult(Kind.ONGOING, "");
    public final Kind kind;
    public final String reason;

    public GameResult(Kind kind, String reason) {
        this.kind = kind;
        this.reason = reason;
    }

    public boolean isOver() { return kind != Kind.ONGOING; }
    public String pgnScore() {
        if (kind == Kind.WHITE_WINS) return "1-0";
        if (kind == Kind.BLACK_WINS) return "0-1";
        if (kind == Kind.DRAW) return "1/2-1/2";
        return "*";
    }

    public static void main(String[] args) {
        ChessGame.launch();
    }

    public static void testsAusfuehren() {
        ChessTests.run();
    }
}
