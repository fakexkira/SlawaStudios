/** Fuehrt die Selbsttests aus und prueft danach, ob Stockfish laeuft. */
public final class TestRunner {
    public static void main(String[] args) throws Exception {
        ChessTests.run();
        StockfishEngine engine = new StockfishEngine();
        try {
            if (!engine.isAvailable()) {
                System.out.println("Hinweis: Stockfish nicht gefunden (" + engine.status() + ") - kein Problem, die eigene Engine spielt und analysiert alles. Stockfish ist optional.");
                return;
            }
            StockfishEngine.Result r = engine.search(GameState.initial(), "movetime 500", 3, 0, 20, null);
            if (r == null || r.bestMove == null) throw new AssertionError("Stockfish lieferte keinen Zug");
            System.out.println("OK: " + engine.name() + " liefert " + r.bestMove + " (" + r.lines.size() + " Varianten)");
        } finally {
            engine.close();
        }
    }
}
