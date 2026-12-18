# Engels' Arbeitszimmer, Manchester, Nacht – zentrales Set (Ich-Perspektive am Schreibtisch)
# c08 Notizbuch/Prophezeiungen · c09 drei Kapitel · c17 Urteil-Schleife · c18 Fenster · c19 Briefe
# c20 Buch öffnet sich · c22 Dominosteine · c27 Kontobuch £350 · c30 Zeitungen 1857 · c34 Gesetze + Siegel · c36 Münzstapel
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, random, bmesh
from mathutils import Vector
import lib as L
L.NOISE_MONO = True

T = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
sc = L.reset()
L.world(sky=((0.30, 0.11, 0.04), (0.006, 0.008, 0.014)), strength=1.0, zr=(-0.03, 0.22))
M = L.mats()
rr = random.Random(45)
PI = math.pi

# ---------------------------------------------------------------- Raum
X0, X1, Y0, Y1, H = -2.6, 2.6, -2.6, 1.6, 3.1
DZ = 0.78                                     # Schreibtischhöhe
paper_w = L.mat_plaster('Tapete', c=(0.20, 0.23, 0.17), stain=0.25, scale=2.5)
wains = L.mat_wood('Taefelung', c=(0.10, 0.055, 0.03), scale=3.0)
floor = L.mat_planks('Dielen', c=(0.12, 0.07, 0.04), w=0.18)
ceil = L.mat_plaster('DeckePutz', c=(0.30, 0.27, 0.22), stain=0.0, scale=1.5)
desk_m = L.mat_wood('Mahagoni', c=(0.14, 0.05, 0.025), scale=1.6)
leather = L.mat_simple('Leder', (0.06, 0.09, 0.05), rough=0.55, noise=0.5, noise_scale=40)
brass = L.mat_simple('Messing', (0.55, 0.36, 0.12), rough=0.28, metal=1.0, noise=0.3)
steel = L.mat_simple('Stahl', (0.35, 0.36, 0.38), rough=0.3, metal=1.0, noise=0.4, noise_scale=20)
cream = L.mat_simple('Papier', (0.62, 0.56, 0.44), rough=0.85, noise=0.3, noise_scale=12)
cloth = L.mat_simple('Vorhang', (0.16, 0.025, 0.02), rough=0.95, noise=0.6, noise_scale=6)

L.plane(1, (0, (Y0 + Y1) / 2, 0), floor, 'Boden', scale_xy=(X1 - X0, Y1 - Y0))
bm = bmesh.new(); L.bm_box(bm, (0, (Y0 + Y1) / 2, H + 0.1), (X1 - X0 + 1, Y1 - Y0 + 1, 0.2), 0); L.obj_from_bm(bm, 'Decke', [ceil])
# Wände mit Fensteröffnung in +y
bm = bmesh.new(); TW = 0.4
WX0, WX1, WZ0, WZ1 = -0.75, 0.75, 0.95, 2.45
L.bm_box(bm, (0, Y0 - TW / 2, H / 2), (X1 - X0 + 2 * TW, TW, H), 0)
L.bm_box(bm, (X0 - TW / 2, (Y0 + Y1) / 2, H / 2), (TW, Y1 - Y0, H), 0)
L.bm_box(bm, (X1 + TW / 2, (Y0 + Y1) / 2, H / 2), (TW, Y1 - Y0, H), 0)
yc = Y1 + TW / 2
for (a, b, z0, z1) in ((X0 - TW, WX0, 0, H), (WX1, X1 + TW, 0, H), (WX0, WX1, 0, WZ0), (WX0, WX1, WZ1, H)):
    L.bm_box(bm, ((a + b) / 2, yc, (z0 + z1) / 2), (b - a, TW, z1 - z0), 0)
L.obj_from_bm(bm, 'Waende', [paper_w])
# Täfelung + Fußleiste + Bilderleiste
bm = bmesh.new()
for (cx, cy, sx, sy) in ((0, Y0 + 0.02, X1 - X0, 0.04), (X0 + 0.02, (Y0 + Y1) / 2, 0.04, Y1 - Y0), (X1 - 0.02, (Y0 + Y1) / 2, 0.04, Y1 - Y0),
                         ((X0 + WX0) / 2, Y1 - 0.02, WX0 - X0, 0.04), ((X1 + WX1) / 2, Y1 - 0.02, X1 - WX1, 0.04), (0, Y1 - 0.02, WX1 - WX0, 0.04)):
    L.bm_box(bm, (cx, cy, 0.5), (sx, sy, 1.0), 0)
    L.bm_box(bm, (cx, cy, 1.02), (sx + 0.03, sy + 0.03, 0.05), 0)
    L.bm_box(bm, (cx, cy, 2.55), (sx, sy + 0.02, 0.04), 0)
L.obj_from_bm(bm, 'Taefelung', [wains])
# Fensterrahmen, Sprossen, Sims, Vorhänge
bm = bmesh.new(); fy = Y1 + 0.18
for x in (WX0 + 0.03, 0.0, WX1 - 0.03): L.bm_box(bm, (x, fy, (WZ0 + WZ1) / 2), (0.06, 0.06, WZ1 - WZ0), 0)
for z in (WZ0 + 0.03, WZ0 + (WZ1 - WZ0) / 3, WZ0 + 2 * (WZ1 - WZ0) / 3, WZ1 - 0.03): L.bm_box(bm, (0, fy, z), (WX1 - WX0, 0.05, 0.04), 0)
for x in (-0.375, 0.375): L.bm_box(bm, (x, fy, (WZ0 + WZ1) / 2), (0.03, 0.04, WZ1 - WZ0), 0)
L.bm_box(bm, (0, Y1 - 0.05, WZ0 - 0.03), (WX1 - WX0 + 0.25, 0.3, 0.06), 0)
L.obj_from_bm(bm, 'Fensterrahmen', [M['door']])
for side in (-1, 1):
    bm = bmesh.new()
    for i in range(7):
        x = side * (WX1 + 0.12) + side * (i - 3) * 0.05
        L.bm_box(bm, (x, Y1 - 0.12 + 0.03 * math.sin(i * 1.7), 1.45), (0.07, 0.08, 2.75), 0)
    cu = L.obj_from_bm(bm, 'Vorhang', [cloth]); L._soft(cu, 0.03)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, -1.2), 0.02, 0.02, 2.4, 8, 0); ob = L.obj_from_bm(bm, 'Stange', [brass]); ob.rotation_euler = (0, PI / 2, 0); ob.location = (0, Y1 - 0.12, 2.82)

