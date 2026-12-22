# Gegenwart – c40 Rana Plaza, Savar 2013 (Nähsaal, Einsturz) · c41 Manchester heute, Engels-Statue · c42 Wecker 05:30
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector, Euler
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
if L.want('c40'):
    CRASH = 112
    concrete = L.mat_plaster('Beton', c=(0.36, 0.35, 0.32), stain=0.0, scale=2.0)
    tiles = L.mat_simple('Fliesen', (0.42, 0.4, 0.37), rough=0.35, noise=0.4, noise_scale=6)
    wallp = L.mat_plaster('Wand', c=(0.5, 0.52, 0.45), stain=0.5, scale=1.5)
    try:   # gescannte Oberflächen (Poly Haven, CC0)
        concrete = L.mat_ph('concrete_wall_008', 2.4, tint=(0.6, 0.59, 0.56), grime=0.5, name='Beton_PH')
        tiles = L.mat_ph('concrete_floor_worn_001', 3.0, tint=(0.7, 0.68, 0.64), rough_mul=0.7, grime=0.3, name='Boden_PH')
        wallp = L.mat_ph('worn_cracked_plaster', 1.8, tint=(0.72, 0.78, 0.68), grime=0.5, name='Wand_PH')
    except Exception as e:
        print('PH Rana', e)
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
    def sew_machine(bm, x, y):
        """Industrie-Steppstichmaschine: Grundplatte, Ständer, Arm, Kopf, Handrad, Garnrolle."""
        L.bm_box(bm, (x, y, 0.775), (0.48, 0.2, 0.03), 0)                       # Grundplatte
        L.bm_box(bm, (x + 0.17, y, 0.9), (0.09, 0.13, 0.22), 0)                 # Ständer
        L.bm_box(bm, (x + 0.02, y, 1.0), (0.38, 0.1, 0.07), 0)                  # Arm
        L.bm_box(bm, (x - 0.16, y, 0.93), (0.08, 0.1, 0.2), 0)                  # Kopf
        L.bm_cyl(bm, (x - 0.17, y, 0.81), 0.006, 0.006, 0.04, 6, 0)             # Nadelstange
        r = L.bm_cyl(bm, (0, 0, 0), 0.07, 0.07, 0.025, 16, 0)                   # Handrad (Achse x)
        for v in r: v.co = Vector((x + 0.235 + v.co.z, y + v.co.y, 0.97 + v.co.x))
        L.bm_cyl(bm, (x + 0.08, y + 0.02, 1.035), 0.018, 0.018, 0.045, 10, 0)    # Garnrolle
    def stool(bm, x, y):
        L.bm_box(bm, (x, y, 0.47), (0.36, 0.32, 0.03), 0)
        for dx in (-0.15, 0.15):
            for dy in (-0.13, 0.13): L.bm_box(bm, (x + dx, y + dy, 0.23), (0.03, 0.03, 0.46), 0)
    for row in range(-5, 6):
        y = row * 1.2
        for i in range(12):
            x = -9 + i * 1.5
            if (abs(x - 0.0) < 0.5 and row == -1): continue                 # Platz der Kamera
            L.bm_box(bm_t, (x, y, 0.74), (1.2, 0.62, 0.04), 0)
            for dx in (-0.55, 0.55): L.bm_box(bm_t, (x + dx, y, 0.37), (0.04, 0.55, 0.74), 0)
            sew_machine(bm_m, x + 0.05, y + 0.05)
            for k in range(rr.randint(1, 4)):
                L.bm_box(bm_c, (x + rr.uniform(-0.5, 0.5), y + rr.uniform(-0.2, 0.2), 0.77 + 0.03 * k), (rr.uniform(0.25, 0.5), rr.uniform(0.25, 0.4), 0.03), rr.randrange(8))
            if rr.random() < 0.85:
                stool(bm_t, x + 0.05, y - 0.66)
                w = L.walker((x + 0.05, y - 0.62, 0), (x + 0.0501, y - 0.62, 0), 1, 2, hat=None, female=True, pose='sit', seat=0.53,
                             name=f'Naeherin{row}_{i}', coat=cloth_cols[rr.randrange(8)], hold=(-1, 1),
                             hair=rr.choice([(0.012, 0.01, 0.008), (0.02, 0.014, 0.01)]))
                w.rotation_euler.z = 0.0
                for ob_ in [w, *w.children_recursive]:                   # nach dem Einsturz bleiben nur leere Plätze (im dichten Staub ausgeblendet)
                    ob_.hide_render = False; ob_.keyframe_insert('hide_render', frame=1)
                    ob_.hide_render = True; ob_.keyframe_insert('hide_render', frame=CRASH + 6)
    for i in range(30):
        x = rr.uniform(-9.5, 9.5); y = rr.choice((-6.6, 6.5)) if i < 20 else rr.uniform(-6, 6)
        h = rr.uniform(0.3, 1.3)
        bx_ = (rr.uniform(0.6, 1.4), rr.uniform(0.5, 0.9), h); mi_ = rr.randrange(8)
        if -2.2 < x < 3.2 and -3 < y < 4.5: continue                     # Blickfeld der liegenden Kamera frei halten
        L.bm_box(bm_c, (x, y, h / 2), bx_, mi_)
    L.obj_from_bm(bm_t, 'Naehtische', [table_m]); nm = L.obj_from_bm(bm_m, 'Naehmaschinen', [mach_m]); L.obj_from_bm(bm_c, 'Stoffe', cloth_m)
    bv = nm.modifiers.new('bev', 'BEVEL'); bv.width = 0.008; bv.segments = 2; bv.limit_method = 'ANGLE'
    # eigener Platz: Maschine mit laufender Nadel, Stoff, Etikett
    bm = bmesh.new(); L.bm_box(bm, (0, -1.2, 0.74), (1.2, 0.62, 0.04), 0); L.obj_from_bm(bm, 'MeinTisch', [table_m])
    bm = bmesh.new(); sew_machine(bm, 0.43, -1.15)
    L.obj_from_bm(bm, 'MeineMaschine', [mach_m])
    bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), 0.002, 0.002, 0.09, 6, 0); nd = L.obj_from_bm(bm, 'Nadel', [M['iron']]); nd.location = (0.26, -1.15, 0.77)
    L.drv(nd, 'location', '0.77-0.02*abs(sin(frame*1.6))*(frame<112)', 2)
    bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.5, 0.42, 0.006), 0); shirt = L.obj_from_bm(bm, 'MeinStoff', [cloth_m[1]]); shirt.location = (0.2, -1.3, 0.796)
    L.drv(shirt, 'location', '0.2+((frame*0.004)%0.06)*(frame<112)', 0)
    lab = L.text_plane(os.path.join(T, 'etikett.png'), 0.09, (0.05, -1.38, 0.8), rot=(0, 0, 0.1), name='Etikett', rough=0.7)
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
    # Einsturz: Deckenplatten über/vor der Kamera fallen – mit gebrochenen, unregelmäßigen Kanten
    brk = bpy.data.textures.new('Bruchkante', 'CLOUDS'); brk.noise_scale = 0.7; brk.noise_depth = 1
    for s in slabs:
        x, y = s.location.x, s.location.y
        d = math.hypot(x - 0.5, y + 0.8)
        if d < 6.5:
            sm = s.modifiers.new('Bruch_sub', 'SUBSURF'); sm.subdivision_type = 'SIMPLE'; sm.levels = sm.render_levels = 4
            dm = s.modifiers.new('Bruch', 'DISPLACE'); dm.texture = brk; dm.strength = 0.11; dm.mid_level = 0.5
            s.scale = (rr.uniform(0.75, 1.0), rr.uniform(0.75, 1.0), 1.0)
            f0 = CRASH + int(d * 2.2) + rr.randint(0, 3)
            z1 = 0.9 + rr.uniform(0, 0.4) if abs(x) < 8 else 0.15
            key(s, 1, loc=s.location.copy(), rot=(0, 0, 0)); key(s, f0, loc=s.location.copy(), rot=(0, 0, 0))
            key(s, f0 + 7, loc=(x + rr.uniform(-0.3, 0.3), y + rr.uniform(-0.3, 0.3), z1), rot=(rr.uniform(-0.4, 0.4), rr.uniform(-0.4, 0.4), rr.uniform(-0.2, 0.2)))
            key(s, f0 + 9, loc=(x + rr.uniform(-0.3, 0.3), y + rr.uniform(-0.3, 0.3), z1 + 0.05))
            key(s, f0 + 11, loc=(x + rr.uniform(-0.3, 0.3), y + rr.uniform(-0.3, 0.3), z1))
    # Schutt nach dem Einsturz: Betonbrocken, verbogene Bewehrung, umgestürzte Hocker, herabhängende Röhren
    try: debris_m = L.mat_ph('concrete_debris', 2.0, tint=(0.95, 0.92, 0.88), grime=0.35, name='Schutt_PH')
    except Exception: debris_m = concrete
    bm = bmesh.new(); bmr = bmesh.new()
    # Betonbruch: Würfel, von zufälligen Ebenen gekappt (flache Bruchflächen, scharfe Kanten), darüber feine Rauheit; viele kleine, wenige große
    from mathutils import noise as MN
    import numpy as np
    def variante(lev):
        b_ = bmesh.new(); bmesh.ops.create_icosphere(b_, subdivisions=lev, radius=1.0)
        cuts = [(Vector((rr.gauss(0, 1), rr.gauss(0, 1), rr.gauss(0, 1))).normalized(), rr.uniform(0.35, 0.8)) for _ in range(9)]
        sc3 = (rr.uniform(0.8, 1.5), rr.uniform(0.8, 1.4), rr.uniform(0.45, 0.85)); off = Vector((rr.uniform(0, 99), rr.uniform(0, 99), 0))
        vs = []
        for v in b_.verts:
            c = v.co.copy()
            for n, h in cuts:
                dd = c.dot(n) - h
                if dd > 0: c -= n * dd
            c *= 1 + 0.07 * MN.fractal(c * 3 + off, 1.0, 2.0, 4)
            vs.append((c.x * sc3[0], c.y * sc3[1], c.z * sc3[2]))
        b_.verts.index_update(); fs = [[v.index for v in f.verts] for f in b_.faces]; b_.free()
        return np.array(vs), np.array(fs)
    VAR = {4: [variante(5) for _ in range(14)], 3: [variante(3) for _ in range(20)], 2: [variante(2) for _ in range(20)]}
    teile_v, teile_f, nv_ = [], [], [0]
    def brocken(pos, r, lev):
        vs, fs = rr.choice(VAR[lev])
        R = np.array(Euler((rr.uniform(-0.5, 0.5), rr.uniform(-0.5, 0.5), rr.uniform(0, 6.28))).to_matrix())
        teile_v.append(vs @ R.T * r + np.array(pos)); teile_f.append(fs + nv_[0]); nv_[0] += len(vs)
    heaps = [(-1.7, -0.6, 0.9, 0.55), (0.2, 0.9, 1.1, 0.5), (2.1, -0.5, 1.0, 0.75), (3.6, 1.8, 1.3, 0.9), (-3.4, 1.6, 1.4, 0.9), (1.2, 2.9, 1.2, 0.6)]
    def pile(x, y):                                                       # Schutthaufen: Höhe über dem Boden
        h = sum(H * math.exp(-((x - hx) ** 2 + (y - hy) ** 2) / (2 * (w * 0.62) ** 2)) for hx, hy, w, H in heaps)
        return h * min(1.0, max(0.0, (math.hypot(x, y + 2.3) - 0.7) / 0.8))
    n0 = 110                                                              # Grundkörper der Haufen: zerklüftete Fläche aus feinem Grus
    gv = [[bm.verts.new((-5.5 + 12 * i / n0, -2.8 + 8.6 * j / n0, 0)) for j in range(n0 + 1)] for i in range(n0 + 1)]
    for row_ in gv:
        for v in row_:
            h = pile(v.co.x, v.co.y)
            v.co.z = h * 0.85 - 0.03 + min(1, h * 5) * 0.07 * MN.fractal(Vector((v.co.x, v.co.y, 0)) * 4.0, 0.8, 2.0, 4)
    for i in range(n0):
        for j in range(n0): bm.faces.new((gv[i][j], gv[i + 1][j], gv[i + 1][j + 1], gv[i][j + 1]))
    for i in range(3200):
        if rr.random() < 0.75: hx, hy, w, H = rr.choice(heaps); x, y = rr.gauss(hx, w * 0.7), rr.gauss(hy, w * 0.7)
        else: x, y = rr.uniform(-5, 6), rr.uniform(-2.9, 5.5)
        r = min(0.3, 0.018 * rr.random() ** -0.7); dc_ = math.hypot(x, y + 2.3)
        if dc_ < 0.45 + r * 2.5: continue                                 # Platz der liegenden Kamera
        brocken(Vector((x, y, pile(x, y) * 0.85 + r * 0.04)), r, 4 if r > 0.12 else (3 if r > 0.05 and dc_ < 3.5 else 2))
    for i in range(40):
        x, y = rr.uniform(-5, 6), rr.uniform(-1.5, 5)
        if abs(x) < 0.8 and y < -1.5: continue
        p0 = Vector((x, y, rr.uniform(0.5, 1.3))); d = Vector((rr.uniform(-1, 1), rr.uniform(-1, 1), rr.uniform(-0.2, 1))).normalized()
        v_ = L.bm_cyl(bmr, (0, 0, 0), 0.008, 0.008, rr.uniform(0.6, 1.6), 6, 0)
        q = d.to_track_quat('Z', 'Y')
        for vv in v_: vv.co = q @ vv.co + p0
    grus = L.obj_from_bm(bm, 'Grus', [debris_m])
    me_ = bpy.data.meshes.new('Schutt'); me_.from_pydata(np.concatenate(teile_v).tolist(), [], np.concatenate(teile_f).tolist()); me_.materials.append(debris_m)
    rub = bpy.data.objects.new('Schutt', me_); sc.collection.objects.link(rub); reb = L.obj_from_bm(bmr, 'Bewehrung', [L.mat_simple('Bewehrungsstahl', (0.12, 0.06, 0.035), rough=0.7, metal=0.6, noise=0.6, noise_scale=30)])
    for ob in (rub, grus, reb):
        ob.hide_render = True; ob.keyframe_insert('hide_render', frame=1); ob.keyframe_insert('hide_render', frame=CRASH + 6)
        ob.hide_render = False; ob.keyframe_insert('hide_render', frame=CRASH + 7)
    for t in tubes:                                                      # Röhren reißen ab und baumeln schräg
        if math.hypot(t.location.x - 0.5, t.location.y + 0.8) < 5.5 and rr.random() < 0.7:
            key(t, CRASH + 2, loc=t.location.copy(), rot=(0, 0, 0))
            key(t, CRASH + 8, loc=t.location + Vector((0, 0, -0.5)), rot=(rr.uniform(-0.3, 0.3), rr.choice((-1, 1)) * rr.uniform(0.6, 1.1), 0))
    # Staub: rieselt vor dem Einsturz, Wolke danach
    dust = L.mat_smoke('Betonstaub', density=0.9, color=(0.55, 0.53, 0.5), scale=1.5, speed=1.5)
    bpy.ops.mesh.primitive_uv_sphere_add(segments=20, ring_count=10, radius=1.0, location=(0.5, -0.8, 1.5)); dc = bpy.context.object; dc.name = 'Staubwolke'; dc.data.materials.append(dust)
    key(dc, 1, scale=(0.01, 0.01, 0.01)); key(dc, CRASH + 2, scale=(0.01, 0.01, 0.01)); key(dc, CRASH + 14, scale=(8, 7, 2.2)); key(dc, 230, scale=(11, 9, 2.6))
    L.drv(dust.node_tree.nodes['DICHTE'].inputs[1], 'default_value', '5.4*max(0.16, 1-max(0,frame-128)/46)')
    L.sparks((2.0, 2.6, RH - 0.1), rate=60, f0=60, f1=112, life=24, vel=(0, 0, -0.5), rand=0.3, size=0.02, name='Rieseln', strength=0.6, gravity=1.0)
    sl = L.fog_box((0, 0, RH / 2), (RX1 - RX0, RY1 - RY0, RH), density=0.01, color=(0.9, 0.9, 0.88), name='Saalluft')
    # nach dem Einsturz hängt feiner Betonstaub im ganzen Saal (macht den Lichtstrahl durchs Deckenloch sichtbar)
    L.drv(sl.data.materials[0].node_tree.nodes['Principled Volume'].inputs['Density'], 'default_value', f'0.01+0.018*min(1,max(0,frame-{CRASH + 4})/20)')
    # nach dem Einsturz bricht das Umgebungslicht weg: nur noch Lichtloch und Morgensonne
    L.drv(sc.world.node_tree.nodes['Background'].inputs['Strength'], 'default_value', f'0.9-0.42*min(1,max(0,frame-{CRASH})/12)*(frame<260)')
    beam = L.spot((1.5, 0.5, RH + 3), (0.2, -1.3, 0), energy=0, angle=14, blend=0.3, color=(1.0, 0.92, 0.8), size=0.1, name='Lichtloch')
    for f, e in ((1, 0), (CRASH + 14, 0), (CRASH + 30, 9000), (230, 9000)): beam.data.energy = e; beam.data.keyframe_insert('energy', frame=f)

    c = L.camera(lens=24, name='c40'); cams['c40'] = c
    E = Vector((0.12, -1.95, 1.24))
    keys = [(1, E, (0.22, -1.15, 0.8)), (30, E + Vector((0, 0.03, 0)), (0.18, -1.2, 0.82)),
            (46, E + Vector((0.05, 0, 0.05)), (-3, 6, 1.6)), (62, E + Vector((0.1, 0, 0.08)), (2.0, 2.8, 2.4)),
            (92, E + Vector((0.1, 0.05, 0.1)), (2.0, 2.8, 1.7)), (CRASH - 4, E + Vector((0.05, 0.05, 0.12)), (0.5, 2, 3.1)),
            (CRASH + 4, E + Vector((-0.2, -0.3, -0.3)), (0.0, 1.0, 3.2), 18), (CRASH + 10, (0.0, -2.4, 0.25), (0.3, 0.5, 0.6), 75),
            (CRASH + 18, (0.0, -2.45, 0.2), (0.4, 0.0, 0.3), 70), (150, (0.0, -2.45, 0.22), (0.5, 1.5, 0.45), 16),
            (170, (0.0, -2.45, 0.23), (0.6, 2.0, 0.55), 9), (230, (0.0, -2.44, 0.23), (0.62, 2.1, 0.56), 8)]
    L.cam_path(c, keys, sway=0.008)
    for fc in L._fcurves(c.animation_data.action):
        if fc.data_path in ('rotation_euler', 'location'):
            m = fc.modifiers.new('NOISE'); m.scale = 2.0; m.strength = 0.08 if fc.data_path == 'rotation_euler' else 0.04
            m.use_restricted_range = True; m.frame_start = CRASH - 14; m.frame_end = CRASH + 22; m.blend_in = 12; m.blend_out = 8

