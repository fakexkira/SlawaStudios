# c04 Armenfriedhof im Nebel · c15 Ducie Bridge über dem Irk · c26 Kennington Common, 10. April 1848
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L
L.NOISE_MONO = True

T = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
sc = L.reset()
L.world(sky=((0.5, 0.5, 0.5), (0.25, 0.27, 0.3)), strength=0.8, zr=(-0.05, 0.4))
M = L.mats()
rr = random.Random(1848)
PI = math.pi
cams = {}
mud = L.mat_simple('Matsch', (0.05, 0.042, 0.034), rough=0.35, noise=0.7, noise_scale=1.2)
grassm = L.mat_simple('Gras', (0.05, 0.06, 0.035), rough=0.85, noise=0.6, noise_scale=4)
wood = L.mat_wood('Kreuzholz', c=(0.09, 0.07, 0.05), scale=4)
stone = L.mat_simple('Grabstein', (0.2, 0.2, 0.19), rough=0.8, noise=0.4, noise_scale=6)

# ================================================================ c04 · Armenfriedhof
L.plane(1, (0, 30, 0), mud, 'F_Boden', scale_xy=(120, 120))
bm_w = bmesh.new(); bm_s = bmesh.new(); bm_m = bmesh.new()
for row in range(18):
    for i in range(20):
        x = -14 + i * 1.45 + rr.uniform(-0.2, 0.2); y = 2 + row * 1.6 + rr.uniform(-0.2, 0.2)
        if abs(x) < 1.0: continue                                   # Weg
        small = rr.random() < 0.6
        k = 0.55 if small else 1.0
        tilt = rr.uniform(-0.12, 0.12)
        L.bm_box(bm_m, (x, y - 0.45 * k, 0.06), (0.5 * k, 1.0 * k, 0.14), 0)   # Grabhügel
        if rr.random() < 0.75:
            v1 = L.bm_box(bm_w, (0, 0, 0.45 * k), (0.06, 0.05, 0.9 * k), 0); v2 = L.bm_box(bm_w, (0, 0, 0.66 * k), (0.4 * k, 0.05, 0.06), 0)
        else:
            L.bm_box(bm_s, (x, y, 0.3 * k), (0.4 * k, 0.1, 0.6 * k), 0, rot_z=tilt)
            continue
        bm_w.verts.ensure_lookup_table()
        for v in bm_w.verts[-16:]:
            co = v.co.copy(); co.x, co.z = co.x * math.cos(tilt) - co.z * math.sin(tilt), co.x * math.sin(tilt) + co.z * math.cos(tilt)
            v.co = co + Vector((x, y, 0))
L.obj_from_bm(bm_w, 'Kreuze', [wood]); L.obj_from_bm(bm_s, 'Steine', [stone]); L.obj_from_bm(bm_m, 'Huegel', [L.mat_simple('Erde', (0.06, 0.045, 0.03), rough=0.9, noise=0.8, noise_scale=8)])
# frisches Kindergrab, Schaufel, Trauernde
bm = bmesh.new(); L.bm_box(bm, (1.9, 9.2, 0.12), (0.55, 1.0, 0.24), 0); L.obj_from_bm(bm, 'Frischgrab', [L.mat_simple('FrischeErde', (0.08, 0.05, 0.03), rough=0.6, noise=0.9, noise_scale=12)])
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0.35), (0.05, 0.04, 0.7), 0); L.bm_box(bm, (0, 0, 0.5), (0.3, 0.04, 0.05), 0); cr = L.obj_from_bm(bm, 'NeuesKreuz', [L.mat_wood('Neuholz', c=(0.3, 0.22, 0.13))]); cr.location = (1.9, 9.7, 0)
bm = bmesh.new(); L.bm_box(bm, (0, 0, 0.6), (0.03, 0.03, 1.1), 0); L.bm_box(bm, (0, 0, 0.0), (0.2, 0.02, 0.28), 0); sh = L.obj_from_bm(bm, 'Schaufel', [M['iron']]); sh.location = (2.5, 9.0, 0); sh.rotation_euler = (0.25, 0.1, 0.3)
mourner = L.walker((3.3, 10.4, 0), (3.30001, 10.39999, 0), 1, 2, hat='shawl', female=True, name='Trauernde', amp=0.0, coat=(0.03, 0.03, 0.035))
mourner.rotation_euler = (0.12, 0, 2.3)
L.walker((-6, 40, 0), (-5.99, 40.01, 0), 1, 2, hat='top', name='Kuester', amp=0.0)
# Kirchhofmauer, toter Baum, Schlote im Nebel
bm = bmesh.new()
for sx in (-1, 1): L.bm_box(bm, (sx * 16, 18, 0.9), (0.5, 40, 1.8), 0)
L.bm_box(bm, (-4.25, -1, 0.9), (7.5, 0.5, 1.8), 0); L.bm_box(bm, (4.25, -1, 0.9), (7.5, 0.5, 1.8), 0); L.bm_box(bm, (sx * 0, 46, 0.9), (32, 0.5, 1.8), 0)
L.obj_from_bm(bm, 'Mauer', [M['brick2']])
bm = bmesh.new()
def branch(p, d, l, r, depth):
    e = p + d * l; v = L.bm_cyl(bm, (0, 0, 0), r, r * 0.65, l, 6, 0)
    q = d.to_track_quat('Z', 'Y')
    for vv in v: vv.co = q @ vv.co + p
    if depth > 0:
        for _ in range(2 if depth < 3 else 3):
            nd = (d + Vector((rr.uniform(-0.8, 0.8), rr.uniform(-0.8, 0.8), rr.uniform(0.0, 0.6)))).normalized()
            branch(e, nd, l * 0.68, r * 0.62, depth - 1)