# Bücherregal an -x, Kamin an +x
bm = bmesh.new(); shelf_x = X0 + 0.2
L.bm_box(bm, (shelf_x, -1.0, 1.2), (0.36, 1.8, 0.04), 0)
for z in (0.02, 0.45, 0.9, 1.35, 1.8, 2.25): L.bm_box(bm, (shelf_x, -1.0, z), (0.36, 1.8, 0.03), 0)
for y in (-1.9, -0.1): L.bm_box(bm, (shelf_x, y, 1.2), (0.36, 0.04, 2.4), 0)
L.obj_from_bm(bm, 'Regal', [desk_m])
bookm = [L.mat_simple(f'Einband{i}', c, rough=0.6, noise=0.4, noise_scale=30) for i, c in enumerate(
    [(0.12, 0.03, 0.02), (0.03, 0.06, 0.04), (0.05, 0.04, 0.03), (0.14, 0.1, 0.05), (0.03, 0.03, 0.06), (0.2, 0.16, 0.1)])]
bm = bmesh.new()
for z in (0.05, 0.48, 0.93, 1.38, 1.83):
    y = -1.86
    while y < -0.2:
        t = rr.uniform(0.025, 0.06); hh = rr.uniform(0.25, 0.38)
        b = rr.random()
        L.bm_box(bm, (shelf_x + 0.02, y + t / 2, z + hh / 2), (0.24, t, hh), rr.randrange(6))
        y += t + 0.003
L.obj_from_bm(bm, 'Buecher', bookm)
# Kaminofen mit Glut
bm = bmesh.new(); kx = X1 - 0.3
L.bm_box(bm, (kx, -1.1, 0.55), (0.5, 1.4, 1.1), 0); L.bm_box(bm, (kx - 0.02, -1.1, 1.13), (0.6, 1.6, 0.06), 0)
L.obj_from_bm(bm, 'Kamin', [L.mat_simple('Marmor', (0.08, 0.075, 0.07), rough=0.3, noise=0.8, noise_scale=4)])
bm = bmesh.new(); L.bm_box(bm, (kx - 0.24, -1.1, 0.35), (0.04, 0.7, 0.5), 0); L.obj_from_bm(bm, 'Kaminloch', [L.mat_simple('Russ', (0.005, 0.005, 0.005), rough=0.9)])
bm = bmesh.new(); L.bm_box(bm, (kx - 0.2, -1.1, 0.16), (0.12, 0.55, 0.1), 0); L.obj_from_bm(bm, 'Glut', [L.mat_molten('KaminGlut', scale=8, strength=6, speed=0.3)])
kg = L.point((kx - 0.45, -1.1, 0.35), energy=35, color=(1.0, 0.35, 0.1), size=0.2, shadow=True, name='Kaminlicht'); L.flicker(kg, 35, amp=0.3, speed=0.7, seed=2)

# Möbel an der Fensterwand (Poly Haven, CC0): Standuhr, Schrank mit Leuchtern, Bücher auf dem Sims
try:
    tnt = (0.6, 0.5, 0.42)
    L.ph_obj('vintage_grandfather_clock_01', (-1.55, Y1 - 0.28, 0), (0, 0, PI), 1.0, name='Standuhr', tint=tnt)
    L.ph_obj('GothicCabinet_01', (1.78, Y1 - 0.42, 0), (0, 0, PI), 0.75, name='Schrank', tint=tnt)
    L.ph_obj('brass_candleholders', (1.78, Y1 - 0.5, 2.36 * 0.75), (0, 0, PI), 0.55, name='Leuchter', tint=(0.8, 0.7, 0.55))
    L.ph_obj('book_encyclopedia_set_01', (-0.3, Y1 - 0.12, WZ0), (0, 0, PI), 0.75, name='Simsbuecher', tint=tnt)
    L.ph_obj('ArmChair_01', (-1.75, 0.45, 0), (0, 0, -2.2), 1.0, name='Sessel', tint=tnt)
except Exception as e:
    print('PH Zimmer', e)

# ---------------------------------------------------------------- Schreibtisch
bm = bmesh.new()
L.bm_box(bm, (0, 0.05, DZ - 0.025), (1.9, 1.05, 0.05), 0)
for x in (-0.85, 0.85):
    for y in (-0.38, 0.48): L.bm_box(bm, (x, y, (DZ - 0.05) / 2), (0.07, 0.07, DZ - 0.05), 0)
