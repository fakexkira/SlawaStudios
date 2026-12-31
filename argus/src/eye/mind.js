// How the eye moves. Pure maths, no DOM: feed it senses, read back shader parameters.
import { FORMS } from './looks.js';
const lerp = (a, b, k) => a + (b - a) * k, clamp = (v, a, b) => Math.min(b, Math.max(a, v));
const ease = (dt, rate) => 1 - Math.exp(-dt * rate);

// open, pupil, irritation, glow, warp targets per mood
const MOOD = {
  calm:    { open: 1,    pupil: .42, irr: .08, glow: 0,   warp: 0 },
  curious: { open: 1.05, pupil: .56, irr: .08, glow: .08, warp: 0 },
  amused:  { open: .80,  pupil: .48, irr: .10, glow: .10, warp: 0 },
  hungry:  { open: 1.02, pupil: .72, irr: .30, glow: .15, warp: .10 },
  annoyed: { open: .66,  pupil: .32, irr: .45, glow: 0,   warp: 0 },
  furious: { open: 1.08, pupil: .22, irr: 1,   glow: .55, warp: .75 },
  sleepy:  { open: .42,  pupil: .38, irr: .20, glow: 0,   warp: 0 },
  shocked: { open: 1.10, pupil: .20, irr: .15, glow: 0,   warp: 0 },
  sad:     { open: .74,  pupil: .50, irr: .35, glow: 0,   warp: 0 },
};

export class Mind {
  constructor(rnd = Math.random) {
    this.rnd = rnd; this.t = 0; this.state = 'idle'; this.mood = 'calm'; this.moodUntil = 0; this.form = 0; this.nextForm = null;
    this.gx = this.gy = 0; this.tx = this.ty = 0; this.open = 0; this.pupil = .42; this.irr = .08; this.glow = 0; this.warp = 0; this.glitch = 0; this.tear = 0; this.flash = 0; this.talk = 0;
    this.blinkT = -1; this.blinkLen = .2; this.nextBlink = 2.5; this.saccade = 0; this.ox = this.oy = 0; this.fx = {}; this.asleep = false; this.irrBoost = 0; this.speed = 0;
    this.sense = { cx: 0, cy: 0, idle: 0, near: false, held: false, typing: false }; this.level = 0; this.quiet = false;
  }
  setForm(name) { const i = FORMS.indexOf(name); if (i >= 0 && i !== this.form) { this.nextForm = i; this.blink(.30); } }  // swaps while the lid is shut
  setMood(m, secs = 25) { if (MOOD[m]) { this.mood = m; this.moodUntil = this.t + secs; } }
  setState(s) { this.state = s; }
  blink(len = .2) { this.blinkT = 0; this.blinkLen = len; }
  effect(name) {
    const until = s => { this.fx[name] = this.t + s; };
    if (name === 'blink') this.blink();
    else if (name === 'flinch') { this.blink(.34); this.irrBoost = Math.min(1, this.irrBoost + .35); until(.5); }
    else until({ glitch: 1.3, bleed: 9, distort: 5, glow: 4, dilate: 4, stare: 6, roll: 1.4 }[name] || 0);
  }
  on(name) { return (this.fx[name] || 0) > this.t; }

