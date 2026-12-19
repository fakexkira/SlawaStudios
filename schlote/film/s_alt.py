# c04 Armenfriedhof im Nebel · c15 Ducie Bridge über dem Irk · c26 Kennington Common, 10. April 1848
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L
import people as P
L.NOISE_MONO = True

T = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
sc = L.reset()
L.world(sky=((0.5, 0.5, 0.5), (0.25, 0.27, 0.3)), strength=0.8, zr=(-0.05, 0.4))
M = L.mats()
rr = random.Random(1848)
PI = math.pi
cams = {}
mud = L.mat_simple('Matsch', (0.065, 0.05, 0.036), rough=0.4, noise=0.9, noise_scale=1.6)
grassm = L.mat_simple('Gras', (0.07, 0.075, 0.035), rough=0.85, noise=0.6, noise_scale=4)
wood = L.mat_wood('Kreuzholz', c=(0.09, 0.07, 0.05), scale=4)
stone = L.mat_simple('Grabstein', (0.2, 0.2, 0.19), rough=0.8, noise=0.4, noise_scale=6)
try:   # gescannte Oberflächen (Poly Haven, CC0)
    mud = L.mat_ph('brown_mud_03', 1.3, tint=(0.45, 0.4, 0.33), rough_mul=0.5, grime=0.4, name='Matsch_PH')
    stone = L.mat_ph('rustic_stone_wall_02', 1.5, tint=(0.55, 0.55, 0.52), grime=0.6, name='Grabstein_PH')
except Exception as e:
    print('PH Friedhof', e)

