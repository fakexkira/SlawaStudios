# c33 Arbeiterkolonie Cronenberg (Essen, um 1890): Gärten, Konsum, Hausordnung – über den Dächern die Schlote
# c44 Villa Hügel: Terrasse des Fabrikherrn, Blick über das Ruhrtal
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L
L.NOISE_MONO = True

T = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
sc = L.reset()
L.world(sky=((0.75, 0.62, 0.48), (0.32, 0.42, 0.58)), strength=1.0, zr=(-0.05, 0.55))
M = L.mats()
rr = random.Random(1890)
PI = math.pi
cams = {}


def key(ob, f, loc=None, rot=None):
    if loc is not None: ob.location = loc; ob.keyframe_insert('location', frame=f)
    if rot is not None: ob.rotation_euler = rot; ob.keyframe_insert('rotation_euler', frame=f)


def roof(bm, c, w, d, h, over=0.35, mi=0, mg=1, axis='y'):
    """Satteldach mit First entlang axis; Dachflächen mi, Giebeldreiecke mg."""
    x, y, z = c
    def P(a, b, cc): return (x + a, y + b, z + cc) if axis == 'y' else (x + b, y + a, z + cc)
    if axis == 'x': w, d = d, w
    p = [(-w / 2 - over, -d / 2 - over, 0), (w / 2 + over, -d / 2 - over, 0), (w / 2 + over, d / 2 + over, 0), (-w / 2 - over, d / 2 + over, 0),
         (0, -d / 2 - over, h), (0, d / 2 + over, h)]
    vs = [bm.verts.new(P(*q)) for q in p]
    for f in ((0, 4, 5, 3), (1, 2, 5, 4)):
        ff = bm.faces.new([vs[i] for i in (f if axis == 'y' else f[::-1])]); ff.material_index = mi
    g = [(-w / 2, -d / 2, 0), (w / 2, -d / 2, 0), (0, -d / 2, h - 0.25), (-w / 2, d / 2, 0), (w / 2, d / 2, 0), (0, d / 2, h - 0.25)]
    gv = [bm.verts.new(P(*q)) for q in g]
    for f in ((0, 1, 2), (3, 5, 4)):
        ff = bm.faces.new([gv[i] for i in (f if axis == 'y' else f[::-1])]); ff.material_index = mg


fol_mats = [L.mat_foliage(f'Laub{i}', c=c, scale=2.5) for i, c in enumerate([(0.07, 0.13, 0.04), (0.09, 0.14, 0.035), (0.06, 0.11, 0.05)])]
leaf_tex = bpy.data.textures.new('Blattwerk', 'CLOUDS'); leaf_tex.noise_scale = 0.55


def tree(x, y, h=7.0, r=2.6, seed=0, z=0.0):
    t = random.Random(seed)
    bm = bmesh.new(); L.bm_cyl(bm, (x, y, z), 0.22 * h / 7, 0.12, h * 0.62, 10, 0)
    for k in range(3):
        a = t.uniform(0, 2 * PI); L.bm_cyl(bm, (x, y, z + h * 0.4 + k * 0.5), 0.07, 0.03, r * 0.9, 6, 0)
    trunk = L.obj_from_bm(bm, f'Stamm{seed}', [M['wood']])
    for k in range(6):
        off = Vector((t.uniform(-r, r) * 0.55, t.uniform(-r, r) * 0.55, t.uniform(-0.3, 0.6) * r))
        bpy.ops.mesh.primitive_ico_sphere_add(radius=r * t.uniform(0.55, 0.8), subdivisions=3, location=Vector((x, y, z + h * 0.78)) + off)
        b = bpy.context.object; b.name = f'Krone{seed}_{k}'; b.data.materials.append(fol_mats[(seed + k) % 3])
        dm = b.modifiers.new('Blaetter', 'DISPLACE'); dm.texture = leaf_tex; dm.strength = r * 0.35; dm.mid_level = 0.5
        b.scale = (1, 1, 0.85)
        for p in b.data.polygons: p.use_smooth = True


