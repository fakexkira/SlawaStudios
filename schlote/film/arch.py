# Detaillierte Architektur: Arbeiterhäuser mit echten Fensterlaibungen, Schiebefenstern, Türen, Fallrohren;
# gusseiserne Gaslaternen; Fabrikschlote mit Sockel, Eisenbändern und Kopfgesims.
import bpy, bmesh, math, random
from mathutils import Vector

# Materialindizes in Häuserzeilen
BR, GL, LI, ST, DO, SL, IR, PA, DK = range(9)


def _lib():
    import lib
    return lib


def quad(bm, a, b, c, d, mi):
    f = bm.faces.new([bm.verts.new(a), bm.verts.new(b), bm.verts.new(c), bm.verts.new(d)]); f.material_index = mi
    return f


def facade(bm, x0, x1, z0, z1, y, sgn, holes, depth=0.14, mi=BR, rmi=BR):
    """Wandfläche in der Ebene y (Normale sgn*y) mit rechteckigen Öffnungen + Laibungen der Tiefe depth."""
    xs = sorted({x0, x1, *[h[0] for h in holes], *[h[1] for h in holes]})
    zs = sorted({z0, z1, *[h[2] for h in holes], *[h[3] for h in holes]})
    V = {}
    def v(i, j):
        if (i, j) not in V: V[(i, j)] = bm.verts.new((xs[i], y, zs[j]))
        return V[(i, j)]
    for i in range(len(xs) - 1):
        for j in range(len(zs) - 1):
            cx, cz = (xs[i] + xs[i + 1]) / 2, (zs[j] + zs[j + 1]) / 2
            if any(h[0] < cx < h[1] and h[2] < cz < h[3] for h in holes): continue
            vs = [v(i, j), v(i + 1, j), v(i + 1, j + 1), v(i, j + 1)]
            if sgn < 0: vs.reverse()
            f = bm.faces.new(vs); f.material_index = mi
    yi = y - sgn * depth
    for (a, b, c, d) in holes:
        for p, q in (((a, c), (b, c)), ((b, c), (b, d)), ((b, d), (a, d)), ((a, d), (a, c))):
            vs = [(p[0], y, p[1]), (q[0], y, q[1]), (q[0], yi, q[1]), (p[0], yi, p[1])]
            if sgn > 0: vs.reverse()
            quad(bm, *vs, rmi)


def sash_window(bm, x, yb, sgn, z0, w, h, rr, lit=False, state=0):
    """Georgianisches Schiebefenster (6 über 6) in der Laibung; yb = Ebene der Scheibe. state: 0 heil, 1 geflickt, 2 zerbrochen."""
    L = _lib()
    fy = yb + sgn * 0.02
    t = 0.055
    L.bm_box(bm, (x, fy, z0 + t / 2), (w, 0.07, t), DO)
    L.bm_box(bm, (x, fy, z0 + h - t / 2), (w, 0.07, t), DO)
    for sx in (-1, 1): L.bm_box(bm, (x + sx * (w / 2 - t / 2), fy, z0 + h / 2), (t, 0.07, h), DO)
    zm = z0 + h * 0.5
    L.bm_box(bm, (x, fy + sgn * 0.02, zm), (w, 0.05, 0.05), DO)                 # Kämpfer (Treffholz)
    for k in (-1, 1):
        L.bm_box(bm, (x + k * w / 6, fy, z0 + h / 2), (0.022, 0.035, h - 2 * t), DO)   # Sprossen senkrecht
    for zz in (z0 + h * 0.25, z0 + h * 0.75):
        L.bm_box(bm, (x, fy, zz), (w - 2 * t, 0.035, 0.022), DO)               # Sprossen waagrecht
    # Scheiben (je Feld eigene Fläche -> Flicken/Bruch möglich)
    cw, chh = (w - 2 * t) / 3, (h - 2 * t) / 4
    for i in range(3):
        for j in range(4):
            cx = x - (w - 2 * t) / 2 + cw * (i + 0.5); cz = z0 + t + chh * (j + 0.5)
            mi = LI if lit else GL
            r = rr.random()
            if state and r < 0.22 * state: mi = PA                              # Papier/Lumpen statt Glas
            elif state == 2 and r < 0.4: mi = DK                                 # Loch
            L.bm_box(bm, (cx, yb, cz), (cw, 0.01, chh), mi)


