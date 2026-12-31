// Program 1: the eye. Owns the window, the senses, the brain and the voice.
import { app, BrowserWindow, Menu, Tray, globalShortcut, ipcMain, nativeImage, powerMonitor, screen, desktopCapturer, session } from 'electron';
import { spawn } from 'node:child_process';
import { join } from 'node:path';
import { mkdirSync } from 'node:fs';
import { Settings, HOME } from '../shared/settings.mjs';
import { BusServer } from '../shared/bus.mjs';
import { Brain, claudeBinary } from '../brain/brain.mjs';
import { mutter, appKind } from '../brain/persona.mjs';
import { Voice, speakable } from '../voice/voice.mjs';
import { PALETTES, FORMS, RENDERS, EFFECTS } from './looks.js';
import { watchFront } from './front.mjs';

const HERE = import.meta.dirname, RATIO = 2 / 3, FOOT = 64;
const nosandbox = process.argv.includes('--no-sandbox');
app.setName('ARGUS'); mkdirSync(HOME, { recursive: true, mode: 0o700 }); app.setPath('userData', join(HOME, 'eye'));
app.commandLine.appendSwitch('autoplay-policy', 'no-user-gesture-required');
app.commandLine.appendSwitch('disable-renderer-backgrounding');
if (!app.requestSingleInstanceLock()) app.exit();

const settings = new Settings(), bus = new BusServer(), brain = new Brain(settings), voice = new Voice();
let win, tray, state = 'idle', installing = null, front = '', frontSince = Date.now(), stopFront = null, lastMutter = 0, mutedLong = '', wasIdle = 0, linkUp = false, permits = [];
const log = [];                                             // recent conversation, so the link can be closed and reopened
const eye = (k, v) => win && !win.isDestroyed() && win.webContents.send('eye', k, v);
const S = () => settings.v;

app.on('second-instance', () => { win?.showInactive(); openLink(); });
app.on('window-all-closed', () => {});
app.whenReady().then(start);

async function start() {
  session.defaultSession.setPermissionRequestHandler((_w, _p, cb) => cb(false));
  await bus.listen();
  const { workArea: a } = screen.getPrimaryDisplay(), w = S().width, h = Math.round(w * RATIO) + FOOT;
  let x = S().x ?? a.x + a.width - w - 24, y = S().y ?? a.y + a.height - h - 12;
  const d = screen.getDisplayMatching({ x, y, width: w, height: h }).workArea;       // a monitor may have been unplugged
  x = Math.min(Math.max(x, d.x - w / 2), d.x + d.width - w / 2); y = Math.min(Math.max(y, d.y - 40), d.y + d.height - h / 2);
  win = new BrowserWindow({ x: Math.round(x), y: Math.round(y), width: w, height: h, transparent: true, frame: false, resizable: false, maximizable: false, fullscreenable: false, hasShadow: false, skipTaskbar: true, focusable: false, alwaysOnTop: true, show: false, title: 'ARGUS',
    webPreferences: { preload: join(HERE, 'preload.cjs'), sandbox: true, contextIsolation: true, backgroundThrottling: false } });
  win.setAlwaysOnTop(true, 'screen-saver'); win.setVisibleOnAllWorkspaces(true, { visibleOnFullScreen: true });
  win.webContents.on('will-navigate', e => e.preventDefault()); win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  win.once('ready-to-show', () => win.showInactive());
  win.loadFile(join(HERE, 'eye.html'));
  makeTray(); senses();
  globalShortcut.register('CommandOrControl+Shift+Space', () => { if (linkUp) bus.send({ t: 'talk' }); else openLink(); });
  globalShortcut.register('CommandOrControl+Shift+E', toggle);
  awareness(); if (!process.argv.includes('--alone')) openLink();
}
app.on('will-quit', () => { globalShortcut.unregisterAll(); brain.stop(); voice.close(); stopFront?.(); bus.close(); });

// ---------- body ----------
let grab = null, drag = false, over = false;
const lookOf = ({ palette, form, render, density, backing }) => ({ palette, form, render, density, backing });
function set(patch) {
  const before = { ...S() }; settings.set(patch); const v = S();
  eye('look', lookOf(v)); if (v.width !== before.width) resize();
  if (v.awareness !== before.awareness) awareness();
  if (before.voice && !v.voice) eye('hush');
  if ('palette' in patch || 'render' in patch) eye('effect', 'glitch');
  share();
}
function resize() { const b = win.getBounds(), w = Math.round(S().width), h = Math.round(w * RATIO) + FOOT; win.setBounds({ x: Math.round(b.x + (b.width - w) / 2), y: Math.round(b.y + (b.height - h) / 2), width: w, height: h }); }
function toggle() { win.isVisible() ? win.hide() : win.showInactive(); }