# ================================================================ c33 · Kolonie
brick = L.mat_brick('Koloniestein', c1=(0.42, 0.16, 0.09), c2=(0.3, 0.11, 0.07), soot=0.25, soot_h=(0, 8))
plaster = L.mat_plaster('Gefach', c=(0.66, 0.6, 0.5), stain=0.25, scale=2)
timber = L.mat_wood('Balken', c=(0.06, 0.035, 0.022))
slate = L.mat_slate('Dach')
glass = L.mat_simple('Scheibe', (0.05, 0.06, 0.07), rough=0.05, metal=0.3)
white = L.mat_simple('Weissfarbe', (0.62, 0.6, 0.55), rough=0.6, noise=0.3)
shut = L.mat_simple('Laeden', (0.07, 0.16, 0.1), rough=0.6, noise=0.3)
grass = L.mat_simple('Rasen', (0.07, 0.12, 0.035), rough=0.9, noise=0.85, noise_scale=1.5)
earth = L.mat_simple('Beet', (0.09, 0.06, 0.04), rough=1.0, noise=0.7, noise_scale=4)
L.plane(1, (0, 40, 0), grass, 'Wiese', scale_xy=(400, 500))
st = L.plane(1, (0, 40, 0.02), L.mat_simple('Kolonieweg', (0.2, 0.17, 0.13), rough=0.95, noise=0.85, noise_scale=6), 'Strasse', scale_xy=(6, 120))
bm = bmesh.new()
for sx in (-1, 1):
    L.bm_box(bm, (sx * 3.9, 40, 0.06), (1.8, 120, 0.1), 0)          # Bürgersteig
    L.bm_box(bm, (sx * 3.0, 40, 0.07), (0.15, 120, 0.14), 0)         # Bordstein
L.obj_from_bm(bm, 'Gehweg', [L.mat_simple('Gehwegplatten', (0.3, 0.28, 0.25), rough=0.8, noise=0.6, noise_scale=2)])


