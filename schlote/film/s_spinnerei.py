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
try:   # gescannte Oberflächen (Poly Haven, CC0): ölgetränkte Dielen, gekalkte Ziegel, verrußte Decke
    floor = L.mat_ph('raw_wooden_floor_01', 2.0, tint=(0.32, 0.24, 0.17), rough_mul=0.55, grime=0.6, name='Hallenboden_PH')
    wall = L.mat_ph('painted_brick', 2.0, tint=(0.8, 0.76, 0.66), grime=0.55, soot=(1.6, 4.2), name='Hallenwand_PH')
    ceil = L.mat_ph('brown_planks_03', 1.0, tint=(0.4, 0.32, 0.25), grime=0.4, name='Hallendecke_PH')
except Exception as e:
    print('PH Halle', e)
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
belt = L.mat_simple('Lederriemen', (0.035, 0.022, 0.014), rough=0.5, noise=0.4, noise_scale=20)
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

# ---------------------------------------------------------------- Mule-Details: Kopfstock, Riffelwalzen, Spulengatter, Riemen, Abfall
HXS = 21.0
for mi, (y0, s) in enumerate(MULES):
    bm = bmesh.new()
    # Kopfstock (Antrieb) mit Riemenscheiben und Zahnrädern
    L.bm_box(bm, (HXS, y0 - s * 0.1, 0.75), (1.1, 0.9, 1.5), 1)
    L.bm_box(bm, (HXS, y0 - s * 0.1, 1.52), (1.2, 1.0, 0.06), 1)
    for dx in (-0.12, 0.12):
        v = L.bm_cyl(bm, (0, 0, -0.07), 0.36, 0.36, 0.14, 28, 1)
        for vv in v: vv.co = Vector((vv.co.z + HXS + dx, vv.co.y + y0 - s * 0.1, vv.co.x + 1.9))
    for k in range(3):
        L.bm_cyl(bm, (HXS - 0.6, y0 - s * 0.1 + (k - 1) * 0.25, 0.5 + k * 0.3), 0.16, 0.16, 0.05, 20, 1)
    # Riffelwalzen (3 Paare) entlang des Streckwerks
    for k in range(3):
        v = L.bm_cyl(bm, (0, 0, MX0), 0.018, 0.018, MX1 - MX0, 10, 1)
        for vv in v: vv.co = Vector((vv.co.z, vv.co.y + y0 - s * (0.12 + k * 0.08), vv.co.x + 1.12))
    # zweistöckiges Spulengatter mit Vorgarnspulen
    for t, zt in enumerate((1.55, 1.82)):
        L.bm_box(bm, ((MX0 + MX1) / 2, y0 - s * (0.38 + t * 0.12), zt - 0.06), (MX1 - MX0, 0.18, 0.025), 0)
    for x in [MX0 + i * 1.0 for i in range(35)]:
        L.bm_box(bm, (x, y0 - s * 0.44, 1.65), (0.03, 0.03, 0.4), 0)
    fx = L.obj_from_bm(bm, f'Kopfstock{mi}', [wood, M['iron']])
    bm = bmesh.new()
    n2 = int((MX1 - MX0) / 0.24)
    for t, zt in enumerate((1.55, 1.82)):
        for i in range(n2):
            x = MX0 + 0.12 + i * 0.24 + t * 0.12
            L.bm_cyl(bm, (x, y0 - s * (0.38 + t * 0.12), zt - 0.04), 0.055, 0.055, 0.2, 10, 0)
            L.bm_cyl(bm, (x, y0 - s * (0.38 + t * 0.12), zt - 0.05), 0.02, 0.02, 0.24, 6, 1)
    sp = L.obj_from_bm(bm, f'Vorgarn{mi}', [cotton, wood])
    for p_ in sp.data.polygons: p_.use_smooth = True
    # Treibriemen von der Transmissionswelle (offener Riemen, zwei Trume)
    ys = -4.6 if y0 < 0 else 4.6
    top = Vector((HXS, ys, HH - 0.55)); bot = Vector((HXS, y0 - s * 0.1, 1.9))
    bm = bmesh.new()
    for off in (-0.3, 0.3):
        a_ = top + Vector((0, 0, off)); b_ = bot + Vector((0, 0, off * 1.2))
        d = b_ - a_; mid = (a_ + b_) / 2
        vs = L.bm_box(bm, (0, 0, 0), (0.11, 0.006, d.length), 0)
        ang = math.atan2(d.y, d.z)
        for vv in vs:
            vv.co.rotate(L.Euler((-ang, 0, 0))); vv.co += mid
    L.obj_from_bm(bm, f'Treibriemen{mi}', [belt])
    # Baumwollabfall unter der Maschine
    bm = bmesh.new()
    for k in range(70):
        e = bmesh.ops.create_icosphere(bm, subdivisions=2, radius=1)
        c_ = Vector((rr.uniform(MX0, MX1), y0 + s * rr.uniform(0.1, 1.3), 0.012))
        sc_ = rr.uniform(0.03, 0.09)
        for vv in e['verts']:
            vv.co = Vector((vv.co.x * sc_ * rr.uniform(0.8, 1.6), vv.co.y * sc_, max(vv.co.z, -0.2) * sc_ * 0.5)) + c_
    fl_ = L.obj_from_bm(bm, f'Flusen{mi}', [cotton])
    for p_ in fl_.data.polygons: p_.use_smooth = True