ipcMain.on('eye', (e, k, v) => {
  if (e.sender !== win?.webContents) return;
  if (k === 'ready') { eye('look', lookOf(S())); eye('state', state); setTimeout(() => say('wake', {}, true), 1200); }
  if (k === 'grab') { const c = screen.getCursorScreenPoint(), b = win.getBounds(); grab = [c.x - b.x, c.y - b.y, b.width, b.height]; }
  if (k === 'drag') drag = true;
  if (k === 'drop') { if (drag) { const b = win.getBounds(); settings.set({ x: b.x, y: b.y }); } grab = null; drag = false; }
  if (k === 'poke') say('poke', {}, Math.random() < .6);
  if (k === 'link') openLink();
  if (k === 'menu') menu().popup({ window: win });
  if (k === 'size') { set({ width: Math.min(1400, Math.max(200, Math.round(S().width * (v > 0 ? 1.06 : 1 / 1.06)))) }); }
  if (k === 'woke') { const min = Math.round(wasIdle / 60); say('back', { min }, true); }
});

// ---------- senses: cursor position, idle time, front app ----------
function senses() {
  let px = 0, py = 0, still = 0, rage = 0, dir = 0, typed = 0, tick = 0, idle = 0, beat = 0; screen.getCursorScreenPoint();
  setInterval(() => {
    if (win.isDestroyed()) return;
    const c = screen.getCursorScreenPoint(), b = win.getBounds(), moved = Math.hypot(c.x - px, c.y - py), dx = Math.sign(c.x - px);
    if (drag && grab) win.setBounds({ x: c.x - grab[0], y: c.y - grab[1], width: grab[2], height: grab[3] });
    if (!win.isVisible()) return;
    still = moved < 1 ? still + 1 : 0;
    if (moved > 60 && dx && dx !== dir) { rage += 1; dir = dx; } rage = Math.max(0, rage - .035);
    if (rage > 7) { rage = 0; eye('mood', { mood: 'annoyed', secs: 6 }); say('rage'); }
    if (++tick % 8 === 0) { idle = powerMonitor.getSystemIdleTime(); if (idle > 60) wasIdle = idle; }
    // Input without cursor movement means keys. That is all it knows: that you type, never what.
    const typing = still > 40 && idle < 1; typed = typing ? typed + 1 : Math.max(0, typed - .5);
    if (typed > 1500) { typed = 0; say('typing'); }
    const eh = b.width * RATIO, cx = c.x - (b.x + b.width / 2), cy = c.y - (b.y + eh / 2);
    const near = (cx / (b.width * .47)) ** 2 + (cy / (eh * .46)) ** 2 < 1;
    if ((near || !!grab) !== over) { over = near || !!grab; win.setIgnoreMouseEvents(!over); }             // clicks pass through everything but the eye
    if (moved > 0 || tick % 6 === 0) eye('sense', { cx, cy, idle, near, typing });
    px = c.x; py = c.y;
    if (++beat > 60 * 60) { beat = 0; const h = new Date().getHours(); if (h < 5 && idle < 60 && Math.random() < .12) say('late', { time: new Date().toTimeString().slice(0, 5) }); 
      const min = Math.round((Date.now() - frontSince) / 60000); if (front && min >= 50 && mutedLong !== front && idle < 60) { mutedLong = front; say('long', { min, app: front }); } }
  }, 16);
  win.setIgnoreMouseEvents(true);
}
function awareness() {
  stopFront?.(); stopFront = null; front = '';
  if (S().awareness) stopFront = watchFront(n => { if (!n || n === front) return; front = n; frontSince = Date.now(); mutedLong = ''; if (Math.random() < .3) say(appKind(n), { app: n }); });
}
function say(kind, vars = {}, force = false) {
  const gap = { silent: Infinity, rare: 9 * 60e3, often: 75e3 }[S().chatter], now = Date.now();
  if (S().chatter === 'silent' || (!force && (now - lastMutter < gap || state !== 'idle'))) return;
  if (force && now - lastMutter < 2500) return;
  lastMutter = now; whisper(mutter(kind, vars));
}

