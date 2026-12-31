// Instruments. Most of them are there to be looked at, but what moves them is real: your cursor, sound, processor and clock.
import { noise } from '/eye/noise.js';
export const feed = { speed: 0, level: 0, beat: 0, load: [], mem: 0, up: 0, hot: false };
const all = [], INK = a => `rgba(200,201,205,${a})`, HOT = a => `rgba(224,122,60,${a})`, MONO = '10px "Cascadia Mono", Consolas, Menlo, monospace', TAU = Math.PI * 2;
const watch = new IntersectionObserver(l => l.forEach(e => { e.target.live = e.isIntersecting; }));
function make(h, draw, label) { const c = document.createElement('canvas'); c.className = 'v'; c.style.height = h + 'px'; c.setAttribute('role', 'img'); c.setAttribute('aria-label', label); watch.observe(c); all.push({ c, x: c.getContext('2d'), draw, h }); return c; }
export function frame(t, dt) {
  for (const o of all) { if (!o.c.live) continue; const k = Math.min(2, devicePixelRatio || 1), w = o.c.clientWidth; if (!w) continue; const W = Math.round(w * k), H = Math.round(o.h * k); if (o.c.width !== W || o.c.height !== H) { o.c.width = W; o.c.height = H; } o.x.setTransform(k, 0, 0, k, 0, 0); o.x.clearRect(0, 0, w, o.h); o.x.lineWidth = 1; o.draw(o.x, w, o.h, t, dt); }
}
const load = () => feed.load.length ? feed.load.reduce((a, b) => a + b, 0) / feed.load.length : 0;

