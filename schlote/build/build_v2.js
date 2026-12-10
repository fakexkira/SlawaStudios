// Präsentation v2 „Im Schatten der Schlote“: jede Folie = Ich-Perspektive-Szene (zwei Videos: Bewegung + nahtlose Schleife) + Cutscene-HUD.
// Aufruf: node build_v2.js deck_v2_raw.pptx   → danach python3 postprocess_v2.py deck_v2_raw.pptx ../Im_Schatten_der_Schlote.pptx
const pptxgen = require('pptxgenjs');
const fs = require('fs'), path = require('path');
const SL = require('./slides_v2.js');

const OUT = process.argv[2] || 'deck_v2_raw.pptx';
const FILM = path.join(__dirname, '..', 'film', 'out');
const HUD = f => path.join(__dirname, 'hud', f);
const F = { D: 'Big Shoulders Display Black', S: 'IM FELL English', M: 'IBM Plex Mono', MB: 'IBM Plex Mono SemiBold' };
const COL = { soot: '0A0807', paper: 'E8E1D3', ash: 'A79E8F', ashD: '6E675D', red: 'D2321F', brass: 'C39A5B', ember: 'E0802F' };
const VERD = { '?': COL.ashD, SICHTBAR: COL.red, AUSGEBLIEBEN: COL.brass, WIDERLEGT: COL.ash, TEILWEISE: COL.ember, WOANDERS: COL.red };
const PROPH = ['Die Gesellschaft spaltet sich in zwei feindliche Lager.', 'Die Arbeiter werden immer ärmer.', 'Die Revolution kommt – zuerst in England.'];
const W = 13.333, H = 7.5, BT = 0.62, BB = 0.78;

const pres = new pptxgen();
pres.layout = 'LAYOUT_WIDE';
pres.title = 'Im Schatten der Schlote';
pres.subject = 'Friedrich Engels, Manchester und die kommunistische Idee';
pres.author = 'Referat Geschichte';
pres.theme = { headFontFace: F.D, bodyFontFace: F.M };
pres.defineSlideMaster({ title: 'FILM', background: { color: '000000' } });

const SPEC = [];
let S, FXL, NAMES;
const b64 = f => 'image/png;base64,' + fs.readFileSync(f).toString('base64');
function nm(base) { let n = base, k = 1; while (NAMES.has(n)) n = base + '_' + (++k); NAMES.add(n); return n; }
function fx(name, effect, delay, o = {}) { FXL.push({ name, fx: effect, delay, dur: o.dur || 700, click: !!o.click }); }
function T(text, o, effect, delay, eo) {
  const name = nm(o.name || 'txt'); S.addText(text, Object.assign({ isTextBox: true, margin: 0, valign: 'top', fontFace: F.M, color: COL.paper }, o, { objectName: name }));
  if (effect) fx(name, effect, delay, eo); return name;
}
function R(o, effect, delay, eo) {
  const name = nm(o.name || 'form'); S.addShape(o.shape || pres.shapes.RECTANGLE, Object.assign({ line: { type: 'none' } }, o, { objectName: name }));
  if (effect) fx(name, effect, delay, eo); return name;
}
function P(file, o, effect, delay) { const name = nm(o.name || 'bild'); S.addImage(Object.assign({ path: file }, o, { objectName: name })); if (effect) fx(name, effect, delay); return name; }

function hudBars(d) {
  R({ name: 'balken_oben', x: 0, y: 0, w: W, h: BT, fill: { color: '000000' } });
  R({ name: 'balken_unten', x: 0, y: H - BB, w: W, h: BB, fill: { color: '000000' } });
  R({ name: 'ortsmarke', x: 0.45, y: 0.19, w: 0.09, h: 0.09, fill: { color: COL.red } });
  T(d.place, { name: 'ort', x: 0.62, y: 0.12, w: 6.2, h: 0.22, fontFace: F.MB, fontSize: 10.5, charSpacing: 2 });
  T(d.time, { name: 'zeit', x: 0.62, y: 0.33, w: 6.2, h: 0.2, fontSize: 9, color: COL.red, charSpacing: 2 });
  if (d.chap) T(d.chap, { name: 'kapitel', x: 4.2, y: 0.23, w: 3.75, h: 0.2, fontSize: 8, color: COL.ash, align: 'center', charSpacing: 1 });
  if (d.sub) T(d.sub, { name: 'untertitel', x: 1.1, y: H - BB + 0.12, w: W - 2.2, h: 0.56, fontFace: F.S, italic: true, fontSize: 19, align: 'center', valign: 'middle' }, 'fade', 600, { dur: 900 });
  if (d.src) T(d.src, { name: 'quelle', x: 0.45, y: H - 0.17, w: 9, h: 0.14, fontSize: 6.5, color: COL.ashD });
  if (d.quest) {
    const anim = d.questNew ? 'fade' : null;
    T('QUEST-TAGEBUCH', { name: 'quest_titel', x: 8.0, y: 0.235, w: 1.45, h: 0.16, fontSize: 7, color: COL.ashD, align: 'right', charSpacing: 2 }, anim, 2600);
    d.quest.forEach((v, i) => {
      const x = 9.58 + i * 1.22, c = VERD[v] || COL.ash;
      R({ name: `quest_box${i + 1}`, x, y: 0.16, w: 1.14, h: 0.3, fill: { color: '15120F' }, line: { color: c, width: 0.75 } }, anim, 2600);
      T([{ text: ['I', 'II', 'III'][i] + '  ', options: { color: COL.ash, fontFace: F.MB } }, { text: v, options: { color: c, fontFace: F.MB } }],
        { name: `quest_text${i + 1}`, x: x + 0.07, y: 0.16, w: 1.02, h: 0.3, fontSize: 7.5, valign: 'middle', charSpacing: 1 }, anim, 2600);
    });
  }
}

