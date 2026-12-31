import test from 'node:test'; import assert from 'node:assert/strict';
import { mkdtempSync } from 'node:fs'; import { tmpdir } from 'node:os'; import { join } from 'node:path';
const dir = process.env.AXON_HOME = mkdtempSync(join(tmpdir(), 'axon-'));
const { Brain, describe, explain } = await import('../src/brain/brain.mjs');
const settings = over => ({ v: { workspace: join(dir, 'ws'), brain: 'auto', trust: 'ask', extras: false, awareness: true, ...over } });
const says = t => ({ type: 'stream_event', session_id: 's1', event: { type: 'content_block_delta', delta: { type: 'text_delta', text: t } } });
const end = { type: 'result', subtype: 'success', session_id: 's1' };
const watch = b => { const got = []; for (const k of ['route', 'delta', 'permit', 'permit-gone', 'done', 'fail', 'idle']) b.on(k, v => got.push([k, v])); return got; };
const kinds = (g, k) => g.filter(x => x[0] === k).map(x => x[1]);

test('Haiku can hand over, and the marker is never shown', async () => {
  const used = [], b = new Brain(settings(), { query: ({ options }) => { used.push(options.model); return (async function* () { yield* used.length === 1 ? [says('[[DEE'), says('PER]]'), end] : [says('Done.'), end]; })(); } });
  const got = watch(b); await b.ask('What is in my notes?');
  assert.match(used[0], /haiku/); assert.match(used[1], /sonnet/);
  assert.deepEqual(kinds(got, 'delta'), ['Done.']); assert.equal(kinds(got, 'done')[0].text, 'Done.');
});
test('big work runs on Opus with specialists; small work gets read-only tools', async () => {
  const seen = []; const query = ({ options }) => { seen.push(options); return (async function* () { yield says('ok ok ok ok ok'); yield end; })(); };
  const b = new Brain(settings(), { query }); await b.ask('Build me a website'); b.reset(); await b.ask('What is a quark?');
  assert.match(seen[0].model, /opus/); assert.ok(seen[0].agents.builder);
  assert.match(seen[1].model, /haiku/); assert.ok(!seen[1].tools.includes('Bash') && !seen[1].tools.includes('Write'));
  assert.ok(seen.every(o => !o.allowedTools.some(t => ['Bash', 'Write', 'Edit'].includes(t)) && o.permissionMode === 'default'));
});
test('Refuse and Allow reach the tool', async () => {
  for (const ok of [true, false]) {
    let answer; const b = new Brain(settings({ brain: 'opus' }), { query: ({ options }) => (async function* () { answer = await options.canUseTool('mcp__axon__terminal', { command: 'rm x' }, {}); yield says('fine'); yield end; })() });
    b.on('permit', p => { assert.equal(p.detail, 'rm x'); b.permit(p.id, ok); }); await b.ask('go');
    assert.equal(answer.behavior, ok ? 'allow' : 'deny');
  }
});
test('Stop answers at once, denies what was pending, and silences the old run', async () => {
  let answer; const b = new Brain(settings({ brain: 'opus' }), { query: ({ options }) => (async function* () { yield says('half'); answer = await options.canUseTool('Bash', { command: 'x' }, {}); await new Promise(r => setTimeout(r, 150)); yield says('late'); yield end; })() });
  const got = watch(b); b.on('permit', () => b.stop()); const t = Date.now(); await b.ask('go');
  assert.ok(Date.now() - t < 120); assert.equal(b.busy, false); await new Promise(r => setTimeout(r, 250));
  assert.equal(answer.behavior, 'deny'); assert.deepEqual(kinds(got, 'delta'), ['half']); assert.deepEqual(kinds(got, 'done'), [{ stopped: true }]);
});
test('failures become something a person can act on', () => {
  assert.equal(explain('Not logged in · Please run /login').code, 'login'); assert.equal(explain('429 rate limit').code, 'limit'); assert.equal(explain('fetch failed').code, 'net');
});
test('tool calls are described in plain words', () => assert.equal(describe('Write', { file_path: '/a/b.txt' }), 'writes /a/b.txt'));
test('"yes to all" lasts for one task only', async () => {
  const seen = []; const b = new Brain(settings({ brain: 'opus' }), { query: ({ options }) => (async function* () { for (const c of ['a', 'b']) seen.push((await options.canUseTool('Write', { file_path: c }, {})).behavior); yield says('x'); yield end; })() });
  let asked = 0; b.on('permit', p => { asked++; b.permit(p.id, true, true); }); await b.ask('go'); assert.equal(asked, 1); await b.ask('go'); assert.equal(asked, 2); assert.deepEqual(seen, Array(4).fill('allow'));
});
test('alone at night it never waits for an answer', async () => {
  for (const [alone, want] of [['all', 'allow'], ['none', 'deny']]) { let r; const b = new Brain(settings({ brain: 'opus' }), { alone, query: ({ options }) => (async function* () { r = await options.canUseTool('mcp__axon__terminal', { command: 'x' }, {}); yield says('x'); yield end; })() }); b.on('permit', () => assert.fail('asked')); await b.ask('go'); assert.equal(r.behavior, want); }
});
test('the built-in shell is off, so every command goes through a window', async () => {
  let o; const b = new Brain(settings({ brain: 'opus' }), { query: q => { o = q.options; return (async function* () { yield says('x'); yield end; })(); } }); await b.ask('go');
  assert.ok(o.disallowedTools.includes('Bash') && o.disallowedTools.includes('PowerShell') && o.mcpServers.axon); assert.ok(!o.allowedTools.some(t => t.startsWith('mcp__axon')));
});
