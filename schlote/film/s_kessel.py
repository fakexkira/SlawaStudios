# Kesselhaus einer Spinnerei, 1865 – c31: Manometer steigt, Sicherheitsventil festgebunden, Explosion
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L
L.NOISE_MONO = True

T = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
sc = L.reset()
L.world(color=(0.01, 0.01, 0.012), strength=1.0)
M = L.mats()
rr = random.Random(1865)
PI = math.pi
BOOM = 150

# ---------------------------------------------------------------- Raum
X0, X1, Y0, Y1, H = -6, 6, -6, 11, 5.6
brick = L.mat_brick('KesselZiegel', c1=(0.3, 0.12, 0.07), c2=(0.2, 0.08, 0.05), soot=1.0, soot_h=(1.5, 6))
floor = L.mat_simple('Kohleboden', (0.03, 0.027, 0.025), rough=0.7, noise=1.0, noise_scale=1.5)
iron = L.mat_simple('Kesselblech', (0.06, 0.05, 0.045), rough=0.45, metal=0.85, noise=0.9, noise_scale=2.5)
rust = L.mat_simple('Rost', (0.12, 0.05, 0.025), rough=0.85, metal=0.3, noise=0.8, noise_scale=6)
brass = L.mat_simple('Messing', (0.55, 0.36, 0.12), rough=0.3, metal=1.0, noise=0.3)
try:   # gescannte Oberflächen (Poly Haven, CC0): verrußte Ziegel, rostiges Kesselblech, Kohlenstaub-Boden
    brick = L.mat_ph('brick_wall_04', 1.2, tint=(0.55, 0.42, 0.36), grime=0.7, soot=(0.8, 4.5), name='KesselZiegel_PH')
    iron = L.mat_ph('rusty_metal_02', 1.2, tint=(0.2, 0.18, 0.165), rough_mul=0.9, grime=0.5, name='Kesselblech_PH')
    rust = L.mat_ph('rusty_metal_04', 2.0, tint=(0.4, 0.3, 0.24), grime=0.4, name='Rost_PH')
    floor = L.mat_ph('brown_mud_02', 1.3, tint=(0.12, 0.11, 0.1), rough_mul=0.7, grime=0.6, name='Kohleboden_PH')
except Exception as e:
    print('PH Kessel', e)
L.plane(1, (0, (Y0 + Y1) / 2, 0), floor, 'Boden', scale_xy=(X1 - X0, Y1 - Y0))
bm = bmesh.new()
L.bm_box(bm, (0, Y0 - 0.2, H / 2), (X1 - X0 + 0.8, 0.4, H), 0); L.bm_box(bm, (0, Y1 + 0.2, H / 2), (X1 - X0 + 0.8, 0.4, H), 0)
L.bm_box(bm, (X1 + 0.2, (Y0 + Y1) / 2, H / 2), (0.4, Y1 - Y0, H), 0)
# linke Wand mit hohem Fenster
for (y0, y1, z0, z1) in ((Y0, 1.0, 0, H), (2.6, Y1, 0, H), (1.0, 2.6, 0, 3.2), (1.0, 2.6, 4.8, H)):
    L.bm_box(bm, (X0 - 0.2, (y0 + y1) / 2, (z0 + z1) / 2), (0.4, y1 - y0, z1 - z0), 0)
L.obj_from_bm(bm, 'Waende', [brick])
bm = bmesh.new(); L.bm_box(bm, (0, (Y0 + Y1) / 2, H + 0.15), (X1 - X0 + 1, Y1 - Y0 + 1, 0.3), 0)
for y in range(-5, 11, 2): L.bm_box(bm, (0, y, H - 0.2), (X1 - X0, 0.25, 0.4), 1)
L.obj_from_bm(bm, 'Decke', [L.mat_planks('Deckenbretter', c=(0.06, 0.04, 0.03)), L.mat_wood('Deckenbalken', c=(0.05, 0.035, 0.025))])