function stats(d) {
  const L = d.side !== 'R';
  P(HUD(L ? 'side_L.png' : 'side_R.png'), { name: 'verlauf', x: L ? 0 : W - 7.4, y: BT, w: 7.4, h: H - BT - BB }, 'fade', 300);
  const n = d.stats.length, comp = d.compact || n > 4;
  const step = Math.min(1.45, (H - BT - BB - 0.6) / n), x = L ? 0.6 : W - 5.9, numSize = comp ? 22 : (n <= 2 ? 44 : 34);
  d.stats.forEach(([num, lab], i) => {
    const y = BT + 0.4 + i * step, t = 1300 + i * 900;
    T(num, { name: `zahl${i + 1}`, x, y, w: 5.3, h: comp ? 0.4 : 0.62, fontFace: F.D, fontSize: numSize, color: i === n - 1 && !comp ? COL.red : COL.paper, charSpacing: 1 }, 'float', t);
    T(lab, { name: `text${i + 1}`, x, y: y + (comp ? 0.4 : numSize > 40 ? 0.7 : 0.58), w: 5.3, h: step - 0.7, fontSize: comp ? 11.5 : 13.5, color: 'D8D0C2' }, 'fade', t + 250);
  });
}

function quote(d) {
  const L = d.side !== 'R';
  P(HUD(L ? 'side_L.png' : 'side_R.png'), { name: 'verlauf', x: L ? 0 : W - 7.4, y: BT, w: 7.4, h: H - BT - BB }, 'fade', 300);
  const x = L ? 0.7 : W - 6.3;
  T(d.quote.t, { name: 'zitat', x, y: 1.5, w: 5.6, h: 3.6, fontFace: F.S, fontSize: d.quote.t.length > 120 ? 21 : 30, italic: true, valign: 'middle' }, 'fade', 1400, { dur: 1200 });
  R({ name: 'zitat_linie', x, y: 5.25, w: 0.6, h: 0.04, fill: { color: COL.red } }, 'fade', 2300);
  T(d.quote.a, { name: 'zitat_autor', x, y: 5.4, w: 5.6, h: 0.4, fontSize: 9, color: COL.red, charSpacing: 2 }, 'fade', 2400);
}

function big(d) {
  P(HUD('center.png'), { name: 'verlauf', x: 0.5, y: 1.3, w: W - 1, h: 5 }, 'fade', 400);
  const long = d.big.t.length > 18;
  T(d.big.t, { name: 'titel', x: 0.8, y: d.end ? 2.2 : 2.55, w: W - 1.6, h: long ? 1.3 : 1.7, fontFace: F.D, fontSize: d.title ? (long ? 58 : 80) : (long ? 48 : 96), align: 'center', valign: 'middle', charSpacing: 1.5, color: d.title || d.end ? COL.paper : COL.paper }, 'float', 1100, { dur: 1100 });
  T(d.big.s, { name: 'titel_unter', x: 1.6, y: (d.end ? 2.2 : 2.55) + (long ? 1.35 : 1.75), w: W - 3.2, h: 0.9, fontFace: F.S, italic: true, fontSize: d.big.s.length > 80 ? 18 : 22, align: 'center', color: 'D8D0C2' }, 'fade', 2000, { dur: 1000 });
}

