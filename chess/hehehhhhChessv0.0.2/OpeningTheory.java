/**
 * Eroeffnungstheorie: die wichtigsten Hauptvarianten mit Namen und Grundidee.
 * Dient fuer "Theoriezug" in der Analyse, die Erkennung des Eroeffnungsnamens und das
 * Eroeffnungstraining. Die Gambits des KI-Buchs (OpeningBook) werden zusaetzlich beruecksichtigt.
 *
 * Jede Linie wird in ChessTests auf Legalitaet geprueft.
 */
final class OpeningTheory {
    static final class Line {
        final String name, group, idea, san;
        final Side recommended;                 // fuer welche Seite die Linie typischerweise trainiert wird
        final boolean gambitBook;               // aus dem KI-Gambitbuch
        final java.util.List<String> uci = new java.util.ArrayList<String>();
        final java.util.List<String> sans = new java.util.ArrayList<String>();
        String error;
        Line(String group, String name, Side recommended, String san, String idea, boolean gambitBook) {
            this.group = group; this.name = name; this.recommended = recommended; this.san = san; this.idea = idea; this.gambitBook = gambitBook;
        }
        String id() { return group + ": " + name; }
    }

    private static final Side W = Side.WHITE, B = Side.BLACK;

    // {Gruppe, Name, empfohlene Seite, Zuege, Idee}
    private static final Object[][] RAW = {
        {"Italienisch", "Giuoco Piano", W, "e4 e5 Nf3 Nc6 Bc4 Bc5 c3 Nf6 d4 exd4 cxd4 Bb4+ Bd2 Bxd2+ Nbxd2 d5",
         "Weiss baut mit c3 und d4 ein grosses Bauernzentrum, der Laeufer auf c4 zielt auf f7."},
        {"Italienisch", "Giuoco Pianissimo", W, "e4 e5 Nf3 Nc6 Bc4 Bc5 c3 Nf6 d3 d6 O-O O-O Re1 a6",
         "Ruhiger Aufbau: erst Figuren entwickeln, rochieren und spaeter mit d4 oder Sbd2-f1-g3 angreifen."},
        {"Italienisch", "Zweispringerspiel", B, "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Na5 Bb5+ c6 dxc6 bxc6 Be2 h6 Nf3 e4 Ne5",
         "Schwarz opfert einen Bauern fuer schnelle Entwicklung und Angriff auf den weissen Springer."},
        {"Spanisch", "Geschlossene Variante", W, "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6 O-O Be7 Re1 b5 Bb3 d6 c3 O-O h3 Na5 Bc2 c5 d4",
         "Weiss setzt den Springer c6 unter Druck, der e5 deckt. Langfristiger Kampf um das Zentrum."},
        {"Spanisch", "Berliner Verteidigung", B, "e4 e5 Nf3 Nc6 Bb5 Nf6 O-O Nxe4 d4 Nd6 Bxc6 dxc6 dxe5 Nf5 Qxd8+ Kxd8",
         "Die 'Berliner Mauer': Schwarz tauscht frueh die Damen und verteidigt ein solides Endspiel mit Laeuferpaar."},
        {"Spanisch", "Abtauschvariante", W, "e4 e5 Nf3 Nc6 Bb5 a6 Bxc6 dxc6 O-O f6 d4 exd4 Nxd4 c5 Nb3",
         "Weiss gibt das Laeuferpaar fuer eine bessere Bauernstruktur: die weisse Bauernmehrheit am Koenigsfluegel."},
        {"Offene Spiele", "Schottische Partie", W, "e4 e5 Nf3 Nc6 d4 exd4 Nxd4 Nf6 Nxc6 bxc6 e5 Qe7 Qe2 Nd5 c4 Ba6",
         "Weiss oeffnet sofort das Zentrum mit d4 und bekommt freies Figurenspiel."},
        {"Offene Spiele", "Russische Verteidigung (Petroff)", B, "e4 e5 Nf3 Nf6 Nxe5 d6 Nf3 Nxe4 d4 d5 Bd3 Nc6 O-O Be7",
         "Symmetrisch und solide: Schwarz greift e4 an, statt e5 zu decken."},
        {"Offene Spiele", "Vierspringerspiel", W, "e4 e5 Nf3 Nc6 Nc3 Nf6 Bb5 Bb4 O-O O-O d3 d6",
         "Klassische Entwicklung: alle Springer zuerst, dann ein spanischer Laeufer."},
        {"Offene Spiele", "Wiener Partie", W, "e4 e5 Nc3 Nf6 f4 d5 fxe5 Nxe4 Nf3 Be7 d4 O-O",
         "Weiss bereitet f4 vor und spielt auf einen Angriff am Koenigsfluegel."},
        {"Offene Spiele", "Philidor-Verteidigung", B, "e4 e5 Nf3 d6 d4 Nf6 Nc3 Nbd7 Bc4 Be7 O-O O-O",
         "Schwarz haelt den Stuetzpunkt e5 mit ...d6 und ...Sbd7 - etwas passiv, aber sehr fest."},
        {"Offene Spiele", "Koenigsgambit (Kieseritzky)", W, "e4 e5 f4 exf4 Nf3 g5 h4 g4 Ne5 Nf6",
         "Weiss opfert den f-Bauern, um die f-Linie zu oeffnen und schnell anzugreifen."},
        {"Offene Spiele", "Evans-Gambit", W, "e4 e5 Nf3 Nc6 Bc4 Bc5 b4 Bxb4 c3 Ba5 d4 exd4 O-O",
         "Weiss opfert den b-Bauern fuer Tempo: c3 und d4 kommen mit Gewinn an Zeit."},
        {"Sizilianisch", "Najdorf-Variante", B, "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6 Be3 e5 Nb3 Be6 f3 Be7 Qd2 O-O",
         "Die beliebteste Antwort auf 1.e4 auf hoechstem Niveau: ...a6 bereitet ...e5 oder ...b5 vor."},
        {"Sizilianisch", "Drachenvariante", B, "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 g6 Be3 Bg7 f3 O-O Qd2 Nc6 Bc4 Bd7",
         "Der Laeufer auf g7 ist der 'Drache'. Weiss rochiert lang - beide Seiten stuermen auf den Koenig."},
        {"Sizilianisch", "Sweschnikow-Variante", B, "e4 c5 Nf3 Nc6 d4 cxd4 Nxd4 Nf6 Nc3 e5 Ndb5 d6 Bg5 a6 Na3 b5",
         "Schwarz nimmt mit ...e5 ein Loch auf d5 in Kauf und bekommt dafuer aktives Figurenspiel."},
        {"Sizilianisch", "Taimanow-Variante", B, "e4 c5 Nf3 e6 d4 cxd4 Nxd4 Nc6 Nc3 Qc7 Be3 a6 Be2 Nf6 O-O Bb4",
         "Flexibles System mit ...e6, ...Sc6 und ...Dc7 - die Bauern bleiben beweglich."},
        {"Sizilianisch", "Alapin-Variante", W, "e4 c5 c3 Nf6 e5 Nd5 d4 cxd4 Nf3 Nc6 cxd4 d6",
         "Weiss vermeidet die offenen Hauptvarianten und baut mit c3 ein Zentrum d4/e4."},
        {"Sizilianisch", "Rossolimo-Variante", W, "e4 c5 Nf3 Nc6 Bb5 g6 O-O Bg7 Re1 e5 Bxc6 dxc6 d3",
         "Weiss tauscht auf c6 und verdoppelt die schwarzen Bauern - ruhiges Positionsspiel."},
        {"Sizilianisch", "Smith-Morra-Gambit", W, "e4 c5 d4 cxd4 c3 dxc3 Nxc3 Nc6 Nf3 d6 Bc4 e6 O-O Nf6 Qe2 Be7 Rd1 e5",
         "Weiss opfert einen Bauern fuer schnelle Entwicklung und offene Linien gegen d6."},
        {"Franzoesisch", "Winawer-Variante", B, "e4 e6 d4 d5 Nc3 Bb4 e5 c5 a3 Bxc3+ bxc3 Ne7 Qg4",
         "Schwarz fesselt den Springer und gibt das Laeuferpaar fuer eine geschwaechte weisse Bauernstruktur."},
        {"Franzoesisch", "Vorstossvariante", W, "e4 e6 d4 d5 e5 c5 c3 Nc6 Nf3 Qb6 a3 c4",
         "Weiss gewinnt Raum mit e5, Schwarz greift die Bauernkette mit ...c5 und ...Db6 an der Basis an."},
        {"Franzoesisch", "Tarrasch-Variante", W, "e4 e6 d4 d5 Nd2 Nf6 e5 Nfd7 Bd3 c5 c3 Nc6 Ne2 cxd4 cxd4 f6",
         "Mit Sd2 vermeidet Weiss die Fesselung ...Lb4 und haelt das Zentrum stabil."},
        {"Caro-Kann", "Hauptvariante", B, "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Bf5 Ng3 Bg6 h4 h6 Nf3 Nd7 h5 Bh7 Bd3 Bxd3 Qxd3",
         "Schwarz entwickelt den 'schlechten' Laeufer vor ...e6 - sehr solide Struktur."},
        {"Caro-Kann", "Vorstossvariante", W, "e4 c6 d4 d5 e5 Bf5 Nf3 e6 Be2 c5 Be3",
         "Weiss nimmt Raum, Schwarz kontert mit ...c5 gegen das Zentrum."},
        {"Halboffene Spiele", "Skandinavisch", B, "e4 d5 exd5 Qxd5 Nc3 Qa5 d4 Nf6 Nf3 Bf5 Bc4 e6 Bd2 c6",
         "Schwarz tauscht sofort im Zentrum; die Dame steht auf a5 aktiv und sicher."},
        {"Halboffene Spiele", "Pirc-Verteidigung", B, "e4 d6 d4 Nf6 Nc3 g6 Be3 Bg7 Qd2 c6 f3 b5",
         "Schwarz laesst Weiss das Zentrum und greift es spaeter mit Figuren und ...b5/...e5 an."},
        {"Halboffene Spiele", "Moderne Verteidigung", B, "e4 g6 d4 Bg7 Nc3 d6 Be3 a6 Qd2 b5",
         "Hypermodern: erst fianchettieren, dann am Damenfluegel expandieren."},
        {"Halboffene Spiele", "Aljechin-Verteidigung", B, "e4 Nf6 e5 Nd5 d4 d6 Nf3 Bg4 Be2 e6 O-O Be7 c4 Nb6",
         "Schwarz lockt die weissen Bauern nach vorn, um sie spaeter als Ziele anzugreifen."},
        {"Damengambit", "Abgelehntes Damengambit", B, "d4 d5 c4 e6 Nc3 Nf6 Bg5 Be7 e3 O-O Nf3 h6 Bh4 b6",
         "Schwarz haelt den Bauern d5 und entwickelt sich solide; spaeter ...Lb7 und ...c5."},
        {"Damengambit", "Angenommenes Damengambit", B, "d4 d5 c4 dxc4 Nf3 Nf6 e3 e6 Bxc4 c5 O-O a6",
         "Schwarz nimmt den Bauern, gibt ihn aber zurueck und greift mit ...c5 das Zentrum an."},
        {"Damengambit", "Slawische Verteidigung", B, "d4 d5 c4 c6 Nf3 Nf6 Nc3 dxc4 a4 Bf5 e3 e6 Bxc4 Bb4 O-O",
         "Mit ...c6 deckt Schwarz d5, ohne den Laeufer c8 einzusperren."},
        {"Damengambit", "Meraner Variante (Halbslawisch)", B, "d4 d5 c4 c6 Nf3 Nf6 Nc3 e6 e3 Nbd7 Bd3 dxc4 Bxc4 b5 Bd3",
         "Schwarz gewinnt mit ...dxc4 und ...b5 Zeit und Raum am Damenfluegel."},
        {"Damengambit", "Katalanisch", W, "d4 Nf6 c4 e6 g3 d5 Bg2 Be7 Nf3 O-O O-O dxc4 Qc2 a6",
         "Der Laeufer auf g2 drueckt auf die lange Diagonale - Weiss holt den Bauern c4 oft spaeter zurueck."},
        {"Damenbauern-Systeme", "Londoner System", W, "d4 d5 Bf4 Nf6 e3 e6 Nf3 c5 c3 Nc6 Nbd2 Bd6 Bg3 O-O Bd3",
         "Einfacher, fester Aufbau: Lf4, e3, c3 - fast gegen alles spielbar."},
        {"Damenbauern-Systeme", "Jobava-London", W, "d4 d5 Nc3 Nf6 Bf4 e6 e3 Bb4 Bd3 c5",
         "Aggressive Londoner Variante mit Sc3 - Weiss droht oft Sb5 und c7."},
        {"Damenbauern-Systeme", "Trompowsky-Angriff", W, "d4 Nf6 Bg5 Ne4 Bf4 c5 f3 Qa5+ c3 Nf6 d5",
         "Weiss greift sofort den Springer f6 an und bringt den Gegner frueh aus der Theorie."},
        {"Indische Verteidigungen", "Koenigsindisch", B, "d4 Nf6 c4 g6 Nc3 Bg7 e4 d6 Nf3 O-O Be2 e5 O-O Nc6 d5 Ne7",
         "Schwarz ueberlaesst Weiss das Zentrum und greift spaeter mit ...f5 am Koenigsfluegel an."},
        {"Indische Verteidigungen", "Gruenfeld-Indisch", B, "d4 Nf6 c4 g6 Nc3 d5 cxd5 Nxd5 e4 Nxc3 bxc3 Bg7 Nf3 c5 Be3",
         "Schwarz laesst Weiss ein grosses Zentrum bauen und beschiesst es dann mit Lg7 und ...c5."},
        {"Indische Verteidigungen", "Nimzoindisch", B, "d4 Nf6 c4 e6 Nc3 Bb4 Qc2 O-O a3 Bxc3+ Qxc3 d5 Nf3",
         "Schwarz fesselt den Springer c3 und kontrolliert e4 mit Figuren statt Bauern."},
        {"Indische Verteidigungen", "Damenindisch", B, "d4 Nf6 c4 e6 Nf3 b6 g3 Ba6 b3 Bb4+ Bd2 Be7",
         "Der Laeufer auf der langen Diagonale kontrolliert e4 - ruhig und solide."},
        {"Indische Verteidigungen", "Benoni", B, "d4 Nf6 c4 c5 d5 e6 Nc3 exd5 cxd5 d6 e4 g6 Nf3 Bg7 Be2 O-O",
         "Unausgeglichene Struktur: Schwarz bekommt die Mehrheit am Damenfluegel und aktives Spiel."},
        {"Indische Verteidigungen", "Wolga-Gambit (Benko)", B, "d4 Nf6 c4 c5 d5 b5 cxb5 a6 bxa6 Bxa6 Nc3 d6 e4 Bxf1 Kxf1 g6",
         "Schwarz opfert einen Bauern fuer dauerhaften Druck auf den Linien a und b."},
        {"Hollaendisch", "Leningrader System", B, "d4 f5 g3 Nf6 Bg2 g6 Nf3 Bg7 O-O O-O c4 d6 Nc3",
         "Schwarz kontrolliert e4 mit ...f5 und kombiniert das mit einem Koenigsindisch-Aufbau."},
        {"Fluegelspiele", "Englisch: Symmetrievariante", W, "c4 c5 Nc3 Nc6 g3 g6 Bg2 Bg7 Nf3 e6 O-O Nge7",
         "Weiss kontrolliert d5 von der Seite, der Laeufer g2 wirkt auf den Damenfluegel."},
        {"Fluegelspiele", "Englisch: Umgekehrtes Sizilianisch", W, "c4 e5 Nc3 Nf6 g3 d5 cxd5 Nxd5 Bg2 Nb6 Nf3 Nc6",
         "Sizilianisch mit vertauschten Farben - und einem Tempo mehr fuer Weiss."},
        {"Fluegelspiele", "Reti-Eroeffnung", W, "Nf3 d5 g3 Nf6 Bg2 c6 O-O Bg4 c4 e6",
         "Hypermodern: Weiss greift das Zentrum spaeter von der Seite mit c4 an."},
    };

