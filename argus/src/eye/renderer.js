import { VERT, EYE, POST } from './shaders.js';
import { PALETTES, RENDERS } from './looks.js';

const RAMP = " .'`-,:;~_=+*!?|/ilcrxzsvuneoaXYZUJCLQOKw#%&8B@$MW";
const STEPS = 28;

export class EyeRenderer {
  constructor(canvas) {
    this.canvas = canvas;
    const gl = this.gl = canvas.getContext('webgl2', { alpha: true, premultipliedAlpha: true, antialias: false, powerPreference: 'low-power' });
    if (!gl) throw new Error('WebGL2 is not available');
    this.eye = this.#program(EYE); this.post = this.#program(POST);
    const b = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, b);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
    gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
    this.tex = gl.createTexture(); this.fbo = gl.createFramebuffer();
    this.#atlas();
  }

  #program(frag) {
    const gl = this.gl, p = gl.createProgram();
    for (const [type, src] of [[gl.VERTEX_SHADER, VERT], [gl.FRAGMENT_SHADER, frag]]) {
      const s = gl.createShader(type); gl.shaderSource(s, src); gl.compileShader(s);
      if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s));
      gl.attachShader(p, s);
    }
    gl.bindAttribLocation(p, 0, 'a'); gl.linkProgram(p);
    if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(p));
    const u = {}, n = gl.getProgramParameter(p, gl.ACTIVE_UNIFORMS);
    for (let i = 0; i < n; i++) { const { name } = gl.getActiveUniform(p, i); u[name] = gl.getUniformLocation(p, name); }
    return { p, u };
  }

  // Measure how much ink each character really puts down, then keep an even ladder of them.
  #atlas() {
    const gl = this.gl, W = 40, H = 68;
    const c = new OffscreenCanvas(W, H), x = c.getContext('2d', { willReadFrequently: true });
    const draw = (ctx, ch, ox, oy) => { ctx.font = `700 ${H * 0.84}px "Cascadia Mono","Consolas","Menlo","DejaVu Sans Mono",monospace`;
      ctx.textAlign = 'center'; ctx.textBaseline = 'middle'; ctx.fillStyle = '#fff'; ctx.fillText(ch, ox + W / 2, oy + H / 2); };
    const inked = [...new Set(RAMP)].map(ch => {
      x.fillStyle = '#000'; x.fillRect(0, 0, W, H); draw(x, ch, 0, 0);
      const d = x.getImageData(0, 0, W, H).data; let s = 0; for (let i = 0; i < d.length; i += 4) s += d[i];
      return [ch, s];
    }).sort((a, b) => a[1] - b[1]);
    const max = inked.at(-1)[1];
    const ladder = Array.from({ length: STEPS }, (_, i) => {
      const want = max * i / (STEPS - 1);
      return inked.reduce((a, b) => Math.abs(b[1] - want) < Math.abs(a[1] - want) ? b : a)[0];
    });
    const at = new OffscreenCanvas(W * STEPS, H * 2), ax = at.getContext('2d');
    ax.fillStyle = '#000'; ax.fillRect(0, 0, at.width, at.height);
    ladder.forEach((ch, i) => { ax.save(); ax.beginPath(); ax.rect(i * W, 0, W, H); ax.clip(); draw(ax, ch, i * W, 0); ax.restore(); });
    [' ', '0', '1'].forEach((ch, i) => draw(ax, ch, i * W, H));
    this.atlas = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, this.atlas);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, at); gl.generateMipmap(gl.TEXTURE_2D);
    this.#params(gl.LINEAR_MIPMAP_LINEAR);
  }

  #params(min) {
    const gl = this.gl;
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, min); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
  }

  #size(w, h) {
    if (this.tw === w && this.th === h) return;
    const gl = this.gl; this.tw = w; this.th = h;
    gl.bindTexture(gl.TEXTURE_2D, this.tex);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, w, h, 0, gl.RGBA, gl.UNSIGNED_BYTE, null); this.#params(gl.LINEAR_MIPMAP_LINEAR);
    gl.bindFramebuffer(gl.FRAMEBUFFER, this.fbo);
    gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, this.tex, 0);
  }

  draw(s) {
    const gl = this.gl, dpr = globalThis.devicePixelRatio || 1;
    const W = Math.max(2, Math.round(this.canvas.clientWidth * dpr)), H = Math.max(2, Math.round(this.canvas.clientHeight * dpr));
    if (this.canvas.width !== W || this.canvas.height !== H) { this.canvas.width = W; this.canvas.height = H; }
    const mode = Math.max(0, RENDERS.indexOf(s.render)), cell = Math.max(2.5, W / s.density);
    // Only pay for the detail the chosen look can show.
    const k = mode === 1 ? 1 : mode === 3 ? 0.75 : Math.min(1, 2.6 / cell);
    this.#size(Math.round(W * k), Math.round(H * k));
    let { p, u } = this.eye;
    gl.bindFramebuffer(gl.FRAMEBUFFER, this.fbo); gl.viewport(0, 0, this.tw, this.th); gl.useProgram(p); gl.disable(gl.BLEND);
    gl.uniform1f(u.T, s.time); gl.uniform1f(u.asp, W / H); gl.uniform1f(u.open, s.open); gl.uniform1f(u.pupil, s.pupil);
    gl.uniform1f(u.irr, s.irritation); gl.uniform1f(u.glow, s.glow); gl.uniform1f(u.tear, s.tear); gl.uniform1f(u.talk, s.talk);
    gl.uniform1f(u.warp, s.warp); gl.uniform1i(u.form, s.form); gl.uniform2f(u.gaze, s.gx, s.gy);
    gl.bindTexture(gl.TEXTURE_2D, null);
    gl.drawArrays(gl.TRIANGLES, 0, 3);
    gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, this.tex); gl.generateMipmap(gl.TEXTURE_2D);
    ({ p, u } = this.post);
    gl.bindFramebuffer(gl.FRAMEBUFFER, null); gl.viewport(0, 0, W, H); gl.useProgram(p);
    gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, this.atlas); gl.activeTexture(gl.TEXTURE0);
    gl.uniform1i(u.tex, 0); gl.uniform1i(u.atlas, 1); gl.uniform2f(u.res, W, H); gl.uniform2f(u.tres, this.tw, this.th);
    gl.uniform1f(u.cell, cell); gl.uniform1f(u.T, s.time); gl.uniform1f(u.glitch, s.glitch); gl.uniform1f(u.nG, STEPS);
    gl.uniform1f(u.backing, s.backing ? 1 : 0); gl.uniform1f(u.flash, s.flash); gl.uniform1i(u.mode, mode);
    const pal = PALETTES[s.palette] || PALETTES.crimson; gl.uniform3fv(u.tone, pal.tone); gl.uniform3fv(u.pale, pal.pale);
    gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT); gl.drawArrays(gl.TRIANGLES, 0, 3);
  }
}