def terraced_house(bm, x, y, facing, w=4.6, floors=2, fh=2.9, depth=7.0, lit_p=0.25, cellar=True, rr=None):
    """Back-to-back-Arbeiterhaus mit Laibungen, Schiebefenstern, Tür mit Oberlicht, Fallrohr, Rinne, Schornstein."""
    L = _lib()
    rr = rr or L.R
    H = floors * fh
    sgn = facing
    fy = y + sgn * depth / 2
    x0, x1 = x - w / 2, x + w / 2
    # Öffnungen
    holes, wins = [], []
    dx = x - w * 0.24
    door = (dx - 0.47, dx + 0.47, 0.16, 2.12)
    holes.append(door)
    light = (dx - 0.47, dx + 0.47, 2.22, 2.62)        # Oberlicht
    holes.append(light)
    for f in range(floors):
        zc = f * fh + fh * 0.55
        xs = [x + w * 0.22] if f == 0 else [x - w * 0.22, x + w * 0.22]
        for wx in xs:
            hw, hh = 0.86, 1.36 if f < floors - 1 else 1.2
            holes.append((wx - hw / 2, wx + hw / 2, zc - hh / 2, zc + hh / 2)); wins.append((wx, zc - hh / 2, hw, hh, f))
    if cellar:
        holes.append((x + w * 0.22 - 0.38, x + w * 0.22 + 0.38, 0.05, 0.48))
    # Korpus: Seiten, Rückseite, Decke über Fassade (Fassade separat mit Löchern)
    yb_ = y - sgn * depth / 2
    facade(bm, x0, x1, 0.0, H, fy, sgn, holes, depth=0.16)
    facade(bm, x0, x1, 0.0, H, yb_, -sgn, [], depth=0.0)
    for xx, s2 in ((x0, -1), (x1, 1)):
        vs = [(xx, y - depth / 2, 0), (xx, y + depth / 2, 0), (xx, y + depth / 2, H), (xx, y - depth / 2, H)]
        if s2 < 0: vs.reverse()
        quad(bm, *vs, BR)
    # dunkles Inneres hinter den Öffnungen
    L.bm_box(bm, (x, fy - sgn * 0.6, H / 2), (w - 0.1, 0.02, H - 0.1), DK)
    # Sockel, Gesims, Traufe
    L.bm_box(bm, (x, fy + sgn * 0.03, 0.2), (w + 0.002, 0.08, 0.4), ST)
    for f in range(1, floors):
        L.bm_box(bm, (x, fy + sgn * 0.025, f * fh + 0.02), (w + 0.002, 0.06, 0.12), ST)
    L.bm_box(bm, (x, fy + sgn * 0.08, H - 0.1), (w + 0.002, 0.18, 0.2), BR)        # Zahnfries/Traufkante
    # Fenster
    state = 0
    for (wx, z0, hw, hh, f) in wins:
        lit = rr.random() < lit_p
        st = 0 if rr.random() < 0.55 else (1 if rr.random() < 0.7 else 2)
        sash_window(bm, wx, fy - sgn * 0.12, sgn, z0, hw, hh, rr, lit=lit and st < 2, state=st)
        L.bm_box(bm, (wx, fy + sgn * 0.05, z0 - 0.06), (hw + 0.2, 0.16, 0.1), ST)        # Sohlbank
        L.bm_box(bm, (wx, fy + sgn * 0.01, z0 + hh + 0.1), (hw + 0.24, 0.04, 0.2), ST)   # Sturz
        if lit and False:
            li = bpy.data.lights.new('Fensterlicht', 'POINT'); li.energy = 35; li.color = (1.0, 0.55, 0.22); li.shadow_soft_size = 0.4
            li.use_shadow = False
            lo = bpy.data.objects.new('Fensterlicht', li); lo.location = (wx, fy - sgn * 0.7, z0 + hh * 0.6); L.link(lo)
    # Tür: 4 Füllungen, Rahmen, Oberlicht, Schwelle, Klopfer
    yd = fy - sgn * 0.12
    L.bm_box(bm, (dx, yd, 1.14), (0.92, 0.05, 1.96), DO)
    for zz in (0.55, 1.5):
        for k in (-1, 1):
            L.bm_box(bm, (dx + k * 0.2, yd + sgn * 0.03, zz), (0.3, 0.02, 0.72 if zz < 1 else 0.86), DO)
    L.bm_box(bm, (dx + 0.32, yd + sgn * 0.06, 1.05), (0.04, 0.04, 0.04), IR)
    L.bm_box(bm, (dx, fy - sgn * 0.12, 2.42), (0.9, 0.01, 0.36), LI if rr.random() < 0.3 else GL)
    L.bm_box(bm, (dx, fy - sgn * 0.1, 2.17), (0.94, 0.06, 0.08), DO)
    L.bm_box(bm, (dx, fy + sgn * 0.01, 2.72), (1.12, 0.05, 0.18), ST)
    L.bm_box(bm, (dx, fy + sgn * 0.2, 0.08), (1.18, 0.5, 0.16), ST)
    L.bm_box(bm, (dx, fy - sgn * 0.05, 0.15), (0.94, 0.22, 0.04), ST)
    if cellar:
        cx = x + w * 0.22
        for k in range(5):
            L.bm_box(bm, (cx - 0.3 + k * 0.15, fy + sgn * 0.02, 0.27), (0.02, 0.02, 0.42), IR)
        L.bm_box(bm, (cx, fy - sgn * 0.12, 0.27), (0.76, 0.01, 0.43), LI if rr.random() < 0.35 else DK)
    # Dach mit Firstziegeln, Schornstein mit Töpfen
    L.bm_prism_roof(bm, (x, y, H), w, depth, 1.6, over=0.12, mi=SL)
    L.bm_box(bm, (x, y, H + 1.62), (w + 0.24, 0.16, 0.1), ST)
    pot = None
    if rr.random() < 0.85:
        cx = x + w / 2 - 0.35
        L.bm_box(bm, (cx, y, H + 1.4), (0.75, 1.1, 2.0), BR)
        L.bm_box(bm, (cx, y, H + 2.36), (0.86, 1.2, 0.08), ST)
        L.bm_box(bm, (cx, y, H + 2.44), (0.8, 1.14, 0.08), BR)
        for k in (-0.3, 0.0, 0.3)[:rr.choice((2, 3))]:
            hpot = rr.uniform(0.35, 0.6)
            L.bm_cyl(bm, (cx, y + k, H + 2.48), 0.12, 0.09, hpot, 12, ST)
            L.bm_cyl(bm, (cx, y + k, H + 2.48 + hpot), 0.105, 0.105, 0.05, 12, ST)
        pot = (cx, y, H + 3.0)
    # Rinne + Fallrohr mit Schellen und Ausguss
    gy = fy + sgn * 0.2
    L.bm_cyl(bm, (x0, gy, H - 0.06), 0.07, 0.07, 0.0001, 3, IR)
    rv = L.bm_box(bm, (x, gy, H - 0.04), (w, 0.13, 0.1), IR)
    px = x1 - 0.12
    L.bm_cyl(bm, (px, fy + sgn * 0.1, 0.15), 0.045, 0.045, H - 0.2, 10, IR)
    for zz in range(1, int(H)):
        L.bm_box(bm, (px, fy + sgn * 0.06, zz * 1.0), (0.12, 0.08, 0.03), IR)
    L.bm_box(bm, (px, fy + sgn * 0.2, 0.14), (0.09, 0.22, 0.06), IR)
    return pot or (x + w / 2 - 0.3, y, H + 2.95)


