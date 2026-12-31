// Offline speech. Pinned by hash; all three are free to use
// (Whisper base: MIT. "norman": public-domain LibriVox recordings. "thorsten": CC0).
import { join } from 'node:path';
import { HOME } from '../shared/settings.mjs';
export const VOICE_DIR = join(HOME, 'voice');
const REL = 'https://github.com/k2-fsa/sherpa-onnx/releases/download/';
export const PACKS = {
  ear:   { dir: 'sherpa-onnx-whisper-base', url: REL + 'asr-models/sherpa-onnx-whisper-base.tar.bz2', mb: 208, sha: '911b2083efd7c0dca2ac3b358b75222660dc09fb716d64fbfc417ba6c99ff3de', probe: 'base-encoder.int8.onnx' },
  en:    { dir: 'vits-piper-en_US-norman-medium', url: REL + 'tts-models/vits-piper-en_US-norman-medium.tar.bz2', mb: 67, sha: '1f32065d480abe9abc7c7f91442125d0b34c1cc065d1e600466cac408eabf3b8', probe: 'en_US-norman-medium.onnx' },
  de:    { dir: 'vits-piper-de_DE-thorsten-medium', url: REL + 'tts-models/vits-piper-de_DE-thorsten-medium.tar.bz2', mb: 67, sha: '50487d9c95fdf2191f31d2588569381063ba1591dcd4c7d4bdd30f12b2191714', probe: 'de_DE-thorsten-medium.onnx' },
};
