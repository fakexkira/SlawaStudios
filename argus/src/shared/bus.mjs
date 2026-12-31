// The nerve between the two programs: newline-delimited JSON over loopback TCP.
// The first line must carry a random token that only this user's account can read.
import net from 'node:net';
import { randomBytes, timingSafeEqual } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { EventEmitter } from 'node:events';
import { HOME, writePrivate } from './settings.mjs';

const FILE = join(HOME, 'nerve.json');
const MAX = 24 * 1024 * 1024;

function lines(sock, onMsg) {
  let buf = '';
  sock.setEncoding('utf8');
  sock.on('data', d => {
    buf += d;
    if (buf.length > MAX) return sock.destroy();
    for (let i; (i = buf.indexOf('\n')) >= 0;) {
      const line = buf.slice(0, i); buf = buf.slice(i + 1);
      let m; try { m = JSON.parse(line); } catch { return sock.destroy(); }
      if (m && typeof m.t === 'string') onMsg(m); else return sock.destroy();
    }
  });
  sock.on('error', () => {});
}
const same = (a, b) => { const x = Buffer.from(String(a)), y = Buffer.from(b); return x.length === y.length && timingSafeEqual(x, y); };

export class BusServer extends EventEmitter {
  peers = new Set();
  async listen() {
    const token = randomBytes(24).toString('hex');
    this.server = net.createServer(sock => {
      let ok = false;
      const kick = setTimeout(() => ok || sock.destroy(), 3000);
      lines(sock, m => {
        if (ok) return this.emit('msg', m);
        if (m.t !== 'hello' || !same(m.token, token)) return sock.destroy();
        ok = true; this.peers.add(sock); this.emit('join', x => sock.write(JSON.stringify(x) + '\n'));
      });
      sock.on('close', () => { clearTimeout(kick); this.peers.delete(sock); });
    });
    await new Promise((res, rej) => this.server.once('error', rej).listen(0, '127.0.0.1', res));
    writePrivate(FILE, JSON.stringify({ port: this.server.address().port, token }));
  }
  send(m) { const s = JSON.stringify(m) + '\n'; for (const p of this.peers) p.write(s); }
  close() { for (const p of this.peers) p.destroy(); this.server?.close(); }
}

export class BusClient extends EventEmitter {
  start() {
    if (this.stopped) return;
    let info; try { info = JSON.parse(readFileSync(FILE, 'utf8')); } catch { return void this.#again(); }
    const s = this.sock = net.connect(info.port, '127.0.0.1', () => { s.write(JSON.stringify({ t: 'hello', token: info.token }) + '\n'); this.up = true; this.emit('up'); });
    lines(s, m => this.emit('msg', m));
    s.on('close', () => { if (this.up) { this.up = false; this.emit('down'); } this.#again(); });
  }
  #again() { if (!this.stopped) this.timer = setTimeout(() => this.start(), 900); }
  send(m) { if (!this.up) return false; this.sock.write(JSON.stringify(m) + '\n'); return true; }
  stop() { this.stopped = true; clearTimeout(this.timer); this.sock?.destroy(); }
}
