// The eye, drawn on the graphics card. Which character stands where comes from the same Field as in the terminals;
// here the light between the characters is smooth as well, so a movement never steps from cell to cell.
import { Field, bodyOf } from '/eye/field.js';
import { Mind } from '/eye/mind.js';
import { TONES } from '/eye/looks.js';

export const mind = new Mind(); mind.glide = true;
const cv = document.getElementById('eye'), CW = 3.6, CH = 6.3, dprOf = () => Math.min(3, devicePixelRatio || 1);
const cursor = { x: 0, y: 0, known: false }; let glow = null, win = null, text = 'const eye = watch(you); ', self = text, borrowed = 0, tone = 'auto', field, cols = 0, rows = 0, game = null, gl, two, P = {}, cells, light, fpsNow = 60;
fetch('/eye/field.js').then(r => r.text()).then(s => { self = text = s.replace(/[^\x20-\x7e]+/g, ' ').replace(/ +/g, ' '); });
export const setTone = t => { tone = t; }, setWindow = r => { win = r; }, setCursor = (x, y) => { cursor.x = x; cursor.y = y; cursor.known = true; }, play = f => { game = f; }, fps = () => fpsNow, gaze = () => mind;
export const write = s => { s = String(s).replace(/[^\x20-\x7e]+/g, ' '); if (!s.trim()) return; text = ((borrowed > 0 ? text : '') + s).slice(-1600); if (text.length < 300) text = self.slice(0, 700) + text; borrowed = 14; };

