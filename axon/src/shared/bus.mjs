// The nerve: every window is its own process, joined to the core by newline-delimited JSON over loopback TCP.
// The first line must carry a random token that only this user's account can read.
import net from 'node:net';
import { randomBytes, timingSafeEqual } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { EventEmitter } from 'node:events';
import { HOME, writePrivate } from './settings.mjs';
const FILE = join(HOME, 'nerve.json'), MAX = 8 * 1024 * 1024;

function lines(sock, onMsg) {
  let buf = ''; sock.setEncoding('utf8'); sock.setNoDelay(true); sock.on('error', () => {});
  sock.on('data', d => {
    buf += d; if (buf.length > MAX) return sock.destroy();
    for (let i; (i = buf.indexOf('\n')) >= 0;) { const line = buf.slice(0, i); buf = buf.slice(i + 1); let m; try { m = JSON.parse(line); } catch { return sock.destroy(); } if (m && typeof m.t === 'string') onMsg(m); else return sock.destroy(); }
  });
}
const same = (a, b) => { const x = Buffer.from(String(a)), y = Buffer.from(b); return x.length === y.length && timingSafeEqual(x, y); };

// emits join(peer), leave(peer), msg(message, peer); peer = { role, id, send }
export class BusServer extends EventEmitter {
  peers = new Set();
  async listen() {
    const token = randomBytes(24).toString('hex');
    this.server = net.createServer(sock => {
      let peer = null; const kick = setTimeout(() => peer || sock.destroy(), 3000);
      lines(sock, m => {
        if (peer) return this.emit('msg', m, peer);
        if (m.t !== 'hello' || !same(m.token, token)) return sock.destroy();
        peer = { role: String(m.role), id: String(m.id), send: x => sock.writableLength < 1e6 && sock.write(JSON.stringify(x) + '\n'), drop: () => sock.destroy() };
        this.peers.add(peer); this.emit('join', peer);
      });
      sock.on('close', () => { clearTimeout(kick); if (peer) { this.peers.delete(peer); this.emit('leave', peer); } });
    });
    await new Promise((res, rej) => this.server.once('error', rej).listen(0, '127.0.0.1', res));
    writePrivate(FILE, JSON.stringify({ port: this.server.address().port, token }));
  }
  send(role, m) { for (const p of this.peers) if (p.role === role) p.send(m); }
  close() { for (const p of this.peers) p.drop(); this.server?.close(); }
}
// emits up, down, msg
export class BusClient extends EventEmitter {
  constructor(role, id = '') { super(); this.role = role; this.id = id; }
  start() {
    let info; try { info = JSON.parse(readFileSync(FILE, 'utf8')); } catch { return void setImmediate(() => this.emit('down')); }
    const s = this.sock = net.connect(info.port, '127.0.0.1', () => { s.write(JSON.stringify({ t: 'hello', token: info.token, role: this.role, id: this.id }) + '\n'); this.up = true; this.emit('up'); });
    lines(s, m => this.emit('msg', m)); s.on('close', () => { this.up = false; this.emit('down'); });
  }
  send(m) { if (!this.up) return false; this.sock.write(JSON.stringify(m) + '\n'); return true; }
  stop() { this.sock?.destroy(); }
}