def row(x0, length, street_half, side, floors=(2, 3), lit_p=0.25, seed=1, depth=7.0, gaps=(), mat='brick'):
    L = _lib()
    L.R.seed(seed)
    rr = random.Random(seed * 31 + 7)
    M = L.mats()
    paper = M.get('paper') or L.mat_simple('Papierflick', (0.42, 0.38, 0.3), rough=0.95, noise=0.6, noise_scale=20)
    M['paper'] = paper
    dark = M.get('dark') or L.mat_simple('Dunkel', (0.004, 0.004, 0.004), rough=1.0)
    M['dark'] = dark
    bm = bmesh.new(); pots = []
    x = x0
    yc = side * (street_half + depth / 2)
    while x < x0 + length:
        w = 4.3 + rr.random() * 0.7
        if not any(a <= x <= b for a, b in gaps):
            fl = rr.choice(range(floors[0], floors[1] + 1))
            pots.append(terraced_house(bm, x + w / 2, yc, -side, w=w, floors=fl, lit_p=lit_p, depth=depth, rr=rr))
        x += w + 0.02
    ob = L.obj_from_bm(bm, f'Zeile_{seed}', [M[mat], M['glass'], M['lit'], M['stone'], M['door'], M['slate'], M['iron'], paper, dark])
    return ob, pots


def gas_lamp(x, y, z0=0.0, h=3.4, light=180, color=(1.0, 0.62, 0.3)):
    """Gusseiserne Gaslaterne: gestufter Sockel, kannelierter Schaft, Leiterstange, vierseitige Laterne mit Haube."""
    L = _lib()
    M = L.mats()
    bm = bmesh.new()
    L.bm_cyl(bm, (x, y, z0), 0.17, 0.15, 0.12, 8, 0)
    L.bm_cyl(bm, (x, y, z0 + 0.12), 0.13, 0.11, 0.5, 8, 0)
    L.bm_cyl(bm, (x, y, z0 + 0.62), 0.12, 0.08, 0.1, 16, 0)
    # kannelierter Schaft
    r = bmesh.ops.create_cone(bm, cap_ends=False, segments=24, radius1=0.07, radius2=0.05, depth=h - 0.9)
    for v in r['verts']:
        a = math.atan2(v.co.y, v.co.x); k = 1 + 0.08 * (1 if int((a + math.pi) / (2 * math.pi) * 24) % 2 else -1)
        v.co.x *= k; v.co.y *= k
        v.co += Vector((x, y, z0 + 0.72 + (h - 0.9) / 2))
    for zz in (z0 + 0.75, z0 + 1.6, z0 + h - 0.2):
        L.bm_cyl(bm, (x, y, zz), 0.075, 0.075, 0.05, 16, 0)
    L.bm_box(bm, (x, y, z0 + h - 0.12), (0.62, 0.035, 0.035), 0)       # Leiterstange
    for sx in (-1, 1):
        L.bm_cyl(bm, (x + sx * 0.31, y, z0 + h - 0.16), 0.025, 0.025, 0.08, 8, 0)
    # Laterne
    lz = z0 + h
    L.bm_cyl(bm, (x, y, lz - 0.03), 0.06, 0.13, 0.08, 4, 0)
    for cx, cy in ((-1, -1), (1, -1), (1, 1), (-1, 1)):
        p0 = Vector((x + cx * 0.12, y + cy * 0.12, lz + 0.05)); p1 = Vector((x + cx * 0.17, y + cy * 0.17, lz + 0.47))
        mid = (p0 + p1) / 2
        L.bm_box(bm, tuple(mid), (0.018, 0.018, 0.43), 0)
    lan = bmesh.ops.create_cone(bm, cap_ends=False, segments=4, radius1=0.12 * 1.414, radius2=0.17 * 1.414, depth=0.42)
    for v in lan['verts']:
        v.co.rotate(__import__('mathutils').Euler((0, 0, math.pi / 4))); v.co += Vector((x, y, lz + 0.26))
    for f in {f for v in lan['verts'] for f in v.link_faces}: f.material_index = 1
    L.bm_cyl(bm, (x, y, lz + 0.47), 0.26, 0.26, 0.03, 4, 0)
    roof = bmesh.ops.create_cone(bm, cap_ends=True, segments=4, radius1=0.25, radius2=0.04, depth=0.2)
    for v in roof['verts']: v.co += Vector((x, y, lz + 0.6))
    L.bm_cyl(bm, (x, y, lz + 0.7), 0.035, 0.0, 0.14, 8, 0)
    ob = L.obj_from_bm(bm, 'Laterne', [M['iron'], M['lamp']])
    li = bpy.data.lights.new('LaternenLicht', 'POINT'); li.energy = light; li.color = color; li.shadow_soft_size = 0.06
    li.use_shadow = False
    lo = bpy.data.objects.new('LaternenLicht', li); lo.location = (x, y, lz + 0.24); bpy.context.scene.collection.objects.link(lo)
    return ob