L.bm_box(bm, (-0.62, 0.05, DZ - 0.2), (0.5, 0.95, 0.3), 0); L.bm_box(bm, (0.62, 0.05, DZ - 0.2), (0.5, 0.95, 0.3), 0)
desk = L.obj_from_bm(bm, 'Schreibtisch', [desk_m]); L._soft(desk, 0.008)
bm = bmesh.new(); L.bm_box(bm, (0, -0.05, DZ + 0.002), (1.2, 0.72, 0.004), 0); L.obj_from_bm(bm, 'Schreibunterlage', [leather])
# Tintenfass + Feder
bm = bmesh.new(); L.bm_cyl(bm, (0.62, 0.28, DZ), 0.04, 0.035, 0.06, 16, 0); L.bm_cyl(bm, (0.62, 0.28, DZ + 0.06), 0.018, 0.018, 0.015, 12, 1)
ob = L.obj_from_bm(bm, 'Tintenfass', [L.mat_simple('Tintenglas', (0.01, 0.012, 0.02), rough=0.05), brass]); L._soft(ob, 0.004)
quill_m = L.mat_simple('Feder', (0.75, 0.72, 0.65), rough=0.6, noise=0.4, noise_scale=80)
def quill(loc, rot):
    """Gänsekiel: Schaft (Kiel) als durchgehende Achse entlang x, Fahne asymmetrisch mit eingerissenen Ästen, Spitze geschnitten."""
    bm = bmesh.new(); rq = random.Random(int(loc[0] * 1000))
    n, m = 34, 5
    x0, x1 = -0.03, 0.16                      # Fahne von x0 bis x1, Spule (blank) von -0.13 bis x0
    rows = []
    for i in range(n + 1):
        u = i / n; x = x0 + (x1 - x0) * u
        env = math.sin(math.pi * min(1.0, u * 1.15)) ** 0.7
        wl, wr = 0.012 * env, 0.022 * env      # schmale und breite Seite
        if rq.random() < 0.18: wr *= rq.uniform(0.55, 0.8)   # eingerissene Äste
        if rq.random() < 0.12: wl *= rq.uniform(0.6, 0.85)
        row = []
        for j in range(m + 1):
            s = -1 + 2 * j / m
            y = s * (wr if s > 0 else wl)
            z = 0.004 * (1 - s * s) + 0.006 * u * u          # leichte Wölbung, Spitze biegt nach oben
            row.append(bm.verts.new((x + 0.012 * abs(s) * env, y, z)))
        rows.append(row)
    for i in range(n):
        for j in range(m):
            bm.faces.new([rows[i][j], rows[i + 1][j], rows[i + 1][j + 1], rows[i][j + 1]])
    # Kiel: konische Röhre von der geschnittenen Spitze bis ans Fahnenende
    r = bmesh.ops.create_cone(bm, cap_ends=True, segments=8, radius1=0.0032, radius2=0.0008, depth=0.29)
    for v in r['verts']:
        z = v.co.z; v.co = Vector((z + 0.015, v.co.y, v.co.x + 0.004 + 0.006 * ((z + 0.145) / 0.29) ** 2))
    r = bmesh.ops.create_cone(bm, cap_ends=True, segments=8, radius1=0.0002, radius2=0.0032, depth=0.016)   # Schreibspitze
    for v in r['verts']:
        z = v.co.z; v.co = Vector((z - 0.138, v.co.y, v.co.x + 0.004))
    ob = L.obj_from_bm(bm, 'Feder', [quill_m])
    for p in ob.data.polygons: p.use_smooth = True
    sol = ob.modifiers.new('d', 'SOLIDIFY'); sol.thickness = 0.0006
    ob.location = loc; ob.rotation_euler = rot
    return ob
quill((0.675, 0.317, DZ + 0.18), (0.0, -1.1, 0.6))   # Spitze steckt im Tintenfass
# Kerze im Messingleuchter
CX, CY = -0.5, 0.36
bm = bmesh.new(); L.bm_cyl(bm, (CX, CY, DZ), 0.07, 0.07, 0.012, 20, 0); L.bm_cyl(bm, (CX, CY, DZ + 0.012), 0.012, 0.016, 0.09, 12, 0); L.bm_cyl(bm, (CX, CY, DZ + 0.1), 0.028, 0.02, 0.02, 16, 0)
L.obj_from_bm(bm, 'Leuchter', [brass])
bm = bmesh.new(); L.bm_cyl(bm, (CX, CY, DZ + 0.12), 0.016, 0.016, 0.13, 14, 0); L.obj_from_bm(bm, 'Kerze', [L.mat_simple('Wachs', (0.7, 0.62, 0.48), rough=0.4)])
bpy.ops.mesh.primitive_uv_sphere_add(radius=0.008, location=(CX, CY, DZ + 0.262)); fl = bpy.context.object; fl.scale = (1, 1, 2.4)
fl.data.materials.append(L.mat_emit('Flamme', (1.0, 0.62, 0.25), 40))
L.drv(fl, 'scale', '2.4+0.35*sin(frame*0.9)*sin(frame*0.37)', 2)
kl = L.point((CX, CY, DZ + 0.3), energy=7, color=(1.0, 0.55, 0.22), size=0.02, shadow=True, name='Kerzenlicht'); L.flicker(kl, 7, amp=0.18, speed=0.8, seed=5)
# Öllampe rechts hinten (Hauptlicht)
OX, OY = 0.78, 0.38
bm = bmesh.new(); L.bm_cyl(bm, (OX, OY, DZ), 0.075, 0.06, 0.03, 20, 0); L.bm_cyl(bm, (OX, OY, DZ + 0.03), 0.02, 0.025, 0.18, 14, 0); L.bm_cyl(bm, (OX, OY, DZ + 0.21), 0.06, 0.07, 0.08, 20, 0)
L.obj_from_bm(bm, 'Lampenfuss', [brass])
bm = bmesh.new(); L.bm_cyl(bm, (OX, OY, DZ + 0.29), 0.045, 0.03, 0.2, 20, 0, caps=False); g = L.obj_from_bm(bm, 'Lampenglas', [L.mat_emit('Lampenschein', (1.0, 0.58, 0.25), 6)])
bm = bmesh.new(); L.bm_cyl(bm, (OX, OY, DZ + 0.26), 0.16, 0.05, 0.12, 24, 0, caps=False); sh = L.obj_from_bm(bm, 'Lampenschirm', [L.mat_simple('Opal', (0.55, 0.42, 0.25), rough=0.4, emit=(1.0, 0.6, 0.3), emit_str=1.2)])
ol = L.point((OX, OY, DZ + 0.36), energy=40, color=(1.0, 0.6, 0.28), size=0.04, shadow=True, name='Oellampe'); L.flicker(ol, 40, amp=0.06, speed=0.4, seed=1)
# Bücherstapel, lose Blätter, Lineal
bm = bmesh.new(); z = DZ
for i, (w_, d_, t_) in enumerate(((0.26, 0.34, 0.05), (0.24, 0.32, 0.04), (0.22, 0.3, 0.06))):
    L.bm_box(bm, (-0.78 + 0.01 * i, 0.08, z + t_ / 2), (w_, d_, t_), i % 3, rot_z=0.05 * (i - 1)); z += t_
