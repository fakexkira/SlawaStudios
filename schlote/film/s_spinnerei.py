# Baumwollspinnerei 1842: Kind kriecht unter die Spinnmaschine (c03), Maschinenhaus mit Schwungrad (c12)
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L

sc = L.reset()
L.world(color=(0.01, 0.012, 0.015), strength=1.0)
M = L.mats()
rr = random.Random(3)

# ---------------------------------------------------------------- Halle
HX0, HX1, HY, HH = -2.0, 42.0, 9.0, 3.8
floor = L.mat_planks('Hallenboden', c=(0.11, 0.075, 0.05), w=0.2, wet=0.35)
wall = L.mat_plaster('Hallenwand', c=(0.5, 0.47, 0.4), stain=0.5)
ceil = L.mat_planks('Hallendecke', c=(0.16, 0.13, 0.1), w=0.3)
L.plane(1, ((HX0 + HX1) / 2, 0, 0), floor, 'Boden', scale_xy=(HX1 - HX0, 2 * HY))
bm = bmesh.new()
L.bm_box(bm, ((HX0 + HX1) / 2, 0, HH + 0.15), (HX1 - HX0, 2 * HY, 0.3), 0)
L.obj_from_bm(bm, 'Decke', [ceil])
bm = bmesh.new()
for x in range(0, 42, 3):  # Unterzüge
    L.bm_box(bm, (x + 0.5, 0, HH - 0.15), (0.25, 2 * HY, 0.3), 0)
for x in range(2, 42, 4):  # gusseiserne Säulen
    for y in (-3.2, 3.2):
        L.bm_cyl(bm, (x, y, 0), 0.11, 0.09, HH, 12, 0)
        L.bm_cyl(bm, (x, y, HH - 0.3), 0.09, 0.22, 0.3, 12, 0)
        L.bm_cyl(bm, (x, y, 0), 0.2, 0.15, 0.2, 12, 0)
L.obj_from_bm(bm, 'Gusseisen', [M['iron']])
# Wände mit Fensterreihen
WIN = [(x, s) for x in [0.5 + i * 2.3 for i in range(18)] for s in (-1, 1)]
bm = bmesh.new()
for s in (-1, 1):
    yw = s * (HY + 0.2)
    L.bm_box(bm, ((HX0 + HX1) / 2, yw, 0.45), (HX1 - HX0, 0.4, 0.9), 0)
    L.bm_box(bm, ((HX0 + HX1) / 2, yw, HH - 0.25), (HX1 - HX0, 0.4, 0.5), 0)
    xs = [HX0] + sum([[x - 0.7, x + 0.7] for x, ss in WIN if ss == s], []) + [HX1]
    for i in range(0, len(xs), 2):
        a, b = xs[i], xs[i + 1]
        if b > a: L.bm_box(bm, ((a + b) / 2, yw, HH / 2), (b - a, 0.4, HH), 0)
L.bm_box(bm, (HX1 + 0.2, 0, HH / 2), (0.4, 2 * HY, HH), 0)
L.bm_box(bm, (HX0 - 0.2, -5.5, HH / 2), (0.4, 7, HH), 0); L.bm_box(bm, (HX0 - 0.2, 5.5, HH / 2), (0.4, 7, HH), 0)
L.bm_box(bm, (HX0 - 0.2, 0, HH - 0.6), (0.4, 4, 1.2), 0)
L.obj_from_bm(bm, 'Waende', [wall])
glass = L.mat_simple('Fensterglas', (0.55, 0.6, 0.62), rough=0.3, emit=(0.55, 0.62, 0.7), emit_str=1.6)
bm = bmesh.new()
for x, s in WIN:
    L.bm_box(bm, (x, s * (HY + 0.35), 0.9 + (HH - 1.4) / 2), (1.4, 0.02, HH - 1.4), 0)
L.obj_from_bm(bm, 'Fensterscheiben', [glass])
bm = bmesh.new()
for x, s in WIN:
    for k in range(4):
        L.bm_box(bm, (x - 0.7 + k * 0.4667, s * (HY + 0.3), HH / 2 + 0.2), (0.04, 0.06, HH - 1.4), 0)
    for k in range(5):
        L.bm_box(bm, (x, s * (HY + 0.3), 0.9 + k * (HH - 1.4) / 4), (1.4, 0.06, 0.04), 0)
