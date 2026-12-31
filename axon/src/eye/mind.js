// How an eye moves. Pure maths: feed it senses and what AXON is doing, read back a pose.
import { TONES, STATES } from './looks.js';
const lerp = (a, b, k) => a + (b - a) * k, clamp = (v, a, b) => Math.min(b, Math.max(a, v)), ease = (dt, rate) => 1 - Math.exp(-dt * rate);
const MOOD = {
  calm: { open: 1, pupil: .40, irr: .10 }, curious: { open: 1.06, pupil: .54, irr: .08, glow: .06 }, amused: { open: .78, pupil: .46, irr: .10 },
  hungry: { open: 1.02, pupil: .72, irr: .30, glow: .12, tone: 'ember', heat: .5 }, annoyed: { open: .64, pupil: .30, irr: .5, tone: 'ember', heat: .45 },
  furious: { open: 1.1, pupil: .20, irr: 1, glow: .3, warp: .7, tone: 'blood', heat: 1 }, sleepy: { open: .4, pupil: .36, irr: .2, tone: 'slate', heat: .3 },
  shocked: { open: 1.14, pupil: .18, irr: .15, tone: 'bone', heat: .6 }, sad: { open: .72, pupil: .5, irr: .35, tone: 'slate', heat: .5 },
};
const SECS = { glitch: .9, pulse: 3, scan: 5, swarm: 4, bleed: 9, stare: 6, roll: 1.4, flinch: .5, blink: 0, dilate: 4, collapse: 2.2 };

export class Mind {
  constructor(rnd = Math.random) {
    this.rnd = rnd; this.t = 0; this.state = 'idle'; this.mood = 'calm'; this.moodUntil = 0; this.temper = { warmth: 0, anger: 0 };
    this.sense = { dx: 0, dy: 0, idle: 0, typing: false }; this.level = 0; this.beat = 0; this.look = null; this.kin = null;
    this.gx = this.gy = this.open = this.glow = this.warp = this.tear = this.glitch = this.scan = this.swarm = this.ring = this.spin = this.run = 0; this.pupil = .4; this.irr = .1; this.flow = .25; this.heat = .1; this.tone = [...TONES.ash];
    this.blinkT = -1; this.blinkLen = .2; this.nextBlink = 2; this.saccade = 0; this.ox = this.oy = 0; this.fx = {}; this.asleep = false; this.hurt = 0; this.glide = false; this.vx = this.vy = 0; this.nextGlitch = 9 + rnd() * 20;
  }
  setMood(m, secs = 25) { if (MOOD[m]) { this.mood = m; this.moodUntil = this.t + secs; } }
  setState(s) { if (!STATES[s] || s === this.state) return; this.state = s; if (STATES[s].fx) this.effect(STATES[s].fx); }
  blink(len = .2) { this.blinkT = 0; this.blinkLen = len; }
  effect(n) { if (!(n in SECS)) return; if (n === 'blink') return this.blink(); if (n === 'flinch') { this.blink(.34); this.hurt = Math.min(1, this.hurt + .3); } this.fx[n] = this.t + SECS[n]; }
  on(n) { return (this.fx[n] || 0) > this.t; }

