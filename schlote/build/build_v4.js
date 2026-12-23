// Präsentation v4 „Im Schatten der Schlote“: detaillierte 3D-Szenen als scharfe Standbilder, stumme Übergänge.
// Jede Folie: stummes Übergangsvideo (Vorfolie löst sich in Rauch auf -> echte Kamerafahrt -> landet auf dem Standbild) startet automatisch,
// danach liegt das 1920er-Standbild darüber, Texte schlagen ein. Inhalt aus slides_v2.js.
// Aufruf: node build_v4.js deck_v4_raw.pptx  -> danach python3 postprocess_v3.py deck_v4_raw.pptx ../Im_Schatten_der_Schlote_v4.pptx
// (Folienplan: v3/plan.json, Medien: v4/ aus film/trans4.py)
const pptxgen = require('pptxgenjs');
const fs = require('fs'), path = require('path');
const SL = require('./slides_v2.js');

const V3 = path.join(__dirname, 'v4'), HUD = f => path.join(__dirname, 'v3hud', f);
const F = { D: 'Big Shoulders Display Black', S: 'IM FELL English', M: 'IBM Plex Mono', MB: 'IBM Plex Mono SemiBold' };
const COL = { soot: '0A0807', blk: '000000', paper: 'EDE6D8', ash: 'A79E8F', ashD: '6E675D', red: 'D2321F', ember: 'E0802F' };
const VERD = { '?': COL.ashD, SICHTBAR: COL.red, AUSGEBLIEBEN: COL.ember, WIDERLEGT: COL.paper, TEILWEISE: COL.ember, WOANDERS: COL.red };
const PROPH = ['Die Gesellschaft spaltet sich in zwei feindliche Lager.', 'Die Arbeiter werden immer ärmer.', 'Die Revolution kommt – zuerst in England.'];
const W = 13.333, H = 7.5, N = SL.length;

// Übergangsstil je Folie (Index 0-basiert); Standard: abwechselnd whip / glitch
const STYLE = { 0: 'black', 5: 'punch', 6: 'glitch', 9: 'punch', 17: 'punch', 21: 'whip', 25: 'whip', 28: 'burn', 30: 'burn', 31: 'punch', 39: 'punch', 40: 'punch', 42: 'glitch' };
const styleOf = i => STYLE[i] || (i % 2 ? 'whip' : 'glitch');

if (process.argv[2] === 'plan') {
  fs.writeFileSync(path.join(__dirname, 'v3', 'plan.json'), JSON.stringify(SL.map((d, i) => ({ nn: i + 1, clip: d.clip, style: styleOf(i) })), null, 1));
  console.log('plan.json', SL.length); process.exit(0);
}
if (process.argv[2] === 'notes') {   // für den Sprechzettel
  console.log(JSON.stringify(SL.map(d => Object.assign({}, d, { notes: notesV3(d.notes) }))));
  process.exit(0);
}
const OUT = process.argv[2] || 'deck_v4_raw.pptx';

// Inhaltliche Korrekturen / Anpassungen der Sprechertexte an v3 (Standbild statt Film)
function notesV3(t) {
  return t
    .replace('Das Video läuft von selbst; erst sprechen, wenn das Bild aufgeblendet hat.', 'Die Kamerafahrt startet von selbst; erst sprechen, wenn das Bild steht.')
    .replace('Oben rechts seht ihr ab jetzt unser Quest-Tagebuch. ', 'Oben rechts zählen wir ab jetzt mit: drei Kästchen, drei Prophezeiungen. ')
    .replace('Achtung: Das Video endet mit einer lauten Explosion. Erst danach sprechen.', 'Der Übergang zeigt die Kesselexplosion (ohne Ton). Erst sprechen, wenn das Bild steht.')
    .replace('Das Video zeigt den Einsturz. Kurz wirken lassen.', 'Der Übergang zeigt den Einsturz. Kurz wirken lassen.')
    .replace('Jede Säule hier steht für die Zahl der Beschäftigten:', 'Jede Säule im Diagramm steht für die Zahl der Beschäftigten:')
    .replace(/\n\s+/g, '\n').trim();
}

