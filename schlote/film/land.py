# Landschaft für Luftaufnahmen: Höhenrelief, Feld-Flickwerk mit Hecken, Heide, Fluss, Wälder (Geometry-Nodes-Instanzen),
# dramatischer Wolkenhimmel. Alles deterministisch (feste Seeds), damit Standbild und Übergang identisch sind.
import math, random
import bpy, bmesh
from mathutils import Vector, Euler, noise


def _lib():
    import lib
    return lib


def fbm(x, y, oct_=5, base=0.0):
    v, a, f = 0.0, 1.0, 1.0
    for _ in range(oct_):
        v += a * noise.noise(Vector((x * f + base, y * f - base, 0.37 * f)))
        a *= 0.5; f *= 2.03
    return v


def terrain(radius, res, hfun, wfun, mat, name='Gelaende', cfun=None):
    """Gitter (res x res) über +-radius; hfun(x,y)->z, wfun(x,y,z)->Baumdichte 0..1 (Attribut 'wald'),
    cfun(x,y,z)->Waldfarbe 0..1 (Attribut 'waldfarbe', auch dort, wo keine Einzelbäume mehr stehen)."""
    L = _lib()
    bm = bmesh.new()
    bmesh.ops.create_grid(bm, x_segments=res, y_segments=res, size=radius)
    for v in bm.verts:
        x, y = v.co.x, v.co.y
        v.co.z = hfun(x, y)
    ob = L.obj_from_bm(bm, name, [mat])
    for p in ob.data.polygons: p.use_smooth = True
    at = ob.data.attributes.new('wald', 'FLOAT', 'POINT')
    for i, v in enumerate(ob.data.vertices):
        at.data[i].value = max(0.0, min(1.0, wfun(v.co.x, v.co.y, v.co.z)))
    if cfun:
        ac = ob.data.attributes.new('waldfarbe', 'FLOAT', 'POINT')
        for i, v in enumerate(ob.data.vertices):
            ac.data[i].value = max(0.0, min(1.0, cfun(v.co.x, v.co.y, v.co.z)))
    return ob


