// Runs in its own process so recognising speech never makes the core stutter.
import { createRequire } from 'node:module';
import { writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { throat } from './throat.js';
import { PACKS, VOICE_DIR, has } from './packs.mjs';
const sherpa = createRequire(import.meta.url)('sherpa-onnx-node');
const at = (p, f) => join(VOICE_DIR, PACKS[p].dir, f);
let ear; const mouths = {};
const getEar = () => ear ??= new sherpa.OfflineRecognizer({ featConfig: { sampleRate: 16000, featureDim: 80 }, modelConfig: {
  whisper: { encoder: at('ear', 'base-encoder.int8.onnx'), decoder: at('ear', 'base-decoder.int8.onnx'), language: '', task: 'transcribe', tailPaddings: 800 },
  tokens: at('ear', 'base-tokens.txt'), numThreads: 3, provider: 'cpu' } });
const getMouth = l => mouths[l] ??= new sherpa.OfflineTts({ model: { vits: {
  model: at(l, PACKS[l].probe), tokens: at(l, 'tokens.txt'), dataDir: at(l, 'espeak-ng-data'), noiseScale: .667, noiseScaleW: .8, lengthScale: 1.0 }, numThreads: 2, provider: 'cpu' }, maxNumSentences: 1 });
const f32 = b64 => { const b = Buffer.from(b64, 'base64'); return new Float32Array(b.buffer.slice(b.byteOffset, b.byteOffset + b.byteLength - b.byteLength % 4)); };

function hear(pcm) {
  const out = [], step = 16000 * 28;
  for (let i = 0; i < pcm.length; i += step) {
    const part = pcm.slice(i, i + step); if (part.length < 3200) break;
    const s = getEar().createStream(); s.acceptWaveform({ sampleRate: 16000, samples: part }); getEar().decode(s); out.push(getEar().getResult(s).text.trim());
  }
  return out.join(' ').replace(/[[(](blank_audio|music|silence|musik)[\])]/gi, '').trim();
}

// ---------- the microphone: open only while it listens or waits for its name ----------
const { PvRecorder } = createRequire(import.meta.url)('@picovoice/pvrecorder-node');
const tell = (ev, v) => process.connected && process.send({ ev, v });
const recent = [];                                                                 // the last 1.6 s: to check the wake word, and so a first syllable is never lost
let mic = null, waiting = false, parts = null, auto = false, quiet = 0, talked = 0, floor = .004, beatAt = 0;
let kws, ks; const KW = join(VOICE_DIR, 'axon-keywords.txt');
function spotter() {
  if (kws) return; const m = x => at('wake', `${x}-epoch-12-avg-2-chunk-16-left-64.int8.onnx`);
  writeFileSync(KW, ['▁A X ON', '▁A X AN', '▁A X EN', '▁O X ON', '▁A K S ON', '▁A C S ON', '▁A CK S ON', '▁A X O NE', '▁HE Y ▁A X ON'].map(t => `${t} :3.0 #0.05 @AXON`).join('\n') + '\n');
  kws = new sherpa.KeywordSpotter({ featConfig: { sampleRate: 16000, featureDim: 80 }, modelConfig: { transducer: { encoder: m('encoder'), decoder: m('decoder'), joiner: m('joiner') }, tokens: at('wake', 'tokens.txt'), numThreads: 1, provider: 'cpu' }, keywordsFile: KW }); ks = kws.createStream();
}
function called(f) { ks.acceptWaveform({ sampleRate: 16000, samples: f }); let hit = false; while (kws.isReady(ks)) { kws.decode(ks); if (kws.getResult(ks).keyword) { hit = true; kws.reset(ks); } } return hit; }
// A sound device that is just waking up or changing over misses a few reads. Only a lasting silence counts as gone.
// The spotter is quick but hears Axon in Sachsen, taxes and Alexander. The recogniser listens to the same second and a half and sorts those out.
const really = t => /(^|[^\p{L}])a(x|ks|cks|cs)[oaeu]/iu.test(t) || !/\p{L}(achs|ax|aks|ex)|achse|alex|axis|action/iu.test(t);
function meant() { const y = new Float32Array(recent.length * 512); recent.forEach((f, i) => y.set(f, i * 512)); return really(hear(y)); }
async function frame(r, alive) { for (let i = 0; ; i++) { try { return await r.read(); } catch (e) { if (i > 25 || !alive()) throw e; await new Promise(res => setTimeout(res, 120)); } } }
async function open() {
  if (mic) return; const r = mic = new PvRecorder(512, -1, 500); r.start();                          // keeps 16 s while this process is busy speaking or recognising
  (async () => {
    try {
      while (mic === r) {
        const raw = await frame(r, () => mic === r), f = new Float32Array(raw.length); let e = 0; for (let i = 0; i < raw.length; i++) { f[i] = raw[i] / 32768; e += f[i] * f[i]; } e = Math.sqrt(e / f.length);
        if (!parts) { floor = Math.min(.03, Math.max(.0015, e < floor ? floor * .9 + e * .1 : floor * 1.002)); recent.push(f); if (recent.length > 50) recent.shift(); if (waiting && called(f)) { const yes = meant(); recent.length = 0; if (yes) tell('wake'); } continue; }
        parts.push(f); tell('level', Math.min(1, e * 9));
        const loud = e > Math.max(.008, floor * 3.2); if (loud) { talked++; quiet = 0; } else quiet++;
        if (auto && talked > 5 && quiet > 34) { auto = false; tell('over', 'said'); } else if (auto && talked <= 5 && quiet > 170) { auto = false; tell('over', 'nothing'); }   // 1.1 s of silence ends it, 5.5 s without a word gives up
        if (parts.length > 3750) { parts.shift(); if (auto) { auto = false; tell('over', 'said'); } }                                                                                     // two minutes at most
      }
    } catch { if (mic === r) { mic = null; tell('over', 'broken'); } }
    r.stop(); r.release();
  })();
}
const shutMic = () => { if (!waiting && !parts) mic = null; };

// ---------- Linux: the pulse of what is playing, from the output's own monitor. Only the loudness is kept. ----------
let ear2 = null;
async function music(on) {
  if (!on) { ear2 = null; return; } if (ear2 || process.platform !== 'linux') return;
  const i = PvRecorder.getAvailableDevices().findIndex(d => /^monitor of/i.test(d)); if (i < 0) return;
  const r = ear2 = new PvRecorder(512, i); r.start();
  (async () => { try { while (ear2 === r) { const f = await frame(r, () => ear2 === r); let e = 0; for (const v of f) e += v * v; const now = Date.now(); if (now - beatAt > 45) { beatAt = now; tell('beat', Math.min(1, Math.sqrt(e / f.length) / 32768 * 4)); } } } catch { ear2 = null; } r.stop(); r.release(); })();
}

const OPS = {
  hear: m => ({ text: hear(f32(m.pcm)) }),
  say: m => { const a = getMouth(m.lang === 'en' && !has('en') ? 'old' : m.lang).generate({ text: m.text, sid: 0, speed: 1.06, enableExternalBuffer: false }), pcm = throat(a.samples, a.sampleRate); return { pcm: Buffer.from(pcm.buffer).toString('base64'), rate: a.sampleRate }; },
  listen: async m => { auto = !!m.auto; quiet = talked = 0; parts = recent.splice(0).slice(auto ? 0 : -12); try { await open(); } catch (e) { parts = null; mic = null; throw new Error('no microphone'); } return {}; },
  stop: () => { const p = parts || []; parts = null; auto = false; shutMic(); const all = new Float32Array(p.length * 512); p.forEach((f, i) => all.set(f, i * 512)); return { text: talked > 3 ? hear(all) : '' }; },
  drop: () => { parts = null; auto = false; shutMic(); return {}; },
  wake: async m => { waiting = !!m.on; if (waiting) { spotter(); await open(); } else shutMic(); return {}; },
  music: async m => { await music(m.on); return {}; },
};
process.on('message', async m => { let r; try { r = await OPS[m.op](m); } catch (e) { r = { error: String(e.message || e) }; } if (process.connected) process.send({ id: m.id, ...r }); });
process.on('disconnect', () => process.exit());
