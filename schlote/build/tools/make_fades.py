# Überblendungen, die pixelgenau aus dem Folienhintergrund geschnitten sind (keine sichtbare Kante)
import numpy as np
from PIL import Image
bg = np.asarray(Image.open('assets/bg_soot.jpg').convert('RGB').resize((2667, 1500)), np.uint8)
PX = 2667 / 13.333
def fade(x, w, side, edge):
    x0, x1 = int(round(x * PX)), int(round((x + w) * PX))
    rgb = bg[:, x0:x1]; n = x1 - x0
    t = np.linspace(0, 1, n)                   # 0 = Hintergrundseite
    if side == 'R': t = t[::-1]
    a = np.where(t < edge, 1.0, 1 - np.clip((t - edge) / (1 - edge), 0, 1))
    a = a * a * (3 - 2 * a)
    out = np.dstack([rgb, np.tile((a * 255).astype(np.uint8), (rgb.shape[0], 1))])
    name = f'fade_{side}_{x:g}_{w:g}.png'.replace('.', 'p', 2).replace('ppng', '.png')
    Image.fromarray(out, 'RGBA').save('assets/' + name); return name
for x, w, s in [(6.2, 2.2, 'L'), (5.9, 2.2, 'L'), (6.1, 2.2, 'L'), (5.9, 1.6, 'R')]:
    print(fade(x, w, s, .42))
