// macOS through CoreGraphics and Terminal.app.
import koffi from 'koffi';
import { spawn } from 'node:child_process';
import { homedir } from 'node:os';
import { join } from 'node:path';
import { run, q } from './run.mjs';
const c = koffi.load('/System/Library/Frameworks/ApplicationServices.framework/ApplicationServices'), P = koffi.struct('CGPoint', { x: 'double', y: 'double' });
koffi.struct('CGRect', { o: P, w: 'double', h: 'double' });
const f = { ev: c.func('void* CGEventCreate(void*)'), at: c.func('CGPoint CGEventGetLocation(void*)'), free: koffi.load('/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation').func('void CFRelease(void*)'), idle: c.func('double CGEventSourceSecondsSinceLastEventType(int, uint32)'), main: c.func('uint32 CGMainDisplayID()'), box: c.func('CGRect CGDisplayBounds(uint32)') };
export function cursor() { const e = f.ev(null); if (!e) return { x: 0, y: 0 }; const p = f.at(e); f.free(e); return { x: p.x, y: p.y }; }
export const idle = () => f.idle(0, 0xffffffff), screen = () => { const b = f.box(f.main()); return { w: b.w, h: b.h }; };
export const ownWindow = () => null;                                     // asked from the terminal itself, see tty/where.js
export async function front() { const id = (await run('lsappinfo', ['front'])).trim(); return id ? (await run('lsappinfo', ['info', '-only', 'name', id])).match(/="(.*)"/)?.[1] || '' : ''; }
export const focused = () => 0, refocus = () => {};
export const settle = () => {}, rawMouse = () => {}, peak = null, clip = () => run('pbpaste', []);
export function open(argv, { title, x, y, cols, rows, font }) {
  const esc = s => s.replace(/\\/g, '\\\\').replace(/"/g, '\\"');
  const s = `tell application "Terminal"\nset was to 0\ntry\nset was to id of front window\nend try\nset t to do script "exec ${esc(argv.map(q).join(' '))}"\nset font size of t to ${Math.round(font)}\nset number of columns of t to ${cols}\nset number of rows of t to ${rows}\nset custom title of t to "${esc(title)}"\nset position of (first window whose tabs contains t) to {${Math.round(x)}, ${Math.round(y)}}${title === 'axon control' ? '' : '\ntry\nif was is not 0 then set index of window id was to 1\nend try'}\nend tell`;
  spawn('osascript', ['-e', s], { detached: true, stdio: 'ignore' }).on('error', () => {}).unref();
}
export const closeSelf = tty => spawn('osascript', ['-e', `delay 0.4\ntell application "Terminal" to close (every window whose tty of tab 1 is "${tty}") saving no`], { detached: true, stdio: 'ignore' }).unref();
export const autostart = { file: () => join(homedir(), 'Library', 'LaunchAgents', 'local.axon.plist'), text: (node, script) => `<?xml version="1.0" encoding="UTF-8"?>\n<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">\n<plist version="1.0"><dict><key>Label</key><string>local.axon</string><key>ProgramArguments</key><array><string>${node}</string><string>${script}</string></array><key>RunAtLoad</key><true/></dict></plist>\n` };
