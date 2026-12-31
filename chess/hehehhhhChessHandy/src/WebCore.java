import org.teavm.jso.JSExport;

/**
 * Bruecke zwischen der Java-Engine (EngineBrain, InternalEngine, Eroeffnungsbuch ...) und der Handy-Oberflaeche.
 * Wird mit TeaVM nach JavaScript uebersetzt und laeuft im Web Worker (engine-worker.js).
 * Alle Ergebnisse sind JSON-Texte. Die Partie selbst liegt hier (die Oberflaeche zeigt sie nur an).
 */
public final class WebCore {
    private static String startFen = null;
    private static final java.util.List<String> moves = new java.util.ArrayList<String>();
    private static GameState game = GameState.initial();
    private static final EngineBrain brain = new EngineBrain();
    private static final EngineBrain helper = new EngineBrain();

    public static void main(String[] args) { }

    // ====================================================================== Partie

    /** Neue Partie (fen leer = Grundstellung). */
    @JSExport
    public static String newGame(String fen) {
        startFen = fen == null || fen.trim().isEmpty() ? null : fen.trim();
        moves.clear();
        brain.newGame();
        rebuild();
        return state();
    }

    /** Zuege (UCI, durch Leerzeichen getrennt) nachspielen, z.B. beim Wiederherstellen einer gespeicherten Partie. */
    @JSExport
    public static String load(String fen, String uciMoves) {
        newGame(fen);
        if (uciMoves != null) for (String u : uciMoves.trim().split("\\s+")) if (!u.isEmpty() && !playMove(u)) break;
        return state();
    }

    /** Einen Zug ausfuehren (beide Seiten). Illegale Zuege werden ignoriert. */
    @JSExport
    public static String play(String uci) {
        playMove(uci);
        return state();
    }

    /** Die letzten n Halbzuege zuruecknehmen. */
    @JSExport
    public static String undo(int n) {
        for (int i = 0; i < n && !moves.isEmpty(); i++) moves.remove(moves.size() - 1);
        rebuild();
        return state();
    }

    private static boolean playMove(String uci) {
        if (game.result().isOver()) return false;
        Move m = Move.fromUci(uci, game);
        if (m == null) return false;
        for (Move legal : game.legalMoves()) {
            if (legal.toUci().equals(m.toUci())) {
                game.makeMove(legal);
                moves.add(legal.toUci());
                return true;
            }
        }
        return false;
    }

    private static void rebuild() {
        game = startFen == null ? GameState.initial() : Fen.decode(startFen);
        java.util.List<String> keep = new java.util.ArrayList<String>(moves);
        moves.clear();
        for (String u : keep) if (!playMove(u)) break;
    }

    /** Stellung, legale Zuege, Notation, Ergebnis. */
    @JSExport
    public static String state() {
        StringBuilder sb = new StringBuilder("{");
        field(sb, "fen", Fen.encode(game)).append(',');
        field(sb, "turn", game.getTurn() == Side.WHITE ? "w" : "b").append(',');
        sb.append("\"check\":").append(game.isInCheck(game.getTurn())).append(',');
        GameResult r = game.result();
        field(sb, "result", r.isOver() ? r.pgnScore() : "").append(',');
        field(sb, "reason", r.reason == null ? "" : r.reason).append(',');
        field(sb, "opening", OpeningBook.identify(game)).append(',');
        sb.append("\"legal\":[");
        boolean first = true;
        for (Move m : game.legalMoves()) { if (!first) sb.append(','); first = false; sb.append('"').append(m.toUci()).append('"'); }
        sb.append("],\"moves\":[");
        GameState s = startFen == null ? GameState.initial() : Fen.decode(startFen);
        for (int i = 0; i < moves.size(); i++) {
            Move m = Move.fromUci(moves.get(i), s);
            if (i > 0) sb.append(',');
            sb.append("{\"uci\":\"").append(moves.get(i)).append("\",\"san\":\"").append(esc(San.format(s, m))).append("\"}");
            s.makeMove(m);
        }
        sb.append("],");
        field(sb, "startFen", startFen == null ? "" : startFen);
        return sb.append('}').toString();
    }

    // ====================================================================== KI