# Ölflecken
oil = L.mat_simple('Oel', (0.01, 0.008, 0.006), rough=0.12)
for k in range(14):
    bpy.ops.mesh.primitive_circle_add(vertices=24, radius=rr.uniform(0.15, 0.5), fill_type='NGON', location=(rr.uniform(4, 36), rr.choice((-1, 1)) * rr.uniform(0.5, 7), 0.003))
    o_ = bpy.context.object; o_.scale = (1, rr.uniform(0.5, 1), 1); o_.data.materials.append(oil)

# ---------------------------------------------------------------- Menschen
for i, (x, y, rot, hat, ch, fem) in enumerate([(9.0, 0.0, 0.3, 'shawl', False, True), (17.5, 0.2, -0.2, 'shawl', False, True), (25.0, -0.1, 3.0, 'cap', True, False),
                                                 (12.0, -4.9, 0.2, 'shawl', False, True), (21.0, 4.8, 3.3, 'cap', False, False), (31.0, -4.8, 0.0, 'shawl', True, True),
                                                 (14.5, 5.0, 3.0, 'shawl', False, True), (6.5, -5.0, 1.0, 'cap', True, False)]):
    w = L.walker((x, y), (x + 0.01 * math.cos(rot), y + 0.01 * math.sin(rot)), 0, 10, hat=hat, child=ch, female=fem, amp=0.12, name=f'Arbeiterin{i}',
                 phase=i, coat=(0.05 + 0.03 * (i % 3), 0.04, 0.035))
    arm = bpy.data.objects[f'Arbeiterin{i}_arm1']; arm.driver_remove('rotation_euler', 0)
    L.drv(arm, 'rotation_euler', f'0.75+0.3*sin(frame*0.3+{i})', 0)
# Aufseher mit Zylinder
L.walker((-0.5, 0.8), (6, 0.8), 1, 400, hat='top', name='Aufseher', coat=(0.05, 0.05, 0.06))

# ---------------------------------------------------------------- Gedränge: mehr Arbeiterinnen, Anstückerkinder, Ballen, Körbe, Spulenkisten
import arch as A
for i, (x, y, rot, ch, fem) in enumerate([(11.2, -0.5, 0.2, True, False), (13.8, 0.4, 3.0, True, True), (19.8, -0.4, 0.1, True, False), (23.0, 0.5, 2.9, False, True),
                                           (28.5, -0.3, 0.3, True, True), (33.5, 0.3, 3.2, False, True), (36.0, -0.2, 0.0, True, False),
                                           (9.5, 4.9, 3.1, False, True), (26.5, -4.9, 0.1, False, True), (35.0, 4.8, 3.0, True, False), (18.5, -4.8, 0.2, True, True)]):
    w = L.walker((x, y), (x + 0.01 * math.cos(rot), y + 0.01 * math.sin(rot)), 0, 10, hat=('shawl' if fem else 'cap'), child=ch, female=fem, amp=0.12,
                 name=f'Anstuecker{i}', phase=i * 1.7, coat=(0.045 + 0.02 * (i % 4), 0.038, 0.032))
    arm = bpy.data.objects[f'Anstuecker{i}_arm1']; arm.driver_remove('rotation_euler', 0)
    L.drv(arm, 'rotation_euler', f'0.9+0.35*sin(frame*0.37+{i * 0.8})', 0)
for i, (a_, b_) in enumerate((((38, 4.85), (22, 4.85)), ((30, -4.85), (40, -4.85)), ((15, 0.1), (31, 0.1)))):   # Laufende mit Körben/Spulen
    L.walker(a_, b_, 1, 400, hat='shawl', female=True, name=f'Traegerin{i}', phase=i * 2.3, coat=(0.06, 0.045, 0.035))
# Rohbaumwolle: Ballen in Sackleinen mit Eisenbändern, Körbe mit Baumwollbausch, Spulenkisten
try:
    sack = L.mat_ph('hessian_230', 0.3, tint=(0.62, 0.5, 0.34), grime=0.5, bump=0.9, name='Ballenleinen')
except Exception as e:
    print('PH Leinen', e); sack = L.mat_simple('Ballenleinen', (0.3, 0.24, 0.16), rough=0.95, noise=0.6, noise_scale=40)
bm = bmesh.new(); bands = bmesh.new()
BAL = [(0.4, -2.9, 0.1), (0.5, -2.9, 0.1), (1.6, -3.0, -0.15), (0.45, 2.9, 0.05), (1.5, 3.0, 0.2), (0.4, 6.0, 0.0), (1.5, 6.1, 0.1), (0.6, -6.0, -0.1),
       (39.5, 2.8, 0.1), (39.5, -2.9, 0.0), (40.6, 2.8, 0.2), (39.8, 6.1, 0.0)]
