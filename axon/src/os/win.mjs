// Windows, straight through user32/kernel32/ole32. Classic console windows, because those can be found, moved and measured.
import koffi from 'koffi';
import { spawn } from 'node:child_process';
import { basename, join } from 'node:path';
import { run } from './run.mjs';
const u = koffi.load('user32.dll'), k = koffi.load('kernel32.dll');
const POINT = koffi.struct('POINT', { x: 'long', y: 'long' }), RECT = koffi.struct('RECT', { l: 'long', t: 'long', r: 'long', b: 'long' }), LII = koffi.struct('LASTINPUTINFO', { cb: 'uint32', at: 'uint32' });
const FONT = koffi.struct('CONSOLE_FONT_INFOEX', { cb: 'uint32', n: 'uint32', x: 'int16', y: 'int16', family: 'uint32', weight: 'uint32', face: koffi.array('char16', 32, 'String') });
const COORD = koffi.struct('COORD', { X: 'int16', Y: 'int16' }), SR = koffi.struct('SMALL_RECT', { l: 'int16', t: 'int16', r: 'int16', b: 'int16' });
const f = {
  cursor: u.func('int __stdcall GetCursorPos(_Out_ POINT*)'), last: u.func('int __stdcall GetLastInputInfo(_Inout_ LASTINPUTINFO*)'), tick: k.func('uint32 __stdcall GetTickCount()'),
  me: k.func('void* __stdcall GetConsoleWindow()'), client: u.func('int __stdcall GetClientRect(void*, _Out_ RECT*)'), toScreen: u.func('int __stdcall ClientToScreen(void*, _Inout_ POINT*)'),
  place: u.func('int __stdcall SetWindowPos(void*, intptr, int, int, int, int, uint32)'), metric: u.func('int __stdcall GetSystemMetrics(int)'), front: u.func('void* __stdcall GetForegroundWindow()'), setFront: u.func('int __stdcall SetForegroundWindow(intptr)'),
  pid: u.func('uint32 __stdcall GetWindowThreadProcessId(void*, _Out_ uint32*)'), open: k.func('void* __stdcall OpenProcess(uint32, int, uint32)'), shut: k.func('int __stdcall CloseHandle(void*)'),
  image: k.func('int __stdcall QueryFullProcessImageNameW(void*, uint32, _Out_ uint16*, _Inout_ uint32*)'), std: k.func('void* __stdcall GetStdHandle(int32)'),
  getMode: k.func('int __stdcall GetConsoleMode(void*, _Out_ uint32*)'), setMode: k.func('int __stdcall SetConsoleMode(void*, uint32)'),
  font: k.func('int __stdcall SetCurrentConsoleFontEx(void*, int, CONSOLE_FONT_INFOEX*)'), size: k.func('int __stdcall SetConsoleScreenBufferSize(void*, COORD)'), win: k.func('int __stdcall SetConsoleWindowInfo(void*, int, SMALL_RECT*)'), cp: k.func('int __stdcall SetConsoleOutputCP(uint32)'),
};
export function cursor() { const p = {}; f.cursor(p); return { x: p.x, y: p.y }; }
export function idle() { const i = { cb: 8, at: 0 }; return f.last(i) ? ((f.tick() - i.at) >>> 0) / 1000 : 0; }
export const screen = () => ({ w: f.metric(0), h: f.metric(1) });
export function ownWindow() { const h = f.me(); if (!h) return null; const r = {}, p = { x: 0, y: 0 }; if (!f.client(h, r) || !f.toScreen(h, p)) return null; return r.r > 20 ? { x: p.x, y: p.y, w: r.r, h: r.b } : null; }
export const focused = () => Number(koffi.address(f.front()) || 0);
// The console that just took the keyboard is allowed to give it back.
export function refocus(id) { const h = f.front(), me = f.me(); if (id && h && me && koffi.address(h) === koffi.address(me)) f.setFront(id); }
export async function front() {
  const h = f.front(); if (!h) return ''; const id = [0]; f.pid(h, id); const p = f.open(0x1000, 0, id[0]); if (!p) return '';
  const buf = new Uint16Array(520), n = [520], ok = f.image(p, 0, buf, n); f.shut(p); return ok ? basename(String.fromCharCode(...buf.subarray(0, n[0])).replaceAll('\\', '/')).replace(/\.exe$/i, '') : '';
}
// Called by a window about itself.
export function settle({ x, y, cols, rows, font = 14, top = false }) {
  const out = f.std(-11), h = f.me(); f.cp(65001); const m = [0]; if (f.getMode(out, m)) f.setMode(out, (m[0] | 0x1 | 0x4) >>> 0);                 // UTF-8 and escape sequences
  f.font(out, 0, { cb: koffi.sizeof(FONT), n: 0, x: 0, y: Math.round(font * 1.25), family: 54, weight: 400, face: 'Consolas' });
  const one = { l: 0, t: 0, r: 1, b: 1 }; f.win(out, 1, one); f.size(out, { X: cols, Y: rows }); f.win(out, 1, { l: 0, t: 0, r: cols - 1, b: rows - 1 });
  if (h) f.place(h, top ? -1 : 0, x, y, 0, 0, 0x0001 | 0x0040);
}
// Ask for escape sequences, mouse included, and switch off the selection mode that would freeze the window on a click.
export function rawMouse() { const h = f.std(-10), m = [0]; if (f.getMode(h, m)) f.setMode(h, ((m[0] | 0x200 | 0x80 | 0x10) & ~0x40) >>> 0); }
export function open(argv, { title }) {
  const cmd = process.env.AXON_TERMINAL === 'start' ? ['cmd.exe', ['/d', '/c', 'start', title, ...argv]] : ['conhost.exe', argv];
  const p = spawn(cmd[0], cmd[1], { detached: true, stdio: 'ignore', windowsHide: false }); p.on('error', () => {}); p.unref();
}
export const clip = () => run('powershell.exe', ['-NoProfile', '-Command', '[Console]::OutputEncoding=[Text.Encoding]::UTF8; Get-Clipboard -Raw']);