L.obj_from_bm(bm, 'Sprossen', [M['iron']])

# ---------------------------------------------------------------- Transmission: Wellen, Scheiben, Riemen
belt = L.mat_simple('Lederriemen', (0.09, 0.05, 0.03), rough=0.55, noise=0.3)
shafts = []
for y in (-4.6, 4.6):
    bm = bmesh.new()
    v = L.bm_cyl(bm, (0, 0, HX0), 0.045, 0.045, HX1 - HX0, 12, 0)
    for xx in range(3, 41, 6):
        L.bm_cyl(bm, (0, 0, xx - 0.12), 0.32, 0.32, 0.24, 24, 0)
        for k in range(6):
            a = k * math.pi / 3
            L.bm_box(bm, (0.15 * math.cos(a), 0.15 * math.sin(a), xx), (0.3 * abs(math.cos(a)) + 0.03, 0.3 * abs(math.sin(a)) + 0.03, 0.03), 0)
    for vv in bm.verts: vv.co = Vector((vv.co.z, vv.co.x, vv.co.y))
    sh = L.obj_from_bm(bm, f'Welle{y}', [M['iron']])
    sh.location = (0, y, HH - 0.55)
    L.drv(sh, 'rotation_euler', 'frame*0.42', 0)
    shafts.append(sh)
    bm = bmesh.new()
    for xx in range(3, 41, 6):
        for dx in (-0.06, 0.06):
            pass
        L.bm_box(bm, (xx - 0.0, y + (0.3 if y > 0 else -0.3) * 0.0 + 0.0, (HH - 0.55 + 1.15) / 2), (0.16, 0.012, HH - 0.55 - 1.15), 0)
        L.bm_box(bm, (xx - 0.0, y + (0.62 if y < 0 else -0.62), (HH - 0.55 + 1.15) / 2), (0.16, 0.012, HH - 0.55 - 1.15), 0)
    bl = L.obj_from_bm(bm, f'Riemen{y}', [belt])
    bl.rotation_euler = (math.radians(-8 if y < 0 else 8), 0, 0)
    bl.location = (0, (0.31 if y < 0 else -0.31) * 0.0, 0)
    L.drv(bl, 'location', '0.004*sin(frame*2.7)', 1)