for k, (x, y, r) in enumerate(BAL):
    lv = 2 if k in (0, 3, 5, 8) else 1
    for h in range(lv):
        z = 0.32 + h * 0.62 + (0.0 if h == 0 else 0.0)
        if (x, y) == (0.5, -2.9) and h == 0: continue
        L.bm_box(bm, (x, y, z), (1.0, 0.62, 0.6), 0, rot_z=r + rr.uniform(-0.06, 0.06))
        for t in (-0.3, 0.0, 0.3):
            L.bm_box(bands, (x + t * math.cos(r), y + t * math.sin(r), z), (0.035, 0.66, 0.64), 0, rot_z=r)
ob = L.obj_from_bm(bm, 'Baumwollballen', [sack])
bv = ob.modifiers.new('rund', 'BEVEL'); bv.width = 0.09; bv.segments = 3
ss = ob.modifiers.new('sub', 'SUBSURF'); ss.levels = 1; ss.render_levels = 1
for p_ in ob.data.polygons: p_.use_smooth = True
L.obj_from_bm(bands, 'Ballenbaender', [M['iron']])
# Körbe voller Rohbaumwolle in den Gängen
BASK = [(2.4, -0.9), (2.9, 1.0), (5.2, 4.3), (8.0, -4.3), (12.6, 4.25), (16.4, -0.95), (20.2, 4.3), (24.4, -4.3), (27.2, 0.95), (31.0, 4.3),
        (34.6, -0.95), (37.8, -4.3), (3.4, 4.2), (1.9, -5.4)]
fill = []
for k, (x, y) in enumerate(BASK):
    aid = ('wicker_basket_01', 'wicker_basket_02')[k % 2]
    try:
        L.ph_obj(aid, (x, y, 0), (0, 0, rr.uniform(0, 6.28)), 1.0, name=f'Korb{k}', tint=(0.55, 0.47, 0.38))
        lo, hi = L.ph_bbox(aid, tint=(0.55, 0.47, 0.38))
        fill.append((x, y, hi.z, min(hi.x - lo.x, hi.y - lo.y) * 0.42))
    except Exception as e:
        print('PH Korb', e)
bm = bmesh.new()
for x, y, top, rad in fill:
    for j in range(5):
        a = j * 1.3 + rr.uniform(0, 1)
        e = bmesh.ops.create_icosphere(bm, subdivisions=2, radius=rad * rr.uniform(0.45, 0.7))
        c_ = Vector((x + 0.35 * rad * math.cos(a), y + 0.35 * rad * math.sin(a), top - 0.02 + rr.uniform(0, 0.06)))
        for vv in e['verts']:
            n_ = vv.co.normalized()
            vv.co = Vector((vv.co.x, vv.co.y, vv.co.z * 0.55)) * (1 + 0.18 * math.sin(7 * n_.x + 5 * n_.y + j)) + c_
cb = L.obj_from_bm(bm, 'Korbbaumwolle', [cotton])
for p_ in cb.data.polygons: p_.use_smooth = True
# offene Spulenkisten (Holzkästen voller Garnspulen) und Kisten
bm = bmesh.new(); bob = bmesh.new()
for k, (x, y, r) in enumerate(((4.4, -0.9, 0.1), (7.4, 0.95, -0.1), (15.2, 4.25, 0.0), (22.6, -4.25, 0.2), (29.6, 4.3, 0.0), (33.0, 0.9, 0.1), (1.2, 1.0, 0.0))):
    L.bm_box(bm, (x, y, 0.06), (0.7, 0.45, 0.04), 0, rot_z=r)
    for sx, sy, w_, d_ in ((0, 0.205, 0.7, 0.04), (0, -0.205, 0.7, 0.04), (0.33, 0, 0.04, 0.45), (-0.33, 0, 0.04, 0.45)):
        L.bm_box(bm, (x + sx * math.cos(r) - sy * math.sin(r), y + sx * math.sin(r) + sy * math.cos(r), 0.2), (w_, d_, 0.32), 0, rot_z=r)
    for i_ in range(5):
        for j_ in range(3):
            px, py = -0.24 + i_ * 0.12, -0.12 + j_ * 0.12
            L.bm_cyl(bob, (x + px * math.cos(r) - py * math.sin(r), y + px * math.sin(r) + py * math.cos(r), 0.08 + rr.uniform(0, 0.04)), 0.045, 0.03, 0.26, 10, 0)
L.obj_from_bm(bm, 'Spulenkisten', [wood])
L.obj_from_bm(bob, 'Spulen', [yarn])
A.clutter(31, [(0.2, -1.2, 0.3, 'crate'), (1.0, 4.4, 1.2, 'crate'), (38.6, -4.4, 0.4, 'crate'), (3.8, 1.2, 0.0, 'stool'), (16.8, 4.4, 2.0, 'stool'),
               (25.8, 0.9, 1.0, 'stool'), (10.4, -4.4, 0.0, 'bucket'), (32.2, -4.35, 0.0, 'bucket'), (2.0, 5.3, 0.0, 'broom' if False else 'ladder'),
               (6.8, -4.45, 0.8, 'lantern'), (12.0, 0.95, 0.0, 'rat'), (35.2, 4.4, 2.0, 'rat')])