// ---------- mouth ----------
let mouthful = 0;
async function whisper(text, spoken = text) {
  const mine = ++mouthful;
  if (!S().voice || !voice.ready || !spoken) return void eye('say', text);
  try { for await (const a of voice.say(spoken)) { if (mine !== mouthful || !S().voice) return; eye('audio', a); } } catch { eye('say', text); }
}

// ---------- brain ----------
const set_ = s => { state = s; eye('state', s); bus.send({ t: 'busy', busy: brain.busy || looking, state: s }); };
const note = m => { log.push(m); if (log.length > 80) log.shift(); bus.send({ t: 'log', m }); };
brain.on('route', r => { partial = ''; note({ k: 'route', label: r.label, why: r.why, agent: r.agent }); if (r.tier === 'complex') { eye('mood', { mood: 'hungry', secs: 12 }); eye('say', mutter('deep')); } });
brain.on('delta', text => { partial += text; bus.send({ t: 'delta', text }); });
brain.on('step', s => note({ k: 'step', ...s }));
brain.on('eye', a => { const p = {}; for (const k of ['form', 'palette', 'render']) if (a[k]) p[k] = a[k]; if (Object.keys(p).length) set(p); if (a.mood) eye('mood', { mood: a.mood, secs: 40 }); if (a.effect) eye('effect', a.effect); });
brain.on('remind', ({ minutes, text }) => setTimeout(() => { win.showInactive(); eye('effect', 'stare'); eye('mood', { mood: 'curious', secs: 12 }); note({ k: 'argus', text, label: 'reminder' }); whisper(text); }, minutes * 60e3));
brain.on('permit', p => { permits.push(p); set_('asking'); bus.send({ t: 'permit', p }); eye('say', mutter('permit')); if (!linkUp) openLink(); });
brain.on('permit-gone', id => { permits = permits.filter(p => p.id !== id); bus.send({ t: 'permit-gone', id }); if (!permits.length && brain.busy) set_('thinking'); });
brain.on('done', d => { if (d.stopped) { if (partial) note({ k: 'argus', text: partial, label: 'cut off' }); partial = ''; note({ k: 'info', text: 'Stopped.' }); return whisper(mutter('stop')); } note({ k: 'argus', text: d.text, label: d.label, ms: d.ms }); const s = speakable(d.text); whisper(s, s); });
brain.on('fail', f => { note({ k: 'fail', ...f }); eye('effect', 'glitch'); eye('mood', { mood: 'annoyed', secs: 8 }); eye('say', mutter('fail')); });
brain.on('idle', () => set_('idle'));

async function look() {                                       // one picture of the screen you are on, only when you ask
  const disp = screen.getDisplayNearestPoint(screen.getCursorScreenPoint()), k = Math.min(1, 1568 / Math.max(disp.size.width, disp.size.height));
  const shots = await desktopCapturer.getSources({ types: ['screen'], thumbnailSize: { width: Math.round(disp.size.width * k), height: Math.round(disp.size.height * k) } });
  const shot = shots.find(s => s.display_id === String(disp.id)) || shots[0];
  if (!shot || shot.thumbnail.isEmpty()) throw new Error('blind');
  eye('effect', 'dilate'); return { media_type: 'image/jpeg', data: shot.thumbnail.toJPEG(82).toString('base64') };
}
let looking = false, partial = '';
async function ask({ text, see }) {
  text = String(text || '').trim().slice(0, 100000); if (!text) return; if (brain.busy || looking) return bus.send({ t: 'toast', text: 'I am still busy with the last thing.' });
  eye('hush'); mouthful++; note({ k: 'you', text, see: !!see });
  let images = [];
  if (see) try { looking = true; set_('thinking'); images = [await look()]; } catch { set_('idle'); return note({ k: 'fail', code: 'other', message: 'I could not see your screen. On a Mac, allow screen recording for ARGUS in System Settings.' }); } finally { looking = false; }
  const p = brain.ask(text, { images, app: front }); set_('thinking'); await p;
}

