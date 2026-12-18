"""Poly Haven Asset-Lader (CC0) – nach dem Vorbild des BlenderMCP-Addons (fakexkira/claudeModeling, addon.py:
download_polyhaven_asset), aber für den Batch-Betrieb ohne Socket-Server: lädt Texturen und glTF-Modelle einmal in einen
lokalen Cache und baut daraus Blender-Materialien/Objekte.

Ohne bpy nutzbar (Vorab-Download):  python3 ph.py tex brick_wall_02 cobblestone_floor_04 ...  |  python3 ph.py model wooden_crate_01 ...
"""
import os, sys, json, urllib.request

CACHE = os.environ.get('PH_CACHE', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ph_cache'))
API = 'https://api.polyhaven.com'
UA = {'User-Agent': 'schlote-film/1.0 (Blender batch render)'}


def _get(url, dest=None):
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=120) as r:
        data = r.read()
    if dest:
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        with open(dest + '.part', 'wb') as f: f.write(data)
        os.replace(dest + '.part', dest)
    return data


def _files(aid):
    p = os.path.join(CACHE, 'files', aid + '.json')
    if not os.path.exists(p):
        _get(f'{API}/files/{aid}', p)
    return json.load(open(p))


TEX_MAPS = {'diff': ('Diffuse', 'diffuse', 'diff'), 'nor': ('nor_gl',), 'rough': ('Rough', 'rough'), 'disp': ('Displacement',), 'ao': ('AO',)}


def tex(aid, res='1k'):
    """-> {'diff': pfad, 'nor': pfad, 'rough': pfad, 'disp': pfad, 'ao': pfad} (soweit vorhanden)"""
    d = _files(aid); out = {}
    for key, names in TEX_MAPS.items():
        for n in names:
            if n in d and res in d[n] and 'jpg' in d[n][res]:
                url = d[n][res]['jpg']['url']
                dest = os.path.join(CACHE, 'tex', aid, os.path.basename(url))
                if not os.path.exists(dest): _get(url, dest)
                out[key] = dest; break
    if not out: raise RuntimeError(f'Poly Haven: keine Texturen für {aid}')
    return out


def model(aid, res='1k'):
    """-> Pfad zur .gltf-Datei (mit .bin und Texturen daneben)"""
    d = _files(aid)
    g = d['gltf'][res]['gltf']
    base = os.path.join(CACHE, 'models', aid, res)
    dest = os.path.join(base, os.path.basename(g['url']))
    for rel, inf in g.get('include', {}).items():
        p = os.path.join(base, rel)
        if not os.path.exists(p): _get(inf['url'], p)
    if not os.path.exists(dest): _get(g['url'], dest)
    return dest


if __name__ == '__main__':
    kind, ids = sys.argv[1], sys.argv[2:]
    for a in ids:
        try:
            print(a, (tex if kind == 'tex' else model)(a), flush=True)
        except Exception as e:
            print(a, 'FEHLER', e, flush=True)