# Blick unter der Mule hervor (Ende c03): Gang dahinter voll Leben, Abfallhaufen und Ölkanne direkt vor dem Kind
for i, (x, y, rot, ch, fem, hat) in enumerate([(4.3, -5.3, 1.4, False, True, 'shawl'), (8.9, -5.7, 2.0, True, False, 'cap'), (2.6, -4.7, 0.6, False, True, 'shawl'),
                                                (10.2, -4.5, 1.9, True, True, 'shawl')]):
    w = L.walker((x, y), (x + 0.01 * math.cos(rot), y + 0.01 * math.sin(rot)), 0, 10, hat=hat, child=ch, female=fem, amp=0.1,
                 name=f'Gang{i}', phase=i * 2.1, coat=(0.06, 0.045 + 0.01 * i, 0.035))
    arm = bpy.data.objects[f'Gang{i}_arm1']; arm.driver_remove('rotation_euler', 0)
    L.drv(arm, 'rotation_euler', f'0.8+0.3*sin(frame*0.33+{i})', 0)
bm = bmesh.new()
for cx, cy, n_ in ((5.3, -2.7, 9), (7.7, -2.5, 7), (6.2, -3.4, 5), (4.4, -3.9, 6)):
    for j in range(n_):
        e = bmesh.ops.create_icosphere(bm, subdivisions=2, radius=rr.uniform(0.04, 0.11))
        c_ = Vector((cx + rr.uniform(-0.25, 0.25), cy + rr.uniform(-0.2, 0.2), 0.02))
        for vv in e['verts']: vv.co = Vector((vv.co.x * rr.uniform(0.9, 1.6), vv.co.y, max(vv.co.z, -0.01) * 0.45)) + c_
ab = L.obj_from_bm(bm, 'Abfallbaumwolle', [cotton])
for p_ in ab.data.polygons: p_.use_smooth = True
try:
    L.ph_obj('small_oil_can_01', (6.75, -2.25, 0), (0, 0, 2.2), 1.0, name='Oelkanne_Mule', tint=(0.5, 0.45, 0.4))
    L.ph_obj('wicker_basket_02', (7.9, -4.0, 0), (0, 0, 0.7), 1.0, name='Korb_Gang', tint=(0.55, 0.47, 0.38))
except Exception as e:
    print('PH Mule', e)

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
# Schwungrad (Speichenrad mit Rechteckkranz) auf Welle y=0, z=4.0 entlang x
FZ = 4.0
def spoked(r, rw, w, spokes, name, mat, teeth=0, hub=0.35):
    bm = bmesh.new()
    for rad, dz in ((r, w), (r - rw, w)):
        L.bm_cyl(bm, (0, 0, -dz / 2), rad, rad, dz, 96, 0, caps=False)
    ring = [v for v in bm.verts]
    L.bm_cyl(bm, (0, 0, -w * 0.9), hub, hub, w * 1.8, 24, 0)
    if spokes == 0:
        L.bm_cyl(bm, (0, 0, -w * 0.3), r - rw + 0.01, r - rw + 0.01, w * 0.6, 48, 0)
    for k in range(spokes):
        a_ = 2 * math.pi * k / spokes
        vs = L.bm_box(bm, (0, 0, 0), ((r - rw) - hub + 0.1, 0.2, w * 0.45), 0)
        for vv in vs:
            t_ = (vv.co.x + ((r - rw) - hub + 0.1) / 2) / ((r - rw) - hub + 0.1)
            vv.co.y *= 1.4 - 0.6 * t_
            vv.co.x += hub + ((r - rw) - hub) / 2
            vv.co.rotate(L.Euler((0, 0, a_)))
    for k in range(teeth):
        a_ = 2 * math.pi * k / teeth
        tw = 2 * math.pi * r / teeth
        vs = L.bm_box(bm, (0, 0, 0), (0.16, tw * 0.48, w), 0)
        for vv in vs:
            if vv.co.x > 0: vv.co.y *= 0.6
            vv.co.x += r + 0.07
            vv.co.rotate(L.Euler((0, 0, a_)))
    # Kranz-Stirnseiten als dünne Ringe
    for z in (-w / 2, w / 2):
        rr_ = bmesh.ops.create_circle(bm, segments=96, radius=r)['verts']
        ri_ = bmesh.ops.create_circle(bm, segments=96, radius=r - rw)['verts']
        for vv in rr_ + ri_: vv.co.z = z
        for k in range(96):
            f = bm.faces.new([rr_[k], rr_[(k + 1) % 96], ri_[(k + 1) % 96], ri_[k]]); f.material_index = 0
    bmesh.ops.remove_doubles(bm, verts=bm.verts[:], dist=1e-5)
    for vv in bm.verts: vv.co = Vector((vv.co.z, vv.co.x, vv.co.y))
    ob = L.obj_from_bm(bm, name, [mat])
    bev = ob.modifiers.new('bev', 'BEVEL'); bev.width = 0.012; bev.segments = 1; bev.limit_method = 'ANGLE'
    return ob
