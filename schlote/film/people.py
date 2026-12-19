# Detaillierte Menschen (Skin-Modifier + Subdivision): Kleidung, Hände, Stiefel, Kopf mit Gesicht, Haar, Hüte.
# Schnittstelle kompatibel zu lib.walker: Körperobjekt + Kinder '<name>_bein±1', '<name>_arm±1' (Rotation X = Schwung).
import bpy, bmesh, math, random
from mathutils import Vector

_CACHE = {}


def _h(s):
    """Prozessunabhängiger Hash (Python würfelt hash() pro Prozess neu -> Standbild und Übergang würden abweichen)."""
    import zlib
    return zlib.crc32(s.encode('utf-8'))
FACELESS = True      # Menschen als gesichtslose Marionetten (glatter, lackierter Holzkopf ohne Augen/Mund)
STRINGS = True       # Führungsfäden von Kopf, Händen und Knien zu einem Spielkreuz hoch über der Figur
STRING_H = 12.0      # Höhe des (unsichtbaren) Spielkreuzes über der Hüfte


def _lib():
    import lib
    return lib


# ---------------------------------------------------------------- Materialien
def mat_cloth(name, color, seed=0, weave=60.0, dirt=0.35):
    L = _lib()
    m, nt, out = L._mat(name); N, K = nt.nodes, nt.links
    tc = N.new('ShaderNodeTexCoord')
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 6.0; nz.inputs['Detail'].default_value = 6
    nz.noise_dimensions = '4D'; nz.inputs['W'].default_value = seed * 3.7
    K.new(tc.outputs['Object'], nz.inputs['Vector'])
    ramp = N.new('ShaderNodeValToRGB'); K.new(nz.outputs['Fac'], ramp.inputs[0])
    ramp.color_ramp.elements[0].position = 0.3
    ramp.color_ramp.elements[0].color = (color[0] * (1 - dirt), color[1] * (1 - dirt), color[2] * (1 - dirt * 0.9), 1)
    ramp.color_ramp.elements[1].position = 0.75
    ramp.color_ramp.elements[1].color = (min(1, color[0] * 1.25), min(1, color[1] * 1.22), min(1, color[2] * 1.18), 1)
    wv = N.new('ShaderNodeTexWave'); wv.inputs['Scale'].default_value = weave; wv.inputs['Distortion'].default_value = 1.5
    K.new(tc.outputs['Object'], wv.inputs['Vector'])
    bs = N.new('ShaderNodeBsdfPrincipled'); K.new(ramp.outputs[0], bs.inputs['Base Color'])
    bs.inputs['Roughness'].default_value = 0.93
    try: bs.inputs['Sheen Weight'].default_value = 0.35; bs.inputs['Sheen Roughness'].default_value = 0.6
    except Exception: pass
    nz2 = N.new('ShaderNodeTexNoise'); nz2.inputs['Scale'].default_value = 14; nz2.inputs['Detail'].default_value = 3
    K.new(tc.outputs['Object'], nz2.inputs['Vector'])
    add = N.new('ShaderNodeMath'); add.operation = 'MULTIPLY_ADD'; add.inputs[1].default_value = 0.25
    K.new(wv.outputs['Fac'], add.inputs[0]); K.new(nz2.outputs['Fac'], add.inputs[2])
    b = N.new('ShaderNodeBump'); b.inputs['Strength'].default_value = 0.35; b.inputs['Distance'].default_value = 0.004
    K.new(add.outputs[0], b.inputs['Height']); K.new(b.outputs['Normal'], bs.inputs['Normal'])
    K.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_skin(name='Haut2', tone=(0.42, 0.27, 0.2)):
    if name in _CACHE: return _CACHE[name]
    L = _lib()
    m, nt, out = L._mat(name); N, K = nt.nodes, nt.links
    tc = N.new('ShaderNodeTexCoord')
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 25; nz.inputs['Detail'].default_value = 5
    K.new(tc.outputs['Object'], nz.inputs['Vector'])
    ramp = N.new('ShaderNodeValToRGB'); K.new(nz.outputs['Fac'], ramp.inputs[0])
    ramp.color_ramp.elements[0].color = (tone[0] * 0.8, tone[1] * 0.72, tone[2] * 0.7, 1)
    ramp.color_ramp.elements[1].color = (tone[0] * 1.08, tone[1] * 1.0, tone[2] * 0.95, 1)
    bs = N.new('ShaderNodeBsdfPrincipled'); K.new(ramp.outputs[0], bs.inputs['Base Color'])
    bs.inputs['Roughness'].default_value = 0.55
    try:
        bs.inputs['Subsurface Weight'].default_value = 0.25
        bs.inputs['Subsurface Radius'].default_value = (0.9, 0.35, 0.2)
        bs.inputs['Subsurface Scale'].default_value = 0.01
    except Exception: pass
    b = N.new('ShaderNodeBump'); b.inputs['Strength'].default_value = 0.12; b.inputs['Distance'].default_value = 0.002
    K.new(nz.outputs['Fac'], b.inputs['Height']); K.new(b.outputs['Normal'], bs.inputs['Normal'])
    K.new(bs.outputs[0], out.inputs['Surface'])
    _CACHE[name] = m
    return m


def mat_hair(name, color):
    L = _lib()
    m, nt, out = L._mat(name); N, K = nt.nodes, nt.links
    tc = N.new('ShaderNodeTexCoord')
    wv = N.new('ShaderNodeTexWave'); wv.wave_type = 'BANDS'; wv.bands_direction = 'Z'
    wv.inputs['Scale'].default_value = 90; wv.inputs['Distortion'].default_value = 6; wv.inputs['Detail'].default_value = 3
    K.new(tc.outputs['Object'], wv.inputs['Vector'])
    mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.inputs['A'].default_value = (*color, 1)
    mx.inputs['B'].default_value = (color[0] * 1.8 + 0.01, color[1] * 1.7 + 0.008, color[2] * 1.6 + 0.006, 1)
    K.new(wv.outputs['Fac'], mx.inputs['Factor'])
    bs = N.new('ShaderNodeBsdfPrincipled'); K.new(mx.outputs['Result'], bs.inputs['Base Color'])
    bs.inputs['Roughness'].default_value = 0.5
    b = N.new('ShaderNodeBump'); b.inputs['Strength'].default_value = 0.5
    K.new(wv.outputs['Fac'], b.inputs['Height']); K.new(b.outputs['Normal'], bs.inputs['Normal'])
    K.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_puppet(name='Puppenholz'):
    """Lackiertes, abgegriffenes Lindenholz einer Marionette: blass, leicht glänzend, feine Maserung, dunkle Kanten."""
    if name in _CACHE: return _CACHE[name]
    L = _lib()
    m, nt, out = L._mat(name); N, K = nt.nodes, nt.links
    tc = N.new('ShaderNodeTexCoord')
    wv = N.new('ShaderNodeTexWave'); wv.wave_type = 'BANDS'; wv.bands_direction = 'Z'
    wv.inputs['Scale'].default_value = 55; wv.inputs['Distortion'].default_value = 14; wv.inputs['Detail'].default_value = 4
    K.new(tc.outputs['Object'], wv.inputs['Vector'])
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 30; nz.inputs['Detail'].default_value = 6
    K.new(tc.outputs['Object'], nz.inputs['Vector'])
    mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.inputs['Factor'].default_value = 0.25
    K.new(wv.outputs['Fac'], mx.inputs['Factor'])
    mx.inputs['A'].default_value = (0.4, 0.34, 0.27, 1); mx.inputs['B'].default_value = (0.36, 0.3, 0.235, 1)
    mx2 = N.new('ShaderNodeMix'); mx2.data_type = 'RGBA'; mx2.blend_type = 'MULTIPLY'; mx2.inputs['Factor'].default_value = 0.35
    K.new(mx.outputs['Result'], mx2.inputs['A']); K.new(nz.outputs['Color'], mx2.inputs['B'])
    bs = N.new('ShaderNodeBsdfPrincipled'); K.new(mx2.outputs['Result'], bs.inputs['Base Color'])
    bs.inputs['Roughness'].default_value = 0.38
    try: bs.inputs['Coat Weight'].default_value = 0.35; bs.inputs['Coat Roughness'].default_value = 0.25
    except Exception: pass
    b = N.new('ShaderNodeBump'); b.inputs['Strength'].default_value = 0.08; b.inputs['Distance'].default_value = 0.001
    K.new(wv.outputs['Fac'], b.inputs['Height']); K.new(b.outputs['Normal'], bs.inputs['Normal'])
    K.new(bs.outputs[0], out.inputs['Surface'])
    _CACHE[name] = m
    return m


