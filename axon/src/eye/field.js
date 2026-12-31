// The eye as a field of characters. Everything is computed in screen pixels, not window
// coordinates: a window is only a hole into one shared space, so what crosses from one
// terminal to the next lines up by itself.
import { noise, fbm, ridge, hash } from './noise.js';

const smooth = (a, b, x) => { const t = Math.min(1, Math.max(0, (x - a) / (b - a))); return t * t * (3 - 2 * t); };
const clamp = (v, a, b) => v < a ? a : v > b ? b : v;
// Characters by how much light they give off. Only things you would find in code.
const INK = ['.\'`,', ':;-_"', '~=+<>|/\\!', '(){}[]?i1tfr', 'cvxznueoas7*', 'k24356dbpqhA', '#%&$08@BMWNRH'];
export const LEVELS = 24, SHADES = 4;                                             // brightness steps; grey, warm, hot, white

export const bodyOf = w => { const R = Math.min(w.w * .43, w.h * .66); return { x: w.x + w.w / 2, y: w.y + w.h * .49, R }; };

export class Field {
  constructor(cols, rows) { this.resize(cols, rows); this.row = 0; }
  resize(cols, rows) {
    const n = cols * rows; this.cols = cols; this.rows = rows; this.lum = new Float32Array(n); this.epoch = new Uint16Array(n);
    this.ch = new Uint16Array(n).fill(32); this.col = new Uint8Array(n);
  }

