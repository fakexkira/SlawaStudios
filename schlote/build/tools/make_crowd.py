# Symbolische Menschenmenge (Kennington Common 1848) – Köpfe als Punkte in Perspektive
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
W, H = 2667, 1500
rng = np.random.default_rng(1848)
bg = Image.open('assets/bg_soot.jpg').convert('RGB').resize((W, H))
lay = Image.new('RGBA', (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(lay)
horizon, near = 170, 820
n = 0
for row in range(70):
    t = (row / 69) ** 1.6                       # 0 = fern, 1 = nah
    y = horizon + (near - horizon) * t
    r = 1.5 + 9 * t
    step = r * 3.1
    x = -rng.random() * step
    while x < W + step:
        jx, jy = (rng.random() - .5) * step * .5, (rng.random() - .5) * r * 1.2
        v = rng.random()
        col = (196, 39, 28, 230) if v < .004 else (int(120 + 70 * v), int(112 + 65 * v), int(100 + 60 * v), int(50 + 140 * t))
        d.ellipse([x + jx - r, y + jy - r, x + jx + r, y + jy + r], fill=col)
        x += step; n += 1
# Nebel nach hinten
fog = Image.new('L', (W, H), 0); fd = ImageDraw.Draw(fog)
for y in range(H):
    a = max(0, min(255, int(255 * (1 - (y - 60) / 420)))) if y < 600 else max(0, min(255, int(255 * (y - 760) / 260)))
    fd.line([(0, y), (W, y)], fill=a)
haze = Image.new('RGBA', (W, H), (30, 27, 23, 255)); haze.putalpha(fog)
out = bg.convert('RGBA'); out.alpha_composite(lay.filter(ImageFilter.GaussianBlur(.6))); out.alpha_composite(haze)
out.convert('RGB').save('assets/crowd.jpg', quality=88)
print('Köpfe:', n)
