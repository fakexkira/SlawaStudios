"""Nachbearbeitung: Render-Frames -> zwei MP4 je Clip (Intro-Bewegung + nahtlose Ruheschleife) mit prozeduralem Ton.

Aufruf:  python3 post.py c01 [c02 ...] | all     (System-Python mit numpy + PIL, ffmpeg)
Ausgabe: out/<clip>_a.mp4 (Bewegung, Fade aus Schwarz), out/<clip>_b.mp4 (Schleife), out/<clip>_poster.jpg
"""
import os, sys, json, shutil, subprocess, wave
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RENDER = os.environ.get('RENDER_DIR', '/home/user/render')
OUT = os.path.join(HERE, 'out'); os.makedirs(OUT, exist_ok=True)
TMP = '/tmp/claude-0/s/880449286303/scratchpad/post'
FPS, SR, XF = 24, 48000, 12          # Bildrate, Abtastrate, Überblendlänge der Schleife (Frames)

CLIPS = {
    'c01': (1, 150, 210), 'c14': (300, 380, 440), 'c21': (500, 580, 640),
    'c02': (1, 150, 210), 'c05': (300, 400, 460), 'c16': (600, 792, 852), 'c35': (900, 990, 1050),
    'c03': (1, 132, 192), 'c12': (300, 380, 440),
    'c06': (1, 150, 210), 'c07': (300, 380, 440), 'c10': (500, 620, 680), 'c11': (800, 930, 990), 'c13': (1100, 1180, 1240), 'c39': (1400, 1500, 1560),
    'c08': (1, 120, 180), 'c17': (400, 440, 500), 'c09': (200, 300, 360), 'c18': (600, 720, 780), 'c19': (800, 900, 960),
    'c20': (1000, 1100, 1160), 'c22': (1200, 1320, 1380), 'c27': (1400, 1490, 1550), 'c30': (1600, 1700, 1760), 'c34': (1800, 1890, 1950), 'c36': (2000, 2110, 2170),
    'c29': (1, 170, 230), 'c32': (300, 460, 520), 'c31': (1, 200, 260),
    'c40': (1, 170, 230), 'c41': (300, 440, 500), 'c42': (600, 700, 760),
    'c04': (1, 150, 210), 'c15': (300, 420, 480), 'c26': (600, 740, 800),
    'c23': (1, 150, 210), 'c24': (200, 320, 380), 'c25': (400, 550, 610),
    'c33': (1, 205, 265), 'c44': (300, 450, 510),
}
# Klangbett je Clip (Ambiente-Schichten) und Ereignisse (Frame relativ zum Clip-Start)
AMB = {
    'c01': ['room', 'drip', 'rain_far', 'breath'], 'c14': ['room', 'drip', 'cough'], 'c21': ['room', 'drip', 'rain_far'],
    'c02': ['rain', 'street', 'wind'], 'c05': ['rain', 'street', 'steps'], 'c16': ['street', 'wind', 'steps'], 'c35': ['street', 'water', 'wind'],
    'c03': ['mill', 'hum'], 'c12': ['engine', 'hum'],
    'c06': ['wind', 'rumble'], 'c07': ['wind', 'rumble'], 'c10': ['wind', 'rumble', 'hum'], 'c11': ['wind', 'rumble'], 'c13': ['wind', 'rumble'], 'c39': ['wind', 'rumble'],
    'c08': ['fire', 'clock', 'rain_win'], 'c17': ['fire', 'clock'], 'c09': ['fire', 'clock', 'rain_win'], 'c18': ['fire', 'rain_win', 'rumble'],
    'c19': ['fire', 'clock'], 'c20': ['fire', 'clock'], 'c22': ['fire', 'clock'], 'c27': ['fire', 'clock'], 'c30': ['fire', 'clock', 'rain_win'],
    'c34': ['fire', 'clock'], 'c36': ['fire', 'clock'],
    'c29': ['roar', 'hum', 'clank'], 'c32': ['roar_far', 'hum'], 'c31': ['hiss', 'roar_far', 'hum'],
    'c40': ['sewing', 'hum'], 'c41': ['traffic', 'birds'], 'c42': ['roomtone', 'traffic_far'],
    'c04': ['wind', 'crows'], 'c15': ['water', 'wind', 'rumble'], 'c26': ['crowd', 'rain'],
    'c23': ['murmur', 'clink'], 'c24': ['room', 'rumble'], 'c25': ['room', 'paper'],
    'c33': ['birds', 'kids', 'rumble'], 'c44': ['wind', 'birds', 'rumble'],
}
EVT = {
    'c01': [(0, 'gasp')], 'c31': [(150, 'boom'), (152, 'ring')], 'c40': [(60, 'crack'), (100, 'crack'), (112, 'collapse')],
    'c42': [(24, 'buzz'), (40, 'buzz'), (56, 'buzz')], 'c24': [(250, 'thunk'), (262, 'thunk')], 'c29': [(70, 'whoosh'), (112, 'pour')],
    'c22': [(40, 'domino'), (60, 'domino'), (80, 'domino'), (100, 'domino'), (118, 'domino')], 'c34': [(80, 'stamp')], 'c23': [(130, 'piece')],
    'c19': [(20, 'paper'), (45, 'paper'), (70, 'paper')], 'c30': [(30, 'paper'), (60, 'paper')], 'c20': [(30, 'page')], 'c36': [(40, 'coins'), (70, 'coins')],
    'c32': [(20, 'clank'), (60, 'clank'), (100, 'clank'), (140, 'clank')], 'c26': [(100, 'cheer')], 'c03': [(90, 'whistle')],
}
# Grading je Stimmung: (Kontrast, Sättigung, Gamma-R, -G, -B, Vignette-Winkel)
GRADE = {'night': (1.08, 0.85, 1.0, 0.98, 1.05, 0.55), 'warm': (1.06, 0.95, 0.96, 1.0, 1.08, 0.5),
         'cold': (1.1, 0.75, 1.05, 1.0, 0.95, 0.6), 'day': (1.05, 0.95, 0.98, 1.0, 1.03, 0.45)}
