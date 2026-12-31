// Runs in its own process so recognising speech never makes the eye stutter.
import { createRequire } from 'node:module';
import { join } from 'node:path';
import { PACKS, VOICE_DIR } from './packs.mjs';
const sherpa = createRequire(import.meta.url)('sherpa-onnx-node');
const at = (p, f) => join(VOICE_DIR, PACKS[p].dir, f);
let ear; const mouths = {};
const getEar = () => ear ??= new sherpa.OfflineRecognizer({ featConfig: { sampleRate: 16000, featureDim: 80 }, modelConfig: {
  whisper: { encoder: at('ear', 'base-encoder.int8.onnx'), decoder: at('ear', 'base-decoder.int8.onnx'), language: '', task: 'transcribe', tailPaddings: 800 },
  tokens: at('ear', 'base-tokens.txt'), numThreads: 3, provider: 'cpu' } });
const getMouth = l => mouths[l] ??= new sherpa.OfflineTts({ model: { vits: {
  model: at(l, PACKS[l].probe), tokens: at(l, 'tokens.txt'), dataDir: at(l, 'espeak-ng-data'), noiseScale: .55, noiseScaleW: .7, lengthScale: 1.0 }, numThreads: 2, provider: 'cpu' }, maxNumSentences: 1 });
const f32 = b64 => { const b = Buffer.from(b64, 'base64'); return new Float32Array(b.buffer.slice(b.byteOffset, b.byteOffset + b.byteLength - b.byteLength % 4)); };
const b64 = f => Buffer.from(f.buffer, f.byteOffset, f.byteLength).toString('base64');

function hear(pcm) {
  const out = [], step = 16000 * 28;
  for (let i = 0; i < pcm.length; i += step) {
    const part = pcm.slice(i, i + step); if (part.length < 3200) break;
    const s = getEar().createStream(); s.acceptWaveform({ sampleRate: 16000, samples: part }); getEar().decode(s); out.push(getEar().getResult(s).text.trim());
  }
  return out.join(' ').trim();
}
process.on('message', m => {
  try {
    if (m.op === 'hear') process.send({ id: m.id, text: hear(f32(m.pcm)) });
    if (m.op === 'say') { const a = getMouth(m.lang).generate({ text: m.text, sid: 0, speed: .94, enableExternalBuffer: false }); process.send({ id: m.id, pcm: b64(a.samples), rate: a.sampleRate }); }
  } catch (e) { process.send({ id: m.id, error: String(e.message || e) }); }
});
process.on('disconnect', () => process.exit());
