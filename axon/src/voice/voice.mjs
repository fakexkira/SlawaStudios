import { fork, execFile } from 'node:child_process';
import { createHash } from 'node:crypto';
import { createWriteStream, existsSync, mkdirSync, rmSync, renameSync } from 'node:fs';
import { join } from 'node:path';
import { EventEmitter } from 'node:events';
import { Readable, Transform } from 'node:stream';
import { pipeline } from 'node:stream/promises';
import { promisify } from 'node:util';
import { PACKS, VOICE_DIR } from './packs.mjs';

export const has = p => existsSync(join(VOICE_DIR, PACKS[p].dir, PACKS[p].probe));
const NEED = ['ear', 'en', 'de', 'wake'];

const DE = /\b(der|die|das|und|ist|nicht|ich|du|ein|eine|dein|mir|dich|wir|für|mit|auf|dem|den|was|wie|noch|schon)\b/gi;
const EN = /\b(the|and|is|not|you|your|a|of|to|it|my|me|we|for|with|what|this|that|are|was)\b/gi;
export const tongue = t => (t.match(DE) || []).length > (t.match(EN) || []).length ? 'de' : 'en';

// Only the opening is spoken: prose, no code, links or lists.
export function speakable(md, max = 420) {
  const t = md.replace(/```[\s\S]*?(```|$)/g, '\n\n').split(/\n\s*\n/).map(p => p.trim()).filter(p => p && !/^([#>|\-*]|\d+\.)/.test(p)).join(' ')
    .replace(/!?\[([^\]]*)\]\([^)]*\)/g, '$1').replace(/https?:\/\/\S+/g, '').replace(/[*_`~#]/g, '').replace(/\s+/g, ' ').trim();
  if (t.length <= max) return t;
  const cut = t.slice(0, max), end = Math.max(cut.lastIndexOf('. '), cut.lastIndexOf('! '), cut.lastIndexOf('? '));
  return end > 60 ? cut.slice(0, end + 1) : cut.slice(0, cut.lastIndexOf(' ')) + '…';
}
export const sentences = t => (t.split(/(?<=[.!?…]["'”’)]*)\s+(?!\p{Ll})/u)).map(s => s.trim()).filter(s => /[\p{L}\p{N}]/u.test(s));

// emits level(0..1), beat(0..1), wake, over(why), gone
export class Voice extends EventEmitter {
  #jobs = new Map(); #n = 0;
  get ready() { return NEED.every(has); }
  get missingMb() { return NEED.filter(p => !has(p)).reduce((a, p) => a + PACKS[p].mb, 0); }

  async install(progress) {
    const todo = NEED.filter(p => !has(p)), total = todo.reduce((a, p) => a + PACKS[p].mb, 0) * 1e6; let got = 0;
    mkdirSync(VOICE_DIR, { recursive: true });
    for (const name of todo) {
      const p = PACKS[name], file = join(VOICE_DIR, name + '.tar.bz2'), tmp = join(VOICE_DIR, '.tmp-' + name), hash = createHash('sha256');
      const res = await fetch(p.url); if (!res.ok) throw new Error(`download failed (${res.status})`);
      const tap = new Transform({ transform(c, _, cb) { hash.update(c); got += c.length; progress(Math.min(.99, got / total)); cb(null, c); } });
      await pipeline(Readable.fromWeb(res.body), tap, createWriteStream(file));
      if (hash.digest('hex') !== p.sha) { rmSync(file, { force: true }); throw new Error('the voice pack does not match its fingerprint, so I threw it away'); }
      rmSync(tmp, { recursive: true, force: true }); mkdirSync(tmp);
      const tar = process.platform === 'win32' ? join(process.env.SystemRoot || 'C:\\Windows', 'System32', 'tar.exe') : 'tar';
      await promisify(execFile)(tar, ['-xjf', file, '-C', tmp], { windowsHide: true });
      rmSync(join(VOICE_DIR, p.dir), { recursive: true, force: true }); renameSync(join(tmp, p.dir), join(VOICE_DIR, p.dir));
      rmSync(tmp, { recursive: true, force: true }); rmSync(file, { force: true });
    }
    progress(1);
  }
  #call(msg) {
    if (!this.child) {
      this.child = fork(join(import.meta.dirname, 'host.mjs'), [], { env: { ...process.env, NODE_OPTIONS: '' }, windowsHide: true });
      this.child.on('message', m => { if (m.ev) return this.emit(m.ev, m.v); const j = this.#jobs.get(m.id); this.#jobs.delete(m.id); if (j) m.error ? j.rej(new Error(m.error)) : j.res(m); });
      const gone = () => { this.child = null; this.emit('gone'); for (const j of this.#jobs.values()) j.rej(new Error('the voice process stopped')); this.#jobs.clear(); };
      this.child.on('exit', gone); this.child.on('error', gone);
    }
    return new Promise((res, rej) => { const id = ++this.#n; this.#jobs.set(id, { res, rej }); this.child.send({ id, ...msg }); });
  }
  // The microphone lives in the child process. listen() opens it; stop() returns the words.
  listen(auto = false) { return this.#call({ op: 'listen', auto }); }
  async stop() { return (await this.#call({ op: 'stop' })).text; }
  drop() { return this.#call({ op: 'drop' }); }
  wake(on) { return this.#call({ op: 'wake', on }); }
  music(on) { return this.#call({ op: 'music', on }); }
  // Yields sentence by sentence so it starts talking early.
  async *say(text) { const lang = tongue(text); for (const s of sentences(text)) yield { text: s, ...(await this.#call({ op: 'say', text: s, lang })) }; }
  close() { this.child?.kill(); }
}
