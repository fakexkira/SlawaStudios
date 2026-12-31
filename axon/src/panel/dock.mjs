// Keeps the panel at the side of the Claude app: next to it if there is room, else over its right edge.
export const WIDTH = 400, BAR = 44;
// Pure: where the panel goes. c: the Claude window, work: the usable part of its screen, both { x, y, w, h }. k: pixels per point.
export function place(c, work, { k = 1, folded = false, own = null } = {}) {
  const W = Math.round((folded ? 216 : WIDTH) * k), H = Math.round(folded ? 190 * k : 0), w = Math.max(W, folded && own ? own.w : 0), end = work.x + work.w, bottom = work.y + work.h;
  if (!c) return { x: end - w, y: work.y, w: W, h: H || work.h, how: 'free' };
  const top = Math.max(work.y, c.y), h = H || Math.min(bottom, c.y + c.h) - top;
  if (end - (c.x + c.w) >= w) return { x: c.x + c.w, y: top, w: W, h, how: 'right' };
  if (c.x - work.x >= w) return { x: c.x - w, y: top, w: W, h, how: 'left' };
  const bar = Math.round(BAR * k); return { x: Math.min(end, c.x + c.w) - w, y: top + bar, w: W, h: H || Math.max(200, h - bar), how: 'over' };          // Claude's own window buttons stay free
}