L.obj_from_bm(bm, 'Stapel', bookm[:3])
for i in range(4):
    bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.21, 0.29, 0.0015), 0); ob = L.obj_from_bm(bm, f'Blatt{i}', [cream])
    ob.location = (0.38 + 0.03 * i, -0.15 + 0.03 * i, DZ + 0.006 + 0.0016 * i); ob.rotation_euler = (0, 0, 0.3 + 0.2 * i)

# ---------------------------------------------------------------- Draußen: Manchester bei Nacht
GZ = -7.0
L.plane(1, (0, 120, GZ), L.mat_simple('Grund', (0.02, 0.018, 0.016), rough=0.6), 'Grund', scale_xy=(500, 260))
for i in range(140):
    y = rr.uniform(22, 170); x = rr.uniform(-0.9, 0.9) * (25 + y * 0.9); w_ = rr.uniform(8, 20); d_ = rr.uniform(7, 14); h_ = rr.uniform(4, 9) if y < 60 else rr.uniform(5, 14)
    bm = bmesh.new(); L.bm_box(bm, (x, y, GZ + h_ / 2), (w_, d_, h_), 0)
    L.bm_prism_roof(bm, (x, y, GZ + h_), w_, d_, 2.5, mi=1)
    L.obj_from_bm(bm, f'Haus{i}', [L.mat_facade(f'Fass{i % 4}', lit_str=1.6 + 0.6 * (i % 4), bias=0.62 + 0.04 * (i % 3)), M['slate']])
plumes = []
for (x, y, h) in ((-22, 44, 44), (-8, 70, 52), (14, 38, 40), (33, 80, 58), (52, 52, 46), (-48, 90, 50), (6, 120, 60), (70, 110, 55), (-70, 60, 42), (-30, 140, 62), (40, 150, 60)):
    ob, top = L.chimney_stack(x, y, h, r0=1.7, r1=1.0); ob.location.z = GZ
    t = (top[0], top[1], top[2] + GZ)
    plumes.append(L.smoke_plume(t, length=55, radius=6, wind=(1, 0.4, 0.22), density=0.35, color=(0.09, 0.06, 0.045), name=f'Fahne{len(plumes)}', speed=0.4))
for (x, y) in ((-20, 45), (15, 55), (40, 75), (-5, 95), (-55, 80), (20, 130)):
    L.point((x, y, GZ + 4), energy=30000, color=(1.0, 0.35, 0.1), size=4, name='Ofenglut')
L.fog_box((0, 70, 10), (260, 130, 40), density=0.006, color=(0.75, 0.55, 0.42), name='Stadtsmog')
L.rain((0, 4.5, 1.5), (8, 5, 6), count=1500, speed=8.0, length=0.35, strength=0.08, name='Regen')

# ---------------------------------------------------------------- Innenlicht + Luft
L.area((0, Y1 + 0.4, 1.8), (0, -0.5, 0.9), energy=45, size=1.4, color=(0.5, 0.6, 0.85), shadow=False, name='Fensterlicht')
L.point((0.2, -1.2, 2.4), energy=18, color=(0.9, 0.6, 0.35), size=1.5, name='Fuell')
L.fog_box((0, (Y0 + Y1) / 2, H / 2), (X1 - X0, Y1 - Y0, H), density=0.012, color=(0.9, 0.75, 0.6), name='Raumluft')
L.motes((0.3, 0.1, 1.3), (1.8, 1.2, 1.0), count=110, r=0.0016, strength=0.6, color=(1.0, 0.8, 0.55), name='Staub')


# ---------------------------------------------------------------- Hilfen
def vis(obs, f0, f1):
    for ob in (obs if isinstance(obs, (list, tuple)) else [obs]):
        for c in [ob] + list(ob.children_recursive):
            c.hide_render = True; c.keyframe_insert('hide_render', frame=0)
            c.hide_render = False; c.keyframe_insert('hide_render', frame=f0)
            c.hide_render = True; c.keyframe_insert('hide_render', frame=f1 + 1)


def empty(loc, name):
    e = bpy.data.objects.new(name, None); e.location = loc; L.link(e); return e


def parent(ch, pa):
    mw = ch.matrix_world.copy(); ch.parent = pa; ch.matrix_world = mw


