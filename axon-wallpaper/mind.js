// What the eyes want. Nothing here waits for the user: they wake, look around, notice, stare, lose interest and go.
'use strict';
const rnd = (a, b) => a + Math.random() * (b - a), pick = l => l[Math.floor(Math.random() * l.length)], chance = p => Math.random() < p, clamp = (x, a, b) => Math.min(b, Math.max(a, x)), near = (x, to, rate, dt) => x + (to - x) * (1 - Math.exp(-rate * dt));
const mouse = { x: 0, y: 0, moved: -99, speed: 0 };                           // in screen heights from the middle, y up
const will = { follow: .2, extras: 3, pace: 1 };

class Eye {
  constructor(o) {
    Object.assign(this, { x: 0, y: 0, s: .3, roll: 0, side: 1, main: false, wait: 0, life: 30, anger: Math.random() * .6 }, o);
    this.seed = rnd(0, 60); this.t = 0; this.open = 0; this.show = 0; this.yaw = this.pitch = 0; this.ty = rnd(-.5, .5); this.tp = 0; this.pupil = .3; this.split = 0; this.toSplit = 0; this.inner = 0; this.glow = 0; this.lid = this.low = 0;
    this.mode = 'rip'; this.rip = 0; this.pull = rnd(.35, .8); this.jerk = 0; this.run = rnd(0, 50); this.turn = 0; this.yaw2 = this.pitch2 = this.off = this.offy = 0; this.until = 9; this.blink = 0; this.nextBlink = rnd(3, 7); this.flinch = 0; this.rate = 5; this.wide = rnd(.9, 1.04); this.nx = this.ny = 0; this.nextTiny = 1; this.going = false; this.dead = false;
  }
  leave() { this.going = true; }
  startle() { this.flinch = 1; this.blink = .001; this.blinkFast = 1; }
  at(x, y, depth) { this.ty = clamp(Math.atan2(x - this.x, depth), -.6, .6); this.tp = clamp(Math.atan2(y - this.y, depth), -.4, .36); }
  choose(others) {                                                           // what to do next
    const idle = now() - mouse.moved, m = Math.random(); this.rate = 16; this.until = rnd(1, 4);
    if (idle < 6 && m < will.follow) { this.mode = 'cursor'; this.until = rnd(3, 11); this.rate = chance(.3) ? 3 : 8; }
    else if (m < .52) { this.mode = 'dart'; this.until = rnd(.35, 1.9); this.ty = rnd(-.62, .62); this.tp = rnd(-.3, .34); this.rate = 22; }
    else if (m < .66) { this.mode = 'user'; this.until = rnd(4, 12); this.rate = 6; }                            // straight at whoever sits there
    else if (m < .78) { this.mode = 'drift'; this.until = rnd(4, 9); this.dir = pick([-1, 1]); this.rate = 1.6; }    // follows something that is not there
    else if (m < .87 && others.length) { this.mode = 'other'; this.other = pick(others); this.until = rnd(2, 5); this.rate = 9; }
    else if (m < .92) { this.mode = 'roll'; this.until = rnd(1.4, 2.6); this.rate = 3.2; }
    else { this.mode = 'doze'; this.until = rnd(2, 6); this.rate = 2; }
    if (chance(this.toSplit ? .1 : .17)) this.toSplit = this.toSplit ? 0 : 1; if (this.toSplit) { this.off = chance(.35) ? rnd(-.25, .25) : 0; this.offy = chance(.35) ? rnd(-.15, .15) : 0; } if (chance(.12)) this.inner = .001; this.wide = rnd(.84, 1.07);
  }
  step(dt, others) {
    this.t += dt; if (this.t < this.wait) return; const age = this.t - this.wait; if (age > this.life) this.going = true;
    if ((this.jerk -= dt) < -rnd(.12, .5)) this.jerk = rnd(.05, .16);                         // flesh does not give way evenly: it holds, then it goes
    if (this.going && this.mode === 'rip') { this.mode = 'doze'; this.until = 9; }             // called back before it was through: heal, do not keep tearing
    if (this.mode === 'rip') {
      this.ty = 0; this.tp = -.06; this.rip = Math.min(1, this.rip + dt * (this.jerk > 0 ? 1.9 : .12) * (this.main ? .75 : 1.2)); if (this.rip >= 1 && (this.pull -= dt) < 0) { this.mode = 'user'; this.until = rnd(1.5, 4); this.rate = 12; this.tore = true; }
    } else if ((this.until -= dt) < 0) this.choose(others);
    let want = this.wide, pup = .34 + .05 * Math.sin(this.t * .9 + this.seed) + .03 * Math.sin(this.t * 2.3), glow = 0, anger = .25;
    switch (this.mode) {
      case 'cursor': this.at(mouse.x, mouse.y, .55); pup -= .04; want += .05; if (mouse.speed > 6 && chance(dt * .8)) this.startle(); break;
      case 'user': this.at(this.x * .35, -.05, .9); pup += .2; glow = 1; anger = .8; want += .08; break;
      case 'drift': this.ty = clamp(this.ty + this.dir * dt * .16, -.6, .6); this.tp = .12 * Math.sin(this.t * .7); break;
      case 'other': if (this.other.dead) this.until = 0; else this.at(this.other.x, this.other.y, .4); break;
      case 'roll': this.tp = .5; this.ty = .25 * Math.sin(this.t * 2); want *= .8; anger = .9; break;
      case 'doze': this.tp = -.25; want = .36 + .1 * Math.sin(this.t * 1.3); break;
      case 'rip': want = .03 + .3 * this.rip ** 3 * (this.jerk > 0 ? 1 : .8) + .012 * Math.sin(this.t * 43); break;
    }
    if ((this.nextTiny -= dt) < 0) { this.nextTiny = rnd(.15, 1.1); this.nx = rnd(-.018, .018); this.ny = rnd(-.012, .012); }       // eyes never hold still
    this.yaw = near(this.yaw, this.ty + this.nx, this.rate, dt); this.pitch = near(this.pitch, this.tp + this.ny, this.rate, dt);
    this.flinch = near(this.flinch, 0, 1.1, dt); this.pupil = near(this.pupil, clamp(pup - .2 * this.flinch, .13, .62), 2.4, dt); this.split = near(this.split, this.toSplit, .9, dt); this.glow = near(this.glow, glow, .7, dt); this.anger = near(this.anger, anger, .4, dt);
    if (this.inner > 0) { this.inner += dt; if (this.inner > 1.5) this.inner = 0; }
    if (this.mode !== 'rip' && !this.blink && (this.nextBlink -= dt) < 0) { this.blink = .001; this.blinkFast = chance(.2) ? .3 : 1; this.nextBlink = chance(.18) ? .22 : rnd(2.5, 10); }
    let shut = 0; if (this.blink) { this.blink += dt * this.blinkFast; const b = this.blink; shut = b < .09 ? b / .09 : b < .13 ? 1 : 1 - (b - .13) / .22; if (b > .35) { this.blink = 0; shut = 0; } }
    if (this.going) want = 0; this.open = near(this.open, want, this.going ? 3.2 : this.mode === 'rip' ? (this.jerk > 0 ? 9 : 2) : age < 6 ? 7 : 4.5, dt); const o = Math.max(0, this.open - .012);
    this.lid = clamp(o * (1 - shut) * (1 + this.pitch * .42) + .012 * Math.sin(this.t * 31) * (this.anger > .6 ? .5 : 0), 0, 1.18); this.low = clamp(o * (1 - shut * .55) * (1 - this.pitch * .3), 0, 1.12);
    if (this.going && this.open < .05) this.rip = Math.max(0, this.rip - dt * (.35 + .9 * this.rip)); this.show = this.rip; if (this.going && this.rip <= .012) this.dead = true;      // it closes, then the wound heals
    this.run += dt * (.1 + .5 * this.anger); this.turn += dt * .025; const k = this.split * this.split * (3 - 2 * this.split); this.size = 1 - .30 * k; this.size2 = 1 - .44 * k;            // the whole iris divides, like a cell
    this.yaw2 = near(this.yaw2, this.yaw + .58 * k + this.off * k, 7, dt); this.pitch2 = near(this.pitch2, this.pitch + .07 * k + this.offy * k, 7, dt);
  }
  get innerAt() { return this.inner ? Math.sin(Math.min(1, this.inner / 1.5) * Math.PI) ** .7 : 0; }
}

