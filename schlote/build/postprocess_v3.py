"""Post-Processing für deck_v3_raw.pptx (v3: Übergangsvideo + Standbild):
- Übergangsvideo startet sofort, das Standbild erscheint exakt an dessen Ende, Texte schlagen danach ein (Verzögerung + Videodauer)
(Rest wie v2:)
- Zeitachse je Folie: Video A startet automatisch, Video B (nahtlose Schleife) erscheint exakt am Ende von A und läuft endlos,
  HUD-Einblendungen mit Verzögerung, Urteils-Stempel per Klick
- keine Folienübergänge (die Übergänge stecken im Film: Aufblenden aus Schwarz)
- Poster-Bilder als JPEG statt PNG, eingebettete Schriften
Aufruf: python3 postprocess_v2.py deck_v2_raw.pptx ziel.pptx
"""
import json, re, sys, zipfile, os
sys.argv_backup = list(sys.argv)
HERE = os.path.dirname(os.path.abspath(__file__))
SRC, DST = sys.argv[1], sys.argv[2]
SPEC = json.load(open(SRC.replace('.pptx', '.spec.json')))

# Bausteine aus dem v1-Postprocessing wiederverwenden (ohne dessen Hauptprogramm auszuführen)
_src = open(os.path.join(HERE, 'postprocess.py'), encoding='utf8').read()
_lib = _src[:_src.index('# ---------------------------------------------------------------- Zusammenbau')]
_lib = _lib.replace("SRC, DST = sys.argv[1], sys.argv[2]\nSPEC = json.load(open(SRC.replace('.pptx', '.anim.json')))", '')
exec(compile(_lib, 'postprocess_lib', 'exec'))     # liefert Ids, tgt, set_vis, FX, shape_index, eot, FONTS
FX['slam'] = (53, 16, lambda i, s, d: set_vis(i, s) + anim_prop(i, s, d, 'ppt_w', '#ppt_w*1.35', '#ppt_w')
              + anim_prop(i, s, d, 'ppt_h', '#ppt_h*1.35', '#ppt_h') + anim_effect(i, s, max(1, int(d * .5)), 'fade'))

def media_call(ids, spid, dur, delay, node):
    return (f'<p:par><p:cTn id="{ids()}" presetID="1" presetClass="mediacall" presetSubtype="0" fill="hold" nodeType="{node}">'
            f'<p:stCondLst><p:cond delay="{delay}"/></p:stCondLst><p:childTnLst><p:cmd type="call" cmd="playFrom(0.0)"><p:cBhvr>'
            f'<p:cTn id="{ids()}" dur="{dur}" fill="hold"/>{tgt(spid)}</p:cBhvr></p:cmd></p:childTnLst></p:cTn></p:par>')

def appear(ids, spid, delay, node):
    return (f'<p:par><p:cTn id="{ids()}" presetID="1" presetClass="entr" presetSubtype="0" fill="hold" nodeType="{node}">'
            f'<p:stCondLst><p:cond delay="{delay}"/></p:stCondLst><p:childTnLst>{set_vis(ids, spid)}</p:childTnLst></p:cTn></p:par>')

def entr(ids, e, spid, node):
    pid, sub, fn = FX[e['fx']]
    return (f'<p:par><p:cTn id="{ids()}" presetID="{pid}" presetClass="entr" presetSubtype="{sub}" fill="hold" grpId="0" nodeType="{node}">'
            f'<p:stCondLst><p:cond delay="{e["delay"]}"/></p:stCondLst><p:childTnLst>{fn(ids, spid, int(e["dur"]))}</p:childTnLst></p:cTn></p:par>')

def timing(spec, idx):
    ids = Ids(); used = {}
    groups = [[]]
    for e in spec['fx']:
        if e['name'] not in idx: raise SystemExit(f"Ziel fehlt: {e['name']}")
        if e['click']: groups.append([e])
        else: groups[-1].append(e)
    vid = idx.get('video', (None,))[0] if spec['video'] else None
    still = idx['standbild'][0] if 'standbild' in idx else None
    off = spec['ms'] if vid else 0
    gx = []
    for gi, g in enumerate(groups):
        auto = gi == 0
        inner = []
        if auto and vid:
            inner.append(media_call(ids, vid, spec['ms'], 0, 'afterEffect'))
            inner.append(appear(ids, still, spec['ms'], 'withEffect'))
            used[still] = 'pic'
        for k, e in enumerate(g):
            spid, kind = idx[e['name']]; used[spid] = kind
            node = 'withEffect' if (inner or (auto and k > 0)) else ('afterEffect' if auto else 'clickEffect')
            if not auto and k == 0: node = 'clickEffect'
            inner.append(entr(ids, dict(e, delay=e['delay'] + (off if auto else 0)), spid, node))
        if not inner: continue
        cond = '<p:cond delay="indefinite"/>' + ('<p:cond evt="onBegin" delay="0"><p:tn val="2"/></p:cond>' if auto else '')
        gid, gid2 = ids(), ids()
        gx.append(f'<p:par><p:cTn id="{gid}" fill="hold"><p:stCondLst>{cond}</p:stCondLst><p:childTnLst>'
                  f'<p:par><p:cTn id="{gid2}" fill="hold"><p:stCondLst><p:cond delay="0"/></p:stCondLst><p:childTnLst>{"".join(inner)}</p:childTnLst></p:cTn></p:par>'
                  f'</p:childTnLst></p:cTn></p:par>')
    if not gx: return ''
    media = ''
    if vid:
        media += (f'<p:video><p:cMediaNode vol="80000"><p:cTn id="{ids()}" fill="hold" display="0"><p:stCondLst><p:cond delay="indefinite"/></p:stCondLst>'
                  f'</p:cTn>{tgt(vid)}</p:cMediaNode></p:video>')
    bld = ''.join(f'<p:bldP spid="{s}" grpId="0" animBg="1"/>' for s, k in sorted(used.items()) if k == 'sp')
    return ('<p:timing><p:tnLst><p:par><p:cTn id="1" dur="indefinite" restart="never" nodeType="tmRoot"><p:childTnLst>'
            '<p:seq concurrent="1" nextAc="seek"><p:cTn id="2" dur="indefinite" nodeType="mainSeq"><p:childTnLst>' + ''.join(gx) +
            '</p:childTnLst></p:cTn><p:prevCondLst><p:cond evt="onPrev" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:prevCondLst>'
            '<p:nextCondLst><p:cond evt="onNext" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:nextCondLst></p:seq>'
            + media + '</p:childTnLst></p:cTn></p:par></p:tnLst>' + (f'<p:bldLst>{bld}</p:bldLst>' if bld else '') + '</p:timing>')

