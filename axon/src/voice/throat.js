// Turns an ordinary voice into something that lives in the machine: slower and lower, with a deeper
// shadow under it, a late whisper above it, a little room, and now and then a stutter in the signal.
export function throat(x, rate, rnd = Math.random) {
  const P = .86, n = Math.ceil(x.length / P), tail = Math.round(rate * .55), y = new Float32Array(n + tail);
  for (const [pitch, gain, late] of [[P, 1, 0], [.66, .30, .012], [1.03, .07, .085]]) { const d = Math.round(late * rate); for (let i = 0; i < n; i++) { const s = i * pitch, j = s | 0; if (j + 1 >= x.length) break; y[i + d] += gain * (x[j] + (x[j + 1] - x[j]) * (s - j)); } }
  if (rnd() < .22 && n > rate) { const len = Math.round(rate * .045), at = Math.round(n * (.25 + .5 * rnd())); for (let k = 1; k < 4; k++) y.copyWithin(at + k * len, at, at + len); }     // the glitch
  let low = 0; for (let i = 0; i < y.length; i++) { low += .045 * (y[i] - low); y[i] += low * .8; }
  const dry = y.slice(); for (const [t, g] of [[.029, .30], [.0411, .26], [.0537, .22], [.0713, .18]]) { const d = Math.round(t * rate), c = new Float32Array(y.length); for (let i = d; i < y.length; i++) { c[i] = dry[i - d] + c[i - d] * .62; y[i] += c[i] * g * .34; } }
  let top = .01; for (const v of y) top = Math.max(top, Math.abs(v)); const k = .86 / top, out = new Int16Array(y.length); for (let i = 0; i < y.length; i++) out[i] = Math.tanh(y[i] * k * 1.1) * 32000; return out;
}
