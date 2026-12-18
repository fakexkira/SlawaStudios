# Erzeugt Text-Texturen (Plakate, Schilder, Papiere) für die Blender-Szenen. Läuft mit System-Python (PIL).
import os, sys, random, math
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageChops

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
os.makedirs(OUT, exist_ok=True)
FD = os.path.expanduser('~/.fonts/')
def F(name, size): return ImageFont.truetype(FD + name, size)
BIG = 'BigShoulders-900.ttf'; FELL = 'Fell-Regular.ttf'; FELLI = 'Fell-Italic.ttf'; MONO = 'PlexMono-Regular.ttf'; MONOB = 'PlexMono-SemiBold.ttf'


def paper(w, h, base=(214, 198, 160), seed=0, grime=0.5, torn=True):
    r = random.Random(seed)
    im = Image.new('RGB', (w, h), base)
    # Flecken
    noise = Image.effect_noise((w // 4, h // 4), 60).resize((w, h), Image.BICUBIC)
    im = ImageChops.multiply(im, Image.merge('RGB', [noise.point(lambda v: 255 - int((255 - v) * grime * 0.8))] * 3))
    d = ImageDraw.Draw(im)
    for _ in range(int(14 * grime)):
        x, y, rad = r.randint(0, w), r.randint(0, h), r.randint(w // 30, w // 8)
        k = r.uniform(0.78, 0.93); c = tuple(int(v * k) for v in base)
        d.ellipse((x - rad, y - rad, x + rad, y + rad), fill=c)
    im = im.filter(ImageFilter.GaussianBlur(w / 300))
    grain = Image.effect_noise((w, h), 25).convert('RGB')
    im = ImageChops.multiply(im, grain.point(lambda v: 200 + v // 5))
    a = Image.new('L', (w, h), 255)
    if torn:
        da = ImageDraw.Draw(a)
        for side in range(4):
            for i in range(0, w if side < 2 else h, 7):
                k = r.randint(0, int(w * 0.012) + 2)
                if side == 0: da.rectangle((i, 0, i + 7, k), fill=0)
                if side == 1: da.rectangle((i, h - k, i + 7, h), fill=0)
                if side == 2: da.rectangle((0, i, k, i + 7), fill=0)
                if side == 3: da.rectangle((w - k, i, w, i + 7), fill=0)
        if r.random() < 0.7:  # abgerissene Ecke
            cx = r.choice([0, w]); cy = r.choice([0, h]); s = r.randint(w // 8, w // 4)
            da.polygon([(cx, cy), (abs(cx - s), cy), (cx, abs(cy - s))], fill=0)
    im.putalpha(a)
    return im


def center(d, y, text, font, w, fill=(25, 20, 16), spacing=0):
    bb = d.textbbox((0, 0), text, font=font)
    d.text(((w - (bb[2] - bb[0])) / 2 - bb[0], y), text, font=font, fill=fill)
    return y + (bb[3] - bb[1])


def fit(d, text, fname, maxw, start):
    s = start
    while s > 10:
        f = F(fname, s)
        if d.textbbox((0, 0), text, font=f)[2] <= maxw: return f
        s -= 2
    return F(fname, s)


def poster(fn, lines, size=(900, 1300), seed=0, base=(214, 198, 160), ink=(25, 20, 16), accent=(140, 28, 22)):
    w, h = size
    im = paper(w, h, base=base, seed=seed)
    d = ImageDraw.Draw(im)
    y = int(h * 0.05)
    for (txt, font, sz, col, gap) in lines:
        if txt == '---':
            d.line((w * 0.12, y + gap // 2, w * 0.88, y + gap // 2), fill=ink, width=5); y += gap; continue
        f = fit(d, txt, font, int(w * 0.86), sz)
        y = center(d, y, txt, f, w, fill=accent if col == 'a' else ink) + gap
    # Druckunregelmäßigkeit
    im = im.filter(ImageFilter.GaussianBlur(0.6))
    im.save(os.path.join(OUT, fn))


poster('poster_1810.png', [
    ('COTTON SPINNERS', BIG, 120, 'i', 18), ('---', None, 0, 'i', 30), ('STRIKE!', BIG, 300, 'a', 20),
    ('FOR A JUST WAGE', FELL, 80, 'i', 30), ('Manchester, 1810', FELLI, 60, 'i', 50),
    ('No Spinner shall return', FELL, 56, 'i', 8), ('to the Mill until the', FELL, 56, 'i', 8), ('Masters agree.', FELL, 56, 'i', 40),
    ('---', None, 0, 'i', 30), ('UNITY IS STRENGTH', BIG, 90, 'a', 0)], seed=1, base=(206, 190, 150))
poster('poster_1819.png', [
    ('GREAT MEETING', BIG, 140, 'i', 10), ('ST. PETER\'S FIELD', BIG, 120, 'a', 26), ('---', None, 0, 'i', 24),
    ('Monday, 16th August 1819', FELL, 70, 'i', 30), ('REFORM', BIG, 260, 'i', 60), ('UNIVERSAL SUFFRAGE', BIG, 90, 'a', 40),
    ('Mr. HUNT will address', FELL, 60, 'i', 6), ('the Meeting', FELL, 60, 'i', 50), ('---', None, 0, 'i', 30),
    ('PEACE  ·  ORDER', BIG, 100, 'i', 0)], seed=2, base=(220, 205, 168))
poster('poster_1838.png', [
    ('THE', FELL, 80, 'i', 0), ('PEOPLE\'S', BIG, 220, 'i', 0), ('CHARTER', BIG, 260, 'a', 24), ('---', None, 0, 'i', 26),
    ('1838', BIG, 120, 'i', 26), ('1. A Vote for every Man', FELL, 54, 'i', 10), ('2. The Ballot', FELL, 54, 'i', 10),
    ('3. No Property Qualification', FELL, 54, 'i', 10), ('4. Payment of Members', FELL, 54, 'i', 10),
    ('5. Equal Constituencies', FELL, 54, 'i', 10), ('6. Annual Parliaments', FELL, 54, 'i', 30), ('---', None, 0, 'i', 20),
    ('SIGN THE PETITION', BIG, 100, 'a', 0)], seed=3, base=(212, 200, 170))
poster('poster_1842.png', [
    ('GENERAL', BIG, 240, 'a', 0), ('STRIKE', BIG, 300, 'a', 20), ('---', None, 0, 'i', 26),
    ('AUGUST 1842', BIG, 120, 'i', 30), ('Pull the Plugs!', FELLI, 90, 'i', 20),
    ('No Work until the', FELL, 64, 'i', 8), ('Charter is the Law', FELL, 64, 'i', 8), ('of the Land.', FELL, 64, 'i', 40),
    ('---', None, 0, 'i', 30), ('A FAIR DAY\'S WAGE', BIG, 90, 'i', 4), ('FOR A FAIR DAY\'S WORK', BIG, 90, 'i', 0)], seed=4, base=(200, 186, 150))
# Füllplakate (Anzeigen, Steckbriefe)
poster('poster_a.png', [('NOTICE', BIG, 200, 'i', 20), ('---', None, 0, 'i', 20), ('Hands wanted', FELL, 90, 'i', 10),
                        ('at the', FELL, 70, 'i', 10), ('NEW MILL', BIG, 160, 'a', 20), ('Children above eight', FELL, 64, 'i', 8),
                        ('years of age', FELL, 64, 'i', 40), ('Apply at the Gate', FELLI, 70, 'i', 0)], size=(700, 1000), seed=5)
poster('poster_b.png', [('SALE', BIG, 220, 'a', 20), ('of', FELLI, 80, 'i', 10), ('BANKRUPT STOCK', BIG, 110, 'i', 20),
                        ('---', None, 0, 'i', 20), ('Cotton Twist', FELL, 70, 'i', 10), ('& Calicoes', FELL, 70, 'i', 30),
                        ('by Auction', FELLI, 80, 'i', 0)], size=(700, 900), seed=6, base=(190, 180, 150))
poster('poster_c.png', [('CHOLERA', BIG, 220, 'a', 20), ('---', None, 0, 'i', 20), ('BOARD OF HEALTH', BIG, 90, 'i', 20),
                        ('Avoid', FELL, 70, 'i', 8), ('Intemperance', FELL, 70, 'i', 8), ('and Bad Air', FELL, 70, 'i', 0)], size=(700, 900), seed=7, base=(225, 215, 185))


def sign(fn, text, size=(1400, 260), bg=(18, 22, 20), fg=(222, 214, 190), font=BIG, sub=None):
    w, h = size
    im = Image.new('RGB', (w, h), bg); d = ImageDraw.Draw(im)
    d.rectangle((10, 10, w - 10, h - 10), outline=fg, width=6)
    f = fit(d, text, font, int(w * 0.9), int(h * 0.62))
    bb = d.textbbox((0, 0), text, font=f)
    y = (h - (bb[3] - bb[1])) / 2 - bb[1] - (h * 0.08 if sub else 0)
    d.text(((w - (bb[2] - bb[0])) / 2 - bb[0], y), text, font=f, fill=fg)
    if sub:
        f2 = F(MONO, int(h * 0.13)); center(d, h * 0.72, sub, f2, w, fill=fg)
    n = Image.effect_noise((w, h), 40).convert('RGB')
    im = ImageChops.multiply(im, n.point(lambda v: 190 + v // 4))
    im.save(os.path.join(OUT, fn))


sign('sign_ancoats.png', 'POLLARD STREET', sub='ANCOATS')
sign('sign_broad.png', 'BROAD STREET', sub='GOLDEN SQUARE · SOHO')
sign('sign_mill.png', 'MURRAY BROTHERS', size=(2400, 300), bg=(30, 22, 18), sub='COTTON SPINNERS · 1798')
print('ok', sorted(os.listdir(OUT)))


# ================================================================ Schreibtisch-Papiere
INK = (52, 32, 20)
def write_lines(d, x, y, lines, font, lh, fill=INK, maxw=None, jitter=0, seed=0):
    r = random.Random(seed)
    for ln in lines:
        d.text((x + r.uniform(-jitter, jitter), y), ln, font=font, fill=fill); y += lh
    return y


def notebook():
    w, h = 2400, 1600
    im = Image.new('RGB', (w, h), (0, 0, 0))
    for side in (0, 1):
        pg = paper(w // 2 - 20, h - 40, base=(222, 208, 172), seed=20 + side, grime=0.35, torn=False).convert('RGB')
        d = ImageDraw.Draw(pg)
        for k in range(18):
            d.line((60, 220 + k * 72, pg.width - 60, 220 + k * 72), fill=(170, 160, 140), width=2)
        im.paste(pg, (10 + side * (w // 2 + 10), 20))
    d = ImageDraw.Draw(im)
    fi = F(FELLI, 64); fr = F(FELL, 58); fb = F(FELL, 92)
    d.text((110, 90), 'Manchester, 1844.', font=fi, fill=INK)
    y = 230
    for num, txt in (('I.', ['Die Gesellschaft spaltet sich', 'in zwei feindliche Lager.']), ('II.', ['Die Arbeiter werden', 'immer ärmer.']), ('III.', ['Die Revolution kommt –', 'zuerst in England.'])):
        d.text((110, y), num, font=fb, fill=(120, 30, 22)); y2 = write_lines(d, 260, y + 8, txt, fi, 72, seed=len(txt)); y = y2 + 60
    d.text((1330, 130), 'Beobachtungen', font=fb, fill=INK)
    notes = ['Ancoats: 16 Menschen in einem Keller.', 'Ein Abort für über 100 Bewohner.', 'Kinder an den Maschinen, 12–14 Std.',
             'Irk: schwarz, stinkend, voller Unrat.', 'Little Ireland: 4.000 Menschen.', 'Die Fabrikanten wohnen draußen,', 'in Villen mit Gärten. Sie sehen nichts.']
    write_lines(d, 1330, 300, notes, F(FELLI, 52), 74, seed=3)
    # Tintenklecks + Skizze eines Schlots
    d.ellipse((2050, 1250, 2130, 1310), fill=(40, 24, 16)); d.ellipse((2120, 1290, 2140, 1305), fill=(40, 24, 16))
    d.line((1500, 1450, 1500, 1050), fill=INK, width=6); d.line((1540, 1450, 1530, 1050), fill=INK, width=6)
    for k in range(6): d.arc((1480 + k * 40, 930 - k * 25, 1640 + k * 55, 1040 - k * 20), 180, 360, fill=INK, width=4)
    im.save(os.path.join(OUT, 'notebook.png'))


def envelope(fn, name, addr, place, date, seed, stamp_col=(150, 40, 30)):
    w, h = 1400, 820
    im = paper(w, h, base=(214, 196, 160), seed=seed, grime=0.5, torn=False).convert('RGB')
    d = ImageDraw.Draw(im)
    write_lines(d, 330, 300, [name] + addr, F(FELLI, 72), 96, seed=seed)
    cx, cy = 1180, 190
    d.ellipse((cx - 150, cy - 150, cx + 150, cy + 150), outline=(30, 30, 40), width=8)
    d.ellipse((cx - 112, cy - 112, cx + 112, cy + 112), outline=(30, 30, 40), width=4)
    center_txt = F(BIG, 64); f2 = F(MONOB, 40)
    bb = d.textbbox((0, 0), place, font=center_txt); d.text((cx - (bb[2] - bb[0]) / 2, cy - 70), place, font=center_txt, fill=(30, 30, 40))
    bb = d.textbbox((0, 0), date, font=f2); d.text((cx - (bb[2] - bb[0]) / 2, cy + 20), date, font=f2, fill=(30, 30, 40))
    for k in range(5): d.line((cx - 420, cy - 60 + k * 30, cx - 170, cy - 60 + k * 30), fill=(30, 30, 40), width=6)
    d.rectangle((60, 60, 240, 270), fill=stamp_col); d.rectangle((75, 75, 225, 255), outline=(230, 210, 170), width=4)
    im = im.rotate(0); im.save(os.path.join(OUT, fn))


def title_page():
    w, h = 1100, 1600
    im = paper(w, h, base=(226, 214, 184), seed=31, grime=0.3, torn=False).convert('RGB')
    d = ImageDraw.Draw(im)
    y = 140
    for txt, f, gap in (('Die Lage', F(FELL, 110), 10), ('der', F(FELLI, 70), 10), ('arbeitenden Klasse', F(FELL, 96), 10), ('in England.', F(FELL, 96), 70),
                        ('Nach eigner Anschauung', F(FELLI, 58), 6), ('und authentischen Quellen', F(FELLI, 58), 90), ('von', F(FELLI, 52), 34),
                        ('Friedrich Engels.', F(FELL, 80), 220), ('Leipzig,', F(FELL, 60), 6), ('Druck und Verlag von Otto Wigand.', F(FELL, 50), 20), ('1845.', F(FELL, 70), 0)):
        y = center(d, y, txt, f, w, fill=(30, 24, 18)) + gap
        if txt == 'in England.': d.line((420, y - 38, 680, y - 38), fill=(30, 24, 18), width=3)   # Zierlinie unter dem Titel
    im.save(os.path.join(OUT, 'titelblatt.png'))
    c = Image.new('RGB', (1100, 1600), (58, 38, 28)); d = ImageDraw.Draw(c)
    n = Image.effect_noise((1100, 1600), 30).convert('RGB'); c = ImageChops.multiply(c, n.point(lambda v: 200 + v // 5)); d = ImageDraw.Draw(c)
    d.rectangle((60, 60, 1040, 1540), outline=(150, 120, 70), width=6)
    d.rectangle((250, 500, 850, 900), fill=(214, 198, 160)); d.rectangle((265, 515, 835, 885), outline=(60, 40, 30), width=3)
    y = 560
    for txt, f in (('Die Lage', F(FELL, 70)), ('der arbeitenden Klasse', F(FELL, 48)), ('in England', F(FELL, 60)), ('Engels · 1845', F(FELLI, 44))):
        y = center(d, y, txt, f, 1100, fill=(40, 28, 20)) + 22
    c.save(os.path.join(OUT, 'buchdeckel.png'))


def domino(fn, num, word, red=False):
    w, h = 600, 1100
    im = Image.new('RGB', (w, h), (222, 214, 196) if not red else (150, 34, 26)); d = ImageDraw.Draw(im)
    n = Image.effect_noise((w, h), 30).convert('RGB'); im = ImageChops.multiply(im, n.point(lambda v: 215 + v // 7)); d = ImageDraw.Draw(im)
    ink = (28, 22, 18) if not red else (240, 228, 210)
    d.rectangle((24, 24, w - 24, h - 24), outline=ink, width=8)
    center(d, 120, num, F(BIG, 260), w, fill=(150, 34, 26) if not red else ink)
    d.line((80, 520, w - 80, 520), fill=ink, width=6)
    f = fit(d, word, BIG, w - 90, 130)
    center(d, 600 if ' ' not in word else 560, word.split(' ')[0], f, w, fill=ink)
    if ' ' in word: center(d, 730, word.split(' ')[1], fit(d, word.split(' ')[1], BIG, w - 90, 130), w, fill=ink)
    im.save(os.path.join(OUT, fn))


def ledger():
    w, h = 2000, 1400
    im = paper(w, h, base=(225, 216, 190), seed=41, grime=0.3, torn=False).convert('RGB'); d = ImageDraw.Draw(im)
    for k in range(22): d.line((40, 160 + k * 56, w - 40, 160 + k * 56), fill=(150, 170, 190), width=2)
    for x in (230, 1450, 1650): d.line((x, 120, x, h - 40), fill=(190, 80, 70), width=3)
    d.text((260, 60), 'Ermen & Engels · Victoria Mills · Weaste', font=F(FELLI, 60), fill=INK)
    # nur belegte Beträge (1869 Anteil verkauft, Marx erhält 350 £ im Jahr = 87 £ 10 s pro Quartal); übrige Zeilen ohne Zahlen
    rows = [('1869', '', 'Cotton twist', '', ''), ('', '', 'Wages, Mill No. 2', '', ''), ('', '', 'Coal & Oil', '', ''),
            ('', '', 'Partnership dissolved – F. E.', '', ''), ('', '', 'Annuity: Dr. K. Marx, London', '350', '–'),
            ('', '', '  (paid quarterly)', '', ''), ('1870', 'Jan.', 'Mr. Marx, 1st quarter', '87', '10'), ('', 'Apr.', 'Mr. Marx, 2nd quarter', '87', '10')]
    y = 170
    for a, b, c_, e, f_ in rows:
        col = (140, 30, 22) if 'Marx' in c_ else INK
        d.text((70, y), a, font=F(FELLI, 46), fill=INK); d.text((250, y), b + '  ' + c_, font=F(FELLI, 46), fill=col)
        d.text((1480, y), ('£ ' if e else '') + e, font=F(FELLI, 46), fill=col); d.text((1680, y), f_, font=F(FELLI, 46), fill=col); y += 112
    d.ellipse((1430, 600, 1720, 760), outline=(140, 30, 22), width=5)
    im.save(os.path.join(OUT, 'kontobuch.png'))


def newspaper(fn, mast, head, sub, date, seed, lang='en'):
    w, h = 1400, 2000
    im = paper(w, h, base=(212, 204, 182), seed=seed, grime=0.45, torn=False).convert('RGB'); d = ImageDraw.Draw(im)
    center(d, 50, mast, fit(d, mast, FELL, w - 120, 130), w, fill=(20, 18, 16))
    d.line((60, 230, w - 60, 230), fill=(20, 18, 16), width=6); d.line((60, 300, w - 60, 300), fill=(20, 18, 16), width=2)
    center(d, 245, date, F(MONO, 34), w, fill=(20, 18, 16))
    center(d, 330, head, fit(d, head, BIG, w - 120, 260), w, fill=(20, 18, 16))
    center(d, 620, sub, fit(d, sub, FELL, w - 160, 70), w, fill=(20, 18, 16))
    r = random.Random(seed); fs = F(FELL, 26)
    for col in range(4):
        x0 = 70 + col * 330; y = 760
        while y < h - 80:
            ln = ' '.join(r.choice(['the', 'and', 'of', 'cotton', 'bank', 'credit', 'failure', 'merchants', 'panic', 'house', 'trade', 'losses', 'die', 'und', 'Handel', 'Krise', 'Wechsel', 'Bank']) for _ in range(5))
            d.text((x0, y), ln, font=fs, fill=(45, 40, 36)); y += 34
        d.line((x0 + 315, 760, x0 + 315, h - 80), fill=(60, 55, 50), width=2)
    im.save(os.path.join(OUT, fn))


def gesetz(fn, title_lines, date, seed):
    w, h = 1300, 1800
    im = paper(w, h, base=(228, 220, 198), seed=seed, grime=0.25, torn=False).convert('RGB'); d = ImageDraw.Draw(im)
    center(d, 90, 'Reichs-Gesetzblatt', F(FELL, 70), w, fill=(20, 18, 16)); d.line((120, 200, w - 120, 200), fill=(20, 18, 16), width=3)
    y = 260
    for t in title_lines: y = center(d, y, t, fit(d, t, FELL, w - 200, 74), w, fill=(20, 18, 16)) + 16
    y = center(d, y + 20, date, F(FELLI, 56), w, fill=(20, 18, 16)) + 60
    txt = ['Wir Wilhelm, von Gottes Gnaden Deutscher', 'Kaiser, König von Preußen etc.', 'verordnen im Namen des Reichs, nach',
           'erfolgter Zustimmung des Bundesraths und', 'des Reichstags, was folgt:', '', '§. 1.', '']
    for t in txt: d.text((140, y), t, font=F(FELL, 44), fill=(30, 26, 22)); y += 62
    r = random.Random(seed)
    while y < h - 330:
        d.line((140, y + 20, 140 + r.randint(700, 1020), y + 20), fill=(90, 80, 70), width=3); y += 52
    d.text((700, h - 280), 'v. Bismarck.', font=F(FELLI, 70), fill=(20, 24, 50))
    im.save(os.path.join(OUT, fn))


notebook()
envelope('brief_barmen.png', 'An Herrn Friedr. Engels sen.', ['Fabrikant', 'in Barmen'], 'BARMEN', '28. NOV 1820', 51)
envelope('brief_bremen.png', 'An Herrn Friedr. Engels jun.', ['bei Consul Leupold', 'Bremen'], 'BREMEN', '1838', 52, (40, 70, 120))
envelope('brief_berlin.png', 'An den Einjährig-Freiwilligen', ['F. Engels, Garde-Artillerie', 'Berlin, Kupfergraben'], 'BERLIN', '1841', 53, (30, 90, 50))
envelope('brief_manchester.png', 'Mr. Frederick Engels', ['c/o Ermen & Engels', 'Manchester, England'], 'MANCHESTER', 'DEC 1842', 54, (40, 40, 40))
title_page()
for i, (wd, red) in enumerate((('KONKURRENZ', False), ('NIEDRIGE LÖHNE', False), ('ELEND', False), ('BEWUSSTSEIN', False), ('REVOLUTION', True))):
    domino(f'domino{i + 1}.png', f'{i + 1:02d}', wd, red)
ledger()
newspaper('zeitung_ny.png', 'The New-York Herald', 'PANIC!', 'Failure of the Ohio Life Insurance and Trust Company', 'NEW YORK, AUGUST 25, 1857', 61)
newspaper('zeitung_hh.png', 'Hamburger Nachrichten', 'HANDELSKRISIS', 'Gestern 12.30 Uhr: der Silberzug aus Wien ist eingetroffen', 'HAMBURG, 16. DECEMBER 1857', 62)
newspaper('zeitung_ldn.png', 'The Times', 'COMMERCIAL DISTRESS', 'Suspension of the Bank Charter Act', 'LONDON, NOVEMBER 13, 1857', 63)
gesetz('gesetz_1878.png', ['Gesetz', 'gegen die gemeingefährlichen', 'Bestrebungen der Sozialdemokratie.'], 'Vom 21. Oktober 1878.', 71)
gesetz('gesetz_1883.png', ['Gesetz,', 'betreffend die Krankenversicherung', 'der Arbeiter.'], 'Vom 15. Juni 1883.', 72)
print('ok2')


# ---------------------------------------------------------------- Krupp: gegossene Bodenplatten für die Belegschafts-Säulen
def krupp_plates():
    data = [(1855, '704'), (1868, '4.229'), (1873, '12.000'), (1887, '13.044'), (1900, '27.355'), (1914, '70.000')]
    for yr, n in data:
        im = Image.new('RGB', (900, 600), (38, 34, 30)); d = ImageDraw.Draw(im)
        rng = random.Random(yr)
        for i in range(9000):
            x, y = rng.randrange(900), rng.randrange(600); g = rng.randrange(20, 60)
            d.point((x, y), fill=(g, g - 4, g - 8))
        d.rectangle((18, 18, 882, 582), outline=(90, 84, 76), width=8)
        d.text((450, 175), str(yr), font=F('BigShoulders-900.ttf', 230), fill=(170, 160, 145), anchor='mm')
        d.text((450, 420), n, font=F('BigShoulders-900.ttf', 150), fill=(215, 120, 45), anchor='mm')
        d.text((450, 535), 'ARBEITER BEI KRUPP', font=F('PlexMono-SemiBold.ttf', 40), fill=(150, 140, 128), anchor='mm')
        im.save(os.path.join(OUT, f'krupp_{yr}.png'))


if __name__ == '__main__' and 'krupp' in sys.argv:
    krupp_plates(); print('krupp ok')


def manometer():
    S = 1000; im = Image.new('RGB', (S, S), (20, 18, 16)); d = ImageDraw.Draw(im); c = S // 2
    d.ellipse((10, 10, S - 10, S - 10), fill=(120, 95, 50)); d.ellipse((45, 45, S - 45, S - 45), fill=(226, 214, 186))
    a0, a1 = 225, -45                                   # Grad (math, gegen Uhrzeigersinn), 0..16 atm
    def ang(v): return math.radians(a0 + (a1 - a0) * v / 16)
    # roter Bereich ab 12
    for v10 in range(120, 161):
        a = ang(v10 / 10)
        for r in range(330, 400):
            d.point((c + r * math.cos(a), c - r * math.sin(a)), fill=(170, 25, 18))
    for v in range(0, 161):
        a = ang(v / 10); big = v % 10 == 0; mid = v % 5 == 0
        r0 = 330 if big else (355 if mid else 372)
        d.line((c + r0 * math.cos(a), c - r0 * math.sin(a), c + 400 * math.cos(a), c - 400 * math.sin(a)), fill=(25, 20, 15), width=7 if big else 3)
        if big:
            d.text((c + 280 * math.cos(a), c - 280 * math.sin(a)), str(v // 10), font=F('Fell-Regular.ttf', 62), fill=(25, 20, 15), anchor='mm')
    d.text((c, c + 150), 'ATMOSPHÄREN', font=F('Fell-Regular.ttf', 46), fill=(40, 32, 24), anchor='mm')
    d.text((c, c - 170), 'MANOMETER', font=F('Fell-Italic.ttf', 40), fill=(60, 50, 38), anchor='mm')
    d.text((c, c + 215), 'Kesselprüfung 1864', font=F('Fell-Italic.ttf', 30), fill=(90, 70, 50), anchor='mm')
    im = im.filter(ImageFilter.GaussianBlur(0.6)); im.save(os.path.join(OUT, 'manometer.png'))


if __name__ == '__main__' and 'mano' in sys.argv:
    manometer(); print('mano ok')


def finale_tex():
    # Manifest-Titelblatt (Erstausgabe London 1848, grüner Umschlag stilisiert)
    w, h = 1100, 1600
    im = paper(w, h, base=(222, 212, 182), seed=48, grime=0.35, torn=False).convert('RGB'); d = ImageDraw.Draw(im)
    d.rectangle((50, 50, w - 50, h - 50), outline=(30, 24, 18), width=5); d.rectangle((70, 70, w - 70, h - 70), outline=(30, 24, 18), width=2)
    y = 230
    for txt, f, gap in (('Manifest', F(FELL, 150), 30), ('der', F(FELLI, 80), 20), ('Kommunistischen Partei.', F(FELL, 84), 120),
                        ('Veröffentlicht im Februar 1848.', F(FELLI, 56), 200), ('Proletarier aller Länder vereinigt euch.', F(FELL, 50), 260),
                        ('London.', F(FELL, 60), 10), ('Gedruckt in der Office der „Bildungs-Gesellschaft für Arbeiter“', F(FELLI, 34), 8),
                        ('von J. E. Burghard.', F(FELLI, 34), 8), ('46, Liverpool Street, Bishopsgate.', F(FELLI, 34), 0)):
        y = center(d, y, txt, f, w, fill=(28, 22, 16)) + gap
    im.save(os.path.join(OUT, 'manifest.png'))
    # Druckbogen (Text-Spalten) für fliegende Blätter
    im = paper(1100, 1600, base=(226, 216, 188), seed=49, grime=0.25, torn=False).convert('RGB'); d = ImageDraw.Draw(im)
    center(d, 90, 'I. Bourgeois und Proletarier.', F(FELL, 56), 1100)
    rr = random.Random(3); fnt = F(FELL, 30)
    lines = ['Die Geschichte aller bisherigen Gesellschaft ist die', 'Geschichte von Klassenkämpfen.', '',
             'Freier und Sklave, Patrizier und Plebejer, Baron und', 'Leibeigener, Zunftbürger und Gesell, kurz, Unterdrücker',
             'und Unterdrückte standen in stetem Gegensatz zu einander,', 'führten einen ununterbrochenen, bald versteckten bald',
             'offenen Kampf, einen Kampf, der jedesmal mit einer revo-', 'lutionären Umgestaltung der ganzen Gesellschaft endete,',
             'oder mit dem gemeinsamen Untergang der kämpfenden Klassen.']
    y = 200
    for ln in lines: d.text((110, y), ln, font=fnt, fill=(30, 24, 18)); y += 44
    y += 20
    while y < 1500:
        x = 110
        while x < 980:
            ww = rr.randint(30, 120); d.rectangle((x, y + 10, min(x + ww, 990), y + 24), fill=(70, 62, 52)); x += ww + 14
        y += 44
    im.save(os.path.join(OUT, 'druckbogen.png'))
    # Chartisten-Banner 1848
    for fn, txt, sub, bg, fg in (('banner_charter', 'THE CHARTER', 'AND NO SURRENDER', (120, 22, 18), (232, 220, 190)),
                                 ('banner_vote', 'UNIVERSAL', 'SUFFRAGE', (230, 220, 196), (25, 20, 16)),
                                 ('banner_bread', 'MORE PIGS', 'LESS PRIESTS', (30, 50, 38), (232, 220, 190)),
                                 ('banner_labour', 'LABOUR IS THE', 'SOURCE OF ALL WEALTH', (50, 40, 70), (232, 220, 190))):
        im = Image.new('RGB', (1600, 700), bg); d = ImageDraw.Draw(im)
        n = Image.effect_noise((1600, 700), 40).convert('RGB'); im = ImageChops.multiply(im, n.point(lambda v: 190 + v // 4)); d = ImageDraw.Draw(im)
        d.rectangle((30, 30, 1570, 670), outline=fg, width=10)
        center(d, 110, txt, fit(d, txt, BIG, 1400, 260), 1600, fill=fg); center(d, 420, sub, fit(d, sub, BIG, 1400, 170), 1600, fill=fg)
        im.save(os.path.join(OUT, fn + '.png'))
    # Etikett „Made in Bangladesh“
    im = Image.new('RGB', (600, 400), (235, 232, 226)); d = ImageDraw.Draw(im)
    center(d, 40, 'MADE IN', F(MONOB, 70), 600, fill=(30, 30, 34)); center(d, 130, 'BANGLADESH', F(MONOB, 76), 600, fill=(30, 30, 34))
    center(d, 250, '100% COTTON · M', F(MONO, 40), 600, fill=(60, 60, 66)); center(d, 310, '30°C · WASH INSIDE OUT', F(MONO, 44), 600, fill=(60, 60, 66))
    im.save(os.path.join(OUT, 'etikett.png'))
    # Handy-Sperrbildschirm 05:30
    W, H = 900, 1950
    im = Image.new('RGB', (W, H), (8, 10, 16)); d = ImageDraw.Draw(im)
    for yy in range(H):
        k = yy / H; d.line((0, yy, W, yy), fill=(int(14 + 40 * k), int(16 + 18 * k), int(30 + 20 * (1 - k))))
    center(d, 150, '24. April', F(MONOB, 46), W, fill=(220, 224, 236))
    center(d, 230, '05:30', F(BIG, 300), W, fill=(240, 242, 250))
    def card(y, app, title, body):
        d.rounded_rectangle((50, y, W - 50, y + 230), radius=40, fill=(48, 52, 64))
        d.text((90, y + 30), app, font=F(MONOB, 32), fill=(170, 176, 196)); d.text((W - 210, y + 30), 'jetzt', font=F(MONO, 30), fill=(150, 156, 176))
        d.text((90, y + 85), title, font=F(MONOB, 40), fill=(240, 242, 250)); d.text((90, y + 145), body, font=F(MONO, 33), fill=(200, 204, 220))
    card(1180, 'WECKER', 'Schicht 06:00', 'Aufstehen.')
    card(1440, 'SHOP', 'Bestellung versandt', 'T-Shirt Basic · 4,99 €')
    d.rounded_rectangle((W // 2 - 140, H - 60, W // 2 + 140, H - 48), radius=6, fill=(220, 224, 236))
    im.save(os.path.join(OUT, 'handy.png'))
    # Krupp-Kolonie-Schild
    sign('schild_kolonie.png', 'KOLONIE CRONENBERG', size=(1600, 300), bg=(28, 34, 44), fg=(226, 218, 196), sub=None)


if __name__ == '__main__' and 'finale' in sys.argv:
    finale_tex(); print('finale ok')


def plakette():
    im = Image.new('RGB', (1200, 500), (60, 46, 30)); d = ImageDraw.Draw(im)
    n = Image.effect_noise((1200, 500), 50).convert('RGB'); im = ImageChops.multiply(im, n.point(lambda v: 170 + v // 3)); d = ImageDraw.Draw(im)
    d.rectangle((20, 20, 1180, 480), outline=(170, 140, 80), width=10)
    center(d, 80, 'FRIEDRICH ENGELS', F(BIG, 130), 1200, fill=(200, 170, 100)); center(d, 260, '1820 – 1895', F(FELL, 80), 1200, fill=(200, 170, 100))
    center(d, 380, 'lebte und arbeitete 1842–1844 und 1850–1870 in Manchester', F(FELLI, 34), 1200, fill=(190, 160, 95))
    im.save(os.path.join(OUT, 'plakette.png'))


if __name__ == '__main__' and 'plak' in sys.argv:
    plakette(); print('plak ok')


def schach():
    from PIL import Image, ImageDraw, ImageFilter
    S = 1024; im = Image.new('RGB', (S, S), (60, 34, 18)); d = ImageDraw.Draw(im)
    rnd = random.Random(7); m = 40; q = (S - 2 * m) / 8
    for r in range(8):
        for c in range(8):
            light = (r + c) % 2 == 0
            base = (196, 168, 120) if light else (78, 46, 26)
            x0, y0 = m + c * q, m + r * q
            d.rectangle([x0, y0, x0 + q, y0 + q], fill=base)
            for k in range(30):     # Maserung
                yy = y0 + rnd.uniform(0, q); dv = rnd.randint(-14, 10)
                d.line([x0, yy, x0 + q, yy + rnd.uniform(-3, 3)], fill=tuple(max(0, min(255, v + dv)) for v in base), width=1)
    d.rectangle([m - 4, m - 4, S - m + 4, S - m + 4], outline=(150, 110, 50), width=4)
    im = im.filter(ImageFilter.GaussianBlur(0.6))
    im.save(os.path.join(OUT, 'schach.png'))


if __name__ == '__main__' and 'schach' in sys.argv:
    schach(); print('schach ok')


def kolonie_tex():
    sign('sign_konsum.png', 'KONSUM-ANSTALT', size=(1800, 300), bg=(28, 34, 26), fg=(214, 200, 160), sub='FRIED. KRUPP · ESSEN')
    w, h = 900, 1250
    im = paper(w, h, base=(220, 208, 172), seed=72, grime=0.3, torn=False).convert('RGB'); d = ImageDraw.Draw(im)
    d.rectangle((40, 40, w - 40, h - 40), outline=(30, 24, 18), width=4)
    y = center(d, 110, 'Haus-Ordnung', F(FELL, 96), w) + 10
    y = center(d, y, 'für die Bewohner der Kolonie', F(FELLI, 40), w) + 50
    r = random.Random(5)
    for para in range(1, 9):                       # unleserliche Absätze, nur §-Nummern lesbar
        d.text((90, y), f'§ {para}.', font=F(FELL, 36), fill=(28, 22, 16))
        for k in range(r.randint(2, 3)):
            x0 = 190; x1 = w - 90 - (r.randint(80, 300) if k == 2 else r.randint(0, 40))
            d.rectangle((x0, y + 14 + k * 34, x1, y + 22 + k * 34), fill=(120, 108, 90))
        y += 112
    center(d, h - 150, 'Die Verwaltung.', F(FELLI, 42), w)
    im.save(os.path.join(OUT, 'hausordnung.png'))


if __name__ == '__main__' and 'kolonie' in sys.argv:
    kolonie_tex(); print('kolonie ok')
