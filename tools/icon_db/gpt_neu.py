#!/usr/bin/env python3
"""Neue Icons im Stil des Icon-Bogens vom Besitzer (tools/assets/gpt_icons, „So sollen unsere Icons aussehen“).

Zwei Wege:
  1. Farbvarianten: ein vorhandenes Bogen-Icon, eine Farbfamilie (Farbton-Bereich) wird auf eine andere Rampe gelegt.
     Die Helligkeitsfolge bleibt, also bleiben Kontur, Fase, Glanz und Rauschen des Originals erhalten.
     Beispiel: Kistenschlüssel in vier Steinfarben, Tränke, Geschenke, Banner.
  2. Neue Motive mit juwelen_kit (gleiche Regeln: 1 px getönte Kontur rundum, Fase oben links, satte Rampen,
     Glanzkette, Nieten, 3/4-Ansicht bei Kästen, Funkeln in der Gegenfarbe), Größe wie der Bogen (32 bis 40 px).

Nichts davon kommt automatisch ins Pack: Ausgabe nach tools/icon_db/gpt/neu/ zum Anschauen.
Aufruf: python3 tools/icon_db/gpt_neu.py [ausgabe-ordner]
"""
import colorsys
import math
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from juwelen_kit import RAMPS, Sprite, rgb  # noqa: E402
from juwelen_test5 import disc_pts, erode, poly, ring_of  # noqa: E402

SRC = os.path.join(os.path.dirname(HERE), "assets", "gpt_icons")


# ------------------------------------------------------------------------------------------------ Farbvarianten
def _hue_in(h, rng):
    a, b = rng
    return a <= h <= b if a <= b else (h >= a or h <= b)


def recolor(name, ramp, hue, sat_min=0.35, keep_dark=40):
    """Pixel der Farbfamilie `hue` (Grad-Bereich, darf über 0 laufen) auf `ramp` legen, nach Helligkeitsrang.
    Sehr dunkle Pixel (Kontur) bleiben, damit die Silhouette gleich bleibt."""
    im = Image.open(os.path.join(SRC, "art_%s.png" % name)).convert("RGBA")
    px = im.load()
    sel, dark = [], []
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if not a:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            l = 0.299 * r + 0.587 * g + 0.114 * b
            if s >= sat_min and _hue_in(h * 360, hue):
                if l > keep_dark:
                    sel.append((x, y, l))
                elif l > 12:
                    dark.append((x, y, l))
    if not sel:
        raise ValueError("keine Pixel in %s für Farbton %s" % (name, hue))
    lo = min(s[2] for s in sel)
    hi = max(s[2] for s in sel)
    cols = [rgb(c) for c in ramp]
    out = im.copy()
    op = out.load()
    for x, y, l in sel:
        t = (l - lo) / max(1.0, hi - lo) * (len(cols) - 1)
        i = min(len(cols) - 2, int(t))
        f = t - i
        c = tuple(int(cols[i][k] * (1 - f) + cols[i + 1][k] * f) for k in range(3))
        op[x, y] = c + (255,)
    # dunkle Familien-Töne (getönte Kontur, Schatten in Falten): dunkelste Rampenstufe, abgedunkelt wie die Vorlage
    for x, y, l in dark:
        k = l / max(1.0, lo)
        op[x, y] = tuple(int(v * 0.55 * k + 4) for v in cols[0]) + (255,)
    return out


# zusätzliche Rampen nur für Varianten (dunkel -> hell)
RAMPS = dict(RAMPS)
RAMPS["zitrone"] = ["#7A4A00", "#B07800", "#E0A800", "#F5CE0A", "#F9E83D", "#FAF689", "#FBFAD0"]
RAMPS["amethyst_hell"] = RAMPS["amethyst"][1:]   # ohne die fast schwarze Stufe, sonst kippt der Stein in Linien
RAMPS["rosa"] = ["#5E0638", "#8E0E58", "#C21C7C", "#E83C9E", "#F56EBE", "#FAA6D8", "#FCE0F0"]

