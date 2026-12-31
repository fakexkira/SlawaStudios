// What the panel knows about your work. Read from files Claude Code already keeps on this computer; nothing is sent anywhere.
import { closeSync, openSync, readFileSync, readSync, readdirSync, statSync } from 'node:fs';
import { homedir } from 'node:os';
import { basename, join } from 'node:path';

const PROJECTS = () => join(process.env.CLAUDE_CONFIG_DIR || join(homedir(), '.claude'), 'projects');
const slug = p => String(p).replace(/[^a-zA-Z0-9]/g, '-');
const one = (s, n) => (s = String(s ?? '').replace(/\s+/g, ' ').trim()).length > n ? s.slice(0, n - 1) + '…' : s;
const target = (i = {}) => one(i.command || i.file_path || i.notebook_path || i.url || i.pattern || i.query || i.description || i.prompt || '', 400);
const EDITS = /^(Edit|Write|MultiEdit|NotebookEdit)$/;
// Tools that change something or reach out, so Claude may be waiting for your yes.
export const ASKS = name => /^(Bash|PowerShell|WebFetch)$/.test(name) || EDITS.test(name) || /^mcp__/.test(name);

// One session, rebuilt line by line from its log.
export class Session {
  constructor(file) { this.file = file; this.at = 0; this.rest = Buffer.alloc(0); this.title = ''; this.cwd = ''; this.model = ''; this.context = 0; this.turns = 0; this.calls = 0; this.failed = 0; this.tools = {}; this.files = new Map(); this.open = new Map(); this.stamps = []; this.out = new Map(); this.first = 0; this.last = 0; this.busy = false; }
  line(o) {
    const t = Date.parse(o.timestamp) || 0; if (t) { this.first ||= t; this.last = Math.max(this.last, t); } if (o.cwd) this.cwd = o.cwd;
    if (o.type === 'ai-title' && o.aiTitle) this.title = o.aiTitle; if (o.type === 'custom-title' && o.customTitle) { this.title = o.customTitle; }
    const m = o.message; if (!m) return; const parts = Array.isArray(m.content) ? m.content : [];
    if (o.type === 'assistant') {
      if (m.model && !/synthetic/.test(m.model) && !o.isSidechain) this.model = m.model; const u = m.usage;
      if (u && !o.isSidechain) { const c = (u.input_tokens || 0) + (u.cache_read_input_tokens || 0) + (u.cache_creation_input_tokens || 0); if (c) this.context = c; } if (u && m.id) this.out.set(m.id, u.output_tokens || 0);
      for (const b of parts) if (b.type === 'tool_use') { this.calls++; this.tools[b.name] = (this.tools[b.name] || 0) + 1; this.stamps.push(t); this.open.set(b.id, { id: b.id, name: b.name, what: target(b.input), at: t }); if (EDITS.test(b.name)) { const f = b.input?.file_path || b.input?.notebook_path; if (f) { const n = this.files.get(f) || 0; this.files.delete(f); this.files.set(f, n + 1); } } }
      if (!o.isSidechain) this.busy = m.stop_reason !== 'end_turn';
    }
    if (o.type === 'user') {
      let answer = false; for (const b of parts) if (b.type === 'tool_result') { answer = true; this.open.delete(b.tool_use_id); if (b.is_error) this.failed++; }
      if (!answer && !o.isMeta && !o.isSidechain) { const s = typeof m.content === 'string' ? m.content : parts.filter(b => b.type === 'text').map(b => b.text).join(' '); if (/^\[Request interrupted/.test(s)) { this.busy = false; this.open.clear(); } else if (s && !/^<(local-)?command/.test(s)) { this.turns++; this.busy = true; this.open.clear(); if (!this.title) this.title = one(s, 80); } }
    }
  }
  // Reads only what is new since the last time.
  read(size) {
    if (size < this.at) { const f = this.file; Object.assign(this, new Session(f)); } if (size === this.at) return false;
    const MAX = 24e6; let skip = false; if (!this.at && size > MAX) { this.at = size - MAX; skip = true; } const fd = openSync(this.file, 'r');
    try { while (this.at < size) { const b = Buffer.alloc(Math.min(4e6, size - this.at)), n = readSync(fd, b, 0, b.length, this.at); if (!n) break; this.at += n; let d = Buffer.concat([this.rest, b.subarray(0, n)]), i; while ((i = d.indexOf(10)) >= 0) { const s = d.subarray(0, i).toString('utf8'); d = d.subarray(i + 1); if (skip) { skip = false; continue; } if (s) try { this.line(JSON.parse(s)); } catch { /* a line in a shape we do not know */ } } this.rest = Buffer.from(d); } } finally { closeSync(fd); } return true;
  }
  view(now = Date.now()) {
    const bins = Array(30).fill(0); for (const s of this.stamps) { const k = 29 - Math.floor((now - s) / 6e4); if (k >= 0 && k < 30) bins[k]++; } let out = 0; for (const v of this.out.values()) out += v;
    return { title: this.title || 'Untitled session', folder: basename(this.cwd || ''), model: this.model, context: this.context, window: this.context > 2e5 || /(opus|sonnet|fable|mythos)-[5-9]|opus-4-[678]|sonnet-4-6|haiku-5|\[1m\]/.test(this.model) ? 1e6 : 2e5, turns: this.turns, calls: this.calls, failed: this.failed, written: out, minutes: Math.round((this.last - this.first) / 6e4), last: this.last,
      tools: Object.entries(this.tools).sort((a, b) => b[1] - a[1]).slice(0, 6).map(([n, c]) => [n.replace(/^mcp__(.+?)__/, '$1: '), c]), files: [...this.files].slice(-6).reverse().map(([f, n]) => [basename(f), n]), bins, busy: this.busy && now - this.last < 20 * 6e4,
      pending: [...this.open.values()].filter(p => ASKS(p.name) && now - p.at > 1500 && now - p.at < 30 * 6e4).slice(-3) };
  }
}
export class Watch {
  constructor(skip = []) { this.skip = skip.map(slug); this.all = new Map(); }
  // The sessions touched in the last hours, newest first. AXON's own are left out.
  look(now = Date.now()) {
    const root = PROJECTS(), found = []; let dirs = []; try { dirs = readdirSync(root); } catch { return []; }
    for (const d of dirs) { if (this.skip.includes(d)) continue; let l = []; try { l = readdirSync(join(root, d)); } catch { continue; } for (const f of l) if (f.endsWith('.jsonl')) try { const p = join(root, d, f), s = statSync(p); if (now - s.mtimeMs < 12 * 36e5) found.push({ p, s }); } catch { /* just went away */ } }
    found.sort((a, b) => b.s.mtimeMs - a.s.mtimeMs); const keep = found.slice(0, 4);
    for (const k of this.all.keys()) if (!keep.some(f => f.p === k)) this.all.delete(k);
    return keep.map(f => { let s = this.all.get(f.p); if (!s) this.all.set(f.p, s = new Session(f.p)); try { s.read(f.s.size); } catch { /* locked for a moment */ } return s; });
  }
}

// When a limit will be reached if you go on like this. samples: [time, percent] of the running window.
export function forecast(samples, percent, resetsAt, windowMs, now = Date.now()) {
  if (percent >= 100) return { rate: 0, hits: now, full: true }; const start = resetsAt ? resetsAt - windowMs : now - windowMs, back = Math.max(start, now - windowMs / 5);
  let rate = 0; const l = samples.filter(s => s[0] >= back && s[1] <= percent), a = l[0]; if (a && now - a[0] > windowMs / 30) rate = (percent - a[1]) / (now - a[0]); else if (now > start) rate = percent / Math.max(now - start, windowMs / 60);
  const hits = rate > 0 ? now + (100 - percent) / rate : null; return { rate: rate * 36e5, hits: hits && (!resetsAt || hits < resetsAt) ? hits : null, full: false };
}

// The first word on a command, at once and without asking anyone. 2 can destroy or give away, 1 changes something, 0 only looks.
const RULES = [
  [2, /\brm\s+(-\w*\s+)*-\w*[rf]|\brmdir\s+\/s|\bdel\s+.*\/[sq]|Remove-Item\b.*-(Recurse|Force)|\bshred\b/i, 'deletes files for good, not into the bin'],
  [2, /\b(mkfs|diskpart|fdisk)\b|Format-Volume|\bdd\s+if=/i, 'can wipe a whole drive'],
  [2, /(curl|wget|iwr|Invoke-WebRequest|irm)\b[^\n]*\|\s*(sudo\s+)?(ba|z)?(sh|iex|python|node)|\biex\b/i, 'downloads a program and runs it straight away'],
  [2, /git\s+push\s+.*(--force|-f\b)|git\s+reset\s+--hard|git\s+clean\s+-\w*f/i, 'throws away work in Git that may exist nowhere else'],
  [2, /\bDROP\s+(TABLE|DATABASE)|\bTRUNCATE\b|DELETE\s+FROM\s+\w+\s*(;|$)/i, 'deletes data from a database'],
  [2, /\b(sudo|runas)\b|Set-ExecutionPolicy|\breg\s+(add|delete)|\bchmod\s+(-R\s+)?777/i, 'changes your system with full rights'],
  [2, /\b(shutdown|Stop-Computer|Restart-Computer)\b/i, 'turns the computer off or restarts it'],
  [1, /git\s+push/i, 'uploads your commits, so others may see them'], [1, /git\s+(commit|merge|rebase|checkout|switch|stash)/i, 'changes the state of your Git project'],
  [1, /\b(npm|pnpm|yarn|bun|pip3?|uv|cargo|winget|choco|brew|apt(-get)?)\s+(i|install|add|ci|remove|uninstall)\b/i, 'installs or removes programs or parts of one'],
  [1, /\b(kill|pkill|taskkill|Stop-Process)\b/i, 'ends running programs'], [1, /\b(mv|move|ren|cp|copy|mkdir|touch|tee|Set-Content|Out-File|New-Item|Move-Item|Copy-Item|sed\s+-i)\b|[^0-9&=-]>{1,2}\s*[^&\s]/i, 'creates, moves or overwrites files'],
  [1, /\b(curl|wget|ssh|scp|rsync|iwr|irm|Invoke-WebRequest)\b/i, 'talks to another computer'], [1, /\b(node|python3?|py|npx|npm\s+(run|test|start)|make|docker|deno|bun)\b/i, 'runs a program'],
];
export function risk(name, what) {
  if (EDITS.test(name)) return { level: /(^|[\\/])(\.env|\.ssh|\.gitconfig|hosts|settings\.json)/i.test(what) ? 2 : 1, text: `${name === 'Write' ? 'writes' : 'changes'} the file ${basename(what)}` };
  if (name === 'WebFetch') return { level: 0, text: 'reads a web page' }; if (/^mcp__/.test(name)) return { level: 1, text: `uses your connection "${name.split('__')[1]}"` };
  for (const [level, re, text] of RULES) if (re.test(what)) return { level, text }; return { level: 0, text: 'looks things up, as far as I can tell' };
}
export const readJson = (f, or) => { try { return JSON.parse(readFileSync(f, 'utf8')); } catch { return or; } };
