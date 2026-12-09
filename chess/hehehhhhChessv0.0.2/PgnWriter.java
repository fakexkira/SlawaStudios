/** Schreibt und liest Partien im PGN-Format. */
final class PgnWriter {
    private PgnWriter() {}

    static String create(GameState start, java.util.List<String> sans, String whiteName, String blackName,
                         GameResult result, String opening) {
        StringBuilder p = new StringBuilder();
        p.append("[Event \"BlueJ Chess\"]\n[Site \"Local\"]\n[Date \"")
                .append(new java.text.SimpleDateFormat("yyyy.MM.dd").format(new java.util.Date())).append("\"]\n")
                .append("[White \"").append(whiteName).append("\"]\n[Black \"").append(blackName).append("\"]\n")
                .append("[Result \"").append(result.pgnScore()).append("\"]\n");
        if (opening != null && !opening.isEmpty()) p.append("[Opening \"").append(opening).append("\"]\n");
        String startFen = Fen.encode(start);
        boolean custom = !start.isFromInitialPosition() || !startFen.equals(GameState.START_FEN);
        if (custom) p.append("[SetUp \"1\"]\n[FEN \"").append(startFen).append("\"]\n");
        p.append('\n');
        int number = start.getFullmoveNumber();
        boolean blackFirst = start.getTurn() == Side.BLACK;
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < sans.size(); i++) {
            boolean whiteMove = blackFirst ? i % 2 == 1 : i % 2 == 0;
            if (whiteMove) line.append(number).append(". ");
            else if (i == 0) line.append(number).append("... ");
            line.append(sans.get(i)).append(' ');
            if (!whiteMove) number++;
            if (line.length() > 70) { p.append(line.toString().trim()).append('\n'); line.setLength(0); }
        }
        line.append(result.pgnScore());
        return p.append(line).append('\n').toString();
    }

    /**
     * Liest eine PGN-Partie (Hauptvariante). Kommentare {..}, Varianten (..), NAGs $n und
     * Zugnummern werden ignoriert. Liefert die Startstellung und die Zuege.
     */
    static java.util.List<Move> parse(String pgn, GameState[] startOut) {
        String fen = null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\[FEN\\s+\"([^\"]+)\"\\]").matcher(pgn);
        if (m.find()) fen = m.group(1);
        String body = pgn.replaceAll("(?m)^\\[.*\\]\\s*$", " ");
        body = body.replaceAll("\\{[^}]*\\}", " ").replaceAll(";[^\\n]*", " ");
        StringBuilder flat = new StringBuilder();
        int depth = 0;
        for (char c : body.toCharArray()) {
            if (c == '(') depth++;
            else if (c == ')') depth = Math.max(0, depth - 1);
            else if (depth == 0) flat.append(c);
        }
        GameState state = fen == null ? GameState.initial() : Fen.decode(fen);
        startOut[0] = state.copy();
        java.util.List<Move> moves = new java.util.ArrayList<Move>();
        for (String token : flat.toString().split("\\s+")) {
            String t = token.replaceAll("^\\d+\\.+", "").trim();
            if (t.isEmpty() || t.startsWith("$") || t.matches("\\d+\\.+")) continue;
            if (t.equals("1-0") || t.equals("0-1") || t.equals("1/2-1/2") || t.equals("*")) break;
            Move move = San.parse(state, t);
            if (move == null) throw new IllegalArgumentException("Unbekannter oder illegaler Zug in der PGN: " + t);
            moves.add(move);
            state.makeMove(move);
        }
        return moves;
    }
}