def mat_carved(name, color):
    """Geschnitztes, dunkel gebeiztes Holzhaar (Marionettenperücke aus Holz)."""
    L = _lib()
    m, nt, out = L._mat(name); N, K = nt.nodes, nt.links
    tc = N.new('ShaderNodeTexCoord')
    wv = N.new('ShaderNodeTexWave'); wv.wave_type = 'BANDS'; wv.bands_direction = 'Z'
    wv.inputs['Scale'].default_value = 140; wv.inputs['Distortion'].default_value = 12; wv.inputs['Detail'].default_value = 3
    K.new(tc.outputs['Object'], wv.inputs['Vector'])
    c = (color[0] * 1.3 + 0.012, color[1] * 1.25 + 0.009, color[2] * 1.2 + 0.006)
    mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.inputs['A'].default_value = (*c, 1)
    mx.inputs['B'].default_value = (c[0] * 0.8, c[1] * 0.8, c[2] * 0.8, 1); K.new(wv.outputs['Fac'], mx.inputs['Factor'])
    bs = N.new('ShaderNodeBsdfPrincipled'); K.new(mx.outputs['Result'], bs.inputs['Base Color'])
    bs.inputs['Roughness'].default_value = 0.42
    b = N.new('ShaderNodeBump'); b.inputs['Strength'].default_value = 0.3; b.inputs['Distance'].default_value = 0.0015
    K.new(wv.outputs['Fac'], b.inputs['Height']); K.new(b.outputs['Normal'], bs.inputs['Normal'])
    K.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_thread():
    """Führungsfaden: matter Zwirn, an der Figur deutlich, nach oben ausblendend (verliert sich im Dunst,
    statt als leuchtender Strich bis in den Himmel zu stehen)."""
    if 'Faden' in _CACHE: return _CACHE['Faden']
    m, nt, out = _lib()._mat('Faden'); N, K = nt.nodes, nt.links
    tc = N.new('ShaderNodeTexCoord'); sp = N.new('ShaderNodeSeparateXYZ'); K.new(tc.outputs['Generated'], sp.inputs[0])
    fade = N.new('ShaderNodeMapRange'); fade.interpolation_type = 'SMOOTHSTEP'
    fade.inputs['From Min'].default_value = 0.04; fade.inputs['From Max'].default_value = 0.5
    fade.inputs['To Min'].default_value = 0.85; fade.inputs['To Max'].default_value = 0.0
    K.new(sp.outputs[1], fade.inputs[0])
    bs = N.new('ShaderNodeBsdfPrincipled'); bs.inputs['Base Color'].default_value = (0.5, 0.46, 0.39, 1)
    bs.inputs['Roughness'].default_value = 0.75
    bs.inputs['Emission Color'].default_value = (0.7, 0.65, 0.55, 1); bs.inputs['Emission Strength'].default_value = 0.12
    tr = N.new('ShaderNodeBsdfTransparent')
    mx = N.new('ShaderNodeMixShader'); K.new(fade.outputs[0], mx.inputs[0]); K.new(tr.outputs[0], mx.inputs[1]); K.new(bs.outputs[0], mx.inputs[2])
    K.new(mx.outputs[0], out.inputs['Surface'])
    try: m.surface_render_method = 'DITHERED'
    except Exception: pass
    _CACHE['Faden'] = m
    return m


def _thread_mesh(r=0.0018):
    """Faden-Grundkörper: Zylinder entlang +Y von 0 bis 1 (wird per Stretch-To auf die volle Länge gezogen)."""
    key = ('faden_mesh', r)
    if key in _CACHE: return _CACHE[key]
    L = _lib()
    bm = bmesh.new(); seg = 6
    r0 = [bm.verts.new((r * math.cos(2 * math.pi * k / seg), 0, r * math.sin(2 * math.pi * k / seg))) for k in range(seg)]
    r1 = [bm.verts.new((r * math.cos(2 * math.pi * k / seg), 1, r * math.sin(2 * math.pi * k / seg))) for k in range(seg)]
    for k in range(seg):
        bm.faces.new([r0[k], r0[(k + 1) % seg], r1[(k + 1) % seg], r1[k]])
    me = bpy.data.meshes.new('Faden'); bm.to_mesh(me); bm.free()
    me.materials.append(mat_thread())
    _CACHE[key] = me
    return me


def _empty(name, parent, loc):
    L = _lib()
    e = bpy.data.objects.new(name, None); e.empty_display_size = 0.02; L.link(e)
    e.parent = parent; e.location = loc
    return e


def puppet_strings(name, body, attach, s=1.0, H=None, r=0.0018):
    """Fäden von den Anknüpfpunkten (Objekt, lokale Position, Versatz am Spielkreuz) hinauf zum Spielkreuz.
    Das Kreuz folgt der Figur (Ort + Drehung um z), aber nicht ihrem Wanken -> Fäden bleiben straff und fast senkrecht."""
    L = _lib()
    H = STRING_H if H is None else H
    cross = bpy.data.objects.new(name + '_kreuz', None); L.link(cross)
    co = cross.constraints.new('CHILD_OF'); co.target = body
    co.use_rotation_x = False; co.use_rotation_y = False; co.use_scale_x = co.use_scale_y = co.use_scale_z = False
    co.set_inverse_pending = False
    try: co.inverse_matrix.identity()
    except Exception: pass
    me = _thread_mesh(r)
    for i, (ob, loc, off) in enumerate(attach):
        a = _empty(f'{name}_knoten{i}', ob, loc)
        t = _empty(f'{name}_kreuzpunkt{i}', cross, (off[0] * s, off[1] * s, H))
        th = bpy.data.objects.new(f'{name}_faden{i}', me); L.link(th)
        c1 = th.constraints.new('COPY_LOCATION'); c1.target = a
        c2 = th.constraints.new('STRETCH_TO'); c2.target = t; c2.rest_length = 1.0; c2.volume = 'NO_VOLUME'; c2.keep_axis = 'SWING_Y'
    return cross


def mat_leather(name='Leder2'):
    if name in _CACHE: return _CACHE[name]
    L = _lib()
    m = L.mat_simple(name, (0.025, 0.018, 0.013), rough=0.42, noise=0.5, noise_scale=40)
    _CACHE[name] = m
    return m