def mat_land(name, r_city, r_green, moor_h=140.0, field=150.0, seed=3):
    """Boden: rußige Stadt -> Gärten -> Feld-Flickwerk mit Hecken -> Heide auf den Höhen."""
    L = _lib()
    m, nt, out = L._mat(name); N, K = nt.nodes, nt.links
    geo = N.new('ShaderNodeNewGeometry')
    sep = N.new('ShaderNodeSeparateXYZ'); K.new(geo.outputs['Position'], sep.inputs[0])
    # radialer Abstand (nur xy)
    cxy = N.new('ShaderNodeCombineXYZ'); K.new(sep.outputs[0], cxy.inputs[0]); K.new(sep.outputs[1], cxy.inputs[1])
    ln = N.new('ShaderNodeVectorMath'); ln.operation = 'LENGTH'; K.new(cxy.outputs[0], ln.inputs[0])
    # Feld-Voronoi mit leicht verzerrten Koordinaten
    wn = N.new('ShaderNodeTexNoise'); wn.inputs['Scale'].default_value = 1.0 / 400; wn.inputs['Detail'].default_value = 2
    K.new(geo.outputs['Position'], wn.inputs['Vector'])
    warp = N.new('ShaderNodeVectorMath'); warp.operation = 'MULTIPLY_ADD'
    K.new(wn.outputs['Color'], warp.inputs[0]); warp.inputs[1].default_value = (90, 90, 0); K.new(geo.outputs['Position'], warp.inputs[2])
    vo = N.new('ShaderNodeTexVoronoi'); vo.inputs['Scale'].default_value = 1.0 / field; vo.inputs['Randomness'].default_value = 0.85
    K.new(warp.outputs[0], vo.inputs['Vector'])
    ve = N.new('ShaderNodeTexVoronoi'); ve.feature = 'DISTANCE_TO_EDGE'; ve.inputs['Scale'].default_value = 1.0 / field; ve.inputs['Randomness'].default_value = 0.85
    K.new(warp.outputs[0], ve.inputs['Vector'])
    # Feldfarbe je Zelle
    sc = N.new('ShaderNodeSeparateColor'); K.new(vo.outputs['Color'], sc.inputs[0])
    ramp = N.new('ShaderNodeValToRGB'); ramp.color_ramp.interpolation = 'CONSTANT'; K.new(sc.outputs[0], ramp.inputs[0])
    cols = [(0.0, (0.06, 0.1, 0.03)), (0.22, (0.1, 0.13, 0.04)), (0.4, (0.16, 0.14, 0.06)), (0.52, (0.05, 0.085, 0.03)),
            (0.66, (0.11, 0.08, 0.045)), (0.78, (0.08, 0.12, 0.035)), (0.9, (0.18, 0.15, 0.07))]
    el = ramp.color_ramp.elements
    el[0].position, el[0].color = cols[0][0], (*cols[0][1], 1)
    el[1].position, el[1].color = cols[1][0], (*cols[1][1], 1)
    for p, c in cols[2:]:
        e = el.new(p); e.color = (*c, 1)
    # Feinstruktur innerhalb der Felder (Furchen/Bewuchs)
    fn = N.new('ShaderNodeTexNoise'); fn.inputs['Scale'].default_value = 0.08; fn.inputs['Detail'].default_value = 6
    K.new(geo.outputs['Position'], fn.inputs['Vector'])
    fm = N.new('ShaderNodeMix'); fm.data_type = 'RGBA'; fm.blend_type = 'MULTIPLY'; fm.inputs['Factor'].default_value = 0.45
    K.new(ramp.outputs[0], fm.inputs['A']); K.new(fn.outputs['Color'], fm.inputs['B'])
    fb = N.new('ShaderNodeMath'); fb.operation = 'MULTIPLY'; fb.inputs[1].default_value = 1.8; K.new(fm.outputs['Result'], fb.inputs[0])
    # Hecken: dunkelgrüne Kanten
    hedge = N.new('ShaderNodeMapRange'); hedge.inputs['From Min'].default_value = 0.012; hedge.inputs['From Max'].default_value = 0.03
    hedge.inputs['To Min'].default_value = 1.0; hedge.inputs['To Max'].default_value = 0.0
    K.new(ve.outputs['Distance'], hedge.inputs[0])
    hm = N.new('ShaderNodeMix'); hm.data_type = 'RGBA'; K.new(hedge.outputs[0], hm.inputs['Factor'])
    K.new(fm.outputs['Result'], hm.inputs['A']); hm.inputs['B'].default_value = (0.018, 0.035, 0.012, 1)
    # Heide/Moor mit der Höhe
    hz = N.new('ShaderNodeMapRange'); hz.inputs['From Min'].default_value = moor_h * 0.7; hz.inputs['From Max'].default_value = moor_h * 1.25
    K.new(sep.outputs[2], hz.inputs[0])
    mn = N.new('ShaderNodeTexNoise'); mn.inputs['Scale'].default_value = 0.004; mn.inputs['Detail'].default_value = 5
    K.new(geo.outputs['Position'], mn.inputs['Vector'])
    moor = N.new('ShaderNodeValToRGB'); K.new(mn.outputs['Fac'], moor.inputs[0])
    moor.color_ramp.elements[0].color = (0.07, 0.05, 0.045, 1); moor.color_ramp.elements[1].color = (0.13, 0.11, 0.06, 1)
    mm = N.new('ShaderNodeMix'); mm.data_type = 'RGBA'; K.new(hz.outputs[0], mm.inputs['Factor'])
    K.new(hm.outputs['Result'], mm.inputs['A']); K.new(moor.outputs[0], mm.inputs['B'])
    # Wälder (auch in der Ferne, wo keine Einzelbäume mehr gestreut werden): dunkles, fleckiges Grün
    wa = N.new('ShaderNodeAttribute'); wa.attribute_name = 'waldfarbe'
    wr = N.new('ShaderNodeMapRange'); wr.inputs['From Min'].default_value = 0.25; wr.inputs['From Max'].default_value = 0.6
    K.new(wa.outputs['Fac'], wr.inputs[0])
    wc = N.new('ShaderNodeMix'); wc.data_type = 'RGBA'; wc.inputs['A'].default_value = (0.012, 0.026, 0.01, 1); wc.inputs['B'].default_value = (0.03, 0.05, 0.018, 1)
    K.new(fn.outputs['Fac'], wc.inputs['Factor'])
    wm = N.new('ShaderNodeMix'); wm.data_type = 'RGBA'; K.new(wr.outputs[0], wm.inputs['Factor'])
    K.new(mm.outputs['Result'], wm.inputs['A']); K.new(wc.outputs['Result'], wm.inputs['B'])
    mm = wm
    # Gärten im Villengürtel: sattes Grün mit Flecken
    gz = N.new('ShaderNodeMapRange'); gz.inputs['From Min'].default_value = r_green - 120; gz.inputs['From Max'].default_value = r_green + 60
    K.new(ln.outputs['Value'], gz.inputs[0])
    gmix = N.new('ShaderNodeMix'); gmix.data_type = 'RGBA'; K.new(gz.outputs[0], gmix.inputs['Factor'])
    gmix.inputs['A'].default_value = (0.045, 0.075, 0.025, 1); K.new(mm.outputs['Result'], gmix.inputs['B'])
    gm2 = N.new('ShaderNodeMix'); gm2.data_type = 'RGBA'; gm2.blend_type = 'MULTIPLY'; gm2.inputs['Factor'].default_value = 0.5
    K.new(gmix.outputs['Result'], gm2.inputs['A']); K.new(fn.outputs['Color'], gm2.inputs['B'])
    # Stadt: Ruß und Asche
    cz = N.new('ShaderNodeMapRange'); cz.inputs['From Min'].default_value = r_city + 10; cz.inputs['From Max'].default_value = r_city + 150
    K.new(ln.outputs['Value'], cz.inputs[0])
    cmix = N.new('ShaderNodeMix'); cmix.data_type = 'RGBA'; K.new(cz.outputs[0], cmix.inputs['Factor'])
    cmix.inputs['A'].default_value = (0.035, 0.03, 0.028, 1); K.new(gm2.outputs['Result'], cmix.inputs['B'])
    bs = N.new('ShaderNodeBsdfPrincipled'); K.new(cmix.outputs['Result'], bs.inputs['Base Color'])
    bs.inputs['Roughness'].default_value = 0.92
    bmp = N.new('ShaderNodeBump'); bmp.inputs['Strength'].default_value = 0.4; bmp.inputs['Distance'].default_value = 0.6
    K.new(fn.outputs['Fac'], bmp.inputs['Height']); K.new(bmp.outputs['Normal'], bs.inputs['Normal'])
    K.new(bs.outputs[0], out.inputs['Surface'])
    return m


