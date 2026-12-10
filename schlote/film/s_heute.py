# Gegenwart – c40 Rana Plaza, Savar 2013 (Nähsaal, Einsturz) · c41 Manchester heute, Engels-Statue · c42 Wecker 05:30
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L
L.NOISE_MONO = True

T = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
sc = L.reset()
sc.eevee.use_raytracing = False
L.world(sky=((0.42, 0.44, 0.46), (0.3, 0.33, 0.38)), strength=0.9, zr=(-0.05, 0.4))
M = L.mats()
M['skin'].node_tree.nodes['Principled BSDF'].inputs['Base Color'].default_value = (0.16, 0.09, 0.055, 1)
rr = random.Random(2013)
PI = math.pi
cams = {}


def key(ob, f, loc=None, rot=None, scale=None):
    if loc is not None: ob.location = loc; ob.keyframe_insert('location', frame=f)
    if rot is not None: ob.rotation_euler = rot; ob.keyframe_insert('rotation_euler', frame=f)
    if scale is not None: ob.scale = scale; ob.keyframe_insert('scale', frame=f)


# ================================================================ c40 · Rana Plaza, 24. April 2013, 8:57 Uhr
CRASH = 112
concrete = L.mat_plaster('Beton', c=(0.36, 0.35, 0.32), stain=0.0, scale=2.0)
tiles = L.mat_simple('Fliesen', (0.42, 0.4, 0.37), rough=0.35, noise=0.4, noise_scale=6)
wallp = L.mat_plaster('Wand', c=(0.5, 0.52, 0.45), stain=0.5, scale=1.5)
RX0, RX1, RY0, RY1, RH = -10, 10, -7, 7, 3.1
L.plane(1, (0, 0, 0), tiles, 'R_Boden', scale_xy=(RX1 - RX0, RY1 - RY0))
bm = bmesh.new()
L.bm_box(bm, (0, RY0 - 0.15, RH / 2), (RX1 - RX0, 0.3, RH), 0); L.bm_box(bm, (RX0 - 0.15, 0, RH / 2), (0.3, RY1 - RY0, RH), 0)
L.bm_box(bm, (RX1 + 0.15, 0, RH / 2), (0.3, RY1 - RY0, RH), 0)
for x in range(-10, 10, 3):                                   # Fensterwand +y mit vergitterten Öffnungen
    L.bm_box(bm, (x + 0.6, RY1 + 0.15, RH / 2), (1.2, 0.3, RH), 0); L.bm_box(bm, (x + 2.1, RY1 + 0.15, 0.5), (1.8, 0.3, 1.0), 0); L.bm_box(bm, (x + 2.1, RY1 + 0.15, RH - 0.3), (1.8, 0.3, 0.6), 0)
L.obj_from_bm(bm, 'R_Waende', [wallp])
# Decke in Platten (die über der Kamera stürzen ab)
slabs = []
for ix in range(-5, 5):
    for iy in range(-3, 4):
        bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (2.0, 2.0, 0.25), 0); s = L.obj_from_bm(bm, f'Platte{ix}_{iy}', [concrete])
        s.location = (ix * 2 + 1, iy * 2, RH + 0.125); slabs.append(s)
# Säulen mit Rissen
cols = []
for x in (-6, -2, 2, 6):
    for y in (-3, 3):
        bm = bmesh.new(); L.bm_box(bm, (x, y, RH / 2), (0.45, 0.45, RH), 0); cols.append(L.obj_from_bm(bm, f'Saeule{x}_{y}', [concrete]))
crack_m = L.mat_simple('Riss', (0.01, 0.01, 0.01), rough=1.0)
cracks = []
cx, cy = 2.0, 3.0 - 0.228
pts = [(0, 2.9)]
for k in range(14): pts.append((pts[-1][0] + rr.uniform(-0.06, 0.06), pts[-1][1] - rr.uniform(0.12, 0.22)))
for k, ((x0, z0), (x1, z1)) in enumerate(zip(pts[:-1], pts[1:])):
    bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.012 + 0.004 * (k % 3), 0.006, math.hypot(x1 - x0, z1 - z0) + 0.01), 0)
    ob = L.obj_from_bm(bm, f'Riss{k}', [crack_m]); ob.location = (cx + (x0 + x1) / 2, cy, (z0 + z1) / 2); ob.rotation_euler = (0, math.atan2(x1 - x0, z1 - z0), 0)
    f = 52 + k * 4
    key(ob, 1, scale=(1, 1, 0.001)); key(ob, f, scale=(1, 1, 0.001)); key(ob, f + 4, scale=(1, 1, 1))
    cracks.append(ob)