# ---------------------------------------------------------------- Kessel (Cornwall-Kessel, Achse y)
KZ, KR, KL = 2.0, 1.35, 8.0
kessel = bpy.data.objects.new('Kessel', None); kessel.location = (0, 0, KZ); L.link(kessel)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), KR, KR, KL, 40, 0, caps=False)
for i in range(9): L.bm_cyl(bm, (0, 0, 0.05 + i * 0.98), KR + 0.025, KR + 0.025, 0.07, 40, 1)
for i in range(9):                                               # Nietreihen an jedem Schuss
    z = 0.05 + i * 0.98 + 0.035
    for j in range(56):
        a = 2 * PI * j / 56
        n_ = Vector((math.cos(a), math.sin(a), 0))
        for dz in (-0.05, 0.05):
            sp = bmesh.ops.create_uvsphere(bm, u_segments=6, v_segments=4, radius=0.018)
            for v in sp['verts']:
                v.co = v.co * Vector((1, 1, 1)) + n_ * (KR + 0.03) + Vector((0, 0, z + dz))
                                                                 # Längsnaht oben
for k in range(int(KL / 0.09)):
    for dx in (-0.05, 0.05):
        sp = bmesh.ops.create_uvsphere(bm, u_segments=6, v_segments=4, radius=0.016)
        for v in sp["verts"]: v.co = v.co + Vector((dx, -(KR + 0.005), 0.04 + k * 0.09))   # lokal -y = oben
body = L.obj_from_bm(bm, 'Kesselmantel', [iron, rust])
body.rotation_euler = (-PI / 2, 0, 0); body.parent = kessel
# Innenleben: verrußte Rückwand und Flammrohr (Cornwall-Kessel), damit der offene Mantel nicht durchsichtig wirkt
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, KL - 0.06), KR - 0.01, KR - 0.01, 0.05, 40, 0)
L.bm_cyl(bm, (0, 0.35, 0.02), 0.5, 0.5, KL - 0.1, 32, 1, caps=False)
inn = L.obj_from_bm(bm, 'Kesselinneres', [L.mat_simple('Kesselruss', (0.012, 0.01, 0.009), rough=0.9, noise=0.6, noise_scale=8), rust])
inn.rotation_euler = (-PI / 2, 0, 0); inn.parent = kessel
for p in body.data.polygons: p.use_smooth = True
# Dom + Sicherheitsventil mit festgebundenem Hebel
bm = bmesh.new(); L.bm_cyl(bm, (0, 2.2, KR - 0.1), 0.45, 0.42, 0.7, 24, 0); L.bm_cyl(bm, (0, 4.5, KR - 0.1), 0.14, 0.14, 0.6, 12, 0)
L.bm_box(bm, (0, 5.0, KR + 0.55), (0.08, 1.3, 0.08), 1); L.bm_cyl(bm, (0, 5.6, KR + 0.35), 0.16, 0.16, 0.3, 16, 1)
for k in range(6): L.bm_box(bm, (0, 5.5, KR + 0.5 - k * 0.13), (0.05, 0.03, 0.1), 2)
dome = L.obj_from_bm(bm, 'Dom', [iron, rust, L.mat_simple('Kette', (0.08, 0.08, 0.08), rough=0.4, metal=1.0)]); dome.parent = kessel
# Ummauerung mit Feuertüren
bm = bmesh.new()
L.bm_box(bm, (-1.75, KL / 2, 1.0), (0.6, KL, 2.0), 0); L.bm_box(bm, (1.75, KL / 2, 1.0), (0.6, KL, 2.0), 0)
L.bm_box(bm, (0, -0.15, 0.45), (2.9, 0.3, 0.9), 0)
L.obj_from_bm(bm, 'Ummauerung', [brick])
def glut_mat():
    # Reine Emission (keine BSDF): die nahe Feuerlampe kann die Glut nicht aufhellen.
    # Rauschen -> Farbrampe: schwarze Schlacke, dunkelrote Glut, wenige orange Kerne.
    m = bpy.data.materials.new('Feuerglut'); nt = L.nodes_of(m)
    for n in list(nt.nodes): nt.nodes.remove(n)
    N, LK = nt.nodes, nt.links
    out = N.new('ShaderNodeOutputMaterial'); g = N.new('ShaderNodeNewGeometry')
    nz = N.new('ShaderNodeTexNoise'); nz.inputs['Scale'].default_value = 9; nz.inputs['Detail'].default_value = 8; nz.inputs['Roughness'].default_value = 0.65
    LK.new(g.outputs['Position'], nz.inputs['Vector'])
    cr = N.new('ShaderNodeValToRGB'); e = cr.color_ramp.elements
    e[0].position = 0.38; e[0].color = (0.0, 0.0, 0.0, 1)
    e.new(0.5).color = (0.35, 0.04, 0.005, 1)
    e[-1].position = 0.68; e[-1].color = (1.0, 0.32, 0.04, 1)
    LK.new(nz.outputs['Fac'], cr.inputs[0])
    em = N.new('ShaderNodeEmission'); em.inputs['Strength'].default_value = 2.6
    LK.new(cr.outputs['Color'], em.inputs['Color']); LK.new(em.outputs[0], out.inputs['Surface'])
    return m
