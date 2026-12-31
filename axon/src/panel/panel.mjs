// The side panel: its own small process. It serves the page to one browser window, keeps that window at Claude's side,
// tells the eye where the cursor is, and gathers what there is to show.
import { spawn } from 'node:child_process';
import http from 'node:http';
import { randomBytes, timingSafeEqual } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync } from 'node:fs';
import { cpus, freemem, totalmem, uptime } from 'node:os';
import { extname, join } from 'node:path';
import { BusClient } from '../shared/bus.mjs';
import { HOME, writePrivate, Settings } from '../shared/settings.mjs';
import { os } from '../os/index.mjs';
import { Watch, forecast, risk, readJson } from './data.mjs';
import { dock } from './dock.mjs';

const WEB = join(import.meta.dirname, 'web'), SRC = join(import.meta.dirname, '..'), key = randomBytes(24).toString('hex'), TITLE = `AXON ${key.slice(0, 6)}`, say = t => console.log(new Date().toISOString().slice(11, 19), 'panel:', t);
process.on('uncaughtException', e => say(e.stack || e)); process.on('unhandledRejection', e => say(e?.stack || e));
const d = await dock(TITLE).catch(e => { say('cannot follow windows: ' + e.message); return null; });
const bus = new BusClient('panel', 'panel'), up = m => bus.send(m), store = new Settings().v;

// ---------- the page, only for the window we opened ----------
const pages = new Set(); let port = 0, seen = false; const last = new Map();
const tell = m => { const s = `data: ${JSON.stringify(m)}\n\n`; for (const r of pages) if (r.writableLength < 2e6) r.write(s); }, keep = m => { last.set(m.t, m); tell(m); };
const TYPES = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css' }, FILES = { '/': [WEB, 'index.html'], '/style.css': [WEB, 'style.css'], ...Object.fromEntries(['app.js', 'eye.js', 'scope.js', 'game.js'].map(f => ['/' + f, [WEB, f]])), ...Object.fromEntries(['field.js', 'mind.js', 'looks.js', 'noise.js'].map(f => ['/eye/' + f, [join(SRC, 'eye'), f]])) };
const look = randomBytes(24).toString('hex'); const alike = (s, k) => { const a = Buffer.from(String(s || '')), b = Buffer.from(k); return a.length === b.length && timingSafeEqual(a, b); };      // a second key that opens nothing but the cursor position
const same = s => { const a = Buffer.from(String(s || '')), b = Buffer.from(key); return a.length === b.length && timingSafeEqual(a, b); };
const server = http.createServer((q, r) => {
  const no = c => { r.writeHead(c); r.end(); }, here = `127.0.0.1:${port}`; if (q.headers.host !== here) return no(403); const u = new URL(q.url, 'http://' + here), cookie = /(?:^|;\s*)axon=([0-9a-f]+)/.exec(q.headers.cookie || '')?.[1];
  if (u.pathname === '/gaze') { if (q.method !== 'GET' || !alike(u.searchParams.get('k'), look)) return no(403); let c = null; try { c = os.cursor(); } catch { /* blind for a moment */ } r.writeHead(200, { 'content-type': 'application/json', 'cache-control': 'no-store' }); return r.end(JSON.stringify({ x: c?.x ?? null, y: c?.y ?? null, win: d?.host || null })); }
  if (!same(u.searchParams.get('k')) && !same(cookie)) return no(403);
  if (q.method === 'POST' && u.pathname === '/do') { if (q.headers.origin !== 'http://' + here || q.headers['content-type'] !== 'application/json') return no(403); let b = ''; q.setEncoding('utf8'); q.on('data', x => { b += x; if (b.length > 2e5) q.destroy(); }); q.on('end', () => { let m; try { m = JSON.parse(b); } catch { return no(400); } no(204); try { act(m); } catch (e) { say(e.stack); } }); return; }
  if (q.method !== 'GET') return no(405);
  if (u.pathname === '/events') { r.writeHead(200, { 'content-type': 'text/event-stream', 'cache-control': 'no-store' }); r.socket.setNoDelay(true); pages.add(r); seen = true; q.on('close', () => { pages.delete(r); setTimeout(gone, 4000); }); for (const m of last.values()) r.write(`data: ${JSON.stringify(m)}\n\n`); up({ t: 'hi' }); return; }
  const f = FILES[u.pathname]; if (!f) return no(404); r.writeHead(200, { 'content-type': TYPES[extname(f[1])] + '; charset=utf-8', 'cache-control': 'no-store', 'x-content-type-options': 'nosniff', 'referrer-policy': 'no-referrer', 'content-security-policy': "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; connect-src 'self'; img-src data:; frame-ancestors 'none'; base-uri 'none'; form-action 'none'", ...(u.pathname === '/' ? { 'set-cookie': `axon=${key}; HttpOnly; SameSite=Strict; Path=/` } : {}) });
  const s = readFileSync(join(...f), 'utf8'); r.end(u.pathname === '/' ? s.replace('{{TITLE}}', TITLE) : s);
});
await new Promise(ok => server.listen(0, '127.0.0.1', ok)); port = server.address().port; try { writePrivate(join(HOME, 'eye.json'), JSON.stringify({ port, key: look })); } catch (e) { say(e.message); }
const gone = () => { if (!pages.size && seen) bye('window closed'); };

