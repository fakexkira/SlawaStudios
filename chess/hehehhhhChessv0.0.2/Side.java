public enum Side {
    WHITE, BLACK;

    public Side opposite() {
        return this == WHITE ? BLACK : WHITE;
    }

    public String displayName() {
        return this == WHITE ? "Weiss" : "Schwarz";
    }
}