glut = glut_mat()
bm = bmesh.new(); L.bm_box(bm, (0, -0.31, 0.5), (1.3, 0.02, 0.45), 0); L.obj_from_bm(bm, 'Feuerloch', [glut])
fire = L.point((0, -0.8, 0.55), energy=700, color=(1.0, 0.4, 0.1), size=0.4, shadow=True, name='Feuer'); L.flicker(fire, 700, amp=0.3, speed=0.8, seed=1)
# Stirnplatte (fliegt weg), Nieten, Manometer, Wasserstandsglas
front = bpy.data.objects.new('Stirn', None); front.location = (0, -0.02, KZ); L.link(front)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, -0.04), KR + 0.03, KR + 0.03, 0.08, 40, 0)
for i in range(36):
    a = 2 * PI * i / 36; sp = bmesh.ops.create_uvsphere(bm, u_segments=6, v_segments=4, radius=0.025)
    for v in sp['verts']: v.co += Vector(((KR - 0.08) * math.cos(a), (KR - 0.08) * math.sin(a), -0.05))
L.bm_cyl(bm, (0, 0.55, -0.2), 0.32, 0.32, 0.18, 24, 0)
plate = L.obj_from_bm(bm, 'Stirnplatte', [iron]); plate.rotation_euler = (PI / 2, 0, 0); plate.parent = front
GX, GZ = 0.72, 2.55
bm = bmesh.new(); L.bm_cyl(bm, (GX, -0.12, GZ - 0.5), 0.025, 0.025, 0.5, 8, 0); L.obj_from_bm(bm, 'Manorohr', [iron])
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, -0.05), 0.2, 0.2, 0.06, 32, 0); gb = L.obj_from_bm(bm, 'Manogehaeuse', [brass]); gb.rotation_euler = (PI / 2, 0, 0); gb.location = (GX, -0.1, GZ)
dial = L.text_plane(os.path.join(T, 'manometer.png'), 0.36, (GX, -0.152, GZ), rot=(PI / 2, 0, 0), name='Zifferblatt', rough=0.5)
bm = bmesh.new(); L.bm_box(bm, (0.08, 0, 0), (0.17, 0.008, 0.012), 0); sp = bmesh.ops.create_uvsphere(bm, u_segments=8, v_segments=6, radius=0.015)
needle = L.obj_from_bm(bm, 'Zeiger', [L.mat_simple('Zeigerlack', (0.02, 0.02, 0.02), rough=0.3)]); needle.location = (GX, -0.158, GZ)
def atm(v): return math.radians(225 - 270 * v / 16)
L.drv(needle, 'rotation_euler', f'-((225-270*(8.6+(min(frame,150)-1)*0.052)/16)*0.017453)+0.025*sin(frame*2.3)*(frame/150)', 1)
for p_ in (dial, gb, needle): p_.parent = front; p_.matrix_parent_inverse = front.matrix_world.inverted()
bm = bmesh.new(); L.bm_cyl(bm, (-0.75, -0.1, 1.7), 0.03, 0.03, 0.7, 10, 0); L.obj_from_bm(bm, 'Wasserglas', [L.mat_simple('Glasrohr', (0.06, 0.075, 0.065), rough=0.12)])
# Rohre an der Decke
bm = bmesh.new()
for x in (-2.8, 2.6):
    v = L.bm_cyl(bm, (0, 0, 0), 0.12, 0.12, Y1 - Y0, 16, 0)
    for vv in v: vv.co = Vector((vv.co.x + x, vv.co.z + Y0, vv.co.y + H - 0.7))