    private static java.util.List<Line> lines;

    static synchronized java.util.List<Line> lines() {
        if (lines != null) return lines;
        java.util.List<Line> out = new java.util.ArrayList<Line>();
        for (Object[] r : RAW) out.add(build(new Line((String) r[0], (String) r[1], (Side) r[2], (String) r[3], (String) r[4], false)));
        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (OpeningBook.Line g : OpeningBook.lines()) {
            if (g.error != null) continue;
            String key = g.name + "|" + g.san;
            if (!seen.add(key)) continue;
            if (g.family == OpeningBook.Family.TROLL) continue;      // Troll-Eroeffnungen gehoeren nicht ins Training
            boolean classic = g.family == OpeningBook.Family.CLASSIC;
            String idea = classic
                    ? (g.san.endsWith("#") || g.san.endsWith("+")
                        ? "Klassisches Gambit mit einer beruehmten Falle am Ende - lerne sie, um sie zu stellen und zu vermeiden."
                        : "Klassisches Einsteiger-Gambit: ein Bauer fuer schnelle Entwicklung und Angriff.")
                    : g.soundness == OpeningBook.Soundness.WILD
                    ? "Wildes Gambit aus dem Buch der KI: objektiv fragwuerdig, aber gegen Menschen sehr gefaehrlich."
                    : "Scharfes Gambit aus dem Buch der KI: Material fuer Initiative und Angriff.";
            out.add(build(new Line(classic ? "Klassische Gambits" : "Gambits der KI", g.name, g.side, g.san, idea, true)));
        }
        lines = out;
        return lines;
    }

