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
fol_wald = [L.mat_foliage(f'Wald{i}', c=c, scale=1.2) for i, c in enumerate([(0.03, 0.055, 0.022), (0.04, 0.06, 0.02), (0.028, 0.045, 0.026)])]   # Hangwald, schattiger
leaf_tex = bpy.data.textures.new('Blattwerk', 'CLOUDS'); leaf_tex.noise_scale = 0.55


def tree(x, y, h=7.0, r=2.6, seed=0, z=0.0, fm=None):
    t = random.Random(seed)
    bm = bmesh.new(); L.bm_cyl(bm, (x, y, z), 0.22 * h / 7, 0.12, h * 0.62, 10, 0)
    for k in range(3):
        a = t.uniform(0, 2 * PI); L.bm_cyl(bm, (x, y, z + h * 0.4 + k * 0.5), 0.07, 0.03, r * 0.9, 6, 0)
    trunk = L.obj_from_bm(bm, f'Stamm{seed}', [M['wood']])
    for k in range(6):
        off = Vector((t.uniform(-r, r) * 0.55, t.uniform(-r, r) * 0.55, t.uniform(-0.3, 0.6) * r))
        bpy.ops.mesh.primitive_ico_sphere_add(radius=r * t.uniform(0.55, 0.8), subdivisions=3, location=Vector((x, y, z + h * 0.78)) + off)
        b = bpy.context.object; b.name = f'Krone{seed}_{k}'; b.data.materials.append((fm or fol_mats)[(seed + k) % 3])
        dm = b.modifiers.new('Blaetter', 'DISPLACE'); dm.texture = leaf_tex; dm.strength = r * 0.35; dm.mid_level = 0.5
        b.scale = (1, 1, 0.85)
        for p in b.data.polygons: p.use_smooth = True


