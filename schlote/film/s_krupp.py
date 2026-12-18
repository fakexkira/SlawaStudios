# Krupp-Gussstahlfabrik Essen, um 1870 – c29 Bessemer-Birne kippt (Feuer, Funken, Gussstrahl)
#                                        c32 glühende Stahlsäulen wachsen: Belegschaft 1855–1914
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L
L.NOISE_MONO = True

T = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
sc = L.reset()
L.world(sky=((0.55, 0.42, 0.3), (0.12, 0.13, 0.15)), strength=0.6, zr=(-0.1, 0.5))
M = L.mats()
rr = random.Random(1811)
PI = math.pi

# ---------------------------------------------------------------- Halle
HX, HY, HH = 22, 26, 17
soot_floor = L.mat_simple('Hallenboden', (0.035, 0.03, 0.027), rough=0.55, noise=0.95, noise_scale=0.8)
iron_plate = L.mat_simple('Gussplatte', (0.05, 0.045, 0.04), rough=0.35, metal=0.8, noise=0.8, noise_scale=3)
brick = L.mat_brick('Hallenziegel', c1=(0.3, 0.12, 0.07), c2=(0.2, 0.08, 0.05), soot=1.0, soot_h=(4, 17))
girder = L.mat_simple('Traeger', (0.035, 0.033, 0.03), rough=0.5, metal=0.85, noise=0.5)
try:   # gescannte Oberflächen (Poly Haven, CC0)
    soot_floor = L.mat_ph('brown_mud_02', 1.6, tint=(0.11, 0.1, 0.09), rough_mul=0.8, grime=0.7, name='Hallenboden_PH')
    iron_plate = L.mat_ph('metal_plate', 1.0, tint=(0.25, 0.23, 0.21), grime=0.6, name='Gussplatte_PH')
    brick = L.mat_ph('brick_wall_02', 2.0, tint=(0.5, 0.38, 0.32), grime=0.6, soot=(3.0, 15.0), name='Hallenziegel_PH')
    girder = L.mat_ph('rusty_metal_04', 2.0, tint=(0.16, 0.14, 0.13), grime=0.5, name='Traeger_PH')
except Exception as e:
    print('PH Krupp', e)
L.plane(1, (0, 0, 0), soot_floor, 'Boden', scale_xy=(2 * HX, 2 * HY))
bm = bmesh.new()
for i in range(40):
    L.bm_box(bm, (rr.uniform(-HX, HX), rr.uniform(-HY, HY), 0.01), (rr.uniform(1, 3), rr.uniform(1, 3), 0.02), 0, rot_z=rr.uniform(0, 1))
L.obj_from_bm(bm, 'Platten', [iron_plate])
# Wände mit hohen Bogenfenstern (Öffnungen)
bm = bmesh.new(); TW = 0.8
for sx in (-1, 1):
    x = sx * (HX + TW / 2)
    y = -HY
    while y < HY:
        L.bm_box(bm, (x, y + 1.2, HH / 2), (TW, 2.4, HH), 0)              # Pfeiler
        L.bm_box(bm, (x, y + 3.6, 2.0), (TW, 2.4, 4.0), 0)                # Brüstung
        L.bm_box(bm, (x, y + 3.6, HH - 2.5), (TW, 2.4, 5.0), 0)           # Sturz
        y += 4.8
L.bm_box(bm, (0, HY + TW / 2, HH / 2), (2 * HX + 2 * TW, TW, HH), 0)
L.bm_box(bm, (0, -HY - TW / 2, HH - 3), (2 * HX + 2 * TW, TW, 6), 0)
for sx in (-1, 1): L.bm_box(bm, (sx * (HX - 6), -HY - TW / 2, (HH - 6) / 2), (12, TW, HH - 6), 0)
L.obj_from_bm(bm, 'Waende', [brick])
# Dach: Satteldach mit Oberlicht-Streifen (Lücken) – Sonnenstrahlen fallen in den Staub
bm = bmesh.new()
for i in range(-5, 6):
    y = i * 4.8
    L.bm_box(bm, (0, y, HH + 0.3), (2 * HX + 2, 3.2, 0.25), 0)
    for sx in (-1, 1):                                          # Fachwerkbinder
        L.bm_box(bm, (sx * HX / 2, y + 2.4, HH - 0.6), (HX, 0.25, 0.35), 1)
        for k in range(6):
            L.bm_box(bm, (sx * (2 + k * 3.4), y + 2.4, HH - 1.5), (0.15, 0.15, 1.8), 1)
    L.bm_box(bm, (0, y + 2.4, HH - 2.4), (2 * HX, 0.3, 0.3), 1)