# ================================================================ c41 · Manchester heute: Platz mit der Engels-Statue
if L.want('c41'):
    OX = 400.0
    pave = L.mat_simple('Pflaster_heute', (0.32, 0.31, 0.3), rough=0.35, noise=0.6, noise_scale=2.5)
    L.plane(1, (OX, 0, 0), pave, 'Platz', scale_xy=(220, 220))
    def curtain_wall(name, glass_c=(0.05, 0.07, 0.09), frame_c=(0.35, 0.36, 0.38), w=1.5, h=3.6):
        """Vorhangfassade: spiegelndes Glas, Aluminiumprofile als Raster (Weltkoordinaten, gilt für x- und y-Wände)."""
        m = bpy.data.materials.new(name); m.use_nodes = True; nt = m.node_tree; N = nt.nodes; Lk = nt.links
        bs = N['Principled BSDF']
        geo = N.new('ShaderNodeNewGeometry'); sep = N.new('ShaderNodeSeparateXYZ'); Lk.new(geo.outputs['Position'], sep.inputs[0])
        sn = N.new('ShaderNodeSeparateXYZ'); Lk.new(geo.outputs['Normal'], sn.inputs[0])
        # waagrechte Koordinate in der Wandebene: u = y*nx - x*ny (für beliebig gedrehte Wände, nie entartet)
        m1 = N.new('ShaderNodeMath'); m1.operation = 'MULTIPLY'; Lk.new(sep.outputs[0], m1.inputs[0]); Lk.new(sn.outputs[1], m1.inputs[1])
        m2 = N.new('ShaderNodeMath'); m2.operation = 'MULTIPLY'; Lk.new(sep.outputs[1], m2.inputs[0]); Lk.new(sn.outputs[0], m2.inputs[1])
        add = N.new('ShaderNodeMath'); add.operation = 'SUBTRACT'; Lk.new(m2.outputs[0], add.inputs[0]); Lk.new(m1.outputs[0], add.inputs[1])
        comb = N.new('ShaderNodeCombineXYZ'); Lk.new(add.outputs[0], comb.inputs[0]); Lk.new(sep.outputs[2], comb.inputs[1])
        br = N.new('ShaderNodeTexBrick'); Lk.new(comb.outputs[0], br.inputs['Vector'])
        br.inputs['Scale'].default_value = 1.0; br.inputs['Mortar Size'].default_value = 0.06; br.inputs['Brick Width'].default_value = w
        br.inputs['Row Height'].default_value = h; br.offset = 0.0; br.squash = 1.0
        br.inputs['Color1'].default_value = (*glass_c, 1); br.inputs['Color2'].default_value = (*[c * 1.3 for c in glass_c], 1); br.inputs['Mortar'].default_value = (*frame_c, 1)
        Lk.new(br.outputs['Color'], bs.inputs['Base Color'])
        mr = N.new('ShaderNodeMapRange'); Lk.new(br.outputs['Fac'], mr.inputs[0]); mr.inputs[3].default_value = 0.06; mr.inputs[4].default_value = 0.5
        Lk.new(mr.outputs[0], bs.inputs['Roughness'])
        mt = N.new('ShaderNodeMapRange'); Lk.new(br.outputs['Fac'], mt.inputs[0]); mt.inputs[3].default_value = 0.9; mt.inputs[4].default_value = 0.6
        Lk.new(mt.outputs[0], bs.inputs['Metallic'])
        return m
    glass = curtain_wall('Glasfassade')
    glass2 = curtain_wall('Glasfassade2', glass_c=(0.06, 0.08, 0.075), frame_c=(0.15, 0.15, 0.16), w=1.2, h=3.4)
    try:
        pave = L.mat_ph('concrete_pavers_02', 2.0, tint=(0.75, 0.73, 0.7), rough_mul=0.8, grime=0.3, name='Platz_PH')
        stonef = L.mat_ph('concrete_tile_facade', 2.1, tint=(0.75, 0.72, 0.68), grime=0.3, name='Betonfassade_PH')
    except Exception as e:
        print('PH Manchester', e); stonef = None
    bpy.data.objects['Platz'].data.materials[0] = pave
    oldmill = L.mat_facade('Altbau', wall=(0.32, 0.13, 0.08), win_w=4.4, floor_h=3.8, lit=(1.0, 0.8, 0.55), lit_str=0.12, soot=0.4, bias=0.7, glass=(0.04, 0.045, 0.05))   # breite Fabrikfenster
    for i in range(16):
        a = i / 16 * 2 * PI; r = rr.uniform(45, 80)
        x, y = OX + r * math.cos(a), r * math.sin(a) + 20
        h = rr.uniform(14, 45) if i % 3 else rr.uniform(70, 120)
        bw, bd = rr.uniform(14, 26), rr.uniform(14, 26)
        bm = bmesh.new(); L.bm_box(bm, (x, y, h / 2), (bw, bd, h), 0, rot_z=a)
        if i % 4 and h > 30: L.bm_box(bm, (x, y, h + 4), (bw * 0.7, bd * 0.7, 8), 0, rot_z=a)       # Staffelgeschoss
        L.obj_from_bm(bm, f'Gebaeude{i}', [oldmill if i % 4 == 0 else (glass if i % 3 else (stonef or glass2)) if i % 2 else glass2])
        bm = bmesh.new()                                                  # Dachaufbauten: Technikboxen, Antennen, Geländer
        top_z = h + (8 if (i % 4 and h > 30) else 0)
        for k in range(rr.randint(3, 6)):
            L.bm_box(bm, (x + rr.uniform(-4, 4), y + rr.uniform(-4, 4), top_z + 1.2), (rr.uniform(2, 5), rr.uniform(2, 5), rr.uniform(1.5, 3)), 0, rot_z=a)
        for k in range(rr.randint(1, 3)): L.bm_cyl(bm, (x + rr.uniform(-3, 3), y + rr.uniform(-3, 3), top_z), 0.08, 0.04, rr.uniform(4, 9), 6, 0)
        L.obj_from_bm(bm, f'Dachtechnik{i}', [L.mat_simple('Dachtechnik', (0.35, 0.35, 0.36), rough=0.5, metal=0.4)])
    ob, top = L.chimney_stack(OX - 55, 70, 42)                    # alter Schlot zwischen den Glastürmen, kalt
    # Sockel + Statue (Sandstein, über 3 m)
    stone = L.mat_simple('Statuenstein', (0.36, 0.34, 0.3), rough=0.75, noise=0.35, noise_scale=12)
    bm = bmesh.new(); L.bm_box(bm, (OX, 12, 0.75), (1.6, 1.6, 1.5), 0); L.bm_box(bm, (OX, 12, 1.55), (1.3, 1.3, 0.1), 0); L.obj_from_bm(bm, 'Sockel', [stone])
    def statue(base, k=1.85):
        """Stehende Figur im langen Gehrock mit Vollbart, ganz aus Sandstein (gleicher Figurenbau wie die Menschen, aber Stein)."""
        import people as P
        body, legs, arms = P.human('EngelsStatue', 1.0, hat='top', beard=2, coat=(0.3, 0.3, 0.3), seed=7)
        allobs = [body] + [o for o in body.children_recursive]
        for o in list(allobs):
            if o.name.endswith('_zylinder'):                       # Statue barhäuptig
                allobs.remove(o); bpy.data.objects.remove(o)
        for o in allobs:
            if o.type != 'MESH': continue
            for i in range(len(o.data.materials)): o.data.materials[i] = stone
        for side, arm in arms: arm.rotation_euler = (0.06, side * 0.05, 0)
        for side, leg in legs: leg.rotation_euler = (0, side * 0.03, 0)
        body.scale = (k, k, k); body.location = (base[0], base[1], base[2] + 0.92 * k); body.rotation_euler.z = PI
        return body
    st = statue((OX, 12, 1.6))
    plaque = L.text_plane(os.path.join(T, 'plakette.png'), 0.9, (OX, 12 - 0.81, 0.85), rot=(PI / 2, 0, 0), name='Plakette', rough=0.4)
    # Bäume, Bänke, Passanten mit Handys, Tauben
    fol = L.mat_foliage('Platanen')
    import arch as A
    for i in range(10):
        x, y = OX + rr.uniform(-22, 22), rr.uniform(-10, 35)
        if abs(x - OX) < 5 and abs(y - 12) < 6: continue
        A.tree(x, y, h=rr.uniform(8, 11), seed=40 + i, name=f'Platane{i}', foliage=fol)
    for i in range(52):
        p0 = (OX + rr.uniform(-25, 25), rr.uniform(-12, 40), 0); ang = rr.uniform(0, 2 * PI); dist = rr.uniform(10, 22)
        p1 = (p0[0] + dist * math.cos(ang), p0[1] + dist * math.sin(ang), 0)
        w = L.walker(p0, p1, 300, 520, hat=None, name=f'Passant{i}', phase=rr.uniform(0, 6), female=rr.random() < 0.5,
                     coat=rr.choice([(0.05, 0.05, 0.06), (0.15, 0.03, 0.03), (0.04, 0.07, 0.12), (0.2, 0.18, 0.15), (0.3, 0.28, 0.25)]),
                     hold=(1,) if i % 3 == 0 else (), amp=0.7 if i % 3 == 0 else 1.0)
        if i % 3 == 0:                                            # Blick aufs Handy: Unterarm angewinkelt, Gerät in der Hand
            bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.072, 0.008, 0.15), 0)
            ph = L.obj_from_bm(bm, f'Handy{i}', [L.mat_emit('Display', (0.6, 0.75, 1.0), 2.5)]); ph.parent = w
            ph.location = (0.09, 0.36, 0.27); ph.rotation_euler = (-0.75, 0, 0.1)
    try:                                                          # Bänke, Laternen, Poller rund um den Platz
        for i in range(10):
            a = i / 10 * 2 * PI + 0.2; x, y = OX + 9 * math.cos(a), 12 + 9 * math.sin(a)
            L.ph_obj('painted_wooden_bench', (x, y, 0), (0, 0, a + PI / 2), 1.0, name=f'Bank{i}', tint=(0.6, 0.6, 0.6))
    except Exception as e:
        print('PH Bank', e)
    bm = bmesh.new()
    for i in range(14):
        a = i / 14 * 2 * PI; x, y = OX + 14 * math.cos(a), 12 + 14 * math.sin(a)
        L.bm_cyl(bm, (x, y, 0), 0.06, 0.05, 4.5, 10, 0); L.bm_box(bm, (x, y, 4.55), (0.5, 0.18, 0.1), 0)
    for i in range(30):
        a = i / 30 * 2 * PI; L.bm_cyl(bm, (OX + 5.5 * math.cos(a), 12 + 5.5 * math.sin(a), 0), 0.08, 0.08, 0.6, 10, 0)
    L.obj_from_bm(bm, 'Laternen_Poller', [L.mat_simple('Anthrazit', (0.03, 0.03, 0.035), rough=0.4, metal=0.7)])
    L.sun((48, 0, 140), energy=1.6, color=(0.95, 0.96, 1.0), angle=8, name='Bewoelkt')
    L.fog_box((OX, 20, 20), (220, 220, 40), density=0.004, color=(0.8, 0.82, 0.86), name='Dunst')
    c = L.camera(lens=24, name='c41'); cams['c41'] = c
    L.cam_path(c, [(300, (OX - 7, -16, 1.68), (OX, 12, 3.2)), (360, (OX - 4.5, -7, 1.68), (OX, 12, 3.6)),
                   (410, (OX - 2.6, 0.0, 1.68), (OX, 12, 3.6)), (440, (OX - 2.0, 2.4, 1.66), (OX, 12, 3.8)),
                   (500, (OX - 1.98, 2.45, 1.66), (OX, 12, 3.82))], bob=0.02, bob_freq=1.8, sway=0.01)