def chimney_stack(x, y, h=38, r0=1.6, r1=0.95, mat=None):
    """Achteckiger Fabrikschlot: quadratischer Sockel, Eisenbänder, auskragender Kopf, Blitzableiter."""
    L = _lib()
    M = L.mats()
    bm = bmesh.new()
    b = r0 * 1.35
    L.bm_box(bm, (x, y, h * 0.05), (b * 2, b * 2, h * 0.1), 1)
    L.bm_box(bm, (x, y, h * 0.1 + 0.25), (b * 2.12, b * 2.12, 0.5), 1)
    L.bm_cyl(bm, (x, y, h * 0.1 + 0.5), r0 * 1.12, r0, 0.6, 8, 1)
    shaft = bmesh.ops.create_cone(bm, cap_ends=False, segments=8, radius1=r0, radius2=r1, depth=h * 0.86)
    for v in shaft['verts']: v.co += Vector((x, y, h * 0.1 + 1.1 + h * 0.43))
    top = h * 0.96 + 1.1
    nb = max(3, int(h / 9))
    for i in range(nb):
        z = h * 0.1 + 2 + i * (top - h * 0.1 - 4) / nb
        rr_ = r0 + (r1 - r0) * ((z - h * 0.1 - 1.1) / (h * 0.86))
        L.bm_cyl(bm, (x, y, z), rr_ * 1.04, rr_ * 1.04, 0.16, 8, 2)
    for k, (dz, f) in enumerate(((0, 1.1), (0.35, 1.2), (0.7, 1.28), (1.05, 1.22))):
        L.bm_cyl(bm, (x, y, top - 0.6 + dz), r1 * f, r1 * f, 0.35, 8, 1 if k in (1, 2) else 0)
    L.bm_cyl(bm, (x + r1 * 1.1, y, top + 0.6), 0.025, 0.01, 2.2, 6, 2)
    ob = L.obj_from_bm(bm, 'Schlot', [mat or M['brick2'], M['stone'], M['iron']])
    return ob, (x, y, top + 1.4)