L.obj_from_bm(bm, 'Dach', [M['slate'], girder])
# Kranbahn + Laufkran
bm = bmesh.new()
for sx in (-1, 1):
    L.bm_box(bm, (sx * 12, 0, 11.5), (0.6, 2 * HY, 0.9), 0)
    for y in range(-HY + 2, HY, 6): L.bm_box(bm, (sx * 12, y, 5.6), (0.5, 0.5, 11.2), 0)
L.obj_from_bm(bm, 'Kranbahn', [girder])
bm = bmesh.new(); L.bm_box(bm, (0, 0, 12.3), (25, 1.4, 1.1), 0); L.bm_box(bm, (2, 0, 11.4), (2.2, 1.8, 1.2), 0)
L.bm_cyl(bm, (2, 0, 6.0), 0.03, 0.03, 5.4, 6, 0); L.bm_box(bm, (2, 0, 5.9), (0.6, 0.3, 0.25), 0)
crane = L.obj_from_bm(bm, 'Laufkran', [girder])
crane.location = (0, 18, 0); crane.keyframe_insert('location', frame=1); crane.location = (0, 6, 0); crane.keyframe_insert('location', frame=520)

# ---------------------------------------------------------------- Bessemer-Birne
CV = Vector((0, 9, 4.0))
molten = L.mat_molten('Stahlglut', scale=2.5, strength=26, speed=1.2)
molten2 = L.mat_molten('Stahlglut2', scale=6, strength=12, speed=0.8)
shell = L.mat_simple('Birnenmantel', (0.04, 0.035, 0.03), rough=0.6, metal=0.7, noise=0.9, noise_scale=4)
try: shell = L.mat_ph('rusty_metal_02', 1.5, tint=(0.16, 0.14, 0.13), grime=0.5, name='Birnenmantel_PH')
except Exception as e: print('PH Birne', e)
pivot = bpy.data.objects.new('Birne_Achse', None); pivot.location = CV; L.link(pivot)
bm = bmesh.new()
sp = bmesh.ops.create_uvsphere(bm, u_segments=32, v_segments=20, radius=1.0)
for v in sp['verts']:
    z = v.co.z
    k = 1.0 if z < 0.35 else 1.0 - (z - 0.35) * 0.75
    v.co = Vector((v.co.x * 2.0 * k, v.co.y * 2.0 * k, z * 2.6 - 0.2))
L.bm_cyl(bm, (0, 0, 2.15), 1.05, 0.75, 0.75, 32, 0, caps=False)
for z in (-1.4, -0.2, 1.0): L.bm_cyl(bm, (0, 0, z), 2.08 if z < 0.5 else 1.85, 2.08 if z < 0.5 else 1.85, 0.25, 32, 1)
L.bm_cyl(bm, (0, 0, -0.4), 0.45, 0.45, 0.6, 16, 1)
body = L.obj_from_bm(bm, 'Birne', [shell, girder]); body.parent = pivot
for p in body.data.polygons: p.use_smooth = True
# Achszapfen in x-Richtung + Böcke
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, -2.9), 0.35, 0.35, 5.8, 16, 0); tr = L.obj_from_bm(bm, 'Zapfen', [girder]); tr.rotation_euler = (0, PI / 2, 0); tr.location = CV
bm = bmesh.new()
for sx in (-1, 1):
    L.bm_box(bm, (CV.x + sx * 2.8, CV.y, CV.z / 2), (0.9, 1.6, CV.z), 0); L.bm_box(bm, (CV.x + sx * 2.8, CV.y, CV.z), (1.1, 1.0, 0.5), 0)
