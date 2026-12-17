"""Verlaufs-Overlays für Deck v3 (PNG mit Alpha): links/rechts/unten/voll."""
import numpy as np, os
from PIL import Image
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'v3hud')
def save(a, name):
    h, w = a.shape; rgba = np.zeros((h, w, 4), np.uint8); rgba[..., 3] = (np.clip(a, 0, 1) * 255).astype(np.uint8)
    Image.fromarray(rgba).save(os.path.join(OUT, name), optimize=True)
# links: 7.6 x 7.5 in -> 1140 x 1125 px, voll deckend bis 45 %, dann weich auslaufend
x = np.linspace(0, 1, 1140)[None, :].repeat(1125, 0)
a = np.where(x < 0.45, 0.9, 0.9 * (1 - (x - 0.45) / 0.55) ** 1.6)
save(a, 'grad_L.png'); save(a[:, ::-1], 'grad_R.png')
# unten: 13.333 x 3.4 in -> 2000 x 510 px
y = np.linspace(0, 1, 510)[:, None].repeat(2000, 1)
save(0.93 * np.clip(y / 0.7, 0, 1) ** 1.4, 'grad_B.png')
# oben: Leiste für Kopfzeile, 13.333 x 1.3 in
y = np.linspace(0, 1, 195)[:, None].repeat(2000, 1)
save(0.75 * (1 - y) ** 1.5, 'grad_T.png')
print('ok')