// Which eyes, and where. One screen: a giant one, a wrong pair, or a crowd. Two screens: a whole face, or one eye across both.
class Stage {
  constructor() { this.eyes = []; this.screens = [[0, 1.78]]; this.reset(); }
  reset() { this.eyes = []; this.dark = .4; this.first = true; this.last = ''; }
  layout(A, how) { const two = how === '2' || (how !== '1' && A > 2.42); this.A = A; this.two = two; this.stack = how === 'stacked'; this.reset(); }
  fit(s, w) { return Math.min(s, w * .4); }
  add(o) { const e = new Eye(o); this.eyes.push(e); return e; }
  scene(name) {
    const A = this.A, W = this.two ? A / 2 : A, one = this.first; this.first = false; this.time = rnd(70, 170) / will.pace; const life = this.time;
    const all = this.stack ? ['stack', 'stack', 'crowd'] : this.two ? ['face', 'face', 'across', 'crowd', 'apart'] : ['giant', 'giant', 'giant', 'pair', 'aside', 'crowd'];
    name = name || (one ? all[0] : pick(all.filter(n => n !== this.last || n === 'giant'))); this.last = name; const big = { main: true, life };
    if (name === 'giant') this.add({ ...big, x: rnd(-.05, .05) * W, y: -.09, s: this.fit(.58, W), side: pick([1, -1]) });
    if (name === 'aside') { const d = pick([1, -1]); this.add({ ...big, x: d * W * .2, y: rnd(-.08, .1), s: this.fit(.56, W), side: d, roll: d * rnd(.08, .3) }); }
    if (name === 'pair') { const d = pick([1, -1]); this.add({ ...big, x: -d * W * .19, y: .08, s: this.fit(.5, W * .8), side: -d, roll: d * .1 }); this.add({ ...big, x: d * W * .29, y: -.2, s: this.fit(.27, W * .6), side: d, wait: rnd(4, 9), life: life * .8, roll: -d * rnd(.05, .35) }); }
    if (name === 'face') for (const d of [-1, 1]) this.add({ ...big, x: d * W * .5, y: rnd(-.03, .03), s: this.fit(.74, W), side: d, wait: d > 0 ? rnd(.1, 2.5) : 0, roll: -d * .04 });
    if (name === 'across') this.add({ ...big, x: 0, y: -.02, s: Math.min(1.15, A * .32), side: pick([1, -1]) });
    if (name === 'apart') { const d = pick([1, -1]); this.add({ ...big, x: d * W * .52, y: 0, s: this.fit(.72, W), side: d }); this.crowd(6, life * .7, -d * W * .5, W); }
    if (name === 'stack') for (const d of [1, -1]) this.add({ ...big, x: 0, y: d * .25, s: Math.min(.36, A * .4), side: d, wait: d > 0 ? 0 : 2 });
    if (name === 'crowd') this.crowd(this.two ? 18 : 9, life, 0, A);
    this.nextExtra = rnd(9, 20) / will.pace;
  }
  free(x, y, s) { return this.eyes.every(e => { const c = Math.cos(e.roll), n = Math.sin(e.roll), dx = x - e.x, dy = y - e.y, u = dx * c + dy * n, v = dy * c - dx * n; return (u / (e.s * 1.12 + s * 1.3)) ** 2 + (v / (e.s * .78 + s * 1.0)) ** 2 > 1; }); }
  small(s, life, cx = 0, W = this.A, wait = 0) {
    for (let i = 0; i < 40; i++, s *= .97) { const x = cx + rnd(-.5, .5) * (W - s * 2), y = rnd(-.5, .5) * (1 - s * 1.2); if (this.two && Math.abs(x) < s * 1.05) continue; if (this.free(x, y, s)) return this.add({ x, y, s, life, wait, side: pick([1, -1]), roll: rnd(-.5, .5) }); }
    return null;
  }
  crowd(n, life, cx, W) { for (let i = 0; i < n; i++) this.small(i < 2 ? rnd(.2, .3) : rnd(.07, .19), life * rnd(.5, 1), cx, W, i ? rnd(.5, 14) : 0); }
  step(dt) {
    for (const e of this.eyes) e.step(dt, this.eyes.filter(o => o !== e && o.show > .5)); this.eyes = this.eyes.filter(e => !e.dead);
    if (this.dark > 0) { if ((this.dark -= dt) <= 0) this.scene(this.want); return; }
    this.time -= dt; if (this.time < 0) { for (const e of this.eyes) if (!e.going && chance(dt * 1.5)) e.leave(); if (!this.eyes.length) this.dark = rnd(3, 12); return; }
    if (!this.eyes.length) { this.dark = rnd(3, 8); return; }
    if ((this.nextExtra -= dt) < 0) { this.nextExtra = rnd(6, 26) / will.pace; const most = will.extras * (this.two ? 2 : 1); let n = this.eyes.filter(e => !e.main).length; if (this.last !== 'crowd') for (let k = chance(.25) ? 3 : 1; k-- && n < most; n++) this.small(pick([rnd(.05, .1), rnd(.09, .17), rnd(.15, .25)]), rnd(7, 32), 0, this.A, rnd(0, 1.5)); }
    if (chance(dt / 45)) { const m = pick(['user', 'cursor']); for (const e of this.eyes) if (e.mode !== 'rip') { e.mode = m; e.until = rnd(3, 6); e.rate = 14; } }                    // all at once
  }
  poke(x, y) { let b = null, d = 9; for (const e of this.eyes) { const k = Math.hypot(x - e.x, y - e.y) / e.s; if (k < d) { d = k; b = e; } } if (b && d < 1.1) { b.startle(); if (!b.main && chance(.6)) b.leave(); } }
}
