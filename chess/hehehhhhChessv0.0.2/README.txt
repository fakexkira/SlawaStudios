hehehhhhChessv0.0.2 - BlueJ Chess (Gambit Edition, Stand 0.0.3)

WICHTIG VOR DEM ERSTEN START:
stockfish.exe ist NICHT im Repository (die Datei ist zu gross fuer GitHub).
Kopiere stockfish.exe aus dem alten Ordner hehehhhhChessv0.0.1 in diesen Ordner.
Ohne Stockfish spielt die KI mit der eingebauten Java-Engine (deutlich schwaecher).
Alternativ: Extras > Einstellungen > Stockfish > Programmdatei auswaehlen.

START:
1. In BlueJ "Projekt oeffnen" und diesen Ordner auswaehlen.
2. "Uebersetzen" klicken.
3. Rechtsklick auf StartChess > main(String[] args) > {} eingeben.

TEST:
Rechtsklick auf TestRunner > main starten. Prueft Zuggenerator (Perft), FEN, SAN,
PGN, Uhr, alle Buchlinien, die interne Engine und ob Stockfish antwortet.

NEU IN 0.0.3
- Die KI antwortet jetzt in etwa 1 Sekunde statt 4-50 Sekunden (vorher bekam Stockfish
  die volle Uhrzeit und plante bei 10+0 bis zu 50 s pro Zug). Einstellbar unter
  KI > KI-Tempo: Blitzschnell (~0,3 s), Schnell (~1 s, Standard), Normal (~3 s),
  Gruendlich (~8 s) und Turnier (teilt die Uhr ein, am staerksten, aber langsam).
  Steht der beste Zug frueh fest, zieht die KI sofort; ein einziger legaler Zug kommt sofort.
- Neue Oberflaeche: dunkles Design, Spielerleisten mit Uhr, geschlagenen Figuren und
  Materialvorteil, Zugliste mit Klick-Navigation, Bewertungsverlauf (anklickbar),
  Engine-Karte mit Bewertung, Tiefe und Hauptvariante.
- Fenster "Neue Partie" mit Farbe, Staerke-Regler, Stil, Gegner, Bedenkzeit und Tempo.
- Vorzuege: waehrend die KI rechnet, kannst du deinen naechsten Zug schon eingeben (rot).
- Pfeile und Markierungen mit der rechten Maustaste, Umwandlungsauswahl direkt auf dem Brett.
- Ergebnis-Karte am Partieende (Neue Partie / Revanche / Ansehen) und Klaenge
  (abschaltbar unter Extras).
- Opfer der KI werden in der Zugliste mit !? markiert.

NEU IN 0.0.2
Bedienung
- Zug zuruecknehmen (Strg+Z) - auch waehrend die KI schon rechnet. Strg+Y stellt wieder her.
  Die Uhr wird dabei auf den damaligen Stand zurueckgesetzt.
- Blaettern mit Pfeiltasten, Pos1/Ende oder Klick in die Zugliste. Wer in einer alten
  Stellung zieht, spielt von dort weiter.
- Zuege bestaetigen (Extras): jeder Zug erst mit Enter ausfuehren - Schutz vor Fehlklicks.
- Figuren ziehen per Drag & Drop oder Klick-Klick, Rechtsklick hebt die Auswahl auf.
- Bedenkzeiten mit Inkrement (1+0 bis 60+30 oder eigene), Brett drehen, 6 Brettfarben,
  Animation, Koordinaten, Bewertungsbalken, Engine-Variante, Tipp (Strg+H),
  "KI zieht" (Strg+M), Seiten tauschen, Zwei-Spieler/Analyse-Modus, Remis anbieten, Aufgeben.
- FEN laden/kopieren, PGN speichern/laden/einfuegen/kopieren.
- Alle Einstellungen werden gespeichert und beim naechsten Start wieder geladen.

Engine
- Maximum denkt nach dem KI-Tempo (siehe 0.0.3); "Turnier" spielt nach der Uhr.
- Threads und Hash einstellbar (Einstellungen > Stockfish). Mehr = staerker.
- Neue interne Java-Engine (Alpha-Beta mit Transpositionstabelle, Nullzug, LMR,
  Ruhesuche, PeSTO-Bewertung, Koenigssicherheit) fuer die Stufen ohne Stockfish.

Stil und Gambits
- Stil "Aggressiv" oder "Gambit-Chaos": die KI holt sich von Stockfish die besten
  4-5 Zuege und waehlt darunter den gefaehrlichsten (Opfer, Schach, Koenigsangriff,
  Bauernsturm, keine Damentausche) - solange er hoechstens 0,35 bzw. 0,95 Bauern
  schlechter ist. Gewinnstellungen werden nie verschenkt, Matt wird immer gespielt.
- Eroeffnungsbuch mit ueber 40 seltenen Gambits im Stil des Alien-Gambits, z.B.
  Alien, Halloween, Frankenstein-Dracula, Cochrane, Jerome, Hector, Halasz,
  Boden-Kieseritzky, Diemer-Duhm, Alapin (Franzoesisch), Tal-Gambit, Fluegelgambits,
  als Schwarz Portugiesisch, Elefant, Rousseau, Brentano, Traxler, Fajarowicz,
  Geier (Vulture), Bellon, From, Hartlaub-Charlick, Lewis, Ponziani-Gegengambit ...
  Liste: Hilfe > Gambits im Buch. Ein Lieblingsgambit kann unter KI > Bevorzugtes
  Gambit fest eingestellt werden.

GEGEN ANDERE BOTS (z.B. chess.com Maximum)
Staerke "Maximum", Gegner "Engine/Bot", KI-Tempo "Gruendlich" oder "Turnier".
Als deine Farbe die Farbe des fremden Bots
waehlen, dessen Zuege hier eingeben und die Antworten dort nachspielen.
In diesem Modus weicht die KI nie vom besten Zug ab und spielt nur korrekte,
scharfe Eroeffnungen (keine wilden Gambits). Ehrlich gesagt: auf diesem Niveau
enden Engine-gegen-Engine-Partien meist remis - Siege sind moeglich, aber nicht garantiert.

WICHTIG:
- Keine alte ChessGame.java in diesen Ordner kopieren.
- Der Ordner ist ein eigenstaendiges Projekt.
