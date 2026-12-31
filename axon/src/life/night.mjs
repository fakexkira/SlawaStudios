// Night watch: jobs that run while you are away, and a written report when you come back.
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { EventEmitter } from 'node:events';
import { HOME, writePrivate } from '../shared/settings.mjs';
export function parseNight(s, now = new Date()) {
  const m = s.trim().match(/^(?:(?:at|um)\s+)?(\d{1,2})[:.](\d{2})(?:\s*uhr)?\s+([\s\S]+)$/i); if (!m || +m[1] > 23 || +m[2] > 59) return { at: 0, task: s.trim() };
  const d = new Date(now); d.setHours(+m[1], +m[2], 0, 0); if (d <= now) d.setDate(d.getDate() + 1); return { at: d.getTime(), task: m[3].trim() };
}
const AWAY = 600;                                                              // no hour given: it starts once you have been gone ten minutes
// work(job) -> { text, error }. emits start(job), done(job)
export class Night extends EventEmitter {
  constructor(work, file = join(HOME, 'night.json'), now = Date.now) { super(); this.work = work; this.file = file; this.now = now; this.busy = null; try { this.jobs = JSON.parse(readFileSync(file, 'utf8')); } catch { this.jobs = []; } if (!Array.isArray(this.jobs)) this.jobs = []; for (const j of this.jobs) if (j.state === 'running') { j.state = 'done'; j.error = 'AXON was closed before this was finished.'; } }
  #save() { try { writePrivate(this.file, JSON.stringify(this.jobs, null, 1)); } catch { /* kept in memory */ } }
  add(task, at, free) { const j = { id: this.now().toString(36), task, at, free: !!free, state: 'waiting' }; this.jobs.push(j); this.#save(); return j; }
  cancel() { const n = this.waiting.length; this.jobs = this.jobs.filter(j => j.state !== 'waiting'); this.#save(); return n; }
  get waiting() { return this.jobs.filter(j => j.state === 'waiting'); }
  async tick(idle, blocked) {
    if (this.busy || blocked) return; const j = this.waiting.find(j => j.at ? this.now() >= j.at : idle >= AWAY); if (!j) return;
    this.busy = j; j.state = 'running'; j.started = this.now(); this.#save(); this.emit('start', j); let r; try { r = await this.work(j); } catch (e) { r = { error: String(e.message || e) }; }
    j.state = 'done'; j.ended = this.now(); j.error = r.error || ''; const dir = join(HOME, 'reports'); mkdirSync(dir, { recursive: true }); j.report = join(dir, `${new Date(j.started).toISOString().slice(0, 16).replace(/[:T]/g, '-')}.md`);
    writeFileSync(j.report, `# ${j.task}\n\nStarted ${new Date(j.started).toLocaleString()}, finished ${new Date(j.ended).toLocaleString()}\n\n${r.text || ''}${j.error ? `\n\nStopped by a problem: ${j.error}` : ''}\n`); this.busy = null; this.#save(); this.emit('done', j);
  }
  // Everything finished that you have not been told about.
  unread() { const l = this.jobs.filter(j => j.state === 'done' && !j.told); for (const j of l) j.told = true; this.jobs = this.jobs.slice(-30); if (l.length) this.#save(); return l; }
}
