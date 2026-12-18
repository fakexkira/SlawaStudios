"""v4: stumme Übergangsvideos + scharfe Standbilder.

Pro Folie NN entsteht
  build/v4/tNN.mp4   Übergang ohne Ton: das Standbild der Vorfolie löst sich durch eine organische Rauchmaske auf,
                     darunter läuft bereits die echte Kamerafahrt des neuen Ortes (Echtzeit-Render mit
                     Bewegungsunschärfe, weich auslaufend); die Fahrt landet exakt auf dem Standbild der Folie.
  build/v4/sNN.jpg   Standbild (1920x1080, HQ-Render, gleiches Grading wie das Video)
  build/v4/pNN.jpg   Posterbild (erstes Videobild = Standbild der Vorfolie)
  build/v4/tNN.json  Dauer in ms
Quellen: /home/user/render/hq4/<clip>.png (Standbild), /home/user/render/v4t/<clip>/NNNN.png (Fahrt).
Aufruf: python3 trans4.py [NN ...] | ready
"""
import os, sys, json, math, subprocess, shutil
import numpy as np
import cv2
from PIL import Image, ImageFilter
from trans import grade, sharpen

HERE = os.path.dirname(os.path.abspath(__file__))
HQ = '/home/user/render/hq4'
MOVES = '/home/user/render/v4t'
OUT = os.path.join(HERE, '..', 'build', 'v4'); os.makedirs(OUT, exist_ok=True)
PLAN = os.path.join(HERE, '..', 'build', 'v3', 'plan.json')
TMP = '/tmp/claude-0/s/880449286303/scratchpad/trans4'
FPS, W, H = 24, 1280, 720
DISSOLVE = 16      # Frames Rauchüberblendung (überlappt den Beginn der Fahrt)
LAND = 8           # Frames Überblendung Fahrt -> HQ-Standbild
HOLD = 4           # Standbild am Ende halten


def still_graded(clip):
    """HQ-Standbild, gegradet + geschärft (1920x1080), gecacht."""
    src = os.path.join(HQ, clip + '.png')
    p = os.path.join(TMP, 'still_' + clip + '.png')
    if os.path.exists(p) and os.path.getmtime(p) > os.path.getmtime(src):
        return Image.open(p).convert('RGB')
    s = sharpen(grade(Image.open(src).convert('RGB').resize((1920, 1080), Image.LANCZOS), clip))
    s.save(p)
    return s


def arr(im):
    return np.asarray(im, dtype=np.float32) / 255


