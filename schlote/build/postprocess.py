"""Post-Processing für deck_raw.pptx:
- Morph-/Fade-Übergänge (mc:AlternateContent, p159:morph mit Fallback)
- Eingangsanimationen (<p:timing>) aus deck_raw.anim.json
- Eingebettete Schriften (EOT in ppt/fonts/*.fntdata + p:embeddedFontLst)
Aufruf: python3 postprocess.py deck_raw.pptx deck_final.pptx
"""
import json, re, struct, sys, zipfile, os
from fontTools.ttLib import TTFont

SRC, DST = sys.argv[1], sys.argv[2]
SPEC = json.load(open(SRC.replace('.pptx', '.anim.json')))
HERE = os.path.dirname(os.path.abspath(__file__))

# ---------------------------------------------------------------- Animationen
class Ids:
    def __init__(self): self.n = 2
    def __call__(self): self.n += 1; return self.n

def tgt(spid): return f'<p:tgtEl><p:spTgt spid="{spid}"/></p:tgtEl>'
def set_vis(ids, spid):
    return (f'<p:set><p:cBhvr><p:cTn id="{ids()}" dur="1" fill="hold"><p:stCondLst><p:cond delay="0"/></p:stCondLst></p:cTn>'
            f'{tgt(spid)}<p:attrNameLst><p:attrName>style.visibility</p:attrName></p:attrNameLst></p:cBhvr><p:to><p:strVal val="visible"/></p:to></p:set>')
def anim_effect(ids, spid, dur, flt):
    return f'<p:animEffect transition="in" filter="{flt}"><p:cBhvr><p:cTn id="{ids()}" dur="{dur}"/>{tgt(spid)}</p:cBhvr></p:animEffect>'
def anim_prop(ids, spid, dur, attr, v0, v1):
    return (f'<p:anim calcmode="lin" valueType="num"><p:cBhvr><p:cTn id="{ids()}" dur="{dur}" fill="hold"/>{tgt(spid)}'
            f'<p:attrNameLst><p:attrName>{attr}</p:attrName></p:attrNameLst></p:cBhvr><p:tavLst>'
            f'<p:tav tm="0"><p:val><p:strVal val="{v0}"/></p:val></p:tav><p:tav tm="100000"><p:val><p:strVal val="{v1}"/></p:val></p:tav></p:tavLst></p:anim>')

FX = {  # name: (presetID, subtype, builder)
    'fade':   (10, 0,  lambda i, s, d: set_vis(i, s) + anim_effect(i, s, d, 'fade')),
    'wipe':   (22, 8,  lambda i, s, d: set_vis(i, s) + anim_effect(i, s, d, 'wipe(right)')),
    'wipeup': (22, 4,  lambda i, s, d: set_vis(i, s) + anim_effect(i, s, d, 'wipe(up)')),
    'float':  (42, 0,  lambda i, s, d: set_vis(i, s) + anim_effect(i, s, d, 'fade')
               + anim_prop(i, s, d, 'ppt_x', '#ppt_x', '#ppt_x') + anim_prop(i, s, d, 'ppt_y', '#ppt_y+.06', '#ppt_y')),
    'zoom':   (53, 16, lambda i, s, d: set_vis(i, s) + anim_prop(i, s, d, 'ppt_w', '0', '#ppt_w')
               + anim_prop(i, s, d, 'ppt_h', '0', '#ppt_h') + anim_effect(i, s, d, 'fade')),
    'stamp':  (53, 16, lambda i, s, d: set_vis(i, s) + anim_prop(i, s, d, 'ppt_w', '#ppt_w*2.6', '#ppt_w')
               + anim_prop(i, s, d, 'ppt_h', '#ppt_h*2.6', '#ppt_h') + anim_effect(i, s, int(d * .6), 'fade')),
}

def shape_index(xml):
    """name -> (id, kind) ; kind in sp|pic|graphicFrame"""
    out = {}
    for m in re.finditer(r'<p:(sp|pic|graphicFrame)>\s*<p:nv\w+Pr>\s*<p:cNvPr id="(\d+)" name="([^"]*)"', xml):
        name = (m.group(3).replace('&amp;', '&').replace('&quot;', '"').replace('&lt;', '<').replace('&gt;', '>'))
        out[name] = (int(m.group(2)), m.group(1))
    return out