fw = spoked(3.4, 0.32, 0.42, 8, 'Schwungrad', green); fw.location = (EX + 3, 0, FZ)
L.drv(fw, 'rotation_euler', 'frame*0.06', 0)
bm = bmesh.new(); v = L.bm_cyl(bm, (0, 0, -9.5), 0.16, 0.16, 15.0, 24, 0)
for vv in v: vv.co = Vector((vv.co.z, vv.co.y, vv.co.x))
for xx in (EX - 1.4, EX + 7.6):           # Lagerböcke
    L.bm_box(bm, (xx - (EX + 3), 0, -FZ / 2 - 0.1), (0.6, 0.9, FZ - 0.2), 1)
    L.bm_box(bm, (xx - (EX + 3), 0, 0), (0.7, 0.55, 0.5), 1)
shaft = L.obj_from_bm(bm, 'Hauptwelle', [M['iron'], green]); shaft.location = (EX + 3, 0, FZ)
# großes Stirnrad auf der Hauptwelle, Ritzel darüber (eigene Achse, kämmend)
g1 = spoked(2.1, 0.22, 0.34, 6, 'Zahnrad', M['iron'], teeth=72, hub=0.3); g1.location = (EX + 5.0, 0, FZ)
L.drv(g1, 'rotation_euler', 'frame*0.06', 0)
g2 = spoked(0.62, 0.15, 0.34, 0, 'Ritzel', M['iron'], teeth=21, hub=0.2); g2.location = (EX + 5.0, 0, FZ + 2.1 + 0.62 + 0.14)
L.drv(g2, 'rotation_euler', f'-frame*{0.06 * 72 / 21:.4f}+0.07', 0)
bm = bmesh.new(); v = L.bm_cyl(bm, (0, 0, -0.5), 0.11, 0.11, 7.0, 16, 0)
for vv in v: vv.co = Vector((vv.co.z, vv.co.y, vv.co.x))
L.obj_from_bm(bm, 'Ritzelwelle', [M['iron']]).location = (EX + 5.0, 0, FZ + 2.86)
# Kurbel am Wellenende (x = EX-3) + Pleuelstange zum Balancier
crank = bpy.data.objects.new('Kurbel', None); L.link(crank); crank.location = (EX - 3, 0, FZ)
L.drv(crank, 'rotation_euler', 'frame*0.06', 0)
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0.6), (0.3, 0.5, 1.6), 0); L.bm_cyl(bm, (0, 0, 1.2), 0.12, 0.12, 0.001, 12, 0)
ca = L.obj_from_bm(bm, 'Kurbelarm', [green]); ca.parent = crank
pin = bpy.data.objects.new('Kurbelzapfen', None); L.link(pin); pin.parent = crank; pin.location = (0.25, 0, 1.2)
# Balancier: Drehpunkt y=-4, Länge 8 (Enden y=-8 Zylinder, y=0 Pleuel)
BY = -4.0; BZ = 8.5
bm = bmesh.new()
for k in range(-8, 9):
    t_ = k / 8.0; hgt = 0.75 - 0.4 * t_ * t_
    L.bm_box(bm, (0, t_ * 4.0, 0), (0.35, 0.52, hgt), 0)
L.bm_cyl(bm, (-0.3, 0, 0), 0.32, 0.32, 0.001, 20, 1)
beam = L.obj_from_bm(bm, 'Balancier', [green, brass]); beam.location = (EX - 3, BY, BZ)
L.drv(beam, 'rotation_euler', '0.13*sin(frame*0.06)', 0)
bend = bpy.data.objects.new('Balancierende', None); L.link(bend); bend.parent = beam; bend.location = (0, 4.0, 0)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.11, 0.09, 1.0, 16, 0)
for k_ in (0.0, 1.0): L.bm_cyl(bm, (0, 0, k_ - 0.08), 0.17, 0.17, 0.16, 16, 1)
rodc = L.obj_from_bm(bm, 'Pleuel', [green, brass])
c1 = rodc.constraints.new('COPY_LOCATION'); c1.target = pin
c2 = rodc.constraints.new('STRETCH_TO'); c2.target = bend; c2.volume = 'NO_VOLUME'; c2.keep_axis = 'PLANE_X'
# Dampfzylinder unter dem anderen Balancierende, mit Kolbenstange
CY = BY - 3.6
bm = bmesh.new(); L.bm_cyl(bm, (EX - 3, CY, 0), 0.95, 0.95, 3.4, 40, 0); L.bm_cyl(bm, (EX - 3, CY, 3.4), 1.05, 1.05, 0.22, 40, 1)
L.bm_cyl(bm, (EX - 3, CY, 0), 1.15, 1.15, 0.3, 40, 1)
for z in (0.7, 1.7, 2.7): L.bm_cyl(bm, (EX - 3, CY, z), 0.97, 0.97, 0.06, 40, 1)
for k in range(16):
    a_ = 2 * math.pi * k / 16
    L.bm_cyl(bm, (EX - 3 + 0.98 * math.cos(a_), CY + 0.98 * math.sin(a_), 3.62), 0.035, 0.035, 0.05, 6, 1)
