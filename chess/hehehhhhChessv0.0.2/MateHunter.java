/**
 * Stil "Aggressiv" gegen Menschen: so schnell wie moeglich mattsetzen - mit Taktiken, die zur Spielstaerke
 * passen und so ehrenlos wie moeglich sind.
 *
 *  Stufe 1 (unter 900 Elo)  "Schaefermatt & Damenausflug": fruehe Damenausfluege auf f7/f2, Hoffnungsschach
 *                           (Mattdrohungen in der Hoffnung, dass der Gegner sie uebersieht), jedes Schach.
 *  Stufe 2 (900-1499)       "Billige Fallen": Fallen-Eroeffnungen (Legal, Blackburne-Shilling, Englund, Kieninger,
 *                           Elefantenfalle, Sibirische Falle ...), Gabeln, Schachs und Mattdrohungen.
 *  Stufe 3 (1500-2099)      "Opferangriff": Opfer am Koenig (nur wenn sie halten), Bauernsturm, Koenigsjagd.
 *  Stufe 4 (ab 2100)        "Kalte Mattjagd": unter fast gleich guten Zuegen der mit dem meisten Druck auf den
 *                           Koenig, Damen bleiben auf dem Brett, immer das kuerzeste Matt.
 *
 * Die Boni sind klein gegenueber echten Fehlern: Die Engine-Bewertung entscheidet weiter, die Boni lenken
 * nur die Wahl unter vertretbaren Zuegen (in Stufe 1 und 2 etwas grosszuegiger - so spielen Menschen dort).
 */
final class MateHunter {
    private MateHunter() {}

    static final String[] PLAN = {"", "Schaefermatt & Damenausflug", "Billige Fallen", "Opferangriff", "Kalte Mattjagd"};

    static int tier(int elo, boolean maximum) {
        if (maximum || elo >= 2100) return 4;
        if (elo >= 1500) return 3;
        if (elo >= 900) return 2;
        return 1;
    }

    /** Wie weit der Bonus die gefuehlte Bewertung hoechstens verschiebt (Centipawns). */
    static int cap(int tier) { return tier == 1 ? 110 : tier == 2 ? 80 : tier == 3 ? 60 : 45; }

    /** Zusatzbonus fuer den Zug m (FastBoard-Zug) in der Stellung b. b wird nicht veraendert. */
    static int bonus(FastBoard b, int m, int tier, int plyCount, StringBuilder reason) {
        int us = b.side, them = us ^ 1;
        int from = FastBoard.from(m), to = FastBoard.to(m);
        int mover = FastBoard.type(b.sq[from]);
        int victim = b.sq[to] == 0 ? 0 : FastBoard.type(b.sq[to]);
        if (!b.makeMove(m)) return 0;
        int bonus = 0;
        try {
            boolean check = b.inCheck();
            int[] buf = new int[256];
            if (b.generateLegal(buf) == 0) return 0;            // Matt/Patt bewertet die Engine selbst

            if (check) { bonus += tier == 1 ? 30 : tier == 2 ? 18 : tier == 3 ? 8 : 4; note(reason, "Schach"); }

            // Mattdrohung: wuerde der Gegner "passen", setzt der naechste Zug matt (Hoffnungsschach)
            if (!check) {
                b.makeNull();
                boolean threat = hasMateInOne(b);
                b.unmakeNull();
                if (threat) { bonus += tier == 1 ? 70 : tier == 2 ? 45 : tier == 3 ? 25 : 15; note(reason, "droht Matt"); }
            }

            // Gabel: die gezogene Figur greift zwei wertvolle Ziele an (Schach zaehlt als Ziel)
            if (tier <= 3 && mover != FastBoard.KING) {
                int targets = check ? 1 : 0;
                for (int s = 0; s < 64; s++) {
                    int p = b.sq[s];
                    if (p == 0 || FastBoard.color(p) != them) continue;
                    int t = FastBoard.type(p);
                    if (t == FastBoard.KING || t == FastBoard.PAWN) continue;
                    if (value(t) <= value(mover) && b.isAttacked(s, them)) continue;   // gedeckt und nicht mehr wert
                    if (attacks(b, to, s)) targets++;
                }
                if (targets >= 2) { bonus += tier == 2 ? 35 : tier == 1 ? 20 : 15; note(reason, "Gabel"); }
            }

            // Damenausflug auf f7/f2 bzw. an den Koenig (nur Stufe 1, in der Eroeffnung)
            if (tier == 1 && mover == FastBoard.QUEEN && plyCount < 24) {
                int fPawn = them == FastBoard.BLACK ? 13 : 53;       // f7 bzw. f2
                int king = b.kingSq[them];
                boolean nearKing = Math.max(Math.abs((to >> 3) - (king >> 3)), Math.abs((to & 7) - (king & 7))) <= 2;
                if (attacks(b, to, fPawn) || nearKing) { bonus += 35; note(reason, "Damenausflug"); }
            }

            // Damen bleiben auf dem Brett: ohne Dame kein schnelles Matt
            if (mover == FastBoard.QUEEN && victim == FastBoard.QUEEN) { bonus -= 20; note(reason, "(Damentausch vermeiden)"); }
        } finally {
            b.unmakeMove();
        }
        return bonus;
    }