L.obj_from_bm(bm, 'Rohre', [rust])

# Kohle, Schaufel, Heizer
bm = bmesh.new()
for i in range(160):
    c = Vector((rr.uniform(-5.4, -3.0), rr.uniform(-4.5, 0.5), 0)); c.z = max(0.05, 1.1 - 0.35 * (abs(c.x + 4.2) + abs(c.y + 2)) + rr.uniform(-0.1, 0.1))
    L.bm_box(bm, c, (rr.uniform(0.12, 0.3),) * 3, 0, rot_z=rr.uniform(0, 3))
L.obj_from_bm(bm, 'Kohle', [L.mat_simple('Steinkohle', (0.012, 0.012, 0.013), rough=0.3, metal=0.2, noise=1.0, noise_scale=20)])
stoker = L.walker((-1.4, -1.3, 0), (-1.401, -1.299, 0), 1, 2, hat='cap', name='Heizer', amp=0.0, coat=(0.035, 0.03, 0.025))
stoker.rotation_euler.z = -0.6
for f, rx, loc in ((1, 0, (-1.4, -1.3)), (BOOM, 0, (-1.4, -1.3)), (BOOM + 7, -1.2, (-2.2, -2.9)), (BOOM + 12, -1.5, (-2.5, -3.4)), (260, -1.5, (-2.5, -3.4))):
    stoker.rotation_euler.x = rx; stoker.keyframe_insert('rotation_euler', frame=f, index=0)
    stoker.driver_remove('location', 2); stoker.location = (loc[0], loc[1], 0.92 - (0.75 if rx < -1 else 0)); stoker.keyframe_insert('location', frame=f)
# Hängelampe (schwingt nach der Explosion)
lp = bpy.data.objects.new('Lampenpendel', None); lp.location = (1.2, -2.2, H - 0.3); L.link(lp)
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, -1.2), 0.006, 0.006, 1.2, 6, 0); L.bm_cyl(bm, (0, 0, -1.45), 0.11, 0.07, 0.25, 16, 1, caps=False)
lam = L.obj_from_bm(bm, 'Hängelampe', [M['iron'], L.mat_emit('Lampenlicht', (1.0, 0.6, 0.25), 8)]); lam.parent = lp
ll = L.point((0, 0, -1.5), energy=260, color=(1.0, 0.6, 0.28), size=0.05, shadow=True, name='Lampe'); ll.parent = lp
for f, a in ((1, 0), (BOOM, 0), (BOOM + 6, 38), (BOOM + 26, -26), (BOOM + 48, 17), (BOOM + 72, -11), (BOOM + 96, 6), (260, -2)):
    lp.rotation_euler = (math.radians(a), 0, 0); lp.keyframe_insert('rotation_euler', frame=f)
L.drv(ll.data, 'energy', '260*(1-0.6*(frame>150)*(frame<153))*(1-0.4*(frame>186)*(frame<189))')

# Dampflecks an den Nähten (wachsen mit dem Druck)
leaks = []
for i, (p, d) in enumerate((((1.25, 0.98, KZ + 0.5), (1, 0, 0.3)), ((-1.2, 2.94, KZ + 0.6), (-1, 0, 0.4)), ((0.9, 1.2, KZ + 1.2), (0.4, 0, 1)), ((0, 4.5, KZ + 1.9), (0, 0, 1)))):
    s = L.smoke_plume(p, length=2.2, radius=0.35, wind=d, density=0.6, color=(0.75, 0.75, 0.75), name=f'Leck{i}', speed=3.0)
    sc0 = s.scale.copy()
    for f, k in ((1, 0.15), (60 + 15 * i, 0.4), (140, 1.0), (BOOM, 1.2)):
        s.scale = sc0 * k; s.keyframe_insert('scale', frame=f)
    leaks.append(s)

