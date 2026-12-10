# c23 Café de la Régence, Paris, August 1844 – Engels trifft Marx · c24 Handpresse London, Februar 1848 · c25 Druckbögen trocknen
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector, Euler
import lib as L
L.NOISE_MONO = True

T = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
sc = L.reset()
L.world(color=(0.01, 0.009, 0.008), strength=1.0)
M = L.mats()
rr = random.Random(1844)
PI = math.pi
cams = {}


def key(ob, f, loc=None, rot=None, scale=None):
    if loc is not None: ob.location = loc; ob.keyframe_insert('location', frame=f)
    if rot is not None: ob.rotation_euler = rot; ob.keyframe_insert('rotation_euler', frame=f)
    if scale is not None: ob.scale = scale; ob.keyframe_insert('scale', frame=f)


def person(loc, rotz, coat, hair=(0.03, 0.025, 0.02), beard=True, seated=True, name='Person', bushy=False, k=1.0, hands=(-1, 1)):
    """Metaball-Figur (weich modelliert): Mantel, Arme auf dem Tisch, Kopf, Bart."""
    mb = bpy.data.metaballs.new(name + '_mb'); mb.resolution = 0.04; mb.render_resolution = 0.014; mb.threshold = 0.22
    def el(t, co, r, size=None, rot=(0, 0, 0), stiff=2.0, neg=False):
        e = mb.elements.new(type=t); e.co = Vector(co) * k; e.radius = r * k; e.stiffness = stiff; e.use_negative = neg
        if size: e.size_x, e.size_y, e.size_z = size
        e.rotation = Euler(rot).to_quaternion()
        return e
    z0 = -0.45 if seated else 0.0
    el('ELLIPSOID', (0, 0, 1.25 + z0), 0.34, (0.8, 0.58, 1.0))             # Oberkörper
    el('CAPSULE', (0, 0, 1.47 + z0), 0.13, (0.2, 1, 1))                    # Schultern
    if seated:
        el('ELLIPSOID', (0, 0.12, 0.85 + z0), 0.3, (0.8, 1.1, 0.5))        # Schoß
        for sx in hands:
            el('CAPSULE', (sx * 0.24, 0.22, 1.3 + z0), 0.075, (0.2, 1, 1), rot=(0.5, PI / 2, 0))    # Oberarme
            el('CAPSULE', (sx * 0.2, 0.4, 1.25 + z0), 0.068, (0.16, 1, 1), rot=(0, PI / 2, 0.4 * sx))  # Unterarme auf dem Tisch
    else:
        el('ELLIPSOID', (0, 0, 0.6), 0.42, (0.72, 0.55, 1.4))
        for sx in (-1, 1): el('CAPSULE', (sx * 0.27, 0.02, 1.1), 0.08, (0.26, 1, 1), rot=(0, PI / 2, 0))
    el('BALL', (0, 0, 1.58 + z0), 0.075)
    head = el('ELLIPSOID', (0, 0.01, 1.74 + z0), 0.17, (0.85, 0.95, 1.1))
    ob = bpy.data.objects.new(name, mb); L.link(ob)
    mb.materials.append(L.mat_simple(name + '_rock', coat, rough=0.9, noise=0.3, noise_scale=30))
    # Gesicht + Haar + Bart als eigene Metaballs (andere Materialien)
    mf = bpy.data.metaballs.new(name + '_kopf'); mf.resolution = 0.03; mf.render_resolution = 0.01; mf.threshold = 0.22
    def ef(t, co, r, size=None):
        e = mf.elements.new(type=t); e.co = Vector(co) * k; e.radius = r * k
        if size: e.size_x, e.size_y, e.size_z = size
    ef('ELLIPSOID', (0, 0.03, 1.76 + z0), 0.155, (0.82, 0.9, 1.05))
    ef('ELLIPSOID', (0, 0.14, 1.72 + z0), 0.02, (0.8, 1.0, 1.4))           # Nase
    if seated:
        for sx in hands: ef('ELLIPSOID', (sx * 0.17, 0.52, 1.25 + z0), 0.06, (1.0, 1.3, 0.6))   # Hände
    fo = bpy.data.objects.new(name + '_Gesicht', mf); L.link(fo); mf.materials.append(M['skin'])
    mh = bpy.data.metaballs.new(name + '_haar'); mh.resolution = 0.03; mh.render_resolution = 0.01; mh.threshold = 0.22
    def eh(t, co, r, size=None):
        e = mh.elements.new(type=t); e.co = Vector(co) * k; e.radius = r * k
        if size: e.size_x, e.size_y, e.size_z = size
    eh('ELLIPSOID', (0, -0.05, 1.85 + z0), 0.17 if bushy else 0.15, (1.08 if bushy else 0.95, 0.95, 0.62))
    if beard:
        eh('ELLIPSOID', (0, 0.08, 1.58 + z0), 0.13 if bushy else 0.1, (1.0, 0.6, 1.05 if bushy else 0.9))
        for sx in (-1, 1): eh('ELLIPSOID', (sx * 0.11, 0.05, 1.72 + z0), 0.06, (0.6, 0.9, 1.4))
    ho = bpy.data.objects.new(name + '_Haar', mh); L.link(ho); mh.materials.append(L.mat_simple(name + '_haarm', hair, rough=0.8, noise=0.6, noise_scale=80))
    for o in (fo, ho): o.parent = ob
    ob.location = loc; ob.rotation_euler.z = rotz
    return ob