const VS = 'attribute vec2 a;varying vec2 p;void main(){p=vec2(a.x*.5+.5,.5-a.y*.5);gl_Position=vec4(a,0.,1.);}';
const FS = `precision highp float;varying vec2 p;uniform vec2 n;uniform sampler2D c,l,f;uniform vec3 tone;uniform float heat;
vec3 ink(float v,float s){float g=pow(max(v,.0),.72);vec3 a=vec3(22.+230.*g,22.+229.*g,24.+222.*g),h=tone/190.*(a*.7+60.);if(s>2.5)return vec3(242.,240.,232.)*(.3+.7*g);float k=s>1.5?heat:s>.5?.55*heat:.08*heat;vec3 o=a+(h-a)*k;if(s>1.5)o*=.55+.6*g;return o;}
void main(){vec2 q=p*n,i=floor(q),u=q-i;vec4 e=texture2D(c,(i+.5)/n);float g=floor(e.r*255.+.5),s=floor(e.b*255.+.5);vec4 L=texture2D(l,p);
float m=texture2D(f,vec2((mod(g,16.)+u.x)/16.,(floor(g/16.)+u.y)/8.)).r;float v=mix(e.g,L.g,.55);vec3 k=ink(min(1.,v*1.08),s);
vec3 o=vec3(10.,10.,11.)+k*m*smoothstep(.02,.07,v)+ink(L.g,1.)*smoothstep(.04,.75,L.g)*.36;gl_FragColor=vec4(o/255.,1.);}`;
function tex(unit, smooth) { const t = gl.createTexture(); gl.activeTexture(gl.TEXTURE0 + unit); gl.bindTexture(gl.TEXTURE_2D, t); for (const k of [gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T]) gl.texParameteri(gl.TEXTURE_2D, k, gl.CLAMP_TO_EDGE); for (const k of [gl.TEXTURE_MIN_FILTER, gl.TEXTURE_MAG_FILTER]) gl.texParameteri(gl.TEXTURE_2D, k, smooth ? gl.LINEAR : gl.NEAREST); return t; }
function start() {
  gl = cv.getContext('webgl', { alpha: false, antialias: false, powerPreference: 'low-power' }); if (!gl) { two = cv.getContext('2d', { alpha: false }); return; }
  const pr = gl.createProgram(); for (const [k, s] of [[gl.VERTEX_SHADER, VS], [gl.FRAGMENT_SHADER, FS]]) { const o = gl.createShader(k); gl.shaderSource(o, s); gl.compileShader(o); if (!gl.getShaderParameter(o, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(o)); gl.attachShader(pr, o); } gl.linkProgram(pr); gl.useProgram(pr);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW); const a = gl.getAttribLocation(pr, 'a'); gl.enableVertexAttribArray(a); gl.vertexAttribPointer(a, 2, gl.FLOAT, false, 0, 0);
  for (const k of ['n', 'c', 'l', 'f', 'tone', 'heat']) P[k] = gl.getUniformLocation(pr, k); P.tc = tex(0, false); P.tl = tex(1, true); P.tf = tex(2, false); gl.uniform1i(P.c, 0); gl.uniform1i(P.l, 1); gl.uniform1i(P.f, 2); cols = 0;
}
cv.addEventListener('webglcontextlost', e => { e.preventDefault(); gl = null; }); cv.addEventListener('webglcontextrestored', start);
function atlas(w, h) { const a = document.createElement('canvas'); a.width = w * 16; a.height = h * 8; const x = a.getContext('2d'); x.fillStyle = '#000'; x.fillRect(0, 0, a.width, a.height); x.fillStyle = '#fff'; x.textAlign = 'center'; x.textBaseline = 'middle'; x.font = `600 ${h * 1.02}px "Cascadia Mono", Consolas, Menlo, "DejaVu Sans Mono", monospace`; for (let i = 33; i < 127; i++) { x.save(); x.beginPath(); x.rect(i % 16 * w, (i >> 4) * h, w, h); x.clip(); x.fillText(String.fromCharCode(i), (i % 16 + .5) * w, ((i >> 4) + .54) * h); x.restore(); } return a; }
function fit() {
  const b = cv.getBoundingClientRect(), k = dprOf(), W = Math.round(b.width * k), H = Math.round(b.height * k); if (!W || !H) return false; const c = Math.max(24, Math.round(b.width / CW)), r = Math.max(12, Math.round(b.height / CH));
  if (cv.width === W && cv.height === H && c === cols && r === rows) return true; cv.width = W; cv.height = H; cols = c; rows = r; if (!field) { field = new Field(c, r); field.lazy = 2; } else field.resize(c, r); cells = new Uint8Array(c * r * 4);
  if (gl) { gl.viewport(0, 0, W, H); const w = Math.ceil(W / c), h = Math.ceil(H / r); gl.activeTexture(gl.TEXTURE2); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, atlas(w, h)); for (const u of [0, 1]) { gl.activeTexture(gl.TEXTURE0 + u); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, c, r, 0, gl.RGBA, gl.UNSIGNED_BYTE, null); } gl.uniform2f(P.n, c, r); } return true;
}
export function frame(now, dt) {
  if (!fit()) return; fpsNow += (1 / Math.max(dt, .001) - fpsNow) * .05; const b = cv.getBoundingClientRect(), k = devicePixelRatio || 1, cx = b.left + b.width / 2, cy = b.top + b.height * .49;
  // Where this eye is on the whole desktop, in the same pixels as the cursor.
  const ex = win ? win.x + win.w / 2 + (cx - innerWidth / 2) * k : (screenX + (outerWidth - innerWidth) / 2 + cx) * k, ey = win ? win.y + win.h - (innerHeight - cy) * k : (screenY + outerHeight - innerHeight + cy) * k;
  if (cursor.known) { mind.sense.dx = (cursor.x - ex) / k; mind.sense.dy = (cursor.y - ey) / k; }
  const pose = mind.step(dt); if (mind.woke) mind.effect('flinch'); if (tone !== 'auto' && TONES[tone]) { pose.tone = TONES[tone]; pose.heat = Math.max(.75, pose.heat); } if (game) game(pose); if (borrowed > 0 && (borrowed -= dt) <= 0) text = self;
  field.draw({ x: 0, y: 0, w: b.width, h: b.height, seed: 1 }, pose, [], now / 1000 + 400, text, Math.random, dt); const { lum, ch, col } = field, N = cols * rows;
  if (gl) {
    for (let i = 0, j = 0; i < N; i++, j += 4) { cells[j] = ch[i] < 127 ? ch[i] : 32; cells[j + 1] = Math.min(255, lum[i] * 255); cells[j + 2] = col[i] & 3; cells[j + 3] = 255; }
    for (const u of [0, 1]) { gl.activeTexture(gl.TEXTURE0 + u); gl.texSubImage2D(gl.TEXTURE_2D, 0, 0, 0, cols, rows, gl.RGBA, gl.UNSIGNED_BYTE, cells); } gl.uniform3fv(P.tone, pose.tone); gl.uniform1f(P.heat, pose.heat); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
  } else if (two) { if (!glow || glow.width !== cols || glow.height !== rows) { glow = document.createElement('canvas'); glow.width = cols; glow.height = rows; } const g2 = glow.getContext('2d'), im = g2.createImageData(cols, rows), D = im.data;
    for (let i = 0, j = 0; i < N; i++, j += 4) { const L = lum[i], g = L ** .72, q = Math.min(1, Math.max(0, (L - .04) / .71)), v = (22 + 230 * g) * q * q * (3 - 2 * q) * .36, s = .55 * pose.heat; for (let c = 0; c < 3; c++) D[j + c] = 10 + v + (pose.tone[c] / 190 * v - v) * s; D[j + 3] = 255; } g2.putImageData(im, 0, 0); two.imageSmoothingEnabled = true; two.drawImage(glow, 0, 0, cv.width, cv.height); const w = cv.width / cols, h = cv.height / rows; two.font = `${h}px Consolas, monospace`; for (let i = 0; i < N; i++) if (ch[i] !== 32) { const g = 40 + 210 * lum[i] ** .72, s = (col[i] & 3) > 1 ? pose.heat : .3 * pose.heat; two.fillStyle = `rgb(${pose.tone.map(t => g + (t / 190 * (g * .7 + 60) - g) * s | 0)})`; two.fillText(String.fromCharCode(ch[i]), i % cols * w, ((i / cols | 0) + .85) * h); } }
}
start();
