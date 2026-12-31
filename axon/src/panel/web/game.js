// Stare: get to the exit while the eye is shut. The real eye at the top is the one that looks.
import { play, mind } from './eye.js';
export function stare(el, h) {
  const cv = h('canvas', { class: 'v', style: 'height:120px;touch-action:none;cursor:pointer', tabindex: 0, 'aria-label': 'Hold the mouse button or Space to walk' }), line = h('p', {}), score = h('small', {}), go = h('button', { onclick: () => { start(); cv.focus(); } }, 'Start');
  el.append(h('section', {}, h('h2', {}, 'Stare', score), h('p', { class: 'low', style: 'margin-bottom:8px' }, 'Hold the mouse button or Space to walk. Let go before the eye opens. If it sees you move, you are done.'), cv, h('div', { class: 'row', style: 'margin-top:8px' }, go, line)));
  const x = cv.getContext('2d'); let on = false, hold = false, pos = 0, level = 1, shut = 0, open = 1, next = 0, lid = 1, speed = 0, steps = 0, dead = 0, best = +localStorage.best || 0, warn = false; const tell = s => { line.textContent = s; }, count = () => { score.textContent = `room ${level}, best ${best}`; }; count();
  function start() { on = true; pos = 0; level = 1; dead = 0; open = 1; lid = 1; next = 1.2; speed = 0; tell('Wait until it shuts.'); count(); go.textContent = 'Start over'; play(p => { p.open *= lid; if (open && on) { p.gx = (pos - .5) * .6; p.gy = -.2; } }); }
  function stop(s) { on = false; hold = false; tell(s); play(null); }
  const press = v => e => { if (e.type.startsWith('key')) { if (e.code !== 'Space') return; e.preventDefault(); } hold = v; }; cv.addEventListener('pointerdown', e => { cv.focus(); if (!on) start(); cv.setPointerCapture(e.pointerId); hold = true; }); for (const n of ['pointerup', 'pointercancel']) cv.addEventListener(n, press(false)); cv.addEventListener('keydown', press(true)); cv.addEventListener('keyup', press(false)); cv.addEventListener('blur', () => { hold = false; });
  return { leave() { if (on) stop('Stopped.'); }, frame(t, dt) {
    const w = cv.clientWidth, H = 120, k = Math.min(2, devicePixelRatio || 1); if (!w) return; if (cv.width !== Math.round(w * k)) { cv.width = Math.round(w * k); cv.height = H * k; } x.setTransform(k, 0, 0, k, 0, 0); x.clearRect(0, 0, w, H);
    if (on) {
      next -= dt; warn = !open && next < .38; if (next <= 0) { open = open ? 0 : 1; next = open ? .8 + Math.random() * 1.1 : Math.max(.55, (1.1 + Math.random() * 2.1) * .92 ** level); if (open) mind.effect('stare'); }
      lid += ((open ? 1 : warn ? .22 : 0) - lid) * Math.min(1, dt * (open ? 26 : 16)); speed += ((hold ? .15 + level * .008 : 0) - speed) * Math.min(1, dt * 14); pos += speed * dt; steps += speed * dt * 90;
      if (open && lid > .6 && speed > .035) { dead = 1; mind.effect('glitch'); mind.setMood('furious', 3); stop(`It saw you in room ${level}.`); } else if (pos >= 1) { level++; pos = 0; if (level - 1 > best) localStorage.best = best = level - 1; count(); mind.setMood('annoyed', 3); tell(`Room ${level}. It is getting suspicious.`); }
    }
    const y = 92, X = 14 + pos * (w - 44), c = a => `rgba(200,201,205,${a})`; x.font = '13px "Cascadia Mono", Consolas, monospace'; x.textAlign = 'center';
    if (on && lid > .05) { const g = x.createLinearGradient(0, 0, 0, y); g.addColorStop(0, `rgba(224,72,60,${.34 * lid})`); g.addColorStop(1, `rgba(224,72,60,${.04 * lid})`); x.fillStyle = g; x.beginPath(); x.moveTo(w / 2, 0); x.lineTo(w, y); x.lineTo(0, y); x.fill(); }
    x.fillStyle = c(.35); for (let i = 0; i * 9 < w; i++) x.fillText('=-_~'[(i * 7 + level) % 4], i * 9 + 4, y + 14); x.fillStyle = '#e07a3c'; x.fillText(']', w - 12, y - 1); x.fillText(']', w - 12, y - 13); const f = Math.floor(steps) % 2; x.fillStyle = dead ? '#e0483c' : '#efeee9';
    if (dead) x.fillText('_x_', X, y); else { x.fillText('o', X, y - 22); x.fillText(speed > .02 ? '/|' : '|', X, y - 11); x.fillText(speed > .02 ? (f ? '/ \\' : ' |\\') : '| |', X, y); }
  } };
}
