# Manchester aus der Luft: Titel (c06), Kernfrage (c07), Cottonopolis (c10), Wachstum (c11), Zwei Städte (c13), Antwort (c39)
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L

sc = L.reset()
e = sc.eevee
for k, v in dict(volumetric_end=2600, volumetric_start=1.0, volumetric_samples=64, volumetric_tile_size='8').items():
    try: setattr(e, k, v)
    except Exception as ex: print(k, ex)
L.world(sky=((0.9, 0.45, 0.2), (0.05, 0.07, 0.13)), strength=1.2, zr=(-0.02, 0.32))
M = L.mats()
rr = random.Random(1842)
R0, R1, R2 = 170, 480, 950         # City | Arbeiterviertel | Villen
GROW = (800, 990)                  # Zeitfenster Wachstums-Clip

# ---------------------------------------------------------------- Boden
m, nt, out = L._mat('Gelaende'); N, Lk = nt.nodes, nt.links
g = N.new('ShaderNodeNewGeometry'); vl = N.new('ShaderNodeVectorMath'); vl.operation = 'LENGTH'; Lk.new(g.outputs['Position'], vl.inputs[0])
mr = N.new('ShaderNodeMapRange'); mr.inputs['From Min'].default_value = R1 + 20; mr.inputs['From Max'].default_value = R1 + 160; Lk.new(vl.outputs['Value'], mr.inputs[0])
nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 0.01; nz.inputs['Detail'].default_value = 8; Lk.new(g.outputs['Position'], nz.inputs['Vector'])
mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; Lk.new(mr.outputs[0], mx.inputs['Factor'])
mx.inputs['A'].default_value = (0.035, 0.03, 0.028, 1); mx.inputs['B'].default_value = (0.05, 0.08, 0.03, 1)
mx2 = N.new('ShaderNodeMix'); mx2.data_type = 'RGBA'; mx2.blend_type = 'MULTIPLY'; mx2.inputs['Factor'].default_value = 0.6
Lk.new(mx.outputs['Result'], mx2.inputs['A']); Lk.new(nz.outputs['Color'], mx2.inputs['B'])
bs = N.new('ShaderNodeBsdfPrincipled'); Lk.new(mx2.outputs['Result'], bs.inputs['Base Color']); bs.inputs['Roughness'].default_value = 0.9
Lk.new(bs.outputs[0], out.inputs['Surface'])
L.plane(1, (0, 0, 0), m, 'Gelaende', scale_xy=(5000, 5000))
water = L.mat_simple('Kanal', (0.01, 0.012, 0.012), rough=0.05)
CAN_Y = 60
L.plane(1, (0, CAN_Y, 0.05), water, 'Kanal', scale_xy=(2400, 14))
L.plane(1, (-140, -200, 0.05), water, 'Irwell', scale_xy=(18, 900)).rotation_euler = (0, 0, 0.5)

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
extra = []
for i in range(170):
    a = rr.uniform(0, 2 * math.pi); r = rr.uniform(R0 - 40, R1 + 30)
    x, y = r * math.cos(a), r * math.sin(a)
    sc_ = rr.uniform(0.55, 1.35)
    ob = L.instance(ch_src, (x, y, 0), scale=sc_)
    T = GROW[0] + 14 + max(0, (r - R0)) / (R1 - R0) * 80
    grow_driver(ob, T + 4, sc_)
    extra.append((ob, T, (x, y, 50 * sc_)))
for i, (ob, T, top) in enumerate(extra):   # übertrieben: jeder zweite Schornstein raucht
    if i % 2: continue
    pl = L.smoke_plume(top, length=top[2] * 3.5, radius=top[2] / 5, wind=(-1, 0.35, 0.05), density=0.6, name=f'FahneX{i}', speed=0.3)
    nd = pl.data.materials[0].node_tree.nodes['DICHTE']; base = nd.inputs[1].default_value
    L.drv(nd.inputs[1], 'default_value',
          f'{base:.3f}*(1 if frame<1400 else max(0,1-(frame-1400)/90.0))*(1 if (frame<{GROW[0]} or frame>{GROW[1]}) else (1 if frame>{T + 22:.0f} else 0))')
# Rauchfahnen (Auswahl)
for i, (ob, ch, T, top) in enumerate(mills):  # jede Fabrik raucht
    pl = L.smoke_plume(top, length=top[2] * 3.2, radius=top[2] / 5, wind=(-1, 0.35, 0.05), density=0.65, name=f'Fahne{i}', speed=0.3)
    nd = pl.data.materials[0].node_tree.nodes['DICHTE']
    base = nd.inputs[1].default_value
    L.drv(nd.inputs[1], 'default_value',
          f'{base:.3f}*(1 if frame<1400 else max(0,1-(frame-1400)/90.0))*(1 if (frame<{GROW[0]} or frame>{GROW[1]}) else (1 if frame>{T + 22:.0f} else 0))')
    plumes.append(pl)