branch(Vector((-5, 14, 0)), Vector((0.1, 0, 1)), 3.0, 0.22, 4)
L.obj_from_bm(bm, 'Baum', [L.mat_wood('Rinde', c=(0.03, 0.025, 0.02))])
for (x, y, h) in ((-30, 90, 45), (10, 110, 52), (35, 80, 40), (-60, 120, 55)):
    ob, top = L.chimney_stack(x, y, h)
L.fog_box((0, 40, 6), (120, 120, 12), density=0.06, color=(0.75, 0.76, 0.78), name='Friedhofsnebel')
L.sun((20, 0, 160), energy=1.4, color=(0.85, 0.88, 0.95), angle=10, name='F_Sonne')
c = L.camera(lens=26, name='c04'); cams['c04'] = c
L.cam_path(c, [(1, (0, -3.5, 1.65), (0, 20, 1.2)), (60, (0.1, 4, 1.65), (0.5, 14, 0.8)), (110, (0.7, 7.3, 1.6), (1.9, 9.6, 0.3)),
               (150, (0.95, 7.9, 1.45), (1.95, 9.6, 0.25)), (210, (0.97, 7.95, 1.44), (1.95, 9.62, 0.24))], bob=0.015, bob_freq=1.4, sway=0.01)

# ================================================================ c15 · Ducie Bridge, Blick auf den Irk
BX = 300.0
water = L.mat_simple('Irkwasser', (0.012, 0.014, 0.01), rough=0.22, noise=0.6, noise_scale=0.6)
L.plane(1, (BX, 0, -8), water, 'Irk', scale_xy=(200, 18))
bank = L.mat_simple('Ufer', (0.04, 0.035, 0.03), rough=0.6, noise=0.9, noise_scale=2)
bm = bmesh.new()
for sy in (-1, 1):
    for i in range(30):
        x = BX - 80 + i * 6
        L.bm_box(bm, (x, sy * 13, -6), (6.2, 8, 4.5 + rr.uniform(-1, 1)), 0, rot_z=rr.uniform(-0.1, 0.1))
L.obj_from_bm(bm, 'Boeschung', [bank])
# Häuser direkt am Wasser, Abtritte über dem Fluss
fac = [L.mat_facade(f'IrkFass{i}', wall=(0.22, 0.09, 0.06), win_w=2.0, floor_h=3.0, lit=(1.0, 0.55, 0.2), lit_str=1.0, soot=1.0, bias=0.9) for i in range(3)]
for sy in (-1, 1):
    x = BX - 70
    while x < BX + 70:
        w = rr.uniform(5, 9); h = rr.uniform(9, 16); y = sy * (11 + rr.uniform(0, 3))
        if abs(x - BX) > 7:
            bm = bmesh.new(); L.bm_box(bm, (x, y, -6 + h / 2), (w, 6, h), 0); L.bm_prism_roof(bm, (x, y, -6 + h), w, 6, 2, mi=1)
            L.obj_from_bm(bm, f'Ufrhaus{x:.0f}{sy}', [fac[rr.randrange(3)], M['slate']])
            if rr.random() < 0.5:
                bm = bmesh.new(); L.bm_box(bm, (x + rr.uniform(-1, 1), y - sy * 3.6, -2.5), (1.2, 1.4, 2.0), 0)
                for k in range(3): L.bm_box(bm, (x, y - sy * 3.4, -4.5 + k * 0.01), (0.08, 0.08, 3.0), 1)
                L.obj_from_bm(bm, f'Abtritt{x:.0f}{sy}', [M['wood'], M['wood']])
        x += w + rr.uniform(0.2, 1.5)
# Gerberei-Schornsteine, Abfall, Schaumflecken, Gase
for (x, y, h) in ((BX - 30, 25, 30), (BX + 40, -28, 36), (BX + 70, 35, 42)):
    ob, top = L.chimney_stack(x, y, h); ob.location.z = -6
    L.smoke_plume((top[0], top[1], top[2] - 6), length=40, radius=4, wind=(1, 0.4, 0.2), density=0.4, name='IrkRauch')
bm = bmesh.new()
for i in range(160):
    L.bm_box(bm, (BX + rr.uniform(-60, 60), rr.choice((-1, 1)) * rr.uniform(7.5, 9.5), -7.6 + rr.uniform(0, 0.8)), (rr.uniform(0.2, 0.8),) * 3, 0, rot_z=rr.uniform(0, 3))
