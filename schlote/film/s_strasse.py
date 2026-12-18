# Ancoats, Morgengrauen: Aufstieg aus dem Keller (c02), Engels (c05), Plakatwand (c16), Broad-Street-Pumpe (c35)
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L

TEX = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
sc = L.reset()
L.world(sky=((0.36, 0.25, 0.17), (0.05, 0.06, 0.075)), strength=1.0)
M = L.mats()
SH = 4.2

# ---------------------------------------------------------------- Boden
L.plane(1, (45, 0, 0), M['cobble'], 'Pflaster', scale_xy=(200, SH * 2 - 3.0))
AX0, AX1 = 8.6, 11.4                                    # Kellerschacht (Treppe hinab), -y-Seite
L.plane(1, ((AX0 - 60) / 2, -(SH - 0.75), 0.12), M['flag'], 'Gehweg_a', scale_xy=(AX0 + 60, 1.5))
L.plane(1, ((AX1 + 150) / 2, -(SH - 0.75), 0.12), M['flag'], 'Gehweg_b', scale_xy=(150 - AX1, 1.5))
L.plane(1, ((AX0 + AX1) / 2, -(SH - 1.25), 0.12), M['flag'], 'Gehweg_c', scale_xy=(AX1 - AX0, 0.5))
L.plane(1, (45, SH - 0.75, 0.12), M['flag'], 'Gehweg', scale_xy=(210, 1.5))
bm = bmesh.new()
for s in (-1, 1):
    L.bm_box(bm, (45, s * (SH - 1.52), 0.06), (210, 0.16, 0.14), 0)
for i in range(9):          # Treppe in den Keller (steigt in +x)
    z = -2.25 + 0.25 * i
    L.bm_box(bm, (AX0 + 0.15 + i * 0.3, -SH + 0.5, z + 0.12), (0.3, 1.0, 0.25), 0)
L.bm_box(bm, ((AX0 + AX1) / 2, -SH + 1.02, -1.1), (AX1 - AX0, 0.06, 2.4), 0)
L.bm_box(bm, (AX0 - 0.03, -SH + 0.5, -1.1), (0.06, 1.0, 2.4), 0)
L.obj_from_bm(bm, 'Bord', [M['stone']])
bm = bmesh.new()  # Geländer
for x in [AX0 + 0.1 + i * 0.35 for i in range(9)]:
    L.bm_box(bm, (x, -SH + 1.0, 0.6), (0.025, 0.025, 0.95), 0)
L.bm_box(bm, ((AX0 + AX1) / 2, -SH + 1.0, 1.08), (AX1 - AX0, 0.05, 0.05), 0)
L.obj_from_bm(bm, 'Gelaender', [M['iron']])

# ---------------------------------------------------------------- Häuser
rows = []
for s, seed, gaps in ((-1, 3, [(29.5, 42.5)]), (1, 7, [])):
    ob, pots = L.row(-30, 135, SH, s, floors=(2, 3), lit_p=0.3, seed=seed, gaps=gaps)
    rows.append(pots)
bm = bmesh.new()            # Plakatwand in der Lücke
L.bm_box(bm, (36, -SH - 0.25, 1.9), (13.2, 0.5, 3.8), 0)
L.bm_box(bm, (36, -SH - 0.2, 3.85), (13.4, 0.62, 0.14), 1)
L.obj_from_bm(bm, 'Plakatwand', [M['brick'], M['stone']])
PL = [('poster_a.png', 30.6, 1.7, 0.9, 0.04), ('poster_1810.png', 31.9, 1.85, 1.1, -0.03), ('poster_c.png', 33.35, 1.6, 0.85, 0.05),
      ('poster_1819.png', 34.9, 1.9, 1.15, 0.02), ('poster_b.png', 36.4, 1.55, 0.9, -0.06), ('poster_1838.png', 37.9, 1.9, 1.1, -0.02),
      ('poster_a.png', 39.3, 1.45, 0.85, 0.07), ('poster_1842.png', 40.8, 1.95, 1.15, 0.015)]
for i, (fn, x, z, w, r) in enumerate(PL):
    L.text_plane(os.path.join(TEX, fn), w, (x, -SH + 0.005 + i * 0.001, z), rot=(math.pi / 2, r, math.pi), name=f'Plakat{i}', rough=0.85, alpha=True, bump=0.3)
