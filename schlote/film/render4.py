"""v4 Render-Treiber: HQ-Standbilder + Übergangsfahrten aller Clips, robust gegen Blender-Abstürze.

Blender (EEVEE/CPU) stürzt hier nach ~16 Renderaufrufen in einem Prozess ab; jeder Auftrag wird daher
so oft neu gestartet, bis alle Frames vorliegen (die Szene überspringt fertige Frames).
Aufruf: python3 render4.py [clip ...]       (ohne Argumente: alle Clips in Folienreihenfolge)
Umgebung: ONLY=hq (nur Standbilder), HQ_W/HQ_S (Standbild, Standard 1920/24), TR_W/TR_S (Fahrt, Standard 960/5)
"""
import os, sys, json, re, subprocess, time, glob

HERE = os.path.dirname(os.path.abspath(__file__))
PY = '/home/user/bvenv/bin/python'
HQ = '/home/user/render/hq4'
MOVES = '/home/user/render/v4t'
LOG = '/home/user/render/logs4'
for d in (HQ, MOVES, LOG): os.makedirs(d, exist_ok=True)


def scene_map():
    """clip -> (szenendatei, (a, b, c)) aus den CLIPS-Tabellen der Szenenskripte."""
    m = {}
    for f in sorted(glob.glob(os.path.join(HERE, 's_*.py'))):
        src = open(f).read()
        i = src.find('\nCLIPS = {')
        if i < 0: continue
        j = src.index('}', i)
        for k, a, b, c in re.findall(r"'(c\d+)': \((\d+), (\d+), (\d+)\)", src[i:j + 1]):
            m[k] = (f, (int(a), int(b), int(c)))
    return m


def run(cmd, env, log):
    with open(log, 'a') as fh:
        fh.write(f'\n=== {time.strftime("%H:%M:%S")} {" ".join(cmd)}\n'); fh.flush()
        return subprocess.run(cmd, env=env, stdout=fh, stderr=subprocess.STDOUT, cwd=HERE).returncode


def hq(clip, scene, b):
    out = os.path.join(HQ, clip + '.png')
    if os.path.exists(out) and os.path.getmtime(out) > os.path.getmtime(scene): return True
    s0 = int(os.environ.get('HQ_S', '24'))
    for attempt, s in enumerate((s0, s0, max(8, s0 * 2 // 3), max(6, s0 // 2))):   # Absturz bei vielen Samples -> abgestuft weniger
        env = dict(os.environ, W=os.environ.get('HQ_W', '1920'), S=str(s))
        t = time.time()
        run([PY, scene, '--', 'still', clip, str(b), out + '.tmp.png'], env, os.path.join(LOG, clip + '_hq.log'))
        if os.path.exists(out + '.tmp.png'):
            os.replace(out + '.tmp.png', out)
            print(f'{clip} HQ {time.time() - t:.0f}s S={s}', flush=True); return True
    print(f'{clip} HQ FEHLGESCHLAGEN', flush=True); return False


def trans(clip, scene):
    d = os.path.join(MOVES, clip)
    info = os.path.join(d, 'info.json')
    if os.path.exists(info) and os.path.getmtime(info) < os.path.getmtime(scene):   # Szene geändert -> neu rendern
        for f in glob.glob(os.path.join(d, '*.png')): os.remove(f)
        os.remove(info)
    env = dict(os.environ, W=os.environ.get('TR_W', '960'), S=os.environ.get('TR_S', '5'), TRANS_DIR=MOVES)
    t = time.time()
    for attempt in range(40):
        if os.path.exists(info):
            inf = json.load(open(info)); n = len(inf.get('frames', range(inf['N'])))
            have = len([f for f in os.listdir(d) if f.endswith('.png') and os.path.getsize(os.path.join(d, f)) > 0])
            if have >= n:
                print(f'{clip} Fahrt {n} Frames {time.time() - t:.0f}s', flush=True); return True
        run([PY, scene, '--', 'trans', clip], env, os.path.join(LOG, clip + '_tr.log'))
    print(f'{clip} Fahrt FEHLGESCHLAGEN', flush=True); return False


if __name__ == '__main__':
    m = scene_map()
    plan = json.load(open(os.path.join(HERE, '..', 'build', 'v3', 'plan.json')))
    order = []
    for e in plan:
        if e['clip'] not in order: order.append(e['clip'])
    want = sys.argv[1:] or order
    stop = '/home/user/render/STOP4'
    for clip in want:
        if os.path.exists(stop): print('STOP'); break
        scene, (a, b, c) = m[clip]
        hq(clip, scene, b)
        if os.environ.get('ONLY') != 'hq': trans(clip, scene)
    print('FERTIG', flush=True)
