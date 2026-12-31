// Drawing, settings and rest.
'use strict';
const now = () => performance.now() / 1000, canvas = document.getElementById('c'), args = new URLSearchParams(location.search);
const gl = canvas.getContext('webgl2', { alpha: false, antialias: false, depth: false, powerPreference: 'low-power', preserveDrawingBuffer: false });
const set = { size: 8, bright: 1.1, glitch: true, fps: 30, cap: 60, screens: 'auto', tone: 'grey' }, TONES = { axon: [[196, 84, 18], [190, 16, 14], 1], blood: [[190, 16, 14], [215, 10, 8], 1.6], ember: [[196, 84, 18], [215, 70, 10], 1.6], grey: [[150, 150, 150], [150, 150, 150], 0] };
const stage = new Stage(); let paused = false, timer = 0, last = 0, T = Math.random() * 500, W = 0, Hh = 0, eyeP, inkP, atlas, setsT, codeT, fbo, tex, gw, gh, cell = [6, 11], asleep = 0;

function program(vs, fs) {
  const p = gl.createProgram(); for (const [t, s] of [[gl.VERTEX_SHADER, vs], [gl.FRAGMENT_SHADER, fs]]) { const h = gl.createShader(t); gl.shaderSource(h, s); gl.compileShader(h); if (!gl.getShaderParameter(h, gl.COMPILE_STATUS)) throw Error(gl.getShaderInfoLog(h)); gl.attachShader(p, h); }
  gl.bindAttribLocation(p, 0, 'a'); gl.linkProgram(p); if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw Error(gl.getProgramInfoLog(p));
  const u = {}; for (let i = gl.getProgramParameter(p, gl.ACTIVE_UNIFORMS); i--;) { const n = gl.getActiveUniform(p, i).name; u[n] = gl.getUniformLocation(p, n); } return { p, u };
}
const texture = (unit, old, smooth) => { const t = old || gl.createTexture(); gl.activeTexture(gl.TEXTURE0 + unit); gl.bindTexture(gl.TEXTURE_2D, t); for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, smooth], [gl.TEXTURE_MAG_FILTER, smooth === gl.NEAREST ? smooth : gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v); return t; };
function letters() {                                                          // all characters, and which of them stand for which light; and its own source code, for the flesh
  const w = cell[0] * 2, h = cell[1] * 2, a = document.createElement('canvas'), x = a.getContext('2d'); a.width = w * 16; a.height = h * 8; x.fillRect(0, 0, a.width, a.height); x.fillStyle = '#fff'; x.textAlign = 'center'; x.textBaseline = 'middle'; x.font = `600 ${h * 1.02}px "Cascadia Mono", Consolas, Menlo, "DejaVu Sans Mono", monospace`;
  for (let i = 33; i < 127; i++) { x.save(); x.beginPath(); x.rect(i % 16 * w, (i >> 4) * h, w, h); x.clip(); x.fillText(String.fromCharCode(i), (i % 16 + .5) * w, ((i >> 4) + .54) * h); x.restore(); }
  gl.pixelStorei(gl.UNPACK_ALIGNMENT, 1); atlas = texture(1, atlas, gl.LINEAR); gl.texImage2D(gl.TEXTURE_2D, 0, gl.R8, gl.RED, gl.UNSIGNED_BYTE, a);
  setsT = texture(2, setsT, gl.NEAREST); const s = new Uint8Array(16 * 7); for (let i = 0; i < s.length; i++) { const t = SETS[i >> 4]; s[i] = t.charCodeAt((i & 15) % t.length); } gl.texImage2D(gl.TEXTURE_2D, 0, gl.R8, 16, 7, 0, gl.RED, gl.UNSIGNED_BYTE, s);
  codeT = texture(3, codeT, gl.NEAREST); const t = (Eye.toString() + Stage.toString()).replace(/[^\x20-\x7e]+/g, ' ').replace(/ +/g, ' ').slice(0, 2048).padEnd(2048, 'watch(you); '); gl.texImage2D(gl.TEXTURE_2D, 0, gl.R8, 2048, 1, 0, gl.RED, gl.UNSIGNED_BYTE, Uint8Array.from(t, c => c.charCodeAt(0))); gl.activeTexture(gl.TEXTURE0);
}
function size(again) {
  const r = Math.min(devicePixelRatio || 1, 2), w = Math.round(innerWidth * r), h = Math.round(innerHeight * r); if (!w || !h || (!again && w === W && h === Hh)) return; W = canvas.width = w; Hh = canvas.height = h;
  const c = Math.max(6, Math.round(set.size * (set.screens === 'stacked' ? h / 2 : h) / 1080)); cell = [Math.max(4, Math.round(c * .56)), c]; letters();
  const step = c / 4; gw = Math.round(w / step); gh = Math.round(h / step); tex = tex || gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, tex); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA16F, gw, gh, 0, gl.RGBA, gl.HALF_FLOAT, null);
  for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
  fbo = fbo || gl.createFramebuffer(); gl.bindFramebuffer(gl.FRAMEBUFFER, fbo); gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, tex, 0); stage.layout(w / h, set.screens);
}
function draw(dt) {
  T += dt; const A = W / Hh, u = eyeP.u; gl.bindFramebuffer(gl.FRAMEBUFFER, fbo); gl.viewport(0, 0, gw, gh); gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT); gl.enable(gl.BLEND); gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA); gl.useProgram(eyeP.p); gl.uniform2f(u.res, gw, gh); gl.uniform1f(u.A, A); gl.uniform1f(u.time, T);
  gl.uniform3f(u.key, .62 + .16 * Math.sin(T * .23), .44 + .14 * Math.sin(T * .31 + 1), .8);                                      // the light sways, like a lamp
  for (const e of stage.eyes.slice().sort((a, b) => b.s - a.s)) {
    if (e.rip < .01) continue; const s = e.s * (1 + .01 * Math.sin(e.t * 1.1 + e.seed)), rx = (1.75 + Math.abs(e.roll) * .8) * s, ry = (1.35 + Math.abs(e.roll) * 1.2) * s;
    gl.uniform4f(u.box, (e.x - rx) * 2 / A, (e.y - ry) * 2, (e.x + rx) * 2 / A, (e.y + ry) * 2); gl.uniform4f(u.place, e.x, e.y, s, e.roll); gl.uniform4f(u.lids, e.lid, e.low, e.innerAt, e.side); gl.uniform4f(u.gaze, e.yaw, e.pitch, e.pupil, e.split < .004 ? 0 : e.split); gl.uniform4f(u.gaze2, e.yaw2, e.pitch2, e.size2, e.size); gl.uniform4f(u.life, e.rip, e.seed, e.anger, e.glow);
    gl.uniform4f(u.flow, e.run, e.turn, .05 * Math.sin(T * .17) + clamp((view.x - e.x) * .08, -.1, .1), .03 * Math.sin(T * .21) + clamp((view.y - e.y) * .08, -.08, .08)); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    if (e.tore) { e.tore = false; jolt = Math.max(jolt, e.main ? .7 : .35); }
  }
  if (Math.random() < dt / 40) jolt = rnd(.2, .6); jolt *= Math.exp(-dt * 4);                                                                // sometimes the picture itself slips
  const i = inkP.u, [warm, hot, hv] = TONES[set.tone] || TONES.grey; gl.disable(gl.BLEND); gl.bindFramebuffer(gl.FRAMEBUFFER, null); gl.viewport(0, 0, W, Hh); gl.useProgram(inkP.p); gl.uniform4f(i.box, -1, -1, 1, 1); for (const [n, t, k] of [['light', tex, 0], ['atlas', atlas, 1], ['sets', setsT, 2], ['code', codeT, 3]]) { gl.uniform1i(i[n], k); gl.activeTexture(gl.TEXTURE0 + k); gl.bindTexture(gl.TEXTURE_2D, t); } gl.activeTexture(gl.TEXTURE0);
  gl.uniform2f(i.px, W, Hh); gl.uniform2f(i.cell, cell[0], cell[1]); gl.uniform1f(i.time, T); gl.uniform1f(i.words, 1); gl.uniform1f(i.glitch, set.glitch && jolt > .03 ? jolt : 0); gl.uniform1f(i.bright, set.bright); gl.uniform3f(i.warm, ...warm); gl.uniform3f(i.hot, ...hot); gl.uniform1f(i.heatv, hv); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
}
let jolt = 0; const view = { x: 0, y: 0 };
function tick(t) {
  if (paused) return; timer = requestAnimationFrame(tick); const fps = stage.eyes.length ? Math.min(set.fps, set.cap || 60) : 8, d = t - last; if (d < 1000 / fps - 3) return; last = t;
  const dt = Math.min(.1, d / 1000); mouse.speed *= Math.exp(-dt * 6); view.x = near(view.x, mouse.x, 1.5, dt); view.y = near(view.y, mouse.y, 1.5, dt); stage.step(dt); draw(dt);
}
function rest(on) {                                                           // a program is in front: shut everything, then do nothing at all
  if (on === paused) return; paused = on; cancelAnimationFrame(timer); if (on) { stage.eyes = []; draw(0); gl.finish(); } else { stage.reset(); last = performance.now(); timer = requestAnimationFrame(tick); }
}
const spot = e => { const x = (e.clientX - innerWidth / 2) / innerHeight, y = .5 - e.clientY / innerHeight; return [x, y]; };
addEventListener('mousemove', e => { const [x, y] = spot(e), t = now(), d = Math.hypot(x - mouse.x, y - mouse.y); if (d < .0005) return; mouse.speed = mouse.speed * .7 + .3 * d / Math.max(.004, t - mouse.moved); mouse.x = x; mouse.y = y; mouse.moved = t; });
addEventListener('mousedown', e => stage.poke(...spot(e))); addEventListener('resize', () => size()); document.addEventListener('visibilitychange', () => rest(document.hidden)); canvas.addEventListener('webglcontextlost', e => { e.preventDefault(); setTimeout(() => location.reload(), 1500); });

