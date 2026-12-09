/** Fuehrt die Selbsttests aus und prueft danach, ob Stockfish laeuft. */
public final class TestRunner {
    public static void main(String[] args) throws Exception {
        GameResult.testsAusfuehren();
        StockfishEngine engine = new StockfishEngine();
        try {
            if (!engine.isAvailable()) {
                System.out.println("WARNUNG: Stockfish nicht gefunden (" + engine.status() + ") - die KI nutzt dann die interne Engine.");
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
