# Kellerwohnung in Ancoats, 1842 – Aufwachen (c01), Wohnen im Keller (c14), sozialer Mord (c21)
import sys, os, math, random
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy, bmesh
from mathutils import Vector
import lib as L

sc = L.reset()
L.world(color=(0.004, 0.005, 0.007), strength=1.0)
M = L.mats()
rr = random.Random(7)

X0, X1, Y0, Y1, H = -3.6, 3.6, -2.6, 2.6, 2.3
ST = H + 0.05                                  # Straßenniveau
plaster = L.mat_plaster('KellerPutz', c=(0.36, 0.33, 0.27), stain=0.85)
brick = L.mat_brick('KellerZiegel', c1=(0.26, 0.11, 0.07), c2=(0.18, 0.08, 0.05), soot=0.5, soot_h=(0, 3), wet=0.7)
floor = L.mat_simple('Steinboden', (0.07, 0.065, 0.06), rough=0.25, noise=0.9, noise_scale=3)
try:   # gescannt: abgeplatzter Putz mit Ziegeln darunter, schlammiger Boden (Poly Haven, CC0)
    plaster = L.mat_ph('damaged_plaster', 1.85, tint=(0.42, 0.38, 0.32), grime=0.75, name='KellerPutz')
    brick = L.mat_ph('broken_brick_wall', 1.8, tint=(0.35, 0.28, 0.25), grime=0.6, name='KellerZiegel')
    floor = L.mat_ph('brown_mud_03', 1.3, tint=(0.4, 0.37, 0.33), rough_mul=0.45, grime=0.3, name='Steinboden')
except Exception as e:
    print('PH', e)
planks = L.mat_planks('Deckendielen', c=(0.08, 0.055, 0.04))
beam = L.mat_wood('Balken', c=(0.06, 0.04, 0.03), scale=1.2)

# Boden, Decke
L.plane(1, (0, 0, 0), floor, 'Boden', scale_xy=(X1 - X0, Y1 - Y0))
bm = bmesh.new(); L.bm_box(bm, (0, 0, H + 0.15), (X1 - X0 + 1.2, Y1 - Y0 + 1.2, 0.3), 0); L.obj_from_bm(bm, 'Decke', [planks])
bm = bmesh.new()
for i in range(8):
    x = X0 + 0.5 + i * 0.95
    L.bm_box(bm, (x, 0, H - 0.11), (0.2, Y1 - Y0, 0.22), 0)
L.obj_from_bm(bm, 'Balken', [beam])

# Wände (dicke Kästen, Fensteröffnung + Türöffnung in der Straßenwand +y)
bm = bmesh.new(); T = 0.45
WX0, WX1, WZ0, WZ1 = 0.25, 1.45, 1.5, 2.2      # Fenster
DX0, DX1, DZ1 = -2.85, -1.95, 1.95             # Tür
L.bm_box(bm, (0, Y0 - T / 2, H / 2), (X1 - X0 + 2 * T, T, H), 0)
L.bm_box(bm, (X0 - T / 2, 0, H / 2), (T, Y1 - Y0, H), 0)
L.bm_box(bm, (X1 + T / 2, 0, H / 2), (T, Y1 - Y0, H), 0)
yc = Y1 + T / 2
for (a, b, z0, z1) in ((X0 - T, DX0, 0, H), (DX0, DX1, DZ1, H), (DX1, WX0, 0, H), (WX0, WX1, 0, WZ0), (WX1, X1 + T, 0, H)):
    L.bm_box(bm, ((a + b) / 2, yc, (z0 + z1) / 2), (b - a, T, z1 - z0), 0)
wall = L.obj_from_bm(bm, 'Waende', [plaster])
# Putz bröckelt: Ziegelflecken
bm = bmesh.new()
for (x, y, z, w, h, axis) in ((-1.2, Y0 + 0.01, 0.6, 1.2, 0.7, 'y'), (2.4, Y0 + 0.01, 1.4, 0.9, 0.5, 'y'), (X0 + 0.01, 0.8, 0.9, 1.0, 0.8, 'x'), (X1 - 0.01, -1.0, 0.3, 1.4, 0.6, 'x')):
    L.bm_box(bm, (x, y, z), (w, 0.02, h) if axis == 'y' else (0.02, w, h), 0)
L.obj_from_bm(bm, 'Ziegelflecken', [brick])

