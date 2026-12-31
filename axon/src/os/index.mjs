// One face for three systems.
import { existsSync, mkdirSync, rmSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';
export const os = await import(process.platform === 'win32' ? './win.mjs' : process.platform === 'darwin' ? './mac.mjs' : './linux.mjs');
const NAMES = { Code: 'VS Code', chrome: 'Chrome', 'google-chrome': 'Chrome', msedge: 'Edge', firefox: 'Firefox' };
export const tidy = n => { n = String(n || '').trim().replace(/\.exe$/i, ''); return /^(conhost|openconsole|windowsterminal|terminal|xterm|alacritty|kitty|konsole|idle|explorer|finder|dwm|lockapp|searchhost|shellexperiencehost|node)$/i.test(n) ? '' : (NAMES[n] || n).slice(0, 40); };
export const autostart = {
  get on() { return existsSync(os.autostart.file()); },
  set(on, script) { const f = os.autostart.file(); if (!on) return rmSync(f, { force: true }); mkdirSync(dirname(f), { recursive: true }); writeFileSync(f, os.autostart.text(process.execPath, script)); },
};