const pres = new pptxgen();
pres.layout = 'LAYOUT_WIDE';
pres.title = 'Im Schatten der Schlote';
pres.subject = 'Friedrich Engels, Manchester und die kommunistische Idee';
pres.author = 'Referat Geschichte';
pres.theme = { headFontFace: F.D, bodyFontFace: F.M };
pres.defineSlideMaster({ title: 'STILL', background: { color: '000000' } });

const SPEC = [];
let S, FXL, NAMES;
const b64 = f => 'image/jpeg;base64,' + fs.readFileSync(f).toString('base64');
function nm(base) { let n = base, k = 1; while (NAMES.has(n)) n = base + '_' + (++k); NAMES.add(n); return n; }
function fx(name, effect, delay, o = {}) { FXL.push({ name, fx: effect, delay, dur: o.dur || 450, click: !!o.click }); }
function T(text, o, effect, delay, eo) {
  const name = nm(o.name || 'txt');
  S.addText(text, Object.assign({ isTextBox: true, margin: 0, valign: 'top', fontFace: F.M, color: COL.paper }, o, { objectName: name }));
  if (effect) fx(name, effect, delay, eo); return name;
}
function R(o, effect, delay, eo) {
  const name = nm(o.name || 'form'); S.addShape(o.shape || pres.shapes.RECTANGLE, Object.assign({ line: { type: 'none' } }, o, { objectName: name }));
  if (effect) fx(name, effect, delay, eo); return name;
}
function P(file, o, effect, delay, eo) { const name = nm(o.name || 'bild'); S.addImage(Object.assign({ path: file }, o, { objectName: name })); if (effect) fx(name, effect, delay, eo); return name; }
// grobe Breitenschätzung für Big Shoulders Black (Versalien) und Plex Mono
const BSW = JSON.parse(fs.readFileSync(path.join(__dirname, 'v3hud', 'bs_widths.json'), 'utf8'));   // Laufweiten aus der Schriftdatei
const wBS = (s, pt) => [...s].reduce((a, c) => a + (BSW[c] || 0.5), 0) * pt / 72 * 1.04;
const wMono = (s, pt, cs = 0) => s.length * (0.6 * pt + cs) / 72;
// größte Plex-Mono-Größe (max..min), bei der der umbrochene Text in w x h Zoll passt
function fitMono(s, w, h, max, min = 11) {
  for (let pt = max; pt > min; pt -= 0.5) {
    const cpl = Math.floor(w * 0.98 * 72 / (0.6 * pt)); let lines = 1, len = 0, ok = true;
    for (const word of s.split(/\s+/)) {
      if (word.length > cpl) { ok = false; break; }
      if (len && len + 1 + word.length > cpl) { lines++; len = word.length; } else len += (len ? 1 : 0) + word.length;
    }
    if (ok && lines * pt * 1.31 / 72 <= h) return pt;
  }
  return min;
}
const fitBS = (s, maxPt, width) => Math.min(maxPt, Math.floor(maxPt * width / wBS(s, maxPt)));

// ------------------------------------------------------------------ Kopfzeile: rote Marke, Ort/Zeit, Zähler, Urteils-Kästchen
function header(d, i) {
  P(HUD('grad_T.png'), { name: 'kopf_verlauf', x: 0, y: 0, w: W, h: 1.3 });
  const tag = (d.chap || 'PROLOG').toUpperCase(), tw = wMono(tag, 9, 2) + 0.3;
  R({ name: 'marke', x: 0.5, y: 0.42, w: tw, h: 0.3, fill: { color: COL.red } }, 'wipe', 0, { dur: 250 });
  T(tag, { name: 'marke_text', x: 0.5, y: 0.42, w: tw, h: 0.3, fontFace: F.MB, fontSize: 9, color: COL.blk, align: 'center', valign: 'middle', charSpacing: 2 }, 'wipe', 0, { dur: 250 });
  const ox = 0.5 + tw + 0.18, ow = (d.quest && !d.cards ? 10.25 : 12.83) - ox;
  let ot = `${d.place}  ·  ${d.time}`, os_ = 9;
  while (wMono(ot, os_, 2) > ow && os_ > 7) os_ -= 0.5;
  if (wMono(ot, os_, 2) > ow) ot = d.place;
  T(ot, { name: 'ort_zeit', x: ox, y: 0.42, w: ow, h: 0.3, fontSize: os_, color: 'CFC7B8', valign: 'middle', charSpacing: 2 }, 'fade', 150, { dur: 300 });
  if (d.quest && !d.cards) d.quest.forEach((v, k) => {
    const x = 10.43 + k * 0.82, c = VERD[v] || COL.ash, on = v !== '?';
    R({ name: `urteil_box${k + 1}`, x, y: 0.42, w: 0.74, h: 0.3, fill: on ? { color: c } : { color: COL.blk, transparency: 30 }, line: { color: on ? c : COL.ashD, width: 0.75 } });
    T(['I', 'II', 'III'][k] + (on ? ' ✓' : ' ?'), { name: `urteil_text${k + 1}`, x, y: 0.42, w: 0.74, h: 0.3, fontFace: F.MB, fontSize: 8, color: on ? COL.blk : COL.ash, align: 'center', valign: 'middle', charSpacing: 1 });
  });
}