    private static Line build(Line l) {
        GameState s = GameState.initial();
        for (String t : l.san.trim().split("\\s+")) {
            Move m = San.parse(s, t);
            if (m == null) { l.error = "Illegaler Zug '" + t + "' in " + l.name; break; }
            l.uci.add(m.toUci());
            l.sans.add(San.format(s, m));
            s.makeMove(m);
        }
        return l;
    }

    /** Ist der Zug 'uci' nach dieser Zugfolge (ab Grundstellung) ein Theoriezug? */
    static boolean isBook(java.util.List<String> history, String uci) {
        for (Line l : lines()) {
            if (l.error != null || history.size() >= l.uci.size()) continue;
            boolean match = true;
            for (int i = 0; i < history.size() && match; i++) match = history.get(i).equals(l.uci.get(i));
            if (match && l.uci.get(history.size()).equals(uci)) return true;
        }
        return false;
    }

    /** Alle Theoriezuege in dieser Stellung (verschiedene Linien koennen verzweigen). */
    static java.util.List<Line> continuations(java.util.List<String> history) {
        java.util.List<Line> out = new java.util.ArrayList<Line>();
        for (Line l : lines()) {
            if (l.error != null || history.size() >= l.uci.size()) continue;
            boolean match = true;
            for (int i = 0; i < history.size() && match; i++) match = history.get(i).equals(l.uci.get(i));
            if (match) out.add(l);
        }
        return out;
    }

