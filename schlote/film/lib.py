# Gemeinsame Bausteine für alle Szenen (Blender 5.x, headless)
import bpy, bmesh, math, random
from mathutils import Vector, Euler

R = random.Random(1842)


# ---------------------------------------------------------------- Grundsetup
import os as _os
RW = int(_os.environ.get('W', 960)); RS = int(_os.environ.get('S', 5))



def _h(s):
    """Prozessunabhängiger Hash (Python würfelt hash() pro Prozess neu -> Standbild und Übergang würden abweichen)."""
    import zlib
    return zlib.crc32(s.encode('utf-8'))

def reset(fps=24, w=None, h=None, engine='EEVEE', samples=None):
    w = w or RW; h = h or (w * 9 // 16); samples = samples or RS
    bpy.ops.wm.read_factory_settings(use_empty=True)
    sc = bpy.context.scene
    sc.render.fps = fps
    sc.render.resolution_x, sc.render.resolution_y = w, h
    sc.render.resolution_percentage = 100
    sc.render.image_settings.file_format = 'PNG'
    sc.render.image_settings.color_mode = 'RGB'
    sc.view_settings.view_transform = 'AgX'
    try:
        sc.view_settings.look = 'AgX - Medium High Contrast'
    except Exception:
        pass
    if engine == 'EEVEE':
        sc.render.engine = 'BLENDER_EEVEE'
        e = sc.eevee
        e.taa_render_samples = samples
        for k, v in dict(volumetric_tile_size='8', volumetric_samples=48, volumetric_start=0.1, volumetric_end=260,
                         use_volumetric_shadows=True, shadow_ray_count=1, shadow_step_count=1, shadow_resolution_scale=0.5,
                         use_raytracing=True, ray_tracing_method='SCREEN', use_shadows=True,
                         fast_gi_method='GLOBAL_ILLUMINATION').items():
            try: setattr(e, k, v)
            except Exception as ex: print('eevee', k, ex)
        try: e.ray_tracing_options.resolution_scale = '2'
        except Exception: pass
    else:
        sc.render.engine = 'CYCLES'
        sc.cycles.device = 'CPU'
        sc.cycles.samples = samples
        sc.cycles.use_denoising = True
        sc.cycles.max_bounces = 4
    return sc


def nodes_of(idblock):
    try:
        idblock.use_nodes = True
    except Exception:
        pass
    return idblock.node_tree


def world(color=(0.02, 0.025, 0.03), strength=1.0, sky=None, zr=(0.45, 0.75)):
    sc = bpy.context.scene
    w = bpy.data.worlds.new('Welt'); sc.world = w
    nt = nodes_of(w); N = nt.nodes; L = nt.links
    bg = N.get('Background') or N.new('ShaderNodeBackground')
    out = N.get('World Output') or N.new('ShaderNodeOutputWorld')
    if sky:  # vertikaler Verlauf: (unten, oben)
        tc = N.new('ShaderNodeTexCoord'); sep = N.new('ShaderNodeSeparateXYZ'); ramp = N.new('ShaderNodeValToRGB')
        L.new(tc.outputs['Generated'], sep.inputs[0])
        mp = N.new('ShaderNodeMapRange'); mp.inputs['From Min'].default_value = zr[0]; mp.inputs['From Max'].default_value = zr[1]
        L.new(sep.outputs['Z'], mp.inputs[0]); L.new(mp.outputs[0], ramp.inputs[0])
        ramp.color_ramp.elements[0].color = (*sky[0], 1); ramp.color_ramp.elements[1].color = (*sky[1], 1)
        L.new(ramp.outputs[0], bg.inputs['Color'])
    else:
        bg.inputs['Color'].default_value = (*color, 1)
    bg.inputs['Strength'].default_value = strength
    L.new(bg.outputs[0], out.inputs['Surface'])
    return w


# ---------------------------------------------------------------- Materialien
def _mat(name):
    m = bpy.data.materials.new(name)
    nt = nodes_of(m)
    for n in list(nt.nodes):
        nt.nodes.remove(n)
    out = nt.nodes.new('ShaderNodeOutputMaterial')
    return m, nt, out


def _pos(nt, scale=1.0):
    g = nt.nodes.new('ShaderNodeNewGeometry')
    mp = nt.nodes.new('ShaderNodeVectorMath'); mp.operation = 'SCALE'; mp.inputs['Scale'].default_value = scale
    nt.links.new(g.outputs['Position'], mp.inputs[0])
    return g, mp.outputs[0]


def _wallcoord(nt, scale=1.0):
    """Wandkoordinate (x+y, z) aus Weltposition – Ziegel laufen über alle Fassaden."""
    g = nt.nodes.new('ShaderNodeNewGeometry')
    sep = nt.nodes.new('ShaderNodeSeparateXYZ'); nt.links.new(g.outputs['Position'], sep.inputs[0])
    add = nt.nodes.new('ShaderNodeMath'); add.operation = 'ADD'
    nt.links.new(sep.outputs['X'], add.inputs[0]); nt.links.new(sep.outputs['Y'], add.inputs[1])
    comb = nt.nodes.new('ShaderNodeCombineXYZ')
    nt.links.new(add.outputs[0], comb.inputs['X']); nt.links.new(sep.outputs['Z'], comb.inputs['Y'])
    mp = nt.nodes.new('ShaderNodeVectorMath'); mp.operation = 'SCALE'; mp.inputs['Scale'].default_value = scale
    nt.links.new(comb.outputs[0], mp.inputs[0])
    return mp.outputs[0], sep.outputs['Z']


def mat_brick(name='Ziegel', c1=(0.34, 0.12, 0.07), c2=(0.22, 0.08, 0.05), soot=0.8, soot_h=(2.0, 14.0), mortar=(0.18, 0.16, 0.14), wet=0.0):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    vec, z = _wallcoord(nt, 1.0)
    br = N.new('ShaderNodeTexBrick')
    br.inputs['Scale'].default_value = 4.2
    br.inputs['Mortar Size'].default_value = 0.012
    br.inputs['Brick Width'].default_value = 0.52; br.inputs['Row Height'].default_value = 0.17
    br.inputs['Color1'].default_value = (*c1, 1); br.inputs['Color2'].default_value = (*c2, 1)
    br.inputs['Mortar'].default_value = (*mortar, 1)
    br.offset = 0.5; br.squash = 1.0
    L.new(vec, br.inputs['Vector'])
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 1.8; nz.inputs['Detail'].default_value = 8
    L.new(vec, nz.inputs['Vector'])
    nz2 = N.new('ShaderNodeTexNoise'); nz2.inputs['Scale'].default_value = 40; nz2.inputs['Detail'].default_value = 4
    L.new(vec, nz2.inputs['Vector'])
    # Ruß: oben dunkel + Schlieren
    zr = N.new('ShaderNodeMapRange'); zr.inputs['From Min'].default_value = soot_h[0]; zr.inputs['From Max'].default_value = soot_h[1]
    L.new(z, zr.inputs[0])
    st = N.new('ShaderNodeMath'); st.operation = 'MULTIPLY_ADD'; st.inputs[1].default_value = 0.6; st.inputs[2].default_value = -0.2
    L.new(nz.outputs['Fac'], st.inputs[0])
    sm = N.new('ShaderNodeMath'); sm.operation = 'ADD'; L.new(zr.outputs[0], sm.inputs[0]); L.new(st.outputs[0], sm.inputs[1])
    sc_ = N.new('ShaderNodeMath'); sc_.operation = 'MULTIPLY'; sc_.use_clamp = True; sc_.inputs[1].default_value = soot
    L.new(sm.outputs[0], sc_.inputs[0])
    mix = N.new('ShaderNodeMix'); mix.data_type = 'RGBA'; mix.blend_type = 'MULTIPLY'
    L.new(sc_.outputs[0], mix.inputs['Factor']); L.new(br.outputs['Color'], mix.inputs['A'])
    mix.inputs['B'].default_value = (0.05, 0.045, 0.04, 1)
    # Feinkörnung
    mix2 = N.new('ShaderNodeMix'); mix2.data_type = 'RGBA'; mix2.blend_type = 'OVERLAY'; mix2.inputs['Factor'].default_value = 0.35
    L.new(mix.outputs['Result'], mix2.inputs['A']); L.new(nz2.outputs['Color'], mix2.inputs['B'])
    bs = N.new('ShaderNodeBsdfPrincipled')
    L.new(mix2.outputs['Result'], bs.inputs['Base Color'])
    rr = N.new('ShaderNodeMapRange'); rr.inputs['To Min'].default_value = 0.95 - wet * 0.6; rr.inputs['To Max'].default_value = 0.8 - wet * 0.5
    L.new(sc_.outputs[0], rr.inputs[0]); L.new(rr.outputs[0], bs.inputs['Roughness'])
    bump = N.new('ShaderNodeBump'); bump.inputs['Strength'].default_value = 0.6; bump.inputs['Distance'].default_value = 0.02
    L.new(br.outputs['Fac'], bump.inputs['Height']); L.new(bump.outputs['Normal'], bs.inputs['Normal'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


NOISE_MONO = False   # Szenen ab v2.1: einfarbiges Rauschen statt Farbrauschen


def mat_simple(name, color, rough=0.7, metal=0.0, emit=None, emit_str=0.0, noise=0.0, noise_scale=8.0):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    bs = N.new('ShaderNodeBsdfPrincipled')
    bs.inputs['Base Color'].default_value = (*color, 1)
    bs.inputs['Roughness'].default_value = rough; bs.inputs['Metallic'].default_value = metal
    if noise:
        _, p = _pos(nt, 1.0)
        nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = noise_scale; nz.inputs['Detail'].default_value = 6
        L.new(p, nz.inputs['Vector'])
        mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.blend_type = 'MULTIPLY'; mx.inputs['Factor'].default_value = noise
        mx.inputs['A'].default_value = (*color, 1); L.new(nz.outputs['Fac' if NOISE_MONO else 'Color'], mx.inputs['B'])
        L.new(mx.outputs['Result'], bs.inputs['Base Color'])
        bump = N.new('ShaderNodeBump'); bump.inputs['Strength'].default_value = 0.25
        L.new(nz.outputs['Fac'], bump.inputs['Height']); L.new(bump.outputs['Normal'], bs.inputs['Normal'])
    if emit:
        bs.inputs['Emission Color'].default_value = (*emit, 1); bs.inputs['Emission Strength'].default_value = emit_str
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_cobble(name='Pflaster', wet=0.7, scale=7.5):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    _, p = _pos(nt, 1.0)
    vo = N.new('ShaderNodeTexVoronoi'); vo.feature = 'DISTANCE_TO_EDGE'; vo.inputs['Scale'].default_value = scale
    L.new(p, vo.inputs['Vector'])
    vc = N.new('ShaderNodeTexVoronoi'); vc.inputs['Scale'].default_value = scale; L.new(p, vc.inputs['Vector'])
    edge = N.new('ShaderNodeMapRange'); edge.inputs['From Min'].default_value = 0.0; edge.inputs['From Max'].default_value = 0.06
    L.new(vo.outputs['Distance'], edge.inputs[0])
    # Pfützen
    pz = N.new('ShaderNodeTexNoise'); pz.inputs['Scale'].default_value = 0.35; pz.inputs['Detail'].default_value = 4; L.new(p, pz.inputs['Vector'])
    pr = N.new('ShaderNodeMapRange'); pr.inputs['From Min'].default_value = 0.52; pr.inputs['From Max'].default_value = 0.56
    L.new(pz.outputs['Fac'], pr.inputs[0])
    col = N.new('ShaderNodeValToRGB')
    col.color_ramp.elements[0].color = (0.035, 0.032, 0.03, 1); col.color_ramp.elements[1].color = (0.16, 0.15, 0.14, 1)
    L.new(vc.outputs['Color'], col.inputs[0])
    mixc = N.new('ShaderNodeMix'); mixc.data_type = 'RGBA'; mixc.blend_type = 'MULTIPLY'
    L.new(edge.outputs[0], mixc.inputs['Factor']); mixc.inputs['A'].default_value = (0.02, 0.018, 0.016, 1); L.new(col.outputs[0], mixc.inputs['B'])
    inv = N.new('ShaderNodeMath'); inv.operation = 'SUBTRACT'; inv.inputs[0].default_value = 1.0; L.new(edge.outputs[0], inv.inputs[1])
    dark = N.new('ShaderNodeMix'); dark.data_type = 'RGBA'; dark.blend_type = 'MIX'
    L.new(pr.outputs[0], dark.inputs['Factor']); L.new(mixc.outputs['Result'], dark.inputs['A']); dark.inputs['B'].default_value = (0.012, 0.012, 0.012, 1)
    bs = N.new('ShaderNodeBsdfPrincipled'); L.new(dark.outputs['Result'], bs.inputs['Base Color'])
    rough = N.new('ShaderNodeMapRange'); rough.inputs['To Min'].default_value = 0.55 - wet * 0.35; rough.inputs['To Max'].default_value = 0.03
    L.new(pr.outputs[0], rough.inputs[0])
    mxr = N.new('ShaderNodeMath'); mxr.operation = 'MAXIMUM'; L.new(rough.outputs[0], mxr.inputs[0])
    gap = N.new('ShaderNodeMath'); gap.operation = 'MULTIPLY'; gap.inputs[1].default_value = 0.0; L.new(inv.outputs[0], gap.inputs[0])
    L.new(gap.outputs[0], mxr.inputs[1]); L.new(mxr.outputs[0], bs.inputs['Roughness'])
    hb = N.new('ShaderNodeMath'); hb.operation = 'MULTIPLY'; L.new(edge.outputs[0], hb.inputs[0])
    ip = N.new('ShaderNodeMath'); ip.operation = 'SUBTRACT'; ip.inputs[0].default_value = 1.0; L.new(pr.outputs[0], ip.inputs[1]); L.new(ip.outputs[0], hb.inputs[1])
    bump = N.new('ShaderNodeBump'); bump.inputs['Strength'].default_value = 0.9; bump.inputs['Distance'].default_value = 0.03
    L.new(hb.outputs[0], bump.inputs['Height']); L.new(bump.outputs['Normal'], bs.inputs['Normal'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_slate(name='Schiefer'):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    vec, z = _wallcoord(nt, 1.0)
    g, p = _pos(nt, 1.0)
    br = N.new('ShaderNodeTexBrick'); br.inputs['Scale'].default_value = 3.0; br.inputs['Mortar Size'].default_value = 0.006
    br.inputs['Color1'].default_value = (0.05, 0.055, 0.06, 1); br.inputs['Color2'].default_value = (0.035, 0.038, 0.042, 1)
    br.inputs['Mortar'].default_value = (0.01, 0.01, 0.01, 1); br.inputs['Brick Width'].default_value = 0.4; br.inputs['Row Height'].default_value = 0.12
    L.new(p, br.inputs['Vector'])
    bs = N.new('ShaderNodeBsdfPrincipled'); L.new(br.outputs['Color'], bs.inputs['Base Color']); bs.inputs['Roughness'].default_value = 0.32
    bump = N.new('ShaderNodeBump'); bump.inputs['Strength'].default_value = 0.5; L.new(br.outputs['Fac'], bump.inputs['Height']); L.new(bump.outputs['Normal'], bs.inputs['Normal'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_wood(name='Holz', c=(0.16, 0.09, 0.05), scale=2.0):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    _, p = _pos(nt, 1.0)
    wv = N.new('ShaderNodeTexWave'); wv.inputs['Scale'].default_value = scale; wv.inputs['Distortion'].default_value = 6; wv.inputs['Detail'].default_value = 4
    L.new(p, wv.inputs['Vector'])
    mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.inputs['A'].default_value = (*c, 1); mx.inputs['B'].default_value = (c[0] * .5, c[1] * .5, c[2] * .5, 1)
    L.new(wv.outputs['Fac'], mx.inputs['Factor'])
    bs = N.new('ShaderNodeBsdfPrincipled'); L.new(mx.outputs['Result'], bs.inputs['Base Color']); bs.inputs['Roughness'].default_value = 0.7
    bump = N.new('ShaderNodeBump'); bump.inputs['Strength'].default_value = 0.15; L.new(wv.outputs['Fac'], bump.inputs['Height']); L.new(bump.outputs['Normal'], bs.inputs['Normal'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_glass_window(name, lit=False, color=(1.0, 0.42, 0.12), strength=3.0):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    bs = N.new('ShaderNodeBsdfPrincipled'); bs.inputs['Base Color'].default_value = (0.01, 0.012, 0.014, 1)
    bs.inputs['Roughness'].default_value = 0.08; bs.inputs['Specular IOR Level'].default_value = 0.8
    if lit:
        _, p = _pos(nt, 1.0)
        nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 3.0; L.new(p, nz.inputs['Vector'])
        mr = N.new('ShaderNodeMapRange'); mr.inputs['To Min'].default_value = strength * 0.4; mr.inputs['To Max'].default_value = strength
        L.new(nz.outputs['Fac'], mr.inputs[0])
        bs.inputs['Emission Color'].default_value = (*color, 1); L.new(mr.outputs[0], bs.inputs['Emission Strength'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_smoke(name='Rauch', density=0.6, color=(0.08, 0.075, 0.07), scale=1.4, speed=0.25, anisotropy=0.3, emit=None):
    """Volumen-Rauch mit animiertem Rauschen (4D: W über Zeit-Treiber)."""
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    tc = N.new('ShaderNodeTexCoord')
    nz = N.new('ShaderNodeTexNoise'); nz.noise_dimensions = '4D'; nz.inputs['Scale'].default_value = scale
    nz.inputs['Detail'].default_value = 6; nz.inputs['Roughness'].default_value = 0.6
    L.new(tc.outputs['Object'], nz.inputs['Vector'])
    fc = nz.inputs['W'].driver_add('default_value'); fc.driver.expression = f'frame*{speed / 24.0:.5f}'
    # Dichte: Rauschen * radiale Abnahme
    grad = N.new('ShaderNodeTexGradient'); grad.gradient_type = 'SPHERICAL'; L.new(tc.outputs['Object'], grad.inputs['Vector'])
    mr = N.new('ShaderNodeMapRange'); mr.inputs['From Min'].default_value = 0.38; mr.inputs['From Max'].default_value = 0.68
    L.new(nz.outputs['Fac'], mr.inputs[0])
    mul = N.new('ShaderNodeMath'); mul.operation = 'MULTIPLY'; L.new(mr.outputs[0], mul.inputs[0]); L.new(grad.outputs['Fac'], mul.inputs[1])
    mul2 = N.new('ShaderNodeMath'); mul2.name = 'DICHTE'; mul2.operation = 'MULTIPLY'; mul2.inputs[1].default_value = density * 6; L.new(mul.outputs[0], mul2.inputs[0])
    pv = N.new('ShaderNodeVolumePrincipled'); pv.inputs['Color'].default_value = (*color, 1); pv.inputs['Anisotropy'].default_value = anisotropy
    L.new(mul2.outputs[0], pv.inputs['Density'])
    if emit:
        pv.inputs['Emission Color'].default_value = (*emit[0], 1); pv.inputs['Emission Strength'].default_value = emit[1]
    L.new(pv.outputs[0], out.inputs['Volume'])
    return m


def mat_fog(name='Nebel', density=0.02, color=(0.6, 0.62, 0.66), anisotropy=0.2):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    pv = N.new('ShaderNodeVolumePrincipled'); pv.inputs['Density'].default_value = density
    pv.inputs['Color'].default_value = (*color, 1); pv.inputs['Anisotropy'].default_value = anisotropy
    L.new(pv.outputs[0], out.inputs['Volume'])
    return m


# ---------------------------------------------------------------- Geometrie
def obj_from_bm(bm, name, mats):
    me = bpy.data.meshes.new(name); bm.to_mesh(me); bm.free()
    ob = bpy.data.objects.new(name, me)
    for m in mats: me.materials.append(m)
    bpy.context.scene.collection.objects.link(ob)
    return ob


def bm_box(bm, c, s, mi=0, rot_z=0.0):
    r = bmesh.ops.create_cube(bm, size=1.0)
    vs = r['verts']
    for v in vs:
        v.co = Vector((v.co.x * s[0], v.co.y * s[1], v.co.z * s[2]))
        if rot_z: v.co.rotate(Euler((0, 0, rot_z)))
        v.co += Vector(c)
    faces = {f for v in vs for f in v.link_faces}
    for f in faces: f.material_index = mi
    return vs


def bm_cyl(bm, c, r1, r2, h, seg=16, mi=0, caps=True):
    r = bmesh.ops.create_cone(bm, cap_ends=caps, segments=seg, radius1=r1, radius2=r2, depth=h)
    for v in r['verts']:
        v.co += Vector((c[0], c[1], c[2] + h / 2))
    for f in {f for v in r['verts'] for f in v.link_faces}: f.material_index = mi
    return r['verts']


def bm_prism_roof(bm, c, w, d, h, over=0.25, mi=0, axis='x'):
    """Satteldach: First entlang der x-Achse (axis='x') bzw. y."""
    x, y, z = c
    if axis == 'x':
        pts = [(-w / 2 - over, -d / 2 - over, 0), (w / 2 + over, -d / 2 - over, 0), (w / 2 + over, d / 2 + over, 0), (-w / 2 - over, d / 2 + over, 0),
               (-w / 2 - over, 0, h), (w / 2 + over, 0, h)]
        faces = [(0, 1, 5, 4), (2, 3, 4, 5), (0, 4, 3), (1, 2, 5), (0, 3, 2, 1)]
    else:
        pts = [(-w / 2 - over, -d / 2 - over, 0), (w / 2 + over, -d / 2 - over, 0), (w / 2 + over, d / 2 + over, 0), (-w / 2 - over, d / 2 + over, 0),
               (0, -d / 2 - over, h), (0, d / 2 + over, h)]
        faces = [(0, 4, 5, 3), (1, 2, 5, 4), (0, 1, 4), (2, 3, 5), (0, 3, 2, 1)]
    vs = [bm.verts.new((x + p[0], y + p[1], z + p[2])) for p in pts]
    for f in faces:
        ff = bm.faces.new([vs[i] for i in f]); ff.material_index = mi


MAT = {}


def mats():
    if MAT: return MAT
    MAT.update(
        brick=mat_brick('Ziegel', soot=0.9, wet=0.4),
        brick2=mat_brick('Ziegel2', c1=(0.28, 0.1, 0.06), c2=(0.18, 0.07, 0.045), soot=1.0, wet=0.4),
        stone=mat_simple('Sandstein', (0.32, 0.29, 0.24), rough=0.85, noise=0.6, noise_scale=6),
        glass=mat_glass_window('Glas'),
        lit=mat_glass_window('Licht', lit=True),
        door=mat_wood('Tuer', c=(0.07, 0.05, 0.04)),
        slate=mat_slate(),
        iron=mat_simple('Eisen', (0.03, 0.03, 0.03), rough=0.45, metal=0.9, noise=0.5),
        wood=mat_wood('Holz'),
        cobble=__import__('arch').mat_setts(),
    )
    # Gescannte Poly-Haven-Oberflächen (CC0) statt prozeduraler, wo verfügbar – Ruß, Nässe und Schmutz darübergelegt
    try:
        MAT.update(
            brick=mat_ph('castle_brick_07', 2.5, tint=(0.62, 0.5, 0.45), grime=0.55, soot=(3.0, 11.0), name='Ziegel'),
            brick2=mat_ph('broken_brick_wall', 1.8, tint=(0.45, 0.36, 0.33), grime=0.65, soot=(2.0, 9.0), name='Ziegel2'),
            cobble=mat_ph('cobblestone_floor_08', 2.0, tint=(0.42, 0.4, 0.38), rough_mul=0.55, grime=0.5, name='Pflaster'),
        )
    except Exception as e:
        print('Poly Haven nicht verfügbar, prozedurale Materialien:', e)
    MAT.update(
        flag=__import__('arch').mat_flags(),
        lamp=mat_simple('Lampe', (0.3, 0.2, 0.1), rough=0.3, emit=(1.0, 0.42, 0.12), emit_str=1.6),
        cloth=mat_simple('Stoff', (0.03, 0.028, 0.026), rough=0.95, noise=0.4, noise_scale=30),
        skin=mat_simple('Haut', (0.32, 0.22, 0.17), rough=0.6),
    )
    return MAT


def terraced_house(bm, x, y, facing, w=4.6, floors=2, fh=2.9, depth=7.0, lit_p=0.25, cellar=True):
    """Arbeiterhaus (Back-to-back). facing=+1: Fassade zeigt nach +y. Materialindex: 0 Ziegel 1 Glas 2 Licht 3 Stein 4 Tür 5 Schiefer."""
    H = floors * fh
    sgn = facing
    fy = y + sgn * depth / 2                     # Fassadenebene
    bm_box(bm, (x, y, H / 2), (w, depth, H), 0)
    # Fenster je Geschoss
    for f in range(floors):
        zc = f * fh + fh * 0.55
        xs = [x + w * 0.22] if f == 0 else [x - w * 0.18, x + w * 0.22]
        for wx in xs:
            lit = R.random() < lit_p
            bm_box(bm, (wx, fy + sgn * 0.01, zc), (0.85, 0.06, 1.25), 2 if lit else 1)
            bm_box(bm, (wx, fy + sgn * 0.06, zc - 0.7), (1.05, 0.16, 0.1), 3)   # Sohlbank
            bm_box(bm, (wx, fy + sgn * 0.04, zc + 0.69), (1.0, 0.1, 0.16), 3)   # Sturz
            bm_box(bm, (wx, fy + sgn * 0.035, zc), (0.05, 0.05, 1.25), 4)        # Sprosse
            bm_box(bm, (wx, fy + sgn * 0.035, zc + 0.1), (0.85, 0.05, 0.05), 4)
    # Tür + Stufe
    dx = x - w * 0.22
    bm_box(bm, (dx, fy + sgn * 0.02, 1.05), (0.95, 0.08, 2.1), 4)
    bm_box(bm, (dx, fy + sgn * 0.05, 2.2), (1.15, 0.12, 0.2), 3)
    bm_box(bm, (dx, fy + sgn * 0.25, 0.08), (1.2, 0.5, 0.16), 3)
    if cellar:  # Kellerfenster mit Lichtschacht
        bm_box(bm, (x + w * 0.22, fy + sgn * 0.01, 0.15), (0.7, 0.05, 0.4), 2 if R.random() < 0.4 else 1)
    # Dach + Schornstein mit Töpfen
    bm_prism_roof(bm, (x, y, H), w, depth, 1.6, over=0.18, mi=5)
    if R.random() < 0.85:
        cx = x + w / 2 - 0.3
        bm_box(bm, (cx, y, H + 1.4), (0.75, 1.1, 2.0), 0)
        bm_box(bm, (cx, y, H + 2.45), (0.9, 1.25, 0.12), 3)
        for k in (-0.3, 0.3):
            bm_cyl(bm, (cx, y + k, H + 2.5), 0.12, 0.1, 0.45, 10, 3)
    # Regenrinne
    bm_box(bm, (x, fy + sgn * 0.2, H), (w, 0.14, 0.12), 4)
    return (x + w / 2 - 0.3, y, H + 2.95)   # Schornsteinmündung


def row(x0, length, street_half, side, floors=(2, 3), lit_p=0.25, seed=1, depth=7.0, gaps=(), mat='brick'):
    """Häuserzeile entlang +x. side=-1: Zeile auf -y-Seite (Fassade zeigt +y), side=+1 umgekehrt."""
    R.seed(seed)
    M = mats()
    bm = bmesh.new(); pots = []
    x = x0
    yc = side * (street_half + depth / 2)
    while x < x0 + length:
        w = 4.3 + R.random() * 0.7
        if not any(a <= x <= b for a, b in gaps):
            fl = R.choice(range(floors[0], floors[1] + 1))
            pots.append(terraced_house(bm, x + w / 2, yc, -side, w=w, floors=fl, lit_p=lit_p, depth=depth))
        x += w + 0.02
    ob = obj_from_bm(bm, f'Zeile_{seed}', [M[mat], M['glass'], M['lit'], M['stone'], M['door'], M['slate']])
    return ob, pots


def chimney_stack(x, y, h=38, r0=1.6, r1=0.95, mat=None):
    M = mats()
    bm = bmesh.new()
    bm_cyl(bm, (x, y, 0), r0 * 1.25, r0 * 1.25, h * 0.08, 8, 1)
    bm_cyl(bm, (x, y, h * 0.08), r0, r1, h * 0.92, 24, 0, caps=False)
    bm_cyl(bm, (x, y, h * 0.97), r1 * 1.25, r1 * 1.2, h * 0.04, 24, 1)
    for i in range(4):
        z = h * (0.3 + i * 0.16); rr = r0 + (r1 - r0) * (z / h)
        bm_cyl(bm, (x, y, z), rr * 1.03, rr * 1.03, 0.12, 24, 2)
    ob = obj_from_bm(bm, 'Schlot', [mat or M['brick2'], M['stone'], M['iron']])
    for p in ob.data.polygons: p.use_smooth = True
    return ob, (x, y, h)


def smoke_plume(top, length=40, radius=4, wind=(1, 0.3, 0.25), density=0.5, color=(0.07, 0.065, 0.06), name='Fahne', speed=0.35):
    """Rauch aus einer Öffnung. Große Fahnen (Schlote) -> gekrümmte, aufsteigende Rauchsäule (chimney_plume);
    kleine Dampf-/Leckstrahlen bleiben gestreckte Volumenkörper."""
    if length >= 20:
        w = Vector(wind); hor = Vector((w.x, w.y, 0))
        v = w.z / max(hor.length, 1e-3)
        if v > 2.0:     # fast senkrechte Säule (windstill / Kopf einer Esse)
            rise, reach = length * 0.95, length * 0.3
        else:
            rise, reach = length * (0.22 + 0.25 * min(v, 1.2)), length
        return chimney_plume(top, mouth=max(radius * 0.45, 0.5), rise=rise, reach=reach, spread=radius * 1.6,
                             heading=(hor.x, hor.y) if hor.length > 1e-3 else (1, 0), density=density, color=color, name=name, speed=speed)
    bpy.ops.mesh.primitive_uv_sphere_add(segments=16, ring_count=8, radius=1)
    ob = bpy.context.object; ob.name = name
    d = Vector(wind).normalized()
    ob.scale = (length / 2, radius, radius)
    ob.rotation_euler = d.to_track_quat('X', 'Z').to_euler()
    ob.location = Vector(top) + d * (length / 2 - radius * 0.3)
    ob.data.materials.append(mat_smoke(name + '_m', density=density, color=color, scale=1.6, speed=speed))
    return ob


def _nm(nt, op, a, b=None, c=None):
    """Mathe-Knoten: Eingänge dürfen Sockets oder Zahlen sein; gibt den Ausgang zurück."""
    n = nt.nodes.new('ShaderNodeMath'); n.operation = op
    for i, x in enumerate((a, b, c)):
        if x is None: continue
        if isinstance(x, (int, float)): n.inputs[i].default_value = x
        else: nt.links.new(x, n.inputs[i])
    return n.outputs[0]


def chimney_plume(top, mouth=1.0, rise=30.0, reach=150.0, spread=20.0, heading=(1, 0), density=0.6,
                  color=(0.07, 0.065, 0.06), name='Rauchsaeule', speed=0.35, slope=7.0):
    """Physikalisch plausible Schlotfahne als analytisches Volumen:
    Mittellinie z = rise*(1-exp(-x/B)) (steiler Auftrieb an der Mündung, dann vom Wind umgelegt),
    Radius wächst mit der Bogenlänge, Dichte verdünnt sich, Ballen (verwirbeltes 4D-Rauschen) treiben windabwärts.
    Lokales System: Ursprung = Mündung, +X = Windrichtung (waagrecht), +Z = oben."""
    hv = (_h(name) % 1009) / 1009.0                      # jede Fahne etwas anders: Auftrieb und Steilheit
    rise *= 0.6 + 0.9 * hv; slope *= 0.75 + 0.5 * ((hv * 7.31) % 1.0); density *= 0.6 + 0.8 * ((hv * 3.71) % 1.0)
    B = rise / slope
    Rend = mouth + spread
    # Hüllkörper: eng anliegende Röhre entlang der Mittellinie (statt Quader). EEVEE verrechnet überlappende
    # Volumenhüllen gegenseitig -> je enger die Hülle, desto weniger Fahnen löschen einander aus.
    bm = bmesh.new()
    nseg, nsid = 28, 12
    xs_ = [-mouth * 1.6 + (reach + Rend + mouth * 1.6) * (i / nseg) ** 1.4 for i in range(nseg + 1)]
    rings = []
    for x in xs_:
        xp = max(x, 0.0)
        ex_ = math.exp(-xp / B); zc_ = rise * (1 - ex_)
        tl_ = (xp + zc_) / (reach + rise)
        rr_ = (mouth + spread * tl_ ** 0.65) * 1.75 + 0.5
        ring = []
        for j in range(nsid):
            a = 2 * math.pi * j / nsid
            ring.append(bm.verts.new((x, rr_ * math.cos(a), zc_ + rr_ * math.sin(a))))
        rings.append(ring)
    for i in range(nseg):
        for j in range(nsid):
            bm.faces.new((rings[i][j], rings[i][(j + 1) % nsid], rings[i + 1][(j + 1) % nsid], rings[i + 1][j]))
    bm.faces.new(list(reversed(rings[0]))); bm.faces.new(rings[-1])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    me = bpy.data.meshes.new(name); bm.to_mesh(me); bm.free()
    ob = bpy.data.objects.new(name, me); bpy.context.scene.collection.objects.link(ob)
    ob.location = top
    ob.rotation_euler = (0, 0, math.atan2(heading[1], heading[0]) + (((hv * 13.7) % 1.0) - 0.5) * 0.35)   # Wind böig: ±10°
    m, nt, out = _mat(name + '_m'); N = nt.nodes; K = nt.links
    tc = N.new('ShaderNodeTexCoord'); sp = N.new('ShaderNodeSeparateXYZ'); K.new(tc.outputs['Object'], sp.inputs[0])
    X, Y, Z = sp.outputs[0], sp.outputs[1], sp.outputs[2]
    xs = _nm(nt, 'MAXIMUM', X, 0.0)
    ex = _nm(nt, 'EXPONENT', _nm(nt, 'DIVIDE', xs, -B))                          # exp(-x/B)
    zc = _nm(nt, 'MULTIPLY', _nm(nt, 'SUBTRACT', 1.0, ex), rise)                  # Mittellinie
    dz = _nm(nt, 'MULTIPLY', ex, slope)                                            # Steigung zc'
    nrm = _nm(nt, 'SQRT', _nm(nt, 'MULTIPLY_ADD', dz, dz, 1.0))
    arc = _nm(nt, 'ADD', xs, zc)                                                   # ~ Bogenlänge
    # Radius: r = mouth + spread * (arc/(reach+rise))^0.65
    tl = _nm(nt, 'DIVIDE', arc, reach + rise)
    r = _nm(nt, 'MULTIPLY_ADD', _nm(nt, 'POWER', tl, 0.65), spread, mouth)
    # senkrechter Abstand zur Mittellinie (normiert)
    dzp = _nm(nt, 'DIVIDE', _nm(nt, 'SUBTRACT', Z, zc), nrm)
    back = _nm(nt, 'MINIMUM', X, 0.0)
    d2 = _nm(nt, 'ADD', _nm(nt, 'ADD', _nm(nt, 'MULTIPLY', dzp, dzp), _nm(nt, 'MULTIPLY', Y, Y)), _nm(nt, 'MULTIPLY', back, back))
    d = _nm(nt, 'DIVIDE', _nm(nt, 'SQRT', d2), r)
    # Ballen: Rauschen in Koordinaten relativ zur Fahnenbreite, windabwärts verschoben
    adv = N.new('ShaderNodeVectorMath'); adv.operation = 'SUBTRACT'; K.new(tc.outputs['Object'], adv.inputs[0])
    fc = adv.inputs[1].driver_add('default_value', 0); fc.driver.expression = f'frame*{speed * 0.9:.4f}'
    fc = adv.inputs[1].driver_add('default_value', 2); fc.driver.expression = f'-frame*{speed * 0.25:.4f}'
    sc_ = N.new('ShaderNodeVectorMath'); sc_.operation = 'SCALE'; K.new(adv.outputs[0], sc_.inputs[0])
    K.new(_nm(nt, 'DIVIDE', 1.0, _nm(nt, 'MULTIPLY_ADD', r, 0.5, 1.0)), sc_.inputs['Scale'])
    nz = N.new('ShaderNodeTexNoise'); nz.noise_dimensions = '4D'; nz.inputs['Scale'].default_value = 1.5
    nz.inputs['Detail'].default_value = 7; nz.inputs['Roughness'].default_value = 0.58; nz.inputs['Distortion'].default_value = 0.6
    K.new(sc_.outputs[0], nz.inputs['Vector'])
    fw = nz.inputs['W'].driver_add('default_value'); fw.driver.expression = f'frame*{speed / 30.0:.5f}+{(_h(name) % 997) / 97.0:.3f}'
    n_ = nz.outputs['Fac']
    # Rand: 1 - d, durch das Rauschen ausgefranst -> weich ansteigende Dichte
    edge = _nm(nt, 'ADD', _nm(nt, 'SUBTRACT', 1.0, d), _nm(nt, 'MULTIPLY', _nm(nt, 'SUBTRACT', n_, 0.5), 1.7))
    core = _nm(nt, 'MINIMUM', _nm(nt, 'MAXIMUM', _nm(nt, 'MULTIPLY', edge, 2.6), 0.0), 1.0)
    core = _nm(nt, 'MULTIPLY', core, core)
    inner = _nm(nt, 'MAXIMUM', _nm(nt, 'MULTIPLY_ADD', n_, 2.2, -0.45), 0.08)      # Binnenstruktur: Ballen und Lücken
    es = _nm(nt, 'EXPONENT', _nm(nt, 'DIVIDE', arc, -max(rise * 0.3, mouth * 6)))      # Quellnähe: 1 an der Mündung
    inner = _nm(nt, 'MULTIPLY_ADD', _nm(nt, 'SUBTRACT', 1.0, inner), es, inner)        # frischer Rauch geschlossen, ...
    inner = _nm(nt, 'MULTIPLY', inner, _nm(nt, 'MULTIPLY_ADD', es, 1.6, 1.0))          # ... dicht und dunkel
    dil = _nm(nt, 'MULTIPLY_ADD', _nm(nt, 'DIVIDE', mouth, r), 0.75, 0.25)          # Verdünnung mit wachsender Breite
    fade = _nm(nt, 'SUBTRACT', 1.0, _nm(nt, 'SMOOTH_MIN', _nm(nt, 'DIVIDE', _nm(nt, 'MAXIMUM', _nm(nt, 'SUBTRACT', arc, (reach + rise) * 0.5), 0.0), (reach + rise) * 0.5), 1.0, 0.1))
    fade = _nm(nt, 'MAXIMUM', fade, 0.0)
    dens = _nm(nt, 'MULTIPLY', _nm(nt, 'MULTIPLY', core, inner), _nm(nt, 'MULTIPLY', dil, fade))
    mul2 = N.new('ShaderNodeMath'); mul2.name = 'DICHTE'; mul2.operation = 'MULTIPLY'
    mul2.inputs[1].default_value = density * 0.55
    K.new(dens, mul2.inputs[0])
    pv = N.new('ShaderNodeVolumePrincipled')
    # Ruß: dunkel an der Mündung, heller und grauer, wo er sich verdünnt (Licht streut im verdünnten Rauch)
    lift = _nm(nt, 'MINIMUM', _nm(nt, 'DIVIDE', arc, (reach + rise) * 0.6), 1.0)
    cm = N.new('ShaderNodeMix'); cm.data_type = 'RGBA'; K.new(lift, cm.inputs['Factor'])
    cm.inputs['A'].default_value = (*color, 1)
    cm.inputs['B'].default_value = (min(1, color[0] * 1.6 + 0.05), min(1, color[1] * 1.6 + 0.05), min(1, color[2] * 1.6 + 0.052), 1)
    K.new(cm.outputs['Result'], pv.inputs['Color'])
    pv.inputs['Anisotropy'].default_value = 0.3
    K.new(mul2.outputs[0], pv.inputs['Density'])
    K.new(pv.outputs[0], out.inputs['Volume'])
    ob.data.materials.append(m)
    ob.visible_shadow = True
    return ob


def gas_lamp(x, y, z0=0.0, h=3.4, light=180, color=(1.0, 0.62, 0.3)):
    M = mats()
    bm = bmesh.new()
    bm_cyl(bm, (x, y, z0), 0.09, 0.06, h, 10, 0)
    bm_box(bm, (x, y, z0 + h + 0.2), (0.32, 0.32, 0.42), 1)
    bm_cyl(bm, (x, y, z0 + h + 0.41), 0.26, 0.02, 0.25, 4, 0)
    bm_box(bm, (x, y, z0 + h - 0.1), (0.55, 0.06, 0.06), 0)
    ob = obj_from_bm(bm, 'Laterne', [M['iron'], M['lamp']])
    li = bpy.data.lights.new('LaternenLicht', 'POINT'); li.energy = light; li.color = color; li.shadow_soft_size = 0.15
    li.use_shadow = False
    lo = bpy.data.objects.new('LaternenLicht', li); lo.location = (x, y, z0 + h + 0.2); bpy.context.scene.collection.objects.link(lo)
    return ob


def figure(x, y, rot=0.0, scale=1.0, hat='cap', name='Figur', child=False, coat=(0.03, 0.028, 0.026)):
    """Grobe, aber stimmige Silhouette: Mantel, Schultern, Kopf, Mütze/Zylinder, Beine."""
    s = scale * (0.72 if child else 1.0)
    M = mats()
    cm = mat_simple(name + '_stoff', coat, rough=0.95, noise=0.4, noise_scale=30)
    bm = bmesh.new()
    bm_cyl(bm, (0.0, 0, 0.0), 0.075, 0.07, 0.85, 8, 0)   # Beine als ein Block (verdeckt vom Mantel)
    for lx in (-0.1, 0.1):
        bm_cyl(bm, (lx, 0, 0.0), 0.075, 0.07, 0.85, 8, 0)
        bm_box(bm, (lx, 0.06, 0.04), (0.11, 0.26, 0.08), 0)
    bm_cyl(bm, (0, 0, 0.62), 0.33, 0.21, 0.92, 14, 0)    # Mantel
    bm_cyl(bm, (0, 0, 1.5), 0.21, 0.16, 0.08, 14, 0)     # Schultern
    for sx in (-0.24, 0.24):
        bm_cyl(bm, (sx, 0, 0.98), 0.07, 0.085, 0.56, 8, 0)  # Arme
    sp = bmesh.ops.create_uvsphere(bm, u_segments=14, v_segments=10, radius=0.115)
    for v in sp['verts']: v.co += Vector((0, 0.01, 1.7))
    for f in {f for v in sp['verts'] for f in v.link_faces}: f.material_index = 1
    if hat == 'top':
        bm_cyl(bm, (0, 0, 1.78), 0.19, 0.19, 0.015, 16, 0); bm_cyl(bm, (0, 0, 1.79), 0.115, 0.125, 0.24, 16, 0)
    elif hat == 'cap':
        bm_cyl(bm, (0, 0.03, 1.77), 0.135, 0.11, 0.08, 14, 0)
    elif hat == 'shawl':
        bm_cyl(bm, (0, 0, 1.55), 0.2, 0.12, 0.3, 14, 0)
    for v in bm.verts: v.co *= s
    ob = obj_from_bm(bm, name, [cm, M['skin']])
    for p in ob.data.polygons: p.use_smooth = True
    ob.location = (x, y, 0); ob.rotation_euler = (0, 0, rot)
    return ob


def fog_box(center, size, density=0.02, color=(0.55, 0.57, 0.6), name='Nebelraum'):
    bpy.ops.mesh.primitive_cube_add(size=1, location=center)
    ob = bpy.context.object; ob.name = name; ob.scale = size
    ob.data.materials.append(mat_fog(name + '_m', density, color))
    return ob


def plane(size, loc, mat, name='Boden', scale_xy=None):
    bpy.ops.mesh.primitive_plane_add(size=size, location=loc)
    ob = bpy.context.object; ob.name = name
    if scale_xy: ob.scale = (scale_xy[0], scale_xy[1], 1)
    ob.data.materials.append(mat)
    return ob


# ---------------------------------------------------------------- Kamera
def camera(lens=24, name='Auge', clip=(0.05, 600)):
    cd = bpy.data.cameras.new(name); cd.lens = lens; cd.clip_start, cd.clip_end = clip
    cam = bpy.data.objects.new(name, cd); bpy.context.scene.collection.objects.link(cam)
    bpy.context.scene.camera = cam
    return cam


def look_at(cam, target, roll=0.0):
    d = Vector(target) - cam.location
    q = d.to_track_quat('-Z', 'Y')
    e = q.to_euler(); e.rotate_axis('Z', roll)
    return e


def key_path(cam, keys, bob=0.0, bob_freq=1.8, shake=0.0, fps=24):
    """keys: Liste (frame, pos, ziel[, roll]). Kopfwippen beim Gehen + Handkamera-Rauschen."""
    for k in keys:
        f, pos, tgt = k[0], k[1], k[2]; roll = k[3] if len(k) > 3 else 0.0
        cam.location = Vector(pos)
        cam.rotation_euler = look_at(cam, tgt, roll)
        cam.keyframe_insert('location', frame=f); cam.keyframe_insert('rotation_euler', frame=f)
    ad = cam.animation_data
    if ad and ad.action:
        fcs = _fcurves(ad.action)
        for fc in fcs:
            for kp in fc.keyframe_points:
                kp.interpolation = 'BEZIER'; kp.handle_left_type = kp.handle_right_type = 'AUTO_CLAMPED'
        if bob:
            for fc in fcs:
                if fc.data_path == 'location' and fc.array_index == 2:
                    m = fc.modifiers.new('FNGENERATOR'); m.function_type = 'SIN'
                    m.amplitude = bob; m.phase_multiplier = 2 * math.pi * bob_freq / fps; m.use_additive = True
        if shake:
            for fc in fcs:
                if fc.data_path == 'rotation_euler':
                    m = fc.modifiers.new('NOISE'); m.scale = 18; m.strength = shake; m.phase = R.random() * 50
                    m.blend_in = 0; m.blend_out = 0


def _fcurves(action):
    try:
        return list(action.fcurves)
    except AttributeError:
        out = []
        for layer in action.layers:
            for strip in layer.strips:
                for cb in strip.channelbags:
                    out.extend(cb.fcurves)
        return out


def render(path, f0, f1, step=1):
    sc = bpy.context.scene
    sc.frame_start, sc.frame_end, sc.frame_step = f0, f1, step
    sc.render.filepath = path
    bpy.ops.render.render(animation=True)


def still(path, frame):
    sc = bpy.context.scene; sc.frame_set(frame); sc.render.filepath = path
    bpy.ops.render.render(write_still=True)


# ================================================================ Erweiterungen v2
def drv(obj_or_id, path, expr, index=-1):
    fc = obj_or_id.driver_add(path, index) if index >= 0 else obj_or_id.driver_add(path)
    fcs = fc if isinstance(fc, list) else [fc]
    for f in fcs:
        f.driver.expression = expr
    return fcs


def mat_image(name, path, rough=0.6, emit=0.0, alpha=False, bump=0.0, tint=None):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    tx = N.new('ShaderNodeTexImage'); tx.image = bpy.data.images.load(path, check_existing=True)
    tx.interpolation = 'Cubic'
    bs = N.new('ShaderNodeBsdfPrincipled'); bs.inputs['Roughness'].default_value = rough
    col = tx.outputs['Color']
    if tint:
        mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.blend_type = 'MULTIPLY'; mx.inputs['Factor'].default_value = 1.0
        L.new(col, mx.inputs['A']); mx.inputs['B'].default_value = (*tint, 1); col = mx.outputs['Result']
    L.new(col, bs.inputs['Base Color'])
    if emit:
        L.new(col, bs.inputs['Emission Color']); bs.inputs['Emission Strength'].default_value = emit
    if alpha:
        L.new(tx.outputs['Alpha'], bs.inputs['Alpha'])
        try: m.surface_render_method = 'DITHERED'
        except Exception: pass
    if bump:
        bw = N.new('ShaderNodeRGBToBW'); L.new(tx.outputs['Color'], bw.inputs[0])
        b = N.new('ShaderNodeBump'); b.inputs['Strength'].default_value = bump; b.invert = True
        L.new(bw.outputs[0], b.inputs['Height']); L.new(b.outputs['Normal'], bs.inputs['Normal'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_plaster(name='Putz', c=(0.42, 0.38, 0.31), stain=0.8, scale=1.2):
    """Feuchter, fleckiger Kalkputz mit Wasserrändern unten."""
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    g, p = _pos(nt, 1.0)
    sep = N.new('ShaderNodeSeparateXYZ'); L.new(g.outputs['Position'], sep.inputs[0])
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = scale; nz.inputs['Detail'].default_value = 10; nz.inputs['Roughness'].default_value = 0.65
    L.new(p, nz.inputs['Vector'])
    ramp = N.new('ShaderNodeValToRGB'); L.new(nz.outputs['Fac'], ramp.inputs[0])
    ramp.color_ramp.elements[0].position = 0.35; ramp.color_ramp.elements[0].color = (c[0] * .35, c[1] * .33, c[2] * .3, 1)
    ramp.color_ramp.elements[1].position = 0.7; ramp.color_ramp.elements[1].color = (*c, 1)
    # Feuchte von unten
    zr = N.new('ShaderNodeMapRange'); zr.inputs['From Min'].default_value = 0.2; zr.inputs['From Max'].default_value = 1.4
    zr.inputs['To Min'].default_value = stain; zr.inputs['To Max'].default_value = 0.0
    L.new(sep.outputs['Z'], zr.inputs[0])
    mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.blend_type = 'MULTIPLY'
    L.new(zr.outputs[0], mx.inputs['Factor']); L.new(ramp.outputs[0], mx.inputs['A']); mx.inputs['B'].default_value = (0.25, 0.24, 0.2, 1)
    bs = N.new('ShaderNodeBsdfPrincipled'); L.new(mx.outputs['Result'], bs.inputs['Base Color'])
    rr = N.new('ShaderNodeMapRange'); rr.inputs['To Min'].default_value = 0.9; rr.inputs['To Max'].default_value = 0.35
    L.new(zr.outputs[0], rr.inputs[0]); L.new(rr.outputs[0], bs.inputs['Roughness'])
    nz2 = N.new('ShaderNodeTexNoise'); nz2.inputs['Scale'].default_value = 30; nz2.inputs['Detail'].default_value = 6; L.new(p, nz2.inputs['Vector'])
    b = N.new('ShaderNodeBump'); b.inputs['Strength'].default_value = 0.35; L.new(nz2.outputs['Fac'], b.inputs['Height']); L.new(b.outputs['Normal'], bs.inputs['Normal'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_planks(name='Dielen', c=(0.13, 0.08, 0.05), w=0.22, wet=0.0, axis='X'):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    g, p = _pos(nt, 1.0)
    br = N.new('ShaderNodeTexBrick'); br.inputs['Scale'].default_value = 1.0
    br.inputs['Brick Width'].default_value = 2.6; br.inputs['Row Height'].default_value = w; br.inputs['Mortar Size'].default_value = 0.006
    br.inputs['Color1'].default_value = (*c, 1); br.inputs['Color2'].default_value = (c[0] * .7, c[1] * .7, c[2] * .7, 1)
    br.inputs['Mortar'].default_value = (0.01, 0.008, 0.006, 1); br.offset = 0.37
    if axis == 'Y':
        sw = N.new('ShaderNodeSeparateXYZ'); L.new(g.outputs['Position'], sw.inputs[0]); cb = N.new('ShaderNodeCombineXYZ')
        L.new(sw.outputs['Y'], cb.inputs['X']); L.new(sw.outputs['X'], cb.inputs['Y']); L.new(cb.outputs[0], br.inputs['Vector'])
    else:
        L.new(p, br.inputs['Vector'])
    wv = N.new('ShaderNodeTexWave'); wv.inputs['Scale'].default_value = 3; wv.inputs['Distortion'].default_value = 8; wv.inputs['Detail'].default_value = 3
    L.new(p, wv.inputs['Vector'])
    mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.blend_type = 'MULTIPLY'; mx.inputs['Factor'].default_value = 0.5
    L.new(br.outputs['Color'], mx.inputs['A']); L.new(wv.outputs['Color'], mx.inputs['B'])
    bs = N.new('ShaderNodeBsdfPrincipled'); L.new(mx.outputs['Result'], bs.inputs['Base Color']); bs.inputs['Roughness'].default_value = 0.75 - wet * 0.6
    b = N.new('ShaderNodeBump'); b.inputs['Strength'].default_value = 0.5; L.new(br.outputs['Fac'], b.inputs['Height']); L.new(b.outputs['Normal'], bs.inputs['Normal'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_emit(name, color, strength):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    e = N.new('ShaderNodeEmission'); e.inputs['Color'].default_value = (*color, 1); e.inputs['Strength'].default_value = strength
    L.new(e.outputs[0], out.inputs['Surface'])
    return m


def mat_molten(name='Glut', scale=3.0, strength=18.0, speed=0.6):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    tc = N.new('ShaderNodeTexCoord')
    nz = N.new('ShaderNodeTexNoise'); nz.noise_dimensions = '4D'; nz.inputs['Scale'].default_value = scale; nz.inputs['Detail'].default_value = 8
    L.new(tc.outputs['Object'], nz.inputs['Vector'])
    drv(nz.inputs['W'], 'default_value', f'frame*{speed / 24:.5f}')
    ramp = N.new('ShaderNodeValToRGB'); L.new(nz.outputs['Fac'], ramp.inputs[0])
    e0, e1 = ramp.color_ramp.elements
    e0.position = 0.3; e0.color = (0.6, 0.06, 0.0, 1); e1.position = 0.75; e1.color = (1.0, 0.75, 0.35, 1)
    em = N.new('ShaderNodeEmission'); L.new(ramp.outputs[0], em.inputs['Color']); em.inputs['Strength'].default_value = strength
    L.new(em.outputs[0], out.inputs['Surface'])
    return m


def text_plane(path, w, loc, rot=(0, 0, 0), name='Tafel', rough=0.7, emit=0.0, h=None, alpha=False, bump=0.0, tint=None):
    img = bpy.data.images.load(path, check_existing=True)
    h = h or w * img.size[1] / max(1, img.size[0])
    bpy.ops.mesh.primitive_plane_add(size=1, location=loc)
    ob = bpy.context.object; ob.name = name
    ob.scale = (w, h, 1); ob.rotation_euler = rot
    ob.data.materials.append(mat_image(name + '_m', path, rough=rough, emit=emit, alpha=alpha, bump=bump, tint=tint))
    return ob


def link(ob):
    bpy.context.scene.collection.objects.link(ob); return ob


def _soft(ob, w=0.025):
    b = ob.modifiers.new('bev', 'BEVEL'); b.width = w; b.segments = 2; b.limit_method = 'ANGLE'
    for p in ob.data.polygons: p.use_smooth = True
    try:
        ob.data.set_sharp_from_angle(angle=math.radians(40))
    except Exception:
        pass


def walker(p0, p1, f0, f1, hat='cap', child=False, coat=(0.03, 0.028, 0.026), name='Geher', scale=1.0, phase=0.0, female=False, amp=1.0):
    """Gehende Figur: Körper + schwingende Beine/Arme (Treiber), Bewegung linear p0->p1 zwischen f0 und f1."""
    s = scale * (0.7 if child else 1.0)
    M = mats()
    cm = mat_simple(name + '_stoff', coat, rough=0.95, noise=0.45, noise_scale=30)
    hip = 0.92 * s
    bm = bmesh.new()
    if female:
        bm_cyl(bm, (0, 0, -hip + 0.06 * s), 0.34 * s, 0.17 * s, 1.0 * s, 16, 0)   # Rock bis Knöchel
    else:
        bm_cyl(bm, (0, 0, -0.38 * s), 0.3 * s, 0.2 * s, 0.98 * s, 16, 0)          # Mantel
    bm_cyl(bm, (0, 0, 0.55 * s), 0.21 * s, 0.15 * s, 0.1 * s, 14, 0)
    sp = bmesh.ops.create_uvsphere(bm, u_segments=14, v_segments=10, radius=0.112 * s)
    for v in sp['verts']: v.co += Vector((0, 0.01 * s, 0.77 * s))
    for f in {f for v in sp['verts'] for f in v.link_faces}: f.material_index = 1
    if hat == 'top':
        bm_cyl(bm, (0, 0, 0.85 * s), 0.19 * s, 0.19 * s, 0.015 * s, 16, 0); bm_cyl(bm, (0, 0, 0.86 * s), 0.115 * s, 0.125 * s, 0.24 * s, 16, 0)
    elif hat == 'cap':
        bm_cyl(bm, (0, 0.03 * s, 0.84 * s), 0.13 * s, 0.11 * s, 0.08 * s, 14, 0)
        bm_box(bm, (0, 0.13 * s, 0.85 * s), (0.2 * s, 0.1 * s, 0.015 * s), 0)
    elif hat == 'shawl':
        bm_cyl(bm, (0, 0, 0.6 * s), 0.22 * s, 0.1 * s, 0.33 * s, 14, 0)
    body = obj_from_bm(bm, name, [cm, M['skin']])
    for p in body.data.polygons: p.use_smooth = True
    _soft(body)
    d = Vector(p1[:2]) - Vector(p0[:2]); d = Vector((d.x, d.y, 0))
    yaw = math.atan2(d.y, d.x) - math.pi / 2
    body.rotation_euler = (0, 0, yaw)
    dist = d.length
    cyc = 2 * math.pi * 0.95 / 24      # Schrittfrequenz
    z0 = p0[2] if len(p0) > 2 else 0.0
    for f, p in ((f0, p0), (f1, p1)):
        body.location = (p[0], p[1], z0 + hip); body.keyframe_insert('location', frame=f)
    for fc in _fcurves(body.animation_data.action):
        for kp in fc.keyframe_points: kp.interpolation = 'LINEAR'
        fc.extrapolation = 'LINEAR'
    drv(body, 'location', f'{z0 + hip:.3f}+abs(sin(frame*{cyc:.4f}+{phase:.2f}))*{0.035 * amp:.4f}', 2)
    parts = []
    for side, ph in ((-1, 0.0), (1, math.pi)):
        bm = bmesh.new()
        bm_cyl(bm, (0, 0, -hip + 0.02), 0.07 * s, 0.085 * s, hip - 0.04, 8, 0)
        bm_box(bm, (0, 0.06 * s, -hip + 0.04), (0.11 * s, 0.27 * s, 0.08 * s), 0)
        leg = obj_from_bm(bm, f'{name}_bein{side}', [cm]); _soft(leg); leg.parent = body; leg.location = (side * 0.1 * s, 0, 0)
        drv(leg, 'rotation_euler', f'sin(frame*{cyc:.4f}+{phase + ph:.2f})*{0.42 * amp:.3f}', 0)
        bm = bmesh.new()
        bm_cyl(bm, (0, 0, -0.56 * s), 0.065 * s, 0.08 * s, 0.56 * s, 8, 0)
        arm = obj_from_bm(bm, f'{name}_arm{side}', [cm]); _soft(arm); arm.parent = body; arm.location = (side * 0.25 * s, 0, 0.52 * s)
        drv(arm, 'rotation_euler', f'-sin(frame*{cyc:.4f}+{phase + ph:.2f})*{0.3 * amp:.3f}', 0)
        parts += [leg, arm]
    return body


def rain(center, size, count=3000, speed=9.0, length=0.45, strength=0.6, name='Regen', seed=3, keep_out=None):
    """Regenschnüre: dünne Quads, Objekt fällt periodisch (Treiber mit Modulo).
    keep_out: (x0, x1, y0, y1) in Weltkoordinaten ohne Tropfen (Kameraweg: sonst steht ein Strich riesig im Bild)."""
    rr = random.Random(seed)
    bm = bmesh.new()
    H = size[2]
    for i in range(count):
        x = rr.uniform(-size[0] / 2, size[0] / 2); y = rr.uniform(-size[1] / 2, size[1] / 2); z = rr.uniform(0, 2 * H)
        if keep_out and keep_out[0] <= x + center[0] <= keep_out[1] and keep_out[2] <= y + center[1] <= keep_out[3]: continue
        vs = [bm.verts.new((x - 0.0016, y, z)), bm.verts.new((x + 0.0016, y, z)), bm.verts.new((x + 0.0016, y + 0.03, z + length)), bm.verts.new((x - 0.0016, y + 0.03, z + length))]
        bm.faces.new(vs)
    m = mat_simple(name + '_m', (0.3, 0.32, 0.34), rough=0.35, emit=(0.55, 0.58, 0.62), emit_str=strength * 0.6)
    ob = obj_from_bm(bm, name, [m])
    ob.location = (center[0], center[1], center[2])
    drv(ob, 'location', f'{center[2] - H:.3f}-((frame*{speed / 24:.4f}) % {H:.3f})', 2)
    return ob


def motes(center, size, count=1200, r=0.006, strength=2.5, color=(1.0, 0.85, 0.65), name='Staub', seed=4, drift=0.05):
    rr = random.Random(seed)
    bm = bmesh.new()
    for i in range(count):
        c = Vector((rr.uniform(-1, 1) * size[0] / 2, rr.uniform(-1, 1) * size[1] / 2, rr.uniform(-1, 1) * size[2] / 2))
        sp = bmesh.ops.create_icosphere(bm, subdivisions=1, radius=r * rr.uniform(0.5, 1.4))
        for v in sp['verts']: v.co += c
    ob = obj_from_bm(bm, name, [mat_emit(name + '_m', color, strength)])
    ob.location = center
    for i, ax in enumerate('xyz'):
        drv(ob, 'location', f'{center[i]:.3f}+sin(frame*{0.011 + i * 0.004:.4f}+{i})*{drift * (1 + i):.3f}', i)
    return ob


def sparks(loc, rate=400, f0=1, f1=200, life=28, vel=(0, 0, 4), rand=3.0, size=0.02, name='Funken', strength=40, gravity=1.0, normal_dir=None, color=(1.0, 0.55, 0.15), thick=1.0):
    """Funkenflug als Partikelsystem (Instanz: kleiner leuchtender Strich)."""
    bm = bmesh.new()
    bm_cyl(bm, (0, 0, -0.06), 0.008 * thick, 0.004 * thick, 0.12, 6, 0)
    spark = obj_from_bm(bm, name + '_inst', [mat_emit(name + '_e', color, strength)])
    spark.location = (0, 0, -500)
    bpy.ops.mesh.primitive_ico_sphere_add(radius=0.15, location=loc, subdivisions=1)
    em = bpy.context.object; em.name = name
    mod = em.modifiers.new('ps', 'PARTICLE_SYSTEM'); ps = mod.particle_system.settings
    ps.count = int(rate * (f1 - f0) / 24); ps.frame_start = f0; ps.frame_end = f1; ps.lifetime = life; ps.lifetime_random = 0.6
    ps.emit_from = 'VOLUME'; ps.normal_factor = 0.0
    ps.object_align_factor = vel; ps.factor_random = rand
    ps.render_type = 'OBJECT'; ps.instance_object = spark; ps.particle_size = 1.0; ps.size_random = 0.6
    ps.use_rotations = True; ps.rotation_mode = 'VEL'; ps.use_dynamic_rotation = True
    ps.effector_weights.gravity = gravity
    em.show_instancer_for_render = False
    return em


def shaft_pulley(bm, x, y, z, r, w, mi=0, axis='x', spokes=6):
    if axis == 'x':
        v = bm_cyl(bm, (0, 0, -w / 2), r, r, w, 28, mi)
        for vv in v: vv.co = Vector((vv.co.z, vv.co.y, vv.co.x)) + Vector((x, y, z))
    return v


def room(c, size, wall, floor, ceil=None, open_sides=(), name='Raum'):
    """Innenraum aus Einzelflächen (Normalen nach innen)."""
    x, y, z = c; sx, sy, sz = size
    obs = []
    def quad(pts, m, nm):
        bm = bmesh.new(); vs = [bm.verts.new(p) for p in pts]; bm.faces.new(vs)
        ob = obj_from_bm(bm, nm, [m]); obs.append(ob)
    x0, x1, y0, y1, z0, z1 = x - sx / 2, x + sx / 2, y - sy / 2, y + sy / 2, z, z + sz
    quad([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], floor, name + '_boden')
    if ceil is not None and 'top' not in open_sides:
        quad([(x0, y0, z1), (x0, y1, z1), (x1, y1, z1), (x1, y0, z1)], ceil, name + '_decke')
    if '-y' not in open_sides: quad([(x0, y0, z0), (x0, y0, z1), (x1, y0, z1), (x1, y0, z0)], wall, name + '_w1')
    if '+y' not in open_sides: quad([(x1, y1, z0), (x1, y1, z1), (x0, y1, z1), (x0, y1, z0)], wall, name + '_w2')
    if '-x' not in open_sides: quad([(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)], wall, name + '_w3')
    if '+x' not in open_sides: quad([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)], wall, name + '_w4')
    return obs


def spot(loc, target, energy=800, angle=40, color=(1, 0.9, 0.8), blend=0.6, shadow=True, size=0.2, name='Spot'):
    li = bpy.data.lights.new(name, 'SPOT'); li.energy = energy; li.color = color; li.spot_size = math.radians(angle); li.spot_blend = blend
    li.shadow_soft_size = size; li.use_shadow = shadow
    ob = bpy.data.objects.new(name, li); ob.location = loc; link(ob)
    ob.rotation_euler = (Vector(target) - Vector(loc)).to_track_quat('-Z', 'Y').to_euler()
    return ob


def point(loc, energy=100, color=(1, 0.6, 0.3), size=0.1, shadow=False, name='Punkt'):
    li = bpy.data.lights.new(name, 'POINT'); li.energy = energy; li.color = color; li.shadow_soft_size = size; li.use_shadow = shadow
    ob = bpy.data.objects.new(name, li); ob.location = loc; link(ob)
    return ob


def area(loc, target, energy=200, size=2.0, color=(1, 1, 1), shadow=True, name='Flaeche'):
    li = bpy.data.lights.new(name, 'AREA'); li.energy = energy; li.size = size; li.color = color; li.use_shadow = shadow
    ob = bpy.data.objects.new(name, li); ob.location = loc; link(ob)
    ob.rotation_euler = (Vector(target) - Vector(loc)).to_track_quat('-Z', 'Y').to_euler()
    return ob


def flicker(light_ob, base, amp=0.25, speed=0.9, seed=0):
    drv(light_ob.data, 'energy', f'{base}*(1+{amp}*sin(frame*{speed:.3f}+{seed})*sin(frame*{speed * 2.71:.3f}+{seed * 3}))')


def sun(rot_deg=(60, 0, -40), energy=3.0, color=(1, 0.9, 0.8), angle=2.0, name='Sonne'):
    li = bpy.data.lights.new(name, 'SUN'); li.energy = energy; li.color = color; li.angle = math.radians(angle)
    ob = bpy.data.objects.new(name, li); ob.rotation_euler = tuple(math.radians(a) for a in rot_deg); link(ob)
    return ob


# ---------------------------------------------------------------- Kamera v2
def cam_path(cam, keys, bob=0.0, bob_freq=1.9, shake=0.0, sway=0.0, interp='BEZIER'):
    """keys: (frame, pos, target[, roll_deg]). Rotation per Keyframe aus Blickziel; Kopfwippen + Hand-/Atembewegung."""
    prev = None
    for k in keys:
        f, pos, tgt = k[0], Vector(k[1]), Vector(k[2]); roll = math.radians(k[3]) if len(k) > 3 else 0.0
        cam.location = pos
        q = (tgt - pos).to_track_quat('-Z', 'Y')
        e = q.to_euler('XYZ', prev) if prev is not None else q.to_euler('XYZ')
        if roll:
            from mathutils import Matrix
            m = e.to_matrix() @ Matrix.Rotation(roll, 3, 'Z'); e = m.to_euler('XYZ', prev or e)
        cam.rotation_euler = e; prev = e.copy()
        cam.keyframe_insert('location', frame=f); cam.keyframe_insert('rotation_euler', frame=f)
    fcs = _fcurves(cam.animation_data.action)
    for fc in fcs:
        for kp in fc.keyframe_points:
            kp.interpolation = interp
            if interp == 'BEZIER': kp.handle_left_type = kp.handle_right_type = 'AUTO_CLAMPED'
    for fc in fcs:
        if bob and fc.data_path == 'location' and fc.array_index == 2:
            m = fc.modifiers.new('FNGENERATOR'); m.function_type = 'SIN'; m.amplitude = bob
            m.phase_multiplier = 2 * math.pi * bob_freq / 24; m.use_additive = True
        if fc.data_path == 'rotation_euler' and (shake or sway):
            if shake:
                m = fc.modifiers.new('NOISE'); m.scale = 14; m.strength = shake; m.phase = 13 * fc.array_index + 3
            if sway:
                m = fc.modifiers.new('FNGENERATOR'); m.function_type = 'SIN'; m.amplitude = sway * (1.0 if fc.array_index != 1 else 0.4)
                m.phase_multiplier = 2 * math.pi / (96 / (1 + fc.array_index % 2)); m.phase_offset = fc.array_index; m.use_additive = True
    return cam


def frames(sc, f0, f1):
    sc.frame_start, sc.frame_end = f0, f1


def render_clip(name, f0, f1, outdir=None, step=1):
    outdir = outdir or _os.environ.get('RENDER_DIR', '/home/user/render')
    sc = bpy.context.scene
    d = _os.path.join(outdir, name); _os.makedirs(d, exist_ok=True)
    # vorhandene Frames überspringen (Wiederaufnahme)
    for f in range(f0, f1 + 1, step):
        fp = _os.path.join(d, f'{f:04d}.png')
        if _os.path.exists(fp) and _os.path.getsize(fp) > 0: continue
        sc.frame_set(f); sc.render.filepath = fp
        bpy.ops.render.render(write_still=True)


def sleeper(x, y, rot=0.0, length=1.7, name='Schlaefer', seed=0, blanket=(0.12, 0.1, 0.08), child=False, z=0.0, sitting=False):
    rr = random.Random(seed)
    k = 0.7 if child else 1.0
    m = mat_simple(name + '_decke', blanket, rough=0.95, noise=0.6, noise_scale=12)
    bm = bmesh.new()
    if sitting:
        bm_cyl(bm, (0, 0, 0), 0.32 * k, 0.2 * k, 0.75 * k, 12, 0)
        sp = bmesh.ops.create_uvsphere(bm, u_segments=12, v_segments=8, radius=0.11 * k)
        for v in sp['verts']: v.co += Vector((0.0, 0.08 * k, 0.83 * k))
        for f in {f for v in sp['verts'] for f in v.link_faces}: f.material_index = 1
        bm_box(bm, (0, 0.3 * k, 0.12 * k), (0.5 * k, 0.6 * k, 0.24 * k), 0)
    else:
        r = bmesh.ops.create_cube(bm, size=1.0)
        bmesh.ops.subdivide_edges(bm, edges=bm.edges[:], cuts=4, use_grid_fill=True)
        for v in bm.verts:
            v.co = Vector((v.co.x * length * k, v.co.y * 0.55 * k, (v.co.z + 0.5) * 0.28 * k))
            v.co.z += rr.uniform(-0.03, 0.04) + 0.06 * math.cos(v.co.x * 3.1 / k)
            v.co.y += rr.uniform(-0.03, 0.03)
            if v.co.z > 0.05: v.co.z *= 1.0 - 0.25 * (abs(v.co.y) / (0.3 * k))
        sp = bmesh.ops.create_uvsphere(bm, u_segments=12, v_segments=8, radius=0.11 * k)
        for v in sp['verts']: v.co += Vector((length * k / 2 + 0.05, 0, 0.12 * k))
        for f in {f for v in sp['verts'] for f in v.link_faces}: f.material_index = 1
    ob = obj_from_bm(bm, name, [m, mats()['skin']])
    for p in ob.data.polygons: p.use_smooth = True
    sub = ob.modifiers.new('sub', 'SUBSURF'); sub.levels = 1; sub.render_levels = 1
    ob.location = (x, y, z); ob.rotation_euler = (0, 0, rot)
    # Atmen
    drv(ob, 'scale', f'1+0.025*sin(frame*0.16+{seed})', 2)
    return ob


def straw(x, y, w=2.0, d=1.0, name='Stroh', seed=0):
    rr = random.Random(seed)
    m = mat_simple(name + '_m', (0.32, 0.24, 0.1), rough=0.9, noise=0.8, noise_scale=60)
    bm = bmesh.new()
    for i in range(int(w * d * 90)):
        c = (rr.uniform(-w / 2, w / 2), rr.uniform(-d / 2, d / 2), rr.uniform(0.0, 0.1))
        bm_box(bm, c, (0.25, 0.006, 0.006), 0, rot_z=rr.uniform(0, math.pi))
    bm_box(bm, (0, 0, 0.03), (w, d, 0.06), 0)
    ob = obj_from_bm(bm, name, [m]); ob.location = (x, y, 0)
    return ob


def want(clip):
    """Wird dieser Clip in diesem Aufruf gebraucht? Szenendateien mit mehreren Schauplätzen bauen nur den nötigen
    (spart Speicher/Zeit; Blender stürzt bei sehr vielen Objekten sonst beim Rendern ab)."""
    import sys
    a = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
    if not a or a[0] == 'all': return True
    if a[0] == 'stills': names = a[1::2]
    elif a[0] in ('still', 'pick'): names = a[1:2]
    elif a[0] == 'trans': names = a[1:] or [clip]
    else: names = a
    return clip in names


def drop_volumes_at_cameras(CLIPS, cams, keep=(), step=2, margin=3.0):
    """EEVEE (FAST-Schnitt) rechnet Volumenkörper über Ein-/Austrittsflächen: steht die Kamera in einem Hüllkörper,
    verschwinden dahinter liegende Volumen. -> Volumenkörper, in denen eine Kamera irgendwann steht, ausblenden."""
    sc = bpy.context.scene
    vols = []
    for o in bpy.data.objects:
        if o.type != 'MESH' or o.hide_render or any(k in o.name for k in keep): continue
        m = o.data.materials[0] if o.data.materials else None
        if m and m.node_tree and any(n.bl_idname == 'ShaderNodeOutputMaterial' and n.inputs['Volume'].is_linked for n in m.node_tree.nodes):
            bb = [o.matrix_world @ Vector(v) for v in o.bound_box]
            vols.append((o, o.matrix_world.inverted(), [Vector(v) for v in o.bound_box], o.matrix_world.to_scale()))
    pts = []
    f0 = sc.frame_current
    for cn, (a, b, c) in CLIPS.items():
        if cn not in cams: continue
        for f in range(a, c + 1, step):
            sc.frame_set(f); pts.append(cams[cn].matrix_world.translation.copy())
    sc.frame_set(f0)
    dropped = []
    for o, inv, bb, scl in vols:
        lo = [min(v[i] for v in bb) - margin / max(abs(scl[i]), 1e-6) for i in range(3)]
        hi = [max(v[i] for v in bb) + margin / max(abs(scl[i]), 1e-6) for i in range(3)]
        for p in pts:
            q = inv @ p
            if all(lo[i] <= q[i] <= hi[i] for i in range(3)):
                o.hide_render = True; o.hide_viewport = True; dropped.append(o.name); break
    print('drop_volumes_at_cameras:', len(dropped), dropped[:12])
    return dropped


def run_clips(CLIPS, cams):
    """CLIPS: name -> (move_start, move_end, rest_end). Aufruf: script.py -- name [name ...] | all | still name frame"""
    import sys
    args = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
    sc = bpy.context.scene
    bake_modifiers()
    if args and args[0] == 'stills':   # stills c08 1 c09 300 ...
        for i in range(1, len(args) - 1, 2):
            name, f = args[i], int(args[i + 1]); sc.camera = cams[name]
            still(f'/tmp/claude-0/s/880449286303/scratchpad/{name}_{f}.png', f)
        return
    if args and args[0] == 'trans':   # v4: Übergangsframes (Kamera zeitgerafft, Welt in Echtzeit) für die genannten Clips
        for n in (args[1:] or list(CLIPS)):
            a, b, c = CLIPS[n]
            render_transition(n, a, b, cams[n])
        return
    if args and args[0] == 'pick':     # Debug: pick clip frame u v [u v ...] (u, v in 0..1 von oben links) -> Objektname
        from bpy_extras.view3d_utils import region_2d_to_vector_3d  # noqa: F401  (nur Verfügbarkeit)
        name, f = args[1], int(args[2]); sc.camera = cams[name]; sc.frame_set(f)
        cam = sc.camera; dg = bpy.context.evaluated_depsgraph_get()
        fr = [cam.matrix_world @ v for v in cam.data.view_frame(scene=sc)]   # tr, br, bl, tl
        o = cam.matrix_world.translation
        for i in range(3, len(args) - 1, 2):
            u, v = float(args[i]), float(args[i + 1])
            top = fr[3].lerp(fr[0], u); bot = fr[2].lerp(fr[1], u); p = top.lerp(bot, v)
            hit, loc, nor, idx, ob, mw = sc.ray_cast(dg, o, (p - o).normalized())
            print('PICK', u, v, ob.name if ob else None, tuple(round(c, 2) for c in loc) if hit else None)
        return
    if args and args[0] == 'still':
        name, f = args[1], int(args[2]); sc.camera = cams[name]
        out = args[3] if len(args) > 3 else f'/tmp/claude-0/s/880449286303/scratchpad/{name}_{f}.png'
        still(out, f); return
    names = list(CLIPS) if (not args or args[0] == 'all') else args
    for n in names:
        a, b, c = CLIPS[n]; sc.camera = cams[n]
        render_clip(n, a, b)
        render_clip(n, b + 1, c, step=2)


def mat_facade(name='Fassade', wall=(0.3, 0.12, 0.07), win_w=2.4, floor_h=3.4, lit=(1.0, 0.55, 0.2), lit_str=4.0, soot=0.7, glass=(0.02, 0.02, 0.025), bias=0.55):
    """Fassade mit prozeduralen Fensterreihen (zufällig beleuchtet) – für Fernsicht."""
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    vec, z = _wallcoord(nt, 1.0)
    br = N.new('ShaderNodeTexBrick'); br.offset = 0.0; br.squash = 1.0
    br.inputs['Scale'].default_value = 1.0
    br.inputs['Brick Width'].default_value = win_w; br.inputs['Row Height'].default_value = floor_h
    br.inputs['Mortar Size'].default_value = floor_h * 0.3; br.inputs['Mortar Smooth'].default_value = 0.0
    br.inputs['Bias'].default_value = bias
    br.inputs['Color1'].default_value = (*glass, 1); br.inputs['Color2'].default_value = (*lit, 1)
    br.inputs['Mortar'].default_value = (0, 0, 0, 1)
    L.new(vec, br.inputs['Vector'])
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 0.4; nz.inputs['Detail'].default_value = 6; L.new(vec, nz.inputs['Vector'])
    zr = N.new('ShaderNodeMapRange'); zr.inputs['From Min'].default_value = 0; zr.inputs['From Max'].default_value = 25; L.new(z, zr.inputs[0])
    wc = N.new('ShaderNodeMix'); wc.data_type = 'RGBA'; wc.blend_type = 'MULTIPLY'; wc.inputs['A'].default_value = (*wall, 1)
    L.new(nz.outputs['Color'], wc.inputs['B']); wc.inputs['Factor'].default_value = soot
    base = N.new('ShaderNodeMix'); base.data_type = 'RGBA'
    L.new(br.outputs['Fac'], base.inputs['Factor']); L.new(br.outputs['Color'], base.inputs['A']); L.new(wc.outputs['Result'], base.inputs['B'])
    # Emission nur dort, wo Fenster hell sind
    sepc = N.new('ShaderNodeSeparateColor'); L.new(br.outputs['Color'], sepc.inputs[0])
    inv = N.new('ShaderNodeMath'); inv.operation = 'SUBTRACT'; inv.inputs[0].default_value = 1.0; L.new(br.outputs['Fac'], inv.inputs[1])
    em = N.new('ShaderNodeMath'); em.operation = 'MULTIPLY'; L.new(sepc.outputs[0], em.inputs[0]); L.new(inv.outputs[0], em.inputs[1])
    ems = N.new('ShaderNodeMath'); ems.operation = 'MULTIPLY'; ems.inputs[1].default_value = lit_str; L.new(em.outputs[0], ems.inputs[0])
    bs = N.new('ShaderNodeBsdfPrincipled'); L.new(base.outputs['Result'], bs.inputs['Base Color']); bs.inputs['Roughness'].default_value = 0.8
    bs.inputs['Emission Color'].default_value = (*lit, 1); L.new(ems.outputs[0], bs.inputs['Emission Strength'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def mat_foliage(name='Laub', c=(0.06, 0.12, 0.04), scale=3.0):
    m, nt, out = _mat(name); N, L = nt.nodes, nt.links
    _, p = _pos(nt, 1.0)
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = scale; nz.inputs['Detail'].default_value = 8; L.new(p, nz.inputs['Vector'])
    ramp = N.new('ShaderNodeValToRGB'); L.new(nz.outputs['Fac'], ramp.inputs[0])
    ramp.color_ramp.elements[0].color = (c[0] * .4, c[1] * .4, c[2] * .4, 1); ramp.color_ramp.elements[1].color = (c[0] * 1.6, c[1] * 1.5, c[2] * 1.3, 1)
    bs = N.new('ShaderNodeBsdfPrincipled'); L.new(ramp.outputs[0], bs.inputs['Base Color']); bs.inputs['Roughness'].default_value = 0.85
    b = N.new('ShaderNodeBump'); b.inputs['Strength'].default_value = 0.8; L.new(nz.outputs['Fac'], b.inputs['Height']); L.new(b.outputs['Normal'], bs.inputs['Normal'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m


def instance(src, loc, rot_z=0.0, scale=1.0, name=None):
    ob = bpy.data.objects.new(name or src.name + '_i', src.data)
    ob.location = loc; ob.rotation_euler = (0, 0, rot_z); ob.scale = (scale, scale, scale)
    link(ob); return ob


# ================================================================ v4: detaillierte Modelle (überschreiben die einfachen Varianten)
from people import walker, sleeper  # noqa: E402,F811
from arch import terraced_house, row, gas_lamp, chimney_stack  # noqa: E402,F811



def trans_len(a, b):
    """Dauer des Übergangs in Frames aus der Länge der Kamerafahrt (1,6 – 2,6 s)."""
    sec = max(1.6, min(2.6, (b - a) / 24.0 / 2.4))
    return int(round(sec * 24))


def _ease_out(u, p=2.0):
    return 1 - (1 - u) ** p


def render_transition(name, a, b, cam, outdir=None):
    """Rendert die Kamerafahrt a..b zeitgerafft in N Frames (sanft auslaufend); Szene läuft in Echtzeit (b-N+1..b).
    Kopfwippen/Wackeln werden für die Fahrt abgeschaltet (sonst durch die Raffung hektisch) und zum Ende hin
    weich wieder eingeblendet -> letzter Frame = exakt die Standbild-Pose. Bewegungsunschärfe aus der echten Kamerabewegung."""
    from mathutils import Quaternion
    outdir = outdir or _os.environ.get('TRANS_DIR', '/home/user/render/v4t')
    sc = bpy.context.scene
    sc.camera = cam
    N = trans_len(a, b)
    f0 = b - N + 1
    fcs = _fcurves(cam.animation_data.action) if cam.animation_data and cam.animation_data.action else []
    sc.frame_set(b)
    full_b = cam.matrix_world.copy()
    for fc in fcs:
        for m in fc.modifiers: m.mute = True
    sc.frame_set(b)
    smooth_b = cam.matrix_world.copy()
    lb_f, qb_f, _ = full_b.decompose(); lb_s, qb_s, _ = smooth_b.decompose()
    dq = qb_f @ qb_s.inverted(); dl = lb_f - lb_s
    mats_, lens_ = [], []
    for i in range(N):
        u = i / (N - 1)
        t = a + (b - a) * _ease_out(u)
        fi = int(math.floor(t)); fr = t - fi
        sc.frame_set(fi, subframe=fr)
        loc, q, _s = cam.matrix_world.decompose()
        w = u * u * (3 - 2 * u)                       # Wackel-Offset der Endpose weich einblenden
        q = Quaternion((1, 0, 0, 0)).slerp(dq, w) @ q
        mats_.append((loc + dl * w, q)); lens_.append(cam.data.lens)
    cam.animation_data_clear()
    if cam.data.animation_data: cam.data.animation_data_clear()
    cam.rotation_mode = 'QUATERNION'
    prev = None
    for i in range(N):
        loc, q = mats_[i]
        q = q.copy()
        if prev is not None: q.make_compatible(prev)
        prev = q
        cam.location = loc; cam.rotation_quaternion = q; cam.data.lens = lens_[i]
        cam.keyframe_insert('location', frame=f0 + i); cam.keyframe_insert('rotation_quaternion', frame=f0 + i)
        cam.data.keyframe_insert('lens', frame=f0 + i)
    for fc in _fcurves(cam.animation_data.action):
        for kp in fc.keyframe_points: kp.interpolation = 'LINEAR'
    try:
        sc.render.use_motion_blur = _os.environ.get('MB', '1') == '1'; sc.render.motion_blur_shutter = 0.5
        sc.eevee.motion_blur_steps = 1
    except Exception as ex:
        print('mblur', ex)
    d = _os.path.join(outdir, name); _os.makedirs(d, exist_ok=True)
    import json
    step = max(1, int(_os.environ.get('TR_STEP', '1')))     # >1: nur jedes n-te Bild rendern, trans4 blendet dazwischen
    todo = sorted(set(range(0, N, step)) | {N - 1})
    xf = _os.path.join(d, 'extra.json')                  # zusätzliche Zwischenbilder dort, wo die Fahrt große Sprünge macht
    if _os.path.exists(xf): todo = sorted(set(todo) | {i for i in json.load(open(xf)) if 0 <= i < N})
    json.dump({'N': N, 'f0': f0, 'a': a, 'b': b, 'frames': todo}, open(_os.path.join(d, 'info.json'), 'w'))
    tb = _os.environ.get('TR_BLEND')                       # fertig aufgebaute Fahrt-Szene sichern (Neustarts laden nur noch)
    if tb and not _os.path.exists(tb):
        bpy.ops.wm.save_as_mainfile(filepath=tb, copy=True, relative_remap=False, compress=False)
    for i in todo:
        fp = _os.path.join(d, f'{i:04d}.png')
        if _os.path.exists(fp) and _os.path.getsize(fp) > 0: continue
        sc.frame_set(f0 + i); sc.render.filepath = fp
        bpy.ops.render.render(write_still=True)



BAKE_TYPES = {'SUBSURF', 'SOLIDIFY', 'BEVEL', 'SKIN', 'MIRROR', 'TRIANGULATE', 'WELD', 'DISPLACE', 'SMOOTH'}


def lod_subsurf(step=12):
    """Detailstufe nach Kameraabstand: was nie näher als ~10 m an eine Kamera kommt, braucht keine 2. Unterteilung."""
    sc = bpy.context.scene
    cams = [o for o in sc.objects if o.type == 'CAMERA']
    tgt = [o for o in sc.objects if o.type == 'MESH' and any(m.type == 'SUBSURF' and m.render_levels > 0 for m in o.modifiers)]
    if not cams or not tgt: return
    f0 = sc.frame_current
    dmin = {o.name: 1e9 for o in tgt}
    moving = [o for o in tgt if o.animation_data or (o.parent and o.parent.animation_data)
              or any(p.animation_data for p in _parents(o))]
    static = [o for o in tgt if o not in moving]
    spos = {o.name: o.matrix_world.translation.copy() for o in static}
    for f in range(sc.frame_start, sc.frame_end + 1, step):
        sc.frame_set(f)
        cps = [c.matrix_world.translation.copy() for c in cams]
        for o in moving:
            p = o.matrix_world.translation
            d = min((p - c).length for c in cps)
            if d < dmin[o.name]: dmin[o.name] = d
        for o in static:
            d = min((spos[o.name] - c).length for c in cps)
            if d < dmin[o.name]: dmin[o.name] = d
    sc.frame_set(f0)
    n = 0
    for o in tgt:
        d = dmin[o.name] - max(o.dimensions) * 0.5
        for m in o.modifiers:
            if m.type != 'SUBSURF': continue
            if d > 25: nl = 0
            elif d > 9: nl = min(m.render_levels, 1)
            else: continue
            if nl < m.render_levels: m.render_levels = nl; n += 1
    print('lod_subsurf reduced', n, 'of', len(tgt))


def _parents(o):
    r = []
    while o.parent: o = o.parent; r.append(o)
    return r


def bake_modifiers():
    """Wendet starre Modifikatoren einmalig an (Renderstufe) -> kein Neuberechnen bei jedem Renderaufruf."""
    lod_subsurf()
    dg = bpy.context.evaluated_depsgraph_get()
    obs = [o for o in bpy.context.scene.objects if o.type == 'MESH' and o.modifiers
           and all(m.type in BAKE_TYPES for m in o.modifiers)]
    for o in obs:
        for m in o.modifiers:
            if m.type == 'SUBSURF': m.levels = m.render_levels
    dg.update()
    done = {}
    for o in obs:
        ev = o.evaluated_get(dg)
        me = bpy.data.meshes.new_from_object(ev, preserve_all_data_layers=False, depsgraph=dg)
        o.modifiers.clear()
        o.data = me
    print('bake_modifiers', len(obs))
    merge_static_children()


def _is_static(o):
    if o.animation_data and (o.animation_data.action or len(o.animation_data.drivers)): return False
    if o.constraints: return False
    if o.data.animation_data: return False
    if o.data.shape_keys: return False
    return True


def merge_static_children():
    """Hängt starre Mesh-Kinder (ohne eigene Animation) in das Eltern-Mesh ein -> weniger Objekte, schnelleres Rendern."""
    sc = bpy.context.scene
    used = set()
    for o in sc.objects:          # Objekte, auf die Treiber/Constraints zeigen, nicht verschmelzen
        for c in o.constraints:
            t = getattr(c, 'target', None)
            if t: used.add(t.name)
        ad = o.animation_data
        if ad:
            for d in ad.drivers:
                for v in d.driver.variables:
                    for t in v.targets:
                        if t.id: used.add(t.id.name)
    n = 0
    def depth(o):
        k = 0
        while o.parent: o = o.parent; k += 1
        return k
    cand = [o for o in sc.objects if o.type == 'MESH' and o.parent and o.parent.type == 'MESH' and not o.modifiers
            and not o.parent.modifiers and _is_static(o) and o.name not in used and not o.hide_render and not o.children
            and o.data.users == 1 and o.parent.data.users == 1]
    changed = True
    while changed:
        changed = False
        for o in sorted([o for o in sc.objects if o.type == 'MESH' and o.parent and o.parent.type == 'MESH'], key=depth, reverse=True):
            if o.children or o.modifiers or o.parent.modifiers or not _is_static(o) or o.name in used or o.hide_render: continue
            if o.data.users != 1 or o.parent.data.users != 1: continue
            P = o.parent
            bm = bmesh.new(); bm.from_mesh(P.data)
            pm = list(P.data.materials)
            remap = []
            for m in o.data.materials:
                if m in pm: remap.append(pm.index(m))
                else: P.data.materials.append(m); pm.append(m); remap.append(len(pm) - 1)
            b2 = bmesh.new(); b2.from_mesh(o.data)
            T = P.matrix_world.inverted() @ o.matrix_world
            b2.transform(T)
            if T.determinant() < 0: bmesh.ops.reverse_faces(b2, faces=b2.faces[:])
            for f in b2.faces: f.material_index = remap[f.material_index] if remap else 0
            tmp = bpy.data.meshes.new('tmp'); b2.to_mesh(tmp); b2.free()
            bm.from_mesh(tmp); bpy.data.meshes.remove(tmp)
            bm.to_mesh(P.data); bm.free()
            bpy.data.objects.remove(o)
            n += 1; changed = True
            break
    print('merged', n)


# ================================================================ Poly Haven (CC0) über ph.py (BlenderMCP-Logik, Batch-tauglich)
_PH_COLL = {}


def ph_obj(aid, loc=(0, 0, 0), rot=(0, 0, 0), scale=1.0, name=None, res='1k', tint=None):
    """Poly-Haven-Modell als Collection-Instanz (einmal importiert, beliebig oft platziert, kein Speicher pro Kopie).
    tint: optionale Abdunklung/Verschmutzung (Multiplikator auf Base Color), damit Neuware nach 1840 aussieht."""
    import ph
    key = (aid, res, tint)
    if key not in _PH_COLL:
        before = set(bpy.data.objects)
        bpy.ops.import_scene.gltf(filepath=ph.model(aid, res))
        new = [o for o in bpy.data.objects if o not in before]
        coll = bpy.data.collections.new('PH_' + aid + ('_t' if tint else ''))
        for o in new:
            for c in list(o.users_collection): c.objects.unlink(o)
            coll.objects.link(o)
            if o.type == 'MESH':           # Alpha-Blending (Gras) ist in EEVEE pro Objekt sortiert und sehr langsam: Dithering reicht
                for m in o.data.materials:
                    if m and 'glass' not in m.name.lower() and getattr(m, 'surface_render_method', '') == 'BLENDED':
                        m.surface_render_method = 'DITHERED'
            if tint and o.type == 'MESH':
                for i, m in enumerate(o.data.materials):
                    if m is None: continue
                    m2 = m.copy(); o.data.materials[i] = m2
                    bs = next((n for n in m2.node_tree.nodes if n.type == 'BSDF_PRINCIPLED'), None)
                    if bs is None: continue
                    src = bs.inputs['Base Color'].links[0].from_socket if bs.inputs['Base Color'].links else None
                    mx = m2.node_tree.nodes.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.blend_type = 'MULTIPLY'
                    mx.inputs['Factor'].default_value = 1.0; mx.inputs['B'].default_value = (*tint, 1)
                    if src: m2.node_tree.links.new(src, mx.inputs['A'])
                    else: mx.inputs['A'].default_value = bs.inputs['Base Color'].default_value
                    m2.node_tree.links.new(mx.outputs['Result'], bs.inputs['Base Color'])
        _PH_COLL[key] = coll
    e = bpy.data.objects.new(name or ('PH_' + aid), None)
    e.instance_type = 'COLLECTION'; e.instance_collection = _PH_COLL[key]
    link(e); e.location = loc; e.rotation_euler = rot
    e.scale = (scale, scale, scale) if isinstance(scale, (int, float)) else scale
    return e


def ph_bbox(aid, res='1k', tint=None):
    """Achsenbox (min, max) eines bereits importierten Poly-Haven-Modells in Modellkoordinaten (für Auflagen, Füllungen)."""
    coll = _PH_COLL[(aid, res, tint)]
    pts = [o.matrix_world @ Vector(c) for o in coll.objects if o.type == 'MESH' for c in o.bound_box]
    return (Vector((min(p.x for p in pts), min(p.y for p in pts), min(p.z for p in pts))),
            Vector((max(p.x for p in pts), max(p.y for p in pts), max(p.z for p in pts))))


_PH_PARTS = {}


def ph_part(aid, idx=None, loc=(0, 0, 0), rot=(0, 0, 0), scale=1.0, name=None, tint=None, rr=None):
    """Einzelnes Teilobjekt eines Poly-Haven-Sets (viele Pflanzenmodelle enthalten mehrere Varianten nebeneinander).
    idx=None: zufällige Variante (rr). Jede Variante wird auf ihren Fußpunkt zentriert instanziert."""
    key = (aid, tint)
    if key not in _PH_PARTS:
        ph_obj(aid, tint=tint).hide_render = True
        coll = _PH_COLL[(aid, '1k', tint)]
        roots = [o for o in coll.objects if o.parent is None or o.parent.name not in coll.objects]
        parts = []
        for r in roots:
            objs = [r] + list(r.children_recursive)
            meshes = [o for o in objs if o.type == 'MESH']
            if not meshes: continue
            pts = [o.matrix_world @ Vector(c) for o in meshes for c in o.bound_box]
            sub = bpy.data.collections.new(f'PHP_{aid}_{len(parts)}')
            for o in objs: sub.objects.link(o)
            sub.instance_offset = (sum(p.x for p in pts) / len(pts), sum(p.y for p in pts) / len(pts), min(p.z for p in pts))
            parts.append(sub)
        _PH_PARTS[key] = parts
    parts = _PH_PARTS[key]
    if idx is None: idx = (rr or random).randrange(len(parts))
    e = bpy.data.objects.new(name or f'PHP_{aid}', None)
    e.instance_type = 'COLLECTION'; e.instance_collection = parts[idx % len(parts)]
    link(e); e.location = loc; e.rotation_euler = rot
    e.scale = (scale, scale, scale) if isinstance(scale, (int, float)) else scale
    return e


def mat_ph(aid, size=2.0, tint=None, rough_mul=1.0, bump=1.0, name=None, res='1k', blend=0.25, grime=0.0, soot=None):
    """Gescanntes PBR-Material (Poly Haven) mit Triplanar-Projektion in Weltkoordinaten (unsere Meshes haben keine UVs,
    viele Flächen sind skalierte Ebenen). size: Kantenlänge (m), die eine Texturkachel abdeckt. Relief über die Höhenkarte."""
    import ph
    maps = ph.tex(aid, res)
    m, nt, out = _mat(name or ('PH_' + aid)); N, L = nt.nodes, nt.links
    geo = N.new('ShaderNodeNewGeometry')
    sc_ = N.new('ShaderNodeVectorMath'); sc_.operation = 'SCALE'; sc_.inputs['Scale'].default_value = 1.0 / size
    L.new(geo.outputs['Position'], sc_.inputs[0])
    sep = N.new('ShaderNodeSeparateXYZ'); L.new(sc_.outputs['Vector'], sep.inputs[0])
    planes = []
    for a, b in (('Y', 'Z'), ('X', 'Z'), ('X', 'Y')):
        cb = N.new('ShaderNodeCombineXYZ'); L.new(sep.outputs[a], cb.inputs['X']); L.new(sep.outputs[b], cb.inputs['Y']); planes.append(cb)
    # Gewichte |N|^4, normiert
    an = N.new('ShaderNodeVectorMath'); an.operation = 'ABSOLUTE'; L.new(geo.outputs['Normal'], an.inputs[0])
    sn = N.new('ShaderNodeSeparateXYZ'); L.new(an.outputs['Vector'], sn.inputs[0])
    ws = []
    for ax in 'XYZ':
        pw = N.new('ShaderNodeMath'); pw.operation = 'POWER'; pw.inputs[1].default_value = 4.0; L.new(sn.outputs[ax], pw.inputs[0]); ws.append(pw)
    s1 = N.new('ShaderNodeMath'); s1.operation = 'ADD'; L.new(ws[0].outputs[0], s1.inputs[0]); L.new(ws[1].outputs[0], s1.inputs[1])
    s2 = N.new('ShaderNodeMath'); s2.operation = 'ADD'; L.new(s1.outputs[0], s2.inputs[0]); L.new(ws[2].outputs[0], s2.inputs[1])
    wn = []
    for w in ws:
        dv = N.new('ShaderNodeMath'); dv.operation = 'DIVIDE'; L.new(w.outputs[0], dv.inputs[0]); L.new(s2.outputs[0], dv.inputs[1]); wn.append(dv)
    def tri(key, cs):
        im = bpy.data.images.load(maps[key], check_existing=True); im.colorspace_settings.name = cs
        acc = None
        for cb, w in zip(planes, wn):
            tx = N.new('ShaderNodeTexImage'); tx.image = im; L.new(cb.outputs['Vector'], tx.inputs['Vector'])
            mu = N.new('ShaderNodeVectorMath'); mu.operation = 'SCALE'; L.new(tx.outputs['Color'], mu.inputs[0]); L.new(w.outputs[0], mu.inputs['Scale'])
            if acc is None: acc = mu.outputs['Vector']
            else:
                ad = N.new('ShaderNodeVectorMath'); ad.operation = 'ADD'; L.new(acc, ad.inputs[0]); L.new(mu.outputs['Vector'], ad.inputs[1]); acc = ad.outputs['Vector']
        return acc
    bs = N.new('ShaderNodeBsdfPrincipled')
    col = tri('diff', 'sRGB')
    if tint:
        mx = N.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.blend_type = 'MULTIPLY'; mx.inputs['Factor'].default_value = 1.0
        L.new(col, mx.inputs['A']); mx.inputs['B'].default_value = (*tint, 1); col = mx.outputs['Result']
    if 'rough' in maps:
        r = tri('rough', 'Non-Color'); sr = N.new('ShaderNodeSeparateXYZ'); L.new(r, sr.inputs[0])
        mm = N.new('ShaderNodeMath'); mm.operation = 'MULTIPLY'; mm.inputs[1].default_value = rough_mul
        L.new(sr.outputs['X'], mm.inputs[0]); L.new(mm.outputs[0], bs.inputs['Roughness'])
    if 'disp' in maps and bump > 0:
        d = tri('disp', 'Non-Color'); sd = N.new('ShaderNodeSeparateXYZ'); L.new(d, sd.inputs[0])
        bp = N.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = min(1.0, 0.6 * bump); bp.inputs['Distance'].default_value = 0.02 * size
        L.new(sd.outputs['X'], bp.inputs['Height']); L.new(bp.outputs['Normal'], bs.inputs['Normal'])
    if grime > 0 or soot:
        # natürliche Verschmutzung: großflächige Wolken (Weltkoordinaten) + Ruß von oben (soot=(z0, z1): ab z0 dunkler bis z1)
        nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 0.35
        nz.inputs['Detail'].default_value = 6; L.new(geo.outputs['Position'], nz.inputs['Vector'])
        rp = N.new('ShaderNodeMapRange'); rp.inputs['From Min'].default_value = 0.35; rp.inputs['From Max'].default_value = 0.7
        rp.inputs['To Min'].default_value = 0.0; rp.inputs['To Max'].default_value = grime; L.new(nz.outputs['Fac'], rp.inputs[0])
        fac = rp.outputs[0]
        if soot:
            sp = N.new('ShaderNodeSeparateXYZ'); L.new(geo.outputs['Position'], sp.inputs[0])
            sr = N.new('ShaderNodeMapRange'); sr.inputs['From Min'].default_value = soot[0]; sr.inputs['From Max'].default_value = soot[1]
            sr.inputs['To Max'].default_value = 0.75; L.new(sp.outputs['Z'], sr.inputs[0])
            ad = N.new('ShaderNodeMath'); ad.operation = 'ADD'; ad.use_clamp = True
            L.new(fac, ad.inputs[0]); L.new(sr.outputs[0], ad.inputs[1]); fac = ad.outputs[0]
        dk = N.new('ShaderNodeMix'); dk.data_type = 'RGBA'; dk.blend_type = 'MIX'
        L.new(fac, dk.inputs['Factor']); L.new(col, dk.inputs['A']); dk.inputs['B'].default_value = (0.015, 0.013, 0.012, 1)
        col = dk.outputs['Result']
    L.new(col, bs.inputs['Base Color'])
    L.new(bs.outputs[0], out.inputs['Surface'])
    return m