# ---------------------------------------------------------------- Villen im Grünen
for i in range(170):
    a = rr.uniform(0, 2 * math.pi); r = rr.uniform(R1 + 90, R2)
    x, y = r * math.cos(a), r * math.sin(a)
    if abs(y - CAN_Y) < 30: continue
    L.instance(VILLA, (x, y, 0), rot_z=rr.uniform(0, math.pi), scale=rr.uniform(0.9, 1.3))
    for k in range(rr.randint(3, 7)):
        L.instance(TREE, (x + rr.uniform(-26, 26), y + rr.uniform(-26, 26), 0), rot_z=rr.uniform(0, 6), scale=rr.uniform(0.7, 1.4))
for i in range(500):
    a = rr.uniform(0, 2 * math.pi); r = rr.uniform(R1 + 60, R2 + 300)
    L.instance(TREE, (r * math.cos(a), r * math.sin(a), 0), rot_z=rr.uniform(0, 6), scale=rr.uniform(0.6, 1.5))

# ---------------------------------------------------------------- Licht, Smog, Sonne
L.sun((82, 0, 90), energy=3.5, color=(1.0, 0.55, 0.28), angle=3)
L.sun((35, 0, -120), energy=0.8, color=(0.5, 0.62, 0.95), angle=30, name='Himmel')
bpy.ops.mesh.primitive_uv_sphere_add(radius=120, location=(3200, -200, 400)); sd = bpy.context.object; sd.name = 'Sonnenscheibe'
sd.data.materials.append(L.mat_emit('SonneM', (1.0, 0.5, 0.22), 9))
smog = L.fog_box((0, 0, 45), (9000, 9000, 90), density=0.0017, color=(0.55, 0.5, 0.47), name='Smog')
haze = L.fog_box((0, 0, 200), (9000, 9000, 220), density=0.00012, color=(0.62, 0.6, 0.6), name='Dunst')
for ob_ in (smog, haze):
    nd = [n for n in ob_.data.materials[0].node_tree.nodes if n.type == 'PRINCIPLED_VOLUME'][0]
    base = nd.inputs['Density'].default_value
    L.drv(nd.inputs['Density'], 'default_value', f'{base}*(1 if frame<1400 else max(0.25,1-(frame-1400)/110.0))')

# ---------------------------------------------------------------- Kameras
cams = {}
c = L.camera(lens=22, name='c06', clip=(0.5, 8000)); cams['c06'] = c
L.cam_path(c, [(1, (-300, -22, 24), (-150, -22, 6)), (60, (-292, -26, 60), (-120, -24, 12)),
               (150, (-270, -34, 150), (400, -20, 70)), (210, (-262, -34, 152), (400, -18, 72))], sway=0.006)
c = L.camera(lens=24, name='c07', clip=(0.5, 8000)); cams['c07'] = c
L.cam_path(c, [(300, (-262, -34, 152), (400, -18, 72)), (380, (-200, -30, 160), (450, -10, 80)), (440, (-190, -30, 161), (450, -8, 81))], sway=0.006)
c = L.camera(lens=20, name='c10', clip=(0.5, 8000)); cams['c10'] = c
L.cam_path(c, [(500, (-420, CAN_Y + 2, 26), (-200, CAN_Y + 6, 30)), (620, (-300, CAN_Y - 2, 34), (-80, CAN_Y + 8, 32)),
               (680, (-296, CAN_Y - 2, 34.5), (-80, CAN_Y + 9, 33))], sway=0.01)
c = L.camera(lens=26, name='c11', clip=(0.5, 8000)); cams['c11'] = c
L.cam_path(c, [(800, (-560, -620, 420), (0, 0, 0)), (930, (-470, -680, 430), (0, 0, 0)), (990, (-466, -682, 430), (0, 0, 0))], sway=0.004)
c = L.camera(lens=28, name='c13', clip=(0.5, 8000)); cams['c13'] = c
L.cam_path(c, [(1100, (-80, -1180, 230), (0, -80, 20)), (1180, (-40, -1080, 290), (0, -60, 10)), (1240, (-39, -1078, 291), (0, -60, 10))], sway=0.003)
c = L.camera(lens=24, name='c39', clip=(0.5, 8000)); cams['c39'] = c
L.cam_path(c, [(1400, (-262, -34, 152), (400, -18, 72)), (1500, (-200, -30, 165), (450, -10, 82)), (1560, (-196, -30, 166), (450, -9, 83))], sway=0.006)

CLIPS = {'c06': (1, 150, 210), 'c07': (300, 380, 440), 'c10': (500, 620, 680), 'c11': (800, 930, 990), 'c13': (1100, 1180, 1240), 'c39': (1400, 1500, 1560)}
L.run_clips(CLIPS, cams)