L.obj_from_bm(bm, 'Boecke', [brick])
# Glühender Rand der Mündung
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 2.86), 0.78, 0.74, 0.08, 32, 0); ring = L.obj_from_bm(bm, 'Muendung', [molten]); ring.parent = pivot
# Flamme aus der Mündung (Blasphase), Volumen-Rauch darüber
def fire_mat(name, density=2.0, strength=30.0, scale=2.2, speed=2.5):
    m = L.mat_smoke(name, density=density, color=(0.2, 0.1, 0.05), scale=scale, speed=speed)
    nt = m.node_tree; N = nt.nodes; pv = [n for n in N if n.type == 'PRINCIPLED_VOLUME'][0]; d = N['DICHTE']
    mul = N.new('ShaderNodeMath'); mul.operation = 'MULTIPLY'; mul.inputs[1].default_value = strength
    nt.links.new(d.outputs[0], mul.inputs[0]); nt.links.new(mul.outputs[0], pv.inputs['Emission Strength'])
    pv.inputs['Emission Color'].default_value = (1.0, 0.42, 0.1, 1)
    return m
bpy.ops.mesh.primitive_uv_sphere_add(segments=20, ring_count=12, radius=1.0, location=(0, 0, 0))
flame = bpy.context.object; flame.name = 'Flamme'; flame.data.materials.append(fire_mat('Feuer', density=1.6, strength=14))
flame.parent = pivot; flame.location = (0, 0, 5.4); flame.scale = (1.4, 1.4, 3.0)
bm = bmesh.new()
for i in range(3):
    L.bm_cyl(bm, (rr.uniform(-0.1, 0.1), rr.uniform(-0.1, 0.1), 2.9), 0.6 - i * 0.12, 0.2, 1.6 + i * 0.7, 16, 0, caps=False)
core = L.obj_from_bm(bm, 'Flammenkern', [L.mat_molten('Kernglut', scale=1.4, strength=22, speed=3.0)]); core.parent = flame
core.matrix_parent_inverse = flame.matrix_world.inverted()
L.drv(flame, 'scale', '3.0+0.35*sin(frame*1.7)*sin(frame*0.61)', 2)
for f, s_ in ((1, 1.4), (60, 1.6), (78, 0.8), (100, 0.01)):
    flame.scale = (s_, s_, 3.0); flame.keyframe_insert('scale', frame=f, index=0); flame.keyframe_insert('scale', frame=f, index=1)
fl_light = L.point(CV + Vector((0, 0, 4.5)), energy=15000, color=(1.0, 0.55, 0.18), size=1.5, shadow=True, name='Flammenlicht')
L.drv(fl_light.data, 'energy', '15000*(1+0.2*sin(frame*1.1)*sin(frame*2.9))*(frame<100)+4000*(frame>=100)*(frame<240)')
plume = L.smoke_plume(CV + Vector((0, 0, 7)), length=14, radius=3.5, wind=(0.2, 0.3, 1), density=0.7, color=(0.12, 0.08, 0.06), name='Birnenrauch', speed=0.9)
# Kippen: 70 -> 130 auf ~108°, Mündung zur Pfanne (+x)
for f, a in ((1, 0), (70, 0), (95, 50), (130, 108), (520, 108)):
    pivot.rotation_euler = (0, math.radians(a), 0); pivot.keyframe_insert('rotation_euler', frame=f)