# ---------------------------------------------------------------- Explosion
# Blitz
flash = L.point((0, -0.6, KZ), energy=0, color=(1.0, 0.85, 0.7), size=1.2, shadow=True, name='Blitz')
for f, e in ((1, 0), (BOOM - 1, 0), (BOOM, 900000), (BOOM + 3, 300000), (BOOM + 10, 40000), (BOOM + 24, 2500), (BOOM + 45, 500), (260, 250)):
    flash.data.energy = e; flash.data.keyframe_insert('energy', frame=f)
flash.data.color = (1.0, 0.85, 0.7)
# Dampfwolke
bpy.ops.mesh.primitive_uv_sphere_add(segments=24, ring_count=12, radius=1.0, location=(0, -0.5, KZ))
cloud = bpy.context.object; cloud.name = 'Dampfwolke'
cm = L.mat_smoke('Dampf', density=1.2, color=(0.8, 0.8, 0.82), scale=1.1, speed=2.0); cloud.data.materials.append(cm)
for f, s, z in ((1, 0.01, KZ), (BOOM - 1, 0.01, KZ), (BOOM, 0.6, KZ), (BOOM + 8, 5.5, KZ + 0.3), (BOOM + 30, 8.5, KZ + 1.2), (260, 10.0, KZ + 1.8)):
    cloud.scale = (s, s * 1.3, s * 0.7); cloud.location.z = z; cloud.keyframe_insert('scale', frame=f); cloud.keyframe_insert('location', frame=f, index=2)
L.drv(cm.node_tree.nodes['DICHTE'].inputs[1], 'default_value', '7.2*max(0.004, 1-max(0,frame-154)/45)**2')
L.fog_box((0, 2.5, H / 2), (X1 - X0, Y1 - Y0, H), density=0.007, color=(0.7, 0.62, 0.55), name='Raumluft')
# Stirnplatte fliegt am Kopf vorbei
for f, loc, rot in ((1, (0, -0.02, KZ), (0, 0, 0)), (BOOM, (0, -0.02, KZ), (0, 0, 0)), (BOOM + 5, (-0.5, -3.4, KZ + 0.6), (0.5, 0.4, 1.2)),
                    (BOOM + 9, (-1.4, -5.7, KZ + 0.4), (1.1, 0.6, 2.4)), (BOOM + 14, (-1.6, -5.6, 0.9), (1.4, 0.9, 2.6)), (BOOM + 24, (-1.7, -5.5, 1.35), (PI / 2, 0.2, 2.7)), (260, (-1.7, -5.5, 1.35), (PI / 2, 0.2, 2.7))):
    front.location = loc; front.rotation_euler = rot; front.keyframe_insert('location', frame=f); front.keyframe_insert('rotation_euler', frame=f)
# Kessel springt zurück
for f, loc, rot in ((1, (0, 0, KZ), (0, 0, 0)), (BOOM, (0, 0, KZ), (0, 0, 0)), (BOOM + 4, (0.1, 1.6, KZ + 0.5), (0.12, 0.05, 0)), (BOOM + 12, (0.15, 2.4, KZ + 0.1), (0.07, 0.04, 0.02)), (260, (0.15, 2.45, KZ), (0.06, 0.04, 0.02))):
    kessel.location = loc; kessel.rotation_euler = rot; kessel.keyframe_insert('location', frame=f); kessel.keyframe_insert('rotation_euler', frame=f)