// ------------------------------------------------------------------ Bildunterschrift unten (Untertitel als Schlagzeile)
function caption(d, t0 = 350) {
  P(HUD('grad_B.png'), { name: 'fuss_verlauf', x: 0, y: H - 3.4, w: W, h: 3.4 }, 'fade', 0, { dur: 300 });
  if (d.sub) {
    const s = d.sub.toUpperCase(), size = wBS(s, 40) > 2 * 12.1 ? 34 : 40;
    T(s, { name: 'schlagzeile', x: 0.5, y: H - 1.95, w: 12.3, h: 1.3, fontFace: F.D, fontSize: size, valign: 'bottom', lineSpacingMultiple: 0.88, charSpacing: 0.5 }, 'slam', t0, { dur: 260 });
  }
  if (d.src) T(d.src, { name: 'quelle', x: 0.5, y: H - 0.42, w: 12.3, h: 0.22, fontSize: 9, color: COL.ash }, 'fade', t0 + 400);
}

// ------------------------------------------------------------------ Layouts
function stats(d) {
  const n = d.stats.length, L = d.side !== 'R';
  if (n >= 4) {                                   // Reihe über die ganze Breite
    const g = 0.12, bw = (12.33 - g * (n - 1)) / n, y = 1.25, h = 2.75;
    const ls = Math.min(...d.stats.map(e => fitMono(e[1], bw - 0.34, h - 1.42, 16)));   // alle Blöcke einer Folie gleich groß
    d.stats.forEach(([num, lab], k) => {
      const x = 0.5 + k * (bw + g), t = 250 + k * 170, big = num.length <= 6;
      R({ name: `block${k + 1}`, x, y, w: bw, h, fill: { color: COL.blk, transparency: 12 } }, 'wipeup', t, { dur: 260 });
      T(num, { name: `zahl${k + 1}`, x: x + 0.2, y: y + 0.22, w: bw - 0.4, h: 0.95, fontFace: F.D, fontSize: big ? 46 : (num.length > 9 ? 22 : 28), color: k === n - 1 ? COL.red : COL.paper, valign: 'bottom', lineSpacingMultiple: 0.9 }, 'slam', t + 120, { dur: 240 });
      T(lab, { name: `text${k + 1}`, x: x + 0.2, y: y + 1.32, w: bw - 0.34, h: h - 1.42, fontSize: ls, color: 'DDD5C6' }, 'fade', t + 260, { dur: 300 });
    });
    return;
  }
  P(HUD(L ? 'grad_L.png' : 'grad_R.png'), { name: 'seite_verlauf', x: L ? 0 : W - 7.6, y: 0, w: 7.6, h: H }, 'fade', 0, { dur: 300 });
  const g = 0.14, y0 = 1.2, avail = 4.05, bh = (avail - g * (n - 1)) / n, x = L ? 0.5 : W - 0.5 - 5.5;
  const ns = n === 1 ? 72 : n === 2 ? 56 : 36, numH = ns / 72 * 0.95, top = n === 3 ? 0.1 : 0.14;
  const ls = Math.min(...d.stats.map(e => fitMono(e[1], 5.1, bh - numH - top - 0.1, 18)));
  d.stats.forEach(([num, lab], k) => {
    const y = y0 + k * (bh + g), t = 250 + k * 200;
    R({ name: `block${k + 1}`, x, y, w: 5.5, h: bh, fill: { color: COL.blk, transparency: 10 } }, L ? 'wipe' : 'wipe', t, { dur: 260 });
    T(num, { name: `zahl${k + 1}`, x: x + 0.25, y: y + top, w: 5.0, h: numH, fontFace: F.D, fontSize: num.length > 9 ? ns * 0.7 : ns, color: k === n - 1 ? COL.red : COL.paper, valign: 'middle' }, 'slam', t + 120, { dur: 240 });
    T(lab, { name: `text${k + 1}`, x: x + 0.25, y: y + top + 0.03 + numH, w: 5.1, h: bh - numH - top - 0.1, fontSize: ls, color: 'DDD5C6' }, 'fade', t + 260, { dur: 300 });
  });
}

