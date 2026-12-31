import { mkdirSync, readFileSync, writeFileSync, renameSync } from 'node:fs';
import { homedir } from 'node:os';
import { join } from 'node:path';
import { PALETTES, FORMS, RENDERS } from '../eye/looks.js';

export const HOME = process.env.ARGUS_HOME || join(homedir(), '.argus');
const FILE = join(HOME, 'settings.json');

export const DEFAULTS = {
  palette: 'crimson', form: 'human', render: 'ascii', density: 170, width: 480, x: null, y: null, backing: false,
  voice: false,            // speaks replies aloud (needs the voice pack)
  chatter: 'rare',         // silent | rare | often : unprompted remarks, generated locally, cost nothing
  awareness: true,         // notices which app is in front (its name only, never titles or keystrokes)
  brain: 'auto',           // auto | haiku | sonnet | opus
  trust: 'ask',            // ask | edits : whether file edits inside the workspace need a yes
  extras: false,           // also load the user's own Claude Code agents, skills, plugins
  workspace: join(homedir(), 'ARGUS'),
};
const oneOf = list => v => list.includes(v);
const num = (a, b) => v => Number.isFinite(v) && v >= a && v <= b;
const bool = v => typeof v === 'boolean';
const RULES = {
  palette: oneOf(Object.keys(PALETTES)), form: oneOf(FORMS), render: oneOf(RENDERS), density: num(60, 320), width: num(200, 1400),
  x: v => v === null || Number.isFinite(v), y: v => v === null || Number.isFinite(v), backing: bool, voice: bool,
  chatter: oneOf(['silent', 'rare', 'often']), awareness: bool, brain: oneOf(['auto', 'haiku', 'sonnet', 'opus']),
  trust: oneOf(['ask', 'edits']), extras: bool, workspace: v => typeof v === 'string' && v.length > 0,
};
export function clean(patch) {
  return Object.fromEntries(Object.entries(patch || {}).filter(([k, v]) => Object.hasOwn(RULES, k) && RULES[k](v)));
}
export function writePrivate(file, text) {
  mkdirSync(HOME, { recursive: true, mode: 0o700 });
  writeFileSync(file + '.tmp', text, { mode: 0o600 }); renameSync(file + '.tmp', file);
}
export class Settings {
  constructor() {
    let saved = {};
    try { saved = JSON.parse(readFileSync(FILE, 'utf8')); } catch { /* first run */ }
    this.v = { ...DEFAULTS, ...clean(saved) };
  }
  set(patch) { Object.assign(this.v, clean(patch)); writePrivate(FILE, JSON.stringify(this.v, null, 2)); return this.v; }
}
