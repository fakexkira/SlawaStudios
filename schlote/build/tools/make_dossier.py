# Quellendossier "Im Schatten der Schlote" -> dossier.html -> ../Quellendossier.pdf (Playwright)
# Alle Angaben aus den Fotos (Schulbuch S. 94-115, vier GEO-Epoche-Artikel) und den
# im Quellenverzeichnis genannten Zusatzquellen. Kuerzel in eckigen Klammern = Quelle.
import os, subprocess

HERE = os.path.dirname(os.path.abspath(__file__))
BUILD = os.path.dirname(HERE)

def q(tag):  # Quellen-Chip
    return f'<span class="src">{tag}</span>'

S, G1, G2, G3, G4, E, M, Z = q('SB'), q('G1'), q('G2'), q('G3'), q('G4'), q('E'), q('M'), q('Z')

BODY = f'''
<div class="cover">
  <div class="kick">QUELLENDOSSIER · REFERAT GESCHICHTE · 3 SPRECHER</div>
  <h1>Im Schatten<br>der Schlote</h1>
  <div class="lead">Friedrich Engels, Manchester und die kommunistische Idee –<br>und wie die Industriegesellschaft auf sie antwortete (1842–1914)</div>
  <div class="box">
    <b>Wozu dieses Dossier?</b> Es enthält alle Fakten, Zahlen, Zitate und Zusammenhänge aus den verwendeten Quellen –
    geordnet nach dem Aufbau des Vortrags. Wer nur dieses Dossier hat, kann daraus die komplette Präsentation bauen:
    Kernfrage, Gliederung, Inhalte pro Folie, Sprecheraufteilung, Bildideen, Zitate und Quellenangaben.
  </div>
  <table class="legend">
    <tr><td>{S}</td><td>Schulbuch-Kapitel „Fortschritt und Krise: Die moderne Industriegesellschaft 1880–1930“, S. 94–115</td></tr>
    <tr><td>{G1}</td><td>GEO Epoche: „Im Schatten der Schlote“ (Manchester 1842, S. 72–85)</td></tr>
    <tr><td>{G2}</td><td>GEO Epoche: „Beben in der Hansestadt“ (Weltwirtschaftskrise 1857, S. 86–87, von Hendrik Fischer)</td></tr>
    <tr><td>{G3}</td><td>GEO Epoche: „Das Prinzip Krupp“ (Alfred Krupp 1812–1887, S. 98–111)</td></tr>
    <tr><td>{G4}</td><td>GEO Epoche: „Technik außer Kontrolle“ (Kesselexplosionen 1865, S. 112–113, von Cord Aschenbrenner)</td></tr>
    <tr><td>{E}</td><td>F. Engels: Die Lage der arbeitenden Klasse in England, Leipzig 1845 (zitiert meist nach G1)</td></tr>
    <tr><td>{M}</td><td>K. Marx / F. Engels: Manifest der Kommunistischen Partei, London 1848</td></tr>
    <tr><td>{Z}</td><td>Zusatzquellen: T. Hunt, The Frock-Coated Communist (2009); DHM/LeMO; ILO (Rana Plaza) – siehe Quellenverzeichnis</td></tr>
  </table>
  <div class="toc"><b>Inhalt</b><br>
  1 Auf einen Blick · 2 Zeitleiste · 3 Personen · 4 Teil I: Die Stadt · 5 Teil II: Der Beobachter ·
  6 Teil III: Die Antwort des Systems · 7 Finale: Urteil und Gegenwart · 8 Kontext Schulbuch 1880–1930 ·
  9 Zitatesammlung · 10 Glossar · 11 Folienplan für 3 Sprecher · 12 Bild- und Gestaltungsideen ·
  13 Mögliche Publikumsfragen · 14 Unsichere Angaben · 15 Quellenverzeichnis</div>
</div>

<h2><span>1</span> Auf einen Blick</h2>
<div class="grid2">
<div class="card"><h4>Thema</h4>Der 22-jährige Fabrikantensohn Friedrich Engels kommt im November 1842 nach Manchester, die erste Industriestadt der Welt.
Was er in den Arbeitervierteln sieht, verarbeitet er zu einem Buch (1845) und mit Karl Marx zum Kommunistischen Manifest (1848). {G1}</div>
<div class="card"><h4>Kernfrage</h4><b>1845 sagt Engels die Revolution voraus. Sie kommt nie. Hatte er trotzdem recht?</b><br>
Roter Faden: drei „Prophezeiungen“, die im Lauf des Vortrags geprüft werden.</div>
</div>
<table class="t">
<tr><th>Prophezeiung (aus Engels 1845 / Manifest 1848)</th><th>Befund</th><th>Urteil</th></tr>
<tr><td>I. Die Gesellschaft spaltet sich in zwei feindliche Lager (Bourgeoisie – Proletariat).</td><td>Manchester 1842: „zwei Städte in einer“, Streiks, Chartisten. Später: breite Mittelschicht.</td><td><b>teilweise</b></td></tr>
<tr><td>II. Die Arbeiter werden immer ärmer (Verelendung).</td><td>Reallöhne in Deutschland 1871–1913 fast verdoppelt {S}; Sozialversicherung, Fabrikgesetze.</td><td><b>in Europa widerlegt</b></td></tr>
<tr><td>III. Die Revolution kommt – zuerst in England.</td><td>1848 Revolutionen überall in Europa, nur nicht in England. Erste Revolution im Namen von Marx/Engels: 1917 in Russland (Agrarland).</td><td><b>woanders / ausgeblieben</b></td></tr>
</table>
<div class="these"><b>These für das Fazit:</b> Engels’ <i>Diagnose</i> (Kapitalismus ohne Regeln zerstört Menschen) war richtig, seine <i>Prognose</i> (das System zerbricht) falsch –
auch weil man ihn ernst nahm: Die Angst vor der Revolution brachte Fabrikgesetze, Sozialversicherung (Bismarck), Werksfürsorge (Krupp), technische Überwachung (TÜV), Gewerkschaften und Wahlrecht.
Der Kapitalismus ist nicht zerbrochen, er hat sich verändert. Die harten Arbeitsbedingungen sind teilweise nur „gewandert“ (Rana Plaza 2013).</div>

<h2><span>2</span> Zeitleiste</h2>
<table class="t tl">
<tr><td>seit 1768</td><td>Mechanisierung der Spinnerei (spinning jenny) in England {S}</td></tr>
<tr><td>1769</td><td>James Watt erhält Patent auf seine Dampfmaschine {S}</td></tr>
<tr><td>um 1770</td><td>Erste mechanische Spinnereien in der Gegend um Manchester {G1}</td></tr>
<tr><td>1784 / 1785</td><td>Puddelverfahren (Eisen) / mechanischer Webstuhl (E. Cartwright) {S}</td></tr>
<tr><td>1811</td><td>Friedrich Krupp gründet in Essen mit zwei Teilhabern eine Gussstahlfabrik {G3}</td></tr>
<tr><td>1814</td><td>Erste Lokomotive (G. Stephenson) {S}</td></tr>
<tr><td>1819</td><td>„Peterloo“: Kavallerie greift in Manchester eine friedliche Wahlrechts-Kundgebung an {Z}</td></tr>
<tr><td>1820</td><td>Friedrich Engels in Barmen (heute Wuppertal) geboren {G1}</td></tr>
<tr><td>1826</td><td>Friedrich Krupp stirbt mit 39; Sohn Alfred (14) übernimmt eine überschuldete Fabrik mit 7 Arbeitern {G3}</td></tr>
<tr><td>1833</td><td>Factory Act in England: Fabrikarbeit unter 9 Jahren verboten, Fabrikinspektoren {G1}</td></tr>
<tr><td>1834 / 1835</td><td>Deutscher Zollverein / erste deutsche Eisenbahn Nürnberg–Fürth {S}</td></tr>
<tr><td>1835</td><td>Alexis de Tocqueville besucht Manchester {G1}</td></tr>
<tr><td>1838</td><td>Manchester wird erstmals eine Verwaltungseinheit; People’s Charter der Chartisten {G1}{Z}</td></tr>
<tr><td>1842</td><td>Generalstreik in Nordengland (über 50.000 Fabrikarbeiter); November: Engels kommt nach Manchester {G1}</td></tr>
<tr><td>1844</td><td>Factory Act: Kinder unter 13 höchstens 6,5 Std./Tag. 28. August: Engels trifft Marx in Paris (Café de la Régence) {G1}{Z}</td></tr>
<tr><td>1845</td><td>„Die Lage der arbeitenden Klasse in England“ erscheint in Leipzig {E}</td></tr>
<tr><td>1845–1849</td><td>Große Hungersnot in Irland: rund 1 Mio. Tote, 1,5 Mio. Auswanderer {G1}</td></tr>
<tr><td>1847</td><td>Zehnstundengesetz (Ten Hours Act) für Frauen und Jugendliche {Z}</td></tr>
<tr><td>Februar 1848</td><td>„Manifest der Kommunistischen Partei“ erscheint in London; Revolutionen in Europa {M}</td></tr>
<tr><td>10. April 1848</td><td>Chartisten-Kundgebung auf dem Kennington Common (London) – bleibt friedlich {Z}</td></tr>
<tr><td>1849</td><td>Engels kämpft in Baden/Pfalz, flieht über die Schweiz nach England {G1}</td></tr>
<tr><td>1850</td><td>Engels zurück in Manchester bei Ermen &amp; Engels {G1}</td></tr>
<tr><td>1851</td><td>Weltausstellung London: Krupp zeigt eine Stahlkanone; Krupp erfindet den nahtlosen Radreifen {G3}{S}</td></tr>
<tr><td>1855</td><td>Krupp: 704 Beschäftigte. Manchester: erster privater Dampfkessel-Überwachungsverein der Welt {G3}{G4}</td></tr>
<tr><td>1857</td><td>Erste globale Wirtschaftskrise (New York → Hamburg) {G2}</td></tr>
<tr><td>1857–1869</td><td>107 Dampfkesselexplosionen allein in Preußen {G4}</td></tr>
<tr><td>1859</td><td>Großauftrag Preußens: 300 Kanonenrohrblöcke bei Krupp {G3}</td></tr>
<tr><td>1861/62</td><td>Krupp erwirbt die Bessemer-Rechte für Preußen, produziert als Erster auf dem Kontinent Bessemerstahl {G3}</td></tr>
<tr><td>1864</td><td>Engels wird Teilhaber von Ermen &amp; Engels {Z}; Siemens-Martin-Verfahren {S}</td></tr>
<tr><td>1865 / 1866</td><td>Kesselexplosion in einer Mannheimer Brauerei / Gründung des Mannheimer Überwachungsvereins (Vorläufer des TÜV) {G4}</td></tr>
<tr><td>1867</td><td>Marx: „Das Kapital“, Band 1 {Z}</td></tr>
<tr><td>1869</td><td>Engels verkauft seinen Firmenanteil, zahlt Marx 350 £ im Jahr {Z}</td></tr>
<tr><td>1871</td><td>Reichsgründung; Gründerboom: über 1.000 neue Aktiengesellschaften {G2}{S}</td></tr>
<tr><td>1872</td><td>Krupps „Generalregulativ“; Bergarbeiterstreik an 40 Ruhrzechen {G3}</td></tr>
<tr><td>1873</td><td>Börsenkrach (Wien, Mai) – Gründerkrise; Krupp zieht in die Villa Hügel; Krupp fast zahlungsunfähig {G2}{G3}</td></tr>
<tr><td>1874</td><td>Bankenkonsortium rettet Krupp mit 30 Mio. Mark Anleihe {G3}</td></tr>
<tr><td>1878–1890</td><td>Sozialistengesetz im Deutschen Reich {Z}</td></tr>
<tr><td>1879</td><td>Thomas-Verfahren zur Stahlerzeugung {S}</td></tr>
<tr><td>1883 / 1884 / 1889</td><td>Kranken- / Unfall- / Invaliditäts- und Altersversicherung (Bismarck) {Z}</td></tr>
<tr><td>1883</td><td>Tod von Karl Marx; Engels gibt danach Band 2 (1885) und 3 (1894) des „Kapitals“ heraus {Z}</td></tr>
<tr><td>1887</td><td>Alfred Krupp stirbt (14. Juli) {G3}</td></tr>
<tr><td>1890</td><td>SPD wird nach Stimmen stärkste Partei {Z}</td></tr>
<tr><td>1891</td><td>Erste Fernübertragung von Drehstrom: Lauffen am Neckar → Frankfurt am Main {S}</td></tr>
<tr><td>1892</td><td>Neuauflage von Engels’ Buch: Vorwort räumt ein, viele Missstände von 1844 seien beseitigt {E}</td></tr>
<tr><td>1893</td><td>Reichstagswahl: über 80 % der Bewohner von Krupp-Siedlungen wählen nationalliberal {G3}</td></tr>
<tr><td>1895</td><td>Engels stirbt in London {Z}</td></tr>
<tr><td>1900</td><td>Weltausstellung Paris („Bilanz eines Jahrhunderts“) {S}</td></tr>
<tr><td>1917</td><td>Russische Revolution – im Agrarland Russland, nicht in England {Z}</td></tr>
<tr><td>2013</td><td>24. April: Einsturz von Rana Plaza (Bangladesch), 1.134 Tote {Z}</td></tr>
<tr><td>2017</td><td>Sowjetische Engels-Statue aus der Ukraine wird in Manchester aufgestellt {Z}</td></tr>
</table>

<h2><span>3</span> Personen</h2>
<table class="t">
<tr><td class="w">Friedrich Engels<br><small>1820–1895</small></td><td>Ältester Sohn eines streng pietistischen Textilfabrikanten aus Barmen. Kaufmannslehre in Bremen (1838), Militärdienst und Junghegelianer in Berlin (1841), 1842 in Köln von Moses Hess für den Kommunismus gewonnen.
Nov. 1842 – Aug. 1844 (21 Monate) im Kontor von Ermen &amp; Engels in Manchester. Lebensgefährtin: Mary Burns. Autor von „Die Lage der arbeitenden Klasse in England“ (1845), Mitautor des Manifests. Lebte den Widerspruch: Kommunist und Fabrikant. {G1}{Z}</td></tr>
<tr><td class="w">Karl Marx<br><small>1818–1883</small></td><td>Philosoph und Journalist. Ab 1844 engster Partner von Engels (rund 40 Jahre, über 2.500 Briefe). Formuliert das Manifest 1848 auf Grundlage von Engels’ Entwürfen; „Das Kapital“ Bd. 1 (1867). Lebte im Londoner Exil in Armut, von Engels finanziert. {Z}</td></tr>
<tr><td class="w">Mary Burns</td><td>Irische Fabrikarbeiterin, etwa 20 Jahre alt, wohnt mit Familie in einer Cottagewohnung in Ancoats. Engels lernt sie vermutlich in einer Fabrik kennen; sie führt ihn durch die Arbeiterviertel. Bei Ermen &amp; Engels hält man es zunächst für eine „Affäre“. {G1}</td></tr>
<tr><td class="w">Moses Hess</td><td>Mitbegründer der „Rheinischen Zeitung“ in Köln; überzeugt Engels 1842 vom Kommunismus. {G1}</td></tr>
<tr><td class="w">Alexis de Tocqueville</td><td>Französischer Denker; besucht Manchester 1835: Aus dem Schmutz fließe „pures Gold“. {G1}</td></tr>
<tr><td class="w">Léon Faucher, Charles Dickens</td><td>Weitere zeitgenössische Beobachter Manchesters (Faucher: französischer Ökonom; Dickens schockiert über „Schmutz, Finsternis“). {G1}</td></tr>
<tr><td class="w">Alfred Krupp<br><small>1812–1887</small></td><td>„Kanonenkönig“, „Stahlkönig“. Übernimmt mit 14 die Gussstahlfabrik in Essen, macht sie zum größten Industrieunternehmen. Herrisch und fürsorglich zugleich („Prinzip Krupp“). Freund des Kaisers, Feind von Sozialisten und Gewerkschaften. {G3}</td></tr>
<tr><td class="w">Friedrich Alfred Krupp<br><small>1854–1902</small></td><td>Einziger Sohn, kränklich (Asthma). Übernimmt 1887 mit 33 Jahren, verdoppelt die Belegschaft bis 1900, baut Sozialleistungen aus (Siedlungen, Pensionen, Bücherhalle 1899). {G3}</td></tr>
<tr><td class="w">Ernst Merck</td><td>Teilhaber des größten Hamburger Handelshauses; verhandelt 1857 in Wien die Silberanleihe, die Hamburg rettet. {G2}</td></tr>
<tr><td class="w">Henry Bessemer</td><td>Englischer Erfinder des Bessemer-Verfahrens (um 1856): Stahl in 20 Minuten statt an einem Tag. {G3}</td></tr>
<tr><td class="w">Carl Isambert</td><td>Erster hauptamtlicher Kesselprüfer der Mannheimer Gesellschaft (1868). {G4}</td></tr>
<tr><td class="w">Otto von Bismarck<br><small>1815–1898</small></td><td>Reichskanzler 1871–1890. „Zuckerbrot und Peitsche“: Sozialistengesetz 1878 und Sozialversicherung 1883–1889. {Z}</td></tr>
</table>

<h2><span>4</span> Teil I – Die Stadt: Manchester 1842 <em>(Sprecher A)</em></h2>
<h3>Einstieg (Ich-Perspektive)</h3>
<p>Manchester, November 1842, halb sechs Uhr morgens, die Fabrikglocke läutet. Du bist ein neunjähriges Kind in einer Baumwollspinnerei:
12–14 Stunden am Tag, 6 Tage die Woche, keine Schule. Du kriechst unter laufende Maschinen, knotest gerissene Fäden, sammelst Flusen.
In der Halle ist es heiß und feucht (sonst reißt der Faden), die Luft voller Staub. {G1}{E}</p>
<h3>„Cottonopolis“ – die erste Industriestadt der Welt</h3>
<ul>
<li>Seit um 1770 entstehen mechanische Spinnereien und Webereien, Hunderte Fabriken. In 70 Jahren steigt die verarbeitete Rohbaumwolle um das <b>Hundertfache</b>. {G1}</li>
<li>Eine Dampfmaschine mit 100 PS hält um 1840 rund <b>50.000 Spindeln</b> in Gang – so viel Garn wie früher <b>200.000 Heimarbeiter</b>. {G1}</li>
<li>In manchen Fabrikorten arbeiten über 90 % der Einwohner in der Industrie. {G1}</li>
<li>1841 arbeiten rund <b>800.000</b> Menschen in der englischen Textilindustrie. {G1}</li>
<li>Rohbaumwolle kommt aus den Sklavenplantagen der amerikanischen Südstaaten. {Z}</li>
<li>Besucher beschreiben „Wälder von Schornsteinen“ und „Wolken aus Rauch“; das Getöse der Dampfmaschinen klingt frühmorgens wie Meeresrauschen. {G1}</li>
</ul>
<h3>Eine Stadt explodiert</h3>
<table class="t num"><tr><th>Jahr</th><th>1750</th><th>1831</th><th>1841</th></tr>
<tr><td>Einwohner Manchester</td><td>unter 35.000</td><td>142.000</td><td>ca. 240.000 (+100.000 in 10 Jahren)</td></tr></table>
<ul>
<li>Manchester wuchert jahrzehntelang ungesteuert; erst <b>1838</b> werden die Stadtgebiete zu einer Verwaltungseinheit zusammengefasst. {G1}</li>
<li>Zuwanderer vom Land (Hunger, Hoffnung auf höhere Löhne) und aus Irland: rund <b>40.000 Iren</b> in Manchester. Die Überfahrt kostet nur 4 Pence. {G1}</li>
<li>Die Arbeiterklasse ist in sich geschichtet: Besserverdienende – ungelernte Arbeiter – ganz unten die Iren. {G1}</li>
</ul>
<h3>Zwei Städte in einer</h3>
<p>In konzentrischen Kreisen: im Zentrum Banken, Firmen, Börse, Hunderte Lagerhäuser; darum ein Gürtel aus Arbeitervierteln; außen die Villen der Wohlhabenden.
Die Ausfallstraßen sind von Läden gesäumt und verdecken das Elend. Arbeiter und Besitzende sind „aufs Schärfste voneinander getrennt“ – so etwas gab es vorher in europäischen Städten kaum. {G1}{E}</p>
<div class="quote">„Die Stadt selbst ist eigentümlich gebaut, so daß man jahrelang in ihr wohnen und täglich hinein- und herausgehen kann, ohne je in ein Arbeiterviertel oder auch nur mit Arbeitern in Berührung zu kommen.“ <cite>Engels 1845</cite></div>
<h3>Wohnen und Sterben</h3>
<div class="stats">
<div><b>&gt; 50 %</b>der Kinder in Arbeitervierteln sterben vor dem 5. Geburtstag (Bürgerviertel: etwa jedes 5. Kind) {G1}{E}</div>
<div><b>16</b>Menschen in einem einzigen Kellerraum {E}</div>
<div><b>100+</b>Bewohner teilen sich einen Abort {E}</div>
<div><b>4.000</b>Menschen in „Little Ireland“ am Fluss Medlock {G1}</div>
</div>
<ul>
<li>Die mittelalterliche Altstadt nördlich des Geschäftszentrums ist zum Slum verkommen; hier beginnt Engels seine Streifzüge. Am Fluss Irk Gerbereien mit Verwesungsgeruch, baufällige Häuser: „menschenbewohnte Viehställe“. {G1}</li>
<li>Kellerwohnungen liegen teils unter dem Flusspegel. Ursachen der Sterblichkeit: verseuchtes Wasser, Überbelegung, Mangelernährung, Typhus, Cholera, Mütter kurz nach der Geburt wieder in der Fabrik. {E}{Z}</li>
<li>Abends: Prostitution, illegale Schnapsläden („hush shops“), Trunkenheit am Zahltag (Samstagabend). {G1}</li>
</ul>
<h3>Arbeit in der Fabrik</h3>
<ul>
<li>Die Dampfmaschine gibt den Takt vor; strenge Fabrikordnungen mit Lohnabzügen für Zuspätkommen, Reden, offene Fenster. {E}</li>
<li>Viele Frauen bringen ihre Kinder auf dem Fabrikboden zur Welt und stehen nach wenigen Tagen wieder an der Maschine. {G1}</li>
<li>Typische Schäden: verkrümmte Knie und Füße, kranke Lungen durch Baumwollstaub; Unfälle an ungesicherten Riemen und Rädern. {G1}</li>
<li>Unfallberichte, die Engels 1843 sammelt: Ein Junge in Saddleworth wird „von einem Rade ergriffen und mitgerissen, starb, ganz zerschmettert“; ein Mädchen in Oldham wird „von einem Riemen 50-mal mit herumgerissen, kein Knochen blieb ganz“. {G1}{E}</li>
</ul>
<h3>Die Arbeiter wehren sich</h3>
<table class="t tl">
<tr><td>1810</td><td>Großer Streik der Baumwollspinner {Z}</td></tr>
<tr><td>16.8.1819</td><td>Peterloo: rund 60.000 Menschen friedlich auf St. Peter’s Field für das Wahlrecht; Kavallerie reitet hinein, mindestens 15 Tote, Hunderte Verletzte. Name als Spott auf „Waterloo“ (1815). {Z}</td></tr>
<tr><td>1829</td><td>Weber zünden Fabriken an {Z}</td></tr>
<tr><td>1838</td><td>People’s Charter: Wahlrecht für alle Männer (Chartisten) {Z}</td></tr>
<tr><td>1842</td><td>Krisenjahre: Überproduktion, Preisverfall, Entlassungen, Lohnkürzungen; über 50.000 Fabrikarbeiter streiken. {G1}</td></tr>
</table>
<div class="verdict">Zwischenurteil I: Prophezeiung I (Spaltung in zwei Lager) ist im Manchester von 1842 <b>sichtbar</b>.</div>
<div class="crit"><b>Kritischer Hinweis aus G1:</b> Engels verklärt das vorindustrielle Landleben zur Idylle (die Landarbeiter „machten nicht mehr, als sie Lust hatten, und verdienten doch, was sie brauchten“).
Schon Zeitgenossen werfen ihm Propaganda vor: Bis zur Jahrhundertmitte ist die Armut dort am größten, wo es <i>keine</i> Industrie gibt (Land, Irland, rückständige deutsche Fürstentümer); in den Städten steigen die Einkommen nahezu stetig. {G1}</div>

<h2><span>5</span> Teil II – Der Beobachter: Engels, Marx und die kommunistische Idee <em>(Sprecher B)</em></h2>
<h3>Ein Rebell aus gutem Hause</h3>
<table class="t tl">
<tr><td>1820 Barmen</td><td>Geburt als ältester Sohn eines frommen (pietistischen) Textilfabrikanten. {G1}</td></tr>
<tr><td>1838 Bremen</td><td>Kaufmannslehre (Schule mit 17 abgebrochen); schreibt anonym kritische Artikel (z. B. über das Elend im Wuppertal), liest Feuerbach und das „Junge Deutschland“. {G1}{Z}</td></tr>
<tr><td>1841 Berlin</td><td>Militärdienst, Vorlesungen, Kreis der Junghegelianer. {Z}</td></tr>
<tr><td>1842 Köln</td><td>Moses Hess überzeugt ihn; Engels kehrt als „überzeugter Kommunist“ zurück. {G1}</td></tr>
<tr><td>Nov. 1842 Manchester</td><td>Kontor von Ermen &amp; Engels (führender Garnhersteller); 21 Monate. Tagsüber Kaufmann, abends in den Arbeitervierteln, mit Mary Burns. {G1}</td></tr>
</table>
<div class="quote">„Ich verzichtete auf die Gesellschaft und die Bankette, den Portwein und den Champagner der Bourgeoisie und widmete meine Freistunden fast ausschließlich dem Verkehr mit einfachen Arbeitern.“ <cite>Engels, zit. nach G1</cite></div>
<p>Trotzdem bleibt er beides, Businessman und Revolutionär: Herrengespräche bei Portwein, Fuchsjagd – und nachts Recherche. {G1}</p>
<h3>Das Buch (1845)</h3>
<ul>
<li>„Die Lage der arbeitenden Klasse in England. Nach eigner Anschauung und authentischen Quellen“, Leipzig 1845 (Verlag Otto Wigand); Engels ist 24; rund 300 Seiten. {E}</li>
<li>Methode: eigene Beobachtung plus Parlamentsberichte, Ärztestatistiken, Zeitungen (auch bürgerliche) – eine der ersten großen Sozialreportagen. {E}{Z}</li>
<li>Kernthese der „Zentralisation“: Menschenmassen zentralisiert in den Städten, Kapital in den Händen des Bürgertums; der Fortschritt bringt wachsende Extreme hervor – Reich und Arm, Bourgeoisie und Proletariat; die Mitte löst sich auf, ein „sozialer Krieg aller gegen alle“. {G1}</li>
<li>Begriff <b>„sozialer Mord“</b>: Wenn eine Gesellschaft Tausende in Verhältnisse zwingt, unter denen sie früh sterben müssen, ist das Mord – nur versteckt und ungestraft. (sinngemäß) {E}</li>
<li>An Marx kündigt Engels an, er werde der englischen Bourgeoisie ein „Sündenregister“ vorhalten: „Die Kerle sollen an mich denken.“ {G1}</li>
</ul>
<h3>Engels’ Gedankenkette</h3>
<div class="chain"><div>1 Konkurrenz<small>Fabrikanten müssen billiger sein</small></div><div>2 Niedrige Löhne<small>gespart wird am Lohn, Arbeitslose drücken ihn</small></div><div>3 Elend<small>Lohn reicht kaum zum Überleben</small></div><div>4 Bewusstsein<small>in der Fabrik erkennen Arbeiter gemeinsame Interessen</small></div><div>5 Revolution<small>die Arbeiter stürzen das System</small></div></div>
<h3>Marx und Engels</h3>
<ul>
<li>28. August 1844, Paris, Café de la Régence: Treffen mit Marx, zehn Tage Gespräch; Beginn einer rund 40-jährigen Zusammenarbeit, über 2.500 Briefe. {Z}</li>
<li>Rollen: Marx Philosoph und Theoretiker, Engels Praktiker mit Erfahrung aus der Industrie. {Z}</li>
</ul>
<h3>Das Manifest (Februar 1848)</h3>
<ul>
<li>London, 23 Seiten, im Auftrag des „Bundes der Kommunisten“; gedruckt bei J. E. Burghard, 46 Liverpool Street, Bishopsgate. Formuliert vor allem von Marx, auf Grundlage von Engels’ Entwürfen. {M}{Z}</li>
<li>„Ein Gespenst geht um in Europa – das Gespenst des Kommunismus.“ · „Die Geschichte aller bisherigen Gesellschaft ist die Geschichte von Klassenkämpfen.“ · „Proletarier aller Länder, vereinigt euch!“ {M}</li>
</ul>
<div class="grid4">
<div class="card"><h4>1 Klassen</h4>Wer Produktionsmittel (Fabriken, Maschinen, Boden) besitzt, hat Macht; wer nur seine Arbeitskraft hat, muss sie verkaufen.</div>
<div class="card"><h4>2 Ausbeutung</h4>Arbeiter schaffen mehr Wert, als sie Lohn bekommen; den Rest („Mehrwert“, ausgearbeitet im „Kapital“ 1867) behält der Besitzer.</div>
<div class="card"><h4>3 Krisen</h4>Alle produzieren möglichst viel und billig, Arbeiter können wenig kaufen → Überproduktion und Krisen.</div>
<div class="card"><h4>4 Ziel</h4>Produktionsmittel gehören allen; am Ende eine klassenlose Gesellschaft.</div>
</div>
<p class="small">Wichtig: Was im 20. Jh. in Sowjetunion/DDR daraus wurde (Diktatur, Planwirtschaft), ist ein eigenes Thema – im Vortrag bei der ursprünglichen Idee bleiben.</p>
<h3>1848: Europa brennt – England nicht</h3>
<ul>
<li>Revolutionen in Paris, Wien, Berlin, Mailand, Budapest; Manchester bleibt ruhig. {G1}{Z}</li>
<li>10. April 1848, Kennington Common: Chartisten-Großkundgebung; Tausende Hilfspolizisten; die Menge geht friedlich nach Hause; Petition im Parlament abgelehnt. Eines der ersten Fotos einer Menschenmenge. {Z}</li>
<li>Engels kämpft 1849 in Baden und der Pfalz; nach der Niederlage Flucht über die Schweiz nach England. {G1}</li>
</ul>
<h3>Der Fabrikant, der den Kommunismus finanzierte</h3>
<ul>
<li>1850 zurück zu Ermen &amp; Engels (und zu Mary Burns), rund 20 Jahre; er nennt die Arbeit „hündischen Kommerz“. {G1}{Z}</li>
<li>1864 Teilhaber, reitet bei der Fuchsjagd mit; 1869 verkauft er den Anteil und zahlt Marx 350 £ pro Jahr. {Z}</li>
<li>Nach Marx’ Tod 1883 gibt er Band 2 (1885) und 3 (1894) des „Kapitals“ heraus; stirbt 1895 in London. {Z}</li>
</ul>
<div class="verdict">Zwischenurteil II: Prophezeiung III (Revolution zuerst in England) ist <b>ausgeblieben</b>.</div>

<h2><span>6</span> Teil III – Die Antwort des Systems <em>(Sprecher C)</em></h2>
<p>Leitfrage: Warum ist der Kapitalismus nicht zusammengebrochen? Antwort: Er hat sich verändert – durch Krisen, Regeln, Unternehmer und Staat. Wechsel von England nach Deutschland.</p>
<h3>a) 1857: die erste Weltwirtschaftskrise – „Beben in der Hansestadt“ {G2}</h3>
<ul>
<li>Vorgeschichte: Seit 1848 entstehen in Deutschland viele Eisenbahnunternehmen und Aktiengesellschaften; 1853–1857 kaufen Anleger in Deutschland Aktien für fast eine halbe Milliarde Taler. Hamburg ist konservativer, gründet wenige AGs.</li>
<li>Hamburg: Warenbörse für Deutschland, Skandinavien, Russland; größter Kaffeemarkt der Welt (7.500 t Kaffee in Lagerhäusern). Währung: Mark Banco (reine Silberwährung).</li>
<li>Handelshäuser finanzieren sich über <b>Wechsel</b>, die wie Papiergeld weitergereicht werden: 1855 Wechsel für 162 Mio., Sommer 1857 für 273 Mio. Mark Banco.</li>
<li>New York: Spekulation mit Eisenbahnaktien; die Ohio Life Insurance and Trust Company (Cincinnati) steckt Kapital in Eisenbahnaktien. Ende Juli 1857 platzt die Blase, <b>24. August 1857</b> Konkurs; Panik an der Wall Street; 13. Oktober Ansturm auf die New Yorker Banken.</li>
<li>Per Dampfer erreichen die Nachrichten Europa in knapp zwei Wochen; Krise trifft Glasgow, Liverpool, London, Valparaíso, Smyrna – und im <b>November 1857</b> Hamburg: Baumwolle hat ein Drittel ihres Werts verloren, Güter für 500 Mio. Mark lagern unverkäuflich in den Speichern.</li>
<li>5. Dezember: Großkaufleute bitten den Senat um „Papiergeld!“; der Senat fürchtet Geldentwertung. Ernst Merck verhandelt mit Wien: Österreich leiht Silber für <b>10 Mio. Mark Banco</b>, ein Jahr, 6 % Zinsen.</li>
<li><b>15. Dezember 1857, 12.30 Uhr:</b> „Silberzug“ aus Wien in Hamburg: 2 Lokomotiven, 14 Waggons, 2.825 Silberbarren, fast 85 Tonnen. Pleite der acht größten Handelshäuser verhindert – trotzdem überleben rund 200 Hamburger Handelshäuser die Krise nicht; in den USA über 5.000 Firmen bankrott.</li>
<li>Ab 1871 Boom, über 1.000 neue AGs im Reich, bis zum Börsencrash im Mai 1873 – danach zwei Jahrzehnte Depression. „Das bis heute andauernde Wechselspiel der Weltkonjunktur hat begonnen.“</li>
<li>Engels freut sich über die Krise (an Marx: sie tue ihm so gut wie ein Bad im Meer) und erwartet die Revolution – sie kommt nicht. Aber: Krisen gehören nun zum System und werden global. {Z}</li>
</ul>
<h3>b) Technik außer Kontrolle – die Geburt des TÜV {G4}</h3>
<ul>
<li>Hochdruckkessel (seit Richard Trevithick um 1800) erzeugen Dampf mit bis zu 10 Atmosphären; ab etwa 1860 setzt sich die Technik überall durch. Die meisten deutschen Kessel stehen im Regierungsbezirk Düsseldorf.</li>
<li>Ursachen von Explosionen: zu dünne Wände, Kalkablagerungen, Rost, Wassermangel; ungelernte, übermüdete Kesselwärter (über 12 Std. täglich), überlastete Sicherheitsventile.</li>
<li><b>107 Kesselexplosionen allein in Preußen 1857–1869.</b> Preußen lässt seit 1856 Baubeamte prüfen – aber nur von außen.</li>
<li>1854 tötet in Rochdale ein explodierender Kessel zehn Menschen → 1855 gründen Unternehmer in <b>Manchester</b> den weltweit ersten privaten Kesselüberwachungsverein.</li>
<li>Januar 1865, Mannheim: Kessel der Brauerei „Zum großen Mayerhof“ explodiert. Mannheimer Journal (30.1.1865): Der Kesselbursche wurde in den Hof geschleudert „und blieb tot, vier oder fünf Personen wurden verwundet“. Ursache laut Gutachter: Wassermangel.</li>
<li>Bis 6. Januar 1866 gründen 20 Kesselbesitzer die „Gesellschaft zur Überwachung und Versicherung von Dampfkesseln mit dem Sitze in Mannheim“: drei Techniker prüfen mindestens zweimal im Jahr; Beitrag für einen 5-PS-Kessel 5 Gulden/Jahr (etwa ein Wochenlohn). Mitgliedschaft freiwillig: im 1. Jahr nur 47 Kessel.</li>
<li>Im April 1868 droht das badische Handelsministerium mit amtlicher Pflichtprüfung → Ende des Jahres 152 Kessel, erster hauptamtlicher Prüfer Carl Isambert. 1872: 512 Kessel (14-mal so viele).</li>
<li>Ergebnis: Explosionen im Reich sinken 1894–1905 von 35 auf 8 pro Jahr (in Baden insgesamt nur zwei). Später Prüfnormen auch für Elektroanlagen, Autos, Aufzüge. 1936 Umbenennung in „Technische Überwachungsvereine“ – <b>TÜV</b>.</li>
</ul>
<h3>c) Das Prinzip Krupp {G3}</h3>
<table class="t num"><tr><th>Jahr</th><th>1826</th><th>1855</th><th>1868</th><th>1873</th><th>1887</th><th>1900</th><th>1914</th></tr>
<tr><td>Beschäftigte</td><td>7</td><td>704</td><td>4.229</td><td>fast 12.000</td><td>13.044</td><td>27.355</td><td>fast 70.000</td></tr></table>
<ul>
<li>1811 Gründung durch Friedrich Krupp (Ziel: Gussstahl wie in Sheffield, wo man seit 1740 Tiegelstahl kann). Erst 1837 Gewinn.</li>
<li>Durchbruch mit der Eisenbahn: um 1850 Achsen und Federn (Köln-Mindener Eisenbahn bestellt 2.400 Tragfedern, 400 Stoßfedern …). <b>1851 nahtloser Radreifen</b> (Patent, zunächst 8 Jahre) – vorher entgleisten Züge, weil Schweißnähte brachen. Drei übereinandergelegte Radreifen werden das Firmenzeichen (eingetragen 1875). {G3}{Z}</li>
<li>Kanonen: 1851 Stahlkanone auf der Londoner Weltausstellung; Mai 1859 bestellt Preußen 300 Kanonenrohrblöcke. Rüstung macht in manchen Jahren fast die Hälfte des Umsatzes aus; Krupp beliefert jeden, der bestellt (außer Frankreich in den 1870ern).</li>
<li>Bessemer-Verfahren: 1861 exklusive Rechte für Preußen, erster Bessemerstahl auf dem Kontinent (Bildunterschrift: 1862); Stahlmenge eines Tages in 20 Minuten.</li>
<li>Werk 1873: eigene Gas- und Wasserversorgung, Feuerwehr, Polizei, Hospital; größter Dampfhammer der Welt (600 Zentner Fallgewicht). Gewinn in zehn Jahren fast verneunfacht auf über 10,6 Mio. Mark.</li>
<li>Krise 1873: Krupp hat 22 Mio. Mark Schulden, keine Rücklagen; will weder Einblick in die Bücher noch Sicherheiten geben („nicht besorgt zu erscheinen, sondern stolz und frech“). Ministerien bewilligen nur Aufträge für 12 Mio.; Ende März 1874 rettet ein Bankenkonsortium mit 30 Mio. Mark Anleihe (Kaiser übt Druck aus) – Krupp wird von Banken kontrolliert, erst 1879 wieder unabhängig.</li>
<li>Essen und das Ruhrgebiet: Steinkohle 1860 4,2 Mio. t (mehr als viermal so viel wie 20 Jahre zuvor); 1840 wohnten durchschnittlich 8 Menschen in einem Haus, Mitte der 1860er in manchen Vierteln 18 oder 24. Essen 1803: ca. 3.500 Einwohner, bis 1910 das 75-Fache. {G3}{S}</li>
</ul>
<h3>Fürsorge gegen Gehorsam</h3>
<table class="t"><tr><th>Krupp gibt</th><th>Krupp verlangt</th></tr>
<tr><td>1856 Wohnheim für 200 Arbeiter; 1868 Siedlung (9 Häuserblocks, 144 Wohnungen in drei Monaten); 1871 424 neue Wohnungen, bis 1874 weitere 2.128 Unterkünfte</td><td>Überwachung durch Verwalter; wer sozialdemokratische Zeitungen abonniert, dem kann gekündigt werden; wer die Arbeit verliert, verliert am selben Tag die Wohnung</td></tr>
<tr><td>Betriebskrankenkasse, Pensionskasse, Konsumläden, Schulen – im „Generalregulativ“ (1872) festgeschrieben, ein Jahrzehnt vor Bismarcks Sozialgesetzen</td><td>„persönliche Treue“; Sympathisanten von Arbeitervereinen oder Sozialdemokraten werden für immer ausgeschlossen</td></tr>
<tr><td>Friedrich Alfred: 1 Mio. Mark für Hausbau-Darlehen, Pensionistensiedlung, Bücherhalle (1899), höhere Sozialleistungen als gesetzlich vorgeschrieben</td><td>„Wir brauchen eine Geheime Polizei“ (1872, Plan blieb Plan); Aufruf beim Bergarbeiterstreik 1872: er wolle „im Hause wie auf meinem Boden Herr sein und bleiben“</td></tr>
</table>
<ul>
<li>Wirkung: Beim Bergarbeiterstreik 1872 (40 Ruhrzechen) streikt bei Krupp niemand. Reichstagswahl 1893: über <b>80 %</b> der Bewohner von Krupp-Siedlungen wählen nationalliberal, die SPD bekommt kaum 3 %; bis zum Ersten Weltkrieg kaum Streiks. {G3}</li>
<li>Villa Hügel: 269 Zimmer, Einzug Januar 1873, Skizzen von Krupp selbst; hoch über dem Baldeneysee, 10 km von der Fabrik; kaum Holz (Brandangst), keine Kamine, Zentralheizung funktioniert schlecht. Gäste: Wilhelm I., der Schah von Persien, der Regent von Hawaii. {G3}</li>
<li>Alfred Krupp stirbt am 14. Juli 1887 (75); rund 12.000 Arbeiter stehen beim Trauerzug Spalier, alle Feuer erloschen, die Dampfhämmer stehen still. {G3}</li>
<li>Auch das Schulbuch zitiert Krupps Brief an den Kaiser (1890), seine Arbeiter hätten sich in der Streikbewegung „musterhaft verhalten“ und den Versuchungen „widerstanden“. {S}</li>
</ul>
<h3>d) Bismarck: Zuckerbrot und Peitsche {Z}</h3>
<table class="t"><tr><th>Peitsche</th><th>Zuckerbrot</th></tr>
<tr><td><b>Sozialistengesetz 1878–1890:</b> Verbot sozialdemokratischer Vereine, Zeitungen, Versammlungen; Funktionäre ausgewiesen.</td>
<td><b>Erste staatliche Sozialversicherung der Welt:</b> 1883 Krankenversicherung, 1884 Unfallversicherung, 1889 Invaliditäts- und Altersversicherung. Ziel offen ausgesprochen: Arbeiter an den Staat binden, der SPD das Wasser abgraben.</td></tr></table>
<p>Ergebnis: echte Sicherheit (Grundlage des Sozialstaats) – aber die SPD wächst trotzdem, 1890 nach Stimmen stärkste Partei; sie setzt zunehmend auf Wahlen und Reformen statt Barrikaden.</p>
<h3>e) Auch England lernt</h3>
<table class="t num"><tr><th>Gesetz</th><th>Regel</th></tr>
<tr><td>vorher</td><td>Kinder wie Erwachsene oft 12–14 Std./Tag</td></tr>
<tr><td>Factory Act 1833</td><td>Unter 9 Jahren Fabrikarbeit verboten (außer Seidenfabriken); 9–13 Jahre max. 9 Std./Tag bzw. 48 Std./Woche; 14–18 Jahre max. 12 Std./Tag bzw. 69 Std./Woche; erstmals Fabrikinspektoren. Gegen den Widerstand vieler Unternehmer, nach Berichten mehrerer Kommissionen. {G1}{Z}</td></tr>
<tr><td>Factory Act 1844</td><td>Kinder unter 13: max. 6,5 Std./Tag {G1}</td></tr>
<tr><td>Ten Hours Act 1847</td><td>Frauen und Jugendliche max. 10 Std./Tag {Z}</td></tr>
</table>
<p>Cholera-Epidemien (1831/32, 1848/49, 1853/54, 1866) treffen auch die Reichen → Bau von Kanalisation und Wasserleitungen. Engels schreibt später selbst, die Seuchenangst habe die Bürger dazu gebracht. {Z}{E}</p>
<h3>f) Und die Löhne? {S}</h3>
<div class="stats">
<div><b>× 2</b>Reallöhne gewerblicher Arbeiter im Deutschen Reich 1871–1913 (fast verdoppelt)</div>
<div><b>+ 300 %</b>deutsche Exporte 1872–1913</div>
<div><b>× 75</b>Einwohner von Essen 1803–1910</div>
<div><b>× 3</b>Welthandel 1890–1914</div>
</div>
<div class="verdict">Zwischenurteil III: Prophezeiung II (Verelendung) ist für Europa bis 1913 <b>widerlegt</b>. Engels selbst räumt 1892 im Vorwort der Neuauflage ein, viele der schlimmsten Zustände von 1844 seien beseitigt. {E}</div>

<h2><span>7</span> Finale – Urteil und Gegenwart <em>(alle drei)</em></h2>
<ul>
<li><b>Prophezeiung I – teilweise:</b> Gegensätze zwischen Arm und Reich bleiben, aber statt zwei Klassen entsteht eine breite Mittelschicht (Angestellte, Beamte, Facharbeiter).</li>
<li><b>Prophezeiung II – in Europa widerlegt:</b> Löhne steigen, Sozialstaat entsteht. Harte Arbeitsbedingungen sind teils nur gewandert.</li>
<li><b>Prophezeiung III – woanders:</b> Die erste Revolution im Namen von Marx/Engels 1917 in Russland, einem Agrarland, mit Folgen, die Engels nicht vorhersah: Diktatur.</li>
<li><b>Antwort auf die Kernfrage:</b> „Er lag falsch – auch weil man ihn ernst genommen hat.“ Wie eine Warnung, die nur deshalb nicht eintrifft, weil alle sie gehört haben.</li>
</ul>
<h3>Die Schlote heute {Z}</h3>
<ul>
<li><b>Rana Plaza</b>, Savar bei Dhaka (Bangladesch), <b>24. April 2013</b>: achtstöckiges Gebäude mit Textilfabriken stürzt ein; am Vortag Risse entdeckt, trotzdem Arbeit; <b>1.134 Tote, über 2.000 Verletzte</b>; produziert wurde auch für europäische Marken (Quelle: ILO). Folgen: Sicherheitsabkommen; in Deutschland seit 2023 das Lieferkettengesetz.</li>
<li><b>Engels-Statue in Manchester (2017):</b> Der Künstler Phil Collins bringt eine sowjetische Statue aus einem ukrainischen Dorf nach Manchester; sie steht vor dem Kulturzentrum HOME. Umstritten: Ehrung eines Mannes, auf den sich Diktaturen beriefen – oder eines, der hinschaute, wo andere wegsahen?</li>
<li>Schlussbild: „Irgendwo auf der Welt läutet jetzt eine Fabrikglocke.“ Zweite Abstimmung im Publikum: Hatte Engels recht?</li>
</ul>

<h2><span>8</span> Kontext aus dem Schulbuch: Die moderne Industriegesellschaft 1880–1930 {S}</h2>
<p class="small">Für Einordnung, Überleitungen und Rückfragen; das Kapitel behandelt die Zeit nach Engels’ Manchester-Jahren.</p>
<h3>Zweite Industrielle Revolution</h3>
<ul>
<li>Beruht stärker auf systematischer Forschung: Chemie (synthetische Farben, Fotografie, Arzneimittel, Kunststoffe), Elektrotechnik.</li>
<li>Osterhammel: eine „wirtschaftliche Wachstumsdynamik […], die in der Geschichte ohne Beispiel war“ (drei Jahrzehnte vor dem Ersten Weltkrieg).</li>
<li>Strom: öffentliche Kraftwerke seit den 1880er-Jahren, zuerst in England; 1891 erste Fernübertragung Lauffen am Neckar → Frankfurt am Main; Elektromotoren revolutionieren die Produktion. Kapitelbild: AEG-Fabrikhalle Berlin um 1900 (Montage kleiner Elektromotoren).</li>
<li>Telegrafie, das „Internet des Viktorianischen Zeitalters“: um 1890 erreichen Nachrichten die wichtigsten Zentren in Stunden, spätestens in 2–3 Tagen; 1798 brauchte die Nachricht von Napoleons Ägypten-Invasion 62 Tage bis London.</li>
<li>Landwirtschaft: in führenden Staaten unter 40 % der Beschäftigten, in Großbritannien unter 10 %, in Südeuropa über 60 %.</li>
</ul>
<h3>Globalisierung und Welthandel</h3>
<ul>
<li>Welthandel verdreifacht sich 1890–1914; deutsche Exporte wachsen 1872–1913 um über 300 %.</li>
<li>Deutscher Außenhandel (Mrd. Mark, Ausfuhr / Einfuhr): 1872 2,5 / 3,5 · 1890 3,4 / 4,3 · 1900 4,8 / 6,4 (nach Stolper, Deutsche Wirtschaft seit 1870).</li>
<li>Über 60 % des Handels innerhalb Europas, 13 % über den Atlantik, unter 20 % mit Asien/Afrika.</li>
<li>Transportrevolution: Dampfschiffe mit Stahlrumpf seit den 1860er-Jahren; 1884 erstes großes Kühlschiff („Gefrierschiff“) in Liverpool. Goldstandard und Freihandel (Cobden-Chevalier-Vertrag 1860); Great Exhibition London 1851.</li>
<li>Großbritannien wickelt um 1880 rund 50 % des Welthandels ab, vor dem Ersten Weltkrieg rund 14 %; 60 % des Schiffbaus; Pfund als Leitwährung. Jährliches Wachstum 1873–1913: GB 1,9 %, DE 2,8 %, FR 1,6 %. Deutschland holt nach der Reichsgründung auf.</li>
<li>USA: Henry Fords erstes Auto 1893; um 1900 erst 4.000 in den USA gebaute Autos; Taylor zerlegt Arbeitsabläufe in kleinste Schritte.</li>
</ul>
<h3>Bevölkerung, Migration, Städte</h3>
<ul>
<li>1871–1910 verlassen jährlich rund 1,2 Mio. Menschen Europa. Europas Bevölkerung wächst stark (ohne Russland um ca. 70 Mio., mit Russland um ca. 120 Mio.). Höchste deutsche Geburtenzahl 1901 mit über 2 Mio., bis Anfang der 1930er halbiert.</li>
<li>Essen: 1803 (an Preußen) ca. 3.500 Einwohner, 1910 75-fach; Krupp gegründet 1811, um 1900+ fast 70.000 Arbeiter; Werkswohnungen gegen hohe Fluktuation, zugleich Kontrolle gegen Gewerkschaften und Politik; Essen wird größte Bergbaustadt Europas, Tiefbau seit den 1850ern, Bergsenkungen und Risse.</li>
<li>Umweltprobleme: Verschmutzung von Gewässern und Luft; Kanalisation dauert Jahrzehnte; Paris (Haussmann) Vorbild für den Umbau der Großstädte.</li>
</ul>
<h3>Massengesellschaft, Konsum, Freizeit</h3>
<ul>
<li>Massenpresse: Daily Mail rund 1 Mio. Auflage (Times rund 30.000); Berliner Morgenpost seit 1898 (Startauflage 400.000); Berliner Illustrirte 1914 rund 1 Mio.; Linotype-Setzmaschine (Mergenthaler).</li>
<li>Konsum: Woolworth eröffnet 1910 seine 1.000. Filiale („Five and Dime“); Dufayel in Frankreich 400 Filialen; Versandhandel, Warenhäuser.</li>
<li>Kino: 1913 Berlin 200 Kinos, London ca. 500; Großbritannien 350 Mio. Kinokarten pro Jahr; Paris 1911 größtes Kino der Welt (3.400 Plätze); Pathé-Frères besitzt 200 Kinos; Studios Babelsberg 1912.</li>
<li>Sport: FA-Cup-Finale im Crystal Palace; Arbeitersportvereine, 1893 Arbeiter-Turnerbund.</li>
</ul>
<h3>Wissenschaft, Bildung, Lebensgefühl, Fortschrittskritik</h3>
<ul>
<li>Planck (Quantentheorie), Einstein (Relativitätstheorie), Marie Curie (Nobelpreise 1903 und 1911), Rutherford; Medizin-Nobelpreise für Behring (1901), Koch (1905), Ehrlich (1908), Kossel (1910); Freud (Psychoanalyse).</li>
<li>Frauenstudium: Baden 1900, Bayern 1903, Preußen 1908; 1914 knapp 7 % Studentinnen.</li>
<li>Reformpädagogik: Ellen Key („Das Jahrhundert des Kindes“), Kerschensteiner, Otto, Montessori, Dewey.</li>
<li>Kehrseite: „Neurasthenie“ (Überspannung der Nerven), Lebensreform-Bewegung (Naturschutz, Vegetarismus, Abstinenz); Quellentexte zu Fortschrittshoffnung und -kritik (u. a. Millerand, Kerr, Klages).</li>
<li>Weltausstellung Paris 1900: eröffnet 14. April von Präsident Loubet, über 50 Mio. Besucher, Motto „Bilanz eines Jahrhunderts“, Elektrizitätspalast, erste Metrolinie (Juli), beleuchteter Eiffelturm (gebaut für 1889). Paris 1937: deutscher und sowjetischer Pavillon stehen sich gegenüber; Picassos „Guernica“ im spanischen Pavillon.</li>
</ul>
<h3>Arbeitsaufträge im Schulbuch (nützlich als Prüfstein für den Vortrag)</h3>
<ol class="small">
<li>Hauptmerkmale der Zweiten Industriellen Revolution, Unterschiede zur Ersten.</li>
<li>England, Deutschland und USA 1880–1914 im Vergleich (Poster).</li>
<li>Aspekte des demografischen Wandels (Stichwortliste).</li>
<li>Merkmale und Folgen der Urbanisierung, Zusammenhang mit der Massengesellschaft (Concept Map).</li>
<li>Neuerungen in Wissenschaft, Kunst und Lebensgefühl um 1900 (Thesenpapier).</li>
</ol>

<h2><span>9</span> Zitatesammlung</h2>
<div class="quote">„Ein Gespenst geht um in Europa – das Gespenst des Kommunismus.“ <cite>Manifest, 1848</cite></div>
<div class="quote">„Die Geschichte aller bisherigen Gesellschaft ist die Geschichte von Klassenkämpfen.“ <cite>Manifest, 1848</cite></div>
<div class="quote">„Proletarier aller Länder, vereinigt euch!“ <cite>Manifest, 1848</cite></div>
<div class="quote">„Aus dieser dreckigen Kloake fließt pures Gold.“ <cite>Alexis de Tocqueville über Manchester, 1835</cite></div>
<div class="quote">„In der Tiefe fließt oder vielmehr stagniert der Irk, ein schmaler, pechschwarzer, stinkender Fluss, voll Unrat und Abfall […]“ – die Häuser „alle schwarz geraucht, bröckelig, alt, mit zerbrochenen Fensterscheiben und Fensterrahmen – menschenbewohnte Viehställe“. <cite>Engels, zit. nach G1</cite></div>
<div class="quote">„[…] bis endlich zwischen den Häusern kein Zoll breit Raum blieb, der sich noch hätte verbauen lassen.“ <cite>Engels über die Altstadt, zit. nach G1</cite></div>
<div class="quote">„[…] wenn der Lohn ausbezahlt ist, kann man die Trunkenheit in ihrer ganzen Brutalität sehen.“ <cite>Engels über den Samstagabend, zit. nach G1</cite></div>
<div class="quote">„Die Kerle sollen an mich denken.“ <cite>Engels an Marx über die englische Bourgeoisie, zit. nach G1</cite></div>
<div class="quote">„Ich habe zu sorgen, dass meine Schornsteine am Dampfen bleiben. […] Wenn morgen meine Hämmer wieder gehen, habe ich mehr Musik, als wenn alle Geigen der Welt spielen.“ <cite>Alfred Krupp zu seiner Frau, zit. nach G3</cite></div>
<div class="quote">„Wir brauchen eine Geheime Polizei […] Nichts muss uns unbekannt sein vom Mann, von der Frau, von den Kindern.“ <cite>Alfred Krupp an seine Verwaltung, 1872, zit. nach G3</cite></div>
<div class="quote">„[…] dass in der Streikbewegung der letzten Jahre bis heute die Arbeiter meiner Gussstahlfabrik sich musterhaft verhalten und allen […] an sie herangetretenen Versuchungen widerstanden haben.“ <cite>Krupp an den Kaiser, 1890, zit. nach Schulbuch</cite></div>
<div class="quote">„eine wirtschaftliche Wachstumsdynamik […], die in der Geschichte ohne Beispiel war“ <cite>Jürgen Osterhammel, zit. nach Schulbuch</cite></div>
<div class="quote">„Friedrich Engels kommt mit 22 Jahren nach Manchester. Tagsüber arbeitet er im Textilunternehmen seines Vaters – abends streift er durch die Arbeiterviertel der Stadt. Als Kommunist und Fabrikant lebt er den Widerspruch.“ <cite>GEO Epoche, Bildunterschrift S. 72</cite></div>
<p class="small">Sinngemäß (nicht wörtlich zitieren): „sozialer Mord“ (Engels 1845); Engels nennt seine Arbeit „hündischen Kommerz“; die Krise von 1857 tue ihm gut „wie ein Bad im Meer“.</p>

<h2><span>10</span> Glossar</h2>
<table class="t gl">
<tr><td>Bourgeoisie</td><td>Besitzbürgertum: Eigentümer der Produktionsmittel (Fabriken, Maschinen, Kapital).</td></tr>
<tr><td>Proletariat</td><td>Lohnarbeiter, die nur ihre Arbeitskraft besitzen.</td></tr>
<tr><td>Produktionsmittel</td><td>Alles, womit produziert wird: Boden, Fabriken, Maschinen, Rohstoffe.</td></tr>
<tr><td>Mehrwert</td><td>Nach Marx die Differenz zwischen dem Wert, den Arbeiter schaffen, und ihrem Lohn.</td></tr>
<tr><td>Verelendungstheorie</td><td>Annahme, die Arbeiter würden im Kapitalismus immer ärmer.</td></tr>
<tr><td>Kommunismus</td><td>Ziel einer klassenlosen Gesellschaft mit gemeinschaftlichem Eigentum an Produktionsmitteln.</td></tr>
<tr><td>Chartisten</td><td>Englische Arbeiterbewegung (ab 1838), forderte mit der „People’s Charter“ u. a. das Wahlrecht für alle Männer.</td></tr>
<tr><td>Factory Acts</td><td>Englische Fabrikgesetze (1833, 1844, 1847) zur Begrenzung von Kinder- und Frauenarbeit.</td></tr>
<tr><td>Paternalismus</td><td>Unternehmer als strenger „Vater“: Fürsorge gegen Gehorsam (Prinzip Krupp).</td></tr>
<tr><td>Generalregulativ</td><td>Krupps „Verfassung“ der Fabrikstadt (1872) mit Rechten und Pflichten der Arbeiter.</td></tr>
<tr><td>Wechsel</td><td>Schuldschein mit festem Zahltag, der wie Papiergeld weitergegeben wurde (Hamburg 1857).</td></tr>
<tr><td>Mark Banco</td><td>Hamburger Verrechnungswährung, durch Silber gedeckt („reine Silberwährung“).</td></tr>
<tr><td>Gründerkrise</td><td>Börsenkrach 1873 nach dem Gründerboom ab 1871, gefolgt von langer Depression.</td></tr>
<tr><td>Sozialistengesetz</td><td>„Gesetz gegen die gemeingefährlichen Bestrebungen der Sozialdemokratie“, 1878–1890.</td></tr>
<tr><td>Tiegelstahl / Bessemerverfahren</td><td>Stahl in kleinen Tontiegeln geschmolzen / Luft wird durch flüssiges Roheisen geblasen – schneller und billiger.</td></tr>
<tr><td>TÜV</td><td>Technischer Überwachungsverein; Ursprung in den Dampfkessel-Überwachungsvereinen (Mannheim 1866).</td></tr>
<tr><td>Cottonopolis</td><td>Spitzname Manchesters als Welthauptstadt der Baumwollindustrie.</td></tr>
<tr><td>Little Ireland</td><td>Elendsviertel irischer Einwanderer am Fluss Medlock in Manchester (ca. 4.000 Bewohner).</td></tr>
</table>

<h2><span>11</span> Folienplan für 3 Sprecher (ca. 20–25 Minuten)</h2>
<p class="small">Ein Vorschlag, der dem Aufbau dieses Dossiers folgt. Pro Folie eine Botschaft; Zahlen groß, wenig Text.</p>
<table class="t fp">
<tr><th>#</th><th>Folie</th><th>Inhalt / Botschaft</th><th>Sp.</th></tr>
<tr><td>1</td><td>05:30 – die Fabrikglocke</td><td>Manchester, November 1842; Einstieg in Ich-Perspektive</td><td>A</td></tr>
<tr><td>2</td><td>Du bist neun</td><td>12–14 Std., 6 Tage, keine Schule</td><td>A</td></tr>
<tr><td>3</td><td>Du lebst noch</td><td>&gt;50 % Kindersterblichkeit Arbeiterviertel vs. ca. 20 % Bürgerviertel</td><td>A</td></tr>
<tr><td>4</td><td>Der junge Mann im feinen Mantel</td><td>Engels, 22, Fabrikantensohn, schreibt alles auf</td><td>A</td></tr>
<tr><td>5</td><td>Titel</td><td>Im Schatten der Schlote</td><td>A</td></tr>
<tr><td>6</td><td>Kernfrage</td><td>Revolution vorhergesagt – kam nie. Hatte er recht?</td><td>A</td></tr>
<tr><td>7</td><td>Drei Prophezeiungen</td><td>Spaltung · Verelendung · Revolution; Abstimmung per Handzeichen</td><td>A</td></tr>
<tr><td>8</td><td>Gliederung</td><td>Stadt · Beobachter · Antwort des Systems · Finale</td><td>A</td></tr>
<tr><td>9</td><td>Cottonopolis</td><td>Wald aus Schloten; 100 PS = 50.000 Spindeln = 200.000 Heimarbeiter</td><td>A</td></tr>
<tr><td>10</td><td>Eine Stadt explodiert</td><td>35.000 → 142.000 → 240.000</td><td>A</td></tr>
<tr><td>11</td><td>Die Maschine gibt den Takt</td><td>800.000 Textilarbeiter; Strafen; Unfälle</td><td>A</td></tr>
<tr><td>12</td><td>Zwei Städte in einer</td><td>Schema Zentrum/Arbeiterviertel/Villen + Engels-Zitat</td><td>A</td></tr>
<tr><td>13</td><td>Wohnen im Keller</td><td>16 pro Keller, 100+ pro Abort, 4.000 in Little Ireland</td><td>A</td></tr>
<tr><td>14</td><td>„pures Gold“</td><td>Tocqueville 1835: Reichtum und Elend gehören zusammen</td><td>A</td></tr>
<tr><td>15</td><td>Die Arbeiter wehren sich</td><td>1810 – Peterloo 1819 – 1829 – Charter 1838 – Streik 1842</td><td>A</td></tr>
<tr><td>16</td><td>Zwischenurteil I</td><td>Prophezeiung I: sichtbar</td><td>A</td></tr>
<tr><td>17</td><td>Ein Rebell aus gutem Hause</td><td>Barmen – Bremen – Berlin – Köln – Manchester; Mary Burns</td><td>B</td></tr>
<tr><td>18</td><td>21 Monate, ein Buch</td><td>1845, ca. 300 Seiten, Beobachtung + Statistik</td><td>B</td></tr>
<tr><td>19</td><td>„Sozialer Mord“ &amp; Gedankenkette</td><td>Konkurrenz → Löhne → Elend → Bewusstsein → Revolution</td><td>B</td></tr>
<tr><td>20</td><td>Paris 1844</td><td>Marx &amp; Engels: 40 Jahre, 2.500+ Briefe</td><td>B</td></tr>
<tr><td>21</td><td>Das Manifest</td><td>Feb. 1848, 23 Seiten, drei Kernsätze</td><td>B</td></tr>
<tr><td>22</td><td>Vier Gedanken</td><td>Klassen · Ausbeutung · Krisen · Ziel</td><td>B</td></tr>
<tr><td>23</td><td>1848: Europa brennt, England nicht</td><td>Kennington Common; Engels in Baden</td><td>B</td></tr>
<tr><td>24</td><td>Der Fabrikant, der den Kommunismus finanzierte</td><td>1850, 1864, 350 £, „Kapital“ Bd. 2/3</td><td>B</td></tr>
<tr><td>25</td><td>Zwischenurteil II</td><td>Prophezeiung III: ausgeblieben</td><td>B</td></tr>
<tr><td>26</td><td>Die Antwort des Systems</td><td>Leitfrage; Wechsel nach Deutschland</td><td>C</td></tr>
<tr><td>27</td><td>1857: Silberzug</td><td>New York → Hamburg → Wien; 10 Mio. Mark Banco, 85 t Silber</td><td>C</td></tr>
<tr><td>28</td><td>Technik außer Kontrolle</td><td>107 Explosionen; Mannheim 1865/66 → TÜV</td><td>C</td></tr>
<tr><td>29</td><td>Das Prinzip Krupp</td><td>Beschäftigtenkurve 7 → 70.000; Radreifen, Kanonen, Krise 1873</td><td>C</td></tr>
<tr><td>30</td><td>Fürsorge gegen Gehorsam</td><td>Gibt/Verlangt; 80 % nationalliberal; Villa Hügel 269 Zimmer</td><td>C</td></tr>
<tr><td>31</td><td>Zuckerbrot und Peitsche</td><td>Sozialistengesetz vs. Sozialversicherung 1883/84/89</td><td>C</td></tr>
<tr><td>32</td><td>Auch England lernt</td><td>Factory Acts 1833/1844/1847; Cholera und Kanalisation</td><td>C</td></tr>
<tr><td>33</td><td>Und die Löhne?</td><td>×2 Reallöhne, +300 % Exporte, ×75 Essen</td><td>C</td></tr>
<tr><td>34</td><td>Zwischenurteil III</td><td>Prophezeiung II: widerlegt (Engels 1892)</td><td>C</td></tr>
<tr><td>35</td><td>Das Urteil</td><td>teilweise · widerlegt · woanders (1917)</td><td>A/B/C</td></tr>
<tr><td>36</td><td>Hatte er recht?</td><td>„Er lag falsch – auch weil man ihn ernst genommen hat.“</td><td>A</td></tr>
<tr><td>37</td><td>Rana Plaza 2013</td><td>8 Stockwerke, 1.134 Tote</td><td>B</td></tr>
<tr><td>38</td><td>Engels zurück in Manchester</td><td>Statue 2017 – Streitfrage</td><td>C</td></tr>
<tr><td>39</td><td>05:30 – heute</td><td>Fabrikglocke heute; zweite Abstimmung; Dank</td><td>A</td></tr>
<tr><td>40</td><td>Quellen</td><td>Quellenverzeichnis (Abschnitt 15)</td><td>–</td></tr>
</table>
<p class="small">Zeitplan: Sprecher A ca. 8 Min. (Prolog + Teil I), B ca. 7 Min., C ca. 7 Min., Finale gemeinsam ca. 3 Min. Übergaben jeweils nach dem Zwischenurteil.</p>

<h2><span>12</span> Bild- und Gestaltungsideen</h2>
<ul>
<li><b>Leitmotiv:</b> drei Prophezeiungs-Karten mit Stempel (SICHTBAR / AUSGEBLIEBEN / WIDERLEGT), die nach jedem Teil wiederkehren.</li>
<li><b>Ich-Perspektive</b> im Prolog: Uhrzeit 05:30, Glockengeräusch, Kellerwohnung, Spinnsaal – Fotos aus Manchester-Fabriken um 1842 gibt es praktisch nicht (Fotografie gerade erfunden), daher Zeichnungen, Rekonstruktionen oder spätere Fotos (kennzeichnen!).</li>
<li><b>Diagramme:</b> Einwohner Manchesters als Schornsteine; Krupp-Beschäftigte als Säulen; 107 Punkte für Kesselexplosionen; 20 Kinderfiguren für die Sterblichkeit (je 5 %); Arbeitszeit-Balken der Factory Acts.</li>
<li><b>Karten/Schemata:</b> Manchester als konzentrische Ringe; Krisenweg 1857 New York → Hamburg → Wien als Linie über eine Weltkarte; Querschnitt Kellerwohnung unter Flusspegel.</li>
<li><b>Gemeinfreie Bilder</b> (Wikimedia Commons): Engels 1877, Marx (J. J. E. Mayall 1875), Titelblatt des Manifests 1848, Peterloo-Karikatur, Kennington Common 1848, Villa Hügel, Krupp-Werk, „King Cholera“-Karikatur (1852).</li>
<li><b>Interaktion:</b> Abstimmung per Handzeichen am Anfang und Ende.</li>
</ul>

<h2><span>13</span> Mögliche Publikumsfragen – kurze Antworten</h2>
<table class="t">
<tr><td class="w">War Engels ein Heuchler?</td><td>Er lebte den Widerspruch bewusst: Als Fabrikant finanzierte er Marx und die Bewegung. GEO: „Als Kommunist und Fabrikant lebt er den Widerspruch.“</td></tr>
<tr><td class="w">Warum keine Revolution in England?</td><td>Reformen (Factory Acts, Kanalisation), steigende Einkommen, Chartisten setzten auf Petitionen; 1848 blieb friedlich; Staat und Bürgertum reagierten auf Druck.</td></tr>
<tr><td class="w">Hat Engels übertrieben?</td><td>Teilweise: Das idealisierte Landleben vor der Industrie ist laut GEO ein „Zerrbild“; Armut war auf dem Land oft größer. Seine Stadtbeschreibungen stützen sich aber auch auf amtliche Berichte.</td></tr>
<tr><td class="w">Was hat Krupp mit Engels zu tun?</td><td>Krupp ist die Gegenstrategie: soziale Absicherung gegen Loyalität, damit Arbeiter nicht sozialdemokratisch werden (1893: über 80 % nationalliberal).</td></tr>
<tr><td class="w">Hat Bismarck Engels „recht gegeben“?</td><td>Indirekt: Die Sozialversicherung sollte ausdrücklich der Sozialdemokratie schaden – sie erkennt die soziale Frage an, löst sie aber durch Reformen statt Revolution.</td></tr>
<tr><td class="w">Ist das heute noch aktuell?</td><td>Rana Plaza 2013: Textilfabriken, lange Arbeitszeiten, Einsturzgefahr – die Schlote stehen woanders; Antwort heute: Sicherheitsabkommen, Lieferkettengesetz.</td></tr>
</table>

<h2><span>14</span> Unsichere oder abweichende Angaben</h2>
<ul class="small">
<li><b>Krupp 4.229 Beschäftigte:</b> laut GEO „bis <b>1868</b> versechsfacht“ (nicht 1863).</li>
<li><b>Bessemerstahl bei Krupp:</b> GEO-Text nennt den Kauf der Rechte 1861, die Bildunterschrift die erste Anwendung 1862.</li>
<li><b>Peterloo:</b> Teilnehmer- und Opferzahlen (ca. 60.000; mindestens 15 Tote) sind Schätzungen; Angaben schwanken.</li>
<li><b>Kennington Common 1848:</b> Veranstalter und Polizei nannten sehr unterschiedliche Teilnehmerzahlen.</li>
<li><b>Kindersterblichkeit Manchester:</b> zeitgenössische Angaben (Engels, Ärzteberichte), keine modernen Statistiken.</li>
<li><b>Kellerbelegung / Aborte:</b> Einzelbeobachtungen von Engels und anderen, keine Durchschnittswerte.</li>
<li><b>Kunstdünger (Liebig):</b> Schulbuch-Zeitleiste nennt 1841.</li>
<li><b>Engels’ Buch:</b> laut GEO stellenweise propagandistisch zugespitzt (Landidyll).</li>
</ul>

<h2><span>15</span> Quellenverzeichnis</h2>
<ol class="src-list">
<li>Schulbuch-Kapitel „Fortschritt und Krise: Die moderne Industriegesellschaft 1880–1930“, S. 94–115 (u. a. Zeitleiste S. 100; Weltausstellungen; Zweite Industrielle Revolution; Globalisierung; Urbanisierung; Massengesellschaft).</li>
<li>GEO Epoche: „Im Schatten der Schlote“ (Manchester 1842), S. 72–85.</li>
<li>GEO Epoche: Hendrik Fischer, „Beben in der Hansestadt“ (1857 Weltwirtschaftskrise), S. 86–87.</li>
<li>GEO Epoche: „Das Prinzip Krupp“ (Alfred Krupp 1812–1887), S. 98–111.</li>
<li>GEO Epoche: Cord Aschenbrenner, „Technik außer Kontrolle“ (1865 Kesselexplosionen), S. 112–113.</li>
<li>Friedrich Engels: Die Lage der arbeitenden Klasse in England. Nach eigner Anschauung und authentischen Quellen. Leipzig: Otto Wigand 1845; Vorwort zur Neuauflage 1892.</li>
<li>Karl Marx, Friedrich Engels: Manifest der Kommunistischen Partei. London 1848.</li>
<li>Tristram Hunt: The Frock-Coated Communist. The Revolutionary Life of Friedrich Engels. London 2009.</li>
<li>Deutsches Historisches Museum, LeMO (Lebendiges Museum Online): Sozialgesetzgebung; Sozialistengesetz (dhm.de/lemo).</li>
<li>Internationale Arbeitsorganisation (ILO): The Rana Plaza Accident and its aftermath (ilo.org).</li>
<li>Bilder: Wikimedia Commons (gemeinfrei, sofern nicht anders angegeben), z. B. F. Engels, Fotografie 1877; K. Marx, Fotografie J. J. E. Mayall 1875.</li>
</ol>
'''

