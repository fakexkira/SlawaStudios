"""Rendert fehlende Fahrt-Frames aus einer mit TR_BLEND gesicherten Szene (für sehr schwere Szenen, deren Aufbau lange dauert).
Aufruf: /home/user/bvenv/bin/python render_blend.py <szene.blend> <clip-ordner>"""
import sys, os, json, bpy
blend, d = sys.argv[-2], sys.argv[-1]
bpy.context.preferences.filepaths.use_scripts_auto_execute = True   # Treiber-Ausdrücke erlauben
bpy.ops.wm.open_mainfile(filepath=blend)
sc = bpy.context.scene
inf = json.load(open(os.path.join(d, 'info.json')))
for i in inf['frames']:
    fp = os.path.join(d, f'{i:04d}.png')
    if os.path.exists(fp) and os.path.getsize(fp) > 0: continue
    sc.frame_set(inf['f0'] + i); sc.render.filepath = fp
    bpy.ops.render.render(write_still=True)
print('BLEND FERTIG')
