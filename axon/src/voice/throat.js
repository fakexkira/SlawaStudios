// Makes the voice easy to follow on small loudspeakers: takes out the rumble, lifts the consonants,
// and evens out loud and quiet. It leaves pitch and pace alone, because that is what makes it sound like a person.
export function throat(x, rate) {
  const n = x.length, y = new Float32Array(n + Math.round(rate * .06)), hp = Math.exp(-2 * Math.PI * 95 / rate), air = 1 - Math.exp(-2 * Math.PI * 1900 / rate), up = 1 - Math.exp(-1 / (rate * .004)), down = 1 - Math.exp(-1 / (rate * .12));
  let was = 0, h = 0, low = 0, top = .01, env = 0; for (const v of x) top = Math.max(top, Math.abs(v));
  for (let i = 0; i < n; i++) {
    const v = x[i] / top; h = hp * (h + v - was); was = v; low += air * (h - low); const s = h + (h - low) * .55, a = Math.abs(s);
    env += (a > env ? up : down) * (a - env); y[i] = s / (.35 + env * .9);
  }
  top = .01; for (const v of y) top = Math.max(top, Math.abs(v)); const out = new Int16Array(y.length); for (let i = 0; i < y.length; i++) out[i] = y[i] / top * .86 * 32767; return out;
}
