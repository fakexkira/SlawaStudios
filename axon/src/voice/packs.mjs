// Offline speech. Pinned by hash; all are free to use
// (Parakeet TDT 0.6b v3 by NVIDIA: CC BY 4.0, 25 languages. Silero VAD: MIT. Wake word model: Apache-2.0. "hfc_male": Hi-Fi-CAPTAIN by NICT, CC BY-NC-SA 4.0, so not for selling. "norman": public domain. "thorsten": CC0).
import { join } from 'node:path';
import { existsSync } from 'node:fs';
import { homedir } from 'node:os';
import { HOME } from '../shared/settings.mjs';
const old = join(homedir(), '.argus', 'voice');                       // the first version called itself ARGUS; no need to download everything again
export const VOICE_DIR = !process.env.AXON_HOME && !existsSync(join(HOME, 'voice')) && existsSync(old) ? old : join(HOME, 'voice');
const REL = 'https://github.com/k2-fsa/sherpa-onnx/releases/download/';
export const PACKS = {
  ear:   { dir: 'sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8', url: REL + 'asr-models/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8.tar.bz2', mb: 488, sha: '45894326b0394a80b928be7f80dad937e94275acd0ebbd8de356c95f4d539f9d', probe: 'joiner.int8.onnx' },
  vad:   { dir: 'silero', file: 'silero_vad.onnx', url: REL + 'asr-models/silero_vad.onnx', mb: 1, sha: '9e2449e1087496d8d4caba907f23e0bd3f78d91fa552479bb9c23ac09cbb1fd6', probe: 'silero_vad.onnx' },               // tells speech from noise
  earold: { dir: 'sherpa-onnx-whisper-base', probe: 'base-encoder.int8.onnx' },                         // the first, much weaker ears: only used until the new ones are there
  en:    { dir: 'vits-piper-en_US-hfc_male-medium', url: REL + 'tts-models/vits-piper-en_US-hfc_male-medium.tar.bz2', mb: 67, sha: '76388f84acfca8ba5c0ed1636a26ada14c598abd52e76f110d4756fe326fc5f2', probe: 'en_US-hfc_male-medium.onnx' },
  old:   { dir: 'vits-piper-en_US-norman-medium', probe: 'en_US-norman-medium.onnx' },               // the first, deep voice: only used until the new one is there
  de:    { dir: 'vits-piper-de_DE-thorsten-medium', url: REL + 'tts-models/vits-piper-de_DE-thorsten-medium.tar.bz2', mb: 67, sha: '50487d9c95fdf2191f31d2588569381063ba1591dcd4c7d4bdd30f12b2191714', probe: 'de_DE-thorsten-medium.onnx' },
  wake:  { dir: 'sherpa-onnx-kws-zipformer-gigaspeech-3.3M-2024-01-01', url: REL + 'kws-models/sherpa-onnx-kws-zipformer-gigaspeech-3.3M-2024-01-01.tar.bz2', mb: 18, sha: 'f170013b4716e41b62b9bfd809687c207cef798ef9bc6534d524e17af9b6561a', probe: 'tokens.txt' },
};
export const has = p => existsSync(join(VOICE_DIR, PACKS[p].dir, PACKS[p].probe));
