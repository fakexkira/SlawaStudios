// hehehhhh Schach - Handy-Oberflaeche. Die Regeln und die KI stecken in core.js (aus Java uebersetzt)
// und laufen in engine-worker.js. Diese Datei zeigt nur an, nimmt Eingaben entgegen und speichert die Partie.
'use strict';

const STORE = 'hhschach.v1';
const $ = (id) => document.getElementById(id);
const esc = (t) => String(t == null ? '' : t).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));

// ------------------------------------------------------------------ Engine-Verbindung
// Zwei Hintergrund-Threads: "game" fuehrt die Partie und rechnet die KI-Zuege,
// "ana" bewertet Stellungen (Balken, Tipp). So muss ein Zug nie auf eine laufende Analyse warten.
function engine() {
  const w = new Worker('engine-worker.js');
  let nextId = 1;
  const waiting = new Map();
  w.onmessage = (e) => {
    const { id, result, error } = e.data;
    const p = waiting.get(id);
    waiting.delete(id);
    if (!p) return;
    if (error) p.reject(new Error(error)); else p.resolve(result);
  };
  return (fn, ...args) => new Promise((resolve, reject) => {
    const id = nextId++;
    waiting.set(id, { resolve, reject });
    w.postMessage({ id, fn, args });
  });
}
const call = engine();
const anaCall = engine();
async function callJson(fn, ...args) { return JSON.parse(await call(fn, ...args)); }
/** Analyse der aktuellen Partiestellung im zweiten Thread. */
async function analyseHere(ms, multiPv) {
  const st = app.state;
  await anaCall('load', st.startFen || '', st.moves.map((m) => m.uci).join(' '));
  return JSON.parse(await anaCall('analyse', ms, multiPv));
}

// ------------------------------------------------------------------ Zustand
const app = {
  settings: { color: 'w', elo: 1200, maximum: false, style: 'SOLID', timeMs: 1500, book: true, resign: true },
  human: 'w',            // Farbe des Menschen in dieser Partie
  flip: false,
  showEval: true,
  state: null,           // letzter Zustand aus der Engine
  selected: null,        // ausgewaehltes Feld, z.B. "e2"
  busy: false,           // KI rechnet
  editAi: null,          // SAN des alten KI-Zugs, solange der Mensch einen neuen KI-Zug setzt
  sandbox: null,         // gesicherte Partie, solange "Variante" aktiv ist
  resigned: '',          // Text, wenn jemand aufgegeben hat
  comeback: null,        // Halbzug, ab dem die KI im Comeback-Modus spielt (Aufgabe abgelehnt), sonst null
  styles: [],
  arrows: [],
  evalGen: 0,
  bannerShown: false,
};

function save() {
  if (!app.state) return;
  const game = app.sandbox || { startFen: app.state.startFen, moves: app.state.moves.map((m) => m.uci) };
  localStorage.setItem(STORE, JSON.stringify({
    settings: app.settings, human: app.human, flip: app.flip, showEval: app.showEval,
    startFen: game.startFen, moves: game.moves, resigned: app.resigned, comeback: app.comeback,
  }));
}

function restore() {
  try { return JSON.parse(localStorage.getItem(STORE) || 'null'); } catch (e) { return null; }
}

