// Generator: „Im Schatten der Schlote“ – pptxgenjs + Post-Processing (postprocess.py)
const pptxgen = require('pptxgenjs');
const fs = require('fs');
const path = require('path');
const { applyTheme } = require('/root/.claude/skills/synced/1d8ef6b2-d071-41a6-b727-61011de70b68_a2c0eac5-16d0-43db-98a4-bf5c4f29029a/pptx/scripts/apply_theme.js');

const OUT = process.argv[2] || 'deck_raw.pptx';
const A = f => path.join(__dirname, 'assets', f);
const IMG = f => path.join(__dirname, 'img', f);
const R3 = f => path.join(__dirname, 'out3d', f);
const has = p => fs.existsSync(p);
const SRC = has(path.join(__dirname, 'img', '_src.json')) ? JSON.parse(fs.readFileSync(path.join(__dirname, 'img', '_src.json'), 'utf8')) : {};
const foto = k => SRC[k] === 'foto';

// ---------- Design-System ----------
const F = { D: 'Big Shoulders Display Black', S: 'IM FELL English', M: 'IBM Plex Mono', MB: 'IBM Plex Mono SemiBold' };
const COL = { soot: '15130F', paper: 'E8E1D3', ink: '1E1B17', ash: 'A79E8F', ashD: '5E574E', red: 'C4271C', brick: '8E3B2A', brass: 'B08D57', smoke: '3A3631' };
const THEME = {
  name: 'Ruß und Ziegel', headFontFace: F.D, bodyFontFace: F.M,
  colors: { dk1: COL.soot, lt1: COL.paper, dk2: '2A2622', lt2: 'B9B0A1', accent1: COL.red, accent2: COL.brick, accent3: COL.brass, accent4: '6E6A63', accent5: '4F5B52', accent6: 'D9CBB0', hlink: COL.red, folHlink: COL.brick },
};
const W = 13.333, H = 7.5;

const pres = new pptxgen();
pres.layout = 'LAYOUT_WIDE';
pres.title = 'Im Schatten der Schlote';
pres.subject = 'Friedrich Engels, Manchester und die kommunistische Idee';
pres.author = 'Referat Geschichte';
pres.company = 'Referat Geschichte';
pres.theme = { headFontFace: F.D, bodyFontFace: F.M };
const C = pres.SchemeColor;

const numOpts = (color) => ({ x: 12.35, y: 7.02, w: 0.6, h: 0.25, fontFace: F.M, fontSize: 9, color, align: 'right' });
pres.defineSlideMaster({ title: 'DUNKEL', background: { path: A('bg_soot.jpg') }, slideNumber: numOpts('6E675D') });
pres.defineSlideMaster({ title: 'GLUT', background: { path: A('bg_ember.jpg') }, slideNumber: numOpts('6E675D') });
pres.defineSlideMaster({ title: 'PAPIER', background: { path: A('bg_paper.jpg') }, slideNumber: numOpts('8A8275') });
pres.defineSlideMaster({
  title: 'DUNKEL_TITEL', background: { path: A('bg_soot.jpg') }, slideNumber: numOpts('6E675D'),
  objects: [{ placeholder: { options: { name: 'title', type: 'title', x: 0.6, y: 0.95, w: 9.6, h: 1.1, fontFace: F.D, fontSize: 46, color: COL.paper, valign: 'top', margin: 0, charSpacing: 0.5 }, text: '' } }],
});
pres.defineSlideMaster({
  title: 'PAPIER_TITEL', background: { path: A('bg_paper.jpg') }, slideNumber: numOpts('8A8275'),
  objects: [{ placeholder: { options: { name: 'title', type: 'title', x: 0.6, y: 0.95, w: 9.6, h: 1.1, fontFace: F.D, fontSize: 46, color: COL.ink, valign: 'top', margin: 0, charSpacing: 0.5 }, text: '' } }],
});

// ---------- Helfer ----------
const ANIM = [];          // pro Folie: Liste von Effekten
let S = null, SI = -1, objN = 0;
const TRANS = [];         // Übergang je Folie
function slide(master, section, opts = {}) {
  S = pres.addSlide({ masterName: master, sectionTitle: section });
  SI++; ANIM[SI] = []; TRANS[SI] = opts.trans || { type: 'morph', dur: 1600 };
  return S;
}
function nm(base) { objN++; return `${base}_${objN}`; }
function fx(name, effect = 'fade', o = {}) { ANIM[SI].push({ name, fx: effect, click: !!o.click, delay: o.delay || 0, dur: o.dur || 600 }); }
// Text
function T(text, o) {
  const name = o.name || nm('txt');
  const base = { isTextBox: true, margin: 0, fontFace: F.M, fontSize: 16, color: COL.paper, valign: 'top', objectName: name, paraSpaceAfter: 0 };
  const opts = Object.assign(base, o); delete opts.name; delete opts.anim;
  S.addText(text, opts);
  if (o.anim) fx(name, o.anim.fx || 'fade', o.anim);
  return name;
}
function P(file, o) {
  const name = o.name || nm('bild');
  const opts = Object.assign({ path: file, objectName: name }, o); delete opts.name; delete opts.anim;
  if (!has(file)) { console.warn('FEHLT', file); return name; }
  S.addImage(opts);
  if (o.anim) fx(name, o.anim.fx || 'fade', o.anim);
  return name;
}
function R(shape, o) {
  const name = o.name || nm('form');
  const opts = Object.assign({ objectName: name }, o); delete opts.name; delete opts.anim;
  S.addShape(shape, opts);
  if (o.anim) fx(name, o.anim.fx || 'fade', o.anim);
  return name;
}
// wiederkehrende Elemente (Morph-Anker)
function jahr(y, dark = true) { T(String(y), { name: '!!jahr', x: 10.4, y: 0.38, w: 2.33, h: 0.4, fontFace: F.MB, fontSize: 16, color: COL.red, align: 'right', charSpacing: 3 }); }
function teil(label, dark = true) { T(label, { name: '!!teil', x: 0.6, y: 0.42, w: 8, h: 0.3, fontFace: F.M, fontSize: 10, color: dark ? COL.ash : COL.ashD, charSpacing: 4 }); }
function quelle(text, dark = true, y = 6.98) { T(text, { x: 0.6, y, w: 10.8, h: 0.28, fontFace: F.M, fontSize: 8, color: dark ? '6E675D' : '8A8275' }); }
function notes(t) { S.addNotes(t.replace(/\n\s+/g, '\n').trim()); }
// Prophezeiungs-Siegel (wandern per Morph durch den Vortrag)
const PROPH = [
  { k: 'I', t: 'Die Gesellschaft spaltet sich in zwei feindliche Lager.' },
  { k: 'II', t: 'Die Arbeiter werden immer ärmer.' },
  { k: 'III', t: 'Die Revolution kommt – zuerst in England.' },
];
function prophCards(layout, verdicts = [null, null, null], focus = -1, dark = true) {
  // layout: 'row' (groß) | 'mini' (kleine Leiste unten)
  PROPH.forEach((p, i) => {
    let x, y, w, h;
    if (layout === 'row') { w = 3.85; h = 3.3; x = 0.6 + i * (w + 0.29); y = 2.75; }
    else { w = 3.85; h = 1.25; x = 0.6 + i * (w + 0.29); y = 5.55; }
    const dim = focus >= 0 && focus !== i;
    const fill = dark ? (dim ? '1C1A17' : '25221E') : (dim ? 'DDD5C5' : 'D3C9B6');
    R(pres.shapes.RECTANGLE, { name: `!!p${i}_karte`, x, y, w, h, fill: { color: fill }, line: { color: focus === i ? COL.red : (dark ? '3A3631' : 'B9AF9E'), width: focus === i ? 1.5 : 0.75 } });
    T(`PROPHEZEIUNG ${p.k}`, { name: `!!p${i}_kopf`, x: x + 0.3, y: y + 0.25, w: w - 0.6, h: 0.3, fontFace: F.MB, fontSize: 10, color: dim ? COL.ashD : COL.red, charSpacing: 3 });
    T(p.t, { name: `!!p${i}_text`, x: x + 0.3, y: y + (layout === 'row' ? 0.7 : 0.55), w: w - 0.6, h: layout === 'row' ? 1.4 : 0.6, fontFace: F.S, fontSize: layout === 'row' ? 22 : 14, color: dark ? (dim ? COL.ashD : COL.paper) : (dim ? '8A8275' : COL.ink), valign: 'top' });
    const v = verdicts[i];
    if (layout === 'row') {
      const vn = `!!p${i}_urteil`;
      if (v) stamp(v, x + 0.3, y + h - 1.05, vn, focus === i);
      else T('URTEIL: ?', { name: vn, x: x + 0.3, y: y + h - 0.75, w: 2.6, h: 0.4, fontFace: F.MB, fontSize: 13, color: COL.ashD, charSpacing: 3 });
    }
  });
}
function stamp(text, x, y, name, animate) {
  const w = Math.max(2.1, text.length * 0.2 + 0.6);
  S.addText(text, { isTextBox: true, objectName: name, x, y, w, h: 0.7, margin: 0.05, align: 'center', valign: 'middle', fontFace: F.D, fontSize: 24, color: COL.red, charSpacing: 2, rotate: -4, line: { color: COL.red, width: 2.5 }, fill: { color: COL.red, transparency: 92 } });
  if (animate) fx(name, 'stamp', { click: true, dur: 450 });
}
// Strich-Figur (Kind) als native Formen
function kind(x, y, s, color, name, a) {
  R(pres.shapes.OVAL, { name: name + 'k', x: x + s * 0.3, y, w: s * 0.4, h: s * 0.4, fill: { color }, line: { type: 'none' }, anim: a });
  R(pres.shapes.ROUNDED_RECTANGLE, { name: name + 'r', x: x + s * 0.18, y: y + s * 0.45, w: s * 0.64, h: s * 0.85, rectRadius: 0.06, fill: { color }, line: { type: 'none' }, anim: a });
}

// =====================================================================
// AKT 0 – EINSTIEG
// =====================================================================
pres.addSection({ title: 'Einstieg' });

// 1 ── 05:30
slide('DUNKEL', 'Einstieg', { trans: { type: 'fade', dur: 1200 } });
P(R3('bell.png'), { name: '!!glocke', x: 7.2, y: 0.35, w: 6.4, h: 6.4, anim: { fx: 'fade', delay: 600, dur: 2000 } });
T('05:30', { name: '!!uhr', x: 0.6, y: 1.55, w: 7.5, h: 2.9, fontFace: F.D, fontSize: 210, color: COL.paper, charSpacing: 2, anim: { fx: 'fade', delay: 200, dur: 1400 } });
T('Manchester. Ein Dienstagmorgen im November 1842.', { x: 0.65, y: 4.55, w: 7.2, h: 0.5, fontFace: F.S, fontSize: 22, italic: true, color: COL.ash, anim: { fx: 'fade', delay: 300, dur: 1200 } });
T('Die Fabrikglocke läutet.', { x: 0.65, y: 5.35, w: 7.2, h: 0.5, fontFace: F.MB, fontSize: 16, color: COL.red, charSpacing: 3, anim: { fx: 'fade', click: true, dur: 800 } });
notes(`[SPRECHER A] – Licht im Raum möglichst dimmen. Ruhig beginnen, Pause nach jedem Satz.
„Es ist halb sechs am Morgen. Es ist kalt, es ist dunkel, und über der Stadt hängt ein Geruch aus Kohle und nasser Wolle. Wir sind in Manchester, im November 1842.“
(Klick) „Die Fabrikglocke läutet. Wer jetzt nicht am Tor steht, verliert einen Teil seines Tageslohns – oder gleich die Arbeit.“
„Wir möchten euch für ein paar Sekunden mitnehmen in dieses Manchester. Und dafür müsst ihr jemand anderes sein.“`);

// 2 ── Du bist neun
slide('DUNKEL', 'Einstieg');
jahr(1842);
P(IMG('kind.jpg'), { name: 'kindbild', x: 7.05, y: 0, w: 6.28, h: 7.5, anim: { fx: 'fade', dur: 1500 } });
P(A('fade_L_6p2_2p2.png'), { x: 6.2, y: 0, w: 2.2, h: 7.5 });
P(R3('bell.png'), { name: '!!glocke', x: 11.9, y: 5.9, w: 1.2, h: 1.2 });
T('Du bist neun Jahre alt.', { name: '!!uhr', x: 0.6, y: 1.0, w: 6.2, h: 2.1, fontFace: F.D, fontSize: 60, color: COL.paper });
const st2 = [['12–14', 'Stunden am Tag stehst du an der Maschine.'], ['6', 'Tage in der Woche. Sonntags schläfst du.'], ['0', 'Mal warst du in einer Schule.']];
st2.forEach(([n, t], i) => {
  const y = 3.45 + i * 1.08;
  T(n, { x: 0.6, y, w: 1.9, h: 0.9, fontFace: F.D, fontSize: 48, color: COL.red, anim: { fx: 'float', click: i === 0, delay: i ? 250 : 0, dur: 700 } });
  T(t, { x: 2.6, y: y + 0.18, w: 4.3, h: 0.7, fontFace: F.S, fontSize: 20, color: COL.paper, anim: { fx: 'fade', delay: 150, dur: 700 } });
});
quelle(foto('kind') ? 'Bild: Kinderarbeit in einer Spinnerei (Fotografie: Lewis W. Hine, USA, um 1910) – solche Szenen beschreibt Engels schon 1845 für Manchester.' : 'Bild: Garnspulen einer Baumwollspinnerei, 3D-Rendering (eigene Darstellung).', true);
notes(`[SPRECHER A]
„Du bist neun Jahre alt. Du arbeitest in einer Baumwollspinnerei. Du kriechst unter die laufenden Maschinen, knotest gerissene Fäden zusammen und sammelst Baumwollflusen auf.“
(Klick) „Zwölf bis vierzehn Stunden am Tag. Sechs Tage in der Woche. In der Halle ist es heiß und feucht, weil der Baumwollfaden sonst reißt – und die Luft ist voller Staub.“
„Eine Schule hast du nie von innen gesehen. Gesetze, die Kinderarbeit wirklich begrenzen, gibt es in England erst seit 1833 – und kontrolliert wird kaum.“
${foto('kind') ? 'Hinweis zum Bild: Das Foto stammt aus den USA um 1910 – Fotos aus den Fabriken von Manchester um 1842 gibt es praktisch nicht; die Fotografie war gerade erst erfunden.' : 'Hinweis zum Bild: Fotos aus den Fabriken von Manchester um 1842 gibt es praktisch nicht – die Fotografie war gerade erst erfunden. Deshalb zeigen wir die Garnspulen, um die sich der Arbeitstag eines Spinnereikindes drehte.'}`);