# Gießpfanne + Gussstrahl
LX = 4.1
bm = bmesh.new(); L.bm_cyl(bm, (LX, CV.y, 0), 1.2, 1.45, 2.1, 32, 0, caps=False); L.bm_cyl(bm, (LX, CV.y, 0), 1.2, 1.2, 0.1, 32, 0)
L.bm_cyl(bm, (LX, CV.y, 2.05), 1.55, 1.55, 0.18, 32, 1)
lad = L.obj_from_bm(bm, 'Pfanne', [shell, girder])
for p in lad.data.polygons: p.use_smooth = True
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 1.38, 1.38, 0.05, 32, 0); surf = L.obj_from_bm(bm, 'Pfannenglut', [molten2]); surf.location = (LX, CV.y, 0.3)
for f, z in ((1, 0.3), (118, 0.3), (230, 1.85)): surf.location.z = z; surf.keyframe_insert('location', frame=f, index=2)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.22, 0.16, 1.0, 16, 0, caps=False)
stream = L.obj_from_bm(bm, 'Gussstrahl', [molten]); stream.location = (LX - 0.95, CV.y, 1.9)
stream.rotation_euler = (0, math.radians(-12), 0)
for f, s in ((1, 0.0), (112, 0.0), (120, 1.0)):
    stream.scale = (1, 1, max(s, 0.001) * 3.1); stream.scale.x = stream.scale.y = max(s, 0.001); stream.keyframe_insert('scale', frame=f)
pour_light = L.point((LX - 0.6, CV.y - 0.8, 2.6), energy=0, color=(1.0, 0.5, 0.15), size=0.6, shadow=True, name='Gusslicht')
for f, e in ((1, 0), (110, 0), (122, 7000), (240, 7000), (241, 0)):
    pour_light.data.energy = e; pour_light.data.keyframe_insert('energy', frame=f)
L.sparks(CV + Vector((0, 0, 3.2)), rate=900, f0=1, f1=100, life=30, vel=(0, 0, 9), rand=5.0, size=0.05, name='FunkenBlasen', strength=60, gravity=1.0)
L.sparks((LX - 0.6, CV.y, 2.1), rate=700, f0=110, f1=240, life=26, vel=(-1.5, -1.0, 4), rand=4.0, size=0.04, name='FunkenGuss', strength=60, gravity=1.0)

# Arbeiter: Silhouetten vor der Glut, einer mit Stange, zwei gehen vorbei
figs = []
for i, (x, y, rot) in enumerate(((-2.8, 5.0, 0.4), (1.8, 4.6, -0.3), (5.8, 6.4, -1.2), (-5.5, 8.5, 0.9))):
    w = L.walker((x, y, 0), (x + 0.001, y + 0.001, 0), 1, 2, hat='cap', name=f'Arbeiter{i}', amp=0.0, coat=(0.02, 0.018, 0.016))
    w.rotation_euler.z = rot; figs.append(w)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.025, 0.025, 3.2, 6, 0); pole = L.obj_from_bm(bm, 'Stange', [girder])
pole.location = (1.6, 4.9, 1.2); pole.rotation_euler = (math.radians(-35), math.radians(20), 0)
L.walker((-9, -2, 0), (6, -3, 0), 1, 230, name='Geher1', coat=(0.025, 0.02, 0.018))
L.walker((7, 1, 0), (-8, 3, 0), 1, 230, name='Geher2', phase=1.3, coat=(0.03, 0.025, 0.02))
L.walker((-12, -12, 0), (-3, -6, 0), 1, 230, name='Geher3', phase=2.1)

# Kulisse: Kokshaufen, Schienen, Loren, Gussformen
bm = bmesh.new()
for i in range(5):
    sp = bmesh.ops.create_cone(bm, cap_ends=True, segments=12, radius1=rr.uniform(1.5, 2.6), radius2=0.2, depth=rr.uniform(1.2, 2.0))
    for v in sp['verts']: v.co += Vector((-15 + rr.uniform(-2, 2), 10 + i * 3, 0.6)) + Vector((rr.uniform(-.1, .1), rr.uniform(-.1, .1), 0))