// ------------------------------------------------------------------ Hilfen fuer das Brett
function parseFen(fen) {
  const rows = fen.split(' ')[0].split('/');
  const map = {};
  rows.forEach((row, r) => {
    let f = 0;
    for (const ch of row) {
      if (/\d/.test(ch)) { f += +ch; continue; }
      const sq = 'abcdefgh'[f] + (8 - r);
      map[sq] = (ch === ch.toUpperCase() ? 'w' : 'b') + ch.toUpperCase();
      f++;
    }
  });
  return map;
}
const pieceUrl = {};
function pieceSrc(code) {
  if (!pieceUrl[code]) pieceUrl[code] = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(PIECES[code]);
  return pieceUrl[code];
}
function orientation() { return app.flip ? (app.human === 'w' ? 'b' : 'w') : app.human; }
function squareAt(i) { // Index im Raster -> Feldname
  const r = Math.floor(i / 8), c = i % 8;
  return orientation() === 'w' ? 'abcdefgh'[c] + (8 - r) : 'abcdefgh'[7 - c] + (r + 1);
}
function squareXY(sq) { // Feldname -> Spalte/Zeile im Raster (0..7)
  const f = sq.charCodeAt(0) - 97, rank = +sq[1];
  return orientation() === 'w' ? { x: f, y: 8 - rank } : { x: 7 - f, y: rank - 1 };
}
function isOver() { return !!(app.state && (app.state.result || app.resigned)); }
function myTurn() {
  if (!app.state || isOver() || app.busy) return false;
  if (app.sandbox) return true;
  if (app.editAi) return app.state.turn !== app.human;
  return app.state.turn === app.human;
}

// ------------------------------------------------------------------ Zeichnen
const boardEl = $('board');
const squares = [];
for (let i = 0; i < 64; i++) {
  const d = document.createElement('div');
  d.className = 'sq ' + (((Math.floor(i / 8) + i % 8) % 2) ? 'd' : 'l');
  d.dataset.i = i;
  boardEl.appendChild(d);
  squares.push(d);
}

function render() {
  const st = app.state;
  if (!st) return;
  const pos = parseFen(st.fen);
  const last = st.moves.length ? st.moves[st.moves.length - 1].uci : '';
  const targets = app.selected ? st.legal.filter((u) => u.startsWith(app.selected)).map((u) => u.slice(2, 4)) : [];
  let kingSq = null;
  if (st.check) for (const [sq, p] of Object.entries(pos)) if (p === st.turn + 'K') kingSq = sq;

  squares.forEach((el, i) => {
    const sq = squareAt(i);
    const p = pos[sq];
    const cls = ['sq', ((Math.floor(i / 8) + i % 8) % 2) ? 'd' : 'l'];
    if (last && (last.slice(0, 2) === sq || last.slice(2, 4) === sq)) cls.push('last');
    if (app.selected === sq) cls.push('sel');
    if (targets.includes(sq)) cls.push(p ? 'cap' : 'dot');
    if (kingSq === sq) cls.push('check');
    el.className = cls.join(' ');
    let html = '';
    const col = i % 8, row = Math.floor(i / 8);
    if (row === 7) html += `<span class="coord f">${sq[0]}</span>`;
    if (col === 0) html += `<span class="coord r">${sq[1]}</span>`;
    if (p) html += `<img class="pc" alt="" draggable="false" src="${pieceSrc(p)}">`;
    el.innerHTML = html;
  });
  drawArrows();

  // Kopfzeilen
  const s = app.settings;
  const style = app.styles.find((x) => x.id === s.style);
  $('botName').textContent = s.maximum ? 'KI · Maximum' : `KI · ${s.elo} Elo`;
  $('botSub').textContent = (style ? style.name : s.style) + (st.opening ? ' · ' + st.opening : '');
  $('youSub').textContent = app.human === 'w' ? 'Weiss' : 'Schwarz';
  const tag = $('modeTag');
  tag.hidden = !(app.sandbox || app.editAi);
  tag.textContent = app.sandbox ? 'Variante' : 'KI-Zug setzen';
  $('thinking').hidden = !app.busy;
  $('sandboxLabel').textContent = app.sandbox ? 'Zur Partie' : 'Variante';
  $('btnSandbox').classList.toggle('on', !!app.sandbox);
  $('btnEdit').classList.toggle('on', !!app.editAi);
  $('btnUndo').disabled = app.busy || st.moves.length === 0;
  $('btnEdit').disabled = app.busy || !!app.sandbox || st.moves.length === 0;
  $('btnHint').disabled = app.busy || isOver();
  $('mEval').textContent = 'Bewertung anzeigen: ' + (app.showEval ? 'an' : 'aus');
  $('evalBar').hidden = !app.showEval;
  $('evalBar').classList.toggle('flipped', orientation() === 'b');

  // Zugliste
  const mv = $('moves');
  const start = st.startFen ? st.startFen.split(' ') : null;
  let num = start ? +start[5] : 1;
  let white = start ? start[1] === 'w' : true;
  let html = '';
  st.moves.forEach((m, k) => {
    if (white) html += `<span class="n">${num}.</span>`;
    else if (k === 0) html += `<span class="n">${num}...</span>`;
    html += `<span class="m${k === st.moves.length - 1 ? ' cur' : ''}">${esc(m.san)}</span>`;
    if (!white) num++;
    white = !white;
  });
  mv.innerHTML = html || '<span class="n">Noch keine Zuege</span>';
  mv.scrollLeft = mv.scrollWidth;

  // Ende der Partie
  if (isOver() && !app.bannerShown && !app.sandbox) {
    app.bannerShown = true;
    showBanner();
  }
}