function cards(d) {
  P(HUD('side_R.png'), { name: 'verlauf', x: W - 7.4, y: BT, w: 7.4, h: H - BT - BB }, 'fade', 300);
  const x = W - 4.75, w = 4.3, h = 1.62;
  d.quest.forEach((v, i) => {
    const y = BT + 0.35 + i * 1.83, t = 900 + i * 500, stamped = d.stamp && (d.stamp[0] === i || d.stamp[0] === -1);
    const show = stamped ? '?' : v, c = VERD[show] || COL.ash;
    R({ name: `karte${i + 1}`, x, y, w, h, fill: { color: '0F0D0B', transparency: 15 }, line: { color: '4A443D', width: 0.75 } }, 'fade', t);
    T('PROPHEZEIUNG ' + ['I', 'II', 'III'][i], { name: `karte_kopf${i + 1}`, x: x + 0.2, y: y + 0.14, w: 2.6, h: 0.2, fontFace: F.MB, fontSize: 8.5, color: COL.red, charSpacing: 3 }, 'fade', t);
    T(PROPH[i], { name: `karte_text${i + 1}`, x: x + 0.2, y: y + 0.4, w: w - 0.4, h: 0.75, fontFace: F.S, fontSize: 17 }, 'fade', t);
    T('URTEIL: ' + show, { name: `karte_urteil${i + 1}`, x: x + 0.2, y: y + 1.24, w: w - 0.4, h: 0.22, fontFace: F.MB, fontSize: 9, color: c, charSpacing: 2 }, 'fade', t);
    if (stamped) {
      const sv = d.stamp[0] === -1 ? v : d.stamp[1], sc = VERD[sv] || COL.red;
      const g = R({ name: `stempel_rahmen${i + 1}`, x: x + 1.55, y: y + 0.95, w: 2.55, h: 0.56, fill: { color: '0F0D0B', transparency: 10 }, line: { color: sc, width: 2.5 }, rotate: -6 }, 'stamp', 0, { click: true, dur: 500 });
      T(sv, { name: `stempel${i + 1}`, x: x + 1.55, y: y + 0.95, w: 2.55, h: 0.56, fontFace: F.D, fontSize: 24, color: sc, align: 'center', valign: 'middle', charSpacing: 3, rotate: -6 }, 'stamp', 0, { dur: 500 });
    }
  });
}

for (const [si, d] of SL.entries()) {
  S = pres.addSlide({ masterName: 'FILM' }); FXL = []; NAMES = new Set();
  const meta = path.join(FILM, d.clip + '.json');
  let a_ms = 0, have = fs.existsSync(meta);
  if (have) {
    a_ms = JSON.parse(fs.readFileSync(meta, 'utf8')).a_ms;
    S.addMedia({ type: 'video', path: path.join(FILM, d.clip + '_a.mp4'), cover: b64(path.join(FILM, d.clip + '_start.jpg')), x: 0, y: 0, w: W, h: H, objectName: 'video_a' });
    S.addMedia({ type: 'video', path: path.join(FILM, d.clip + '_b.mp4'), cover: b64(path.join(FILM, d.clip + '_poster.jpg')), x: 0, y: 0, w: W, h: H, objectName: 'video_b' });
    NAMES.add('video_a'); NAMES.add('video_b');
  }
  if (d.big) big(d);
  if (d.stats) stats(d);
  if (d.quote) quote(d);
  if (d.cards) cards(d);
  hudBars(d);
  S.addNotes(d.notes.replace(/\n\s+/g, '\n').trim());
  SPEC.push({ clip: d.clip, video: have, a_ms, fx: FXL });
}

// Quellen
S = pres.addSlide({ masterName: 'FILM' }); FXL = []; NAMES = new Set();
if (fs.existsSync(path.join(FILM, 'c39_poster.jpg'))) P(path.join(FILM, 'c39_poster.jpg'), { name: 'hintergrund', x: 0, y: 0, w: W, h: H, transparency: 0 });
R({ name: 'abdunkeln', x: 0, y: 0, w: W, h: H, fill: { color: '000000', transparency: 18 } });
T('QUELLEN', { name: 'quellen_titel', x: 0.8, y: 0.6, w: 8, h: 0.8, fontFace: F.D, fontSize: 40 });
const Q = [
  'Schulbuch-Kapitel „Fortschritt und Krise: Die moderne Industriegesellschaft 1880–1930“, S. 94–115.',
  'GEO Epoche: „Im Schatten der Schlote“, „Beben in der Hansestadt“, „Das Prinzip Krupp“, „Technik außer Kontrolle“.',
  'Friedrich Engels: Die Lage der arbeitenden Klasse in England. Leipzig 1845; Vorwort zur Neuauflage 1892.',
  'Karl Marx, Friedrich Engels: Manifest der Kommunistischen Partei. London 1848.',
  'Tristram Hunt: The Frock-Coated Communist. The Revolutionary Life of Friedrich Engels. London 2009.',
  'Deutsches Historisches Museum, LeMO: Sozialgesetzgebung; Sozialistengesetz.',
  'Internationale Arbeitsorganisation (ILO): The Rana Plaza Accident and its aftermath.',
  'Alle Filmszenen: eigene 3D-Rekonstruktionen (Blender), Ton prozedural erzeugt. Orte, Gebäude und Personen sind nach zeitgenössischen Beschreibungen nachempfunden, nicht maßstabsgetreu.',
];
T(Q.map((q, i) => ({ text: q, options: { breakLine: i < Q.length - 1, paraSpaceAfter: 8 } })), { name: 'quellen', x: 0.8, y: 1.6, w: 11.6, h: 5.2, fontSize: 12.5, color: 'D8D0C2' });
S.addNotes('Quellenfolie – nur bei Nachfragen zeigen.');
SPEC.push({ clip: null, video: false, a_ms: 0, fx: [] });

pres.writeFile({ fileName: OUT }).then(() => {
  fs.writeFileSync(OUT.replace('.pptx', '.spec.json'), JSON.stringify(SPEC, null, 1));
  console.log('geschrieben', OUT, SPEC.length, 'Folien,', SPEC.filter(s => s.video).length, 'mit Video');
});
