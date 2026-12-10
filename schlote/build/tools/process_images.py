# Historische Bilder -> einheitlicher Duoton-Look (Ruß -> Papier), exakter Zuschnitt je Verwendung
import json, os, sys, glob
import numpy as np
from PIL import Image, ImageOps, ImageFilter
RAW, OUT = 'raw', 'img'
# key: (Seitenverhältnis w/h, Fokus x, Fokus y, Zoom, Modus, Zielbreite px)
CFG = {
 'kind':         (6.28/7.5, .5, .4, 1.0, 'duo', 1500),
 'engels_jung':  (0.8, .5, .38, 1.0, 'duo', 1100),
 'engels_alt':   (0.8, .5, .35, 1.08, 'duo', 1000),
 'marx':         (0.8, .5, .35, 1.0, 'duo', 1000),
 'kersal':       (16/9, .5, .5, 1.0, 'duo', 2400),
 'kennington':   (16/9, .5, .5, 1.0, 'duo', 2400),
 'krupp_werk':   (16/9, .5, .5, 1.0, 'duo', 2400),
 'rana_plaza':   (16/9, .5, .5, 1.0, 'duo', 2400),
 'powerloom':    (6.9/7.5, .5, .5, 1.0, 'duo', 1500),
 'annan':        (6.58/7.5, .5, .5, 1.0, 'duo', 1500),
 'villa_huegel': (6.38/7.5, .5, .5, 1.0, 'duo', 1500),
 'engels_statue':(6.38/7.5, .5, .4, 1.0, 'duo', 1500),
 'peterloo':     (4.68/3.55, .5, .5, 1.0, 'duo', 1300),
 'manifest':     (4.4/6.0, .5, .45, 1.0, 'paper', 1100),
 'bismarck':     (3.3/4.4, .5, .35, 1.0, 'duo_light', 900),
 'cholera':      (1.0, .5, .45, 1.0, 'duo', 1100),
}
# Ersatz, falls kein Foto geladen werden konnte: (Quelle, Fokus x, Fokus y, Zoom, Modus)
FALLBACK = {
 'kersal': ('out3d/city.png', .5, .5, 1.0, 'render'),
 'krupp_werk': ('out3d/werk.png', .5, .5, 1.0, 'render'),
 'kind': ('out3d/spulen.png', .5, .5, 1.0, 'render'),
 'powerloom': ('out3d/zahnrad.png', .5, .5, 1.0, 'render'),
 'engels_jung': ('raw/engels_alt.jpg', .5, .35, 1.08, 'duo'),
 'engels_statue': ('raw/engels_alt.jpg', .56, .3, 1.75, 'duo'),
}
OV = json.load(open('tools/crop_overrides.json')) if os.path.exists('tools/crop_overrides.json') else {}
SOOT = np.array([21, 19, 15], float); MID = np.array([120, 104, 88], float); PAPER = np.array([234, 227, 212], float)
def duotone(g, lo=SOOT, mid=MID, hi=PAPER):
    t = g[..., None]
    return np.where(t < .5, lo + (mid - lo) * (t / .5), mid + (hi - mid) * ((t - .5) / .5))
def crop(im, aspect, fx, fy, zoom):
    w, h = im.size
    if w / h > aspect: ch = h / zoom; cw = ch * aspect
    else: cw = w / zoom; ch = cw / aspect
    x = min(max(0, fx * w - cw / 2), w - cw); y = min(max(0, fy * h - ch / 2), h - ch)
    return im.crop((int(x), int(y), int(x + cw), int(y + ch)))
os.makedirs(OUT, exist_ok=True)
SRC = {}
raw = {os.path.splitext(os.path.basename(f))[0]: f for f in glob.glob(os.path.join(RAW, '*.*')) if os.path.splitext(f)[1].lower() in ('.jpg', '.jpeg', '.png')}
def render(key, f, fx, fy, zoom, mode):
    aspect, _, _, _, _, tw = CFG[key]
    im = Image.open(f); im = ImageOps.exif_transpose(im)
    if im.mode in ('RGBA', 'LA', 'P'):
        im = im.convert('RGBA'); bg = Image.new('RGBA', im.size, (21, 19, 15, 255)); bg.alpha_composite(im); im = bg
    im = crop(im.convert('RGB'), aspect, fx, fy, zoom)
    im = im.resize((tw, int(round(tw / aspect))), Image.LANCZOS)
    g = np.asarray(ImageOps.autocontrast(im.convert('L'), cutoff=1), float) / 255
    if mode == 'paper':
        rgb = duotone(g, np.array([30, 27, 23.]), np.array([128, 118, 104.]), PAPER)
    elif mode == 'duo_light':
        rgb = duotone(g ** 0.9)
    elif mode == 'render':  # 3D-Rendering: Duoton, ein Rest Originalfarbe bleibt
        rgb = .62 * duotone(g ** 1.05) + .38 * np.asarray(im, float)
    else:
        rgb = duotone(g ** 1.08)
    rgb += np.random.default_rng(3).normal(0, 4.5, rgb.shape[:2])[..., None]
    Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).save(os.path.join(OUT, key + '.jpg'), quality=86, optimize=True)
for key, (aspect, fx, fy, zoom, mode, tw) in CFG.items():
    if key in raw:
        if key in OV: fx, fy, zoom = OV[key]
        render(key, raw[key], fx, fy, zoom, mode); SRC[key] = 'foto'
    elif key in FALLBACK and os.path.exists(FALLBACK[key][0]):
        f, fx, fy, zoom, mode = FALLBACK[key]; render(key, f, fx, fy, zoom, mode); SRC[key] = '3d' if f.startswith('out3d') else 'ersatz'
    else:
        p = os.path.join(OUT, key + '.jpg')
        if os.path.exists(p): os.remove(p)
        SRC[key] = None
    print(key, SRC[key])
json.dump(SRC, open(os.path.join(OUT, '_src.json'), 'w'), indent=1)