CSS = '''
@page{size:A4}
@font-face{font-family:BS;src:url(fonts/BigShoulders-900.ttf)}@font-face{font-family:Fell;src:url(fonts/Fell-Regular.ttf)}
@font-face{font-family:FellI;src:url(fonts/Fell-Italic.ttf)}@font-face{font-family:MonoB;src:url(fonts/PlexMono-SemiBold.ttf)}@font-face{font-family:Mono;src:url(fonts/PlexMono-Regular.ttf)}
body{font-family:'Bitstream Charter',Charter,serif;font-size:10pt;line-height:1.4;color:#1e1b17}
b{font-weight:700} i,em{font-style:italic}
.cover{break-after:page}
.kick{font-family:MonoB;font-size:9pt;letter-spacing:2.5pt;color:#c4271c;margin-top:8mm}
h1{font-family:BS;font-size:64pt;line-height:.92;margin:4mm 0 4mm;text-transform:uppercase}
.lead{font-family:FellI;font-size:15pt;line-height:1.3;color:#4a443b;margin-bottom:8mm}
.box{border-left:3px solid #c4271c;background:#f6f1e7;padding:3.5mm 4.5mm;margin-bottom:6mm}
table.legend{border-collapse:collapse;font-size:9.5pt;margin-bottom:6mm} table.legend td{padding:1.2mm 2mm;vertical-align:top;border-bottom:1px solid #e6dfd1}
.toc{font-family:Mono;font-size:8.6pt;line-height:1.7;color:#4a443b;border-top:1px solid #d8d0c0;padding-top:3mm}
.toc b{font-family:MonoB;font-weight:normal;color:#1e1b17}
h2{font-family:BS;font-size:22pt;text-transform:uppercase;margin:7mm 0 2.5mm;border-bottom:2px solid #1e1b17;padding-bottom:1mm;break-after:avoid}
h2 span{color:#c4271c;margin-right:2mm} h2 em{font-family:Mono;font-size:9pt;text-transform:none;color:#8a8275;letter-spacing:1pt}
h2 .src{font-size:8pt;vertical-align:middle}
h3{font-family:MonoB;font-weight:normal;font-size:10pt;letter-spacing:1pt;text-transform:uppercase;margin:4.5mm 0 1.5mm;color:#1e1b17;break-after:avoid}
h3 .src{text-transform:none}
h4{font-family:MonoB;font-weight:normal;font-size:8.8pt;letter-spacing:1pt;text-transform:uppercase;color:#c4271c;margin:0 0 1mm}
p{margin:1.5mm 0} ul,ol{margin:1mm 0 1mm;padding-left:5mm} li{margin:0.8mm 0}
.src{display:inline-block;font-family:MonoB;font-size:6.6pt;color:#fff;background:#8a8275;border-radius:2px;padding:0 1.1mm;margin-left:1mm;line-height:1.5;vertical-align:1pt;letter-spacing:.3pt}
table.t{border-collapse:collapse;width:100%;font-size:9.6pt;margin:2mm 0;break-inside:auto}
table.t th{font-family:MonoB;font-weight:normal;font-size:8pt;letter-spacing:.8pt;text-transform:uppercase;text-align:left;background:#1e1b17;color:#f6f1e7;padding:1.4mm 2mm}
table.t td{border-bottom:1px solid #e0d8c8;padding:1.3mm 2mm;vertical-align:top} table.t tr{break-inside:avoid}
table.tl td:first-child{font-family:MonoB;font-size:8.6pt;color:#c4271c;white-space:nowrap;width:24mm}
table.num td,table.num th{text-align:center} table.num td:first-child{text-align:left;font-family:MonoB;font-size:8.6pt}
td.w{width:34mm;font-weight:700} td.w small{font-family:Mono;font-weight:normal;color:#8a8275}
table.gl td:first-child{width:38mm;font-weight:700}
table.fp td:first-child{font-family:MonoB;color:#c4271c;width:7mm} table.fp td:last-child{font-family:MonoB;width:9mm;text-align:center}
table.fp td:nth-child(2){width:48mm;font-weight:700}
.grid2{display:grid;grid-template-columns:1fr 1fr;gap:3mm;margin:2mm 0} .grid4{display:grid;grid-template-columns:1fr 1fr;gap:2.5mm;margin:2mm 0}
.card{border:1px solid #d8d0c0;padding:2.5mm 3mm;break-inside:avoid;font-size:9.8pt}
.these{background:#1e1b17;color:#f6f1e7;padding:3.5mm 4.5mm;margin:3mm 0;break-inside:avoid}
.these b{color:#ffb4a8}
.quote{border-left:3px solid #c4271c;padding:1mm 0 1mm 4mm;margin:2.5mm 0;font-family:FellI;font-size:11.5pt;break-inside:avoid}
.quote cite{display:block;font-family:Mono;font-style:normal;font-size:7.8pt;color:#8a8275;letter-spacing:.8pt;margin-top:.8mm;text-transform:uppercase}
.stats{display:grid;grid-template-columns:repeat(4,1fr);gap:2.5mm;margin:2.5mm 0;break-inside:avoid}
.stats div{border-top:3px solid #c4271c;background:#f6f1e7;padding:2mm 2.5mm;font-size:8.8pt;line-height:1.3}
.stats b{display:block;font-family:BS;font-weight:normal;font-size:22pt;line-height:1.05;color:#1e1b17;margin-bottom:1mm}
.chain{display:grid;grid-template-columns:repeat(5,1fr);gap:1.5mm;margin:2mm 0;break-inside:avoid}
.chain div{background:#f6f1e7;border-top:3px solid #1e1b17;padding:2mm;font-family:MonoB;font-size:8.4pt}
.chain small{display:block;font-family:'Bitstream Charter',serif;font-size:8.8pt;margin-top:1mm;line-height:1.25}
.verdict{border:2px solid #c4271c;color:#1e1b17;padding:2.5mm 3.5mm;margin:3mm 0;font-family:Mono;font-size:9pt;break-inside:avoid}
.verdict b{font-family:MonoB;font-weight:normal;color:#c4271c;text-transform:uppercase}
.crit{background:#f6f1e7;padding:2.5mm 3.5mm;margin:3mm 0;font-size:9.6pt;break-inside:avoid}
.small{font-size:9.2pt;color:#3a352e} ol.src-list li{margin:1.4mm 0}
'''