# Fenster: Rahmen, Sprossen, zerbrochene Scheibe, Lumpen
bm = bmesh.new()
L.bm_box(bm, ((WX0 + WX1) / 2, Y1 + 0.2, WZ0 + 0.02), (WX1 - WX0, 0.5, 0.05), 0)
L.bm_box(bm, ((WX0 + WX1) / 2, Y1 + 0.2, WZ1 - 0.02), (WX1 - WX0, 0.5, 0.05), 0)
for x in (WX0 + 0.02, (WX0 + WX1) / 2, WX1 - 0.02):
    L.bm_box(bm, (x, Y1 + 0.2, (WZ0 + WZ1) / 2), (0.05, 0.05, WZ1 - WZ0), 0)
L.bm_box(bm, ((WX0 + WX1) / 2, Y1 + 0.2, (WZ0 + WZ1) / 2), (WX1 - WX0, 0.04, 0.04), 0)
L.obj_from_bm(bm, 'Fensterrahmen', [beam])
glass = L.mat_simple('Scheibe', (0.2, 0.22, 0.2), rough=0.35)
bpy.ops.mesh.primitive_plane_add(size=1, location=(WX0 + 0.3, Y1 + 0.21, WZ0 + 0.18)); g = bpy.context.object
g.scale = (0.5, 0.3, 1); g.rotation_euler = (math.pi / 2, 0, 0); g.data.materials.append(L.mat_simple('Schmutzglas', (0.3, 0.3, 0.28), rough=0.6))
rag = L.mat_simple('Lumpen', (0.16, 0.12, 0.09), rough=1.0, noise=0.6, noise_scale=20)
bm = bmesh.new(); L.bm_box(bm, (WX1 - 0.3, Y1 + 0.18, WZ1 - 0.25), (0.48, 0.08, 0.36), 0)
L.obj_from_bm(bm, 'Lumpen', [rag])

# Tür: Bretter, angelehnt, Lichtspalt
bm = bmesh.new()
for i in range(5):
    L.bm_box(bm, (DX0 + 0.09 + i * 0.18, Y1 + 0.05, DZ1 / 2), (0.165, 0.05, DZ1), 0)
door = L.obj_from_bm(bm, 'Tuer', [L.mat_wood('Tuerholz', c=(0.09, 0.06, 0.04))])
door.location = (0, 0, 0)

# Außen: Lichtschacht, Treppe nach oben, Gehweg, Straße
outer = L.mat_brick('Aussen', soot=1.0, wet=0.6)
bm = bmesh.new()
L.bm_box(bm, (0.85, Y1 + 1.4, ST - 0.05), (12, 0.08, 0.1), 0)
L.bm_box(bm, ((WX0 + WX1) / 2, Y1 + 0.85, 1.4), (WX1 - WX0 + 0.6, 0.06, 1.0), 0)  # Schachtboden
L.bm_box(bm, (WX0 - 0.35, Y1 + 0.55, 1.9), (0.1, 0.7, 0.9), 0); L.bm_box(bm, (WX1 + 0.35, Y1 + 0.55, 1.9), (0.1, 0.7, 0.9), 0)
for i in range(9):  # Stufen außen
    z = 0.25 * i
    L.bm_box(bm, ((DX0 + DX1) / 2, Y1 + 0.6 + i * 0.3, z + 0.12), (0.95, 0.3, 0.25), 0)
L.obj_from_bm(bm, 'Schacht', [outer])
L.plane(1, (0, Y1 + 6, ST), M['flag'], 'Gehweg', scale_xy=(30, 9))
bm = bmesh.new()
for x in (-4.5, 4.5):  # Gegenüberliegende Fassade als dunkle Wand
    pass
L.bm_box(bm, (0, Y1 + 11, ST + 5), (30, 0.4, 10), 0)
L.obj_from_bm(bm, 'Gegenueber', [M['brick']])
L.gas_lamp(2.6, Y1 + 2.4, z0=ST, light=120)
L.rain((0.5, Y1 + 3.0, ST), (9, 5, 5), count=1800, speed=8.5, strength=1.2, name='Regen')

# Passanten oben (nur Beine im Fenster sichtbar)
L.walker((-5, Y1 + 2.0, ST), (5, Y1 + 2.0, ST), 18, 150, hat='cap', name='Passant1')
L.walker((6, Y1 + 2.6, ST), (-6, Y1 + 2.6, ST), 60, 220, hat='shawl', female=True, name='Passant2', phase=1.3)
L.walker((-5, Y1 + 1.9, ST), (5, Y1 + 1.9, ST), 300, 420, hat='cap', child=True, name='Passant3')
L.walker((6, Y1 + 2.3, ST), (-6, Y1 + 2.3, ST), 470, 620, hat='cap', name='Passant4', phase=0.7)