  step(dt) {
    dt = clamp(dt, .001, .25); this.t += dt; const { sense: s, t, rnd: r } = this, S = STATES[this.state], idle = this.state === 'idle';
    if (t > this.moodUntil) this.mood = 'calm';
    const m = { glow: 0, warp: 0, ...MOOD[this.mood] }, A = this.temper.anger, W = this.temper.warmth;
    m.irr += A * .5; m.open -= A * .16; m.pupil += W * .06;

    // --- where to look: at the work if there is a window doing some, else at the cursor
    const aim = this.look || s, dist = Math.hypot(aim.dx, aim.dy), reach = 1 / (dist + (this.glide ? 130 : 380));
    let wx = aim.dx * reach * .60, wy = -aim.dy * reach * .40;
    if (!this.look) {
      if (idle && s.idle > (this.glide ? 40 : 14)) { wx = wy = 0; m.pupil += .10; }                                                    // you stopped, so it looks at you
      else if (idle && s.typing && !this.glide) { wx *= .35; wy = -.20 + .02 * Math.sin(t * 9); m.open -= .05; }
      if (this.kin && idle && (s.idle > 14 || Math.sin(t * .23 + this.kin.dx) > .72)) { const d = Math.hypot(this.kin.dx, this.kin.dy) + 200; wx = this.kin.dx / d * .5; wy = -this.kin.dy / d * .32; }   // sometimes they look at each other
      if (this.state === 'thinking' && !this.glide) { wx = .30 * Math.sin(t * .9) + .05 * Math.sin(t * 7.3); wy = .10 + .05 * Math.sin(t * 2.1); m.open -= .06; }
      if (!this.glide && (this.state === 'listening' || this.state === 'speaking')) { wx *= .3; wy *= .3; }
    } else if (this.state === 'reading') { wx += .07 * ((t * 1.3) % 1 - .5) * 2; }                                // it reads what it opened, line by line
    if (this.state === 'thinking') m.pupil = .48 + .08 * Math.sin(t * 2.2);
    if (this.state === 'listening') { m.pupil = .50 + .30 * this.level; m.open = 1.08; }
    if (this.state === 'speaking') { m.pupil = .32 + .38 * this.level; m.glow = Math.max(m.glow, .5 * this.level); }
    if (this.state === 'running') { m.pupil = .30 + .04 * Math.sin(t * 11); }
    if (this.state === 'asking') { m.open = 1.1; m.pupil = .28 + .05 * Math.sin(t * 5); }
    if (this.state === 'guarding') { m.open = .60; m.pupil = .22; m.irr += .6; }
    if (this.state === 'failed') { m.irr += .5; m.pupil = .18; }
    if (this.state === 'night') { m.open = .55; }
    if (idle) m.pupil += this.beat * .30;                                                                          // music
    if (this.on('stare')) { wx = wy = 0; m.open = Math.max(m.open, .7) * 1.05; }
    if (this.on('roll')) { const a = (1 - (this.fx.roll - t) / 1.4) * Math.PI; wx = -.42 * Math.cos(a); wy = .26 * Math.sin(a); }
    if (this.on('dilate')) m.pupil = .88;
    if (this.on('collapse')) { m.pupil = .06; m.warp = 1; m.glow = .8; }

    // Real eyes jump rather than glide, then tremble.
    if (t > this.saccade) { this.saccade = t + .4 + r() * 1.8; const k = this.on('stare') ? .004 : this.glide ? .008 : .026; this.ox = (r() - .5) * k * 2; this.oy = (r() - .5) * k; }
    wx = clamp(wx + this.ox, -.50, .50); wy = clamp(wy + this.oy, -.24, .26);
    wx += .0035 * Math.sin(t * 6.1) * Math.sin(t * 1.7); wy += .003 * Math.sin(t * 7.3 + 2);
    if (this.glide) {                                                      // follows without a single jump: a spring that never overshoots
      const w = 20, n = Math.ceil(dt / .008), h = dt / n; for (let i = 0; i < n; i++) { this.vx += (w * w * (wx - this.gx) - 2 * w * this.vx) * h; this.vy += (w * w * (wy - this.gy) - 2 * w * this.vy) * h; this.gx += this.vx * h; this.gy += this.vy * h; }
    } else { const k = ease(dt, Math.hypot(wx - this.gx, wy - this.gy) > .10 ? 26 : 11); this.gx = lerp(this.gx, wx, k); this.gy = lerp(this.gy, wy, k); this.vx = this.vy = 0; }

    // --- lids
    const sleepy = idle && s.idle > 300; this.woke = this.asleep && !sleepy; if (this.woke) this.setMood('shocked', 1.6); this.asleep = sleepy; if (sleepy) m.open = 0;
    if (t > this.nextBlink) { if (!this.on('stare') && this.state !== 'asking') this.blink(.17 + r() * .1); this.nextBlink = t + (r() < .14 ? .35 : 2.6 + r() * 6.5); }
    this.open = lerp(this.open, m.open + this.gy * .16, ease(dt, sleepy ? .8 : 9)); let lid = this.open;
    if (this.blinkT >= 0) { this.blinkT += dt; const p = this.blinkT / this.blinkLen, shut = p < .38 ? p / .38 : p < .5 ? 1 : clamp(1 - (p - .5) / .5, 0, 1); lid *= 1 - shut * shut * (3 - 2 * shut); if (p >= 1) this.blinkT = -1; }

    // --- now and then something goes wrong in there. Angrier means more often.
    if (t > this.nextGlitch) { this.fx.glitch = t + .15 + r() * .7; this.nextGlitch = t + (14 + r() * 42) * (1 - .6 * A); }
    this.glitch = this.on('glitch') ? .35 + .65 * r() : 0;
    const go = (key, v, up, down = up) => { this[key] = lerp(this[key], v, ease(dt, v > this[key] ? up : down)); };
    this.hurt = Math.max(0, this.hurt - dt * .03);
    go('pupil', clamp(m.pupil + .012 * Math.sin(t * 1.3) + .008 * Math.sin(t * 3.7), .05, .90), idle && this.beat ? 22 : 7, 9);
    go('irr', clamp(m.irr + this.hurt, 0, 1), 2); go('glow', m.glow, 7); go('warp', m.warp, 4); go('flow', sleepy ? .05 : S.flow, 2); go('scan', this.on('scan') || this.state === 'reading' ? 1 : 0, 4);
    go('swarm', this.on('swarm') || this.state === 'writing' ? 1 : 0, 3, 1); go('ring', this.on('pulse') || this.state === 'listening' ? .4 + .6 * this.level : 0, 5);
    this.tear = this.on('bleed') ? Math.min(1, this.tear + dt * .35) : Math.max(0, this.tear - dt * .3);
    this.run += dt * this.flow * .55; this.spin += dt * (.03 + this.flow * .05);
    // --- colour: what it is doing first, then its mood, then how you have treated it
    let tone = S.tone, heat = S.heat; if (m.tone && (idle || m.heat > heat)) { tone = m.tone; heat = m.heat; }
    if (idle && !m.tone) { if (A > .25) { tone = A > .6 ? 'blood' : 'ember'; heat = .25 + .6 * A; } else if (W > .35) { tone = 'bone'; heat = .15 + .4 * W; } }
    if (this.glitch && r() < .5) { this.flash = 1; } this.flash = Math.max(0, (this.flash || 0) - dt * 5);
    go('heat', heat, 3); const T = TONES[tone], kt = ease(dt, 2.5); for (let i = 0; i < 3; i++) this.tone[i] = lerp(this.tone[i], T[i], kt);
    return { open: clamp(lid, 0, 1.15), pupil: this.pupil, irritation: this.irr, glow: this.glow, tear: this.tear, warp: this.warp, gx: this.gx, gy: this.gy, glitch: this.glitch, flow: this.flow, spin: this.spin, run: this.run, ring: this.ring, scan: this.scan, swarm: this.swarm,
      heat: Math.max(this.heat, this.flash), tone: this.flash > .3 ? TONES.blood : this.tone };
  }
  get label() { return this.asleep ? 'dormant' : this.state !== 'idle' ? this.state : this.sense.typing ? 'reading your hands' : this.sense.idle > 14 ? 'watching you' : 'tracking'; }
}