    /** Hat die Seite am Zug ein Matt in einem Zug? */
    static boolean hasMateInOne(FastBoard b) {
        int[] moves = new int[256];
        int n = b.generateLegal(moves);
        int[] replies = new int[256];
        for (int i = 0; i < n; i++) {
            if (!b.makeMove(moves[i])) continue;
            boolean mate = b.inCheck() && b.generateLegal(replies) == 0;
            b.unmakeMove();
            if (mate) return true;
        }
        return false;
    }

    /** Greift die Figur auf 'from' das Feld 'target' an? (Zeile 0 = Reihe 8) */
    static boolean attacks(FastBoard b, int from, int target) {
        int p = b.sq[from];
        if (p == 0 || from == target) return false;
        int t = FastBoard.type(p), c = FastBoard.color(p);
        int fr = from >> 3, fc = from & 7, tr = target >> 3, tc = target & 7, dr = tr - fr, dc = tc - fc;
        switch (t) {
            case FastBoard.PAWN: return dr == (c == FastBoard.WHITE ? -1 : 1) && Math.abs(dc) == 1;
            case FastBoard.KNIGHT: return (Math.abs(dr) == 1 && Math.abs(dc) == 2) || (Math.abs(dr) == 2 && Math.abs(dc) == 1);
            case FastBoard.KING: return Math.max(Math.abs(dr), Math.abs(dc)) == 1;
            default:
                boolean straight = dr == 0 || dc == 0, diagonal = Math.abs(dr) == Math.abs(dc);
                if (t == FastBoard.ROOK && !straight) return false;
                if (t == FastBoard.BISHOP && !diagonal) return false;
                if (!straight && !diagonal) return false;
                int sr = Integer.signum(dr), sc = Integer.signum(dc), r = fr + sr, col = fc + sc;
                while (r != tr || col != tc) {
                    if (b.sq[r * 8 + col] != 0) return false;
                    r += sr; col += sc;
                }
                return true;
        }
    }

    private static int value(int type) {
        switch (type) {
            case FastBoard.PAWN: return 100;
            case FastBoard.KNIGHT: return 320;
            case FastBoard.BISHOP: return 330;
            case FastBoard.ROOK: return 500;
            case FastBoard.QUEEN: return 900;
            default: return 0;
        }
    }

    private static void note(StringBuilder reason, String text) {
        if (reason == null || reason.indexOf(text) >= 0) return;
        if (reason.length() > 0) reason.append(", ");
        reason.append(text);
    }
}