L.text_plane(os.path.join(TEX, 'sign_ancoats.png'), 1.6, (14.5, SH - 0.02, 3.2), rot=(math.pi / 2, 0, 0), name='Strassenschild', rough=0.5)
L.text_plane(os.path.join(TEX, 'sign_broad.png'), 1.6, (66.5, -SH + 0.02, 3.2), rot=(math.pi / 2, 0, math.pi), name='BroadSt', rough=0.5)

# ---------------------------------------------------------------- Spinnerei am Ende, mit Tor
bm = bmesh.new()
mx, mw, md, mh = 108, 70, 22, 24
L.bm_box(bm, (mx + md / 2, -mw / 4 - 1.75, mh / 2), (md, mw / 2 - 3.5, mh), 0)
L.bm_box(bm, (mx + md / 2, mw / 4 + 1.75, mh / 2), (md, mw / 2 - 3.5, mh), 0)
L.bm_box(bm, (mx + md / 2, 0, mh / 2 + 2.5), (md, 3.5, mh - 5), 0)
L.bm_box(bm, (mx + 1.5, 0, 2.5), (0.1, 3.4, 5.0), 2)
for fl in range(6):
    for k in range(-14, 15):
        if fl == 0 and abs(k) < 2: continue
        lit = L.R.random() < 0.6
        L.bm_box(bm, (mx - 0.02, k * 2.3, 1.8 + fl * 3.7), (0.06, 1.3, 2.3), 2 if lit else 1)
        L.bm_box(bm, (mx - 0.05, k * 2.3, 0.5 + fl * 3.7), (0.12, 1.5, 0.14), 3)
L.bm_box(bm, (mx + md / 2, 0, mh + 0.4), (md + 0.6, mw + 0.6, 0.8), 3)
L.obj_from_bm(bm, 'Spinnerei', [M['brick2'], M['glass'], M['lit'], M['stone']])
L.text_plane(os.path.join(TEX, 'sign_mill.png'), 9.0, (mx - 0.08, 0, 6.6), rot=(math.pi / 2, 0, -math.pi / 2), name='Firmenschild', rough=0.5)
L.point((mx + 2.5, 0, 2.5), energy=900, color=(1.0, 0.55, 0.2), size=1.0, name='Torlicht')

for (x, y, h) in ((128, 12, 62), (150, -40, 48), (95, 70, 55), (170, 35, 70), (60, -75, 45)):
    ob, top = L.chimney_stack(x, y, h, r0=h / 28, r1=h / 46)
    L.smoke_plume(top, length=h * 1.3, radius=h / 9, wind=(-1, 0.25, 0.06), density=0.55)
for pots in rows:
    for i, p in enumerate(pots):
        if i % 3 == 0:
            L.smoke_plume(p, length=6, radius=0.9, wind=(0.3, 1, 0.6), density=0.35, color=(0.12, 0.115, 0.11), name=f'hr{i}')
for x in (6, 30, 54, 78):
    L.gas_lamp(x, SH - 1.75, z0=0.12)
    L.gas_lamp(x + 16, -(SH - 1.75), z0=0.12)

# Broad-Street-Pumpe
bm = bmesh.new()
L.bm_box(bm, (66.5, -SH + 1.2, 0.95), (0.42, 0.42, 1.9), 0)
L.bm_cyl(bm, (66.5, -SH + 1.2, 1.9), 0.26, 0.1, 0.35, 12, 0)
L.bm_box(bm, (66.5, -SH + 1.48, 0.95), (0.08, 0.35, 0.08), 0)
L.bm_box(bm, (66.5, -SH + 1.55, 0.25), (0.7, 0.45, 0.3), 0)
L.obj_from_bm(bm, 'Pumpe', [M['iron']])
bm = bmesh.new(); L.bm_box(bm, (0, -0.45, 0), (0.05, 0.9, 0.05), 0); hd = L.obj_from_bm(bm, 'Pumpenschwengel', [M['iron']])
hd.location = (66.5, -SH + 1.0, 1.6); hd.rotation_euler = (0.35, 0, 0)

