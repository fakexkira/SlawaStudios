// Turns speech into words. In a process of its own: the model needs about a gigabyte of memory, and ending the process
// is the only sure way to give that back. It starts loading the moment you press the button, so it is ready when you are done.
import { createRequire } from 'node:module';
import { cpus } from 'node:os';
import { join } from 'node:path';
import { PACKS, VOICE_DIR, has } from './packs.mjs';
import { pieces } from './cut.js';
const sherpa = createRequire(import.meta.url)('sherpa-onnx-node'), at = (p, f) => join(VOICE_DIR, PACKS[p].dir, f), RATE = 16000;
const model = has('ear')
  ? { transducer: { encoder: at('ear', 'encoder.int8.onnx'), decoder: at('ear', 'decoder.int8.onnx'), joiner: at('ear', 'joiner.int8.onnx') }, tokens: at('ear', 'tokens.txt'), modelType: 'nemo_transducer' }
  : { whisper: { encoder: at('earold', 'base-encoder.int8.onnx'), decoder: at('earold', 'base-decoder.int8.onnx'), language: '', task: 'transcribe', tailPaddings: 800 }, tokens: at('earold', 'base-tokens.txt') };
const ear = new sherpa.OfflineRecognizer({ featConfig: { sampleRate: RATE, featureDim: 80 }, modelConfig: { ...model, numThreads: Math.max(2, Math.min(4, cpus().length >> 1)), provider: 'cpu' } });
function hear(pcm) {
  const out = [];
  for (const part of pieces(pcm, RATE)) {
    const x = new Float32Array(part.length + RATE * .6); x.set(part, RATE * .3);                      // a little silence around it: words at the very edge are heard worse
    const s = ear.createStream(); s.acceptWaveform({ sampleRate: RATE, samples: x }); ear.decode(s); out.push(ear.getResult(s).text.trim());
  }
  return out.join(' ').replace(/[[(](blank_audio|music|silence|musik)[\])]/gi, '').replace(/<unk>/g, '').replace(/\s+/g, ' ').trim();
}
process.on('message', m => { let r; try { const b = Buffer.from(m.pcm, 'base64'), i = new Int16Array(b.buffer.slice(b.byteOffset, b.byteOffset + b.byteLength)); r = { text: i.length < RATE * .15 ? '' : hear(Float32Array.from(i, v => v / 32768)) }; } catch (e) { r = { error: String(e.message || e) }; } if (process.connected) process.send({ id: m.id, ...r }); });
process.on('disconnect', () => process.exit());