MOOD = {c: 'cold' for c in ('c01', 'c14', 'c21', 'c02', 'c05', 'c16', 'c35', 'c04', 'c15', 'c26', 'c06', 'c07', 'c10', 'c11', 'c13', 'c39', 'c42')}
MOOD.update({c: 'warm' for c in ('c08', 'c17', 'c09', 'c18', 'c19', 'c20', 'c22', 'c27', 'c30', 'c34', 'c36', 'c29', 'c32', 'c31', 'c23', 'c24', 'c25', 'c03', 'c12')})
MOOD.update({c: 'day' for c in ('c33', 'c44', 'c40', 'c41')})


# ------------------------------------------------------------------ Bildfolge
def frames(name):
    a, b, c = CLIPS[name]; d = os.path.join(RENDER, name)
    move = [os.path.join(d, f'{f:04d}.png') for f in range(a, b + 1)]
    rest = [os.path.join(d, f'{f:04d}.png') for f in range(b + 1, c + 1, 2)]
    miss = [p for p in move + rest if not os.path.exists(p)]
    if miss: raise SystemExit(f'{name}: {len(miss)} Frames fehlen (z. B. {miss[0]})')
    return move, rest


def write_seq(dirn, items):
    """items: Liste von (pfad) oder ('blend', p1, p2, alpha) -> fortlaufende JPGs."""
    shutil.rmtree(dirn, ignore_errors=True); os.makedirs(dirn)
    cache = {}
    def load(p):
        if p not in cache:
            if len(cache) > 6: cache.clear()
            cache[p] = Image.open(p).convert('RGB')
        return cache[p]
    for i, it in enumerate(items):
        if isinstance(it, str): im = load(it)
        elif it[0] == 'blend': im = Image.blend(load(it[1]), load(it[2]), it[3])
        elif it[0] == 'black': im = Image.blend(Image.new('RGB', load(it[1]).size), load(it[1]), it[2])
        im.save(os.path.join(dirn, f'{i:05d}.jpg'), quality=94)
    return len(items)