// ---------- the window: Edge, which every Windows has, without its usual frame ----------
function browser() {
  const P = process.env, win = [P['ProgramFiles(x86)'], P.ProgramFiles, P.LOCALAPPDATA].filter(Boolean).flatMap(b => [join(b, 'Microsoft', 'Edge', 'Application', 'msedge.exe'), join(b, 'Google', 'Chrome', 'Application', 'chrome.exe'), join(b, 'BraveSoftware', 'Brave-Browser', 'Application', 'brave.exe')]);
  const list = P.AXON_BROWSER ? [P.AXON_BROWSER] : process.platform === 'win32' ? win : process.platform === 'darwin' ? ['Google Chrome', 'Microsoft Edge', 'Brave Browser', 'Chromium'].map(n => `/Applications/${n}.app/Contents/MacOS/${n}`) : ['google-chrome', 'chromium', 'chromium-browser', 'microsoft-edge', 'brave-browser'].map(n => '/usr/bin/' + n); return list.find(existsSync);
}
let child = null; const exe = browser(), scr = (() => { try { return os.screen(); } catch { return { w: 1920, h: 1080 }; } })();
if (!exe) { say('no browser found'); process.exit(3); } mkdirSync(join(HOME, 'panel'), { recursive: true, mode: 0o700 });
child = spawn(exe, [`--app=http://127.0.0.1:${port}/?k=${key}`, `--user-data-dir=${join(HOME, 'panel')}`, '--no-first-run', '--no-default-browser-check', '--disable-extensions', '--disable-sync', '--hide-crash-restore-bubble', '--autoplay-policy=no-user-gesture-required', '--disable-background-timer-throttling', '--disable-renderer-backgrounding', '--disable-features=Translate,msEdgeSidebarV2,msUndersideButton,msImplicitSignin', `--window-size=400,${scr.h - 60}`, `--window-position=${scr.w - 400},0`, ...(process.env.AXON_BROWSER_ARGS || '').split(' ').filter(Boolean)], { stdio: 'ignore' });
child.on('error', e => { say(e.message); process.exit(3); }); setTimeout(() => { if (!seen) { say('the window never came'); bye('no window'); } }, 45e3).unref();
let ending = false; function bye(why) { if (ending) return; ending = true; say('closing, ' + why); tell({ t: 'close' }); setTimeout(() => { try { child.kill(); } catch { /* gone already */ } process.exit(0); }, 250); }
for (const s of ['SIGTERM', 'SIGINT', 'SIGHUP']) process.on(s, () => bye(s)); process.on('disconnect', () => bye('core left'));

