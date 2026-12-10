/**
 * Freche Sprueche des Ragebait-Taktikers (Sprechblase an der KI-Leiste).
 * Frech, aber nie beleidigend. Grosse Momente (Matt, Unterverwandlung, Geschenk des Gegners,
 * Troll-Eroeffnung) werden immer kommentiert, sonst hoechstens jeden zweiten Zug.
 */
final class Taunts {
    private final java.util.Random random = new java.util.Random();
    private int lastPly = -10;
    private final java.util.Set<String> usedOpenings = new java.util.HashSet<String>();
    private static final java.util.Set<String> NORMAL_FIRST_MOVES = new java.util.HashSet<String>(java.util.Arrays.asList(
            "e2e4", "d2d4", "c2c4", "g1f3", "b1c3", "e7e5", "d7d5", "c7c5", "e7e6", "c7c6", "g8f6", "b8c6"));

    void reset() { lastPly = -10; usedOpenings.clear(); }

    /** Ein ganz normaler erster Zug (1.e4, 1...e5 auf 1.e4 ...) ist noch kein Troll-Zug. */
    private static boolean ordinaryMove(GameState state, String uci) {
        if (!NORMAL_FIRST_MOVES.contains(uci)) return false;
        java.util.List<String> h = state.getMoveHistory();
        if (h.isEmpty()) return true;
        if (h.size() == 1) return !(h.get(0).equals("d2d4") && uci.equals("e7e5"));   // Englund ist schon der Troll-Zug
        return false;
    }

    String pick(GameState state, ComputerPlayer.Decision d) {
        int ply = state.plyCount();
        String note = d.note == null ? "" : d.note;
        String text = null;
        boolean big = false;

        if (d.mateIn != null && d.mateIn == 1) {
            big = true;
            text = note.contains("Unterverwandlung") ? one("Matt mit Unterverwandlung. Einfach weil's geht.", "Eine Dame waere zu einfach gewesen. Matt.")
                    : note.contains("Bauer") ? one("Matt mit dem Bauern. Stilvoll, oder?", "Ein Bauer erledigt das. GG.")
                    : note.contains("Springer") ? one("Springer-Matt. Elegant wie immer.", "Der Springer macht den Rest. GG.")
                    : note.contains("Koenig") ? "Der Koenig setzt selbst matt. Ja, wirklich."
                    : one("Matt. GG, war nett mit dir.", "Und tschuess. Matt.");
        } else if (note.contains("Unterverwandlung")) {
            big = true;
            text = one("Springer statt Dame - weil ich's kann.", "Eine Dame waere zu einfach.", "Unterverwandlung. Du schaffst das trotzdem nicht.");
        } else if (d.opponentLossCp != null && d.opponentLossCp >= 250) {
            big = true;
            text = one("Danke fuer das Geschenk!", "Bist du sicher? Zu spaet.", "Oh. Oh nein. Fuer dich.", "Das war ein Zug. Leider kein guter.");
        } else if ("Buch".equals(d.source) && d.opening != null && !usedOpenings.contains(d.opening)
                && d.move != null && !ordinaryMove(state, d.move.toUci())) {
            // erst beim typischen Troll-Zug sticheln (Ke2, Qh5, g4 ...), nicht schon bei 1.e4
            text = openingTaunt(d.opening);
            if (text != null) { usedOpenings.add(d.opening); big = true; }
        }

        if (text == null && ply - lastPly >= 4) {
            if (note.contains("Damenjagd")) text = one("Deine Dame sieht muede aus.", "Lauf, Dame, lauf!", "Wohin jetzt mit der Dame?");
            else if (note.contains("Gabel")) text = one("Gabel! Such dir was aus.", "Beides gleichzeitig retten? Viel Glueck.");
            else if (note.contains("Fesselung")) text = one("Die Figur bleibt schoen da stehen.", "Festgenagelt.");
            else if (note.contains("Koenigsspaziergang")) text = one("Mein Koenig macht einen Spaziergang.", "Der Koenig will auch mal was sehen.");
            else if (note.contains("Harry")) text = one("Harry der h-Bauer kommt zu Besuch.", "Der h-Bauer hat heute Grosses vor.");
            else if (note.contains("Randbauer")) text = one("Der Randbauer will auch mal mitspielen.", "Ein kleiner Spaziergang am Rand.");
            else if (note.contains("Tausch verweigert")) text = one("Tauschen? Nee, wir bleiben noch zusammen.", "Kein Tausch. Das hier soll noch dauern.");
            else if (note.contains("opfer")) text = one("Nimm ruhig. Was soll schon passieren?", "Gratis. Fast.");
            else if (note.contains("Bauernraub")) text = one("Den nehm ich mal mit.", "Danke fuer den Bauern.");
            else if (note.contains("Schach")) text = one("Schach. Nur zur Erinnerung.", "Hallo Koenig!");
            else if (random.nextInt(100) < 12) text = one("Hmm, interessant ...", "Ich hab Zeit.", "Gleich wird's lustig.", "Du schaffst das. Vielleicht.");
        }
        if (text == null) return null;
        if (!big && ply - lastPly < 4) return null;
        lastPly = ply;
        return text;
    }

    private String openingTaunt(String name) {
        if (name.startsWith("Bongcloud")) return one("Bongcloud. Ich brauche keine Rochade.", "Der Koenig geht vor. Respekt.");
        if (name.startsWith("Parham")) return one("Dame raus im zweiten Zug. Profi-Move.", "Hallo f7, ich bin's.");
        if (name.startsWith("Grob")) return "g4! Weil ich's kann.";
        if (name.startsWith("Borg")) return "Borg-Verteidigung. Widerstand ist zwecklos.";
        if (name.startsWith("Angelruten")) return "Na, beisst du an?";
        if (name.startsWith("Stafford") || name.startsWith("Englund") || name.startsWith("Blackburne")
                || name.startsWith("Lettisch") || name.startsWith("Fried"))
            return one("Das ist ganz sicher keine Falle.", "Nimm ruhig den Bauern. Ganz ungefaehrlich.");
        return null;
    }

    private String one(String... options) { return options[random.nextInt(options.length)]; }
}
