# Manchester aus der Luft: Titel (c06), Kernfrage (c07), Cottonopolis (c10), Wachstum (c11), Zwei Städte (c13), Antwort (c39)
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L
import land as LD
from mathutils import Euler, noise

sc = L.reset()
e = sc.eevee
for k, v in dict(volumetric_end=9000, volumetric_start=1.0, volumetric_sample_distribution=0.9, volumetric_samples=int(os.environ.get('VS', '192')), volumetric_tile_size=os.environ.get('VT', '4')).items():
    try: setattr(e, k, v)
    except Exception as ex: print(k, ex)
SUN_ROT = (82, 0, 90)
SUN_DIR = Euler(tuple(math.radians(a) for a in SUN_ROT)).to_matrix() @ Vector((0, 0, 1))
LD.sky(SUN_DIR, zenith=(0.018, 0.022, 0.045), horizon=(0.85, 0.38, 0.14), sun_col=(1.0, 0.5, 0.2), cloud_dark=(0.03, 0.029, 0.038),
       cloud_lit=(1.0, 0.42, 0.15), cover=0.4, strength=1.2, cloud_scale=0.85)
M = L.mats()
rr = random.Random(1842)
R0, R1, R2 = 170, 480, 950         # City | Arbeiterviertel | Villen
GROW = (800, 990)                  # Zeitfenster Wachstums-Clip
SMOKE = (0.075, 0.068, 0.06)        # Kohlenrauch: braungrau, damit die Sonnenseite gegen den dunklen Boden lesbar wird

# ---------------------------------------------------------------- Boden: flache Stadt, ringsum Hügelland mit Feldern, Wäldern, Fluss, Mooren
CAN_Y = 60
RP0 = Vector((-140, -200, 0)); RD = Vector((-math.sin(0.5), math.cos(0.5), 0)); RN = Vector((RD.y, -RD.x, 0))

def river_v(u):          # Mäander: in der Stadt eingefasst, draußen weit schwingend
    a = 25 + 115 * min(1.0, max(0.0, (abs(u) - 500) / 900))
    return a * math.sin(u / 260.0) + 0.4 * a * math.sin(u / 97.0 + 1.3)

def river_dist(x, y):
    d = Vector((x, y, 0)) - RP0
    u, v = d.dot(RD), d.dot(RN)
    return abs(v - river_v(u)), u

def hfun(x, y):
    r = math.hypot(x, y)
    if r < 1080: return 0.0
    t = min(1.0, (r - 1080) / 1700.0); t = t * t * (3 - 2 * t)
    h = t * (28 + 60 * (LD.fbm(x / 900.0, y / 900.0, 5) + 0.5))
    ang = math.atan2(y, x)                                      # Pennines im Osten und Norden: hohe Moorrücken
    t2 = min(1.0, max(0.0, (r - 2400) / 2600.0)); t2 = t2 * t2 * (3 - 2 * t2)
    h += t2 * (0.55 + 0.45 * math.cos(ang - 0.6)) * (230 + 160 * LD.fbm(x / 1600.0, y / 1600.0, 6, 7.0))
    dr, _ = river_dist(x, y)                                     # Flusstal ausschneiden
    h -= min(h * 0.85, 24 * max(0.0, 1 - dr / 260.0) ** 1.5)
    return max(h, 0.0)

def wfun(x, y, z):       # Baumdichte für die gestreuten Einzelbäume (nur im näheren Umland)
    r = math.hypot(x, y)
    if r < 1000: return 0.0
    near = 1.0 - min(1.0, max(0.0, (r - 2300) / 700.0))
    return near * cfun(x, y, z) + near * 0.05

def cfun(x, y, z):       # Waldflächen (Farbe überall, auch in der Ferne)
    r = math.hypot(x, y)
    if r < 1000: return 0.0
    p = (LD.fbm(x / 650.0, y / 650.0, 4, 3.0) + 0.06) * 2.6
    p *= min(1.0, (r - 1000) / 300.0)
    if z > 190: p *= 0.25                                         # Höhen: Heide statt Wald
    dr, _ = river_dist(x, y)
    if dr < 90: p += 0.6 * (1 - dr / 90.0)                        # Ufergehölz
    return p