# Nähtische, Maschinen, Näherinnen, Stoffberge
cloth_cols = [(0.6, 0.05, 0.1), (0.05, 0.25, 0.55), (0.8, 0.6, 0.05), (0.05, 0.4, 0.2), (0.7, 0.3, 0.05), (0.85, 0.85, 0.85), (0.1, 0.1, 0.12), (0.5, 0.1, 0.45)]
cloth_m = [L.mat_simple(f'Stoff{i}', c, rough=0.9, noise=0.5, noise_scale=40) for i, c in enumerate(cloth_cols)]
table_m = L.mat_simple('Tischplatte', (0.45, 0.4, 0.33), rough=0.6, noise=0.3)
mach_m = L.mat_simple('Maschine', (0.08, 0.09, 0.1), rough=0.35, metal=0.5, noise=0.3)
bm_t = bmesh.new(); bm_m = bmesh.new(); bm_c = bmesh.new()
needles = []
for row in range(-5, 6):
    y = row * 1.2
    for i in range(12):
        x = -9 + i * 1.5
        if (abs(x - 0.0) < 0.5 and row == -1): continue                 # Platz der Kamera
        L.bm_box(bm_t, (x, y, 0.74), (1.2, 0.62, 0.04), 0)
        for dx in (-0.55, 0.55): L.bm_box(bm_t, (x + dx, y, 0.37), (0.04, 0.55, 0.74), 0)
        L.bm_box(bm_m, (x + 0.1, y + 0.05, 0.86), (0.42, 0.16, 0.2), 0); L.bm_box(bm_m, (x - 0.08, y + 0.05, 1.0), (0.08, 0.14, 0.24), 0)
        L.bm_box(bm_m, (x + 0.12, y + 0.05, 1.08), (0.36, 0.12, 0.08), 0)
        for k in range(rr.randint(1, 4)):
            L.bm_box(bm_c, (x + rr.uniform(-0.5, 0.5), y + rr.uniform(-0.2, 0.2), 0.77 + 0.03 * k), (rr.uniform(0.25, 0.5), rr.uniform(0.25, 0.4), 0.03), rr.randrange(8))
        if rr.random() < 0.85:
            w = L.walker((x, y - 0.55, -0.42), (x + 0.0001, y - 0.55, -0.42), 1, 2, hat=None, female=False,
                         name=f'Naeherin{row}_{i}', amp=0.0, coat=cloth_cols[rr.randrange(8)])
            w.rotation_euler.z = 0.0
            for ch in w.children:
                if '_arm' in ch.name: ch.rotation_euler.x = -1.1 + 0.15 * math.sin(i + row)
for i in range(30):
    x = rr.uniform(-9.5, 9.5); y = rr.choice((-6.6, 6.5)) if i < 20 else rr.uniform(-6, 6)
    h = rr.uniform(0.3, 1.3)
    L.bm_box(bm_c, (x, y, h / 2), (rr.uniform(0.6, 1.4), rr.uniform(0.5, 0.9), h), rr.randrange(8))