def paper(img, w, loc, rotz=0.0, thick=0.0015, name='Papier', base=cream):
    """Blatt: dünne Box + Texturfläche obenauf, Ursprung in der Mitte unten."""
    e = empty(loc, name)
    bm = bmesh.new(); im = bpy.data.images.load(os.path.join(T, img), check_existing=True); h = w * im.size[1] / im.size[0]
    L.bm_box(bm, (0, 0, thick / 2), (w, h, thick), 0); b = L.obj_from_bm(bm, name + '_k', [base]); b.parent = e
    tp = L.text_plane(os.path.join(T, img), w, (0, 0, thick + 0.0004), name=name + '_t', rough=0.8); tp.parent = e
    e.rotation_euler = (0, 0, rotz)
    return e, h


def key(ob, f, loc=None, rot=None, scale=None):
    if loc is not None: ob.location = loc; ob.keyframe_insert('location', frame=f)
    if rot is not None: ob.rotation_euler = rot; ob.keyframe_insert('rotation_euler', frame=f)
    if scale is not None: ob.scale = scale; ob.keyframe_insert('scale', frame=f)


cams = {}
EYE = Vector((0.0, -0.78, 1.22))     # sitzend


# ================================================================ c08 · c17: Notizbuch mit den drei Prophezeiungen
nb, nbh = paper('notebook.png', 0.46, (0.0, -0.02, DZ + 0.004), rotz=0.03, thick=0.014, name='Notizbuch')
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0.002), (0.48, nbh + 0.02, 0.004), 0); cov = L.obj_from_bm(bm, 'NB_Einband', [leather]); cov.parent = nb
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0.0165), (0.006, nbh, 0.004), 0); sp_ = L.obj_from_bm(bm, 'NB_Falz', [L.mat_simple('Falz', (0.2, 0.17, 0.12), rough=0.9)]); sp_.parent = nb
f2 = quill((0.21, -0.12, DZ + 0.019), (0.0, 0.0, 2.3))
vis([nb, f2], 1, 520)
for ob in [nb, f2] + list(nb.children_recursive):   # in c09 (200-360) liegen dort Ziegel, Buch und Zahnrad
    ob.hide_render = True; ob.keyframe_insert('hide_render', frame=200)
    ob.hide_render = False; ob.keyframe_insert('hide_render', frame=361)

c = L.camera(lens=24, name='c08'); cams['c08'] = c
L.cam_path(c, [
    (1, EYE + Vector((0.02, 0.0, 0.03)), (0.6, 40, 9)),
    (34, EYE + Vector((0.0, 0.02, 0.02)), (-0.4, 40, 7)),
    (70, EYE + Vector((0.0, 0.12, -0.02)), (0.0, 0.6, 0.95)),
    (120, Vector((0.0, -0.42, 1.08)), (0.0, -0.02, DZ)),
    (180, Vector((0.0, -0.41, 1.075)), (0.005, -0.015, DZ)),
], sway=0.01)
c = L.camera(lens=38, name='c17'); cams['c17'] = c
L.cam_path(c, [(400, (-0.12, -0.3, 1.02), (-0.11, -0.01, DZ)), (440, (-0.1, -0.29, 1.0), (-0.1, 0.0, DZ)), (500, (-0.09, -0.285, 0.995), (-0.095, 0.0, DZ))], sway=0.006)

# ================================================================ c09: drei Kapitel – Ziegel · Notizbuch · Zahnrad
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0.035), (0.22, 0.105, 0.07), 0); brk = L.obj_from_bm(bm, 'Kap_Ziegel', [L.mat_brick('ZiegelProp', c1=(0.3, 0.1, 0.06), c2=(0.22, 0.08, 0.05), soot=0.9, soot_h=(-1, 3))])
L._soft(brk, 0.006); brk.location = (-0.36, 0.02, DZ); brk.rotation_euler = (0, 0, 0.25)
bm = bmesh.new()   # geschlossenes Buch: Deckel, Rücken, Buchblock mit Seitenkanten
L.bm_box(bm, (0, 0, 0.002), (0.152, 0.222, 0.004), 0); L.bm_box(bm, (0, 0, 0.022), (0.152, 0.222, 0.004), 0)
L.bm_box(bm, (-0.074, 0, 0.012), (0.008, 0.222, 0.024), 0)
L.bm_box(bm, (0.002, 0, 0.012), (0.144, 0.212, 0.016), 1)
bk = L.obj_from_bm(bm, 'Kap_Buch', [leather, L.mat_simple('Buchblock', (0.62, 0.56, 0.44), rough=0.9, noise=0.3, noise_scale=400)]); L._soft(bk, 0.0015)
bk.location = (0.0, 0.04, DZ); bk.rotation_euler = (0, 0, -0.12)
bkt = L.text_plane(os.path.join(T, 'buchdeckel.png'), 0.142, (0.003, 0, 0.0245), name='Kap_Buchtitel', rough=0.6); bkt.parent = bk   # Titel auf dem Deckel
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.075, 0.075, 0.025, 40, 0); L.bm_cyl(bm, (0, 0, -0.004), 0.025, 0.025, 0.033, 20, 0)
for i in range(18):
    a = 2 * PI * i / 18; L.bm_box(bm, (0.085 * math.cos(a), 0.085 * math.sin(a), 0.0125), (0.024, 0.014, 0.025), 0, rot_z=a)
cog = L.obj_from_bm(bm, 'Kap_Zahnrad', [steel]); L._soft(cog, 0.002)
cog.location = (0.36, 0.04, DZ + 0.004); L.drv(cog, 'rotation_euler', 'frame*0.012', 2)
vis([brk, bk, bkt, cog], 200, 360)
c = L.camera(lens=32, name='c09'); cams['c09'] = c
L.cam_path(c, [
    (200, (-0.52, -0.32, 0.98), (-0.36, 0.02, DZ + 0.02)),
    (240, (-0.3, -0.36, 0.99), (-0.2, 0.03, DZ + 0.02)),
    (270, (0.05, -0.38, 1.0), (0.05, 0.04, DZ + 0.02)),
    (300, (0.0, -0.62, 1.12), (0.0, 0.04, DZ)),
    (360, (0.0, -0.63, 1.125), (0.0, 0.05, DZ)),
], sway=0.008)

