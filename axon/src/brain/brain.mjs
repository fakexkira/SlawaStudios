import { homedir } from 'node:os';
import { EventEmitter } from 'node:events';
import { mkdirSync, readFileSync, existsSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { randomUUID } from 'node:crypto';
import { z } from 'zod';
import * as sdk from '@anthropic-ai/claude-agent-sdk';
import { HOME, writePrivate } from '../shared/settings.mjs';
import { route, deeper, TIERS, JUDGE, MODELS } from './router.mjs';
import { PERSONA, TIER_NOTES, SPECIALISTS, ESCALATE, nudge } from './persona.mjs';
import { TONES, MOODS, EFFECTS } from '../eye/looks.js';

const MEMORY = join(HOME, 'memory.json');
const env = () => ({ ...process.env, CLAUDE_AGENT_SDK_CLIENT_APP: 'axon/2.0.0' });
const clip = (s, n) => (s = String(s ?? '').replace(/\s+/g, ' ').trim()).length > n ? s.slice(0, n - 1) + '…' : s;

// One plain line per tool call, for the console.
export function describe(name, i = {}) {
  const short = name.replace(/^mcp__\w+?__/, '');
  switch (name) {
    case 'mcp__axon__terminal': return `runs: ${clip(i.description || i.command, 110)}`;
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

// Emits: route, delta, action, acted, permit, permit-gone, done, fail, eye, remind, idle
// terminal({ command, description, seconds, background }) -> { code, output, note } runs a command where the person can see it.
export class Brain extends EventEmitter {
  constructor(settings, { query = sdk.query, terminal = async () => ({ code: 1, output: 'no terminal' }), alone = null } = {}) {
    super(); this.settings = settings; this.query = query; this.terminal = terminal; this.alone = alone;   // alone: 'all' | 'none', what it may do when nobody is there to ask
    this.pending = new Map(); this.lastTier = null; this.session = null;
    this.memory = []; for (const f of [join(homedir(), '.argus', 'memory.json'), MEMORY]) try { this.memory = JSON.parse(readFileSync(f, 'utf8')); } catch { /* nothing remembered there */ }      // it keeps what it knew when it was called ARGUS
    if (!Array.isArray(this.memory)) this.memory = [];
  }
  get busy() { return !!this.abort; }
  reset() { this.stop(); this.session = null; this.lastTier = null; }
  stop() { this.abort?.abort(); for (const id of [...this.pending.keys()]) this.permit(id, false); }
  permit(id, ok, always = false) {
    const p = this.pending.get(id); if (!p) return; if (ok && always) { this.free = true; setImmediate(() => { for (const k of [...this.pending.keys()]) this.permit(k, true); }); }
    this.pending.delete(id); this.emit('permit-gone', id);
    p.resolve(ok
      ? { behavior: 'allow' }
      : { behavior: 'deny', message: 'The person said no. Do not try the same thing another way; explain what you wanted, or continue without it.' });
  }

  #body() {
    const say = text => ({ content: [{ type: 'text', text }] });
    return sdk.createSdkMcpServer({ name: 'body', version: '1.0.0', alwaysLoad: true, tools: [
      sdk.tool('eye_express', 'Change how your eyes look or make them do something. All fields optional.', {
        mood: z.enum(MOODS).optional(), effect: z.enum(EFFECTS).optional(), tone: z.enum(['auto', ...Object.keys(TONES)]).optional().describe('ash neutral grey, bone strange white, slate dark grey, ember dark orange, blood red; stays until changed; auto follows your state'),
        eyes: z.number().int().min(1).max(6).optional().describe('how many eye windows are open'),
      }, async a => { this.emit('eye', a); return say('Your body obeys.'); }),
      sdk.tool('remember', 'Keep one short lasting fact about the person or their projects.', { fact: z.string().min(3).max(300) },
        async ({ fact }) => { this.memory = [...this.memory.filter(m => m !== fact), fact].slice(-60); writePrivate(MEMORY, JSON.stringify(this.memory, null, 1)); return say('Kept.'); }),
      sdk.tool('forget', 'Erase remembered facts containing this text.', { text: z.string().min(2) },
        async ({ text }) => { const n = this.memory.length; this.memory = this.memory.filter(m => !m.toLowerCase().includes(text.toLowerCase())); writePrivate(MEMORY, JSON.stringify(this.memory, null, 1)); return say(`Erased ${n - this.memory.length}.`); }),
      sdk.tool('remind_later', 'Wake up after some minutes and whisper a reminder. Lost if AXON is closed.', { minutes: z.number().min(0.1).max(1440), text: z.string().min(1).max(200) },
        async a => { this.emit('remind', a); return say(`You will wake in ${a.minutes} minutes.`); }),
    ] });
  }

  #hands() {
    const shell = process.platform === 'win32' ? 'PowerShell' : 'sh';
    return sdk.createSdkMcpServer({ name: 'axon', version: '2.0.0', alwaysLoad: true, tools: [
      sdk.tool('terminal', `Run a command (${shell}) in a new terminal window on the person's screen, starting in the workspace folder. Returns its output and exit code. Each call starts fresh: cd does not carry over.`, {
        command: z.string().min(1), description: z.string().max(80).describe('what it does, in a few plain words'), seconds: z.number().min(1).max(1800).optional().describe('time limit, default 120'), background: z.boolean().optional().describe('leave it running in its window and return after a moment'),
      }, async a => { const r = await this.terminal({ ...a, cwd: this.settings.v.workspace }); return { content: [{ type: 'text', text: `${clipEnds(r.output) || '(no output)'}\n[${r.note || `exit code ${r.code}`}]` }], isError: !!r.code }; }),
    ] });
  }

  async judge(text, system = JUDGE) {
    let out = '';
    const abortController = new AbortController(), t = setTimeout(() => abortController.abort(), 12000);
    try {
      for await (const m of this.query({ prompt: `<request>\n${text.slice(0, 4000)}\n</request>`, options: {
        model: MODELS.haiku, effort: 'low', tools: [], settingSources: [], strictMcpConfig: true, systemPrompt: system, persistSession: false, maxTurns: 1, cwd: HOME, env: env(), abortController } }))
        if (m.type === 'assistant') out += m.message.content.filter(b => b.type === 'text').map(b => b.text).join('');
        else if (m.type === 'result') break;
    } finally { clearTimeout(t); }
    return out;
  }

  // images: [{ media_type, data }]
  async ask(text, { images = [], app = '', temper = '', mayRead = [], tier = null, spoken = false } = {}) {
    if (this.busy) throw new Error('busy');
    const s = this.settings.v, abort = this.abort = new AbortController(), t0 = Date.now(); this.free = this.alone === 'all'; this.mayRead = mayRead.map(p => resolve(p));
    try {
      mkdirSync(s.workspace, { recursive: true }); mkdirSync(HOME, { recursive: true });
      const stopped = new Promise(res => abort.signal.addEventListener('abort', () => res(null), { once: true }));   // answer Stop at once; the process winds down behind it
      let r = tier ? { tier, agent: 'none', why: 'as planned' } : await Promise.race([route(text, { images: images.length, lastTier: this.lastTier, brain: s.brain }, q => this.judge(q)), stopped]);
      if (abort.signal.aborted) return this.emit('done', { stopped: true });
      let out = await Promise.race([this.#run(text, r, { images, app, temper, abort, spoken }).catch(e => { if (!abort.signal.aborted) throw e; }), stopped]);
      if (out?.deeper && !abort.signal.aborted) {
        r = deeper(text);
        out = await Promise.race([this.#run(text, r, { images, app, temper, abort, spoken }).catch(e => { if (!abort.signal.aborted) throw e; }), stopped]);
      }
      if (abort.signal.aborted) return this.emit('done', { stopped: true });
      this.lastTier = r.tier === 'simple' ? null : r.tier; if (out.session) this.session = out.session;
      if (out.error) this.emit('fail', out.error);
      else this.emit('done', { text: out.text, tier: r.tier, label: TIERS[r.tier].label, ms: Date.now() - t0 });
    } catch (e) {
      if (abort.signal.aborted) this.emit('done', { stopped: true }); else this.emit('fail', explain(e.message || String(e)));
    } finally { if (this.abort === abort) this.abort = null; this.emit('idle'); }
  }

  async #run(text, r, { images, app, temper, abort, spoken }) {
    const s = this.settings.v, tier = TIERS[r.tier], first = !this.session, light = r.tier === 'simple';
    this.emit('route', { ...r, model: tier.model, label: tier.label });
    const ctx = [spoken && 'they said this aloud and a machine wrote it down: a word that makes no sense was probably another one that sounds alike, also a name or a word from another language. Take the sensible meaning without mentioning it; ask only if acting on a wrong guess would do harm', `now: ${new Date().toString().slice(0, 21)}`, app && s.awareness && `app in front: ${clip(app, 40)}`,
      temper, !this.alone && nudge(r.tier), this.alone && 'nobody is at the computer: do not ask questions, decide sensibly and write down what you decided', r.agent !== 'none' && !light && `suggested specialist: ${r.agent}`,
      first && this.memory.length && `memory notes: ${this.memory.join(' | ')}`].filter(Boolean).join('; ');
    const content = [...images.map(i => ({ type: 'image', source: { type: 'base64', media_type: i.media_type, data: i.data } })),
      { type: 'text', text: `<context>${ctx}. ${TIER_NOTES[r.tier]}</context>\n${text}` }];
    let over; const finished = new Promise(res => { over = res; });
    async function* prompt() { yield { type: 'user', parent_tool_use_id: null, message: { role: 'user', content } }; await finished; }     // stay open: long commands answer through this line
    try { return await this.#stream(this.#query(prompt(), tier, light), light, abort); } finally { over(); }
  }

  #query(prompt, tier, light) {
    const s = this.settings.v;

    const READ = ['Read', 'Glob', 'Grep', 'WebSearch', 'WebFetch'];
    return this.query({ prompt, options: {
      model: tier.model, effort: tier.effort, cwd: s.workspace, env: env(), abortController: this.abort,
      systemPrompt: light ? PERSONA : { type: 'preset', preset: 'claude_code', append: PERSONA },            // small talk does without the manual for coding: quicker, and less like an assistant
      settingSources: s.extras && !light ? ['user', 'project', 'local'] : [], strictMcpConfig: !s.extras || light,
      tools: light ? READ : { type: 'preset', preset: 'claude_code' },
      allowedTools: ['mcp__body', 'WebSearch', 'Agent', 'TodoWrite', 'TaskCreate', 'TaskUpdate', 'TaskList', 'TaskGet'], disallowedTools: ['Bash', 'PowerShell', 'AskUserQuestion', 'EnterPlanMode', 'ExitPlanMode', 'CronCreate', 'ScheduleWakeup'],
      agents: light ? undefined : SPECIALISTS, mcpServers: { body: this.#body(), ...(light ? {} : { axon: this.#hands() }) },
      permissionMode: s.trust === 'edits' ? 'acceptEdits' : 'default', canUseTool: (n, i, o) => this.#mayI(n, i, o),
      includePartialMessages: true, ...(this.session ? { resume: this.session, forkSession: light } : {}),
      maxTurns: light ? 12 : undefined, stderr: d => { this.lastErr = d; },
    } });
  }

  async #stream(q, light, abort) {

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
        for (const b of m.message.content) if (b.type === 'tool_use' && !b.name.startsWith('mcp__body')) this.emit('action', { id: b.id, name: b.name, input: b.input, what: describe(b.name, b.input), sub: !!m.parent_tool_use_id });
        if (m.error) return { session: this.session, error: explain(m.error + ' ' + m.message.content.map(b => b.text || '').join(' ')) };
      } else if (m.type === 'user' && Array.isArray(m.message.content)) {
        for (const b of m.message.content) if (b.type === 'tool_result') this.emit('acted', { id: b.tool_use_id, error: !!b.is_error, text: (typeof b.content === 'string' ? b.content : (b.content || []).filter(x => x.type === 'text').map(x => x.text).join('\n')).slice(0, 12000) });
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
    const yes = { behavior: 'allow' };
    if (this.free || (name === 'Read' && this.mayRead?.includes(resolve(String(input.file_path))))) return Promise.resolve(yes);
    if (this.alone) return Promise.resolve({ behavior: 'deny', message: 'Nobody is here to allow this and you were told to work without permission for it. Do what you can without it and say so in the report.' });
    return new Promise(resolve => {
      const id = randomUUID(); this.pending.set(id, { resolve });
      o.signal?.addEventListener('abort', () => this.permit(id, false), { once: true });
      const detail = input.command || input.file_path || input.url || JSON.stringify(input), body = input.content ?? (input.new_string !== undefined ? `- ${input.old_string}\n+ ${input.new_string}` : '');
      this.emit('permit', { id, tool: name, what: describe(name, input), detail: String(detail).slice(0, 6000), body: String(body).slice(0, 6000), why: o.decisionReason || '' });
    });
  }
}
const clipEnds = (s, n = 24000) => (s = String(s || '').replace(/\x1b\[[0-9;?]*[A-Za-z]|\x1b\][^\x07]*\x07/g, '').trimEnd()).length > n ? `${s.slice(0, n / 3)}\n[... ${s.length - n} characters left out ...]\n${s.slice(-n * 2 / 3)}` : s;

export function explain(msg) {
  msg = String(msg || 'unknown failure');
  if (/authenticat|not logged in|\/login|invalid api key|401|oauth/i.test(msg)) return { code: 'login', message: 'I am not connected to Claude yet. Type /login, sign in, then ask me again.' };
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
