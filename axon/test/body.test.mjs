import test from 'node:test'; import assert from 'node:assert/strict'; import { mkdtempSync, writeFileSync, existsSync, readFileSync, renameSync, statSync } from 'node:fs'; import { tmpdir } from 'node:os'; import { join } from 'node:path'; import net from 'node:net';
const dir = process.env.AXON_HOME = mkdtempSync(join(tmpdir(), 'axon-')); const wait = ms => new Promise(r => setTimeout(r, ms));
const { Input } = await import('../src/tty/input.js'), { safe, wrap, width, lines } = await import('../src/tty/text.js'), { Screen } = await import('../src/tty/screen.js'), { Field, nerves } = await import('../src/eye/field.js'), { Mind } = await import('../src/eye/mind.js'), { EFFECTS, MOODS, STATES } = await import('../src/eye/looks.js');
const { Temper } = await import('../src/life/temper.mjs'), { Focus, parseFocus } = await import('../src/life/focus.mjs'), { Night, parseNight } = await import('../src/life/night.mjs'), { Downloads, sortFile, kindOf } = await import('../src/life/downloads.mjs'), { BusServer, BusClient } = await import('../src/shared/bus.mjs'), { Settings } = await import('../src/shared/settings.mjs'), { pieces, judge, really, unname } = await import('../src/voice/cut.js'), { throat } = await import('../src/voice/throat.js'), { EYES, hang, px } = await import('../src/core/windows.mjs'), { nudge, reaction } = await import('../src/brain/persona.mjs');

