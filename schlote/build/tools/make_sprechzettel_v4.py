# Sprechzettel v4 aus build_v4.js (Notizen mit v3-Anpassungen) -> sprechzettel_v4.html, danach PDF per Playwright
import html, json, re, subprocess
S = json.loads(subprocess.check_output(['node', 'build_v4.js', 'notes']))
SP = {'A': 'SPRECHER A', 'B': 'SPRECHER B', 'C': 'SPRECHER C'}
out = []
for i, s in enumerate(S, 1):
    note = s.get('notes', '')
    m = re.match(r'\[(SPRECHER [ABC][^\]]*)\]', note)
    who = m.group(1) if m else SP.get(s.get('sp', ''), '')
    body = html.escape(re.sub(r'^\[SPRECHER [^\]]*\]\s*', '', note))
    body = re.sub(r'\((Klick[^)]*)\)', r'<b class="k">▶ \1</b>', body).replace('\n', '<br>')
    scene = ' · '.join(x for x in [s.get('place', ''), s.get('time', '')] if x)
    sub = html.escape(s.get('sub', ''))
    out.append(f'<section><div class="h"><span class="n">{i:02d}</span><span class="t">{html.escape(scene)}</span><span class="s">{who}</span></div>'
               + (f'<div class="u">Untertitel: „{sub}“</div>' if sub else '') + f'<p>{body}</p></section>')
out.append(f'<section><div class="h"><span class="n">{len(S)+1:02d}</span><span class="t">QUELLEN</span><span class="s">ALLE</span></div><p>Quellenfolie – stehen lassen, während Fragen beantwortet werden.</p></section>')
n = len(S) + 1
doc = f'''<!doctype html><html><head><meta charset="utf-8"><style>
@page{{size:A4;margin:16mm 17mm}}
@font-face{{font-family:BS;src:url(fonts/BigShoulders-900.ttf)}}@font-face{{font-family:Fell;src:url(fonts/Fell-Regular.ttf)}}@font-face{{font-family:FellI;src:url(fonts/Fell-Italic.ttf)}}@font-face{{font-family:MonoB;src:url(fonts/PlexMono-SemiBold.ttf)}}@font-face{{font-family:Mono;src:url(fonts/PlexMono-Regular.ttf)}}
body{{font-family:Fell;font-size:11.5pt;line-height:1.42;color:#1e1b17}}
h1{{font-family:BS;font-size:40pt;margin:0 0 2mm}} .sub{{font-family:Mono;font-size:9pt;color:#8a8275;letter-spacing:2pt;margin-bottom:4mm}}
.how{{font-family:Mono;font-size:8.5pt;color:#4a443b;border:1px solid #d8d0c0;padding:3mm;margin-bottom:6mm;line-height:1.5}}
section{{break-inside:avoid;border-top:1px solid #d8d0c0;padding:3mm 0 2mm}} .h{{display:flex;gap:4mm;align-items:baseline;font-family:MonoB;font-size:9pt;letter-spacing:1pt}}
.n{{color:#c4271c}} .t{{flex:1;text-transform:uppercase}} .s{{color:#8a8275}} p{{margin:1.5mm 0 0}} .u{{font-family:FellI;font-size:10pt;color:#6b6457;margin-top:1mm}}
b.k{{font-family:MonoB;font-weight:normal;font-size:8.5pt;color:#c4271c}}
</style></head><body><h1>Im Schatten der Schlote</h1><div class="sub">SPRECHZETTEL · {n} FOLIEN · A: PROLOG &amp; TEIL I · B: TEIL II · C: TEIL III · FINALE GETEILT</div>
<div class="how">Jeder Klick startet den Übergang: eine ruhige, lautlose Kamerafahrt (2–3 Sekunden), die aus dem Rauch ins nächste Bild gleitet, danach steht das Bild still und die Texte schlagen ein. Erst sprechen, wenn das Bild steht. Weiterklicken erst, wenn ihr fertig gesprochen habt. Nur auf den Urteils-Folien gibt es zusätzliche Klicks für die Stempel (rot markiert).</div>
{''.join(out)}</body></html>'''
open('sprechzettel_v4.html', 'w').write(doc); print(n, 'Folien')