land_m = LD.mat_land('Gelaende', r_city=R1, r_green=R1 + 120, moor_h=170, field=140)
gel = LD.terrain(9000, 300, hfun, wfun, land_m, cfun=cfun)
trees_c = LD.tree_kinds('LBaum')
LD.forest(gel, trees_c, density=0.0042, scale=(0.75, 1.4), seed=7)
water = L.mat_simple('Kanal', (0.01, 0.012, 0.012), rough=0.05)
L.plane(1, (0, CAN_Y, 0.05), water, 'Kanal', scale_xy=(2160, 14))
rpath = []
for k in range(-160, 161):
    u = k * 25.0
    p_ = RP0 + RD * u + RN * river_v(u)
    rpath.append((p_.x, p_.y))
river_m = L.mat_simple('Irwell', (0.03, 0.035, 0.04), rough=0.04, metal=0.2)
LD.river(rpath, 34, hfun, river_m, name='Irwell', lift=0.7)

# ---------------------------------------------------------------- Bausteine
fac_house = L.mat_facade('FassadeHaus', wall=(0.26, 0.1, 0.06), win_w=2.3, floor_h=3.1, lit_str=2.0, soot=0.8, bias=-0.7)
fac_mill = L.mat_facade('FassadeMuehle', wall=(0.28, 0.11, 0.065), win_w=2.4, floor_h=3.7, lit_str=5.0, soot=0.75, bias=0.1)
fac_ware = L.mat_facade('FassadeLager', wall=(0.3, 0.2, 0.14), win_w=3.0, floor_h=4.0, lit_str=2.0, soot=0.5, lit=(1.0, 0.7, 0.4), bias=-0.6)
fac_villa = L.mat_facade('FassadeVilla', wall=(0.55, 0.5, 0.42), win_w=3.2, floor_h=3.6, lit_str=1.5, soot=0.2, lit=(1.0, 0.75, 0.45))
slate = M['slate']; stone = M['stone']; leaf = L.mat_foliage('Laub'); leaf2 = L.mat_foliage('Laub2', c=(0.08, 0.1, 0.03))
bark = L.mat_simple('Rinde', (0.05, 0.04, 0.03))

def make_row(name, length, floors):
    bm = bmesh.new(); h = floors * 3.1
    L.bm_box(bm, (0, 0, h / 2), (length, 8, h), 0)
    L.bm_prism_roof(bm, (0, 0, h), length, 8, 2.4, over=0.2, mi=1)
    for i in range(int(length / 4.6)):
        L.bm_box(bm, (-length / 2 + 2.3 + i * 4.6, 0, h + 2.4), (0.6, 1.0, 1.6), 0)
    return L.obj_from_bm(bm, name, [fac_house, slate])
ROWS = [make_row('ZeileA', 48, 2), make_row('ZeileB', 48, 3), make_row('ZeileC', 40, 2)]
for r_ in ROWS: r_.location = (0, 0, -500)

def make_mill(name, l, d, floors):
    bm = bmesh.new(); h = floors * 3.7
    L.bm_box(bm, (0, 0, h / 2), (l, d, h), 0)
    L.bm_box(bm, (0, 0, h + 0.5), (l + 0.6, d + 0.6, 1.0), 1)
    L.bm_box(bm, (l / 2 - 4, d / 2 + 3, h / 2 + 3), (7, 7, h + 6), 0)        # Treppenturm
    return L.obj_from_bm(bm, name, [fac_mill, stone])
MILLS = [make_mill('MuehleA', 96, 20, 6), make_mill('MuehleB', 72, 18, 5), make_mill('MuehleC', 110, 22, 7)]
for m_ in MILLS: m_.location = (0, 0, -500)
bm = bmesh.new(); L.bm_box(bm, (0, 0, 9), (40, 28, 18), 0); L.bm_box(bm, (0, 0, 18.4), (40.6, 28.6, 0.8), 1)
WARE = L.obj_from_bm(bm, 'Lager', [fac_ware, stone]); WARE.location = (0, 0, -500)
bm = bmesh.new(); L.bm_box(bm, (0, 0, 4.5), (14, 11, 9), 0)
v = [bm.verts.new(p) for p in [(-7.4, -5.9, 9), (7.4, -5.9, 9), (7.4, 5.9, 9), (-7.4, 5.9, 9), (0, 0, 13)]]
for f in ((0, 1, 4), (1, 2, 4), (2, 3, 4), (3, 0, 4)): ff = bm.faces.new([v[i] for i in f]); ff.material_index = 1
VILLA = L.obj_from_bm(bm, 'Villa', [fac_villa, slate]); VILLA.location = (0, 0, -500)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.4, 0.3, 5, 8, 1)
sp = bmesh.ops.create_icosphere(bm, subdivisions=2, radius=4.5)
for vv in sp['verts']: vv.co = Vector((vv.co.x * (1 + 0.15 * math.sin(vv.co.z * 2)), vv.co.y, vv.co.z * 0.85 + 7.5))
TREE = L.obj_from_bm(bm, 'Baum', [leaf, bark]); TREE.location = (0, 0, -500)
for p in TREE.data.polygons: p.use_smooth = True