  // me: { x, y, w, h, seed } window in pixels. p: Mind's pose. others: [{ x, y, w, h, seed, pose }]. text: what it is made of right now.
  draw(me, p, others, time, text, rnd = Math.random) {
    const { cols, rows, lum, epoch, ch, col } = this, cw = me.w / cols, cellh = me.h / rows, B = bodyOf(me), near = others.map(o => ({ ...o, b: bodyOf(o) }));
    const links = near.map(o => { const dx = o.b.x - B.x, dy = o.b.y - B.y, L = Math.hypot(dx, dy) || 1; return { o, dx: dx / L, dy: dy / L, L, s: 1 - smooth(B.R * 2.2, B.R * 9, L) }; }).filter(l => l.s > .01);
    const G = p.glitch, seed = me.seed * 17.3, tick = Math.floor(time * 14);
    const kin = links.length ? links.reduce((a, b) => a.s > b.s ? a : b) : null;
    for (let r = 0; r < rows; r++) {
      // --- glitch: whole rows slip sideways, some freeze, some turn into raw memory
      const gr = G > .02 ? hash(r >> 1, tick) : 1, slip = gr < G * .55 ? (hash(r >> 1, tick + 9) - .5) * 44 * G : 0, raw = gr < G * .16;
      if (gr > .93 && G > .3) continue;
      for (let c = 0; c < cols; c++) {
        const i = r * cols + c, X = me.x + (c + .5 + slip) * cw, Y = me.y + (r + .5) * cellh;
        let e = this.#eye((X - B.x) / B.R, (Y - B.y) / B.R, p, time, seed, kin);
        let L = e.l, S = e.s;
        for (const l of links) {
          const o = l.o, ux = (X - o.b.x) / o.b.R, uy = (Y - o.b.y) / o.b.R;
          if (ux * ux + uy * uy < 2.2) { const f = this.#eye(ux, uy, o.pose, time, o.seed * 17.3, null); if (f.in && (!e.in || ux * ux + uy * uy < ((X - B.x) ** 2 + (Y - B.y) ** 2) / B.R / B.R)) { L = f.l; S = f.s; continue; } if (!e.in) L = Math.max(L, f.l * .8); }
          if (!e.in) { const t = tube(X, Y, B, o.b, l, time); if (t > L) { L = t; S = t > .62 ? 2 : 1; } }
        }
        if (raw) { L = .25 + .6 * hash(c >> 2, tick + r); S = 2; }
        // --- from light to character. A cell keeps its character until the light on it changes.
        L = clamp(L, 0, 1); const was = lum[i], move = Math.abs(L - was);
        lum[i] = L = was + (L - was) * (L > was ? .75 : .5);
        const q = Math.floor(L * (LEVELS - .01));
        if (move > .035 || rnd() < .004 + G * .1) epoch[i]++;
        if (L < .045) ch[i] = 32;
        else if (e.word && L > .1 && !raw) ch[i] = text.charCodeAt(((r * 61 + c + Math.floor(e.word * time)) % text.length + text.length) % text.length) || 32;     // the lids are written, not drawn
        else { const set = INK[Math.min(INK.length - 1, Math.floor(L * INK.length))]; ch[i] = set.charCodeAt(Math.floor(hash(i, epoch[i]) * set.length)); }
        col[i] = q * SHADES + (ch[i] === 32 ? 0 : S);
      }
    }
  }

  // Light at one point of one eye. u, v in eye radii, v downwards.
  #eye(u, v, p, t, seed, kin) {
    const out = this.o ??= { l: 0, s: 0, in: false, word: 0 }; out.l = 0; out.s = 0; out.in = false; out.word = 0;
    const d2 = u * u + v * v; if (d2 > 5) return dust(out, u, v, t, seed);
    if (p.warp > .02) { const w = p.warp * .16; u += w * (noise(v * 4 + t * 2, seed) - .5); v += w * (noise(u * 4 - t * 2, seed + 9) - .5); }
    // --- the opening: skewed almond, heavier upper lid
    const k = clamp((u + 1) / 2, 0, 1), span = u > -1 && u < 1 ? Math.pow(4 * k * (1 - k), .72) : 0, tilt = -.05 * u;
    const up = tilt - (.60 * p.open - .06) * span * (1 + .16 * u) , lo = tilt + (.30 + .10 * Math.min(1, p.open)) * span * (1 - .10 * u);
    const a = Math.min(v - up, lo - v);
    if (span > 0 && a > 0 && p.open > .04) {
      out.in = true;
      const z = Math.sqrt(Math.max(0, 1.35 - d2)), light = .66 + .42 * (.50 * z - .50 * v - .34 * u - .18), shade = (.12 + .88 * smooth(.0, .24, v - up)) * (.45 + .55 * smooth(0, .08, lo - v));
      const x = u - p.gx, y = v + p.gy, sq = 1 / Math.sqrt(Math.max(.4, 1 - p.gx * p.gx * 1.3)), d = Math.hypot(x * sq, y), IR = .405;
      if (d < IR) {
        const pr = IR * p.pupil, rim = pr * (1 + .06 * noise(Math.atan2(y, x) * 5 + 9, t * 1.5));
        if (d < rim) {                                                                          // the pupil: empty, unless another eye is close
          let l = 0;
          if (kin && kin.s > .15) { const q = d / rim, ir = .62 * kin.s; if (q < ir) { const f = q / ir; l = f < .38 ? 0 : (.35 + .55 * ridge(Math.atan2(y, x) * 4, f * 3 - t)) * kin.s; out.s = 2; } else l = .16 * kin.s * ridge(x * 14, y * 14 - t); }
          out.l = l + p.glow * .30 * (1 - d / rim) + (d > rim * .93 ? .10 : 0); if (p.glow > .3) out.s = 2; return spark(out, u, v, p);
        }
        // the iris: threads running into the hole, faster the harder it works
        const ang = Math.atan2(y, x), f = (d - rim) / (IR - rim), sw = ang + p.spin + .35 * (1 - f) * p.flow * .4;
        const th = ridge(sw * 7.5 + 40, f * 1.7 + p.run), fine = noise(sw * 34 + 60, f * 5 + p.run * 3.2), lace = noise(sw * 13 + 20, 5 + seed);
        let l = .04 + .74 * th * th * th + .34 * fine * fine; l *= .62 + .75 * smooth(.42, .05, Math.abs(f - .28 - .10 * lace)); l *= 1 - .92 * smooth(.70, .97, f); l *= .55 + .45 * smooth(0, .10, f);
        l += .16 * smooth(.25, .75, y / IR) * th;                                                   // light collecting at the bottom, as in a wet lens
        if (p.ring > .01) l += p.ring * .7 * smooth(.09, 0, Math.abs(f - (t * .9 % 1)));
        out.l = l * (.30 + .70 * shade) * 1.25 + p.glow * .22; out.s = th > .78 ? 2 : 1; return spark(out, u, v, p);
      }
      // the white: not white. Shaded like a ball, with threads of blood that thicken with irritation
      const edge = smooth(.42, .95, Math.abs(u)), vein = ridge(u * 3.2 + seed, v * 6.5 + fbm(u * 5, v * 5) * 1.6), vv = smooth(.93 - .13 * p.irritation, 1, vein) * (.25 + .75 * edge) * (.35 + p.irritation);
      let l = light * shade * (.86 + .14 * noise(u * 26, v * 26)) * (1 - .60 * edge); l *= 1 - .75 * smooth(.07, 0, d - IR);
      out.l = l * (1 - .62 * vv); out.s = vv > .22 ? 2 : 0;
      if (p.scan > .01) out.l += p.scan * .45 * smooth(.05, 0, Math.abs(u - Math.sin(t * 1.9)));
      return out;
    }
    // --- around it: lids made of running text, folded along the opening
    const far = -a, over = v < tilt;
    const side = Math.max(0, Math.abs(u) - .96), reach = Math.hypot(far > 0 ? far : 0, side * 1.5) * (over ? 1 : 1.35);
    const wander = fbm(u * 2.3 + seed, v * 2.3 + t * .07) - .5, fold = Math.sin((reach + wander * .11) * (over ? 34 : 46)), skin = smooth(.62, .0, reach + wander * .5);
    let l = skin * smooth(.0, .10, reach) * (.05 + .17 * smooth(.1, 1, fold) + .12 * fbm(u * 9, v * 9)) * (1.15 - .5 * Math.abs(u)); 
    l += .42 * smooth(.028, .0, Math.abs(reach - .012)) * (over ? .12 : .8) * (span > 0 ? 1 : 0);        // the wet edge
    if (over && p.open < .5 && span > 0) l += .10 * smooth(.5, 0, p.open) * smooth(.55, 0, far) ;
    // lashes: loose threads that sway
    if (span > 0) { const s = u * 30 + far * u * 26 + Math.sin(t * .8 + u * 5) * .5 * far, len = (over ? .30 : .13) * (.55 + .45 * noise(Math.round(s) * 1.7, seed)); const h = Math.abs(s - Math.round(s)); if (far > .015 && far < len && h < .20 - .16 * far / len) l = Math.max(l * .3, over ? .05 : .34 * (1 - far / len)); }
    // tears of data
    if (p.tear > .01 && v > lo - .02 && Math.abs(u) < .8) { const s = Math.round(u * 9), h = Math.abs(u * 9 - s), n = hash(s + 50, 3); if (n > .45 && h < .16) { const run = (t * (.10 + .12 * n) + n) % 1, q = (v - lo) / .9; if (q < p.tear * run + .04) { out.s = 2; l = .45 + .5 * hash(Math.floor(v * 30 - t * 6), s); } } }
    // the veil: threads turning slowly around the whole thing
    const rad = Math.sqrt(d2), an = Math.atan2(v, u) + t * .05 * (1 + p.flow * .4), veil = smooth(1.62, 1.05, rad) * smooth(.66, 1.02, rad), wv = ridge(Math.cos(an) * 2.2 + rad * 1.4 + seed, Math.sin(an) * 2.2 + t * .09);
    l += veil * smooth(.80, 1, wv) * (.34 + .35 * p.swarm);
    out.l = l; out.word = skin > .25 && !out.s ? (over ? -2.2 : 1.6) * (.4 + p.flow) : 0; if (l > .33 && !out.s) out.s = 1;
    return l < .05 ? dust(out, u, v, t, seed, l, p.swarm) : out;
  }
}

