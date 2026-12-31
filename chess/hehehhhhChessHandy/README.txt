hehehhhh Schach fuer das Handy (iPhone und Android) - Stand 0.0.8

WAS IST DAS?
Dieselbe KI wie in der BlueJ-Version (eigene Engine, Elo-Stufen 400-2800 und Maximum,
alle Spielstile und Gambits), als App fuer den Browser des Handys. Der Java-Code wird
mit TeaVM nach JavaScript uebersetzt (www/core.js) und laeuft komplett auf dem Handy,
auch ohne Internet. Stockfish wird nicht gebraucht.

ORDNER
  www/                fertige App - diesen Ordner auf einen Webserver legen
    index.html        Oberflaeche
    app.js, style.css Bedienung und Aussehen
    core.js           die Engine (aus Java uebersetzt, nicht von Hand aendern)
    engine-worker.js  laesst die Engine im Hintergrund rechnen (2 Threads: Spiel + Analyse)
    pieces.js         Figuren (dieselben Vektorfiguren wie am Computer)
    sw.js             Offline-Speicher
  src/WebCore.java    Bruecke zwischen Engine und Oberflaeche
  pom.xml             Bauanleitung fuer core.js

AUFS IPHONE BRINGEN (ohne Mac, kostenlos)
1. Den Ordner www irgendwo per HTTPS veroeffentlichen, z.B.
   - Netlify Drop: app.netlify.com/drop oeffnen und den Ordner www hineinziehen, oder
   - GitHub Pages: Ordner in ein Repository legen, Pages einschalten.
2. Die Adresse auf dem iPhone in Safari oeffnen.
3. Teilen-Knopf > "Zum Home-Bildschirm". Danach startet die App wie eine normale App,
   im Vollbild und auch offline.
Android: in Chrome oeffnen > Menue > "App installieren".

BEDIENUNG
  Neu        neue Partie: Farbe, Staerke (Elo), Spielstil, Bedenkzeit, Buch,
             "KI darf Aufgabe anbieten"
  Zurueck    nimmt deinen letzten Zug (und die Antwort der KI) zurueck
  KI-Zug     nimmt den letzten Zug der KI zurueck - du setzt einen anderen Zug fuer die KI
             und siehst, wie sich die Stellung entwickelt. Nochmal tippen = KI rechnet neu.
  Tipp       zeigt den besten Zug als Pfeil
  Variante   freies Ziehen fuer beide Seiten ("was waere wenn"); "Zur Partie" stellt alles
             wieder her
  Mehr       Brett drehen, Bewertungsbalken an/aus, Partie als PGN kopieren, Aufgeben
Ziehen: Figur antippen und Zielfeld antippen, oder Figur ziehen.
Die Partie wird automatisch gespeichert.

NEU IN 0.0.8 (wie in der Computer-Version, Details dort in README.txt)
- Stil "Aggressiv": die KI versucht so schnell wie moeglich mattzusetzen - unter 900 Elo mit
  Schaefermatt und Damenausfluegen, bis 1499 mit billigen Fallen (Legal, Englund, Kieninger,
  Sibirische Falle ...), darueber mit Opferangriffen und kalter Mattjagd. Immer das kuerzeste Matt.
- Die KI gibt nicht mehr von selbst auf, sondern BIETET die Aufgabe an. "Weiterspielen"
  startet den Comeback-Modus: volle Staerke, Fallen, Patt-Tricks und Dauerschach, um die
  Partie noch zu drehen. Es wird nur einmal pro Partie gefragt.

ENGINE NEU BAUEN (nach Aenderungen am Java-Code)
Voraussetzung: Java 17+ und Maven.
  cd hehehhhhChessHandy
  mvn -q package
Das uebersetzt die Engine-Dateien aus ../hehehhhhChessv0.0.2 neu nach www/core.js.
Danach in www/sw.js die VERSION erhoehen, damit Handys die neue Version laden.

ECHTE APP IM APP STORE (spaeter, optional)
Der Ordner www kann mit Capacitor (capacitorjs.com) in eine iOS-App verpackt werden:
  npm i @capacitor/core @capacitor/cli @capacitor/ios
  npx cap init "hehehhhh Schach" de.hehehhhh.schach --web-dir www
  npx cap add ios && npx cap open ios
Dafuer braucht man einen Mac mit Xcode und fuer den App Store ein Apple-Entwicklerkonto
(99 USD pro Jahr). Fuer den eigenen Gebrauch reicht der Weg ueber den Home-Bildschirm.

GRENZEN
- JavaScript rechnet etwa 3-5x langsamer als Java am PC. Die Stufen bis 2400 merken davon
  nichts; "Maximum" ist auf dem Handy schaetzungsweise 100-200 Elo schwaecher als am PC
  (nicht gemessen; ein schnelles Handy liegt naeher am PC).
- Die Analyse nach der Partie (Brillant/Patzer-Liste), Training und Puzzles gibt es
  bisher nur in der Computer-Version.