# ================================================================ c23 · Café de la Régence
floor = L.mat_simple('Parkett', (0.12, 0.07, 0.04), rough=0.3, noise=0.5, noise_scale=6)
wallm = L.mat_plaster('Cafewand', c=(0.45, 0.33, 0.2), stain=0.15, scale=2)
gold = L.mat_simple('Gold', (0.6, 0.42, 0.15), rough=0.3, metal=1.0, noise=0.3)
mirror = L.mat_simple('Spiegel', (0.6, 0.6, 0.58), rough=0.03, metal=1.0)
marble = L.mat_simple('Marmortisch', (0.26, 0.24, 0.21), rough=0.18, noise=0.5, noise_scale=3)
X0, X1, Y0, Y1, H = -7, 7, -6, 8, 4.6
L.plane(1, (0, 1, 0), floor, 'Cafeboden', scale_xy=(X1 - X0, Y1 - Y0))
bm = bmesh.new()
L.bm_box(bm, (0, Y0 - 0.15, H / 2), (X1 - X0, 0.3, H), 0); L.bm_box(bm, (0, Y1 + 0.15, H / 2), (X1 - X0, 0.3, H), 0)
L.bm_box(bm, (X0 - 0.15, 1, H / 2), (0.3, Y1 - Y0, H), 0); L.bm_box(bm, (X1 + 0.15, 1, H / 2), (0.3, Y1 - Y0, H), 0)
L.bm_box(bm, (0, 1, H + 0.15), (X1 - X0, Y1 - Y0, 0.3), 0)
L.obj_from_bm(bm, 'Cafewaende', [wallm])
bm_g = bmesh.new(); bm_m = bmesh.new()
for y in (-3.5, 0, 3.5):                                     # Spiegel mit Goldrahmen an beiden Seiten
    for sx in (-1, 1):
        L.bm_box(bm_g, (sx * (X1 - 0.05), y, 2.4), (0.06, 2.2, 2.9), 0); L.bm_box(bm_m, (sx * (X1 - 0.09), y, 2.4), (0.02, 1.95, 2.65), 0)
