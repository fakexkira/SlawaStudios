// Windows: the pulse of the music. It talks to the sound system in a process of its own, so that if a driver misbehaves only this ends.
import koffi from 'koffi';
// How loud the computer is right now. This reads the volume meter, it does not record anything.
let meter;
function peak() {
  if (meter === null) return 0;
  try {
    if (!meter) {
      const o = koffi.load('ole32.dll'), guid = s => { const h = s.replace(/-/g, ''), b = Buffer.alloc(16); b.writeUInt32LE(parseInt(h.slice(0, 8), 16), 0); b.writeUInt16LE(parseInt(h.slice(8, 12), 16), 4); b.writeUInt16LE(parseInt(h.slice(12, 16), 16), 6); Buffer.from(h.slice(16), 'hex').copy(b, 8); return b; };
      o.func('int32 __stdcall CoInitializeEx(void*, uint32)')(null, 0); const out = [null], make = o.func('int32 __stdcall CoCreateInstance(void*, void*, uint32, void*, _Out_ void**)');
      if (make(guid('BCDE0395-E52F-467C-8E3D-C4579291692E'), null, 23, guid('A95664D2-9614-4F35-A746-DE8DB63617E6'), out)) throw 0; const en = out[0];
      const slot = (obj, i, proto) => koffi.decode(koffi.decode(koffi.decode(obj, 'void*'), i * 8, 'void*'), koffi.proto(proto));
      if (slot(en, 4, 'int32 __stdcall AxEndpoint(void*, int, int, _Out_ void**)')(en, 0, 1, out)) throw 0; const dev = out[0];
      if (slot(dev, 3, 'int32 __stdcall AxActivate(void*, void*, uint32, void*, _Out_ void**)')(dev, guid('C02216F6-8C67-4B5B-9D00-D008E73E0064'), 23, null, out)) throw 0;
      const m = out[0], get = slot(m, 3, 'int32 __stdcall AxPeak(void*, _Out_ float*)'); meter = () => { const v = [0]; return get(m, v) ? 0 : v[0]; };
    }
    return meter();
  } catch { meter = null; return 0; }
}
setInterval(() => { if (!process.connected) process.exit(); process.send(peak()); }, 66); process.on('disconnect', () => process.exit());
