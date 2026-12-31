/**
 * Alle einstellbaren Optionen. Werden beim Beenden gespeichert (java.util.prefs)
 * und beim naechsten Start wieder geladen.
 */
final class Settings {
    // ---- Engine
    Difficulty difficulty = Difficulty.MAXIMUM;
    int customElo = 2200;
    PlayStyle style = PlayStyle.AGGRESSIVE;
    OpponentType opponent = OpponentType.HUMAN;
    boolean useBook = true;
    /** Name einer Buchlinie, die bevorzugt wird ("" = Zufall nach Stil). */
    String preferredGambit = "";
    /** 0 = nach Uhr (automatisch), sonst feste Sekunden pro Zug. */
    int engineSeconds = 0;
    /** Index in TEMPO_NAMES: wie lange die KI bei "automatisch" hoechstens nachdenkt. */
    int tempo = 1;
    boolean sound = true;
    /** Vorzuege: waehrend die KI rechnet, kann man schon den naechsten eigenen Zug eingeben. */
    boolean premoves = true;
    boolean coach = false;          // Live-Coach: erklaert Zuege waehrend der Partie
    boolean backgroundAnalysis = true;

    // ---- Partie
    int clockMinutes = 10;          // 0 = unbegrenzt
    int incrementSeconds = 0;
    boolean autoQueen = false;
    boolean confirmMoves = false;
    boolean twoPlayers = false;     // Computer zieht nicht selbst (Analyse / Eingabe beider Seiten)

    // ---- Brett
    int theme = 0;
    int pieceSet = 0;               // Index in PIECE_SET_NAMES
    boolean showCoordinates = true;
    boolean showLegalMoves = true;
    boolean showLastMove = true;
    boolean showEvalBar = true;
    boolean showEngineLine = true;
    int animationMs = 190;

    // ---- Stockfish (optional: normalerweise spielt die eigene Engine)
    boolean useStockfish = false;
    /** Die KI darf in hoffnungsloser Stellung die Aufgabe anbieten (ablehnen = Comeback-Modus). */
    boolean allowResign = true;
    /** Nur fuer die laufende Partie (wird nicht gespeichert): Aufgabe abgelehnt, KI sucht das Comeback. */
    boolean swindle;
    String stockfishPath = "";
    int threads = Math.max(1, Math.min(8, Runtime.getRuntime().availableProcessors() - 1));
    int hashMb = 256;

    static final String[] TEMPO_NAMES = {"Blitzschnell (~0,3 s pro Zug)", "Schnell (~1 s pro Zug)",
            "Normal (~3 s pro Zug)", "Gruendlich (~8 s pro Zug)", "Turnier (nach Uhr wie im Engine-Turnier)"};
    /** Obergrenze je Zug in ms, -1 = nur nach Uhr. */
    static final int[] TEMPO_CAP_MS = {300, 1000, 3000, 8000, -1};

    static final String[] PIECE_SET_NAMES = {"Neo (plastisch)", "Klassisch (flach)", "Schrift (alt)"};

    static final String[] THEME_NAMES = {"Gruen (Turnier)", "Holz", "Blau", "Grau", "Lila", "Nacht"};
    static final java.awt.Color[][] THEMES = {
        {new java.awt.Color(238, 238, 210), new java.awt.Color(118, 150, 86)},
        {new java.awt.Color(240, 217, 181), new java.awt.Color(181, 136, 99)},
        {new java.awt.Color(222, 227, 230), new java.awt.Color(140, 162, 173)},
        {new java.awt.Color(220, 220, 220), new java.awt.Color(140, 140, 140)},
        {new java.awt.Color(232, 222, 248), new java.awt.Color(151, 124, 184)},
        {new java.awt.Color(120, 130, 150), new java.awt.Color(60, 68, 86)},
    };

    int elo() { return difficulty.effectiveElo(customElo); }
    boolean maximum() { return difficulty.isMaximum(customElo); }

    Settings copy() {
        Settings s = new Settings();
        s.difficulty = difficulty; s.customElo = customElo; s.style = style; s.opponent = opponent;
        s.useBook = useBook; s.preferredGambit = preferredGambit; s.engineSeconds = engineSeconds; s.tempo = tempo; s.sound = sound; s.premoves = premoves; s.coach = coach;
        s.backgroundAnalysis = backgroundAnalysis; s.clockMinutes = clockMinutes; s.incrementSeconds = incrementSeconds;
        s.autoQueen = autoQueen; s.confirmMoves = confirmMoves; s.twoPlayers = twoPlayers; s.theme = theme; s.pieceSet = pieceSet;
        s.showCoordinates = showCoordinates; s.showLegalMoves = showLegalMoves; s.showLastMove = showLastMove;
        s.showEvalBar = showEvalBar; s.showEngineLine = showEngineLine; s.animationMs = animationMs;
        s.stockfishPath = stockfishPath; s.threads = threads; s.hashMb = hashMb;
        s.useStockfish = useStockfish; s.allowResign = allowResign; s.swindle = swindle;
        return s;
    }