L.obj_from_bm(bm, 'Zylinder', [green, brass])
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, -2.6), 0.08, 0.08, 2.6, 12, 0)
rod = L.obj_from_bm(bm, 'Kolbenstange', [brass]); rod.parent = beam; rod.location = (0, -3.6, 0)
rod.constraints.new('LIMIT_ROTATION').use_limit_x = True
# dorische Säulen + Gebälk (Balancier-Lager), typisch für Balanciermaschinen
bm = bmesh.new()
for yy in (BY - 1.6, BY + 1.6):
    for xx in (EX - 4.2, EX - 1.8):
        r_ = bmesh.ops.create_cone(bm, cap_ends=True, segments=32, radius1=0.26, radius2=0.21, depth=BZ - 0.9)
        for vv in r_['verts']:
            a_ = math.atan2(vv.co.y, vv.co.x); k_ = 1 + 0.06 * math.cos(a_ * 16)
            vv.co.x *= k_; vv.co.y *= k_; vv.co += Vector((xx, yy, (BZ - 0.9) / 2))
        L.bm_box(bm, (xx, yy, 0.15), (0.7, 0.7, 0.3), 1)
        L.bm_box(bm, (xx, yy, BZ - 0.85), (0.62, 0.62, 0.16), 1)
    L.bm_box(bm, (EX - 3, yy, BZ - 0.6), (3.2, 0.6, 0.4), 1)
L.bm_box(bm, (EX - 3, BY, BZ - 0.6), (0.6, 3.8, 0.4), 1)
L.obj_from_bm(bm, 'Saeulen', [green, brass])
# Fliehkraftregler (Messingkugeln) auf Säule neben dem Schwungrad
gov = bpy.data.objects.new('Regler', None); L.link(gov); gov.location = (EX + 0.4, 2.8, 4.6)
L.drv(gov, 'rotation_euler', 'frame*0.35', 2)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, -4.6), 0.12, 0.08, 4.4, 16, 0); L.bm_cyl(bm, (0, 0, 0), 0.03, 0.03, 0.9, 8, 1)
L.obj_from_bm(bm, 'Reglersaeule', [green, brass]).location = (EX + 0.4, 2.8, 4.6)
bm = bmesh.new()
for sx in (-1, 1):
    vs = L.bm_box(bm, (sx * 0.22, 0, 0.55), (0.025, 0.025, 0.62), 0)
    for vv in vs:
        vv.co -= Vector((sx * 0.22, 0, 0.55)); vv.co.rotate(L.Euler((0, sx * 0.62, 0))); vv.co += Vector((sx * 0.2, 0, 0.6))
    e = bmesh.ops.create_uvsphere(bm, u_segments=16, v_segments=12, radius=0.14)
    for vv in e['verts']: vv.co += Vector((sx * 0.4, 0, 0.32))
L.bm_cyl(bm, (0, 0, 0.3), 0.07, 0.07, 0.08, 12, 0)
gb = L.obj_from_bm(bm, 'Reglerkugeln', [brass]); gb.parent = gov
for p_ in gb.data.polygons: p_.use_smooth = True
# Ölkännchen, Putzlappen auf dem Boden
A_ = __import__('arch')
A_.clutter(12, [(EX + 6.5, 4.5, 0.3, 'bucket'), (EX + 7.2, 5.4, 0.0, 'litter'), (EX - 7, 6, 0.2, 'barrel'), (EX - 6.2, 6.6, 0.8, 'barrel')])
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
st = L.smoke_plume((EX - 3, -7.6, 3.6), length=3.0, radius=0.6, wind=(0.2, 0.3, 1), density=0.6, color=(0.8, 0.8, 0.8), name='Dampf', speed=1.2)

# ---------------------------------------------------------------- Räderwerk: übertrieben dichtes Getriebe (Dramatik)
# Jede Kette kämmt korrekt: Achsabstand r1+r2+0,14, Drehzahl umgekehrt zur Zähnezahl, Zahnphase so versetzt, dass Zahn in Lücke greift.
TOOTH = 0.184
def nteeth(r): return max(12, round(2 * math.pi * r / TOOTH))
def gear(r, pos, w=0.3, spokes=6, mat=None, axis='x', name='Rad'):
    n = nteeth(r)
    ob = spoked(r, max(0.12, r * 0.12), w, spokes if r > 0.7 else 0, name, mat or M['iron'], teeth=n, hub=min(0.3, r * 0.3))
    ob.location = pos
    if axis == 'y': ob.rotation_euler = (0, 0, math.pi / 2)
    ob['n'] = n; ob['r'] = r; ob['axis'] = axis
    return ob
def plane_angle(ob, d):
    # Richtung d (Weltvektor) als Winkel in der Drehebene des Rades (dieselbe Konvention wie die Zahnlage)
    return math.atan2(d.z, d.y) if ob['axis'] == 'x' else math.atan2(d.z, -d.x)
def spin(ob, w, ph):
    ob['w'] = w; ob['ph'] = ph
    L.drv(ob, 'rotation_euler', f'frame*{w:.6f}+{ph:.6f}', 0)
def mesh_to(g1, g2):
    d = Vector(g2.location) - Vector(g1.location)
    th = plane_angle(g1, d)
    n1, n2 = g1['n'], g2['n']
    d1 = (th - g1['ph']) % (2 * math.pi / n1)
    w2 = -g1['w'] * n1 / n2
    ph2 = th + math.pi + math.pi / n2 + d1 * n1 / n2
    spin(g2, w2, ph2)