export async function dock(title) {
  if (process.platform !== 'win32') return null;
  const koffi = (await import('koffi')).default, u = koffi.load('user32.dll'); let dwm = null; try { u.func('int __stdcall SetProcessDpiAwarenessContext(intptr)')(-4); } catch { /* old Windows: scaled numbers, but all alike */ }
  await import('../os/win.mjs');                                                          // defines RECT and POINT
  const f = { next: u.func('intptr __stdcall FindWindowExW(intptr, intptr, str16, str16)'), text: u.func('int __stdcall GetWindowTextW(intptr, _Out_ uint16*, int)'), seen: u.func('int __stdcall IsWindowVisible(intptr)'), min: u.func('int __stdcall IsIconic(intptr)'), max: u.func('int __stdcall IsZoomed(intptr)'), is: u.func('int __stdcall IsWindow(intptr)'),
    rect: u.func('int __stdcall GetWindowRect(intptr, _Out_ RECT*)'), pos: u.func('int __stdcall SetWindowPos(intptr, intptr, int, int, int, int, uint32)'), show: u.func('int __stdcall ShowWindow(intptr, int)'), front: u.func('intptr __stdcall GetForegroundWindow()'), pid: u.func('uint32 __stdcall GetWindowThreadProcessId(intptr, _Out_ uint32*)'), mon: u.func('intptr __stdcall MonitorFromWindow(intptr, uint32)') };
  const MI = koffi.struct('AXMONITORINFO', { cb: 'uint32', m: 'RECT', work: 'RECT', flags: 'uint32' }), info = u.func('int __stdcall GetMonitorInfoW(intptr, _Inout_ AXMONITORINFO*)'); let dpi = () => 96; try { dpi = u.func('uint32 __stdcall GetDpiForWindow(intptr)'); } catch { /* 8.1 or older */ }
  try { dwm = koffi.load('dwmapi.dll').func('int32 __stdcall DwmGetWindowAttribute(intptr, uint32, _Out_ RECT*, uint32)'); } catch { /* no thin borders to know about */ }
  const K = koffi.load('kernel32.dll'), proc = { open: K.func('intptr __stdcall OpenProcess(uint32, int, uint32)'), shut: K.func('int __stdcall CloseHandle(intptr)'), image: K.func('int __stdcall QueryFullProcessImageNameW(intptr, uint32, _Out_ uint16*, _Inout_ uint32*)') };
  const box = r => ({ x: r.l, y: r.t, w: r.r - r.l, h: r.b - r.t }), outer = h => { const r = {}; return f.rect(h, r) ? box(r) : null; };
  const inner = h => { const r = {}; return dwm && dwm(h, 9, r, 16) === 0 && r.r > r.l ? box(r) : outer(h); };        // what you see, without the invisible border around it
  const names = new Map(), exe = h => { const id = [0]; f.pid(h, id); if (names.has(id[0])) return names.get(id[0]); const p = proc.open(0x1000, 0, id[0]); let s = ''; if (p) { const b = new Uint16Array(520), n = [520]; if (proc.image(p, 0, b, n)) s = String.fromCharCode(...b.subarray(0, n[0])).split('\\').pop().toLowerCase(); proc.shut(p); } if (names.size > 300) names.clear(); names.set(id[0], s); return s; };
  const each = function* (cls) { for (let h = 0, i = 0; i < 400 && (h = f.next(0, h, cls, null)); i++) yield h; }, name = h => { const b = new Uint16Array(200), n = f.text(h, b, 200); return String.fromCharCode(...b.subarray(0, n)); };
  const CLASS = process.env.AXON_DOCK_CLASS || 'Chrome_WidgetWin_1', EXE = process.env.AXON_DOCK_EXE || 'claude.exe', MINE = process.env.AXON_PANEL_CLASS || 'Chrome_WidgetWin_1';
  let me = 0, host = 0, met = false, hidden = false, was = '', front = 0, state = { how: 'free' };
  const find = () => { if (!me || !f.is(me)) { me = 0; for (const h of each(MINE)) if (name(h).startsWith(title)) { me = h; break; } } if (!host || !f.is(host) || !f.seen(host)) { host = 0; let best = 0; for (const h of each(CLASS)) { if (h === me || !f.seen(h) || exe(h) !== EXE) continue; const r = outer(h), a = f.min(h) ? 1 : r.w * r.h; if (a > best && (f.min(h) || (r.w > 380 && r.h > 300))) { best = a; host = h; } } } if (host) met = true; };
  const work = h => { const m = { cb: koffi.sizeof(MI) }; return info(f.mon(h, 2), m) ? box(m.work) : { x: 0, y: 0, w: 1920, h: 1040 }; };
  return {
    find, get state() { return state; }, get host() { return host && !hidden ? inner(host) : null; }, get rect() { return me ? inner(me) : null; },
    tick(folded) {
      if (!me) return state; const gone = host ? !f.is(host) || !f.seen(host) || !!f.min(host) : met;                       // once it has lived beside Claude, it comes and goes with it
      if (gone !== hidden) { hidden = gone; f.show(me, gone ? 0 : 8); was = ''; } if (gone) return state = { how: 'hidden' };
      const c = host ? inner(host) : null, k = (dpi(host || me) || 96) / 96, p = place(c, work(host || me), { k, folded, own: folded ? inner(me) : null }), key = [p.x, p.y, p.w, p.h].join();
      if (key !== was) { was = key; const o = outer(me), i = inner(me), l = i.x - o.x, r = o.w - i.w - l, b = o.h - i.h - (i.y - o.y); if (!c && state.placed) return state; f.pos(me, 0, p.x - l, p.y, p.w + l + r, p.h + b, 0x4 | 0x10); }
      const now = f.front(); if (now !== front) { front = now; if (now === host && host) { f.pos(me, -1, 0, 0, 0, 0, 0x13); f.pos(me, -2, 0, 0, 0, 0, 0x13); } else if (now === me && host) f.pos(host, me, 0, 0, 0, 0, 0x13); }      // they come to the front together
      return state = { how: p.how, placed: true };
    },
    // Makes the Claude window narrower, so that both stand side by side.
    room() { if (!host) return false; const a = work(host), k = (dpi(host) || 96) / 96, W = Math.round(WIDTH * k); if (f.max(host)) f.show(host, 9); const o = outer(host), i = inner(host), l = i.x - o.x; f.pos(host, 0, a.x - l, a.y, a.w - W + l + (o.w - i.w - l), a.h + (o.h - i.h), 0x4 | 0x10); was = ''; return true; },
  };
}
