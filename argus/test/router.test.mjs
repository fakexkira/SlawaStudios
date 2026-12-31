import test from 'node:test'; import assert from 'node:assert/strict';
import { guess, route, parseJudge, deeper } from '../src/brain/router.mjs';
const never = () => assert.fail('the judge should not be asked');

test('small questions go to the small mind without a judge', async () => {
  for (const q of ['What is the capital of Peru?', 'hi', 'Wie spät ist es in Tokio?', 'danke']) assert.equal((await route(q, {}, never)).tier, 'simple', q);
});
test('building something goes to the big mind without a judge', async () => {
  for (const q of ['Build me a website about black holes', 'Create a small game in Python', 'Baue mir eine App für Notizen']) assert.equal((await route(q, {}, never)).tier, 'complex', q);
});
test('the unclear middle asks the judge, and survives without it', async () => {
  const q = 'Rename all the photos in my folder by date please';
  assert.equal((await route(q, {}, async () => 'standard none')).tier, 'standard');
  assert.equal((await route(q, {}, async () => { throw new Error('offline'); })).tier, 'standard');
});
test('a simple answer never drags a specialist along', async () => {
  assert.equal((await route('Tell me in one line how to fix and design code', {}, async () => 'simple builder')).agent, 'none');
});
test('you can lock or name the mind', async () => {
  assert.equal((await route('hi', { brain: 'opus' }, never)).tier, 'complex');
  assert.equal((await route('use haiku to build an app', {}, never)).tier, 'simple');
});
test('follow-ups stay with the mind that was working', () => assert.equal(guess('continue', { lastTier: 'complex' }).tier, 'complex'));
test('handing over climbs only as far as needed', () => {
  assert.equal(deeper('Create a file named one.txt').tier, 'standard');
  assert.equal(deeper('Build a full stack web app').tier, 'complex');
});
test('judge replies are parsed strictly', () => {
  assert.deepEqual(parseJudge('Complex, detective.'), { tier: 'complex', agent: 'detective' });
  assert.deepEqual(parseJudge('simple wizard'), { tier: 'simple', agent: 'none' });
  assert.equal(parseJudge('I would rather chat'), null);
});