def place(g1, r2, ang, x=None, axis=None, **kw):
    """Neues Rad r2 kämmend an g1 in Richtung ang (Grad, in der Drehebene)."""
    ax = axis or g1['axis']; dist = g1['r'] + r2 + 0.14; a = math.radians(ang)
    c = Vector(g1.location)
    if ax == 'x': pos = (c.x if x is None else x, c.y + dist * math.cos(a), c.z + dist * math.sin(a))
    else: pos = (c.x - dist * math.cos(a), c.y if x is None else x, c.z + dist * math.sin(a))
    g = gear(r2, pos, axis=ax, **kw); mesh_to(g1, g); return g
def shaft(p0, p1, r=0.09):
    bm = bmesh.new(); d = Vector(p1) - Vector(p0); L.bm_cyl(bm, (0, 0, 0), r, r, d.length, 14, 0)
    ob = L.obj_from_bm(bm, 'Welle', [M['iron']]); ob.location = p0
    ob.rotation_euler = d.to_track_quat('Z', 'Y').to_euler(); return ob
def coaxial(g, r, dx, **kw):
    """Zweites Rad auf derselben Welle (gleiche Drehzahl)."""
    c = Vector(g.location); pos = (c.x + dx, c.y, c.z) if g['axis'] == 'x' else (c.x, c.y + dx, c.z)
    h = gear(r, pos, axis=g['axis'], **kw); spin(h, g['w'], g['ph'] + 0.3)
    shaft(c, pos, min(g['r'], r) * 0.16); return h
g1['n'] = 72; g1['r'] = 2.1; g1['axis'] = 'x'; g1['w'] = 0.06; g1['ph'] = 0.0
g2['n'] = 21; g2['r'] = 0.62; g2['axis'] = 'x'; g2['w'] = -0.06 * 72 / 21; g2['ph'] = 0.07
# Kette A in der Ebene des großen Stirnrads, nach hinten (+y) und oben
a1 = place(g1, 1.15, 8, name='RadA1');  a2 = place(a1, 0.55, 40, name='RadA2')
a3 = coaxial(a2, 1.6, 0.42, name='RadA3'); a4 = place(a3, 0.7, -25, name='RadA4'); a5 = place(a4, 1.25, 20, name='RadA5')
a6 = place(a5, 0.5, 80, name='RadA6'); a7 = coaxial(a6, 1.0, 0.42, name='RadA7'); a8 = place(a7, 0.8, 120, name='RadA8')
b1 = place(g2, 0.9, 140, name='RadB1'); b2 = place(b1, 0.45, 95, name='RadB2'); b3 = coaxial(b2, 1.35, -0.42, name='RadB3')
b4 = place(b3, 0.6, 175, name='RadB4'); b5 = place(b4, 1.0, 210, name='RadB5')
# Wandgetriebe an der Rückwand (Achsen quer, y), angetrieben über eine Kegelrad-Welle – reine Kulisse, aber in sich kämmend
w0 = gear(1.4, (EX - 2.5, 7.3, 6.2), axis='y', name='WandRad0'); spin(w0, 0.045, 0.0)
w1 = place(w0, 0.6, 10, name='WandRad1'); w2 = place(w1, 1.1, -35, name='WandRad2'); w3 = place(w2, 0.45, -80, name='WandRad3')
w4 = coaxial(w3, 0.95, -0.4, name='WandRad4'); w5 = place(w4, 1.5, 200, name='WandRad5'); w6 = place(w0, 0.8, 115, name='WandRad6')
w7 = place(w6, 1.2, 160, name='WandRad7'); w8 = place(w2, 0.7, 45, name='WandRad8'); w9 = place(w8, 1.0, 95, name='WandRad9')
for g_ in (a2, a6, b2, w3, w0, w2, w5, w7):   # Achsen bis zur Wand/zum Lagerbock
    c = Vector(g_.location)
    shaft((c.x - 0.6, c.y, c.z), (c.x + 0.6, c.y, c.z), 0.08) if g_['axis'] == 'x' else shaft((c.x, c.y - 0.2, c.z), (c.x, 8.0, c.z), 0.08)
# Senkrechte Königswelle mit Riemenscheiben, Riemen laufen durch die Decke in die Spinnsäle
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.14, 0.14, 12.0, 16, 0)
for z_ in (2.2, 4.8, 7.4, 10.0):
    L.bm_cyl(bm, (0, 0, z_ - 0.25), 0.75, 0.75, 0.5, 32, 0)
    for k in range(6):
        a_ = k * math.pi / 3; L.bm_box(bm, (0.36 * math.cos(a_), 0.36 * math.sin(a_), z_), (0.7 * abs(math.cos(a_)) + 0.06, 0.7 * abs(math.sin(a_)) + 0.06, 0.06), 0)
kw = L.obj_from_bm(bm, 'Koenigswelle', [M['iron']]); kw.location = (EX + 8.5, 6.6, 0); L.drv(kw, 'rotation_euler', 'frame*0.5', 2)
for i, z_ in enumerate((2.2, 4.8, 7.4, 10.0)):   # Flachriemen schräg nach oben zur Decke
    for s_ in (-1, 1):
        bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.02, 0.42, 1.0), 0)
        bo = L.obj_from_bm(bm, f'Riemen{i}{s_}', [belt])
        top = Vector((EX + 8.5 + s_ * 2.5 - i * 0.8, 6.6 + s_ * 0.74, 12.0)); bot = Vector((EX + 8.5, 6.6 + s_ * 0.74, z_))
        bo.location = (bot + top) / 2; bo.scale = (1, 1, (top - bot).length)
        bo.rotation_euler = (top - bot).to_track_quat('Z', 'Y').to_euler()