function drawArrows() {
  const svg = $('arrows');
  let out = '<defs>';
  app.arrows.forEach((a, k) => {
    out += `<marker id="ah${k}" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="2.6" markerHeight="2.6" orient="auto">` +
      `<path d="M0,0 L10,5 L0,10 z" fill="${a.color}"/></marker>`;
  });
  out += '</defs>';
  app.arrows.forEach((a, k) => {
    const f = squareXY(a.uci.slice(0, 2)), t = squareXY(a.uci.slice(2, 4));
    const x1 = f.x + .5, y1 = f.y + .5, x2 = t.x + .5, y2 = t.y + .5;
    const len = Math.hypot(x2 - x1, y2 - y1) || 1;
    const ex = x2 - (x2 - x1) / len * .35, ey = y2 - (y2 - y1) / len * .35;
    out += `<line x1="${x1}" y1="${y1}" x2="${ex}" y2="${ey}" stroke="${a.color}" stroke-width=".17" ` +
      `stroke-linecap="round" marker-end="url(#ah${k})"/>`;
  });
  svg.innerHTML = out;
}

function note(html) { $('note').innerHTML = html || ''; }
let toastTimer = 0;
function toast(text, ms = 2600) {
  const t = $('toast');
  t.textContent = text;
  t.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { t.hidden = true; }, ms);
}

function resultText() {
  if (app.resigned) return app.resigned;
  const st = app.state;
  const r = st.result;
  let who = 'Remis';
  if (r === '1-0') who = app.human === 'w' ? 'Du gewinnst!' : 'Die KI gewinnt.';
  if (r === '0-1') who = app.human === 'b' ? 'Du gewinnst!' : 'Die KI gewinnt.';
  return who + (st.reason ? ' (' + st.reason + ')' : '');
}
function showBanner() {
  $('bannerTitle').textContent = 'Partie beendet';
  $('bannerText').textContent = resultText();
  $('banner').hidden = false;
}

// ------------------------------------------------------------------ Bewertung (Balken + beste Variante)
async function refreshEval() {
  if (!app.showEval || !app.state || app.busy || isOver()) return;
  const gen = ++app.evalGen;
  const fen = app.state.fen;
  const res = await analyseHere(700, 1);
  if (gen !== app.evalGen || !app.state || app.state.fen !== fen) return;
  const line = res.lines[0];
  if (!line) return;
  let pct, label;
  if (line.mate !== null) { pct = line.mate > 0 ? 100 : 0; label = 'M' + Math.abs(line.mate); }
  else {
    pct = 50 + 50 * (2 / (1 + Math.exp(-0.00368208 * line.cp)) - 1);
    label = (Math.abs(line.cp) / 100).toFixed(1);
  }
  $('evalFill').style.height = pct + '%';
  $('evalText').textContent = label;
}

