// Engine im Hintergrund-Thread: laedt die nach JavaScript uebersetzte Java-Engine (core.js)
// und beantwortet Auftraege der Oberflaeche. So bleibt das Brett fluessig, waehrend die KI rechnet.
importScripts('core.js');

const core = self;

onmessage = (e) => {
  const { id, fn, args } = e.data;
  let result = null;
  let error = null;
  try {
    if (typeof core[fn] !== 'function') throw new Error('Unbekannte Funktion: ' + fn);
    result = core[fn].apply(null, args || []);
  } catch (err) {
    error = String((err && err.message) || err);
  }
  postMessage({ id, result, error });
};
