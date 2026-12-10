import numpy as np
from PIL import Image, ImageFilter
rng = np.random.default_rng(7)
W, H = 2667, 1500
def fbm(w, h, octaves=6, base=4, seed=0):
    r = np.random.default_rng(seed); out = np.zeros((h, w), np.float32); amp = 1; tot = 0
    for o in range(octaves):
        s = base * 2 ** o
        small = r.random((max(2, int(h * s / w)) + 1, s + 1)).astype(np.float32)
        im = Image.fromarray((small * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)
        out += np.asarray(im, np.float32) / 255 * amp; tot += amp; amp *= .5
    return out / tot
def vignette(w, h, strength=.55):
    y, x = np.mgrid[0:h, 0:w]; d = np.sqrt(((x - w / 2) / (w / 2)) ** 2 + ((y - h / 2) / (h / 2)) ** 2)
    return 1 - strength * np.clip(d - .25, 0, None) ** 1.6
def grain(w, h, s=10, seed=1):
    return np.random.default_rng(seed).normal(0, s, (h, w)).astype(np.float32)
# --- soot background
n = fbm(W, H, 7, 3, 11)
base = np.array([22, 20, 18], np.float32)
img = base[None, None, :] + (n[..., None] - .5) * np.array([26, 22, 18]) 
img *= vignette(W, H, .6)[..., None]
img += grain(W, H, 5)[..., None]
Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).save('assets/bg_soot.jpg', quality=90)
# warmer ember variant (for title / finale)
n2 = fbm(W, H, 6, 2, 21)
glow = np.exp(-(((np.mgrid[0:H, 0:W][1] - W * .72) / (W * .45)) ** 2 + ((np.mgrid[0:H, 0:W][0] - H * 1.05) / (H * .7)) ** 2))
img2 = base[None, None, :] + (n2[..., None] - .5) * 22 + glow[..., None] * np.array([95, 38, 16]) * (0.75 + .5 * n2[..., None])
img2 *= vignette(W, H, .5)[..., None]; img2 += grain(W, H, 5, 3)[..., None]
Image.fromarray(np.clip(img2, 0, 255).astype(np.uint8)).save('assets/bg_ember.jpg', quality=90)
# --- newsprint paper
p = fbm(W, H, 7, 6, 5)
paper = np.array([228, 221, 206], np.float32)[None, None, :] + (p[..., None] - .5) * 18
fib = np.zeros((H, W), np.float32)
r = np.random.default_rng(9)
for _ in range(2600):
    x, y = r.integers(0, W), r.integers(0, H); L = r.integers(8, 40); a = r.random() * np.pi
    xs = np.clip((x + np.cos(a) * np.arange(L)).astype(int), 0, W - 1); ys = np.clip((y + np.sin(a) * np.arange(L)).astype(int), 0, H - 1)
    fib[ys, xs] -= r.random() * 25
fib = np.asarray(Image.fromarray(np.clip(fib + 128, 0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(.6)), np.float32) - 128
paper += fib[..., None] * .5
paper *= vignette(W, H, .18)[..., None]
paper += grain(W, H, 4, 8)[..., None]
Image.fromarray(np.clip(paper, 0, 255).astype(np.uint8)).save('assets/bg_paper.jpg', quality=90)
# --- smoke plume (RGBA), rising & drifting right
def smoke(w, h, seed, drift=.35):
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32); t = 1 - yy / h  # 0 bottom ->1 top
    cx = w * .18 + (w * drift) * t ** 1.6 * w / w
    width = w * (.035 + .32 * t ** 1.3)
    d = (xx - cx) / width
    n = fbm(w, h, 6, 3, seed); n2 = fbm(w, h, 5, 6, seed + 1)
    dens = np.exp(-d ** 2 * (1.0 + 2.5 * n2)) * (n * 1.7) ** 2.2 * np.clip(t * 8, 0, 1) * (1 - t * .5)
    dens = np.clip(dens - .1, 0, 1) ** 1.1 * 1.8
    a = np.clip(dens, 0, .92) * 255
    col = np.stack([np.full_like(a, 58) + n * 40, np.full_like(a, 54) + n * 36, np.full_like(a, 50) + n * 30], -1)
    im = Image.fromarray(np.dstack([col, a]).clip(0, 255).astype(np.uint8), 'RGBA')
    return im.filter(ImageFilter.GaussianBlur(1.5))
smoke(1600, 1800, 31).save('assets/smoke_a.png')
smoke(1400, 1500, 41, .25).save('assets/smoke_b.png')
# soft haze band (wide)
hz = fbm(2667, 700, 6, 2, 77); yy = np.mgrid[0:700, 0:2667][0] / 700
a = np.clip((hz - .35) * 2.2, 0, 1) * np.sin(yy * np.pi) ** 1.5 * 200
Image.fromarray(np.dstack([np.full_like(a, 40), np.full_like(a, 37), np.full_like(a, 34), a]).astype(np.uint8), 'RGBA').filter(ImageFilter.GaussianBlur(6)).save('assets/haze.png')
print('ok')