// ---------- the cursor, as often as it moves, and the place beside Claude ----------
let folded = false, cur = '', rect = '', how = '', n = 0; try { os.boost?.(); } catch { /* ordinary speed then */ }
setInterval(() => {
  if (!pages.size) return; n++; try { const c = os.cursor(), k = c.x + ',' + c.y; if (k !== cur) { cur = k; keep({ t: 'c', x: c.x, y: c.y }); } } catch { /* blind for a moment */ }
  if (d && n % 2 === 0) try { const s = d.tick(folded); if (s.how !== how) { how = s.how; keep({ t: 'dock', how }); say('stands ' + how); } const r = d.rect, k = r && [r.x, r.y, r.w, r.h].join(); if (r && k !== rect) { rect = k; keep({ t: 'rect', ...r }); } } catch (e) { if (n % 2000 === 0) say(e.message); }
}, 8);
if (d) setInterval(() => { try { d.find(); } catch (e) { say(e.message); } }, 400);

// ---------- what there is to show ----------
const watch = new Watch([store.workspace, HOME]), told = new Map(); let asked = [];
function explain(id, name, what) {                                                          // a second opinion from Claude's smallest mind, once per command
  const k = name + '\n' + what, had = told.get(k); if (had && (had.more || had.tried)) return had; const r = had || { ...risk(name, what), id }; told.set(k, r); if (!bus.up) return r; r.tried = true; if (told.size > 200) told.delete(told.keys().next().value);
  asked = asked.filter(t => Date.now() - t < 36e5); if (what && asked.length < 60 && !/^(Edit|Write|MultiEdit|NotebookEdit|WebFetch)$/.test(name)) { asked.push(Date.now()); r.asking = true; up({ t: 'explain', id: k, text: `Tool: ${name}\n${what}` }); } return r;
}
let liveWas = ''; function live() { const l = watch.look().map(s => s.view()); for (const s of l) for (const p of s.pending) p.why = explain(p.id, p.name, p.what); const s = JSON.stringify(l); if (s !== liveWas) { liveWas = s; keep({ t: 'live', sessions: l }); } } setInterval(live, 1000); live();
let before = cpus(); setInterval(() => { const now = cpus(), load = now.map((c, i) => { const a = c.times, b = before[i]?.times || a, sum = t => t.user + t.nice + t.sys + t.idle + t.irq, all = sum(a) - sum(b); return all > 0 ? +(1 - (a.idle - b.idle) / all).toFixed(3) : 0; }); before = now; keep({ t: 'sys', load, mem: 1 - freemem() / totalmem(), gb: totalmem() / 2 ** 30, up: uptime() }); }, 700);

// ---------- plan limits: asked for like /usage does, which costs no tokens ----------
const LIM = join(HOME, 'limits.json'), hist = readJson(LIM, {}), SPAN = { five_hour: 5 * 36e5, seven_day: 7 * 864e5 }; let sdk = null;
async function limits() {
  let q; try {
    if (process.env.AXON_FAKE_LIMITS) return show(JSON.parse(process.env.AXON_FAKE_LIMITS));
    sdk ??= await import('@anthropic-ai/claude-agent-sdk'); let stop; const end = new Promise(r => { stop = r; }); async function* none() { await end; }
    q = sdk.query({ prompt: none(), options: { tools: [], settingSources: [], strictMcpConfig: true, persistSession: false, cwd: HOME } }); (async () => { try { for await (const _ of q); } catch { /* closed */ } })();
    const u = await Promise.race([q.usage_EXPERIMENTAL_MAY_CHANGE_DO_NOT_RELY_ON_THIS_API_YET({ skipBehaviors: true }), new Promise((_, no) => setTimeout(() => no(new Error('no answer')), 30e3))]); stop(); show(u.rate_limits_available ? u.rate_limits : null);
  } catch (e) { say('limits: ' + e.message); show(null); } finally { try { q?.close(); } catch { /* fine */ } }
}
function show(l) {
  const now = Date.now(), out = []; for (const k of Object.keys(SPAN)) { const w = l?.[k], v = w?.utilization_precise ?? w?.utilization; if (v == null) continue; const reset = w.resets_at ? Date.parse(w.resets_at) : 0, h = hist[k] = (hist[k] || []).filter(s => now - s[0] < SPAN[k] && (!reset || s[0] > reset - SPAN[k])); out.push({ k, percent: v, reset, ...forecast(h, v, reset, SPAN[k], now) }); h.push([now, v]); if (h.length > 600) h.splice(0, h.length - 600); }
  try { if (out.length) writePrivate(LIM, JSON.stringify(hist)); } catch { /* next time */ } keep({ t: 'limits', list: out, at: now });
}
setTimeout(limits, 2500); setInterval(limits, 4 * 6e4);