for x in range(-6, 7, 2): L.bm_box(bm_g, (x, Y1 - 0.05, 0.6), (1.9, 0.06, 1.2), 0)
L.bm_box(bm_g, (0, 1, H - 0.1), (X1 - X0, Y1 - Y0, 0.05), 0)
L.obj_from_bm(bm_g, 'Goldrahmen', [gold]); L.obj_from_bm(bm_m, 'Spiegel', [mirror])
# Tische mit Schachbrettern, Gäste
board_m = L.mat_image('Schachbrett', os.path.join(T, 'schach.png'), rough=0.25)
chairm = L.mat_wood('Stuhlholz', c=(0.08, 0.04, 0.02))
tables = [(0, 0.0), (-3.2, 0.5), (3.2, -0.4), (-3.5, 4.2), (3.0, 4.0), (0.2, 4.5), (-5.0, -3.5), (5.0, -3.2)]
for i, (x, y) in enumerate(tables):
    bm = bmesh.new(); L.bm_cyl(bm, (x, y, 0.74), 0.42, 0.42, 0.04, 28, 0); L.bm_cyl(bm, (x, y, 0), 0.05, 0.04, 0.74, 10, 1); L.bm_cyl(bm, (x, y, 0), 0.25, 0.25, 0.04, 16, 1)
    L.obj_from_bm(bm, f'Tisch{i}', [marble, M['iron']])
    bp = L.plane(1, (x, y, 0.782), board_m, f'Brett{i}'); bp.scale = (0.4, 0.4, 1); bp.rotation_euler.z = 0.04 * i
    for sy in (-1, 1):
        bm = bmesh.new(); L.bm_box(bm, (x, y + sy * 0.62, 0.45), (0.42, 0.42, 0.05), 0); L.bm_box(bm, (x, y + sy * 0.84, 0.75), (0.42, 0.04, 0.6), 0)
        for ox in (-0.18, 0.18):
            for oy in (-0.18, 0.18): L.bm_box(bm, (x + ox, y + sy * 0.62 + oy, 0.22), (0.03, 0.03, 0.45), 0)
        L.obj_from_bm(bm, f'Stuhl{i}{sy}', [chairm])
        if i > 0 and rr.random() < 0.85:
            person((x, y + sy * 0.62, 0.0), 0 if sy < 0 else PI, rr.choice([(0.03, 0.03, 0.035), (0.05, 0.035, 0.025), (0.02, 0.025, 0.04)]),
                   hair=rr.choice([(0.03, 0.025, 0.02), (0.15, 0.12, 0.08), (0.2, 0.2, 0.2)]), beard=rr.random() < 0.5, name=f'Gast{i}{sy}')
# Schachfiguren auf dem eigenen Tisch
piece_w = L.mat_simple('Elfenbein', (0.7, 0.64, 0.52), rough=0.3); piece_b = L.mat_simple('Ebenholz', (0.02, 0.018, 0.016), rough=0.25)
sq = 0.4 / 8
def piece(file, rank, kind, white):
    x = (file - 3.5) * sq; y = (rank - 3.5) * sq
    bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.016, 0.016, 0.008, 16, 0)
    h = {'p': 0.03, 'r': 0.04, 'n': 0.042, 'b': 0.048, 'q': 0.056, 'k': 0.062}[kind]
    L.bm_cyl(bm, (0, 0, 0.008), 0.011, 0.007, h - 0.012, 12, 0)
    sp = bmesh.ops.create_uvsphere(bm, u_segments=10, v_segments=6, radius=0.009 if kind == 'p' else 0.011)
    for v in sp['verts']: v.co.z += h - 0.002
    if kind == 'k': L.bm_box(bm, (0, 0, h + 0.012), (0.004, 0.004, 0.016), 0); L.bm_box(bm, (0, 0, h + 0.012), (0.012, 0.004, 0.004), 0)
    ob = L.obj_from_bm(bm, f'Figur{file}{rank}', [piece_w if white else piece_b])
    for p in ob.data.polygons: p.use_smooth = True
    ob.location = (x, y, 0.785)
    return ob
pcs = {}
setup = [('r', 0), ('n', 1), ('b', 2), ('q', 3), ('k', 4), ('b', 5), ('n', 6), ('r', 7)]
for kind, f in setup:
    pcs[(f, 0)] = piece(f, 0, kind, True); pcs[(f, 7)] = piece(f, 7, kind, False)
for f in range(8):
    if f not in (4, 3): pcs[(f, 1)] = piece(f, 1, 'p', True)
    if f != 4: pcs[(f, 6)] = piece(f, 6, 'p', False)