# ================================================================ c04 · Armenfriedhof
if L.want('c04'):
    L.plane(1, (0, 30, 0), mud, 'F_Boden', scale_xy=(120, 120))
    bm_w = bmesh.new(); bm_s = bmesh.new(); bm_m = bmesh.new(); bm_g = bmesh.new()
    def mound(bm, x, y, lx, ly, h, rot=0.0):
        """Grabhügel: abgeflachte, leicht unregelmäßige Halbkugel."""
        r = bmesh.ops.create_uvsphere(bm, u_segments=12, v_segments=8, radius=1.0)
        for v in r['verts']:
            co = v.co.copy()
            if co.z < 0: co.z *= 0.05
            co.x *= lx; co.y *= ly; co.z *= h * (1 + 0.12 * math.sin(co.x * 7 + co.y * 5))
            c, s_ = math.cos(rot), math.sin(rot)
            v.co = Vector((x + co.x * c - co.y * s_, y + co.x * s_ + co.y * c, co.z))
    def tuft(bm, x, y, k=1.0):
        """Grasbüschel aus schmalen, gebogenen Halmen."""
        for _ in range(rr.randint(4, 7)):
            a = rr.uniform(0, 2 * PI); h = rr.uniform(0.08, 0.22) * k; lean = rr.uniform(0.02, 0.07)
            dx, dy = math.cos(a), math.sin(a)
            p0 = Vector((x + rr.uniform(-0.03, 0.03), y + rr.uniform(-0.03, 0.03), 0))
            w = 0.008
            vs = [bm.verts.new(p0 + Vector((-dy * w, dx * w, 0))), bm.verts.new(p0 + Vector((dy * w, -dx * w, 0))),
                  bm.verts.new(p0 + Vector((dx * lean, dy * lean, h)))]
            bm.faces.new(vs)
    def headstone(bm, x, y, k, tilt, rot):
        """Sandsteingrabstein mit Rundbogen, leicht schief eingesunken."""
        w, t, hh = 0.42 * k, 0.09, 0.55 * k
        r = bmesh.ops.create_cube(bm, size=1.0)
        for v in r['verts']: v.co = Vector((v.co.x * w, v.co.y * t, (v.co.z + 0.5) * hh - 0.08))
        r2 = bmesh.ops.create_cone(bm, cap_ends=True, segments=14, radius1=w / 2, radius2=w / 2, depth=t)
        for v in r2['verts']:
            co = v.co.copy(); v.co = Vector((co.x, co.z, co.y + hh - 0.08))
        for v in r['verts'] + r2['verts']:
            co = v.co
            co = Vector((co.x, co.y * math.cos(tilt) - co.z * math.sin(tilt), co.y * math.sin(tilt) + co.z * math.cos(tilt)))
            c, s_ = math.cos(rot), math.sin(rot)
            v.co = Vector((x + co.x * c - co.y * s_, y + co.x * s_ + co.y * c, co.z))
    for row in range(18):
        for i in range(20):
            x = -14 + i * 1.45 + rr.uniform(-0.2, 0.2); y = 2 + row * 1.6 + rr.uniform(-0.2, 0.2)
            if abs(x) < 1.0: continue                                   # Weg
            small = rr.random() < 0.6
            k = 0.55 if small else 1.0
            tilt = rr.uniform(-0.12, 0.12)
            mound(bm_m, x + rr.uniform(-0.05, 0.05), y - 0.5 * k, 0.26 * k + 0.06, 0.6 * k + 0.12, rr.uniform(0.07, 0.13), rr.uniform(-0.08, 0.08))
            for _ in range(rr.randint(1, 4)):
                tuft(bm_g, x + rr.uniform(-0.6, 0.6), y + rr.uniform(-1.2, 0.4), rr.uniform(0.7, 1.3))
            if rr.random() < 0.75:
                v1 = L.bm_box(bm_w, (0, 0, 0.45 * k), (0.06, 0.05, 0.9 * k), 0); v2 = L.bm_box(bm_w, (0, 0, 0.66 * k), (0.4 * k, 0.05, 0.06), 0)
            else:
                headstone(bm_s, x, y, k, rr.uniform(-0.18, 0.12), tilt)
                continue
            bm_w.verts.ensure_lookup_table()
            for v in bm_w.verts[-16:]:
                co = v.co.copy(); co.x, co.z = co.x * math.cos(tilt) - co.z * math.sin(tilt), co.x * math.sin(tilt) + co.z * math.cos(tilt)
                v.co = co + Vector((x, y, 0))
    for _ in range(900):                                                # Gras auch zwischen den Reihen und am Weg
        tuft(bm_g, rr.uniform(-15, 15), rr.uniform(-0.5, 30), rr.uniform(0.6, 1.2))
    kr = L.obj_from_bm(bm_w, 'Kreuze', [wood]); st_ = L.obj_from_bm(bm_s, 'Steine', [stone])
    for ob in (kr, st_):
        bv = ob.modifiers.new('bev', 'BEVEL'); bv.width = 0.012; bv.segments = 2; bv.limit_method = 'ANGLE'
    try: erde = L.mat_ph('brown_mud_02', 1.3, tint=(0.3, 0.25, 0.2), rough_mul=0.8, grime=0.3, name='Erde_PH')
    except Exception: erde = L.mat_simple('Erde', (0.075, 0.06, 0.04), rough=0.95, noise=0.9, noise_scale=10)
    hg = L.obj_from_bm(bm_m, 'Huegel', [erde])
    for f in hg.data.polygons: f.use_smooth = True
    gr = L.obj_from_bm(bm_g, 'Grasbueschel', [L.mat_simple('Grashalm', (0.07, 0.075, 0.04), rough=0.8, noise=0.5, noise_scale=30)])
    # eisernes Gitter um ein besseres Grab (Kontrast: Armengrab ohne Stein)
    bm = bmesh.new()
    for (gx, gy) in ((-3.4, 12.2),):
        for e in range(4):
            for j in range(9 if e % 2 == 0 else 13):
                u = j / (8 if e % 2 == 0 else 12)
                px, py = [(gx - 0.6 + 1.2 * u, gy - 1.0), (gx + 0.6, gy - 1.0 + 2.0 * u), (gx + 0.6 - 1.2 * u, gy + 1.0), (gx - 0.6, gy + 1.0 - 2.0 * u)][e]
                L.bm_cyl(bm, (px, py, 0), 0.008, 0.008, 0.55, 6, 0)
                L.bm_cyl(bm, (px, py, 0.55), 0.016, 0.0, 0.05, 6, 0)
        for zz in (0.12, 0.48):
            L.bm_box(bm, (gx, gy - 1.0, zz), (1.2, 0.015, 0.02), 0); L.bm_box(bm, (gx, gy + 1.0, zz), (1.2, 0.015, 0.02), 0)
            L.bm_box(bm, (gx - 0.6, gy, zz), (0.015, 2.0, 0.02), 0); L.bm_box(bm, (gx + 0.6, gy, zz), (0.015, 2.0, 0.02), 0)
    L.obj_from_bm(bm, 'Grabgitter', [M['iron']])
    bm = bmesh.new(); headstone(bm, -3.4, 13.1, 1.5, -0.03, 0.0); gs = L.obj_from_bm(bm, 'Grabmal', [stone])
    bv = gs.modifiers.new('bev', 'BEVEL'); bv.width = 0.015; bv.segments = 2; bv.limit_method = 'ANGLE'
    # frisches Kindergrab: aufgeworfene Erde, Erdhaufen daneben, Schaufel, Trauernde
    bm = bmesh.new(); mound(bm, 1.9, 9.2, 0.3, 0.6, 0.17, 0.04); mound(bm, 2.75, 9.4, 0.32, 0.3, 0.22, 0.6)
    fg = L.obj_from_bm(bm, 'Frischgrab', [L.mat_simple('FrischeErde', (0.1, 0.062, 0.035), rough=0.75, noise=1.0, noise_scale=14)])
    for f in fg.data.polygons: f.use_smooth = True
    dp = fg.modifiers.new('sub', 'SUBSURF'); dp.levels = 1; dp.render_levels = 2
    tx = bpy.data.textures.new('Schollen', 'CLOUDS'); tx.noise_scale = 0.06
    dm = fg.modifiers.new('disp', 'DISPLACE'); dm.texture = tx; dm.strength = 0.035; dm.mid_level = 0.5
    bm = bmesh.new(); L.bm_box(bm, (0, 0, 0.35), (0.05, 0.04, 0.7), 0); L.bm_box(bm, (0, 0, 0.5), (0.3, 0.04, 0.05), 0)
    cr = L.obj_from_bm(bm, 'NeuesKreuz', [L.mat_wood('Neuholz', c=(0.3, 0.22, 0.13))]); cr.location = (1.9, 9.75, 0.08); cr.rotation_euler = (0, 0.04, 0.03)
    bv = cr.modifiers.new('bev', 'BEVEL'); bv.width = 0.006; bv.segments = 1
    # Spaten: Holzstiel mit Griff, Eisenblatt, im Erdhaufen steckend
    bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0.26), 0.016, 0.016, 0.82, 10, 0); L.bm_box(bm, (0, 0, 1.1), (0.13, 0.025, 0.03), 0)
    L.bm_box(bm, (0, 0, 0.12), (0.19, 0.012, 0.28), 1); L.bm_cyl(bm, (0, 0, 0.24), 0.022, 0.018, 0.08, 10, 1)
    sh = L.obj_from_bm(bm, 'Spaten', [L.mat_wood('Stielholz', c=(0.16, 0.11, 0.06)), M['iron']]); sh.location = (2.8, 9.45, 0.0); sh.rotation_euler = (0.22, -0.18, 0.5)
    mourner = L.walker((3.3, 10.4, 0), (3.30001, 10.39999, 0), 1, 2, hat='shawl', female=True, name='Trauernde', amp=0.0, coat=(0.03, 0.03, 0.035), hold=(-1, 1))
    mourner.rotation_euler = (0.12, 0, 2.3)
    L.walker((-6, 40, 0), (-5.99, 40.01, 0), 1, 2, hat='top', name='Kuester', amp=0.0)
    # Kirchhofmauer, toter Baum, Schlote im Nebel
    bm = bmesh.new()
    for sx in (-1, 1): L.bm_box(bm, (sx * 16, 18, 0.9), (0.5, 40, 1.8), 0)
    L.bm_box(bm, (-8.85, -1, 0.9), (14.3, 0.5, 1.8), 0); L.bm_box(bm, (8.85, -1, 0.9), (14.3, 0.5, 1.8), 0); L.bm_box(bm, (sx * 0, 46, 0.9), (32, 0.5, 1.8), 0)
    L.obj_from_bm(bm, 'Mauer', [M['brick2']])
    bm = bmesh.new()                                                    # Abdecksteine auf der Mauer
    for sx in (-1, 1): L.bm_box(bm, (sx * 16, 18, 1.86), (0.66, 40.2, 0.12), 0)
    L.bm_box(bm, (-8.85, -1, 1.86), (14.4, 0.66, 0.12), 0); L.bm_box(bm, (8.85, -1, 1.86), (14.4, 0.66, 0.12), 0); L.bm_box(bm, (0, 46, 1.86), (32.2, 0.66, 0.12), 0)
    L.obj_from_bm(bm, 'Mauerabdeckung', [stone])
    bm = bmesh.new()
    def branch(p, d, l, r, depth):
        e = p + d * l; v = L.bm_cyl(bm, (0, 0, 0), r, r * 0.65, l, 6, 0)
        q = d.to_track_quat('Z', 'Y')
        for vv in v: vv.co = q @ vv.co + p
        if depth > 0:
            for _ in range(2 if depth < 3 else 3):
                nd = (d + Vector((rr.uniform(-0.8, 0.8), rr.uniform(-0.8, 0.8), rr.uniform(0.0, 0.6)))).normalized()
                branch(e, nd, l * 0.68, r * 0.62, depth - 1)
    branch(Vector((-5, 14, 0)), Vector((0.1, 0, 1)), 3.0, 0.22, 5)
    branch(Vector((9, 26, 0)), Vector((-0.15, 0.05, 1)), 2.6, 0.2, 4)
    branch(Vector((-11, 31, 0)), Vector((0.1, -0.1, 1)), 3.4, 0.25, 5)
    L.obj_from_bm(bm, 'Baum', [L.mat_wood('Rinde', c=(0.03, 0.025, 0.02))])
    for (x, y, h) in ((-30, 90, 45), (10, 110, 52), (35, 80, 40), (-60, 120, 55)):
        ob, top = L.chimney_stack(x, y, h)
    L.fog_box((0, 40, 6), (120, 120, 12), density=0.04, color=(0.75, 0.76, 0.78), name='Friedhofsnebel')
    L.sun((20, 0, 160), energy=1.4, color=(0.85, 0.88, 0.95), angle=10, name='F_Sonne')
    # --- Übertriebene Verwahrlosung: Tor, Pfeiler, Brennnesseln, Unkraut, Baumstümpfe, offene Armengrube, Totengräber, mehr Trauernde
    bm = bmesh.new()
    for sx in (-1, 1):
        L.bm_box(bm, (sx * 1.85, -1, 1.25), (0.6, 0.6, 2.5), 0); L.bm_box(bm, (sx * 1.85, -1, 2.55), (0.72, 0.72, 0.12), 0)
        L.bm_cyl(bm, (sx * 1.85, -1, 2.61), 0.22, 0.05, 0.35, 12, 0)
    pf = L.obj_from_bm(bm, 'Torpfeiler', [stone]); bv = pf.modifiers.new('bev', 'BEVEL'); bv.width = 0.02; bv.segments = 2
    try:
        L.ph_obj('large_iron_gate', (-1.56, 0.47, 0), (0, 0, PI / 2 + 0.12), 0.85, name='Friedhofstor', tint=(0.35, 0.3, 0.27))
    except Exception as e:
        print('PH Tor', e)
    def weed(aid, n, sc, area, tint=(0.55, 0.55, 0.45)):
        for i in range(n):
            x, y = rr.uniform(*area[0]), rr.uniform(*area[1])
            if abs(x) < 0.75 and y < 31: x = math.copysign(0.75 + rr.uniform(0, 0.5), x if x else 1)   # Weg frei halten
            k = rr.uniform(*sc)
            L.ph_part(aid, None, (x, y, 0), (0, 0, rr.uniform(0, 6.28)), k, name=f'{aid}_{i}', tint=tint, rr=rr)
    try:
        weed('grass_medium_01', 240, (0.9, 1.5), ((-15.5, 15.5), (-0.5, 31)))
        weed('nettle_plant', 110, (2.6, 4.2), ((-15.5, 15.5), (0, 31)))
        weed('weed_plant_02', 90, (1.4, 2.4), ((-15.5, 15.5), (0, 31)))
        for i in range(60):                                                # dicht an der Mauer: Nesseln und Gras hochgewuchert
            sx = rr.choice((-1, 1)); L.ph_part('nettle_plant', None, (sx * rr.uniform(14.6, 15.6), rr.uniform(0, 44), 0), (0, 0, rr.uniform(0, 6.3)), rr.uniform(3.5, 5.0), name=f'Wandnessel{i}', tint=(0.55, 0.55, 0.45), rr=rr)
        for i in range(40):
            L.ph_part('grass_medium_01', None, (rr.uniform(-8, 8), rr.uniform(-0.6, 0.4), 0), (0, 0, rr.uniform(0, 6.3)), rr.uniform(1.2, 1.8), name=f'Tormoos{i}', tint=(0.55, 0.55, 0.45), rr=rr)
        L.ph_obj('dead_tree_trunk', (7.5, 19.0, 0.0), (0, 0, 0.6), 1.3, name='Stamm1', tint=(0.5, 0.45, 0.4))
        L.ph_obj('dead_tree_trunk', (-9.0, 6.5, 0.0), (0, 0, -0.9), 1.1, name='Stamm2', tint=(0.5, 0.45, 0.4))
        for i, (x, y) in enumerate(((-10.5, 21.0), (6.0, 4.5), (12.0, 13.0), (-13.0, 3.0))):
            L.ph_obj('tree_stump_01', (x, y, 0), (0, 0, rr.uniform(0, 6)), rr.uniform(0.8, 1.2), name=f'Stumpf{i}', tint=(0.5, 0.45, 0.4))
    except Exception as e:
        print('PH Bewuchs', e)
    # offene Armengrube: Erdwall rundum, dunkles Loch, Bohlen quer, Totengräber mit Spaten
    GX, GY = -2.5, 11.6
    bm = bmesh.new()
    for (ox, oy, lx, ly) in ((0, -1.15, 1.9, 0.45), (0, 1.15, 1.9, 0.45), (-1.15, 0, 0.45, 1.9), (1.15, 0, 0.45, 1.9)):
        mound(bm, GX + ox, GY + oy, lx / 2, ly / 2, 0.28)
    mound(bm, GX + 1.9, GY + 0.4, 0.6, 0.9, 0.55, 0.3)
    gw = L.obj_from_bm(bm, 'Grubenwall', [erde])
    for f in gw.data.polygons: f.use_smooth = True
    gd = gw.modifiers.new('sub', 'SUBSURF'); gd.levels = 1; gd.render_levels = 2
    gm = gw.modifiers.new('disp', 'DISPLACE'); gm.texture = bpy.data.textures.get('Schollen'); gm.strength = 0.05
    bm = bmesh.new(); L.bm_box(bm, (GX, GY, 0.012), (1.75, 1.75, 0.02), 0)
    L.obj_from_bm(bm, 'Grubenloch', [L.mat_simple('Grubenschwarz', (0.004, 0.003, 0.002), rough=1.0)])
    bm = bmesh.new()
    for k in range(3): L.bm_box(bm, (GX - 0.6 + k * 0.6, GY, 0.2), (0.24, 2.6, 0.05), 0, rot_z=rr.uniform(-0.08, 0.08))
    L.obj_from_bm(bm, 'Bohlen', [L.mat_planks('Bohlen', c=(0.09, 0.07, 0.05), w=0.24)])
    dig = L.walker((GX + 1.4, GY - 1.3, 0), (GX + 1.4001, GY - 1.3001, 0), 1, 2, hat='cap', name='Totengraeber', amp=0.0, coat=(0.035, 0.03, 0.025), hold=(1,))
    dig.rotation_euler = (0.18, 0, 2.6)
    try:
        L.ph_obj('rusted_spade_01', (GX + 1.0, GY - 1.55, 0.0), (-0.25, 0.0, 0.4), 1.0, name='Spaten2', tint=(0.5, 0.45, 0.4))
        L.ph_obj('picke_dirty_01', (2.55, 8.85, 0.04), (PI / 2, 0, 1.2), 1.0, name='Picke', tint=(0.5, 0.45, 0.4))
        L.ph_obj('wooden_lantern_01', (1.45, 9.7, 0.0), (0, 0, 0.4), 1.0, name='Grablaterne', tint=(0.5, 0.45, 0.4))
        L.point((1.45, 9.7, 0.3), energy=6, color=(1.0, 0.55, 0.2), size=0.03, name='Grablicht')
    except Exception as e:
        print('PH Werkzeug', e)
    mm = L.walker((3.95, 9.55, 0), (3.95001, 9.54999, 0), 1, 2, hat='cap', name='Trauernder', amp=0.0, coat=(0.035, 0.032, 0.03), hold=(-1, 1))
    mm.rotation_euler = (0.08, 0, 2.0)
    mk = L.walker((2.75, 10.85, 0), (2.75001, 10.84999, 0), 1, 2, hat='shawl', child=True, female=True, name='Trauerkind', amp=0.0, coat=(0.04, 0.035, 0.03))
    mk.rotation_euler = (0.05, 0, 2.9)
    c = L.camera(lens=26, name='c04'); cams['c04'] = c
    L.cam_path(c, [(1, (0, -3.5, 1.65), (0, 20, 1.2)), (60, (0.1, 4, 1.65), (0.5, 14, 0.8)), (110, (0.6, 7.0, 1.6), (2.0, 9.8, 0.55)),
                   (150, (0.85, 7.5, 1.5), (2.15, 9.95, 0.65)), (210, (0.87, 7.55, 1.49), (2.15, 9.97, 0.64))], bob=0.015, bob_freq=1.4, sway=0.01)