function quote(d) {
  const L = d.side !== 'R', x = L ? 0.5 : W - 0.5 - 6.2;
  P(HUD(L ? 'grad_L.png' : 'grad_R.png'), { name: 'seite_verlauf', x: L ? 0 : W - 7.6, y: 0, w: 7.6, h: H }, 'fade', 0, { dur: 300 });
  R({ name: 'zitat_block', x, y: 1.2, w: 6.2, h: 4.05, fill: { color: COL.blk, transparency: 10 } }, 'wipe', 200, { dur: 280 });
  T('„', { name: 'zitat_zeichen', x: x + 0.25, y: 0.55, w: 1.4, h: 1.45, fontFace: F.D, fontSize: 150, color: COL.red }, 'slam', 380, { dur: 240 });
  const q = d.quote.t.replace(/^„|“$/g, '');
  T(q, { name: 'zitat', x: x + 0.35, y: 2.95, w: 5.5, h: 1.7, fontFace: F.S, italic: true, fontSize: q.length > 120 ? 21 : 32, valign: 'top' }, 'fade', 520, { dur: 600 });
  T(d.quote.a, { name: 'zitat_autor', x: x + 0.35, y: 4.72, w: 5.5, h: 0.35, fontFace: F.MB, fontSize: 10.5, color: COL.red, charSpacing: 1, valign: 'bottom' }, 'fade', 900);
}

function hero(d) {   // riesiges Wort unten links (05:30, FRIEDRICH ENGELS, SOZIALER MORD)
  P(HUD('grad_L.png'), { name: 'seite_verlauf', x: 0, y: 0, w: 7.6, h: H }, 'fade', 0, { dur: 300 });
  P(HUD('grad_B.png'), { name: 'fuss_verlauf', x: 0, y: H - 3.4, w: W, h: 3.4 }, 'fade', 0, { dur: 300 });
  const t = d.big.t, size = fitBS(t, d.big.max || 170, 11.9), h = size / 72 * 1.0;
  if (d.sub) T(d.sub, { name: 'kicker', x: 0.55, y: 5.35 - h - 0.7, w: 9, h: 0.45, fontFace: F.S, italic: true, fontSize: 22, color: 'DDD5C6', valign: 'bottom' }, 'fade', 150, { dur: 400 });
  T(t, { name: 'riesenwort', x: 0.45, y: 5.35 - h, w: 12.4, h, fontFace: F.D, fontSize: size, valign: 'bottom', lineSpacingMultiple: 0.85 }, 'stamp', 350, { dur: 380 });
  R({ name: 'riesen_block', x: 0.5, y: 5.55, w: 0.42, h: 0.42, fill: { color: COL.red } }, 'slam', 700, { dur: 200 });
  T(d.big.s, { name: 'riesen_unter', x: 1.1, y: 5.5, w: 10.5, h: 1.2, fontFace: F.MB, fontSize: d.big.s.length > 80 ? 16 : 18, color: COL.paper, charSpacing: 1 }, 'fade', 800, { dur: 400 });
  if (d.src) T(d.src, { name: 'quelle', x: 0.5, y: H - 0.42, w: 12.3, h: 0.22, fontSize: 9, color: COL.ash }, 'fade', 1100);
}

