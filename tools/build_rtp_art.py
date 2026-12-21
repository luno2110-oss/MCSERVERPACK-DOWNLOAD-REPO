"""
RTP-Menü: Bilder der drei Dimensionen (Luca 21.12.2026: „jeder der RTPs soll ein Bild von der Dimension haben, tiefe
Details, sichtbare Schärfe und farbenfrohes Colorn“). Je 112 x 72 px, Stil nach tools/icon_db/STYLE.md und dem
Lieblingsstil (Generator-Grafiken): Ebenen von hinten (dunkel, kühl) nach vorn (satt, warm), Glühen aus der Bildmitte,
Funken darüber, vorne ein Rahmen mit Fase und Nieten an den Ecken. Farben aus Rampen mit harten Stufen, kein Dithering.

Aufruf: python tools/build_rtp_art.py [zielordner]   (Standard: tools/assets/rtp/)
Entwurf: erst nach Freigabe durch den Besitzer ins Pack.
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw

W, H = 112, 72


def hx(s, a=255):
    s = s.lstrip('#')
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def mix(c1, c2, t):
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(3)) + (255,)


# ---------------------------------------------------------------- Werkzeuge

def bands(img, y0, y1, ramp):
    """Himmel als harte Stufen (oben ramp[0], unten ramp[-1]), keine weichen Übergänge."""
    d = ImageDraw.Draw(img)
    n = len(ramp)
    for i, c in enumerate(ramp):
        a = y0 + (y1 - y0) * i // n
        b = y0 + (y1 - y0) * (i + 1) // n
        d.rectangle([0, a, W - 1, b - 1], fill=hx(c))


def ridge(seed, base, amp, rough, step=1):
    """Höhenlinie (Berg-Silhouette) per Mittelpunkt-Verschiebung, deterministisch."""
    rnd = random.Random(seed)
    n = 64
    pts = [0.0] * (n + 1)
    pts[0], pts[n] = rnd.uniform(-1, 1), rnd.uniform(-1, 1)
    size, scale = n, 1.0
    while size > 1:
        half = size // 2
        for i in range(half, n, size):
            pts[i] = (pts[i - half] + pts[i + half]) / 2 + rnd.uniform(-1, 1) * scale
        size, scale = half, scale * rough
    out = []
    for x in range(W):
        f = x / (W - 1) * n
        i = min(int(f), n - 1)
        v = pts[i] + (pts[i + 1] - pts[i]) * (f - i)
        out.append(int(round(base - v * amp)) // step * step)
    return out


def fill_ridge(img, line, ramp, top_light=True):
    """Silhouette füllen; Oberkante 1 Stufe heller (Licht von oben), nach unten Stufen dunkler."""
    px = img.load()
    for x, y in enumerate(line):
        for yy in range(max(0, y), H):
            depth = yy - y
            k = 0 if depth < 1 and top_light else 1 if depth < 4 else 2 if depth < 10 else 3
            k = min(k, len(ramp) - 1)
            px[x, yy] = hx(ramp[k])


def glow(img, cx, cy, r, color, strength=0.8):
    """Licht- und Tiefen-Effekt (erlaubt weich): radialer Schein."""
    over = Image.new('RGBA', img.size, (0, 0, 0, 0))
    po = over.load()
    c = hx(color)
    for y in range(H):
        for x in range(W):
            dd = math.hypot((x - cx) / r[0], (y - cy) / r[1])
            if dd < 1:
                a = int(255 * strength * (1 - dd) ** 2)
                po[x, y] = (c[0], c[1], c[2], a)
    img.alpha_composite(over)


def sparkle(img, x, y, core, arm, big=False):
    px = img.load()
    def put(xx, yy, c, a=255):
        if 0 <= xx < W and 0 <= yy < H:
            base = px[xx, yy]
            t = a / 255
            px[xx, yy] = tuple(int(base[i] * (1 - t) + c[i] * t) for i in range(3)) + (255,)
    put(x, y, hx(core))
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        put(x + dx, y + dy, hx(arm), 220)
    if big:
        for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
            put(x + dx, y + dy, hx(arm), 120)


def outline(img, mask_color_test, ink):
    """1-px-Kontur um alle Pixel, für die mask_color_test(x, y) wahr ist (Vordergrund-Objekte)."""
    px = img.load()
    todo = []
    for y in range(H):
        for x in range(W):
            if mask_color_test(x, y):
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                xx, yy = x + dx, y + dy
                if 0 <= xx < W and 0 <= yy < H and mask_color_test(xx, yy):
                    todo.append((x, y))
                    break
    for x, y in todo:
        px[x, y] = hx(ink)


def stamp(img, x0, y0, rows, pal):
    """Kleines Pixel-Motiv: rows als Strings, pal: Zeichen -> Farbe ('.' = frei)."""
    px = img.load()
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch == '.' or ch == ' ':
                continue
            x, y = x0 + i, y0 + j
            if 0 <= x < W and 0 <= y < H:
                px[x, y] = hx(pal[ch])


def frame(img, ramp, ink, rivet):
    """Vorne: Rahmen mit Fase (oben/links hell, unten/rechts dunkel), Kontur und Nieten an den Ecken."""
    px = img.load()
    for x in range(W):
        for y in range(H):
            edge = min(x, y, W - 1 - x, H - 1 - y)
            if edge == 0:
                px[x, y] = hx(ink)
            elif edge in (1, 2):
                light = (x <= 2 or y <= 2) and not (x >= W - 3 or y >= H - 3)
                dark = (x >= W - 3 or y >= H - 3) and not (x <= 2 or y <= 2)
                k = 3 if light else 0 if dark else 1
                if edge == 2:
                    k = max(0, k - 1)
                px[x, y] = hx(ramp[k])
            elif edge == 3:
                px[x, y] = hx(ink, 255)
    for cx, cy in ((4, 4), (W - 5, 4), (4, H - 5), (W - 5, H - 5)):
        stamp(img, cx - 1, cy - 1, [".a.", "abc", ".c."], {'a': rivet[2], 'b': rivet[3], 'c': rivet[0]})


def block_tex(x, y, ramp, size=4, seed=0):
    """Block-Struktur wie in Minecraft: je size x size Zelle eine Stufe aus der Rampe (Hash), keine Einzelpixel."""
    h = ((x // size) * 73856093 ^ (y // size) * 19349663 ^ seed * 83492791) & 0xFFFF
    k = h % 7
    return ramp[0 if k < 3 else 1 if k < 5 else 2 if k < 6 else 3]


def ground_shadow(img, y, color, a=90):
    over = Image.new('RGBA', img.size, (0, 0, 0, 0))
    ImageDraw.Draw(over).rectangle([0, y, W - 1, y], fill=hx(color, a))
    img.alpha_composite(over)


# ---------------------------------------------------------------- Oberwelt

def overworld():
    img = Image.new('RGBA', (W, H), hx('#000000'))
    bands(img, 0, 44, ['#3E7BC4', '#4C8ED4', '#5FA2DE', '#78B6E6', '#93C8EC', '#B4DCEF'])
    # Sonne oben links, warmes Licht
    glow(img, 24, 12, (30, 22), '#FFE9A8', 0.7)
    stamp(img, 19, 7, [".ggg.", "gGGGg", "gGWGg", "gGGGg", ".ggg."],
          {'g': '#F7C24A', 'G': '#FBE27A', 'W': '#FFF8D8'})
    # Wolken (Muster: drei gleiche, eine gebrochen kleiner)
    cloud = ["..ww....", ".wWWw.w.", "wWWWWWWw", "ssssssss"]
    for (x, y), rows in (((50, 8), cloud), ((80, 13), cloud), ((36, 20), cloud[1:])):
        stamp(img, x, y, rows, {'w': '#E6F2F8', 'W': '#FFFFFF', 's': '#B9D3E6'})
    # ferne Berge (kühl, blass), Schneekappen
    far = ridge(3, 34, 9, 0.55)
    fill_ridge(img, far, ['#8FA9C6', '#7892B2', '#6A84A6', '#5D769A'])
    px = img.load()
    for x, y in enumerate(far):
        if y < 30:
            for yy in range(y, min(y + 3, 31)):
                px[x, yy] = hx('#F2F6FA' if yy == y else '#D3E0EC')
    # mittlere Hügel (Grün kühl)
    mid = ridge(11, 44, 5, 0.5)
    fill_ridge(img, mid, ['#5E9A4A', '#4A7F3C', '#3B6A33', '#2F562B'])
    # See mit Spiegelung
    d = ImageDraw.Draw(img)
    d.rectangle([58, 48, W - 1, 57], fill=hx('#3C79B8'))
    for i, x in enumerate(range(60, W - 2, 7)):
        if i != 3:
            d.line([x, 51 + (i % 2) * 3, x + 3, 51 + (i % 2) * 3], fill=hx('#7FB6E2'))
    d.line([58, 48, W - 1, 48], fill=hx('#9ACDEB'))
    # Wald: Tannen in gleichem Abstand, eine gebrochen (größer, versetzt)
    pine = ["...d...", "..dDd..", ".dDDDd.", "..dDd..", ".dDDDd.", "dDDDDDd", "...t..."]
    pal = {'d': '#2C5A2E', 'D': '#3F7A3A', 't': '#5A3A22'}
    for i, x in enumerate(range(6, 58, 8)):
        y = 39 + (i % 2)
        if i == 4:
            stamp(img, x - 1, y - 3, ["...d...", "..dDd.."] + pine, pal)
        else:
            stamp(img, x, y, pine, pal)
    # Vordergrund: Grasblock-Kante (Licht oben links), Erde mit Steinen
    fg = [56 + (1 if 30 < x < 70 else 0) - (1 if x > 90 else 0) for x in range(W)]
    for x, y in enumerate(fg):
        for yy in range(y, H):
            dd = yy - y
            if dd == 0:
                c = '#9AD25A' if x < 50 else '#86C24C'
            elif dd < 3:
                c = '#6BAA3E' if dd == 1 else '#4F8A33'
            elif dd < 5:
                c = '#8A6A44'
            else:
                c = block_tex(x, yy, ['#6E5233', '#7A5C3A', '#5E4429', '#8A6A44'], 4, 1)
            px[x, yy] = hx(c)
    # Blumen (Rot, Gelb) und ein Stein
    for x, col in ((14, '#E84A3C'), (27, '#F4D03F'), (41, '#E84A3C'), (84, '#F4D03F')):
        y = fg[x] - 1
        px[x, y] = hx(col)
        px[x, y + 1] = hx('#3F7A3A')
    stamp(img, 96, fg[96] - 2, [".kk.", "kKKk"], {'k': '#6F7680', 'K': '#9AA2AC'})
    # Funkeln über dem See
    sparkle(img, 74, 50, '#FFFFFF', '#CFE8FA')
    sparkle(img, 98, 53, '#FFFFFF', '#CFE8FA')
    frame(img, ['#3A2614', '#5A3C20', '#7A5530', '#A07444'], '#1E1208', ['#6E5A2A', '#A8873E', '#E0C26A', '#FFF2B8'])
    return img


# ---------------------------------------------------------------- Nether

def nether():
    img = Image.new('RGBA', (W, H), hx('#000000'))
    bands(img, 0, 50, ['#1A0608', '#26090B', '#350D0E', '#4A1210', '#621912', '#7E2314'])
    # Glühen aus der Tiefe (Lavasee unten Mitte)
    glow(img, 56, 62, (70, 34), '#FF7A1A', 0.75)
    # Decke mit Glowstone
    px = img.load()
    roof = [6 + int(3 * math.sin(x / 5.0)) + (2 if 40 < x < 52 else 0) for x in range(W)]
    for x, y in enumerate(roof):
        for yy in range(0, y):
            px[x, yy] = hx('#3A0D0D' if yy < y - 1 else '#5E1A16')
    for x in (18, 47, 88):
        stamp(img, x - 2, roof[x] - 1, ["gGg", ".g."], {'g': '#E8B04A', 'G': '#FFE58A'})
        glow(img, x, roof[x], (10, 8), '#FFD070', 0.45)
    # ferne Klippen (kühl-dunkel)
    far = ridge(7, 40, 10, 0.6)
    fill_ridge(img, far, ['#5A1E22', '#47171C', '#3A1318', '#2E0F14'])
    # Festung: Brücke mit Bögen (Muster gleich, ein Bogen eingestürzt)
    d = ImageDraw.Draw(img)
    d.rectangle([10, 30, 101, 33], fill=hx('#2A1016'))
    d.line([10, 30, 101, 30], fill=hx('#4A1C24'))
    for i, x in enumerate(range(14, 100, 12)):
        if i == 4:
            d.rectangle([x, 34, x + 2, 38], fill=hx('#2A1016'))
            continue
        d.rectangle([x, 34, x + 2, 46], fill=hx('#2A1016'))
        d.line([x, 34, x, 46], fill=hx('#3E1820'))
    # Turm mit Fenster (Glühen)
    d.rectangle([70, 20, 78, 30], fill=hx('#2A1016'))
    for x in range(70, 79, 2):
        px[x, 19] = hx('#2A1016')
    d.line([70, 20, 70, 30], fill=hx('#3E1820'))
    px[74, 24], px[74, 25] = hx('#FFB04A'), hx('#E87A2A')
    # Lavasee mit harten Stufen und Wellen-Muster
    for yy in range(52, H):
        k = min(3, (yy - 52) // 3)
        c = ['#FFD35A', '#FFA42A', '#F0741C', '#C94A12'][k]
        for x in range(W):
            px[x, yy] = hx(c)
    for i, x in enumerate(range(4, W, 9)):
        if i != 6:
            d.line([x, 55, x + 4, 55], fill=hx('#FFF0A0'))
    # Vordergrund: Netherrack-Klippen links und rechts, Karmesin-Pilz links
    left = [40 + max(0, x - 12) // 2 if x < 34 else H for x in range(W)]
    right = [H if x < 84 else 47 + (W - x) // 4 for x in range(W)]
    for x in range(W):
        for top in (left[x], right[x]):
            for yy in range(top, H):
                dd = yy - top
                c = '#C45A4A' if dd == 0 else '#9A3A34' if dd < 2 else block_tex(x, yy, ['#7A2A2A', '#8A3230', '#62201F', '#9A3A34'], 4, 2)
                px[x, yy] = hx(c)
    stamp(img, 4, 25, ["...rrrrr...", ".rrRRRRRrr.", "rRRRyRRRRRr", "rRRRRRRyRRr", ".r.r...r.r.", "....ss.....",
                        "....ss.....", "....ss.....", "....sS.....", "....sS.....", "....ss....."],
          {'r': '#8E1B22', 'R': '#C2303A', 'y': '#FFB04A', 's': '#6A2A3A', 'S': '#8A3A4E'})
    outline(img, lambda x, y: px[x, y][:3] in (hx('#8E1B22')[:3], hx('#C2303A')[:3], hx('#FFB04A')[:3], hx('#6A2A3A')[:3],
                                              hx('#8A3A4E')[:3]),
            '#1A0406')
    # Glut-Funken steigen auf
    for x, y, big in ((30, 44, False), (52, 40, True), (64, 46, False), (80, 38, False), (44, 26, False)):
        sparkle(img, x, y, '#FFF0A0', '#FF8A2A', big)
    frame(img, ['#2A0C0E', '#4A1416', '#6A1E1E', '#8E2A26'], '#120304', ['#5A3A1A', '#9A6A2A', '#D8A040', '#FFE08A'])
    return img


# ---------------------------------------------------------------- End

def end():
    img = Image.new('RGBA', (W, H), hx('#000000'))
    bands(img, 0, H, ['#0E0818', '#140B22', '#1B0F2E', '#24143C', '#2E1A4A', '#382058'])
    px = img.load()
    # Sterne (gleichmäßig verstreut, deterministisch)
    rnd = random.Random(5)
    for _ in range(26):
        x, y = rnd.randrange(4, W - 4), rnd.randrange(4, 40)
        px[x, y] = hx(rnd.choice(['#B8A6E0', '#8E7CC0', '#E6DCFF']))
    # Glühen hinter der Stadt (Lila aus der Mitte)
    glow(img, 60, 30, (44, 30), '#B05CFF', 0.55)
    # ferne Insel
    d = ImageDraw.Draw(img)
    d.polygon([(4, 44), (30, 40), (38, 46), (20, 50)], fill=hx('#5C5A3E'))
    d.line([(4, 44), (30, 40)], fill=hx('#8E8A5E'))
    # Endstadt: Türme mit gleichen Fenster-Reihen, ein Fenster dunkel
    pur = {'p': '#7A4E92', 'P': '#A97BBF', 'L': '#C9A2D8', 'w': '#F2E6A0', 'x': '#3A2346'}
    def tower(x, y, w, h, cap):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                px[xx, yy] = hx(block_tex(xx - x, yy, ['#7A4E92', '#86589E', '#6E4486', '#7A4E92'], 3, 4))
        d.line([x, y, x, y + h - 1], fill=hx(pur['P']))
        d.line([x + w - 1, y, x + w - 1, y + h - 1], fill=hx('#5A3670'))
        d.rectangle([x - 1, y - 2, x + w, y - 1], fill=hx(pur['P']))
        d.line([x - 1, y - 2, x + w, y - 2], fill=hx(pur['L']))
        for i, yy in enumerate(range(y + 3, y + h - 2, 5)):
            for xx in range(x + 2, x + w - 2, 3):
                lit = not (cap and i == 1 and xx == x + 2)
                px[xx, yy] = hx(pur['w'] if lit else pur['x'])
    tower(52, 12, 11, 38, True)
    tower(66, 22, 9, 28, False)
    tower(41, 25, 9, 25, False)
    # Spitze: Endstab mit Licht
    d.line([57, 4, 57, 9], fill=hx('#F4ECFF'))
    glow(img, 57, 5, (6, 6), '#E6D0FF', 0.7)
    # Brücke zwischen den Türmen
    d.line([63, 30, 65, 30], fill=hx(pur['P']))
    d.line([50, 34, 51, 34], fill=hx(pur['P']))
    # Vordergrund: Endstein-Insel mit Chorus-Pflanzen
    isl = [50 + int(2 * math.sin(x / 9.0)) + (0 if 20 < x < 96 else 6) for x in range(W)]
    for x, y in enumerate(isl):
        for yy in range(y, H):
            dd = yy - y
            c = '#F4F0B4' if dd == 0 and x < 60 else '#E2DCA0' if dd == 0 else '#C8C088' if dd < 2 else \
                block_tex(x, yy, ['#A8A070', '#B8B07C', '#968E62', '#C8C088'], 4, 3)
            px[x, yy] = hx(c)
    chorus = ["..c.c..", "..CcC..", "c.cCc.c", "CcCcCcC", "..cCc..", "...C...", "...c...", "...C..."]
    for i, x in enumerate((14, 30, 82)):
        stamp(img, x, isl[x + 3] - 8, chorus if i != 1 else chorus[2:], {'c': '#6A3E7A', 'C': '#9A6AAE'})
        px[x + 3, isl[x + 3] - 8 + (2 if i == 1 else 0)] = hx('#E6D0F0')
    outline(img, lambda x, y: px[x, y][:3] in (hx('#6A3E7A')[:3], hx('#9A6AAE')[:3], hx('#E6D0F0')[:3]), '#120818')
    # End-Kristall-Funkeln
    for x, y, big in ((36, 22, True), (78, 34, False), (24, 30, False), (96, 40, False)):
        sparkle(img, x, y, '#FFFFFF', '#D8A8FF', big)
    frame(img, ['#1E1028', '#34204A', '#4E3468', '#6E4E8E'], '#0A0410', ['#4A3A2A', '#8A7A4A', '#D0C080', '#FFF4C0'])
    return img


def main():
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), 'assets', 'rtp')
    os.makedirs(out, exist_ok=True)
    imgs = {'rtp_overworld': overworld(), 'rtp_nether': nether(), 'rtp_end': end()}
    for k, im in imgs.items():
        im.save(os.path.join(out, k + '.png'))
    sheet = Image.new('RGBA', (W * 3 * 4 + 16, H * 4 + 8), hx('#20242A'))
    for i, im in enumerate(imgs.values()):
        sheet.alpha_composite(im.resize((W * 4, H * 4), Image.NEAREST), (4 + i * (W * 4 + 4), 4))
    sheet.save(os.path.join(out, 'rtp_bogen.png'))
    print('ok', out)


if __name__ == '__main__':
    main()
