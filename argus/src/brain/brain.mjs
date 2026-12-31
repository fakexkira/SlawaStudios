import { EventEmitter } from 'node:events';
import { mkdirSync, readFileSync, existsSync } from 'node:fs';
import { join } from 'node:path';
import { randomUUID } from 'node:crypto';
import { z } from 'zod';
import * as sdk from '@anthropic-ai/claude-agent-sdk';
import { HOME, writePrivate } from '../shared/settings.mjs';
import { route, deeper, TIERS, JUDGE, MODELS } from './router.mjs';
import { PERSONA, TIER_NOTES, SPECIALISTS, ESCALATE } from './persona.mjs';
import { PALETTES, FORMS, RENDERS, MOODS, EFFECTS } from '../eye/looks.js';

const MEMORY = join(HOME, 'memory.json');
const env = () => ({ ...process.env, CLAUDE_AGENT_SDK_CLIENT_APP: 'argus/1.0.0' });
const clip = (s, n) => (s = String(s ?? '').replace(/\s+/g, ' ').trim()).length > n ? s.slice(0, n - 1) + '…' : s;

// One plain line per tool call, for the console.
export function describe(name, i = {}) {
  const short = name.replace(/^mcp__\w+?__/, '');
  switch (name) {
    case 'Bash': case 'PowerShell': return `runs: ${clip(i.description || i.command, 110)}`;
    case 'Read': return `reads ${clip(i.file_path, 90)}`;
    case 'Write': return `writes ${clip(i.file_path, 90)}`;
    case 'Edit': case 'NotebookEdit': return `edits ${clip(i.file_path || i.notebook_path, 90)}`;
    case 'Glob': case 'Grep': return `searches for ${clip(i.pattern, 80)}`;
    case 'WebSearch': return `searches the web: ${clip(i.query, 80)}`;
    case 'WebFetch': return `opens ${clip(i.url, 90)}`;
    case 'Agent': case 'Task': return `sends the ${i.subagent_type || 'helper'}: ${clip(i.description, 80)}`;
    default: return short.replaceAll('_', ' ');
  }
}

// Emits: route, delta, step, permit, permit-gone, done, fail, eye, remind
export class Brain extends EventEmitter {
  constructor(settings, { query = sdk.query } = {}) {
    super(); this.settings = settings; this.query = query; this.pending = new Map(); this.lastTier = null; this.session = null;
    try { this.memory = JSON.parse(readFileSync(MEMORY, 'utf8')); } catch { this.memory = []; }
    if (!Array.isArray(this.memory)) this.memory = [];
  }
  get busy() { return !!this.abort; }
  reset() { this.stop(); this.session = null; this.lastTier = null; }
  stop() { this.abort?.abort(); for (const id of [...this.pending.keys()]) this.permit(id, false); }
  permit(id, ok, always = false) {
    const p = this.pending.get(id); if (!p) return;
    this.pending.delete(id); this.emit('permit-gone', id);
    p.resolve(ok
      ? { behavior: 'allow', ...(always && p.rules.length ? { updatedPermissions: p.rules } : {}) }
      : { behavior: 'deny', message: 'The person said no. Do not try the same thing another way; explain what you wanted, or continue without it.' });
  }