# ================================================================ c33 · Kolonie
grass = L.mat_simple('Rasen', (0.07, 0.12, 0.035), rough=0.9, noise=0.85, noise_scale=1.5)
if L.want('c33'):
    import arch as A
    brick = L.mat_ph('red_bricks_04', 2.5, tint=(0.6, 0.4, 0.32), grime=0.5, soot=(3.0, 8.5), name='Koloniestein_PH')
    plaster = L.mat_plaster('Gefach', c=(0.66, 0.6, 0.5), stain=0.25, scale=2)
    timber = L.mat_wood('Balken', c=(0.06, 0.035, 0.022))
    slate = L.mat_ph('roof_slates_02', 3.0, tint=(0.2, 0.21, 0.23), grime=0.6, name='Dach_PH')
    glass = L.mat_simple('Scheibe', (0.05, 0.06, 0.07), rough=0.05, metal=0.3)
    white = L.mat_simple('Weissfarbe', (0.62, 0.6, 0.55), rough=0.6, noise=0.3)
    shut = L.mat_simple('Laeden', (0.07, 0.16, 0.1), rough=0.6, noise=0.3)
    earth = L.mat_simple('Beet', (0.09, 0.06, 0.04), rough=1.0, noise=0.7, noise_scale=4)
    L.plane(1, (0, 40, 0), grass, 'Wiese', scale_xy=(400, 500))
    st = L.plane(1, (0, 65, 0.02), L.mat_ph('stony_dirt_path', 2.2, tint=(0.55, 0.48, 0.4), grime=0.5, name='Kolonieweg_PH'), 'Strasse', scale_xy=(6, 170))
    bm = bmesh.new()
    for sx in (-1, 1):
        L.bm_box(bm, (sx * 3.9, 65, 0.06), (1.8, 170, 0.1), 0)          # Bürgersteig
        L.bm_box(bm, (sx * 3.0, 65, 0.07), (0.15, 170, 0.14), 0)         # Bordstein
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
        if True:                                                        # jeder Herd brennt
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
        if t.random() < 0.9:
            yl = yc + d / 2 + 1.6
            bm = bmesh.new(); L.bm_cyl(bm, (fx + side * 1, yl, 0), 0.04, 0.04, 2.2, 6, 0); L.bm_cyl(bm, (fx + side * 7, yl, 0), 0.04, 0.04, 2.2, 6, 0)
            L.bm_box(bm, (fx + side * 4, yl, 2.1), (6, 0.01, 0.01), 0); L.obj_from_bm(bm, f'Leine{seed}', [M['wood']])
            for k in range(4):
                sh = L.plane(1, (fx + side * (1.8 + k * 1.4), yl, 1.7), L.mat_simple(f'Laken{seed}{k}', (0.6, 0.58, 0.52) if k % 2 else (0.35, 0.4, 0.5), rough=0.9), f'Laken{seed}{k}')
                sh.scale = (0.5, 0.4, 1); sh.rotation_euler = (PI / 2, 0, 0)
                L.drv(sh, 'rotation_euler', f'{PI / 2:.4f}+0.18*sin(frame*0.08+{k})', 0)


    for i, y in enumerate((8, 24, 40, 56, 72, 88, 104, 120)):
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
    for y in range(6, 136, 16):
        for sx in (-1, 1):
            bm = bmesh.new(); L.bm_cyl(bm, (sx * 3.4, y + (sx > 0) * 8, 0), 0.07, 0.05, 3.6, 8, 0); L.bm_box(bm, (sx * 3.4, y + (sx > 0) * 8, 3.75), (0.35, 0.35, 0.45), 0)
            L.obj_from_bm(bm, f'Laterne{sx}{y}', [M['iron']])
    # Menschen: Kinder mit Reifen, Frauen, Heimkehrer
    walk = [((1.2, 18, 0), (-0.5, 4, 0), True, None), ((-1.5, 30, 0), (1.0, 12, 0), True, None), ((2.2, 60, 0), (1.5, 26, 0), False, 'cap'),
            ((-3.8, 40, 0), (-3.9, 74, 0), False, 'shawl'), ((3.9, 70, 0), (3.8, 45, 0), False, 'cap'), ((-1.0, 85, 0), (-0.8, 50, 0), False, 'cap'),
            ((0.6, 9, 0), (2.0, 24, 0), True, None)]
    for k, (p0, p1, ch, hat) in enumerate(walk):
        L.walker(p0, p1, 1, 240, hat=hat or 'cap', child=ch, female=(hat == 'shawl'), name=f'Kolonist{k}', phase=k * 1.3,
                 coat=rr.choice([(0.08, 0.07, 0.06), (0.12, 0.09, 0.06), (0.05, 0.06, 0.09), (0.2, 0.16, 0.11)]))
    hoop = bpy.ops.mesh.primitive_torus_add(major_radius=0.32, minor_radius=0.012, location=(0.6, 17, 0.33), rotation=(PI / 2, 0, PI / 2))
    hp = bpy.context.object; hp.data.materials.append(M['wood']); key(hp, 1, loc=(1.1, 17.2, 0.33)); key(hp, 240, loc=(-0.6, 2.5, 0.33))
    L.drv(hp, 'rotation_euler', '-frame*0.11', 1)
    # Schichtwechsel: Arbeiter strömen vom Werkstor in die Kolonie; Kinder spielen, Frauen an den Gartenzäunen
    coats = [(0.06, 0.055, 0.05), (0.1, 0.08, 0.06), (0.05, 0.06, 0.08), (0.12, 0.1, 0.07), (0.04, 0.04, 0.045), (0.08, 0.07, 0.05)]
    for k in range(18):
        x0 = rr.uniform(-2.6, 2.6); y0 = rr.uniform(116, 152)
        L.walker((x0, y0, 0), (x0 + rr.uniform(-0.8, 0.8), y0 - rr.uniform(46, 60), 0), 1, 240, hat='cap', name=f'Schicht{k}',
                 phase=rr.uniform(0, 6), coat=rr.choice(coats), beard=rr.choice((0, 0, 1, 2)), hold=rr.choice(((), (), (1,))))
    for k in range(8):                                                   # Kinder rennen über die Straße
        y = rr.uniform(60, 98); sx = rr.choice((-1, 1)); f0 = rr.randint(120, 190)
        L.walker((sx * 4.2, y, 0), (-sx * 3.6, y + rr.uniform(-3, 3), 0), f0, f0 + 45, hat=rr.choice(('cap', None)), child=True, name=f'Kind{k}',
                 phase=k * 0.9, coat=rr.choice(coats), amp=1.4)
    for k in range(10):                                                  # Frauen in den Vorgärten, zur Straße gewandt
        sx = rr.choice((-1, 1)); y = rr.choice((70, 76, 84, 92, 100, 108, 116)) + rr.uniform(-2, 2)
        w = L.walker((sx * rr.uniform(5.3, 6.4), y, 0), (sx * 5.5, y + 0.01, 0), 1, 2, hat='shawl', female=True, amp=0.0, name=f'Nachbarin{k}',
                     coat=rr.choice(((0.25, 0.08, 0.05), (0.06, 0.06, 0.12), (0.2, 0.18, 0.15), (0.1, 0.1, 0.1))), hold=rr.choice(((), (1,), (-1, 1))),
                     apron=(0.55, 0.53, 0.48) if k % 2 else None)
        w.rotation_euler.z = PI / 2 if sx < 0 else -PI / 2
    # Straßenleben: Handkarren, Fässer, Körbe, Waschzuber, Eimer – entlang der Gehwege
    kinds = ['cart', 'barrel', 'basket', 'washtub', 'bucket', 'crate', 'sack', 'basket', 'bucket', 'stool']
    spots = []
    for k in range(34):
        sx = rr.choice((-1, 1)); y = rr.uniform(46, 132); kd = rr.choice(kinds)
        spots.append((sx * (2.4 if kd == 'cart' else rr.uniform(4.1, 4.6)), y, rr.uniform(0, 2 * PI), kd))
    A.clutter(330, spots)
    for k, y in enumerate((56, 60, 72, 76, 88, 92, 104, 108, 120, 124)):  # Gießkannen und Eimer in den Beeten
        sx = -1 if k % 2 == 0 else 1
        try:
            L.ph_obj('watering_can_metal_01', (sx * rr.uniform(5.2, 7.5), y + rr.uniform(-4, 4), 0.0), (0, 0, rr.uniform(0, 2 * PI)), 1.0, name=f'Giesskanne{k}', tint=(0.5, 0.48, 0.45))
        except Exception as e:
            print('PH Giesskanne', e)
    # Gussstahlfabrik hinter der Kolonie: Werksmauer mit Tor, Shedhallen, Walzwerk, Gasometer, Schlotwald – alles raucht
    facb = L.mat_ph('red_bricks_04', 3.0, tint=(0.34, 0.22, 0.18), grime=0.9, soot=(4.0, 16.0), name='Fabrikziegel_PH')
    facr = L.mat_simple('Teerpappe', (0.035, 0.034, 0.033), rough=0.8, noise=0.5, noise_scale=0.4)
    facg = L.mat_simple('Shedglas', (0.1, 0.105, 0.1), rough=0.25, metal=0.3, noise=0.6, noise_scale=0.8)
    glut = L.mat_simple('Werksglut', (0.1, 0.03, 0.01), emit=(1.0, 0.42, 0.12), emit_str=9.0)
    bm = bmesh.new()                                                     # Werksmauer quer zur Straße
    for sx in (-1, 1):
        L.bm_box(bm, (sx * 55, 141, 2.2), (98, 0.6, 4.4), 0)
        for k in range(17): L.bm_box(bm, (sx * (7 + k * 6), 141, 2.4), (0.9, 0.9, 4.8), 0)
        L.bm_box(bm, (sx * 5.2, 141, 3.2), (1.6, 1.6, 6.4), 0)              # Torpfeiler
    L.obj_from_bm(bm, 'Werksmauer', [facb])
    bm = bmesh.new()
    for sx in (-1, 1):                                                   # Gittertor, beide Flügel offen (Schichtwechsel)
        for k in range(7): L.bm_box(bm, (sx * 4.3, 141.4 + k * 0.62, 2.4), (0.07, 0.07, 4.6), 0)
        for zz in (0.4, 2.5, 4.6): L.bm_box(bm, (sx * 4.3, 143.2, zz), (0.08, 4.0, 0.1), 0)
    L.obj_from_bm(bm, 'Werkstor', [M['iron']])

    def shedhalle(x, y, w, d, h, n, name):
        """Halle mit Sheddach: senkrechte Glasbänder (nach Norden = zur Kamera) und schräge Pappdächer."""
        bm = bmesh.new(); L.bm_box(bm, (x, y, h / 2), (w, d, h), 0); L.obj_from_bm(bm, name, [facb])
        br = bmesh.new(); bg = bmesh.new(); tw = d / n; th = tw * 0.75
        for i in range(n):
            y0 = y - d / 2 + i * tw
            v = [br.verts.new(q) for q in ((x - w / 2, y0, h + th), (x + w / 2, y0, h + th), (x + w / 2, y0 + tw, h), (x - w / 2, y0 + tw, h))]
            br.faces.new(v)
            g = [bg.verts.new(q) for q in ((x - w / 2, y0, h), (x + w / 2, y0, h), (x + w / 2, y0, h + th), (x - w / 2, y0, h + th))]
            bg.faces.new(g)
            for sx in (-1, 1):                                             # Giebeldreiecke
                t3 = [br.verts.new(q) for q in ((x + sx * w / 2, y0, h), (x + sx * w / 2, y0, h + th), (x + sx * w / 2, y0 + tw, h))]
                br.faces.new(t3)
        L.obj_from_bm(br, name + '_Dach', [facr]); L.obj_from_bm(bg, name + '_Glas', [facg])

    for k in range(11):
        x = -100 + k * 20 + rr.uniform(-2, 2)
        shedhalle(x, 158 + rr.uniform(-3, 6), 18.5, 26, rr.uniform(9, 13), 7, f'Shedhalle{k}')
    bm = bmesh.new(); bd = bmesh.new()                                    # Walzwerk: hohe Hallen mit Dachreitern
    for k in range(7):
        x = -84 + k * 28 + rr.uniform(-3, 3); y = 192 + rr.uniform(-4, 4); h = rr.uniform(18, 24)
        L.bm_box(bm, (x, y, h / 2), (24, 34, h), 0); roof(bm, (x, y, h), 24, 34, 6, over=0.2, mi=1, mg=0, axis='y')
        roof(bm, (x, y, h + 5.4), 5, 30, 2.2, over=0.1, mi=1, mg=0, axis='y'); L.bm_box(bm, (x, y, h + 5.0), (4.6, 30, 1.2), 2)
        if k % 2 == 0: L.bm_box(bd, (x + rr.uniform(-6, 6), y - 17.05, 4.0), (5.0, 0.1, 8.0), 0)   # offenes Tor, Glut
    L.obj_from_bm(bm, 'Walzwerk', [facb, facr, facg]); L.obj_from_bm(bd, 'Walzglut', [glut])
    bm = bmesh.new()                                                     # Gasometer mit Führungsgerüst
    GX, GY = -48.0, 176.0
    L.bm_cyl(bm, (GX, GY, 0), 15, 15, 24, 40, 0)
    for k in range(16):
        a = k * 2 * PI / 16; L.bm_box(bm, (GX + 15.6 * math.cos(a), GY + 15.6 * math.sin(a), 15), (0.6, 0.6, 30), 1)
    for zz in (10, 20, 30): L.bm_cyl(bm, (GX, GY, zz - 0.3), 15.9, 15.9, 0.6, 40, 1)
    L.obj_from_bm(bm, 'Gasometer', [L.mat_ph('rusty_metal_02', 4.0, tint=(0.22, 0.2, 0.19), grime=0.6, name='Gasometerblech_PH'), M['iron']])
    chs = [(-40, 170, 55), (-18, 185, 62), (5, 175, 50), (26, 190, 58), (48, 168, 45), (70, 182, 52), (-62, 180, 48),
           (-30, 205, 68), (14, 210, 72), (38, 215, 64), (-8, 166, 44), (58, 205, 60), (-74, 208, 58), (86, 196, 50),
           (-88, 170, 46), (98, 172, 44), (-2, 222, 76), (30, 160, 40)]
    for k, (x, y, h) in enumerate(chs):
        ob, top = A.chimney_stack(x, y, h=h, r0=2.2, r1=1.3, mat=facb)
        dark = k % 3 != 2
        L.smoke_plume(top, length=rr.uniform(75, 120), radius=rr.uniform(6, 9.5), wind=(1, 0.25, rr.uniform(0.45, 0.8)), density=rr.uniform(0.7, 1.0),
                      color=(0.05, 0.047, 0.044) if dark else (0.3, 0.29, 0.28), name=f'Fabrikrauch{k}', speed=0.3)
    for k in range(5):                                                   # niedrige Dampffahnen aus den Hallen
        L.smoke_plume((-70 + k * 32, 190, 27), length=30, radius=5, wind=(1, 0.3, 0.6), density=0.35, color=(0.55, 0.54, 0.52), name=f'Hallendampf{k}', speed=0.4)
    L.fog_box((0, 130, 20), (300, 200, 60), density=0.0026, color=(0.8, 0.7, 0.58), name='Ruhrdunst')
    L.sun(rot_deg=(68, 0, -150), energy=4.2, color=(1.0, 0.82, 0.6), angle=1.5, name='Nachmittag')
    c = L.camera(lens=26, name='c33'); cams['c33'] = c
    L.cam_path(c, [(1, (-0.2, -6.0, 1.66), (-2.4, 2.5, 2.1)), (40, (0.0, 4.0, 1.68), (0.2, 30, 2.4)),
                   (75, (0.6, 16.0, 1.68), (7.0, 28.5, 2.8)), (100, (0.9, 24.0, 1.68), (7.0, 28.8, 2.5)),
                   (125, (-1.2, 44.0, 1.68), (-4.1, 50.0, 1.6)), (150, (-2.9, 49.2, 1.66), (-4.13, 50.0, 1.55)),
                   (175, (-2.9, 49.4, 1.66), (-4.13, 50.02, 1.58)), (205, (-0.8, 57.0, 1.7), (2, 175, 40)), (270, (-0.6, 60.0, 1.7), (3, 178, 46))],
               bob=0.018, bob_freq=1.8, sway=0.012)