def mat_eye():
    if 'Auge' in _CACHE: return _CACHE['Auge']
    L = _lib()
    m = L.mat_simple('Auge', (0.5, 0.47, 0.42), rough=0.1)
    _CACHE['Auge'] = m
    return m


def mat_iris():
    if 'Iris' in _CACHE: return _CACHE['Iris']
    m = _lib().mat_simple('Iris', (0.018, 0.012, 0.008), rough=0.05)
    _CACHE['Iris'] = m
    return m


# ---------------------------------------------------------------- Bausteine
def _sec(rx, ry, a, n=2.0):
    c, s_ = math.cos(a), math.sin(a)
    r = (abs(c) ** n + abs(s_) ** n) ** (-1.0 / n)
    return c * r * rx, s_ * r * ry


def tube_bm(bm, pts, radii, seg=18, cap0=True, cap1=True, mi=0, ref=(1, 0, 0), skip=None, dome0=0.45):
    """Röhre durch pts; radii: (rx, ry[, n]) je Punkt. rx entlang ref-Achse (quer), ry senkrecht dazu."""
    pts = [Vector(p) for p in pts]
    rings = []
    prev_x = Vector(ref)
    for i, p in enumerate(pts):
        t = (pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]).normalized()
        x = (prev_x - t * prev_x.dot(t)); x = x.normalized() if x.length > 1e-6 else Vector((1, 0, 0))
        y = t.cross(x).normalized(); prev_x = x
        r = radii[i]; rx, ry = r[0], r[1]; n = r[2] if len(r) > 2 else 2.0
        ring = []
        for k in range(seg):
            a = 2 * math.pi * k / seg
            u, v = _sec(rx, ry, a, n)
            ring.append(bm.verts.new(p + x * u + y * v))
        rings.append(ring)
    for i in range(len(rings) - 1):
        for k in range(seg):
            if skip and skip(i, k, seg): continue
            f = bm.faces.new([rings[i][k], rings[i][(k + 1) % seg], rings[i + 1][(k + 1) % seg], rings[i + 1][k]]); f.material_index = mi
    for ok, ring, p, sgn in ((cap0, rings[0], pts[0], -1), (cap1, rings[-1], pts[-1], 1)):
        if not ok: continue
        t = (pts[-1] - pts[-2]).normalized() if sgn > 0 else (pts[0] - pts[1]).normalized()
        r = radii[-1] if sgn > 0 else radii[0]
        c = bm.verts.new(p + t * min(r[0], r[1]) * (0.45 if sgn > 0 else dome0))
        for k in range(len(ring)):
            vs = [ring[k], ring[(k + 1) % len(ring)], c] if sgn > 0 else [ring[(k + 1) % len(ring)], ring[k], c]
            f = bm.faces.new(vs); f.material_index = mi
    return rings


def tube_obj(name, pts, radii, mats, seg=18, sub=2, **kw):
    L = _lib()
    bm = bmesh.new(); tube_bm(bm, pts, radii, seg=seg, **kw)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces[:])
    ob = L.obj_from_bm(bm, name, mats)
    for p in ob.data.polygons: p.use_smooth = True
    if sub:
        ss = ob.modifiers.new('sub', 'SUBSURF'); ss.levels = 1; ss.render_levels = sub
    return ob


def mesh_ob(name, bm, mats, sub=0, smooth=True):
    L = _lib()
    ob = L.obj_from_bm(bm, name, mats)
    if smooth:
        for p in ob.data.polygons: p.use_smooth = True
    if sub:
        ss = ob.modifiers.new('sub', 'SUBSURF'); ss.levels = 1; ss.render_levels = sub
    return ob


def head_bm(rr, female=False, child=False, beard=0, old=False):
    """Kopf (Ursprung = Kopfmitte), Material 0 Haut, 1 Augen. Gesicht modelliert über weiche Gauß-Formen:
    Stirn/Brauenbogen, Augenhöhlen mit Lidern, Nasenrücken + Flügel, Wangenknochen, Ober-/Unterlippe, Kinn, Kiefer."""
    bm = bmesh.new()
    sp = bmesh.ops.create_uvsphere(bm, u_segments=44, v_segments=32, radius=1.0)
    ax, ay, az = (0.072, 0.09, 0.112) if not female else (0.066, 0.085, 0.104)
    if child: ax, ay, az = ax * 0.95, ay * 0.92, az * 0.9
    g = lambda x, z, cx, cz, sx, sz: math.exp(-((x - cx) ** 2 / (sx * sx) + (z - cz) ** 2 / (sz * sz)))
    nose = 1.15 if old else (0.8 if female or child else 1.0)
    if FACELESS:
        nose *= 0.55
    for v in sp['verts']:
        x, y, z = v.co
        if z < 0:                                                   # Kiefer/Kinn schmaler
            x *= 1 - 0.26 * (-z) ** 1.4
            if y > 0: y *= 1 - 0.1 * (-z)
        if y < 0 and z > -0.3: y *= 1.08                            # Hinterkopf
        f = max(0.0, y) ** 1.5                                      # nur Gesichtsseite
        if y > 0: y *= 1 - 0.1 * x * x                              # Gesicht flacher als Schädel
        d = 0.0
        d += 0.1 * g(x, z, -0.3, 0.28, 0.24, 0.07) + 0.1 * g(x, z, 0.3, 0.28, 0.24, 0.07)     # Brauenbogen
        if FACELESS:   # Puppengesicht: nur weiche Mulden statt Augen, glatter Nasengrat, kein Mund
            d -= 0.07 * g(x, z, -0.3, 0.13, 0.18, 0.12) + 0.07 * g(x, z, 0.3, 0.13, 0.18, 0.12)
            d += nose * 0.22 * g(x, z, 0, -0.02, 0.09, 0.24)
            d += 0.05 * g(x, z, -0.5, -0.05, 0.16, 0.14) + 0.05 * g(x, z, 0.5, -0.05, 0.16, 0.14)
        else:
            d -= 0.17 * g(x, z, -0.3, 0.13, 0.15, 0.1) + 0.17 * g(x, z, 0.3, 0.13, 0.15, 0.1)    # Augenhöhlen
            d += nose * (0.2 * g(x, z, 0, 0.04, 0.075, 0.2) + 0.36 * g(x, z, 0, -0.16, 0.095, 0.08))  # Nasenrücken + Spitze
            d += nose * (0.07 * g(x, z, -0.12, -0.23, 0.07, 0.05) + 0.07 * g(x, z, 0.12, -0.23, 0.07, 0.05))  # Nasenflügel
            d += 0.04 * g(x, z, -0.5, -0.05, 0.16, 0.14) + 0.04 * g(x, z, 0.5, -0.05, 0.16, 0.14)  # Wangenknochen
            d += 0.09 * g(x, z, 0, -0.4, 0.21, 0.045) + 0.08 * g(x, z, 0, -0.52, 0.18, 0.05)       # Ober-/Unterlippe
            d -= 0.05 * g(x, z, 0, -0.462, 0.25, 0.02)                                            # Mundspalt
            d -= 0.03 * g(x, z, 0, -0.62, 0.15, 0.04)                                            # Kinnfurche
        d += 0.1 * g(x, z, 0, -0.78, 0.22, 0.1)                                              # Kinn
        y += d * f * 1.0
        v.co = Vector((x * ax, y * ay, z * az))
    for f_ in bm.faces: f_.material_index = 0
    if FACELESS:
        return bm
    for sx in (-1, 1):
        e = bmesh.ops.create_uvsphere(bm, u_segments=12, v_segments=10, radius=1.0)        # Ohr: flach, leicht abstehend
        for v in e['verts']:
            v.co = Vector((v.co.x * 0.009 + sx * ax * 0.97, v.co.y * 0.018 - 0.006, v.co.z * 0.028 + 0.004))
            v.co.x += sx * 0.004 * (v.co.y + 0.006) / 0.021
        # Augapfel in der Höhle
        ex, ey, ez = sx * 0.3 * ax, ay * 0.785, 0.13 * az
        e = bmesh.ops.create_uvsphere(bm, u_segments=12, v_segments=10, radius=0.0115)
        for v in e['verts']: v.co += Vector((ex, ey, ez))
        for f_ in {f_ for v in e['verts'] for f_ in v.link_faces}: f_.material_index = 1
        e = bmesh.ops.create_uvsphere(bm, u_segments=10, v_segments=8, radius=0.0062)      # Iris/Pupille
        for v in e['verts']: v.co = Vector((v.co.x, v.co.y * 0.45, v.co.z)) + Vector((ex, ey + 0.0098, ez))
        for f_ in {f_ for v in e['verts'] for f_ in v.link_faces}: f_.material_index = 2
        # Oberlid: Hautschale über der oberen Augenhälfte
        e = bmesh.ops.create_uvsphere(bm, u_segments=12, v_segments=8, radius=0.0134)
        dead = [v for v in e['verts'] if v.co.z < 0.004]
        bmesh.ops.delete(bm, geom=dead, context='VERTS')
        for v in e['verts']:
            if v.is_valid: v.co += Vector((ex, ey + 0.0006, ez))
    return bm