ROT = (330, 18)
GOLD = (22, 62)
BLAU = (170, 260)
VARIANTEN = [
    # Kistenschlüssel je Seltenheit (Stein im Griff), Basis: goldener Schlüssel mit Rubin
    ("schluessel_saphir", "schluessel_gold", "saphir", ROT),
    ("schluessel_smaragd", "schluessel_gold", "smaragd", ROT),
    ("schluessel_amethyst", "schluessel_gold", "amethyst_hell", ROT),
    # Tränke (Booster): Rot -> Gold (Glück), Eis (Flug), Orange-Feuer (Hitze)
    ("trank_gold", "trank_rot", "zitrone", ROT),
    ("trank_eis", "trank_rot", "eis", ROT),
    ("trank_rosa", "trank_rot", "rosa", ROT),
    # Geschenke: Schleife umfärben
    ("geschenk_blau", "geschenk_rot", "saphir", ROT),
    ("geschenk_violett", "geschenk_rot", "amethyst_hell", ROT),
    ("geschenk_gruen", "geschenk_rot", "smaragd", ROT),
    # Banner: Stoff umfärben (Krone bleibt Gold)
    ("banner_blau", "banner_rot", "saphir", ROT),
    ("banner_gruen", "banner_rot", "smaragd", ROT),
    # Edelsteine und Metall
    ("edelstein_gelb", "edelstein_rot", "gold", ROT),
    ("edelstein_violett", "edelstein_blau", "amethyst_hell", BLAU),
    ("schloss_eisen", "schloss_gold", "eisen", GOLD),
    ("barren_kupfer", "barren_gold", "leder", GOLD),
]


# ------------------------------------------------------------------------------------------------ neue Motive
FASE = (0.10, -0.06)   # gemessen im Bogen: Fase oben im Mittel +29 (Juwelenshop +38), also weicher als das Kit-Standard
def truhe():
    """Schatztruhe (für Crates): gewölbter Deckel, Holz aus dem Bogen, Goldbeschläge, Schloss, Nieten."""
    W, H = 38, 34
    sp = Sprite(W, H)
    lid = poly(W, H, [(3, 15), (3, 9), (6, 5), (11, 3), (26, 3), (31, 5), (34, 9), (34, 15)])
    body = poly(W, H, [(3, 16), (34, 16), (34, 31), (3, 31)])
    sp.fill(lid, "leder", base=0.55, amp=0.35, depth=4, grad=0.2)
    sp.fill(body, "leder", base=0.42, amp=0.3, depth=3, grad=0.15)
    # Bretter: Fugen gleichmäßig, eine Fuge bei x=20 unterbrochen (bewusster Bruch)
    for y in (21, 26):
        sp.line([(x, y) for x in range(4, 34) if not (y == 26 and 18 <= x <= 20)])
    sp.line([(x, 8) for x in range(6, 32)])
    sp.line([(x, 15) for x in range(3, 35)])
    # Beschläge: zwei senkrechte Goldbänder, Rand unten
    for x0 in (7, 27):
        band = {(x, y) for x in range(x0, x0 + 4) for y in range(2, 32) if (x, y) in lid or (x, y) in body}
        sp.fill(band, "gold", base=0.55, amp=0.4, depth=1)
        for y in (6, 19, 28):                                  # Nieten
            sp.put(x0 + 1, y, "gold", 1.0)
            sp.put(x0 + 2, y + 1, "gold", 0.05)
    rim = {(x, y) for x in range(3, 35) for y in (29, 30, 31)}
    sp.fill(rim, "gold", base=0.45, amp=0.35, depth=1)
    # Schloss: Platte mit Schlüsselloch
    plate = poly(W, H, [(15, 12), (22, 12), (22, 20), (19, 22), (18, 22), (15, 20)])
    sp.fill(plate, "gold", base=0.6, amp=0.45, depth=2)
    sp.line([(18, 15), (19, 15), (18, 16), (19, 16), (18, 17), (18, 18)])
    sp.gloss(16, 13)
    for gx, gy in ((8, 3), (9, 3), (12, 4)):
        sp.gloss(gx, gy, (252, 236, 170))
    sp.sparkle(35, 2, 5, "eis")
    sp.sparkle(1, 22, 3, "eis")
    return sp.render(noise=10, seed=21, fase=FASE)