# Bewohner: 16 Menschen
beds = [(-2.6, -1.7, 2.2, 1.4), (0.2, -1.9, 3.0, 1.1), (2.6, -1.5, 1.6, 1.8), (2.7, 1.2, 1.4, 1.8), (-1.0, 0.6, 1.8, 1.0)]
for i, (x, y, w, d) in enumerate(beds):
    L.straw(x, y, w, d, name=f'Stroh{i}', seed=i)
cols = [(0.12, 0.1, 0.08), (0.09, 0.08, 0.07), (0.16, 0.11, 0.08), (0.1, 0.09, 0.1), (0.14, 0.13, 0.1)]
people = [(-3.1, -2.0, 0.1, 1.6, False), (-2.6, -1.5, 0.15, 1.7, False), (-2.1, -2.0, -0.05, 1.0, True), (-1.9, -1.4, 0.1, 1.0, True),
          (-0.9, -2.1, 0.05, 1.7, False), (0.0, -1.9, -0.1, 1.6, False), (0.9, -2.0, 0.1, 1.1, True), (1.5, -1.6, 0.05, 1.0, True),
          (2.3, -1.1, 1.62, 1.7, False), (2.9, -1.3, 1.5, 1.6, False), (2.5, 1.0, 1.6, 1.6, False), (3.0, 1.3, 1.5, 1.0, True),
          (-1.5, 0.6, 0.05, 1.6, False), (-0.6, 0.65, -0.1, 1.1, True)]
for i, (x, y, rot, ln, ch) in enumerate(people):
    L.sleeper(x, y, rot=rot, length=ln, child=ch, seed=i, blanket=cols[i % 5], name=f'Schlaefer{i}', z=0.06)
L.sleeper(X1 - 0.35, 2.0, rot=math.pi, sitting=True, seed=20, name='Sitzend1', blanket=(0.1, 0.08, 0.07))
L.sleeper(X0 + 0.4, 1.6, rot=-math.pi / 2, sitting=True, seed=21, name='Sitzend2', child=True)
# Eigenes Lager (Kamera): Stroh unter der Kamera
L.straw(1.3, 0.3, 1.4, 0.9, name='MeinStroh', seed=40)

# Möbel/Requisiten
wood = L.mat_wood('Kiste', c=(0.14, 0.09, 0.05), scale=3)
try: wood = L.mat_ph('brown_planks_03', 1.0, tint=(0.55, 0.42, 0.32), grime=0.5, name='Kiste')
except Exception as e: print('PH', e)
bm = bmesh.new()
for k in range(4):                                             # Bretterkiste mit Kerze
    L.bm_box(bm, (0.2, 1.4, 0.075 + k * 0.15), (0.6, 0.45, 0.14), 0)
for dx in (-0.29, 0.29):
    L.bm_box(bm, (0.2 + dx, 1.4, 0.3), (0.04, 0.47, 0.6), 0)
L.bm_box(bm, (0.2, 1.4, 0.605), (0.64, 0.49, 0.02), 0)
L.bm_box(bm, (-0.2, -0.4, 0.72), (1.2, 0.7, 0.05), 0)          # Tisch
for dx in (-0.55, 0.55):
    for dy in (-0.3, 0.3):
        L.bm_box(bm, (-0.2 + dx, -0.4 + dy, 0.36), (0.05, 0.05, 0.72), 0)
L.bm_box(bm, (0.6, -0.2, 0.22), (0.35, 0.35, 0.04), 0)           # Hocker
L.obj_from_bm(bm, 'Moebel', [wood])
bm = bmesh.new(); L.bm_cyl(bm, (-0.3, -0.4, 0.745), 0.12, 0.07, 0.07, 16, 0); L.bm_cyl(bm, (0.1, -0.3, 0.745), 0.05, 0.05, 0.12, 12, 0)
L.obj_from_bm(bm, 'Geschirr', [M['iron']])
# Wäscheleine mit Lumpen an der linken Wand
import arch as A
A.washing_line((X0 + 0.45, -2.2, 2.05), (X0 + 0.45, 1.6, 2.0), n=5, seed=8, colors=[(0.16, 0.12, 0.09), (0.12, 0.1, 0.08), (0.2, 0.17, 0.12)])
A.clutter(21, [(X1 - 0.5, -2.1, 0.3, 'barrel'), (-2.0, 1.9, 0.0, 'bucket'), (2.9, -0.2, 0.2, 'sack'), (-3.1, -0.2, 1.4, 'litter'), (1.9, 1.9, 0.5, 'washtub')])
# übervoll: Habseligkeiten von 16 Menschen – Körbe, Schüsseln, Hocker, Eimer, Kisten, Ratten an den Wänden und zwischen den Lagern
A.clutter(22, [(-3.3, -0.9, 0.4, 'basket'), (-3.25, 0.25, 1.2, 'crate'), (-2.6, 2.15, 0.2, 'stool'), (-1.4, 2.2, 0.9, 'basket'),
               (-0.55, 2.2, 0.3, 'bucket'), (1.0, 2.2, 0.0, 'broken'), (3.3, 0.3, 2.0, 'basket'), (3.25, -0.5, 0.5, 'bucket'),
               (-0.2, -0.45, 0.4, 'bowl', 0.745), (-0.55, -0.3, 1.9, 'bowl', 0.745), (0.45, -0.75, 0.3, 'basket'),
               (-0.9, -0.95, 0.9, 'stool'), (1.2, -0.9, 2.6, 'rat'), (-1.6, 0.15, 0.8, 'rat'), (3.2, -2.25, 1.7, 'rat'),
               (-2.3, -0.4, 0.2, 'washtub'), (X1 - 0.35, 1.1, 1.57, 'ladder'), (0.75, 1.75, 0.1, 'lantern', 0.0),
               (-3.3, -2.3, 0.6, 'sack'), (2.0, 0.25, 0.4, 'bowl')])