def grow_driver(ob, T, base_scale=1.0):
    ob.scale = (base_scale, base_scale, base_scale)
    L.drv(ob, 'scale', f'{base_scale}*(1 if (frame<{GROW[0]} or frame>{GROW[1]}) else min(1,max(0.001,(frame-{T:.0f})/16.0)))', 2)

# ---------------------------------------------------------------- City (Lagerhäuser, Börse, Kirche)
for gx in range(-160, 161, 46):
    for gy in range(-160, 161, 38):
        if math.hypot(gx, gy) > R0 or rr.random() < 0.18: continue
        ob = L.instance(WARE, (gx + rr.uniform(-3, 3), gy + rr.uniform(-3, 3), 0), rot_z=0.0, scale=rr.uniform(0.8, 1.15))
        grow_driver(ob, GROW[0] + 6 + math.hypot(gx, gy) / R0 * 12, ob.scale[0])
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 4, 4, 40, 16, 0); L.bm_cyl(bm, (0, 0, 40), 4, 0.2, 30, 16, 1)
L.bm_box(bm, (0, -14, 9), (14, 26, 18), 0); L.bm_prism_roof(bm, (0, -14, 18), 14, 26, 7, mi=1, axis='y')
church = L.obj_from_bm(bm, 'Kirche', [stone, slate]); church.location = (30, -40, 0)

# ---------------------------------------------------------------- Arbeiterviertel + Spinnereien
rows = []
for gx in range(-R1, R1 + 1, 56):
    for gy in range(-R1, R1 + 1, 15):
        r = math.hypot(gx, gy)
        if r < R0 + 10 or r > R1: continue
        if abs(gy - CAN_Y) < 38: continue
        if rr.random() < 0.07: continue
        src = rr.choice(ROWS)
        sect = int((math.atan2(gy, gx) + math.pi) / (math.pi / 3)); ang = [0.0, 0.35, -0.25, 0.6, 0.15, -0.45][sect % 6]
        px = gx * math.cos(ang) - gy * math.sin(ang); py = gx * math.sin(ang) + gy * math.cos(ang)
        if abs(py - CAN_Y) < 38 or math.hypot(px, py) < R0 + 10: continue
        ob = L.instance(src, (px + rr.uniform(-2, 2), py, 0), rot_z=ang)
        T = GROW[0] + 18 + (r - R0) / (R1 - R0) * 92 + rr.uniform(-6, 6)
        grow_driver(ob, T); rows.append(ob)
plumes = []
mills = []
spots = [(x, CAN_Y + s * 26) for x in range(-430, 431, 105) for s in (-1, 1)] + [(rr.uniform(-R1, R1), rr.uniform(-R1, R1)) for _ in range(30)]
for (x, y) in spots:
    r = math.hypot(x, y)
    if r < R0 + 20 or r > R1 + 20: continue
    src = rr.choice(MILLS)
    ob = L.instance(src, (x, y, 0), rot_z=0.0 if abs(y - CAN_Y) < 40 else rr.choice([0, math.pi / 2]))
    T = GROW[0] + 14 + (r - R0) / (R1 - R0) * 80
    grow_driver(ob, T)
    h = rr.uniform(48, 78)
    ch, top = L.chimney_stack(x + rr.uniform(-30, 30), y + (16 if y >= CAN_Y else -16), h, r0=h / 26, r1=h / 44)
    grow_driver(ch, T + 4)
    mills.append((ob, ch, T, top))
ch_src, _ = L.chimney_stack(0, 0, 50, r0=1.9, r1=1.1); ch_src.location = (0, 0, -900)
def kohle(pl):
    """Kohlenrauch gegen die tieforange Sonne: kühles Dunkelgrau (sonst wirkt er wie Sand) und große, weiche Ballen statt Fasern."""
    for n in pl.data.materials[0].node_tree.nodes:
        if n.bl_idname == 'ShaderNodeMix':
            n.inputs['A'].default_value = SOOT_A; n.inputs['B'].default_value = SOOT_B
        elif n.bl_idname == 'ShaderNodeTexNoise':
            n.inputs['Detail'].default_value = 3.0; n.inputs['Roughness'].default_value = 0.5; n.inputs['Scale'].default_value = 1.15
            n.inputs['Distortion'].default_value = 0.25