L.obj_from_bm(bm_t, 'Naehtische', [table_m]); L.obj_from_bm(bm_m, 'Naehmaschinen', [mach_m]); L.obj_from_bm(bm_c, 'Stoffe', cloth_m)
# eigener Platz: Maschine mit laufender Nadel, Stoff, Etikett
bm = bmesh.new(); L.bm_box(bm, (0, -1.2, 0.74), (1.2, 0.62, 0.04), 0); L.obj_from_bm(bm, 'MeinTisch', [table_m])
bm = bmesh.new(); L.bm_box(bm, (0.1, -1.15, 0.86), (0.42, 0.16, 0.2), 0); L.bm_box(bm, (-0.08, -1.15, 1.0), (0.08, 0.14, 0.24), 0); L.bm_box(bm, (0.12, -1.15, 1.08), (0.36, 0.12, 0.08), 0)
L.obj_from_bm(bm, 'MeineMaschine', [mach_m])
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.002, 0.002, 0.09, 6, 0); nd = L.obj_from_bm(bm, 'Nadel', [M['iron']]); nd.location = (0.27, -1.15, 0.95)
L.drv(nd, 'location', '0.95-0.03*abs(sin(frame*1.6))*(frame<112)', 2)
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.5, 0.42, 0.006), 0); shirt = L.obj_from_bm(bm, 'MeinStoff', [cloth_m[1]]); shirt.location = (0.2, -1.3, 0.765)
L.drv(shirt, 'location', '0.2+((frame*0.004)%0.06)*(frame<112)', 0)
lab = L.text_plane(os.path.join(T, 'etikett.png'), 0.09, (0.05, -1.38, 0.77), rot=(0, 0, 0.1), name='Etikett', rough=0.7)
# Neonröhren
tube_m = L.mat_emit('Neon', (0.85, 0.95, 1.0), 6)
tubes = []
for ix in range(-4, 5):
    for iy in (-2, 0, 2):
        bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (1.2, 0.05, 0.05), 0); t = L.obj_from_bm(bm, f'Roehre{ix}_{iy}', [tube_m]); t.location = (ix * 2.2, iy * 1.8, RH - 0.06); tubes.append(t)
tl = L.area((0, -0.5, RH - 0.1), (0, -0.5, 0), energy=700, size=12, color=(0.85, 0.95, 1.0), shadow=False, name='Neonlicht')
L.drv(tl.data, 'energy', '700*(1-0.85*(frame>34)*(frame<37)-0.9*(frame>70)*(frame<72)-0.6*(frame>90)*(frame<94))*(frame<112)')
L.drv(tube_m.node_tree.nodes['Emission'].inputs['Strength'], 'default_value', '6*(1-0.85*(frame>34)*(frame<37)-0.9*(frame>70)*(frame<72)-0.6*(frame>90)*(frame<94))*(frame<112)')
L.sun((62, 0, 165), energy=5.0, color=(1.0, 0.88, 0.7), angle=1.5, name='Morgensonne')
# Einsturz: Deckenplatten über/vor der Kamera fallen
for s in slabs:
    x, y = s.location.x, s.location.y
    d = math.hypot(x - 0.5, y + 0.8)
    if d < 6.5:
        f0 = CRASH + int(d * 2.2) + rr.randint(0, 3)
        z1 = 0.9 + rr.uniform(0, 0.4) if abs(x) < 8 else 0.15
        key(s, 1, loc=s.location.copy(), rot=(0, 0, 0)); key(s, f0, loc=s.location.copy(), rot=(0, 0, 0))
        key(s, f0 + 7, loc=(x + rr.uniform(-0.3, 0.3), y + rr.uniform(-0.3, 0.3), z1), rot=(rr.uniform(-0.4, 0.4), rr.uniform(-0.4, 0.4), rr.uniform(-0.2, 0.2)))
        key(s, f0 + 9, loc=(x + rr.uniform(-0.3, 0.3), y + rr.uniform(-0.3, 0.3), z1 + 0.05))
        key(s, f0 + 11, loc=(x + rr.uniform(-0.3, 0.3), y + rr.uniform(-0.3, 0.3), z1))