# Wasser am Boden (Pfütze mit Spiegelung)
water = L.mat_simple('Wasser', (0.01, 0.012, 0.012), rough=0.02)
bpy.ops.mesh.primitive_circle_add(vertices=24, radius=1.0, fill_type='NGON', location=(-0.6, 1.4, 0.006)); pw = bpy.context.object
pw.scale = (1.8, 0.9, 1); pw.data.materials.append(water)
bpy.ops.mesh.primitive_circle_add(vertices=24, radius=1.0, fill_type='NGON', location=(1.2, -0.7, 0.006)); pw = bpy.context.object
pw.scale = (0.9, 0.5, 1); pw.data.materials.append(water)
# Tropfen von der Decke
drop = L.mat_simple('Tropfen', (0.3, 0.33, 0.36), rough=0.05, emit=(0.4, 0.45, 0.5), emit_str=0.08)
for i, (x, y) in enumerate(((-0.5, 1.2), (1.4, -0.6), (-1.3, 0.9))):   # über den Pfützen, nicht vor der Kamera
    bpy.ops.mesh.primitive_uv_sphere_add(radius=0.006, location=(x, y, H)); d = bpy.context.object; d.data.materials.append(drop); d.scale = (1, 1, 1.8)
    L.drv(d, 'location', f'{H - 0.02}-((((frame+{i * 17})%{40 + i * 9})/{12.0})**2)*0.9*({H})', 2)

# Kerze
candle = L.mat_simple('Wachs', (0.6, 0.55, 0.45), rough=0.5)
bm = bmesh.new(); L.bm_cyl(bm, (0.2, 1.4, 0.6), 0.03, 0.028, 0.1, 12, 0); cobj = L.obj_from_bm(bm, 'Kerze', [candle])
bpy.ops.mesh.primitive_uv_sphere_add(radius=0.012, location=(0.2, 1.4, 0.725)); flame = bpy.context.object; flame.name = 'Flamme'
flame.scale = (1, 1, 2.4); flame.data.materials.append(L.mat_emit('FlammeM', (1.0, 0.55, 0.18), 60))
kl = L.point((0.2, 1.4, 0.78), energy=12.0, color=(1.0, 0.5, 0.18), size=0.02, shadow=True, name='Kerzenlicht')
L.flicker(kl, 4.0, amp=0.3, speed=0.7, seed=1)
# Kerze erlischt in c21 (Frames 540-575)
# Licht der Kerze über Faktor: Energie auf 0 ab 576
L.drv(kl.data, 'energy', '12.0*(1+0.3*sin(frame*0.7+1)*sin(frame*1.9))*(1 if frame<540 else max(0,(576-frame)/36.0)**1.5)')
L.drv(flame, 'scale', '(2.4+0.5*sin(frame*0.9)*sin(frame*2.3))*(1 if frame<540 else max(0,(576-frame)/36.0))', 2)
L.drv(flame, 'scale', '(1 if frame<540 else max(0.05,(576-frame)/36.0))', 0)
L.drv(flame, 'scale', '(1 if frame<540 else max(0.05,(576-frame)/36.0))', 1)
# Rauchfaden nach dem Erlöschen
sm = L.mat_smoke('Rauchfaden', density=0.5, color=(0.5, 0.5, 0.5), scale=4, speed=1.5)
bpy.ops.mesh.primitive_cylinder_add(radius=0.05, depth=0.6, location=(0.2, 1.4, 1.05)); wisp = bpy.context.object; wisp.data.materials.append(sm)
wisp.hide_render = True; wisp.keyframe_insert('hide_render', frame=1); wisp.hide_render = False; wisp.keyframe_insert('hide_render', frame=574)

