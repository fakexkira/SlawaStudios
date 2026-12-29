// Draws one 1080×1440 slide. Used by render.js (JPG export) and by the page's slide maker.
const W = 1080, H = 1440, FONT = '"TikTok Sans Local","Noto Color Emoji","Apple Color Emoji",sans-serif';

function wrap(ctx, text, max) {
  const out = [];
  for (const para of text.split('\n')) {
    let line = '';
    for (const w of para.split(' ')) {
      const t = line ? line + ' ' + w : w;
      if (line && ctx.measureText(t).width > max) { out.push(line); line = w; } else line = t;
    }
    out.push(line);
  }
  return out;
}
// Same number of lines, but evenly filled, so no single word is left alone.
function balanced(ctx, text, max) {
  const n = wrap(ctx, text, max).length; let lo = max;
  while (lo > 200 && wrap(ctx, text, lo - 20).length === n) lo -= 20;
  const lines = wrap(ctx, text, lo);
  return lines.every(l => ctx.measureText(l).width <= max) ? lines : wrap(ctx, text, max);
}
function cover(ctx, img, x, y, w, h) {
  const iw = img.naturalWidth || img.width, ih = img.naturalHeight || img.height, s = Math.max(w / iw, h / ih);
  ctx.drawImage(img, (iw - w / s) / 2, (ih - h / s) / 2, w / s, h / s, x, y, w, h);
}
// White rounded box behind each line, like the TikTok editor's text style.
function boxed(ctx, text, y, size, o = {}) {
  const lh = size * 1.36, pad = size * 0.38, r = size * 0.24;
  ctx.font = `700 ${size}px ${FONT}`; ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
  const lines = balanced(ctx, text, o.max || 860);
  ctx.fillStyle = o.bg || '#fff';
  lines.forEach((l, i) => { const w = ctx.measureText(l).width + pad * 2; ctx.beginPath(); ctx.roundRect(W / 2 - w / 2, y + i * lh - 1, w, lh + 2, r); ctx.fill(); });
  ctx.fillStyle = o.fg || '#111';
  lines.forEach((l, i) => ctx.fillText(l, W / 2, y + i * lh + lh / 2 + size * 0.04));
  return y + lines.length * lh;
}
function heightOf(ctx, text, size, max = 860) { ctx.font = `700 ${size}px ${FONT}`; return wrap(ctx, text, max).length * size * 1.36; }
// White text with a black outline.
function outlined(ctx, text, x, y, size, max, align = 'left') {
  ctx.font = `700 ${size}px ${FONT}`; ctx.textAlign = align; ctx.textBaseline = 'middle'; ctx.lineJoin = 'round';
  const lines = wrap(ctx, text, max), lh = size * 1.24;
  for (const [i, l] of lines.entries()) {
    const ty = y + i * lh + lh / 2;
    ctx.lineWidth = size * 0.2; ctx.strokeStyle = '#000'; ctx.strokeText(l, x, ty);
    ctx.fillStyle = '#fff'; ctx.fillText(l, x, ty);
  }
  return y + lines.length * lh;
}
function drawSlide(ctx, s, img, ad) {
  ctx.fillStyle = '#222'; ctx.fillRect(0, 0, W, H);
  if (img) cover(ctx, img, 0, 0, W, H);
  ctx.fillStyle = `rgba(0,0,0,${s.dim ?? (s.list ? 0.42 : 0.12)})`; ctx.fillRect(0, 0, W, H);
  if (s.list) {
    let y = boxed(ctx, s.head, 150, 60) + 56;
    const size = s.size || 50, rows = s.list.map(t => { ctx.font = `700 ${size}px ${FONT}`; return wrap(ctx, t, 800).length * size * 1.24; });
    const gap = Math.min(52, (1230 - y - rows.reduce((a, b) => a + b, 0)) / Math.max(1, rows.length - 1));
    s.list.forEach((t, i) => { outlined(ctx, s.plain ? '' : String(i + 1), 100, y, size, 80); outlined(ctx, t, s.plain ? 100 : 170, y, size, 800); y += rows[i] + gap; });
  } else {
    const a = s.size || 72, b = s.subSize || 50, gap = 34;
    const h = heightOf(ctx, s.head, a) + (s.sub ? gap + heightOf(ctx, s.sub, b) : 0);
    let y = s.y ?? (H * 0.44 - h / 2);
    y = boxed(ctx, s.head, y, a);
    if (s.sub) boxed(ctx, s.sub, y + gap, b, { bg: '#111', fg: '#fff' });
  }
  if (ad) { ctx.font = `700 34px ${FONT}`; ctx.textAlign = 'left'; ctx.textBaseline = 'middle'; const w = ctx.measureText('Werbung').width; ctx.fillStyle = '#111'; ctx.beginPath(); ctx.roundRect(60, 60, w + 40, 56, 10); ctx.fill(); ctx.fillStyle = '#fff'; ctx.fillText('Werbung', 80, 89); }
}
