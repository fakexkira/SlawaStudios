import { frame as eyeFrame, mind, setTone, setWindow, setCursor, write, fps } from './eye.js';
import * as scope from './scope.js';
import { stare } from './game.js';
const $ = s => document.querySelector(s), feed = scope.feed;
export function h(tag, p = {}, ...kids) { const e = document.createElement(tag); for (const [k, v] of Object.entries(p)) { if (v === undefined || v === false || v === null) continue; if (k.startsWith('on')) e[k] = v; else if (k === 'value') e.value = v; else e.setAttribute(k, v === true ? '' : v); } e.append(...kids.flat().filter(x => x !== null && x !== undefined && x !== false)); return e; }
const send = m => fetch('/do', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify(m) }).catch(() => {}), cmd = text => send({ t: 'cmd', text });
history.replaceState(null, '', '/'); history.scrollRestoration = 'manual';
const big = n => n >= 1e6 ? (n / 1e6).toFixed(1) + 'M' : n >= 1e3 ? Math.round(n / 1e3) + 'k' : String(Math.round(n || 0)), span = m => m < 60 ? `${Math.max(0, Math.round(m))} min` : m < 2880 ? `${Math.floor(m / 60)} h ${Math.round(m % 60)} min` : `${Math.round(m / 1440)} days`, clock = t => { const d = new Date(t), today = new Date().toDateString() === d.toDateString(), s = d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }); return today ? s : d.toLocaleDateString([], { weekday: 'short' }) + ' ' + s; };
const model = m => m.replace(/^claude-/, '').replace(/\[.*$/, '').replace(/-(\d+)-(\d+).*$/, ' $1.$2').replace(/^\w/, c => c.toUpperCase());
const copy = async (text, b) => { let ok = true; try { await navigator.clipboard.writeText(text); } catch { ok = false; } const was = b.textContent; b.textContent = ok ? 'Copied' : 'Not copied'; setTimeout(() => { b.textContent = was; }, 1400); };

// ---------- tabs ----------
const TABS = { now: 'Now', tasks: 'Tasks', axon: 'AXON', scope: 'Scope', play: 'Play' }, page = {}, nav = $('nav'), main = $('main'); let tab = 'now';
for (const [k, name] of Object.entries(TABS)) { nav.append(h('button', { role: 'tab', id: 't-' + k, 'aria-controls': 'p-' + k, onclick: () => go(k) }, name)); main.append(page[k] = h('div', { role: 'tabpanel', id: 'p-' + k, 'aria-labelledby': 't-' + k })); }
nav.onkeydown = e => { const l = Object.keys(TABS), i = l.indexOf(tab), d = { ArrowRight: 1, ArrowLeft: -1 }[e.key]; if (d) { go(l[(i + d + l.length) % l.length]); $('#t-' + tab).focus(); } };
function go(k) { if (tab === 'play' && k !== 'play') game?.leave(); tab = k; for (const n of Object.keys(TABS)) { page[n].hidden = n !== k; const b = $('#t-' + n); b.setAttribute('aria-selected', n === k); b.tabIndex = n === k ? 0 : -1; } try { localStorage.tab = k; } catch { /* fine */ } }

// ---------- now ----------
const box = (el = page.now) => { const s = h('section'); el.append(s); return s; }, was = new WeakMap(), fill = (el, key, ...kids) => { const k = JSON.stringify(key); if (was.get(el) === k) return; was.set(el, k); el.replaceChildren(...kids.flat().filter(Boolean)); };
const guard = box(), session = box(), limits = box(); page.now.append(h('div', { class: 'pair' }, scope.globe(150), scope.dial(150))); const machine = box(); machine.append(h('h2', {}, 'This computer', h('small', { id: 'mem' })), scope.cores()); page.now.append(scope.pulse());
let sessions = [], shown = 0;
const WORDS = ['Only looks', 'Changes something', 'Careful'], cls = l => ['', 'hot', 'bad'][l] || '';
function drawLive() {
  const s = sessions[Math.min(shown, sessions.length - 1)], wait = sessions.flatMap(q => q.pending.map(p => ({ ...p, from: q.title }))); feed.hot = !!wait.length;
  guard.hidden = !wait.length; fill(guard, wait, h('h2', {}, 'Waiting for you, or still running'), wait.map(p => h('div', { class: 'guard l' + p.why.level }, h('div', {}, h('b', { class: cls(p.why.level) }, WORDS[p.why.level] + ': '), p.why.more || `This ${p.why.text}.`, p.why.asking ? h('span', { class: 'low' }, ' Reading it more closely...') : ''), h('code', {}, p.what), sessions.length > 1 ? h('div', { class: 'low cut' }, 'In: ' + p.from) : '')));
  if (!s) return fill(session, 'none', h('h2', {}, 'No Claude Code session on this computer yet'), h('p', { class: 'low' }, 'Start one in the Code tab with "Local" chosen and it shows up here: what it does, which files it touches, how full its memory is. Normal chats and cloud sessions do not leave that on your computer, so I cannot see inside them.'));
  const full = s.context / s.window * 100, most = Math.max(1, ...s.tools.map(t => t[1])), peak = Math.max(1, ...s.bins);
  fill(session, [s, shown, sessions.length], h('h2', {}, h('span', { class: 'cut' }, s.title), h('small', { class: s.busy ? 'hot' : '' }, s.busy ? 'working' : 'waiting')),
    sessions.length > 1 && h('div', { class: 'row', style: 'margin:-2px 0 6px' }, h('button', { onclick: () => { shown = (shown + 1) % sessions.length; drawLive(); } }, 'Next session'), h('span', { class: 'low' }, `${Math.min(shown, sessions.length - 1) + 1} of ${sessions.length}`)),
    h('div', { class: 'low cut', style: 'margin-bottom:8px' }, [s.folder, s.model && model(s.model), span(s.minutes)].filter(Boolean).join(', ')),
    h('div', { class: 'facts' }, [[s.turns, 'requests'], [s.calls, 'actions'], [s.failed, 'failed'], [big(s.written), 'tokens written']].map(([a, b]) => h('div', {}, h('span', {}, String(a)), h('span', {}, b)))),
    h('div', { class: 'head', style: 'margin:12px 0 0;font-weight:400' }, 'Memory in use', h('small', { class: 'n' }, `${big(s.context)} of ${big(s.window)}`)), h('div', { class: 'bar ' + (full > 85 ? 'bad' : full > 65 ? 'hot' : '') }, h('i', { style: `width:${Math.min(100, full)}%` })),
    h('div', { style: 'display:flex;align-items:flex-end;gap:2px;height:30px;margin-top:10px', role: 'img', 'aria-label': 'Actions per minute in the last half hour' }, s.bins.map(b => h('div', { style: `flex:1;height:${b ? 12 + b / peak * 88 : 4}%;background:${b ? '#a9abb0' : '#232428'}` }))), h('div', { class: 'low', style: 'font-size:12px;margin-top:3px' }, 'Actions in the last 30 minutes'),
    s.tools.length > 0 && h('div', { class: 'list', style: 'margin-top:12px' }, s.tools.map(([n, c]) => h('div', {}, h('span', { class: 'cut', style: 'width:110px' }, n), h('div', { class: 'bar grow' }, h('i', { style: `width:${c / most * 100}%` })), h('span', { class: 'n' }, String(c))))),
    s.files.length > 0 && h('div', { class: 'list', style: 'margin-top:12px' }, h('div', { class: 'low' }, 'Files it changed last'), s.files.map(([f, n]) => h('div', {}, h('span', { class: 'cut grow' }, f), h('span', { class: 'n low' }, `${n}x`)))));
}
let lim = null; function drawLimits() {
  if (!lim) return fill(limits, 0, h('h2', {}, 'Plan limits'), h('p', { class: 'low' }, 'Asking Claude how much is left.')); if (!lim.list.length) return fill(limits, 1, h('h2', {}, 'Plan limits', h('button', { onclick: () => send({ t: 'limits' }) }, 'Try again')), h('p', { class: 'low' }, 'I could not get them. AXON has to be signed in with your Claude plan: type /login below.'));
  fill(limits, [lim, Math.floor(Date.now() / 6e4)], h('h2', {}, 'Plan limits', h('small', {}, `as of ${clock(lim.at)}`)), lim.list.map(l => { const start = l.reset - (l.k === 'five_hour' ? 5 * 36e5 : 7 * 864e5), gone = l.reset ? Math.max(0, Math.min(100, (Date.now() - start) / (l.reset - start) * 100)) : 0;
    return h('div', { style: 'margin-bottom:10px' }, h('div', { class: 'row' }, h('span', { class: 'grow' }, l.k === 'five_hour' ? '5 hours' : 'Week'), h('span', { class: 'n' }, `${Math.round(l.percent)}%`)), h('div', { class: 'bar ' + (l.full ? 'bad' : l.hits ? 'hot' : '') }, h('i', { style: `width:${Math.min(100, l.percent)}%` }), gone ? h('b', { style: `left:${gone}%`, title: 'How much of the time has passed' }) : ''),
      h('div', { class: l.full ? 'bad' : l.hits ? 'hot' : 'low' }, l.full ? `Used up. Back at ${clock(l.reset)}.` : l.hits ? `At this pace it is used up at ${clock(l.hits)}, ${span((l.reset - l.hits) / 6e4)} before the reset.` : l.reset ? `Lasts until the reset at ${clock(l.reset)}.` : 'Not started yet.')); }));
}
setInterval(drawLimits, 3e4); drawLive(); drawLimits();

// ---------- tasks ----------
const board = box(page.tasks), ready = box(page.tasks), taskIn = h('input', { class: 'grow', placeholder: 'Something to do later', 'aria-label': 'New task' }), promptIn = h('input', { class: 'grow', placeholder: 'A sentence you use often', 'aria-label': 'New ready-made prompt' }), taskList = h('div'), promptList = h('div'), all = h('button', {});
const adder = (input, t) => h('form', { class: 'row', style: 'flex-wrap:nowrap', onsubmit: e => { e.preventDefault(); if (input.value.trim()) send({ t, text: input.value }); input.value = ''; } }, input, h('button', {}, 'Add'));
board.append(h('h2', {}, 'Tasks', all), adder(taskIn, 'task-add'), taskList); ready.append(h('h2', {}, 'Ready-made prompts', h('small', {}, 'Copy puts it on the clipboard for Claude')), adder(promptIn, 'prompt-add'), promptList); page.tasks.append(scope.terrain(110));
function drawLists(m) {
  const left = m.tasks.filter(t => t.state === 'open').length; all.textContent = m.chain ? 'Stop after this one' : 'Do them all'; all.disabled = !m.chain && !left; all.onclick = () => send({ t: 'task-all', on: !m.chain });
  fill(taskList, m.tasks, m.tasks.length ? m.tasks.map(t => h('div', { class: 'row task ' + t.state, style: 'flex-wrap:nowrap' }, h('p', {}, t.text, t.state === 'failed' ? h('span', { class: 'bad' }, ' (did not finish)') : ''), t.state !== 'doing' && [t.state !== 'done' && h('button', { onclick: () => send({ t: 'task-run', id: t.id }), title: 'AXON does it now' }, 'Do it'), h('button', { onclick: e => copy(t.text, e.target), title: 'Copy it, then paste it into Claude' }, 'Copy'), h('button', { onclick: () => send({ t: 'task-done', id: t.id }) }, t.state === 'done' ? 'Reopen' : 'Done'), h('button', { 'aria-label': 'Delete task', title: 'Delete', onclick: () => send({ t: 'task-drop', id: t.id }) }, 'x')])) : h('p', { class: 'low', style: 'padding-top:8px' }, 'Nothing here. Write tasks down and AXON does them one after another.'));
  fill(promptList, m.prompts, m.prompts.map(p => h('div', { class: 'row task', style: 'flex-wrap:nowrap' }, h('p', {}, p), h('button', { onclick: () => send({ t: 'line', text: p }) }, 'Ask AXON'), h('button', { onclick: e => copy(p, e.target) }, 'Copy'), h('button', { 'aria-label': 'Delete prompt', title: 'Delete', onclick: () => send({ t: 'prompt-drop', text: p }) }, 'x'))));
}

// ---------- AXON ----------
const remote = box(page.axon), goal = h('input', { class: 'grow', placeholder: 'write my essay', 'aria-label': 'What to focus on' }), mins = h('input', { type: 'number', min: 5, max: 600, value: 50, style: 'width:64px', 'aria-label': 'Minutes' }), focusRow = h('div'), sets = h('div', { class: 'set' });
remote.append(h('h2', {}, 'AXON on your desktop'), sets); const guardBox = box(page.axon); guardBox.append(h('h2', {}, 'Keep me focused'), focusRow); const fx = box(page.axon); fx.append(h('h2', {}, 'Make it do something'), h('div', { class: 'seg' }, ['blink', 'roll', 'stare', 'glitch', 'dilate', 'scan', 'swarm', 'bleed', 'collapse'].map(n => h('button', { onclick: () => cmd('fx ' + n) }, n[0].toUpperCase() + n.slice(1))))); page.axon.append(scope.memory(110));
const seg = (now, list, f) => h('div', { class: 'seg' }, list.map(([v, name]) => h('button', { class: v === now ? 'on' : '', 'aria-pressed': v === now, onclick: () => f(v) }, name))), yes = (key, now) => seg(now ? 'on' : 'off', [['on', 'On'], ['off', 'Off']], v => cmd(`${key} ${v}`));
function drawSets(s) {
  fill(sets, [s.eyes, s.tone, s.brain, s.voice, s.wake, s.music, s.chatter, s.trust, s.startup, s.pane], ...[['Eyes on screen', seg(s.eyes, [0, 1, 2, 3, 4, 5, 6].map(n => [n, String(n)]), v => cmd('eyes ' + v))], ['Colour', seg(s.tone, [['auto', 'By mood'], ['ash', 'Ash'], ['bone', 'Bone'], ['slate', 'Slate'], ['ember', 'Ember'], ['blood', 'Blood']], v => cmd('tone ' + v))], ['Mind', seg(s.brain, [['auto', 'It decides'], ['haiku', 'Haiku'], ['sonnet', 'Sonnet'], ['opus', 'Opus']], v => cmd('mind ' + v))],
    ['Voice', s.voice === null ? h('button', { onclick: () => cmd('voice install') }, 'Get its voice (about 640 MB, once)') : yes('voice', s.voice)], ['Hears "Axon"', yes('wake', s.wake)], ['Follows music', yes('music', s.music)], ['Remarks', seg(s.chatter, [['silent', 'None'], ['rare', 'Rare'], ['often', 'Often']], v => cmd('mutters ' + v))], ['File changes', seg(s.trust, [['ask', 'Ask me'], ['edits', 'Just do it']], v => cmd('trust ' + v))], ['Starts with PC', yes('startup', s.startup)], ['In Claude\'s own panel', yes('pane', s.pane)]].flatMap(([a, b]) => [h('span', {}, a), b]));
  fill(focusRow, s.focus || 0, s.focus ? h('div', { class: 'row' }, h('span', { class: 'grow hot' }, `Watching over "${s.focus}"`), h('button', { onclick: () => cmd('focus off') }, 'Stop')) : h('form', { class: 'row', style: 'flex-wrap:nowrap', onsubmit: e => { e.preventDefault(); if (goal.value.trim()) cmd(`focus ${goal.value.trim()} for ${+mins.value || 50}m`); } }, goal, mins, h('span', { class: 'low' }, 'min'), h('button', {}, 'Start')));
}

// ---------- scope and play ----------
page.scope.append(h('div', { class: 'pair' }, scope.globe(172), scope.dial(172)), scope.ridges(180), scope.terrain(150), scope.memory(146), scope.cores(40), scope.pulse(40)); const game = stare(page.play, h); page.play.append(scope.ridges(150));
let first = 'now'; try { first = localStorage.tab; } catch { /* fine */ } go(TABS[first] ? first : 'now');

// ---------- questions that need an answer ----------
let card = null, cardAt = 0; const ask = $('#ask');
function drawCard() {
  ask.hidden = !card; if (!card) return; const l = card.permit ? card.why?.level ?? 1 : 0; ask.className = 'l' + l;
  fill(ask, card, h('h2', { id: 'askt' }, card.title), card.permit && h('p', {}, h('b', { class: cls(l) }, WORDS[l] + ': '), card.why?.more || `This ${card.why?.text || 'changes something'}.`, card.why?.asking ? h('span', { class: 'low' }, ' Reading it more closely...') : ''), card.body && h('pre', {}, card.body), h('div', { class: 'row' }, card.options.map(([k, name]) => h('button', { onclick: () => { if (Date.now() - cardAt > 500) send({ t: 'card', id: card.id, key: k }); } }, name[0].toUpperCase() + name.slice(1)))));
}

// ---------- talking ----------
const log = $('#log'), text = $('#text'), mic = $('#mic'), near = () => log.scrollHeight - log.scrollTop - log.clientHeight < 60, down = () => { log.scrollTop = log.scrollHeight; };
function add(kind, s) { const n = near(), e = h('div', { class: kind }, s); log.append(e); while (log.children.length > 160) log.firstChild.remove(); if (n) down(); return e; }
const plain = s => s.replace(/^#{1,4} /gm, '').replace(/\*\*(.+?)\*\*/g, '$1'); let mouth = null;
const note = m => { if (m.k === 'axon' || (m.k === 'info' && /^AXON is awake/.test(m.text))) return; add(m.k, m.k === 'route' ? `${m.label}${m.agent && m.agent !== 'none' ? ' with ' + m.agent : ''}` : m.text); };
function onMouth(m) {
  if (m.t === 'open') { finish(); mouth = { full: '', shown: 0, el: null, ended: false }; return; } if (!mouth) return; if (m.t === 'say') mouth.full = m.text; if (m.t === 'delta') mouth.full += m.text; if (m.t === 'audio') play(m); if (m.t === 'hush') { mute(); mouth.shown = mouth.full.length; mouth.ended = true; } if (m.t === 'end') mouth.ended = true;
}
function finish() { if (mouth?.el) mouth.el.textContent = plain(mouth.full); mouth = null; }
function speakFrame(now) {
  if (!mouth) return; const left = mouth.full.length - mouth.shown; if (left > 0) { mouth.shown = Math.min(mouth.full.length, mouth.shown + Math.max(1, Math.ceil(left / 18))); mouth.el ??= add('axon', ''); const n = near(); mouth.el.textContent = plain(mouth.full.slice(0, mouth.shown)); if (n) down(); }
  const v = heard(), l = v ?? (left > 0 ? .15 + Math.random() * .25 : 0); if (v !== null || left > 0) { feed.level = l; mind.level = l; mind.setState('speaking'); if (now - levelAt > 90) { levelAt = now; send({ t: 'level', v: +l.toFixed(2) }); } } else if (mouth.ended) { finish(); feed.level = 0; send({ t: 'quiet' }); }
} let levelAt = 0;
let ac = null, sources = [], till = 0, env = [];
function play({ pcm, rate }) {
  try { ac ??= new AudioContext(); ac.resume(); } catch { return; } const b = Uint8Array.from(atob(pcm), c => c.charCodeAt(0)), n = b.length >> 1, d = new DataView(b.buffer), buf = ac.createBuffer(1, n, rate), o = buf.getChannelData(0); for (let i = 0; i < n; i++) o[i] = d.getInt16(i * 2, true) / 32768;
  const s = ac.createBufferSource(); s.buffer = buf; s.connect(ac.destination); const at = Math.max(ac.currentTime + .03, till); s.start(at); till = at + buf.duration; sources.push(s); s.onended = () => { sources = sources.filter(x => x !== s); }; for (let i = 0; i < n; i += 512) { let e = 0, k = Math.min(512, n - i); for (let j = 0; j < k; j++) e += o[i + j] ** 2; env.push([at + i / rate, Math.min(1, Math.sqrt(e / k) * 4.2)]); }
}
const heard = () => { if (!ac || ac.currentTime >= till || ac.state !== 'running') return null; while (env.length > 1 && env[1][0] < ac.currentTime) env.shift(); return env[0]?.[1] || 0; }, mute = () => { for (const s of sources) try { s.stop(); } catch { /* over */ } sources = []; env = []; till = 0; };
$('#say').onsubmit = e => { e.preventDefault(); if (st.busy && !text.value.trim()) return send({ t: 'stop' }); if (!text.value.trim()) return; send({ t: 'line', text: text.value }); text.value = ''; size(); down(); }; const size = () => { text.style.height = 'auto'; text.style.height = Math.min(110, text.scrollHeight + 2) + 'px'; }; text.oninput = size;
text.onkeydown = e => { if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) { e.preventDefault(); $('#say').requestSubmit(); } if (e.key === 'Escape') send({ t: 'stop' }); };
let held = 0, listening = false; const talk = on => send({ t: 'talk', on }); mic.onpointerdown = e => { mic.setPointerCapture(e.pointerId); if (listening) { held = 0; talk(false); } else { held = Date.now(); talk(true); } }; mic.onpointerup = () => { if (held && Date.now() - held > 450) talk(false); held = 0; }; mic.onkeydown = e => { if ((e.key === 'Enter' || e.key === ' ') && !e.repeat) { e.preventDefault(); talk(!listening); } };

// ---------- the eye ----------
const eye = $('#eye'); let clicks = 0; eye.onclick = () => { clearTimeout(clicks); clicks = setTimeout(() => send({ t: 'poke' }), 300); }; eye.ondblclick = () => { clearTimeout(clicks); send({ t: 'gaze' }); };
let folded = false; $('#fold').onclick = () => { folded = !folded; document.body.classList.toggle('folded', folded); $('#fold').textContent = folded ? 'Open' : 'Fold'; $('#room').hidden = folded || how !== 'over'; send({ t: 'fold', on: folded }); }; $('#room').onclick = () => send({ t: 'room' });

// ---------- what arrives ----------
let st = {}, cur = { x: 0, y: 0, t: 0 }, how = '', temper = {};
const ON = {
  c(m) { const now = performance.now(), d = Math.hypot(m.x - cur.x, m.y - cur.y), dt = Math.max(4, now - cur.t); if (cur.t && dt < 400) moved += d; cur = { x: m.x, y: m.y, t: now }; setCursor(m.x, m.y); }, rect: setWindow, dock(m) { how = m.how; $('#room').hidden = folded || how !== 'over'; },
  sense(m) { mind.sense.idle = m.idle; mind.sense.typing = m.typing; mind.beat = feed.beat = m.beat; if (!mouth) { mind.level = m.level; feed.level = m.level; } if (!mouth || m.state !== 'idle') mind.setState(m.state); if (m.temper) mind.temper = temper = m.temper; if (!('c' in seen)) setCursor(m.x, m.y); },
  fx(m) { mind.effect(m.name); }, mood(m) { mind.setMood(m.mood, m.secs); }, tone(m) { setTone(m.tone); }, text(m) { write(m.s); }, level(m) { mind.level = feed.level = m.v; },
  log(m) { note(m.m); }, history(m) { log.replaceChildren(); for (const n of m.log.slice(-40)) n.k === 'axon' ? add('axon', n.text) : note(n); down(); }, card(m) { if (m.card?.id !== card?.id) cardAt = Date.now(); card = m.card; drawCard(); }, mouth(m) { onMouth(m.m); },
  status(m) { st = m; drawSets(m); listening = m.listening || m.opening; mic.classList.toggle('on', listening); mic.textContent = m.opening ? 'Wait' : m.listening ? 'Listening' : m.understanding ? 'Hm...' : 'Talk'; $('#send').textContent = m.busy ? 'Stop' : 'Send'; },
  live(m) { sessions = m.sessions; drawLive(); }, limits(m) { lim = m; drawLimits(); }, lists: drawLists, sys(m) { feed.load = m.load; feed.mem = m.mem; feed.up = m.up; $('#mem').textContent = `${(m.mem * m.gb).toFixed(1)} of ${m.gb.toFixed(0)} GB memory`; }, close() { es.close(); window.close(); document.body.replaceChildren(h('p', { style: 'margin:auto;color:#8b8d93' }, 'AXON is asleep.')); },
}, seen = {}; let moved = 0;
const es = new EventSource('/events'); es.onmessage = e => { const m = JSON.parse(e.data), f = ON[m.t]; if (f) { seen[m.t] = true; f(m); } }; es.onerror = () => { mind.setState('failed'); };
$('#send').onclick = e => { if (st.busy) { e.preventDefault(); send({ t: 'stop' }); } };

let last = performance.now(), decor = 0, slow = 0; const word = $('#word'), nums = $('#nums');
function loop(now) {
  requestAnimationFrame(loop); const dt = Math.min(.1, (now - last) / 1000); last = now; if (dt <= 0) return; const v = moved / dt; moved = 0; feed.speed += (v - feed.speed) * Math.min(1, dt * 12); speakFrame(now); eyeFrame(now, dt);
  decor += dt; if (decor > .03 && !folded) { scope.frame(now / 1000, decor); if (tab === 'play') game.frame(now / 1000, decor); decor = 0; }
  if (now - slow > 160) { slow = now; const w = { 'reading your hands': 'following you', tracking: 'following you', dormant: 'asleep' }[mind.label] || mind.label; word.textContent = w; word.className = /failed|asking|running|writing|guarding/.test(w) ? 'hot' : ''; nums.textContent = `${Math.round(cur.x)}, ${Math.round(cur.y)}   ${Math.round(fps())} fps`; }
}
requestAnimationFrame(loop);
