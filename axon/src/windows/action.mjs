// One action, one window. Commands really run in here; reading and writing is shown as it happens.
import { spawn, execFile, execFileSync } from 'node:child_process';
import { C, safe, wrap, cut } from '../tty/text.js';
import { open } from '../tty/window.js';

let child = null, kind = 'running', closing = 0; const MARK = { reading: C.bright, writing: C.ember, running: C.ember };
const w = open('action', { raw: false, full: false, onEnd: () => kill(), onMsg(m) {
  if (m.t === 'show') { kind = m.kind || kind; head(m.head, MARK[kind]); if (m.del) type(m.del, C.blood, '- '); if (m.add) type(m.add, C.ember, '+ '); if (m.text) type(m.text, C.mid); }
  if (m.t === 'progress') { const n = Math.max(10, (w.out.columns || 80) - 12), k = Math.round(m.p * n); w.out.write(`\r ${C.ember}${'#'.repeat(k)}${C.dim}${'.'.repeat(n - k)} ${C.bright}${String(Math.round(m.p * 100)).padStart(3)}%`); }
  if (m.t === 'result') { if (m.text) type(m.text, m.error ? C.blood : C.mid); tail.push([m.error ? C.blood : C.dim, m.error ? '-- failed' : '-- done']); finish(!m.error); }
  if (m.t === 'exec') exec(m); if (m.t === 'kill') kill();
} });
const say = (c, s) => w.out.write(c + s + '\n'); const tail = []; let ok = null;
function head(s, c = C.ember) { say(c, ''); for (const l of wrap(safe(s), (w.out.columns || 80) - 4)) say(c, ' ' + l); say(C.dim, ' ' + '-'.repeat(Math.max(4, (w.out.columns || 80) - 3))); }
function type(s, c, mark = '') { const l = safe(s).split('\n'), max = 400; for (const x of l.slice(0, max)) tail.push([c, mark + x]); if (l.length > max) tail.push([C.dim, `... ${l.length - max} more lines`]); }
function finish(good) { ok = good; }
setInterval(() => {
  const n = Math.max(1, Math.ceil(tail.length / 18)); for (const [c, s] of tail.splice(0, n)) say(c, ' ' + cut(s, (w.out.columns || 80) - 3));
  if (ok !== null && !tail.length && !child) { closing ||= Date.now(); if (Date.now() - closing > (ok ? 4200 : 60e3)) w.end(); }                  // failures stay long enough to be read
}, 40);

function exec({ command, description, cwd, background }) {
  const plain = Array.isArray(command); head(plain ? description : command); if (!plain && description) say(C.dim, ' ' + safe(description) + '\n'); w.out.write(C.text);
  const ps = `[Console]::OutputEncoding=[Text.Encoding]::UTF8; $ProgressPreference='SilentlyContinue'\n${command}\nif($?){exit 0}elseif($LASTEXITCODE){exit $LASTEXITCODE}else{exit 1}`;
  const [f, a] = plain ? [command[0], command.slice(1)] : process.platform === 'win32' ? ['powershell.exe', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-OutputFormat', 'Text', '-EncodedCommand', Buffer.from(ps, 'utf16le').toString('base64')]] : ['/bin/sh', ['-c', command]];
  child = spawn(f, a, { cwd, stdio: plain ? 'inherit' : ['inherit', 'pipe', 'pipe'], windowsHide: false }); const t = Date.now();
  for (const s of [child.stdout, child.stderr]) { s?.setEncoding('utf8'); s?.on('data', d => { w.out.write(process.platform === 'win32' ? d : d.replace(/(?<!\r)\n/g, '\r\n')); w.send({ t: 'out', s: d }); }); }
  child.on('error', e => over(127, e.message)); child.on('close', (c, sig) => over(c ?? 1, sig ? 'stopped' : ''));
  function over(code, why) { if (!child) return; child = null; say(code ? C.blood : C.dim, `\n -- ${why || `exit ${code}`}, ${((Date.now() - t) / 1000).toFixed(1)} s`); w.send({ t: 'exit', code }); finish(!code); }
}
function kill() {
  const c = child; if (!c?.pid) return; if (process.platform === 'win32') return void execFile('taskkill', ['/pid', String(c.pid), '/t', '/f'], { windowsHide: true }, () => {});
  let kids = new Map(); try { for (const l of execFileSync('ps', ['-A', '-o', 'pid=,ppid=']).toString().trim().split('\n')) { const [p, q] = l.trim().split(/\s+/).map(Number); kids.set(q, [...(kids.get(q) || []), p]); } } catch { kids = new Map(); }
  const all = [c.pid]; for (let i = 0; i < all.length; i++) all.push(...(kids.get(all[i]) || [])); for (const p of all.reverse()) try { process.kill(p, 'SIGTERM'); } catch { /* gone */ }
}
