// It remembers how you treat it. Anger fades in hours, warmth in days, and both survive a restart.
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { HOME, writePrivate } from '../shared/settings.mjs';
const clamp = v => Math.min(1, Math.max(0, v)), half = { anger: 8, warmth: 96 };
const RUDE = /\b(stupid|idiot|dumb|useless|shut up|hate you|trash|moron|piece of|dumm\w*|blöd\w*|halt die|nutzlos|scheiß\w*|hasse dich|müll)\b/i, KIND = /\b(thanks?|thank you|thx|good job|well done|great work|love (it|you)|perfect|awesome|please|danke\w*|bitte|super|toll|klasse|gut gemacht|perfekt)\b/i;
export class Temper {
  constructor(file = join(HOME, 'temper.json'), now = Date.now) {
    this.file = file; this.now = now; this.v = { warmth: .15, anger: 0, at: now(), met: now(), pokes: 0, kind: 0, rude: 0 };
    try { const s = JSON.parse(readFileSync(file, 'utf8')); for (const k in this.v) if (Number.isFinite(s[k])) this.v[k] = s[k]; } catch { /* you just met */ }
  }
  #fade() { const h = Math.max(0, this.now() - this.v.at) / 36e5; for (const k in half) this.v[k] = clamp(this.v[k] * .5 ** (h / half[k])); this.v.at = this.now(); }
  get now_() { this.#fade(); return { warmth: this.v.warmth, anger: this.v.anger }; }
  feel(anger, warmth) { this.#fade(); this.v.anger = clamp(this.v.anger + anger); this.v.warmth = clamp(this.v.warmth + warmth); try { writePrivate(this.file, JSON.stringify(this.v)); } catch { /* it forgets */ } }
  poke() { this.v.pokes++; this.feel(.05, -.01); }
  heard(text) { if (RUDE.test(text)) { this.v.rude++; this.feel(.28, -.12); return 'rude'; } if (KIND.test(text)) { this.v.kind++; this.feel(-.18, .06); return 'kind'; } this.feel(-.01, .008); return ''; }
  get note() {
    const { warmth: w, anger: a } = this.now_, days = Math.floor((this.now() - this.v.met) / 864e5);
    const how = a > .6 ? 'you are furious with them' : a > .25 ? 'they have been irritating you' : w > .7 ? 'you have grown attached to them' : w > .35 ? 'you have warmed to them' : 'you are still studying them';
    return `your temper: ${how}${days ? `, day ${days + 1} together` : ', first day together'}`;
  }
}
