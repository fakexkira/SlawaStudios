# Sprechzettel aus den Folien-Notizen -> sprechzettel.html (wird per Playwright zu PDF gedruckt)
import re, html, sys, zipfile
from lxml import etree
deck = sys.argv[1] if len(sys.argv) > 1 else 'deck_test.pptx'
z = zipfile.ZipFile(deck)
A = 'http://schemas.openxmlformats.org/drawingml/2006/main'; Pn = 'http://schemas.openxmlformats.org/presentationml/2006/main'; Rn = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships'
pres = etree.fromstring(z.read('ppt/presentation.xml')); rels = etree.fromstring(z.read('ppt/_rels/presentation.xml.rels'))
rmap = {r.get('Id'): r.get('Target') for r in rels}
slides = [rmap[s.get('{%s}id' % Rn)] for s in pres.find('{%s}sldIdLst' % Pn)]
out, cur = [], ''
for i, sp in enumerate(slides, 1):
    sx = etree.fromstring(z.read('ppt/' + sp)); title = ''
    for t in sx.iter('{%s}t' % A):
        v = (t.text or '').strip()
        if len(v) > 3 and not re.fullmatch(r'[\d ·]+|[IVX ·A-ZÄÖÜ]+', v): title = v; break
    srels = etree.fromstring(z.read('ppt/slides/_rels/' + sp.split('/')[-1] + '.rels'))
    nt = [r.get('Target') for r in srels if r.get('Type').endswith('/notesSlide')]
    note = ''
    if nt:
        nx = etree.fromstring(z.read('ppt/notesSlides/' + nt[0].split('/')[-1]))
        paras = [''.join(t.text or '' for t in p.iter('{%s}t' % A)) for p in nx.iter('{%s}p' % A)]
        note = '\n'.join(p for p in paras if p.strip() and not re.fullmatch(r'\d+', p.strip()))
    m = re.match(r'\[(SPRECHER [ABC][^\]]*)\]', note)
    if m: cur = m.group(1)
    body = html.escape(re.sub(r'^\[SPRECHER [^\]]*\]\s*', '', note))
    body = re.sub(r'\((Klick[^)]*)\)', r'<b class="k">▶ \1</b>', body).replace('\n', '<br>')
    out.append(f'<section><div class="h"><span class="n">{i:02d}</span><span class="t">{html.escape(title)}</span><span class="s">{cur}</span></div><p>{body}</p></section>')
doc = f'''<!doctype html><html><head><meta charset="utf-8"><style>
@font-face{{font-family:BS;src:url(/fonts/BigShoulders-900.ttf)}}@font-face{{font-family:Fell;src:url(/fonts/Fell-Regular.ttf)}}@font-face{{font-family:MonoB;src:url(/fonts/PlexMono-SemiBold.ttf)}}@font-face{{font-family:Mono;src:url(/fonts/PlexMono-Regular.ttf)}}
body{{font-family:Fell;font-size:11.5pt;line-height:1.42;color:#1e1b17}}
h1{{font-family:BS;font-size:40pt;margin:0 0 2mm}} .sub{{font-family:Mono;font-size:9pt;color:#8a8275;letter-spacing:2pt;margin-bottom:8mm}}
section{{break-inside:avoid;border-top:1px solid #d8d0c0;padding:3mm 0 2mm}} .h{{display:flex;gap:4mm;align-items:baseline;font-family:MonoB;font-size:9pt;letter-spacing:1pt}}
.n{{color:#c4271c}} .t{{flex:1;text-transform:uppercase}} .s{{color:#8a8275}} p{{margin:1.5mm 0 0}} b.k{{font-family:MonoB;font-weight:normal;font-size:8.5pt;color:#c4271c}}
</style></head><body><h1>Im Schatten der Schlote</h1><div class="sub">SPRECHZETTEL · {len(slides)} FOLIEN · A: EINSTIEG &amp; TEIL I · B: TEIL II · C: TEIL III · FINALE GETEILT</div>{''.join(out)}</body></html>'''
open('sprechzettel.html', 'w').write(doc); print(len(slides), 'Folien')