function title(d) {   // Titel, Kernfrage, Kapitelauftakte
  P(HUD('grad_L.png'), { name: 'seite_verlauf', x: 0, y: 0, w: 7.6, h: H }, 'fade', 0, { dur: 300 });
  P(HUD('grad_B.png'), { name: 'fuss_verlauf', x: 0, y: H - 3.4, w: W, h: 3.4 }, 'fade', 0, { dur: 300 });
  let t = d.big.t, num = null, kicker = null, s = d.big.s;
  const m = t.match(/^(I{1,3}) · (.*)$/);
  if (m) { num = m[1]; t = m[2]; }
  if (s === 'KERNFRAGE') { kicker = 'KERNFRAGE'; s = d.sub; }
  let x = 0.5;
  if (num) {
    T(num, { name: 'kapitel_zahl', x: 0.4, y: 1.3, w: wBS(num, 300) + 0.3, h: 3.75, fontFace: F.D, fontSize: 300, color: COL.red, valign: 'bottom', lineSpacingMultiple: 0.8 }, 'stamp', 250, { dur: 380 });
    T('TEIL', { name: 'kapitel_teil', x: 0.5, y: 5.2, w: 2.5, h: 0.4, fontFace: F.MB, fontSize: 14, color: COL.red, charSpacing: 6 }, 'fade', 500);
    x = 0.4 + wBS(num, 300) + 0.55;
  }
  const words = t.split(' '), lines = [];          // in höchstens 2 Zeilen umbrechen
  if (wBS(t, 110) > W - x - 0.5 && words.length > 1) {
    let best = 1, bd = 1e9;
    for (let k = 1; k < words.length; k++) { const a = words.slice(0, k).join(' '), b = words.slice(k).join(' '); const dd = Math.max(a.length, b.length); if (dd < bd) { bd = dd; best = k; } }
    lines.push(words.slice(0, best).join(' '), words.slice(best).join(' '));
  } else lines.push(t);
  const longest = lines.reduce((a, b) => (a.length > b.length ? a : b));
  const size = fitBS(longest, num ? 120 : 125, W - x - 0.8), lh = size / 72 * 1.0, top = 5.0 - lines.length * lh;
  if (kicker) {
    R({ name: 'kicker_marke', x, y: top - 0.75, w: wMono(kicker, 11, 3) + 0.36, h: 0.36, fill: { color: COL.red } }, 'wipe', 150, { dur: 250 });
    T(kicker, { name: 'kicker', x, y: top - 0.75, w: wMono(kicker, 11, 3) + 0.36, h: 0.36, fontFace: F.MB, fontSize: 11, color: COL.blk, align: 'center', valign: 'middle', charSpacing: 3 }, 'wipe', 150, { dur: 250 });
  }
  T(lines.join('\n'), { name: 'titel', x, y: top, w: W - x - 0.4, h: lines.length * lh + 0.1, fontFace: F.D, fontSize: size, valign: 'bottom', lineSpacingMultiple: 0.85 }, 'stamp', num ? 550 : 350, { dur: 380 });
  if (s) T(s, { name: 'titel_unter', x, y: 5.2, w: Math.min(10.5, W - x - 0.5), h: 1.0, fontFace: F.S, italic: true, fontSize: s.length > 70 ? 22 : 26, color: 'E3DBCC' }, 'fade', 900, { dur: 500 });
  if (d.sub && !kicker && !num && d.sub !== s) T(d.sub, { name: 'titel_meta', x, y: 6.2, w: W - x - 0.5, h: 0.5, fontFace: F.MB, fontSize: 16, color: 'F2EADB' }, 'fade', 1200);
}