ol = L.point((-0.25, -0.35, 0.9), energy=6.0, color=(1.0, 0.55, 0.22), size=0.05, shadow=True, name='Oellampe')
L.flicker(ol, 6.0, amp=0.15, speed=0.5, seed=4)
bm = bmesh.new(); L.bm_cyl(bm, (-0.25, -0.35, 0.745), 0.06, 0.04, 0.1, 12, 0); L.obj_from_bm(bm, 'Lampenfuss', [M['iron']])
bpy.ops.mesh.primitive_uv_sphere_add(radius=0.035, location=(-0.25, -0.35, 0.88)); lg = bpy.context.object; lg.scale = (1, 1, 1.5); lg.data.materials.append(L.mat_emit('LampenGlas', (1.0, 0.6, 0.25), 12))
# Licht: kaltes Morgenlicht durchs Fenster, Lampe, Staub im Strahl
L.spot((0.85, Y1 + 1.3, 2.12), (-0.4, -1.3, 0.0), energy=2600, angle=30, blend=0.5, color=(0.62, 0.72, 0.95), size=0.25, name='Fensterstrahl')
L.area((0.85, Y1 + 0.6, 1.9), (0.5, 0, 0.6), energy=90, size=1.0, color=(0.6, 0.7, 0.9), shadow=False, name='Fensterfuell')
L.area((DX0 + 0.45, Y1 + 0.9, 1.6), (DX0 + 0.6, 0, 0), energy=120, size=0.8, color=(0.7, 0.75, 0.9), name='Tuerlicht')
L.fog_box((0, 0, H / 2), (X1 - X0, Y1 - Y0, H), density=0.035, color=(0.75, 0.75, 0.75), name='Kellerluft')
L.motes((0.6, 0.6, 1.1), (3.0, 2.8, 1.6), count=260, r=0.0022, strength=0.5, color=(0.75, 0.8, 0.9), name='Staub')
L.point((0.5, 0.5, 1.8), energy=30.0, color=(0.5, 0.6, 0.8), size=3.0, name='Fuell')

# ---------------------------------------------------------------- Kameras
cams = {}
# c01: Aufwachen. Liegt auf dem Rücken, Blick zur Decke -> Kopf zum Fenster -> aufsetzen -> aufstehen -> Blick zur Tür
c = L.camera(lens=18, name='c01'); cams['c01'] = c
eye = Vector((1.3, 0.25, 0.32))
L.cam_path(c, [
    (1, eye, eye + Vector((0.15, 0.05, 2.0)), 0),
    (30, eye, eye + Vector((0.1, 0.5, 2.0)), 8),
    (62, eye + Vector((0, 0.02, 0.04)), (0.85, Y1 + 0.4, 1.95), 4),
    (92, eye + Vector((0, 0.04, 0.05)), (0.85, Y1 + 0.6, 2.15), 0),
    (122, (1.25, 0.0, 0.95), (-1.0, -1.6, 0.35), 0),
    (150, (1.15, -0.05, 1.22), (DX0 + 0.4, Y1, 1.05), 0),
    (210, (1.05, 0.0, 1.22), (DX0 + 0.45, Y1, 1.15), 0),
], sway=0.012)
# c14: Überblick über 16 Menschen, Wasser am Boden
c = L.camera(lens=16, name='c14'); cams['c14'] = c
L.cam_path(c, [(300, (DX1 + 0.2, Y1 - 0.25, 2.0), (0.6, -1.6, 0.1)), (380, (DX1 + 0.6, Y1 - 0.6, 1.85), (1.4, -1.7, 0.2)), (440, (DX1 + 0.62, Y1 - 0.62, 1.84), (1.45, -1.7, 0.22))], sway=0.01)
# c21: Kerze erlischt neben einem schlafenden Kind
c = L.camera(lens=28, name='c21'); cams['c21'] = c
L.cam_path(c, [(500, (1.25, 0.0, 0.95), (-0.3, 1.0, 0.3)), (580, (1.0, 0.25, 0.82), (-0.35, 1.0, 0.3)), (640, (0.99, 0.26, 0.82), (-0.35, 1.0, 0.31))], sway=0.008)

CLIPS = {'c01': (1, 150, 210), 'c14': (300, 380, 440), 'c21': (500, 580, 640)}
L.run_clips(CLIPS, cams)