// A globe of points. It turns faster and lights up the more the processor has to do.
export function globe(h = 170) {
  const N = 620, P = Array.from({ length: N }, (_, i) => { const y = 1 - 2 * (i + .5) / N, r = Math.sqrt(1 - y * y), a = i * 2.399963; return [Math.cos(a) * r, y, Math.sin(a) * r, noise(Math.cos(a) * r * 2.2 + 9, y * 2.2 + Math.sin(a) * r * 1.7 + 9)]; }); let a = 0, q = 0;
  return make(h, (x, w, h, t, dt) => {
    const R = Math.min(w, h) * .43, cx = w / 2, cy = h / 2, L = q += (load() - q) * .04; a += dt * (.16 + L * 1.4); const s = Math.sin(a), c = Math.cos(a), ti = .38, ts = Math.sin(ti), tc = Math.cos(ti), scan = (t * .22 % 1) * 2.4 - 1.2;
    const at = (X, Y, Z) => { const x1 = X * c + Z * s, z1 = Z * c - X * s; return [cx + x1 * R, cy + (Y * tc - z1 * ts) * R, z1 * tc + Y * ts]; };
    for (const [X, Y, Z, land] of P) { const [px, py, z] = at(X, Y, Z), near = Math.max(0, 1 - Math.abs(Y - scan) * 9), v = (z * .5 + .5) ** 1.6 * (land > .52 ? .95 : .28); x.fillStyle = near > .1 && z > -.2 ? HOT(near * (.3 + z * .6)) : INK(v); const d = land > .52 ? 1.7 : 1.1; x.fillRect(px, py, d, d); }
    x.strokeStyle = INK(.16); for (const y of [-.6, 0, .6]) { const r = Math.sqrt(1 - y * y); x.beginPath(); for (let i = 0; i <= 60; i++) { const [px, py, z] = at(Math.cos(i / 60 * TAU) * r, y, Math.sin(i / 60 * TAU) * r); z > 0 && i ? x.lineTo(px, py) : x.moveTo(px, py); } x.stroke(); }
    x.beginPath(); x.arc(cx, cy, R * 1.12, 0, TAU); x.strokeStyle = INK(.10); x.stroke(); x.beginPath(); x.arc(cx, cy, R * 1.12, -Math.PI / 2, -Math.PI / 2 + TAU * L); x.strokeStyle = HOT(.9); x.stroke();
  }, 'A turning globe of points');
}
// The last seconds of you, stacked like a mountain range: cursor speed, sound and processor load.
export function ridges(h = 170, lines = 26) {
  const rows = [], n = 90; let line = new Float32Array(n), k = 0;
  return make(h, (x, w, h, t, dt) => {
    k += dt * 42; while (k >= 1) { k--; const e = Math.min(1, feed.speed / 1800) * .95 + feed.level * .9 + feed.beat * .5 + load() * .22 + .03; line = line.slice(1); const L = new Float32Array(n); L.set(line); L[n - 1] = e; line = L; }
    const last = rows.at(-1); if (!last || t - last.t > .32) { const s = new Float32Array(n); for (let i = 0; i < n; i++) { const u = i / (n - 1) * 2 - 1, env = Math.exp(-u * u * 5.5); s[i] = (.05 + env * (line[n - 1 - Math.floor(Math.abs(u) * n * .8)] || 0) + env * .16) * (.35 + .95 * noise(i * .33 + t * 3, t * 1.7)); } rows.push({ t, s }); if (rows.length > lines) rows.shift(); }
    const step = (h - 26) / lines, off = Math.min(1, (t - rows.at(-1).t) / .32); rows.forEach((r, j) => { const i = lines - rows.length + j, y = 22 + (i + 1 - off) * step, a = Math.min(1, .12 + i / lines); x.beginPath(); for (let c = 0; c < n; c++) { const X = c / (n - 1) * w, Y = y - r.s[c] * 46; c ? x.lineTo(X, Y) : x.moveTo(X, Y); } x.save(); x.lineTo(w, y + 6); x.lineTo(0, y + 6); x.closePath(); x.fillStyle = '#0a0a0b'; x.fill(); x.restore(); x.beginPath(); for (let c = 0; c < n; c++) { const X = c / (n - 1) * w, Y = y - r.s[c] * 46; c ? x.lineTo(X, Y) : x.moveTo(X, Y); } x.strokeStyle = j === rows.length - 1 ? HOT(.9) : INK(a * .8); x.stroke(); });
  }, 'Stacked lines of cursor speed, sound and load');
}
// Nested dials: seconds, minutes, hours, and how long the computer has been on.
export function dial(h = 170) {
  return make(h, (x, w, h) => {
    const d = new Date(), s = d.getSeconds() + d.getMilliseconds() / 1000, m = d.getMinutes() + s / 60, H = d.getHours() + m / 60, R = Math.min(w, h) * .47, cx = w / 2, cy = h / 2;
    const ring = (r, n, v, big, len) => { for (let i = 0; i < n; i++) { const a = (i - v) / n * TAU - Math.PI / 2, o = i % big === 0, near = Math.max(0, Math.cos(a + Math.PI / 2)) ** 12, l = o ? len : len * .5; x.beginPath(); x.moveTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r); x.lineTo(cx + Math.cos(a) * (r - l), cy + Math.sin(a) * (r - l)); x.strokeStyle = near > .6 ? HOT(.35 + near * .6) : INK((o ? .55 : .22) + near * .4); x.stroke(); } };
    ring(R, 120, s * 2, 10, 9); ring(R * .8, 60, m, 5, 8); ring(R * .61, 48, H * 2, 4, 7); x.beginPath(); x.moveTo(cx, cy - R - 2); x.lineTo(cx, cy - R * .5); x.strokeStyle = HOT(.9); x.stroke();
    x.fillStyle = INK(.95); x.textAlign = 'center'; x.font = MONO.replace('10', '15'); x.fillText(d.toTimeString().slice(0, 5), cx, cy + 3); x.font = MONO; x.fillStyle = INK(.55); x.fillText(`on ${feed.up / 3600 < 48 ? (feed.up / 3600).toFixed(1) + ' h' : Math.floor(feed.up / 86400) + ' days'}`, cx, cy + 17);
  }, 'Clock dials');
}
// Raw memory: bytes that change while a reader walks over them. Pure theatre.
export function memory(h = 150) {
  let g = [], cols = 0; const rows = Math.floor(h / 12);
  return make(h, (x, w, h, t) => {
    const n = Math.floor((w - 46) / 19); if (n !== cols) { cols = n; g = Array.from({ length: n * rows }, () => ({ v: Math.random() * 256 | 0, hot: 0 })); } for (let i = 0; i < 2 + feed.speed / 300; i++) { const c = g[Math.random() * g.length | 0]; c.v = Math.random() * 256 | 0; c.hot = 1; }
    x.font = MONO; x.textAlign = 'left'; const head = Math.floor(t * 34) % g.length, base = 0x7ff0 + Math.floor(t * 34 / g.length) * 16;
    for (let r = 0; r < rows; r++) { x.fillStyle = INK(.3); x.fillText(((base + r) * 16 & 0xfffff).toString(16).padStart(5, '0'), 0, r * 12 + 10); for (let c = 0; c < n; c++) { const i = r * n + c, q = g[i], back = (head - i + g.length) % g.length; q.hot *= .94; if (back === 0) { x.fillStyle = HOT(1); x.fillRect(44 + c * 19, r * 12 + 1, 15, 11); x.fillStyle = '#0a0a0b'; } else x.fillStyle = back < 14 ? HOT(1 - back / 15) : INK(.2 + q.hot * .75 + (q.v > 200 ? .16 : 0)); x.fillText(q.v.toString(16).padStart(2, '0'), 45 + c * 19, r * 12 + 10); } }
  }, 'Changing bytes');
}
// Height lines of a landscape that never repeats. The cursor is the wind.
export function terrain(h = 150) {
  let ox = 0;
  return make(h, (x, w, h, t, dt) => {
    ox += dt * (.10 + Math.min(1.2, feed.speed / 2500)); const G = 9, nx = Math.ceil(w / G) + 1, ny = Math.ceil(h / G) + 1, F = new Float32Array(nx * ny); for (let j = 0; j < ny; j++) for (let i = 0; i < nx; i++) F[j * nx + i] = noise(i * .085 + ox, j * .11 + 20 + t * .03) * .7 + noise(i * .2 + ox * 1.4, j * .22 + 5) * .3;
    for (let l = 0; l < 11; l++) { const v = .2 + l * .06; x.beginPath(); for (let j = 0; j < ny - 1; j++) for (let i = 0; i < nx - 1; i++) { const a = F[j * nx + i], b = F[j * nx + i + 1], c = F[(j + 1) * nx + i + 1], d = F[(j + 1) * nx + i], p = []; if (a > v !== b > v) p.push(i + (v - a) / (b - a), j); if (b > v !== c > v) p.push(i + 1, j + (v - b) / (c - b)); if (c > v !== d > v) p.push(i + (v - d) / (c - d), j + 1); if (d > v !== a > v) p.push(i, j + (v - a) / (d - a)); for (let k = 0; k + 3 < p.length; k += 4) { x.moveTo(p[k] * G, p[k + 1] * G); x.lineTo(p[k + 2] * G, p[k + 3] * G); } } x.strokeStyle = l === 8 ? HOT(.85) : INK(l % 4 === 0 ? .5 : .2); x.stroke(); }
  }, 'Moving contour lines');
}
// One thin strip: every movement of your hand in the last seconds.
export function pulse(h = 34) {
  const v = []; let k = 0; return make(h, (x, w, h, t, dt) => { k += dt * 60; while (k >= 1) { k--; v.push(Math.min(1, feed.speed / 2400 + feed.level)); if (v.length > w / 2) v.shift(); } x.beginPath(); v.forEach((e, i) => { const X = w - (v.length - i) * 2, s = Math.max(.5, e * h * .48); x.moveTo(X, h / 2 - s); x.lineTo(X, h / 2 + s); }); x.strokeStyle = feed.hot ? HOT(.8) : INK(.5); x.stroke(); }, 'Cursor movement of the last seconds');
}
export function cores(h = 44) {
  const s = []; return make(h, (x, w, h) => { const n = feed.load.length || 1, g = w / n; feed.load.forEach((l, i) => { s[i] = (s[i] || 0) + (l - (s[i] || 0)) * .12; const H = Math.max(1, s[i] * (h - 2)); for (let y = 0; y < h - 2; y += 4) { x.fillStyle = y < H ? (y > h * .72 ? HOT(.95) : INK(.75)) : INK(.10); x.fillRect(i * g + 1, h - y - 3, Math.max(2, g - 3), 2.4); } }); }, 'Load of each processor core');
}