def build_items(name):
    move, rest = frames(name)
    R = []                                   # Ruhe auf 24 fps: Zwischenbilder durch Überblenden
    for i, p in enumerate(rest):
        R.append(p)
        if i + 1 < len(rest): R.append(('blend', p, rest[i + 1], 0.5))
    n = len(R); d = min(XF, n // 3)
    A = list(move) + R[:d]
    for k in range(6): A[k] = ('black', move[k], (k + 1) / 7)           # aus Schwarz einblenden
    B = R[d:n - d]
    for t in range(d):                                                # Ende -> Anfang überblenden
        x, y = R[n - d + t], R[t]
        B.append(('blend', x if isinstance(x, str) else x[1], y if isinstance(y, str) else y[1], (t + 1) / (d + 1)))
    return A, B, d


# ------------------------------------------------------------------ Ton
rng = np.random.default_rng(1842)
def lpf(x, a):         # schneller Tiefpass per FFT (Gauß-ähnlich)
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); X *= 1 / (1 + (f / a) ** 2); return np.fft.irfft(X, len(x))
def bpf(x, lo, hi):
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); X *= ((f > lo) & (f < hi)) * 1.0; return np.fft.irfft(X, len(x))
def noise(n): return rng.standard_normal(n)
def norm(x, peak=1.0): m = np.max(np.abs(x)) + 1e-9; return x / m * peak
def env_rand(n, rate, depth=0.6):
    k = max(2, int(n / SR * rate) + 2); pts = rng.uniform(1 - depth, 1, k)
    return np.interp(np.linspace(0, k - 1, n), np.arange(k), pts)
def impulses(n, rate, length=0.004, tone=3000):
    out = np.zeros(n); t = np.arange(int(SR * length)) / SR
    for _ in range(int(n / SR * rate)):
        i = rng.integers(0, n - len(t)); out[i:i + len(t)] += rng.uniform(0.2, 1) * np.exp(-t / (length / 4)) * np.sin(2 * np.pi * tone * rng.uniform(0.6, 1.4) * t)
    return out


