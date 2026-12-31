// Windows, straight through user32/kernel32/ole32. Classic console windows, because those can be found, moved and measured.
import koffi from 'koffi';
import { constants, setPriority } from 'node:os';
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
// Smooth on a busy computer. Windows wakes a sleeping program only 64 times a second and slows down whatever is not in front;
// this asks for a finer clock, for no slowing, and for a place just ahead of ordinary programs, for the eye and the console that draws it.
export function boost() {
  try { koffi.load('winmm.dll').func('uint32 __stdcall timeBeginPeriod(uint32)')(1); } catch { /* coarser then */ }
  try { const me = k.func('void* __stdcall GetCurrentProcess()')(); k.func('int __stdcall SetProcessInformation(void*, int, void*, uint32)')(me, 4, Buffer.from(new Uint32Array([1, 5, 0]).buffer), 12); } catch { /* Windows older than 1709 */ }
  setPriority(0, constants.priority.PRIORITY_ABOVE_NORMAL);
  const id = Buffer.alloc(8); if (koffi.load('ntdll.dll').func('int32 __stdcall NtQueryInformationProcess(intptr, int, void*, uint32, void*)')(-1, 49, id, 8, null) !== 0) return;
  const host = Number(id.readBigUInt64LE() & ~3n); if (host > 4) setPriority(host, constants.priority.PRIORITY_ABOVE_NORMAL);
}
// Ask for escape sequences, mouse included, and switch off the selection mode that would freeze the window on a click.
export function rawMouse() { const h = f.std(-10), m = [0]; if (f.getMode(h, m)) f.setMode(h, ((m[0] | 0x200 | 0x80 | 0x10) & ~0x40) >>> 0); }
// Node always hands its children standard handles, and conhost.exe takes those to mean "run without a window" and quits.
// So the process is made directly, with none. way 0: the classic console. way 1: whatever console Windows prefers.
const SI = koffi.struct('STARTUPINFOW', { cb: 'uint32', r1: 'void*', desktop: 'void*', title: 'void*', x: 'uint32', y: 'uint32', w: 'uint32', h: 'uint32', cw: 'uint32', ch: 'uint32', fill: 'uint32', flags: 'uint32', show: 'uint16', r2: 'uint16', r3: 'void*', in: 'void*', out: 'void*', err: 'void*' });
koffi.struct('PROCESS_INFORMATION', { process: 'void*', thread: 'void*', pid: 'uint32', tid: 'uint32' });
const create = k.func('int __stdcall CreateProcessW(str16, void*, void*, void*, int, uint32, void*, str16, STARTUPINFOW*, _Out_ PROCESS_INFORMATION*)'), lastError = k.func('uint32 __stdcall GetLastError()');
const quote = a => /[\s"]/.test(a) || !a ? `"${a.replace(/(\\*)"/g, '$1$1\\"').replace(/(\\+)$/, '$1$1')}"` : a;
export function open(argv, _g, way = 0) {
  const host = join(process.env.SystemRoot || 'C:\\Windows', 'System32', 'conhost.exe'), line = (way ? argv : [host, ...argv]).map(quote).join(' '), pi = {};
  const si = { cb: koffi.sizeof(SI), r1: null, desktop: null, title: null, x: 0, y: 0, w: 0, h: 0, cw: 0, ch: 0, fill: 0, flags: way ? 1 : 0x101, show: 1, r2: 0, r3: null, in: null, out: null, err: null };
  if (!create(null, Buffer.from(line + '\0', 'utf16le'), null, null, 0, 0x10 | 0x200, null, null, si, pi)) throw new Error(`Windows would not open a terminal (error ${lastError()})`);
  f.shut(pi.process); f.shut(pi.thread); return pi.pid;
}
export const clip = () => run('powershell.exe', ['-NoProfile', '-Command', '[Console]::OutputEncoding=[Text.Encoding]::UTF8; Get-Clipboard -Raw']);

export const peak = join(import.meta.dirname, 'peak.mjs');                 // runs apart from the core: see there
const STARTUP = () => join(process.env.APPDATA || '', 'Microsoft', 'Windows', 'Start Menu', 'Programs', 'Startup', 'AXON.cmd');
export const autostart = { file: STARTUP, text: (node, script) => `@echo off\r\nstart "" /min "${node}" "${script}"\r\n` };