    /**
     * Zug der KI fuer die Seite am Zug. style = Name aus PlayStyle (z.B. "AGGRESSIVE"), elo >= 3190 = volle Staerke.
     * allowResign: die KI darf Aufgabe anbieten ("resign" im Ergebnis). swindle: Angebot abgelehnt = Comeback-Modus.
     * Fuehrt den Zug NICHT aus (die Oberflaeche zeigt erst die Animation und ruft dann play()).
     */
    @JSExport
    public static String think(int elo, String style, int timeMs, boolean vsHuman, boolean useBook, boolean allowResign, boolean swindle) {
        EngineBrain.Config c = new EngineBrain.Config();
        c.elo = Math.max(100, Math.min(3600, elo));
        c.maximum = elo >= 3190;
        PlayStyle ps = PlayStyle.SOLID;
        for (PlayStyle p : PlayStyle.values()) if (p.name().equals(style)) ps = p;
        c.style = ps;
        c.opponent = vsHuman ? OpponentType.HUMAN : OpponentType.ENGINE;
        c.preferredGambit = "";
        c.useBook = useBook;
        c.allowResign = allowResign;
        c.swindle = swindle;
        c.timeMs = Math.max(100, timeMs);
        c.hardMs = c.timeMs * 5 / 2;
        Decision d = brain.choose(game, c, null);
        StringBuilder sb = new StringBuilder("{");
        field(sb, "move", d.move == null ? "" : d.move.toUci()).append(',');
        field(sb, "san", d.move == null ? "" : San.format(game, d.move)).append(',');
        field(sb, "source", d.source == null ? "" : d.source).append(',');
        field(sb, "opening", d.opening == null ? "" : d.opening).append(',');
        field(sb, "note", d.note == null ? "" : d.note).append(',');
        field(sb, "taunt", d.taunt == null ? "" : d.taunt).append(',');
        field(sb, "style", d.style == null ? "" : d.style.shortName).append(',');
        sb.append("\"cp\":").append(d.scoreCp == null ? "null" : String.valueOf(d.scoreCp)).append(',');
        sb.append("\"mate\":").append(d.mateIn == null ? "null" : String.valueOf(d.mateIn)).append(',');
        sb.append("\"resign\":").append(d.resign).append(',');
        sb.append("\"feelMs\":").append(d.feelMs);
        return sb.append('}').toString();
    }

    /** Bewertung der Stellung (Sicht von Weiss) mit den besten Varianten in Kurznotation. */
    @JSExport
    public static String analyse(int ms, int multiPv) {
        StringBuilder sb = new StringBuilder("{\"lines\":[");
        if (!game.result().isOver()) {
            InternalEngine.Result r = helper.analyse(game, ms, 0, Math.max(1, multiPv), null);
            java.util.List<InternalEngine.Line> lines = r.lines;
            if (lines.isEmpty() && r.move != 0) {
                InternalEngine.Line l = new InternalEngine.Line();
                l.move = r.move; l.score = r.score; l.depth = r.depth; l.pv = r.pv;
                lines = java.util.Collections.singletonList(l);
            }
            int sign = game.getTurn() == Side.WHITE ? 1 : -1;
            for (int i = 0; i < lines.size(); i++) {
                InternalEngine.Line l = lines.get(i);
                if (i > 0) sb.append(',');
                sb.append("{\"uci\":\"").append(FastBoard.toUci(l.move)).append("\",");
                if (l.mate()) sb.append("\"cp\":null,\"mate\":").append(sign * l.mateIn()).append(',');
                else sb.append("\"cp\":").append(sign * l.score).append(",\"mate\":null,");
                sb.append("\"depth\":").append(l.depth).append(',');
                field(sb, "pv", sanLine(l.pv, 8));
                sb.append('}');
            }
        }
        return sb.append("]}").toString();
    }

    /** Bricht eine laufende Suche ab (wirkt nur, wenn der Worker zwischendurch Nachrichten bekommt). */
    @JSExport
    public static void stop() { brain.cancel(); helper.cancel(); }

    /** Alle Stile fuer die Auswahl. */
    @JSExport
    public static String styles() {
        StringBuilder sb = new StringBuilder("[");
        PlayStyle[] all = PlayStyle.values();
        for (int i = 0; i < all.length; i++) {
            if (i > 0) sb.append(',');
            sb.append('{');
            field(sb, "id", all[i].name()).append(',');
            field(sb, "name", all[i].shortName).append(',');
            field(sb, "label", all[i].label).append(',');
            field(sb, "text", all[i].description);
            sb.append('}');
        }
        return sb.append(']').toString();
    }

    // ====================================================================== Hilfen

    private static String sanLine(String pv, int max) {
        if (pv == null || pv.trim().isEmpty()) return "";
        GameState s = game.copy();
        StringBuilder out = new StringBuilder();
        int n = 0;
        for (String u : pv.trim().split("\\s+")) {
            if (n >= max) break;
            Move m = Move.fromUci(u, s);
            if (m == null) break;
            if (s.getTurn() == Side.WHITE) out.append(s.getFullmoveNumber()).append(". ");
            else if (n == 0) out.append(s.getFullmoveNumber()).append("... ");
            out.append(San.format(s, m)).append(' ');
            s.makeMove(m);
            n++;
        }
        return out.toString().trim();
    }

    private static StringBuilder field(StringBuilder sb, String key, String value) {
        return sb.append('"').append(key).append("\":\"").append(esc(value)).append('"');
    }

    private static String esc(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"' || ch == '\\') b.append('\\').append(ch);
            else if (ch < 32) b.append(' ');
            else b.append(ch);
        }
        return b.toString();
    }
}