// ------------------------------------------------------------------ Zuege
async function playUser(uci) {
  if (!myTurn()) return;
  const wasEdit = app.editAi;
  app.selected = null;
  app.arrows = [];
  app.state = await callJson('play', uci);
  if (wasEdit) {
    app.editAi = null;
    note('Neuer KI-Zug gesetzt - jetzt bist du am Zug.');
  }
  render();
  save();
  if (!app.sandbox && !isOver() && app.state.turn !== app.human) aiMove();
  else refreshEval();
}

async function aiMove() {
  if (app.busy || isOver() || app.sandbox) return;
  app.busy = true;
  app.evalGen++;
  render();
  const s = app.settings;
  const t0 = performance.now();
  let d;
  try {
    d = await callJson('think', s.maximum ? 3200 : s.elo, s.style, s.timeMs, true, s.book, s.resign, app.comeback !== null);
  } catch (e) {
    app.busy = false; render(); toast('Engine-Fehler: ' + e.message); return;
  }
  if (d.resign && app.comeback === null) {
    app.busy = false;
    render();
    offerResign(d);
    return;
  }
  if (!d.move) { app.busy = false; render(); return; }
  // Menschliche Bedenkzeit: einfache Zuege kommen schnell, schwere brauchen laenger.
  const wait = Math.min(d.feelMs || 0, 2500) - (performance.now() - t0);
  if (wait > 0) await new Promise((r) => setTimeout(r, wait));
  await animate(d.move);
  app.state = await callJson('play', d.move);
  app.busy = false;
  let text = '';
  if (d.opening) text += `<b>${esc(d.opening)}</b> `;
  if (d.taunt) text += '"' + esc(d.taunt) + '"';
  else if (d.note) text += esc(d.note);
  note(text);
  render();
  save();
  refreshEval();
}

// Die KI steht klar verloren und bietet die Aufgabe an. Ablehnen = Comeback-Modus fuer den Rest der Partie.
function offerResign(d) {
  const why = d.mate !== null && d.mate < 0 ? `Matt in ${-d.mate} ist nicht mehr abzuwenden.`
    : d.cp !== null ? `Stellung verloren (${(d.cp / 100).toFixed(1)}).` : 'Stellung verloren.';
  $('offerText').textContent = why;
  note('<b>KI:</b> Ich stehe verloren. Nimmst du meine Aufgabe an?');
  $('dlgOffer').showModal();
}
$('dlgOffer').addEventListener('cancel', (e) => e.preventDefault());   // nur ueber die Knoepfe
$('offerAccept').onclick = () => {
  $('dlgOffer').close();
  app.resigned = 'Die KI gibt auf - gut gespielt!';
  note('<b>KI:</b> Gut gespielt - ich gebe auf.');
  render(); save();
};
$('offerDecline').onclick = () => {
  $('dlgOffer').close();
  app.comeback = app.state.moves.length;
  note('<b>KI:</b> Na gut. Dann suche ich das krasseste Comeback.');
  toast('Comeback-Modus aktiv');
  save();
  aiMove();
};

function animate(uci) {
  return new Promise((resolve) => {
    const from = squareXY(uci.slice(0, 2)), to = squareXY(uci.slice(2, 4));
    const fromEl = squares[from.y * 8 + from.x];
    const img = fromEl.querySelector('.pc');
    if (!img) { resolve(); return; }
    const size = boardEl.clientWidth / 8;
    const a = img.cloneNode();
    a.className = 'anim';
    a.style.width = a.style.height = size + 'px';
    a.style.left = from.x * size + 'px';
    a.style.top = from.y * size + 'px';
    boardEl.appendChild(a);
    img.style.visibility = 'hidden';
    requestAnimationFrame(() => {
      a.style.transform = `translate(${(to.x - from.x) * size}px, ${(to.y - from.y) * size}px)`;
    });
    setTimeout(() => { a.remove(); resolve(); }, 210);
  });
}