def hair_bm(rr, female=False, child=False, bald=False, bushy=1.0):
    ax, ay, az = (0.076, 0.096, 0.118) if not female else (0.072, 0.092, 0.112)
    ax, ay, az = ax * (1 + 0.25 * (bushy - 1)), ay * (1 + 0.15 * (bushy - 1)), az * (1 + 0.2 * (bushy - 1))
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=24, v_segments=16, radius=1.0)
    for v in bm.verts:
        v.co = Vector((v.co.x * ax, v.co.y * ay, v.co.z * az))
    # Haaransatz: Stirn frei (vorne oben schräg), Nacken offen
    geom = bm.verts[:] + bm.edges[:] + bm.faces[:]
    bmesh.ops.bisect_plane(bm, geom=geom, plane_co=(0, ay * 0.35, az * (0.42 if not bald else 0.75)), plane_no=(0, 0.9, -0.55), clear_outer=True)
    geom = bm.verts[:] + bm.edges[:] + bm.faces[:]
    bmesh.ops.bisect_plane(bm, geom=geom, plane_co=(0, 0, -az * (0.55 if female else 0.3)), plane_no=(0, 0, -1), clear_outer=True)
    if female:   # Knoten am Hinterkopf
        e = bmesh.ops.create_uvsphere(bm, u_segments=12, v_segments=8, radius=0.042)
        for v in e['verts']: v.co += Vector((0, -ay * 0.95, az * 0.05))
    return bm


def beard_bm(kind, ay, az, ax=0.072, bushy=1.0):
    if not kind: return None
    full = kind >= 2
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=26, v_segments=18, radius=1.0)
    for v in bm.verts:
        x, y, z = v.co
        if z < 0:
            x *= 1 - 0.22 * (-z) ** 1.3
        k = (1.06 if full else 1.04) * (1 + 0.25 * (bushy - 1) * max(0.0, -z))
        zz = z * az * k - ((0.02 + 0.05 * (bushy - 1)) if full and z < -0.5 else 0.0) * (-z)
        v.co = Vector((x * ax * k, y * ay * k + 0.004, zz))
    if full:
        # Bartgrenze folgt den Wangen: vorne knapp unter der Nase (Schnurrbart), seitlich als Koteletten hoch zum Haar
        def zc(x, y):
            side = min(1.0, abs(x) / ax)
            return az * (-0.34 + 0.72 * side ** 4)
        for v in bm.verts:                                   # Punkte oberhalb der Grenze auf die Kurve legen -> glatte Kante
            z_ = zc(v.co.x, v.co.y)
            if v.co.z > z_: v.co.z = z_
    else:
        geom = bm.verts[:] + bm.edges[:] + bm.faces[:]
        bmesh.ops.bisect_plane(bm, geom=geom, plane_co=(0, 0, -az * 0.5), plane_no=(0, 0, 1), clear_outer=True)
    geom = bm.verts[:] + bm.edges[:] + bm.faces[:]
    bmesh.ops.bisect_plane(bm, geom=geom, plane_co=(0, -ay * 0.1, 0), plane_no=(0, -1, 0), clear_outer=True)
    # Mund frei: vordere Mitte zwischen Lippe und Kinn leicht zurück
    for v in bm.verts:
        if v.co.y > ay * 0.7 and abs(v.co.x) < ax * 0.35 and -az * 0.62 < v.co.z < -az * 0.45:
            v.co.y -= 0.01
    return bm


def strands(ob, color, length=0.05, count=900, children=14, down=0.0, frizz=0.25, name='Haar'):
    """Echtes Strähnenhaar (Partikel-Haar, in EEVEE als Strähnen gerendert); die Trägerschale selbst bleibt unsichtbar."""
    mod = ob.modifiers.new(name, 'PARTICLE_SYSTEM')
    ps = mod.particle_system.settings
    ps.type = 'HAIR'; ps.count = count; ps.hair_length = length; ps.use_advanced_hair = False   # einfache Länge = exakt
    ps.emit_from = 'FACE'; ps.use_emit_random = True
    ps.child_type = 'INTERPOLATED'; ps.child_percent = 4; ps.rendered_child_count = children
    ps.child_length = 1.0; ps.child_length_threshold = 0.0
    ps.clump_factor = 0.55; ps.clump_shape = 0.1
    ps.kink = 'WAVE'; ps.kink_amplitude = 0.002 * (1 + frizz); ps.kink_frequency = 1.6
    ps.roughness_1 = frizz * 0.004; ps.roughness_1_size = 1.0; ps.roughness_endpoint = frizz * 0.004; ps.roughness_2 = frizz * 0.003
    ps.root_radius = 0.6; ps.tip_radius = 0.15; ps.radius_scale = 0.0012; ps.use_close_tip = True
    ps.display_step = 3; ps.render_step = 4
    m = bpy.data.materials.new(name + '_str'); m.use_nodes = True
    bs = m.node_tree.nodes['Principled BSDF']
    bs.inputs['Base Color'].default_value = (*color, 1); bs.inputs['Roughness'].default_value = 0.45
    ob.data.materials.append(m); ps.material = len(ob.data.materials)
    return mod                                    # Trägerschale bleibt sichtbar (dunkler Grund unter den Strähnen)