pcs[(4, 3)] = piece(4, 3, 'p', True); pcs[(4, 4)] = piece(4, 4, 'p', False); pcs[(3, 3)] = piece(3, 3, 'p', True)
# Marx zieht den Springer (b8 -> c6), hebt ihn an
kn = pcs[(1, 7)]; p0 = kn.location.copy(); p1 = Vector(((2 - 3.5) * sq, (5 - 3.5) * sq, 0.785))
key(kn, 1, loc=p0); key(kn, 112, loc=p0); key(kn, 120, loc=p0 + Vector((0, 0, 0.06))); key(kn, 130, loc=p1 + Vector((0, 0, 0.06))); key(kn, 136, loc=p1)
hand = bpy.data.objects.new('Marxhand', None); L.link(hand)
bpy.ops.mesh.primitive_uv_sphere_add(radius=0.045, segments=16, ring_count=10); hb = bpy.context.object; hb.scale = (1.0, 1.3, 0.6); hb.data.materials.append(M['skin']); hb.parent = hand
for p in hb.data.polygons: p.use_smooth = True
rest = Vector((0.17, 0.1, 0.81)); up = Vector((0, 0, 0.07))
key(hand, 1, loc=rest); key(hand, 100, loc=rest); key(hand, 112, loc=p0 + up); key(hand, 120, loc=p0 + up * 1.85); key(hand, 130, loc=p1 + up * 1.85); key(hand, 136, loc=p1 + up); key(hand, 150, loc=rest)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.06, 0.05, 1.0, 14, 0)
for v in bm.verts: v.co = Vector((v.co.x, v.co.z, v.co.y))
arm = L.obj_from_bm(bm, 'Marxarm', [L.mat_simple('Marxarm_rock', (0.018, 0.018, 0.02), rough=0.9, noise=0.3, noise_scale=30)])
for p in arm.data.polygons: p.use_smooth = True
arm.location = (0.22, 0.6, 1.0)
cn = arm.constraints.new('STRETCH_TO'); cn.target = hand; cn.rest_length = 1.0; cn.volume = 'NO_VOLUME'
marx = person((0, 0.62, 0.0), PI, (0.018, 0.018, 0.02), hair=(0.025, 0.022, 0.02), beard=True, name='Marx', bushy=True, hands=(1,))
L.drv(marx, 'rotation_euler', f'{PI:.4f}+0.03*sin(frame*0.05)', 2)
# Kaffee, Zeitungen, Gaskronleuchter, Rauch
bm = bmesh.new()
for (x, y) in ((0.3, -0.25), (-0.32, 0.22)):
    L.bm_cyl(bm, (x, y, 0.76), 0.06, 0.06, 0.008, 16, 0); L.bm_cyl(bm, (x, y, 0.768), 0.035, 0.03, 0.06, 16, 0)
L.obj_from_bm(bm, 'Tassen', [L.mat_simple('Porzellan', (0.75, 0.73, 0.68), rough=0.15)])
for (x, y) in ((0, 1.5), (0, -2.8), (-4, 2.5), (4, 2.5)):
    bm = bmesh.new(); L.bm_cyl(bm, (x, y, H - 1.2), 0.015, 0.015, 1.1, 6, 0); L.bm_cyl(bm, (x, y, H - 1.3), 0.5, 0.5, 0.04, 20, 0)
    for k in range(8):
        a = k / 8 * 2 * PI; L.bm_box(bm, (x + 0.5 * math.cos(a), y + 0.5 * math.sin(a), H - 1.2), (0.03, 0.03, 0.15), 0)
    L.obj_from_bm(bm, f'Leuchter{x}{y}', [gold])
    for k in range(8):
        a = k / 8 * 2 * PI
        bpy.ops.mesh.primitive_uv_sphere_add(radius=0.035, location=(x + 0.5 * math.cos(a), y + 0.5 * math.sin(a), H - 1.06))
        bpy.context.object.data.materials.append(L.mat_emit('Gasflamme', (1.0, 0.62, 0.28), 14))
    li = L.point((x, y, H - 1.1), energy=1100, color=(1.0, 0.62, 0.3), size=0.5, shadow=True, name='Kronleuchter'); L.flicker(li, 1100, amp=0.05, speed=0.3, seed=int(x + y))
