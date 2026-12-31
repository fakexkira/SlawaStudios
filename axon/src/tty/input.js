// Raw terminal bytes -> { key, ch, ctrl, alt } | { mouse, x, y, down } | { paste } | { report }
import { StringDecoder } from 'node:string_decoder';
const CSI = { A: 'up', B: 'down', C: 'right', D: 'left', H: 'home', F: 'end', Z: 'backtab' }, TILDE = { 1: 'home', 3: 'delete', 4: 'end', 5: 'pageup', 6: 'pagedown', 7: 'home', 8: 'end', 12: 'f2' };
export class Input {
  constructor(emit) { this.emit = emit; this.buf = ''; this.dec = new StringDecoder('utf8'); this.paste = null; }
  feed(d) { this.buf += this.dec.write(d); clearTimeout(this.t); this.#eat(); if (this.buf) this.t = setTimeout(() => { if (this.buf === '\x1b') this.emit({ key: 'escape' }); this.buf = ''; }, 60); }
  #eat() {
    while (this.buf) {
      if (this.paste !== null) { const e = this.buf.indexOf('\x1b[201~'); if (e < 0) { const keep = Math.min(5, this.buf.length); this.paste += this.buf.slice(0, -keep); this.buf = this.buf.slice(-keep); return; } this.emit({ paste: this.paste + this.buf.slice(0, e) }); this.buf = this.buf.slice(e + 6); this.paste = null; continue; }
      const b = this.buf; let m;
      if (b[0] === '\x1b') {
        if (b.startsWith('\x1b[200~')) { this.paste = ''; this.buf = b.slice(6); continue; }
        if ((m = b.match(/^\x1b\[<(\d+);(\d+);(\d+)([Mm])/))) { const n = +m[1]; this.emit({ mouse: n & 64 ? (n & 1 ? 'wheeldown' : 'wheelup') : n & 32 ? 'move' : ['left', 'middle', 'right'][n & 3] || 'none', x: m[2] - 1, y: m[3] - 1, down: m[4] === 'M' }); }
        else if ((m = b.match(/^\x1b\[(\d*(?:;\d+)*)t/))) this.emit({ report: m[1].split(';').map(Number) });
        else if ((m = b.match(/^\x1b\[(\d*)(?:;(\d+))?([A-Z~])/))) { const mod = (+m[2] || 1) - 1; this.emit({ key: m[3] === '~' ? TILDE[m[1]] || 'unknown' : CSI[m[3]] || 'unknown', shift: !!(mod & 1), alt: !!(mod & 2), ctrl: !!(mod & 4) }); }
        else if ((m = b.match(/^\x1bO([A-Z])/))) this.emit({ key: CSI[m[1]] || (m[1] === 'Q' ? 'f2' : 'unknown') });
        else if ((m = b.match(/^\x1b([\r\n\x7f a-z])/))) this.emit(m[1] === '\r' || m[1] === '\n' ? { key: 'newline' } : m[1] === '\x7f' ? { key: 'killword' } : { key: 'alt', ch: m[1], alt: true });
        else if (/^\x1b(\[[<\d;?]*|O)?$/.test(b) && b.length < 40) return;                          // the rest is still on its way
        else m = ['\x1b'];
        this.buf = b.slice(m[0].length); continue;
      }
      const ch = String.fromCodePoint(b.codePointAt(0)), c = ch.codePointAt(0); this.buf = b.slice(ch.length);
      if (c === 13) this.emit({ key: 'enter' }); else if (c === 10) this.emit({ key: 'newline' }); else if (c === 9) this.emit({ key: 'tab' }); else if (c === 127 || c === 8) this.emit({ key: 'backspace' });
      else if (c < 32) this.emit({ key: 'ctrl', ch: String.fromCharCode(c + 96), ctrl: true }); else this.emit({ key: 'char', ch });
    }
  }
}