def tree_kinds(prefix='LBaum', seed=11):
    """Drei Baumformen (Laubbaum rund, Pappel, Nadelbaum-Gruppe), niedrig aufgelöst für große Stückzahlen."""
    L = _lib()
    rr = random.Random(seed)
    fol = [L.mat_foliage(prefix + 'Laub1', c=(0.04, 0.068, 0.026), scale=2.0), L.mat_foliage(prefix + 'Laub2', c=(0.055, 0.07, 0.028), scale=2.5),
           L.mat_foliage(prefix + 'Nadel', c=(0.018, 0.034, 0.02), scale=3.0)]
    bark = L.mat_simple(prefix + 'Rinde', (0.04, 0.032, 0.025))
    obs = []
    for k in range(6):
        bm = bmesh.new()
        kind = k % 3
        if kind == 0:     # Laubbaum: 3-5 Kronenballen, unregelmäßig
            L.bm_cyl(bm, (0, 0, 0), 0.45, 0.3, 7, 6, 1)
            for j in range(rr.randint(3, 5)):
                sp = bmesh.ops.create_icosphere(bm, subdivisions=2, radius=rr.uniform(2.8, 4.6))
                off = Vector((rr.uniform(-2.4, 2.4), rr.uniform(-2.4, 2.4), rr.uniform(7.5, 11.0)))
                for v in sp['verts']:
                    v.co = Vector((v.co.x, v.co.y, v.co.z * 0.8)) + off
            mi = 0
        elif kind == 1:   # Pappel
            L.bm_cyl(bm, (0, 0, 0), 0.35, 0.2, 5, 6, 1)
            sp = bmesh.ops.create_icosphere(bm, subdivisions=3, radius=1.0)
            for v in sp['verts']:
                v.co = Vector((v.co.x * 2.6, v.co.y * 2.6, v.co.z * 9.5 + 13))
            mi = 1
        else:             # Fichtengruppe: gestufte Astetagen statt glatter Kegel
            for j in range(3):
                ox, oy = rr.uniform(-2.8, 2.8), rr.uniform(-2.8, 2.8); h = rr.uniform(13, 20); R = rr.uniform(2.6, 3.4)
                L.bm_cyl(bm, (ox, oy, 0), 0.3, 0.2, 3.5, 6, 1)
                n_t = 6
                for t in range(n_t):
                    z0 = 2.2 + t * (h - 2.2) / n_t * 0.95; f = 1 - t / n_t
                    L.bm_cyl(bm, (ox, oy, z0), R * (0.35 + 0.75 * f), 0.15, (h - 2.2) / n_t * 1.7, 9, 0)
            mi = 2
        # Krone: Material nach Art, Stamm = Index 1 -> auf 3 umlegen
        for f in bm.faces:
            f.material_index = 3 if f.material_index == 1 else mi
        # unregelmäßige Kronen: verrauscht in zwei Größenordnungen (Astpartien + Blattbüschel)
        for v in bm.verts:
            if v.co.z > 2.5:
                q = v.co + Vector((k * 3.1, 0, 0))
                v.co += Vector((noise.noise(q * 0.5) * 1.1 + noise.noise(q * 2.1) * 0.35,
                                noise.noise(q * 0.5 + Vector((0, 7, 5))) * 1.1 + noise.noise(q * 2.1 + Vector((3, 1, 0))) * 0.35,
                                noise.noise(q * 0.5 + Vector((4, 0, 2))) * 0.6))
        ob = L.obj_from_bm(bm, f'{prefix}{k}', [fol[0], fol[1], fol[2], bark])
        for p in ob.data.polygons: p.use_smooth = True
        ob.location = (0, 0, -2000)
        obs.append(ob)
    coll = bpy.data.collections.new(prefix + 'Arten')
    bpy.context.scene.collection.children.link(coll)
    for o in obs:
        for c in o.users_collection: c.objects.unlink(o)
        coll.objects.link(o); o.location = (0, 0, -3000)   # Vorlagen tief unter dem Gelände; Instanzen setzen die Lage zurück
    return coll


