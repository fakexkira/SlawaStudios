/** Schachuhr mit Inkrement (Fischer-Bonus) und unbegrenzter Bedenkzeit. */
final class ChessClock {
    private long white, black, lastTick, increment;
    private Side running = Side.WHITE;
    private boolean active, unlimited;

    ChessClock(long initial) { reset(initial, 0); }

    /** initial <= 0 bedeutet unbegrenzte Bedenkzeit. */
    void reset(long initial, long incrementMs) {
        unlimited = initial <= 0;
        white = black = Math.max(0, initial);
        increment = Math.max(0, incrementMs);
        running = Side.WHITE; active = false; lastTick = System.currentTimeMillis();
    }
    void start() { active = true; lastTick = System.currentTimeMillis(); }
    void stop() { update(); active = false; }
    boolean isActive() { return active; }
    boolean isUnlimited() { return unlimited; }
    long increment() { return increment; }

    /** Zug wurde gespielt: Inkrement fuer den Ziehenden, danach laeuft die Uhr des anderen. */
    void moveMade(Side mover) {
        update();
        if (active && !unlimited) {
            if (mover == Side.WHITE) white += increment; else black += increment;
        }
        running = mover.opposite();
        lastTick = System.currentTimeMillis();
    }
    void switchTo(Side side) { update(); running = side; lastTick = System.currentTimeMillis(); }
    void set(long whiteMs, long blackMs, Side toMove) {
        white = whiteMs; black = blackMs; running = toMove; lastTick = System.currentTimeMillis();
    }
    void update() {
        long now = System.currentTimeMillis();
        if (active && !unlimited) {
            long elapsed = now - lastTick;
            if (running == Side.WHITE) white = Math.max(0, white - elapsed); else black = Math.max(0, black - elapsed);
        }
        lastTick = now;
    }
    long get(Side side) { update(); return side == Side.WHITE ? white : black; }
    Side flagged() {
        if (unlimited) return null;
        update();
        return white <= 0 ? Side.WHITE : black <= 0 ? Side.BLACK : null;
    }
    String text(Side side) { return unlimited ? "--:--" : format(get(side)); }

    static String format(long millis) {
        long ms = Math.max(0, millis);
        long seconds = ms / 1000;
        if (seconds < 20) return String.format("%d:%02d.%d", seconds / 60, seconds % 60, (ms % 1000) / 100);
        if (seconds >= 3600) return String.format("%d:%02d:%02d", seconds / 3600, (seconds / 60) % 60, seconds % 60);
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }
}