# ================================================================ c18: aufstehen, zum Fenster
c = L.camera(lens=22, name='c18'); cams['c18'] = c
L.cam_path(c, [
    (600, EYE, (0.0, 0.2, DZ)),
    (636, EYE + Vector((0.05, 0.05, 0.4)), (0.3, 6, 2.0)),
    (680, (0.22, 0.75, 1.64), (0.0, 30, 3.0)),
    (720, (0.06, 1.25, 1.66), (-6, 40, 6)),
    (780, (0.05, 1.27, 1.665), (-3, 40, 7)),
], bob=0.012, bob_freq=1.6, sway=0.012)

# ================================================================ c19: Briefe fallen auf den Tisch
letters = []
for i, (img, lx, ly, rz) in enumerate((('brief_barmen.png', -0.12, 0.08, 0.18), ('brief_bremen.png', 0.13, 0.12, -0.12),
                                       ('brief_berlin.png', -0.08, -0.12, -0.08), ('brief_manchester.png', 0.1, -0.08, 0.1))):
    e, _ = paper(img, 0.26, (0, 0, 0), name=f'Brief{i}', thick=0.002)
    fl_ = 812 + 16 * i
    z = DZ + 0.004 + 0.0025 * i
    key(e, 790, loc=(lx * 0.6, ly - 0.3, 1.75), rot=(0.5, 0.3, rz + 1.2))
    key(e, fl_ - 10, loc=(lx * 0.8, ly - 0.15, 1.2), rot=(0.25, 0.15, rz + 0.5))
    key(e, fl_, loc=(lx, ly, z), rot=(0, 0, rz))
    key(e, fl_ + 3, loc=(lx + 0.004, ly + 0.006, z), rot=(0, 0, rz + 0.02))
    vis(e, 790, 960); letters.append(e)
c = L.camera(lens=28, name='c19'); cams['c19'] = c
L.cam_path(c, [(800, (0.0, -0.5, 1.32), (0.0, 0.0, DZ)), (900, (0.0, -0.42, 1.25), (0.0, 0.01, DZ)), (960, (0.0, -0.415, 1.245), (0.005, 0.01, DZ))], sway=0.008)

# ================================================================ c20: Buch öffnet sich
BW, BH, BT = 0.22, 0.32, 0.035
BX, BY = 0.02, 0.0
bm = bmesh.new(); L.bm_box(bm, (BX, BY, DZ + 0.003), (BW, BH, 0.006), 0); L.bm_box(bm, (BX - BW / 2 - 0.004, BY, DZ + BT / 2), (0.008, BH, BT), 0)
back = L.obj_from_bm(bm, 'Buch_Ruecken', [L.mat_simple('Leinen', (0.1, 0.04, 0.03), rough=0.8, noise=0.5, noise_scale=60)])
bm = bmesh.new(); L.bm_box(bm, (BX + 0.002, BY, DZ + 0.006 + (BT - 0.012) / 2), (BW - 0.01, BH - 0.01, BT - 0.012), 0)
blk = L.obj_from_bm(bm, 'Buch_Block', [cream])
tpage = L.text_plane(os.path.join(T, 'titelblatt.png'), BW - 0.012, (BX + 0.002, BY, DZ + BT - 0.0055), name='Titelblatt', rough=0.85)
hinge = empty((BX - BW / 2, BY, DZ + BT - 0.006), 'Buch_Scharnier')
bm = bmesh.new(); L.bm_box(bm, (BW / 2, 0, 0.003), (BW, BH, 0.006), 0)
fc = L.obj_from_bm(bm, 'Buch_Deckel', [L.mat_simple('Leinen2', (0.1, 0.04, 0.03), rough=0.8, noise=0.5, noise_scale=60)]); fc.parent = hinge
ct = L.text_plane(os.path.join(T, 'buchdeckel.png'), BW, (BW / 2, 0, 0.0065), name='Deckeltitel', rough=0.6); ct.parent = hinge
key(hinge, 1000, rot=(0, 0, 0)); key(hinge, 1026, rot=(0, 0, 0)); key(hinge, 1040, rot=(0, -0.5, 0)); key(hinge, 1068, rot=(0, -PI + 0.04, 0))
vis([back, blk, tpage, hinge], 1000, 1160)
c = L.camera(lens=30, name='c20'); cams['c20'] = c
L.cam_path(c, [(1000, (0.06, -0.5, 1.2), (0.02, 0.0, DZ)), (1040, (0.05, -0.45, 1.16), (0.01, 0.0, DZ)), (1100, (0.03, -0.27, 1.12), (0.02, 0.01, DZ)), (1160, (0.03, -0.265, 1.115), (0.02, 0.012, DZ))], sway=0.007)