SOOT_A = (0.018, 0.024, 0.034, 1); SOOT_B = (0.05, 0.068, 0.095, 1)
extra = []
for i in range(170):
    a = rr.uniform(0, 2 * math.pi); r = rr.uniform(R0 - 40, R1 + 30)
    x, y = r * math.cos(a), r * math.sin(a)
    sc_ = rr.uniform(0.55, 1.35)
    ob = L.instance(ch_src, (x, y, 0), scale=sc_)
    T = GROW[0] + 14 + max(0, (r - R0)) / (R1 - R0) * 80
    grow_driver(ob, T + 4, sc_)
    extra.append((ob, T, (x, y, 50 * sc_)))
for i, (ob, T, top) in enumerate(extra):   # übertrieben: fast jeder Schornstein raucht
    if i % 4 == 3: continue
    pl = L.smoke_plume(top, length=top[2] * 3.5, radius=top[2] / 4, wind=(-1, 0.35, 0.75), density=0.9, color=SMOKE, name=f'FahneX{i}', speed=0.3); kohle(pl)
    nd = pl.data.materials[0].node_tree.nodes['DICHTE']; base = nd.inputs[1].default_value
    L.drv(nd.inputs[1], 'default_value',
          f'{base:.3f}*(1 if frame<1400 else max(0.05,1-(frame-1400)/90.0))*(1 if (frame<{GROW[0]} or frame>{GROW[1]}) else (1 if frame>{T + 22:.0f} else 0))')
# Rauchfahnen (Auswahl)
for i, (ob, ch, T, top) in enumerate(mills):  # jede Fabrik raucht
    pl = L.smoke_plume(top, length=top[2] * 3.4, radius=top[2] / 4, wind=(-1, 0.35, 0.75), density=1.0, color=SMOKE, name=f'Fahne{i}', speed=0.3); kohle(pl)
    nd = pl.data.materials[0].node_tree.nodes['DICHTE']
    base = nd.inputs[1].default_value
    L.drv(nd.inputs[1], 'default_value',
          f'{base:.3f}*(1 if frame<1400 else max(0.05,1-(frame-1400)/90.0))*(1 if (frame<{GROW[0]} or frame>{GROW[1]}) else (1 if frame>{T + 22:.0f} else 0))')
    plumes.append(pl)

# ---------------------------------------------------------------- Villen im Grünen
for i in range(170):
    a = rr.uniform(0, 2 * math.pi); r = rr.uniform(R1 + 90, R2)
    x, y = r * math.cos(a), r * math.sin(a)
    if abs(y - CAN_Y) < 30: continue
    L.instance(VILLA, (x, y, 0), rot_z=rr.uniform(0, math.pi), scale=rr.uniform(0.9, 1.3))
    for k in range(rr.randint(3, 7)):
        L.instance(TREE, (x + rr.uniform(-26, 26), y + rr.uniform(-26, 26), 0), rot_z=rr.uniform(0, 6), scale=rr.uniform(0.7, 1.4))
for i in range(350):
    a = rr.uniform(0, 2 * math.pi); r = rr.uniform(R1 + 60, R2 + 120)
    x, y = r * math.cos(a), r * math.sin(a)
    L.instance(TREE, (x, y, hfun(x, y) - 0.5), rot_z=rr.uniform(0, 6), scale=rr.uniform(0.6, 1.5))