# ---------------------------------------------------------------- Bodenmaterialien
def _ground(name, bw, bh, c1, c2, mortar, wet, puddles=True, mortar_size=0.012, bump=0.9, offset=0.5):
    L = _lib()
    m, nt, out = L._mat(name); N, K = nt.nodes, nt.links
    _, p = L._pos(nt, 1.0)
    br = N.new('ShaderNodeTexBrick'); br.offset = offset
    br.inputs['Scale'].default_value = 1.0; br.inputs['Brick Width'].default_value = bw; br.inputs['Row Height'].default_value = bh
    br.inputs['Mortar Size'].default_value = mortar_size; br.inputs['Mortar Smooth'].default_value = 0.6; br.inputs['Bias'].default_value = 0.0
    br.inputs['Color1'].default_value = (*c1, 1); br.inputs['Color2'].default_value = (*c2, 1); br.inputs['Mortar'].default_value = (*mortar, 1)
    K.new(p, br.inputs['Vector'])
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 9; nz.inputs['Detail'].default_value = 8; K.new(p, nz.inputs['Vector'])
    ov = N.new('ShaderNodeMix'); ov.data_type = 'RGBA'; ov.blend_type = 'OVERLAY'; ov.inputs['Factor'].default_value = 0.6
    K.new(br.outputs['Color'], ov.inputs['A']); K.new(nz.outputs['Color'], ov.inputs['B'])
    big = N.new('ShaderNodeTexNoise'); big.inputs['Scale'].default_value = 0.6; big.inputs['Detail'].default_value = 5; K.new(p, big.inputs['Vector'])
    dirt = N.new('ShaderNodeMix'); dirt.data_type = 'RGBA'; dirt.blend_type = 'MULTIPLY'
    K.new(big.outputs['Fac'], dirt.inputs['Factor']); K.new(ov.outputs['Result'], dirt.inputs['A']); dirt.inputs['B'].default_value = (0.35, 0.3, 0.25, 1)
    bs = N.new('ShaderNodeBsdfPrincipled')
    pr = None
    if puddles:
        pz = N.new('ShaderNodeTexNoise'); pz.inputs['Scale'].default_value = 0.32; pz.inputs['Detail'].default_value = 5; K.new(p, pz.inputs['Vector'])
        pr = N.new('ShaderNodeMapRange'); pr.inputs['From Min'].default_value = 0.53; pr.inputs['From Max'].default_value = 0.57
        K.new(pz.outputs['Fac'], pr.inputs[0])
        dk = N.new('ShaderNodeMix'); dk.data_type = 'RGBA'; K.new(pr.outputs[0], dk.inputs['Factor'])
        K.new(dirt.outputs['Result'], dk.inputs['A']); dk.inputs['B'].default_value = (0.01, 0.01, 0.01, 1)
        K.new(dk.outputs['Result'], bs.inputs['Base Color'])
    else:
        K.new(dirt.outputs['Result'], bs.inputs['Base Color'])
    # Rauheit: Fugen rau, Steine nass glänzend, Pfützen spiegelnd
    rf = N.new('ShaderNodeMapRange'); rf.inputs['To Min'].default_value = 0.9; rf.inputs['To Max'].default_value = 0.62 - wet * 0.42
    K.new(br.outputs['Fac'], rf.inputs[0])
    if pr is not None:
        mn = N.new('ShaderNodeMix'); mn.data_type = 'FLOAT'; K.new(pr.outputs[0], mn.inputs['Factor'])
        K.new(rf.outputs[0], mn.inputs['A']); mn.inputs['B'].default_value = 0.02
        K.new(mn.outputs['Result'], bs.inputs['Roughness'])
    else:
        K.new(rf.outputs[0], bs.inputs['Roughness'])
    # Relief: Fugen tief, Steinoberfläche leicht gewölbt/rau, Pfützen glatt
    hb = N.new('ShaderNodeMath'); hb.operation = 'MULTIPLY_ADD'; hb.inputs[1].default_value = 0.08
    K.new(nz.outputs['Fac'], hb.inputs[0]); K.new(br.outputs['Fac'], hb.inputs[2])
    if pr is not None:
        inv = N.new('ShaderNodeMath'); inv.operation = 'SUBTRACT'; inv.inputs[0].default_value = 1.0; K.new(pr.outputs[0], inv.inputs[1])
        hm = N.new('ShaderNodeMath'); hm.operation = 'MULTIPLY'; K.new(hb.outputs[0], hm.inputs[0]); K.new(inv.outputs[0], hm.inputs[1]); hb = hm
    bp = N.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = bump; bp.inputs['Distance'].default_value = 0.02
    bp.invert = True
    K.new(hb.outputs[0], bp.inputs['Height']); K.new(bp.outputs['Normal'], bs.inputs['Normal'])
    K.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_setts(name='Pflaster', wet=0.7):
    """Granit-Pflastersteine (Setts) in Reihen, schmutzige Fugen, Pfützen."""
    return _ground(name, 0.23, 0.115, (0.085, 0.08, 0.075), (0.05, 0.047, 0.045), (0.02, 0.016, 0.012), wet, mortar_size=0.014, bump=1.0)


def mat_flags(name='Gehweg', wet=0.6):
    """Sandsteinplatten für Gehwege."""
    return _ground(name, 0.92, 0.61, (0.16, 0.145, 0.12), (0.11, 0.1, 0.085), (0.03, 0.026, 0.02), wet, puddles=True, mortar_size=0.008, bump=0.6, offset=0.37)


# ---------------------------------------------------------------- Straßendinge
def wheel(bm, c, r, spokes=10, mi=0, w=0.05):
    """Speichenrad in der xz-Ebene (Achse = y)."""
    from mathutils import Matrix
    c = Vector(c)
    ring = bmesh.ops.create_cone(bm, cap_ends=False, segments=32, radius1=r, radius2=r, depth=w)
    inner = bmesh.ops.create_cone(bm, cap_ends=False, segments=32, radius1=r * 0.88, radius2=r * 0.88, depth=w)
    hub = bmesh.ops.create_cone(bm, cap_ends=True, segments=12, radius1=r * 0.14, radius2=r * 0.14, depth=w * 2.2)
    rot = Matrix.Rotation(math.pi / 2, 3, 'X')
    for g in (ring, inner, hub):
        for v in g['verts']: v.co = rot @ v.co + c
    # Felge schließen
    for k in range(spokes):
        a = 2 * math.pi * k / spokes
        vs = bm_box_local(bm, (0.022, 0.03, r * 0.8))
        m = Matrix.Rotation(a, 3, 'Y')
        for v in vs: v.co = m @ (v.co + Vector((0, 0, r * 0.48))) + c
    return ring


def bm_box_local(bm, s):
    r = bmesh.ops.create_cube(bm, size=1.0)
    for v in r['verts']: v.co = Vector((v.co.x * s[0], v.co.y * s[1], v.co.z * s[2]))
    return r['verts']