# Trümmer: ballistische Bahnen, Ziegel, Blech, glühende Kohle
g = 9.81
pieces = []
mats_d = [brick, rust, glut, rust]
for i in range(90):
    kind = rr.choice((0, 0, 1, 2, 2, 3))
    bm = bmesh.new()
    if kind == 0:                                                # Ziegel, teils halbiert
        L.bm_box(bm, (0, 0, 0), (0.22 * rr.choice((1, 1, 0.55)), 0.105, 0.065), 0)
    elif kind in (1, 3):                                         # gerissenes, verbogenes Blech
        lx, ly = rr.uniform(0.15, 0.5), rr.uniform(0.15, 0.4); bend = rr.uniform(-0.5, 0.5)
        r_ = bmesh.ops.create_grid(bm, x_segments=6, y_segments=5, size=0.5)
        for v in r_['verts']:
            x_, y_ = v.co.x * lx, v.co.y * ly
            x_ += rr.uniform(-0.02, 0.02) * (abs(v.co.x) > 0.45); y_ += rr.uniform(-0.03, 0.03) * (abs(v.co.y) > 0.45)
            v.co = Vector((x_, y_, bend * x_ * x_ * 2 + rr.uniform(-0.004, 0.004)))
        bmesh.ops.solidify(bm, geom=bm.faces[:], thickness=0.01)
    else:                                                        # Kohlebrocken: unregelmäßig
        r_ = bmesh.ops.create_icosphere(bm, subdivisions=1, radius=rr.uniform(0.03, 0.07))
        for v in r_['verts']: v.co = v.co * rr.uniform(0.7, 1.3)
    ob = L.obj_from_bm(bm, f'Truemmer{i}', [mats_d[kind]]); pieces.append(ob)
    if kind == 0:
        bv = ob.modifiers.new('bev', 'BEVEL'); bv.width = 0.006; bv.segments = 1
    p0 = Vector((rr.uniform(-1.0, 1.0), rr.uniform(-0.6, 0.2), rr.uniform(0.4, KZ + 0.8)))
    v = Vector((rr.uniform(-9, 9), rr.uniform(-16, -3), rr.uniform(-1, 8)))
    if kind == 2: p0.z = rr.uniform(0.4, 0.7)
    spin = Vector((rr.uniform(-25, 25), rr.uniform(-25, 25), rr.uniform(-25, 25)))
    ob.hide_render = True; ob.keyframe_insert('hide_render', frame=1); ob.hide_render = False; ob.keyframe_insert('hide_render', frame=BOOM)
    pos = p0.copy(); vel = v.copy(); rot = Vector((0, 0, 0)); dt = 1 / 24
    for f in range(BOOM, 262, 2):
        ob.location = pos; ob.rotation_euler = rot; ob.keyframe_insert('location', frame=f); ob.keyframe_insert('rotation_euler', frame=f)
        for _ in range(2):
            vel.z -= g * dt; pos = pos + vel * dt; rot = rot + spin * dt
            if pos.z < 0.05: pos.z = 0.05; vel.z = -vel.z * 0.3; vel.x *= 0.6; vel.y *= 0.6; spin *= 0.5
            for ax, lo, hi in ((0, X0 + 0.1, X1 - 0.1), (1, Y0 + 0.1, Y1 - 0.1)):
                if pos[ax] < lo or pos[ax] > hi: pos[ax] = min(max(pos[ax], lo), hi); vel[ax] = -vel[ax] * 0.3
            if pos.z > H - 0.1: pos.z = H - 0.1; vel.z = -abs(vel.z) * 0.3