# ================================================================ c22: Dominokette – wachsende Steine, kippen nacheinander
dom_m = L.mat_simple('Lack', (0.015, 0.012, 0.01), rough=0.25)
heights = (0.1, 0.14, 0.19, 0.26, 0.35)
ys = (-0.38, -0.30, -0.19, -0.05, 0.14)
dt = 0
doms = []
start = 1218
for i, (hh, y) in enumerate(zip(heights, ys)):
    ww = hh * 600 / 1100; tt = hh * 0.17
    pv = empty((0.0, y + tt / 2, DZ + 0.004), f'Domino{i}')
    bm = bmesh.new(); L.bm_box(bm, (0, -tt / 2, hh / 2), (ww + 0.004, tt, hh), 0); b = L.obj_from_bm(bm, f'DominoK{i}', [dom_m]); L._soft(b, 0.002); b.parent = pv
    tp = L.text_plane(os.path.join(T, f'domino{i + 1}.png'), ww, (0, -tt - 0.0006, hh / 2), rot=(PI / 2, 0, 0), name=f'DominoT{i}', rough=0.35); tp.parent = pv
    dur = 13 * math.sqrt(hh / 0.1)
    endang = -math.radians(90 if i == 4 else 84)
    key(pv, 1190, rot=(0, 0, 0)); key(pv, int(start), rot=(0, 0, 0))
    key(pv, int(start + dur * 0.6), rot=(math.radians(-22), 0, 0)); key(pv, int(start + dur), rot=(endang, 0, 0))
    key(pv, int(start + dur) + 3, rot=(endang + math.radians(3), 0, 0)); key(pv, int(start + dur) + 6, rot=(endang, 0, 0))
    start += dur * 0.55
    doms.append(pv)
    vis(pv, 1190, 1380)
for pv in doms:
    for fcu in L._fcurves(pv.animation_data.action):
        if fcu.data_path == 'rotation_euler':
            for kp in fcu.keyframe_points: kp.interpolation = 'LINEAR'
c = L.camera(lens=34, name='c22'); cams['c22'] = c
L.cam_path(c, [
    (1200, (0.16, -0.82, 0.97), (0.0, -0.1, DZ + 0.12)),
    (1230, (0.15, -0.8, 0.98), (0.0, -0.08, DZ + 0.11)),
    (1290, (0.1, -0.55, 1.15), (0.0, 0.1, DZ)),
    (1320, (0.02, -0.08, 1.18), (0.0, 0.33, DZ)),
    (1380, (0.02, -0.07, 1.175), (0.0, 0.335, DZ)),
], sway=0.007)

# ================================================================ c27: Kontobuch – £350 Jahresrente für Marx
kb, kbh = paper('kontobuch.png', 0.52, (0.0, 0.0, DZ + 0.004), rotz=0.0, thick=0.012, name='Kontobuch')
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0.002), (0.54, kbh + 0.02, 0.004), 0); ob = L.obj_from_bm(bm, 'KB_Einband', [L.mat_simple('LederRot', (0.12, 0.03, 0.02), rough=0.5)]); ob.parent = kb
coins = []
coin_m = L.mat_simple('Gold', (0.75, 0.52, 0.18), rough=0.25, metal=1.0, noise=0.3, noise_scale=60)
bm = bmesh.new()
for i in range(7):
    L.bm_cyl(bm, (0.32 + rr.uniform(-0.01, 0.01), -0.12 + rr.uniform(-0.01, 0.01), DZ + 0.004 + 0.0032 * i), 0.0115, 0.0115, 0.0028, 24, 0)
for j in range(3):
    L.bm_cyl(bm, (0.36 + 0.03 * j, -0.05 + 0.02 * j, DZ + 0.004), 0.0115, 0.0115, 0.0028, 24, 0)
coins.append(L.obj_from_bm(bm, 'Muenzen27', [coin_m]))
f3 = quill((0.3, 0.16, DZ + 0.017), (0.0, 0.0, 2.6))
vis([kb, coins[0], f3], 1400, 1550)
c = L.camera(lens=40, name='c27'); cams['c27'] = c
L.cam_path(c, [
    (1400, (-0.17, -0.18, 1.08), (-0.14, 0.1, DZ)),
    (1440, (-0.12, -0.24, 1.04), (-0.1, 0.03, DZ)),
    (1470, (0.0, -0.25, 1.0), (0.03, 0.015, DZ)),
    (1490, (-0.01, -0.3, 1.1), (-0.015, 0.02, DZ)),
    (1550, (-0.01, -0.295, 1.095), (-0.014, 0.021, DZ)),
], sway=0.006)

# ================================================================ c30: Zeitungen 1857 regnen auf den Tisch
news = []
for i, (img, lx, ly, rz, fland) in enumerate((('zeitung_ldn.png', 0.02, 0.17, 0.05, 1626), ('zeitung_ny.png', -0.17, 0.0, 0.12, 1642), ('zeitung_hh.png', 0.16, -0.03, -0.09, 1660))):
    e, _ = paper(img, 0.3, (0, 0, 0), name=f'Zeitung{i}', thick=0.002)
    z = DZ + 0.004 + 0.003 * i
    key(e, 1600, loc=(lx * 0.5, ly - 0.4, 1.9), rot=(0.9, -0.4, rz + 0.8))
    key(e, fland - 18, loc=(lx * 0.7, ly - 0.25, 1.4), rot=(-0.4, 0.3, rz + 0.4))
    key(e, fland - 8, loc=(lx * 0.9, ly - 0.1, 1.0), rot=(0.2, -0.15, rz + 0.12))
    key(e, fland, loc=(lx, ly, z), rot=(0, 0, rz))
    key(e, fland + 4, loc=(lx + 0.006, ly + 0.01, z), rot=(0, 0, rz + 0.015))
    vis(e, 1600, 1760); news.append(e)
c = L.camera(lens=26, name='c30'); cams['c30'] = c
L.cam_path(c, [(1600, (0.0, -0.45, 1.42), (0.0, 0.02, DZ)), (1700, (0.0, -0.38, 1.33), (0.0, 0.04, DZ)), (1760, (0.0, -0.375, 1.325), (0.0, 0.042, DZ))], sway=0.008)

