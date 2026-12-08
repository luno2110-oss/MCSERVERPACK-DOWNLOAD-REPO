#!/usr/bin/env python3
"""Billard-Grafik (8-Ball, 07.12.): Kugeln als flache Bilder (werden im Spiel zur Kamera gedreht wie die Plinko-Kugel)
und Würfel-Materialien für Tisch und Queue. Stil nach tools/icon_db/STYLE.md: Licht oben links, Rampen mit 4 bis 5
Stufen, 1-px-Kontur fast schwarz und leicht getönt, Glanzpunkt.

Schreibt in das Pack (Ordner assets/kuby):
  * bb_0 .. bb_15  Kugeln 16 x 16 (0 weiß, 1-7 Volle, 8 schwarz, 9-15 Halbe mit weißen Kappen)
  * m_hd_pool_felt     Filz (Casino-Grün wie Blackjack, Poker, Roulette; leichtes Gewebe-Flimmern)
  * m_hd_pool_cushion  Bande (dunkleres Casino-Grün)
  * m_hd_pool_cab      Korpus: lackiertes Mahagoni, Maserung längs, Lacklicht oben
  * m_hd_pool_rail     Rahmen und Sockel: dunkler Lack (Ebenholz-Braun)
  * m_hd_pool_leg      Beine: schwarzer Lack mit Lichtkante links
  * m_hd_pool_brass    poliertes Messing-Gold für Kappen, Linien, Rahmen (tiefer als hd_gold, mit Glanzstreifen)
  * m_hd_pool_pocket   Taschenloch: runde, fast schwarze Scheibe mit durchsichtigen Ecken
  * m_hd_pool_hole     Tasche (fast schwarz mit Lederrand)
  * m_hd_pool_cue      Queue-Schaft (helles Ahorn), m_hd_pool_butt Griff (Ebenholz mit rotem Ring)

Aufruf: python3 tools/build_billard.py [pack] [--sheet bild.png]
"""
import json
import math
import os
import random
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import build_casino as bc  # noqa: E402

rgb = bc.rgb
T = (0, 0, 0, 0)


def ramp(*hexes):
    return [rgb(h) for h in hexes]


# Kugelfarben (Volle 1-7, die Halben 9-15 tragen dieselbe Farbe): je Rampe Schatten (kühler) bis Licht (wärmer)
BALL = {
    1: ramp("7A5404", "B8860A", "E8B414", "F8D44A", "FCEFA0"),   # gelb
    2: ramp("0C1C5A", "142E8E", "2448C0", "4A70E0", "9AB6F6"),   # blau
    3: ramp("5A0A10", "8E141C", "C8202A", "EA4A44", "FCA08E"),   # rot
    4: ramp("2A0C46", "44146E", "622498", "8A48C0", "C8A0EA"),   # lila
    5: ramp("6A2A04", "A2440A", "D8661A", "F48E3A", "FCC890"),   # orange
    6: ramp("063A1C", "0C5A2C", "16823E", "34A85A", "8ED8A0"),   # grün
    7: ramp("3A0A08", "5C1410", "82201A", "A63A2C", "DA8A76"),   # weinrot
    8: ramp("06060A", "121218", "1E1E28", "34343F", "7A7A88"),   # schwarz
}
WHITE = ramp("8E8A80", "B8B4A8", "DCD8CC", "F0ECE2", "FCFAF4")
INK = rgb("14101A")