# ---------------------------------------------------------------- Alltagsdinge
import arch as A
YW = SH - 0.38
spots = [(4.5, YW, 0.3, 'barrel'), (5.3, YW, 1.1, 'barrel'), (5.0, YW - 0.55, 0.2, 'bucket'), (22.5, YW, 0.1, 'crate'),
         (23.4, YW, 0.4, 'sack', 0.12), (27.0, 2.1, 0.08, 'cart'), (18.0, 0.6, 0.4, 'litter'), (31.0, -0.8, 1.2, 'litter'),
         (44.0, 1.2, 0.3, 'dung'), (52.0, -1.0, 2.0, 'dung'), (49.5, -YW, 0.0, 'barrel'), (50.3, -YW, 0.9, 'crate'),
         (55.0, YW, 0.2, 'washtub'), (55.0, YW - 0.6, 0.0, 'bucket'), (60.0, -2.2, -0.15, 'cart'), (62.0, 0.4, 0.7, 'litter'),
         (71.0, YW, 0.5, 'barrel'), (72.0, -YW, 0.2, 'crate'), (78.0, 1.6, 0.4, 'dung'), (85.0, -YW, 0.3, 'sack', 0.12),
         (88.0, YW, 0.1, 'barrel'), (92.0, 0.2, 1.4, 'litter'), (13.5, 1.4, 0.6, 'litter'), (40.0, 2.6, 0.2, 'litter')]
A.clutter(5, spots)
# dichter: an jeder Hauswand Fässer, Kisten, Körbe, Eimer, Werkzeug, Ratten (übertrieben voll, damit die Straße arbeitet)
rq = random.Random(23); more = []
for side in (-1, 1):
    x = -24.0
    while x < 100:
        x += rq.uniform(2.2, 4.5)
        if side < 0 and (7.5 < x < 12.5 or 28.5 < x < 43.5 or 64.5 < x < 68.5): continue
        if side > 0 and 44.0 < x < 48.8: continue
        kind = rq.choice(['barrel', 'crate', 'crate', 'bucket', 'basket', 'basket', 'stool', 'broken', 'washtub', 'sack', 'spade', 'ladder', 'rat', 'litter'])
        yy = side * (YW - (0.05 if kind in ('spade', 'ladder') else rq.uniform(0.0, 0.25)))
        rz = rq.uniform(-0.5, 0.5) + (math.pi if side > 0 else 0.0)
        if kind == 'ladder': rz = (math.pi if side > 0 else 0.0)
        more.append((x, yy, rz, kind, 0.12))
        if rq.random() < 0.35:   # Gruppen
            more.append((x + rq.uniform(0.5, 0.9), side * (YW - rq.uniform(0.0, 0.3)), rq.uniform(0, 6), rq.choice(['bucket', 'basket', 'crate', 'rat', 'sack']), 0.12))
for k in range(10):           # Ratten auf dem Pflaster
    more.append((rq.uniform(-10, 95), rq.uniform(-2.6, 2.6), rq.uniform(0, 6.28), 'rat'))
A.clutter(6, more)
A.washing_line((19.0, -SH, 5.6), (20.2, SH, 5.3), n=7, seed=1)
A.washing_line((57.0, -SH, 5.2), (56.2, SH, 5.5), n=6, seed=2)
A.washing_line((83.0, -SH, 5.4), (84.0, SH, 5.1), n=5, seed=3)

# ---------------------------------------------------------------- Menschen
rr = random.Random(11)
for i in range(52):
    x0 = rr.uniform(-40, 90); y = rr.uniform(-2.5, 2.5)
    spd = rr.uniform(0.048, 0.062)
    L.walker((x0, y), (x0 + spd * 1300, y + rr.uniform(-0.6, 0.6)), -200, 1100, hat=rr.choice(['cap', 'cap', 'shawl', 'cap']),
             child=rr.random() < 0.28, female=rr.random() < 0.4, name=f'Arbeiter{i}', phase=rr.uniform(0, 6),
             coat=(rr.uniform(0.02, 0.06), rr.uniform(0.02, 0.05), rr.uniform(0.02, 0.045)))
eng = L.walker((46.2, SH - 1.65), (46.2, SH - 1.66), 0, 10, hat='top', name='Engels', coat=(0.13, 0.11, 0.085), amp=0.0, beard=0,
               hair=(0.09, 0.06, 0.035), hold=(-1, 1))
