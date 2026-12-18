// Inhalt der Präsentation v2: jede Folie = eine Ich-Perspektive-Szene (Video) + HUD.
// Felder: clip, sp (Sprecher), chap, place, time, sub (Untertitel), big {t, s}, stats [[Zahl, Text]], side, quote {t, a},
//         quest [I, II, III] (Stand des Quest-Tagebuchs), cards (Prophezeiungskarten), stamp [Index, Text], src (Quellenzeile), notes
const Q0 = ['?', '?', '?'], Q1 = ['SICHTBAR', '?', '?'], Q2 = ['SICHTBAR', '?', 'AUSGEBLIEBEN'], Q3 = ['SICHTBAR', 'WIDERLEGT', 'AUSGEBLIEBEN'], Q4 = ['TEILWEISE', 'WIDERLEGT', 'WOANDERS'];
const I = 'I · DIE STADT', II = 'II · DER BEOBACHTER', III = 'III · DIE ANTWORT DES SYSTEMS', FIN = 'FINALE · DAS URTEIL';

module.exports = [
  // ------------------------------------------------------------------ Prolog
  { clip: 'c01', sp: 'A', place: 'KELLERWOHNUNG · ANCOATS, MANCHESTER', time: 'DIENSTAG, NOVEMBER 1842 · 05:30', sub: 'Halb sechs. Irgendwo über dir läutet die Fabrikglocke.',
    big: { t: '05:30', s: 'Manchester, November 1842' },
    notes: `[SPRECHER A] – Licht im Raum dimmen. Das Video läuft von selbst; erst sprechen, wenn das Bild aufgeblendet hat.
„Halb sechs am Morgen. Es ist kalt, es ist dunkel, und es riecht nach Kohle und nasser Wolle. Wir sind in Manchester, im November 1842 – in einem Keller im Arbeiterviertel Ancoats.“
„Die Fabrikglocke läutet. Wer jetzt nicht am Tor steht, verliert einen Teil seines Tageslohns – oder gleich die Arbeit.“
„Wir nehmen euch mit in dieses Manchester. Ihr seht alles mit den Augen eines Menschen, der hier lebt. Und dafür müsst ihr für ein paar Minuten jemand anderes sein.“` },
  { clip: 'c02', sp: 'A', place: 'POLLARD STREET · ANCOATS', time: 'NOVEMBER 1842 · 05:41', sub: 'Du bist neun Jahre alt. Und du musst los.',
    stats: [['9', 'Jahre alt bist du.'], ['12–14', 'Stunden am Tag an der Maschine.'], ['6', 'Tage in der Woche. Sonntags schläfst du.'], ['0', 'Mal warst du in einer Schule.']], side: 'L',
    notes: `[SPRECHER A]
„Du steigst aus dem Keller hinauf auf die Straße. Es regnet, die Gaslaternen brennen noch, überall Menschen auf dem Weg zur Arbeit.“
„Du bist neun Jahre alt. Du arbeitest in einer Baumwollspinnerei. Zwölf bis vierzehn Stunden am Tag, sechs Tage in der Woche.“
„Eine Schule hast du nie von innen gesehen. Gesetze, die Kinderarbeit wirklich begrenzen, gibt es in England erst seit 1833 – und kontrolliert wird kaum.“` },
  { clip: 'c03', sp: 'A', chap: '', place: 'SPINNEREI MURRAY BROTHERS · ANCOATS', time: 'NOVEMBER 1842 · 06:20', sub: 'Unter die laufende Maschine. Fäden knoten, Flusen sammeln. Nicht aufstehen.',
    stats: [['HEISS', 'und feucht muss es in der Halle sein – sonst reißt der Baumwollfaden.'], ['1833', 'erstes wirksames Fabrikgesetz: Arbeit unter 9 Jahren verboten. Kontrolliert wird kaum.']], side: 'R',
    notes: `[SPRECHER A]
„Das ist dein Arbeitsplatz. Als Kind bist du klein genug, um unter die laufenden Spinnmaschinen zu kriechen. Du knotest gerissene Fäden zusammen und sammelst die Baumwollflusen auf – während der Wagen der Maschine über dir hin- und herfährt.“
„In der Halle ist es heiß und feucht, weil der Baumwollfaden sonst reißt. Die Luft ist voller Staub. Viele Kinder bekommen Lungenkrankheiten, viele verletzen sich an den Maschinen.“
„Fotos aus den Fabriken von Manchester um 1842 gibt es praktisch nicht – die Fotografie war gerade erst erfunden. Was ihr seht, ist eine Rekonstruktion nach zeitgenössischen Beschreibungen.“` },
  { clip: 'c04', sp: 'A', place: 'ARMENFRIEDHOF · MANCHESTER', time: 'NOVEMBER 1842', sub: 'Und du hast Glück: Du lebst noch.',
    stats: [['> 50 %', 'der Kinder im Arbeiterviertel sterben vor dem 5. Geburtstag.'], ['≈ 20 %', 'sind es in den Vierteln der Fabrikbesitzer.']], side: 'L',
    src: 'Angaben für Manchester um 1840, nach GEO Epoche „Im Schatten der Schlote“ und Engels (1845).',
    notes: `[SPRECHER A]
„Und du hast Glück – du lebst noch. Denn mehr als die Hälfte der Kinder, die in einem Arbeiterviertel von Manchester geboren werden, erlebt den fünften Geburtstag nicht.“
„In den Vierteln der Fabrikbesitzer und Kaufleute ist es etwa jedes fünfte Kind. Gleiche Stadt, gleiche Jahre – völlig verschiedene Chancen zu überleben.“
„Die Ursachen: verseuchtes Wasser, überfüllte Kellerwohnungen, Mangelernährung, Typhus und Cholera – und Mütter, die kurz nach der Geburt wieder in die Fabrik müssen.“` },
  { clip: 'c05', sp: 'A', place: 'OLDHAM ROAD · MANCHESTER', time: 'NOVEMBER 1842', sub: 'Gegenüber steht ein junger Mann im feinen Mantel. Er schreibt alles auf.',
    big: { t: 'FRIEDRICH ENGELS', s: '22 Jahre · Sohn eines Fabrikanten aus Barmen · * 1820 † 1895' },
    notes: `[SPRECHER A]
„Nur ein paar Schritte weiter steht ein junger Mann. Guter Mantel, gute Schuhe, deutscher Akzent. Er ist gerade erst angekommen.“
„Er ist 22 Jahre alt, Sohn eines reichen Textilfabrikanten aus Barmen – heute ein Stadtteil von Wuppertal. Sein Vater hat ihn nach Manchester geschickt, damit er in der Baumwollspinnerei Ermen & Engels Kaufmann wird und auf andere Gedanken kommt.“
„Das mit den anderen Gedanken klappt. Nur anders, als der Vater es wollte. Dieser junge Mann heißt Friedrich Engels. Und was er hier sieht, schreibt er auf – mit Folgen für das ganze 20. Jahrhundert.“` },
  { clip: 'c06', sp: 'A', place: 'ÜBER MANCHESTER', time: '1842', sub: '',
    big: { t: 'IM SCHATTEN DER SCHLOTE', s: 'Friedrich Engels, Manchester und die Idee, die das 20. Jahrhundert prägte' }, title: true,
    notes: `[SPRECHER A]
„Unser Thema heißt: Im Schatten der Schlote. Es geht um Friedrich Engels, um Manchester – die erste Industriestadt der Welt – und um eine Idee, die dort entstanden ist und später halbe Kontinente verändert hat: den Kommunismus.“
„Wir sind zu dritt und teilen den Vortrag in drei Teile: Ich zeige euch zuerst die Stadt. Danach geht es um den Mann, der sie beobachtet hat. Und zum Schluss darum, wie die Welt auf seine Ideen reagiert hat.“` },
  { clip: 'c07', sp: 'A', place: 'ÜBER MANCHESTER', time: '1845', sub: '1845 sagt Engels die Revolution voraus. Sie kommt nie.',
    big: { t: 'HATTE ER TROTZDEM RECHT?', s: 'KERNFRAGE' }, title: true,
    notes: `[SPRECHER A]
„Unsere Kernfrage ist eine Art Paradox. 1845 schreibt Engels in seinem ersten Buch: In England wird es bald eine Revolution geben, einen Krieg der Armen gegen die Reichen.“
„Diese Revolution kommt nie. Nicht in England, nicht in Manchester.“
„Und trotzdem fragen wir: Hatte er recht? Vielleicht war er mit der Beschreibung richtig und mit der Vorhersage falsch. Vielleicht kam die Revolution gerade deshalb nicht, weil Leute wie er so laut gewarnt haben. Am Ende beantworten wir diese Frage – und ihr dürft mitentscheiden.“` },
  { clip: 'c08', sp: 'A', place: 'ENGELS’ ARBEITSZIMMER · MANCHESTER', time: 'NACHT · 1844', sub: 'Drei Prophezeiungen. Wir prüfen sie – eine nach der anderen.',
    cards: true, quest: Q0, questNew: true,
    notes: `[SPRECHER A]
„Wir sitzen jetzt an Engels’ Schreibtisch. Aus seinem Buch und dem späteren Kommunistischen Manifest kann man drei große Vorhersagen herauslesen.“
„Erstens: Die Gesellschaft spaltet sich immer schärfer in zwei feindliche Lager – Besitzende und Besitzlose.“
„Zweitens: Die Arbeiter werden immer ärmer – man nennt das die Verelendungstheorie.“
„Drittens: Daraus folgt die Revolution – und zwar zuerst im am weitesten industrialisierten Land, also in England.“
„Oben rechts seht ihr ab jetzt unser Quest-Tagebuch. Kurze Abstimmung: Wer glaubt, dass mindestens eine dieser Prophezeiungen eingetroffen ist? Hand hoch. … Und wer glaubt, alle drei sind falsch? … Merkt euch eure Antwort – am Ende stimmen wir noch einmal ab.“` },
  { clip: 'c09', sp: 'A', place: 'ENGELS’ ARBEITSZIMMER', time: 'NACHT · 1844', sub: 'Drei Teile. Ein Urteil.', quest: Q0,
    stats: [['I', 'DIE STADT – wie Menschen im Schatten der Schlote lebten'], ['II', 'DER BEOBACHTER – Engels, Marx und die kommunistische Idee'], ['III', 'DIE ANTWORT DES SYSTEMS – Krisen, Krupp, Bismarck']], side: 'L',
    notes: `[SPRECHER A]
„Der Vortrag hat drei Teile. Ich beginne mit der Stadt: Wie sah Manchester aus, wie haben die Menschen dort gelebt und gearbeitet?“
„Im zweiten Teil geht es um Engels selbst: Was hat er gesehen, und wie wurde daraus zusammen mit Karl Marx die kommunistische Idee?“
„Im dritten Teil schauen wir, wie die Welt darauf reagiert hat – mit Krisen, mit Unternehmern wie Krupp und mit Politikern wie Bismarck.“
„Und im Finale fällen wir gemeinsam das Urteil über die drei Prophezeiungen.“` },
  // ------------------------------------------------------------------ Teil I
  { clip: 'c10', sp: 'A', chap: I, place: 'MANCHESTER', time: 'UM 1840', sub: 'Hunderte Schlote. Die Sonne ist eine blasse Scheibe.', quest: Q0,
    big: { t: 'I · DIE STADT', s: '„Cottonopolis“ – Manchester, die erste Industriestadt der Welt' }, title: true,
    notes: `[SPRECHER A]
„Teil eins: die Stadt. So müsst ihr euch Manchester um 1840 vorstellen: sechs-, siebenstöckige Spinnereien aus Backstein, dazwischen Hunderte Schornsteine – ein Wald aus Schloten. Über der Stadt hing fast immer eine Rauchwolke, Besucher beschrieben die Sonne als blasse Scheibe.“
„Die Zeitgenossen nannten Manchester ‚Cottonopolis‘ – die Baumwollstadt. Hier wurde Rohbaumwolle aus den Sklavenplantagen der amerikanischen Südstaaten zu Garn und Stoff verarbeitet und in die ganze Welt verkauft.“` },
  { clip: 'c11', sp: 'A', chap: I, place: 'MANCHESTER', time: '1750 – 1841', sub: 'Eine Stadt explodiert.', quest: Q0,
    stats: [['ca. 35.000', 'Einwohner um 1750'], ['ca. 142.000', 'Einwohner 1831'], ['ca. 240.000', 'Einwohner 1841 – rund 100.000 mehr in nur zehn Jahren']], side: 'L',
    src: 'Werte gerundet, nach GEO Epoche „Im Schatten der Schlote“.',
    notes: `[SPRECHER A]
„Wie schnell ist Manchester gewachsen? Um 1750 lebten hier etwa 35.000 Menschen – eine Kleinstadt mit Handwerk und Märkten. 1831 waren es schon rund 142.000. Und dann kommen in einem einzigen Jahrzehnt noch einmal etwa 100.000 dazu.“
„Woher kamen die Menschen? Vom Land, wo Maschinen und Einhegungen die Arbeit knapp machten, und aus Irland, wo Armut und später die große Hungersnot herrschten. Allein rund 40.000 Iren lebten in den 1840ern in Manchester.“
„Für so viele Menschen gab es weder genug Wohnungen noch Wasserleitungen noch Abwasserkanäle. Die Stadt wuchs ohne Plan – und ohne Rücksicht.“` },
  { clip: 'c12', sp: 'A', chap: I, place: 'MASCHINENHAUS · SPINNEREI', time: '1841', sub: 'Nicht der Mensch bestimmt das Tempo. Die Maschine tut es.', quest: Q0,
    stats: [['800.000', 'Menschen arbeiten 1841 in der englischen Textilindustrie.'], ['STRAFE', 'für Zuspätkommen, Reden, offene Fenster – direkt vom Lohn abgezogen.']], side: 'L',
    notes: `[SPRECHER A]
„Das Herz jeder Fabrik: die Dampfmaschine. Über das Schwungrad, über Wellen und Lederriemen an der Decke trieb sie Hunderte Spinnmaschinen und Webstühle gleichzeitig an – und dazwischen arbeiteten vor allem Frauen und Kinder.“
„1841 arbeiteten in der englischen Textilindustrie rund 800.000 Menschen.“
„Die Fabrikordnungen waren streng: Wer zu spät kam, redete oder ein Fenster öffnete, musste Strafe zahlen – vom Lohn abgezogen. Engels schreibt, das Fabrikleben sei eine Sklaverei, nur dass man sich den Herrn wenigstens aussuchen könne.“` },
  { clip: 'c13', sp: 'A', chap: I, place: 'MANCHESTER', time: '1844', sub: 'Zwei Städte in einer. Die eine sieht die andere nie.', quest: Q0,
    quote: { t: '„Die Stadt selbst ist eigentümlich gebaut, so daß man jahrelang in ihr wohnen und täglich hinein- und herausgehen kann, ohne je in ein Arbeiterviertel oder auch nur mit Arbeitern in Berührung zu kommen.“', a: 'FRIEDRICH ENGELS, 1845' }, side: 'R',
    notes: `[SPRECHER A]
„Engels bemerkt etwas, das damals kaum jemand so klar ausgesprochen hat: Manchester besteht eigentlich aus zwei Städten.“
„In der Mitte das Geschäftsviertel mit Kontoren und Lagerhäusern – nachts fast leer. Darum herum ein Gürtel aus Arbeitervierteln. Und ganz außen, im Grünen, die Villen der Fabrikanten und Kaufleute.“
„Der Trick: Die reichen Leute fuhren jeden Morgen auf breiten Ausfallstraßen ins Zentrum, und diese Straßen waren links und rechts mit Läden gesäumt. Die Ladenzeilen wirkten wie eine Kulisse – dahinter lag das Elend, aber man sah es nicht.“
„Engels schreibt: Man kann jahrelang in Manchester wohnen, ohne je mit Arbeitern in Berührung zu kommen. Das Elend war nicht nur groß – es war unsichtbar gemacht.“` },
  { clip: 'c14', sp: 'A', chap: I, place: 'KELLERWOHNUNG · ANCOATS', time: '1844', sub: 'Unter dem Straßenpflaster. Manchmal unter dem Wasserspiegel des Flusses.', quest: Q0,
    stats: [['16', 'Menschen in einem einzigen Kellerraum – kein Einzelfall.'], ['100+', 'Bewohner teilen sich einen Abort.'], ['4.000', 'Menschen in „Little Ireland“, eingeklemmt zwischen Fluss und Fabriken.']], side: 'R',
    src: 'Zahlen: Engels 1845 / GEO Epoche.',
    notes: `[SPRECHER A]
„Wie haben die Menschen gewohnt? Die Ärmsten lebten in Kellern, unter dem Niveau der Straße – manche sogar unter dem Niveau des Flusses. Bei Hochwasser stand das Wasser im Zimmer.“
„Engels und andere Beobachter berichten von bis zu 16 Menschen in einem einzigen Kellerraum.“
„Toiletten waren Gemeinschaftsaborte im Hof. Teilweise mussten sich über hundert Menschen einen Abort teilen – der Inhalt lief in Gruben und Bäche, aus denen dieselben Menschen Wasser holten.“
„Das schlimmste Viertel hieß ‚Little Ireland‘: etwa 200 Häuschen am Fluss Medlock, rund 4.000 Menschen, fast alle irische Einwanderer. Engels nennt es den scheußlichsten Fleck, den er gesehen hat.“` },
  { clip: 'c15', sp: 'A', chap: I, place: 'DUCIE BRIDGE · FLUSS IRK', time: '1844', sub: 'Unter der Brücke: Abfall, Abwasser, Färbereien. Darüber: Kontore voller Geld.', quest: Q0,
    quote: { t: '„Aus dieser dreckigen Kloake fließt pures Gold.“', a: 'ALEXIS DE TOCQUEVILLE · NACH EINEM BESUCH IN MANCHESTER, 1835' }, side: 'L',
    notes: `[SPRECHER A]
„Wir stehen auf der Ducie Bridge. Engels beschreibt genau diese Stelle: unten der Fluss Irk, schwarz, voller Abfall und Abwasser aus Gerbereien und Färbereien, an den Ufern die Hütten der Ärmsten.“
„Engels war nicht der Einzige, den Manchester schockiert hat. Schon 1835 besuchte der französische Denker Alexis de Tocqueville die Stadt und schrieb: ‚Aus dieser dreckigen Kloake fließt pures Gold.‘“
„Der Satz bringt auf den Punkt, worum es geht: Der enorme Reichtum Englands und das Elend an diesem Fluss hängen zusammen. Das eine entsteht durch das andere. Genau diesen Zusammenhang will Engels erklären.“` },
  { clip: 'c16', sp: 'A', chap: I, place: 'PLAKATWAND · ANCOATS', time: '1810 – 1842', sub: 'Die Arbeiter nehmen es nicht einfach hin.', quest: Q0,
    stats: [['1810', 'Großer Spinnerstreik'], ['1819', 'Peterloo: Kavallerie reitet in 60.000 Menschen – mindestens 15 Tote'], ['1838', 'People’s Charter: Wahlrecht für alle Männer'], ['1842', 'Generalstreik: über 50.000 im Ausstand']], side: 'L',
    src: 'Zahlen: Schätzungen der Zeitgenossen und der Forschung, Angaben schwanken.',
    notes: `[SPRECHER A]
„Die Arbeiter haben das nicht einfach hingenommen. Die Wände der Stadt erzählen eine lange Kette von Protesten.“
„1810 streikten die Baumwollspinner. 1819 versammelten sich auf dem St. Peter’s Field in Manchester rund 60.000 Menschen friedlich, um für das Wahlrecht zu demonstrieren. Die Behörden ließen Kavallerie mit gezogenen Säbeln hineinreiten. Mindestens 15 Menschen starben. In Anspielung auf die Schlacht von Waterloo nannte man das ‚Peterloo‘.“
„1838 entstand die Bewegung der Chartisten mit ihrer ‚People’s Charter‘ – sie forderten unter anderem das Wahlrecht für alle Männer.“
„Und 1842, genau in dem Jahr, als Engels ankommt, legt ein Generalstreik große Teile Nordenglands lahm, mit über 50.000 Streikenden. Engels kommt mitten in eine Stadt, die brodelt.“` },
  { clip: 'c17', sp: 'A', chap: I + ' · ZWISCHENURTEIL', place: 'ENGELS’ ARBEITSZIMMER', time: '1844', sub: 'Was wir in Manchester sehen, passt zu Prophezeiung I.',
    cards: true, quest: Q1, stamp: [0, 'SICHTBAR'],
    notes: `[SPRECHER A]
„Unser erstes Zwischenurteil. Prophezeiung eins lautete: Die Gesellschaft spaltet sich in zwei feindliche Lager.“
(Klick – Stempel) „Für das Manchester von 1842 müssen wir sagen: sichtbar. Zwei Städte in einer, zwei Welten, die sich kaum berühren – und Arbeiter, die sich organisieren und streiken.“
„Aber Achtung: Das ist nur ein Zwischenstand. Ob die Spaltung auf Dauer so scharf bleibt, klären wir im Finale.“
„Und damit übergebe ich an den zweiten Teil – zu dem Mann, der das alles aufgeschrieben hat.“` },
  // ------------------------------------------------------------------ Teil II
  { clip: 'c18', sp: 'B', chap: II, place: 'ENGELS’ ARBEITSZIMMER · FENSTER', time: '1844', sub: 'Tagsüber Kaufmann. Nachts schreibt er auf, was er gesehen hat.', quest: Q1,
    big: { t: 'II · DER BEOBACHTER', s: 'Wie ein Fabrikantensohn zum Begründer des Kommunismus wurde' }, title: true,
    notes: `[SPRECHER B]
„Danke. Ich übernehme Teil zwei: der Beobachter. Wir stehen in Engels’ Zimmer und schauen hinaus auf die Stadt, die er beschreibt. Wer war dieser junge Mann aus Barmen – und wie wird aus einem Kaufmann ein Revolutionär?“` },
  { clip: 'c19', sp: 'B', chap: II, place: 'ENGELS’ ARBEITSZIMMER', time: '1820 – 1842', sub: 'Briefe aus Barmen, Bremen, Berlin. Ein Rebell aus gutem Hause.', quest: Q1,
    stats: [['1820', 'BARMEN – Sohn eines frommen Textilfabrikanten'], ['1838', 'BREMEN – Kaufmannslehre, heimlich kritische Artikel'], ['1841', 'BERLIN – Militärdienst, Kreis der „Junghegelianer“'], ['1842', 'MANCHESTER – Kontor von Ermen & Engels, 21 Monate']], side: 'L',
    notes: `[SPRECHER B]
„Engels wird 1820 in Barmen geboren, heute Wuppertal. Sein Vater besitzt Textilfabriken und ist streng pietistisch – sehr fromm, sehr konservativ.“
„Mit 17 muss Friedrich die Schule abbrechen und eine Kaufmannslehre in Bremen machen. Dort schreibt er unter falschem Namen kritische Artikel, zum Beispiel über das Elend der Arbeiter im Wuppertal.“
„1841 leistet er seinen Militärdienst in Berlin, hört Vorlesungen und gerät in einen Kreis radikaler junger Philosophen, die ‚Junghegelianer‘. 1842 trifft er in Köln Moses Hess, einen der ersten deutschen Kommunisten.“
„Im November 1842 kommt er nach Manchester. Und er führt ein Doppelleben: Tagsüber sitzt er im Kontor. Abends zieht er mit Mary Burns durch die Arbeiterviertel – einer irischen Fabrikarbeiterin, die seine Lebensgefährtin wird und ihm Orte zeigt, in die sich ein feiner Herr allein nie getraut hätte. Ohne sie wäre Engels’ Buch kaum möglich gewesen.“` },
  { clip: 'c20', sp: 'B', chap: II, place: 'ENGELS’ ARBEITSZIMMER', time: 'LEIPZIG 1845', sub: '21 Monate. Ein Buch.', quest: Q1,
    stats: [['1845', 'erscheint „Die Lage der arbeitenden Klasse in England“ – Engels ist 24.'], ['ca. 300', 'Seiten: Straßen, Wohnungen, Löhne, Krankheiten, Todesraten.'], ['2', 'Quellen: eigene Anschauung und offizielle Berichte.']], side: 'R',
    notes: `[SPRECHER B]
„Aus seinen 21 Monaten in Manchester macht Engels ein Buch: ‚Die Lage der arbeitenden Klasse in England‘. Untertitel: ‚Nach eigner Anschauung und authentischen Quellen‘. Es erscheint 1845 in Leipzig. Engels ist gerade 24.“
„Rund 300 Seiten lang beschreibt er Straße für Straße, wie Arbeiter wohnen, was sie verdienen, was sie essen, woran sie erkranken und wie früh sie sterben.“
„Neu war die Methode: Engels kombiniert das, was er selbst gesehen hat, mit Parlamentsberichten, Statistiken von Ärzten und Zeitungsartikeln – sogar aus der bürgerlichen Presse, damit ihm niemand Übertreibung vorwerfen kann. Eine der ersten großen Sozialreportagen.“` },
  { clip: 'c21', sp: 'B', chap: II, place: 'KELLERWOHNUNG · ANCOATS', time: '1845', sub: 'Niemand hat hier jemanden getötet. Und doch sterben sie.', quest: Q1,
    big: { t: 'SOZIALER MORD', s: 'Wenn eine Gesellschaft Menschen in Verhältnisse bringt, in denen sie vorzeitig sterben müssen, ist das für Engels Mord – nur versteckter.' },
    src: 'Sinngemäß nach F. Engels, Die Lage der arbeitenden Klasse in England, 1845.',
    notes: `[SPRECHER B]
„Engels beschreibt nicht nur – er klagt an. Er benutzt dafür einen sehr harten Begriff: sozialer Mord.“
„Seine Argumentation: Wenn ein Mensch einen anderen tötet, nennen wir das Mord. Wenn aber eine Gesellschaft Tausende Menschen in Wohnungen, Fabriken und Löhne zwingt, unter denen sie zwangsläufig früh sterben – und alle wissen das –, dann ist das für Engels genauso Mord. Nur versteckter, weil kein Einzelner das Messer führt, und weil niemand dafür vor Gericht kommt.“
„Hier wird aus Beobachtung Politik: Für Engels ist das Elend kein Unglück und kein persönliches Versagen der Armen. Es ist eine Folge des Systems.“` },
  { clip: 'c22', sp: 'B', chap: II, place: 'ENGELS’ ARBEITSZIMMER', time: '1845', sub: 'Ein Stein stößt den nächsten an.', quest: Q1,
    stats: [['01', 'KONKURRENZ – jeder muss billiger produzieren.'], ['02', 'NIEDRIGE LÖHNE – gespart wird am Arbeiter.'], ['03', 'ELEND – der Lohn reicht kaum zum Leben.'], ['04', 'BEWUSSTSEIN – „Wir sitzen alle im selben Boot.“'], ['05', 'REVOLUTION – die Arbeiter stürzen das System.']], side: 'L', compact: true,
    notes: `[SPRECHER B]
„Wie erklärt Engels das Elend? Man kann seine Argumentation als Kette lesen – wie Dominosteine.“
„Erstens: Konkurrenz. Jeder Fabrikant muss billiger sein als die anderen, sonst geht er pleite. Zweitens: niedrige Löhne. Am leichtesten spart man an den Arbeitern – und weil es immer genug Arbeitslose gibt, finden sich immer Leute, die für noch weniger arbeiten.“
„Drittens: Elend. Die Löhne reichen gerade zum Überleben, in Krisen nicht einmal dafür. Viertens – der optimistische Teil: Bewusstsein. In der Fabrik stehen Hunderte Arbeiter zusammen, sie merken, dass sie dieselben Interessen haben, gründen Gewerkschaften und streiken.“
„Fünftens: Revolution. Am Ende, so Engels, stürzen die Arbeiter das System. Diese Kette ist der Kern dessen, was Engels und Marx drei Jahre später im Kommunistischen Manifest zuspitzen.“` },
  { clip: 'c23', sp: 'B', chap: II, place: 'CAFÉ DE LA RÉGENCE · PARIS', time: '28. AUGUST 1844', sub: 'Dein Gegenüber zieht den Springer. Er heißt Karl Marx.', quest: Q1,
    stats: [['10', 'Tage reden sie ununterbrochen.'], ['40', 'Jahre Zusammenarbeit.'], ['2.500+', 'Briefe zwischen den beiden.']], side: 'R',
    notes: `[SPRECHER B]
„Auf der Rückreise aus England macht Engels im Sommer 1844 Station in Paris. Am 28. August trifft er im Café de la Régence – einem berühmten Schachcafé – Karl Marx. Die beiden kannten sich flüchtig aus Köln; damals war das Treffen eher kühl.“
„Diesmal reden sie zehn Tage lang und merken: Sie sind sich in fast allem einig. Marx ist der Philosoph und Theoretiker, Engels bringt die Erfahrung aus der echten Industriewelt mit.“
„Daraus wird eine Zusammenarbeit von rund 40 Jahren, bis zu Marx’ Tod 1883. Sie schreiben sich über 2.500 Briefe – über Politik, Wirtschaft, Krankheiten, Geldsorgen und Klatsch.“` },
  { clip: 'c24', sp: 'B', chap: II, place: '46 LIVERPOOL STREET · LONDON', time: 'FEBRUAR 1848', sub: 'Ein dünnes Heft, 23 Seiten. Frisch aus der Presse.', quest: Q1,
    quote: { t: '„Ein Gespenst geht um in Europa – das Gespenst des Kommunismus.“', a: 'MANIFEST DER KOMMUNISTISCHEN PARTEI, 1848' }, side: 'L',
    notes: `[SPRECHER B]
„Februar 1848, eine kleine Druckerei in London. Hier entsteht ein dünnes Heft, nur 23 Seiten: das ‚Manifest der Kommunistischen Partei‘. Geschrieben im Auftrag des ‚Bundes der Kommunisten‘. Formuliert hat es vor allem Marx, aber auf Grundlage von Engels’ Entwürfen.“
„Der berühmte erste Satz: ‚Ein Gespenst geht um in Europa – das Gespenst des Kommunismus.‘ Die Mächtigen fürchten diese Idee, also wollen Marx und Engels sie offen aussprechen.“
„Der Kerngedanke: ‚Die Geschichte aller bisherigen Gesellschaft ist die Geschichte von Klassenkämpfen.‘ Und der Schluss ist ein Aufruf: ‚Proletarier aller Länder, vereinigt euch!‘“` },
  { clip: 'c25', sp: 'B', chap: II, place: 'DRUCKEREI · LONDON', time: '1848', sub: 'Die Idee in vier Gedanken.', quest: Q1,
    stats: [['1 · KLASSEN', 'Wer Fabriken besitzt, hat Macht. Wer nur seine Arbeitskraft hat, muss sie verkaufen.'], ['2 · AUSBEUTUNG', 'Arbeiter schaffen mehr Wert, als sie Lohn bekommen. Den Rest behält der Besitzer.'], ['3 · KRISEN', 'Alle produzieren möglichst viel und billig – Überproduktion und Krisen kehren wieder.'], ['4 · DAS ZIEL', 'Fabriken, Boden, Maschinen gehören allen. Eine Gesellschaft ohne Klassen.']], side: 'L', compact: true,
    src: 'Vereinfacht; den Begriff „Mehrwert“ arbeitet Marx später im „Kapital“ (Bd. 1, 1867) aus.',
    notes: `[SPRECHER B]
„Was ist nun die kommunistische Idee? Vereinfacht in vier Gedanken.“
„Erstens: Klassen. Die Gesellschaft teilt sich in die, denen die Produktionsmittel gehören – Fabriken, Maschinen, Boden –, und die, die nur ihre Arbeitskraft besitzen und sie verkaufen müssen.“
„Zweitens: Ausbeutung. Ein Arbeiter schafft an einem Tag mehr Wert, als er an Lohn bekommt. Den Unterschied behält der Besitzer. Marx nennt das später den ‚Mehrwert‘.“
„Drittens: Krisen. Weil jeder Unternehmer möglichst viel produziert, die Arbeiter aber wenig verdienen, wird mehr hergestellt, als gekauft werden kann. Das System ist nicht stabil.“
„Viertens: das Ziel. Die Produktionsmittel sollen der Gemeinschaft gehören, am Ende soll es keine Klassen mehr geben. Was im 20. Jahrhundert in der Sowjetunion oder der DDR daraus gemacht wurde – Diktatur, Planwirtschaft, Unterdrückung –, ist ein eigenes Thema. Wir bleiben bei der ursprünglichen Idee.“` },
  { clip: 'c26', sp: 'B', chap: II, place: 'KENNINGTON COMMON · LONDON', time: '10. APRIL 1848', sub: 'Europa brennt. Hier, im Land der Fabriken, gehen alle friedlich nach Hause.', quest: Q1,
    stats: [['1848', 'Revolutionen in Paris, Wien, Berlin, Mailand, Budapest.'], ['10. April', 'Großkundgebung der Chartisten. Die Regierung vereidigt Tausende Hilfspolizisten.']], side: 'R',
    notes: `[SPRECHER B]
„Und dann scheint die Vorhersage wahr zu werden: 1848 brechen in ganz Europa Revolutionen aus – in Paris, Wien, Berlin, Mailand, Budapest.“
„Nur ausgerechnet in England, dem Land der Fabriken, passiert nichts. Am 10. April 1848 versammeln sich die Chartisten auf dem Kennington Common in London. Die Veranstalter sprechen von Hunderttausenden, die Polizei zählt deutlich weniger. Von dieser Kundgebung stammt übrigens eines der allerersten Fotos einer Menschenmenge überhaupt.“
„Die Regierung hatte Tausende Hilfspolizisten vereidigt. Aber die Menge löste sich friedlich auf, die Petition wurde im Parlament abgelehnt, und die Chartisten verloren danach an Kraft.“
„Engels selbst kämpft 1849 in Baden und der Pfalz bewaffnet für die Revolution in Deutschland. Sie wird niedergeschlagen, Engels flieht ins Exil nach England.“` },
  { clip: 'c27', sp: 'B', chap: II, place: 'KONTOR ERMEN & ENGELS · MANCHESTER', time: '1850 – 1869', sub: 'Der Fabrikant, der den Kommunismus finanzierte.', quest: Q1,
    stats: [['1850', 'zurück in Manchester, wieder bei Ermen & Engels – 20 Jahre lang.'], ['1864', 'Teilhaber der Firma. Er reitet sogar bei der Fuchsjagd mit.'], ['350 £', 'pro Jahr zahlt er Marx ab 1869, damit der schreiben kann.']], side: 'L',
    notes: `[SPRECHER B]
„Jetzt wird es paradox. Nach der gescheiterten Revolution braucht Engels Geld – und Marx, der mit seiner Familie in London in großer Armut lebt, erst recht.“
„1850 kehrt Engels nach Manchester zurück und arbeitet wieder im Familienunternehmen. 20 Jahre lang, obwohl er es hasst – er nennt es ‚hündischen Kommerz‘. 1864 wird er Teilhaber, also selbst Kapitalist, und reitet bei Fuchsjagden mit.“
„1869 verkauft er seinen Anteil und zahlt Marx eine feste Rente von 350 Pfund im Jahr – damals ein gutes bürgerliches Einkommen. Ohne Engels’ Geld hätte Marx ‚Das Kapital‘ wohl kaum schreiben können. Nach Marx’ Tod 1883 gibt Engels die Bände 2 und 3 heraus. Er stirbt 1895 in London.“` },
  { clip: 'c17', sp: 'B', chap: II + ' · ZWISCHENURTEIL', place: 'ENGELS’ ARBEITSZIMMER', time: '1848', sub: 'Revolution überall in Europa – nur nicht im Land der Fabriken.',
    cards: true, quest: Q2, stamp: [2, 'AUSGEBLIEBEN'],
    notes: `[SPRECHER B]
„Zweites Zwischenurteil – Prophezeiung drei: Die Revolution kommt, und zwar zuerst in England.“
(Klick – Stempel) „Das Urteil ist klar: ausgeblieben. 1848 gibt es Revolutionen in Frankreich, Deutschland, Österreich und Italien – aber nicht im am stärksten industrialisierten Land der Welt. Und auch später nie.“
„Die spannende Frage ist: Warum eigentlich nicht? Dafür müssen wir uns ansehen, wie das System reagiert hat. Und damit übergebe ich an den dritten Teil.“` },
  // ------------------------------------------------------------------ Teil III
  { clip: 'c29', sp: 'C', chap: III, place: 'GUSSSTAHLFABRIK KRUPP · ESSEN', time: 'UM 1870', sub: 'Die Birne kippt. Flüssiger Stahl.', quest: Q2,
    big: { t: 'III · DIE ANTWORT DES SYSTEMS', s: 'Der Kapitalismus zerbricht nicht – er verändert sich' }, title: true,
    notes: `[SPRECHER C]
„Danke. Ich übernehme Teil drei: die Antwort des Systems. Wir wechseln von England nach Deutschland – hier kommt die Industrialisierung später, aber mit voller Wucht. Ihr steht gerade in der Gussstahlfabrik von Krupp in Essen, vor einem Bessemer-Konverter.“
„Unsere Leitfrage für diesen Teil: Warum ist der Kapitalismus nicht zusammengebrochen, wie Engels erwartet hat? Die kurze Antwort: Er hat sich verändert – durch Krisen, durch Unternehmer und durch den Staat.“` },
  { clip: 'c30', sp: 'C', chap: III, place: 'KONTOR · HAMBURG', time: 'NOVEMBER 1857', sub: 'Zeitungen aus New York, Hamburg, London. Überall dieselbe Nachricht.', quest: Q2,
    stats: [['AUG 1857', 'NEW YORK – die Ohio Life Insurance and Trust Company bricht zusammen.'], ['NOV 1857', 'HAMBURG – Kredite platzen, Handelshäuser gehen pleite.'], ['DEZ 1857', 'Ein Silberzug aus Wien bringt 10 Millionen Mark Banco.']], side: 'L',
    src: 'Nach GEO Epoche „Beben in der Hansestadt“.',
    notes: `[SPRECHER C]
„Zuerst die Krisen. 1857 erlebt die Welt etwas Neues: eine Wirtschaftskrise, die sich über Kontinente ausbreitet.“
„Im August 1857 bricht in New York die Ohio Life Insurance and Trust Company zusammen. Panik an der Börse, Firmen gehen reihenweise pleite. Über die Handelsbeziehungen springt die Krise nach Europa, besonders nach Hamburg, wo Kaufleute stark auf Kredit gehandelt haben. Im November brechen dort Dutzende Handelshäuser zusammen.“
„Die Rettung kommt aus Wien: Im Dezember fährt ein Sonderzug mit Silber im Wert von 10 Millionen Mark Banco nach Hamburg – der berühmte Silberzug.“
„Engels hat sich über diese Krise gefreut – er schreibt an Marx, sie tue ihm so gut wie ein Bad im Meer. Er hoffte auf die Revolution. Sie kam wieder nicht. Aber eines stimmte: Krisen gehörten von nun an zum System – und sie wurden global.“` },
  { clip: 'c31', sp: 'C', chap: III, place: 'KESSELHAUS EINER FABRIK', time: '1865', sub: 'Der Zeiger steht im roten Bereich. Das Ventil klemmt.', quest: Q2,
    stats: [['107', 'Dampfkesselexplosionen in Preußen zwischen 1857 und 1869.'], ['1866', 'Nach einer Explosion in Mannheim gründen Unternehmer einen Prüfverein. Daraus wird der TÜV.']], side: 'R',
    src: 'Nach GEO Epoche „Technik außer Kontrolle“.',
    notes: `[SPRECHER C] – Achtung: Das Video endet mit einer lauten Explosion. Erst danach sprechen.
„Was ihr gerade erlebt habt, passierte im 19. Jahrhundert ständig. Dampfkessel standen unter enormem Druck – und explodierten immer wieder. 107 Explosionen allein in Preußen zwischen 1857 und 1869, oft mit vielen Toten.“
„1865 explodiert in einer Brauerei in Mannheim ein Dampfkessel. Daraufhin gründen badische Unternehmer im Januar 1866 eine Gesellschaft zur Überwachung und Versicherung von Dampfkesseln. Unabhängige Fachleute prüfen jetzt regelmäßig.“
„Aus diesen Dampfkessel-Überwachungsvereinen wird später der TÜV – den kennt ihr von jeder Auto-Hauptuntersuchung. Die Industriegesellschaft beginnt, ihre eigenen Gefahren zu regulieren. Nicht durch Revolution, sondern durch Regeln.“` },
  { clip: 'c32', sp: 'C', chap: III, place: 'GUSSSTAHLFABRIK KRUPP · ESSEN', time: '1855 – 1914', sub: 'Jede glühende Säule: die Belegschaft eines Jahres.', quest: Q2,
    stats: [['704', 'Beschäftigte 1855'], ['ca. 12.000', 'Beschäftigte 1873'], ['ca. 70.000', 'Beschäftigte 1914']], side: 'L',
    src: 'Zahlen nach GEO Epoche „Das Prinzip Krupp“ (1873 und 1914 gerundet).',
    notes: `[SPRECHER C]
„Jetzt zu den Unternehmern – und zu einem der berühmtesten: Alfred Krupp aus Essen. Die Firma wurde 1811 von seinem Vater gegründet. Als der Vater 1826 stirbt, ist sie fast pleite, und Alfred, 14 Jahre alt, übernimmt.“
„Jede Säule hier steht für die Zahl der Beschäftigten: 1855 gerade einmal 704, 1868 schon 4.229, 1873 rund 12.000, 1900 über 27.000 – und 1914 fast 70.000.“
„Groß gemacht haben Krupp nahtlose Radreifen für Eisenbahnen – daher die drei Ringe im Firmenzeichen – und Kanonen. Krupp wird zur Waffenschmiede des Reiches. Aber auch Krupp gerät in Krisen: Nach dem Börsenkrach von 1873 muss ihn ein Bankenkonsortium mit 30 Millionen Mark retten.“` },
  { clip: 'c33', sp: 'C', chap: III, place: 'KOLONIE CRONENBERG · ESSEN', time: 'UM 1890', sub: 'Gärten, Konsum, Schule. Und am Brett: die Hausordnung.', quest: Q2,
    stats: [['KRUPP GIBT', 'Werkswohnungen, Krankenkasse, Rente, Konsumläden, Schulen, Krankenhaus.'], ['KRUPP VERLANGT', 'Treue zur Firma. Keine Gewerkschaft. Wer streikt, fliegt – samt Wohnung.'], ['80 %', 'der Bewohner von Krupp-Siedlungen wählen 1893 nationalliberal.']], side: 'R',
    src: 'Zahlen nach GEO Epoche.',
    notes: `[SPRECHER C]
„Wir gehen durch eine Krupp-Arbeiterkolonie. Krupp hatte eine eigene Antwort auf die soziale Frage. Man nennt sie Paternalismus – der Unternehmer als strenger Vater.“
„Krupp gab seinen Arbeitern sehr viel: Werkswohnungen in eigenen Siedlungen, eine Betriebskrankenkasse, Renten, günstige Konsumläden, Schulen, ein Krankenhaus. Für die Zeit außergewöhnlich.“
„Aber er verlangte etwas dafür: absolute Treue. Im ‚Generalregulativ‘ von 1872 legte er Regeln für seine Arbeiter fest. Gewerkschaften und sozialdemokratische Politik waren unerwünscht. Wer streikte, verlor die Arbeit – und die Werkswohnung.“
„Und es hat funktioniert: 1893 wählten über 80 Prozent der Bewohner der Krupp-Siedlungen nationalliberal – also nicht die Arbeiterpartei.“` },
  { clip: 'c44', sp: 'C', chap: III, place: 'VILLA HÜGEL · ESSEN', time: '1873', sub: 'Von hier oben sieht man den Rauch der eigenen Fabrik nur noch von Weitem.', quest: Q2,
    stats: [['269', 'Räume hat das Wohnhaus der Familie Krupp.'], ['1870–73', 'erbaut, hoch über dem Ruhrtal.']], side: 'L',
    notes: `[SPRECHER C]
„Und während die Arbeiter in Werkswohnungen lebten, baute sich Alfred Krupp die Villa Hügel: 269 Räume, hoch über dem Ruhrtal – weit weg vom Rauch der eigenen Fabrik.“
„Stellt euch vor, ihr steht auf dieser Terrasse. Fürsorge und Macht liegen hier eng beieinander: Der gleiche Mann, der Krankenkassen und Wohnungen baut, entscheidet allein über Tausende Leben. Alfred Krupp stirbt 1887.“` },
  { clip: 'c34', sp: 'C', chap: III, place: 'REICHSKANZLEI · BERLIN', time: '1878 – 1889', sub: 'Erst das Verbot. Dann die Versicherung. Beides mit demselben Siegel.', quest: Q2,
    stats: [['PEITSCHE', '1878–1890 Sozialistengesetz: sozialdemokratische Vereine, Zeitungen, Versammlungen verboten.'], ['ZUCKERBROT', '1883 Kranken-, 1884 Unfall-, 1889 Invaliditäts- und Altersversicherung.'], ['1890', 'Die SPD wird trotzdem stärkste Partei nach Stimmen.']], side: 'R',
    src: 'Sozialgesetzgebung des Deutschen Reiches 1883–1889; Sozialistengesetz 1878–1890.',
    notes: `[SPRECHER C]
„Die dritte Antwort kommt vom Staat. Reichskanzler Otto von Bismarck fürchtete die wachsende Sozialdemokratie – die Partei, die sich auf Marx und Engels berief.“
„Seine erste Reaktion war die Peitsche: das Sozialistengesetz von 1878. Sozialdemokratische Vereine, Zeitungen und Versammlungen wurden verboten. Das Gesetz galt bis 1890.“
„Gleichzeitig das Zuckerbrot: die erste staatliche Sozialversicherung der Welt – 1883 die Krankenversicherung, 1884 die Unfallversicherung und 1889 die Invaliditäts- und Altersversicherung. Bismarck sagte offen, er wolle die Arbeiter damit an den Staat binden.“
„Das Ergebnis ist doppelt: Die Arbeiter bekamen echte Sicherheit – die Grundlage unseres heutigen Sozialstaats. Aber die SPD wuchs trotzdem und wurde 1890 nach Stimmen stärkste Partei – allerdings immer mehr über Wahlen und Reformen, nicht über die Barrikade.“` },
  { clip: 'c35', sp: 'C', chap: III, place: 'BROAD STREET · LONDON', time: '1854', sub: 'Die Cholera unterscheidet nicht zwischen Arm und Reich. Also baut die Stadt Kanäle.', quest: Q2,
    stats: [['1833', 'Fabrikarbeit unter 9 Jahren verboten. Erstmals Fabrikinspektoren.'], ['1844', 'Kinder unter 13: höchstens 6½ Stunden am Tag.'], ['1847', 'Zehnstundengesetz für Frauen und Jugendliche.']], side: 'L',
    src: 'Factory Acts 1833, 1844, 1847. Cholera-Epidemien in England 1831/32, 1848/49, 1853/54, 1866.',
    notes: `[SPRECHER C]
„Und England? Auch hier lenkt der Staat ein – Schritt für Schritt. Der Factory Act von 1833 verbietet Fabrikarbeit für Kinder unter neun Jahren, und es gibt erstmals Fabrikinspektoren, die das kontrollieren. 1844 werden Kinder unter 13 auf sechseinhalb Stunden begrenzt, 1847 kommt das Zehnstundengesetz für Frauen und Jugendliche.“
„Wir stehen an einer Wasserpumpe in der Broad Street in London. Hier wurde 1854 nachgewiesen, dass die Cholera über verschmutztes Trinkwasser übertragen wird. Cholera macht keinen Unterschied zwischen Arm und Reich. Engels selbst schreibt später, gerade die Angst vor Seuchen habe die Bürger dazu gebracht, Abwasserkanäle und Wasserleitungen zu bauen.“` },
  { clip: 'c36', sp: 'C', chap: III, place: 'DEUTSCHES REICH', time: '1871 – 1913', sub: 'Und die Löhne? Die Stapel wachsen.', quest: Q2,
    stats: [['× 2', 'Reallöhne 1871–1913: fast verdoppelt.'], ['+300 %', 'Deutsche Exporte 1872–1913.'], ['× 75', 'Essen: 1803 rund 3.500 Einwohner – 1910 rund 75-mal so viele.']], side: 'R',
    src: 'Nach Schulbuch „Fortschritt und Krise: Die moderne Industriegesellschaft 1880–1930“.',
    notes: `[SPRECHER C]
„Und jetzt die entscheidende Zahl für Prophezeiung zwei – werden die Arbeiter immer ärmer?“
„Die Reallöhne – also das, was man sich vom Lohn tatsächlich kaufen kann – haben sich in Deutschland zwischen 1871 und 1913 fast verdoppelt. Das Leben blieb hart, die Arbeitstage lang. Aber der Trend ging nach oben.“
„Dahinter steht ein gewaltiges Wachstum: Die deutschen Exporte stiegen um mehr als 300 Prozent. Neue Industrien wie Chemie und Elektrotechnik entstanden. Und Städte wie Essen explodierten wie früher Manchester: 1803 rund 3.500 Menschen, 1910 rund 75-mal so viele.“` },
  { clip: 'c17', sp: 'C', chap: III + ' · ZWISCHENURTEIL', place: 'ENGELS’ ARBEITSZIMMER', time: '1913', sub: 'Reformen, Sozialversicherung, steigende Löhne – zumindest in Europa.',
    cards: true, quest: Q3, stamp: [1, 'WIDERLEGT'],
    notes: `[SPRECHER C]
„Drittes Zwischenurteil: Prophezeiung zwei – die Arbeiter werden immer ärmer.“
(Klick – Stempel) „Für Europa bis 1913 ist sie widerlegt. Die Löhne stiegen, Kinderarbeit wurde zurückgedrängt, es gab Krankenversicherung und Rente.“
„Engels selbst hat das im Alter teilweise zugegeben: Im Vorwort zur Neuauflage seines Buches 1892 schreibt er, viele der schlimmsten Zustände von 1844 seien inzwischen beseitigt.“
„Damit haben wir alle drei Prophezeiungen einmal geprüft. Jetzt kommt das Finale – und das machen wir wieder zu dritt.“` },
  // ------------------------------------------------------------------ Finale
  { clip: 'c17', sp: 'A/B/C', chap: FIN, place: 'ENGELS’ ARBEITSZIMMER', time: 'HEUTE', sub: 'Mit dem Blick bis heute fällt das Urteil anders aus.',
    cards: true, quest: Q4, stamp: [-1, ''],
    notes: `[SPRECHER A]
„Wir fällen jetzt das endgültige Urteil – mit dem Wissen von heute.“
(Klick – Stempel) „Prophezeiung eins, die Spaltung in zwei Lager: teilweise. Die Gegensätze zwischen Arm und Reich gibt es bis heute. Aber statt nur zwei Klassen entstand eine breite Mittelschicht – Angestellte, Beamte, Facharbeiter.“
[SPRECHER B]
(Klick – Stempel) „Prophezeiung zwei, die Verelendung: in Europa widerlegt. Die Löhne stiegen, der Sozialstaat entstand. Allerdings sind die harten Arbeitsbedingungen nicht verschwunden. Sie sind teilweise nur gewandert.“
[SPRECHER C]
(Klick – Stempel) „Prophezeiung drei, die Revolution in England: Sie kam nie. Die erste Revolution, die sich auf Marx und Engels berief, fand 1917 statt – ausgerechnet in Russland, einem Agrarland mit wenig Industrie. Also woanders, und mit Folgen, die Engels sich nicht vorgestellt hat: einer Diktatur.“` },
  { clip: 'c39', sp: 'A', chap: FIN, place: 'ÜBER MANCHESTER', time: 'HEUTE', sub: 'Seine Diagnose war richtig. Seine Prognose hat die Welt selbst verhindert.', quest: Q4,
    big: { t: 'ER LAG FALSCH –', s: 'auch weil man ihn ernst genommen hat.' }, title: true,
    notes: `[SPRECHER A]
„Zurück zu unserer Kernfrage: Engels sagte die Revolution voraus, sie kam nie. Hatte er trotzdem recht?“
„Unsere Antwort: Er lag mit der Vorhersage falsch – aber auch deshalb, weil man ihn ernst genommen hat.“
„Bismarck hat die Sozialversicherung ausdrücklich eingeführt, um der Sozialdemokratie zu schaden. Unternehmer wie Krupp haben Wohnungen und Kassen gebaut, damit ihre Arbeiter keine Revolutionäre werden. Die Arbeiterbewegung selbst hat Gewerkschaften gegründet, Streiks geführt und das Wahlrecht erkämpft.“
„Seine Diagnose – dass der Kapitalismus ohne Regeln Menschen zerstört – war richtig. Seine Prognose, dass das System daran zerbricht, hat die Welt selbst verhindert. Wie eine Warnung, die nur deshalb nicht eintrifft, weil alle sie gehört haben.“` },
  { clip: 'c40', sp: 'B', chap: 'FINALE · DIE SCHLOTE HEUTE', place: 'RANA PLAZA · SAVAR, BANGLADESCH', time: '24. APRIL 2013 · MORGENS', sub: 'Gestern waren Risse in den Wänden. Heute sollst du trotzdem nähen.', quest: Q4,
    stats: [['8', 'Stockwerke. Textilfabriken, die für Marken in Europa nähen.'], ['1.134', 'Tote. Über 2.000 Verletzte.']], side: 'L',
    src: 'Internationale Arbeitsorganisation (ILO): The Rana Plaza Accident and its aftermath.',
    notes: `[SPRECHER B] – Das Video zeigt den Einsturz. Kurz wirken lassen.
„Und heute? Ist das alles Geschichte?“
„Am 24. April 2013 stürzt in Savar bei Dhaka in Bangladesch das Gebäude Rana Plaza ein. Am Vortag waren Risse in den Wänden entdeckt worden. Trotzdem wurden die Näherinnen und Näher zur Arbeit geschickt.“
„1.134 Menschen sterben, über 2.000 werden verletzt. In dem Gebäude saßen Textilfabriken, die für bekannte Modemarken auch in Europa produzierten.“
„Baumwolle, Textilfabriken, extreme Arbeitszeiten, niedrige Löhne, Einsturzgefahr – das klingt erschreckend nach Manchester 1842. Die Schlote stehen heute nur woanders. Als Reaktion wurden Sicherheitsabkommen geschlossen, und in Deutschland gilt seit 2023 das Lieferkettengesetz – wieder eine Antwort des Systems.“` },
  { clip: 'c41', sp: 'C', chap: 'FINALE · DIE SCHLOTE HEUTE', place: 'VOR DEM KULTURZENTRUM HOME · MANCHESTER', time: 'HEUTE', sub: 'Engels ist zurück in Manchester.', quest: Q4,
    stats: [['2017', 'Eine Engels-Statue aus der Sowjetzeit wird aus der Ukraine nach Manchester gebracht.'], ['?', 'Ein Denkmal für einen Kommunisten in einer kapitalistischen Stadt – darüber wird bis heute gestritten.']], side: 'R',
    notes: `[SPRECHER C]
„Und noch ein letzter Blick nach Manchester. 2017 hat der Künstler Phil Collins eine alte Engels-Statue aus der Sowjetzeit, die in einem ukrainischen Dorf abgebaut worden war, nach Manchester bringen lassen. Seitdem steht sie vor dem Kulturzentrum HOME – ganz in der Nähe der Viertel, die Engels einst beschrieben hat.“
„Natürlich ist das umstritten: Kann man einen Mann ehren, auf dessen Ideen sich später Diktaturen berufen haben? Andere sagen: Er hat als einer der Ersten genau hingeschaut, wo andere weggesehen haben – und genau dafür steht er hier.“` },
  { clip: 'c42', sp: 'A', chap: 'HEUTE', place: 'IRGENDWO', time: 'HEUTE · 05:30', sub: 'Irgendwo auf der Welt läutet jetzt eine Fabrikglocke.', quest: Q4,
    big: { t: '05:30', s: 'Hatte Engels recht? Eure Abstimmung. – Vielen Dank.', max: 115 }, end: true,
    notes: `[SPRECHER A]
„Wir haben mit einer Uhrzeit angefangen. Halb sechs, Manchester, 1842.“
„Auch jetzt, in diesem Moment, läutet irgendwo auf der Welt eine Fabrikglocke. Vielleicht in Bangladesch, vielleicht in Vietnam. Für die Kleidung, die wir tragen – das T-Shirt für 4,99 Euro, dessen Bestellung gerade versandt wurde.“
„Deshalb zum Schluss noch einmal die Abstimmung vom Anfang: Wer findet nach diesem Vortrag, dass Engels in einem wichtigen Punkt recht hatte? Hand hoch. … Und wer findet, dass er sich im Wesentlichen geirrt hat? …“
„Vielleicht ist die beste Antwort: Er hatte recht damit, hinzuschauen. Das können wir heute auch. Vielen Dank für eure Aufmerksamkeit – wir freuen uns auf eure Fragen.“` },
];