function cards(d) {
  P(HUD('grad_B.png'), { name: 'fuss_verlauf', x: 0, y: H - 3.4, w: W, h: 3.4 }, 'fade', 0, { dur: 300 });
  R({ name: 'abdunkeln', x: 0, y: 0, w: W, h: H, fill: { color: COL.blk, transparency: 45 } }, 'fade', 0, { dur: 300 });
  const g = 0.16, cw = (12.33 - 2 * g) / 3, y = 1.25, h = 3.75;
  d.quest.forEach((v, k) => {
    const x = 0.5 + k * (cw + g), t = 200 + k * 180;
    const stamped = d.stamp && (d.stamp[0] === k || d.stamp[0] === -1), show = stamped ? '?' : v, c = VERD[show] || COL.ash;
    R({ name: `karte${k + 1}`, x, y, w: cw, h, fill: { color: COL.blk, transparency: 8 }, line: { color: show === '?' ? '3A3530' : c, width: show === '?' ? 0.75 : 2 } }, 'wipeup', t, { dur: 260 });
    T(['I', 'II', 'III'][k], { name: `karte_zahl${k + 1}`, x: x + 0.25, y: y + 0.15, w: 1.6, h: 1.1, fontFace: F.D, fontSize: 72, color: COL.red, valign: 'middle' }, 'slam', t + 100, { dur: 220 });
    T('PROPHEZEIUNG', { name: `karte_kopf${k + 1}`, x: x + 0.27, y: y + 1.28, w: cw - 0.5, h: 0.22, fontFace: F.MB, fontSize: 9, color: COL.ash, charSpacing: 3 }, 'fade', t + 150);
    T(PROPH[k], { name: `karte_text${k + 1}`, x: x + 0.27, y: y + 1.55, w: cw - 0.5, h: 1.3, fontFace: F.S, fontSize: 22 }, 'fade', t + 200, { dur: 350 });
    T('URTEIL: ' + show, { name: `karte_urteil${k + 1}`, x: x + 0.27, y: y + h - 0.5, w: cw - 0.5, h: 0.28, fontFace: F.MB, fontSize: 10, color: c, charSpacing: 2 }, 'fade', t + 250);
    if (stamped) {
      const sv = d.stamp[0] === -1 ? v : d.stamp[1], sc = VERD[sv] || COL.red;
      R({ name: `stempel_rahmen${k + 1}`, x: x + 0.45, y: y + 2.8, w: cw - 0.9, h: 0.72, fill: { color: COL.blk, transparency: 5 }, line: { color: sc, width: 4 }, rotate: -7 }, 'stamp', 0, { click: true, dur: 320 });
      T(sv, { name: `stempel${k + 1}`, x: x + 0.45, y: y + 2.8, w: cw - 0.9, h: 0.72, fontFace: F.D, fontSize: 34, color: sc, align: 'center', valign: 'middle', charSpacing: 3, rotate: -7 }, 'stamp', 0, { dur: 320 });
    }
  });
}

function chartKrupp(d) {   // Belegschaft Krupp, Gussstahlfabrik Essen
  P(HUD('grad_L.png'), { name: 'seite_verlauf', x: 0, y: 0, w: 7.6, h: H }, 'fade', 0, { dur: 300 });
  R({ name: 'diagramm_block', x: 0.5, y: 1.2, w: 6.6, h: 4.1, fill: { color: COL.blk, transparency: 10 } }, 'wipe', 200, { dur: 280 });
  T('BESCHÄFTIGTE BEI KRUPP, ESSEN', { name: 'diagramm_titel', x: 0.75, y: 1.38, w: 6.1, h: 0.25, fontFace: F.MB, fontSize: 9.5, color: COL.ash, charSpacing: 2 }, 'fade', 350);
  const name = nm('diagramm');
  S.addChart(pres.charts.BAR, [{ name: 'Beschäftigte', labels: ['1855', '1868', '1873', '1887', '1900', '1914'], values: [704, 4229, 12000, 13044, 27355, 70000] }], {
    x: 0.6, y: 1.7, w: 6.4, h: 3.5, barDir: 'col', barGapWidthPct: 35, chartColors: [COL.red], objectName: name,
    showValue: true, dataLabelPosition: 'outEnd', dataLabelColor: COL.paper, dataLabelFontFace: F.MB, dataLabelFontSize: 10, dataLabelFormatCode: '#,##0',
    catAxisLabelColor: COL.paper, catAxisLabelFontFace: F.MB, catAxisLabelFontSize: 11, catAxisLineShow: false,
    valAxisHidden: true, valGridLine: { style: 'none' }, catGridLine: { style: 'none' }, showLegend: false,
  });
  fx(name, 'wipeup', 450, { dur: 600 });
}

