// Turns a Field into the fewest bytes that make the terminal match it.
import { LEVELS, SHADES } from '../eye/field.js';
export const BG = [9, 9, 10];
const rgb = c => `38;2;${c.map(v => Math.max(0, Math.min(255, Math.round(v)))).join(';')}`;
export const fg = c => `\x1b[${rgb(c)}m`, bg = c => `\x1b[4${rgb(c).slice(1)}m`;
export const enter = `\x1b[?1049h\x1b[?25l\x1b[?7l${bg(BG)}\x1b[2J`, leave = '\x1b[0m\x1b[?7h\x1b[?25h\x1b[?1000l\x1b[?1002l\x1b[?1006l\x1b[?2004l\x1b[?1049l';

const PLAIN = process.platform === 'win32';                                    // the Windows console only gets slower from bold
const BAND = (PLAIN ? 5 : 3) * SHADES;
export class Screen {
  constructor(cols, rows) { this.cols = cols; this.rows = rows; this.was = new Int32Array(cols * rows).fill(-1); this.pens = new Uint8Array(cols * rows); this.key = ''; }
  // Colours are rebuilt only when the tone has visibly moved, so a calm eye costs almost nothing.
  #palette(tone, heat) {
    const t = tone.map(v => Math.round(v / 6) * 6), h = Math.round(heat * 12) / 12, key = t + '|' + h; if (key === this.key) return; this.key = key; this.was.fill(-1);
    this.pal = []; const mix = (g, k) => g.map((v, i) => v + (t[i] / 190 * (v * .7 + 60) - v) * k);
    for (let q = 0; q < LEVELS; q++) { const l = (q + .6) / LEVELS, g = Math.pow(l, .72), ash = [22 + 230 * g, 22 + 229 * g, 24 + 222 * g], b = PLAIN ? '' : l > .55 ? '\x1b[1m' : '\x1b[22m';
      this.pal.push(...[fg(mix(ash, .08 * h)), fg(mix(ash, .55 * h)), fg(mix(ash, h).map(v => v * (.55 + .6 * g))), fg([242, 240, 232].map(v => v * (.3 + .7 * g)))].map(x => b + x)); }
  }
  paint(field, tone, heat, skipRows = 0) {
    this.#palette(tone, heat); const { cols, rows, was, pal, pens } = this, { ch, col } = field; let out = '', pen = -1, at = -9;
    // What costs a terminal time is not characters but changes of colour. Neighbours of nearly the same light share one;
    // the characters themselves carry the finer steps.
    for (let r = skipRows; r < rows - skipRows; r++) for (let c = 0, run = -99; c < cols; c++) {
      const i = r * cols + c; if (ch[i] !== 32) { const q = col[i], S = q % SHADES, T = run % SHADES; if (Math.abs(q - S - run + T) > BAND || (S !== T && (S > 1 || T > 1))) run = q; pens[i] = run; }
      else if (PLAIN) pens[i] = run < 0 ? 0 : run;                                          // the console counts the colour of empty cells too, so they take their neighbour's
      const k = ch[i] === 32 && !PLAIN ? 0 : ch[i] * 256 + pens[i]; if (k === was[i]) continue; was[i] = k;
      if (at !== i || c === 0) out += at >= 0 && c > 0 && i - at < 4 && i - at > 0 ? `\x1b[${i - at}C` : `\x1b[${r + 1};${c + 1}H`;
      if ((PLAIN || ch[i] !== 32) && pen !== pens[i]) { pen = pens[i]; out += pal[pen]; } out += String.fromCharCode(ch[i]); at = i + 1;
    }
    return out;
  }
}