L.fog_box((0, 1, H / 2), (X1 - X0, Y1 - Y0, H), density=0.011, color=(0.9, 0.78, 0.62), name='Tabakrauch')
L.area((0, Y0 + 0.3, 2.5), (0, 2, 1), energy=170, size=4, color=(0.7, 0.75, 0.9), shadow=False, name='Fenster')
# hohe Fenster zur Rue Saint-Honoré hinter Marx (Gegenlicht)
winm = L.mat_emit('Fensterlicht', (0.62, 0.68, 0.8), 2.2); frm = L.mat_wood('Fensterholz', c=(0.05, 0.03, 0.02))
for wx in (-4.2, 0.0, 4.2):
    bm = bmesh.new(); L.bm_box(bm, (wx, Y1 - 0.02, 2.5), (1.7, 0.02, 2.8), 0); L.obj_from_bm(bm, f'Fenster{wx}', [winm])
    bm = bmesh.new()
    for k in (-1, 0, 1): L.bm_box(bm, (wx + k * 0.57, Y1 - 0.05, 2.5), (0.06, 0.05, 2.8), 0)
    for k in range(5): L.bm_box(bm, (wx, Y1 - 0.05, 1.1 + k * 0.7), (1.75, 0.05, 0.06), 0)
    L.obj_from_bm(bm, f'Sprossen{wx}', [frm])
    L.area((wx, Y1 - 0.4, 2.5), (wx, 0, 1.2), energy=420, size=1.8, color=(0.7, 0.76, 0.9), shadow=True, name=f'Tageslicht{wx}')
L.area((0, -1.5, H - 0.3), (0, 0, 0.7), energy=90, size=3, color=(1.0, 0.75, 0.5), shadow=False, name='Fuelle')
c = L.camera(lens=26, name='c23'); cams['c23'] = c
L.cam_path(c, [(1, (1.5, -5.2, 1.68), (0.0, 0.6, 1.1)), (40, (0.8, -2.6, 1.66), (0, 0.6, 1.0)),
               (70, (0.15, -1.2, 1.62), (0, 0.62, 1.2)), (95, (0.0, -0.75, 1.22), (0, 0.6, 1.2)),
               (112, (0.0, -0.72, 1.18), (0, 0.1, 0.8)), (140, (0.0, -0.7, 1.18), (-0.05, 0.25, 0.8)),
               (150, (0.0, -0.74, 1.24), (0, 0.3, 0.92)), (210, (0.0, -0.75, 1.25), (0, 0.32, 0.93))], bob=0.012, bob_freq=1.6, sway=0.01)

# ================================================================ c24 · Druckerei, 46 Liverpool Street, Februar 1848
PX = 200.0
L.plane(1, (PX, 0, 0), L.mat_planks('Werkstattboden', c=(0.08, 0.06, 0.045), w=0.24), 'Druckboden', scale_xy=(12, 12))
bm = bmesh.new()
for (cx, cy, sx, sy) in ((PX, -6, 12, 0.3), (PX, 6, 12, 0.3), (PX - 6, 0, 0.3, 12), (PX + 6, 0, 0.3, 12)): L.bm_box(bm, (cx, cy, 1.75), (sx, sy, 3.5), 0)
L.bm_box(bm, (PX, 0, 3.6), (12, 12, 0.2), 0)
for x in range(-5, 6, 2): L.bm_box(bm, (PX + x, 0, 3.35), (0.25, 12, 0.3), 1)
L.obj_from_bm(bm, 'Werkstatt', [L.mat_plaster('Werkstattputz', c=(0.35, 0.3, 0.24), stain=0.6), L.mat_wood('Balken2', c=(0.06, 0.04, 0.03))])
iron = L.mat_simple('Gusseisen', (0.03, 0.03, 0.032), rough=0.4, metal=0.8, noise=0.4)
# Columbia-Handpresse (stilisiert): Rahmen, Tiegel, Hebel, Karren mit Satz
PR = Vector((PX, 1.0, 0))
bm = bmesh.new()
for sx in (-0.55, 0.55): L.bm_box(bm, (PR.x + sx, PR.y, 1.0), (0.14, 0.3, 2.0), 0)
L.bm_box(bm, (PR.x, PR.y, 2.05), (1.4, 0.36, 0.22), 0); L.bm_box(bm, (PR.x, PR.y + 0.2, 0.75), (1.0, 2.6, 0.12), 0)
sp = bmesh.ops.create_uvsphere(bm, u_segments=16, v_segments=10, radius=0.16)
for v in sp['verts']: v.co += Vector((PR.x, PR.y, 2.3))
L.obj_from_bm(bm, 'Pressenrahmen', [iron])
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.8, 0.6, 0.06), 0); L.bm_cyl(bm, (0, 0, 0.03), 0.05, 0.05, 0.9, 10, 0)
platen = L.obj_from_bm(bm, 'Tiegel', [iron]); platen.location = (PR.x, PR.y, 1.05)
bed = L.text_plane(os.path.join(T, 'manifest.png'), 0.36, (PR.x, PR.y, 0.82), rot=(0, 0, 0), name='Satzbild', rough=0.3, tint=(0.25, 0.25, 0.27))
lever_p = bpy.data.objects.new('Hebelachse', None); lever_p.location = (PR.x + 0.62, PR.y, 1.75); L.link(lever_p)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.025, 0.02, 1.1, 10, 0); lv = L.obj_from_bm(bm, 'Hebel', [iron]); lv.parent = lever_p; lv.rotation_euler = (0, PI / 2 - 0.15, 0)
for f, a, z in ((200, 0, 1.05), (240, 0, 1.05), (252, -0.9, 0.86), (262, -0.9, 0.86), (274, 0, 1.05)):
    lever_p.rotation_euler = (0, 0, -a); lever_p.keyframe_insert('rotation_euler', frame=f); platen.location.z = z; platen.keyframe_insert('location', frame=f, index=2)
