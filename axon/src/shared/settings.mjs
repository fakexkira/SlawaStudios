import { mkdirSync, readFileSync, writeFileSync, renameSync } from 'node:fs';
import { homedir } from 'node:os';
import { join } from 'node:path';
import { TONES } from '../eye/looks.js';

export const HOME = process.env.AXON_HOME || join(homedir(), '.axon');
const FILE = join(HOME, 'settings.json');

export const DEFAULTS = {
  tone: 'auto',            // auto | ash | bone | slate | ember | blood : auto lets its state and temper decide
  eyes: 1,
  panel: true,             // the side panel next to the Claude app
  pane: true,              // the eye inside Claude's own side panel, in Code sessions on this computer
  places: {},              // where you last put each window
  voice: true,             // speaks aloud once the voice pack is there
  wake: false,             // listens for "Axon"
  mic: '',                 // name of the microphone; empty is the system's choice
  music: true,             // the pupil follows what is playing
  chatter: 'rare',         // silent | rare | often : remarks of its own, made locally, free
  awareness: true,         // notices which app is in front (its name only, never titles or keystrokes)
  downloads: true,         // notices new files in Downloads (names only, until you say otherwise)
  brain: 'auto',           // auto | haiku | sonnet | opus
  trust: 'ask',            // ask | edits : whether file edits inside the workspace need a yes
  extras: false,           // also load the user's own Claude Code agents, skills, plugins
  workspace: join(homedir(), 'AXON'),
};
const oneOf = list => v => list.includes(v), bool = v => typeof v === 'boolean', num = v => Number.isFinite(v);
const RULES = {
  tone: oneOf(['auto', ...Object.keys(TONES)]), eyes: v => Number.isInteger(v) && v >= 0 && v <= 6, places: v => !!v && typeof v === 'object' && Object.values(v).every(p => p && num(p.x) && num(p.y)),
  panel: bool, pane: bool, voice: bool, mic: v => typeof v === 'string' && v.length < 300, wake: bool, music: bool, chatter: oneOf(['silent', 'rare', 'often']), awareness: bool, downloads: bool, brain: oneOf(['auto', 'haiku', 'sonnet', 'opus']),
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