# ---------------------------------------------------------------- Mensch
def human(name, s=1.0, hat='cap', female=False, child=False, coat=(0.03, 0.028, 0.026), trousers=None, seed=0,
          beard=None, pose='stand', hair=None, apron=None, scarf=None, hold=(), bald=None, bushy=1.0, hair_strands=False):
    """Baut einen Menschen; Ursprung des Körpers = Hüfte. Gibt (body, legs[(-1,leg),(1,leg)], arms[...]) zurück."""
    L = _lib()
    rr = random.Random(_h(name) & 0xffff ^ seed)
    if child: s *= 0.68
    hs = s * (1.22 if child else 1.07)                      # Kopf relativ größer bei Kindern
    hip = 0.92 * s
    old = rr.random() < 0.25 if bald is None else bool(bald)
    if trousers is None:
        trousers = (coat[0] * rr.uniform(0.7, 1.4) + 0.012, coat[1] * rr.uniform(0.7, 1.3) + 0.01, coat[2] * rr.uniform(0.7, 1.2) + 0.008)
    hair_c = hair or rr.choice([(0.03, 0.02, 0.012), (0.05, 0.03, 0.015), (0.015, 0.012, 0.01), (0.09, 0.06, 0.03),
                                (0.12, 0.11, 0.1) if old else (0.04, 0.025, 0.014)])
    mc = mat_cloth(name + '_rock', coat, seed=rr.random() * 9)
    mt = mat_cloth(name + '_hose', trousers, seed=rr.random() * 9)
    msk = mat_puppet() if FACELESS else mat_skin()
    mle = mat_leather()
    mh = mat_carved(name + '_haar', hair_c) if FACELESS else mat_hair(name + '_haar', hair_c)
    if FACELESS: hair_strands = False
    sitting = pose in ('sit', 'floor')
    floor = pose == 'floor'

    # ---- Rumpf (Kleidung) ----
    W = 1.0 if not female else 0.9
    if female:
        hem = -hip + 0.05 * s
        prof = [(hem, 0.29, 0.27, 2.0, 0.0), (hem * 0.6, 0.25, 0.22, 2.0, 0.0), (hem * 0.2, 0.205, 0.16, 2.0, 0.0), (0.0, 0.18, 0.13, 2.2, 0.0),
                (0.14, 0.135, 0.1, 2.2, 0.005), (0.27, 0.15, 0.105, 2.3, 0.012), (0.38, 0.175, 0.11, 2.5, 0.015),
                (0.465, 0.195, 0.1, 2.8, 0.005), (0.515, 0.165, 0.09, 2.4, 0.0), (0.56, 0.09, 0.07, 2.0, 0.0), (0.6, 0.05, 0.048, 2.0, 0.005), (0.665, 0.046, 0.044, 2.0, 0.012)]
        if sitting:
            prof = [(-0.05, 0.22, 0.2, 2.0, 0.15)] + prof[3:]
    else:
        long = hat == 'top'
        hem = -(0.52 if long else 0.2)
        prof = [(hem, 0.205 if long else 0.18, 0.17 if long else 0.13, 2.2, 0.0)]
        if long: prof.append((-0.26, 0.19, 0.145, 2.2, 0.0))
        prof += [(0.0, 0.175, 0.125, 2.3, 0.0), (0.17, 0.162, 0.112, 2.4, 0.005), (0.32, 0.18, 0.118, 2.6, 0.015),
                 (0.43, 0.205, 0.118, 3.0, 0.012), (0.49, 0.21, 0.105, 3.2, 0.0), (0.53, 0.175, 0.09, 2.6, -0.005),
                 (0.565, 0.1, 0.072, 2.0, 0.0), (0.6, 0.057, 0.054, 2.0, 0.005), (0.665, 0.053, 0.05, 2.0, 0.012)]
        if sitting:
            prof = [(-0.04, 0.18, 0.2, 2.2, 0.1)] + prof[(2 if long else 1):]
    z0_, rx0, ry0, n0, yo0 = prof[0]
    prof.insert(1, (z0_ + 0.025, rx0 * 0.985, ry0 * 0.985, n0, yo0))
    pts = [(0, yo * s, z * s) for z, rx, ry, n, yo in prof]
    rad = [(rx * s * (W if z > 0.3 else 1.0), ry * s, n) for z, rx, ry, n, yo in prof]
    body = tube_obj(name, pts, rad, [mc], seg=24, cap0=True, cap1=True, dome0=-0.6)
    parts = [body]

    neck = tube_obj(name + '_hals', [(0, 0.008 * s, 0.57 * s), (0, 0.012 * s, 0.69 * s)], [(0.046 * s, 0.05 * s), (0.044 * s, 0.048 * s)], [msk], seg=12, sub=1)
    neck.parent = body
    # Kragen / Halstuch
    bm = bmesh.new()
    L.bm_cyl(bm, (0, 0.005 * s, 0.56 * s), 0.085 * s, 0.07 * s, 0.07 * s, 18, 0)
    col = mesh_ob(name + '_kragen', bm, [mat_cloth(name + '_tuch', scarf or (rr.uniform(0.03, 0.12), rr.uniform(0.02, 0.05), rr.uniform(0.02, 0.04)), seed=3)], sub=1)
    col.parent = body
    if not female:                                  # Knöpfe
        bm = bmesh.new()
        for i in range(4 if hat == 'top' else 3):
            e = bmesh.ops.create_uvsphere(bm, u_segments=8, v_segments=6, radius=0.009 * s)
            for v in e['verts']: v.co += Vector((0, 0.128 * s, (0.4 - i * 0.12) * s))
        mesh_ob(name + '_knoepfe', bm, [L.mat_simple('Horn', (0.02, 0.016, 0.012), rough=0.35)]).parent = body
    if apron or (female and rr.random() < 0.6):     # Schürze
        bm = bmesh.new()
        top = 0.16 * s; bot = -hip * 0.75
        for i in range(9):
            t = i / 8; z = top + (bot - top) * t
            r = 0.15 * s + (0.27 * s - 0.15 * s) * t
            for k in range(7):
                a = -0.8 + 1.6 * k / 6
                bm.verts.new((math.sin(a) * r * 1.02, math.cos(a) * r * (0.75 if t < 0.2 else 0.95) + 0.012 * s, z))
        bm.verts.ensure_lookup_table()
        for i in range(8):
            for k in range(6):
                bm.faces.new([bm.verts[i * 7 + k], bm.verts[i * 7 + k + 1], bm.verts[(i + 1) * 7 + k + 1], bm.verts[(i + 1) * 7 + k]])
        ap = mesh_ob(name + '_schuerze', bm, [mat_cloth(name + '_leinen', apron or (0.28, 0.25, 0.2), seed=5, dirt=0.5)], sub=1)
        ap.parent = body
        sol = ap.modifiers.new('dick', 'SOLIDIFY'); sol.thickness = 0.006
        if sitting: ap.hide_render = True

    # ---- Kopf ----
    hz = 0.775 * s
    bm = head_bm(rr, female, child, old=old)
    for v in bm.verts: v.co *= hs / s if s else 1
    head = mesh_ob(name + '_kopf', bm, [msk, mat_eye(), mat_iris()], sub=(2 if FACELESS else 1))
    head.scale = (s, s, s); head.parent = body; head.location = (0, 0.012 * s, hz)
    head.rotation_euler = (rr.uniform(-0.08, 0.12), 0, rr.uniform(-0.15, 0.15))
    if hat != 'shawl':
        hb = hair_bm(rr, female, child, bald=old and not female, bushy=bushy)
        for v in hb.verts: v.co *= hs / s
        ho = mesh_ob(name + '_haarteil', hb, [mh], sub=1); ho.parent = head
        if hair_strands:
            strands(ho, hair_c, length=0.028 * bushy, count=1800, children=12, frizz=0.2 + 0.6 * (bushy - 1), name=name + '_haarstr')
    if beard is None:
        beard = 0 if (female or child) else rr.choice([0, 0, 0, 1, 1, 2])
    if beard:
        bb = beard_bm(beard, 0.09, 0.112, bushy=bushy)
        for v in bb.verts: v.co *= hs / s
        bo = mesh_ob(name + '_bart', bb, [mh], sub=1); bo.parent = head
        if hair_strands:
            strands(bo, hair_c, length=0.026 * bushy, count=1500, children=12, down=0.6, frizz=0.3 + 0.6 * (bushy - 1), name=name + '_bartstr')

    # ---- Kopfbedeckung (am Kopf) ----
    if hat == 'cap':
        bm = bmesh.new()
        L.bm_cyl(bm, (0, -0.005, 0.05), 0.093, 0.1, 0.035, 24, 0)
        e = bmesh.ops.create_uvsphere(bm, u_segments=20, v_segments=10, radius=1.0)
        for v in e['verts']:
            if v.co.z < 0: v.co.z = 0
            v.co = Vector((v.co.x * 0.108, v.co.y * 0.118 + 0.012, v.co.z * 0.045 + 0.08))
        L.bm_box(bm, (0, 0.105, 0.058), (0.16, 0.075, 0.008), 0)
        cp = mesh_ob(name + '_muetze', bm, [mat_cloth(name + '_muetzst', (coat[0] * 0.8 + 0.01, coat[1] * 0.8 + 0.01, coat[2] * 0.8 + 0.01), seed=7)], sub=1)
        for v in cp.data.vertices: v.co *= hs / s
        cp.parent = head; cp.rotation_euler = (rr.uniform(-0.12, 0.05), rr.uniform(-0.08, 0.08), 0)
    elif hat == 'top':
        bm = bmesh.new()
        L.bm_cyl(bm, (0, 0, 0.06), 0.165, 0.165, 0.01, 32, 0)
        L.bm_cyl(bm, (0, 0, 0.07), 0.098, 0.106, 0.2, 32, 0)
        L.bm_cyl(bm, (0, 0, 0.075), 0.1, 0.1, 0.03, 32, 1)
        for v in bm.verts:
            v.co.y *= 1.12
            r = math.hypot(v.co.x, v.co.y / 1.12)
            if r > 0.13: v.co.z += 0.012 * ((v.co.x / r) ** 2)     # Krempe an den Seiten hochgebogen
        silk = L.mat_simple('Seide', (0.012, 0.011, 0.011), rough=0.28)
        tp = mesh_ob(name + '_zylinder', bm, [silk, L.mat_simple('Hutband', (0.005, 0.005, 0.005), rough=0.6)])
        bev = tp.modifiers.new('bev', 'BEVEL'); bev.width = 0.004; bev.segments = 2
        tp.parent = head; tp.rotation_euler = (-0.05, 0, 0)
    elif hat == 'shawl':
        rings = [(0.36, 0.215, 0.15, -0.012), (0.47, 0.225, 0.145, -0.012), (0.535, 0.18, 0.13, -0.012), (0.6, 0.105, 0.115, -0.006),
                 (0.7, 0.088 * hs / s, 0.112 * hs / s, 0.0), (0.79, 0.087 * hs / s, 0.108 * hs / s, -0.006), (0.86, 0.068 * hs / s, 0.085 * hs / s, -0.01),
                 (0.9, 0.025, 0.03, -0.012)]
        pts = [(0, yo * s, (z * s if z < 0.6 else hz + (z - 0.775) * hs)) for z, rx, ry, yo in rings]
        rad = [(rx * s, ry * s, 2.0) for z, rx, ry, yo in rings]
        def face_hole(i, k, seg):
            a = 2 * math.pi * k / seg
            return i in (3, 4, 5) and math.sin(a) > 0.55   # vorne offen (y-Richtung)
        sw = tube_obj(name + '_tuch2', pts, rad, [mat_cloth(name + '_wolle', (coat[0] * 1.5 + 0.02, coat[1] * 1.3 + 0.015, coat[2] * 1.2 + 0.012), seed=11, weave=90)],
                      seg=24, sub=2, cap0=False, cap1=True, skip=face_hole)
        sl = sw.modifiers.new('dick', 'SOLIDIFY'); sl.thickness = 0.007
        sw.modifiers.move(1, 0)
        sw.parent = body

    # ---- Beine ----
    legs = []
    for side in (-1, 1):
        if floor:
            ch = [((0, 0, 0), (0.08 * s, 0.085 * s)), ((0, 0.3 * s, 0.28 * s), (0.06 * s, 0.062 * s)), ((0, 0.42 * s, -0.08 * s), (0.045 * s, 0.045 * s))]
            foot = (0, 0.47 * s, -0.11 * s)
        elif sitting:
            ch = [((0, 0, 0), (0.08 * s, 0.085 * s)), ((0, 0.42 * s, -0.02 * s), (0.06 * s, 0.062 * s)), ((0, 0.45 * s, -0.44 * s), (0.045 * s, 0.045 * s))]
            foot = (0, 0.5 * s, -0.47 * s)
        else:
            ch = [((0, 0, 0.04 * s), (0.085 * s, 0.09 * s)), ((0, 0.006 * s, -0.2 * s), (0.072 * s, 0.076 * s)), ((0, 0.014 * s, -0.44 * s), (0.056 * s, 0.06 * s)),
                  ((0, 0.0, -0.66 * s), (0.052 * s, 0.056 * s)), ((0, -0.005 * s, -hip + 0.07 * s), (0.043 * s, 0.045 * s))]
            foot = (0, 0.045 * s, -hip + 0.045 * s)
        leg = tube_obj(f'{name}_bein{side}', [c for c, r in ch], [r for c, r in ch], [mt], seg=14)
        bm = bmesh.new()
        e = bmesh.ops.create_uvsphere(bm, u_segments=14, v_segments=8, radius=1.0)
        for v in e['verts']:
            v.co = Vector((v.co.x * 0.05 * s, v.co.y * 0.13 * s, max(v.co.z, -0.6) * 0.05 * s))
        boot = mesh_ob(f'{name}_stiefel{side}', bm, [mle]); boot.parent = leg; boot.location = foot
        leg.parent = body; leg.location = (side * 0.095 * s, 0, 0)
        legs.append((side, leg))

    # ---- Arme ----
    arms = []
    for side in (-1, 1):
        ch = [((0, 0, 0.03 * s), (0.064 * s, 0.07 * s)), ((side * 0.004 * s, -0.005 * s, -0.12 * s), (0.064 * s, 0.066 * s)),
              ((side * 0.008 * s, -0.012 * s, -0.29 * s), (0.05 * s, 0.054 * s)), ((side * 0.006 * s, 0.02 * s, -0.5 * s), (0.044 * s, 0.042 * s)),
              ((side * 0.004 * s, 0.03 * s, -0.56 * s), (0.04 * s, 0.036 * s))]
        if side in hold:   # Unterarm nach vorn angewinkelt (etwas halten)
            ch = [((0, 0, 0.03 * s), (0.064 * s, 0.07 * s)), ((0, -0.005 * s, -0.12 * s), (0.064 * s, 0.066 * s)),
                  ((0, -0.01 * s, -0.28 * s), (0.052 * s, 0.055 * s)), ((-side * 0.03 * s, 0.13 * s, -0.27 * s), (0.047 * s, 0.047 * s)),
                  ((-side * 0.055 * s, 0.25 * s, -0.235 * s), (0.042 * s, 0.04 * s)), ((-side * 0.06 * s, 0.29 * s, -0.225 * s), (0.038 * s, 0.035 * s))]
        arm = tube_obj(f'{name}_arm{side}', [c for c, r in ch], [r for c, r in ch], [mc], seg=14)
        bm = hand_bm(s, side)
        hand = mesh_ob(f'{name}_hand{side}', bm, [msk], sub=1); hand.parent = arm
        hand.location = (side * 0.004 * s, 0.032 * s, -0.615 * s); hand.rotation_euler = (0.15, 0, 0)
        if side in hold:
            hand.location = (-side * 0.065 * s, 0.35 * s, -0.215 * s); hand.rotation_euler = (math.pi / 2 - 0.2, side * 0.3, 0)
        arm.parent = body; arm.location = (side * 0.185 * s * W, -0.005 * s, 0.47 * s)
        arm.rotation_euler = (0.05, side * 0.06, 0)
        arms.append((side, arm))
    body['_hs'] = hs; body['_s'] = s; body['_pose'] = pose
    return body, legs, arms


