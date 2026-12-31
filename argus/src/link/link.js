import { markdown } from './markdown.js';
import { Mic } from './mic.js';
import { PALETTES, FORMS, RENDERS, EFFECTS } from '../eye/looks.js';
const $ = id => document.getElementById(id), send = m => window.link.send(m);
const el = (t, p = {}, ...k) => { const e = Object.assign(document.createElement(t), p); e.append(...k); return e; };
let st = null, up = false, busy = false, live = null, liveText = '', permits = [];
const mic = new Mic(), log = $('log');

// ---------- transcript ----------
const atEnd = () => log.scrollHeight - log.scrollTop - log.clientHeight < 90, down = f => { if (f) log.scrollTop = log.scrollHeight; };
function put(node) { const f = atEnd(); live ? live.before(node) : log.append(node); down(f); }
function endLive() { live?.remove(); live = null; liveText = ''; }
function add(m) {
  if (m.k === 'you') { put(el('div', { className: 'you', textContent: m.text + (m.see ? '\n[with a look at your screen]' : '') })); log.scrollTop = log.scrollHeight; }
  if (m.k === 'route') put(el('div', { className: 'meta' }, el('em', { textContent: m.label }), ` answers: ${m.why}${m.agent && m.agent !== 'none' ? `. Specialist: ${m.agent}` : ''}`));
  if (m.k === 'step') put(el('div', { className: 'step' + (m.sub ? ' sub' : ''), textContent: m.text }));
  if (m.k === 'info') { endLive(); put(el('div', { className: 'info', textContent: m.text })); }
  if (m.k === 'argus') { endLive(); const d = el('div', { className: 'argus' }); d.append(markdown(m.text)); put(d); put(el('div', { className: 'meta', textContent: m.label + (m.ms ? `, ${(m.ms / 1000).toFixed(1)} s` : '') })); }
  if (m.k === 'fail') { endLive(); const d = el('div', { className: 'fail', textContent: m.message }); if (m.code === 'login') d.append(el('br'), el('button', { textContent: 'Connect Claude', onclick: () => send({ t: 'login' }) })); put(d); }
}
let paint = 0;
function delta(t) { if (!live) { live = el('div', { className: 'argus live' }); log.append(live); } liveText += t; paint ||= requestAnimationFrame(() => { paint = 0; if (!live) return; const f = atEnd(); live.replaceChildren(markdown(liveText)); down(f); }); }
let tt; const toast = s => { $('toast').textContent = s; $('toast').classList.add('show'); clearTimeout(tt); tt = setTimeout(() => $('toast').classList.remove('show'), 4500); };

// ---------- permission ----------
function drawPermit() {
  const p = permits[0], box = $('permit'); box.hidden = !p; if (!p) return;
  const act = (label, ok, always) => el('button', { textContent: label, onclick: () => { send({ t: 'permit', id: p.id, ok, always }); permits = permits.filter(x => x !== p); drawPermit(); } });
  box.replaceChildren(el('h3', { textContent: `May I? ARGUS ${p.what}` }), el('pre', { textContent: p.detail + (p.body ? '\n\n' + p.body : '') }), el('div', { className: 'acts' }, act('Allow', true), ...(p.always ? [act('Allow for this conversation', true, true)] : []), act('Refuse', false)));
  box.querySelector('.acts button:last-child').focus();
}