def _sock(coll, name):
    for i in coll:
        if i.name == name or i.identifier == name: return i
    for i in coll:
        if i.name.replace(' ', '').lower() == name.replace(' ', '').lower(): return i
    raise KeyError(name)


def forest(terrain_ob, coll, density=0.006, scale=(0.7, 1.35), seed=5, name='Wald'):
    """Bäume per Geometry Nodes auf das Gelände streuen; Dichte = density * Attribut 'wald'."""
    ng = bpy.data.node_groups.new(name + 'GN', 'GeometryNodeTree')
    ng.interface.new_socket('Geometry', in_out='INPUT', socket_type='NodeSocketGeometry')
    ng.interface.new_socket('Geometry', in_out='OUTPUT', socket_type='NodeSocketGeometry')
    N, K = ng.nodes, ng.links
    gi = N.new('NodeGroupInput'); go = N.new('NodeGroupOutput')
    dist = N.new('GeometryNodeDistributePointsOnFaces'); dist.distribute_method = 'RANDOM'
    dist.inputs['Density'].default_value = density
    dist.inputs['Seed'].default_value = seed
    K.new(gi.outputs[0], dist.inputs['Mesh'])
    na = N.new('GeometryNodeInputNamedAttribute'); na.data_type = 'FLOAT'; na.inputs['Name'].default_value = 'wald'
    dm = N.new('ShaderNodeMath'); dm.operation = 'MULTIPLY'; dm.inputs[1].default_value = density
    K.new(na.outputs[0], dm.inputs[0])
    K.new(dm.outputs[0], _sock(dist.inputs, 'Density'))       # im Zufallsmodus ist 'Density' selbst das Feld
    ci = N.new('GeometryNodeCollectionInfo'); ci.inputs['Collection'].default_value = coll
    ci.inputs['Separate Children'].default_value = True; ci.inputs['Reset Children'].default_value = True
    inst = N.new('GeometryNodeInstanceOnPoints'); inst.inputs['Pick Instance'].default_value = True
    K.new(dist.outputs['Points'], inst.inputs['Points']); K.new(ci.outputs[0], inst.inputs['Instance'])
    rid = N.new('FunctionNodeRandomValue'); rid.data_type = 'INT'; rid.inputs['Min'].default_value = 0; rid.inputs['Max'].default_value = 99
    rid.inputs['Seed'].default_value = seed + 1
    K.new(rid.outputs[0], inst.inputs['Instance Index'])
    rot = N.new('FunctionNodeRandomValue'); rot.data_type = 'FLOAT_VECTOR'
    rot.inputs['Min'].default_value = (0, 0, 0); rot.inputs['Max'].default_value = (0.06, 0.06, 6.283); rot.inputs['Seed'].default_value = seed + 2
    K.new(rot.outputs[0], inst.inputs['Rotation'])
    scl = N.new('FunctionNodeRandomValue'); scl.data_type = 'FLOAT'
    scl.inputs['Min'].default_value = scale[0]; scl.inputs['Max'].default_value = scale[1]; scl.inputs['Seed'].default_value = seed + 3
    K.new(scl.outputs[0], inst.inputs['Scale'])
    join = N.new('GeometryNodeJoinGeometry')
    K.new(gi.outputs[0], join.inputs[0]); K.new(inst.outputs[0], join.inputs[0])
    K.new(join.outputs[0], go.inputs[0])
    md = terrain_ob.modifiers.new(name, 'NODES'); md.node_group = ng
    return md


