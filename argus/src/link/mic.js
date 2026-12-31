// Microphone -> 16 kHz mono. Audio stays on this machine; only the finished text goes to Claude.
export class Mic {
  async start(onLevel) {
    this.stream = await navigator.mediaDevices.getUserMedia({ audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true, autoGainControl: true } });
    this.ac = new AudioContext({ sampleRate: 16000 }); await this.ac.audioWorklet.addModule('tap.js');
    this.parts = []; const src = this.ac.createMediaStreamSource(this.stream), tap = this.node = new AudioWorkletNode(this.ac, 'tap');
    let last = 0; tap.port.onmessage = ({ data }) => { this.parts.push(data); let s = 0; for (const v of data) s += v * v; if (performance.now() - last > 45) { last = performance.now(); onLevel(Math.min(1, Math.sqrt(s / data.length) * 9)); } };
    src.connect(tap);
  }
  async stop() {
    this.stream?.getTracks().forEach(t => t.stop()); await this.ac?.close(); const n = (this.parts || []).reduce((a, p) => a + p.length, 0), all = new Float32Array(n); let o = 0; for (const p of this.parts || []) { all.set(p, o); o += p.length; }
    const bytes = new Uint8Array(all.buffer); let s = ''; for (let i = 0; i < bytes.length; i += 32768) s += String.fromCharCode(...bytes.subarray(i, i + 32768)); return { pcm: btoa(s), seconds: n / 16000 };
  }
}