    /**
     * Name der Eroeffnung. Beruecksichtigt nur Linien, die zu ALLEN bisherigen Zuegen passen
     * (oder deren Ende bereits erreicht ist). Mehrere passende Linien derselben Gruppe ergeben
     * den Gruppennamen (z.B. "Sizilianisch"), bis die Zuege eindeutig sind.
     */
    static String identify(GameState state) {
        if (!state.isFromInitialPosition()) return "";
        java.util.List<String> history = state.getMoveHistory();
        int bestLen = 0;
        java.util.List<Line> best = new java.util.ArrayList<Line>();
        for (Line l : lines()) {
            if (l.error != null) continue;
            int n = 0;
            while (n < history.size() && n < l.uci.size() && history.get(n).equals(l.uci.get(n))) n++;
            if (n < Math.min(history.size(), l.uci.size())) continue;          // weicht ab
            int need = Math.min(l.gambitBook ? 4 : 2, l.uci.size());
            if (n < need) continue;
            if (n > bestLen) { bestLen = n; best.clear(); }
            if (n == bestLen) best.add(l);
        }
        if (best.isEmpty()) return generic(history);
        if (best.size() == 1) return label(best.get(0));
        // Theorie vor Gambits, wenn beides passt
        java.util.List<Line> theory = new java.util.ArrayList<Line>();
        for (Line l : best) if (!l.gambitBook) theory.add(l);
        if (theory.size() == 1) return label(theory.get(0));
        java.util.List<Line> pool = theory.isEmpty() ? best : theory;
        String group = pool.get(0).group;
        for (Line l : pool) if (!l.group.equals(group)) return generic(history);
        return pool.get(0).gambitBook ? generic(history) : group;
    }

    private static String label(Line l) { return l.gambitBook ? l.name : l.group + ": " + l.name; }

    private static String generic(java.util.List<String> h) {
        if (h.size() >= 2) {
            String a = h.get(0), b = h.get(1);
            if (a.equals("e2e4") && b.equals("e7e5")) return "Offene Spiele";
            if (a.equals("e2e4")) return "Halboffene Spiele";
            if (a.equals("d2d4") && b.equals("d7d5")) return "Damenbauernspiel";
            if (a.equals("d2d4") && b.equals("g8f6")) return "Indische Verteidigungen";
            if (a.equals("d2d4")) return "Damenbauernspiel";
            if (a.equals("c2c4")) return "Englische Eroeffnung";
            if (a.equals("g1f3")) return "Reti-Eroeffnung";
        }
        return "";
    }

    static java.util.List<String> groups() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        for (Line l : lines()) if (l.error == null && !out.contains(l.group)) out.add(l.group);
        return out;
    }
}