def layer(kind, n):
    T = np.arange(n) / SR
    if kind == 'room': return norm(lpf(noise(n), 300)) * 0.05
    if kind == 'roomtone': return norm(lpf(noise(n), 200)) * 0.03
    if kind == 'drip':
        out = np.zeros(n); t = np.arange(int(SR * 0.12)) / SR
        for i in range(0, n - len(t), int(SR * rng.uniform(1.1, 1.6))):
            out[i:i + len(t)] += np.exp(-t * 40) * np.sin(2 * np.pi * (900 + 1400 * np.exp(-t * 30)) * t)
        return out * 0.18
    if kind in ('rain', 'rain_far', 'rain_win'):
        base = bpf(noise(n), 400 if kind == 'rain' else 150, 9000 if kind == 'rain' else 3000)
        g = {'rain': 0.12, 'rain_far': 0.05, 'rain_win': 0.07}[kind]
        return norm(base) * g * env_rand(n, 0.5, 0.3) + impulses(n, 40 if kind != 'rain_far' else 8, 0.003, 4500) * g * 0.6
    if kind == 'wind': return norm(bpf(noise(n), 80, 900)) * 0.12 * env_rand(n, 0.35, 0.7)
    if kind == 'street': return norm(lpf(noise(n), 500)) * 0.06 * env_rand(n, 1.0, 0.4)
    if kind == 'steps':
        out = np.zeros(n); t = np.arange(int(SR * 0.08)) / SR
        for i in range(int(SR * 0.3), n - len(t), int(SR * 0.55)): out[i:i + len(t)] += np.exp(-t * 60) * lpf(noise(len(t)), 600)
        return norm(out) * 0.15
    if kind == 'water': return norm(bpf(noise(n), 200, 2500)) * 0.1 * env_rand(n, 3, 0.4)
    if kind == 'rumble': return norm(lpf(noise(n), 60)) * 0.16 * env_rand(n, 0.2, 0.5)
    if kind == 'hum': return (np.sin(2 * np.pi * 50 * T) + 0.5 * np.sin(2 * np.pi * 100 * T) + 0.2 * np.sin(2 * np.pi * 150 * T)) * 0.03
    if kind == 'mill':
        out = np.zeros(n); t = np.arange(int(SR * 0.05)) / SR; click = np.exp(-t * 90) * bpf(noise(len(t)), 300, 4000)
        for per, g in ((0.18, 1.0), (0.31, 0.7), (0.47, 0.5)):
            off = rng.uniform(0, per)
            for i in np.arange(off, n / SR - 0.06, per): j = int(i * SR); out[j:j + len(t)] += click * g * rng.uniform(0.7, 1)
        return norm(out) * 0.22 + norm(lpf(noise(n), 250)) * 0.08
    if kind == 'engine':
        ph = 2 * np.pi * 1.4 * T; puls = (0.5 + 0.5 * np.sin(ph)) ** 4
        return norm(lpf(noise(n), 180) * puls) * 0.25 + norm(bpf(noise(n), 2000, 6000) * (0.5 + 0.5 * np.sin(ph + 1)) ** 8) * 0.05
    if kind == 'fire': return norm(lpf(noise(n), 120)) * 0.05 + impulses(n, 6, 0.006, 2200) * 0.08
    if kind == 'clock':
        out = np.zeros(n); t = np.arange(int(SR * 0.02)) / SR; tk = np.exp(-t * 300) * np.sin(2 * np.pi * 2600 * t)
        for k, i in enumerate(range(0, n - len(t), SR)): out[i:i + len(t)] += tk * (1 if k % 2 else 0.8)
        return out * 0.06
    if kind in ('roar', 'roar_far'): return norm(lpf(noise(n), 400 if kind == 'roar' else 120)) * (0.28 if kind == 'roar' else 0.1) * env_rand(n, 2, 0.3)
    if kind == 'clank': return impulses(n, 0.5, 0.25, 700) * 0.25
    if kind == 'hiss':
        ramp = np.clip(T / max(T[-1], 1e-3), 0, 1) ** 2
        return norm(bpf(noise(n), 2500, 12000)) * (0.03 + 0.12 * ramp)
    if kind == 'sewing':
        ph = 2 * np.pi * 22 * T
        return norm(bpf(noise(n), 300, 3000) * (0.5 + 0.5 * np.sign(np.sin(ph)))) * 0.08 + norm(lpf(noise(n), 200)) * 0.04
    if kind in ('traffic', 'traffic_far'): return norm(lpf(noise(n), 250 if kind == 'traffic' else 120)) * (0.1 if kind == 'traffic' else 0.04) * env_rand(n, 0.3, 0.4)
    if kind == 'birds':
        out = np.zeros(n)
        for _ in range(int(n / SR * 1.2)):
            L_ = int(SR * rng.uniform(0.06, 0.18)); t = np.arange(L_) / SR; f0 = rng.uniform(2500, 5000)
            ch = np.sin(2 * np.pi * (f0 * t + rng.uniform(-8000, 8000) * t * t)) * np.sin(np.pi * t / t[-1]) ** 2
            i = rng.integers(0, n - L_); out[i:i + L_] += ch * rng.uniform(0.2, 1)
        return out * 0.05
    if kind == 'crows':
        out = np.zeros(n)
        for _ in range(int(n / SR * 0.25)):
            L_ = int(SR * 0.35); t = np.arange(L_) / SR
            c = bpf(noise(L_), 500, 1800) * np.sin(np.pi * t / t[-1]) * (0.5 + 0.5 * np.sin(2 * np.pi * 30 * t))
            i = rng.integers(0, n - L_); out[i:i + L_] += c
        return norm(out) * 0.06
    if kind in ('crowd', 'murmur', 'kids'):
        voices = sum(bpf(noise(n), 250, 2500) * env_rand(n, 4, 0.95) for _ in range(6))
        return norm(voices) * {'crowd': 0.14, 'murmur': 0.07, 'kids': 0.03}[kind]
    if kind == 'cough':
        out = np.zeros(n); L_ = int(SR * 0.3); t = np.arange(L_) / SR
        for i in (int(n * 0.3), int(n * 0.36)):
            if i + L_ < n: out[i:i + L_] += bpf(noise(L_), 200, 1500) * np.exp(-t * 12)
        return norm(out) * 0.06
    if kind == 'breath':
        return norm(bpf(noise(n), 300, 1500) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.25 * T)) ** 3) * 0.04
    if kind == 'paper': return impulses(n, 3, 0.05, 1500) * 0.05
    if kind == 'clink': return impulses(n, 1.2, 0.08, 3800) * 0.05
    return np.zeros(n)