# Staub: rieselt vor dem Einsturz, Wolke danach
dust = L.mat_smoke('Betonstaub', density=0.9, color=(0.55, 0.53, 0.5), scale=1.5, speed=1.5)
bpy.ops.mesh.primitive_uv_sphere_add(segments=20, ring_count=10, radius=1.0, location=(0.5, -0.8, 1.5)); dc = bpy.context.object; dc.name = 'Staubwolke'; dc.data.materials.append(dust)
key(dc, 1, scale=(0.01, 0.01, 0.01)); key(dc, CRASH + 2, scale=(0.01, 0.01, 0.01)); key(dc, CRASH + 14, scale=(8, 7, 2.2)); key(dc, 230, scale=(11, 9, 2.6))
L.drv(dust.node_tree.nodes['DICHTE'].inputs[1], 'default_value', '5.4*max(0.08, 1-max(0,frame-128)/80)')
L.sparks((2.0, 2.6, RH - 0.1), rate=60, f0=60, f1=112, life=24, vel=(0, 0, -0.5), rand=0.3, size=0.02, name='Rieseln', strength=0.6, gravity=1.0)
L.fog_box((0, 0, RH / 2), (RX1 - RX0, RY1 - RY0, RH), density=0.01, color=(0.9, 0.9, 0.88), name='Saalluft')
beam = L.spot((1.5, 0.5, RH + 3), (0.2, -1.3, 0), energy=0, angle=14, blend=0.3, color=(1.0, 0.92, 0.8), size=0.1, name='Lichtloch')
for f, e in ((1, 0), (CRASH + 14, 0), (CRASH + 30, 9000), (230, 9000)): beam.data.energy = e; beam.data.keyframe_insert('energy', frame=f)

c = L.camera(lens=24, name='c40'); cams['c40'] = c
E = Vector((0.12, -1.95, 1.24))
keys = [(1, E, (0.22, -1.15, 0.8)), (30, E + Vector((0, 0.03, 0)), (0.18, -1.2, 0.82)),
        (46, E + Vector((0.05, 0, 0.05)), (-3, 6, 1.6)), (62, E + Vector((0.1, 0, 0.08)), (2.0, 2.8, 2.4)),
        (92, E + Vector((0.1, 0.05, 0.1)), (2.0, 2.8, 1.7)), (CRASH - 4, E + Vector((0.05, 0.05, 0.12)), (0.5, 2, 3.1)),
        (CRASH + 4, E + Vector((-0.2, -0.3, -0.3)), (0.0, 1.0, 3.2), 18), (CRASH + 10, (0.0, -2.4, 0.25), (0.3, 0.5, 0.6), 75),
        (CRASH + 18, (0.0, -2.45, 0.2), (0.4, 0.0, 0.3), 82), (170, (0.0, -2.45, 0.22), (0.2, -1.3, 0.05), 60), (230, (0.0, -2.44, 0.22), (0.2, -1.3, 0.06), 58)]
L.cam_path(c, keys, sway=0.008)
for fc in L._fcurves(c.animation_data.action):
    if fc.data_path in ('rotation_euler', 'location'):
        m = fc.modifiers.new('NOISE'); m.scale = 2.0; m.strength = 0.08 if fc.data_path == 'rotation_euler' else 0.04
        m.use_restricted_range = True; m.frame_start = CRASH - 14; m.frame_end = CRASH + 22; m.blend_in = 12; m.blend_out = 8

# ================================================================ c41 · Manchester heute: Platz mit der Engels-Statue
OX = 400.0
pave = L.mat_simple('Pflaster_heute', (0.32, 0.31, 0.3), rough=0.35, noise=0.6, noise_scale=2.5)
L.plane(1, (OX, 0, 0), pave, 'Platz', scale_xy=(220, 220))
glass = L.mat_facade('Glasfassade', wall=(0.32, 0.33, 0.35), win_w=1.6, floor_h=3.6, lit=(0.9, 0.95, 1.0), lit_str=1.5, soot=0.0, glass=(0.03, 0.045, 0.07), bias=0.7)
oldmill = L.mat_facade('Altbau', wall=(0.32, 0.13, 0.08), win_w=2.4, floor_h=3.8, lit=(1.0, 0.8, 0.55), lit_str=1.0, soot=0.4, bias=0.7)
for i in range(16):
    a = i / 16 * 2 * PI; r = rr.uniform(45, 80)
    x, y = OX + r * math.cos(a), r * math.sin(a) + 20
    h = rr.uniform(14, 45) if i % 3 else rr.uniform(70, 120)
    bm = bmesh.new(); L.bm_box(bm, (x, y, h / 2), (rr.uniform(14, 26), rr.uniform(14, 26), h), 0, rot_z=a)
    L.obj_from_bm(bm, f'Gebaeude{i}', [oldmill if i % 4 == 0 else glass])