doc = f'<!doctype html><html lang="de"><head><meta charset="utf-8"><title>Quellendossier – Im Schatten der Schlote</title><style>{CSS}</style></head><body>{BODY}</body></html>'
open(os.path.join(BUILD, 'dossier.html'), 'w').write(doc)

JS = r'''
const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch(); const p = await b.newPage();
  await p.goto('file://' + process.argv[2]); await p.evaluate(() => document.fonts.ready);
  await p.pdf({ path: process.argv[3], format: 'A4', printBackground: true, displayHeaderFooter: true,
    headerTemplate: '<span></span>',
    footerTemplate: '<div style="width:100%;font:7px monospace;color:#8a8275;text-align:center;letter-spacing:1px">QUELLENDOSSIER · IM SCHATTEN DER SCHLOTE · <span class="pageNumber"></span>/<span class="totalPages"></span></div>',
    margin: { top: '15mm', bottom: '16mm', left: '16mm', right: '16mm' } });
  await b.close();
})();
'''
js = os.path.join(BUILD, '.print_dossier.js'); open(js, 'w').write(JS)
out = os.path.join(os.path.dirname(BUILD), 'Quellendossier.pdf')
subprocess.check_call(['node', js, os.path.join(BUILD, 'dossier.html'), out], cwd=BUILD)
os.remove(js)
print('->', out)