# ================================================================ c15 · Ducie Bridge, Blick auf den Irk
if L.want('c15'):
    BX = 300.0
    water = L.mat_simple('Irkwasser', (0.012, 0.014, 0.01), rough=0.22, noise=0.6, noise_scale=0.6)
    L.plane(1, (BX, 0, -8), water, 'Irk', scale_xy=(200, 18))
    bank = L.mat_simple('Ufer', (0.04, 0.035, 0.03), rough=0.6, noise=0.9, noise_scale=2)
    try: bank = L.mat_ph('brown_mud_02', 1.6, tint=(0.33, 0.3, 0.24), rough_mul=0.45, grime=0.6, name='Ufer_PH')
    except Exception as e: print('PH Ufer', e)
    bm = bmesh.new()
    for sy in (-1, 1):
        for i in range(30):
            x = BX - 80 + i * 6
            L.bm_box(bm, (x, sy * 13, -6), (6.2, 8, 4.5 + rr.uniform(-1, 1)), 0, rot_z=rr.uniform(-0.1, 0.1))
    L.obj_from_bm(bm, 'Boeschung', [bank])
    # Häuser direkt am Wasser (gleiches Reihenhausmodell wie in den Straßen, höher, verrußt), Abtritte über dem Fluss
    import arch as A
    for sy in (-1, 1):
        ob, _ = A.row(BX - 72, 144, 9.6, sy, floors=(3, 4), lit_p=0.3, seed=40 + sy, depth=7.0, gaps=((BX - 8, BX + 7),))
        ob.location.z = -4.3
    bm = bmesh.new()
    for sy in (-1, 1):
        x = BX - 68
        while x < BX + 68:
            if abs(x - BX) > 8 and rr.random() < 0.55:
                yy = sy * 9.05; zz = rr.choice((-2.4, 0.5))
                L.bm_box(bm, (x, yy, zz), (1.1, 1.0, 1.9), 0)                       # Bretterverschlag
                L.bm_box(bm, (x, yy, zz + 1.0), (1.3, 1.2, 0.08), 0)
                for k in (-0.45, 0.45): L.bm_box(bm, (x + k, yy + sy * 0.3, zz - 1.0 - 1.3), (0.09, 0.09, 2.7), 0)   # Stützen/Streben
                L.bm_box(bm, (x, yy - sy * 0.05, zz - 1.2), (0.25, 0.25, 0.4), 0)  # Fallschacht
            x += rr.uniform(3.5, 7)
    ab = L.obj_from_bm(bm, 'Abtritte', [M['wood']])
    # Gerberei-Schornsteine, Abfall, Schaumflecken, Gase
    for (x, y, h) in ((BX - 30, 25, 30), (BX + 40, -28, 36), (BX + 70, 35, 42)):
        ob, top = L.chimney_stack(x, y, h); ob.location.z = -6
        L.smoke_plume((top[0], top[1], top[2] - 6), length=40, radius=4, wind=(1, 0.4, 0.2), density=0.4, name='IrkRauch')
    bm = bmesh.new()
    for i in range(160):
        L.bm_box(bm, (BX + rr.uniform(-60, 60), rr.choice((-1, 1)) * rr.uniform(7.5, 9.5), -7.6 + rr.uniform(0, 0.8)), (rr.uniform(0.2, 0.8),) * 3, 0, rot_z=rr.uniform(0, 3))
    L.obj_from_bm(bm, 'Unrat', [L.mat_simple('Unrat', (0.06, 0.05, 0.03), rough=0.8, noise=0.9, noise_scale=10)])
    bm = bmesh.new()
    for i in range(260):                                                  # Schaum: unregelmäßige, schmutzig-gelbe Fladen
        c_ = Vector((rr.uniform(-100, 100), rr.uniform(-7, 7), 0)); r = rr.uniform(0.1, 0.45)
        e = bmesh.ops.create_icosphere(bm, subdivisions=2, radius=r)
        for v in e['verts']:
            n_ = v.co.normalized(); v.co = Vector((v.co.x * rr.uniform(1.0, 1.0) * (1.6 + 0.4 * math.sin(5 * n_.y + i)), v.co.y * (1 + 0.35 * math.sin(4 * n_.x + i)), max(v.co.z, 0) * 0.12)) + c_
    foam = L.obj_from_bm(bm, 'Schaum', [L.mat_simple('Schaum', (0.075, 0.065, 0.035), rough=0.45, noise=0.7, noise_scale=30)])
    for p_ in foam.data.polygons: p_.use_smooth = True
    foam.location = (BX, 0, -7.98); L.drv(foam, 'location', f'{BX}+((frame*0.03)%40)-20', 0)
    L.fog_box((BX, 0, -4), (180, 40, 8), density=0.014, color=(0.6, 0.62, 0.5), name='Irkdunst')
    # Brücke: Steinbrüstung, Pflaster, Laterne
    bstone = L.mat_simple('Bruecke', (0.25, 0.23, 0.2), rough=0.8, noise=0.6, noise_scale=3)
    try: bstone = L.mat_ph('rustic_stone_wall_02', 1.5, tint=(0.6, 0.57, 0.52), grime=0.6, soot=(-6.0, 1.0), name='Bruecke_PH')
    except Exception as e: print('PH Bruecke', e)
    # Übertrieben: Treibgut im Irk, zerbrochene Fässer und Kisten am Ufer, Ratten, Pfähle, ausgekippter Unrat
    try:
        for i in range(70):
            x = BX + rr.uniform(8, 70) * rr.choice((1, 1, 1, -1)); y = rr.uniform(-7.5, 7.5)
            kind = rr.random()
            if kind < 0.3: L.ph_obj('wooden_crate_02', (x, y, -8.18), (rr.uniform(-0.3, 0.3), rr.uniform(-0.3, 0.3), rr.uniform(0, 6)), rr.uniform(0.7, 1.0), name=f'TreibK{i}', tint=(0.35, 0.3, 0.25))
            elif kind < 0.55: L.ph_obj('wine_barrel_01', (x, y, -8.25), (PI / 2, 0, rr.uniform(0, 6)), 0.8, name=f'TreibF{i}', tint=(0.35, 0.3, 0.25))
            else: L.ph_part('dead_tree_trunk', 0, (x, y, -8.08), (0, 0, rr.uniform(0, 6)), rr.uniform(0.4, 0.9), name=f'TreibH{i}', tint=(0.3, 0.27, 0.22))
        for i in range(60):
            sy = rr.choice((-1, 1)); x = BX + rr.uniform(-60, 70); y = sy * rr.uniform(8.6, 9.6)
            k = rr.random()
            if k < 0.35: L.ph_obj('wooden_barrels_01', (x, y, -7.75), (0, rr.uniform(-0.2, 0.2), rr.uniform(0, 6)), rr.uniform(0.7, 1.0), name=f'UferFass{i}', tint=(0.35, 0.3, 0.25))
            elif k < 0.6: L.ph_obj('wooden_crate_01', (x, y, -7.75), (rr.uniform(-0.4, 0.4), 0, rr.uniform(0, 6)), 0.9, name=f'UferKiste{i}', tint=(0.35, 0.3, 0.25))
            elif k < 0.8: L.ph_obj('street_rat', (x, y, -7.72), (0, 0, rr.uniform(0, 6)), 1.0, name=f'UferRatte{i}')
            else: L.ph_part('weed_plant_02', None, (x, y, -7.75), (0, 0, rr.uniform(0, 6)), rr.uniform(2, 3), name=f'UferKraut{i}', tint=(0.4, 0.42, 0.3), rr=rr)
    except Exception as e:
        print('PH Irk', e)
    bm = bmesh.new()
    for i in range(26):                                                   # alte Pfähle im Wasser
        x = BX + rr.uniform(-50, 70); y = rr.choice((-1, 1)) * rr.uniform(5, 8)
        L.bm_cyl(bm, (x, y, -8.6), 0.12, 0.1, rr.uniform(1.2, 2.6), 8, 0)
    pf = L.obj_from_bm(bm, 'Pfaehle', [M['wood']])
    for p_ in pf.data.polygons: p_.use_smooth = True
    bm = bmesh.new(); L.bm_box(bm, (BX, 0, -0.5), (10, 40, 1.0), 0)
    for sx in (-1, 1):
        L.bm_box(bm, (BX + sx * 4.8, 0, 0.5), (0.45, 40, 1.0), 0)
    L.bm_box(bm, (BX, 0, -4), (10, 3, 6), 0)
    L.obj_from_bm(bm, 'Bruecke', [bstone])
    bm = bmesh.new(); L.bm_box(bm, (BX, 0, 0.01), (9.2, 40, 0.02), 0); L.obj_from_bm(bm, 'Brueckenpflaster', [M['cobble']])
    L.walker((BX - 2, -18, 0), (BX - 1.5, 18, 0), 300, 480, hat='cap', name='Bruecke1'); L.walker((BX + 2, 15, 0), (BX + 2.5, -15, 0), 300, 480, hat='shawl', female=True, name='Bruecke2', phase=1.4)
    L.sun((35, 0, 120), energy=1.6, color=(0.9, 0.85, 0.7), angle=6, name='I_Sonne')
    c = L.camera(lens=22, name='c15'); cams['c15'] = c
    L.cam_path(c, [(300, (BX + 1.5, -12, 1.68), (BX + 4, 6, 1.2)), (350, (BX + 3.5, -3, 1.66), (BX + 12, 2, -3)),
                   (390, (BX + 4.2, -0.5, 1.66), (BX + 18, 2, -6)), (420, (BX + 5.12, 0.2, 1.5), (BX + 40, 1.0, -7.5)),
                   (480, (BX + 5.13, 0.22, 1.5), (BX + 40, 1.6, -7.7))], bob=0.016, bob_freq=1.7, sway=0.01)