def expand(effects, idx):
    res = []
    for e in effects:
        if e['name'].endswith('*'):
            pre = e['name'][:-1]
            names = sorted([n for n in idx if re.fullmatch(re.escape(pre) + r'\d+', n)], key=lambda n: int(n[len(pre):]))
            for k, n in enumerate(names):
                res.append(dict(e, name=n, delay=e.get('delay', 0) if k == 0 else e.get('cascade', 10), click=e['click'] and k == 0))
        else:
            res.append(e)
    return res

def build_timing(effects, idx, slide_no):
    effects = [e for e in expand(effects, idx) if e['name'] in idx]
    missing = [e['name'] for e in expand(effects, idx) if e['name'] not in idx]
    if not effects: return ''
    groups = []
    for e in effects:
        if e['click'] or not groups: groups.append([e])
        else: groups[-1].append(e)
    ids = Ids()
    gx = []
    used = {}
    for gi, g in enumerate(groups):
        auto = gi == 0 and not g[0]['click']
        cond = '<p:cond delay="indefinite"/>' + ('<p:cond evt="onBegin" delay="0"><p:tn val="2"/></p:cond>' if auto else '')
        gid, gid2 = ids(), ids()
        t = 0; inner = []
        for k, e in enumerate(g):
            t = (e.get('delay', 0) if k == 0 else t + e.get('delay', 0))
            spid, kind = idx[e['name']]
            pid, sub, fn = FX[e['fx']]
            node = ('afterEffect' if auto else 'clickEffect') if k == 0 else 'withEffect'
            used[spid] = kind
            eid = ids()
            body = fn(ids, spid, int(e.get('dur', 600)))
            inner.append(f'<p:par><p:cTn id="{eid}" presetID="{pid}" presetClass="entr" presetSubtype="{sub}" fill="hold" grpId="0" nodeType="{node}">'
                         f'<p:stCondLst><p:cond delay="{t}"/></p:stCondLst><p:childTnLst>{body}</p:childTnLst></p:cTn></p:par>')
        gx.append(f'<p:par><p:cTn id="{gid}" fill="hold"><p:stCondLst>{cond}</p:stCondLst><p:childTnLst>'
                  f'<p:par><p:cTn id="{gid2}" fill="hold"><p:stCondLst><p:cond delay="0"/></p:stCondLst><p:childTnLst>{"".join(inner)}</p:childTnLst></p:cTn></p:par>'
                  f'</p:childTnLst></p:cTn></p:par>')
    bld = ''.join(f'<p:bldP spid="{s}" grpId="0" animBg="1"/>' if k == 'sp' else
                  (f'<p:bldGraphic spid="{s}" grpId="0"><p:bldAsOne/></p:bldGraphic>' if k == 'graphicFrame' else '')
                  for s, k in sorted(used.items()))
    return ('<p:timing><p:tnLst><p:par><p:cTn id="1" dur="indefinite" restart="never" nodeType="tmRoot"><p:childTnLst>'
            '<p:seq concurrent="1" nextAc="seek"><p:cTn id="2" dur="indefinite" nodeType="mainSeq"><p:childTnLst>'
            + ''.join(gx) +
            '</p:childTnLst></p:cTn><p:prevCondLst><p:cond evt="onPrev" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:prevCondLst>'
            '<p:nextCondLst><p:cond evt="onNext" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:nextCondLst></p:seq>'
            '</p:childTnLst></p:cTn></p:par></p:tnLst>' + (f'<p:bldLst>{bld}</p:bldLst>' if bld else '') + '</p:timing>')

def build_transition(t):
    dur = int(t.get('dur', 1500))
    if t['type'] == 'morph':
        return ('<mc:AlternateContent xmlns:mc="http://schemas.openxmlformats.org/markup-compatibility/2006">'
                '<mc:Choice xmlns:p159="http://schemas.microsoft.com/office/powerpoint/2015/09/main" Requires="p159">'
                f'<p:transition spd="slow" p14:dur="{dur}"><p159:morph option="byObject"/></p:transition></mc:Choice>'
                '<mc:Fallback><p:transition spd="slow"><p:fade/></p:transition></mc:Fallback></mc:AlternateContent>')
    return ('<mc:AlternateContent xmlns:mc="http://schemas.openxmlformats.org/markup-compatibility/2006">'
            '<mc:Choice xmlns:p14="http://schemas.microsoft.com/office/powerpoint/2010/main" Requires="p14">'
            f'<p:transition spd="slow" p14:dur="{dur}"><p:fade thruBlk="1"/></p:transition></mc:Choice>'
            '<mc:Fallback><p:transition spd="slow"><p:fade thruBlk="1"/></p:transition></mc:Fallback></mc:AlternateContent>')