def event(kind):
    def seg(sec): return np.arange(int(SR * sec)) / SR
    if kind == 'boom':
        t = seg(4.0); return norm(lpf(noise(len(t)), 90) * np.exp(-t * 1.6) + 0.8 * np.sin(2 * np.pi * 38 * t) * np.exp(-t * 2.5) + bpf(noise(len(t)), 800, 6000) * np.exp(-t * 6) * 0.5) * 0.95
    if kind == 'ring': t = seg(6.0); return np.sin(2 * np.pi * 3900 * t) * np.minimum(1, t * 4) * np.exp(-t * 0.5) * 0.05
    if kind == 'collapse': t = seg(5.0); return norm(lpf(noise(len(t)), 150) * np.exp(-t * 0.9) + impulses(len(t), 30, 0.03, 600) * np.exp(-t * 0.8)) * 0.9
    if kind == 'crack': t = seg(0.5); return norm(bpf(noise(len(t)), 600, 5000) * np.exp(-t * 14)) * 0.35
    if kind == 'buzz': t = seg(0.45); return np.sign(np.sin(2 * np.pi * 160 * t)) * lpf(np.ones(len(t)), 400) * 0.06 * np.sin(np.pi * t / t[-1])
    if kind == 'thunk': t = seg(0.6); return norm(lpf(noise(len(t)), 200) * np.exp(-t * 18) + np.sin(2 * np.pi * 70 * t) * np.exp(-t * 12)) * 0.4
    if kind == 'whoosh': t = seg(3.0); return norm(lpf(noise(len(t)), 500) * np.sin(np.pi * t / t[-1])) * 0.4
    if kind == 'pour': t = seg(4.0); return norm(bpf(noise(len(t)), 150, 3000) * np.minimum(1, t * 3)) * 0.25 + impulses(len(t), 25, 0.004, 3500) * 0.2
    if kind == 'domino': t = seg(0.25); return norm(bpf(noise(len(t)), 800, 5000) * np.exp(-t * 40)) * 0.2
    if kind == 'stamp': t = seg(0.6); return norm(lpf(noise(len(t)), 300) * np.exp(-t * 25)) * 0.45
    if kind == 'piece': t = seg(0.15); return norm(bpf(noise(len(t)), 1500, 6000) * np.exp(-t * 60)) * 0.15
    if kind == 'paper': t = seg(0.5); return norm(bpf(noise(len(t)), 1500, 8000) * np.sin(np.pi * t / t[-1])) * 0.08
    if kind == 'page': t = seg(0.9); return norm(bpf(noise(len(t)), 1000, 7000) * np.sin(np.pi * t / t[-1]) ** 2) * 0.12
    if kind == 'coins':
        t = seg(0.8); out = np.zeros(len(t))
        for k in range(8): i = int(rng.uniform(0, 0.5) * SR); L_ = int(0.15 * SR); tt = np.arange(L_) / SR; out[i:i + L_] += np.sin(2 * np.pi * rng.uniform(3000, 6000) * tt) * np.exp(-tt * 30)
        return out * 0.06
    if kind == 'cheer': t = seg(3.0); return norm(sum(bpf(noise(len(t)), 300, 3000) * env_rand(len(t), 6, 0.9) for _ in range(8)) * np.sin(np.pi * t / t[-1])) * 0.3
    if kind == 'whistle': t = seg(1.4); return np.sin(2 * np.pi * 1250 * t + 3 * np.sin(2 * np.pi * 6 * t)) * np.sin(np.pi * t / t[-1]) * 0.08
    if kind == 'gasp': t = seg(0.9); return norm(bpf(noise(len(t)), 400, 2500) * np.sin(np.pi * t / t[-1]) ** 2) * 0.12
    if kind == 'clank': t = seg(0.5); return norm(np.sin(2 * np.pi * 420 * t) * np.exp(-t * 9) + bpf(noise(len(t)), 600, 4000) * np.exp(-t * 30)) * 0.2
    return np.zeros(1)