def clutter(seed, spots, scale=1.0):
    """Natürliche Details an gegebenen Stellen [(x, y, rot, kind)]: barrel, crate, cart, bucket, sack, litter, dung, washtub."""
    L = _lib()
    M = L.mats()
    rr = random.Random(seed)
    wood = M.get('wood_old') or L.mat_planks('Altholz', c=(0.1, 0.075, 0.05), w=0.14)
    M['wood_old'] = wood
    hemp = M.get('hemp') or L.mat_simple('Sackleinen', (0.2, 0.16, 0.1), rough=0.95, noise=0.7, noise_scale=50)
    M['hemp'] = hemp
    paper = M.get('paper') or L.mat_simple('Papierflick', (0.42, 0.38, 0.3), rough=0.95, noise=0.6, noise_scale=20)
    M['paper'] = paper
    mud = M.get('mud') or L.mat_simple('Dreck', (0.03, 0.025, 0.018), rough=0.6, noise=0.6, noise_scale=12)
    M['mud'] = mud
    obs = []
    # Gescannte Poly-Haven-Modelle (CC0) für die häufigen Dinge; prozedurale Varianten bleiben als Rückfall.
    # (asset, skalierung, z-versatz, rotation xyz-zusatz)
    PHK = {'barrel': [('wine_barrel_01', 0.86, 0, (0, 0, 0))], 'crate': [('wooden_crate_01', 1.0, 0, (0, 0, 0)), ('wooden_crate_02', 1.0, 0, (0, 0, 0))],
           'bucket': [('wooden_bucket_01', 0.62, 0, (0, 0, 0))], 'washtub': [('wooden_bucket_02', 1.0, 0, (0, 0, 0))],
           'basket': [('wicker_basket_01', 1.0, 0, (0, 0, 0)), ('wicker_basket_02', 1.0, 0, (0, 0, 0))], 'rat': [('street_rat', 1.0, 0, (0, 0, 0))],
           'stool': [('wooden_stool_01', 1.0, 0, (0, 0, 0)), ('wooden_stool_02', 1.0, 0, (0, 0, 0)), ('folding_wooden_stool', 1.0, 0, (0, 0, 0))],
           'broken': [('wooden_barrels_01', 0.8, 0, (0, 0, 0))], 'spade': [('rusted_spade_01', 1.0, 0, (-0.28, 0, 0))],
           'pick': [('picke_dirty_01', 1.0, 0.03, (math.pi / 2, 0, 0))], 'ladder': [('wooden_ladder', 1.0, 0, (0, 0, 0))],
           'bowl': [('wooden_bowl_01', 1.0, 0, (0, 0, 0))], 'hammer': [('wooden_hammer_01', 1.0, 0.015, (math.pi / 2, 0, 0))],
           'axe': [('wooden_axe', 1.0, 0.02, (math.pi / 2, 0, 0))], 'lantern': [('wooden_lantern_01', 1.0, 0, (0, 0, 0))]}
    for i, sp_ in enumerate(spots):
        x, y, rot, kind = sp_[:4]
        z0 = 0.0 if len(sp_) < 5 else sp_[4]
        if kind in PHK:
            try:
                aid, s, dz, r3 = rr.choice(PHK[kind])
                n = rr.choice((1, 1, 2)) if kind == 'crate' else 1
                for k in range(n):
                    ob = L.ph_obj(aid, (x + rr.uniform(-0.04, 0.04) * k, y, z0 + dz + k * 0.46), (r3[0], r3[1], rot + r3[2] + k * rr.uniform(-0.3, 0.3)),
                                  s * scale, name=f'{kind}{seed}_{i}_{k}', tint=None if kind == 'rat' else (0.5, 0.45, 0.4))
                    if kind == 'barrel' and rr.random() < 0.25:
                        ob.rotation_euler = (math.pi / 2, 0, rot); ob.location.z += 0.32 * s * scale
                    obs.append(ob)
                continue
            except Exception as e:
                print('PH', kind, e)
                if kind not in ('barrel', 'crate', 'bucket', 'washtub'): continue
        bm = bmesh.new()
        if kind == 'barrel':
            prof = [(0, 0.24), (0.1, 0.265), (0.38, 0.29), (0.66, 0.265), (0.76, 0.24)]
            for (z0, r0), (z1, r1) in zip(prof, prof[1:]):
                L.bm_cyl(bm, (0, 0, z0), r0, r1, z1 - z0, 20, 0, caps=False)
            L.bm_cyl(bm, (0, 0, 0.72), 0.24, 0.24, 0.02, 20, 0)
            for z in (0.08, 0.27, 0.49, 0.68):
                r = 0.255 + 0.035 * math.sin(z / 0.76 * math.pi)
                L.bm_cyl(bm, (0, 0, z - 0.02), r + 0.006, r + 0.006, 0.04, 20, 1, caps=False)
            ob = L.obj_from_bm(bm, f'Fass{seed}_{i}', [wood, M['iron']])
        elif kind == 'crate':
            for k in range(rr.choice((1, 1, 2))):
                sz = rr.uniform(0.45, 0.65); z = k * 0.5
                L.bm_box(bm, (rr.uniform(-0.05, 0.05), 0, z + sz * 0.38), (sz, sz * 0.8, sz * 0.76), 0, rot_z=rr.uniform(-0.2, 0.2))
                for zz in (0.05, sz * 0.7):
                    L.bm_box(bm, (0, 0, z + zz), (sz + 0.02, sz * 0.8 + 0.02, 0.05), 0)
            ob = L.obj_from_bm(bm, f'Kiste{seed}_{i}', [wood])
        elif kind == 'cart':
            L.bm_box(bm, (0, 0, 0.62), (1.6, 0.95, 0.05), 0)
            for sx in (-1, 1):
                L.bm_box(bm, (0, sx * 0.47, 0.78), (1.6, 0.04, 0.3), 0)
                L.bm_box(bm, (1.2, sx * 0.3, 0.62), (1.0, 0.05, 0.05), 0)            # Deichsel/Griffe
                wheel(bm, (-0.2, sx * 0.55, 0.48), 0.48)
            L.bm_cyl(bm, (-0.2, 0, 0.48), 0.03, 0.03, 0.001, 6, 1)
            ob = L.obj_from_bm(bm, f'Karren{seed}_{i}', [wood, M['iron']])
            for _ in range(rr.choice((0, 1, 2))):
                b2 = bmesh.new(); e = bmesh.ops.create_uvsphere(b2, u_segments=12, v_segments=8, radius=1)
                for v in e['verts']: v.co = Vector((v.co.x * 0.3, v.co.y * 0.22, v.co.z * 0.16))
                sk = L.obj_from_bm(b2, f'Sack{seed}_{i}_{_}', [hemp]); sk.parent = ob; sk.location = (rr.uniform(-0.5, 0.4), rr.uniform(-0.2, 0.2), 0.78)
                for p in sk.data.polygons: p.use_smooth = True
        elif kind == 'bucket':
            L.bm_cyl(bm, (0, 0, 0), 0.12, 0.15, 0.28, 16, 0, caps=False)
            L.bm_cyl(bm, (0, 0, 0.0), 0.12, 0.12, 0.01, 16, 0)
            L.bm_cyl(bm, (0, 0, 0.24), 0.142, 0.142, 0.02, 16, 1, caps=False)
            ob = L.obj_from_bm(bm, f'Eimer{seed}_{i}', [wood, M['iron']])
        elif kind == 'sack':
            e = bmesh.ops.create_uvsphere(bm, u_segments=14, v_segments=10, radius=1)
            for v in e['verts']: v.co = Vector((v.co.x * 0.26, v.co.y * 0.2, (v.co.z + 0.9) * 0.22))
            ob = L.obj_from_bm(bm, f'Sack{seed}_{i}', [hemp])
        elif kind == 'litter':
            for k in range(14):
                L.bm_box(bm, (rr.uniform(-0.9, 0.9), rr.uniform(-0.4, 0.4), 0.004), (rr.uniform(0.05, 0.2), rr.uniform(0.04, 0.14), 0.003), k % 3 == 0, rot_z=rr.uniform(0, 3))
            for k in range(30):
                L.bm_box(bm, (rr.uniform(-1, 1), rr.uniform(-0.5, 0.5), 0.004), (0.22, 0.006, 0.006), 2, rot_z=rr.uniform(0, 3))
            ob = L.obj_from_bm(bm, f'Abfall{seed}_{i}', [paper, mud, L.mat_simple('Stroh2', (0.3, 0.22, 0.09), rough=0.9)])
        elif kind == 'dung':
            for k in range(rr.randint(3, 6)):
                e = bmesh.ops.create_uvsphere(bm, u_segments=8, v_segments=6, radius=1)
                c = Vector((rr.uniform(-0.12, 0.12), rr.uniform(-0.12, 0.12), 0.02))
                for v in e['verts']: v.co = Vector((v.co.x * 0.05, v.co.y * 0.045, v.co.z * 0.03)) + c
            ob = L.obj_from_bm(bm, f'Mist{seed}_{i}', [mud])
        elif kind == 'washtub':
            L.bm_cyl(bm, (0, 0, 0), 0.32, 0.36, 0.3, 20, 0, caps=False)
            L.bm_cyl(bm, (0, 0, 0.01), 0.32, 0.32, 0.01, 20, 0)
            for z in (0.06, 0.24):
                L.bm_cyl(bm, (0, 0, z), 0.33 + z * 0.13, 0.33 + z * 0.13, 0.03, 20, 1, caps=False)
            ob = L.obj_from_bm(bm, f'Zuber{seed}_{i}', [wood, M['iron']])
        else:
            continue
        if kind in ('barrel', 'bucket', 'washtub', 'sack', 'dung'):
            for p in ob.data.polygons: p.use_smooth = True
        ob.location = (x, y, 0.0 if len(spots[i]) < 5 else spots[i][4]); ob.rotation_euler = (0, 0, rot)
        if kind == 'barrel' and rr.random() < 0.25:
            ob.rotation_euler = (math.pi / 2, 0, rot); ob.location.z += 0.28
        ob.scale = (scale, scale, scale)
        obs.append(ob)
    return obs