def walker(p0, p1, f0, f1, hat='cap', child=False, coat=(0.03, 0.028, 0.026), name='Geher', scale=1.0, phase=0.0,
           female=False, amp=1.0, beard=None, trousers=None, apron=None, hair=None, hold=(), pose='stand', seat=None, scarf=None, bald=None, bushy=1.0, hair_strands=False):
    """Ersatz für lib.walker mit detailliertem Menschen; Bewegung p0->p1 zwischen f0 und f1.
    pose='sit': sitzend (Hüfte auf Sitzhöhe seat, Standard 0,5 m)"""
    L = _lib()
    body, legs, arms = human(name, scale, hat=hat, female=female, child=child, coat=coat, beard=beard, trousers=trousers,
                             apron=apron, hair=hair, hold=hold, pose=pose, scarf=scarf, bald=bald, bushy=bushy, hair_strands=hair_strands)
    s = scale * (0.68 if child else 1.0)
    hip = 0.92 * s if pose == 'stand' else (seat if seat is not None else 0.5 * s)
    if pose != 'stand': amp = 0.0
    d = Vector(p1[:2]) - Vector(p0[:2]); d = Vector((d.x, d.y, 0))
    yaw = math.atan2(d.y, d.x) - math.pi / 2 if d.length > 1e-6 else 0.0
    z0 = p0[2] if len(p0) > 2 else 0.0
    body.rotation_euler = (0.0 if amp == 0 else 0.04 * amp, 0, yaw)
    for f, p in ((f0, p0), (f1, p1)):
        body.location = (p[0], p[1], z0 + hip); body.keyframe_insert('location', frame=f)
    for fc in L._fcurves(body.animation_data.action):
        for kp in fc.keyframe_points: kp.interpolation = 'LINEAR'
        fc.extrapolation = 'LINEAR'
    cyc = 2 * math.pi * 0.95 / 24
    if amp:
        L.drv(body, 'location', f'{z0 + hip:.3f}+abs(sin(frame*{cyc:.4f}+{phase:.2f}))*{0.03 * amp * s:.4f}-{0.015 * amp * s:.4f}', 2)
        L.drv(body, 'rotation_euler', f'sin(frame*{cyc:.4f}+{phase:.2f})*{0.05 * amp:.3f}', 1)
    else:   # Stehen: leichte Gewichtsverlagerung, Atmen
        L.drv(body, 'rotation_euler', f'{0.025 * math.sin(phase * 3):.3f}+0.006*sin(frame*0.05+{phase:.2f})', 1)
        L.drv(body, 'location', f'{z0 + hip:.3f}+0.003*sin(frame*0.16+{phase:.2f})', 2)
    for side, leg in legs:
        ph = 0.0 if side < 0 else math.pi
        if pose != 'stand':
            continue
        if amp:
            L.drv(leg, 'rotation_euler', f'sin(frame*{cyc:.4f}+{phase + ph:.2f})*{0.4 * amp:.3f}', 0)
        else:
            leg.rotation_euler = (0, side * 0.04, 0)
    for side, arm in arms:
        ph = 0.0 if side < 0 else math.pi
        if side in hold:
            arm.rotation_euler = (0.0, 0, 0)
        elif amp:
            L.drv(arm, 'rotation_euler', f'-sin(frame*{cyc:.4f}+{phase + ph:.2f})*{0.32 * amp:.3f}+0.05', 0)
        else:
            arm.rotation_euler = (0.08, side * 0.07, side * -0.05)
    if STRINGS:
        head = bpy.data.objects.get(name + '_kopf')
        att = []
        if head:
            for sx in (-1, 1): att.append((head, (sx * 0.05, 0.0, 0.1), (sx * 0.09, 0.0)))
        for side, arm in arms:
            hand = bpy.data.objects.get(f'{name}_hand{side}')
            if hand: att.append((hand, (0, 0, 0.0), (side * 0.32, 0.06)))
        if pose == 'stand':
            for side, leg in legs: att.append((leg, (0, 0.06 * s, -0.42 * s), (side * 0.16, 0.22)))
        elif pose == 'sit':
            for side, leg in legs: att.append((leg, (0, 0.42 * s, 0.04 * s), (side * 0.16, 0.3)))
        puppet_strings(name, body, att, s)
    return body


