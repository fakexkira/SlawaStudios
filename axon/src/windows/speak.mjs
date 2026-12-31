// The mouth: a terminal that opens when AXON speaks. Text and voice arrive here together.
import { createRequire } from 'node:module';
import { Rows, C, lines, cut } from '../tty/text.js';
import { open } from '../tty/window.js';

let full = '', shown = 0, ended = false, cutOff = false, small = false, level = 0, scroll = 0, quietAt = 0, pinned = false; const rows = new Rows(), JUNK = '#%&$@01/\\<>{}[]=+*';
const w = open('speak', { mouse: true, onSize: () => { rows.clear(); w.out.write('\x1b[2J'); }, onEnd: () => mute(), onMsg(m) {
  if (m.t === 'say') { small = true; full = m.text; } if (m.t === 'delta') full += m.text;
  if (m.t === 'audio') { const b = Buffer.from(m.pcm, 'base64'); play(new Int16Array(b.buffer.slice(b.byteOffset, b.byteOffset + b.byteLength)), m.rate); }
  if (m.t === 'hush') { mute(); ended = true; shown = full.length; } if (m.t === 'end') { ended = true; cutOff = !!m.cut; }
}, onInput(e) {
  if (e.key === 'escape') return w.end(); if (e.key === 'ctrl' && e.ch === 'p') { pinned = !pinned; return w.send({ t: 'pin', on: pinned }); } if (e.key === 'ctrl' && e.ch === 's') return mute();
  if (e.mouse === 'wheelup' || e.key === 'up') scroll += 2; if (e.mouse === 'wheeldown' || e.key === 'down') scroll = Math.max(0, scroll - 2); if (e.key === 'pageup') scroll += 14; if (e.key === 'pagedown') scroll = Math.max(0, scroll - 14); if (e.paste || (e.key && !/^(up|down|page)/.test(e.key))) w.send({ t: 'key', e });
} });

// ---------- the voice ----------
let sp = null, dead = false, queue = [], played = 0, total = 0, rateNow = 0, t0 = 0; const env = [];
function play(pcm, rate) {
  if (dead) return;
  try { if (!sp) { const { PvSpeaker } = createRequire(import.meta.url)('@picovoice/pvspeaker-node'); sp = new PvSpeaker(rate, 16, { bufferSizeSecs: 1 }); sp.start(); rateNow = rate; rows.clear(); w.out.write('\x1b[2J'); } } catch { dead = true; rows.clear(); w.out.write('\x1b[2J'); return; }   // sound drivers like to write into the window; wipe that. No loudspeaker: the words stay
  const now = performance.now(); if (t0 + total / rateNow * 1000 < now) { t0 = now + 40; total = 0; env.length = 0; }                                                                                                      // where in time each sound will be heard
  for (let i = 0; i < pcm.length; i += 512) { let e = 0; const n = Math.min(512, pcm.length - i); for (let k = 0; k < n; k++) e += pcm[i + k] ** 2; env.push(Math.min(1, Math.sqrt(e / n) / 32768 * 4.2)); } total += Math.ceil(pcm.length / 512) * 512; queue.push(pcm);
}
function pump() { while (sp && queue.length) { const q = queue[0]; let n = 0; try { n = sp.write(q.buffer.slice(q.byteOffset, q.byteOffset + q.byteLength)); } catch { mute(); dead = true; return; } if (n >= q.length) queue.shift(); else { queue[0] = q.slice(n); break; } } }
function mute() { queue = []; env.length = 0; total = 0; t0 = 0; const s = sp; sp = null; if (s) try { s.stop(); s.release(); } catch { /* already silent */ } }
const talking = () => !!sp && performance.now() < t0 + total / rateNow * 1000;

// ---------- the words ----------
function draw() {
  pump(); const cols = w.out.columns || 80, height = w.out.rows || 24, W = cols - 4, behind = full.length - shown;
  if (behind > 0) shown = Math.min(full.length, shown + Math.max(small ? 1 : 2, Math.ceil(behind / 14)));
  const voice = talking(); level = voice ? env[Math.floor((performance.now() - t0) / 1000 * rateNow / 512)] || 0 : behind > 0 ? .15 + Math.random() * .3 : 0; if (voice || behind > 0) w.send({ t: 'level', v: +level.toFixed(3) });
  const l = lines(full.slice(0, shown), W), room = height - 3; scroll = Math.min(scroll, Math.max(0, l.length - room)); const top = Math.max(0, l.length - room - scroll), out = [];
  const bars = Math.max(6, Math.min(34, cols - 34)), wave = Array.from({ length: bars }, (_, i) => ' .:-=+*#%@'[Math.min(9, Math.round(level * 11 * Math.abs(Math.sin(i * 1.7 + performance.now() / 70)) ** .7))]).join('');
  out.push(` ${voice || behind > 0 ? C.ember : C.dim}${cut(voice ? 'speaking' : behind > 0 ? 'writing' : cutOff ? 'interrupted' : 'said', 12).padEnd(12)}${C.mid}${wave}`, '');
  for (let i = 0; i < room; i++) {
    const x = l[top + i]; if (!x) { out.push(''); continue; } let s = x.s;
    if (behind > 0 && top + i === l.length - 1) s += C.ember + Array.from({ length: Math.min(5, Math.max(0, W - s.length)) }, () => JUNK[Math.random() * JUNK.length | 0]).join('');       // the next letters are still being decided
    else if (level > .35 && s.length > 8 && Math.random() < .02) { const k = Math.random() * (s.length - 3) | 0; s = s.slice(0, k) + JUNK[Math.random() * JUNK.length | 0] + s.slice(k + 1); }
    out.push('  ' + x.c + s);
  }
  if (!small) out.push(` ${C.dim}${cut(`esc closes   ctrl+p ${pinned ? 'lets go' : 'keeps it open'}   ctrl+s silences${l.length > room ? '   wheel scrolls' : ''}`, cols - 2)}`);
  const o = rows.paint(out.slice(0, height), height); if (o) w.out.write(o);
  if (ended && !voice && !queue.length && behind <= 0) { quietAt ||= Date.now(); if (small && Date.now() - quietAt > 3200) return w.end(); } else quietAt = 0;
  setTimeout(draw, 40);
}
draw();
