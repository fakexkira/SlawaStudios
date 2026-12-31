// Long speech is recognised in pieces. Cut where it is quietest, never through a word.
export function pieces(x, rate, min = 16, max = 28) {
  const out = []; let from = 0; const win = Math.round(rate * .2), hop = win >> 1;
  while (x.length - from > max * rate) {
    let best = Infinity, cut = from + max * rate;
    for (let i = from + min * rate; i + win <= from + max * rate; i += hop) { let e = 0; for (let k = i; k < i + win; k += 2) e += x[k] * x[k]; if (e < best) { best = e; cut = i + hop; } }
    out.push(x.subarray(from, cut)); from = cut;
  }
  out.push(x.subarray(from)); return out;
}
// What the recording itself says about the microphone.
export function judge(x) {
  let top = 0, hot = 0; for (const v of x) { const a = Math.abs(v); if (a > top) top = a; if (a > .985) hot++; }
  return x.length < 4000 ? '' : top < .006 ? 'silent' : hot / x.length > .004 ? 'loud' : '';
}
// The recording starts before its name, because people do not pause after it. The name itself is not part of the request.
export const unname = t => t.replace(/^.{0,40}?(?<!\p{L})[ae](x|xx|ks|cks|cs|gs)[oaeu]n?(?!\p{L})[\s,.!?:;…-]*/iu, '');
// The spotter is quick but hears Axon in Sachsen, taxes and Alexander. The recogniser listens to the same second and a half and sorts those out.
export const really = t => /(^|[^\p{L}])a(x|ks|cks|cs)[oaeu]/iu.test(t) || !/\p{L}(achs|ax|aks|ex)|achse|alex|axis|action/iu.test(t);