def krone():
    """Krone (Ränge): Goldreif mit drei Zacken, Kugeln auf den Spitzen, Saphir in der Mitte, Rubine außen."""
    W, H = 38, 32
    sp = Sprite(W, H)
    top = poly(W, H, [(4, 20), (4, 8), (11, 15), (18, 4), (19, 4), (26, 15), (33, 8), (33, 20)])
    band = poly(W, H, [(4, 21), (33, 21), (33, 28), (4, 28)])
    sp.fill(top, "gold", base=0.52, amp=0.26, depth=4, grad=0.2)
    sp.fill(band, "gold", base=0.45, amp=0.3, depth=2, grad=0.1)
    sp.line([(x, 21) for x in range(4, 34)])
    for cx, cy, r in ((4.5, 6.5, 2.2), (18.5, 3.0, 2.4), (33.5, 6.5, 2.2)):
        sp.disc(cx, cy, r, "gold", base=0.6, spread=0.55)
    sp.gem(18, 14, 3, "saphir")
    sp.gem(10, 24, 2, "rot")
    sp.gem(27, 24, 2, "rot")
    for x in (14, 18, 22):                                    # Perlenreihe im Reif, gleichmäßig
        sp.put(x, 24, "gold", 0.95)
        sp.put(x + 1, 25, "gold", 0.15)
    sp.put(18, 25, "gold", 0.4)                                # mittlere Perle etwas tiefer (Bruch)
    for gx, gy in ((6, 10), (6, 11), (7, 12), (5, 22)):
        sp.gloss(gx, gy, (252, 244, 190))
    sp.sparkle(31, 1, 5, "saphir")
    sp.sparkle(2, 30, 3, "saphir")
    return sp.render(noise=10, seed=5, fase=FASE)


def pokal():
    """Pokal (Bestenliste): Goldbecher mit Henkeln, Smaragd, dunkler Holzsockel mit Goldplakette."""
    W, H = 36, 38
    sp = Sprite(W, H)
    cup = poly(W, H, [(8, 3), (27, 3), (27, 10), (25, 16), (21, 20), (14, 20), (10, 16), (8, 10)])
    stem = poly(W, H, [(16, 20), (19, 20), (19, 25), (16, 25)])
    foot = poly(W, H, [(12, 25), (23, 25), (24, 27), (11, 27)])
    base = poly(W, H, [(8, 28), (27, 28), (27, 35), (8, 35)])
    handles = set()
    for cx in (7.0, 28.0):
        handles |= {p for p in disc_pts(cx, 9.0, 4.6) if p not in disc_pts(cx, 9.0, 2.4)}
    handles -= cup
    sp.fill(handles, "gold", base=0.45, amp=0.35, depth=1)
    sp.fill(cup, "gold", base=0.48, amp=0.28, depth=5, grad=0.18)
    sp.fill(stem | foot, "gold", base=0.5, amp=0.45, depth=2)
    sp.fill(base, "holz", base=0.55, amp=0.35, depth=2, grad=0.1)
    plate = {(x, y) for x in range(12, 24) for y in range(30, 34)}
    sp.fill(plate, "gold", base=0.55, amp=0.4, depth=1)
    sp.line([(x, 4) for x in range(9, 27)])
    sp.gem(17, 11, 3, "smaragd")
    for gx, gy in ((10, 6), (10, 7), (10, 8), (11, 12)):
        sp.gloss(gx, gy, (252, 246, 205))
    sp.sparkle(32, 2, 7, "saphir")
    sp.sparkle(3, 20, 5, "saphir")
    sp.sparkle(31, 23, 3, "saphir")
    return sp.render(noise=10, seed=4, fase=FASE)


def zahnrad():
    """Zahnrad (Einstellungen): Stahl, 8 Zähne, Goldnabe mit Saphir."""
    W, H = 36, 36
    sp = Sprite(W, H)
    cx, cy = 17.5, 17.5
    gear = set()
    for y in range(H):
        for x in range(W):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            tooth = (math.cos(8 * a) > 0.35)
            if d <= 12.2 or (tooth and d <= 16.0):
                gear.add((x, y))
    hole = disc_pts(cx, cy, 7.4)
    sp.fill(gear - hole, "stahl", base=0.5, amp=0.28, depth=3, grad=0.18)
    sp.line(ring_of(disc_pts(cx, cy, 10.6)) - disc_pts(cx, cy, 9.6))
    hub = disc_pts(cx, cy, 6.6)
    sp.fill(hub, "gold", base=0.5, amp=0.45, depth=2)
    sp.gem(17, 17, 3, "saphir")
    for i in range(8):                                        # Nieten zwischen den Zähnen, eine fehlt (Bruch)
        if i == 5:
            continue
        a = (i + 0.5) * math.pi / 4
        x, y = int(cx + 11.2 * math.cos(a)), int(cy + 11.2 * math.sin(a))
        sp.put(x, y, "stahl", 1.0)
    sp.gloss(8, 8)
    sp.gloss(9, 7, (236, 240, 248))
    sp.sparkle(32, 3, 5, "gold")
    return sp.render(noise=10, seed=8, fase=FASE)


