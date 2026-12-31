// Where on the screen is this terminal? The system knows on Windows and X11; elsewhere the terminal is asked.
import { os } from '../os/index.mjs';
let told = null, px = null;
export function report(r) { if (r[0] === 3) told = { x: r[1], y: r[2] }; if (r[0] === 4) px = { h: r[1], w: r[2] }; }
export function where(out, guess, cols, rows) {
  const w = os.ownWindow(); if (w) return w;
  out.write('\x1b[13t\x1b[14t'); return { ...guess, ...(told || {}), ...(px || { w: cols * guess.font * .6, h: rows * guess.font * 1.2 }) };
}
