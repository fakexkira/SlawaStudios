// Opens, places and closes the terminals. A message sent before a window is up waits for it.
import { join } from 'node:path';
import { os } from '../os/index.mjs';
const DIR = join(import.meta.dirname, '..', 'windows');
let way = 0;                                                                   // Windows: which kind of terminal worked
export const px = g => ({ w: g.cols * g.font * .65, h: g.rows * g.font * 1.37 });
// Six eyes, six sizes. They hang from the top right corner in columns, so none covers another.
export const EYES = [{ cols: 112, rows: 38, font: 9 }, { cols: 58, rows: 20, font: 8 }, { cols: 84, rows: 29, font: 8 }, { cols: 44, rows: 15, font: 8 }, { cols: 98, rows: 33, font: 8 }, { cols: 52, rows: 18, font: 9 }];
export function hang(i, scr) {
  let right = scr.w - 24, y = 40, wide = 0;
  for (let k = 0; ; k++) { const s = px(EYES[k]); if (y + s.h > scr.h - 60 && wide) { right -= wide + 30; y = 40; wide = 0; } const p = { x: Math.max(0, right - s.w), y }; if (k === i) return p; y += s.h + 50; wide = Math.max(wide, s.w); }
}
export class Windows {
  constructor(bus) {
    this.all = new Map(); this.n = 0;
    bus.on('join', p => { if (p.role === 'knock' || p.role === 'panel') return; const w = this.all.get(p.id); if (!w || w.peer) return p.drop(); w.peer = p; clearTimeout(w.late); clearTimeout(w.again); if (w.way) way = w.way; console.log(`${p.id} is open`); for (const m of w.queue.splice(0)) p.send(m); w.onUp?.(); });
    bus.on('leave', p => { const w = this.all.get(p.id); if (!w || w.peer !== p) return; this.all.delete(p.id); w.gone = true; console.log(`${p.id} closed after ${((Date.now() - w.at) / 1000).toFixed(1)} s`); w.onGone?.(); });
  }
  open(role, geo, { id = `${role}-${++this.n}`, onUp, onGone } = {}) {
    const w = { id, role, geo, queue: [], peer: null, onUp, onGone, at: Date.now(), send(m) { if (this.gone) return; this.peer ? this.peer.send(m) : this.queue.push(m); }, close() { this.send({ t: 'close' }); } };
    this.all.set(id, w); w.late = setTimeout(() => { if (!w.peer) { console.log(`${id} never opened`); this.all.delete(id); w.gone = true; w.onGone?.(true); } }, 30000);
    const g = { ...geo, back: role === 'control' ? 0 : os.focused(), x: Math.max(0, Math.round(geo.x)), y: Math.max(0, Math.round(geo.y)) };
    const argv = [process.execPath, join(DIR, role + '.mjs'), id, Buffer.from(JSON.stringify(g)).toString('base64url')]; w.way = way;
    const go = () => { try { os.open(argv, g, w.way); } catch (e) { console.log(`${id}: ${e.message}`); } }; go();
    if (process.platform === 'win32' && !way) w.again = setTimeout(() => { if (w.peer || w.gone) return; console.log(`${id}: no answer, trying another kind of terminal`); w.way = 1; go(); }, 8000);   // if both turn up, the second is sent away
    return w;
  }
  of(role) { return [...this.all.values()].filter(w => w.role === role); }
  tell(role, m) { for (const w of this.of(role)) if (w.peer) w.peer.send(m); }
}