// ---------- tasks and ready-made prompts ----------
const TASKS = join(HOME, 'tasks.json'), PROMPTS = join(HOME, 'prompts.json'); let tasks = readJson(TASKS, []).map(t => t.state === 'doing' ? { ...t, state: 'open' } : t), prompts = readJson(PROMPTS, ['Explain what you just did in plain words', 'Find what is still broken and fix it', 'Test it properly, then tell me what you tested', 'Make it look more professional', 'What should I do next?']), chain = false, doing = null, busy = false;
const save = () => { try { writePrivate(TASKS, JSON.stringify(tasks)); writePrivate(PROMPTS, JSON.stringify(prompts)); } catch (e) { say(e.message); } keep({ t: 'lists', tasks, prompts, chain }); }; save();
const start = t => { if (!t || doing || busy) return; doing = t; t.state = 'doing'; busy = true; up({ t: 'line', text: t.text }); save(); }, next = () => { if (chain) { const t = tasks.find(t => t.state === 'open'); if (t) start(t); else { chain = false; save(); } } };
let ids = Date.now(); const text = (s, n = 4000) => String(s ?? '').trim().slice(0, n);
function act(m) {
  switch (m.t) {
    case 'task-add': if (text(m.text)) tasks.push({ id: ++ids, text: text(m.text), state: 'open' }); tasks = tasks.slice(-200); return save();
    case 'task-drop': tasks = tasks.filter(t => t.id !== m.id || t === doing); return save(); case 'task-done': { const t = tasks.find(t => t.id === m.id); if (t && t !== doing) t.state = t.state === 'done' ? 'open' : 'done'; return save(); }
    case 'task-run': return start(tasks.find(t => t.id === m.id)); case 'task-all': chain = !!m.on; save(); return next();
    case 'prompt-add': if (text(m.text)) prompts = [...prompts.filter(p => p !== text(m.text)), text(m.text)].slice(-40); return save(); case 'prompt-drop': prompts = prompts.filter(p => p !== m.text); return save();
    case 'fold': folded = !!m.on; return; case 'room': return void d?.room(); case 'limits': return void limits();
    case 'line': case 'cmd': case 'talk': case 'stop': case 'card': case 'poke': case 'gaze': case 'level': case 'quiet': if (m.t === 'stop') { chain = false; save(); } return void up(m);
  }
}
bus.on('msg', m => {
  if (m.t === 'close') return bye('asked to'); if (m.t === 'explained') { const r = told.get(m.id); if (r) { r.asking = false; if (m.text) { r.more = m.text; r.level = Math.max(r.level, m.level); } live(); if (card) judge(); } return; }
  if (m.t === 'turn') { if (doing) { doing.state = m.ok ? 'done' : 'failed'; doing = null; if (!m.ok) chain = false; save(); } busy = false; return void setTimeout(next, 1200); }
  if (m.t === 'status') { busy = m.busy; if (!busy) setTimeout(next, 1500); } if (m.t === 'card') { card = m.card; return judge(); }
  if (/^(status|history|tone)$/.test(m.t)) { if (m.t === 'history') last.delete('log'); keep(m); } else tell(m);
});
let card = null; const judge = () => { if (card?.permit) card.why = explain(card.id, card.tool === 'mcp__axon__terminal' ? 'Bash' : card.tool || 'Bash', text(card.detail)); keep({ t: 'card', card }); };
bus.on('down', () => bye('core left')); bus.start(); say(`port ${port}, ${exe}`);