def river(path, width, hfun, mat, name='Fluss', lift=0.6):
    """Wasserband entlang path (Liste xy), Höhe = Gelände + lift."""
    L = _lib()
    bm = bmesh.new()
    pts = [Vector((p[0], p[1], 0)) for p in path]
    left, right = [], []
    for i, p in enumerate(pts):
        t = (pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]); t.z = 0; t.normalize()
        n = Vector((-t.y, t.x, 0))
        w = width * (0.85 + 0.3 * math.sin(i * 0.7))
        for s_, lst in ((1, left), (-1, right)):
            q = p + n * s_ * w / 2
            lst.append(bm.verts.new((q.x, q.y, hfun(p.x, p.y) + lift)))
    for i in range(len(pts) - 1):
        bm.faces.new([left[i], right[i], right[i + 1], left[i + 1]])
    ob = L.obj_from_bm(bm, name, [mat])
    return ob


def sky(sun_dir, zenith=(0.03, 0.04, 0.07), horizon=(0.75, 0.38, 0.17), sun_col=(1.0, 0.55, 0.25), cloud_dark=(0.05, 0.05, 0.065),
        cloud_lit=(1.0, 0.5, 0.22), cover=0.48, strength=1.15, cloud_scale=1.4, seed=2.0):
    """Himmel mit Wolkendecke: Wolken = fbm auf die Himmelsebene projiziert; zur Sonne hin glühende Ränder,
    Unterseiten schiefergrau, Horizont im Rauchdunst warm."""
    L = _lib()
    sc = bpy.context.scene
    w = bpy.data.worlds.new('Himmel'); sc.world = w
    nt = L.nodes_of(w); N, K = nt.nodes, nt.links
    for n in list(N): N.remove(n)
    out = N.new('ShaderNodeOutputWorld'); bg = N.new('ShaderNodeBackground')
    tc = N.new('ShaderNodeTexCoord'); sep = N.new('ShaderNodeSeparateXYZ'); K.new(tc.outputs['Generated'], sep.inputs[0])
    # Grundverlauf
    el = N.new('ShaderNodeMapRange'); el.inputs['From Min'].default_value = -0.05; el.inputs['From Max'].default_value = 0.45
    K.new(sep.outputs[2], el.inputs[0])
    gr = N.new('ShaderNodeValToRGB'); K.new(el.outputs[0], gr.inputs[0])
    gr.color_ramp.elements[0].color = (*horizon, 1); gr.color_ramp.elements[1].color = (*zenith, 1)
    e = gr.color_ramp.elements.new(0.25); e.color = (horizon[0] * 0.45 + zenith[0] * 0.55, horizon[1] * 0.4 + zenith[1] * 0.6, horizon[2] * 0.35 + zenith[2] * 0.65, 1)
    # Sonnennähe
    sd = Vector(sun_dir).normalized()
    dp = N.new('ShaderNodeVectorMath'); dp.operation = 'DOT_PRODUCT'; K.new(tc.outputs['Generated'], dp.inputs[0]); dp.inputs[1].default_value = sd
    glow = N.new('ShaderNodeMapRange'); glow.inputs['From Min'].default_value = 0.55; glow.inputs['From Max'].default_value = 1.0
    K.new(dp.outputs['Value'], glow.inputs[0])
    gpow = N.new('ShaderNodeMath'); gpow.operation = 'POWER'; gpow.inputs[1].default_value = 3.0; K.new(glow.outputs[0], gpow.inputs[0])
    skyc = N.new('ShaderNodeMix'); skyc.data_type = 'RGBA'; skyc.blend_type = 'ADD'; K.new(gpow.outputs[0], skyc.inputs['Factor'])
    K.new(gr.outputs[0], skyc.inputs['A']); skyc.inputs['B'].default_value = (*sun_col, 1)
    # Wolken: Projektion xy / z
    zc = N.new('ShaderNodeMath'); zc.operation = 'MAXIMUM'; zc.inputs[1].default_value = 0.09; K.new(sep.outputs[2], zc.inputs[0])
    px = N.new('ShaderNodeMath'); px.operation = 'DIVIDE'; K.new(sep.outputs[0], px.inputs[0]); K.new(zc.outputs[0], px.inputs[1])
    py = N.new('ShaderNodeMath'); py.operation = 'DIVIDE'; K.new(sep.outputs[1], py.inputs[0]); K.new(zc.outputs[0], py.inputs[1])
    cv = N.new('ShaderNodeCombineXYZ'); K.new(px.outputs[0], cv.inputs[0]); K.new(py.outputs[0], cv.inputs[1]); cv.inputs[2].default_value = seed
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = cloud_scale; nz.inputs['Detail'].default_value = 9
    nz.inputs['Roughness'].default_value = 0.62; nz.inputs['Distortion'].default_value = 0.35
    K.new(cv.outputs[0], nz.inputs['Vector'])
    cov = N.new('ShaderNodeMapRange'); cov.inputs['From Min'].default_value = cover; cov.inputs['From Max'].default_value = cover + 0.16
    K.new(nz.outputs['Fac'], cov.inputs[0])
    hz = N.new('ShaderNodeMapRange'); hz.inputs['From Min'].default_value = 0.04; hz.inputs['From Max'].default_value = 0.3
    K.new(sep.outputs[2], hz.inputs[0])
    cmask = N.new('ShaderNodeMath'); cmask.operation = 'MULTIPLY'; K.new(cov.outputs[0], cmask.inputs[0]); K.new(hz.outputs[0], cmask.inputs[1])
    # Wolkenfarbe: Rand zur Sonne glühend (dünne Stellen + Sonnennähe)
    thin = N.new('ShaderNodeMapRange'); thin.inputs['From Min'].default_value = cover + 0.22; thin.inputs['From Max'].default_value = cover
    K.new(nz.outputs['Fac'], thin.inputs[0])
    sn = N.new('ShaderNodeMapRange'); sn.inputs['From Min'].default_value = 0.2; sn.inputs['From Max'].default_value = 0.95
    K.new(dp.outputs['Value'], sn.inputs[0])
    lit = N.new('ShaderNodeMath'); lit.operation = 'MULTIPLY'; K.new(thin.outputs[0], lit.inputs[0]); K.new(sn.outputs[0], lit.inputs[1])
    lit2 = N.new('ShaderNodeMath'); lit2.operation = 'MULTIPLY_ADD'; K.new(sn.outputs[0], lit2.inputs[0]); lit2.inputs[1].default_value = 0.35
    K.new(lit.outputs[0], lit2.inputs[2])
    ccol = N.new('ShaderNodeMix'); ccol.data_type = 'RGBA'; K.new(lit2.outputs[0], ccol.inputs['Factor'])
    ccol.inputs['A'].default_value = (*cloud_dark, 1); ccol.inputs['B'].default_value = (*cloud_lit, 1)
    fin = N.new('ShaderNodeMix'); fin.data_type = 'RGBA'; K.new(cmask.outputs[0], fin.inputs['Factor'])
    K.new(skyc.outputs['Result'], fin.inputs['A']); K.new(ccol.outputs['Result'], fin.inputs['B'])
    K.new(fin.outputs['Result'], bg.inputs['Color']); bg.inputs['Strength'].default_value = strength
    K.new(bg.outputs[0], out.inputs['Surface'])
    return w


