// A window with an eye in it.
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { Field, bodyOf, nerves } from '../eye/field.js';
import { Mind } from '../eye/mind.js';
import { TONES } from '../eye/looks.js';
import { Screen, fg } from '../tty/screen.js';
import { cut, safe, width } from '../tty/text.js';
import { os } from '../os/index.mjs';
import { where } from '../tty/where.js';
import { open } from '../tty/window.js';

const mind = new Mind(); let field, screen, seed = 1, tone = 'auto', others = [], rect, cur = { x: 0, y: 0 }, look = null, down = 0, clicks, told = {};
// Until it works on something it is made of its own source code.
const self = safe(readFileSync(join(import.meta.dirname, '..', 'eye', 'field.js'), 'utf8')).replace(/\s+/g, ' '); let text = self, borrowed = 0;
const w = open('eye', { mouse: true, onSize: size, onMsg(m) {
  if (m.t === 'init') { seed = m.seed; tone = m.tone; mind.gx = .4; mind.open = 0; }
  if (m.t === 'sense') { told = m; if (!cur.own) cur = { x: m.x, y: m.y }; look = m.look; mind.level = m.level; mind.beat = m.beat; mind.sense.idle = m.idle; mind.sense.typing = m.typing; mind.setState(m.state); if (m.temper) mind.temper = m.temper; }
  if (m.t === 'fx') mind.effect(m.name); if (m.t === 'mood') mind.setMood(m.mood, m.secs); if (m.t === 'tone') tone = m.tone;
  if (m.t === 'world') { const mine = new Set(nerves(m.eyes).filter(n => n.includes(w.id)).flat()); meet(m.eyes.filter(e => e.id !== w.id && mine.has(e.id))); }
  if (m.t === 'text') { const s = safe(m.s).replace(/\s+/g, ' '); if (s.trim()) { text = ((borrowed ? text : '') + s).slice(-1600); while (text.length < 260) text += text; borrowed = 14; } }
}, onInput(e) {
  if (e.mouse === 'left' && e.down) { const now = Date.now(); if (now - down < 320) { clearTimeout(clicks); down = 0; w.send({ t: 'gaze' }); } else { down = now; clicks = setTimeout(() => w.send({ t: 'poke' }), 330); } }
  if (e.mouse === 'right' && e.down) w.send({ t: 'control' }); if (e.key || e.paste) w.send({ t: 'key', e });
} });
function size() { const c = w.out.columns || 80, r = w.out.rows || 24; field = new Field(c, r); screen = new Screen(c, r); w.out.write('\x1b[2J'); }
size(); try { os.boost?.(); } catch { /* ordinary speed then */ }
// The other eyes report twenty times a second. In between, they are carried on smoothly.
function meet(l) { others = l.map(o => { const b = others.find(x => x.id === o.id); return b ? { ...o, x: b.x, y: b.y, to: o, pose: b.pose } : { ...o, to: o, pose: { ...o.pose } }; }); }
function follow(dt) { const k = 1 - Math.exp(-dt * 24); for (const o of others) { o.x += (o.to.x - o.x) * k; o.y += (o.to.y - o.y) * k; for (const n in o.to.pose) { const v = o.to.pose[n]; o.pose[n] = typeof v === 'number' && Number.isFinite(o.pose[n]) && n !== 'glitch' ? o.pose[n] + (v - o.pose[n]) * k : v; } } }

const grey = fg([86, 88, 92]), hot = fg([176, 74, 26]); let last = performance.now(), frame = 0, fps = 0, bytes = 0, clear = true, sent = '', hudWas = ['', ''], pose; w.out.on('drain', () => { clear = true; });
// Every number shown is a real one.
function hud() {
  const c = field.cols, n = (v, k = 5) => String(v).padStart(k), side = (a, b) => { a = cut(a, c - 2); const g = c - 2 - width(a) - width(b); return ' ' + a + (g > 0 ? ' '.repeat(g) + b : ''); };
  return [side(`axon/${w.id}  pid ${process.pid}  ${mind.label}`, `cursor ${n(Math.round(cur.x))},${n(Math.round(cur.y))}  idle ${n((told.idle ?? 0).toFixed(1))}s`),
    side(`gaze ${mind.gx.toFixed(3).padStart(6)} ${mind.gy.toFixed(3).padStart(6)}  pupil ${mind.pupil.toFixed(2)}  anger ${mind.temper.anger.toFixed(2)}`, `${others.length ? `linked ${others.length}  ` : ''}${n(fps.toFixed(0), 3)} fps ${n(bytes, 6)} B`)];
}
// Fifty pictures a second, on a fixed clock. When the computer is short of time it gives up detail in the slow parts, not pictures.
const STEP = 20; let next = performance.now(), cost = 4, rectAt = 0, poseAt = 0, hudAt = 0;
function beat() {
  const now = performance.now(), dt = Math.min(.25, (now - last) / 1000); last = now; fps += (1 / Math.max(dt, .001) - fps) * .04; frame++;
  try { cur = { ...os.cursor(), own: true }; } catch { /* the core tells it */ }                                    // asked directly, so the gaze never waits for another process
  if (now - rectAt > 50 || !rect) { rectAt = now; rect = where(w.out, w.geo, field.cols, field.rows); const k = [rect.x, rect.y, rect.w, rect.h].map(Math.round).join(); if (k !== sent && w.send({ t: 'rect', ...rect })) sent = k; }
  const b = bodyOf(rect); mind.sense.dx = cur.x - b.x; mind.sense.dy = cur.y - b.y; mind.look = look ? { dx: look.x - b.x, dy: look.y - b.y } : null; follow(dt);
  const near = others.map(o => { const q = bodyOf(o); return { dx: q.x - b.x, dy: q.y - b.y, R: (q.R + b.R) / 2 }; }).sort((p, q) => Math.hypot(p.dx, p.dy) - Math.hypot(q.dx, q.dy))[0]; mind.kin = near && Math.hypot(near.dx, near.dy) < near.R * 9 ? near : null;
  pose = mind.step(dt); if (mind.asleep === false && mind.woke) mind.effect('flinch'); if (tone !== 'auto') { pose.tone = TONES[tone]; pose.heat = Math.max(.75, pose.heat); }
  if (borrowed && (borrowed -= dt) <= 0) { borrowed = 0; text = self; }
  if (now - poseAt > (others.length ? 48 : 400)) { poseAt = now; w.send({ t: 'pose', p: Object.fromEntries(Object.entries(pose).map(([k, v]) => [k, typeof v === 'number' ? +v.toFixed(4) : v])) }); }
  if (clear) {                                                                          // a slow terminal gets fewer pictures, never a backlog
    field.draw({ ...rect, seed }, pose, others, performance.timeOrigin / 1000 % 1e5 + now / 1000, text, Math.random, dt); let o = screen.paint(field, pose.tone, pose.heat, 1);
    if (now - hudAt > 200) { hudAt = now; hud().forEach((s, i) => { if (s !== hudWas[i]) { hudWas[i] = s; o += `\x1b[${i ? field.rows : 1};1H\x1b[22m${mind.state === 'idle' ? grey : hot}${s}\x1b[K`; } }); }
    if (o) { bytes = o.length; clear = w.out.write('\x1b[?2026h' + o + '\x1b[?2026l'); }
  }
  const end = performance.now(); cost += (end - now - cost) * .08; field.lazy = cost > 13 ? 12 : cost > 8 ? 8 : 4;
  next += STEP; if (next < end) next = end + 1; setTimeout(beat, Math.max(1, next - end));
}
beat();