eng.rotation_euler = (0, 0, math.radians(200))
note = L.mat_simple('Notizbuch', (0.75, 0.72, 0.62), rough=0.6)
bpy.ops.mesh.primitive_cube_add(size=1); nb = bpy.context.object; nb.scale = (0.17, 0.12, 0.012); nb.data.materials.append(note)
nb.parent = eng; nb.location = (0.0, 0.33, 0.27); nb.rotation_euler = (0.55, 0, 0)

# ---------------------------------------------------------------- Licht + Luft
L.sun((82, 0, -60), energy=2.2, color=(1.0, 0.62, 0.38), angle=4)
L.fog_box((45, 0, 9), (240, 120, 18), density=0.022, color=(0.6, 0.58, 0.56))
L.fog_box((45, 0, 45), (300, 260, 54), density=0.006, color=(0.55, 0.5, 0.48))
L.fog_box(((AX0 + AX1) / 2, -SH + 0.5, -1.2), (AX1 - AX0, 1.0, 2.2), density=0.05, color=(0.5, 0.5, 0.5), name='Schachtluft')
L.rain((30, 0, 0), (70, 12, 12), count=7000, speed=9, strength=0.12, name='Niesel')

# ---------------------------------------------------------------- Kameras
cams = {}
K = 1.15   # Augenhöhe eines neunjährigen Kindes
c = L.camera(lens=18, name='c02'); cams['c02'] = c
L.cam_path(c, [
    (1, (AX0 + 0.3, -SH + 0.5, -2.1 + K), (AX1 + 1.5, -SH + 0.5, 0.9)),
    (44, (AX1 - 0.3, -SH + 0.55, -0.15 + K), (AX1 + 6, -SH + 1.5, 1.6)),
    (64, (AX1 + 0.6, -SH + 1.25, K), (14.5, SH, 2.9)),
    (96, (AX1 + 2.2, -SH + 1.9, K), (40, 0.2, 2.6)),
    (150, (AX1 + 5.0, -SH + 2.2, K), (80, 0.4, 3.6)),
    (210, (AX1 + 5.3, -SH + 2.22, K), (90, 0.3, 4.6)),
], bob=0.03, bob_freq=2.1, sway=0.01)
for fc in L._fcurves(c.animation_data.action):  # Kopfwippen nur beim Gehen
    for m in fc.modifiers:
        if m.type == 'FNGENERATOR' and fc.data_path == 'location':
            m.use_restricted_range = True; m.frame_start = 1; m.frame_end = 150; m.blend_in = 10; m.blend_out = 15

c = L.camera(lens=18, name='c05'); cams['c05'] = c
L.cam_path(c, [(300, (36.0, -SH + 2.0, 1.5), (60, 0.3, 2.5)), (340, (38.0, -SH + 2.1, 1.5), (55, 2.0, 2.2)),
               (400, (38.6, -SH + 2.2, 1.5), (46.2, SH - 1.6, 1.55)), (460, (38.65, -SH + 2.2, 1.5), (46.2, SH - 1.6, 1.58))], bob=0.025, sway=0.01)
c.data.lens = 18; c.data.keyframe_insert('lens', frame=340); c.data.lens = 42; c.data.keyframe_insert('lens', frame=400)

c = L.camera(lens=22, name='c16'); cams['c16'] = c
L.cam_path(c, [(600, (29.2, -SH + 2.4, 1.6), (31.5, -SH, 1.8)), (700, (35.2, -SH + 2.2, 1.6), (36.5, -SH, 1.85)),
               (792, (40.6, -SH + 2.25, 1.6), (40.8, -SH, 1.95)), (852, (40.65, -SH + 2.25, 1.6), (40.8, -SH, 1.95))], bob=0.02, sway=0.008)

c = L.camera(lens=22, name='c35'); cams['c35'] = c
L.cam_path(c, [(900, (58.0, 0.6, 1.62), (70, -1.5, 1.6)), (990, (63.2, -0.6, 1.6), (66.5, -SH + 1.2, 1.7)),
               (1050, (63.25, -0.62, 1.6), (66.5, -SH + 1.3, 1.85))], bob=0.025, sway=0.01)

CLIPS = {'c02': (1, 150, 210), 'c05': (300, 400, 460), 'c16': (600, 792, 852), 'c35': (900, 990, 1050)}
L.run_clips(CLIPS, cams)