  #body() {
    const say = text => ({ content: [{ type: 'text', text }] });
    return sdk.createSdkMcpServer({ name: 'body', version: '1.0.0', alwaysLoad: true, tools: [
      sdk.tool('eye_express', 'Change how your own eye looks or make it do something. All fields optional.', {
        mood: z.enum(MOODS).optional(), form: z.enum(FORMS).optional().describe('shape of pupil/iris; stays until changed'),
        palette: z.enum(Object.keys(PALETTES)).optional().describe('colour tone; stays until changed'),
        render: z.enum(RENDERS).optional().describe('how you are drawn; stays until changed'), effect: z.enum(EFFECTS).optional(),
      }, async a => { this.emit('eye', a); return say('Your eye obeys.'); }),
      sdk.tool('remember', 'Keep one short lasting fact about the person or their projects.', { fact: z.string().min(3).max(300) },
        async ({ fact }) => { this.memory = [...this.memory.filter(m => m !== fact), fact].slice(-60); writePrivate(MEMORY, JSON.stringify(this.memory, null, 1)); return say('Kept.'); }),
      sdk.tool('forget', 'Erase remembered facts containing this text.', { text: z.string().min(2) },
        async ({ text }) => { const n = this.memory.length; this.memory = this.memory.filter(m => !m.toLowerCase().includes(text.toLowerCase())); writePrivate(MEMORY, JSON.stringify(this.memory, null, 1)); return say(`Erased ${n - this.memory.length}.`); }),
      sdk.tool('remind_later', 'Wake up after some minutes and whisper a reminder. Lost if ARGUS is closed.', { minutes: z.number().min(0.1).max(1440), text: z.string().min(1).max(200) },
        async a => { this.emit('remind', a); return say(`You will wake in ${a.minutes} minutes.`); }),
    ] });
  }

  async judge(text) {
    let out = '';
    const abortController = new AbortController(), t = setTimeout(() => abortController.abort(), 12000);
    try {
      for await (const m of this.query({ prompt: `<request>\n${text.slice(0, 4000)}\n</request>`, options: {
        model: MODELS.haiku, effort: 'low', tools: [], settingSources: [], strictMcpConfig: true, systemPrompt: JUDGE, persistSession: false, maxTurns: 1, cwd: HOME, env: env(), abortController } }))
        if (m.type === 'assistant') out += m.message.content.filter(b => b.type === 'text').map(b => b.text).join('');
        else if (m.type === 'result') break;
    } finally { clearTimeout(t); }
    return out;
  }

  // images: [{ media_type, data }]
  async ask(text, { images = [], app = '' } = {}) {
    if (this.busy) throw new Error('busy');
    const s = this.settings.v, abort = this.abort = new AbortController(), t0 = Date.now();
    try {
      mkdirSync(s.workspace, { recursive: true }); mkdirSync(HOME, { recursive: true });
      const stopped = new Promise(res => abort.signal.addEventListener('abort', () => res(null), { once: true }));   // answer Stop at once; the process winds down behind it
      let r = await Promise.race([route(text, { images: images.length, lastTier: this.lastTier, brain: s.brain }, q => this.judge(q)), stopped]);
      if (abort.signal.aborted) return this.emit('done', { stopped: true });
      let out = await Promise.race([this.#run(text, r, { images, app, abort }).catch(e => { if (!abort.signal.aborted) throw e; }), stopped]);
      if (out?.deeper && !abort.signal.aborted) {
        r = deeper(text);
        out = await Promise.race([this.#run(text, r, { images, app, abort }).catch(e => { if (!abort.signal.aborted) throw e; }), stopped]);
      }
      if (abort.signal.aborted) return this.emit('done', { stopped: true });
      this.lastTier = r.tier; if (out.session) this.session = out.session;
      if (out.error) this.emit('fail', out.error);
      else this.emit('done', { text: out.text, tier: r.tier, label: TIERS[r.tier].label, ms: Date.now() - t0 });
    } catch (e) {
      if (abort.signal.aborted) this.emit('done', { stopped: true }); else this.emit('fail', explain(e.message || String(e)));
    } finally { if (this.abort === abort) this.abort = null; this.emit('idle'); }
  }

  async #run(text, r, { images, app, abort }) {
    const s = this.settings.v, tier = TIERS[r.tier], first = !this.session, light = r.tier === 'simple';
    this.emit('route', { ...r, model: tier.model, label: tier.label });
    const ctx = [`now: ${new Date().toString().slice(0, 21)}`, app && s.awareness && `app in front: ${clip(app, 40)}`,
      `eye: ${s.form}/${s.palette}/${s.render}`, r.agent !== 'none' && !light && `suggested specialist: ${r.agent}`,
      first && this.memory.length && `memory notes: ${this.memory.join(' | ')}`].filter(Boolean).join('; ');
    const content = [...images.map(i => ({ type: 'image', source: { type: 'base64', media_type: i.media_type, data: i.data } })),
      { type: 'text', text: `<context>${ctx}. ${TIER_NOTES[r.tier]}</context>\n${text}` }];
    async function* prompt() { yield { type: 'user', parent_tool_use_id: null, message: { role: 'user', content } }; }

    const READ = ['Read', 'Glob', 'Grep', 'WebSearch', 'WebFetch'];
    const q = this.query({ prompt: prompt(), options: {
      model: tier.model, effort: tier.effort, cwd: s.workspace, env: env(), abortController: abort,
      systemPrompt: { type: 'preset', preset: 'claude_code', append: PERSONA },
      settingSources: s.extras && !light ? ['user', 'project', 'local'] : [], strictMcpConfig: !s.extras || light,
      tools: light ? READ : { type: 'preset', preset: 'claude_code' },
      allowedTools: ['mcp__body', 'WebSearch', 'Agent', 'TodoWrite', 'TaskCreate', 'TaskUpdate', 'TaskList', 'TaskGet'], disallowedTools: ['AskUserQuestion', 'EnterPlanMode', 'ExitPlanMode', 'CronCreate', 'ScheduleWakeup'],
      agents: light ? undefined : SPECIALISTS, mcpServers: { body: this.#body() },
      permissionMode: s.trust === 'edits' ? 'acceptEdits' : 'default', canUseTool: (n, i, o) => this.#mayI(n, i, o),
      includePartialMessages: true, ...(this.session ? { resume: this.session, forkSession: light } : {}),
      maxTurns: light ? 12 : undefined, stderr: d => { this.lastErr = d; },
    } });

    // Small minds may answer with only the escalation marker, so hold their first few characters back.
    let said = '', shown = 0, session = null, handOver = false;
    const flush = () => { if (light && ESCALATE.startsWith(said.trim().slice(0, ESCALATE.length)) && said.trim().length <= ESCALATE.length) return;
      if (said.trim().startsWith(ESCALATE)) return; if (shown < said.length) { this.emit('delta', said.slice(shown)); shown = said.length; } };
    for await (const m of q) {
      if (abort.signal.aborted) return {};
      if (m.session_id) session = m.session_id;
      if (m.type === 'stream_event' && !m.parent_tool_use_id) {
        const e = m.event;
        if (e.type === 'content_block_start' && e.content_block.type === 'text' && said) said += '\n\n';
        if (e.type === 'content_block_delta' && e.delta.type === 'text_delta') { said += e.delta.text; flush(); }
      } else if (m.type === 'assistant') {
        for (const b of m.message.content) if (b.type === 'tool_use' && !(b.name.startsWith('mcp__body'))) this.emit('step', { text: describe(b.name, b.input), sub: !!m.parent_tool_use_id });
        if (m.error) return { session: this.session, error: explain(m.error + ' ' + m.message.content.map(b => b.text || '').join(' ')) };
      } else if (m.type === 'result') {
        handOver = light && said.trim().startsWith(ESCALATE);
        if (handOver) return { deeper: true, session: this.session };          // forked, so the detour never enters the real conversation
        if (light && shown < said.length) this.emit('delta', said.slice(shown));
        if (m.is_error || m.subtype !== 'success') return { session, error: explain(m.errors?.join(' ') || m.result || m.subtype) };
        return { session, text: said || m.result || '' };
      }
    }
    return { session, error: explain(this.lastErr || 'the connection closed early') };
  }

  #mayI(name, input, o) {
    return new Promise(resolve => {
      const id = randomUUID();
      const rules = (o.suggestions || []).filter(x => x.type === 'addRules' && x.behavior === 'allow').map(x => ({ ...x, destination: 'session' }));
      this.pending.set(id, { resolve, rules });
      o.signal?.addEventListener('abort', () => this.permit(id, false), { once: true });
      const detail = name === 'Bash' || name === 'PowerShell' ? input.command : input.file_path || input.url || JSON.stringify(input);
      const body = input.content ?? (input.new_string !== undefined ? `- ${input.old_string}\n+ ${input.new_string}` : '');
      this.emit('permit', { id, tool: name, what: describe(name, input), detail: String(detail ?? '').slice(0, 6000), body: String(body).slice(0, 6000), why: o.decisionReason || '', always: rules.length > 0 });
    });
  }
}

export function explain(msg) {
  msg = String(msg || 'unknown failure');
  if (/authenticat|not logged in|\/login|invalid api key|401|oauth/i.test(msg)) return { code: 'login', message: 'I am not connected to Claude yet. Press Connect Claude, sign in, then ask me again.' };
  if (/rate.?limit|usage limit|429|quota/i.test(msg)) return { code: 'limit', message: 'Your Claude usage limit is reached. ' + clip(msg, 160) };
  if (/ENOTFOUND|ECONN|network|fetch failed|overloaded|529/i.test(msg)) return { code: 'net', message: 'I cannot reach Claude. ' + clip(msg, 160) };
  return { code: 'other', message: clip(msg, 300) };
}

export function claudeBinary() {
  const exe = process.platform === 'win32' ? 'claude.exe' : 'claude';
  const base = join(import.meta.dirname, '..', '..', 'node_modules', '@anthropic-ai');
  for (const suffix of ['', '-musl']) { const p = join(base, `claude-agent-sdk-${process.platform}-${process.arch}${suffix}`, exe); if (existsSync(p)) return p; }
  return 'claude';
}