L.sparks((0, -0.8, 0.9), rate=2500, f0=BOOM, f1=BOOM + 30, life=40, vel=(0, -10, 4), rand=9.0, size=0.04, name='FunkenBoom', strength=2.2, color=(1.0, 0.3, 0.05), thick=0.45)
L.sparks((0, -1.5, 0.3), rate=35, f0=BOOM + 20, f1=262, life=30, vel=(0, 0, 1.2), rand=1.5, size=0.02, name='Glimmen', strength=2.0, color=(1.0, 0.28, 0.04), thick=0.5, gravity=-0.05)
# Feuer am Boden nach der Explosion
fl2 = L.point((-0.4, -2.5, 0.4), energy=0, color=(1.0, 0.4, 0.1), size=0.6, shadow=True, name='Bodenfeuer')
L.drv(fl2.data, 'energy', '(frame>152)*500*(1+0.3*sin(frame*0.9)*sin(frame*2.3))')
# Fensterlicht (kalt, Strahl durch Staub)
L.spot((X0 - 2.0, 1.8, 5.5), (0, 1.0, 0), energy=9000, angle=22, blend=0.4, color=(0.65, 0.72, 0.9), size=0.3, name='Fensterstrahl')
L.point((2.5, -4.0, 3.5), energy=220, color=(0.6, 0.6, 0.7), size=2.0, name='Fuell')
L.point((0.6, -4.6, 0.9), energy=45, color=(1.0, 0.55, 0.3), size=0.8, shadow=False, name='Bodenfuell')   # Trümmer vor der Kamera lesbar
L.spot((1.5, -1.0, H - 0.2), (0, 5.0, KZ + KR + 0.4), energy=900, angle=25, color=(1.0, 0.65, 0.35), name='Ventilspot')
L.area((0, -3.0, H - 0.3), (0, 1, KZ), energy=300, size=3, color=(1.0, 0.7, 0.45), shadow=False, name='Kesselfront')
L.motes((0, -1, 2), (8, 7, 3.5), count=500, r=0.005, strength=1.0, color=(1.0, 0.8, 0.6), name='Staub', drift=0.15)
# ---------------------------------------------------------------- übertrieben: Kesselbatterie, Schutt, Werkzeug
# zweiter Kessel daneben (unbeschädigt, Feuer brennt weiter) – Batterie wie in großen Spinnereien
bm = bmesh.new(); L.bm_cyl(bm, (0, 0, 0), KR, KR, KL, 40, 0)
for i in range(9): L.bm_cyl(bm, (0, 0, 0.05 + i * 0.98), KR + 0.025, KR + 0.025, 0.07, 40, 1)
k2 = L.obj_from_bm(bm, 'Kessel2', [iron, rust]); k2.rotation_euler = (-PI / 2, 0, 0); k2.location = (3.9, 0.0, KZ)
for p_ in k2.data.polygons: p_.use_smooth = True
bm = bmesh.new()
L.bm_box(bm, (3.9 - 1.75, KL / 2, 1.0), (0.6, KL, 2.0), 0); L.bm_box(bm, (3.9 + 1.75, KL / 2, 1.0), (0.6, KL, 2.0), 0)
L.bm_box(bm, (3.9, -0.15, 0.45), (2.9, 0.3, 0.9), 0)
L.obj_from_bm(bm, 'Ummauerung2', [brick])
bm = bmesh.new(); L.bm_box(bm, (3.9, -0.31, 0.5), (1.3, 0.02, 0.45), 0); L.obj_from_bm(bm, 'Feuerloch2', [glut])
f2_ = L.point((3.9, -0.8, 0.55), energy=500, color=(1.0, 0.4, 0.1), size=0.4, shadow=True, name='Feuer2'); L.flicker(f2_, 500, amp=0.3, speed=0.8, seed=4)
# Schutthaufen aus Ziegeln und Mörtelbrocken vor der zerstörten Ummauerung und an den Wänden
bm = bmesh.new()
for (cx, cy, n_, rad) in ((-0.9, -0.9, 120, 0.9), (0.9, -1.1, 90, 0.7), (-2.6, -3.6, 50, 0.6), (1.8, -4.4, 40, 0.5), (-0.2, -2.2, 40, 0.6)):
    for i in range(n_):
        a = rr.uniform(0, 2 * PI); d = rad * math.sqrt(rr.random())
        z = max(0.03, (rad - d) * 0.45 + rr.uniform(-0.03, 0.05))
        L.bm_box(bm, (cx + d * math.cos(a), cy + d * math.sin(a), z), (0.22 * rr.choice((1, 0.6, 0.5)), 0.105, 0.065), 0, rot_z=rr.uniform(0, 3.2))