def mat_fog_radial(name, center, r0, r1, dens_in, dens_out, color, anisotropy=0.25, zfall=None):
    """Smog, der über der Stadt dicht ist und ins Umland ausdünnt (optional zusätzlich nach oben)."""
    L = _lib()
    m, nt, out = L._mat(name); N, K = nt.nodes, nt.links
    geo = N.new('ShaderNodeNewGeometry')
    sub = N.new('ShaderNodeVectorMath'); sub.operation = 'SUBTRACT'; K.new(geo.outputs['Position'], sub.inputs[0]); sub.inputs[1].default_value = center
    sep = N.new('ShaderNodeSeparateXYZ'); K.new(sub.outputs[0], sep.inputs[0])
    cxy = N.new('ShaderNodeCombineXYZ'); K.new(sep.outputs[0], cxy.inputs[0]); K.new(sep.outputs[1], cxy.inputs[1])
    ln = N.new('ShaderNodeVectorMath'); ln.operation = 'LENGTH'; K.new(cxy.outputs[0], ln.inputs[0])
    mr = N.new('ShaderNodeMapRange'); mr.interpolation_type = 'SMOOTHSTEP'
    mr.inputs['From Min'].default_value = r0; mr.inputs['From Max'].default_value = r1
    mr.inputs['To Min'].default_value = dens_in; mr.inputs['To Max'].default_value = dens_out
    K.new(ln.outputs['Value'], mr.inputs[0])
    dens = mr.outputs[0]
    if zfall:
        mz = N.new('ShaderNodeMapRange'); mz.interpolation_type = 'SMOOTHSTEP'
        mz.inputs['From Min'].default_value = zfall[0]; mz.inputs['From Max'].default_value = zfall[1]
        mz.inputs['To Min'].default_value = 1.0; mz.inputs['To Max'].default_value = 0.0
        sz = N.new('ShaderNodeSeparateXYZ'); K.new(geo.outputs['Position'], sz.inputs[0]); K.new(sz.outputs[2], mz.inputs[0])
        mu = N.new('ShaderNodeMath'); mu.operation = 'MULTIPLY'; K.new(dens, mu.inputs[0]); K.new(mz.outputs[0], mu.inputs[1]); dens = mu.outputs[0]
    mul = N.new('ShaderNodeMath'); mul.name = 'NEBELDICHTE'; mul.operation = 'MULTIPLY'; mul.inputs[1].default_value = 1.0
    K.new(dens, mul.inputs[0])
    pv = N.new('ShaderNodeVolumePrincipled'); pv.inputs['Color'].default_value = (*color, 1); pv.inputs['Anisotropy'].default_value = anisotropy
    K.new(mul.outputs[0], pv.inputs['Density'])
    K.new(pv.outputs[0], out.inputs['Volume'])
    return m