ob, top = L.chimney_stack(OX - 55, 70, 42)                    # alter Schlot zwischen den Glastürmen, kalt
# Sockel + Statue (Sandstein, über 3 m)
stone = L.mat_simple('Statuenstein', (0.36, 0.34, 0.3), rough=0.75, noise=0.35, noise_scale=12)
bm = bmesh.new(); L.bm_box(bm, (OX, 12, 0.75), (1.6, 1.6, 1.5), 0); L.bm_box(bm, (OX, 12, 1.55), (1.3, 1.3, 0.1), 0); L.obj_from_bm(bm, 'Sockel', [stone])
def statue(base, k=1.85):
    """Stehende Figur im langen Mantel mit Vollbart – Metaball-Skulptur (weich verschmolzen wie gehauener Stein)."""
    mb = bpy.data.metaballs.new('Statue_mb'); mb.resolution = 0.03; mb.render_resolution = 0.012; mb.threshold = 0.22
    from mathutils import Quaternion, Euler
    def el(t, co, r, size=None, rot=(0, 0, 0), stiff=2.0):
        e = mb.elements.new(type=t); e.co = Vector(co); e.radius = r; e.stiffness = stiff
        if size: e.size_x, e.size_y, e.size_z = size
        e.rotation = Euler(rot).to_quaternion()
    el('ELLIPSOID', (0, 0, 0.7), 0.42, (0.72, 0.55, 1.3)); el('ELLIPSOID', (0, 0, 0.32), 0.4, (0.9, 0.7, 0.75))                     # Mantelschoß
    for sx in (-1, 1): el('CAPSULE', (sx * 0.1, 0.0, 0.12), 0.1, (0.1, 1, 1), rot=(0, math.pi / 2, 0))   # Beine unten
    for sx in (-1, 1): el('ELLIPSOID', (sx * 0.1, 0.08, 0.03), 0.12, (0.6, 1.2, 0.4))                    # Schuhe
    el('ELLIPSOID', (0, 0, 1.22), 0.34, (0.82, 0.6, 0.95))                       # Brust
    el('CAPSULE', (0, 0, 1.46), 0.13, (0.2, 1, 1))                               # Schultern
    for sx in (-1, 1):
        el('CAPSULE', (sx * 0.27, 0.02, 1.1), 0.08, (0.26, 1, 1), rot=(0, math.pi / 2, 0))  # Arme
        el('BALL', (sx * 0.27, 0.05, 0.8), 0.075)                                 # Hände
    el('CAPSULE', (0, 0.06, 1.3), 0.045, (0.2, 1, 1), rot=(0, math.pi / 2, 0), stiff=1.0)  # Knopfleiste
    el('BALL', (0, 0, 1.58), 0.075)                                              # Hals
    el('ELLIPSOID', (0, 0, 1.74), 0.17, (0.85, 0.95, 1.1))                       # Kopf
    el('ELLIPSOID', (0, 0.07, 1.6), 0.12, (0.95, 0.65, 1.15))                    # Vollbart
    el('ELLIPSOID', (0, -0.02, 1.8), 0.14, (0.95, 0.95, 0.6))                    # Haar
    for sx in (-1, 1): el('ELLIPSOID', (sx * 0.12, 0.17, 1.38), 0.06, (0.9, 0.3, 1.6), rot=(0, sx * 0.3, 0), stiff=1.0)  # Revers
    ob = bpy.data.objects.new('Engels_Statue', mb); L.link(ob); mb.materials.append(stone)
    ob.location = base; ob.scale = (k, k, k); ob.rotation_euler.z = PI
    return ob
