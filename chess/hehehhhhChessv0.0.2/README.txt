hehehhhhChessv0.0.2 - BlueJ Chess (Gambit Edition, Stand 0.0.8)

STOCKFISH IST JETZT OPTIONAL:
Die KI spielt und analysiert standardmaessig mit der eigenen Java-Engine - ohne Stockfish.
Wer Stockfish trotzdem nutzen will: stockfish.exe (nicht im Repository, zu gross fuer GitHub)
aus dem alten Ordner hehehhhhChessv0.0.1 in diesen Ordner kopieren und unter
Extras > Einstellungen > Stockfish den Haken "Stockfish verwenden" setzen.

HANDY-VERSION: siehe Ordner ../hehehhhhChessHandy (README.txt dort).

START:
1. In BlueJ "Projekt oeffnen" und diesen Ordner auswaehlen.
2. "Uebersetzen" klicken.
3. Rechtsklick auf StartChess > main(String[] args) > {} eingeben.

TEST:
Rechtsklick auf TestRunner > main starten. Prueft Zuggenerator (Perft), FEN, SAN,
PGN, Uhr, alle Buch- und Theorielinien, die Zugbewertung (Brillant ... Patzer),
die Puzzle-Sammlung, die interne Engine und ob Stockfish antwortet.

NEU IN 0.0.8 - Mattjagd im Stil "Aggressiv", Aufgabe anbieten und Comeback-Modus
- AGGRESSIV = SO SCHNELL WIE MOEGLICH MATT, mit Taktiken je Spielstaerke (gegen Menschen):
  * unter 900 Elo "Schaefermatt & Damenausflug": Schaefermatt-Versuche (Lc4 + Dh5/Df3),
    fruehe Damenausfluege auf f7/f2, Hoffnungsschach (Mattdrohungen in der Hoffnung,
    dass du sie uebersiehst), jedes Schach ist willkommen.
  * 900-1499 "Billige Fallen": Legal-Falle, Damiano, Petroff-Falle (Sc6+), erstickte Matt im
    Caro-Kann (Sd6#), Philidor-Falle, Fried Liver; mit Schwarz Blackburne-Shilling,
    Englund, Stafford, Angelrute, Mortimer, Arche Noah, Lasker-Falle (fxg1=S+),
    Kieninger (Sd3#), Elefantenfalle und Sibirische Falle (Dh2#). Dazu Gabeln und Schachs.
    Die Fallenlinien laufen nur weiter, solange du mitspielst - das Matt am Ende wird
    immer gezogen. 53 Linien, alle beim Start auf Legalitaet geprueft.
  * 1500-2099 "Opferangriff": Opfer am Koenig (nur wenn die Engine sie fuer haltbar haelt),
    Bauernsturm, Koenigsjagd.
  * ab 2100 und Maximum "Kalte Mattjagd": unter fast gleich guten Zuegen der mit dem
    meisten Druck auf den Koenig, Damen bleiben auf dem Brett.
  * Auf allen Stufen: sieht die KI ein Matt, spielt sie das kuerzeste (vorher waren alle
    gesehenen Matts gleich viel wert).
- KEIN AUTOMATISCHES AUFGEBEN MEHR: steht die KI hoffnungslos, BIETET sie die Aufgabe an
  ("Die KI bietet Aufgabe an" mit Annehmen / Weiterspielen).
  * Annehmen: du gewinnst.
  * Weiterspielen: COMEBACK-MODUS fuer den Rest der Partie. Die KI spielt dann mit voller
    Engine-Staerke (egal welche Elo eingestellt ist) und sucht nicht den objektiv besten,
    sondern den Zug mit den groessten Rettungschancen gegen einen Menschen:
    fuer jeden Kandidaten rechnet sie aus, welche Antworten fuer dich "naheliegend" sind
    (was ein Spieler deiner Staerke sieht - geschaetzt aus der eingestellten Elo, weil man
    meist gegen eine KI in der Naehe der eigenen Staerke spielt) und wie es danach wirklich
    steht. Fallen, bei
    denen der natuerliche Zug ein Fehler ist, Patt-Tricks (z.B. "wilder Turm") und
    Dauerschach werden so gezielt gesucht. Im Infotext steht, wie gross die Chance ist,
    dass du danebengreifst. Haelt die Stellung wieder, spielt sie einfach den besten Zug.
  * Nach einem abgelehnten Angebot fragt sie nicht noch einmal. Nimmst du Zuege bis vor
    das Angebot zurueck, ist der Comeback-Modus wieder aus.
  * Abschaltbar unter Einstellungen > Engine ("KI darf Aufgabe anbieten"); dann spielt sie
    einfach normal bis zum Ende weiter.
  * Gemessen (Selbstpartien gegen das menschliche Modell, 36 verlorene Stellungen aus den
    Puzzles, -600 bis -2500 Centipawns):
      Gegner 1200: KI bleibt auf ihrer Stufe 1200 -> rettet 4 (2 gewonnen),
                   Comeback-Modus                  -> rettet 30 (25 gewonnen).
      Gegner 1600: Comeback-Modus rettet 22, reines Spiel mit voller Staerke 23 -
                   die Fallen-Suche kostet also nichts, ist gegen das Modell aber auch nicht
                   messbar besser (Unterschiede von +-4 sind Zufall). Gegen echte Menschen,
                   die eher in Fallen laufen, sollte sie mehr bringen; das ist nicht gemessen.

NEU IN 0.0.7 - Eigene Engine, menschliche Elo-Stufen, viel mehr Gambits, Handy-App
- EIGENE ENGINE STATT STOCKFISH: spielt, gibt Tipps und analysiert ohne Stockfish.
  * Mehrere beste Varianten gleichzeitig (MultiPV), bessere Zeiteinteilung:
    klare Zuege (Schlagen zurueck, einziger guter Zug) kommen schnell, bei schwierigen
    Stellungen, wechselndem besten Zug oder fallender Bewertung rechnet sie laenger.
  * Staerke gemessen gegen Stockfish mit Elo-Begrenzung 2000 (je 0,5 s pro Zug, 32 Partien):
    +21 =2 -9, also etwa 2140 Elo bei 0,5 s - mit mehr Bedenkzeit staerker.
  * Stockfish laesst sich in den Einstellungen zuschalten (dann wie bisher).
- MENSCHLICHE ELO-STUFEN (400 bis 2800, dazwischen stufenlos):
  Die KI "rechnet" pro Zug unterschiedlich tief (bei 400 meist nur den eigenen Zug,
  bei 2400 sieben bis neun Halbzuege), uebersieht unauffaellige Zuege (Rueckzuege,
  lange Laeuferzuege, Springer am Rand) eher als Schlagzuege und Schachs und waehlt
  zwischen aehnlich guten Zuegen wie ein Mensch. Fehler entstehen so aus Uebersehen und
  zu kurzem Rechnen - nicht aus Zufallszuegen. In klar gewonnenen Stellungen bleibt sie
  zielstrebig (nimmt freies Material, zieht nicht sinnlos herum).
  Kalibriert mit Selbstpartien gegen Daten von lichess (siehe "ELO-STUFEN" unten).
- KI GIBT AUF: steht sie drei eigene Zuege in Folge hoffnungslos (oder Matt in Sicht),
  gibt sie auf statt sinnlos weiterzuziehen. (Ab 0.0.8: sie bietet die Aufgabe an, siehe oben.)
- GAMBITS: 220 Buchlinien, davon 178 Gambits, jede mit Stockfish nachgeprueft
  (Opfer nur, wenn die Stellung danach haelt: hoechstens -1,0 bei "scharf", -1,8 bei "wild").
  Neu u.a.: Koenigsgambit (Kieseritzky, Modern, Fischer, Cunningham, Laeufergambit,
  Allgaier), Evans, Daenisch, Smith-Morra, Blackmar-Diemer (+ Ryder), Marshall-Angriff,
  Albin, Englund, Wiener Gambit, Hamppe-Allgaier, Max Lange, Urusov, Belgrader Gambit,
  Lolli, Tennison, Milner-Barry, Alekhine-Chatard, Staunton, Schliemann, Lettisch,
  Philidor-Gegengambit, Fritz, Ulvestad, Traxler, Falkbeer, Islaendisch, Budapester,
  Benko, Blumenfeld, Schara-Hennig, Katalanisch u.v.m.
  Zuordnung zu den Stilen (Anzahl Linien):
    Aggressiv 143 - Gambit-Chaos 138 - Taktiker 56 - Anfaenger-Gambits 35 -
    Mittelspiel 33 - Verteidiger 22 (sichere Antworten auf Gambits) - Endspiel 22 -
    Theoretiker 19 - Positionell 14 (dazu das Theoriebuch).
  Gegen gegnerische Gambits spielen Verteidiger und Endspieler gepruefte sichere
  Widerlegungen (z.B. Fischer gegen das Koenigsgambit).
- KI-ZUG AENDERN (Strg+E): nimmt den letzten Zug der KI zurueck, du setzt einen anderen
  Zug fuer sie und spielst von dort weiter.
- VARIANTE (Strg+B): freies Ziehen fuer beide Seiten ("was waere wenn"), Uhr angehalten.
  "Zur Partie" stellt die echte Partie wieder her.
- ANALYSE: laeuft ohne Stockfish auf mehreren Prozessorkernen parallel; die Partie-Elo
  wird jetzt mit Bereich angezeigt (z.B. "1400" und darunter "1250 - 1550") und richtet
  sich nach den typischen Genauigkeiten auf lichess.

NEU IN 0.0.6 - Ragebait-Taktiker und automatischer Stil
- TAKTIKER = RAGEBAIT: spielt gegen Menschen so nervig wie moeglich - und gewinnt trotzdem.
  * Troll-Eroeffnungen: Bongcloud (Ke2), Parham-Angriff (frueh Dh5) mit Schaefermatt-Falle,
    Grob (g4), Borg-Verteidigung (...g5), Angelruten-Falle, dazu die Fallen Stafford,
    Englund, Blackburne-Shilling, Lettisch und Fried Liver. Ein Matt im Buch wird immer gespielt.
  * Mittelspiel: jagt deine Dame, sucht Gabeln und Fesselungen, schnappt Bauern,
    schiebt "Harry den h-Bauern" und verweigert jeden Tausch (im Gewinn erst recht).
  * Klar gewonnen: zieht den Sieg in die Laenge, macht Koenigsspaziergaenge und
    verwandelt in Springer, Turm oder Laeufer statt Dame - aber nur, wenn Stockfish
    bestaetigt, dass es trotzdem gewonnen (oder Matt) bleibt.
  * Matt am liebsten mit einem Bauern, einem Springer oder einer Unterverwandlung
    (unter den Mattvarianten, die hoechstens zwei Zuege laenger sind).
  * Freche Sprueche in einer Sprechblase neben der KI ("Deine Dame sieht muede aus.",
    "Springer statt Dame - weil ich's kann."). Nie beleidigend, und nicht bei jedem Zug.
  * Sicherungen: waehlt nur unter Zuegen, die Stockfish fuer gut haelt, gibt keine gewonnene
    Stellung her, und gegen Engines gibt es keine Troll-Zuege.
- AUTOMATISCH (ersetzt "Solide"): die KI liest deine Zuege und waehlt den passenden Stil.
  Gemessen werden Schachs, Opfer, Bauernsturm, Rueckzuege, Abtausch und - mit Stockfish -
  wie viele Centipawns deine Zuege kosten.
  * du greifst wild an      -> Verteidiger (abfangen und kontern)
  * du tauschst gern        -> Endspiel-Spezialist
  * du spielst passiv       -> Aggressiv (volle Staerke) bzw. Mittelspiel-Kaempfer
  * du patzt oft            -> Ragebait-Taktiker
  * du spielst sehr genau   -> reine Engine
  * sonst                   -> Positionsspieler; im Endspiel immer der Endspiel-Spezialist
  Die ersten vier Zuege beobachtet sie nur. Gewechselt wird erst, wenn zwei Zuege
  hintereinander denselben neuen Stil ergeben, und hoechstens alle fuenf Zuege. Der aktuelle Stil steht unter dem Namen
  der KI ("Automatisch · jetzt Verteidiger"), ein Wechsel erscheint als Sprechblase.
  Gegen Engines spielt "Automatisch" wie bisher "Solide": immer den objektiv besten Zug.
- FLUESSIGER: Die Vektorfiguren aus 0.0.5 wurden bei jedem Bild neu berechnet (Verlaeufe,
  Schattierung) - das machte Animationen und Ziehen ruckelig. Jetzt wird jede Figur nur
  einmal gezeichnet und danach als Bild kopiert (auch bei 125 %/150 % Windows-Skalierung
  gestochen scharf), das Brett ist ebenfalls zwischengespeichert, und waehrend einer
  Zug-Animation wird nur noch der Bereich um die ziehende Figur neu gezeichnet.
  Ein Brett-Bild ist dadurch etwa 10x, ein Animationsschritt etwa 10-80x schneller.

NEU IN 0.0.5 - Neue Figuren und 10 Spielstile
- FIGUREN: neue Vektor-Figuren im Staunton-Stil (Umrisse nach dem "cburnett"-Satz,
  BSD-Lizenz), gestochen scharf in jeder Groesse. Ansicht > Figuren:
  Neo (plastisch, mit Schattierung), Klassisch (flach) oder Schrift (die alten Figuren).
- SPIELSTILE: zu Solide / Aggressiv / Gambit-Chaos (unveraendert) kommen 7 neue Stile.
  Jeder hat ein eigenes Eroeffnungsrepertoire und eigene Vorlieben im Mittel- und Endspiel:
  * Anfaenger-Gambits: die klassischen Gambits und Fallen fuer Einsteiger - Koenigsgambit,
    Daenisch, Evans, Moeller, Schottisches Gambit, Fried Liver, Smith-Morra,
    Blackmar-Diemer, Staunton; als Schwarz Stafford, Blackburne-Shilling, Lettisch,
    Englund, Albin, Budapester, Benko.
  * Verteidiger (wie Petrosjan): Rochade, Figuren decken, Abtausch im Vorteil,
    keine Schwaechen vor dem Koenig. Caro-Kann, Slawisch, Berliner, Londoner.
  * Positionsspieler (wie Karpow): Entwicklung, Zentrum, Vorposten, Laeuferpaar,
    gesunde Bauernstruktur. Katalanisch, Spanisch, Englisch, Nimzoindisch.
  * Taktiker (wie Tal): Schachs, Opfer, forcierende Zuege. Schottisch, Wiener,
    Koenigsgambit, Najdorf, Drachen, Benoni.
  * Theoretiker (Eroeffnungsfokus): spielt alle 47 Theorie-Hauptvarianten bis zum Ende
    und danach praktisch fehlerfrei - auch gegen Engines.
  * Mittelspiel-Kaempfer (wie Kasparow): keine fruehen Abtausche, Damen bleiben drauf,
    Raum und Initiative. Koenigsindisch, Gruenfeld, offenes Sizilianisch.
  * Endspiel-Spezialist (wie Capablanca): tauscht ab (gern die Damen), schiebt
    Freibauern, aktiviert den Koenig. Abtauschvarianten, Berliner, Petroff.
  Wie bei "Aggressiv" waehlt die KI nur unter den guten Zuegen von Stockfish (Toleranz
  0,1 - 0,45 Bauern je nach Stil) und nie gegen Engines. Neu: die neuen Stile wirken auf
  jeder Stockfish-Stufe ab 1320 Elo; der Stil entscheidet dort nur zwischen Zuegen, die
  nicht staerker sind als der Zug, den die begrenzte Stockfish-Stufe ohnehin gewaehlt haette.
- "Neue Partie" ist jetzt zweispaltig, mit allen Stilen und einer Beschreibung.
  Hilfe > Hilfe und Tastenkuerzel erklaert jeden Stil.
- Das Training hat eine neue Gruppe "Klassische Gambits" (Filter "Gambits").

NEU IN 0.0.4 - Lernen wie auf chess.com (die Spiel-KI ist unveraendert)
Oben gibt es jetzt vier Bereiche: Spielen | Analyse | Training | Puzzles.

- ANALYSE (Strg+R, oder "Analyse" auf der Ergebnis-Karte):
  Jeder Zug bekommt ein Symbol wie auf chess.com: Brillant !!, Starker Zug !, Bester Zug,
  Exzellent, Gut, Theorie, Erzwungen, Ungenauigkeit ?!, Fehler ?, Chance verpasst, Patzer ??.
  Uebersicht mit Genauigkeit pro Seite, geschaetzter Spielstaerke (Elo) und Noten fuer
  Eroeffnung, Mittelspiel und Endspiel. Danach Zug fuer Zug: Erklaerung des Coachs, bester
  Zug als gruener Pfeil, Bewertungsverlauf mit markierten Fehlern, "Naechster Fehler",
  "Nochmal" (den Zug selbst noch einmal versuchen) und "Weiterspielen" ab jeder Stellung.
  "Fehler als Puzzles" speichert deine eigenen Fehler als Aufgaben (Puzzles > Eigene).
  Schnell = 0,3 s pro Stellung, Gruendlich = 1 s. Auch PGN-Partien koennen analysiert werden.
  Grundlage ist wie bei chess.com der Verlust an Gewinnwahrscheinlichkeit gegenueber dem
  besten Zug; die Analyse laeuft in einem eigenen Stockfish-Prozess.

- LIVE-COACH (Lernen > Live-Coach, oder Haken im Fenster "Neue Partie"):
  Waehrend der Partie bewertet der Coach jeden deiner Zuege sofort (Symbol auf dem Brett und
  in der Zugliste) und erklaert ihn: was der Zug macht, was er einstellt, was besser war.
  Bei Fehlern: "Zuruecknehmen" zeigt danach den besseren Zug als Pfeil. Ausserdem warnt er vor
  Drohungen des Gegners und meldet, wenn die KI selbst ungenau gespielt hat.
  Der Coach rechnet mit nur einem Thread nebenher, damit die KI nicht gebremst wird.

- TRAINING (Strg+T): Eroeffnungen lernen. Ueber 45 Hauptvarianten (Italienisch, Spanisch,
  Sizilianisch, Franzoesisch, Caro-Kann, Damengambit, Koenigsindisch, Nimzo, Englisch ...) und
  alle Gambits der KI. "Lernen" zeigt jeden Zug mit Pfeil und Erklaerung, "Ueben" fragt ihn ab.
  Falsche Zuege bewertet die Engine (Ungenauigkeit/Fehler/Patzer) und der Coach erklaert die
  Theorie; der Zug wird zurueckgenommen. Fortschritt wird gespeichert (gelber/gruener Punkt).
  Am Ende: "Gegen KI" spielt die Stellung mit Coach gegen die KI weiter.

- PUZZLES (Strg+P): 701 mitgelieferte Taktik-Aufgaben (puzzles.txt, mit Stockfish erzeugt und
  auf eindeutige Loesung geprueft). Bewertet (eigene Puzzle-Wertung, startet bei 1200),
  Themen (Matt in 1/2/3, Gabel, Fesselung, Abzugsschach, Opfer, Grundreihe, Endspiel ...),
  Puzzle-Rush (3 Minuten, wird immer schwerer, 3 Fehler = Ende) und Eigene (aus deinen
  analysierten Partien). Tipp (erst Figur, dann Zug), Loesung, Nochmal.
  Neue Puzzles erzeugen: Rechtsklick auf PuzzleGenerator > main, z.B. {"500", "puzzles.txt", "3"}.

Hinweise: Die Erklaerungen entstehen regelbasiert aus der Engine-Bewertung und erkannten
Mustern (Gabel, Fesselung, haengende Figur, Matt, Entwicklung ...) - offline, ohne Internet.
Die Elo-Schaetzung und die Puzzle-Wertungen sind Naeherungen.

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
- Ergebnis-Karte am Partieende (Analyse / Neue Partie / Revanche) und Klaenge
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

ELO-STUFEN (Messung fuer 0.0.7)
Je 12 Selbstpartien pro Stufe (0,4 s pro Zug, ohne Buch), jeder Zug mit Stockfish
(Tiefe 12) bewertet. Genauigkeit nach der lichess-Formel; Zielwerte = typische
Genauigkeit echter Spieler dieser Wertungszahl auf lichess.
   Stufe   Genauigkeit   Ziel    grobe Patzer je Partie (Ziel)
    400       65 %       58 %        4,4   (ca. 3,2)
    800       66 %       66 %        5,6   (ca. 2,8)
   1200       71 %       73 %        4,9   (ca. 2,5)
   1600       80 %       78 %        2,9   (ca. 2,0)
   2000       82 %       82 %        2,2   (ca. 1,6)
   2400       87 %       85 %        0,8   (ca. 1,2)
   2800       89 %       -           1,5   (ca. 0,9)
Die Messung streut um etwa +-3 % Genauigkeit. Bekannte Abweichung: zwischen 800 und
1200 patzt die KI etwas haeufiger grob als echte Spieler, spielt dafuer zwischen den
Patzern genauer. "Maximum" macht keine absichtlichen Fehler.

WICHTIG:
- Keine alte ChessGame.java in diesen Ordner kopieren.
- Der Ordner ist ein eigenstaendiges Projekt.