def push(x, z):
    """Leichtes Hineinfahren ins Bild (z >= 1), zentriert."""
    if z <= 1.0001: return x
    h, w = x.shape[:2]
    cw, ch = w / z, h / z
    x0, y0 = (w - cw) / 2, (h - ch) / 2
    im = Image.fromarray((x * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC, box=(x0, y0, x0 + cw, y0 + ch))
    return arr(im)


def smoke_field(seed, n):
    """n Rauchfelder (H x W, 0..1): mehrere Oktaven weicher Rauschfelder, die langsam driften und quellen."""
    r = np.random.default_rng(seed)
    octs = []
    for k, (cells, amp) in enumerate(((4, 0.50), (8, 0.28), (16, 0.15), (32, 0.07))):
        base = r.random((cells * 9 // 16 + 5, cells + 5)).astype(np.float32)   # Rand für die Drift
        octs.append((base, cells, amp, r.uniform(-1, 1, 2) * (0.05 + 0.03 * k)))
    out = []
    for i in range(n):
        t = i / max(1, n - 1)
        acc = np.zeros((H, W), np.float32)
        for base, cells, amp, vel in octs:
            im = Image.fromarray((base * 255).astype(np.uint8), 'L')
            bw, bh = base.shape[1], base.shape[0]
            ox = 2 + float(np.clip(vel[0] * t * cells * 0.35, -1.8, 1.8)); oy = 2 + float(np.clip(vel[1] * t * cells * 0.35, -1.8, 1.8))
            box = (ox, oy, ox + cells, oy + cells * 9 / 16)
            f = np.asarray(im.resize((W, H), Image.BICUBIC, box=box), dtype=np.float32) / 255
            acc += f * amp
        out.append(acc / 1.0)
    # auf 0..1 strecken (gemeinsam, damit die Drift erhalten bleibt)
    lo = min(o.min() for o in out); hi = max(o.max() for o in out)
    return [np.clip((o - lo) / (hi - lo + 1e-6), 0, 1) for o in out]


def smoothstep(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def move_frames(clip):
    d = os.path.join(MOVES, clip)
    info = json.load(open(os.path.join(d, 'info.json')))
    have = sorted(info.get('frames', range(info['N'])))
    got = {}
    for i in have:
        im = Image.open(os.path.join(d, f'{i:04d}.png')).convert('RGB')
        if im.size != (W, H): im = im.resize((W, H), Image.LANCZOS)
        got[i] = arr(grade(im, clip))
    fr, flows = [], {}
    for i in range(info['N']):                 # fehlende Zwischenbilder (TR_STEP > 1): per optischem Fluss interpolieren
        if i in got: fr.append(got[i]); continue
        a = max(k for k in have if k < i); b = min(k for k in have if k > i); t = (i - a) / (b - a)
        if (a, b) not in flows: flows[(a, b)] = _flows(got[a], got[b])
        fr.append(_interp(got[a], got[b], *flows[(a, b)], t))
    return fr


def _gray(x):
    return cv2.cvtColor((x * 255).astype(np.uint8), cv2.COLOR_RGB2GRAY)


def _flows(A, B):
    """Dichter Fluss A->B und B->A (Farnebäck; bei Fahrten mit Bewegungsunschärfe robuster als DIS)."""
    ga, gb = _gray(A), _gray(B)
    prm = dict(pyr_scale=0.5, levels=6, winsize=25, iterations=6, poly_n=7, poly_sigma=1.5, flags=0)
    return (cv2.calcOpticalFlowFarneback(ga, gb, None, **prm), cv2.calcOpticalFlowFarneback(gb, ga, None, **prm))


def _interp(A, B, fab, fba, t):
    """Zwischenbild bei t: A um t entlang des Flusses, B um (1-t) zurück verschoben, gewichtet gemischt
    (statt einfacher Überblendung, die bei schnellen Fahrten Doppelkonturen erzeugt)."""
    h, w = A.shape[:2]
    gx, gy = np.meshgrid(np.arange(w, dtype=np.float32), np.arange(h, dtype=np.float32))
    wa = cv2.remap(A, gx - t * fab[..., 0], gy - t * fab[..., 1], cv2.INTER_LINEAR, borderMode=cv2.BORDER_REPLICATE)
    wb = cv2.remap(B, gx - (1 - t) * fba[..., 0], gy - (1 - t) * fba[..., 1], cv2.INTER_LINEAR, borderMode=cv2.BORDER_REPLICATE)
    return wa * (1 - t) + wb * t


def grain(x, amt, seed):
    if amt <= 0: return x
    r = np.random.default_rng(seed)
    n = r.standard_normal((H // 2, W // 2, 1)).astype(np.float32)
    n = np.repeat(np.repeat(n, 2, 0), 2, 1)
    return np.clip(x + n * amt, 0, 1)


def build(nn, clip, prev):
    S = still_graded(clip)
    S.save(os.path.join(OUT, f's{nn:02d}.jpg'), quality=90, optimize=True, progressive=True)
    Sv = arr(S.resize((W, H), Image.LANCZOS))
    P = np.zeros((H, W, 3), np.float32) if prev is None else arr(still_graded(prev).resize((W, H), Image.LANCZOS))
    mv = move_frames(clip)
    n = len(mv)
    # Fahrt -> Standbild: letzte LAND Frames weich in das HQ-Standbild (gleiche Pose, nur rauschfreier)
    for j in range(LAND):
        i = n - LAND + j
        a = smoothstep(0, 1, (j + 1) / LAND)
        mv[i] = mv[i] * (1 - a) + Sv * a
    seq = [P, P]                                           # Startbild = Vorfolie (nahtlos)
    sm = smoke_field(1000 + nn, DISSOLVE)
    for i in range(n):
        x = mv[i]
        if i < DISSOLVE:
            u = (i + 1) / DISSOLVE
            th = 1.15 - 1.3 * smoothstep(0, 1, u)        # Schwelle wandert durch das Rauschfeld
            m = smoothstep(th - 0.16, th + 0.16, sm[i])[..., None]
            Pz = push(P, 1 + 0.035 * u)                    # Vorbild fährt leicht weg
            veil = np.clip(1 - np.abs(m - 0.5) * 2, 0, 1) * 0.10   # dünner Rauchsaum an der Kante
            x = Pz * (1 - m) + x * m
            x = np.clip(x + veil * np.array([0.92, 0.90, 0.86], np.float32), 0, 1)
        seq.append(x)
    seq += [Sv] * HOLD
    d = os.path.join(TMP, f't{nn:02d}'); shutil.rmtree(d, ignore_errors=True); os.makedirs(d)
    for i, x in enumerate(seq):
        g = 0.012 if 2 <= i < len(seq) - HOLD - LAND else 0.0    # Anfang/Ende rauschfrei = deckungsgleich mit Standbildern
        Image.fromarray((grain(x, g, i) * 255 + 0.5).astype(np.uint8)).save(os.path.join(d, f'{i:05d}.png'))
    outp = os.path.join(OUT, f't{nn:02d}.mp4')
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(FPS), '-i', os.path.join(d, '%05d.png'),
                    '-an', '-c:v', 'libx264', '-preset', 'slow', '-crf', '20', '-maxrate', '4500k', '-bufsize', '9000k',
                    '-pix_fmt', 'yuv420p', '-g', '48', '-movflags', '+faststart', outp], check=True)
    Image.fromarray((seq[0] * 255 + 0.5).astype(np.uint8)).save(os.path.join(OUT, f'p{nn:02d}.jpg'), quality=88)
    ms = round(len(seq) / FPS * 1000)
    json.dump({'ms': ms, 'frames': len(seq)}, open(os.path.join(OUT, f't{nn:02d}.json'), 'w'))
    shutil.rmtree(d)
    print(f't{nn:02d} {prev}->{clip} {len(seq)} Frames {ms} ms {os.path.getsize(outp) / 1e6:.2f} MB', flush=True)


def ready(e, prev):
    need = [e['clip']] + ([prev] if prev else [])
    ok = all(os.path.exists(os.path.join(HQ, c + '.png')) for c in need)
    if not (ok and os.path.exists(os.path.join(MOVES, e['clip'], 'info.json'))): return False
    inf = json.load(open(os.path.join(MOVES, e['clip'], 'info.json')))
    return len([f for f in os.listdir(os.path.join(MOVES, e['clip'])) if f.endswith('.png')]) >= len(inf.get('frames', range(inf['N'])))


if __name__ == '__main__':
    os.makedirs(TMP, exist_ok=True)
    plan = json.load(open(PLAN))
    args = sys.argv[1:]
    for k, e in enumerate(plan):
        prev = plan[k - 1]['clip'] if k else None
        if prev == e['clip']: prev = None if k == 0 else prev
        if args and args[0] == 'ready':
            if not ready(e, prev): continue
            js = os.path.join(OUT, f"t{e['nn']:02d}.json")
            if os.path.exists(js): continue
        elif args and e['nn'] not in set(int(a) for a in args):
            continue
        if prev == e['clip']:          # gleicher Ort wie die Vorfolie: kein Übergangsvideo, nur Standbild
            still_graded(e['clip']).save(os.path.join(OUT, f"s{e['nn']:02d}.jpg"), quality=90, optimize=True, progressive=True)
            for x in ('mp4', 'json'):
                q = os.path.join(OUT, f"t{e['nn']:02d}.{x}")
                if os.path.exists(q): os.remove(q)
            print(f"t{e['nn']:02d} gleicher Ort ({e['clip']}): nur Standbild", flush=True)
            continue
        build(e['nn'], e['clip'], prev)
