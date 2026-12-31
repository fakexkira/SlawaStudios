import test from 'node:test'; import assert from 'node:assert/strict'; import net from 'node:net';
import { mkdtempSync, readFileSync, statSync } from 'node:fs'; import { tmpdir } from 'node:os'; import { join } from 'node:path';
const dir = process.env.ARGUS_HOME = mkdtempSync(join(tmpdir(), 'argus-'));
const { clean, Settings } = await import('../src/shared/settings.mjs');
const { BusServer, BusClient } = await import('../src/shared/bus.mjs');
const { speakable, sentences, tongue } = await import('../src/voice/voice.mjs');
const { Mind } = await import('../src/eye/mind.js');
const { tidy } = await import('../src/eye/front.mjs');
const once = (e, k) => new Promise(r => e.once(k, r));

test('settings refuse nonsense and survive a restart', () => {
  assert.deepEqual(clean({ palette: 'pink', width: 9e9, trust: 'all', form: 'goat', __proto__: { a: 1 }, evil: 1 }), { form: 'goat' });
  new Settings().set({ form: 'goat' }); assert.equal(new Settings().v.form, 'goat');
});
test('the nerve only opens for the token', async () => {
  const s = new BusServer(); await s.listen(); const file = join(dir, 'nerve.json'), { port } = JSON.parse(readFileSync(file));
  if (process.platform !== 'win32') assert.equal(statSync(file).mode & 0o777, 0o600);
  let leaked = false; s.on('msg', m => { if (m.t === 'ask') leaked = true; });
  for (const first of ['{"t":"hello","token":"wrong"}\n', 'GET / HTTP/1.1\r\n\r\n', '{"t":"ask","text":"hi"}\n']) {
    const c = net.connect(port, '127.0.0.1'); c.on('error', () => {}); c.write(first); await once(c, 'close'); }
  assert.equal(leaked, false); assert.equal(s.peers.size, 0);
  const c = new BusClient(); s.on('join', send => send({ t: 'status' })); c.start(); assert.equal((await once(c, 'msg')).t, 'status');
  const got = once(s, 'msg'); c.send({ t: 'ask', text: 'grüße\n👁' }); assert.equal((await got).text, 'grüße\n👁'); c.stop(); s.close();
});
test('it speaks prose only, in whole sentences', () => {
  assert.equal(speakable('I see it.\n\n```js\nx()\n```\n\n- a\n- b\n\nRun **it** at [here](https://x.y).'), 'I see it. Run it at here.');
  assert.deepEqual(sentences('It has 2.5 times the mass. Good… Is it? "Yes." Das ist z.B. das Auge.'), ['It has 2.5 times the mass.', 'Good…', 'Is it?', '"Yes."', 'Das ist z.B. das Auge.']);
  assert.equal(tongue('Ich sehe dich und das ist gut'), 'de'); assert.equal(tongue('I see you and it is good'), 'en');
});
test('the eye looks toward the cursor, blinks, sleeps, and never breaks', () => {
  const m = new Mind(); m.sense.cx = 900; let shut = 0, n = 0, o;
  for (let i = 0; i < 30 * 60; i++) { o = m.step(1 / 30); for (const [k, v] of Object.entries(o)) assert.ok(Number.isFinite(v), k); if (i > 150) { n++; if (o.open < .25) shut++; } }
  assert.ok(o.gx > .2); assert.ok(shut / n > .002 && shut / n < .08);
  m.sense.idle = 400; for (let i = 0; i < 300; i++) o = m.step(1 / 30); assert.equal(m.label, 'DORMANT'); assert.ok(o.open < .05);
  m.sense.idle = 0; m.step(1 / 30); assert.equal(m.woke, true);
});
test('only app names, and never itself', () => { assert.equal(tidy('chrome.exe'), 'Chrome'); assert.equal(tidy('electron'), ''); });
