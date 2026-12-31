// Program 2: the link. A separate process that only talks to the eye over the nerve.
import { app, BrowserWindow, dialog, ipcMain, session, shell } from 'electron';
import { join } from 'node:path';
import { HOME } from '../shared/settings.mjs';
import { BusClient } from '../shared/bus.mjs';
app.setName('ARGUS Link'); app.setPath('userData', join(HOME, 'link'));
if (!app.requestSingleInstanceLock()) app.exit();
let win; const bus = new BusClient();
const ui = m => win && !win.isDestroyed() && win.webContents.send('link', m);
const show = () => { if (!win) return; if (win.isMinimized()) win.restore(); win.show(); win.focus(); };
app.on('second-instance', show);
app.on('window-all-closed', () => { bus.stop(); app.quit(); });
app.whenReady().then(() => {
  const mic = (w, p, details) => w === win?.webContents && p === 'media' && (details?.mediaTypes ? !details.mediaTypes.includes('video') : details?.mediaType !== 'video');
  session.defaultSession.setPermissionRequestHandler((w, p, cb, d) => cb(mic(w, p, d)));
  session.defaultSession.setPermissionCheckHandler((w, p, _o, d) => mic(w, p, d));
  win = new BrowserWindow({ width: 460, height: 760, minWidth: 360, minHeight: 480, backgroundColor: '#070303', autoHideMenuBar: true, title: 'ARGUS Link',
    webPreferences: { preload: join(import.meta.dirname, 'preload.cjs'), sandbox: true, contextIsolation: true } });
  win.setMenu(null);
  win.webContents.on('will-navigate', e => e.preventDefault());
  win.webContents.setWindowOpenHandler(({ url }) => { if (/^https?:\/\//i.test(url)) shell.openExternal(url); return { action: 'deny' }; });
  win.loadFile(join(import.meta.dirname, 'link.html'));
});
bus.on('up', () => ui({ t: 'up' })); bus.on('down', () => ui({ t: 'down' }));
bus.on('msg', m => { if (m.t === 'bye') return app.quit(); if (m.t === 'focus' || m.t === 'talk' || m.t === 'permit') show(); ui(m); });
ipcMain.on('link', async (e, m) => {
  if (e.sender !== win?.webContents) return;
  if (m.t === 'ready') return bus.start();
  if (m.t === 'folder') { const r = await dialog.showOpenDialog(win, { properties: ['openDirectory', 'createDirectory'], title: 'Where may ARGUS work?' }); if (!r.canceled) bus.send({ t: 'set', patch: { workspace: r.filePaths[0] } }); return; }
  if (!bus.send(m)) ui({ t: 'down' });
});