test('keys, mouse and paste survive being cut in pieces', () => {
  const got = [], i = new Input(e => got.push(e)); for (const b of Buffer.from('ä\x1b[<0;12;5M\x1b[<0;12;5m\x1b[200~a\nb\x1b[201~\x1b[1;5D\r')) i.feed(Buffer.from([b]));
  assert.deepEqual(got.map(e => e.ch || e.mouse || e.paste || e.key), ['ä', 'left', 'left', 'a\nb', 'left', 'enter']); assert.equal(got[1].x, 11); assert.equal(got[2].down, false); assert.ok(got[4].ctrl);
});
test('foreign text cannot steer the terminal', () => { const s = safe('a\x1b]0;evil\x07b\x1b[2Jc\x9b31md\u202ee\x1bPq\x1b\\f\rg'); assert.ok(!/[\x00-\x09\x0b-\x1f\x7f-\x9f\u202e]/.test(s)); assert.ok(!s.includes('evil')); });
test('wrapping never exceeds the width', () => { for (const w of [5, 20, 77]) for (const l of wrap('kurz ' + 'x'.repeat(200) + ' 漢字漢字漢字漢字 ende\n\nneu', w)) assert.ok(width(l) <= w); assert.equal(lines('# T\n```js\na\n```', 40)[0].s, 'T'); });
test('the eye moves, blinks and glitches by itself, and stays finite in every state', () => {
  let n = 7; const rnd = () => (n = n * 16807 % 2147483647) / 2147483647, m = new Mind(rnd); let shut = 0, glitch = 0, still = 0, last = 9;
  for (let i = 0; i < 25 * 90; i++) { const p = m.step(.04); if (p.open < .2) shut++; if (p.glitch) glitch++; if (Math.abs(p.gx - last) < 1e-7) still++; last = p.gx; } assert.ok(shut > 5 && glitch > 5 && glitch < 400 && still < 50, `${shut} ${glitch} ${still}`);
  for (const s of Object.keys(STATES)) for (const mood of MOODS) { m.setState(s); m.setMood(mood); for (const e of EFFECTS) m.effect(e); for (let i = 0; i < 5; i++) for (const v of Object.values(m.step(.04)).flat()) assert.ok(Number.isFinite(v)); }
});
test('it draws only what changed, and looks where the cursor is', () => {
  const f = new Field(80, 30), s = new Screen(80, 30), m = new Mind(() => .5), me = { x: 0, y: 0, w: 480, h: 360, seed: 1 }; m.nextBlink = m.nextGlitch = 1e9; let first, sum = 0;
  for (let i = 0; i < 60; i++) { const p = m.step(.04); f.draw(me, p, [], i * .04, 'const eye = watch(you); ', () => .5); const o = s.paint(f, p.tone, p.heat); if (!i) first = o.length; if (i > 30) sum += o.length; } assert.ok(sum / 29 < 9000, `${sum / 29}`);
  m.sense.dx = 900; for (let i = 0; i < 40; i++) m.step(.04); assert.ok(m.gx > .2); m.sense.dx = -900; for (let i = 0; i < 40; i++) m.step(.04); assert.ok(m.gx < -.2);
});
test('two eyes grow a nerve, and only when they are near', () => {
  const lit = gap => { const f = new Field(80, 30), me = { x: 0, y: 0, w: 480, h: 360, seed: 1 }, m = new Mind(() => .5); m.nextBlink = m.nextGlitch = 1e9; let p; for (let i = 0; i < 30; i++) p = m.step(.04); const o = gap ? [{ x: gap, y: 0, w: 480, h: 360, seed: 2, pose: p }] : []; for (let i = 0; i < 12; i++) f.draw(me, p, o, 5, 'x', () => .5); let n = 0; for (let r = 11; r < 19; r++) for (let c = 74; c < 80; c++) n += f.lum[r * 80 + c]; return n; };
  assert.ok(lit(560) > lit(0) * 1.5 + 1, `${lit(560)} ${lit(0)}`); assert.ok(Math.abs(lit(6000) - lit(0)) < 1);
});
test('temper fades, lasts across restarts, and knows rude from kind', () => {
  let t = 1e12; const f = join(dir, 't.json'), a = new Temper(f, () => t); assert.equal(a.heard('you stupid thing'), 'rude'); assert.equal(a.heard('danke dir'), 'kind'); for (let i = 0; i < 10; i++) a.poke();
  const v = new Temper(f, () => t).now_.anger; assert.ok(v > .4); t += 8 * 36e5; assert.ok(Math.abs(new Temper(f, () => t).now_.anger - v / 2) < .01);
});
test('focus minds after a while, asks about each app once, and notices when you return', async () => {
  let t = 0, asked = 0; const f = new Focus(async q => { asked++; return /discord/.test(q) ? 'no' : 'yes'; }, () => t), got = []; f.on('drift', d => got.push('drift ' + d.app)); f.on('better', () => got.push('better')); f.on('end', e => got.push(e.goal));
  f.start('thesis', 10); for (const app of ['word', 'discord', 'word', 'steam']) for (let i = 0; i < 9; i++) { t += 2500; await f.tick(app); } assert.deepEqual(got, ['drift discord', 'better', 'drift steam']); assert.equal(asked, 2); t += 6e5; await f.tick('word'); assert.equal(got.at(-1), 'thesis');
  assert.deepEqual(parseFocus('learn C for 50m'), { goal: 'learn C', minutes: 50 }); assert.deepEqual(parseFocus('Mathe für 2 stunden'), { goal: 'Mathe', minutes: 120 });
});
test('night work waits for its hour or your absence, and leaves a report', async () => {
  assert.equal(new Date(parseNight('23:30 tidy up').at).getHours(), 23); assert.equal(parseNight('tidy up').at, 0);
  const n = new Night(async j => ({ text: 'did ' + j.task }), join(dir, 'n.json')); n.add('sort', 0, false); await n.tick(100); assert.equal(n.waiting.length, 1); await n.tick(700, true); assert.equal(n.waiting.length, 1); await n.tick(700);
  const [j] = n.unread(); assert.match(readFileSync(j.report, 'utf8'), /did sort/); assert.equal(n.unread().length, 0);
});
test('downloads: half-finished files are ignored and sorting never overwrites', async () => {
  const d = mkdtempSync(join(tmpdir(), 'dl-')), w = new Downloads(d, 60), got = []; w.on('files', f => got.push(...f)); w.start(); await wait(50); writeFileSync(join(d, 'a.pdf.crdownload'), 'x'); await wait(120); assert.equal(got.length, 0);
  renameSync(join(d, 'a.pdf.crdownload'), join(d, 'a.pdf')); await wait(500); w.stop(); assert.deepEqual(got, [join(d, 'a.pdf')]); assert.equal(kindOf('x.PNG'), 'Images'); const one = sortFile(got[0]); writeFileSync(join(d, 'a.pdf'), 'second'); const two = sortFile(join(d, 'a.pdf')); assert.notEqual(one, two); assert.equal(readFileSync(one, 'utf8'), 'x'); assert.ok(existsSync(two));
});
test('the nerve only lets in windows that know the token', async () => {
  const s = new BusServer(), joined = []; s.on('join', p => joined.push(p.id)); await s.listen(); const c = new BusClient('eye', 'eye0'), up = new Promise(r => c.on('up', r)); c.on('down', () => {}); c.start(); await up; await wait(60); assert.deepEqual(joined, ['eye0']);
  const { port } = JSON.parse(readFileSync(join(dir, 'nerve.json'))); if (process.platform !== 'win32') assert.equal(statSync(join(dir, 'nerve.json')).mode & 0o77, 0);
  const x = net.connect(port, '127.0.0.1', () => x.write('{"t":"hello","token":"no","role":"control","id":"control"}\n')); await new Promise(r => x.on('close', r)); assert.equal(joined.length, 1); c.stop(); s.close();
});
test('settings refuse nonsense', () => { const s = new Settings(); s.set({ eyes: 99, tone: 'pink', trust: 'everything', brain: 'opus' }); assert.equal(s.v.eyes, 1); assert.equal(s.v.tone, 'auto'); assert.equal(s.v.trust, 'ask'); assert.equal(s.v.brain, 'opus'); });
test('the voice keeps its pitch and length, loses the rumble and never clips', () => {
  const r = 22050, tone = hz => throat(Float32Array.from({ length: r }, (_, i) => Math.sin(i / r * 2 * Math.PI * 120) + (hz ? .8 * Math.sin(i / r * 2 * Math.PI * hz) : 0)), r), y = tone(0); assert.ok(y.length < r * 1.1); let up = 0, m = 0; for (let i = 1; i < r; i++) { if (y[i - 1] < 0 && y[i] >= 0) up++; m = Math.max(m, Math.abs(y[i])); } assert.ok(Math.abs(up - 120) < 4, `${up}`); assert.ok(m > 15000 && m < 32001);
  const part = (y, hz) => { let a = 0, b = 0; for (let i = 4000; i < 20000; i++) { a += y[i] * Math.sin(i / r * 2 * Math.PI * hz); b += y[i] * Math.cos(i / r * 2 * Math.PI * hz); } return Math.hypot(a, b); }; const low = tone(30), high = tone(3000); assert.ok(part(low, 30) < part(low, 120) * .5); assert.ok(part(high, 3000) > part(high, 120) * .8);
});
test('six eyes of six sizes hang on the screen without covering each other', () => {
  for (const scr of [{ w: 1920, h: 1080 }, { w: 2560, h: 1440 }]) { const l = EYES.map((g, i) => ({ ...hang(i, scr), ...px(g) })); assert.equal(new Set(l.map(e => Math.round(e.w))).size, 6); for (const a of l) { assert.ok(a.x >= 0 && a.y + a.h < scr.h); for (const b of l) if (a !== b) assert.ok(a.x + a.w <= b.x || b.x + b.w <= a.x || a.y + a.h <= b.y || b.y + b.h <= a.y); } }
});
test('it is cheap to draw: neighbours share colours, and still things wait their turn', () => {
  const f = new Field(112, 38), s = new Screen(112, 38), m = new Mind(() => .5), me = { x: 0, y: 0, w: 672, h: 418, seed: 1 }; m.nextBlink = m.nextGlitch = 1e9; let runs = 0;
  for (let i = 0; i < 80; i++) { m.sense.dx = 500 * Math.sin(i / 9); const p = m.step(.02); f.draw(me, p, [], i * .02, 'const eye = watch(you); ', Math.random, .02); s.paint(f, p.tone, p.heat); } for (let r = 0; r < 38; r++) for (let c = 0, pen = -1; c < 112; c++) { const i = r * 112 + c; if (f.ch[i] !== 32 && s.pens[i] !== pen) { pen = s.pens[i]; runs++; } } assert.ok(runs > 100 && runs < 900, `${runs}`);
});
test('jokes come by chance, and never while nobody is there to laugh', () => { let n = 0; for (let i = 0; i < 1000; i++) if (/fib/.test(nudge('simple', () => i / 1000))) n++; assert.equal(n, 160); for (let i = 0; i < 100; i++) assert.doesNotMatch(nudge('complex', () => i / 100), /fib/); assert.equal(reaction('same', 'Same ').effect, 'roll'); assert.equal(reaction('open the file'), null); });
test('nerves join all eyes once, the same way seen from each', () => { const l = [[0, 0], [900, 0], [300, 0], [600, 20], [300, 700]].map(([x, y], i) => ({ id: 'eye' + i, x, y, w: 200, h: 150 })), key = n => n.map(e => [...e].sort().join()).sort().join(' '); assert.equal(nerves(l).length, 4); assert.equal(key(nerves(l)), key(nerves([...l].reverse()))); assert.ok(!key(nerves(l)).includes('eye0,eye1')); });
test('the text in the lids stays readable while its speed changes', () => { const f = new Field(112, 38), m = new Mind(() => .5), me = { x: 0, y: 0, w: 672, h: 418, seed: 1 }, text = 'abcdefghijklmnopqrstuvwxyz'.repeat(9); m.nextBlink = m.nextGlitch = 1e9; let good = 0, bad = 0; m.setState('writing'); for (let i = 0; i < 60; i++) f.draw(me, m.step(.02), [], 9e4 + i * .02, text, () => .5, .02); for (let i = 1; i < f.ch.length; i++) { const a = f.ch[i - 1] - 97, b = f.ch[i] - 97; if (f.ch[i] > 96 && f.ch[i] < 123 && a >= 0 && a < 26 && (i / 112 | 0) < 8) b === (a + 1) % 26 ? good++ : bad++; } assert.ok(good > 40 && good > bad * 6, `${good} ${bad}`); });
test('long speech is cut in a pause and nothing is lost; the microphone is judged', () => {
  const r = 16000, x = Float32Array.from({ length: r * 70 }, (_, i) => Math.abs(i / r % 11 - 5) < .2 ? 0 : Math.sin(i / 7) * .3), p = pieces(x, r); assert.equal(p.reduce((a, b) => a + b.length, 0), x.length); let at = 0; for (const q of p.slice(0, -1)) { assert.ok(q.length <= 28 * r); at += q.length; assert.equal(x[at], 0); } assert.equal(pieces(x.subarray(0, r * 5), r).length, 1);
  for (const [a, b] of [['Hey Axon, what time is it?', 'what time is it?'], ['Akson. Öffne den Ordner.', 'Öffne den Ordner.'], ['bis morgen. Axon stop', 'stop'], ['Axon.', ''], ['Take the axes away', 'Take the axes away'], ['Open the browser', 'Open the browser']]) assert.equal(unname(a), b);
  assert.equal(judge(x), ''); assert.equal(judge(x.map(v => v * .001)), 'silent'); assert.equal(judge(x.map(v => Math.max(-1, Math.min(1, v * 9)))), 'loud');
  for (const t of ['Hey Axon.', 'Akson, was geht', 'Exon stop']) assert.ok(really(t), t); for (const t of ['aus Sachsen', 'pay your taxes', 'Alexander']) assert.ok(!really(t), t);
});