// ---------- talking ----------
let rec = null, lid = .06, want = .06, lvl = 0;
async function open() {
  if (rec) return; if (!up) return toast('The eye is not running.');
  if (!st.voiceReady) { if (st.installing === null) { panel(true); toast('It needs its voice pack before it can hear you.'); } return; }
  const job = rec = { ok: false, cancel: false };
  try { await mic.start(v => { lvl = v; send({ t: 'level', v }); }); } catch { rec = null; return toast('No microphone. Check that it is plugged in and allowed.'); }
  if (job.cancel) { await mic.stop(); rec = null; return; }
  job.ok = true; job.timer = setTimeout(shut, 120000); want = 1; $('talk').classList.add('open'); $('talklabel').textContent = 'It is listening'; send({ t: 'mic', on: true });
}
async function shut() {
  const job = rec; if (!job) return; if (!job.ok) { job.cancel = true; return; }
  clearTimeout(job.timer); want = .06; lvl = 0; $('talk').classList.remove('open'); send({ t: 'level', v: 0 }); send({ t: 'mic', on: false }); job.ok = false;
  const { pcm, seconds } = await mic.stop(); rec = null;
  if (seconds < .35) { $('talklabel').textContent = 'Hold to speak'; return toast('Hold the eye while you speak.'); }
  $('talklabel').textContent = 'Making out your words'; send({ t: 'heard', pcm, see: $('see').checked });
}
const T = $('talk'); T.addEventListener('pointerdown', e => { if (e.button) return; T.setPointerCapture(e.pointerId); open(); }); T.addEventListener('pointerup', shut); T.addEventListener('pointercancel', shut);
T.addEventListener('keydown', e => { if ((e.key === ' ' || e.key === 'Enter') && !e.repeat) { e.preventDefault(); open(); } }); T.addEventListener('keyup', e => { if (e.key === ' ' || e.key === 'Enter') { e.preventDefault(); shut(); } });
let mx = 0, my = 0; addEventListener('pointermove', e => { const b = T.getBoundingClientRect(); mx = Math.max(-1, Math.min(1, (e.clientX - b.x - b.width / 2) / 200)); my = Math.max(-1, Math.min(1, (e.clientY - b.y - b.height / 2) / 300)); });
let blinkAt = 3e3, drawn = ''; requestAnimationFrame(function f(t) {
  requestAnimationFrame(f); let w = want > .5 ? .9 + .1 * lvl : busy ? .34 : T.matches(':hover') ? .55 : .16; if (t > blinkAt) { w = 0; if (t > blinkAt + 110) blinkAt = t + 2500 + Math.random() * 6000; }
  lid += (w - lid) * .22; const u = -52 * lid - 1, d = 40 * lid + 4, p = `M-100 6C-60 ${u * 1.28} 40 ${u * 1.36} 100 -6C50 ${d * 1.3} -50 ${d * 1.3} -100 6Z`, key = p + mx + my + lvl; if (key === drawn) return; drawn = key;
  $('clip').setAttribute('d', p); $('edge').setAttribute('d', p); $('iris').setAttribute('transform', `translate(${mx * 34} ${my * 9 - 2})`); $('pupil').setAttribute('r', 11 + 13 * lvl);
});

// ---------- writing ----------
const text = $('text'), grow = () => { text.style.height = 'auto'; text.style.height = Math.min(150, text.scrollHeight + 2) + 'px'; };
function submit(s = text.value) { s = s.trim(); if (!s) return; if (!up) return toast('The eye is not running.'); if (busy) return toast('It is still busy. Press Stop first.'); send({ t: 'ask', text: s, see: $('see').checked }); $('see').checked = false; if (s === text.value.trim()) { text.value = ''; grow(); } }
text.addEventListener('input', grow); text.addEventListener('keydown', e => { if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) { e.preventDefault(); submit(); } });
$('form').addEventListener('submit', e => { e.preventDefault(); submit(); }); $('stop').onclick = () => send({ t: 'stop' }); $('fresh').onclick = () => send({ t: 'new' });
$('brain').onchange = e => send({ t: 'set', patch: { brain: e.target.value } }); $('gear').onclick = () => panel($('panel').hidden);