# ---------------------------------------------------------------- Licht, Smog, Sonne
L.sun(SUN_ROT, energy=4.2, color=(1.0, 0.52, 0.24), angle=2)
HIM = L.sun((35, 0, -120), energy=0.8, color=(0.5, 0.62, 0.95), angle=30, name='Himmel')
HIM = HIM or bpy.data.objects['Himmel']
L.drv(HIM.data, 'energy', '3.4 if 800<=frame<=1240 else 0.8')   # Blick von oben: kühles Himmelslicht modelliert den Rauch
bpy.ops.mesh.primitive_uv_sphere_add(radius=55, location=tuple(SUN_DIR * 7000)); sd = bpy.context.object; sd.name = 'Sonnenscheibe'
sd.data.materials.append(L.mat_emit('SonneM', (1.0, 0.62, 0.3), 7))
sd.visible_shadow = False
# Luft: EEVEE löscht überlappende Volumenkörper gegenseitig aus (FAST-Schnitt) -> Dunst als lückenlose,
# NICHT überlappende Kacheln: bodennaher Stadtsmog unter den Fahnen (z<20) und ein Dunstring um das Fahnenfeld.
HOLE = 1400
haze_m = LD.mat_air('LuftM', city_r=(0, 1), city_dens=0.0, city_z=(8, 76), haze_dens=0.00007, haze_z=(100, 700))
smog_m = LD.mat_air('SmogM', city_r=(R1 - 100, 900), city_dens=0.004, city_z=(2, 20), haze_dens=0.0, haze_z=(100, 700))
airs = []
OUT = 6000   # Kacheln enden diesseits volumetric_end/clip_end: offene Hüllen zerstören sonst alle Volumen dahinter
for cx, cy, sx, sy in ((0, (HOLE + OUT) / 2, 2 * OUT, OUT - HOLE), (0, -(HOLE + OUT) / 2, 2 * OUT, OUT - HOLE),
                       ((HOLE + OUT) / 2, 0, OUT - HOLE, 2 * HOLE), (-(HOLE + OUT) / 2, 0, OUT - HOLE, 2 * HOLE)):
    a_ = L.fog_box((cx, cy, 400), (sx, sy, 800), density=0.0, name='Luft'); a_.data.materials[0] = haze_m; airs.append(a_)
a_ = L.fog_box((0, 0, 10), (2 * HOLE, 2 * HOLE, 20), density=0.0, name='Smog'); a_.data.materials[0] = smog_m; airs.append(a_)
for m_ in (haze_m, smog_m):
    nd = m_.node_tree.nodes['NEBELDICHTE']
    L.drv(nd.inputs[1], 'default_value', f'(1 if frame<1400 else max(0.25,1-(frame-1400)/110.0))')

# ---------------------------------------------------------------- Kameras
cams = {}
c = L.camera(lens=22, name='c06', clip=(0.5, 14000)); cams['c06'] = c
L.cam_path(c, [(1, (-300, -22, 24), (-150, -22, 6)), (60, (-292, -26, 60), (-120, -24, 12)),
               (150, (-270, -34, 150), (400, -20, 70)), (210, (-262, -34, 152), (400, -18, 72))], sway=0.006)
c = L.camera(lens=24, name='c07', clip=(0.5, 14000)); cams['c07'] = c
L.cam_path(c, [(300, (-262, -34, 152), (400, -18, 72)), (380, (-200, -30, 160), (450, -10, 80)), (440, (-190, -30, 161), (450, -8, 81))], sway=0.006)
c = L.camera(lens=20, name='c10', clip=(0.5, 14000)); cams['c10'] = c
L.cam_path(c, [(500, (-420, CAN_Y + 2, 26), (-200, CAN_Y + 6, 30)), (620, (-300, CAN_Y - 2, 34), (-80, CAN_Y + 8, 32)),
               (680, (-296, CAN_Y - 2, 34.5), (-80, CAN_Y + 9, 33))], sway=0.01)
c = L.camera(lens=26, name='c11', clip=(0.5, 14000)); cams['c11'] = c
L.cam_path(c, [(800, (-560, -620, 420), (0, 0, 0)), (930, (-470, -680, 430), (0, 0, 0)), (990, (-466, -682, 430), (0, 0, 0))], sway=0.004)
c = L.camera(lens=28, name='c13', clip=(0.5, 14000)); cams['c13'] = c
L.cam_path(c, [(1100, (-80, -1180, 230), (0, -80, 20)), (1180, (-40, -1080, 290), (0, -60, 10)), (1240, (-39, -1078, 291), (0, -60, 10))], sway=0.003)
c = L.camera(lens=24, name='c39', clip=(0.5, 14000)); cams['c39'] = c
L.cam_path(c, [(1400, (-262, -34, 152), (400, -18, 72)), (1500, (-200, -30, 165), (450, -10, 82)), (1560, (-196, -30, 166), (450, -9, 83))], sway=0.006)

CLIPS = {'c06': (1, 150, 210), 'c07': (300, 380, 440), 'c10': (500, 620, 680), 'c11': (800, 930, 990), 'c13': (1100, 1180, 1240), 'c39': (1400, 1500, 1560)}
L.drop_volumes_at_cameras(CLIPS, cams, margin=35)
L.run_clips(CLIPS, cams)