def herz():
    """Herz (Leben, Freunde, Favorit): Rubinrot, Glanzkette oben links, Gegenlicht unten rechts."""
    W, H = 34, 30
    sp = Sprite(W, H)
    pts = set()
    for y in range(H):
        for x in range(W):
            u = (x + 0.5 - 17) / 13.0
            v = -(y + 0.5 - 15.5) / 12.0
            if (u * u + v * v - 1) ** 3 - u * u * v ** 3 <= 0:
                pts.add((x, y))
    sp.fill(pts, "rot", base=0.5, amp=0.5, depth=9, grad=0.3)
    sp.line([(x, y) for (x, y) in pts if (x, y + 1) in pts and (x, y + 2) not in pts and 12 < x < 22])  # Spitze unten
    for gx, gy in ((7, 6), (8, 5), (6, 7), (6, 8)):
        sp.gloss(gx, gy, (252, 220, 210))
    sp.gloss(9, 5)
    sp.put(22, 19, "rot", 0.95)
    sp.put(21, 20, "rot", 0.85)
    sp.sparkle(30, 2, 5, "gold")
    sp.sparkle(2, 24, 3, "gold")
    return sp.render(noise=8, seed=11, fase=FASE)


def stern():
    """Stern (XP, Favorit, Bewertung): 5 Zacken, jede Zacke geteilt in Licht- und Schattenhälfte (Facette)."""
    W, H = 36, 34
    sp = Sprite(W, H)
    cx, cy = 17.5, 18.0
    outer, inner = 16.5, 7.0
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5
        r = outer if i % 2 == 0 else inner
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    star = poly(W, H, pts)
    for (x, y) in star:
        a = math.atan2(y + 0.5 - cy, x + 0.5 - cx) + math.pi / 2       # 0 = nach oben
        seg = (a / (2 * math.pi / 5)) % 1.0                              # Lage innerhalb einer Zacke
        lit = seg < 0.5                                                   # linke Hälfte jeder Zacke im Licht
        light_side = -math.sin(a) * 0.5 - math.cos(a) * 0.5               # Zacken oben links heller
        s = (0.72 if lit else 0.38) + 0.18 * light_side
        sp.put(x, y, "gold", s)
    for (x, y) in star:
        a = math.atan2(y + 0.5 - cy, x + 0.5 - cx) + math.pi / 2
        seg = (a / (2 * math.pi / 5)) % 1.0
        if abs(seg - 0.5) < 0.03 and math.hypot(x + 0.5 - cx, y + 0.5 - cy) > 3:
            sp.line([(x, y)])                                             # Grat jeder Zacke
    sp.gloss(14, 9)
    sp.gloss(15, 8, (252, 244, 190))
    sp.sparkle(31, 3, 5, "amethyst")
    sp.sparkle(4, 30, 3, "amethyst")
    return sp.render(noise=8, seed=3, fase=FASE)


def haus():
    """Haus (Grundstück, Home): Ziegeldach, helles Holz, Tür, leuchtendes Fenster."""
    W, H = 38, 36
    sp = Sprite(W, H)
    wall = poly(W, H, [(7, 17), (30, 17), (30, 33), (7, 33)])
    roof = poly(W, H, [(2, 18), (18, 3), (19, 3), (35, 18)])
    chimney = poly(W, H, [(26, 4), (29, 4), (29, 11), (26, 8)])
    sp.fill(chimney, "stein", base=0.5, amp=0.35, depth=1)
    sp.fill(wall, "holz_hell", base=0.45, amp=0.3, depth=2, grad=0.15)
    for y in (21, 25, 29):
        sp.line([(x, y) for x in range(8, 30) if not (y == 25 and x == 14)])
    sp.fill(roof, "leder", base=0.5, amp=0.3, depth=3, grad=0.2)
    for i, y in enumerate((8, 12, 16)):                     # Ziegelreihen
        sp.line([(x, y) for x in range(0, W) if (x, y) in roof])
        for x in range(0, W):
            if (x, y + 2) in roof and (x + i * 2) % 5 == 0:
                sp.line([(x, y + 1), (x, y + 2)])
    door = poly(W, H, [(11, 24), (16, 24), (16, 33), (11, 33)])
    sp.fill(door, "holz", base=0.55, amp=0.3, depth=1)
    sp.put(15, 29, "gold", 0.9)
    win = poly(W, H, [(21, 21), (27, 21), (27, 27), (21, 27)])
    sp.fill(win, "feuer", base=0.6, amp=0.25, depth=2)
    sp.line([(24, y) for y in range(21, 28)], "holz")
    sp.line([(x, 24) for x in range(21, 28)], "holz")
    sp.gloss(18, 5, (250, 220, 190))
    sp.sparkle(4, 4, 5, "eis")
    return sp.render(noise=10, seed=6, fase=FASE)