# ---------------------------------------------------------------- Spinnmaschinen (Mule) mit fahrendem Wagen
cotton = L.mat_simple('Baumwolle', (0.82, 0.8, 0.74), rough=0.9)
yarn = L.mat_simple('Garn', (0.85, 0.84, 0.8), rough=0.6, emit=(0.9, 0.9, 0.85), emit_str=0.25)
wood = L.mat_wood('Maschinenholz', c=(0.12, 0.08, 0.05), scale=2)
MULES = [(-1.6, +1), (1.6, -1), (-7.6, +1), (7.6, -1)]   # Rollenbalken bei y, Wagen fährt in Richtung s
MX0, MX1 = 3.0, 37.0
for mi, (y0, s) in enumerate(MULES):
    n = int((MX1 - MX0) / 0.12)
    # fester Teil: Gestell, Streckwerk, Spulengatter
    bm = bmesh.new()
    L.bm_box(bm, ((MX0 + MX1) / 2, y0, 1.0), (MX1 - MX0, 0.35, 0.12), 0)
    L.bm_box(bm, ((MX0 + MX1) / 2, y0 - s * 0.3, 1.35), (MX1 - MX0, 0.25, 0.08), 0)
    for x in [MX0 + i * 2.0 for i in range(18)]:
        L.bm_box(bm, (x, y0, 0.5), (0.08, 0.4, 1.0), 1)
    L.bm_box(bm, ((MX0 + MX1) / 2, y0, 1.08), (MX1 - MX0, 0.06, 0.06), 1)
    fixed = L.obj_from_bm(bm, f'Mule{mi}', [wood, M['iron']])
    bm = bmesh.new()
    for i in range(n):
        x = MX0 + 0.06 + i * 0.12
        L.bm_cyl(bm, (x, y0 - s * 0.3, 1.39), 0.05, 0.05, 0.14, 8, 0)
    L.obj_from_bm(bm, f'Gatter{mi}', [cotton])
    # Wagen
    bm = bmesh.new()
    L.bm_box(bm, ((MX0 + MX1) / 2, 0, 0.5), (MX1 - MX0, 0.3, 0.1), 0)
    L.bm_box(bm, ((MX0 + MX1) / 2, s * 0.18, 0.62), (MX1 - MX0, 0.06, 0.12), 0)
    for x in [MX0 + i * 3.0 for i in range(12)]:
        L.bm_cyl(bm, (x, 0, 0.0), 0.16, 0.16, 0.06, 12, 1)
        L.bm_box(bm, (x, 0, 0.27), (0.06, 0.06, 0.5), 1)
    for i in range(n):
        x = MX0 + 0.06 + i * 0.12
        L.bm_cyl(bm, (x, 0, 0.56), 0.008, 0.005, 0.38, 5, 1)
        L.bm_cyl(bm, (x, 0, 0.66), 0.03, 0.012, 0.16, 7, 2)
    car = L.obj_from_bm(bm, f'Wagen{mi}', [wood, M['iron'], cotton])
    car.location = (0, y0 + s * 0.6, 0)
    ph = mi * 1.7
    expr = f'{y0 + s * 0.6:.3f}+{s:.0f}*0.75*(1-cos(frame*0.105+{ph:.2f}))'
    L.drv(car, 'location', expr, 1)
    # Fäden: Ursprung am Streckwerk, Länge folgt dem Wagen
    bm = bmesh.new()
    for i in range(n):
        x = MX0 + 0.06 + i * 0.12
        vs = [bm.verts.new((x - 0.0015, 0, 0)), bm.verts.new((x + 0.0015, 0, 0)), bm.verts.new((x + 0.0015, s * 1.0, -0.3)), bm.verts.new((x - 0.0015, s * 1.0, -0.3))]
        bm.faces.new(vs)
    th = L.obj_from_bm(bm, f'Faeden{mi}', [yarn]); th.location = (0, y0, 1.06)
    L.drv(th, 'scale', f'(0.6+0.75*(1-cos(frame*0.105+{ph:.2f})))/1.0', 1)

# ---------------------------------------------------------------- Menschen
for i, (x, y, rot, hat, ch, fem) in enumerate([(9.0, 0.0, 0.3, 'shawl', False, True), (17.5, 0.2, -0.2, 'shawl', False, True), (25.0, -0.1, 3.0, 'cap', True, False),
                                                 (12.0, -4.9, 0.2, 'shawl', False, True), (21.0, 4.8, 3.3, 'cap', False, False), (31.0, -4.8, 0.0, 'shawl', True, True),
                                                 (14.5, 5.0, 3.0, 'shawl', False, True), (6.5, -5.0, 1.0, 'cap', True, False)]):
    w = L.walker((x, y), (x + 0.01 * math.cos(rot), y + 0.01 * math.sin(rot)), 0, 10, hat=hat, child=ch, female=fem, amp=0.12, name=f'Arbeiterin{i}',
                 phase=i, coat=(0.05 + 0.03 * (i % 3), 0.04, 0.035))
    arm = bpy.data.objects[f'Arbeiterin{i}_arm1']; arm.driver_remove('rotation_euler', 0)
    L.drv(arm, 'rotation_euler', f'-0.9+0.35*sin(frame*0.3+{i})', 0)
# Aufseher mit Zylinder
L.walker((-0.5, 0.8), (6, 0.8), 1, 400, hat='top', name='Aufseher', coat=(0.05, 0.05, 0.06))

# ---------------------------------------------------------------- Licht: Fensterbahnen, Staub, Flusen
for i, (x, s) in enumerate(WIN):
    if i % 2 == 0:
        L.spot((x, s * (HY + 2.5), HH + 0.6), (x + 1.5, s * (HY - 6), 0), energy=2200, angle=45, blend=0.4, color=(0.75, 0.82, 0.95), size=0.4, shadow=(i % 4 == 0), name=f'Tag{i}')