st = statue((OX, 12, 1.6))
plaque = L.text_plane(os.path.join(T, 'plakette.png'), 0.9, (OX, 12 - 0.81, 0.85), rot=(PI / 2, 0, 0), name='Plakette', rough=0.4)
# Bäume, Bänke, Passanten mit Handys, Tauben
fol = L.mat_foliage('Platanen')
for i in range(10):
    x, y = OX + rr.uniform(-22, 22), rr.uniform(-10, 35)
    if abs(x - OX) < 5 and abs(y - 12) < 6: continue
    bm = bmesh.new(); L.bm_cyl(bm, (x, y, 0), 0.18, 0.12, 4.0, 8, 0); L.obj_from_bm(bm, f'Stamm{i}', [M['wood']])
    bpy.ops.mesh.primitive_ico_sphere_add(radius=2.4, subdivisions=2, location=(x, y, 5.4)); tr = bpy.context.object; tr.data.materials.append(fol); tr.scale = (1, 1, 0.8)
for i in range(24):
    p0 = (OX + rr.uniform(-25, 25), rr.uniform(-12, 40), 0); ang = rr.uniform(0, 2 * PI); dist = rr.uniform(10, 22)
    p1 = (p0[0] + dist * math.cos(ang), p0[1] + dist * math.sin(ang), 0)
    w = L.walker(p0, p1, 300, 520, hat=None, name=f'Passant{i}', phase=rr.uniform(0, 6), female=rr.random() < 0.5,
                 coat=rr.choice([(0.05, 0.05, 0.06), (0.15, 0.03, 0.03), (0.04, 0.07, 0.12), (0.2, 0.18, 0.15), (0.3, 0.28, 0.25)]))
    if i % 3 == 0:
        bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.075, 0.01, 0.15), 0)
        ph = L.obj_from_bm(bm, f'Handy{i}', [L.mat_emit('Display', (0.6, 0.75, 1.0), 2.5)]); ph.parent = w; ph.location = (0.12, 0.28, 0.42); ph.rotation_euler = (1.0, 0, 0)
        for ch in w.children:
            if '_arm1' in ch.name: ch.driver_remove('rotation_euler', 0); ch.rotation_euler.x = 1.2
L.sun((48, 0, 140), energy=1.6, color=(0.95, 0.96, 1.0), angle=8, name='Bewoelkt')
L.fog_box((OX, 20, 20), (220, 220, 40), density=0.004, color=(0.8, 0.82, 0.86), name='Dunst')
c = L.camera(lens=24, name='c41'); cams['c41'] = c
L.cam_path(c, [(300, (OX - 7, -16, 1.68), (OX, 12, 3.2)), (360, (OX - 4.5, -7, 1.68), (OX, 12, 3.6)),
               (410, (OX - 2.6, 0.0, 1.68), (OX, 12, 3.6)), (440, (OX - 2.0, 2.4, 1.66), (OX, 12, 3.8)),
               (500, (OX - 1.98, 2.45, 1.66), (OX, 12, 3.82))], bob=0.02, bob_freq=1.8, sway=0.01)

# ================================================================ c42 · Schlafzimmer heute, 05:30
BX = -400.0
wall2 = L.mat_plaster('Zimmerwand', c=(0.5, 0.5, 0.52), stain=0.0, scale=2)
bm = bmesh.new()
for (cx, cy, sx, sy) in ((BX, -2.2, 6, 0.2), (BX - 3, 0, 0.2, 4.4), (BX + 3, 0, 0.2, 4.4)): L.bm_box(bm, (cx, cy, 1.3), (sx, sy, 2.6), 0)
for (x0, x1, z0, z1) in ((BX - 3, BX - 0.6, 0, 2.6), (BX + 1.4, BX + 3, 0, 2.6), (BX - 0.6, BX + 1.4, 0, 0.9), (BX - 0.6, BX + 1.4, 2.3, 2.6)):
    L.bm_box(bm, ((x0 + x1) / 2, 2.2, (z0 + z1) / 2), (x1 - x0, 0.2, z1 - z0), 0)