# ================================================================ c44 · Villa Hügel, Terrasse
if L.want('c44'):
    VX = 600.0
    stone = L.mat_ph('sandstone_blocks_08', 3.0, tint=(0.62, 0.55, 0.45), grime=0.5, soot=(6.0, 20.0), name='Sandstein_PH')
    stone2 = L.mat_ph('sandstone_blocks_08', 1.4, tint=(0.66, 0.6, 0.5), grime=0.3, name='Balustradenstein_PH')
    L.plane(1, (VX, 0, -0.01), L.mat_ph('gravel_floor_02', 2.0, tint=(0.62, 0.58, 0.5), grime=0.3, name='Kies_PH'), 'Terrasse', scale_xy=(120, 26))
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
    L.obj_from_bm(bm, 'Balustrade', [stone2])
    bm = bmesh.new()                                                         # Steinvasen auf den Pfeilern
    for k in range(10):
        x = VX - 45 + k * 10
        L.bm_cyl(bm, (x, 12.0, 1.0), 0.28, 0.28, 0.08, 16, 0); L.bm_cyl(bm, (x, 12.0, 1.08), 0.1, 0.16, 0.22, 16, 0)
        L.bm_cyl(bm, (x, 12.0, 1.3), 0.18, 0.36, 0.32, 20, 0); L.bm_cyl(bm, (x, 12.0, 1.62), 0.36, 0.33, 0.12, 20, 0)
    L.obj_from_bm(bm, 'Steinvasen', [stone2])
    for k in range(10):                                                      # Geranien/Efeu in den Vasen
        bpy.ops.mesh.primitive_ico_sphere_add(radius=0.34, subdivisions=3, location=(VX - 45 + k * 10, 12.0, 1.8))
        b = bpy.context.object; b.name = f'Vasenpflanze{k}'; b.data.materials.append(fol_mats[k % 3]); b.scale = (1, 1, 0.6)
        dm = b.modifiers.new('Blaetter', 'DISPLACE'); dm.texture = leaf_tex; dm.strength = 0.18
    # Personal und Herren auf der Terrasse
    L.walker((VX - 6, -10, 0), (VX - 2, 6, 0), 300, 470, hat='top', name='Herr1', coat=(0.02, 0.02, 0.025), beard=2)
    L.walker((VX - 7.2, -10.6, 0), (VX - 3.4, 5.6, 0), 300, 470, hat='top', name='Herr2', coat=(0.05, 0.045, 0.04), beard=1, phase=1.3)
    L.walker((VX + 9, 4, 0), (VX + 3, -12, 0), 300, 480, hat=None, name='Diener', coat=(0.015, 0.015, 0.02), hold=(1,), phase=0.6)
    L.walker((VX + 14, -12, 0), (VX + 14.01, -12, 0), 1, 2, hat=None, name='Gaertner', coat=(0.12, 0.1, 0.07), amp=0.0, apron=(0.2, 0.22, 0.16))
    for k in range(4):                                                           # Kübel mit Buchs
        bm = bmesh.new(); L.bm_cyl(bm, (VX - 15 + k * 10, 10.5, 0), 0.5, 0.4, 0.7, 16, 0); L.obj_from_bm(bm, f'Kuebel{k}', [stone])
        bpy.ops.mesh.primitive_ico_sphere_add(radius=0.65, subdivisions=3, location=(VX - 15 + k * 10, 10.5, 1.3)); bpy.context.object.data.materials.append(fol_mats[0])
    # Tal unterhalb: Hang mit Buchenwald, Ruhrschleife mit Auen und Feldern, Gegenhang, dahinter Essen unter der Rauchglocke
    import land as LD
    def ruhr_x(y):   # Flusslauf (Schleife im Talgrund)
        return 160 * math.sin((y - 300) / 330.0) + 60 * math.sin(y / 140.0 + 0.7)
    def th(x, y):
        base = -110 + 100 * math.exp(-max(0, y - 5) / 120) + 15 * math.sin(x / 160) * math.cos(y / 200) * (1 if y < 400 else 0.25)
        base += 55 * max(0.0, min(1.0, (abs(x) - 700) / 900.0)) * (0.6 + LD.fbm(x / 500.0, y / 500.0, 4))      # seitliche Hügel
        base += 90 * max(0.0, min(1.0, (y - 1900) / 900.0)) * (0.7 + 0.6 * LD.fbm(x / 700.0, y / 700.0, 5, 2.0))  # ferne Höhenzüge
        if 300 < y < 900:                                                                     # Aue: flach, zum Fluss hin abgesenkt
            dx = abs(x - ruhr_x(y))
            base -= 6 * max(0.0, 1 - dx / 160.0)
        return base
    def tw(x, y, z):          # Baumdichte: Hangwald unter der Terrasse, Ufergehölz, Waldstücke auf den Gegenhängen
        d = 0.0
        if 230 < y < 340 and abs(x) < 900: d = 0.9 + 0.3 * LD.fbm(x / 200.0, y / 200.0, 3)   # nah: Einzelbäume (unten)
        if 45 < y <= 230 and abs(x) > 90 + 0.9 * y: d = 0.9                              # außerhalb des Bildes
        if 300 < y < 900 and abs(x - ruhr_x(y)) < 45: d = max(d, 0.8)
        if y > 340: d = max(d, (LD.fbm(x / 380.0, y / 380.0, 4, 5.0) + 0.02) * 2.4 * (1 if y < 1500 or abs(x) > 400 else 0.0))
        if abs(x) < 850 and 560 < y < 1750: d = 0.0                                  # in der Stadt keine Wälder
        return d
    land_m = LD.mat_land('Talboden', r_city=-1e6, r_green=-1e6, moor_h=1e5, field=90, seed=8)
    bm = bmesh.new(); bmesh.ops.create_grid(bm, x_segments=150, y_segments=150, size=1)
    for v in bm.verts:
        x, y = v.co.x * 1500, v.co.y * 1500 + 1400
        v.co = Vector((VX + x, y, th(x, y)))
    tal = L.obj_from_bm(bm, 'Ruhrtal', [land_m])
    for p in tal.data.polygons: p.use_smooth = True
    at = tal.data.attributes.new('wald', 'FLOAT', 'POINT'); ac = tal.data.attributes.new('waldfarbe', 'FLOAT', 'POINT')
    for i, v in enumerate(tal.data.vertices):
        w_ = max(0.0, min(1.0, tw(v.co.x - VX, v.co.y, v.co.z))); at.data[i].value = w_; ac.data[i].value = w_
    tk = LD.tree_kinds('TBaum', seed=23)
    LD.forest(tal, tk, density=0.0035, scale=(0.8, 1.45), seed=31, name='Hangwald')
    rpath = [(VX + ruhr_x(y), y) for y in range(150, 1100, 15)]
    LD.river(rpath, 62, lambda x, y: th(x - VX, y), L.mat_simple('Ruhr', (0.22, 0.25, 0.28), rough=0.05, metal=0.3), name='Fluss', lift=0.4)
    cityb = bmesh.new()
    for k in range(1600):                                                   # dichte Stadt: Häuserblöcke mit Satteldächern
        x = rr.uniform(-850, 850); y = rr.uniform(560, 1750); z0 = th(x, y)
        if abs(x - ruhr_x(y)) < 70 and y < 900: continue
        w_, d_, h_ = rr.uniform(8, 26), rr.uniform(8, 22), rr.uniform(6, 16)
        L.bm_box(cityb, (VX + x, y, z0 + h_ / 2 - 1), (w_, d_, h_), 0)
        roof(cityb, (VX + x, y, z0 + h_ - 1), w_, d_, rr.uniform(3, 6), over=0.3, mi=1, mg=0, axis=rr.choice(('x', 'y')))
    L.obj_from_bm(cityb, 'Essen_Stadt', [L.mat_simple('Stadtwaende', (0.16, 0.12, 0.1), rough=0.9, noise=0.5, noise_scale=0.05),
                                         L.mat_simple('Stadtdaecher', (0.08, 0.075, 0.075), rough=0.8, noise=0.5, noise_scale=0.08)])
    fac2 = L.mat_simple('Essenhallen', (0.16, 0.13, 0.11), rough=0.9)
    for k in range(46):
        x = -660 + k * 29 + rr.uniform(-12, 12); y = rr.uniform(780, 1450); z0 = th(x, y) - 2
        ob, top = L.chimney_stack(VX + x, y, h=rr.uniform(70, 100), r0=3.6, r1=2.1)
        ob.location.z = z0
        L.smoke_plume((top[0], top[1], top[2] + z0 - 8.0), length=rr.uniform(150, 260), radius=rr.uniform(12, 17), wind=(1, 0.1, 0.45), density=rr.uniform(1.1, 1.6),
                      color=(0.075, 0.068, 0.06) if k % 4 else (0.2, 0.19, 0.18), name=f'Essen{k}', speed=0.2)
        bm = bmesh.new(); L.bm_box(bm, (VX + x + 25, y - 10, z0 + 8), (40, 30, 16), 0); L.obj_from_bm(bm, f'Halle{k}', [fac2])
    for k in range(16):
        x = VX + rr.choice((-1, 1)) * rr.uniform(60, 95); y = rr.uniform(-55, 8)
        tree(x, y, h=rr.uniform(10, 15), r=rr.uniform(3, 5), seed=500 + k)
    for k in range(170):                                                        # Wald direkt unter der Balustrade (nah, detailliert)
        y = rr.uniform(45, 235); x = rr.uniform(-1, 1) * (90 + 0.9 * y)
        tree(VX + x, y, h=rr.uniform(15, 22), r=rr.uniform(7, 10), seed=700 + k, z=th(x, y) - 1, fm=fol_wald)
    # Abendlicht schräg von links vorn: Gegenlicht auf Rauch, lange Schatten im Tal; Himmel mit Wolkenbänken
    sdir = Vector((-0.62, 0.72, 0.2)).normalized()
    sun = L.sun((0, 0, 0), energy=4.0, color=(1.0, 0.6, 0.32), angle=1.5, name='Abendsonne')
    sun.rotation_euler = sdir.to_track_quat('Z', 'Y').to_euler()
    LD.sky(sdir, zenith=(0.05, 0.07, 0.12), horizon=(0.85, 0.5, 0.26), sun_col=(1.0, 0.55, 0.25), cloud_dark=(0.07, 0.07, 0.085),
           cloud_lit=(1.0, 0.55, 0.25), cover=0.5, strength=1.1, cloud_scale=1.1, seed=5.0)
    # Dunst: EEVEE verrechnet sich überlappende Volumenkörper gegenseitig -> Talschleier nur UNTER den Rauchfahnen,
    # ferner Dunst nur HINTER dem Fahnenfeld (die Rauchglocke über der Stadt bilden die Fahnen selbst).
    pl_bot = min((o.matrix_world @ Vector(v)).z for o in bpy.data.objects if o.name.startswith('Essen') and o.name[5:].isdigit() for v in o.bound_box)
    tz1 = min(90.0, pl_bot - 2.0)
    L.fog_box((VX, 700, (tz1 - 170) / 2), (1800, 1000, tz1 + 170), density=0.0007, color=(0.9, 0.8, 0.66), name='Talschleier')
    L.fog_box((VX, 2850, 150), (3600, 1900, 500), density=0.00045, color=(0.75, 0.62, 0.5), name='Ferndunst')
    print('Talschleier bis z', round(tz1, 1))
    def _vol_c44(scene, *_):    # Tal-Totale: feine Volumenschichten bis in die Ferne (sonst verschwinden schmale Rauchsäulen)
        e_ = scene.eevee; far = scene.frame_current >= 300
        e_.use_volume_custom_range = far
        if far: e_.volumetric_start, e_.volumetric_end, e_.volumetric_samples, e_.volumetric_tile_size, e_.volumetric_sample_distribution = 3.0, 3900.0, 192, '4', 0.9
    bpy.app.handlers.frame_change_pre.append(_vol_c44)
    c = L.camera(lens=24, name='c44', clip=(0.05, 4000)); cams['c44'] = c
    L.cam_path(c, [(300, (VX - 3, 9.0, 1.66), (VX, -15, 12)), (360, (VX - 2, 4.0, 1.68), (VX, -16, 9)),
                   (410, (VX + 1.0, 7.5, 1.7), (VX + 20, 400, -40)), (450, (VX + 1.5, 10.4, 1.72), (VX + 40, 900, -36)), (510, (VX + 1.52, 10.5, 1.73), (VX + 45, 900, -33))],
               bob=0.012, sway=0.01)

CLIPS = {'c33': (1, 205, 265), 'c44': (300, 450, 510)}
L.drop_volumes_at_cameras(CLIPS, cams)
L.run_clips(CLIPS, cams)