// ------------------------------------------------------------------ Folien
for (const [i, d] of SL.entries()) {
  S = pres.addSlide({ masterName: 'STILL' }); FXL = []; NAMES = new Set();
  const nn = String(i + 1).padStart(2, '0');
  const meta = path.join(V3, `t${nn}.json`), have = fs.existsSync(meta);
  const ms = have ? JSON.parse(fs.readFileSync(meta, 'utf8')).ms : 0;
  if (have) {
    S.addMedia({ type: 'video', path: path.join(V3, `t${nn}.mp4`), cover: b64(path.join(V3, `p${nn}.jpg`)), x: 0, y: 0, w: W, h: H, objectName: 'video' });
    NAMES.add('video');
  }
  P(path.join(V3, `s${nn}.jpg`), { name: 'standbild', x: 0, y: 0, w: W, h: H, altText: `Standbild der 3D-Szene: ${d.place}` });
  if (d.clip === 'c32') { chartKrupp(d); caption(d, 500); }
  else if (d.big && d.title) title(d);
  else if (d.big) hero(d);
  else if (d.cards) { cards(d); caption(d, 700); }
  else if (d.quote) { quote(d); caption(d, 650); }
  else if (d.stats) { stats(d); caption(d, 300 + d.stats.length * 200); }
  header(d, i);
  S.addNotes(notesV3(d.notes));
  SPEC.push({ ms, video: have, fx: FXL });
}

// Quellen
S = pres.addSlide({ masterName: 'STILL' }); FXL = []; NAMES = new Set();
P(path.join(V3, 's40.jpg'), { name: 'hintergrund', x: 0, y: 0, w: W, h: H });
R({ name: 'abdunkeln', x: 0, y: 0, w: W, h: H, fill: { color: COL.blk, transparency: 15 } });
R({ name: 'marke', x: 0.5, y: 0.42, w: 1.3, h: 0.3, fill: { color: COL.red } });
T('ANHANG', { name: 'marke_text', x: 0.5, y: 0.42, w: 1.3, h: 0.3, fontFace: F.MB, fontSize: 9, color: COL.blk, align: 'center', valign: 'middle', charSpacing: 2 });
T('QUELLEN', { name: 'quellen_titel', x: 0.5, y: 0.95, w: 8, h: 1.0, fontFace: F.D, fontSize: 60 });
const Q = [
  'Schulbuch-Kapitel „Fortschritt und Krise: Die moderne Industriegesellschaft 1880–1930“, S. 94–115.',
  'GEO Epoche: „Im Schatten der Schlote“, „Beben in der Hansestadt“, „Das Prinzip Krupp“, „Technik außer Kontrolle“.',
  'Friedrich Engels: Die Lage der arbeitenden Klasse in England. Leipzig 1845; Vorwort zur Neuauflage 1892.',
  'Karl Marx, Friedrich Engels: Manifest der Kommunistischen Partei. London 1848.',
  'Tristram Hunt: The Frock-Coated Communist. The Revolutionary Life of Friedrich Engels. London 2009.',
  'Deutsches Historisches Museum, LeMO: Sozialgesetzgebung; Sozialistengesetz.',
  'Internationale Arbeitsorganisation (ILO): The Rana Plaza Accident and its aftermath.',
  'Alle Bilder und Kamerafahrten: eigene 3D-Rekonstruktionen (Blender). Orte, Gebäude und Personen sind nach zeitgenössischen Beschreibungen nachempfunden, nicht maßstabsgetreu. Gescannte Texturen und Requisiten: Poly Haven (polyhaven.com, CC0).',
];
T(Q.map((q, k) => ({ text: q, options: { breakLine: k < Q.length - 1, paraSpaceAfter: 9 } })), { name: 'quellen', x: 0.5, y: 2.1, w: 11.8, h: 4.9, fontSize: 13, color: 'DDD5C6' });
S.addNotes('Quellenfolie – nur bei Nachfragen zeigen.');
SPEC.push({ ms: 0, video: false, fx: [] });

pres.writeFile({ fileName: OUT }).then(() => {
  fs.writeFileSync(OUT.replace('.pptx', '.spec.json'), JSON.stringify(SPEC, null, 1));
  console.log('geschrieben', OUT, SPEC.length, 'Folien,', SPEC.filter(s => s.video).length, 'mit Video');
});