def ticket():
    """Ticket / Gutschein: Pergament mit Kerben, Perforation, roter Stern-Stempel."""
    W, H = 38, 26
    sp = Sprite(W, H)
    body = poly(W, H, [(2, 4), (35, 4), (35, 22), (2, 22)])
    for cy in (13,):
        body -= disc_pts(1.5, cy + 0.5, 3.2)
        body -= disc_pts(36.5, cy + 0.5, 3.2)
    sp.fill(body, "pergament", base=0.55, amp=0.35, depth=3, grad=0.15)
    sp.line([(27, y) for y in range(6, 21) if y % 2 == 0 and y != 14])      # Perforation, einmal ausgelassen
    sp.line([(x, 7) for x in range(5, 24)])
    sp.line([(x, 19) for x in range(5, 24)])
    seal = disc_pts(14.5, 13.5, 4.2)
    sp.fill(seal, "rot", base=0.5, amp=0.4, depth=2)
    for x, y in ((14, 11), (14, 12), (12, 13), (13, 13), (14, 13), (15, 13), (16, 13), (14, 14), (13, 15), (15, 15)):
        sp.put(x, y, "gold", 0.9 if y < 14 else 0.6)
    sp.put(31, 12, "gold", 0.8)
    sp.put(31, 14, "gold", 0.6)
    sp.gloss(4, 6)
    sp.sparkle(35, 1, 5, "saphir")
    return sp.render(noise=8, seed=12, fase=FASE)


NEU = [("truhe", truhe), ("krone", krone), ("pokal", pokal), ("zahnrad", zahnrad), ("herz", herz),
       ("stern", stern), ("haus", haus), ("ticket", ticket)]


def overview(out_png, groups, z=4, cols=14):
    """Kontaktbogen auf dem dunklen Kastenton: je Gruppe Titel, Icons in z-fach mit Namen, darunter 1x und 2x."""
    from PIL import ImageDraw, ImageFont
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
        big = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    except OSError:
        font = big = ImageFont.load_default()
    cell = 46 * z
    rows = []
    for title, items in groups:
        rows.append(("t", title))
        for i in range(0, len(items), cols):
            rows.append(("i", items[i:i + cols]))
    hgt = sum(44 if k == "t" else cell + 22 + 50 + 30 for k, _ in rows) + 10
    img = Image.new("RGB", (cols * cell + 20, hgt), (40, 30, 20))
    d = ImageDraw.Draw(img)
    y = 10
    for k, v in rows:
        if k == "t":
            d.text((14, y + 8), v, fill=(250, 226, 150), font=big)
            y += 44
            continue
        for i, (name, im) in enumerate(v):
            x0 = 10 + i * cell
            big_im = im.resize((im.width * z, im.height * z), Image.NEAREST)
            img.paste(big_im, (x0 + (cell - big_im.width) // 2, y + (cell - big_im.height) // 2), big_im)
            d.text((x0 + 6, y + cell + 2), name, fill=(220, 210, 190), font=font)
            img.paste(im, (x0 + 10, y + cell + 22), im)
            two = im.resize((im.width * 2, im.height * 2), Image.NEAREST)
            img.paste(two, (x0 + 60, y + cell + 22), two)
        y += cell + 22 + 50 + 30
    img = img.crop((0, 0, img.width, y))
    img.save(out_png)


def main(out):
    os.makedirs(out, exist_ok=True)
    var, neu = [], []
    for name, src, ramp, hue in VARIANTEN:
        im = recolor(src, RAMPS[ramp], hue)
        im.save(os.path.join(out, "art_%s.png" % name))
        var.append((name, im))
    for name, fn in NEU:
        im = fn()
        im.save(os.path.join(out, "art_%s.png" % name))
        neu.append((name, im))
    bogen = [(f[4:-4], Image.open(os.path.join(SRC, f)).convert("RGBA"))
             for f in sorted(os.listdir(SRC)) if f.startswith("art_")]
    overview(os.path.join(os.path.dirname(out), "uebersicht.png"),
             [("Neu gezeichnet im Bogen-Stil (%d)" % len(neu), neu),
              ("Farbvarianten aus dem Bogen (%d)" % len(var), var),
              ("Bogen des Besitzers, pixelgenau ausgeschnitten (%d)" % len(bogen), bogen)])
    print("gespeichert:", len(VARIANTEN), "Varianten,", len(NEU), "neue Motive ->", out)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "gpt", "neu"))
