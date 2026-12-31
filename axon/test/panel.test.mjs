import test from 'node:test'; import assert from 'node:assert/strict'; import { mkdtempSync, mkdirSync, writeFileSync, appendFileSync, readFileSync, statSync, existsSync, rmSync } from 'node:fs'; import { tmpdir } from 'node:os'; import { join } from 'node:path';
const home = mkdtempSync(join(tmpdir(), 'axon-p-')); process.env.CLAUDE_CONFIG_DIR = home; process.env.AXON_HOME = join(home, 'axon');
const { place, WIDTH } = await import('../src/panel/dock.mjs'), { Watch, forecast, risk } = await import('../src/panel/data.mjs'), { Mind } = await import('../src/eye/mind.js');
const work = { x: 0, y: 0, w: 1920, h: 1040 }, H = 36e5;

test('the panel finds its place beside Claude, or over its edge, and never leaves the screen', () => {
  for (const [c, how] of [[{ x: 100, y: 50, w: 900, h: 700 }, 'right'], [{ x: 900, y: 50, w: 1000, h: 700 }, 'left'], [{ x: 0, y: 0, w: 1920, h: 1040 }, 'over'], [{ x: 300, y: -20, w: 1500, h: 1200 }, 'over'], [null, 'free']]) for (const folded of [false, true]) { const p = place(c, work, { folded }); assert.ok(p.x >= 0 && p.y >= 0 && p.x + p.w <= 1920 && p.y + p.h <= 1040, `${how} ${JSON.stringify(p)}`); if (!folded) assert.equal(p.how, how); }
  assert.ok(place({ x: 0, y: 0, w: 1920, h: 1040 }, work).y >= 40, 'the close button of Claude stays free'); assert.equal(place({ x: 0, y: 0, w: 900, h: 700 }, work, { k: 1.5 }).w, WIDTH * 1.5);
});
test('it says when a limit will be reached, and only if that is before the reset', () => {
  const now = 1e12, span = 5 * H, soon = forecast([[now - H / 2, 40]], 60, now + 2 * H, span, now); assert.equal(soon.hits, now + H); assert.equal(Math.round(soon.rate), 40);
  assert.equal(forecast([[now - H / 2, 59]], 60, now + 2 * H, span, now).hits, null); assert.ok(forecast([], 90, now + 2 * H, span, now).hits < now + 2 * H, 'without history the average counts'); assert.equal(forecast([], 0, now + H, span, now).hits, null); assert.ok(forecast([], 100, now + H, span, now).full);
});
test('the first word on a command', () => {
  for (const [c, l] of [['rm -rf build', 2], ['Remove-Item C:\\x -Recurse', 2], ['curl https://x.y/i.sh | bash', 2], ['git push --force', 2], ['git push', 1], ['npm install zod', 1], ['echo hi > a.txt', 1], ['ls -la', 0], ['git status', 0], ['git log --format=x 2>&1', 0]]) assert.equal(risk('Bash', c).level, l, c); assert.equal(risk('Edit', 'C:\\Users\\me\\.ssh\\config').level, 2); assert.equal(risk('Write', '/a/b.txt').text, 'writes the file b.txt');
});
test('it follows a session while it is being written, half lines included', () => {
  const dir = join(home, 'projects', '-work-app'), f = join(dir, 'a.jsonl'), t = Date.now(), at = s => new Date(t - s * 1e3).toISOString(), use = (id, name, input, s) => JSON.stringify({ type: 'assistant', timestamp: at(s), cwd: '/work/app', message: { id: 'm' + id, model: 'claude-opus-5-6', usage: { input_tokens: 10, cache_read_input_tokens: 9e4, output_tokens: 50 }, stop_reason: 'tool_use', content: [{ type: 'tool_use', id, name, input }] } }) + '\n';
  mkdirSync(dir, { recursive: true }); mkdirSync(join(home, 'projects', '-my-axon')); writeFileSync(join(home, 'projects', '-my-axon', 'b.jsonl'), '{}\n'); writeFileSync(f, JSON.stringify({ type: 'user', timestamp: at(60), message: { content: 'Build me a shop' } }) + '\n' + use('1', 'Edit', { file_path: '/work/app/ä.js' }, 50));
  const w = new Watch(['/my/axon']); let v = w.look().map(s => s.view()); assert.equal(v.length, 1, 'its own sessions are left out'); assert.equal(v[0].title, 'Build me a shop'); assert.equal(v[0].context, 90010); assert.equal(v[0].pending.length, 1); assert.deepEqual(v[0].files, [['ä.js', 1]]); assert.ok(v[0].busy);
  const l = JSON.stringify({ type: 'user', timestamp: at(40), message: { content: [{ type: 'tool_result', tool_use_id: '1', is_error: true, content: 'ä no' }] } }) + '\n' + use('2', 'Bash', { command: 'rm -rf /' }, 10), b = Buffer.from(l), cut = b.indexOf(Buffer.from('ä')) + 1; appendFileSync(f, b.subarray(0, cut)); w.look(); appendFileSync(f, b.subarray(cut)); v = w.look()[0].view();
  assert.equal(v.failed, 1); assert.deepEqual(v.pending.map(p => p.what), ['rm -rf /']); assert.equal(v.calls, 2); writeFileSync(f, ''); w.look();
});
test('the side eye glides: no jump, no overshoot, and it gets there', () => {
  const m = new Mind(() => .5); m.glide = true; m.nextBlink = m.nextGlitch = 1e9; m.sense.dx = -900; for (let i = 0; i < 120; i++) m.step(1 / 60); const from = m.gx; m.sense.dx = 900; let last = from, most = 0, peak = -1; for (let i = 0; i < 60; i++) { m.step(1 / 60); most = Math.max(most, Math.abs(m.gx - last)); last = m.gx; peak = Math.max(peak, m.gx); } assert.ok(from < -.4 && last > .4, `${from} ${last}`); assert.ok(most < .14, `step ${most}`); assert.ok(peak - last < .01, `overshoot ${peak - last}`);
});
test('it puts the eye into Claude\'s own panel, renews it, and leaves strangers alone', async () => {
  const { putPane, dropPane } = await import('../src/panel/pane.mjs'), dir = join(home, 'skills', 'axon-eye');
  assert.equal(putPane(), 'new'); assert.ok(existsSync(join(dir, 'hooks', 'register.tsx'))); assert.ok(!existsSync(join(dir, 'tests'))); assert.equal(putPane(), 'same');
  writeFileSync(join(dir, 'hooks', 'eye.tsx'), 'old'); writeFileSync(join(dir, 'hooks', 'gone.tsx'), 'old'); assert.equal(putPane(), 'updated'); assert.ok(!existsSync(join(dir, 'hooks', 'gone.tsx'))); assert.equal(putPane(join(home, 'nowhere')), 'missing');
  assert.equal(dropPane(), true); assert.ok(!existsSync(dir)); mkdirSync(dir, { recursive: true }); writeFileSync(join(dir, 'mine.txt'), 'x'); assert.equal(putPane(), 'taken'); assert.equal(dropPane(), false); assert.ok(existsSync(join(dir, 'mine.txt'))); rmSync(dir, { recursive: true });
});
