"""v3: kurze Übergangsvideos + scharfe Standbilder.

Pro Folie i entsteht
  build/v3/tNN.mp4   Übergang: Standbild der Vorfolie -> Effekt -> Kamerafahrt des neuen Clips (beschleunigt,
                     Bewegungsunschärfe) -> landet exakt auf dem Standbild der Folie. Mit Ton (Whoosh, Hit, Ereignisse).
  build/v3/sNN.jpg   Standbild der Folie (1920x1080, HQ-Render, gleiches Grading wie das Video)
  build/v3/tNN.json  Dauer in ms
Aufruf: python3 trans.py [NN ...]   (ohne Argumente: alle Folien aus build/v3/plan.json)
"""
import os, sys, json, math, subprocess, shutil
import numpy as np
from PIL import Image, ImageFilter
import post
from post import CLIPS, AMB, EVT, SR, lpf, bpf, noise, norm, layer, event, wav

HERE = os.path.dirname(os.path.abspath(__file__))
RENDER = '/home/user/render'
HQ = os.path.join(RENDER, 'hq')
OUT = os.path.join(HERE, '..', 'build', 'v3'); os.makedirs(OUT, exist_ok=True)
TMP = '/tmp/claude-0/s/880449286303/scratchpad/trans'
FPS, W, H = 24, 1280, 720
ACTION = {'c31': 2.6, 'c40': 2.4, 'c22': 2.2, 'c29': 2.2, 'c34': 1.6, 'c26': 1.8, 'c24': 1.8}   # Clip -> Zeitraffer (statt Ease)

# ------------------------------------------------------------------ Grading (für Video UND Standbild identisch)
LOOK = {  # Kontrast, Sättigung, Kanalfaktoren R,G,B, Bloom
    'cold':  (1.38, 0.60, (0.93, 1.0, 1.10), 0.22),
    'warm':  (1.42, 0.88, (1.10, 1.0, 0.82), 0.26),
    'day':   (1.28, 0.80, (1.02, 1.0, 0.97), 0.18),
}
_vig = {}
def vignette(w, h):
    if (w, h) not in _vig:
        y, x = np.mgrid[0:h, 0:w].astype(np.float32)
        r = np.sqrt(((x - w / 2) / (w / 2)) ** 2 + ((y - h / 2) / (h / 2)) ** 2) / math.sqrt(2)
        _vig[(w, h)] = (1 - 0.62 * np.clip(r, 0, 1) ** 2.4)[..., None]
    return _vig[(w, h)]

