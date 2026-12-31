// Turns an ordinary voice into something that lives behind the glass.
export class Throat {
  #queue = []; #nodes = new Set(); #end = 0; busy = false;
  #build() {
    const a = this.ac = new AudioContext(), out = this.out = a.createGain(); out.gain.value = .95;
    this.an = a.createAnalyser(); this.an.fftSize = 512; this.buf = new Float32Array(512);
    const comp = a.createDynamicsCompressor(), warm = a.createBiquadFilter(); warm.type = 'lowshelf'; warm.frequency.value = 180; warm.gain.value = 6;
    const len = a.sampleRate * 1.9, ir = a.createBuffer(2, len, a.sampleRate);
    for (let c = 0; c < 2; c++) { const d = ir.getChannelData(c); for (let i = 0; i < len; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / len) ** 3.2; }
    const room = a.createConvolver(), wet = a.createGain(); room.buffer = ir; wet.gain.value = .20;
    out.connect(warm); warm.connect(comp); warm.connect(room); room.connect(wet); wet.connect(comp); comp.connect(this.an); this.an.connect(a.destination);
  }
  async play(b64, rate) {
    if (!this.ac) this.#build(); const a = this.ac; if (a.state === 'suspended') await a.resume();
    const raw = Uint8Array.from(atob(b64), c => c.charCodeAt(0)), pcm = new Float32Array(raw.buffer), b = a.createBuffer(1, pcm.length, rate); b.copyToChannel(pcm, 0);
    const start = Math.max(a.currentTime + .05, this.#end); this.busy = true;
    // main voice pitched down, a deeper shadow under it, a faint late whisper above
    for (const [pitch, gain, delay] of [[.86, 1, 0], [.64, .30, .012], [1.02, .07, .085]]) {
      const s = a.createBufferSource(), g = a.createGain(); s.buffer = b; s.playbackRate.value = pitch; g.gain.value = gain; s.connect(g); g.connect(this.out); s.start(start + delay);
      this.#nodes.add(s); s.onended = () => { this.#nodes.delete(s); if (!this.#nodes.size) { this.busy = false; } };
    }
    this.#end = start + b.duration / .86 + .10;
  }
  level() { this.an.getFloatTimeDomainData(this.buf); let s = 0; for (const v of this.buf) s += v * v; return Math.min(1, Math.sqrt(s / this.buf.length) * 5.5); }
  stop() { for (const s of this.#nodes) { try { s.stop(); } catch { /* already ended */ } } this.#nodes.clear(); this.#end = 0; this.busy = false; }
}