# ================================================================ c26 · Kennington Common, 10. April 1848, Regen
if L.want('c26'):
    KX = -300.0
    wiese = L.mat_simple('Wiese_nass', (0.05, 0.06, 0.04), rough=0.3, noise=0.8, noise_scale=1.5)
    try: wiese = L.mat_ph('brown_mud_03', 1.3, tint=(0.36, 0.36, 0.28), rough_mul=0.3, grime=0.5, name='Common_PH')   # zertrampelt, nass
    except Exception as e: print('PH Common', e)
    L.plane(1, (KX, 0, 0), wiese, 'Common', scale_xy=(260, 260))
    try:
        for i in range(260):                                             # Grasreste zwischen den Füßen
            x, y = KX + rr.uniform(-25, 25), rr.uniform(-18, 40)
            if abs(x - KX) < 1.2 and -16 < y < 3: continue
            L.ph_part('grass_medium_01', None, (x, y, 0), (0, 0, rr.uniform(0, 6.3)), rr.uniform(0.8, 1.3), name=f'KGras{i}', tint=(0.45, 0.48, 0.36), rr=rr)
    except Exception as e:
        print('PH KGras', e)
    coats = [(0.03, 0.028, 0.026), (0.05, 0.04, 0.03), (0.02, 0.025, 0.035), (0.06, 0.05, 0.04), (0.1, 0.03, 0.025), (0.04, 0.04, 0.04)]
    crowd = []
    for i in range(300):
        a = rr.uniform(0, 2 * PI); r = 2.0 + abs(rr.gauss(0, 7.5))
        x, y = KX + r * math.cos(a), 6 + r * math.sin(a) * 1.4
        if abs(x - KX - 0.0) < 1.4 and -14 < y < 3.5: continue          # Gasse für die Kamera
        hat = rr.choice(('cap', 'cap', 'top', None, 'shawl'))
        P.STRINGS = math.hypot(x - KX, y - max(-16, min(2, y))) < 9     # Fäden nur nahe der Kamerafahrt (Speicher)
        w = L.walker((x, y, 0), (x + 0.0002, y + 0.0002, 0), 1, 2, hat=hat, female=hat == 'shawl', name=f'M{i}', amp=0.0, coat=coats[rr.randrange(6)], phase=rr.uniform(0, 6))
        w.rotation_euler.z = math.atan2(18 - y, KX - x) - PI / 2 + rr.uniform(-0.4, 0.4)
        L.drv(w, 'rotation_euler', f'{w.rotation_euler.z:.3f}+0.05*sin(frame*0.05+{i})', 2)
        crowd.append(w)
    for i in range(80):                                                     # Schirme
        w = crowd[rr.randrange(len(crowd))]
        bm = bmesh.new(); sp = bmesh.ops.create_cone(bm, cap_ends=False, segments=10, radius1=0.55, radius2=0.02, depth=0.3)
        for v in sp['verts']: v.co.z += 1.35
        L.bm_cyl(bm, (0, 0, 0.6), 0.008, 0.008, 0.9, 6, 1)
        u = L.obj_from_bm(bm, f'Schirm{i}', [L.mat_simple('Schirmstoff', (0.015, 0.015, 0.018), rough=0.4), M['iron']]); u.parent = w; u.location = (0.15, 0.1, 0.1)
    # Banner an Stangen
    for j, (fn, x, y, rz) in enumerate((('banner_charter', KX - 4, 10, 0.1), ('banner_vote', KX + 5, 14, -0.2), ('banner_bread', KX + 9, 6, -0.5), ('banner_labour', KX - 9, 16, 0.3))):
        e = bpy.data.objects.new(f'Banner{j}', None); e.location = (x, y, 0); e.rotation_euler.z = rz; L.link(e)
        bm = bmesh.new()
        for sx in (-1.35, 1.35): L.bm_cyl(bm, (sx, 0, 0), 0.03, 0.03, 4.2, 6, 0)
        poles = L.obj_from_bm(bm, f'Stangen{j}', [M['wood']]); poles.parent = e
        tp = L.text_plane(os.path.join(T, fn + '.png'), 2.7, (0, -0.02, 3.2), rot=(PI / 2, 0, 0), name=f'Tuch{j}', rough=0.9); tp.parent = e
        L.drv(tp, 'rotation_euler', f'{PI / 2:.4f}+0.06*sin(frame*0.09+{j})', 0)
    # Rednerwagen
    bm = bmesh.new(); L.bm_box(bm, (KX, 22, 1.1), (5, 2.6, 0.2), 0)
    L.bm_box(bm, (KX, 22.4, 1.55), (8.0, 4.0, 0.12), 0)                 # erhöhte Tribüne hinter dem Wagen
    for sx in (-3.8, -1.3, 1.3, 3.8):
        for sy in (20.6, 24.2): L.bm_box(bm, (KX + sx, sy, 0.75), (0.16, 0.16, 1.5), 0)
    for sx in range(-4, 5): L.bm_box(bm, (KX + sx * 0.95, 20.45, 2.0), (0.05, 0.05, 0.9), 0)
    L.bm_box(bm, (KX, 20.45, 2.45), (8.0, 0.08, 0.08), 0)
    for sx in (-2, 2):
        for sy in (-1.2, 1.2):
            v = L.bm_cyl(bm, (0, 0, -0.08), 0.6, 0.6, 0.16, 16, 0)
            for vv in v: vv.co = Vector((vv.co.x + KX + sx, sy + 22 + vv.co.z, vv.co.y + 0.6))
    L.obj_from_bm(bm, 'Wagen', [M['wood']])
    sp_ = L.walker((KX, 22, 1.2), (KX + 0.0001, 21.9999, 1.2), 1, 2, hat='top', name='Redner', amp=0.0, scale=1.05); sp_.rotation_euler.z = PI
    for j, (dx, dy, hat) in enumerate(((-2.6, 23.0, 'top'), (-1.6, 23.4, None), (1.9, 23.1, 'top'), (2.9, 23.5, 'cap'), (3.6, 22.8, 'top'))):
        t_ = L.walker((KX + dx, dy, 1.61), (KX + dx + 0.0001, dy - 0.0001, 1.61), 1, 2, hat=hat, name=f'Tribuene{j}', amp=0.0, coat=coats[j % 6])
        t_.rotation_euler.z = PI + rr.uniform(-0.3, 0.3)
    for ch in sp_.children:
        if '_arm1' in ch.name: ch.rotation_euler.x = 0; L.drv(ch, 'rotation_euler', '2.6+0.3*sin(frame*0.12)', 0)
    L.rain((KX, 4, 0), (30, 30, 7), count=6000, speed=10, length=0.4, strength=0.1, name='K_Regen', keep_out=(KX - 1.2, KX + 1.5, -18, 3.2))
    L.fog_box((KX, 20, 10), (200, 200, 20), density=0.018, color=(0.7, 0.72, 0.75), name='K_Dunst')
    L.sun((40, 0, 30), energy=1.8, color=(0.82, 0.86, 0.95), angle=12, name='K_Sonne')
    P.STRINGS = True
    for (x, y, h) in ((KX - 40, 80, 40), (KX + 30, 95, 48)):
        L.chimney_stack(x, y, h)
    c = L.camera(lens=22, name='c26'); cams['c26'] = c
    L.cam_path(c, [(600, (KX + 0.2, -16, 1.66), (KX + 0.5, 20, 2.4)), (660, (KX + 0.0, -7, 1.66), (KX - 4, 10, 3.5)),
                   (700, (KX + 0.2, -1.5, 1.66), (KX + 5, 14, 3.4)), (740, (KX + 0.3, 1.6, 1.88), (KX, 22, 2.6)),
                   (800, (KX + 0.31, 1.65, 1.88), (KX, 22, 2.65))], bob=0.018, bob_freq=1.6, shake=0.003, sway=0.012)

CLIPS = {'c04': (1, 150, 210), 'c15': (300, 420, 480), 'c26': (600, 740, 800)}
L.run_clips(CLIPS, cams)