def washing_line(p0, p1, n=6, seed=0, colors=None):
    """Wäscheleine zwischen zwei Punkten mit durchhängenden Tüchern."""
    L = _lib()
    rr = random.Random(seed)
    p0, p1 = Vector(p0), Vector(p1)
    bm = bmesh.new()
    pts = []
    for k in range(21):
        t = k / 20; p = p0.lerp(p1, t); p.z -= 0.35 * math.sin(math.pi * t); pts.append(p)
    for a, b in zip(pts, pts[1:]):
        mid = (a + b) / 2; d = b - a
        L.bm_box(bm, tuple(mid), (d.length, 0.008, 0.008), 0, rot_z=math.atan2(d.y, d.x))
    line = L.obj_from_bm(bm, f'Leine{seed}', [L.mat_simple('Seil', (0.12, 0.1, 0.08), rough=0.9)])
    cols = colors or [(0.38, 0.35, 0.3), (0.25, 0.22, 0.2), (0.3, 0.12, 0.08), (0.18, 0.2, 0.24), (0.4, 0.38, 0.33)]
    d = (p1 - p0)
    for k in range(n):
        t = (k + 0.7) / (n + 0.4)
        if t > 0.95: break
        p = p0.lerp(p1, t); p.z -= 0.35 * math.sin(math.pi * t)
        w = rr.uniform(0.35, 0.7); h = rr.uniform(0.4, 0.8)
        bm = bmesh.new()
        nx, nz = 6, 6
        for j in range(nz + 1):
            for i in range(nx + 1):
                u = i / nx - 0.5; v = j / nz
                bm.verts.new((u * w, 0.03 * math.sin(u * 6 + v * 3 + k) * v, -v * h + 0.02 * math.sin(u * 9) * v))
        bm.verts.ensure_lookup_table()
        for j in range(nz):
            for i in range(nx):
                a_ = j * (nx + 1) + i
                bm.faces.new([bm.verts[a_], bm.verts[a_ + 1], bm.verts[a_ + nx + 2], bm.verts[a_ + nx + 1]])
        cl = L.obj_from_bm(bm, f'Waesche{seed}_{k}', [L.mat_simple(f'Tuch{seed}_{k}', rr.choice(cols), rough=0.95, noise=0.5, noise_scale=25)])
        for pp in cl.data.polygons: pp.use_smooth = True
        cl.location = p; cl.rotation_euler = (0, 0, math.atan2(d.y, d.x))
        L.drv(cl, 'rotation_euler', f'0.06*sin(frame*0.07+{k})', 0)
    return line