def hand_bm(s=1.0, side=1, flat=False):
    """Hand: Handteller + vier Finger (leicht gekrümmt) + Daumen. Lokal: Breite y, Dicke x, Finger nach -z.
    flat=True: auf einer Fläche liegend (Finger nach +x, Handrücken oben)."""
    bm = bmesh.new()
    def blob(c, r, u=12, w=8):
        e = bmesh.ops.create_uvsphere(bm, u_segments=u, v_segments=w, radius=1.0)
        for v in e['verts']:
            v.co = Vector((c[0] + v.co.x * r[0], c[1] + v.co.y * r[1], c[2] + v.co.z * r[2])) * s
    blob((0, 0, -0.005), (0.015, 0.041, 0.046), 14, 10)                      # Handteller
    for i, (L, dz) in enumerate(((0.03, 0.006), (0.037, 0.0), (0.04, 0.0), (0.036, 0.003))):   # kleiner Finger .. Zeigefinger
        y = -0.03 + 0.02 * i
        blob((0.004, y, -0.044 - L * 0.85 + dz), (0.0085, 0.0088, L), 8, 6)
    blob((-side * 0.006, 0.038, 0.002), (0.011, 0.012, 0.034), 8, 6)       # Daumen
    if flat:
        for v in bm.verts:
            x, y, z = v.co
            v.co = Vector((-z, y, x))
    return bm


_PHC = {}
def _ph_cloth(color, aid='hessian_230', size=0.55):
    """Gescanntes grobes Gewebe (Sackleinen, Poly Haven) in der gewünschten Farbe; None, wenn nicht verfügbar."""
    key = (aid, tuple(round(c, 3) for c in color), size)
    if key not in _PHC:
        try:
            L = _lib(); k = 2.6
            _PHC[key] = L.mat_ph(aid, size, tint=tuple(min(1.0, c * k) for c in color), grime=0.45, bump=0.8,
                                 name=f'Gewebe_{aid}_{len(_PHC)}')
        except Exception as e:
            print('PH Gewebe', e); _PHC[key] = None
    return _PHC[key]