def house(xc, yc, side, seed):
    """Doppelhaus: EG Ziegel, OG Fachwerk, Giebel zur Straße. side=-1 links (Front zeigt +x), +1 rechts."""
    t = random.Random(seed)
    w, d, h1, h2 = 8.0, 11.0, 3.0, 2.8
    fx = xc - side * w / 2                                            # Fassadenebene (zur Straße)
    bm = bmesh.new()
    L.bm_box(bm, (xc, yc, h1 / 2), (w, d, h1), 0)                     # Erdgeschoss Ziegel
    L.bm_box(bm, (xc, yc, h1 + h2 / 2), (w, d, h2), 1)                # Obergeschoss Gefach
    roof(bm, (xc, yc, h1 + h2), w, d, 4.2, mi=3, mg=1, axis='y')      # First entlang y, Traufe zur Straße
    L.obj_from_bm(bm, f'Haus{seed}', [brick, plaster, timber, slate])
    bm = bmesh.new(); bt = bmesh.new(); bg = bmesh.new(); bs = bmesh.new(); bw = bmesh.new()
    s = -side
    for yy in (-3.4, -1.2, 1.2, 3.4):                                 # Fenster EG + OG
        for zc in (1.5, h1 + 1.35):
            L.bm_box(bg, (fx + s * 0.02, yc + yy, zc), (0.04, 0.9, 1.25 if zc < 2 else 1.1), 0)
            L.bm_box(bw, (fx + s * 0.05, yc + yy, zc), (0.05, 0.06, 1.25), 0); L.bm_box(bw, (fx + s * 0.05, yc + yy, zc + 0.15), (0.05, 0.9, 0.06), 0)
            L.bm_box(bw, (fx + s * 0.07, yc + yy, zc - 0.68), (0.14, 1.05, 0.08), 0)
            for sy in (-1, 1): L.bm_box(bs, (fx + s * 0.06, yc + yy + sy * 0.72, zc), (0.04, 0.48, 1.25 if zc < 2 else 1.1), 0)
    for yy in (-4.9, 4.9):                                             # Haustüren an den Seiten
        pass
    L.bm_box(bw, (fx + s * 0.03, yc, 1.1), (0.06, 1.0, 2.2), 0)       # Tür (zur Straße, Mitte)
    # Fachwerk OG: Ständer, Riegel, Streben
    for yy in [-d / 2 + 0.1 + k * (d - 0.2) / 8 for k in range(9)]:
        L.bm_box(bt, (fx + s * 0.03, yc + yy, h1 + h2 / 2), (0.06, 0.16, h2), 0)
    for zz in (h1 + 0.08, h1 + h2 - 0.08, h1 + 0.6):
        L.bm_box(bt, (fx + s * 0.03, yc, zz), (0.06, d, 0.14), 0)
    pw = (d - 0.2) / 8; ph = h2 - 0.75
    for k in range(8):
        if k in (3, 4): continue
        y0 = yc - d / 2 + 0.1 + k * pw; r = bmesh.ops.create_cube(bt, size=1.0)
        sg = 1 if k < 4 else -1
        for vv in r['verts']:
            lx, ly, lz = vv.co.x, vv.co.y, vv.co.z
            vv.co.x = fx + s * 0.035 + lx * 0.06
            vv.co.y = y0 + pw / 2 + ly * 0.14 + sg * lz * (pw - 0.16)
            vv.co.z = h1 + 0.62 + (lz + 0.5) * ph
    L.obj_from_bm(bg, f'Glas{seed}', [glass]); L.obj_from_bm(bw, f'Rahmen{seed}', [white]); L.obj_from_bm(bs, f'Laeden{seed}', [shut]); L.obj_from_bm(bt, f'Fachwerk{seed}', [timber])
    # Schornstein auf dem Dach (kalt) und Rauchfaden
    bm = bmesh.new(); L.bm_box(bm, (xc + side * 1.5, yc + 2.5, h1 + h2 + 3.0), (0.6, 0.6, 2.2), 0); L.obj_from_bm(bm, f'Kamin{seed}', [brick])
    if t.random() < 0.6:
        L.smoke_plume((xc + side * 1.5, yc + 2.5, h1 + h2 + 4.1), length=9, radius=0.9, wind=(0.4, 1, 0.5), density=0.12, color=(0.35, 0.34, 0.33), name=f'Herd{seed}', speed=0.25)
    # Vorgarten: Zaun, Beete, Weg
    gx0 = 3.0 + 1.85; gx1 = abs(fx)
    bm = bmesh.new()
    for yy in [yc - d / 2 - 0.5 + k * 0.16 for k in range(int((d + 1) / 0.16))]:
        if abs(yy - yc) < 0.6: continue
        L.bm_box(bm, (side * gx0, yy, 0.45), (0.04, 0.07, 0.9), 0)
    for zz in (0.3, 0.75): L.bm_box(bm, (side * gx0, yc, zz), (0.03, d + 1, 0.06), 0)
    L.obj_from_bm(bm, f'Zaun{seed}', [white])
    bm = bmesh.new()
    for k in range(3):
        L.bm_box(bm, (side * (gx0 + 0.8 + k * 0.9), yc - 2.8, 0.06), (0.5, 3.6, 0.12), 0); L.bm_box(bm, (side * (gx0 + 0.8 + k * 0.9), yc + 2.8, 0.06), (0.5, 3.6, 0.12), 0)
    L.obj_from_bm(bm, f'Beete{seed}', [earth])
    for k in range(18):                                                # Kohl/Stauden
        bpy.ops.mesh.primitive_ico_sphere_add(radius=0.17, subdivisions=2, location=(side * (gx0 + 0.8 + (k % 3) * 0.9), yc + (-4.2 if k < 9 else 1.4) + (k // 3 % 3) * 0.6, 0.16))
        bpy.context.object.data.materials.append(fol_mats[k % 3])
    if t.random() < 0.7: tree(xc + side * 2, yc + t.choice((-1, 1)) * 7.5, h=t.uniform(6, 9), r=t.uniform(2.0, 3.0), seed=seed + 100)
    # Wäscheleine im Seitengarten
    if t.random() < 0.5:
        yl = yc + d / 2 + 1.6
        bm = bmesh.new(); L.bm_cyl(bm, (fx + side * 1, yl, 0), 0.04, 0.04, 2.2, 6, 0); L.bm_cyl(bm, (fx + side * 7, yl, 0), 0.04, 0.04, 2.2, 6, 0)
        L.bm_box(bm, (fx + side * 4, yl, 2.1), (6, 0.01, 0.01), 0); L.obj_from_bm(bm, f'Leine{seed}', [M['wood']])
        for k in range(4):
            sh = L.plane(1, (fx + side * (1.8 + k * 1.4), yl, 1.7), L.mat_simple(f'Laken{seed}{k}', (0.6, 0.58, 0.52) if k % 2 else (0.35, 0.4, 0.5), rough=0.9), f'Laken{seed}{k}')
            sh.scale = (0.5, 0.4, 1); sh.rotation_euler = (PI / 2, 0, 0)
            L.drv(sh, 'rotation_euler', f'{PI / 2:.4f}+0.18*sin(frame*0.08+{k})', 0)


for i, y in enumerate((8, 24, 40, 56, 72, 88)):
    house(-13.0, y, -1, i * 2)
    if i != 1: house(13.0, y + 4, 1, i * 2 + 1)
# Konsum-Anstalt rechts (statt Haus 2): Ladenfront mit Schild
KY = 28.5
bm = bmesh.new(); L.bm_box(bm, (11, KY, 2.4), (8, 10, 4.8), 0); roof(bm, (11, KY, 4.8), 8, 10, 3.0, mi=1, mg=0, axis='y')
L.obj_from_bm(bm, 'Konsum', [brick, slate])
L.text_plane(os.path.join(T, 'sign_konsum.png'), 6.0, (6.96, KY, 3.9), rot=(PI / 2, 0, -PI / 2), name='Konsumschild', rough=0.5)
bm = bmesh.new()
for yy in (KY - 2.6, KY + 2.6): L.bm_box(bm, (6.98, yy, 1.6), (0.04, 2.4, 2.2), 0)
L.obj_from_bm(bm, 'Schaufenster', [L.mat_simple('Ladenglas', (0.03, 0.03, 0.03), rough=0.08, metal=0.4, emit=(1.0, 0.7, 0.4), emit_str=0.25)])
bm = bmesh.new()
for yy in (KY - 2.6, KY + 2.6):
    for dz in (-0.5, 0.2): L.bm_box(bm, (6.95, yy, 1.6 + dz), (0.05, 2.4, 0.05), 0)
    L.bm_box(bm, (6.95, yy, 1.6), (0.05, 0.05, 2.2), 0)
L.obj_from_bm(bm, 'Ladensprossen', [white])
bm = bmesh.new(); L.bm_box(bm, (6.99, KY, 1.2), (0.05, 1.3, 2.4), 0); L.obj_from_bm(bm, 'Ladentuer', [timber])
for k, (yy, cc) in enumerate(((KY - 1.2, (0.25, 0.08, 0.05)), (KY + 1.6, (0.06, 0.06, 0.12)), (KY - 0.1, (0.2, 0.18, 0.15)))):
    L.walker((5.8, yy, 0), (5.8, yy + 0.01, 0), 1, 2, hat='shawl', female=True, amp=0.0, coat=cc, name=f'Schlange{k}').rotation_euler.z = PI / 2
# Kolonie-Schild am Eingang, Anschlagtafel mit Hausordnung
bm = bmesh.new(); L.bm_cyl(bm, (-3.6, 2.5, 0), 0.06, 0.06, 2.6, 8, 0); L.bm_cyl(bm, (-1.2, 2.5, 0), 0.06, 0.06, 2.6, 8, 0); L.obj_from_bm(bm, 'Schildpfosten', [M['iron']])
L.text_plane(os.path.join(T, 'schild_kolonie.png'), 2.6, (-2.4, 2.46, 2.3), rot=(PI / 2, 0, 0), name='Koloniesschild', rough=0.5)
bm = bmesh.new(); L.bm_box(bm, (-4.2, 50, 1.45), (0.12, 1.4, 1.9), 0); L.bm_box(bm, (-4.2, 50, 2.5), (0.5, 1.7, 0.1), 0)
for yy in (49.4, 50.6): L.bm_cyl(bm, (-4.25, yy, 0), 0.05, 0.05, 1.0, 6, 0)
L.obj_from_bm(bm, 'Anschlagtafel', [timber])
L.text_plane(os.path.join(T, 'hausordnung.png'), 0.95, (-4.13, 50, 1.55), rot=(PI / 2, 0, PI / 2), name='Hausordnung', rough=0.8)
# Laternen
for y in range(6, 100, 16):
    for sx in (-1, 1):
        bm = bmesh.new(); L.bm_cyl(bm, (sx * 3.4, y + (sx > 0) * 8, 0), 0.07, 0.05, 3.6, 8, 0); L.bm_box(bm, (sx * 3.4, y + (sx > 0) * 8, 3.75), (0.35, 0.35, 0.45), 0)
        L.obj_from_bm(bm, f'Laterne{sx}{y}', [M['iron']])
# Menschen: Kinder mit Reifen, Frauen, Heimkehrer
walk = [((1.2, 18, 0), (-0.5, 4, 0), True, None), ((-1.5, 30, 0), (1.0, 12, 0), True, None), ((2.2, 60, 0), (1.5, 26, 0), False, 'cap'),
        ((-3.8, 40, 0), (-3.9, 66, 0), False, 'shawl'), ((3.9, 70, 0), (3.8, 45, 0), False, 'cap'), ((-1.0, 85, 0), (-0.8, 50, 0), False, 'cap'),
        ((0.6, 9, 0), (2.0, 24, 0), True, None)]
for k, (p0, p1, ch, hat) in enumerate(walk):
    L.walker(p0, p1, 1, 240, hat=hat or 'cap', child=ch, female=(hat == 'shawl'), name=f'Kolonist{k}', phase=k * 1.3,
             coat=rr.choice([(0.08, 0.07, 0.06), (0.12, 0.09, 0.06), (0.05, 0.06, 0.09), (0.2, 0.16, 0.11)]))
hoop = bpy.ops.mesh.primitive_torus_add(major_radius=0.32, minor_radius=0.012, location=(0.6, 17, 0.33), rotation=(PI / 2, 0, PI / 2))
hp = bpy.context.object; hp.data.materials.append(M['wood']); key(hp, 1, loc=(1.1, 17.2, 0.33)); key(hp, 240, loc=(-0.6, 2.5, 0.33))
L.drv(hp, 'rotation_euler', '-frame*0.11', 1)
# Gussstahlfabrik hinter der Kolonie: Schlote + Hallen im Dunst
fac = L.mat_simple('Fabrikdunst', (0.06, 0.05, 0.045), rough=0.9)
for k, (x, y, h) in enumerate(((-40, 170, 55), (-18, 185, 62), (5, 175, 50), (26, 190, 58), (48, 168, 45), (70, 182, 52), (-62, 180, 48))):
    ob, top = L.chimney_stack(x, y, h=h, r0=2.2, r1=1.3)
    L.smoke_plume(top, length=70, radius=7, wind=(1, 0.25, 0.3), density=0.55, color=(0.12, 0.11, 0.1), name=f'Fabrikrauch{k}', speed=0.3)
bm = bmesh.new()
for k in range(9): L.bm_box(bm, (-80 + k * 20, 160 + rr.uniform(-6, 6), 7), (17, 30, 14), 0); roof(bm, (-80 + k * 20, 160, 14), 17, 30, 5, mi=0, mg=0)
L.obj_from_bm(bm, 'Fabrikhallen', [fac])
L.fog_box((0, 120, 20), (300, 180, 60), density=0.0035, color=(0.85, 0.75, 0.62), name='Ruhrdunst')
L.sun(rot_deg=(68, 0, -150), energy=4.2, color=(1.0, 0.82, 0.6), angle=1.5, name='Nachmittag')
c = L.camera(lens=26, name='c33'); cams['c33'] = c
L.cam_path(c, [(1, (-0.2, -6.0, 1.66), (-2.4, 2.5, 2.1)), (40, (0.0, 4.0, 1.68), (0.2, 30, 2.4)),
               (75, (0.6, 16.0, 1.68), (7.0, 28.5, 2.8)), (100, (0.9, 24.0, 1.68), (7.0, 28.8, 2.5)),
               (125, (-1.2, 44.0, 1.68), (-4.1, 50.0, 1.6)), (150, (-2.9, 49.2, 1.66), (-4.13, 50.0, 1.55)),
               (175, (-2.9, 49.4, 1.66), (-4.13, 50.02, 1.58)), (205, (-0.8, 57.0, 1.7), (2, 175, 40)), (270, (-0.6, 60.0, 1.7), (3, 178, 46))],
           bob=0.018, bob_freq=1.8, sway=0.012)

# ================================================================ c44 · Villa Hügel, Terrasse
VX = 600.0
stone = L.mat_simple('Sandstein', (0.36, 0.32, 0.25), rough=0.75, noise=0.6, noise_scale=3)
L.plane(1, (VX, 0, -0.01), L.mat_simple('Kies', (0.42, 0.39, 0.33), rough=0.95, noise=0.8, noise_scale=12), 'Terrasse', scale_xy=(120, 26))
L.plane(1, (VX, -30, -0.05), grass, 'Park', scale_xy=(600, 80))
facade = L.mat_facade('Villafassade', wall=(0.5, 0.45, 0.36), win_w=2.6, floor_h=4.4, lit=(0.04, 0.045, 0.05), lit_str=0.0, soot=0.25, glass=(0.03, 0.035, 0.04), bias=0.5)
bm = bmesh.new()
L.bm_box(bm, (VX, -30, 9), (110, 26, 18), 0)                                   # Haupthaus
for sx in (-1, 1): L.bm_box(bm, (VX + sx * 46, -22, 10.5), (18, 14, 21), 0)    # Eckrisalite
L.obj_from_bm(bm, 'Villa', [stone])
bg = bmesh.new(); bf = bmesh.new()
for fl, z in enumerate((2.3, 6.7, 11.1, 15.3)):
    for k in range(38):
        x = VX - 52 + k * 2.8
        if abs(x - VX) < 11 and fl < 2: continue
        hh = 2.6 if fl < 3 else 1.6
        L.bm_box(bg, (x, -16.98, z), (1.25, 0.08, hh), 0)
        L.bm_box(bf, (x, -16.92, z + hh / 2 + 0.25), (1.7, 0.2, 0.22), 0); L.bm_box(bf, (x, -16.92, z - hh / 2 - 0.1), (1.6, 0.25, 0.14), 0)
        for sx in (-1, 1): L.bm_box(bf, (x + sx * 0.7, -16.95, z), (0.14, 0.12, hh), 0)
for sx in (-1, 1):
    for fl, z in enumerate((2.3, 6.7, 11.1, 15.3, 19.0)):
        for k in range(5):
            x = VX + sx * (40 + k * 2.8)
            L.bm_box(bg, (x, -14.98, z), (1.25, 0.08, 2.4 if fl < 4 else 1.2), 0)
L.obj_from_bm(bg, 'Villafenster', [L.mat_simple('Villaglas', (0.02, 0.022, 0.025), rough=0.05, metal=0.5)])
L.obj_from_bm(bf, 'Fensterrahmung', [L.mat_simple('Sandstein2', (0.4, 0.36, 0.28), rough=0.7, noise=0.5, noise_scale=3)])
bm = bmesh.new()
for z in (4.4, 8.8, 13.2): L.bm_box(bm, (VX, -16.9, z), (110.4, 0.4, 0.3), 0)  # Gesimse
L.bm_box(bm, (VX, -30, 18.2), (111, 27, 0.6), 0)
for k in range(56): L.bm_cyl(bm, (VX - 54 + k * 1.96, -16.8, 18.5), 0.12, 0.1, 0.9, 8, 0)   # Dachbalustrade
L.bm_box(bm, (VX, -16.8, 19.45), (110, 0.4, 0.2), 0)
for k in range(8): L.bm_cyl(bm, (VX - 9.8 + k * 2.8, -14.0, 0), 0.55, 0.48, 9.0, 20, 0)        # Portikus-Säulen
L.bm_box(bm, (VX, -14.0, 9.4), (22, 3.6, 0.9), 0); L.bm_box(bm, (VX, -15, 10.6), (22, 3.0, 1.6), 0)
L.obj_from_bm(bm, 'Bauschmuck', [stone])
bm = bmesh.new()                                                             # Terrassenbalustrade
for k in range(150): L.bm_cyl(bm, (VX - 45 + k * 0.6, 12.0, 0), 0.11, 0.07, 0.85, 8, 0)
L.bm_box(bm, (VX, 12.0, 0.92), (90, 0.45, 0.15), 0)
for k in range(10): L.bm_box(bm, (VX - 45 + k * 10, 12.0, 0.5), (0.5, 0.5, 1.0), 0)
L.obj_from_bm(bm, 'Balustrade', [stone])
for k in range(4):                                                           # Kübel mit Buchs
    bm = bmesh.new(); L.bm_cyl(bm, (VX - 15 + k * 10, 10.5, 0), 0.5, 0.4, 0.7, 16, 0); L.obj_from_bm(bm, f'Kuebel{k}', [stone])
    bpy.ops.mesh.primitive_ico_sphere_add(radius=0.65, subdivisions=3, location=(VX - 15 + k * 10, 10.5, 1.3)); bpy.context.object.data.materials.append(fol_mats[0])
# Tal unterhalb: Hang, Ruhr, Wälder, ferne Schlote von Essen
def th(x, y): return -110 + 100 * math.exp(-max(0, y - 5) / 120) + 15 * math.sin(x / 160) * math.cos(y / 200) * (1 if y < 400 else 0.25)
bm = bmesh.new(); bmesh.ops.create_grid(bm, x_segments=80, y_segments=80, size=1)
for v in bm.verts:
    x, y = v.co.x * 900, v.co.y * 900 + 905
    v.co = Vector((VX + x, y, th(x, y)))
tal = L.obj_from_bm(bm, 'Ruhrtal', [L.mat_foliage('Wald', c=(0.07, 0.1, 0.045), scale=0.04)])
L.plane(1, (VX, 430, -114), L.mat_simple('Ruhr', (0.3, 0.33, 0.36), rough=0.06, metal=0.3), 'Fluss', scale_xy=(1800, 70))
cityb = bmesh.new()
for k in range(700):
    x = rr.uniform(-800, 800); y = rr.uniform(600, 1700); z0 = th(x, y)
    w_, d_, h_ = rr.uniform(8, 30), rr.uniform(8, 25), rr.uniform(6, 18)
    L.bm_box(cityb, (VX + x, y, z0 + h_ / 2 - 1), (w_, d_, h_), 0)
L.obj_from_bm(cityb, 'Essen_Stadt', [L.mat_simple('Stadtdaecher', (0.14, 0.11, 0.1), rough=0.9, noise=0.5, noise_scale=0.05)])
for p in tal.data.polygons: p.use_smooth = True
fac2 = L.mat_simple('Essenhallen', (0.16, 0.13, 0.11), rough=0.9)
for k in range(22):
    x = -620 + k * 58 + rr.uniform(-20, 20); y = rr.uniform(850, 1350); z0 = th(x, y) - 2
    ob, top = L.chimney_stack(VX + x, y, h=rr.uniform(70, 100), r0=3.6, r1=2.1)
    ob.location.z = z0
    L.smoke_plume((top[0], top[1], top[2] + z0), length=170, radius=17, wind=(1, 0.1, 0.25), density=0.35, color=(0.2, 0.18, 0.16), name=f'Essen{k}', speed=0.2)
    bm = bmesh.new(); L.bm_box(bm, (VX + x + 25, y - 10, z0 + 8), (40, 30, 16), 0); L.obj_from_bm(bm, f'Halle{k}', [fac2])
for k in range(16):
    x = VX + rr.choice((-1, 1)) * rr.uniform(60, 95); y = rr.uniform(-55, 8)
    tree(x, y, h=rr.uniform(10, 15), r=rr.uniform(3, 5), seed=500 + k)
for k in range(140):                                                        # Wald am Hang
    x = rr.uniform(-260, 260); y = rr.uniform(45, 330)
    tree(VX + x, y, h=rr.uniform(14, 20), r=rr.uniform(5, 7.5), seed=700 + k, z=th(x, y) - 1)
L.fog_box((VX, 700, -40), (1800, 1000, 260), density=0.0007, color=(0.9, 0.8, 0.66), name='Talschleier')
c = L.camera(lens=24, name='c44', clip=(0.05, 4000)); cams['c44'] = c
L.cam_path(c, [(300, (VX - 3, 9.0, 1.66), (VX, -15, 12)), (360, (VX - 2, 4.0, 1.68), (VX, -16, 9)),
               (410, (VX + 1.0, 7.5, 1.7), (VX + 20, 400, -40)), (450, (VX + 1.5, 10.4, 1.72), (VX + 40, 900, -36)), (510, (VX + 1.52, 10.5, 1.73), (VX + 45, 900, -33))],
           bob=0.012, sway=0.01)

CLIPS = {'c33': (1, 205, 265), 'c44': (300, 450, 510)}
L.run_clips(CLIPS, cams)
