// The control terminal: write or talk here. Answers come in another window.
import { C, Rows, safe, wrap, cut, pad, width } from '../tty/text.js';
import { bg, BG } from '../tty/screen.js';
import { open } from '../tty/window.js';

let log = [], st = {}, card = null, cardAt = 0, typedAt = 0, text = '', at = 0, scroll = 0, level = 0, hold = 0, hist = [], hi = 0, draft = '', dirty = true, peek = 0, more = false, btn = { y: -1, x0: 0, x1: 0 }, opts = []; const rows = new Rows();
const w = open('control', { mouse: true, onSize: () => { rows.clear(); dirty = true; w.out.write('\x1b[2J'); }, onMsg(m) {
  if (m.t === 'log') { log.push(m.m); if (m.m.k === 'you' && m.m.voice && hist.at(-1) !== m.m.text) { hist.push(m.m.text); hi = hist.length; } if (log.length > 200) log.shift(); } if (m.t === 'history') log = [...m.log]; if (m.t === 'status') st = m; if (m.t === 'level') level = m.v; if (m.t === 'key') input(m.e);
  if (m.t === 'card') { if (m.card?.id !== card?.id) { cardAt = Date.now(); peek = 0; } card = m.card; } dirty = true;
}, onInput: input });
const chars = () => Array.from(text), put = s => { const c = chars(); const a = Array.from(s); c.splice(at, 0, ...a); text = c.join(''); at += a.length; typedAt = Date.now(); };
const cutOut = (a, b) => { const c = chars(); c.splice(a, b - a); text = c.join(''); at = a; };
const word = d => { const c = chars(); let i = at; if (d < 0) { while (i > 0 && /\s/.test(c[i - 1])) i--; while (i > 0 && !/\s/.test(c[i - 1])) i--; } else { while (i < c.length && /\s/.test(c[i])) i++; while (i < c.length && !/\s/.test(c[i])) i++; } return i; };
const roll = n => { if (more) peek = Math.max(0, peek - n); else scroll = Math.max(0, scroll + n); };                  // a long question scrolls before the log does
const talk = on => w.send({ t: 'talk', on });
// A key only answers a question that was on screen before you pressed it, never one that popped up while you typed.
const answer = k => { if (!card || Date.now() - cardAt < 700 || !card.options.some(o => o[0] === k)) return false; w.send({ t: 'card', id: card.id, key: k }); return true; };
function input(e) {
  dirty = true;
  if (e.paste !== undefined) return put(safe(e.paste));
  if (e.mouse) {
    if (e.mouse === 'wheelup') roll(3); if (e.mouse === 'wheeldown') roll(-3); if (e.mouse !== 'left') return;
    if (e.down) { if (e.y === btn.y && e.x >= btn.x0 && e.x < btn.x1) { if (st.listening || st.opening) { hold = 0; talk(false); } else { hold = Date.now(); talk(true); } return; } const o = opts.find(o => o.y === e.y && e.x >= o.x0 && e.x < o.x1); if (o) answer(o.k); }
    else if (hold) { if (Date.now() - hold > 450) talk(false); hold = 0; }                                       // held: stops on release. A short click keeps listening until the next one.
    return;
  }
  const n = chars().length;
  switch (e.key) {
    case 'char': if (!text && Date.now() - typedAt > 700 && answer(e.ch.toLowerCase())) return; put(e.ch); break;
    case 'newline': put('\n'); break; case 'enter': if (card && chars().length === 1 && answer(text.toLowerCase())) { text = ''; at = 0; break; } if (text.trim()) { w.send({ t: 'line', text }); if (hist.at(-1) !== text) hist.push(text); hi = hist.length; text = ''; at = 0; scroll = 0; } break;
    case 'backspace': if (at) cutOut(at - 1, at); typedAt = Date.now(); break; case 'delete': if (at < n) cutOut(at, at + 1); break; case 'killword': cutOut(word(-1), at); break;
    case 'left': at = e.ctrl || e.alt ? word(-1) : Math.max(0, at - 1); break; case 'right': at = e.ctrl || e.alt ? word(1) : Math.min(n, at + 1); break; case 'home': at = 0; break; case 'end': at = n; break;
    case 'up': if (hi > 0) { if (hi === hist.length) draft = text; text = hist[--hi]; at = chars().length; } break; case 'down': if (hi < hist.length) { hi++; text = hi === hist.length ? draft : hist[hi]; at = chars().length; } break;
    case 'pageup': roll(10); break; case 'pagedown': roll(-10); break; case 'f2': talk(!(st.listening || st.opening)); break;
    case 'escape': st.listening ? talk(false) : w.send({ t: 'stop' }); break;
    case 'ctrl': if (e.ch === 't') talk(!(st.listening || st.opening)); if (e.ch === 'u') cutOut(0, at); if (e.ch === 'w') cutOut(word(-1), at); if (e.ch === 'k') { text = chars().slice(0, at).join(''); } if (e.ch === 'a') at = 0; if (e.ch === 'e') at = n; if (e.ch === 'l') rows.clear();
      if (e.ch === 'c') { if (text) { text = ''; at = 0; } else if (st.busy) w.send({ t: 'stop' }); else w.send({ t: 'line', text: '/quit' }); }
  }
}
const LOOK = { you: ['> ', C.bright], axon: ['  ', C.mid], route: ['  ', C.dim], act: ['  ', C.ember], done: ['  ', C.dim], fail: ['! ', C.blood], info: ['  ', C.mid] };
function draw() {
  if (!dirty && !st.listening && !st.busy) return; dirty = false; const cols = w.out.columns || 80, height = w.out.rows || 24, W = cols - 2, out = [];
  const bits = [st.state || 'waking', st.brain && `mind ${st.brain}`, st.eyes && `eyes ${st.eyes}`, st.wake ? 'ears always open' : '', st.focus && `guarding ${cut(st.focus, 18)}`, st.night && `night ${st.night}`, st.front].filter(Boolean).join('  ');
  out.push(` ${C.bright}AXON ${st.state === 'idle' ? C.dim : C.ember}${cut(safe(bits), W - 6)}`, C.dim + '-'.repeat(cols));
  // --- the question, if there is one
  const q = []; opts = []; more = false;
  if (card) { const room = Math.max(3, height - 12), body = wrap(safe(card.body), W - 2); more = body.length > room; peek = Math.min(peek, Math.max(0, body.length - room)); for (const s of wrap(safe(card.title), W)) q.push(' ' + C.ember + s); for (const s of body.slice(peek, peek + room)) q.push('  ' + C.text + s); if (more) q.push(`  ${C.blood}lines ${peek + 1}-${Math.min(body.length, peek + room)} of ${body.length}, wheel or page keys show the rest`); }
  let bar = null; if (card) { bar = ' '; let x = 1; for (const [k, t] of card.options) { const s = `[${k}] ${t}`; opts.push({ k, x0: x, x1: x + width(s) }); x += width(s) + 3; bar += `${C.bright}[${k}]${C.text} ${t}   `; } }
  // --- the input, up to five lines of it
  const c = chars(), before = wrapIn(c.slice(0, at).join(''), W - 3), all = wrapIn(text, W - 3); let cy = before.length - 1, cx = width(before.at(-1)); const first = Math.max(0, Math.min(cy, all.length - 5)), seen = all.slice(first, first + 5); cy -= first;
  const bottom = 2 + seen.length, mid = height - out.length - bottom - q.length - (bar ? 2 : 0);
  // --- what happened
  const l = []; for (const m of log) { const [p, col] = LOOK[m.k] || LOOK.info, s = m.k === 'route' ? `${m.label}${m.agent && m.agent !== 'none' ? ` + ${m.agent}` : ''}: ${m.why || ''}` : m.k === 'axon' ? `"${m.text}"` : (m.voice ? '(spoken) ' : '') + m.text; wrap(safe(s), W - 2).forEach((x, i) => l.push(' ' + col + (i ? '  ' : p) + x)); }
  scroll = Math.max(0, Math.min(scroll, l.length - mid)); const end = l.length - scroll, part = l.slice(Math.max(0, end - mid), end); while (part.length < mid) part.unshift(''); out.push(...part);
  for (const s of q) out.push(s); if (bar) { opts.forEach(o => { o.y = out.length; }); out.push(bar, ''); }
  // --- the button
  const label = st.opening ? '[ ( ) wait, opening the microphone ]' : st.understanding ? '[ ( ) understanding ]' : st.listening ? `[ (o) listening, ${hold ? 'let go' : 'click'} to send ]` : st.voice === null ? '[ ( ) no ears yet: /voice install ]' : '[ ( ) hold to talk, or click ]'; btn = { y: out.length, x0: 1, x1: 1 + label.length }; const n = Math.max(0, cols - label.length - 6);
  out.push(` ${st.listening ? `${bg([120, 22, 16])}${C.bright}` : `${bg([34, 35, 38])}${C.text}`}${label}${bg(BG)} ${C.ember}${st.listening ? '|'.repeat(Math.round(level * Math.min(30, n))) : C.dim + cut(st.busy ? '  esc stops me' : '  ctrl+t talks too   /help', n)}`, C.dim + '-'.repeat(cols));
  const cursorRow = out.length + cy; seen.forEach((s, i) => out.push(` ${C.ember}${i || first ? ' ' : '>'} ${C.bright}${s}`));
  w.out.write(`\x1b[?25l${rows.paint(out.slice(0, height), height)}\x1b[${cursorRow + 1};${cx + 4}H\x1b[?25h`);
}
// Input wraps by character so the cursor is always exactly where the next letter goes.
function wrapIn(s, W) { const o = ['']; let n = 0; for (const ch of s) { if (ch === '\n') { o.push(''); n = 0; continue; } const k = width(ch); if (n + k > W) { o.push(''); n = 0; } o[o.length - 1] += ch; n += k; } return o; }
setInterval(draw, 50);