// Promotion: Figur waehlen lassen
function choosePromotion(color) {
  return new Promise((resolve) => {
    const row = $('promoRow');
    row.innerHTML = '';
    for (const p of ['q', 'r', 'b', 'n']) {
      const b = document.createElement('button');
      b.type = 'button';
      b.innerHTML = `<img alt="${p}" src="${pieceSrc(color + p.toUpperCase())}">`;
      b.onclick = () => { $('dlgPromo').close(); resolve(p); };
      row.appendChild(b);
    }
    $('dlgPromo').showModal();
  });
}

async function tryMove(from, to) {
  const opts = app.state.legal.filter((u) => u.startsWith(from + to));
  if (!opts.length) return false;
  let uci = opts[0];
  if (opts.length > 1) {
    const color = app.state.turn;
    uci = from + to + await choosePromotion(color);
  }
  await playUser(uci);
  return true;
}

// ------------------------------------------------------------------ Eingabe: Tippen und Ziehen
let drag = null;
function squareFromPoint(x, y) {
  const r = boardEl.getBoundingClientRect();
  if (x < r.left || y < r.top || x >= r.right || y >= r.bottom) return null;
  const c = Math.floor((x - r.left) / (r.width / 8)), row = Math.floor((y - r.top) / (r.height / 8));
  return squareAt(row * 8 + c);
}
function ownPiece(sq) {
  const p = parseFen(app.state.fen)[sq];
  return p && p[0] === app.state.turn;
}

boardEl.addEventListener('pointerdown', async (e) => {
  if (!app.state) return;
  const sq = squareFromPoint(e.clientX, e.clientY);
  if (!sq) return;
  if (!myTurn()) {
    if (app.busy) toast('Die KI denkt nach ...', 1200);
    return;
  }
  if (app.selected && app.selected !== sq && !ownPiece(sq)) {
    const from = app.selected;
    app.selected = null;
    if (!(await tryMove(from, sq))) render();
    return;
  }
  if (ownPiece(sq)) {
    app.selected = sq;
    render();
    const img = squares.find((el, i) => squareAt(i) === sq).querySelector('.pc');
    if (img) {
      const g = img.cloneNode();
      g.className = 'ghost';
      const size = boardEl.clientWidth / 8;
      g.style.width = g.style.height = size + 'px';
      g.style.left = e.clientX + 'px';
      g.style.top = e.clientY + 'px';
      g.hidden = true;
      document.body.appendChild(g);
      drag = { from: sq, ghost: g, img, x: e.clientX, y: e.clientY, moved: false };
      boardEl.setPointerCapture(e.pointerId);
    }
  } else if (app.selected) {
    app.selected = null;
    render();
  }
});
boardEl.addEventListener('pointermove', (e) => {
  if (!drag) return;
  if (!drag.moved && Math.hypot(e.clientX - drag.x, e.clientY - drag.y) > 6) {
    drag.moved = true;
    drag.ghost.hidden = false;
    drag.img.classList.add('drag');
  }
  drag.ghost.style.left = e.clientX + 'px';
  drag.ghost.style.top = e.clientY + 'px';
});
async function endDrag(e) {
  if (!drag) return;
  const d = drag;
  drag = null;
  d.ghost.remove();
  d.img.classList.remove('drag');
  if (!d.moved) return; // nur getippt: Auswahl bleibt bestehen
  const to = e ? squareFromPoint(e.clientX, e.clientY) : null;
  if (to && to !== d.from) {
    app.selected = null;
    if (!(await tryMove(d.from, to))) render();
  }
}
boardEl.addEventListener('pointerup', endDrag);
boardEl.addEventListener('pointercancel', () => endDrag(null));