# Dampfleitungen mit Flanschen, Ventilrädern und Manometern entlang der Wände
pipe_m = L.mat_simple('Rohr', (0.05, 0.045, 0.04), rough=0.45, metal=0.6, noise=0.5, noise_scale=6)
def pipe(p0, p1, r=0.12):
    d = Vector(p1) - Vector(p0); bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), r, r, d.length, 16, 0)
    k_ = 0.0
    while k_ < d.length:
        L.bm_cyl(bm, (0, 0, k_), r * 1.5, r * 1.5, 0.05, 16, 1); k_ += 1.6
    ob = L.obj_from_bm(bm, 'Dampfrohr', [pipe_m, brass]); ob.location = p0; ob.rotation_euler = d.to_track_quat('Z', 'Y').to_euler(); return ob
runs = [((EX - 10.8, 7.6, 2.2), (EX + 10.8, 7.6, 2.2), 0.16), ((EX - 10.8, 7.5, 3.1), (EX + 10.8, 7.5, 3.1), 0.1),
        ((EX - 10.8, -7.6, 2.6), (EX + 10.8, -7.6, 2.6), 0.14), ((EX - 3, CY, 3.7), (EX - 3, CY, 9.5), 0.14),
        ((EX - 3, CY, 9.5), (EX - 10.8, CY, 9.5), 0.14), ((EX - 10.6, -6.5, 0.0), (EX - 10.6, -6.5, 11.8), 0.2),
        ((EX - 10.6, 6.5, 0.0), (EX - 10.6, 6.5, 11.8), 0.2), ((EX + 10.6, 7.6, 2.2), (EX + 10.6, 7.6, 11.8), 0.16)]
for a_, b_, r_ in runs: pipe(a_, b_, r_)
def valve(pos, r=0.28, rot=(0, 0, 0)):
    bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), r, r, 0.04, 24, 0); L.bm_cyl(bm, (0, 0, 0), r * 0.8, r * 0.8, 0.05, 24, 0)
    for k in range(5):
        a_ = 2 * math.pi * k / 5; L.bm_box(bm, (r * 0.45 * math.cos(a_), r * 0.45 * math.sin(a_), 0.02), (r * 0.9 * abs(math.cos(a_)) + 0.03, r * 0.9 * abs(math.sin(a_)) + 0.03, 0.03), 0)
    L.bm_cyl(bm, (0, 0, -0.3), 0.04, 0.04, 0.3, 8, 1)
    ob = L.obj_from_bm(bm, 'Ventilrad', [L.mat_simple('Ventilrot', (0.35, 0.04, 0.03), rough=0.4), brass]); ob.location = pos; ob.rotation_euler = rot
def gauge(pos, rot=(math.pi / 2, 0, 0), r=0.2):
    bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), r, r, 0.08, 32, 0); L.bm_cyl(bm, (0, 0, 0.08), r * 0.85, r * 0.85, 0.005, 32, 1)
    L.bm_box(bm, (r * 0.3, 0, 0.09), (r * 0.6, 0.012, 0.004), 2)
    ob = L.obj_from_bm(bm, 'Manometer', [brass, L.mat_simple('Zifferblatt', (0.75, 0.72, 0.62), rough=0.4), M['iron']])
    ob.location = pos; ob.rotation_euler = rot
for i in range(9):
    valve((EX - 9 + i * 2.2, 7.35, 2.2 + 0.45), rot=(math.pi / 2, 0, 0))
    gauge((EX - 8 + i * 2.2, 7.7, 3.7 + 0.3 * (i % 2)), rot=(math.pi / 2, 0, math.pi))
for i in range(5): valve((EX - 3 + 0.3, CY, 4.3 + i * 1.1), r=0.2, rot=(0, math.pi / 2, 0))
# Dampflecks an Flanschen
for i, (px, py, pz) in enumerate(((EX - 6, 7.5, 2.2), (EX + 2.5, 7.4, 3.1), (EX - 3, CY + 0.2, 6.0), (EX + 6.5, 7.5, 2.2))):
    L.smoke_plume((px, py, pz), length=1.6, radius=0.3, wind=(0.3, -0.6, 1), density=0.45, color=(0.85, 0.85, 0.85), name=f'Leck{i}', speed=1.6)
# Maschinist mit Ölkanne auf der Galerie, Heizer am Feuer
P_ = __import__('people')
P_.walker((EX + 8.0, 2.5, 5.08), (EX + 8.0, -1.5, 5.08), 300, 440, hat='cap', name='Maschinist', coat=(0.05, 0.05, 0.06), hold=(1,), amp=0.5)
P_.walker((EX - 9.2, 3.0, 0), (EX - 9.2, 3.0, 0), 300, 440, hat='cap', name='Heizer', coat=(0.04, 0.035, 0.03), apron=(0.12, 0.1, 0.08), amp=0.0)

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