sch = L.obj_from_bm(bm, 'Schutt', [brick]); bv = sch.modifiers.new('bev', 'BEVEL'); bv.width = 0.008; bv.segments = 1
# heruntergebrochener Deckenbalken, schräg auf dem Schutt
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0), (0.25, 4.2, 0.35), 0)
bal = L.obj_from_bm(bm, 'Balken_unten', [L.mat_wood('Balkenholz', c=(0.05, 0.035, 0.025))]); bal.location = (-3.1, -0.6, 0.75); bal.rotation_euler = (0.38, 0.05, -0.25)
try:
    L.ph_obj('rusted_spade_01', (-1.9, -2.6, 0.03), (PI / 2, 0, 0.7), 1.0, name='Kohlenschaufel', tint=(0.5, 0.45, 0.4))
    L.ph_obj('wooden_bucket_01', (-2.9, -1.7, 0), (0.0, 0, 0.4), 0.62, name='Eimer', tint=(0.4, 0.35, 0.3))
    L.ph_obj('wooden_bucket_01', (1.6, -3.3, 0.15), (1.4, 0.2, 2.0), 0.62, name='Eimer2', tint=(0.4, 0.35, 0.3))
    L.ph_obj('small_oil_can_01', (2.2, -2.0, 0), (PI / 2, 0, 1.0), 1.0, name='Oelkanne', tint=(0.5, 0.45, 0.4))
    L.ph_obj('wooden_lantern_01', (5.2, -3.8, 0), (0, 0, 0.3), 1.0, name='Laterne', tint=(0.5, 0.45, 0.4))
except Exception as e:
    print('PH Kessel Werkzeug', e)

# ---------------------------------------------------------------- Kamera
cams = {}
c = L.camera(lens=22, name='c31'); cams['c31'] = c
G = Vector((GX, -0.152, GZ))
keys = [(1, (-1.8, -4.6, 1.66), (0.2, 0, 1.9)), (36, (-0.2, -2.0, 1.75), (0.6, 0, 2.4)),
        (60, (0.6, -0.75, 2.4), G), (84, (0.62, -0.7, 2.42), G + Vector((0, 0, 0.01))),
        (100, (0.4, -1.4, 2.2), (0, 4.8, KZ + 2.2)), (116, (0.35, -1.45, 2.15), (0, 5.4, KZ + 1.7))]
rj = random.Random(5)
f = 120
while f <= BOOM - 2:
    a = 0.004 + 0.03 * ((f - 120) / 30) ** 2
    keys.append((f, Vector((0.6, -0.72, 2.42)) + Vector((rj.uniform(-a, a), rj.uniform(-a, a), rj.uniform(-a, a))), G + Vector((rj.uniform(-a, a), 0, rj.uniform(-a, a)))))
    f += 3
keys += [(BOOM, (0.62, -0.8, 2.4), G),
         (BOOM + 4, (0.3, -2.6, 1.9), (0.0, 0, 3.4), 25),
         (BOOM + 9, (-0.1, -3.9, 0.8), (0.5, -0.5, 4.5), 55),
         (BOOM + 13, (-0.2, -4.2, 0.35), (0.2, -1.0, 3.8), 62),
         (BOOM + 28, (-0.2, -4.25, 0.32), (0.1, -1.5, 3.2), 44),
         (BOOM + 46, (-0.15, -4.25, 0.36), (0.05, 1.0, 1.5), 9),
         (BOOM + 56, (-0.14, -4.24, 0.37), (0.05, 1.2, 1.45), 7),
         (260, (-0.12, -4.22, 0.38), (0.05, 1.5, 1.4), 5)]
L.cam_path(c, keys, sway=0.01)
# Kamera-Erschütterung kurz nach dem Knall (additiv)
for fc in L._fcurves(c.animation_data.action):
    if fc.data_path == 'rotation_euler':
        m = fc.modifiers.new('NOISE'); m.scale = 2.5; m.strength = 0.25; m.use_restricted_range = True
        m.frame_start = BOOM; m.frame_end = BOOM + 26; m.blend_in = 1; m.blend_out = 18

CLIPS = {'c31': (1, 200, 260)}
L.run_clips(CLIPS, cams)
