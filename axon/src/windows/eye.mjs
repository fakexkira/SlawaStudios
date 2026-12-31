// A window with an eye in it.
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { Field, bodyOf } from '../eye/field.js';
import { Mind } from '../eye/mind.js';
import { TONES } from '../eye/looks.js';
import { Screen, fg } from '../tty/screen.js';
import { cut, safe, width } from '../tty/text.js';
import { where } from '../tty/where.js';
import { open } from '../tty/window.js';

const mind = new Mind(); let field, screen, seed = 1, tone = 'auto', others = [], rect, cur = { x: 0, y: 0 }, look = null, down = 0, clicks;
// Until it works on something it is made of its own source code.
const self = safe(readFileSync(join(import.meta.dirname, '..', 'eye', 'field.js'), 'utf8')).replace(/\s+/g, ' '); let text = self, borrowed = 0;
const w = open('eye', { mouse: true, onSize: size, onMsg(m) {
  if (m.t === 'init') { seed = m.seed; tone = m.tone; mind.gx = .4; mind.open = 0; }
  if (m.t === 'sense') { cur = m; look = m.look; mind.level = m.level; mind.beat = m.beat; mind.sense.idle = m.idle; mind.sense.typing = m.typing; mind.setState(m.state); if (m.temper) mind.temper = m.temper; }
  if (m.t === 'fx') mind.effect(m.name); if (m.t === 'mood') mind.setMood(m.mood, m.secs); if (m.t === 'tone') tone = m.tone;
  if (m.t === 'world') others = m.eyes.filter(e => e.id !== w.id);
  if (m.t === 'text') { const s = safe(m.s).replace(/\s+/g, ' ').trim(); if (s) { text = ((borrowed ? text : '') + ' ' + s + ' ').slice(-1600); while (text.length < 260) text += text; borrowed = 14; } }
}, onInput(e) {
  if (e.mouse === 'left' && e.down) { const now = Date.now(); if (now - down < 320) { clearTimeout(clicks); down = 0; w.send({ t: 'gaze' }); } else { down = now; clicks = setTimeout(() => w.send({ t: 'poke' }), 330); } }
  if (e.mouse === 'right' && e.down) w.send({ t: 'control' }); if (e.key || e.paste) w.send({ t: 'key', e });
} });
function size() { const c = w.out.columns || 80, r = w.out.rows || 24; field = new Field(c, r); screen = new Screen(c, r); w.out.write('\x1b[2J'); }
size();

const grey = fg([86, 88, 92]), hot = fg([176, 74, 26]); let last = performance.now(), frame = 0, fps = 0, bytes = 0, clear = true, sent = '', hudWas = ['', ''], pose; w.out.on('drain', () => { clear = true; });
// Every number shown is a real one.
function hud() {
  const c = field.cols, n = (v, k = 5) => String(v).padStart(k), side = (a, b) => { a = cut(a, c - 2); const g = c - 2 - width(a) - width(b); return ' ' + a + (g > 0 ? ' '.repeat(g) + b : ''); };
  return [side(`axon/${w.id}  pid ${process.pid}  ${mind.label}`, `cursor ${n(Math.round(cur.x))},${n(Math.round(cur.y))}  idle ${n((cur.idle ?? 0).toFixed(1))}s`),
    side(`gaze ${mind.gx.toFixed(3).padStart(6)} ${mind.gy.toFixed(3).padStart(6)}  pupil ${mind.pupil.toFixed(2)}  anger ${mind.temper.anger.toFixed(2)}`, `${others.length ? `linked ${others.length}  ` : ''}${n(fps.toFixed(0), 3)} fps ${n(bytes, 6)} B`)];
}
function beat() {
  const now = performance.now(), dt = (now - last) / 1000; last = now; fps += (1 / Math.max(dt, .001) - fps) * .06; frame++;
  if (frame % 3 === 1 || !rect) { rect = where(w.out, w.geo, field.cols, field.rows); const k = [rect.x, rect.y, rect.w, rect.h].map(Math.round).join(); if (k !== sent && w.send({ t: 'rect', ...rect })) sent = k; }
  const b = bodyOf(rect); mind.sense.dx = cur.x - b.x; mind.sense.dy = cur.y - b.y; mind.look = look ? { dx: look.x - b.x, dy: look.y - b.y } : null;
  const near = others.map(o => { const q = bodyOf(o); return { dx: q.x - b.x, dy: q.y - b.y }; }).sort((p, q) => Math.hypot(p.dx, p.dy) - Math.hypot(q.dx, q.dy))[0]; mind.kin = near && Math.hypot(near.dx, near.dy) < b.R * 9 ? near : null;
  pose = mind.step(dt); if (mind.asleep === false && mind.woke) mind.effect('flinch'); if (tone !== 'auto') { pose.tone = TONES[tone]; pose.heat = Math.max(.75, pose.heat); }
  if (borrowed && (borrowed -= dt) <= 0) { borrowed = 0; text = self; }
  if (frame % (others.length ? 2 : 12) === 0) w.send({ t: 'pose', p: Object.fromEntries(Object.entries(pose).map(([k, v]) => [k, typeof v === 'number' ? +v.toFixed(4) : v])) });
  if (clear) {                                                                          // a slow terminal gets fewer frames, never a backlog
    field.draw({ ...rect, seed }, pose, others, performance.timeOrigin / 1000 % 1e5 + now / 1000, text); let o = screen.paint(field, pose.tone, pose.heat, 1);
    if (frame % 6 === 0) hud().forEach((s, i) => { if (s !== hudWas[i]) { hudWas[i] = s; o += `\x1b[${i ? field.rows : 1};1H\x1b[22m${mind.state === 'idle' ? grey : hot}${s}\x1b[K`; } });
    if (o) { bytes = o.length; clear = w.out.write('\x1b[?2026h' + o + '\x1b[?2026l'); }
  }
  setTimeout(beat, Math.max(4, 40 - (performance.now() - now)));
}
beat();