L.obj_from_bm(bm, 'Unrat', [L.mat_simple('Unrat', (0.06, 0.05, 0.03), rough=0.8, noise=0.9, noise_scale=10)])
bm = bmesh.new()
for i in range(240):
    c_ = Vector((rr.uniform(-100, 100), rr.uniform(-7, 7), 0)); r = rr.uniform(0.15, 0.7)
    sp = bmesh.ops.create_circle(bm, cap_ends=True, segments=8, radius=r)
    for v in sp['verts']: v.co += c_
foam = L.obj_from_bm(bm, 'Schaum', [L.mat_simple('Schaum', (0.11, 0.1, 0.065), rough=0.6, noise=0.5, noise_scale=20)])
foam.location = (BX, 0, -7.98); L.drv(foam, 'location', f'{BX}+((frame*0.03)%40)-20', 0)
L.fog_box((BX, 0, -4), (180, 40, 8), density=0.03, color=(0.6, 0.62, 0.5), name='Irkdunst')
# Brücke: Steinbrüstung, Pflaster, Laterne
bstone = L.mat_simple('Bruecke', (0.25, 0.23, 0.2), rough=0.8, noise=0.6, noise_scale=3)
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
KX = -300.0
L.plane(1, (KX, 0, 0), L.mat_simple('Wiese_nass', (0.05, 0.06, 0.04), rough=0.3, noise=0.8, noise_scale=1.5), 'Common', scale_xy=(260, 260))
coats = [(0.03, 0.028, 0.026), (0.05, 0.04, 0.03), (0.02, 0.025, 0.035), (0.06, 0.05, 0.04), (0.1, 0.03, 0.025), (0.04, 0.04, 0.04)]
crowd = []
for i in range(170):
    a = rr.uniform(0, 2 * PI); r = 2.2 + abs(rr.gauss(0, 9))
    x, y = KX + r * math.cos(a), 6 + r * math.sin(a) * 1.4
    if abs(x - KX - 0.0) < 1.4 and -14 < y < 3.5: continue          # Gasse für die Kamera
    hat = rr.choice(('cap', 'cap', 'top', None, 'shawl'))
    w = L.walker((x, y, 0), (x + 0.0002, y + 0.0002, 0), 1, 2, hat=hat, female=hat == 'shawl', name=f'M{i}', amp=0.0, coat=coats[rr.randrange(6)], phase=rr.uniform(0, 6))
    w.rotation_euler.z = math.atan2(18 - y, KX - x) - PI / 2 + rr.uniform(-0.4, 0.4)
    L.drv(w, 'rotation_euler', f'{w.rotation_euler.z:.3f}+0.05*sin(frame*0.05+{i})', 2)
    crowd.append(w)
for i in range(30):                                                     # Schirme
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
for sx in (-2, 2):
    for sy in (-1.2, 1.2):
        v = L.bm_cyl(bm, (0, 0, -0.08), 0.6, 0.6, 0.16, 16, 0)
        for vv in v: vv.co = Vector((vv.co.x + KX + sx, sy + 22 + vv.co.z, vv.co.y + 0.6))
L.obj_from_bm(bm, 'Wagen', [M['wood']])
sp_ = L.walker((KX, 22, 1.2), (KX + 0.0001, 21.9999, 1.2), 1, 2, hat='top', name='Redner', amp=0.0, scale=1.05); sp_.rotation_euler.z = PI
for ch in sp_.children:
    if '_arm1' in ch.name: ch.rotation_euler.x = 0; L.drv(ch, 'rotation_euler', '2.6+0.3*sin(frame*0.12)', 0)
L.rain((KX, 4, 0), (30, 30, 7), count=6000, speed=10, length=0.4, strength=0.1, name='K_Regen')
L.fog_box((KX, 20, 10), (200, 200, 20), density=0.018, color=(0.7, 0.72, 0.75), name='K_Dunst')
L.sun((40, 0, 30), energy=1.8, color=(0.82, 0.86, 0.95), angle=12, name='K_Sonne')
for (x, y, h) in ((KX - 40, 80, 40), (KX + 30, 95, 48)):
    L.chimney_stack(x, y, h)
c = L.camera(lens=22, name='c26'); cams['c26'] = c
L.cam_path(c, [(600, (KX + 0.2, -16, 1.66), (KX + 0.5, 20, 2.4)), (660, (KX + 0.0, -7, 1.66), (KX - 4, 10, 3.5)),
               (700, (KX + 0.2, -1.5, 1.66), (KX + 5, 14, 3.4)), (740, (KX + 0.3, 1.6, 1.88), (KX, 22, 2.6)),
               (800, (KX + 0.31, 1.65, 1.88), (KX, 22, 2.65))], bob=0.018, bob_freq=1.6, shake=0.003, sway=0.012)

CLIPS = {'c04': (1, 150, 210), 'c15': (300, 420, 480), 'c26': (600, 740, 800)}
L.run_clips(CLIPS, cams)