// ------------------------------------------------------------------ Knoepfe
$('btnUndo').onclick = async () => {
  if (app.busy || !app.state) return;
  app.evalGen++;
  app.arrows = [];
  app.selected = null;
  app.resigned = '';
  app.bannerShown = false;
  $('banner').hidden = true;
  let n = 1;
  if (!app.sandbox) {
    if (app.editAi) { app.editAi = null; n = 0; }
    else n = app.state.turn === app.human ? 2 : 1;
  }
  n = Math.min(n, app.state.moves.length);
  if (n > 0) app.state = await callJson('undo', n);
  if (app.comeback !== null && app.state.moves.length < app.comeback) app.comeback = null;   // vor die Ablehnung zurueck
  note('');
  render();
  save();
  if (!app.sandbox && !app.editAi && app.state.turn !== app.human && !isOver()) aiMove();
  else refreshEval();
};

$('btnEdit').onclick = async () => {
  if (app.busy || !app.state || app.sandbox) return;
  if (app.editAi) { // abbrechen: alten Zug wieder ausfuehren
    toast('KI rechnet ihren Zug neu.');
    app.editAi = null;
    app.arrows = [];
    render();
    aiMove();
    return;
  }
  const moves = app.state.moves;
  // Der letzte Zug war von der KI, wenn jetzt der Mensch am Zug ist.
  if (!moves.length || app.state.turn !== app.human) {
    toast('Der letzte Zug war deiner - nimm ihn mit "Zurueck" zurueck.');
    return;
  }
  const old = moves[moves.length - 1];
  app.resigned = '';
  app.bannerShown = false;
  $('banner').hidden = true;
  app.state = await callJson('undo', 1);
  app.editAi = old.san;
  app.arrows = [{ uci: old.uci, color: 'rgba(150,150,150,.75)' }];
  note(`KI spielte <b>${esc(old.san)}</b> - ziehe jetzt einen anderen Zug fuer die KI.`);
  render();
  save();
};

$('btnHint').onclick = async () => {
  if (app.busy || !app.state || isOver()) return;
  app.evalGen++;
  toast('Suche den besten Zug ...', 1500);
  const fen = app.state.fen;
  const res = await analyseHere(1500, 1);
  if (!app.state || app.state.fen !== fen) return;
  const line = res.lines[0];
  if (!line) return;
  app.arrows = [{ uci: line.uci, color: 'rgba(255,170,0,.85)' }];
  note('Tipp: <b>' + esc(line.pv.split(' ').slice(0, 5).join(' ').replace(/\s*\d+\.+$/, '')) + '</b>');
  render();
};

$('btnSandbox').onclick = async () => {
  if (app.busy || !app.state) return;
  app.evalGen++;
  app.selected = null;
  app.arrows = [];
  if (app.sandbox) {
    const g = app.sandbox;
    app.sandbox = null;
    app.state = await callJson('load', g.startFen, g.moves.join(' '));
    app.resigned = g.resigned;
    app.bannerShown = isOver();
    note('Zurueck in der Partie.');
  } else {
    app.sandbox = { startFen: app.state.startFen, moves: app.state.moves.map((m) => m.uci), resigned: app.resigned };
    app.editAi = null;
    app.resigned = '';
    $('banner').hidden = true;
    note('Variante: ziehe frei fuer beide Seiten und probiere aus, was passiert waere. "Zur Partie" stellt alles wieder her.');
  }
  render();
  save();
  refreshEval();
};

$('btnMore').onclick = () => $('dlgMore').showModal();
$('moreClose').onclick = () => $('dlgMore').close();
$('mFlip').onclick = () => { app.flip = !app.flip; $('dlgMore').close(); render(); save(); };
$('mEval').onclick = () => { app.showEval = !app.showEval; render(); save(); refreshEval(); };
$('mResign').onclick = () => {
  $('dlgMore').close();
  if (isOver() || app.sandbox || !app.state) return;
  if (!confirm('Wirklich aufgeben?')) return;
  app.resigned = 'Du hast aufgegeben.';
  render(); save();
};
$('mCopy').onclick = async () => {
  const st = app.state;
  let pgn = '[Event "hehehhhh Schach"]\n[White "' + (app.human === 'w' ? 'Du' : 'KI') + '"]\n[Black "' + (app.human === 'b' ? 'Du' : 'KI') + '"]\n';
  if (st.startFen) pgn += '[SetUp "1"]\n[FEN "' + st.startFen + '"]\n';
  pgn += '\n' + $('moves').innerText.replace(/\s+/g, ' ').trim() + ' ' + (st.result || '*');
  try { await navigator.clipboard.writeText(pgn); toast('Partie kopiert.'); } catch (e) { toast('Kopieren nicht erlaubt.'); }
  $('dlgMore').close();
};
$('bannerClose').onclick = () => { $('banner').hidden = true; };
$('bannerNew').onclick = () => { $('banner').hidden = true; openNew(); };