# ================================================================ c34: Bismarcks Gesetze – Peitsche und Zuckerbrot, Siegel
g1, gh = paper('gesetz_1878.png', 0.27, (-0.16, 0.0, DZ + 0.004), rotz=0.04, name='Gesetz1878')
g2, _ = paper('gesetz_1883.png', 0.27, (0.16, 0.0, DZ + 0.004), rotz=-0.03, name='Gesetz1883')
wax = L.mat_simple('Siegellack', (0.35, 0.02, 0.015), rough=0.3, noise=0.4, noise_scale=40)
seals = []
for (sx, sy, fs) in ((-0.12, -0.12, 1836), (0.2, -0.12, 1868)):
    bm = bmesh.new(); r = bmesh.ops.create_circle(bm, cap_ends=True, segments=28, radius=0.028)
    ext = bmesh.ops.extrude_face_region(bm, geom=bm.faces[:]); bmesh.ops.translate(bm, vec=(0, 0, 0.006), verts=[v for v in ext['geom'] if isinstance(v, bmesh.types.BMVert)])
    for v in bm.verts: v.co.x *= 1 + 0.12 * math.sin(math.atan2(v.co.y, v.co.x) * 5); v.co.y *= 1 + 0.1 * math.cos(math.atan2(v.co.y, v.co.x) * 7)
    s = L.obj_from_bm(bm, 'Siegel', [wax]); L._soft(s, 0.002)
    bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0.006), 0.016, 0.016, 0.0015, 24, 0); L.bm_box(bm, (0, 0, 0.0075), (0.014, 0.003, 0.001), 0); L.bm_box(bm, (0, 0, 0.0075), (0.003, 0.014, 0.001), 0)
    em = L.obj_from_bm(bm, 'Siegelbild', [wax]); em.parent = s
    s.location = (sx, sy, DZ + 0.008)
    key(s, 1800, scale=(0.001, 0.001, 0.001)); key(s, fs - 1, scale=(0.001, 0.001, 0.001)); key(s, fs, scale=(1.15, 1.15, 0.5)); key(s, fs + 4, scale=(1, 1, 1))
    seals.append(s)
stamp = empty((0, 0, 0), 'Petschaft')
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.02, 0.022, 0.012, 24, 0); L.bm_cyl(bm, (0, 0, 0.012), 0.008, 0.012, 0.05, 16, 0)
sp = bmesh.ops.create_uvsphere(bm, u_segments=16, v_segments=10, radius=0.024)
for v in sp['verts']: v.co.z = v.co.z * 1.6 + 0.09
ps = L.obj_from_bm(bm, 'Petschaft_k', [brass]); ps.parent = stamp
for p in ps.data.polygons: p.use_smooth = True
key(stamp, 1800, loc=(-0.3, -0.35, 1.3)); key(stamp, 1826, loc=(-0.12, -0.12, DZ + 0.14)); key(stamp, 1834, loc=(-0.12, -0.12, DZ + 0.012))
key(stamp, 1840, loc=(-0.12, -0.12, DZ + 0.012)); key(stamp, 1850, loc=(-0.08, -0.15, DZ + 0.18)); key(stamp, 1860, loc=(0.2, -0.12, DZ + 0.14))
key(stamp, 1866, loc=(0.2, -0.12, DZ + 0.012)); key(stamp, 1872, loc=(0.2, -0.12, DZ + 0.012)); key(stamp, 1888, loc=(0.42, -0.3, 1.25)); key(stamp, 1950, loc=(0.45, -0.32, 1.4))
vis([g1, g2, stamp] + seals, 1800, 1950)
c = L.camera(lens=28, name='c34'); cams['c34'] = c
L.cam_path(c, [(1800, (0.0, -0.55, 1.3), (0.0, -0.02, DZ)), (1860, (0.0, -0.5, 1.24), (0.02, -0.03, DZ)), (1890, (0.0, -0.46, 1.2), (0.02, -0.02, DZ)), (1950, (0.0, -0.455, 1.195), (0.02, -0.018, DZ))], sway=0.007)

# ================================================================ c36: Münzstapel wachsen wie ein Balkendiagramm
stacks = []
coin = bpy.data.meshes.new('Muenze')
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.018, 0.018, 0.0036, 28, 0); bm.to_mesh(coin); bm.free()
for i, n in enumerate((10, 18, 30, 46, 70)):
    ob = bpy.data.objects.new(f'Stapel{i}', coin); L.link(ob); ob.data.materials.append(coin_m) if not coin.materials else None
    ob.location = (-0.32 + 0.16 * i, 0.08 - 0.03 * i, DZ + 0.004)
    m = ob.modifiers.new('arr', 'ARRAY'); m.use_relative_offset = False; m.use_constant_offset = True; m.constant_offset_displace = (0.0004, 0.0002, 0.0039)
    f0 = 2012 + 14 * i
    L.drv(m, 'count', f'max(1, min({n}, int((frame-{f0})*{n / 46:.3f})+1))')
    vis(ob, 2000, 2170); stacks.append(ob)
c = L.camera(lens=25, name='c36'); cams['c36'] = c
L.cam_path(c, [(2000, (-0.1, -0.64, 0.9), (0.0, 0.0, DZ + 0.06)), (2110, (0.0, -0.6, 0.98), (0.0, 0.0, DZ + 0.13)), (2170, (0.005, -0.597, 0.985), (0.0, 0.0, DZ + 0.135))], sway=0.007)

CLIPS = {'c08': (1, 120, 180), 'c17': (400, 440, 500), 'c09': (200, 300, 360), 'c18': (600, 720, 780), 'c19': (800, 900, 960),
         'c20': (1000, 1100, 1160), 'c22': (1200, 1320, 1380), 'c27': (1400, 1490, 1550), 'c30': (1600, 1700, 1760),
         'c34': (1800, 1890, 1950), 'c36': (2000, 2110, 2170)}
L.run_clips(CLIPS, cams)
