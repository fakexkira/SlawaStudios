// What every AXON terminal has in common: a line to the core, raw keys, a clean way out.
import { appendFileSync, writeSync } from 'node:fs';
import { join } from 'node:path';
import { HOME } from '../shared/settings.mjs';
import { execFileSync } from 'node:child_process';
import { BusClient } from '../shared/bus.mjs';
import { os } from '../os/index.mjs';
import { Input } from './input.js';
import { BG, bg, enter, leave } from './screen.js';
const plain = `${bg(BG)}\x1b[2J\x1b[H`;
import { report } from './where.js';

const note = t => { try { appendFileSync(join(HOME, 'axon.log'), `${new Date().toISOString().slice(11, 19)} ${process.argv[2]}: ${t}\n`); } catch { /* no log then */ } };
process.on('uncaughtException', e => { note(e.stack || e); try { writeSync(1, leave); } catch { /* gone */ } process.exit(1); });

export function open(role, { mouse = false, raw = true, full = true, onMsg, onInput = () => {}, onSize = () => {}, onEnd = () => {} }) {
  const [id = '', packed = ''] = process.argv.slice(2), geo = packed ? JSON.parse(Buffer.from(packed, 'base64url')) : { x: 0, y: 0, cols: 80, rows: 24, font: 14 }, out = process.stdout;
  try { os.settle(geo); } catch { /* the window keeps its own size */ }
  if (geo.back) for (const ms of [60, 250, 600]) setTimeout(() => { try { os.refocus(geo.back); } catch { /* it keeps the keyboard */ } }, ms);
  out.write(`\x1b]0;${geo.title || 'axon'}\x07` + (full ? enter : plain)); let done = false;
  const end = () => { if (done) return; done = true; onEnd(); try { process.stdin.setRawMode?.(false); } catch { /* gone */ } try { writeSync(1, leave); } catch { /* gone */ } if (os.closeSelf) try { os.closeSelf(execFileSync('tty', { stdio: ['inherit', 'pipe', 'ignore'] }).toString().trim()); } catch { /* stays open */ } process.exit(0); };
  const bus = new BusClient(role, id); bus.on('msg', m => m.t === 'close' ? end() : onMsg(m)); bus.on('down', () => { note('lost the core'); end(); }); bus.start();
  if (raw && process.stdin.isTTY) {
    process.stdin.setRawMode(true); try { os.rawMouse(); } catch { /* keys only */ } if (mouse) out.write('\x1b[?1002h\x1b[?1006h'); out.write('\x1b[?2004h');
    const input = new Input(e => { if (e.report) return report(e.report); if (e.key === 'ctrl' && e.ch === 'c' && role !== 'control') return end(); onInput(e); }); process.stdin.on('data', d => input.feed(d));
  }
  out.on('resize', () => onSize(out.columns, out.rows)); out.on('error', e => { note('output: ' + e.message); end(); }); for (const s of ['SIGHUP', 'SIGTERM', 'SIGINT']) process.on(s, () => { note(s); end(); });
  return { bus, id, geo, out, end, send: m => bus.send(m) };
}
