// Small, fast value noise.
const T = new Float32Array(65536); { let s = 1234567; for (let i = 0; i < 65536; i++) { s = Math.imul(s ^ (s >>> 15), 2246822519) + 0x9e3779b9 | 0; T[i] = ((s ^ (s >>> 13)) >>> 0) / 4294967296; } }
export const hash = (x, y) => T[(Math.imul(x, 374761) ^ Math.imul(y, 668265)) & 65535];
export function noise(x, y) {
  const xi = Math.floor(x), yi = Math.floor(y); let a = x - xi, b = y - yi; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b);
  const p = hash(xi, yi), q = hash(xi + 1, yi), r = hash(xi, yi + 1), s = hash(xi + 1, yi + 1);
  return p + (q - p) * a + (r - p + (p - q - r + s) * a) * b;
}
export const fbm = (x, y) => noise(x, y) * .55 + noise(x * 2.1 + 7, y * 2.1 + 3) * .30 + noise(x * 4.3 + 1, y * 4.3 + 9) * .15;
export const ridge = (x, y) => 1 - Math.abs(fbm(x, y) * 2 - 1);              // thin bright lines, like threads