// ---------- the link ----------
const share = () => bus.send(status());
const status = () => ({ t: 'status', settings: S(), voiceReady: voice.ready, voiceMb: voice.missingMb, installing, busy: brain.busy || looking, state });
bus.on('join', send => { linkUp = true; send(status()); send({ t: 'history', log }); for (const p of permits) send({ t: 'permit', p }); });
setInterval(() => { linkUp = bus.peers.size > 0; }, 500);
const MSG = {
  ask, stop: () => { brain.stop(); eye('hush'); mouthful++; }, set: m => set(m.patch), effect: m => EFFECTS.includes(m.name) && eye('effect', m.name),
  new: () => { brain.reset(); log.length = 0; bus.send({ t: 'history', log }); eye('effect', 'blink'); },
  permit: m => brain.permit(m.id, m.ok === true, m.always === true),
  mic: m => { if (m.on) { eye('hush'); mouthful++; } if (!brain.busy) set_(m.on ? 'listening' : 'idle'); }, level: m => eye('level', Math.min(1, Math.max(0, +m.v || 0))),
  heard: async m => { try { const text = await voice.hear(String(m.pcm)); bus.send({ t: 'transcript', text, see: !!m.see }); } catch (e) { bus.send({ t: 'toast', text: 'My ear failed: ' + e.message }); } },
  install: async () => { if (installing !== null) return; installing = 0; share(); let sent = 0;
    try { await voice.install(p => { installing = p; if (Date.now() - sent > 200) { sent = Date.now(); share(); } }); installing = null; set({ voice: true }); whisper('Now I have a voice. You gave it to me.'); }
    catch (e) { installing = null; share(); bus.send({ t: 'toast', text: 'Voice pack: ' + e.message }); } },
  login: () => { const p = spawn(claudeBinary(), ['auth', 'login'], { stdio: 'ignore', windowsHide: true }); bus.send({ t: 'toast', text: 'Your browser is opening. Sign in there, then come back.' });
    p.on('error', () => bus.send({ t: 'toast', text: 'I could not start the sign-in. Run "claude auth login" in a terminal.' })); p.on('exit', c => bus.send({ t: 'toast', text: c === 0 ? 'Connected. Now we can talk.' : 'The sign-in did not finish.' })); },
};
bus.on('msg', m => { if (Object.hasOwn(MSG, m.t)) Promise.resolve(MSG[m.t](m)).catch(e => bus.send({ t: 'toast', text: e.message })); });
function openLink() {
  if (linkUp) return bus.send({ t: 'focus' });
  const p = spawn(process.execPath, [join(HERE, '..', 'link', 'main.mjs'), ...(nosandbox ? ['--no-sandbox'] : [])], { stdio: 'ignore', detached: true }); p.on('error', () => {}); p.unref();
}

// ---------- menus ----------
const pick = (key, list) => list.map(v => ({ label: v, type: 'radio', checked: S()[key] === v, click: () => set({ [key]: v }) }));
const menu = () => Menu.buildFromTemplate([
  { label: 'Speak to ARGUS', accelerator: 'CommandOrControl+Shift+Space', click: openLink }, { type: 'separator' },
  { label: 'Form', submenu: pick('form', FORMS) }, { label: 'Tone', submenu: pick('palette', Object.keys(PALETTES)) }, { label: 'Drawn as', submenu: pick('render', RENDERS) },
  { label: 'Make it…', submenu: EFFECTS.map(e => ({ label: e, click: () => eye('effect', e) })) }, { label: 'Mutters', submenu: pick('chatter', ['silent', 'rare', 'often']) },
  { label: 'Black void behind it', type: 'checkbox', checked: S().backing, click: i => set({ backing: i.checked }) }, { type: 'separator' },
  { label: win.isVisible() ? 'Close the eye (hide)' : 'Open the eye', accelerator: 'CommandOrControl+Shift+E', click: toggle }, { label: 'Quit', click: () => { bus.send({ t: 'bye' }); setTimeout(() => app.quit(), 150); } },
]);
function makeTray() {
  const n = 32, px = Buffer.alloc(n * n * 4);                 // drawn here so there is no icon file to lose
  for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) { const u = (x - 15.5) / 15.5, v = (y - 15.5) / 15.5, r = Math.hypot(u, v), lid = .62 * (1 - u * u), i = (y * n + x) * 4;
    const c = Math.abs(v) > lid ? null : r < .22 ? [0, 0, 0] : r < .50 ? [10, 33, 255] : [133, 204, 255]; if (c) { px[i] = c[0]; px[i + 1] = c[1]; px[i + 2] = c[2]; px[i + 3] = 255; } }
  try { tray = new Tray(nativeImage.createFromBitmap(px, { width: n, height: n, scaleFactor: 2 })); tray.setToolTip('ARGUS is watching'); tray.on('click', openLink); tray.on('right-click', () => tray.popUpContextMenu(menu())); if (process.platform === 'linux') tray.setContextMenu(menu()); } catch { /* no tray here */ }
}
