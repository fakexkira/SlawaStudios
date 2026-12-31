import { EyeRenderer } from './renderer.js';
import { Mind } from './mind.js';
import { Throat } from './throat.js';
import { PALETTES } from './looks.js';

const $ = id => document.getElementById(id), body = document.body, api = window.argus;
const eye = new EyeRenderer($('c')), mind = new Mind(), throat = new Throat();
let look = { palette: 'crimson', render: 'ascii', density: 170, backing: false }, state = 'idle', lastSay = 0;
mind.quiet = matchMedia('(prefers-reduced-motion: reduce)').matches;

const on = {
  sense: s => Object.assign(mind.sense, s),
  look: s => { look = { ...look, ...s }; mind.setForm(s.form); $('form').textContent = s.form.toUpperCase();
    const p = PALETTES[s.palette], css = c => c.map(v => Math.round(v * 255)).join(' ');
    document.documentElement.style.setProperty('--tone', css(p.tone)); document.documentElement.style.setProperty('--pale', css(p.pale)); },
  state: s => { state = s; },
  mood: ({ mood, secs }) => mind.setMood(mood, secs),
  effect: e => mind.effect(e),
  level: v => { mind.level = v; },
  say: text => say(text),
  audio: async a => { say(a.text, true); await throat.play(a.pcm, a.rate); },
  hush: () => throat.stop(),
};
api.on((k, v) => on[k]?.(v));

let typer;
function say(text) {
  clearInterval(typer); const box = $('say'), span = document.createElement('span'); box.replaceChildren(span); box.classList.add('show');
  let i = 0; typer = setInterval(() => { i += 2; span.textContent = text.slice(0, i); if (i >= text.length) clearInterval(typer); }, 28);
  const mine = ++lastSay; setTimeout(() => { if (mine === lastSay && !throat.busy) box.classList.remove('show'); }, 2600 + text.length * 62);
}

// --- hands on the eye ---
let press = null, moved = false, holdTimer;
addEventListener('pointerdown', e => { if (e.button) return; press = [e.screenX, e.screenY]; moved = false; body.setPointerCapture?.(e.pointerId); api.send('grab'); holdTimer = setTimeout(() => { if (!moved) mind.sense.held = true; }, 350); });
addEventListener('pointermove', e => { if (press && !moved && Math.hypot(e.screenX - press[0], e.screenY - press[1]) > 5) { moved = true; mind.sense.held = false; body.classList.add('held'); api.send('drag'); } });
const release = () => { if (!press) return; clearTimeout(holdTimer); press = null; body.classList.remove('held'); api.send('drop'); if (!moved) { mind.effect('flinch'); mind.flash = .5; api.send('poke'); } mind.sense.held = false; };
addEventListener('pointerup', release); addEventListener('pointercancel', release);
addEventListener('dblclick', () => api.send('link'));
addEventListener('contextmenu', e => { e.preventDefault(); api.send('menu'); });
addEventListener('wheel', e => api.send('size', Math.sign(-e.deltaY)), { passive: true });

// --- heartbeat: about 30 fps, 60 only while something fast is happening ---
let prev = performance.now(), spoke = false;
function frame(now) {
  requestAnimationFrame(frame);
  const fast = mind.speed > .25 || mind.blinkT >= 0 || throat.busy; if (now - prev < (fast ? 15 : mind.asleep ? 110 : 32)) return;
  const dt = (now - prev) / 1000; prev = now;
  if (throat.busy) mind.level = throat.level();
  if (spoke && !throat.busy) { mind.level = 0; api.send('spoken'); setTimeout(() => throat.busy || $('say').classList.remove('show'), 1500); } spoke = throat.busy;
  mind.setState(throat.busy ? 'speaking' : state);
  eye.draw({ ...mind.step(dt), ...look, form: mind.form });
  if (mind.woke) { mind.woke = false; api.send('woke'); }
  const l = mind.label; if ($('state').textContent !== l) $('state').textContent = l;
  body.classList.toggle('on', !!mind.sense.near);
}
requestAnimationFrame(frame);
$('c').addEventListener('webglcontextlost', () => setTimeout(() => location.reload(), 500));
api.send('ready');