zin = zipfile.ZipFile(SRC)
files = {n: zin.read(n) for n in zin.namelist()}
slides = sorted([n for n in files if re.fullmatch(r'ppt/slides/slide\d+\.xml', n)], key=lambda n: int(re.findall(r'\d+', n)[0]))
assert len(slides) == len(SPEC), (len(slides), len(SPEC))
for i, sn in enumerate(slides):
    xml = files[sn].decode('utf8')
    idx = shape_index(xml)
    if 'xmlns:p14=' not in xml[:800]:
        xml = xml.replace('<p:sld ', '<p:sld xmlns:p14="http://schemas.microsoft.com/office/powerpoint/2010/main" ', 1)
    xml = re.sub(r'<p:transition.*?</p:transition>', '', xml, flags=re.S)
    xml = re.sub(r'<p:timing>.*?</p:timing>', '', xml, flags=re.S)
    add = timing(SPEC[i], idx)
    assert '</p:clrMapOvr>' in xml
    xml = xml.replace('</p:clrMapOvr>', '</p:clrMapOvr>' + add, 1)
    files[sn] = xml.encode('utf8')

# Poster: JPEG-Daten mit .png-Endung -> .jpeg umbenennen
ren = {}
for n in list(files):
    if n.startswith('ppt/media/') and n.endswith('.png') and files[n][:3] == b'\xff\xd8\xff':
        new = n[:-4] + '.jpeg'; files[new] = files.pop(n); ren[os.path.basename(n)] = os.path.basename(new)
if ren:
    for n in list(files):
        if n.endswith('.rels'):
            t = files[n].decode('utf8'); t2 = t
            for a, b in ren.items(): t2 = t2.replace('/' + a + '"', '/' + b + '"')
            if t2 != t: files[n] = t2.encode('utf8')
    ct = files['[Content_Types].xml'].decode('utf8')
    if 'Extension="jpeg"' not in ct:
        ct = ct.replace('<Default Extension="xml"', '<Default Extension="jpeg" ContentType="image/jpeg"/><Default Extension="xml"', 1)
    files['[Content_Types].xml'] = ct.encode('utf8')

# Schriften einbetten
rels = files['ppt/_rels/presentation.xml.rels'].decode('utf8')
pres = files['ppt/presentation.xml'].decode('utf8')
ct = files['[Content_Types].xml'].decode('utf8')
efl = []; n = 0
for face, styles in FONTS:
    parts = []
    for st in ('regular', 'bold', 'italic', 'boldItalic'):
        if st not in styles: continue
        n += 1
        part = f'ppt/fonts/font{n}.fntdata'
        files[part] = eot(os.path.join(HERE, 'fonts', styles[st]))
        rid = f'rIdFont{n}'
        rels = rels.replace('</Relationships>', f'<Relationship Id="{rid}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/font" Target="fonts/font{n}.fntdata"/></Relationships>')
        parts.append(f'<p:{st} r:id="{rid}"/>')
    efl.append(f'<p:embeddedFont><p:font typeface="{face}" pitchFamily="{49 if "Mono" in face else 2}" charset="0"/>{"".join(parts)}</p:embeddedFont>')
if 'Extension="fntdata"' not in ct:
    ct = ct.replace('<Default Extension="xml"', '<Default Extension="fntdata" ContentType="application/x-fontdata"/><Default Extension="xml"', 1)
m = re.search(r'<p:notesSz[^>]*/>', pres); assert m
pres = pres[:m.end()] + '<p:embeddedFontLst>' + ''.join(efl) + '</p:embeddedFontLst>' + pres[m.end():]
pres = re.sub(r'<p:presentation ', '<p:presentation embedTrueTypeFonts="1" ', pres, count=1)
files['ppt/_rels/presentation.xml.rels'] = rels.encode('utf8')
files['ppt/presentation.xml'] = pres.encode('utf8')
files['[Content_Types].xml'] = ct.encode('utf8')

order = ['[Content_Types].xml'] + [x for x in files if x != '[Content_Types].xml' and not x.endswith('/')]
with zipfile.ZipFile(DST, 'w') as z:
    for nme in order:
        comp = zipfile.ZIP_STORED if nme.endswith(('.mp4', '.jpeg', '.png', '.fntdata')) else zipfile.ZIP_DEFLATED
        z.writestr(nme, files[nme], compress_type=comp)
print('fertig:', DST, len(slides), 'Folien,', sum(1 for s in SPEC if s['video']), 'mit Übergangsvideo,', f'{os.path.getsize(DST) / 1e6:.1f} MB')
