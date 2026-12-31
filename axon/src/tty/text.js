// Text for a terminal: measuring, wrapping, a little markdown, and making foreign text harmless.
import { fg } from './screen.js';
export const C = { dim: fg([92, 94, 98]), mid: fg([142, 144, 148]), text: fg([188, 188, 186]), bright: fg([232, 230, 222]), ember: fg([214, 100, 30]), blood: fg([206, 34, 28]), off: '\x1b[22m\x1b[27m' };
const ESC = /\x1b\][^\x07\x1b]*(?:\x07|\x1b\\)|\x1b[P_^X][^\x1b]*\x1b\\|\x1b\[[0-9;?<>=!]*[ -/]*[@-~]|\x1b./g;
// Files, web pages and answers must never be able to steer the terminal.
export const safe = s => String(s ?? '').replace(ESC, '').replace(/\r\n?/g, '\n').replace(/\t/g, '  ').replace(/[\x00-\x09\x0b-\x1f\x7f-\x9f\u200e\u200f\u202a-\u202e\u2066-\u2069]/g, '');
const wide = c => c >= 0x1100 && (c <= 0x115f || (c >= 0x2e80 && c <= 0xa4cf) || (c >= 0xac00 && c <= 0xd7a3) || (c >= 0xf900 && c <= 0xfaff) || (c >= 0xfe30 && c <= 0xfe6f) || (c >= 0xff00 && c <= 0xff60) || (c >= 0x1f300 && c <= 0x1faff) || (c >= 0x20000 && c <= 0x3fffd));
const zero = /[\p{Mn}\p{Me}\u200b-\u200d\ufe0f]/u;
export const width = s => { let n = 0; for (const ch of s) { const c = ch.codePointAt(0); n += c < 0x300 ? 1 : zero.test(ch) ? 0 : wide(c) ? 2 : 1; } return n; };
export const cut = (s, w) => { if (width(s) <= w) return s; let n = 0, o = ''; for (const ch of s) { const k = width(ch); if (n + k > w - 1) break; o += ch; n += k; } return o + '…'; };
export const pad = (s, w) => { s = cut(s, w); return s + ' '.repeat(Math.max(0, w - width(s))); };
export function wrap(text, w, hang = '') {
  const out = []; w = Math.max(4, w);
  for (const para of text.split('\n')) {
    let line = '', n = 0; const first = out.length, push = () => { out.push(line.trimEnd()); line = hang; n = width(hang); };
    for (const word of para.match(/\s+|\S+/g) || ['']) {
      let k = width(word); if (n + k <= w) { line += word; n += k; continue; } if (/^\s/.test(word)) { push(); continue; }
      if (line.trim() && out.length >= first) push(); if (n + k <= w) { line += word; n += k; continue; }
      for (const ch of word) { k = width(ch); if (n + k > w) push(); line += ch; n += k; }
    }
    out.push(line.trimEnd());
  }
  return out;
}
// Markdown to [{ s, c }] lines: headings bright, code in ember, the rest plain.
export function lines(md, w) {
  const out = []; let code = false;
  for (const raw of safe(md).split('\n')) {
    if (/^\s*```/.test(raw)) { code = !code; out.push({ s: code ? '┌' + '─'.repeat(3) + raw.trim().slice(3) : '└───', c: C.dim }); continue; }
    if (code) { for (const s of wrap(raw, w - 2)) out.push({ s: '│ ' + s, c: C.ember }); continue; }
    const h = raw.match(/^#{1,6}\s+(.*)/), b = raw.match(/^(\s*)([-*]|\d+\.)\s+(.*)/), plain = t => t.replace(/\*\*(.+?)\*\*/g, '$1').replace(/`([^`]+)`/g, '$1').replace(/\[([^\]]+)\]\((https?:[^)]+)\)/g, '$1 ($2)');
    if (h) for (const s of wrap(plain(h[1]), w)) out.push({ s, c: C.bright });
    else if (b) { const lead = b[1] + (/\d/.test(b[2]) ? b[2] : '·') + ' '; for (const s of wrap(lead + plain(b[3]), w, ' '.repeat(lead.length))) out.push({ s, c: C.text }); }
    else for (const s of wrap(plain(raw), w)) out.push({ s, c: C.text });
  }
  return out;
}
// Repaints only the rows that changed. rows: ready-made strings, already cut to width.
export class Rows { was = []; paint(rows, height = 0) { let o = ''; while (rows.length < height) rows.push(''); rows.forEach((r, i) => { if (this.was[i] !== r) o += `\x1b[${i + 1};1H${C.off}${r}\x1b[K`; }); this.was = rows; return o; } clear() { this.was = []; } }