def audio(name, nA, nB, d):
    """Ton für Teil A (nA Frames) und nahtlose Schleife B (nB Frames, Überblendung d Frames)."""
    total = (nA + nB + d) / FPS; n = int(total * SR)
    amb = sum(layer(k, n) for k in AMB.get(name, ['room']))
    st = np.stack([amb, np.roll(amb, int(SR * 0.013))], 1)          # leicht dekorreliertes Stereo
    for f, k in EVT.get(name, []):
        e = event(k); i = int(f / FPS * SR)
        if i < n: L_ = min(len(e), n - i); st[i:i + L_, 0] += e[:L_]; st[i:i + L_, 1] += e[:L_] * 0.92
    nAs = int(nA / FPS * SR); nBs = int(nB / FPS * SR); ds = int(d / FPS * SR)
    A = st[:nAs].copy(); A[:int(0.3 * SR)] *= np.linspace(0, 1, int(0.3 * SR))[:, None]
    body = st[nAs:nAs + nBs + ds].copy()                               # Schleife: Ende in Anfang überblenden
    B = body[:nBs].copy(); w = np.linspace(0, 1, ds)[:, None]
    B[:ds] = body[:ds] * w + body[nBs:nBs + ds] * (1 - w)
    return A, B


def wav(path, x):
    x = np.clip(x, -1, 1); x = (x * 32000).astype('<i2')
    with wave.open(path, 'wb') as w: w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes(x.tobytes())


# ------------------------------------------------------------------ Kodierung
def vf(name):
    k, s, gr, gg, gb, vig = GRADE[MOOD.get(name, 'night')]
    return (f"scale=1280:720:flags=lanczos,eq=contrast={k}:saturation={s}:gamma=1.12,format=gbrp,"
            f"colorchannelmixer=rr={1/gr:.3f}:gg={1/gg:.3f}:bb={1/gb:.3f},"
            f"split[a][b];[b]gblur=sigma=18,curves=all='0/0 0.55/0.08 1/0.55'[g];[a][g]blend=all_mode=screen:all_opacity=0.35,"
            f"vignette=angle={vig},noise=alls=3:allf=t,unsharp=5:5:0.35,format=yuv420p")


def encode(seq, wavp, outp, name, crf=24):
    cmd = ['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(FPS), '-i', os.path.join(seq, '%05d.jpg'), '-i', wavp,
           '-filter_complex', '[0:v]' + vf(name) + '[v]', '-map', '[v]', '-map', '1:a',
           '-c:v', 'libx264', '-preset', 'slow', '-crf', str(crf), '-maxrate', '1600k', '-bufsize', '3200k', '-tune', 'film',
           '-g', '48', '-c:a', 'aac', '-b:a', '80k', '-shortest', '-movflags', '+faststart', outp]
    subprocess.run(cmd, check=True)


def process(name):
    A, B, d = build_items(name)
    sa, sb = os.path.join(TMP, name + '_a'), os.path.join(TMP, name + '_b')
    nA = write_seq(sa, A); nB = write_seq(sb, B)
    aA, aB = audio(name, nA, nB, d)
    wa, wb = os.path.join(TMP, name + '_a.wav'), os.path.join(TMP, name + '_b.wav'); wav(wa, aA); wav(wb, aB)
    encode(sa, wa, os.path.join(OUT, name + '_a.mp4'), name); encode(sb, wb, os.path.join(OUT, name + '_b.mp4'), name)
    # Poster = erstes Bild der Schleife (gegradet über ffmpeg)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', os.path.join(OUT, name + '_b.mp4'), '-frames:v', '1', '-q:v', '3',
                    os.path.join(OUT, name + '_poster.jpg')], check=True)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', os.path.join(OUT, name + '_a.mp4'), '-frames:v', '1', '-q:v', '3', '-vf', 'select=eq(n\\,7)',
                    os.path.join(OUT, name + '_start.jpg')], check=True)
    meta = {'a_frames': nA, 'b_frames': nB, 'a_ms': round(nA / FPS * 1000), 'b_ms': round(nB / FPS * 1000)}
    json.dump(meta, open(os.path.join(OUT, name + '.json'), 'w'))
    shutil.rmtree(sa); shutil.rmtree(sb)
    sz = sum(os.path.getsize(os.path.join(OUT, f'{name}_{s}.mp4')) for s in 'ab')
    print(f'{name}: A {nA} B {nB} Frames, {sz / 1e6:.2f} MB')


if __name__ == '__main__':
    os.makedirs(TMP, exist_ok=True)
    names = sys.argv[1:]
    if names == ['all']: names = [n for n in CLIPS if os.path.exists(os.path.join(RENDER, 'done', n)) and not os.path.exists(os.path.join(OUT, n + '.json'))]
    for n in names: process(n)
