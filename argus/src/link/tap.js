registerProcessor('tap', class extends AudioWorkletProcessor {
  constructor() { super(); this.b = new Float32Array(1024); this.i = 0; }
  process([input]) { const c = input[0]; if (c) for (const v of c) { this.b[this.i++] = v; if (this.i === 1024) { this.port.postMessage(this.b.slice()); this.i = 0; } } return true; }
});