// ---------- shape it ----------
function panel(show) { $('panel').hidden = !show; $('gear').setAttribute('aria-expanded', show); if (show) drawPanel(); }
function drawPanel() {
  if (!st || $('panel').hidden) return; const s = st.settings, set = patch => send({ t: 'set', patch });
  const row = (name, ...k) => el('div', { className: 'row' }, el('span', { textContent: name }), el('div', {}, ...k)), hint = t => el('small', { textContent: t });
  const chips = (list, on, click, deco) => { const c = el('div', { className: 'chips' }); for (const [v, label = v] of list) { const b = el('button', { onclick: () => click(v) }); if (deco) b.append(deco(v)); b.append(label); if (on !== undefined) b.setAttribute('aria-pressed', v === on); c.append(b); } return c; };
  const one = l => l.map(v => [v]), yn = [[true, 'on'], [false, 'off']];
  const swatch = v => { const i = el('i', { className: 'sw' }); i.style.background = `rgb(${PALETTES[v].tone.map(x => x * 255).join(' ')})`; return i; };
  const range = (key, min, max, step) => { const r = el('input', { type: 'range', min, max, step, value: s[key], onchange: () => set({ [key]: +r.value }) }); r.setAttribute('aria-label', key); return r; };
  const voice = st.voiceReady ? chips(yn, s.voice, v => set({ voice: v })) : st.installing !== null ? el('progress', { value: st.installing, max: 1 }) : el('button', { textContent: `Get the voice pack (${st.voiceMb} MB)`, onclick: () => send({ t: 'install' }) });
  const f = document.activeElement?.textContent, y = $('panel').scrollTop;
  $('panel').replaceChildren(
    row('Tone', chips(one(Object.keys(PALETTES)), s.palette, v => set({ palette: v }), swatch)), row('Form', chips(one(FORMS), s.form, v => set({ form: v }))), row('Drawn as', chips(one(RENDERS), s.render, v => set({ render: v }))),
    row('Make it', chips(one(EFFECTS), undefined, name => send({ t: 'effect', name }))), row('Size', range('width', 200, 1400, 10)), row('Detail', range('density', 60, 320, 5)), row('Void', chips(yn, s.backing, v => set({ backing: v })), hint('A black window behind the eye.')),
    row('Voice', voice, hint(st.voiceReady ? 'Speech runs on this computer. Only the words go to Claude.' : 'Needed for the hold-to-speak eye and for hearing it talk. Works offline afterwards.')),
    row('Mutters', chips(one(['silent', 'rare', 'often']), s.chatter, v => set({ chatter: v }))), row('Notices', chips(yn, s.awareness, v => set({ awareness: v })), hint('Which app is in front, by name. The name is also sent along with your messages. Never titles or keystrokes.')),
    row('Works in', el('button', { textContent: s.workspace, onclick: () => send({ t: 'folder' }) })), row('File edits', chips([['ask', 'ask me'], ['edits', 'allow there']], s.trust, v => set({ trust: v })), hint('"Allow there" covers creating, changing, moving and deleting files in that folder. Any other command that changes something still needs your yes.')),
    row('Extras', chips(yn, s.extras, v => set({ extras: v })), hint('Also use your own Claude Code agents, skills and plugins for bigger jobs. Your saved Claude Code permissions then apply too.')));
  $('panel').scrollTop = y; if (f) [...$('panel').querySelectorAll('button')].find(b => b.textContent === f)?.focus();
}

// ---------- the nerve ----------
const NAMES = { idle: 'watching', thinking: 'thinking', listening: 'listening', asking: 'wants permission' };
function setBusy(b, state) { busy = b; $('stop').hidden = !b; $('send').hidden = b; $('status').textContent = up ? NAMES[state] || state : 'no pulse. Start the eye.'; if (!b && live && !liveText) endLive(); }
const on = {
  up() { up = true; }, down() { up = false; permits = []; drawPermit(); setBusy(false, ''); },
  status(m) { up = true; const fresh = st && !st.voiceReady && m.voiceReady; st = m; $('brain').value = m.settings.brain; const p = PALETTES[m.settings.palette], c = a => a.map(v => Math.round(v * 255)).join(' ');
    document.documentElement.style.setProperty('--tone', c(p.tone)); document.documentElement.style.setProperty('--pale', c(p.pale)); setBusy(m.busy, m.state); if (fresh) toast('It can hear you now.'); drawPanel(); },
  history(m) { endLive(); log.replaceChildren(); m.log.forEach(add); log.scrollTop = log.scrollHeight; }, log(m) { add(m.m); }, delta(m) { delta(m.text); }, busy(m) { setBusy(m.busy, m.state); },
  permit(m) { permits.push(m.p); drawPermit(); }, 'permit-gone'(m) { permits = permits.filter(p => p.id !== m.id); drawPermit(); }, toast(m) { toast(m.text); if (/ear failed/.test(m.text)) $('talklabel').textContent = 'Hold to speak'; },
  transcript(m) { $('talklabel').textContent = 'Hold to speak'; const t = m.text.replace(/^[\s[(]*(blank_audio|music|silence)[\s\])]*$/i, '').trim(); if (!t) return toast('I heard nothing I could use.'); if (busy) { text.value = t; grow(); return toast('Still busy. I wrote it down for you.'); } submit(t); },
  talk() { rec ? shut() : open(); }, focus() { text.focus(); },
};
window.link.on(m => on[m.t]?.(m)); send({ t: 'ready' });