printer = L.walker((PR.x + 0.95, PR.y - 0.7, 0), (PR.x + 0.95001, PR.y - 0.70001, 0), 1, 2, hat='cap', name='Drucker', amp=0.0, coat=(0.07, 0.06, 0.05))
printer.rotation_euler.z = 0.6
for ch in printer.children:
    if '_arm-1' in ch.name or '_arm1' in ch.name:
        L.drv(ch, 'rotation_euler', '-1.3+0.8*(frame>240)*(frame<274)*sin(min(1,max(0,(frame-240)/12))*1.57)', 0)
# fertiger Bogen hebt sich und kommt zur Kamera
sheet = L.text_plane(os.path.join(T, 'manifest.png'), 0.36, (PR.x, PR.y, 0.83), name='Bogen', rough=0.8)
key(sheet, 200, loc=(PR.x, PR.y, 0.83), rot=(0, 0, 0)); key(sheet, 278, loc=(PR.x, PR.y, 0.83), rot=(0, 0, 0))
key(sheet, 292, loc=(PR.x - 0.1, PR.y - 0.6, 1.25), rot=(1.0, 0, 0)); key(sheet, 305, loc=(PR.x - 0.02, PR.y - 1.05, 1.52), rot=(1.35, 0, 0)); key(sheet, 380, loc=(PR.x - 0.02, PR.y - 1.07, 1.53), rot=(1.38, 0, 0.01))
# Setzkasten, Papierstapel, Lampe, Fenster
bm = bmesh.new()
for x in (-4.5, -3.0):
    L.bm_box(bm, (PX + x, -5.5, 1.1), (1.3, 0.6, 1.0), 0)
    for k in range(5): L.bm_box(bm, (PX + x, -5.2, 0.75 + k * 0.17), (1.25, 0.03, 0.02), 0)