L.bm_box(bm, (BX, 0, 2.7), (6.2, 4.6, 0.2), 0)
L.obj_from_bm(bm, 'Zimmer', [L.mat_simple('Weisswand', (0.45, 0.45, 0.47), rough=0.9)])
L.plane(1, (BX, 0, 0.001), L.mat_planks('Parkett', c=(0.25, 0.17, 0.1), w=0.14), 'Parkett', scale_xy=(6, 4.4))
bm = bmesh.new(); L.bm_box(bm, (BX - 1.0, -0.4, 0.25), (1.6, 2.1, 0.5), 0); L.bm_box(bm, (BX - 1.0, -1.45, 0.6), (1.6, 0.08, 1.2), 0)
L.obj_from_bm(bm, 'Bett', [L.mat_simple('Bettholz', (0.2, 0.2, 0.22), rough=0.6)])
sh = L.sleeper(BX - 1.0, -0.2, rot=PI / 2, length=1.8, name='Decke', seed=3, blanket=(0.55, 0.55, 0.58), z=0.48)
bm = bmesh.new(); L.bm_box(bm, (BX + 0.0, -1.1, 0.25), (0.45, 0.4, 0.5), 0); L.obj_from_bm(bm, 'Nachttisch', [M['wood']])
phone = L.text_plane(os.path.join(T, 'handy.png'), 0.072, (BX + 0.02, -1.05, 0.505), rot=(0, 0, 0.25), name='Handy', rough=0.15, emit=0.001)
pm = phone.data.materials[0]; bs = [n for n in pm.node_tree.nodes if n.type == 'BSDF_PRINCIPLED'][0]
L.drv(bs.inputs['Emission Strength'], 'default_value', '(frame>=624)*1.6')
L.drv(phone, 'location', f'{BX + 0.02:.3f}+0.0012*sin(frame*3.1)*(frame>=624)*(frame<700)', 0)
bm = bmesh.new(); L.bm_box(bm, (0, 0, -0.004), (0.076, 0.16, 0.008), 0); pb = L.obj_from_bm(bm, 'Handyrahmen', [L.mat_simple('Schwarz', (0.01, 0.01, 0.012), rough=0.2)]); pb.parent = phone; pb.scale = (1 / 0.072, 1 / 0.156, 1)
pl = L.point((BX + 0.02, -1.0, 0.6), energy=0, color=(0.6, 0.7, 1.0), size=0.05, shadow=True, name='Displaylicht')
L.drv(pl.data, 'energy', '(frame>=624)*2.5')
# Großstadt vor dem Fenster, Morgendämmerung
for i in range(40):
    x = BX + rr.uniform(-60, 60); y = rr.uniform(25, 160); h = rr.uniform(10, 60)
    bm = bmesh.new(); L.bm_box(bm, (x, y, h / 2 - 8), (rr.uniform(10, 20), rr.uniform(10, 20), h), 0)
    L.obj_from_bm(bm, f'Hochhaus{i}', [L.mat_facade(f'Nachtfassade{i % 3}', wall=(0.03, 0.035, 0.04), win_w=1.6, floor_h=3.4, lit=(1.0, 0.85, 0.6), lit_str=2.5, soot=0.0, glass=(0.02, 0.025, 0.03), bias=0.82)])
L.area((BX + 0.4, 3.5, 1.6), (BX - 0.5, -1, 0.6), energy=12, size=2.0, color=(0.45, 0.55, 0.85), shadow=False, name='Daemmerung')
c = L.camera(lens=22, name='c42'); cams['c42'] = c
P = Vector((BX - 0.55, -1.0, 0.78))
L.cam_path(c, [(600, P, P + Vector((0.1, 0.4, 1.5))), (622, P, P + Vector((0.15, 0.35, 1.5))),
               (640, P + Vector((0.1, 0, 0.0)), (BX + 0.02, -1.05, 0.5)), (700, P + Vector((0.33, -0.03, -0.04)), (BX + 0.02, -1.04, 0.505)),
               (760, P + Vector((0.34, -0.03, -0.04)), (BX + 0.02, -1.04, 0.505))], sway=0.008)

CLIPS = {'c40': (1, 170, 230), 'c41': (300, 440, 500), 'c42': (600, 700, 760)}
L.run_clips(CLIPS, cams)