// 3 ── Kindersterblichkeit
slide('DUNKEL', 'Einstieg');
jahr(1842);
T('Und du hast Glück: Du lebst noch.', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
const rowLbl = [['ARBEITERVIERTEL', 'Mehr als die Hälfte der Kinder stirbt vor dem 5. Geburtstag.', 11], ['BÜRGERVIERTEL', 'Etwa jedes fünfte Kind stirbt vor dem 5. Geburtstag.', 4]];
rowLbl.forEach(([lab, txt, dead], r) => {
  const y0 = 2.45 + r * 2.25;
  T(lab, { x: 0.6, y: y0, w: 4, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.ash, charSpacing: 3 });
  for (let i = 0; i < 20; i++) {
    const isDead = i >= 20 - dead;
    kind(0.6 + i * 0.6, y0 + 0.45, 0.5, isDead ? COL.red : 'CFC6B5', `k${r}_${i}_`, isDead ? { fx: 'fade', delay: i === 20 - dead ? 0 : 60, dur: 300, click: i === 20 - dead } : null);
    if (isDead) { /* Platzhalter-Silhouette darunter, damit die Lücke sichtbar ist */ }
  }
  T(txt, { x: 0.6, y: y0 + 1.35, w: 11.8, h: 0.4, fontFace: F.S, fontSize: 18, italic: true, color: r === 0 ? COL.paper : COL.ash, anim: { fx: 'fade', delay: 200 } });
});
quelle('Angaben für Manchester um 1840, nach GEO Epoche „Im Schatten der Schlote“ und Engels, „Die Lage der arbeitenden Klasse in England“ (1845). Jede Figur = 5 % der Kinder.', true);
notes(`[SPRECHER A]
„Und du hast Glück – du lebst noch. Denn jedes zweite Kind, das in einem Arbeiterviertel von Manchester geboren wird, erlebt seinen fünften Geburtstag nicht.“
(Klick – die roten Figuren erscheinen) „In den Arbeitervierteln: mehr als die Hälfte. In den Vierteln der Fabrikbesitzer und Kaufleute: etwa jedes fünfte Kind. Gleiche Stadt, gleiche Jahre – aber völlig verschiedene Chancen zu überleben.“
„Ursachen: verseuchtes Wasser, überfüllte Kellerwohnungen, Mangelernährung, Krankheiten wie Typhus und Cholera – und Mütter, die kurz nach der Geburt wieder in die Fabrik müssen.“`);

// 4 ── der Beobachter
slide('DUNKEL', 'Einstieg');
jahr(1842);
P(IMG('engels_jung.jpg'), { name: '!!engels', x: 7.6, y: 0.9, w: 4.6, h: 5.75, anim: { fx: 'fade', dur: 1500 } });
T('Gegenüber steht ein junger Mann im feinen Mantel.', { x: 0.6, y: 1.05, w: 6.6, h: 2.5, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Er ist 22, Sohn eines reichen Fabrikanten – und er schreibt alles auf.', { x: 0.62, y: 3.85, w: 6.2, h: 1.2, fontFace: F.S, fontSize: 24, italic: true, color: COL.ash, anim: { fx: 'fade', click: true, dur: 900 } });
T('FRIEDRICH ENGELS', { x: 0.62, y: 5.35, w: 6, h: 0.4, fontFace: F.MB, fontSize: 14, color: COL.red, charSpacing: 6, anim: { fx: 'wipe', delay: 500, dur: 900 } });
T('* 1820 in Barmen · † 1895 in London', { x: 0.62, y: 5.8, w: 6, h: 0.35, fontFace: F.M, fontSize: 12, color: COL.ash, anim: { fx: 'fade', delay: 200 } });
if (!foto('engels_jung')) T('So sieht er 35 Jahre später aus: Fotografie von 1877.', { x: 7.6, y: 6.72, w: 4.6, h: 0.3, fontFace: F.M, fontSize: 10, color: COL.ash, align: 'right' });
quelle('Bild: Friedrich Engels, Porträt (gemeinfrei, Wikimedia Commons).', true);
notes(`[SPRECHER A]
„Nur ein paar Straßen weiter steht ein junger Mann. Guter Mantel, gute Schuhe, deutscher Akzent. Er ist gerade erst angekommen.“
(Klick) „Er ist 22 Jahre alt, Sohn eines reichen Textilfabrikanten aus Barmen – heute ein Stadtteil von Wuppertal. Sein Vater hat ihn nach Manchester geschickt, damit er in der Baumwollspinnerei Ermen & Engels Kaufmann wird und auf andere Gedanken kommt.“
„Das mit den anderen Gedanken klappt. Nur anders, als der Vater es wollte. Dieser junge Mann heißt Friedrich Engels. Und was er hier sieht, wird er aufschreiben – mit Folgen für das ganze 20. Jahrhundert.“`);

// 5 ── Titel
slide('GLUT', 'Einstieg', { trans: { type: 'morph', dur: 2000 } });
jahr(1842);
P(A('smoke_a.png'), { name: '!!rauch', x: 8.15, y: -0.6, w: 5.6, h: 6.3, anim: { fx: 'float', delay: 900, dur: 2400 } });
P(R3('chimney.png'), { name: '!!schlot', x: 8.5, y: 0.15, w: 4.38, h: 7.5, anim: { fx: 'float', dur: 1600 } });
T('IM SCHATTEN', { name: '!!titel1', x: 0.6, y: 1.55, w: 8.4, h: 1.75, fontFace: F.D, fontSize: 118, color: COL.paper, charSpacing: 1 });
T('DER SCHLOTE', { name: '!!titel2', x: 0.6, y: 3.05, w: 8.4, h: 1.75, fontFace: F.D, fontSize: 118, color: COL.red, charSpacing: 1 });
T('Friedrich Engels, Manchester und die Idee, die das 20. Jahrhundert prägte', { x: 0.65, y: 4.95, w: 7.6, h: 0.9, fontFace: F.S, fontSize: 24, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 600, dur: 1200 } });
T('REFERAT · GESCHICHTE · INDUSTRIALISIERUNG 1780–1914', { x: 0.65, y: 6.25, w: 7.6, h: 0.3, fontFace: F.M, fontSize: 10, color: COL.ash, charSpacing: 4, anim: { fx: 'fade', delay: 300 } });
notes(`[SPRECHER A]
„Unser Thema heißt: Im Schatten der Schlote. Es geht um Friedrich Engels, um Manchester – die erste Industriestadt der Welt – und um eine Idee, die dort entstanden ist und später halbe Kontinente verändert hat: den Kommunismus.“
„Wir sind zu dritt und teilen den Vortrag in drei Teile: Ich zeige euch zuerst die Stadt. Danach geht es um den Mann, der sie beobachtet hat. Und zum Schluss um die Frage, wie die Welt auf seine Ideen reagiert hat.“`);

// 6 ── Kernfrage
slide('DUNKEL', 'Einstieg');
jahr(1845);
T('KERNFRAGE', { x: 0.6, y: 0.95, w: 4, h: 0.35, fontFace: F.MB, fontSize: 12, color: COL.red, charSpacing: 6 });
T('1845 sagt Engels die Revolution voraus.', { x: 0.6, y: 1.6, w: 12.2, h: 1.0, fontFace: F.D, fontSize: 52, color: COL.paper });
T('Sie kommt nie.', { x: 0.6, y: 2.7, w: 12, h: 1.0, fontFace: F.D, fontSize: 52, color: COL.ash, anim: { fx: 'fade', click: true, dur: 900 } });
T('Hatte er trotzdem recht?', { x: 0.6, y: 4.3, w: 12, h: 1.5, fontFace: F.S, fontSize: 64, italic: true, color: COL.red, anim: { fx: 'zoom', click: true, dur: 900 } });
notes(`[SPRECHER A]
„Unsere Kernfrage ist eine Art Paradox. 1845 schreibt Engels in seinem ersten Buch: In England wird es bald eine Revolution geben, einen Krieg der Armen gegen die Reichen.“
(Klick) „Diese Revolution kommt nie. Nicht in England, nicht in Manchester.“
(Klick) „Und trotzdem fragen wir: Hatte er recht? Vielleicht war er mit der Beschreibung richtig und mit der Vorhersage falsch. Vielleicht kam die Revolution gerade deshalb nicht, weil Leute wie er so laut gewarnt haben. Am Ende des Vortrags werden wir diese Frage beantworten – und ihr dürft mitentscheiden.“`);

// 7 ── Drei Prophezeiungen
slide('DUNKEL', 'Einstieg');
jahr(1845);
T('Engels’ drei Prophezeiungen', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Wir prüfen sie im Lauf des Vortrags – eine nach der anderen. Was glaubt ihr: Welche trifft ein?', { x: 0.62, y: 1.85, w: 11.5, h: 0.6, fontFace: F.S, fontSize: 20, italic: true, color: COL.ash });
prophCards('row');
[0, 1, 2].forEach(i => ['karte', 'kopf', 'text', 'urteil'].forEach((p, j) => ANIM[SI].push({ name: `!!p${i}_${p}`, fx: 'float', click: false, delay: j ? 0 : (i ? 220 : 0), dur: 700 })));
T('ABSTIMMUNG PER HANDZEICHEN', { x: 0.6, y: 6.35, w: 6, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.red, charSpacing: 4, anim: { fx: 'fade', click: true } });
notes(`[SPRECHER A]
„Aus Engels’ Buch und dem späteren Kommunistischen Manifest kann man drei große Vorhersagen herauslesen.“
„Erstens: Die Gesellschaft spaltet sich immer schärfer in zwei feindliche Lager – Besitzende und Besitzlose, Bourgeoisie und Proletariat.“
„Zweitens: Die Arbeiter werden immer ärmer – man nennt das die Verelendungstheorie.“
„Drittens: Daraus folgt die Revolution – und zwar zuerst im am weitesten industrialisierten Land, also in England.“
(Klick) „Kurze Abstimmung: Wer glaubt, dass mindestens eine dieser Prophezeiungen eingetroffen ist? Hand hoch. … Und wer glaubt, alle drei sind falsch? … Merkt euch eure Antwort – am Ende stimmen wir noch einmal ab.“
Diese drei Karten begleiten uns durch den Vortrag. Am Ende jedes Teils fällen wir ein Urteil.`);

// 8 ── Fahrplan
slide('DUNKEL', 'Einstieg');
jahr(1845);
T('Drei Teile, ein Urteil', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
const parts = [['I', 'DIE STADT', 'Manchester 1842 – wie Menschen im Schatten der Schlote lebten'], ['II', 'DER BEOBACHTER', 'Engels, Marx und die Geburt der kommunistischen Idee'], ['III', 'DIE ANTWORT DES SYSTEMS', 'Krisen, Krupp, Bismarck – wie sich der Kapitalismus veränderte']];
parts.forEach(([k, t, d], i) => {
  const x = 0.6 + i * 4.14;
  T(k, { x, y: 2.0, w: 3.8, h: 2.2, fontFace: F.S, fontSize: 150, color: i === 0 ? COL.red : '3E3A34', anim: { fx: 'float', delay: i * 250, dur: 800 } });
  T(t, { x, y: 4.3, w: 3.8, h: 0.4, fontFace: F.MB, fontSize: 14, color: COL.paper, charSpacing: 3, anim: { fx: 'fade', delay: 100 } });
  T(d, { x, y: 4.8, w: 3.6, h: 1.0, fontFace: F.S, fontSize: 18, italic: true, color: COL.ash, anim: { fx: 'fade', delay: 100 } });
});
T('FINALE · DAS URTEIL ÜBER DIE DREI PROPHEZEIUNGEN', { x: 0.6, y: 6.3, w: 9, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.red, charSpacing: 4, anim: { fx: 'fade', delay: 300 } });
notes(`[SPRECHER A]
„Der Vortrag hat drei Teile. Ich beginne mit der Stadt: Wie sah Manchester aus, wie haben die Menschen dort gelebt und gearbeitet?“
„Danach übernimmt der zweite Teil: Wer war Engels, was hat er gesehen, und wie wurde aus seinen Beobachtungen zusammen mit Karl Marx die kommunistische Idee?“
„Im dritten Teil schauen wir, wie die Welt darauf reagiert hat – mit Krisen, mit Unternehmern wie Krupp und mit Politikern wie Bismarck.“
„Und im Finale fällen wir gemeinsam das Urteil über die drei Prophezeiungen.“`);

// =====================================================================
// TEIL I – DIE STADT (Sprecher A)
// =====================================================================
pres.addSection({ title: 'I · Die Stadt' });

// 9 ── Trenner
slide('DUNKEL', 'I · Die Stadt');
P(IMG('kersal.jpg'), { name: 'kersal', x: 0, y: 0, w: W, h: H, anim: { fx: 'fade', dur: 1800 } });
P(A('shade_bottom.png'), { x: 0, y: 3.2, w: W, h: 4.3 });
jahr(1842);
T('I', { x: 0.6, y: 3.2, w: 2.0, h: 2.6, fontFace: F.S, fontSize: 190, color: COL.red });
T('DIE STADT', { x: 2.0, y: 4.1, w: 9, h: 1.2, fontFace: F.D, fontSize: 80, color: COL.paper, anim: { fx: 'wipe', delay: 300, dur: 900 } });
T('„Cottonopolis“ – Manchester, die erste Industriestadt der Welt', { x: 2.05, y: 5.25, w: 9, h: 0.5, fontFace: F.S, fontSize: 22, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 300 } });
quelle(foto('kersal') ? 'Bild: William Wyld, „Manchester from Kersal Moor“, 1852 (gemeinfrei, Royal Collection / Wikimedia Commons).' : 'Bild: Industriestadt um 1840, 3D-Rendering (eigene Darstellung nach zeitgenössischen Stadtansichten).', true);
notes(`[SPRECHER A]
${foto('kersal') ? '„Teil eins: die Stadt. Dieses Gemälde zeigt Manchester von einem Hügel aus, 1852. Vorne Wiese und Spaziergänger – hinten ein Wald aus Schornsteinen.“' : '„Teil eins: die Stadt. So ungefähr müsst ihr euch Manchester um 1840 vorstellen: sechs-, siebenstöckige Spinnereien aus Backstein, dazwischen Hunderte Schornsteine – ein Wald aus Schloten. Über der Stadt hing fast immer eine Rauchwolke, Besucher beschrieben die Sonne als blasse Scheibe.“'}
„Die Zeitgenossen nannten Manchester ‚Cottonopolis‘ – die Baumwollstadt. Hier wurde Rohbaumwolle aus den Sklavenplantagen der amerikanischen Südstaaten zu Garn und Stoff verarbeitet und in die ganze Welt verkauft.“`);

// 10 ── Bevölkerung (3D-Schlote)
slide('DUNKEL', 'I · Die Stadt');
teil('I · DIE STADT');
jahr(1841);
T('Eine Stadt explodiert', { x: 0.6, y: 0.95, w: 8, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Einwohner Manchesters – jeder Schlot ist ein Säulendiagramm', { x: 0.62, y: 1.85, w: 8, h: 0.4, fontFace: F.S, fontSize: 18, italic: true, color: COL.ash });
const chartMeta = JSON.parse(fs.readFileSync(R3('chart.json'), 'utf8'));
const ch = 5.0, cw = ch * 2600 / 1500, cx = -0.15, cy = 2.3; // Bildposition
P(R3('chart.png'), { name: 'schlotchart', x: cx, y: cy, w: cw, h: ch, anim: { fx: 'wipeup', dur: 1600 } });
const labels = [['1750', 'ca. 35.000'], ['1831', 'ca. 142.000'], ['1841', 'ca. 240.000']];
labels.forEach(([yr, v], i) => {
  const [tx, ty] = chartMeta.tops[i]; const [bx, by] = chartMeta.bases[i];
  const px = cx + tx * cw, py = cy + ty * ch, pbx = cx + bx * cw, pby = cy + by * ch;
  T(v, { x: px - 1.4, y: py - 0.62, w: 2.8, h: 0.5, fontFace: F.D, fontSize: 30, color: COL.paper, align: 'center', anim: { fx: 'float', delay: 250 + i * 200, dur: 600 } });
  T(yr, { x: pbx - 1, y: pby + 0.08, w: 2, h: 0.35, fontFace: F.MB, fontSize: 14, color: COL.red, align: 'center', charSpacing: 3 });
});
T('In den 1830er-Jahren kommen rund 100.000 Menschen dazu – in nur einem Jahrzehnt.', { x: 9.25, y: 3.2, w: 3.5, h: 2.0, fontFace: F.S, fontSize: 18, italic: true, color: COL.paper, anim: { fx: 'fade', click: true } });
quelle('Werte gerundet, nach GEO Epoche „Im Schatten der Schlote“. 3D-Darstellung: eigene Visualisierung.', true);
notes(`[SPRECHER A]
„Wie schnell ist Manchester gewachsen? Jeder dieser Schornsteine ist hier ein Säulendiagramm.“
„Um 1750 lebten in Manchester etwa 35.000 Menschen – eine Kleinstadt mit Handwerk und Märkten. 1831 waren es schon rund 142.000. Und dann kommen in einem einzigen Jahrzehnt noch einmal etwa 100.000 dazu.“
(Klick) „Woher kamen die Menschen? Vom Land, wo Maschinen und Einhegungen die Arbeit knapp machten, und aus Irland, wo Armut und später die große Hungersnot herrschten. Allein rund 40.000 Iren lebten in den 1840ern in Manchester.“
„Für so viele Menschen gab es weder genug Wohnungen noch Wasserleitungen noch Abwasserkanäle. Die Stadt wuchs ohne Plan – und ohne Rücksicht.“`);

// 11 ── Die Maschine
slide('DUNKEL', 'I · Die Stadt');
teil('I · DIE STADT');
jahr(1841);
P(IMG('powerloom.jpg'), { name: 'webstuhl', x: 0, y: 0, w: 6.9, h: H, anim: { fx: 'fade', dur: 1400 } });
P(A('fade_R_5p9_1p6.png'), { x: 5.9, y: 0, w: 1.6, h: 7.5 });
T('Die Maschine gibt den Takt vor', { x: 7.4, y: 0.95, w: 5.4, h: 1.7, fontFace: F.D, fontSize: 46, color: COL.paper });
T('800.000', { x: 7.4, y: 2.85, w: 5.4, h: 1.2, fontFace: F.D, fontSize: 88, color: COL.red, anim: { fx: 'float', click: true } });
T('Menschen arbeiten 1841 in der englischen Textilindustrie.', { x: 7.42, y: 4.05, w: 5.2, h: 0.8, fontFace: F.S, fontSize: 20, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 200 } });
T('Dampfmaschinen laufen ohne Pause. Wer langsamer ist, zahlt Strafe – für Zuspätkommen, Reden, offene Fenster.', { x: 7.42, y: 5.15, w: 5.2, h: 1.2, fontFace: F.M, fontSize: 14, color: COL.ash, anim: { fx: 'fade', click: true } });
quelle(foto('powerloom') ? 'Bild: Thomas Allom, „Power loom weaving“, 1835 (gemeinfrei).' : 'Bild: Gusseiserne Zahnräder einer Transmission, 3D-Rendering (eigene Darstellung).', true);
notes(`[SPRECHER A]
${foto('powerloom') ? '„Das Herz der Stadt waren die Fabriken. Auf dem Stich von 1835 seht ihr einen Websaal: Reihen mechanischer Webstühle, angetrieben von einer Dampfmaschine über Riemen an der Decke – und dazwischen vor allem Frauen und Kinder.“' : '„Das Herz der Stadt waren die Fabriken. Im Keller stand eine Dampfmaschine. Über Zahnräder, Wellen und Lederriemen an der Decke trieb sie Hunderte Spinnmaschinen und Webstühle gleichzeitig an – und dazwischen arbeiteten vor allem Frauen und Kinder.“'}
(Klick) „1841 arbeiteten in der englischen Textilindustrie rund 800.000 Menschen.“
(Klick) „Nicht der Mensch bestimmte das Tempo, sondern die Maschine. Die Fabrikordnungen waren streng: Wer zu spät kam, redete oder ein Fenster öffnete, musste Strafe zahlen – die wurde einfach vom Lohn abgezogen. Engels schreibt, das Fabrikleben sei eine ‚Sklaverei‘, nur dass man sich den Herrn wenigstens aussuchen könne.“`);

// 12 ── Zwei Städte in einer (Diagramm)
slide('PAPIER', 'I · Die Stadt');
teil('I · DIE STADT', false);
jahr(1844, false);
T('Zwei Städte in einer', { x: 0.6, y: 0.95, w: 6.4, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.ink });
const ccx = 9.45, ccy = 4.2;
const rings = [[3.05, 'D2C7B3', 'VILLEN DER BOURGEOISIE', 'Gärten, frische Luft – am Stadtrand'], [2.15, 'A38D79', 'ARBEITERVIERTEL', 'Gürtel aus Elend rund um das Zentrum'], [1.05, '2A2622', 'GESCHÄFTSVIERTEL', 'Kontore & Lagerhäuser']];
rings.forEach(([r, col, lab, sub], i) => {
  R(pres.shapes.OVAL, { name: `ring${i}`, x: ccx - r, y: ccy - r, w: 2 * r, h: 2 * r, fill: { color: col }, line: { color: 'F2ECDF', width: 1 }, anim: { fx: 'zoom', delay: i * 300, dur: 700 } });
});
// Ausfallstraßen mit Ladenzeilen
[[1, -0.35], [-1, -0.32], [0.5, 0.9], [-0.55, 0.85]].forEach(([dx, dy], i) => {
  const len = 3.0 / Math.hypot(dx, dy * 1.11); const x2 = ccx + dx * len, y2 = ccy + dy * len * 0.9;
  R(pres.shapes.LINE, { name: `strasse${i}`, x: Math.min(ccx, x2), y: Math.min(ccy, y2), w: Math.abs(x2 - ccx) || 0.01, h: Math.abs(y2 - ccy) || 0.01, flipH: (dx < 0) !== (dy < 0) && dy !== 0 && dx !== 0, line: { color: COL.red, width: 5 }, anim: { fx: 'wipe', click: i === 0, delay: i ? 120 : 0, dur: 500 } });
});
T('CITY', { x: ccx - 0.9, y: ccy - 0.18, w: 1.8, h: 0.36, fontFace: F.MB, fontSize: 12, color: COL.paper, align: 'center', charSpacing: 4 });
T('ARBEITERVIERTEL', { x: ccx - 1.6, y: ccy - 1.65, w: 3.2, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.paper, align: 'center', charSpacing: 3 });
T('VILLEN · GÄRTEN', { x: ccx - 1.6, y: ccy - 2.7, w: 3.2, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.ink, align: 'center', charSpacing: 3 });
T('Ausfallstraßen mit Ladenzeilen – sie verdecken die Arbeiterviertel', { x: 0.62, y: 2.0, w: 5.0, h: 0.7, fontFace: F.MB, fontSize: 13, color: COL.red, anim: { fx: 'fade', delay: 200 } });
T('„Die Stadt selbst ist eigentümlich gebaut, so daß man jahrelang in ihr wohnen und täglich hinein- und herausgehen kann, ohne je in ein Arbeiterviertel oder auch nur mit Arbeitern in Berührung zu kommen.“', { x: 0.62, y: 2.95, w: 5.0, h: 2.9, fontFace: F.S, fontSize: 20, italic: true, color: COL.ink, anim: { fx: 'fade', click: true, dur: 900 } });
T('Friedrich Engels, 1845', { x: 0.62, y: 5.95, w: 5, h: 0.35, fontFace: F.M, fontSize: 12, color: COL.ashD, anim: { fx: 'fade', delay: 100 } });
quelle('Schema nach Engels’ Beschreibung Manchesters in „Die Lage der arbeitenden Klasse in England“ (1845). Eigene Grafik.', false);
notes(`[SPRECHER A]
„Engels hat etwas bemerkt, das damals kaum jemand so klar ausgesprochen hat: Manchester bestand eigentlich aus zwei Städten.“
„In der Mitte das Geschäftsviertel mit Kontoren und Lagerhäusern – nachts fast leer. Darum herum ein Gürtel aus Arbeitervierteln. Und ganz außen, im Grünen, die Villen der Fabrikanten und Kaufleute.“
(Klick) „Der Trick: Die reichen Leute fuhren jeden Morgen auf breiten Ausfallstraßen ins Zentrum. Und diese Straßen waren links und rechts mit Läden gesäumt. Die Ladenzeilen wirkten wie eine Kulisse – dahinter lag das Elend, aber man sah es nicht.“
(Klick) „Engels schreibt: Man kann jahrelang in Manchester wohnen und täglich hinein- und herausgehen, ohne je mit Arbeitern in Berührung zu kommen. Das Elend war nicht nur groß – es war auch unsichtbar gemacht.“`);

// 13 ── Wohnen
slide('DUNKEL', 'I · Die Stadt');
teil('I · DIE STADT');
jahr(1844);
if (foto('annan')) {
P(IMG('annan.jpg'), { name: 'annan', x: 6.75, y: 0, w: 6.58, h: H, anim: { fx: 'fade', dur: 1500 } });
P(A('fade_L_5p9_2p2.png'), { x: 5.9, y: 0, w: 2.2, h: 7.5 });
} else {
  // Querschnitt: Haus, Straße, Keller mit 16 Menschen, Flusspegel
  const hx = 7.35, hw = 5.0, gy = 3.25;
  R(pres.shapes.RECTANGLE, { name: 'haus', x: hx, y: 0.95, w: hw, h: gy - 0.95, fill: { color: '2A2622' }, line: { color: '4A453E', width: 1 }, anim: { fx: 'fade', dur: 800 } });
  [0, 1].forEach(r => [0, 1, 2, 3].forEach(c => R(pres.shapes.RECTANGLE, { name: `hf${r}${c}`, x: hx + 0.45 + c * 1.2, y: 1.25 + r * 1.0, w: 0.55, h: 0.6, fill: { color: '15130F' }, line: { type: 'none' } })));
  R(pres.shapes.LINE, { name: 'strasse', x: 6.9, y: gy, w: 6.0, h: 0, line: { color: COL.ash, width: 2 } });
  T('STRASSE', { x: 6.9, y: gy - 0.32, w: 1.2, h: 0.28, fontFace: F.M, fontSize: 9, color: COL.ash, charSpacing: 3 });
  R(pres.shapes.RECTANGLE, { name: 'keller', x: hx, y: gy + 0.05, w: hw, h: 2.55, fill: { color: '0E0D0B' }, line: { color: COL.red, width: 1.5 }, anim: { fx: 'wipe', click: true, dur: 700 } });
  for (let i = 0; i < 16; i++) { const c = i % 8, r = Math.floor(i / 8); kind(hx + 0.32 + c * 0.57, gy + 0.55 + r * 1.0, 0.5, 'CFC6B5', `kk${i}`, null); }
  R(pres.shapes.LINE, { name: 'pegel', x: 6.9, y: gy + 0.75, w: 6.0, h: 0, line: { color: '6F8FA3', width: 1.5, dashType: 'dash' }, anim: { fx: 'wipe', click: true, dur: 900 } });
  T('FLUSSPEGEL BEI HOCHWASSER', { x: 9.6, y: gy + 0.42, w: 3.3, h: 0.28, fontFace: F.M, fontSize: 9, color: '8FA9B8', align: 'right', charSpacing: 2, anim: { fx: 'fade', delay: 100 } });
  T('EIN KELLERRAUM · 16 MENSCHEN', { x: hx, y: gy + 2.72, w: hw, h: 0.3, fontFace: F.MB, fontSize: 10, color: COL.red, charSpacing: 3 });
}
T('Wohnen im Keller', { x: 0.6, y: 0.95, w: 6, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
const st13 = [['16', 'Menschen in einem einzigen Kellerraum – kein Einzelfall.'], ['100+', 'Bewohner teilen sich einen Abort.'], ['4.000', 'Menschen in „Little Ireland“, eingeklemmt zwischen Fluss und Fabriken.']];
st13.forEach(([n, t], i) => {
  const y = 2.2 + i * 1.45;
  T(n, { x: 0.6, y, w: 2.3, h: 1.1, fontFace: F.D, fontSize: 64, color: COL.red, anim: { fx: 'float', click: true, dur: 600 } });
  T(t, { x: 3.0, y: y + 0.2, w: 3.4, h: 1.0, fontFace: F.S, fontSize: 19, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 100 } });
});
quelle(foto('annan') ? 'Zahlen: Engels 1845 / GEO Epoche. Bild: Thomas Annan, Hinterhof („Close“) in Glasgow, 1868 – Manchester sah ähnlich aus (gemeinfrei).' : 'Zahlen: Engels 1845 / GEO Epoche. Grafik: schematischer Querschnitt (eigene Darstellung).', true);
notes(`[SPRECHER A]
${foto('annan') ? '„Wie haben die Menschen gewohnt? Das Foto zeigt einen Hinterhof in Glasgow, aufgenommen 1868 von Thomas Annan – eines der ersten Fotodokumente solcher Viertel. Manchester sah sehr ähnlich aus.“' : '„Wie haben die Menschen gewohnt? Rechts seht ihr einen Querschnitt: oben das Haus an der Straße – und darunter, unter dem Straßenniveau, der Keller. Dort wohnten die Ärmsten. Die gestrichelte Linie zeigt das Problem: Bei Hochwasser stand das Wasser des Flusses höher als der Kellerboden.“'}
(Klick) „In Manchester lebten Familien in Kellern, oft unter dem Niveau des Flusses. Engels und andere Beobachter berichten von bis zu 16 Menschen in einem einzigen Kellerraum.“
(Klick) „Toiletten waren Gemeinschaftsaborte im Hof. Teilweise mussten sich über hundert Menschen einen Abort teilen – der Inhalt lief in Gruben und Bäche, aus denen dieselben Menschen Wasser holten.“
(Klick) „Das schlimmste Viertel hieß ‚Little Ireland‘: etwa 200 Häuschen am Fluss Medlock, rund 4.000 Menschen, fast alle irische Einwanderer. Engels nennt es den ‚scheußlichsten Fleck‘, den er gesehen hat.“`);

// 14 ── Tocqueville
slide('PAPIER', 'I · Die Stadt');
teil('I · DIE STADT', false);
jahr(1835, false);
T('„', { x: 0.5, y: -0.35, w: 1.4, h: 2.6, fontFace: F.S, fontSize: 240, color: COL.red });
T('Aus dieser dreckigen Kloake fließt pures Gold.', { x: 1.95, y: 1.75, w: 10.6, h: 3.0, fontFace: F.S, fontSize: 66, color: COL.ink, anim: { fx: 'fade', dur: 1400 } });
T('ALEXIS DE TOCQUEVILLE · NACH EINEM BESUCH IN MANCHESTER, 1835', { x: 1.97, y: 5.05, w: 10.5, h: 0.35, fontFace: F.MB, fontSize: 11, color: COL.ashD, charSpacing: 3, anim: { fx: 'fade', delay: 300 } });
T('Reichtum und Elend sind hier keine Gegensätze. Sie sind zwei Seiten derselben Fabrik.', { x: 1.97, y: 5.65, w: 10, h: 0.8, fontFace: F.S, fontSize: 22, italic: true, color: COL.red, anim: { fx: 'fade', click: true } });
notes(`[SPRECHER A]
„Engels war nicht der Einzige, den Manchester schockiert hat. Schon 1835 besuchte der französische Politiker und Denker Alexis de Tocqueville die Stadt. Er schrieb diesen Satz: ‚Aus dieser dreckigen Kloake fließt pures Gold.‘“
„Auch Schriftsteller wie Charles Dickens oder der Historiker Thomas Carlyle haben über die Industriestädte geschrieben – Carlyle prägte den Begriff der ‚Condition of England Question‘, der Frage nach dem Zustand Englands.“
(Klick) „Der Satz bringt auf den Punkt, worum es geht: Der enorme Reichtum Englands und das Elend in den Kellern hängen zusammen. Das eine entsteht durch das andere. Genau diesen Zusammenhang wird Engels später erklären wollen.“`);

// 15 ── Widerstand
slide('DUNKEL', 'I · Die Stadt');
teil('I · DIE STADT');
jahr(1842);
T('Die Arbeiter wehren sich', { x: 0.6, y: 0.95, w: 7, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
if (foto('peterloo')) P(IMG('peterloo.jpg'), { name: 'peterloo', x: 8.05, y: 0.95, w: 4.68, h: 3.55, anim: { fx: 'fade', dur: 1200 } });
else {
  R(pres.shapes.RECTANGLE, { name: 'peterloo', x: 8.05, y: 0.95, w: 4.68, h: 3.55, fill: { color: '221F1B' }, line: { color: '3A3631', width: 1 }, anim: { fx: 'fade', dur: 1000 } });
  T('ST. PETER’S FIELD · MANCHESTER', { x: 8.35, y: 1.2, w: 4.1, h: 0.3, fontFace: F.M, fontSize: 9, color: COL.ash, charSpacing: 3 });
  T('60.000', { x: 8.35, y: 1.55, w: 4.1, h: 1.2, fontFace: F.D, fontSize: 80, color: COL.paper, anim: { fx: 'float', delay: 300, dur: 700 } });
  T('Menschen versammeln sich friedlich – Kinder, Frauen, Weber im Sonntagsanzug.', { x: 8.35, y: 2.75, w: 4.1, h: 0.75, fontFace: F.S, fontSize: 15, italic: true, color: COL.paper });
  T('„Peterloo“: Spottname nach der Schlacht von Waterloo (1815).', { x: 8.35, y: 3.75, w: 4.1, h: 0.5, fontFace: F.M, fontSize: 10, color: COL.red });
}
T('Peterloo, 16. August 1819: Kavallerie reitet in eine friedliche Kundgebung für das Wahlrecht – mindestens 15 Tote, Hunderte Verletzte.', { x: 8.05, y: 4.6, w: 4.68, h: 1.2, fontFace: F.M, fontSize: 12, color: COL.ash, anim: { fx: 'fade', delay: 200 } });
const tl = [['1810', 'Großer Spinnerstreik'], ['1819', 'Massaker von Peterloo'], ['1829', 'Weber zünden Fabriken an'], ['1838', 'People’s Charter: Wahlrecht für alle Männer'], ['1842', 'Generalstreik: über 50.000 im Ausstand']];
R(pres.shapes.LINE, { name: 'zeitachse', x: 0.75, y: 2.35, w: 0, h: 4.1, line: { color: '4A453E', width: 1.5 } });
tl.forEach(([y, t], i) => {
  const yy = 2.25 + i * 0.95;
  R(pres.shapes.OVAL, { name: `tlp${i}`, x: 0.65, y: yy, w: 0.2, h: 0.2, fill: { color: i === 4 ? COL.red : COL.paper }, line: { type: 'none' }, anim: { fx: 'zoom', click: i === 0, delay: i ? 350 : 0, dur: 300 } });
  T(y, { x: 1.1, y: yy - 0.12, w: 1.2, h: 0.45, fontFace: F.D, fontSize: 28, color: i === 4 ? COL.red : COL.paper, anim: { fx: 'fade', delay: 0, dur: 300 } });
  T(t, { x: 2.35, y: yy - 0.04, w: 5.4, h: 0.4, fontFace: F.S, fontSize: 19, color: COL.paper, anim: { fx: 'fade', delay: 0, dur: 300 } });
});
quelle(foto('peterloo') ? 'Bild: Richard Carlile, „The Massacre of Peterloo“, 1819 (gemeinfrei).' : 'Zahlen: Schätzungen der Zeitgenossen und der Forschung, Angaben schwanken.', true);
notes(`[SPRECHER A]
„Die Arbeiter haben das nicht einfach hingenommen. Es gab eine lange Kette von Protesten.“
(Klick – die Punkte erscheinen nacheinander)
„1810 streikten die Baumwollspinner. 1819 versammelten sich auf dem St. Peter’s Field in Manchester rund 60.000 Menschen friedlich, um für das Wahlrecht zu demonstrieren. Die Behörden ließen Kavallerie mit gezogenen Säbeln hineinreiten. Mindestens 15 Menschen starben. In Anspielung auf die Schlacht von Waterloo nannte man das ‚Peterloo‘.“
„1829 zündeten verzweifelte Weber Fabriken an, weil die Maschinen ihre Arbeit vernichteten. 1838 entstand die Bewegung der Chartisten mit ihrer ‚People’s Charter‘ – sie forderten unter anderem das Wahlrecht für alle Männer.“
„Und 1842, genau in dem Jahr, als Engels ankommt, legt ein Generalstreik große Teile Nordenglands lahm, mit über 50.000 Streikenden. Engels kommt also mitten in eine Stadt, die brodelt.“`);

// 16 ── Zwischenurteil I
slide('DUNKEL', 'I · Die Stadt');
teil('I · DIE STADT · ZWISCHENURTEIL');
jahr(1842);
T('Zwischenurteil', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Was wir in Manchester 1842 sehen, passt zu Prophezeiung I.', { x: 0.62, y: 1.85, w: 11.5, h: 0.6, fontFace: F.S, fontSize: 20, italic: true, color: COL.ash });
prophCards('row', ['SICHTBAR', null, null], 0);
notes(`[SPRECHER A]
„Unser erstes Zwischenurteil. Prophezeiung eins lautete: Die Gesellschaft spaltet sich in zwei feindliche Lager.“
(Klick – Stempel) „Für das Manchester von 1842 müssen wir sagen: Das ist sichtbar. Zwei Städte in einer, zwei Welten, die sich kaum berühren – und Arbeiter, die sich organisieren und streiken.“
„Aber Achtung: Das ist nur ein Zwischenstand. Ob die Spaltung auf Dauer so scharf bleibt, klären wir im Finale.“
„Und damit übergebe ich an den zweiten Teil – zu dem Mann, der das alles aufgeschrieben hat.“`);

// =====================================================================
// TEIL II – DER BEOBACHTER (Sprecher B)
// =====================================================================
pres.addSection({ title: 'II · Der Beobachter' });

// 17 ── Trenner II
slide('DUNKEL', 'II · Der Beobachter');
jahr(1842);
P(IMG('engels_jung.jpg'), { name: '!!engels', x: 8.2, y: 0.6, w: 4.5, h: 5.62 });
T('II', { x: 0.55, y: 1.75, w: 4.2, h: 2.7, fontFace: F.S, fontSize: 190, color: COL.red });
T('DER BEOBACHTER', { x: 0.62, y: 4.35, w: 7.5, h: 1.2, fontFace: F.D, fontSize: 78, color: COL.paper, anim: { fx: 'wipe', delay: 200, dur: 900 } });
T('Wie ein Fabrikantensohn zum Begründer des Kommunismus wurde', { x: 0.65, y: 5.5, w: 7.4, h: 0.6, fontFace: F.S, fontSize: 22, italic: true, color: COL.ash, anim: { fx: 'fade', delay: 300 } });
notes(`[SPRECHER B]
„Danke. Ich übernehme Teil zwei: der Beobachter. Wer war dieser junge Mann aus Barmen – und wie wird aus einem Kaufmann ein Revolutionär?“`);

// 18 ── Lebenslinie
slide('DUNKEL', 'II · Der Beobachter');
teil('II · DER BEOBACHTER');
jahr(1842);
T('Ein Rebell aus gutem Hause', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
const bio = [['1820', 'Barmen', 'Geboren als ältester Sohn eines frommen Textilfabrikanten.'], ['1838', 'Bremen', 'Kaufmannslehre. Schreibt heimlich kritische Zeitungsartikel.'], ['1841', 'Berlin', 'Militärdienst, Vorlesungen, Kreis der „Junghegelianer“.'], ['1842', 'Köln', 'Moses Hess überzeugt ihn: Die Zukunft heißt Kommunismus.'], ['1842', 'Manchester', 'Kontor der Spinnerei Ermen & Engels – 21 Monate.']];
R(pres.shapes.LINE, { name: 'lebenslinie', x: 0.8, y: 3.25, w: 11.9, h: 0, line: { color: '4A453E', width: 1.5 }, anim: { fx: 'wipe', dur: 1200 } });
bio.forEach(([y, ort, t], i) => {
  const x = 0.6 + i * 2.48; const last = i === 4;
  R(pres.shapes.OVAL, { name: `bio${i}`, x: x + 0.1, y: 3.13, w: 0.24, h: 0.24, fill: { color: last ? COL.red : COL.paper }, line: { type: 'none' }, anim: { fx: 'zoom', delay: i ? 200 : 300, dur: 300, click: false } });
  T(y, { x, y: 2.25, w: 2.3, h: 0.7, fontFace: F.D, fontSize: 40, color: last ? COL.red : COL.paper, anim: { fx: 'fade', delay: 0 } });
  T(ort.toUpperCase(), { x, y: 3.6, w: 2.3, h: 0.3, fontFace: F.MB, fontSize: 11, color: last ? COL.red : COL.ash, charSpacing: 3, anim: { fx: 'fade', delay: 0 } });
  T(t, { x, y: 4.0, w: 2.25, h: 1.6, fontFace: F.S, fontSize: 16, color: COL.paper, anim: { fx: 'fade', delay: 0 } });
});
T('Tagsüber Kaufmann im Kontor. Abends mit Mary Burns, einer irischen Fabrikarbeiterin, in den Arbeitervierteln.', { x: 0.6, y: 5.9, w: 11.8, h: 0.7, fontFace: F.S, fontSize: 21, italic: true, color: COL.red, anim: { fx: 'fade', click: true } });
notes(`[SPRECHER B]
„Engels wird 1820 in Barmen geboren, heute Wuppertal. Sein Vater besitzt Textilfabriken und ist streng pietistisch – sehr fromm, sehr konservativ.“
„Mit 17 muss Friedrich die Schule abbrechen und eine Kaufmannslehre in Bremen machen. Dort schreibt er unter falschem Namen kritische Artikel, zum Beispiel über das Elend der Arbeiter im Wuppertal.“
„1841 leistet er seinen Militärdienst in Berlin, hört Vorlesungen an der Universität und gerät in einen Kreis radikaler junger Philosophen, die ‚Junghegelianer‘.“
„1842 trifft er in Köln Moses Hess, der als einer der ersten deutschen Kommunisten gilt. Hess erzählt später, Engels sei als ‚Revolutionär‘ gekommen und als ‚eifriger Kommunist‘ gegangen.“
„Im November 1842 kommt er nach Manchester – offiziell, um in der Firma Ermen & Engels zu arbeiten, an der sein Vater beteiligt ist. Er bleibt 21 Monate.“
(Klick) „Und er führt ein Doppelleben: Tagsüber sitzt er im Kontor. Abends zieht er mit Mary Burns durch die Arbeiterviertel. Sie ist eine irische Fabrikarbeiterin, wird seine Lebensgefährtin und zeigt ihm Orte, in die sich ein feiner Herr allein nie getraut hätte. Ohne sie wäre Engels’ Buch kaum möglich gewesen.“`);

// 19 ── Das Buch (3D)
slide('GLUT', 'II · Der Beobachter');
teil('II · DER BEOBACHTER');
jahr(1845);
P(R3('book.png'), { name: '!!buch', x: 5.75, y: 0.75, w: 7.6, h: 6.22, anim: { fx: 'float', dur: 1600 } });
T('21 Monate. Ein Buch.', { x: 0.6, y: 0.95, w: 6, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
const st19 = [['1845', 'erscheint es in Leipzig – Engels ist 24 Jahre alt.'], ['ca. 300', 'Seiten: Straßen, Wohnungen, Löhne, Krankheiten, Todesraten.'], ['2', 'Quellen: eigene Anschauung und offizielle Berichte, Statistiken, Zeitungen.']];
st19.forEach(([n, t], i) => {
  const y = 2.2 + i * 1.4;
  T(n, { x: 0.6, y, w: 2.1, h: 0.9, fontFace: F.D, fontSize: 48, color: COL.red, anim: { fx: 'float', click: i === 0, delay: i ? 300 : 0 } });
  T(t, { x: 2.8, y: y + 0.12, w: 3.3, h: 1.1, fontFace: F.S, fontSize: 18, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 100 } });
});
quelle('3D-Rekonstruktion des Titels der Erstausgabe (Leipzig: Otto Wigand, 1845). Eigene Visualisierung.', true);
notes(`[SPRECHER B]
„Aus seinen 21 Monaten in Manchester macht Engels ein Buch: ‚Die Lage der arbeitenden Klasse in England‘. Untertitel: ‚Nach eigner Anschauung und authentischen Quellen‘.“
(Klick) „Es erscheint 1845 in Leipzig. Engels ist gerade 24.“
„Rund 300 Seiten lang beschreibt er Straße für Straße, wie Arbeiter wohnen, was sie verdienen, was sie essen, woran sie erkranken und wie früh sie sterben.“
„Neu war die Methode: Engels kombiniert das, was er selbst gesehen hat, mit Parlamentsberichten, Statistiken von Ärzten und Zeitungsartikeln – sogar aus der bürgerlichen Presse, damit ihm niemand Übertreibung vorwerfen kann. Man kann das Buch als eine der ersten großen Sozialreportagen bezeichnen.“`);

// 20 ── Sozialer Mord
slide('PAPIER', 'II · Der Beobachter');
teil('II · DER BEOBACHTER', false);
jahr(1845, false);
T('Engels’ Anklage', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.ink });
T('SOZIALER MORD', { x: 0.55, y: 2.1, w: 12.2, h: 2.0, fontFace: F.D, fontSize: 150, color: COL.red, anim: { fx: 'zoom', click: true, dur: 800 } });
T('Wenn eine Gesellschaft Tausende Menschen in Verhältnisse bringt, in denen sie vorzeitig sterben müssen, ist das für Engels genauso Mord wie die Tat eines Einzelnen – nur versteckter, und niemand wird dafür bestraft.', { x: 0.62, y: 4.45, w: 9.6, h: 1.6, fontFace: F.S, fontSize: 22, italic: true, color: COL.ink, anim: { fx: 'fade', delay: 300 } });
T('Sinngemäß nach: F. Engels, Die Lage der arbeitenden Klasse in England, 1845', { x: 0.62, y: 6.25, w: 9, h: 0.35, fontFace: F.M, fontSize: 12, color: COL.ashD, anim: { fx: 'fade', delay: 100 } });
notes(`[SPRECHER B]
„Engels beschreibt nicht nur – er klagt an.“
(Klick) „Er benutzt dafür einen sehr harten Begriff: sozialer Mord.“
„Seine Argumentation: Wenn ein Mensch einen anderen tötet, nennen wir das Mord. Wenn aber eine Gesellschaft Tausende Menschen in Wohnungen, Fabriken und Löhne zwingt, unter denen sie zwangsläufig früh sterben – und alle wissen das –, dann ist das für Engels genauso Mord. Nur versteckter, weil kein Einzelner das Messer führt, und weil niemand dafür vor Gericht kommt.“
„Das ist der Moment, in dem aus Beobachtung Politik wird: Für Engels ist das Elend kein Unglück und kein persönliches Versagen der Armen. Es ist eine Folge des Systems.“`);

// 21 ── Logik-Kette
slide('DUNKEL', 'II · Der Beobachter');
teil('II · DER BEOBACHTER');
jahr(1845);
T('Engels’ Gedankenkette', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
const chain = [['KONKURRENZ', 'Fabrikanten müssen billiger produzieren als die anderen.'], ['NIEDRIGE LÖHNE', 'Gespart wird am Lohn – und es gibt immer genug Arbeitslose.'], ['ELEND', 'Arbeiter können sich nur das Nötigste leisten – oder nicht einmal das.'], ['BEWUSSTSEIN', 'In der Fabrik erkennen Arbeiter: Wir sitzen alle im selben Boot.'], ['REVOLUTION', 'Am Ende stürzen die Arbeiter das System.']];
chain.forEach(([k, t], i) => {
  const x = 0.6 + i * 2.5, y = 2.55;
  R(pres.shapes.RECTANGLE, { name: `kette${i}`, x, y, w: 2.15, h: 2.9, fill: { color: i === 4 ? '3B1512' : '25221E' }, line: { color: i === 4 ? COL.red : '3A3631', width: 1 }, anim: { fx: 'wipe', click: true, dur: 500 } });
  T(String(i + 1).padStart(2, '0'), { x: x + 0.22, y: y + 0.22, w: 1, h: 0.5, fontFace: F.D, fontSize: 30, color: COL.red, anim: { fx: 'fade', delay: 100, dur: 300 } });
  T(k, { x: x + 0.22, y: y + 0.85, w: 1.85, h: 0.35, fontFace: F.MB, fontSize: 11.5, color: COL.paper, charSpacing: 1, anim: { fx: 'fade', delay: 0, dur: 300 } });
  T(t, { x: x + 0.22, y: y + 1.3, w: 1.78, h: 1.5, fontFace: F.S, fontSize: 15, color: COL.ash, anim: { fx: 'fade', delay: 0, dur: 300 } });
  if (i < 4) R(pres.shapes.ISOSCELES_TRIANGLE, { name: `pfeil${i}`, x: x + 2.19, y: y + 1.34, w: 0.26, h: 0.2, rotate: 90, fill: { color: COL.red }, line: { type: 'none' } });
});
T('Diese Kette wird die Grundlage des Kommunistischen Manifests.', { x: 0.6, y: 5.85, w: 11.5, h: 0.5, fontFace: F.S, fontSize: 21, italic: true, color: COL.paper, anim: { fx: 'fade', click: true } });
notes(`[SPRECHER B]
„Wie erklärt Engels das Elend? Man kann seine Argumentation als eine Kette lesen. Ich gehe sie Schritt für Schritt durch.“
(Klick) „Erstens: Konkurrenz. Jeder Fabrikant muss billiger sein als die anderen, sonst geht er pleite.“
(Klick) „Zweitens: niedrige Löhne. Am leichtesten spart man an den Arbeitern – und weil es immer genug Arbeitslose gibt, finden sich immer Leute, die für noch weniger arbeiten.“
(Klick) „Drittens: Elend. Die Löhne reichen gerade zum Überleben, in Krisen nicht einmal dafür.“
(Klick) „Viertens – und das ist der optimistische Teil: Bewusstsein. In der Fabrik stehen Hunderte Arbeiter zusammen. Sie merken, dass sie dieselben Interessen haben. Sie gründen Gewerkschaften und streiken.“
(Klick) „Fünftens: Revolution. Am Ende, so Engels, werden die Arbeiter das System stürzen.“
(Klick) „Diese Kette ist der Kern dessen, was Engels und Marx drei Jahre später im Kommunistischen Manifest zuspitzen.“`);

// 22 ── Marx & Engels
slide('DUNKEL', 'II · Der Beobachter');
teil('II · DER BEOBACHTER');
jahr(1844);
P(IMG('marx.jpg'), { name: 'marx', x: 0.6, y: 0.95, w: 3.6, h: 4.5, anim: { fx: 'fade', dur: 1200 } });
P(IMG('engels_alt.jpg'), { name: 'engelsalt', x: 9.13, y: 0.95, w: 3.6, h: 4.5, anim: { fx: 'fade', dur: 1200 } });
T('KARL MARX', { x: 0.6, y: 5.55, w: 3.6, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.ash, charSpacing: 3 });
T('1818–1883 · Philosoph, Journalist', { x: 0.6, y: 5.85, w: 3.6, h: 0.3, fontFace: F.M, fontSize: 10, color: '6E675D' });
T('FRIEDRICH ENGELS', { x: 9.13, y: 5.55, w: 3.6, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.ash, charSpacing: 3, align: 'right' });
T('1820–1895 · Kaufmann, Autor', { x: 9.13, y: 5.85, w: 3.6, h: 0.3, fontFace: F.M, fontSize: 10, color: '6E675D', align: 'right' });
T('Paris, 28. August 1844', { x: 4.4, y: 1.05, w: 4.55, h: 0.5, fontFace: F.MB, fontSize: 13, color: COL.red, align: 'center', charSpacing: 2 });
T('Café de la Régence', { x: 4.4, y: 1.5, w: 4.55, h: 0.6, fontFace: F.S, fontSize: 24, italic: true, color: COL.paper, align: 'center' });
T('40', { x: 4.4, y: 2.25, w: 4.55, h: 1.4, fontFace: F.D, fontSize: 96, color: COL.paper, align: 'center', anim: { fx: 'zoom', click: true } });
T('Jahre Zusammenarbeit', { x: 4.4, y: 3.6, w: 4.55, h: 0.4, fontFace: F.M, fontSize: 14, color: COL.ash, align: 'center', anim: { fx: 'fade', delay: 100 } });
T('2.500+', { x: 4.4, y: 4.15, w: 4.55, h: 1.2, fontFace: F.D, fontSize: 80, color: COL.red, align: 'center', anim: { fx: 'zoom', click: true } });
T('Briefe zwischen den beiden', { x: 4.4, y: 5.35, w: 4.55, h: 0.4, fontFace: F.M, fontSize: 14, color: COL.ash, align: 'center', anim: { fx: 'fade', delay: 100 } });
quelle('Bilder: Karl Marx, Fotografie von J. J. E. Mayall, 1875; Friedrich Engels, Fotografie 1877 (beide gemeinfrei).', true);
notes(`[SPRECHER B]
„Auf der Rückreise aus England macht Engels im Sommer 1844 Station in Paris. Am 28. August trifft er im Café de la Régence Karl Marx. Die beiden kannten sich flüchtig aus Köln – damals war das Treffen eher kühl.“
„Diesmal reden sie zehn Tage lang. Und merken: Sie sind sich in fast allem einig. Marx ist der Philosoph und Theoretiker, Engels bringt die Erfahrung aus der echten Industriewelt mit.“
(Klick) „Daraus wird eine Zusammenarbeit von rund 40 Jahren, bis zu Marx’ Tod 1883.“
(Klick) „Sie schreiben sich über 2.500 Briefe – über Politik, Wirtschaft, Krankheiten, Geldsorgen und Klatsch. Diese Briefe sind heute eine der wichtigsten Quellen, um ihr Denken zu verstehen.“`);

// 23 ── Manifest
slide('PAPIER', 'II · Der Beobachter');
teil('II · DER BEOBACHTER', false);
jahr(1848, false);
if (foto('manifest')) P(IMG('manifest.jpg'), { name: 'manifest', x: 8.35, y: 0.75, w: 4.4, h: 6.0, anim: { fx: 'float', dur: 1200 } });
else {
  // Titelblatt der Erstausgabe, nachgesetzt
  const mx = 8.45, my = 0.8, mw = 4.2, mh = 5.95;
  R(pres.shapes.RECTANGLE, { name: 'manifest', x: mx, y: my, w: mw, h: mh, fill: { color: 'F1EADB' }, line: { color: 'C9BFAD', width: 0.75 }, shadow: { type: 'outer', color: '000000', opacity: 0.35, blur: 14, offset: 6, angle: 90 }, rotate: 2, anim: { fx: 'float', dur: 1200 } });
  const mt = (t, y, h, o) => T(t, Object.assign({ name: nm('mt'), x: mx + 0.25, y: my + y, w: mw - 0.5, h, align: 'center', valign: 'middle', fontFace: F.S, color: '23201C', rotate: 2, margin: 0 }, o));
  mt('Manifest', 0.55, 0.85, { fontSize: 46 });
  mt('der', 1.4, 0.35, { fontSize: 16, italic: true });
  mt('Kommunistischen Partei.', 1.75, 0.55, { fontSize: 22 });
  mt('—————', 2.35, 0.25, { fontSize: 10, color: '6E675D' });
  mt('Veröffentlicht im Februar 1848.', 2.6, 0.35, { fontSize: 13, italic: true });
  mt('Proletarier aller Länder vereinigt Euch.', 3.1, 0.5, { fontSize: 13 });
  mt('—————', 3.7, 0.25, { fontSize: 10, color: '6E675D' });
  mt('London.', 4.25, 0.4, { fontSize: 17 });
  mt('Gedruckt in der Office der „Bildungs-Gesellschaft für Arbeiter“ von J. E. Burghard.', 4.7, 0.6, { fontSize: 10 });
  mt('46, Liverpool Street, Bishopsgate.', 5.3, 0.3, { fontSize: 10, italic: true });
}
T('Februar 1848: das Manifest', { x: 0.6, y: 0.95, w: 7.4, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.ink });
T('„Ein Gespenst geht um in Europa – das Gespenst des Kommunismus.“', { x: 0.62, y: 2.1, w: 7.3, h: 1.7, fontFace: F.S, fontSize: 30, italic: true, color: COL.ink, anim: { fx: 'fade', click: true, dur: 900 } });
T('„Die Geschichte aller bisherigen Gesellschaft ist die Geschichte von Klassenkämpfen.“', { x: 0.62, y: 3.85, w: 7.3, h: 1.3, fontFace: F.S, fontSize: 24, italic: true, color: COL.ashD, anim: { fx: 'fade', click: true, dur: 900 } });
T('Proletarier aller Länder, vereinigt euch!', { x: 0.62, y: 5.35, w: 7.4, h: 1.2, fontFace: F.D, fontSize: 36, color: COL.red, anim: { fx: 'wipe', click: true, dur: 900 } });
quelle(foto('manifest') ? 'Bild: Titelblatt der Erstausgabe, London 1848 (gemeinfrei). Zitate: Manifest der Kommunistischen Partei.' : 'Titelblatt der Erstausgabe, London 1848 – originalgetreu nachgesetzt. Zitate: Manifest der Kommunistischen Partei.', false);
notes(`[SPRECHER B]
„Im Februar 1848 erscheint in London ein dünnes Heft, nur 23 Seiten: das ‚Manifest der Kommunistischen Partei‘. Geschrieben im Auftrag des ‚Bundes der Kommunisten‘. Formuliert hat es vor allem Marx, aber auf Grundlage von Engels’ Entwürfen.“
(Klick) „Der berühmte erste Satz: ‚Ein Gespenst geht um in Europa – das Gespenst des Kommunismus.‘ Die Mächtigen fürchten diese Idee, also wollen Marx und Engels sie offen aussprechen.“
(Klick) „Der Kerngedanke: ‚Die Geschichte aller bisherigen Gesellschaft ist die Geschichte von Klassenkämpfen.‘ Freie und Sklaven, Adlige und Bauern – und jetzt: Bourgeoisie und Proletariat.“
(Klick) „Und der Schluss ist ein Aufruf: ‚Proletarier aller Länder, vereinigt euch!‘ – Arbeiter sollen sich über Grenzen hinweg zusammenschließen.“`);

// 24 ── Kommunismus in vier Gedanken
slide('PAPIER', 'II · Der Beobachter');
teil('II · DER BEOBACHTER', false);
jahr(1848, false);
T('Die kommunistische Idee in vier Gedanken', { x: 0.6, y: 0.95, w: 12, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.ink });
const ideas = [['KLASSEN', 'Wer Fabriken und Maschinen besitzt, hat Macht. Wer nur seine Arbeitskraft hat, muss sie verkaufen.'], ['AUSBEUTUNG', 'Arbeiter schaffen mehr Wert, als sie als Lohn bekommen. Den Rest – den „Mehrwert“ – behält der Besitzer.'], ['KRISEN', 'Weil alle möglichst viel und billig produzieren, kommt es immer wieder zu Überproduktion und Krisen.'], ['DAS ZIEL', 'Fabriken, Boden und Maschinen sollen allen gehören. Am Ende steht eine Gesellschaft ohne Klassen.']];
ideas.forEach(([k, t], i) => {
  const x = 0.6 + (i % 2) * 6.2, y = 2.2 + Math.floor(i / 2) * 2.25;
  T(String(i + 1), { x, y: y - 0.12, w: 1, h: 1.6, fontFace: F.D, fontSize: 100, color: i === 3 ? COL.red : 'B9AF9E', anim: { fx: 'float', click: true, dur: 500 } });
  T(k, { x: x + 1.15, y: y + 0.05, w: 4.7, h: 0.4, fontFace: F.MB, fontSize: 14, color: i === 3 ? COL.red : COL.ink, charSpacing: 3, anim: { fx: 'fade', delay: 100, dur: 400 } });
  T(t, { x: x + 1.15, y: y + 0.5, w: 4.7, h: 1.4, fontFace: F.S, fontSize: 18, color: COL.ink, anim: { fx: 'fade', delay: 0, dur: 400 } });
});
quelle('Vereinfachte Zusammenfassung; den Begriff „Mehrwert“ arbeitet Marx später im „Kapital“ (Bd. 1, 1867) aus.', false);
notes(`[SPRECHER B]
„Was ist nun die kommunistische Idee? Vereinfacht in vier Gedanken.“
(Klick) „Erstens: Klassen. Die Gesellschaft teilt sich in die, denen die Produktionsmittel gehören – Fabriken, Maschinen, Boden –, und die, die nur ihre Arbeitskraft besitzen und sie verkaufen müssen.“
(Klick) „Zweitens: Ausbeutung. Ein Arbeiter schafft an einem Tag mehr Wert, als er an Lohn bekommt. Den Unterschied behält der Besitzer. Marx nennt das später den ‚Mehrwert‘.“
(Klick) „Drittens: Krisen. Weil jeder Unternehmer möglichst viel produziert, aber die Arbeiter wenig verdienen, wird mehr hergestellt, als gekauft werden kann. Das führt immer wieder zu Wirtschaftskrisen – das System ist also nicht stabil.“
(Klick) „Viertens: das Ziel. Die Produktionsmittel sollen nicht mehr Einzelnen gehören, sondern der Gemeinschaft. Am Ende soll es keine Klassen mehr geben.“
„Wichtig für später: Was im 20. Jahrhundert in der Sowjetunion oder der DDR daraus gemacht wurde – Diktatur, Planwirtschaft, Unterdrückung –, ist ein eigenes Thema. Wir bleiben hier bei der ursprünglichen Idee.“`);

// 25 ── 1848 – Revolution ja, aber nicht in England
slide('DUNKEL', 'II · Der Beobachter');
teil('II · DER BEOBACHTER');
jahr(1848);
P(foto('kennington') ? IMG('kennington.jpg') : A('crowd.jpg'), { name: 'kennington', x: 0, y: 0, w: W, h: H, anim: { fx: 'fade', dur: 1600 } });
P(A('shade_bottom.png'), { x: 0, y: 2.6, w: W, h: 4.9 });
T('1848: Europa brennt. England nicht.', { x: 0.6, y: 4.0, w: 12, h: 1.0, fontFace: F.D, fontSize: 54, color: COL.paper });
T('London, 10. April 1848: Die Chartisten rufen zur Großkundgebung. Die Regierung stellt Tausende Hilfspolizisten auf. Die Menge geht friedlich nach Hause.', { x: 0.62, y: 5.05, w: 10.2, h: 1.0, fontFace: F.S, fontSize: 20, italic: true, color: COL.paper, anim: { fx: 'fade', click: true } });
quelle(foto('kennington') ? 'Bild: William Edward Kilburn, Chartisten-Versammlung auf dem Kennington Common, 10. April 1848 – eines der ersten Fotos einer Menschenmenge (gemeinfrei, Royal Collection).' : 'Grafik: Menschenmenge, symbolisch (eigene Darstellung).', true);
notes(`[SPRECHER B]
„Und dann scheint die Vorhersage wahr zu werden: 1848 brechen in ganz Europa Revolutionen aus – in Paris, Wien, Berlin, Mailand, Budapest.“
${foto('kennington') ? '„Nur ausgerechnet in England, dem Land der Fabriken, passiert nichts. Dieses Foto ist eines der ersten Fotos überhaupt, das eine Menschenmenge zeigt: die Chartisten-Kundgebung auf dem Kennington Common in London am 10. April 1848.“' : '„Nur ausgerechnet in England, dem Land der Fabriken, passiert nichts. Am 10. April 1848 versammeln sich die Chartisten auf dem Kennington Common in London. Die Veranstalter sprechen von Hunderttausenden, die Polizei zählt deutlich weniger. Übrigens: Von dieser Kundgebung stammt eines der allerersten Fotos einer Menschenmenge überhaupt.“'}
(Klick) „Die Regierung hatte das Schlimmste befürchtet und Tausende Hilfspolizisten vereidigt. Aber die Menge löste sich friedlich auf. Die Petition mit angeblich Millionen Unterschriften wurde im Parlament abgelehnt – und die Chartisten-Bewegung verlor danach an Kraft.“
„Engels selbst kämpft 1849 in Baden und der Pfalz bewaffnet für die Revolution in Deutschland. Sie wird von preußischen Truppen niedergeschlagen. Engels flieht über die Schweiz nach England – ins Exil.“`);

// 26 ── Der Kapitalist, der den Kommunismus bezahlte
slide('DUNKEL', 'II · Der Beobachter');
teil('II · DER BEOBACHTER');
jahr(1869);
P(IMG('engels_alt.jpg'), { name: 'engelsalt', x: 0.6, y: 0.95, w: 3.6, h: 4.5 });
T('Der Fabrikant, der den Kommunismus finanzierte', { x: 4.75, y: 0.95, w: 8, h: 1.7, fontFace: F.D, fontSize: 46, color: COL.paper });
const st26 = [['1850', 'Zurück in Manchester – wieder bei Ermen & Engels. 20 Jahre lang.'], ['1864', 'Teilhaber der Firma. Er reitet sogar bei der Fuchsjagd mit.'], ['350 £', 'pro Jahr zahlt er Marx ab 1869, damit der schreiben kann.'], ['1885/94', 'Nach Marx’ Tod gibt er Band 2 und 3 des „Kapitals“ heraus.']];
st26.forEach(([n, t], i) => {
  const y = 2.85 + i * 0.98;
  T(n, { x: 4.75, y, w: 2.2, h: 0.8, fontFace: F.D, fontSize: 38, color: COL.red, anim: { fx: 'float', click: i === 0, delay: i ? 350 : 0, dur: 500 } });
  T(t, { x: 7.05, y: y + 0.1, w: 5.7, h: 0.8, fontFace: F.S, fontSize: 18, color: COL.paper, anim: { fx: 'fade', delay: 0, dur: 400 } });
});
notes(`[SPRECHER B]
„Jetzt wird es paradox. Nach der gescheiterten Revolution braucht Engels Geld – und Marx, der mit seiner Familie in London in großer Armut lebt, erst recht.“
(Klick – Zeilen erscheinen nacheinander)
„1850 kehrt Engels nach Manchester zurück und arbeitet wieder im Familienunternehmen. 20 Jahre lang, obwohl er es hasst – er nennt es ‚hündischen Kommerz‘.“
„1864 wird er Teilhaber, also selbst Kapitalist. Er ist Mitglied in Clubs, reitet bei Fuchsjagden mit – und schickt gleichzeitig regelmäßig Geld an Marx.“
„1869 verkauft er seinen Anteil und zahlt Marx eine feste Rente von 350 Pfund im Jahr – damals ein gutes bürgerliches Einkommen. Ohne Engels’ Geld hätte Marx ‚Das Kapital‘ wohl kaum schreiben können.“
„Nach Marx’ Tod 1883 setzt Engels aus dessen chaotischen Notizen die Bände 2 und 3 des ‚Kapitals‘ zusammen. Er stirbt 1895 in London.“`);

// 27 ── Zwischenurteil II
slide('DUNKEL', 'II · Der Beobachter');
teil('II · DER BEOBACHTER · ZWISCHENURTEIL');
jahr(1848);
T('Zwischenurteil', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Revolutionen 1848 überall in Europa – aber nicht im Land der Fabriken.', { x: 0.62, y: 1.85, w: 11.5, h: 0.6, fontFace: F.S, fontSize: 20, italic: true, color: COL.ash });
prophCards('row', ['SICHTBAR', null, 'AUSGEBLIEBEN'], 2);
notes(`[SPRECHER B]
„Zweites Zwischenurteil – diesmal Prophezeiung drei: Die Revolution kommt, und zwar zuerst in England.“
(Klick – Stempel) „Das Urteil ist klar: ausgeblieben. 1848 gibt es Revolutionen in Frankreich, Deutschland, Österreich und Italien – aber nicht im am stärksten industrialisierten Land der Welt. Und auch später nie.“
„Die spannende Frage ist: Warum eigentlich nicht? Dafür müssen wir uns ansehen, wie das System auf die Krisen und die Arbeiterbewegung reagiert hat. Und damit übergebe ich an den dritten Teil.“`);

// =====================================================================
// TEIL III – DIE ANTWORT DES SYSTEMS (Sprecher C)
// =====================================================================
pres.addSection({ title: 'III · Die Antwort des Systems' });

// 28 ── Trenner III
slide('DUNKEL', 'III · Die Antwort des Systems');
P(IMG('krupp_werk.jpg'), { name: 'kruppwerk', x: 0, y: 0, w: W, h: H, anim: { fx: 'fade', dur: 1800 } });
P(A('shade_bottom.png'), { x: 0, y: 2.8, w: W, h: 4.7 });
jahr(1857);
T('III', { x: 0.5, y: 3.3, w: 3.7, h: 2.4, fontFace: F.S, fontSize: 160, color: COL.red });
T('DIE ANTWORT DES SYSTEMS', { x: 3.85, y: 4.1, w: 9.2, h: 1.2, fontFace: F.D, fontSize: 60, color: COL.paper, anim: { fx: 'wipe', delay: 300, dur: 900 } });
T('Der Kapitalismus zerbricht nicht – er verändert sich', { x: 3.9, y: 5.2, w: 9, h: 0.5, fontFace: F.S, fontSize: 22, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 300 } });
quelle(foto('krupp_werk') ? 'Bild: Gussstahlfabrik Friedrich Krupp, Essen, 19. Jahrhundert (gemeinfrei).' : 'Bild: Industriewerk im 19. Jahrhundert, 3D-Rendering (eigene Darstellung nach historischen Werksansichten).', true);
notes(`[SPRECHER C]
„Danke. Ich übernehme Teil drei: die Antwort des Systems. Wir wechseln jetzt von England nach Deutschland – denn hier kommt die Industrialisierung später, aber dafür mit voller Wucht.“
„Unsere Leitfrage für diesen Teil: Warum ist der Kapitalismus nicht zusammengebrochen, wie Engels erwartet hat? Die kurze Antwort: Er hat sich verändert – durch Krisen, durch Unternehmer und durch den Staat.“`);

// 29 ── Weltwirtschaftskrise 1857
slide('DUNKEL', 'III · Die Antwort des Systems');
teil('III · DIE ANTWORT DES SYSTEMS');
jahr(1857);
T('1857: die erste Weltwirtschaftskrise', { x: 0.6, y: 0.95, w: 12, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
const cities = [['NEW YORK', 'August 1857', 'Die Ohio Life Insurance and Trust Company bricht zusammen. Panik an der Börse.', 0.9], ['HAMBURG', 'November 1857', 'Kredite platzen, Handelshäuser gehen pleite. Die Stadt ist zahlungsunfähig.', 5.15], ['WIEN', 'Dezember 1857', 'Ein Sonderzug bringt Silber für 10 Millionen Mark Banco – Hamburg ist gerettet.', 9.4]];
cities.forEach(([c, d, t, x], i) => {
  R(pres.shapes.OVAL, { name: `stadt${i}`, x: x + 0.05, y: 2.55, w: 0.34, h: 0.34, fill: { color: COL.red }, line: { color: COL.paper, width: 1 }, anim: { fx: 'zoom', click: true, dur: 400 } });
  T(c, { x, y: 3.1, w: 3.4, h: 0.6, fontFace: F.D, fontSize: 36, color: COL.paper, anim: { fx: 'fade', delay: 0, dur: 400 } });
  T(d.toUpperCase(), { x, y: 3.75, w: 3.4, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.red, charSpacing: 3, anim: { fx: 'fade', delay: 0, dur: 400 } });
  T(t, { x, y: 4.15, w: 3.4, h: 1.6, fontFace: F.S, fontSize: 18, color: COL.ash, anim: { fx: 'fade', delay: 100, dur: 400 } });
  if (i < 2) R(pres.shapes.LINE, { name: `route${i}`, x: x + 0.5, y: 2.72, w: 3.75, h: 0, line: { color: COL.red, width: 2, dashType: 'dash', endArrowType: 'triangle' }, anim: { fx: 'wipe', delay: 100, dur: 600 } });
});
T('Krisen werden global – genau wie Engels und Marx es vorhergesagt hatten.', { x: 0.6, y: 6.05, w: 12, h: 0.5, fontFace: F.S, fontSize: 21, italic: true, color: COL.paper, anim: { fx: 'fade', click: true } });
quelle('Nach GEO Epoche „Beben in der Hansestadt“.', true);
notes(`[SPRECHER C]
„Zuerst zu den Krisen. 1857 erlebt die Welt etwas Neues: eine Wirtschaftskrise, die sich über Kontinente ausbreitet.“
(Klick) „Im August 1857 bricht in New York die Ohio Life Insurance and Trust Company zusammen, eine große Bank. Es folgt Panik an der Börse, Firmen gehen reihenweise pleite.“
(Klick) „Über die Handelsbeziehungen springt die Krise nach Europa, besonders nach Hamburg, wo Kaufleute stark mit Krediten gehandelt haben. Im November 1857 brechen dort Dutzende Handelshäuser zusammen. Senator Ernst Merck und andere suchen verzweifelt nach Geld.“
(Klick) „Die Rettung kommt aus Wien: Im Dezember fährt ein Sonderzug mit Silber im Wert von 10 Millionen Mark Banco nach Hamburg – der berühmte ‚Silberzug‘. Damit kann die Stadt ihre Schulden bedienen.“
(Klick) „Engels hat sich über diese Krise übrigens gefreut – er schreibt an Marx, sie tue ihm körperlich so gut wie ein Bad im Meer. Er hoffte, jetzt komme die Revolution. Sie kam wieder nicht. Aber eines stimmte: Krisen gehörten von nun an zum System dazu – und sie wurden global.“`);

// 30 ── Technik außer Kontrolle
slide('DUNKEL', 'III · Die Antwort des Systems');
teil('III · DIE ANTWORT DES SYSTEMS');
jahr(1866);
T('Technik außer Kontrolle', { x: 0.6, y: 0.95, w: 6, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
for (let i = 0; i < 107; i++) {
  const c = i % 12, r = Math.floor(i / 12);
  R(pres.shapes.OVAL, { name: `kx${i}`, x: 7.1 + c * 0.47, y: 1.15 + r * 0.6, w: 0.3, h: 0.3, fill: { color: i === 106 ? COL.red : 'CFC6B5' }, line: { type: 'none' }, anim: i === 0 ? { fx: 'wipe', click: false, dur: 1400 } : null });
}
// Gruppenanimation: alle Punkte zusammen einblenden (per Postprocessing zusammengefasst)
ANIM[SI].pop(); ANIM[SI].push({ name: 'kx*', fx: 'fade', click: false, delay: 0, dur: 30, cascade: 12 });
T('107', { x: 0.6, y: 2.05, w: 4, h: 1.5, fontFace: F.D, fontSize: 110, color: COL.red });
T('Dampfkesselexplosionen in Preußen zwischen 1857 und 1869.', { x: 0.62, y: 3.6, w: 5.6, h: 0.8, fontFace: F.S, fontSize: 21, italic: true, color: COL.paper });
T('1865 explodiert in Mannheim ein Brauereikessel. Ein Jahr später gründen Unternehmer einen Verein, der Kessel regelmäßig prüft.', { x: 0.62, y: 4.55, w: 5.6, h: 1.2, fontFace: F.M, fontSize: 14, color: COL.ash, anim: { fx: 'fade', click: true } });
T('Daraus wird der TÜV.', { x: 0.62, y: 5.85, w: 5.6, h: 0.6, fontFace: F.D, fontSize: 34, color: COL.paper, anim: { fx: 'wipe', click: true } });
quelle('Nach GEO Epoche „Technik außer Kontrolle“. Jeder Punkt = eine Explosion.', true);
notes(`[SPRECHER C]
„Ein zweites Beispiel, wie das System lernt – diesmal nicht bei der Wirtschaft, sondern bei der Technik.“
„Dampfmaschinen waren das Herz der Industrialisierung. Aber ihre Kessel standen unter enormem Druck – und explodierten immer wieder. Jeder Punkt hier ist eine Kesselexplosion: 107 allein in Preußen zwischen 1857 und 1869, oft mit vielen Toten.“
(Klick) „1865 explodiert in einer Brauerei in Mannheim ein Dampfkessel. Daraufhin gründen badische Unternehmer im Januar 1866 eine Gesellschaft zur Überwachung und Versicherung von Dampfkesseln. Unabhängige Fachleute prüfen jetzt regelmäßig die Kessel.“
(Klick) „Aus diesen Dampfkessel-Überwachungsvereinen wird später der TÜV – den kennt ihr heute von jeder Auto-Hauptuntersuchung.“
„Der Punkt für unsere Kernfrage: Die Industriegesellschaft beginnt, ihre eigenen Gefahren zu regulieren. Nicht durch Revolution, sondern durch Regeln.“`);

// 31 ── Krupp-Wachstum (native chart) + Ringe
slide('DUNKEL', 'III · Die Antwort des Systems');
teil('III · DIE ANTWORT DES SYSTEMS');
jahr(1887);
T('Das Prinzip Krupp', { x: 0.6, y: 0.95, w: 7, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Beschäftigte der Firma Krupp, Essen', { x: 0.62, y: 1.85, w: 7, h: 0.4, fontFace: F.S, fontSize: 18, italic: true, color: COL.ash });
S.addChart(pres.charts.BAR, [{ name: 'Beschäftigte', labels: ['1855', '1863', '1873', '1887', '1900', '1914'], values: [704, 4229, 12000, 13044, 27355, 70000] }], {
  objectName: 'kruppchart', x: 0.45, y: 2.35, w: 8.0, h: 4.45, barDir: 'col', barGapWidthPct: 45,
  chartColors: [COL.brick], showValue: true, dataLabelPosition: 'outEnd', dataLabelColor: COL.paper, dataLabelFontFace: '+mn-lt', dataLabelFontSize: 12, dataLabelFormatCode: '#,##0',
  catAxisLabelColor: 'A79E8F', catAxisLabelFontFace: '+mn-lt', catAxisLabelFontSize: 12, catAxisLineShow: false,
  valAxisHidden: true, valGridLine: { style: 'none' }, catGridLine: { style: 'none' }, showLegend: false,
});
fx('kruppchart', 'wipeup', { dur: 1200 });
P(R3('rings.png'), { name: '!!ringe', x: 8.95, y: 1.0, w: 3.9, h: 3.9, anim: { fx: 'zoom', click: true, dur: 900 } });
T('Drei nahtlose Radreifen: 1851 erfunden, 1875 als Markenzeichen eingetragen.', { x: 8.95, y: 5.0, w: 3.8, h: 1.2, fontFace: F.S, fontSize: 17, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 200 } });
quelle('Zahlen nach GEO Epoche „Das Prinzip Krupp“ (1873 und 1914 gerundet). 3D-Darstellung der Krupp-Ringe: eigene Visualisierung.', true);
notes(`[SPRECHER C]
„Jetzt zu den Unternehmern – und zu einem der berühmtesten: Alfred Krupp aus Essen.“
„Die Firma wurde 1811 von seinem Vater Friedrich gegründet, der Gussstahl herstellen wollte. Als der Vater 1826 mit nur 39 Jahren stirbt, ist das Unternehmen fast pleite – und Alfred, 14 Jahre alt, übernimmt.“
„Schaut auf das Diagramm: 1855 hat Krupp gerade einmal 704 Beschäftigte, 1863 schon über 4.000, 1873 rund 12.000. Nach der Gründerkrise stagniert das Wachstum kurz, aber 1900 sind es über 27.000 – und 1914 fast 70.000.“
(Klick) „Groß gemacht haben Krupp zwei Dinge: nahtlose Radreifen für Eisenbahnen – deshalb die drei Ringe im Firmenzeichen, eingetragen 1875 – und Kanonen. 1859 bestellt Preußen 300 Kanonenrohre für 200.000 Taler. Krupp wird zur ‚Waffenschmiede‘ des Reiches.“
„Aber auch Krupp gerät in Krisen: Nach dem Börsenkrach von 1873 hat er rund 22 Millionen Mark Schulden und muss von einem Bankenkonsortium mit 30 Millionen Mark gerettet werden.“`);

// 32 ── Fürsorge und Gehorsam
slide('DUNKEL', 'III · Die Antwort des Systems');
teil('III · DIE ANTWORT DES SYSTEMS');
jahr(1893);
if (foto('villa_huegel')) {
P(IMG('villa_huegel.jpg'), { name: 'villa', x: 6.95, y: 0, w: 6.38, h: H, anim: { fx: 'fade', dur: 1400 } });
P(A('fade_L_6p1_2p2.png'), { x: 6.1, y: 0, w: 2.2, h: 7.5 });
} else {
  P(A('bg_ember.jpg'), { name: 'villa', x: 6.95, y: 0, w: 6.38, h: H, sizing: { type: 'cover', w: 6.38, h: H }, anim: { fx: 'fade', dur: 1400 } });
  P(A('fade_L_6p1_2p2.png'), { x: 6.1, y: 0, w: 2.2, h: 7.5 });
  T('VILLA HÜGEL · ESSEN', { x: 7.9, y: 1.6, w: 4.8, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.ash, charSpacing: 4 });
  T('269', { x: 7.8, y: 1.9, w: 5, h: 2.6, fontFace: F.D, fontSize: 180, color: COL.paper, anim: { fx: 'zoom', delay: 400, dur: 900 } });
  T('Räume hat das Wohnhaus der Familie Krupp.', { x: 7.9, y: 4.85, w: 4.6, h: 0.8, fontFace: F.S, fontSize: 20, italic: true, color: COL.paper });
  T('Erbaut 1870–1873, direkt über dem Ruhrtal – weit weg vom Rauch der eigenen Fabrik.', { x: 7.9, y: 5.65, w: 4.6, h: 0.8, fontFace: F.M, fontSize: 12, color: COL.ash });
}
T('Fürsorge gegen Gehorsam', { x: 0.6, y: 0.95, w: 5.8, h: 1.7, fontFace: F.D, fontSize: 46, color: COL.paper });
const gives = ['Werkswohnungen und Siedlungen', 'Krankenkasse und Rente', 'Konsumläden, Schulen, Krankenhaus'];
const wants = ['Treue zur Firma, keine Gewerkschaft', 'Keine sozialdemokratische Politik', 'Wer streikt, fliegt – samt Wohnung'];
T('KRUPP GIBT', { x: 0.6, y: 2.75, w: 2.9, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.ash, charSpacing: 3 });
T('KRUPP VERLANGT', { x: 3.55, y: 2.75, w: 2.9, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.red, charSpacing: 3, anim: { fx: 'fade', click: true } });
gives.forEach((g, i) => T(g, { x: 0.6, y: 3.15 + i * 0.78, w: 2.75, h: 0.75, fontFace: F.S, fontSize: 17, color: COL.paper, anim: { fx: 'fade', delay: i * 150 } }));
wants.forEach((g, i) => T(g, { x: 3.55, y: 3.15 + i * 0.78, w: 2.75, h: 0.75, fontFace: F.S, fontSize: 17, color: COL.paper, anim: { fx: 'fade', delay: i ? 150 : 100 } }));
T('80 %', { x: 0.6, y: 5.6, w: 2.2, h: 1.0, fontFace: F.D, fontSize: 60, color: COL.red, anim: { fx: 'float', click: true } });
T('der Bewohner von Krupp-Siedlungen wählen 1893 nationalliberal – nicht sozialdemokratisch.', { x: 2.85, y: 5.7, w: 3.5, h: 1.0, fontFace: F.S, fontSize: 16, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 100 } });
quelle(foto('villa_huegel') ? 'Bild: Villa Hügel, Wohnsitz der Familie Krupp in Essen, erbaut 1870–1873, 269 Räume. Zahlen nach GEO Epoche.' : 'Zahlen nach GEO Epoche.', true);
notes(`[SPRECHER C]
„Krupp hatte eine eigene Antwort auf die ‚soziale Frage‘. Man nennt sie Paternalismus – der Unternehmer als strenger Vater.“
„Krupp gab seinen Arbeitern sehr viel: Werkswohnungen in eigenen Siedlungen, eine Betriebskrankenkasse, Renten, günstige Konsumläden, Schulen, ein Krankenhaus. Das war für die Zeit außergewöhnlich.“
(Klick) „Aber er verlangte dafür etwas: absolute Treue. Im ‚Generalregulativ‘ von 1872 legte er Regeln für seine Arbeiter fest. Gewerkschaften und sozialdemokratische Politik waren unerwünscht. Wer streikte, verlor nicht nur die Arbeit, sondern auch die Werkswohnung.“
(Klick) „Und es hat funktioniert: 1893 wählten über 80 Prozent der Bewohner der Krupp-Siedlungen nationalliberal – also nicht die Arbeiterpartei.“
${foto('villa_huegel') ? '„Im Hintergrund seht ihr Villa Hügel, Krupps Wohnhaus mit 269 Räumen. Fürsorge und Macht lagen hier eng beieinander. Alfred Krupp stirbt 1887.“' : '„Und während die Arbeiter in Werkswohnungen lebten, baute sich Alfred Krupp die Villa Hügel: 269 Räume, hoch über dem Ruhrtal, weit weg vom Rauch der eigenen Fabrik. Fürsorge und Macht lagen hier eng beieinander. Alfred Krupp stirbt 1887.“'}`);

// 33 ── Bismarck: Zuckerbrot und Peitsche
slide('PAPIER', 'III · Die Antwort des Systems');
teil('III · DIE ANTWORT DES SYSTEMS', false);
jahr(1889, false);
if (foto('bismarck')) P(IMG('bismarck.jpg'), { name: 'bismarck', x: 0.6, y: 0.95, w: 3.3, h: 4.4, anim: { fx: 'fade', dur: 1200 } });
else {
  R(pres.shapes.RECTANGLE, { name: 'bismarck', x: 0.6, y: 0.95, w: 3.3, h: 4.4, fill: { color: COL.ink }, line: { type: 'none' }, anim: { fx: 'fade', dur: 1000 } });
  T('B', { x: 0.6, y: 1.05, w: 3.3, h: 2.9, fontFace: F.S, fontSize: 210, color: COL.paper, align: 'center', valign: 'middle' });
  T('„Der Eiserne Kanzler“', { x: 0.75, y: 3.95, w: 3.0, h: 0.5, fontFace: F.S, fontSize: 18, italic: true, color: COL.ash, align: 'center' });
  T('1815–1898', { x: 0.75, y: 4.5, w: 3.0, h: 0.4, fontFace: F.M, fontSize: 11, color: COL.red, align: 'center', charSpacing: 3 });
}
T('OTTO VON BISMARCK', { x: 0.6, y: 5.45, w: 3.3, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.ashD, charSpacing: 3 });
T('Reichskanzler 1871–1890', { x: 0.6, y: 5.75, w: 3.3, h: 0.3, fontFace: F.M, fontSize: 10, color: '8A8275' });
T('Zuckerbrot und Peitsche', { x: 4.45, y: 0.95, w: 8.3, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.ink });
T('PEITSCHE', { x: 4.45, y: 2.2, w: 3.9, h: 0.35, fontFace: F.MB, fontSize: 13, color: COL.red, charSpacing: 4, anim: { fx: 'fade', click: true } });
T('1878–1890', { x: 4.45, y: 2.6, w: 3.9, h: 0.9, fontFace: F.D, fontSize: 48, color: COL.ink, anim: { fx: 'fade', delay: 100 } });
T('Sozialistengesetz: Verbot sozialdemokratischer Vereine, Zeitungen und Versammlungen.', { x: 4.45, y: 3.55, w: 3.9, h: 1.3, fontFace: F.S, fontSize: 18, color: COL.ink, anim: { fx: 'fade', delay: 100 } });
T('ZUCKERBROT', { x: 8.85, y: 2.2, w: 3.9, h: 0.35, fontFace: F.MB, fontSize: 13, color: COL.ashD, charSpacing: 4, anim: { fx: 'fade', click: true } });
[['1883', 'Krankenversicherung'], ['1884', 'Unfallversicherung'], ['1889', 'Invaliditäts- und Altersversicherung']].forEach(([y, t], i) => {
  T(y, { x: 8.85, y: 2.6 + i * 0.85, w: 1.3, h: 0.7, fontFace: F.D, fontSize: 34, color: COL.ink, anim: { fx: 'float', delay: i * 200, dur: 500 } });
  T(t, { x: 10.15, y: 2.72 + i * 0.85, w: 2.6, h: 0.7, fontFace: F.S, fontSize: 17, color: COL.ink, anim: { fx: 'fade', delay: 0, dur: 400 } });
});
T('Ergebnis: Die erste staatliche Sozialversicherung der Welt – und eine SPD, die trotzdem wächst. 1890 wird sie nach Stimmen stärkste Partei.', { x: 4.45, y: 5.35, w: 8.3, h: 1.0, fontFace: F.S, fontSize: 20, italic: true, color: COL.red, anim: { fx: 'fade', click: true } });
quelle(foto('bismarck') ? 'Bild: Otto von Bismarck, Fotografie 1890 (Bundesarchiv, Bild 146-2005-0057, CC BY-SA 3.0 DE).' : 'Sozialgesetzgebung des Deutschen Reiches 1883–1889; Sozialistengesetz 1878–1890.', false);
notes(`[SPRECHER C]
„Die dritte Antwort kommt vom Staat. Reichskanzler Otto von Bismarck fürchtete die wachsende Sozialdemokratie – die Partei, die sich auf Marx und Engels berief.“
(Klick) „Seine erste Reaktion war die Peitsche: das Sozialistengesetz von 1878. Sozialdemokratische Vereine, Zeitungen und Versammlungen wurden verboten, viele Funktionäre ausgewiesen. Das Gesetz galt bis 1890.“
(Klick) „Gleichzeitig aber das Zuckerbrot: Bismarck führte die erste staatliche Sozialversicherung der Welt ein – 1883 die Krankenversicherung, 1884 die Unfallversicherung und 1889 die Invaliditäts- und Altersversicherung. Bismarck sagte ganz offen, er wolle die Arbeiter damit an den Staat binden und der Sozialdemokratie das Wasser abgraben.“
(Klick) „Das Ergebnis ist doppelt: Die Arbeiter bekamen echte Sicherheit – die Grundlage unseres heutigen Sozialstaats. Aber die Sozialdemokratie wuchs trotzdem und wurde 1890 nach Stimmen stärkste Partei. Allerdings: Sie wollte immer mehr über Wahlen und Reformen ans Ziel, nicht über die Barrikade.“`);

// 34 ── England reformiert
slide('DUNKEL', 'III · Die Antwort des Systems');
teil('III · DIE ANTWORT DES SYSTEMS');
jahr(1847);
T('Auch England lernt', { x: 0.6, y: 0.95, w: 7.5, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Höchstarbeitszeit pro Tag nach den Fabrikgesetzen', { x: 0.62, y: 1.85, w: 7.5, h: 0.4, fontFace: F.S, fontSize: 18, italic: true, color: COL.ash });
S.addChart(pres.charts.BAR, [{ name: 'Stunden', labels: ['vorher: Kinder & Erwachsene', '1833: Jugendliche 14–18', '1833: Kinder 9–13', '1844: Kinder unter 13', '1847: Frauen & Jugendliche'], values: [14, 12, 9, 6.5, 10] }], {
  objectName: 'fabrikchart', x: 0.45, y: 2.35, w: 7.4, h: 3.95, barDir: 'bar', barGapWidthPct: 40,
  chartColors: [COL.brick], showValue: true, dataLabelPosition: 'outEnd', dataLabelColor: COL.paper, dataLabelFontFace: '+mn-lt', dataLabelFontSize: 12, dataLabelFormatCode: '0.#" h"',
  catAxisLabelColor: 'CFC6B5', catAxisLabelFontFace: '+mn-lt', catAxisLabelFontSize: 11, catAxisLineShow: false, catAxisOrientation: 'maxMin',
  valAxisHidden: true, valAxisMinVal: 0, valAxisMaxVal: 16, valGridLine: { style: 'none' }, catGridLine: { style: 'none' }, showLegend: false,
});
fx('fabrikchart', 'wipe', { dur: 1200 });
T('Unter 9 Jahren: Fabrikarbeit verboten (1833).', { x: 0.62, y: 6.35, w: 7.4, h: 0.4, fontFace: F.MB, fontSize: 12, color: COL.red });
if (foto('cholera')) P(IMG('cholera.jpg'), { name: 'cholera', x: 8.55, y: 0.95, w: 4.2, h: 4.2, anim: { fx: 'fade', click: true, dur: 1000 } });
else {
  R(pres.shapes.RECTANGLE, { name: 'cholera', x: 8.55, y: 0.95, w: 4.2, h: 4.2, fill: { color: '221F1B' }, line: { color: '3A3631', width: 1 }, anim: { fx: 'fade', click: true, dur: 1000 } });
  T('CHOLERA IN ENGLAND', { x: 8.85, y: 1.2, w: 3.6, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.red, charSpacing: 4 });
  ['1832', '1849', '1854', '1866'].forEach((y, i) => T(y, { x: 8.85, y: 1.6 + i * 0.82, w: 3.6, h: 0.8, fontFace: F.D, fontSize: 50, color: i === 1 ? COL.paper : '8A8275', anim: { fx: 'float', delay: 150, dur: 400 } }));
}
T('Cholera trifft auch die Reichen. Also baut die Stadt Kanäle und Wasserleitungen.', { x: 8.55, y: 5.3, w: 4.2, h: 1.1, fontFace: F.S, fontSize: 17, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 200 } });
quelle(foto('cholera') ? 'Factory Acts 1833, 1844, 1847 (Ten Hours Act). Bild: „A Court for King Cholera“, Punch, 1852 (gemeinfrei).' : 'Factory Acts 1833, 1844, 1847 (Ten Hours Act). Cholera-Epidemien in England 1831/32, 1848/49, 1853/54, 1866.', true);
notes(`[SPRECHER C]
„Und England? Auch hier lenkt der Staat ein – Schritt für Schritt.“
„Das Diagramm zeigt die erlaubte tägliche Höchstarbeitszeit. Vorher arbeiteten Kinder wie Erwachsene oft 12 bis 14 Stunden. Der Factory Act von 1833 verbietet Fabrikarbeit für Kinder unter neun Jahren. Neun- bis Dreizehnjährige dürfen höchstens 9 Stunden am Tag und 48 Stunden pro Woche arbeiten, Vierzehn- bis Achtzehnjährige höchstens 12 Stunden am Tag und 69 pro Woche. Und – ganz wichtig – es gibt erstmals Fabrikinspektoren, die das kontrollieren.“
„1844 werden Kinder unter 13 auf sechseinhalb Stunden begrenzt. 1847 kommt das Zehnstundengesetz für Frauen und Jugendliche.“
(Klick) „Und dann die Cholera: Die Karikatur von 1852 zeigt einen Hinterhof voller Dreck, über dem der ‚König Cholera‘ thront. Cholera macht keinen Unterschied zwischen Arm und Reich. Engels selbst schreibt Jahrzehnte später, gerade die Angst vor Seuchen habe die Bürger dazu gebracht, Abwasserkanäle und Wasserleitungen zu bauen. Die Lebensbedingungen in den Städten verbessern sich messbar.“`);

// 35 ── Wohlstand: Zahlen
slide('DUNKEL', 'III · Die Antwort des Systems');
teil('III · DIE ANTWORT DES SYSTEMS');
jahr(1913);
T('Und die Löhne?', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Deutschland im Zeitalter der Hochindustrialisierung', { x: 0.62, y: 1.85, w: 11, h: 0.4, fontFace: F.S, fontSize: 18, italic: true, color: COL.ash });
const big = [['×2', 'REALLÖHNE', 'Was sich ein Arbeiter von seinem Lohn kaufen kann, hat sich 1871–1913 fast verdoppelt.'], ['+300 %', 'EXPORTE', 'Deutsche Ausfuhren wachsen 1872–1913 um mehr als das Dreifache.'], ['×75', 'ESSEN', '1803: 3.500 Einwohner. 1910: rund 75-mal so viele – dank Kohle und Krupp.']];
big.forEach(([n, k, t], i) => {
  const x = 0.6 + i * 4.14;
  T(n, { x, y: 2.55, w: 3.95, h: 1.6, fontFace: F.D, fontSize: 88, color: i === 0 ? COL.red : COL.paper, anim: { fx: 'float', click: true, dur: 700 } });
  T(k, { x, y: 4.3, w: 3.8, h: 0.35, fontFace: F.MB, fontSize: 13, color: i === 0 ? COL.red : COL.ash, charSpacing: 4, anim: { fx: 'fade', delay: 100 } });
  T(t, { x, y: 4.75, w: 3.65, h: 1.5, fontFace: F.S, fontSize: 18, color: COL.paper, anim: { fx: 'fade', delay: 100 } });
});
quelle('Nach Schulbuch „Fortschritt und Krise: Die moderne Industriegesellschaft 1880–1930“ (Kapitel Zweite Industrielle Revolution).', true);
notes(`[SPRECHER C]
„Und jetzt die entscheidende Zahl für Prophezeiung zwei – werden die Arbeiter immer ärmer?“
(Klick) „Die Reallöhne – also das, was man sich vom Lohn tatsächlich kaufen kann – haben sich in Deutschland zwischen 1871 und 1913 fast verdoppelt. Das Leben blieb hart, die Arbeitstage lang. Aber der Trend ging nach oben, nicht nach unten.“
(Klick) „Dahinter steht ein gewaltiges Wachstum: Die deutschen Exporte stiegen zwischen 1872 und 1913 um mehr als 300 Prozent. Neue Industrien wie Chemie und Elektrotechnik entstanden – Firmen wie AEG.“
(Klick) „Und Städte wie Essen explodierten so wie früher Manchester: 1803 lebten dort etwa 3.500 Menschen, 1910 rund 75-mal so viele.“`);

// 36 ── Zwischenurteil III
slide('DUNKEL', 'III · Die Antwort des Systems');
teil('III · DIE ANTWORT DES SYSTEMS · ZWISCHENURTEIL');
jahr(1913);
T('Zwischenurteil', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Reformen, Sozialversicherung, steigende Löhne – zumindest in Europa.', { x: 0.62, y: 1.85, w: 11.5, h: 0.6, fontFace: F.S, fontSize: 20, italic: true, color: COL.ash });
prophCards('row', ['SICHTBAR', 'WIDERLEGT', 'AUSGEBLIEBEN'], 1);
notes(`[SPRECHER C]
„Drittes Zwischenurteil: Prophezeiung zwei – die Arbeiter werden immer ärmer.“
(Klick – Stempel) „Für Europa bis 1913 ist sie widerlegt. Die Löhne stiegen, Kinderarbeit wurde zurückgedrängt, es gab Krankenversicherung und Rente.“
„Engels selbst hat das übrigens im Alter teilweise zugegeben. Im Vorwort zu einer Neuauflage seines Buches 1892 schreibt er, viele der schlimmsten Zustände von 1844 seien inzwischen beseitigt.“
„Damit haben wir alle drei Prophezeiungen einmal geprüft. Jetzt kommen wir zum Finale – und da machen wir den Vortrag wieder zu dritt.“`);

// =====================================================================
// FINALE
// =====================================================================
pres.addSection({ title: 'Finale' });

// 37 ── Das Urteil
slide('GLUT', 'Finale');
teil('FINALE · DAS URTEIL');
jahr(1917);
T('Das Urteil', { x: 0.6, y: 0.95, w: 11, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.paper });
T('Mit dem Blick bis heute fällt es differenzierter aus.', { x: 0.62, y: 1.85, w: 11.5, h: 0.6, fontFace: F.S, fontSize: 20, italic: true, color: COL.ash });
prophCards('row', ['TEILWEISE', 'WIDERLEGT', 'WOANDERS'], -1);
// Final: alle drei Stempel klickbar
['!!p0_urteil', '!!p1_urteil', '!!p2_urteil'].forEach(n => fx(n, 'stamp', { click: true, dur: 450 }));
notes(`[SPRECHER A]
„Wir fällen jetzt das endgültige Urteil – mit dem Wissen von heute.“
(Klick) „Prophezeiung eins, die Spaltung in zwei Lager: teilweise. Die Gegensätze zwischen Arm und Reich gibt es bis heute. Aber statt nur zwei Klassen entstand eine breite Mittelschicht – Angestellte, Beamte, Facharbeiter.“
[SPRECHER B]
(Klick) „Prophezeiung zwei, die Verelendung: in Europa falsch. Die Löhne stiegen, der Sozialstaat entstand. Allerdings – und dazu kommen wir gleich – sind die harten Arbeitsbedingungen nicht verschwunden. Sie sind teilweise nur gewandert.“
[SPRECHER C]
(Klick) „Prophezeiung drei, die Revolution in England: Sie kam nie. Die erste Revolution, die sich auf Marx und Engels berief, fand 1917 statt – ausgerechnet in Russland, einem Agrarland mit wenig Industrie. Also nicht dort, wo Engels sie erwartet hatte, und mit Folgen, die er sich nicht vorgestellt hat: einer Diktatur.“`);

// 38 ── Paradox / Antwort auf Kernfrage
slide('DUNKEL', 'Finale');
teil('FINALE · ANTWORT AUF DIE KERNFRAGE');
jahr(1917);
T('Hatte Engels trotzdem recht?', { x: 0.6, y: 0.95, w: 12, h: 1.0, fontFace: F.D, fontSize: 46, color: COL.ash });
T('Er lag falsch –', { x: 0.6, y: 2.05, w: 12, h: 1.3, fontFace: F.D, fontSize: 84, color: COL.paper, anim: { fx: 'fade', click: true } });
T('auch weil man ihn ernst genommen hat.', { x: 0.6, y: 3.2, w: 12.2, h: 2.0, fontFace: F.D, fontSize: 58, color: COL.red, anim: { fx: 'fade', click: true, dur: 900 } });
T('Die Angst vor der Revolution brachte Fabrikgesetze, Sozialversicherung, Gewerkschaften und das Wahlrecht. Seine Diagnose war richtig – seine Prognose hat die Welt selbst verhindert.', { x: 0.62, y: 5.45, w: 11.4, h: 1.2, fontFace: F.S, fontSize: 20, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 400, dur: 900 } });
notes(`[SPRECHER A]
„Zurück zu unserer Kernfrage: Engels sagte die Revolution voraus, sie kam nie. Hatte er trotzdem recht?“
(Klick) „Unsere Antwort: Er lag mit der Vorhersage falsch –“
(Klick) „– aber auch deshalb, weil man ihn ernst genommen hat.“
„Bismarck hat die Sozialversicherung ausdrücklich eingeführt, um der Sozialdemokratie zu schaden. Unternehmer wie Krupp haben Wohnungen und Kassen gebaut, damit ihre Arbeiter keine Revolutionäre werden. Die Arbeiterbewegung selbst hat Gewerkschaften gegründet, Streiks geführt und das Wahlrecht erkämpft.“
„Man kann also sagen: Seine Diagnose – dass der Kapitalismus ohne Regeln Menschen zerstört – war richtig. Seine Prognose, dass das System daran zerbricht, hat die Welt selbst verhindert. Indem sie sich verändert hat. Ein bisschen wie eine Warnung, die nur deshalb nicht eintrifft, weil alle sie gehört haben.“`);

// 39 ── Heute: Rana Plaza
slide('DUNKEL', 'Finale');
teil('FINALE · DIE SCHLOTE HEUTE');
jahr(2013);
if (foto('rana_plaza')) P(IMG('rana_plaza.jpg'), { name: 'ranaplaza', x: 0, y: 0, w: W, h: H, anim: { fx: 'fade', dur: 1600 } });
else {
  // acht Stockwerke, die oberen kippen weg
  for (let f = 0; f < 8; f++) {
    const tilt = f < 4 ? 0 : (f - 3) * 1.8, dx = f < 4 ? 0 : (f - 3) * 0.07;
    R(pres.shapes.RECTANGLE, { name: `rp${f}`, x: 8.6 + dx, y: 3.05 - f * 0.25, w: 3.3, h: 0.19, rotate: tilt, fill: { color: f >= 4 ? COL.brick : '4A453E' }, line: { type: 'none' }, anim: { fx: 'wipe', delay: f ? 90 : 300, dur: 250 } });
  }
  T('8 STOCKWERKE', { x: 8.6, y: 3.3, w: 3.6, h: 0.3, fontFace: F.MB, fontSize: 11, color: COL.ash, charSpacing: 4 });
}
P(A('shade_bottom.png'), { x: 0, y: 2.4, w: W, h: 5.1 });
T('24. April 2013. Savar, Bangladesch.', { x: 0.6, y: 3.7, w: 12, h: 0.9, fontFace: F.D, fontSize: 54, color: COL.paper });
T('Das Fabrikgebäude Rana Plaza stürzt ein. Darin: Textilfabriken, die Kleidung für Europa nähen.', { x: 0.62, y: 4.65, w: 10.5, h: 0.9, fontFace: F.S, fontSize: 22, italic: true, color: COL.paper });
T('1.134', { x: 0.6, y: 5.45, w: 3.2, h: 1.2, fontFace: F.D, fontSize: 80, color: COL.red, anim: { fx: 'float', click: true } });
T('Tote', { x: 3.55, y: 5.95, w: 3, h: 0.5, fontFace: F.MB, fontSize: 16, color: COL.paper, charSpacing: 4, anim: { fx: 'fade', delay: 100 } });
quelle(foto('rana_plaza') ? 'Bild: Rana Plaza nach dem Einsturz, Savar 2013 (Wikimedia Commons, CC BY-SA).' : 'Grafik: das achtstöckige Gebäude, schematisch (eigene Darstellung).', true);
notes(`[SPRECHER B]
„Und heute? Ist das alles Geschichte?“
„Am 24. April 2013 stürzt in Savar bei Dhaka in Bangladesch das Gebäude Rana Plaza ein. Am Vortag waren Risse in den Wänden entdeckt worden. Trotzdem wurden die Näherinnen und Näher zur Arbeit geschickt.“
(Klick) „1.134 Menschen sterben, über 2.000 werden verletzt. In dem Gebäude saßen Textilfabriken, die für bekannte Modemarken auch in Europa produzierten.“
„Baumwolle, Textilfabriken, extreme Arbeitszeiten, niedrige Löhne, Einsturzgefahr – das klingt erschreckend nach Manchester 1842. Die Schlote stehen heute nur woanders. Als Reaktion wurden Sicherheitsabkommen geschlossen, und in Deutschland gilt seit 2023 das Lieferkettengesetz, das Unternehmen für Arbeitsbedingungen bei ihren Zulieferern mitverantwortlich macht – wieder eine Antwort des Systems.“`);

// 40 ── Engels in Manchester heute
slide('DUNKEL', 'Finale');
teil('FINALE · DIE SCHLOTE HEUTE');
jahr(2017);
P(IMG('engels_statue.jpg'), { name: 'statue', x: 6.95, y: 0, w: 6.38, h: H, anim: { fx: 'fade', dur: 1400 } });
P(A('fade_L_6p1_2p2.png'), { x: 6.1, y: 0, w: 2.2, h: 7.5 });
T('Engels ist zurück in Manchester', { x: 0.6, y: 0.95, w: 6.2, h: 1.7, fontFace: F.D, fontSize: 46, color: COL.paper });
T('2017 wird eine Engels-Statue aus der Sowjetzeit von der Ukraine nach Manchester gebracht und vor einem Kulturzentrum aufgestellt.', { x: 0.62, y: 2.85, w: 5.6, h: 1.5, fontFace: F.S, fontSize: 21, italic: true, color: COL.paper, anim: { fx: 'fade', delay: 200 } });
T('Ein Denkmal für einen Kommunisten – mitten in einer kapitalistischen Stadt. Darüber wird bis heute gestritten.', { x: 0.62, y: 4.55, w: 5.6, h: 1.3, fontFace: F.M, fontSize: 15, color: COL.ash, anim: { fx: 'fade', click: true } });
quelle(foto('engels_statue') ? 'Bild: Engels-Statue vor dem Kulturzentrum HOME, Manchester (Wikimedia Commons, CC BY-SA).' : 'Bild: Friedrich Engels, Fotografie 1877 (gemeinfrei).', true);
notes(`[SPRECHER C]
„Und noch ein letzter Blick nach Manchester. Im Jahr 2017 hat der Künstler Phil Collins eine alte Engels-Statue aus der Sowjetzeit, die in einem ukrainischen Dorf abgebaut worden war, nach Manchester bringen lassen. Seitdem steht sie vor dem Kulturzentrum HOME – ganz in der Nähe der Viertel, die Engels einst beschrieben hat.“
(Klick) „Natürlich ist das umstritten: Kann man einen Mann ehren, auf dessen Ideen sich später Diktaturen berufen haben? Andere sagen: Er hat als einer der Ersten genau hingeschaut, wo andere weggesehen haben – und genau dafür steht er hier.“`);

// 41 ── Schluss: 05:30
slide('DUNKEL', 'Finale', { trans: { type: 'morph', dur: 2000 } });
jahr('HEUTE');
P(R3('bell.png'), { name: '!!glocke', x: 7.2, y: 0.35, w: 6.4, h: 6.4 });
T('05:30', { name: '!!uhr', x: 0.6, y: 1.25, w: 7.5, h: 2.9, fontFace: F.D, fontSize: 210, color: COL.paper, charSpacing: 2 });
T('Irgendwo auf der Welt läutet jetzt eine Fabrikglocke.', { x: 0.65, y: 4.3, w: 7.0, h: 1.0, fontFace: F.S, fontSize: 26, italic: true, color: COL.ash, anim: { fx: 'fade', delay: 400, dur: 1200 } });
T('Hatte Engels recht? Eure Abstimmung.', { x: 0.65, y: 5.55, w: 7.2, h: 0.5, fontFace: F.MB, fontSize: 18, color: COL.red, charSpacing: 2, anim: { fx: 'fade', click: true, dur: 800 } });
T('Vielen Dank für eure Aufmerksamkeit.', { x: 0.65, y: 6.2, w: 7.2, h: 0.4, fontFace: F.M, fontSize: 13, color: COL.ash, anim: { fx: 'fade', delay: 300 } });
notes(`[SPRECHER A]
„Wir haben mit einer Uhrzeit angefangen. Halb sechs, Manchester, 1842.“
„Irgendwo auf der Welt läutet auch jetzt, in diesem Moment, eine Fabrikglocke. Vielleicht in Bangladesch, vielleicht in Vietnam. Für die Kleidung, die wir tragen.“
(Klick) „Deshalb zum Schluss noch einmal die Abstimmung vom Anfang: Wer findet nach diesem Vortrag, dass Engels in einem wichtigen Punkt recht hatte? Hand hoch. … Und wer findet, dass er sich im Wesentlichen geirrt hat? …“
„Vielleicht ist die beste Antwort: Er hatte recht damit, hinzuschauen. Das können wir heute auch.“
„Vielen Dank für eure Aufmerksamkeit. Wir freuen uns auf eure Fragen.“`);

// 42 ── Quellen
slide('PAPIER', 'Finale', { trans: { type: 'fade', dur: 800 } });
T('Quellen', { x: 0.6, y: 0.6, w: 11, h: 0.9, fontFace: F.D, fontSize: 40, color: COL.ink });
const q1 = [
  'Schulbuch-Kapitel „Fortschritt und Krise: Die moderne Industriegesellschaft 1880–1930“, S. 94–115.',
  'GEO Epoche: „Im Schatten der Schlote“ (S. 72–85), „Beben in der Hansestadt“ (S. 86–87), „Das Prinzip Krupp“ (S. 98–111), „Technik außer Kontrolle“ (S. 112–113).',
  'Friedrich Engels: Die Lage der arbeitenden Klasse in England. Leipzig 1845; Vorwort zur Neuauflage 1892.',
  'Karl Marx, Friedrich Engels: Manifest der Kommunistischen Partei. London 1848.',
  'Tristram Hunt: The Frock-Coated Communist. The Revolutionary Life of Friedrich Engels. London 2009.',
  'Deutsches Historisches Museum, LeMO: Sozialgesetzgebung; Sozialistengesetz (dhm.de/lemo).',
  'Internationale Arbeitsorganisation (ILO): The Rana Plaza Accident and its aftermath (ilo.org).',
];
const CRED = [['engels_alt', 'F. Engels, Fotografie 1877'], ['marx', 'K. Marx (J. J. E. Mayall, 1875)'], ['kersal', 'W. Wyld, Manchester from Kersal Moor (1852)'], ['powerloom', 'T. Allom, Power loom weaving (1835)'], ['peterloo', 'R. Carlile, Peterloo (1819)'], ['kennington', 'W. E. Kilburn, Kennington Common (1848)'], ['manifest', 'Titelblatt Manifest (1848)'], ['annan', 'T. Annan, Glasgow (1868)'], ['kind', 'L. W. Hine, Kinderarbeit (um 1910)'], ['cholera', 'Punch, A Court for King Cholera (1852)'], ['krupp_werk', 'Krupp-Werk Essen'], ['villa_huegel', 'Villa Hügel'], ['bismarck', 'O. v. Bismarck (Bundesarchiv, CC BY-SA 3.0 DE)'], ['rana_plaza', 'Rana Plaza 2013 (CC BY-SA)'], ['engels_statue', 'Engels-Statue Manchester (CC BY-SA)']].filter(([k]) => foto(k)).map(([, t]) => t);
const R3D = ['Fabrikglocke', 'Schlote', 'Buch', 'Krupp-Ringe'].concat(foto('kind') ? [] : ['Garnspulen'], foto('powerloom') ? [] : ['Zahnräder'], foto('kersal') ? [] : ['Industriestadt'], foto('krupp_werk') ? [] : ['Industriewerk']);
const q2 = [
  'Fotos und historische Abbildungen (Wikimedia Commons, gemeinfrei sofern nicht anders angegeben): ' + CRED.join('; ') + '.',
  '3D-Modelle (' + R3D.join(', ') + '), Diagramme und Grafiken: eigene Erstellung.',
];
T(q1.map((t, i) => ({ text: t, options: { breakLine: i < q1.length - 1 } })), { x: 0.6, y: 1.6, w: 6.0, h: 5.3, fontFace: F.M, fontSize: 10.5, color: COL.ink, paraSpaceAfter: 7 });
T(q2.map((t, i) => ({ text: t, options: { breakLine: i < q2.length - 1 } })), { x: 7.0, y: 1.6, w: 5.75, h: 5.3, fontFace: F.M, fontSize: 10.5, color: COL.ink, paraSpaceAfter: 7 });
notes('Quellenfolie – nur bei Nachfragen zeigen.');

// ---------- Schreiben ----------
(async () => {
  await pres.writeFile({ fileName: OUT });
  await applyTheme(OUT, THEME);
  fs.writeFileSync(OUT.replace(/\.pptx$/, '.anim.json'), JSON.stringify({ anim: ANIM, trans: TRANS }, null, 1));
  console.log('geschrieben', OUT, SI + 1, 'Folien');
})();