# ---------------------------------------------------------------- Schlafende unter Decken
def sleeper(x, y, rot=0.0, length=1.7, name='Schlaefer', seed=0, blanket=(0.12, 0.1, 0.08), child=False, z=0.0, sitting=False):
    """Liegender Mensch unter einer echt drapierten Decke (Raycast auf Körperform) – Kopf zeigt nach +x."""
    L = _lib()
    from mathutils.bvhtree import BVHTree
    rr = random.Random(seed * 7 + 3)
    root = bpy.data.objects.new(name, None); L.link(root); root.location = (x, y, z); root.rotation_euler = (0, 0, rot)
    if sitting:
        body, legs, arms = human(name + '_k', 0.72 if child else 1.0, hat='shawl', female=rr.random() < 0.6, child=False,
                                 coat=blanket, pose='floor', hold=(-1, 1), seed=seed)
        body.parent = root; body.location = (0, 0, 0.13 if not child else 0.1); body.rotation_euler = (0.25, 0, math.pi / 2)
        if STRINGS:
            nm = name + '_k'
            att = [(o, l, f) for o, l, f in ((bpy.data.objects.get(nm + '_kopf'), (0, 0, 0.1), (0.0, 0.0)),
                                             (bpy.data.objects.get(nm + '_hand-1'), (0, 0, 0), (-0.25, 0.1)),
                                             (bpy.data.objects.get(nm + '_hand1'), (0, 0, 0), (0.25, 0.1))) if o]
            puppet_strings(nm, root, att, 1.0, H=14.0)
        return root
    s = length / 1.7
    side = rr.random() < 0.5
    # Körperform (Proxy, nicht gerendert) entlang x, Kopf bei +x
    if side:
        prof = [(-0.85, 0.08, 0.1, 0.14), (-0.5, 0.18, 0.13, 0.17), (-0.2, 0.08, 0.15, 0.2), (0.0, 0.0, 0.17, 0.3), (0.3, 0.0, 0.15, 0.33), (0.5, 0.0, 0.13, 0.36)]
    else:
        prof = [(-0.85, 0.0, 0.17, 0.13), (-0.45, 0.0, 0.21, 0.14), (0.0, 0.0, 0.22, 0.19), (0.3, 0.0, 0.24, 0.22), (0.5, 0.0, 0.25, 0.19)]
    pb = bmesh.new()
    pts = [(px * s, py * s, 0.0) for px, py, rw, rh in prof]
    rad = [(rw * s, rh * s, 2.0) for px, py, rw, rh in prof]
    tube_bm(pb, pts, rad, seg=16, ref=(0, 1, 0))
    bvh = BVHTree.FromBMesh(pb)
    # Decke: Gitter, Höhe = Körper + Versatz, sonst Boden; geglättet
    Lx, Wy, nx, ny = 1.58 * s, 1.15 * s, 44, 30
    H = [[0.0] * (ny + 1) for _ in range(nx + 1)]
    for i in range(nx + 1):
        for j in range(ny + 1):
            px = -1.0 * s + Lx * i / nx; py = -Wy / 2 + Wy * j / ny
            hit = bvh.ray_cast(Vector((px, py, 2.0)), Vector((0, 0, -1)))
            H[i][j] = (hit[0].z + 0.025) if hit[0] is not None else 0.012
    for _ in range(5):
        H2 = [row[:] for row in H]
        for i in range(1, nx):
            for j in range(1, ny):
                H2[i][j] = max(H[i][j] * 0.6 + 0.1 * (H[i - 1][j] + H[i + 1][j] + H[i][j - 1] + H[i][j + 1]), 0.012)
        H = H2
    bm = bmesh.new()
    V = {}
    for i in range(nx + 1):
        for j in range(ny + 1):
            px = -1.0 * s + Lx * i / nx; py = -Wy / 2 + Wy * j / ny
            wr = 0.012 * math.sin(px * 13 + rr.random()) * math.sin(py * 9) + 0.006 * rr.uniform(-1, 1)
            V[(i, j)] = bm.verts.new((px, py, max(0.006, H[i][j] + wr)))
    for i in range(nx):
        for j in range(ny):
            bm.faces.new([V[(i, j)], V[(i + 1, j)], V[(i + 1, j + 1)], V[(i, j + 1)]])
    m = _ph_cloth(blanket) or mat_cloth(name + '_decke', blanket, seed=seed, weave=45, dirt=0.5)
    bl = L.obj_from_bm(bm, name + '_decke', [m])
    for p in bl.data.polygons: p.use_smooth = True
    sol = bl.modifiers.new('dick', 'SOLIDIFY'); sol.thickness = 0.012; sol.offset = 1.0
    ss = bl.modifiers.new('sub', 'SUBSURF'); ss.levels = 1; ss.render_levels = 1
    bl.parent = root
    L.drv(bl, 'scale', f'1+0.03*sin(frame*0.16+{seed})', 2)
    # Kopf auf Strohkissen
    hp = prof[-1]
    hx = (hp[0] + 0.2) * s
    bm = head_bm(rr, rr.random() < 0.45, child)
    hm = mat_puppet() if FACELESS else mat_skin()
    head = mesh_ob(name + '_kopf', bm, [hm, hm, hm], sub=(2 if FACELESS else 1))   # Schlafende: Lider geschlossen
    k = 0.9 if child else 1.0
    head.scale = (k, k, k)
    head.parent = root
    if side:
        head.location = (hx, 0.0, 0.115); head.rotation_euler = (0, math.pi / 2, 0.2)
    else:
        head.location = (hx, 0.0, 0.13); head.rotation_euler = (math.pi / 2 - 0.15, 0, math.pi / 2)
    hb = hair_bm(rr, False, child)
    hcol = rr.choice([(0.03, 0.02, 0.012), (0.06, 0.035, 0.018), (0.015, 0.012, 0.01)])
    ho = mesh_ob(name + '_haar', hb, [mat_carved(name + '_haarm', hcol) if FACELESS else mat_hair(name + '_haarm', hcol)], sub=1)
    ho.parent = head
    bm = bmesh.new(); e = bmesh.ops.create_uvsphere(bm, u_segments=14, v_segments=8, radius=1)
    for v in e['verts']:   # Strohsack: prall, unregelmäßig, mit Knautschfalten statt glatter Scheibe
        lump = 1 + 0.12 * math.sin(v.co.x * 7 + seed) * math.sin(v.co.y * 5 + seed * 0.3)
        v.co = Vector((v.co.x * 0.14, v.co.y * 0.2, (max(v.co.z, -0.4) + 0.4) * 0.06 * lump))
    pil = mesh_ob(name + '_kissen', bm, [_ph_cloth((0.11, 0.085, 0.055), 'hessian_230', 0.3) or mat_cloth(name + '_sack', (0.11, 0.085, 0.055), seed=seed + 1, weave=80, dirt=0.6)], sub=1)
    pil.parent = root; pil.location = (hx + 0.02, 0, 0)
    if rr.random() < 0.6:    # Hand auf der Decke
        bm = hand_bm(0.9 if child else 1.0, 1, flat=True)
        hd = mesh_ob(name + '_hand', bm, [mat_puppet() if FACELESS else mat_skin()], sub=1); hd.parent = root
        hx2 = 0.2 * s; hit = bvh.ray_cast(Vector((hx2, 0.1, 2)), Vector((0, 0, -1)))
        hd.location = (hx2, 0.1, (hit[0].z if hit[0] else 0.15) + 0.05); hd.rotation_euler = (0, 0, rr.uniform(-0.6, 0.6))
    pb.free()
    if STRINGS:   # auch die Schlafenden hängen an Fäden: Kopf und Hand, das Kreuz hoch oben im Dunkel
        att = [(head, (0.0, 0.0, 0.06), (0.0, 0.0))]
        hd_ = bpy.data.objects.get(name + '_hand')
        if hd_: att.append((hd_, (0, 0, 0), (0.25, 0.1)))
        puppet_strings(name, root, att, 1.0, H=14.0)
    return root