L.area((20, 0, HH - 0.2), (20, 0, 0), energy=220, size=20, color=(0.7, 0.75, 0.8), shadow=False, name='Fuell')
L.fog_box((20, 0, HH / 2), (44, 2 * HY, HH), density=0.032, color=(0.9, 0.84, 0.74), name='Baumwollstaub')
for x in range(2, 42, 8):                     # Gasflammen an den Säulen
    for y in (-3.2, 3.2):
        L.point((x, y + (0.18 if y < 0 else -0.18), 2.4), energy=60, color=(1.0, 0.6, 0.25), size=0.05, name=f'Gas{x}{y}')
        bpy.ops.mesh.primitive_uv_sphere_add(radius=0.03, location=(x, y + (0.18 if y < 0 else -0.18), 2.4)); g = bpy.context.object
        g.scale = (1, 1, 2); g.data.materials.append(L.mat_emit(f'GasF{x}{y}', (1.0, 0.65, 0.3), 30))
L.motes((8, 0, 1.4), (14, 6, 2.6), count=900, r=0.0035, strength=1.2, color=(1.0, 0.97, 0.9), name='Flusen', drift=0.12)
L.motes((22, 0, 1.4), (14, 6, 2.6), count=700, r=0.0035, strength=1.2, color=(1.0, 0.97, 0.9), name='Flusen2', drift=0.12, seed=9)

# ---------------------------------------------------------------- Maschinenhaus (separat, x < -10)
EX = -32.0
eroom = L.mat_brick('Maschinenhaus', c1=(0.3, 0.13, 0.08), c2=(0.22, 0.1, 0.06), soot=0.7, soot_h=(0, 9), wet=0.2)
L.room((EX, 0, 0), (22, 16, 12), eroom, L.mat_simple('Fliesen', (0.12, 0.11, 0.1), rough=0.35, noise=0.4, noise_scale=4), ceil=eroom, name='MH')
brass = L.mat_simple('Messing', (0.75, 0.52, 0.22), rough=0.25, metal=1.0)
green = L.mat_simple('Maschinengruen', (0.06, 0.12, 0.08), rough=0.35, metal=0.3)
# Schwungrad
bpy.ops.object.empty_add(location=(EX + 3, 0, 4.0)); fw = bpy.context.object; fw.name = 'Schwungrad'
bpy.ops.mesh.primitive_torus_add(major_radius=3.4, minor_radius=0.28, major_segments=72, minor_segments=12, location=(0, 0, 0))
rim = bpy.context.object; rim.rotation_euler = (0, math.pi / 2, 0); rim.data.materials.append(green); rim.parent = fw
for p in rim.data.polygons: p.use_smooth = True
bm = bmesh.new()
for k in range(8):
    a_ = k * math.pi / 4
    v = L.bm_cyl(bm, (0, 0, 0.0), 0.12, 0.07, 3.3, 10, 0)
    for vv in v: vv.co.rotate(L.Euler((a_, 0, 0)))
hub = L.obj_from_bm(bm, 'Speichen', [green]); hub.parent = fw
L.drv(fw, 'rotation_euler', 'frame*0.06', 0)
# Zahnräder (Rad + Ritzel)
def gear(r, teeth, w, name, mat):
    bm = bmesh.new(); L.bm_cyl(bm, (0, 0, -w / 2), r, r, w, 48, 0)
    for k in range(teeth):
        a = k * 2 * math.pi / teeth
        L.bm_box(bm, ((r + 0.06) * math.cos(a), (r + 0.06) * math.sin(a), 0), (0.14, 0.1, w), 0, rot_z=a)
    L.bm_cyl(bm, (0, 0, -w), 0.15, 0.15, 2 * w, 16, 0)
    for vv in bm.verts: vv.co = Vector((vv.co.z, vv.co.x, vv.co.y))
    return L.obj_from_bm(bm, name, [mat])