L.bm_box(bm, (PX - 2.5, 2.5, 0.5), (0.8, 0.6, 1.0), 0)
L.obj_from_bm(bm, 'Setzkaesten', [L.mat_wood('Kastenholz', c=(0.12, 0.08, 0.05))])
bm = bmesh.new(); L.bm_box(bm, (PX - 2.5, 2.5, 1.1), (0.6, 0.45, 0.2), 0); L.obj_from_bm(bm, 'Papierstapel', [L.mat_simple('Papier', (0.62, 0.58, 0.48), rough=0.9)])
ll = L.point((PR.x - 0.4, PR.y - 0.6, 2.2), energy=520, color=(1.0, 0.6, 0.28), size=0.06, shadow=True, name='Werkstattlampe'); L.flicker(ll, 520, amp=0.08, speed=0.5)
bm = bmesh.new(); L.bm_cyl(bm, (PR.x - 0.4, PR.y - 0.6, 2.1), 0.07, 0.05, 0.2, 14, 0); L.obj_from_bm(bm, 'Lampenglas', [L.mat_emit('Lampe', (1.0, 0.6, 0.25), 9)])
L.area((PX - 5.8, 0, 2.2), (PX, 0, 1), energy=700, size=2.5, color=(0.6, 0.68, 0.85), shadow=True, name='Wintertag')
L.area((PX + 0.5, -2, 3.3), (PX + 0.5, -2, 0), energy=500, size=4, color=(1.0, 0.8, 0.6), shadow=False, name='Deckenlicht')
L.point((PX + 0.6, -1.0, 3.0), energy=300, color=(1.0, 0.65, 0.35), size=0.1, shadow=True, name='Leinenlampe')
L.fog_box((PX, 0, 1.8), (12, 12, 3.6), density=0.008, color=(0.85, 0.8, 0.7), name='Druckerluft')
L.motes((PX, 0, 1.6), (5, 5, 2), count=120, r=0.0025, strength=0.25, name='Papierstaub')
c = L.camera(lens=26, name='c24'); cams['c24'] = c
L.cam_path(c, [(200, (PR.x - 1.6, PR.y - 4.6, 1.66), (PR.x, PR.y, 1.3)), (240, (PR.x - 0.9, PR.y - 2.6, 1.64), (PR.x + 0.3, PR.y, 1.25)),
               (262, (PR.x - 0.6, PR.y - 2.1, 1.62), (PR.x + 0.2, PR.y, 1.0)), (290, (PR.x - 0.2, PR.y - 1.75, 1.62), (PR.x - 0.05, PR.y - 0.8, 1.3)),
               (320, (PR.x - 0.04, PR.y - 1.62, 1.6), (PR.x - 0.02, PR.y - 1.07, 1.53)), (380, (PR.x - 0.04, PR.y - 1.63, 1.6), (PR.x - 0.02, PR.y - 1.07, 1.535))],
           bob=0.008, sway=0.008)

# ================================================================ c25 · Trockenleinen mit frischen Bögen
for j in range(5):
    y = -3.8 + j * 1.0
    bm = bmesh.new(); v = L.bm_cyl(bm, (0, 0, 0), 0.004, 0.004, 10, 6, 0)
    for vv in v: vv.co = Vector((vv.co.z + PX - 5, vv.co.y + y, vv.co.x + 2.7))
    L.obj_from_bm(bm, f'Leine{j}', [M['iron']])
    for i in range(9):
        x = PX - 4.6 + i * 1.05 + rr.uniform(-0.1, 0.1)
        fn = 'manifest.png' if ((i + j) % 3 == 0 or (j == 3 and i == 5)) else 'druckbogen.png'
        if j == 3 and i == 5: SX = x
        sh = L.text_plane(os.path.join(T, fn), 0.4, (x, y, 2.42), rot=(PI / 2, 0, rr.uniform(-0.05, 0.05)), name=f'Haengebogen{j}{i}', rough=0.85)
        L.drv(sh, 'rotation_euler', f'{PI / 2:.4f}+0.07*sin(frame*0.06+{i + j * 3})', 0)
c = L.camera(lens=24, name='c25'); cams['c25'] = c
L.cam_path(c, [(400, (PX + 0.5, -5.5, 1.6), (PX + 0.5, 0, 2.1)), (470, (PX + 0.55, -3.2, 1.62), (PX + 0.55, 1, 2.3)),
               (530, (PX + 0.6, -1.75, 1.68), (SX, -0.8, 2.4)), (550, (PX + 0.6, -1.7, 1.72), (SX, -0.8, 2.42)), (610, (PX + 0.6, -1.69, 1.72), (SX, -0.8, 2.43))],
           bob=0.016, bob_freq=1.5, sway=0.01)

CLIPS = {'c23': (1, 150, 210), 'c24': (200, 320, 380), 'c25': (400, 550, 610)}
L.run_clips(CLIPS, cams)