// ------------------------------------------------------------------ Neue Partie
function openNew() {
  const s = app.settings;
  setSeg(s.color);
  $('elo').value = s.elo;
  $('eloOut').textContent = s.elo;
  $('maximum').checked = s.maximum;
  $('style').value = s.style;
  $('timeMs').value = String(s.timeMs);
  $('book').checked = s.book;
  $('resign').checked = s.resign;
  updateStyleText();
  $('dlgNew').showModal();
}
function setSeg(v) {
  document.querySelectorAll('#segColor button').forEach((b) => b.classList.toggle('on', b.dataset.v === v));
}
document.querySelectorAll('#segColor button').forEach((b) => { b.onclick = () => setSeg(b.dataset.v); });
$('elo').oninput = () => { $('eloOut').textContent = $('elo').value; };
$('style').onchange = updateStyleText;
function updateStyleText() {
  const st = app.styles.find((x) => x.id === $('style').value);
  $('styleText').textContent = st ? st.text : '';
}
$('btnNew').onclick = () => { if (!app.busy) openNew(); };
$('newCancel').onclick = () => $('dlgNew').close();
$('newStart').onclick = async () => {
  const on = document.querySelector('#segColor button.on');
  const s = app.settings;
  s.color = on ? on.dataset.v : 'w';
  s.elo = +$('elo').value;
  s.maximum = $('maximum').checked;
  s.style = $('style').value;
  s.timeMs = +$('timeMs').value;
  s.book = $('book').checked;
  s.resign = $('resign').checked;
  $('dlgNew').close();
  app.human = s.color === 'r' ? (Math.random() < .5 ? 'w' : 'b') : s.color;
  app.flip = false;
  app.sandbox = null;
  app.editAi = null;
  app.resigned = '';
  app.comeback = null;
  app.arrows = [];
  app.selected = null;
  app.bannerShown = false;
  app.evalGen++;
  app.state = await callJson('newGame', '');
  note(app.human === 'w' ? 'Du spielst Weiss - viel Glueck!' : 'Du spielst Schwarz - die KI beginnt.');
  $('evalFill').style.height = '50%';
  render();
  save();
  if (app.state.turn !== app.human) aiMove(); else refreshEval();
};

// ------------------------------------------------------------------ Start
(async function start() {
  if ('serviceWorker' in navigator && location.protocol.startsWith('http')) {
    navigator.serviceWorker.register('sw.js').catch(() => {});
  }
  app.styles = await callJson('styles');
  $('style').innerHTML = app.styles.map((s) => `<option value="${esc(s.id)}">${esc(s.name)}</option>`).join('');
  const saved = restore();
  if (saved) {
    Object.assign(app.settings, saved.settings || {});
    app.human = saved.human || 'w';
    app.flip = !!saved.flip;
    app.showEval = saved.showEval !== false;
    app.resigned = saved.resigned || '';
    app.comeback = typeof saved.comeback === 'number' ? saved.comeback : null;
    app.state = await callJson('load', saved.startFen || '', (saved.moves || []).join(' '));
    app.bannerShown = isOver();
  } else {
    app.state = await callJson('newGame', '');
  }
  render();
  if (!saved) openNew();
  else if (!isOver() && app.state.turn !== app.human) aiMove();
  else refreshEval();
})();
