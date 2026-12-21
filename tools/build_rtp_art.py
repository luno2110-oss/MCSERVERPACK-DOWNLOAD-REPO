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


# ---------------------------------------------------------------- gemeinsamer Aufbau (wie End)
#
# Alle drei Bilder folgen demselben Aufbau, damit sie nebeneinander als Satz wirken (Luca: „auf Konsistenz achten“):
# Himmel in harten Stufen, Sterne/Asche als Einzelpunkte, Glühen hinter dem Bauwerk in der Bildmitte, links eine ferne
# Insel, in der Mitte drei Türme (hoch, mittel, niedrig) mit Fensterreihen (ein Fenster dunkel), vorne eine Block-Insel
# mit gleichem Umriss, drei umrandete Pflanzen, vier Funkeln, Rahmen mit Nieten.

def island_line():
    return [50 + int(2 * math.sin(x / 9.0)) + (0 if 20 < x < 96 else 6) for x in range(W)]


def points(img, n, seed, colors, y1=40):
    px = img.load()
    rnd = random.Random(seed)
    for _ in range(n):
        x, y = rnd.randrange(4, W - 4), rnd.randrange(4, y1)
        px[x, y] = hx(rnd.choice(colors))


def far_island(img, top, side):
    d = ImageDraw.Draw(img)
    d.polygon([(4, 44), (30, 40), (38, 46), (20, 50)], fill=hx(side))
    d.line([(4, 44), (30, 40)], fill=hx(top))


