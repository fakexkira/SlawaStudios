// Opens, places and closes the terminals. A message sent before a window is up waits for it.
import { join } from 'node:path';
import { os } from '../os/index.mjs';
const DIR = join(import.meta.dirname, '..', 'windows');
export const px = g => ({ w: g.cols * g.font * .65, h: g.rows * g.font * 1.37 });
export class Windows {
  constructor(bus) {
    this.all = new Map(); this.n = 0;
    bus.on('join', p => { if (p.role === 'knock') return; const w = this.all.get(p.id); if (!w || w.peer) return p.drop(); w.peer = p; clearTimeout(w.late); for (const m of w.queue.splice(0)) p.send(m); w.onUp?.(); });
    bus.on('leave', p => { const w = this.all.get(p.id); if (!w || w.peer !== p) return; this.all.delete(p.id); w.gone = true; w.onGone?.(); });
  }
  open(role, geo, { id = `${role}-${++this.n}`, onUp, onGone } = {}) {
    const w = { id, role, geo, queue: [], peer: null, onUp, onGone, at: Date.now(), send(m) { if (this.gone) return; this.peer ? this.peer.send(m) : this.queue.push(m); }, close() { this.send({ t: 'close' }); } };
    this.all.set(id, w); w.late = setTimeout(() => { if (!w.peer) { this.all.delete(id); w.gone = true; w.onGone?.(true); } }, 20000);
    const g = { ...geo, back: role === 'control' ? 0 : os.focused(), x: Math.max(0, Math.round(geo.x)), y: Math.max(0, Math.round(geo.y)) };
    os.open([process.execPath, join(DIR, role + '.mjs'), id, Buffer.from(JSON.stringify(g)).toString('base64url')], g); return w;
  }
  of(role) { return [...this.all.values()].filter(w => w.role === role); }
  tell(role, m) { for (const w of this.of(role)) if (w.peer) w.peer.send(m); }
}
