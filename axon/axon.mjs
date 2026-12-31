#!/usr/bin/env node
// Wakes AXON, or brings back its control terminal if it is already awake. Stays until the windows are really there.
import { spawn } from 'node:child_process';
import { mkdirSync, openSync, readFileSync } from 'node:fs';
import { homedir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
const [major, minor] = process.versions.node.split('.').map(Number), dir = dirname(fileURLToPath(import.meta.url)), home = process.env.AXON_HOME || join(homedir(), '.axon'), file = join(home, 'axon.log');
const fail = why => { let log = ''; try { log = readFileSync(file, 'utf8').trim().split('\n').slice(-25).join('\n'); } catch { /* none */ } console.error(`\nAXON could not start: ${why}\n${log && `\n${log}\n\nThe same text is in ${file}`}`); process.exit(1); };
if (major < 22 || (major === 22 && minor < 12)) fail(`it needs Node.js 22.12 or newer, this is ${process.versions.node}. Get it from https://nodejs.org`);
let BusClient; try { ({ BusClient } = await import('./src/shared/bus.mjs')); } catch (e) { fail(e.message); }
let core = null, ended = null; const t0 = Date.now();
// Resolves with: up (windows are there), here (awake, windows on their way), none
const knock = ms => new Promise(done => { const k = new BusClient('knock'); let best = 'none'; const end = r => { clearTimeout(t); k.removeAllListeners(); k.on('down', () => {}); k.stop(); done(r); }, t = setTimeout(() => end(best), ms); k.on('msg', m => { if (m.t === 'here') { best = 'here'; } if (m.t === 'up') end('up'); }); k.on('up', () => k.send({ t: 'open' })); k.on('down', () => end('none')); k.start(); });
let r = await knock(2500);
if (r === 'none') {
  console.log('AXON is waking up.'); mkdirSync(home, { recursive: true, mode: 0o700 }); const log = openSync(file, 'w', 0o600);
  core = spawn(process.execPath, [join(dir, 'src', 'core', 'hub.mjs')], { detached: true, stdio: ['ignore', log, log], windowsHide: true }); core.on('error', e => fail(e.message)); core.on('exit', c => { ended = c ?? 1; }); core.unref();
}
while (r !== 'up') { if (ended !== null) fail(`its core stopped (${ended})`); if (Date.now() - t0 > 45e3) fail('no window opened'); await new Promise(res => setTimeout(res, 400)); r = await knock(6000); }
// The first seconds are when things go wrong, so look once more.
if (core) { await new Promise(res => setTimeout(res, 2500)); if (ended !== null) fail(`its core stopped (${ended})`); }
process.exit(0);