  step(dt) {
    dt = Math.min(dt, .1); this.t += dt; const { sense: s, t } = this, r = this.rnd;
    if (t > this.moodUntil) this.mood = 'calm';
    const m = { ...MOOD[this.mood] };

    // --- where to look ---
    const dist = Math.hypot(s.cx, s.cy), reach = 1 / (dist + 420);
    let wx = s.cx * reach * .62, wy = -s.cy * reach * .46;
    const awake = this.state !== 'idle';
    if (!awake && s.idle > 14) { wx = wy = 0; m.pupil += .10; m.open -= .06; }                      // you stopped, so it looks at you
    else if (s.typing) { wx *= .35; wy = -.24 + .03 * Math.sin(t * 9); m.open -= .05; }             // watches your hands
    if (this.state === 'thinking') { wx = .30 * Math.sin(t * .9) + .06 * Math.sin(t * 7.3); wy = .15 + .05 * Math.sin(t * 2.1); m.pupil = .50 + .08 * Math.sin(t * 2.2); m.glow = Math.max(m.glow, .35 + .2 * Math.sin(t * 3)); m.open -= .08; }
    if (this.state === 'listening') { wx *= .25; wy *= .25; m.pupil = .52 + .25 * this.level; m.open = 1.07; m.glow = Math.max(m.glow, .12); }
    if (this.state === 'speaking') { wx *= .3; wy *= .3; m.pupil = .36 + .34 * this.level; m.glow = Math.max(m.glow, .18 + .55 * this.level); }
    if (this.state === 'asking') { wx *= .4; wy *= .4; m.open = 1.08; m.pupil = .30 + .05 * Math.sin(t * 5); m.irr += .25; }
    if (this.on('stare')) { wx = wy = 0; m.open = 1.1; }
    if (this.on('roll')) { const a = (1 - (this.fx.roll - t) / 1.4) * Math.PI; wx = -.42 * Math.cos(a); wy = .32 * Math.sin(a); }
    if (this.on('dilate')) m.pupil = .84;
    if (this.on('glow')) m.glow = .9;
    if (this.on('distort')) m.warp = 1;
    if (s.near && !awake) m.pupil += .12 * clamp(1 - dist / 260, 0, 1);
    if (s.held) { m.open = .30; m.irr = .9; this.irrBoost = Math.min(1, this.irrBoost + dt * .5); }

    // Real eyes jump rather than glide, then tremble.
    if (t > this.saccade) { this.saccade = t + .5 + r() * 1.8; const k = this.on('stare') ? .004 : .022; this.ox = (r() - .5) * k * 2; this.oy = (r() - .5) * k; }
    wx = clamp(wx + this.ox, -.52, .52); wy = clamp(wy + this.oy, -.28, .30);
    const jump = Math.hypot(wx - this.gx, wy - this.gy), k = ease(dt, jump > .10 ? 26 : 11), px = this.gx, py = this.gy;
    this.gx = lerp(this.gx, wx, k); this.gy = lerp(this.gy, wy, k); this.speed = Math.hypot(this.gx - px, this.gy - py) / Math.max(dt, .001);

    // --- lids ---
    const sleepy = !awake && s.idle > 300; if (this.asleep && !sleepy) { this.setMood('shocked', 1.6); this.woke = true; } this.asleep = sleepy;
    if (sleepy) m.open = .0;
    if (t > this.nextBlink) { if (!this.on('stare') && this.state !== 'asking') this.blink(.16 + r() * .10); this.nextBlink = t + (r() < .14 ? .35 : 2.6 + r() * 6.5); }
    this.open = lerp(this.open, m.open + this.gy * .16, ease(dt, sleepy ? .8 : 9));
    let lid = this.open;
    if (this.blinkT >= 0) {
      this.blinkT += dt; const p = this.blinkT / this.blinkLen;
      const shut = p < .38 ? p / .38 : p < .5 ? 1 : clamp(1 - (p - .5) / .5, 0, 1);
      if (p >= .38 && this.nextForm !== null) { this.form = this.nextForm; this.nextForm = null; }
      lid *= 1 - shut * shut * (3 - 2 * shut); if (p >= 1) this.blinkT = -1;
    }
    // --- the rest ---
    this.irrBoost = Math.max(0, this.irrBoost - dt * .03);
    this.pupil = lerp(this.pupil, clamp(m.pupil + .012 * Math.sin(t * 1.3) + .008 * Math.sin(t * 3.7), .14, .86), ease(dt, m.pupil < this.pupil ? 9 : 5));
    this.irr = lerp(this.irr, clamp(m.irr + this.irrBoost, 0, 1), ease(dt, 2)); this.glow = lerp(this.glow, m.glow, ease(dt, 7)); this.warp = lerp(this.warp, m.warp, ease(dt, 3));
    this.glitch = this.on('glitch') ? .5 + .5 * r() : lerp(this.glitch, 0, ease(dt, 14));
    if (!this.quiet && r() < dt * .012) this.glitch = .5;                                              // a rare stray flicker
    this.tear = this.on('bleed') ? Math.min(1, this.tear + dt * .35) : Math.max(0, this.tear - dt * .25);
    this.flash = lerp(this.flash, 0, ease(dt, 6)); this.talk = lerp(this.talk, this.state === 'speaking' ? this.level : this.state === 'thinking' ? .35 : 0, ease(dt, 18));
    return { time: t % 600, open: clamp(lid, 0, 1.12), pupil: this.pupil, irritation: this.irr, glow: clamp(this.glow, 0, 1), tear: this.tear, talk: this.talk, warp: this.warp,
      form: this.form, gx: this.gx, gy: this.gy, glitch: this.glitch, flash: this.flash };
  }
  get label() {
    if (this.asleep) return 'DORMANT'; if (this.on('distort') || this.mood === 'furious') return 'DISTORTED'; if (this.on('bleed')) return 'WEEPING';
    return { idle: this.sense.typing ? 'READING YOUR HANDS' : this.sense.idle > 14 ? 'WATCHING YOU' : 'TRACKING', thinking: 'THINKING', listening: 'LISTENING', speaking: 'SPEAKING', asking: 'WAITING FOR YOU' }[this.state];
  }
}