L.obj_from_bm(bm, 'Koks', [L.mat_simple('Koks', (0.015, 0.014, 0.014), rough=0.5, metal=0.3, noise=1, noise_scale=30)])
bm = bmesh.new()
for sx in (-0.7, 0.7): L.bm_box(bm, (8 + sx, 0, 0.06), (0.1, 2 * HY, 0.12), 0)
for y in range(-HY, HY, 1): L.bm_box(bm, (8, y + 0.5, 0.03), (2.0, 0.2, 0.06), 1)
for k in range(4):
    L.bm_box(bm, (8, -8 + k * 3, 0.8), (1.6, 2.4, 1.1), 0)
L.obj_from_bm(bm, 'Gleis', [girder, M['wood']])
bm = bmesh.new()
for k in range(10):
    L.bm_box(bm, (-9 + (k % 5) * 1.4, -3.5 - (k // 5) * 1.6, 0.6), (0.9, 0.9, 1.2), 0)
L.obj_from_bm(bm, 'Kokillen', [girder])
L.fog_box((0, 0, HH / 2), (2 * HX, 2 * HY, HH), density=0.009, color=(0.6, 0.48, 0.38), name='Hallenluft')
# ---------------------------------------------------------------- übertrieben: weitere Birnen, Belegschaft, Ketten, Werkzeug
for j, (bx, by, ang) in enumerate(((-8.0, 14.5, 25), (11.5, 15.5, -15), (-13.5, 20.0, 0))):
    b2 = body.copy(); b2.parent = None; L.link(b2); b2.location = (bx, by, CV.z); b2.rotation_euler = (0, math.radians(ang), 0)
    bm = bmesh.new()
    for sx in (-1, 1):
        L.bm_box(bm, (bx + sx * 2.8, by, CV.z / 2), (0.9, 1.6, CV.z), 0); L.bm_box(bm, (bx + sx * 2.8, by, CV.z), (1.1, 1.0, 0.5), 0)
    L.obj_from_bm(bm, f'Boecke{j}', [brick])
    r2 = ring.copy(); r2.parent = b2; r2.matrix_parent_inverse.identity(); r2.location = (0, 0, 0); L.link(r2)
    tip = b2.matrix_world @ Vector((0, 0, 3.2)) if False else Vector((bx + 3.2 * math.sin(math.radians(ang)), by, CV.z + 3.2 * math.cos(math.radians(ang))))
    L.smoke_plume(tip, length=12, radius=2.6, wind=(0.15, 0.3, 1), density=0.55, color=(0.12, 0.08, 0.06), name=f'Birnenrauch{j}', speed=0.8)
    L.point(tip + Vector((0, 0, 1.0)), energy=2500, color=(1.0, 0.5, 0.15), size=1.0, shadow=False, name=f'Birnenlicht{j}')
    L.sparks(tip, rate=300, f0=1, f1=520, life=26, vel=(0, 0, 7), rand=4.0, size=0.04, name=f'Funken{j}', strength=50, gravity=1.0)
for i, (x, y, rot, hold) in enumerate(((-1.2, 6.2, 0.2, (1,)), (3.0, 6.9, -0.6, (1,)), (6.6, 8.2, -1.6, ()), (-4.2, 6.6, 0.7, (-1, 1)),
                                       (-6.8, 11.6, 0.4, (1,)), (-9.4, 12.0, -0.2, ()), (9.0, 12.8, -1.0, (1,)), (13.4, 13.4, -2.0, ()),
                                       (-10.2, 17.5, 0.3, ()), (-15.0, 13.2, 1.4, (1,)), (-14.0, 8.0, 1.0, (-1, 1)), (14.2, 18.0, -2.4, ()))):
    w = L.walker((x, y, 0), (x + 0.001, y + 0.001, 0), 1, 2, hat=('cap' if i % 3 else None), name=f'Schmelzer{i}', amp=0.0,
                 coat=(0.02 + 0.01 * (i % 3), 0.018, 0.016), apron=((0.09, 0.07, 0.05) if i % 2 else None), hold=hold)
    w.rotation_euler.z = rot
for i, (a_, b_) in enumerate((((-16, -4), (-4, 2)), ((12, -6), (2, 0)), ((-2, -16), (-8, -4)), ((16, 4), (10, 10)))):
    L.walker((a_[0], a_[1], 0), (b_[0], b_[1], 0), 1, 230, name=f'Geher_x{i}', phase=i * 1.7, coat=(0.025, 0.02, 0.018))
bm = bmesh.new()                                                     # Ketten vom Kran und von der Decke
for (x, y, l) in ((2.0, 6.0, 5.0), (-6.0, 3.0, 9.0), (-3.0, -4.0, 8.5), (6.0, -2.0, 10.0), (-10.0, 8.0, 7.0), (10.0, 9.0, 8.0)):
    for k in range(int(l / 0.09)):
        e = bmesh.ops.create_circle(bm, cap_ends=False, segments=8, radius=0.04)
        for v in e['verts']:
            v.co = Vector((v.co.x, 0, v.co.y * 1.6)) if k % 2 == 0 else Vector((0, v.co.x, v.co.y * 1.6))
            v.co += Vector((x, y, HH - 1.5 - k * 0.09))
ch_ = L.obj_from_bm(bm, 'Ketten', [girder])
sk = ch_.modifiers.new('dick', 'SKIN') if False else ch_.modifiers.new('dick', 'SOLIDIFY'); sk.thickness = 0.015
bm = bmesh.new()                                                     # mehr Kokillen in Reihen
for k in range(30):
    L.bm_box(bm, (-14 + (k % 10) * 1.3, -6.5 - (k // 10) * 1.5, 0.75), (0.85, 0.85, 1.5), 0)
L.obj_from_bm(bm, 'Kokillen2', [girder])
try:
    tnt = (0.35, 0.3, 0.26)
    for i, (x, y, kind) in enumerate(((-12.5, 4.0, 'wooden_barrels_01'), (-12.0, 5.5, 'wine_barrel_01'), (-11.0, 4.6, 'wooden_crate_01'), (14.5, -2.0, 'wooden_crate_02'),
                                      (15.2, -0.8, 'wooden_crate_01'), (-3.5, 3.5, 'picke_dirty_01'), (0.8, 4.0, 'rusted_spade_01'), (7.2, 5.0, 'wooden_hammer_01'),
                                      (-1.8, 5.2, 'wooden_bucket_01'), (12.8, 11.0, 'wooden_barrels_01'), (-17.0, 15.0, 'wine_barrel_01'), (-16.0, 16.2, 'wine_barrel_01'))):
        rot = (PI / 2, 0, rr.uniform(0, 6)) if kind in ('picke_dirty_01', 'rusted_spade_01', 'wooden_hammer_01') else (0, 0, rr.uniform(0, 6))
        L.ph_obj(kind, (x, y, 0.03 if rot[0] else 0), rot, 0.8 if 'barrel' in kind else 1.0, name=f'Krupp_{kind}_{i}', tint=tnt)
except Exception as e:
    print('PH Krupp Kram', e)
L.motes((0, 0, 4), (30, 30, 8), count=900, r=0.012, strength=1.2, color=(1.0, 0.7, 0.4), name='Staub', drift=0.3)

# Licht: Tageslicht durch die Oberlichter (Strahlen im Dunst), Fensterlicht seitlich
s = L.sun((28, -12, 35), energy=4.0, color=(1.0, 0.86, 0.68), angle=1.0, name='Sonne')
L.area((-HX - 2, 0, 9), (0, 0, 2), energy=6000, size=14, color=(0.7, 0.75, 0.85), shadow=False, name='Fenster_links')
L.point((0, -12, 6), energy=700, color=(0.9, 0.7, 0.5), size=4, name='Fuell')

# ================================================================ c32: Stahlsäulen
YR = (1855, 1868, 1873, 1887, 1900, 1914)
NUM = (704, 4229, 12000, 13044, 27355, 70000)
xs = (-15, -11.5, -8, -4.5, -1, 3.5)
cols = []
cool = L.mat_simple('Saeulenglut', (0.05, 0.03, 0.022), rough=0.45, metal=0.6, noise=0.8, noise_scale=5, emit=(1.0, 0.2, 0.02), emit_str=0.55)
for i, (yr, n, x) in enumerate(zip(YR, NUM, xs)):
    h = max(0.08, n / 10000.0); w = 1.3 + 0.25 * (i == 5)
    # Säule aus gestapelten Stahlbrammen: 1 Bramme (10 cm) = 1000 Beschäftigte, letzte anteilig
    bm = bmesh.new(); rs = random.Random(yr); nfull = int(n // 1000); rest = (n % 1000) / 1000.0
    slabs = [0.1] * nfull + ([0.1 * rest] if rest > 0.05 else [])
    z = 0.0
    for t in slabs:
        L.bm_box(bm, (rs.uniform(-0.025, 0.025), rs.uniform(-0.025, 0.025), z + (t - 0.006) / 2), (w + rs.uniform(-0.03, 0.03), w + rs.uniform(-0.03, 0.03), t - 0.006), 0, rot_z=rs.uniform(-0.03, 0.03))
        z += t
    col = L.obj_from_bm(bm, f'Saeule{yr}', [cool])
    bv = col.modifiers.new('bev', 'BEVEL'); bv.width = 0.012; bv.segments = 2; bv.limit_method = 'ANGLE'
    col.location = (x, -12, 0)
    f0 = 312 + i * 22; f1 = f0 + 18 + int(6 * math.sqrt(h))
    col.scale = (1, 1, 0.001); col.keyframe_insert('scale', frame=300); col.keyframe_insert('scale', frame=f0)
    col.scale = (1, 1, 1.04); col.keyframe_insert('scale', frame=f1 - 3); col.scale = (1, 1, 1); col.keyframe_insert('scale', frame=f1)
    li = L.point((x, -13.4, min(h, 4) * 0.5 + 0.3), energy=0, color=(1.0, 0.45, 0.12), size=0.8, name=f'Saeulenlicht{i}')
    li.data.keyframe_insert('energy', frame=f0); li.data.energy = 300 + 200 * min(h, 6); li.data.keyframe_insert('energy', frame=f1)
    pl = L.text_plane(os.path.join(T, f'krupp_{yr}.png'), 1.5, (x, -13.75, 0.025), name=f'Platte{yr}', rough=0.45, bump=0.3)
    cols.append(col)
L.sparks((3.5, -12, 0.3), rate=500, f0=420, f1=520, life=22, vel=(0, 0, 6), rand=4.0, name='FunkenSaeule', strength=50)

cams = {}
c = L.camera(lens=20, name='c29'); cams['c29'] = c
L.cam_path(c, [
    (1, (-10, -14, 1.68), (-2, 6, 4.5)),
    (50, (-6.5, -7, 1.68), (0, 7, 5.5)),
    (95, (-3.8, -2.0, 1.66), (0.5, 8, 6.0)),
    (135, (2.2, 0.2, 1.66), (2.8, 9, 3.0)),
    (170, (5.6, 1.9, 1.66), (3.6, 9, 2.2)),
    (230, (5.65, 1.95, 1.66), (3.6, 9, 2.15)),
], bob=0.022, bob_freq=1.7, shake=0.004, sway=0.01)
c = L.camera(lens=22, name='c32'); cams['c32'] = c
L.cam_path(c, [
    (300, (-19, -17.5, 1.68), (-12, -12, 0.6)),
    (360, (-14, -18.2, 1.68), (-7, -12, 1.0)),
    (420, (-7, -18.8, 1.7), (0, -12, 2.5)),
    (460, (-2, -19.6, 1.7), (3.5, -12, 5.0)),
    (520, (-1.8, -19.7, 1.7), (3.5, -12, 5.4)),
], bob=0.018, bob_freq=1.6, sway=0.01)

CLIPS = {'c29': (1, 170, 230), 'c32': (300, 460, 520)}
L.run_clips(CLIPS, cams)
