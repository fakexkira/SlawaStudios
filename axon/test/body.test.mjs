import test from 'node:test'; import assert from 'node:assert/strict'; import { mkdtempSync, writeFileSync, existsSync, readFileSync, renameSync, statSync } from 'node:fs'; import { tmpdir } from 'node:os'; import { join } from 'node:path'; import net from 'node:net';
const dir = process.env.AXON_HOME = mkdtempSync(join(tmpdir(), 'axon-')); const wait = ms => new Promise(r => setTimeout(r, ms));
const { Input } = await import('../src/tty/input.js'), { safe, wrap, width, lines } = await import('../src/tty/text.js'), { Screen } = await import('../src/tty/screen.js'), { Field } = await import('../src/eye/field.js'), { Mind } = await import('../src/eye/mind.js'), { EFFECTS, MOODS, STATES } = await import('../src/eye/looks.js');
const { Temper } = await import('../src/life/temper.mjs'), { Focus, parseFocus } = await import('../src/life/focus.mjs'), { Night, parseNight } = await import('../src/life/night.mjs'), { Downloads, sortFile, kindOf } = await import('../src/life/downloads.mjs'), { BusServer, BusClient } = await import('../src/shared/bus.mjs'), { Settings } = await import('../src/shared/settings.mjs'), { throat } = await import('../src/voice/throat.js');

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
test('the voice is deeper and never clips', () => { const r = 22050, x = Float32Array.from({ length: r }, (_, i) => Math.sin(i / r * 2 * Math.PI * 200)), y = throat(x, r, () => .9); assert.ok(y.length > x.length * 1.1); let m = 0; for (const v of y) m = Math.max(m, Math.abs(v)); assert.ok(m > 15000 && m < 32001); });