def tree(x, y, h=8.0, seed=0, leaves=True, name='Baum', bark=None, foliage=None, crown=1.0):
    """Laubbaum: verzweigter Stamm (verjüngt, gebogen) + Laubballen aus vielen kleinen, unregelmäßigen Büscheln an den Astspitzen."""
    L = _lib()
    rr = random.Random(seed)
    bmw = bmesh.new(); bml = bmesh.new(); tips = []

    def seg(p, d, l, r, depth):
        e = p + d * l
        v = L.bm_cyl(bmw, (0, 0, 0), r, r * 0.7, l, 7, 0)
        q = d.to_track_quat('Z', 'Y')
        for vv in v: vv.co = q @ vv.co + p
        if depth == 0 or r < 0.02:
            tips.append(e); return
        n = 2 if depth < 3 else 3
        for k in range(n):
            nd = (d * 1.3 + Vector((rr.uniform(-0.9, 0.9), rr.uniform(-0.9, 0.9), rr.uniform(-0.1, 0.5)))).normalized()
            seg(e, nd, l * rr.uniform(0.62, 0.78), r * 0.62, depth - 1)
        if depth >= 2 and rr.random() < 0.5: tips.append(e)

    trunk = h * 0.38
    seg(Vector((x, y, 0)), Vector((rr.uniform(-0.05, 0.05), rr.uniform(-0.05, 0.05), 1)).normalized(), trunk, h * 0.028, 0)
    top = tips.pop()
    for k in range(4):
        d = Vector((math.cos(k * 1.7 + seed), math.sin(k * 1.7 + seed), rr.uniform(0.9, 1.6))).normalized()
        seg(top, d, h * 0.22, h * 0.017, 4)
    wo = L.obj_from_bm(bmw, name + '_Holz', [bark or L.mat_wood('Rinde', c=(0.05, 0.04, 0.03))])
    for p in wo.data.polygons: p.use_smooth = True
    if not leaves: return wo, None
    for t in tips:
        for _ in range(3):
            c = t + Vector((rr.uniform(-0.6, 0.6), rr.uniform(-0.6, 0.6), rr.uniform(-0.3, 0.5))) * crown
            r_ = bmesh.ops.create_icosphere(bml, subdivisions=1, radius=rr.uniform(0.35, 0.6) * crown)
            for v in r_['verts']: v.co = c + v.co * rr.uniform(0.75, 1.25)
    lo = L.obj_from_bm(bml, name + '_Laub', [foliage or L.mat_foliage('Laub', c=(0.06, 0.1, 0.035), scale=6.0)])
    tx = bpy.data.textures.get('LaubNoise') or bpy.data.textures.new('LaubNoise', 'CLOUDS')
    tx.noise_scale = 0.35
    dm = lo.modifiers.new('disp', 'DISPLACE'); dm.texture = tx; dm.strength = 0.25
    return wo, lo