g1 = gear(1.6, 48, 0.3, 'Zahnrad', M['iron']); g1.location = (EX + 3, -2.2, 6.2); L.drv(g1, 'rotation_euler', 'frame*0.06', 0)
g2 = gear(0.55, 16, 0.3, 'Ritzel', M['iron']); g2.location = (EX + 3, -2.2 + 2.3, 6.2 + 1.0)
L.drv(g2, 'rotation_euler', '-frame*0.18+0.1', 0)
# Balancier + Zylinder
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.4, 9, 0.6), 0); L.bm_cyl(bm, (0, 0, -0.3), 0.25, 0.25, 0.6, 16, 1)
beam = L.obj_from_bm(bm, 'Balancier', [green, brass]); beam.location = (EX - 3, 0, 8.5)
L.drv(beam, 'rotation_euler', '0.16*sin(frame*0.06)', 0)
bm = bmesh.new(); L.bm_cyl(bm, (EX - 3, -3.6, 0), 0.9, 0.9, 3.2, 32, 0); L.bm_cyl(bm, (EX - 3, -3.6, 3.2), 1.0, 1.0, 0.2, 32, 1)
for z in (0.6, 1.6, 2.6): L.bm_cyl(bm, (EX - 3, -3.6, z), 0.93, 0.93, 0.08, 32, 1)
L.obj_from_bm(bm, 'Zylinder', [green, brass])
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, -2.2), 0.08, 0.08, 2.2, 12, 0)
rod = L.obj_from_bm(bm, 'Kolbenstange', [brass]); rod.location = (EX - 3, -3.6, 5.6)
L.drv(rod, 'location', '5.6-0.7*sin(frame*0.06)', 2)
# Galerie
bm = bmesh.new(); L.bm_box(bm, (EX + 9, 0, 5.0), (4, 16, 0.15), 0)
for y in range(-7, 8): L.bm_box(bm, (EX + 7.1, y, 5.55), (0.05, 0.05, 1.0), 1)
L.bm_box(bm, (EX + 7.1, 0, 6.05), (0.06, 16, 0.06), 1)
L.obj_from_bm(bm, 'Galerie', [L.mat_planks('Galerieboden', c=(0.1, 0.07, 0.05)), M['iron']])
# Kesselfeuer im Hintergrund + Dampf
bm = bmesh.new(); L.bm_box(bm, (EX - 10.9, 4, 1.0), (0.2, 1.4, 1.0), 0); L.obj_from_bm(bm, 'Feuertuer', [L.mat_molten('Kesselglut', scale=4, strength=8)])
fl = L.point((EX - 9.8, 4, 1.0), energy=600, color=(1.0, 0.42, 0.12), size=0.6, shadow=True, name='Feuerschein'); L.flicker(fl, 600, amp=0.25, speed=0.8)
L.area((EX, 0, 11.8), (EX, 0, 0), energy=1600, size=10, color=(0.7, 0.75, 0.85), name='Oberlicht')
L.spot((EX + 10.8, -6, 10), (EX, 0, 3), energy=6000, angle=35, color=(0.8, 0.85, 0.95), size=0.5, name='Hochfenster')
L.fog_box((EX, 0, 6), (22, 16, 12), density=0.035, color=(0.8, 0.8, 0.8), name='Dampfluft')
st = L.smoke_plume((EX - 3, -3.6, 3.4), length=3.0, radius=0.6, wind=(0.2, 0.3, 1), density=0.6, color=(0.8, 0.8, 0.8), name='Dampf', speed=1.2)

# ---------------------------------------------------------------- Kameras
cams = {}
K = 1.12
c = L.camera(lens=18, name='c03'); cams['c03'] = c
L.cam_path(c, [
    (1, (-3.5, 0.2, K), (10, 0.0, 1.3)),
    (40, (1.0, 0.0, K), (14, 0.2, 1.1)),
    (70, (3.6, -0.2, 0.95), (8, -1.6, 0.6)),
    (100, (5.6, -0.6, 0.42), (6.6, -3.0, 0.9)),
    (132, (6.0, -1.3, 0.3), (6.6, -3.2, 1.05)),
    (192, (6.05, -1.35, 0.3), (6.7, -3.2, 1.1)),
], bob=0.02, bob_freq=2.2, sway=0.012)
c = L.camera(lens=20, name='c12'); cams['c12'] = c
L.cam_path(c, [(300, (EX + 9.5, -5.5, 6.65), (EX + 1, 1, 3.8)), (380, (EX + 8.0, -3.8, 6.6), (EX + 1.5, 0.5, 4.5)),
               (440, (EX + 7.95, -3.75, 6.6), (EX + 1.5, 0.5, 4.6))], bob=0.015, sway=0.008)

CLIPS = {'c03': (1, 132, 192), 'c12': (300, 380, 440)}
L.run_clips(CLIPS, cams)