function spark(out, u, v, p) {                                                   // the light in it: a window, somewhere behind you
  const x = u - p.gx * .55 + .14, y = v + p.gy * .55 + .17, w = Math.abs(x) < .062 && Math.abs(y) < .062;
  if (w && Math.abs(x) > .008 && Math.abs(y) > .012) { out.l = .97; out.s = 3; } else if (Math.hypot(x - .30, y - .33) < .022) { out.l = .7; out.s = 3; }
  return out;
}
function dust(out, u, v, t, seed, base = 0, swarm = 0) {
  const x = Math.floor(u * 26 + noise(v * 1.5, t * .12) * 7), y = Math.floor(v * 15 - t * .35), n = hash(x + Math.floor(seed * 9), y);
  out.l = Math.max(base, n > .988 - swarm * .035 ? .16 + .24 * hash(y, x) : 0); return out;
}
// The nerve between two eyes: wide where it leaves them, thin in the middle, with impulses running through it.
function tube(X, Y, A, B, l, t) {
  const px = X - A.x, py = Y - A.y, a = (px * l.dx + py * l.dy) / l.L; if (a < .0 || a > 1) return 0;
  const flip = l.dx < 0 || (l.dx === 0 && l.dy < 0), q0 = -px * l.dy + py * l.dx, along = flip ? 1 - a : a, q1 = flip ? -q0 : q0;       // the same numbers seen from either end
  const Ra = flip ? B.R : A.R, Rb = flip ? A.R : B.R, m = l.L / Math.max(A.R, B.R), sag = Math.sin(along * Math.PI) * 10 * Math.sin(t * .7);
  const w = Ra * .74 * Math.exp(-along * m * 2.4) + Rb * .74 * Math.exp(-(1 - along) * m * 2.4) + Math.min(Ra, Rb) * (.06 + .10 * l.s), q = (q1 + sag) / w; if (Math.abs(q) > 1.25) return 0;
  const from = Math.min(a, 1 - a) * l.L, out = smooth(Math.min(A.R, B.R) * .55, Math.min(A.R, B.R) * .95, from); if (out <= 0) return 0;     // it leaves the eye at the rim, not at the centre
  const len = along * l.L / 70, th = ridge(q * 2.6 + 30, len * .55 - t * .55), rim = smooth(.30, 0, Math.abs(Math.abs(q) - .92)), hit = Math.max(0, 1 - Math.abs(((along * 2.2 - t * .55) % 1 + 1) % 1 - .5) * 9);
  return out * Math.min(1, l.s * 1.25) * (.10 + smooth(.50, 1, th) * .72 + rim * .42 + hit * .60 * (1 - q * q * .6)) * smooth(1.25, .95, Math.abs(q));
}
