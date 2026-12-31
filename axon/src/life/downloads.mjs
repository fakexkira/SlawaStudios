// Folder watch: notices finished downloads. Looks at names only; opens or moves nothing until told.
import { watch, statSync, mkdirSync, renameSync, existsSync } from 'node:fs';
import { homedir } from 'node:os';
import { basename, extname, join } from 'node:path';
import { EventEmitter } from 'node:events';
export const DOWNLOADS = process.env.AXON_DOWNLOADS || join(homedir(), 'Downloads');
const HALF = /(\.(crdownload|part|partial|tmp|download|opdownload)$)|^\.|^~\$|^desktop\.ini$/i;
const KIND = { Images: 'png jpg jpeg gif webp svg heic bmp tiff ico', Documents: 'pdf doc docx odt txt md rtf tex epub', Sheets: 'xls xlsx csv ods tsv', Slides: 'ppt pptx odp key', Audio: 'mp3 wav flac ogg m4a aac', Video: 'mp4 mkv mov avi webm', Archives: 'zip rar 7z tar gz bz2 xz', Programs: 'exe msi dmg pkg deb rpm appimage apk iso', Code: 'js ts py java c cpp h rs go rb php html css json xml yml yaml sh bat lua ipynb' };
export const kindOf = name => { const e = extname(name).slice(1).toLowerCase(); return Object.keys(KIND).find(k => KIND[k].split(' ').includes(e)) || 'Other'; };
export const readable = name => ['Images', 'Documents', 'Sheets', 'Code'].includes(kindOf(name)) && !/\.(docx?|xlsx?|od[ts]|epub|heic)$/i.test(name);
export function sortFile(path) {                                             // never overwrites: a second report.pdf becomes "report (2).pdf"
  const dir = join(path, '..', kindOf(path)), e = extname(path), b = basename(path, e); mkdirSync(dir, { recursive: true });
  let to = join(dir, b + e); for (let i = 2; existsSync(to); i++) to = join(dir, `${b} (${i})${e}`); renameSync(path, to); return to;
}
// emits files([paths])
export class Downloads extends EventEmitter {
  constructor(dir = DOWNLOADS, settle = 900) { super(); this.dir = dir; this.settle = settle; this.born = Date.now(); this.wait = new Map(); this.batch = []; this.told = new Set(); }
  start() { if (this.w) return; try { this.w = watch(this.dir, (_e, name) => name && this.#look(String(name))); this.w.on('error', () => this.stop()); } catch { /* no such folder here */ } }
  stop() { this.w?.close(); this.w = null; for (const t of this.wait.values()) clearTimeout(t); this.wait.clear(); }
  #look(name, size = -1) {
    if (HALF.test(name) || this.told.has(name)) return; clearTimeout(this.wait.get(name));
    this.wait.set(name, setTimeout(() => { this.wait.delete(name); let s; const p = join(this.dir, name); try { s = statSync(p); } catch { return; }
      if (!s.isFile() || !s.size || Math.max(s.ctimeMs, s.mtimeMs) < this.born) return; if (s.size !== size) return this.#look(name, s.size);
      this.told.add(name); this.batch.push(p); clearTimeout(this.b); this.b = setTimeout(() => this.emit('files', this.batch.splice(0)), this.settle); }, this.settle));
  }
}
