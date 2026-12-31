// Linux through X11 (or XWayland).
import koffi from 'koffi';
import { spawn } from 'node:child_process';
import { accessSync, constants } from 'node:fs';
import { homedir } from 'node:os';
import { join } from 'node:path';
import { run } from './run.mjs';
let x, d, root;
try {
  x = koffi.load('libX11.so.6'); const L = 'unsigned long';
  const f = { open: x.func('void* XOpenDisplay(const char*)'), root: x.func(`${L} XDefaultRootWindow(void*)`), err: x.func('void* XSetErrorHandler(void*)'),
    ptr: x.func(`int XQueryPointer(void*, ${L}, _Out_ ${L}*, _Out_ ${L}*, _Out_ int*, _Out_ int*, _Out_ int*, _Out_ int*, _Out_ uint*)`),
    geo: x.func(`int XGetGeometry(void*, ${L}, _Out_ ${L}*, _Out_ int*, _Out_ int*, _Out_ uint*, _Out_ uint*, _Out_ uint*, _Out_ uint*)`),
    foc: x.func(`int XGetInputFocus(void*, _Out_ ${L}*, _Out_ int*)`), setFoc: x.func(`int XSetInputFocus(void*, ${L}, int, ${L})`), sync: x.func('int XSync(void*, int)'),
    tr: x.func(`int XTranslateCoordinates(void*, ${L}, ${L}, int, int, _Out_ int*, _Out_ int*, _Out_ ${L}*)`) };
  koffi.struct('XClassHint', { name: 'char*', cls: 'char*' }); Object.assign(f, { atom: x.func(`${L} XInternAtom(void*, const char*, int)`), free: x.func('int XFree(void*)'), hint: x.func(`int XGetClassHint(void*, ${L}, _Out_ XClassHint*)`),
    prop: x.func(`int XGetWindowProperty(void*, ${L}, ${L}, long, long, int, ${L}, _Out_ ${L}*, _Out_ int*, _Out_ ${L}*, _Out_ ${L}*, _Out_ void**)`) });
  f.err(koffi.register(() => 0, koffi.pointer(koffi.proto('int AxXError(void*, void*)'))));          // a window that closes under us must not end us
  d = f.open(null); if (d) { root = f.root(d); x = f; } else x = null;
} catch { x = null; }
let xss, info; try { if (d) { const s = koffi.load('libXss.so.1'); koffi.struct('XSSInfo', { window: 'unsigned long', state: 'int', kind: 'int', til: 'unsigned long', idle: 'unsigned long', mask: 'unsigned long' }); xss = s.func('int XScreenSaverQueryInfo(void*, unsigned long, _Out_ XSSInfo*)'); } } catch { /* measured by the cursor instead */ }
let last = { x: 0, y: 0 }, at = Date.now();
export function cursor() { if (!x) return last; const a = [0], b = [0], X = [0], Y = [0], i = [0], j = [0], m = [0]; x.ptr(d, root, a, b, X, Y, i, j, m); if (X[0] !== last.x || Y[0] !== last.y) at = Date.now(); return last = { x: X[0], y: Y[0] }; }
export function idle() { if (xss) { info = {}; if (xss(d, root, info)) return info.idle / 1000; } cursor(); return (Date.now() - at) / 1000; }
const geo = w => { const r = [0], X = [0], Y = [0], W = [0], H = [0], b = [0], e = [0]; return x.geo(d, w, r, X, Y, W, H, b, e) ? { w: W[0], h: H[0] } : null; };
export const screen = () => (x && geo(root)) || { w: 1920, h: 1080 };
export function ownWindow() { const w = +process.env.WINDOWID; if (!x || !w) return null; const g = geo(w), X = [0], Y = [0], c = [0]; return g && x.tr(d, w, root, 0, 0, X, Y, c) ? { x: X[0], y: Y[0], ...g } : null; }
// New windows must not take the keyboard away from whoever is typing.
export function focused() { if (!x) return 0; const w = [0], r = [0]; x.foc(d, w, r); return Number(w[0]); }
export function refocus(id) { if (x && id > 1 && focused() !== id) { x.setFoc(d, id, 2, 0); x.sync(d, 0); } }
export async function front() {
  if (!x) return ''; const t = [0], fm = [0], n = [0], left = [0], p = [null], h = {};
  if (x.prop(d, root, x.atom(d, '_NET_ACTIVE_WINDOW', 0), 0, 1, 0, 33, t, fm, n, left, p) || !p[0]) return ''; const id = n[0] ? koffi.decode(p[0], 'unsigned long') : 0; x.free(p[0]);
  return Number(id) && x.hint(d, id, h) ? h.cls || h.name || '' : '';
}
export const settle = () => {}, rawMouse = () => {}, peak = null;
const found = c => (process.env.PATH || '').split(':').some(p => { try { accessSync(join(p, c), constants.X_OK); return true; } catch { return false; } });
// Terminals that can be told their size, font and place come first.
const TERMS = {
  xterm: (t, g) => ['-u8', '-T', t, '-b', '0', '-bw', '0', '-fa', 'DejaVu Sans Mono', '-fs', String(g.font * .75), '-geometry', `${g.cols}x${g.rows}+${g.x}+${g.y}`, '-bg', '#09090a', '-fg', '#b9b9ba', '-xrm', '*allowMouseOps: true', '-e'],
  alacritty: (t, g) => ['-T', t, '-o', `font.size=${g.font * .75}`, '-o', `window.dimensions.columns=${g.cols}`, '-o', `window.dimensions.lines=${g.rows}`, '-o', `window.position.x=${g.x}`, '-o', `window.position.y=${g.y}`, '-e'],
  kitty: (t, g) => ['-T', t, '-o', `font_size=${g.font * .75}`, '-o', 'remember_window_size=no', '-o', `initial_window_width=${g.cols}c`, '-o', `initial_window_height=${g.rows}c`, '--position', `${g.x}x${g.y}`],
  konsole: (t, g) => ['--geometry', `+${g.x}+${g.y}`, '-e'], 'gnome-terminal': (t, g) => [`--geometry=${g.cols}x${g.rows}+${g.x}+${g.y}`, `--zoom=${g.font < 11 ? .6 : 1}`, '--'], 'xfce4-terminal': (t, g) => [`--geometry=${g.cols}x${g.rows}+${g.x}+${g.y}`, '-x'], 'x-terminal-emulator': () => ['-e'],
};
const utf8 = /utf-?8/i.test(process.env.LC_ALL || process.env.LC_CTYPE || process.env.LANG || '');
export function open(argv, { title, ...g }) {
  const t = process.env.AXON_TERMINAL || Object.keys(TERMS).find(found); if (!t) throw new Error('No terminal program found. Install xterm.');
  const p = spawn(t, [...(TERMS[t] || TERMS['x-terminal-emulator'])(title, g), ...argv], { detached: true, stdio: 'ignore', env: utf8 ? process.env : { ...process.env, LC_ALL: 'C.UTF-8' } }); p.on('error', () => {}); p.unref();
}
export const clip = async () => (process.env.WAYLAND_DISPLAY && await run('wl-paste', ['-n'])) || await run('xclip', ['-o', '-selection', 'clipboard']) || await run('xsel', ['-ob']);
export const autostart = { file: () => join(process.env.XDG_CONFIG_HOME || join(homedir(), '.config'), 'autostart', 'axon.desktop'), text: (node, script) => `[Desktop Entry]\nType=Application\nName=AXON\nExec="${node}" "${script}"\n` };