GAMMA = {'c06': 0.84, 'c07': 0.84, 'c10': 0.86, 'c11': 0.72, 'c13': 0.76, 'c39': 0.8, 'c01': 0.76, 'c14': 0.76, 'c21': 0.68, 'c40': 0.75, 'c04': 1.0, 'c29': 1.08, 'c33': 1.12, 'c44': 1.1}
def grade(im, clip):
    """PIL RGB -> PIL RGB, Filmlook: Kontrast, offene Schatten, Bloom, Vignette."""
    k, s, ch, bl = LOOK[post.MOOD.get(clip, 'cold')]
    x = np.asarray(im, dtype=np.float32) / 255
    x = x ** GAMMA.get(clip, 0.88)                            # Schatten öffnen: Landschaft, Rauch und Mauern bleiben lesbar
    x = x * (1 + (np.array(ch, np.float32) - 1) * 0.6)
    lum = (x @ np.array([0.299, 0.587, 0.114], np.float32))[..., None]
    x = lum + (x - lum) * s
    x = np.clip((x - 0.36) * (1 + (k - 1) * 0.4) + 0.36, 0, 1)
    x = np.clip((x - 0.015) / 0.975, 0, 1)
    w, h = im.size
    hi = np.clip((x - 0.55) / 0.45, 0, 1)
    glow = np.asarray(Image.fromarray((hi * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(w / 55)), dtype=np.float32) / 255
    x = 1 - (1 - x) * (1 - glow * bl)                         # Screen-Bloom
    x = x * vignette(w, h)
    return Image.fromarray((np.clip(x, 0, 1) * 255).astype(np.uint8))

def sharpen(im): return im.filter(ImageFilter.UnsharpMask(radius=2, percent=60, threshold=2))

def grain(x, amt=0.035, seed=None):
    r = np.random.default_rng(seed)
    n = r.standard_normal((x.shape[0] // 2, x.shape[1] // 2, 1)).astype(np.float32)
    n = np.repeat(np.repeat(n, 2, 0), 2, 1)
    return np.clip(x + n * amt, 0, 1)

# ------------------------------------------------------------------ Quellen
def hq_still(clip):
    p = os.path.join(HQ, clip + '.png')
    if not os.path.exists(p):           # Ersatz: Low-Res-Frame (nur für Tests)
        p = os.path.join(RENDER, clip, f'{CLIPS[clip][1]:04d}.png')
    return Image.open(p).convert('RGB').resize((1920, 1080), Image.LANCZOS)

_cache = {}
def raw(clip, f):
    key = (clip, f)
    if key not in _cache:
        if len(_cache) > 40: _cache.clear()
        _cache[key] = np.asarray(Image.open(os.path.join(RENDER, clip, f'{f:04d}.png')).convert('RGB'), dtype=np.float32)
    return _cache[key]

def move_frames(clip):
    """Liste (Bild 1280x720 gegradet, Quellframe) für die beschleunigte Fahrt; plus Zeitabbildung."""
    a, b, _ = CLIPS[clip]
    if clip in ACTION:
        n = int(round((b - a) / FPS / ACTION[clip] * FPS))
        f = lambda t: t * (1.12 - 0.12 * t)                       # fast linear, sanftes Landen
    else:
        n = int(np.clip((b - a) / 3.2, 26, 40))
        f = lambda t: 1 - (1 - t) ** 2.6                           # Wucht am Anfang, weiches Ausrollen
    ts = np.linspace(0, 1, n)
    src = a + (b - a) * np.array([f(t) for t in ts])
    out = []
    for i, s in enumerate(src):
        lo = src[i - 1] if i else s; hi = src[i + 1] if i + 1 < n else s
        span = [int(round(v)) for v in np.linspace((lo + s) / 2, (hi + s) / 2, 5)]  # Bewegungsunschärfe
        span = sorted(set(min(b, max(a, v)) for v in span))
        acc = sum(raw(clip, v) for v in span) / len(span)
        im = Image.fromarray(acc.astype(np.uint8)).resize((W, H), Image.BICUBIC)
        out.append((grade(im, clip), s))
    return out, src

# ------------------------------------------------------------------ Effekte (numpy float 0..1, HxWx3)
def zoom(x, z, cx=0.5, cy=0.5):
    im = Image.fromarray((x * 255).astype(np.uint8)); w, h = im.size
    cw, chh = w / z, h / z; l = cx * w - cw / 2; t = cy * h - chh / 2
    return np.asarray(im.resize((w, h), Image.BILINEAR, box=(l, t, l + cw, t + chh)), dtype=np.float32) / 255

def radial(x, z, n=5):
    return sum(zoom(x, 1 + (z - 1) * k / (n - 1)) for k in range(n)) / n

def hblur(x, px):
    if px < 1: return x
    k = int(px); acc = np.zeros_like(x)
    for d in np.linspace(-k, k, 7).astype(int): acc += np.roll(x, d, 1)
    return acc / 7

def rgbsplit(x, px):
    y = x.copy(); y[..., 0] = np.roll(x[..., 0], int(px), 1); y[..., 2] = np.roll(x[..., 2], -int(px), 1); return y

def slices(x, amt, seed):
    r = np.random.default_rng(seed); y = x.copy(); h = x.shape[0]
    for _ in range(int(6 + 10 * amt)):
        t = r.integers(0, h - 20); hh = r.integers(6, 60); y[t:t + hh] = np.roll(x[t:t + hh], int(r.integers(-1, 2) * amt * r.uniform(40, 220)), 1)
    return y

def burn(x, a):
    warm = np.array([1.0, 0.62, 0.25], np.float32)
    return np.clip(x * (1 + 2.2 * a) + warm * a * 0.9, 0, 1)

def out_phase(style, P, n=8):
    """Abgang aus dem Vorbild P."""
    fr = []
    for i in range(n):
        t = (i + 1) / n; e = t * t
        if style == 'punch':
            y = radial(P, 1 + 0.5 * e); y = np.clip(y + e ** 3 * 1.0, 0, 1)
        elif style == 'whip':
            y = hblur(np.roll(P, -int(W * 0.35 * e), 1), 120 * e); y = y * (1 - 0.3 * e)
        elif style == 'glitch':
            y = slices(rgbsplit(P, 30 * e), e, i); y = y * (1 - 0.15 * e)
            if i == n - 2: y = 1 - y * 0.6
        elif style == 'burn':
            y = burn(radial(P, 1 + 0.2 * e), e)
        else:  # black
            y = P * (1 - e)
        fr.append(y)
    return fr

def in_fx(style, x, i, n=5):
    """Anfang der Fahrt: Effekt klingt ab."""
    if i >= n: return x
    a = 1 - (i + 1) / (n + 1)
    if style == 'punch': return np.clip(x + a ** 1.5 * 0.9, 0, 1)
    if style == 'whip': return hblur(np.roll(x, int(W * 0.25 * a * a), 1), 100 * a)
    if style == 'glitch': return slices(rgbsplit(x, 26 * a), a, 50 + i)
    if style == 'burn': return burn(x, a * 0.8)
    return x * (1 - a)

# ------------------------------------------------------------------ Ton
def whoosh(n, rise=True):
    t = np.arange(n) / SR; T = t[-1]
    env = (t / T) ** 2 if rise else np.sin(np.pi * t / T)
    out = np.zeros(n); x = noise(n)
    for lo, hi, g in ((150, 900, 0.6), (900, 3500, 0.4), (3500, 9000, 0.25)): out += bpf(x, lo, hi) * g
    return norm(out * env) * 0.55

def hit(kind):
    t = np.arange(int(SR * 1.6)) / SR
    sub = np.sin(2 * np.pi * (48 + 60 * np.exp(-t * 20)) * t) * np.exp(-t * 3.2)
    crack = bpf(noise(len(t)), 1200, 9000) * np.exp(-t * 28)
    body = lpf(noise(len(t)), 220) * np.exp(-t * 6)
    if kind == 'glitch': crack = bpf(noise(len(t)), 2000, 12000) * (np.sign(np.sin(2 * np.pi * 60 * t)) * 0.5 + 0.5) * np.exp(-t * 18)
    if kind == 'burn': body = lpf(noise(len(t)), 600) * np.exp(-t * 2.5)
    return norm(sub * 1.0 + crack * 0.5 + body * 0.6) * 0.9

def soundtrack(nframes, n_out, clip, style, src):
    n = int(nframes / FPS * SR); st = np.zeros((n, 2))
    no = int(n_out / FPS * SR)
    w = whoosh(no + int(0.15 * SR)); st[:len(w)] += np.stack([w, w * 0.85], 1)[:n]
    h = hit(style); i0 = max(0, no - int(0.02 * SR)); L = min(len(h), n - i0); st[i0:i0 + L] += np.stack([h, h], 1)[:L]
    amb = sum(layer(k, n - no) for k in AMB.get(clip, ['room'])) * 1.4
    fade = np.minimum(1, np.arange(n - no) / (0.25 * SR)); amb = amb * fade
    st[no:, 0] += amb; st[no:, 1] += np.roll(amb, int(SR * 0.013))
    a = CLIPS[clip][0]
    for f, k in EVT.get(clip, []):
        idx = np.searchsorted(src, a + f)
        if idx >= len(src): continue
        e = event(k); speed = ACTION.get(clip, 1.0)
        i = int((n_out + idx) / FPS * SR)
        if i < n: L = min(len(e), n - i); st[i:i + L] += np.stack([e[:L], e[:L] * 0.92], 1)
    tail = int(0.25 * SR); st[-tail:] *= np.linspace(1, 0, tail)[:, None]
    return st / max(1.0, np.abs(st).max() / 0.95)

# ------------------------------------------------------------------ Zusammenbau
def still_graded(clip):
    p = os.path.join(TMP, 'still_' + clip + '.png')
    if os.path.exists(p) and os.path.getmtime(p) > os.path.getmtime(os.path.join(HQ, clip + '.png') if os.path.exists(os.path.join(HQ, clip + '.png')) else __file__):
        return Image.open(p)
    s = sharpen(grade(hq_still(clip), clip)); s.save(p); return s

def build(nn, clip, prev, style):
    S = still_graded(clip)
    S.save(os.path.join(OUT, f's{nn:02d}.jpg'), quality=88, optimize=True, progressive=True)
    Sv = np.asarray(S.resize((W, H), Image.LANCZOS), dtype=np.float32) / 255
    if prev is None:
        P = np.zeros((H, W, 3), np.float32); style_o = 'black'
    else:
        P = np.asarray(still_graded(prev).resize((W, H), Image.LANCZOS), dtype=np.float32) / 255; style_o = style
    if prev == clip:                                  # gleicher Ort (z. B. Zwischenurteile): nur kurzer Glitch
        seq = out_phase('glitch', P, 6) + [P * 0.9, Sv * 0.95] + [Sv] * 4; src = np.array([0.0]); n_out = 6
    else:
        seq = [P] * 2 + out_phase(style_o, P); n_out = len(seq)
        mv, src = move_frames(clip)
        XF = 7
        for i, (im, s) in enumerate(mv):
            x = np.asarray(im, dtype=np.float32) / 255
            x = in_fx(style_o, x, i)
            j = i - (len(mv) - XF)
            if j >= 0: a = (j + 1) / XF; x = x * (1 - a) + Sv * a
            seq.append(x)
        seq += [Sv] * 3
    d = os.path.join(TMP, f't{nn:02d}'); shutil.rmtree(d, ignore_errors=True); os.makedirs(d)
    for i, x in enumerate(seq):
        g = 0.03 if i < len(seq) - 4 else 0.0              # letzte Bilder rauschfrei = deckungsgleich mit Standbild
        Image.fromarray((grain(x, g, i) * 255).astype(np.uint8)).save(os.path.join(d, f'{i:05d}.jpg'), quality=93)
    au = soundtrack(len(seq), n_out, clip, style_o, src); wp = d + '.wav'; wav(wp, au)
    outp = os.path.join(OUT, f't{nn:02d}.mp4')
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(FPS), '-i', os.path.join(d, '%05d.jpg'), '-i', wp,
                    '-c:v', 'libx264', '-preset', 'slow', '-crf', '23', '-maxrate', '3000k', '-bufsize', '6000k', '-pix_fmt', 'yuv420p',
                    '-g', '24', '-c:a', 'aac', '-b:a', '96k', '-shortest', '-movflags', '+faststart', outp], check=True)
    Image.open(os.path.join(d, '00000.jpg')).save(os.path.join(OUT, f'p{nn:02d}.jpg'), quality=85)   # Poster = erstes Bild
    ms = round(len(seq) / FPS * 1000)
    json.dump({'ms': ms, 'frames': len(seq)}, open(os.path.join(OUT, f't{nn:02d}.json'), 'w'))
    shutil.rmtree(d); os.remove(wp)
    print(f't{nn:02d} {prev}->{clip} [{style_o}] {len(seq)} Frames {ms} ms {os.path.getsize(outp)/1e6:.2f} MB', flush=True)


if __name__ == '__main__':
    os.makedirs(TMP, exist_ok=True)
    plan = json.load(open(os.path.join(OUT, 'plan.json')))      # [{nn, clip, style}]
    if sys.argv[1:2] == ['stills']:                             # nur Standbilder (Layout-Test)
        for e in plan: still_graded(e['clip']).save(os.path.join(OUT, f"s{e['nn']:02d}.jpg"), quality=88, optimize=True, progressive=True)
        sys.exit(0)
    if sys.argv[1:2] == ['ready']:                              # alles bauen, wofür beide HQ-Standbilder vorliegen
        skip = set(int(a) for a in sys.argv[2:])
        for k, e in enumerate(plan):
            prev = plan[k - 1]['clip'] if k else None
            need = [e['clip']] + ([prev] if prev else [])
            if e['nn'] in skip or not all(os.path.exists(os.path.join(HQ, c + '.png')) for c in need): continue
            js = os.path.join(OUT, f"t{e['nn']:02d}.json")
            if os.path.exists(js) and all(os.path.getmtime(js) > os.path.getmtime(os.path.join(HQ, c + '.png')) for c in need): continue
            build(e['nn'], e['clip'], prev, e['style'])
        sys.exit(0)
    want = set(int(a) for a in sys.argv[1:])
    for k, e in enumerate(plan):
        if want and e['nn'] not in want: continue
        prev = plan[k - 1]['clip'] if k else None
        build(e['nn'], e['clip'], prev, e['style'])
