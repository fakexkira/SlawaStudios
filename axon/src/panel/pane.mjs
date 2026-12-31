// The same eye inside Claude's own side panel. Claude Code loads what lies in this folder into every session on this computer.
import { cpSync, existsSync, readFileSync, readdirSync, rmSync } from 'node:fs';
import { homedir } from 'node:os';
import { join, resolve } from 'node:path';
const FROM = join(import.meta.dirname, '..', '..', '..', 'axon-eye'), PARTS = ['.claude-plugin', 'hooks', 'types'], to = () => join(process.env.CLAUDE_CONFIG_DIR || join(homedir(), '.claude'), 'skills', 'axon-eye');
const ours = d => { try { return JSON.parse(readFileSync(join(d, '.claude-plugin', 'plugin.json'), 'utf8')).name === 'axon-eye'; } catch { return false; } };
const files = d => PARTS.flatMap(p => { try { return readdirSync(join(d, p), { recursive: true, withFileTypes: true }).filter(f => f.isFile() && !/[\\/]\.claude-plugin[\\/]types/.test(f.parentPath)).map(f => join(f.parentPath, f.name).slice(d.length)); } catch { return []; } }).sort();
const same = (a, b) => { const x = files(a), y = files(b); return x.join() === y.join() && x.every(f => readFileSync(join(a, f)).equals(readFileSync(join(b, f)))); };
// Returns: new, updated, same, missing (this copy of AXON came without it), taken (something else lies there)
export function putPane(from = FROM) {
  const dir = to(); if (!ours(from) || resolve(from) === resolve(dir)) return 'missing'; const had = existsSync(dir); if (had && !ours(dir)) return 'taken'; if (had && same(from, dir)) return 'same';
  if (had) rmSync(dir, { recursive: true, force: true }); for (const p of PARTS) cpSync(join(from, p), join(dir, p), { recursive: true }); return had ? 'updated' : 'new';
}
export function dropPane() { const dir = to(); if (!ours(dir)) return false; rmSync(dir, { recursive: true, force: true }); return true; }