window.wallpaperPropertyListener = {
  applyGeneralProperties(p) { if (p.fps) set.cap = p.fps; }, setPaused: rest,
  applyUserProperties(p) {
    const v = k => p[k] && p[k].value, n = k => v(k) !== undefined; if (n('follow')) will.follow = v('follow') / 100; if (n('extras')) will.extras = +v('extras'); if (n('pace')) will.pace = v('pace') / 100; if (n('bright')) set.bright = v('bright') / 100; if (n('glitch')) set.glitch = !!v('glitch'); if (n('tone')) set.tone = v('tone'); if (n('fps')) set.fps = +v('fps');
    if (n('letters')) set.size = +v('letters'); if (n('screens')) set.screens = String(v('screens')); if (n('letters') || n('screens')) size(true);
  },
};
try {
  if (!gl || !gl.getExtension('EXT_color_buffer_float') && !gl.getExtension('EXT_color_buffer_half_float')) throw Error('This graphics card cannot draw it (WebGL 2 is missing).');
  eyeP = program(QUAD, EYE); inkP = program(QUAD, INK); const b = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, b); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([0, 0, 1, 0, 0, 1, 1, 1]), gl.STATIC_DRAW); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
  if (args.get('scene')) stage.want = args.get('scene'); size(true); if (!args.has('still')) timer = requestAnimationFrame(tick);
} catch (e) { document.body.innerHTML = '<p style="color:#888;font:16px monospace;padding:40px"></p>'; document.querySelector('p').textContent = e.message; }
