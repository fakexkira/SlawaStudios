// The mouth and the microphone. In its own process so neither makes the core stutter.
import { createRequire } from 'node:module';
import { writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { throat } from './throat.js';
import { judge } from './cut.js';
import { PACKS, VOICE_DIR, has } from './packs.mjs';
const sherpa = createRequire(import.meta.url)('sherpa-onnx-node');
const at = (p, f) => join(VOICE_DIR, PACKS[p].dir, f);
const mouths = {};
const getMouth = l => mouths[l] ??= new sherpa.OfflineTts({ model: { vits: {
  model: at(l, PACKS[l].probe), tokens: at(l, 'tokens.txt'), dataDir: at(l, 'espeak-ng-data'), noiseScale: .667, noiseScaleW: .8, lengthScale: 1.0 }, numThreads: 2, provider: 'cpu' }, maxNumSentences: 1 });
// ---------- the microphone: open only while it listens or waits for its name ----------
const { PvRecorder } = createRequire(import.meta.url)('@picovoice/pvrecorder-node');
const tell = (ev, v) => process.connected && process.send({ ev, v });
const recent = [];                                                                 // the last few seconds while it waits for its name: to check the word, and so nothing said right after it is lost
let wanted = '', first = null, vad = null; let mic = null, waiting = false, parts = null, auto = false, quiet = 0, talked = 0, floor = .004, beatAt = 0, top = .05, since = 999;
let kws, ks; const KW = join(VOICE_DIR, 'axon-keywords.txt');
function spotter() {
  if (kws) return; const m = x => at('wake', `${x}-epoch-12-avg-2-chunk-16-left-64.int8.onnx`);
  writeFileSync(KW, ['▁A X ON', '▁A X AN', '▁A X EN', '▁O X ON', '▁A K S ON', '▁A C S ON', '▁A CK S ON', '▁A X O NE', '▁HE Y ▁A X ON'].map(t => `${t} :3.0 #0.05 @AXON`).join('\n') + '\n');
  kws = new sherpa.KeywordSpotter({ featConfig: { sampleRate: 16000, featureDim: 80 }, modelConfig: { transducer: { encoder: m('encoder'), decoder: m('decoder'), joiner: m('joiner') }, tokens: at('wake', 'tokens.txt'), numThreads: 1, provider: 'cpu' }, keywordsFile: KW }); ks = kws.createStream();
}
function called(f) { ks.acceptWaveform({ sampleRate: 16000, samples: f }); let hit = false; while (kws.isReady(ks)) { kws.decode(ks); if (kws.getResult(ks).keyword) { hit = true; kws.reset(ks); } } return hit; }
const pack = l => { const out = new Int16Array(l.length * 512); l.forEach((f, i) => { for (let k = 0; k < 512; k++) out[i * 512 + k] = Math.max(-32768, Math.min(32767, f[k] * 32768)); }); return Buffer.from(out.buffer).toString('base64'); };
// Is that a voice? A small network decides, which works for quiet microphones and next to a fan, where loudness alone does not.
function voiced(f, e) {
  if (vad === null) try { vad = has('vad') && new sherpa.Vad({ sileroVad: { model: at('vad', 'silero_vad.onnx'), threshold: .45, minSpeechDuration: .1, minSilenceDuration: .2, windowSize: 512 }, sampleRate: 16000, numThreads: 1, provider: 'cpu' }, 20); } catch { vad = false; }
  if (!vad) return e > Math.max(.004, floor * 3); vad.acceptWaveform(f); while (!vad.isEmpty()) vad.pop(); return vad.isDetected();
}
// A sound device that is just waking up or changing over misses a few reads. Only a lasting silence counts as gone.
async function frame(r, alive) { for (let i = 0; ; i++) { try { return await r.read(); } catch (e) { if (i > 25 || !alive()) throw e; await new Promise(res => setTimeout(res, 120)); } } }
async function open() {
  if (mic) return; const names = PvRecorder.getAvailableDevices(), r = mic = new PvRecorder(512, wanted ? names.indexOf(wanted) : -1, 500); r.start(); let sound, warm; first = new Promise(res => { sound = res; setTimeout(res, 1500); });                          // keeps 16 s while this process is busy speaking or recognising
  (async () => {
    try {
      while (mic === r) {
        const raw = await frame(r, () => mic === r), f = new Float32Array(raw.length); let e = 0; for (let i = 0; i < raw.length; i++) { f[i] = raw[i] / 32768; e += f[i] * f[i]; } e = Math.sqrt(e / f.length); if (e > 0) sound(); else warm ??= setTimeout(sound, 300);   // some microphones send pure silence between words
        if (!parts) { floor = Math.min(.03, Math.max(.0015, e < floor ? floor * .9 + e * .1 : floor * 1.002)); recent.push(f); since++; if (recent.length > 210) recent.shift(); if (waiting && called(f)) { since = 0; tell('maybe', pack(recent.slice(-50))); } continue; }
        parts.push(f); top = Math.max(.02, top * .995, e); tell('level', Math.min(1, e / top * .9));
        if (parts.length > 9375) { auto = false; tell('over', 'said'); continue; }                       // five minutes at most
        if (!auto) continue; if (voiced(f, e)) { talked++; quiet = 0; } else quiet++;
        if (auto && talked > 5 && quiet > 47) { auto = false; tell('over', 'said'); } else if (auto && talked <= 5 && quiet > 170) { auto = false; tell('over', 'nothing'); }   // 1.5 s of silence ends it, 5.5 s without a word gives up
      }
    } catch { if (mic === r) { mic = null; tell('over', 'broken'); } } sound();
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
  mics: () => ({ list: PvRecorder.getAvailableDevices().filter(d => !/^monitor of/i.test(d)) }),
  mic: async m => { wanted = PvRecorder.getAvailableDevices().includes(m.name) ? m.name : ''; if (mic) { mic = null; await open(); } return {}; },
  say: m => { const a = getMouth(m.lang === 'en' && !has('en') ? 'old' : m.lang).generate({ text: m.text, sid: 0, speed: 1.06, enableExternalBuffer: false }), pcm = throat(a.samples, a.sampleRate); return { pcm: Buffer.from(pcm.buffer).toString('base64'), rate: a.sampleRate }; },
  listen: async m => { auto = !!m.auto; quiet = talked = 0; const before = auto ? Math.min(recent.length, since) : 0; parts = recent.splice(0).slice(auto ? -(before + 50) : -12); try { vad?.reset?.(); await open(); await first; if (auto && before) for (const f of parts.slice(50, 50 + before)) if (voiced(f, 0)) talked++; } catch (e) { parts = null; mic = null; throw new Error('no microphone'); } return {}; },
  // People let go of the button while still saying the last word, so it listens a little longer.
  stop: async () => { if (parts && mic) await new Promise(res => setTimeout(res, 380)); const p = parts || []; parts = null; auto = false; shutMic(); const all = new Float32Array(p.length * 512); p.forEach((f, i) => all.set(f, i * 512)); return { pcm: p.length ? pack(p) : '', mic: judge(all) }; },
  drop: () => { parts = null; auto = false; shutMic(); return {}; },
  wake: async m => { waiting = !!m.on; if (waiting) { spotter(); await open(); } else shutMic(); return {}; },
  music: async m => { await music(m.on); return {}; },
};
process.on('message', async m => { let r; try { r = await OPS[m.op](m); } catch (e) { r = { error: String(e.message || e) }; } if (process.connected) process.send({ id: m.id, ...r }); });
process.on('disconnect', () => process.exit());