def ball(n):
    """Kugel 16 x 16, Radius 6,2 wie die Plinko-Kugel (im Spiel: Durchmesser 0,775 der Bildgröße)."""
    img = Image.new("RGBA", (16, 16), T)
    px = img.load()
    cx = cy = 7.5
    r = 6.2
    lx, ly, lz = -0.55, -0.62, 0.56
    color = WHITE if n == 0 else BALL[n if n <= 8 else n - 8]
    stripe = n >= 9
    inside = set()
    for y in range(16):
        for x in range(16):
            dx, dy = (x - cx) / r, (y - cy) / r
            if dx * dx + dy * dy <= 1.0:
                inside.add((x, y))
    for x, y in inside:
        dx, dy = (x - cx) / r, (y - cy) / r
        dz = math.sqrt(max(0.0, 1 - dx * dx - dy * dy))
        lam = max(0.0, dx * lx + dy * ly + dz * lz)
        i = 4 if lam > 0.93 else 3 if lam > 0.72 else 2 if lam > 0.42 else 1 if lam > 0.15 else 0
        rp = color
        # Halbe: breites Farbband um die Mitte, oben und unten weiße Kappen (Band leicht schräg: Drehung sichtbar)
        if stripe and abs(dy + dx * 0.18) > 0.5:
            rp = WHITE
        px[x, y] = rp[i]
    # Zahlenfeld: kleiner weißer Kreis mit dunkler Ziffer-Andeutung (nicht bei der weißen; bei der 8 deutlich)
    if n != 0:
        for (x, y) in ((7, 6), (8, 6), (6, 7), (7, 7), (8, 7), (9, 7), (7, 8), (8, 8)):
            px[x, y] = WHITE[3] if (x, y) != (7, 7) else WHITE[4]
        px[8, 7] = INK if n == 8 else color[1]
        px[7, 8] = INK if n == 8 else color[1]
    # 1-px-Kontur außen
    for y in range(16):
        for x in range(16):
            if (x, y) in inside:
                continue
            if any((x + ax, y + ay) in inside for ax, ay in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = INK
    # Glanzpunkt oben links mit dunklem Nachbarn darunter-rechts (liegt schon in der Rampe)
    px[5, 4] = WHITE[4]
    px[4, 5] = WHITE[3] if n != 8 else color[4]
    return img


def mat(fn, seed=1):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            px[x, y] = fn(x, y, rnd)
    return img


# Filz und Banden im selben Grün wie Blackjack, Poker und Roulette (build_casino_px.FELT, Wunsch des Besitzers 08.12.)
FELT = ramp("1B4D31", "215C3A", "2A6B44", "347A50")
CUSH = ramp("123520", "163F27", "1B4D31", "215C3A")
MAHOG = ramp("2A0C08", "3C140E", "521E14", "6A2A1C", "8A4430")
LACQ = ramp("100808", "1A0E0C", "261612", "342018", "4A3024")
BLACK = ramp("0C0A0E", "16141A", "221E28", "302A38", "4A4456")
BRASS = ramp("4A2E08", "7A5212", "A87A22", "D0A440", "EED27A", "FCF0C0")
POCKET = ramp("030204", "07060A", "0C0A10")
HOLE = ramp("050407", "0C0A0E", "1A1410", "3A2414")
MAPLE = ramp("9A6A34", "BC8A4C", "D8AA6A", "EECA8E")
EBONY = ramp("0E0A0C", "1A1216", "2A1E22", "3C2C30")
RING = ramp("6A0A14", "9A1420", "C8202A", "E84A44")


def felt(x, y, rnd):
    # glatt wie der Roulette-Filz (Besitzer 08.12.: „Glatter, viel zu viel Noise“): die Textur wird über 2 m gestreckt,
    # jedes Pixel-Flimmern wird dort zu einem 15-cm-Fleck. Darum eine einzige Farbe.
    return FELT[1]


def cushion(x, y, rnd):
    # glatt: Kante oben eine Stufe heller (Licht), sonst eine Farbe ohne Flimmern
    return CUSH[2] if y < 2 else CUSH[1]


def hole(x, y, rnd):
    # Ledertasche: Rand braun, innen fast schwarz
    edge = min(x, y, 15 - x, 15 - y)
    if edge == 0:
        return HOLE[3]
    if edge == 1:
        return HOLE[2]
    return HOLE[0] if rnd.random() < 0.8 else HOLE[1]


def cue(x, y, rnd):
    # Maserung längs (in y), Licht von links
    i = 3 if x < 4 else 2 if x < 9 else 1 if x < 13 else 0
    if (x * 7 + y // 3) % 11 == 0:
        i = max(0, i - 1)
    return MAPLE[i]


def butt(x, y, rnd):
    if 6 <= y <= 7:
        return RING[3 if x < 5 else 2 if x < 10 else 1]
    i = 3 if x < 3 else 2 if x < 7 else 1 if x < 12 else 0
    return EBONY[i]


def cab(x, y, rnd):
    # Lack: oben eine Lichtlinie, darunter Maserung in Längsrichtung (Zeilen), unten dunkler (Schatten)
    if y == 0:
        return MAHOG[4] if x % 5 else MAHOG[3]
    if y == 1:
        return MAHOG[3]
    if y >= 14:
        return MAHOG[0]
    if y == 13:
        return MAHOG[1]
    band = (y * 7 + 3) % 5
    i = 2 if band in (0, 2) else 1
    if band == 0 and (x + y) % 6 == 0:
        i = 3
    if rnd.random() < 0.08:
        i = max(1, i - 1)
    return MAHOG[i]


def rail(x, y, rnd):
    if y == 0:
        return LACQ[4]
    if y == 1:
        return LACQ[3]
    if y >= 14:
        return LACQ[0]
    i = 2 if (y * 5 + 1) % 4 == 0 else 1
    if rnd.random() < 0.06:
        i = 2
    return LACQ[i]


def leg(x, y, rnd):
    # schwarzer Lack, senkrechte Lichtkante links, rechts dunkel
    i = 1 if x < 2 else 4 if x < 4 else 3 if x < 6 else 2 if x < 10 else 1 if x < 14 else 0
    if i == 4 and y % 7 == 3:
        i = 3
    return BLACK[i]


def brass(x, y, rnd):
    # Licht oben links, Glanzstreifen schräg, unten dunkler; ein Funkelpunkt im Streifen
    if y <= 1:
        i = 4
    elif y >= 14:
        i = 1
    elif y >= 11:
        i = 2
    else:
        i = 3 if x < 11 else 2
    d = x + y
    if 9 <= d <= 11 and 2 <= y <= 12:
        i = 4
    if (x, y) == (5, 5):
        i = 5
    return BRASS[i]


def pocket(x, y, rnd):
    # runde Scheibe mit durchsichtigen Ecken (ein Quadrat genügt; vier gedrehte Quadrate ergaben einen Zackenstern)
    d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
    if d > 7.9:
        return (0, 0, 0, 0)
    if d > 6.9:
        return POCKET[2]          # Rand des Lochs: eine Stufe heller, damit es rund wirkt
    return POCKET[0] if rnd.random() < 0.8 else POCKET[1]


def pocket_cut(cu, cv):
    """Taschenloch auf der Kappe: nur der Teil der Scheibe, unter dem die Kappe liegt (Pixel mit u >= cu oder v >= cv,
    Seite zum Rand). Der Rest des Lochs liegt unten auf Filzhöhe; vorher schwebte die ganze Scheibe über dem Filz."""
    def fn(x, y, rnd):
        c = pocket(x, y, rnd)
        if c[3] == 0 or (x >= cu or y >= cv):
            return c
        return (0, 0, 0, 0)
    return fn


MATERIALS = {
    "hd_pool_brass": lambda: mat(brass, 19),
    "hd_pool_pocket": lambda: mat(pocket, 20),
    # Eckloch: Kappe ab 4,4 px vor dem Rand der Scheibe (5 cm hinter der Mitte), Mittelloch: nur zum Rand hin (3 cm)
    "hd_pool_pocket_corner": lambda: mat(pocket_cut(12, 12), 20),
    "hd_pool_pocket_side": lambda: mat(pocket_cut(99, 11), 20),
    "hd_pool_cab": lambda: mat(cab, 16),
    "hd_pool_rail": lambda: mat(rail, 17),
    "hd_pool_leg": lambda: mat(leg, 18),
    "hd_pool_felt": lambda: mat(felt, 11),
    "hd_pool_cushion": lambda: mat(cushion, 12),
    "hd_pool_hole": lambda: mat(hole, 13),
    "hd_pool_cue": lambda: mat(cue, 14),
    "hd_pool_butt": lambda: mat(butt, 15),
}


def _sphere(p, cx, cy, r, n, band=0.5):
    """Kugel n in die Zeichenfläche p (bc.Pix): Rampe nach Licht oben links, Halbe mit Kappen, Zahlenfeld, Glanz."""
    color = WHITE if n == 0 else BALL[n if n <= 8 else n - 8]
    lx, ly, lz = -0.55, -0.62, 0.56
    for x, y in p.each():
        dx, dy = (x + 0.5 - cx) / r, (y + 0.5 - cy) / r
        if dx * dx + dy * dy > 1:
            continue
        dz = math.sqrt(max(0.0, 1 - dx * dx - dy * dy))
        lam = max(0.0, dx * lx + dy * ly + dz * lz)
        i = 4 if lam > 0.93 else 3 if lam > 0.72 else 2 if lam > 0.42 else 1 if lam > 0.15 else 0
        rp = WHITE if n >= 9 and abs(dy + dx * 0.18) > band else color
        p.put(x, y, rp[i])
    if n == 0:
        return
    sx, sy = cx - 0.12 * r, cy - 0.12 * r
    p.disk(sx, sy, 0.36 * r, WHITE[3])
    if n == 8:
        # „8“ als 3 x 5 Pixel
        x0, y0 = int(sx) - 1, int(sy) - 2
        for gx, gy in ((0, 0), (1, 0), (2, 0), (0, 1), (2, 1), (1, 2), (0, 3), (2, 3), (0, 4), (1, 4), (2, 4)):
            p.put(x0 + gx, y0 + gy, INK)
    else:
        p.put(int(sx), int(sy), color[1])
    p.put(int(cx - 0.55 * r), int(cy - 0.6 * r), WHITE[4])
    p.put(int(cx - 0.55 * r) + 1, int(cy - 0.6 * r), WHITE[3])


def icon():
    """Dialog-Icon 32 x 32: schwarze 8 vorn, rote Halbe (11) dahinter, Queue von rechts unten mit blauer Kreide."""
    p = bc.Pix(32)
    # Queue liegt schräg hinter den Kugeln: Griff links unten (Ebenholz, roter Ring), Spitze rechts oben mit Kreide
    p.line(0.5, 31.0, 31.0, 6.0, MAPLE[1], 2.6)
    p.line(0.5, 31.0, 31.0, 6.0, MAPLE[3], 0.9)
    p.line(0.5, 31.0, 8.5, 24.4, EBONY[2], 3.0)
    p.line(8.0, 24.8, 10.0, 23.2, RING[2], 3.0)
    p.put(30, 6, rgb("4A78C8"))
    p.put(31, 5, rgb("2E54A0"))
    _sphere(p, 22.5, 21.5, 7.0, 11, band=0.62)
    _sphere(p, 11.5, 12.0, 9.8, 8)
    img = p.image(outline=INK)
    px = img.load()
    # Funkeln ohne Kontur (warm, Gegenfarbe zum Grün des Dialogs): groß links oben, klein rechts
    for (x, y), c in {(26, 1): "FCEFA0", (26, 2): "F8D44A", (25, 3): "F8D44A", (26, 3): "FFFFFF", (27, 3): "F8D44A", (24, 3): "E8B414",
                      (28, 3): "E8B414", (26, 4): "F8D44A", (26, 5): "FCEFA0", (3, 27): "F8D44A", (2, 28): "E8B414",
                      (3, 28): "FFFFFF", (4, 28): "E8B414", (3, 29): "F8D44A"}.items():
        px[x, y] = rgb(c)
    return img


def write(out):
    a = os.path.join(out, "assets/kuby")
    tex = os.path.join(a, "textures/block/casino")
    itex = os.path.join(a, "textures/item/casino")
    models = os.path.join(a, "models/item/casino")
    items = os.path.join(a, "items/casino")
    for d in (tex, itex, models, items):
        os.makedirs(d, exist_ok=True)

    def item(name, model):
        with open(os.path.join(models, name + ".json"), "w", encoding="utf-8") as fh:
            json.dump(model, fh)
        with open(os.path.join(items, name + ".json"), "w", encoding="utf-8") as fh:
            json.dump({"model": {"type": "minecraft:model", "model": "kuby:item/casino/" + name}}, fh)

    B = "kuby:block/casino/"
    n = 0
    for name, fn in MATERIALS.items():
        fn().save(os.path.join(tex, name + ".png"))
        # Taschenloch nur oben und unten: die Seiten der dünnen Scheibe zeigten den Rand als gestrichelte Linie
        sides = ("up", "down") if name.startswith("hd_pool_pocket") else ("north", "south", "east", "west", "up", "down")
        faces = {d: {"texture": "#all", "uv": [0, 0, 16, 16]} for d in sides}
        item("m_" + name, {"textures": {"all": B + name, "particle": B + name},
                           "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]})
        n += 1
    for k in range(16):
        ball(k).save(os.path.join(itex, "bb_%d.png" % k))
        item("bb_%d" % k, {"parent": "minecraft:item/generated", "textures": {"layer0": "kuby:item/casino/bb_%d" % k}})
        n += 1
    return n


def sheet(path):
    """Kontaktbogen: alle Kugeln 8-fach, Materialien 4-fach, dazu die Kugeln in Originalgröße auf Filz."""
    out = Image.new("RGBA", (16 * 8 * 8 + 20, 400), (30, 28, 36, 255))
    for k in range(16):
        out.alpha_composite(ball(k).resize((112, 112), Image.NEAREST), (10 + (k % 8) * 128, 10 + (k // 8) * 120))
    x = 10
    for _, fn in MATERIALS.items():
        out.alpha_composite(fn().resize((64, 64), Image.NEAREST), (x, 260))
        x += 74
    out.alpha_composite(icon().resize((128, 128), Image.NEAREST), (900, 260))
    feltbg = mat(felt, 11).resize((160, 64), Image.NEAREST)
    out.alpha_composite(feltbg, (420, 260))
    for k in range(16):
        out.alpha_composite(ball(k), (424 + (k % 8) * 19, 266 + (k // 8) * 22))
    out.save(path)


if __name__ == "__main__":
    args = sys.argv[1:]
    if args and args[0] == "--sheet":
        sheet(args[1])
    else:
        print(write(args[0] if args else os.path.join(os.path.dirname(HERE), "resourcepack/KubyUI")), "Billard-Modelle")
