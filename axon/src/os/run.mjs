import { execFile } from 'node:child_process';
export const run = (cmd, args, timeout = 3000) => new Promise(r => execFile(cmd, args, { timeout, windowsHide: true, maxBuffer: 4e6 }, (e, out) => r(e ? '' : out)));
export const q = s => /^[\w@%+=:,./-]+$/.test(s) ? s : `'${String(s).replace(/'/g, `'\\''`)}'`;