def mat_air(name, city_r=(400.0, 1750.0), city_dens=0.0013, city_z=(8.0, 76.0), haze_dens=0.00006, haze_z=(100.0, 700.0),
            color=(0.6, 0.53, 0.47), anisotropy=0.4):
    """Eine einzige Luft-Volumenfüllung: Smogglocke über der Stadt (radial + Höhe) plus dünner Fernsicht-Dunst.
    (Mehrere überlappende Nebelkörper löschen in EEVEE die Rauchfahnen aus -> alles in einem Körper.)"""
    L = _lib()
    m, nt, out = L._mat(name); N, K = nt.nodes, nt.links
    geo = N.new('ShaderNodeNewGeometry')
    sep = N.new('ShaderNodeSeparateXYZ'); K.new(geo.outputs['Position'], sep.inputs[0])
    cxy = N.new('ShaderNodeCombineXYZ'); K.new(sep.outputs[0], cxy.inputs[0]); K.new(sep.outputs[1], cxy.inputs[1])
    ln = N.new('ShaderNodeVectorMath'); ln.operation = 'LENGTH'; K.new(cxy.outputs[0], ln.inputs[0])
    def smooth(src, a, b, v0, v1):
        mr = N.new('ShaderNodeMapRange'); mr.interpolation_type = 'SMOOTHSTEP'
        mr.inputs['From Min'].default_value = a; mr.inputs['From Max'].default_value = b
        mr.inputs['To Min'].default_value = v0; mr.inputs['To Max'].default_value = v1
        K.new(src, mr.inputs[0]); return mr.outputs[0]
    def mul(a, b):
        n = N.new('ShaderNodeMath'); n.operation = 'MULTIPLY'; K.new(a, n.inputs[0]); K.new(b, n.inputs[1]); return n.outputs[0]
    city = mul(smooth(ln.outputs['Value'], city_r[0], city_r[1], city_dens, 0.0), smooth(sep.outputs[2], city_z[0], city_z[1], 1.0, 0.0))
    haze = smooth(sep.outputs[2], haze_z[0], haze_z[1], haze_dens, haze_dens * 0.1)
    add = N.new('ShaderNodeMath'); add.operation = 'ADD'; K.new(city, add.inputs[0]); K.new(haze, add.inputs[1])
    tot = N.new('ShaderNodeMath'); tot.name = 'NEBELDICHTE'; tot.operation = 'MULTIPLY'; tot.inputs[1].default_value = 1.0
    K.new(add.outputs[0], tot.inputs[0])
    pv = N.new('ShaderNodeVolumePrincipled'); pv.inputs['Color'].default_value = (*color, 1); pv.inputs['Anisotropy'].default_value = anisotropy
    K.new(tot.outputs[0], pv.inputs['Density'])
    K.new(pv.outputs[0], out.inputs['Volume'])
    return m