    private static java.util.prefs.Preferences node() {
        return java.util.prefs.Preferences.userRoot().node("hehehhhhChess");
    }

    static Settings load() {
        Settings s = new Settings();
        try {
            java.util.prefs.Preferences p = node();
            s.difficulty = enumValue(Difficulty.class, p.get("difficulty", s.difficulty.name()), s.difficulty);
            s.customElo = clamp(p.getInt("customElo", s.customElo), 100, 3190);
            s.style = enumValue(PlayStyle.class, p.get("style", s.style.name()), s.style);
            s.opponent = enumValue(OpponentType.class, p.get("opponent", s.opponent.name()), s.opponent);
            s.useBook = p.getBoolean("useBook", s.useBook);
            s.preferredGambit = p.get("preferredGambit", s.preferredGambit);
            s.engineSeconds = clamp(p.getInt("engineSeconds", s.engineSeconds), 0, 600);
            s.tempo = clamp(p.getInt("tempo", s.tempo), 0, TEMPO_NAMES.length - 1);
            s.sound = p.getBoolean("sound", s.sound);
            s.premoves = p.getBoolean("premoves", s.premoves);
            s.coach = p.getBoolean("coach", s.coach);
            s.backgroundAnalysis = p.getBoolean("backgroundAnalysis", s.backgroundAnalysis);
            s.clockMinutes = clamp(p.getInt("clockMinutes", s.clockMinutes), 0, 600);
            s.incrementSeconds = clamp(p.getInt("incrementSeconds", s.incrementSeconds), 0, 600);
            s.autoQueen = p.getBoolean("autoQueen", s.autoQueen);
            s.confirmMoves = p.getBoolean("confirmMoves", s.confirmMoves);
            s.theme = clamp(p.getInt("theme", s.theme), 0, THEMES.length - 1);
            s.pieceSet = clamp(p.getInt("pieceSet", s.pieceSet), 0, PIECE_SET_NAMES.length - 1);
            s.showCoordinates = p.getBoolean("showCoordinates", s.showCoordinates);
            s.showLegalMoves = p.getBoolean("showLegalMoves", s.showLegalMoves);
            s.showLastMove = p.getBoolean("showLastMove", s.showLastMove);
            s.showEvalBar = p.getBoolean("showEvalBar", s.showEvalBar);
            s.showEngineLine = p.getBoolean("showEngineLine", s.showEngineLine);
            s.animationMs = clamp(p.getInt("animationMs", s.animationMs), 0, 1000);
            s.stockfishPath = p.get("stockfishPath", s.stockfishPath);
            s.useStockfish = p.getBoolean("useStockfish", s.useStockfish);
            s.allowResign = p.getBoolean("allowResign", s.allowResign);
            s.threads = clamp(p.getInt("threads", s.threads), 1, 256);
            s.hashMb = clamp(p.getInt("hashMb", s.hashMb), 16, 8192);
        } catch (Exception ignored) {
            // Ohne Zugriff auf die Einstellungen einfach die Standardwerte nehmen.
        }
        return s;
    }

    void save() {
        try {
            java.util.prefs.Preferences p = node();
            p.put("difficulty", difficulty.name());
            p.putInt("customElo", customElo);
            p.put("style", style.name());
            p.put("opponent", opponent.name());
            p.putBoolean("useBook", useBook);
            p.put("preferredGambit", preferredGambit);
            p.putInt("engineSeconds", engineSeconds);
            p.putBoolean("backgroundAnalysis", backgroundAnalysis);
            p.putInt("tempo", tempo);
            p.putBoolean("sound", sound);
            p.putBoolean("premoves", premoves);
            p.putBoolean("coach", coach);
            p.putInt("clockMinutes", clockMinutes);
            p.putInt("incrementSeconds", incrementSeconds);
            p.putBoolean("autoQueen", autoQueen);
            p.putBoolean("confirmMoves", confirmMoves);
            p.putInt("theme", theme);
            p.putInt("pieceSet", pieceSet);
            p.putBoolean("showCoordinates", showCoordinates);
            p.putBoolean("showLegalMoves", showLegalMoves);
            p.putBoolean("showLastMove", showLastMove);
            p.putBoolean("showEvalBar", showEvalBar);
            p.putBoolean("showEngineLine", showEngineLine);
            p.putInt("animationMs", animationMs);
            p.put("stockfishPath", stockfishPath);
            p.putBoolean("useStockfish", useStockfish);
            p.putBoolean("allowResign", allowResign);
            p.putInt("threads", threads);
            p.putInt("hashMb", hashMb);
            p.flush();
        } catch (Exception ignored) {
            // Speichern ist optional.
        }
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String name, E fallback) {
        try { return Enum.valueOf(type, name); } catch (Exception e) { return fallback; }
    }
}