# ---------------------------------------------------------------- Schriften (EOT)
def eot(path):
    ttf = open(path, 'rb').read(); f = TTFont(path); os2 = f['OS/2']; head = f['head']; nm = f['name']
    def name(i):
        r = nm.getName(i, 3, 1, 0x409) or nm.getName(i, 1, 0, 0)
        return str(r).encode('utf-16-le')
    p = os2.panose
    panose = bytes([p.bFamilyType, p.bSerifStyle, p.bWeight, p.bProportion, p.bContrast, p.bStrokeVariation, p.bArmStyle, p.bLetterForm, p.bMidline, p.bXHeight])
    italic = 1 if (os2.fsSelection & 1) else 0
    def s(b): return struct.pack('<H', len(b)) + b
    body = (panose + struct.pack('<BBIHH', 1, italic, os2.usWeightClass, os2.fsType, 0x504C)
            + struct.pack('<4I', os2.ulUnicodeRange1, os2.ulUnicodeRange2, os2.ulUnicodeRange3, os2.ulUnicodeRange4)
            + struct.pack('<2I', getattr(os2, 'ulCodePageRange1', 0), getattr(os2, 'ulCodePageRange2', 0))
            + struct.pack('<I', head.checkSumAdjustment) + struct.pack('<4I', 0, 0, 0, 0) + struct.pack('<H', 0)
            + s(name(1)) + struct.pack('<H', 0) + s(name(2)) + struct.pack('<H', 0) + s(name(5)) + struct.pack('<H', 0)
            + s(name(4)) + struct.pack('<H', 0) + s(b''))
    hdr_len = 16 + len(body)
    return struct.pack('<IIII', hdr_len + len(ttf), len(ttf), 0x00020001, 0) + body + ttf

FONTS = [  # typeface, {style: file}
    ('Big Shoulders Display Black', {'regular': 'BigShoulders-900.ttf'}),
    ('IM FELL English', {'regular': 'Fell-Regular.ttf', 'italic': 'Fell-Italic.ttf'}),
    ('IBM Plex Mono', {'regular': 'PlexMono-Regular.ttf', 'italic': 'PlexMono-Italic.ttf'}),
    ('IBM Plex Mono SemiBold', {'regular': 'PlexMono-SemiBold.ttf'}),
]

# ---------------------------------------------------------------- Zusammenbau
zin = zipfile.ZipFile(SRC)
files = {n: zin.read(n) for n in zin.namelist()}
slides = sorted([n for n in files if re.fullmatch(r'ppt/slides/slide\d+\.xml', n)], key=lambda n: int(re.findall(r'\d+', n)[0]))
assert len(slides) == len(SPEC['anim']), (len(slides), len(SPEC['anim']))
report = []
for i, sn in enumerate(slides):
    xml = files[sn].decode('utf8')
    idx = shape_index(xml)
    missing = [e['name'] for e in SPEC['anim'][i] if not e['name'].endswith('*') and e['name'] not in idx]
    if missing: report.append(f'Folie {i+1}: fehlende Ziele {missing}')
    if 'xmlns:p14=' not in xml[:600]:
        xml = xml.replace('<p:sld ', '<p:sld xmlns:p14="http://schemas.microsoft.com/office/powerpoint/2010/main" ', 1)
    add = build_transition(SPEC['trans'][i]) + build_timing(SPEC['anim'][i], idx, i + 1)
    assert '</p:clrMapOvr>' in xml
    xml = xml.replace('</p:clrMapOvr>', '</p:clrMapOvr>' + add, 1)
    files[sn] = xml.encode('utf8')

# Schriften einbetten
rels = files['ppt/_rels/presentation.xml.rels'].decode('utf8')
pres = files['ppt/presentation.xml'].decode('utf8')
ct = files['[Content_Types].xml'].decode('utf8')
efl = []
n = 0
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

order = ['[Content_Types].xml'] + [n for n in zin.namelist() if n != '[Content_Types].xml'] + [n for n in files if n not in zin.namelist()]
with zipfile.ZipFile(DST, 'w', zipfile.ZIP_DEFLATED) as z:
    for nme in order:
        z.writestr(nme, files[nme])
print('\n'.join(report) or 'alle Animationsziele gefunden')
print('fertig:', DST, len(slides), 'Folien')