# ================================================================ c42 · Schlafzimmer heute, 05:30
if L.want('c42'):
    BX = -400.0
    wall2 = L.mat_plaster('Zimmerwand', c=(0.5, 0.5, 0.52), stain=0.0, scale=2)
    bm = bmesh.new()
    for (cx, cy, sx, sy) in ((BX, -2.2, 6, 0.2), (BX - 3, 0, 0.2, 4.4), (BX + 3, 0, 0.2, 4.4)): L.bm_box(bm, (cx, cy, 1.3), (sx, sy, 2.6), 0)
    for (x0, x1, z0, z1) in ((BX - 3, BX - 0.6, 0, 2.6), (BX + 1.4, BX + 3, 0, 2.6), (BX - 0.6, BX + 1.4, 0, 0.9), (BX - 0.6, BX + 1.4, 2.3, 2.6)):
        L.bm_box(bm, ((x0 + x1) / 2, 2.2, (z0 + z1) / 2), (x1 - x0, 0.2, z1 - z0), 0)
    L.bm_box(bm, (BX, 0, 2.7), (6.2, 4.6, 0.2), 0)
    L.obj_from_bm(bm, 'Zimmer', [L.mat_simple('Weisswand', (0.45, 0.45, 0.47), rough=0.9)])
    L.plane(1, (BX, 0, 0.001), L.mat_ph('wood_floor_deck', 1.6, tint=(0.62, 0.48, 0.36), bump=0.4, name='Parkett_PH'), 'Parkett', scale_xy=(6, 4.4))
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