// How loud the computer is right now. This reads the volume meter, it does not record anything.
let meter;
export function peak() {
  if (meter === null) return 0;
  try {
    if (!meter) {
      const o = koffi.load('ole32.dll'), guid = s => { const h = s.replace(/-/g, ''), b = Buffer.alloc(16); b.writeUInt32LE(parseInt(h.slice(0, 8), 16), 0); b.writeUInt16LE(parseInt(h.slice(8, 12), 16), 4); b.writeUInt16LE(parseInt(h.slice(12, 16), 16), 6); Buffer.from(h.slice(16), 'hex').copy(b, 8); return b; };
      o.func('int32 __stdcall CoInitializeEx(void*, uint32)')(null, 0); const out = [null], make = o.func('int32 __stdcall CoCreateInstance(void*, void*, uint32, void*, _Out_ void**)');
      if (make(guid('BCDE0395-E52F-467C-8E3D-C4579291692E'), null, 23, guid('A95664D2-9614-4F35-A746-DE8DB63617E6'), out)) throw 0; const en = out[0];
      const slot = (obj, i, proto) => koffi.decode(koffi.decode(koffi.decode(obj, 'void*'), i * 8, 'void*'), koffi.proto(proto));
      if (slot(en, 4, 'int32 __stdcall AxEndpoint(void*, int, int, _Out_ void**)')(en, 0, 1, out)) throw 0; const dev = out[0];
      if (slot(dev, 3, 'int32 __stdcall AxActivate(void*, void*, uint32, void*, _Out_ void**)')(dev, guid('C02216F6-8C67-4B5B-9D00-D008E73E0064'), 23, null, out)) throw 0;
      const m = out[0], get = slot(m, 3, 'int32 __stdcall AxPeak(void*, _Out_ float*)'); meter = () => { const v = [0]; return get(m, v) ? 0 : v[0]; };
    }
    return meter();
  } catch { meter = null; return 0; }
}
const STARTUP = () => join(process.env.APPDATA || '', 'Microsoft', 'Windows', 'Start Menu', 'Programs', 'Startup', 'AXON.cmd');
export const autostart = { file: STARTUP, text: (node, script) => `@echo off\r\nstart "" /min "${node}" "${script}"\r\n` };