def towers(img, wall, light, dark_edge, cap, window, window_off, roof=None):
    """Drei Türme an denselben Stellen wie die Endstadt; roof: Dachfarben (Spitzdach) statt flacher Kappe."""
    px = img.load()
    d = ImageDraw.Draw(img)
    def tower(x, y, w, h, gap):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                px[xx, yy] = hx(block_tex(xx - x, yy, wall, 3, 4))
        d.line([x, y, x, y + h - 1], fill=hx(light))
        d.line([x + w - 1, y, x + w - 1, y + h - 1], fill=hx(dark_edge))
        if roof:
            for i in range(w // 2 + 2):
                d.line([x - 1 + i, y - 1 - i, x + w - i, y - 1 - i], fill=hx(roof[0] if i % 3 else roof[1]))
            d.line([x - 1, y - 1, x + w // 2, y - w // 2 - 2], fill=hx(roof[2]))
        else:
            d.rectangle([x - 1, y - 2, x + w, y - 1], fill=hx(cap[0]))
            d.line([x - 1, y - 2, x + w, y - 2], fill=hx(cap[1]))
            for xx in range(x - 1, x + w + 1, 2):
                px[xx, y - 3] = hx(cap[0])
        for i, yy in enumerate(range(y + 3, y + h - 2, 5)):
            for xx in range(x + 2, x + w - 2, 3):
                px[xx, yy] = hx(window_off if (gap and i == 1 and xx == x + 2) else window)
    tower(52, 12, 11, 38, True)
    tower(66, 22, 9, 28, False)
    tower(41, 25, 9, 25, False)
    d.line([63, 30, 65, 30], fill=hx(light))
    d.line([50, 34, 51, 34], fill=hx(light))


def ground(img, top_light, top, under, tex):
    px = img.load()
    isl = island_line()
    for x, y in enumerate(isl):
        for yy in range(y, H):
            dd = yy - y
            c = top_light if dd == 0 and x < 60 else top if dd == 0 else under if dd < 2 else block_tex(x, yy, tex, 4, 3)
            px[x, yy] = hx(c)
    return isl


def plants(img, isl, rows, pal, ink, accent):
    px = img.load()
    for i, x in enumerate((14, 30, 82)):
        r = rows if i != 1 else rows[2:]
        stamp(img, x, isl[x + 3] - len(r), r, pal)
        px[x + 3, isl[x + 3] - len(r)] = hx(accent)
    cols = {hx(c)[:3] for c in list(pal.values()) + [accent]}
    outline(img, lambda x, y: px[x, y][:3] in cols, ink)


# ---------------------------------------------------------------- Oberwelt

def overworld():
    """Echte Oberwelt bei Tag (Luca: Konsistenz mit der Dimension selbst): eckige Sonne, flache Block-Wolken,
    Schneeberge, Eichenwald, ein Dorfhaus, Fluss, Grasblöcke mit Mohn und Löwenzahn."""
    img = Image.new('RGBA', (W, H), hx('#000000'))
    bands(img, 0, 46, ['#4E7FD0', '#5A8EDA', '#6A9EE2', '#7CAEE8', '#90BEEC', '#A8CEF0'])
    px = img.load()
    d = ImageDraw.Draw(img)
    # Sonne: Minecraft-Quadrat mit Schein
    glow(img, 20, 11, (26, 20), '#FFF0B0', 0.6)
    d.rectangle([16, 7, 23, 14], fill=hx('#FFE27A'))
    d.rectangle([18, 9, 21, 12], fill=hx('#FFF6D0'))
    # flache Block-Wolken (gleiche Dicke, eine kürzer)
    for x, y, w in ((40, 9, 18), (70, 6, 22), (92, 15, 12)):
        d.rectangle([x, y, x + w, y + 2], fill=hx('#F4F8FC'))
        d.line([x, y + 3, x + w, y + 3], fill=hx('#C8D8E8'))
    # ferne Berge mit Schnee
    far = ridge(3, 33, 10, 0.55)
    fill_ridge(img, far, ['#8EA4BE', '#7A90AE', '#6C82A2', '#607496'])
    for x, y in enumerate(far):
        if y < 29:
            for yy in range(y, min(y + 3, 30)):
                px[x, yy] = hx('#F4F8FC' if yy == y else '#D8E4EE')
    # Waldhügel
    mid = ridge(11, 42, 4, 0.5)
    fill_ridge(img, mid, ['#5E9A46', '#4C843C', '#3E7034', '#335E2C'])
    # Eichen: Blätter-Quadrate in gleichem Abstand, eine größer
    def oak(x, y, big=False):
        s = 7 if big else 5
        for yy in range(y, y + s):
            for xx in range(x, x + s):
                px[xx, yy] = hx(block_tex(xx, yy, ['#3E7A30', '#4A8A38', '#336828', '#58983F'], 2, 6))
        d.line([x, y, x + s - 1, y], fill=hx('#6AAA4A'))
        d.line([x + s // 2, y + s, x + s // 2, y + s + 3], fill=hx('#6A4A2A'))
    for i, x in enumerate((8, 18, 28, 92, 102)):
        oak(x, 34 - (1 if i == 2 else 0), big=(i == 2))
    # Dorfhaus: Bruchstein-Sockel, Eichenbretter, Stamm-Ecken, Glasfenster, Treppen-Dach
    hx0, hy0 = 50, 30
    for yy in range(hy0, hy0 + 14):
        for xx in range(hx0, hx0 + 18):
            if yy >= hy0 + 10:
                c = block_tex(xx, yy, ['#7C7C7C', '#8E8E8E', '#6A6A6A', '#9A9A9A'], 2, 7)
            else:
                c = '#B08A52' if (yy - hy0) % 3 else '#94703E'
            px[xx, yy] = hx(c)
    for xx in (hx0, hx0 + 17):
        d.line([xx, hy0, xx, hy0 + 9], fill=hx('#6A4A2A'))
    d.rectangle([hx0 + 4, hy0 + 3, hx0 + 6, hy0 + 5], fill=hx('#A8D8F0'))
    d.rectangle([hx0 + 11, hy0 + 3, hx0 + 13, hy0 + 5], fill=hx('#A8D8F0'))
    px[hx0 + 4, hy0 + 3] = hx('#E8F6FF')
    d.rectangle([hx0 + 8, hy0 + 6, hx0 + 9, hy0 + 13], fill=hx('#6A4A2A'))
    for i in range(6):
        d.line([hx0 - 1 + i * 2, hy0 - 1 - i, hx0 + 18 - i * 2, hy0 - 1 - i], fill=hx('#7A5A34' if i % 2 else '#94703E'))
    # Fluss
    d.rectangle([60, 46, W - 1, 53], fill=hx('#3A6EC0'))
    d.line([60, 46, W - 1, 46], fill=hx('#7EAEE6'))
    for i, x in enumerate(range(64, W - 4, 8)):
        if i != 2:
            d.line([x, 49 + i % 2 * 2, x + 3, 49 + i % 2 * 2], fill=hx('#6A9EE0'))
    # Vordergrund: Grasblöcke mit Erde
    fg = [54 + (1 if 34 < x < 66 else 0) - (1 if x > 92 else 0) for x in range(W)]
    for x, y in enumerate(fg):
        if x > 60 and y > 53:
            pass
        for yy in range(y, H):
            dd = yy - y
            c = ('#8ACB4E' if x < 50 else '#79BA44') if dd == 0 else '#5EA23A' if dd == 1 else \
                block_tex(x, yy, ['#7A5A3A', '#8A6A44', '#6A4C30', '#946E48'], 4, 1)
            px[x, yy] = hx(c)
    # Blumen: Mohn und Löwenzahn, Gras-Büschel
    for x, petal in ((12, '#D8302A'), (26, '#F4D030'), (44, '#D8302A'), (88, '#F4D030'), (100, '#D8302A')):
        y = fg[x]
        px[x, y - 3] = hx(petal)
        px[x - 1, y - 2], px[x + 1, y - 2] = hx(petal), hx(petal)
        px[x, y - 2] = hx('#2A1A10' if petal == '#D8302A' else '#E8A020')
        px[x, y - 1] = hx('#3E8A2E')
    for x in (6, 34, 70, 80):
        y = fg[x]
        px[x, y - 1], px[x + 1, y - 2], px[x + 2, y - 1] = hx('#5EA23A'), hx('#4A8A30'), hx('#5EA23A')
    for x, y in ((74, 48), (96, 51)):
        sparkle(img, x, y, '#FFFFFF', '#CFE8FA')
    frame(img, ['#3A2614', '#5A3C20', '#7A5530', '#A07444'], '#1E1208', ['#6E5A2A', '#A8873E', '#E0C26A', '#FFF2B8'])
    return img


# ---------------------------------------------------------------- Nether

def nether():
    """Echter Nether: Netherrack-Decke mit Glowstone, Lavameer und Lavafall, Netherfestung aus Netherziegeln,
    Karmesinwald (Pilz mit Netherwarzen-Kappe und Schroomlight), Ghast in der Ferne, aufsteigende Glut."""
    img = Image.new('RGBA', (W, H), hx('#000000'))
    bands(img, 0, 52, ['#2A0606', '#3A0A08', '#4E1008', '#64180A', '#7A220C', '#8E2E10'])
    px = img.load()
    d = ImageDraw.Draw(img)
    glow(img, 56, 66, (74, 34), '#FF7A1A', 0.7)
    # Decke aus Netherrack mit Glowstone-Trauben
    roof = [5 + int(2 * math.sin(x / 4.0)) + (3 if 36 < x < 50 else 0) for x in range(W)]
    for x, y in enumerate(roof):
        for yy in range(0, y):
            px[x, yy] = hx(block_tex(x, yy, ['#6A2222', '#7A2A28', '#5A1C1C', '#8A3230'], 3, 8))
    for x in (20, 44, 86):
        yy = roof[x]
        stamp(img, x - 2, yy, ["gGGg", "GgGG", ".gG."], {'g': '#C8902A', 'G': '#FFD870'})
        glow(img, x, yy + 1, (11, 9), '#FFC860', 0.5)
    # ferne Netherrack-Klippen
    far = ridge(7, 38, 9, 0.6)
    fill_ridge(img, far, ['#6A2426', '#561C20', '#46161A', '#381216'])
    # Ghast rechts oben: weißer Würfel mit Tentakeln
    stamp(img, 88, 14, ["wwwwwww", "wWWWWWw", "wkWWWkw", "wWWkWWw", "wwwwwww", ".s.s.s.", ".s...s.", "...s..."],
          {'w': '#D8D8D8', 'W': '#F2F2F2', 'k': '#5A5A5A', 's': '#C0C0C0'})
    # Netherfestung: Brücke aus Netherziegeln mit Pfeilern, ein Pfeiler gebrochen, Turm mit Fenster
    def brick(x, y):
        row = y // 2
        return '#2A0E12' if y % 2 == 0 or (x + (row % 2) * 2) % 4 == 0 else '#46181E'
    for yy in range(28, 32):
        for xx in range(8, 104):
            px[xx, yy] = hx(brick(xx, yy))
    d.line([8, 27, 103, 27], fill=hx('#5E2430'))
    for xx in range(8, 104, 3):
        px[xx, 26] = hx('#46181E')
    for i, x in enumerate(range(14, 100, 13)):
        bottom = 38 if i == 3 else 52
        for yy in range(32, bottom):
            for xx in range(x, x + 3):
                px[xx, yy] = hx(brick(xx, yy))
    for yy in range(16, 28):
        for xx in range(64, 74):
            px[xx, yy] = hx(brick(xx, yy))
    for xx in range(64, 74, 2):
        px[xx, 15] = hx('#46181E')
    d.rectangle([68, 20, 69, 22], fill=hx('#FF9A3A'))
    # Lavameer in harten Stufen, Wellen-Muster mit Bruch
    for yy in range(52, H):
        k = min(3, (yy - 52) // 3)
        c = ['#FFD35A', '#FFA42A', '#F0741C', '#C94A12'][k]
        for x in range(W):
            px[x, yy] = hx(c)
    for i, x in enumerate(range(40, W, 9)):
        if i != 3:
            d.line([x, 55, x + 4, 55], fill=hx('#FFF0A0'))
    # Lavafall aus der rechten Klippe
    d.line([96, 30, 96, 52], fill=hx('#FF8A2A'))
    d.line([97, 30, 97, 52], fill=hx('#FFC24A'))
    # Vordergrund links: Netherrack mit Karmesin-Nyliumdecke, Karmesinpilz (Riesenpilz)
    left = [42 + max(0, x - 10) // 2 if x < 36 else H for x in range(W)]
    for x in range(W):
        for yy in range(left[x], H):
            dd = yy - left[x]
            c = '#B8242C' if dd == 0 else '#8A1A22' if dd == 1 else block_tex(x, yy, ['#7A2A2A', '#8A3230', '#62201F', '#9A3A34'], 4, 2)
            px[x, yy] = hx(c)
    # Karmesinpilz steht auf der Klippe: Stamm endet im Nylium (Luca 21.12.: „sitzt falsch“)
    cap = ["..wwwwwww..", ".wWWWWWWWw.", "wWWlWWWWWWw", "wWWWWWWlWWw", "wwwwwwwwwww", ".w.w.ss.w.w"]
    stem_x, ground_y = 6 + 5, left[6 + 5]
    top = ground_y - len(cap) - 8
    stamp(img, 6, top, cap + [".....s" + ("S" if i % 2 else "s") + "...." for i in range(8)],
          {'w': '#8A1418', 'W': '#B01E24', 'l': '#FFB870', 's': '#7A2A44', 'S': '#9A3A5A'})
    stamp(img, 24, left[25] - 3, [".r.", "rRr", ".s."], {'r': '#8A1418', 'R': '#C02A30', 's': '#7A2A44'})
    cols = {hx(c)[:3] for c in ('#8A1418', '#B01E24', '#FFB870', '#7A2A44', '#9A3A5A', '#C02A30')}
    outline(img, lambda x, y: px[x, y][:3] in cols, '#1A0406')
    for x, y, big in ((34, 44, False), (52, 40, True), (64, 47, False), (82, 42, False), (46, 22, False)):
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
