"""Trail-Icons (32 x 32) im Stil der Kosmetik-Referenz vom 07.12.: ein Motiv mit 1-px-Kontur und Licht von oben
links, dahinter eine Spur aus kleiner werdenden Teilchen (Funken, Mini-Motive, Punkte) in einer leichten Kurve.

    python3 tools/build_trail_icons.py [ausgabe.png]   -> Kontaktbogen (1x, 2x, 6x auf dem Kachelton)

Für das Pack: icons() -> [("p_<partikel>", Bild 32 x 32)], ersetzt die Vanilla-Partikel-Icons aus build_hats.
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))


def hx(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# Rampen dunkel -> hell (5 Stufen), aus tools/icon_db/refpal und daran angelehnt
R = {
    "rot": ["#6E0A1C", "#B0101E", "#D8202A", "#F2473C", "#FF8A78"],
    "rosa": ["#8E1E4E", "#B92664", "#E0457E", "#F885B1", "#FFC4DA"],
    "orange": ["#8A2600", "#C34600", "#EE6A06", "#FBA21C", "#FFD45A"],
    "glut": ["#7A1208", "#C8300C", "#F2731A", "#FCC23A", "#FFF2A8"],
    "gold": ["#9A5A06", "#D88C08", "#F8C016", "#FBE65A", "#FFF8BE"],
    "blassgold": ["#A0700E", "#E0B024", "#F8DC58", "#FDF0A0", "#FFFDE6"],
    "seele": ["#0A2E78", "#0C5CC8", "#269BF8", "#75D2FA", "#D8F6FF"],
    "blau": ["#123E8C", "#1E6AD8", "#3C9CF8", "#82CCFA", "#D2F0FF"],
    "eis": ["#2E5C8E", "#5A92C8", "#9CCDF0", "#D2ECFC", "#F6FCFF"],
    "gruen": ["#14501C", "#1E8A2C", "#38C040", "#7AE860", "#D0FFB0"],
    "smaragd": ["#0A5A3A", "#0E8A54", "#1EC27A", "#5EEAA4", "#C6FFE2"],
    "tuerkis": ["#0E4A52", "#138A8A", "#2CC8BE", "#6EF2DA", "#D4FFF4"],
    "lila": ["#3A0A78", "#6414C4", "#9A3CF2", "#C47CFA", "#F0C8FF"],
    "violett": ["#2A0C52", "#4C1C8E", "#7434C4", "#A46CE6", "#DCC0FA"],
    "papier": ["#8A7A62", "#B8A888", "#DCCFB0", "#F2EAD2", "#FFFCF0"],
    "holz": ["#4A2A14", "#6E4220", "#94602E", "#B88446", "#D8AA6C"],
    "glas": ["#4A5A72", "#7A8EA8", "#B4C6DA", "#E0ECF6", "#FFFFFF"],
}
R = {k: [hx(c) for c in v] for k, v in R.items()}


def ink(ramp):
    """Kontur: fast schwarz, leicht in Richtung der Rampe getönt."""
    r, g, b, _ = ramp[0]
    return (int(r * 0.28) + 8, int(g * 0.28) + 6, int(b * 0.28) + 10, 255)


def epx(rows):
    """Pixel-Art 2x hochskalieren (EPX/Scale2x): Kanten bleiben glatt, keine Treppen aus 2er-Blöcken."""
    h, w = len(rows), max(len(r) for r in rows)
    g = [r.ljust(w, ".") for r in rows]

    def at(i, j):
        return g[j][i] if 0 <= i < w and 0 <= j < h else "."
    out = [[""] * (2 * w) for _ in range(2 * h)]
    for j in range(h):
        for i in range(w):
            p = at(i, j)
            a, b, c, d = at(i, j - 1), at(i + 1, j), at(i - 1, j), at(i, j + 1)
            e1 = a if (c == a and c != d and a != b) else p
            e2 = b if (a == b and a != c and b != d) else p
            e3 = c if (d == c and d != b and c != a) else p
            e4 = d if (b == d and b != a and d != c) else p
            # Glanz nur einmal je Ursprungspixel (oben links), sonst Fläche
            if p == "h":
                e2 = e2 if e2 != "h" else "x"
                e3 = e3 if e3 != "h" else "x"
                e4 = e4 if e4 != "h" else "x"
            out[2 * j][2 * i], out[2 * j][2 * i + 1] = e1, e2
            out[2 * j + 1][2 * i], out[2 * j + 1][2 * i + 1] = e3, e4
    return ["".join(r) for r in out]


class Icon:
    def __init__(self, size=32):
        self.n = size
        self.px = {}        # (x, y) -> Farbe
        self.solid = set()  # Pixel, die eine Kontur bekommen
        self.ink = {}       # Pixel -> Konturfarbe

    # ---- Motiv aus ASCII-Maske ----
    def motif(self, rows, x0, y0, ramp, extra=None, shade="edge", core=None, outline=True):
        """rows: '.' leer, 'x' Fläche, 'h' Glanz, 'd' Innenlinie, andere Buchstaben -> extra[ch] = (Rampe, Stufe).
        shade: 'edge' (Licht oben links, Schatten unten rechts), 'radial' (core = (x, y) hellster Punkt)."""
        ramp = R[ramp] if isinstance(ramp, str) else ramp
        cells = {}
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch != ".":
                    cells[(i, j)] = ch
        h = len(rows)
        w = max(len(r) for r in rows)
        for (i, j), ch in cells.items():
            if extra and ch in extra:
                rp, k = extra[ch]
                col = (R[rp] if isinstance(rp, str) else rp)[k]
            elif ch == "h":
                col = ramp[4]
            elif ch == "d":
                col = ramp[0]
            elif shade == "radial":
                cx, cy = core
                d = ((i - cx) ** 2 + ((j - cy) * 0.9) ** 2) ** 0.5 / max(w, h)
                k = 4 if d < 0.12 else 3 if d < 0.26 else 2 if d < 0.4 else 1
                up, left = (i, j - 1) not in cells, (i - 1, j) not in cells
                down, right = (i, j + 1) not in cells, (i + 1, j) not in cells
                if (down or right) and k > 1:
                    k -= 1
                if (up and left) and k < 4:
                    k += 0
                col = ramp[k]
            else:
                up, left = (i, j - 1) not in cells, (i - 1, j) not in cells
                down, right = (i, j + 1) not in cells, (i + 1, j) not in cells
                # Grundton: unten rechts dunkler (Körper), oben links heller
                diag = (i / max(1, w - 1) + j / max(1, h - 1)) / 2
                k = 3 if diag < 0.28 else 2 if diag < 0.68 else 1
                if up or left:
                    k = min(4, k + 1)
                if (down or right) and not (up or left):
                    k = max(0, k - 1)
                col = ramp[k]
            p = (x0 + i, y0 + j)
            self.px[p] = col
            if outline:
                self.solid.add(p)
                self.ink[p] = ink(ramp)
        return self

    def streak(self, pts, ramp, width=2, gaps=True, dotted=False):
        """Geschwungener Schweif vom Motiv weg: Bezier durch pts, hell am Anfang, dunkler und lückig zum Ende."""
        rp = R[ramp] if isinstance(ramp, str) else ramp
        (x0, y0), (x1, y1), (x2, y2) = pts
        n = 40
        seen = set()
        for k in range(n + 1):
            t = k / n
            x = (1 - t) ** 2 * x0 + 2 * (1 - t) * t * x1 + t * t * x2
            y = (1 - t) ** 2 * y0 + 2 * (1 - t) * t * y1 + t * t * y2
            q = (round(x), round(y))
            if q in seen or q in self.solid:
                continue
            seen.add(q)
            if dotted:
                if t < 0.12 or len(seen) % 2:
                    continue
                self.px.setdefault(q, rp[3] if t < 0.5 else rp[2])
                continue
            if gaps and t > 0.55 and len(seen) % 3 == 0:
                continue
            col = rp[3] if t < 0.3 else rp[2] if t < 0.65 else rp[1]
            self.px.setdefault(q, col)
            if width > 1 and t < 0.5:
                q2 = (q[0], q[1] + 1)
                if q2 not in self.solid:
                    self.px.setdefault(q2, rp[1] if t > 0.2 else rp[2])
        return self

    # ---- Spur-Teilchen (ohne Kontur, leuchten) ----
    def dot(self, x, y, col):
        self.px[(x, y)] = col
        return self

    def pair(self, x, y, ramp):
        rp = R[ramp]
        self.px[(x, y)] = rp[4]
        self.px[(x + 1, y)] = rp[2]
        self.px[(x, y + 1)] = rp[2]
        self.px[(x + 1, y + 1)] = rp[1]
        return self

    def plus(self, x, y, ramp):
        rp = R[ramp]
        for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)):
            self.px[(x + dx, y + dy)] = rp[3]
        self.px[(x, y)] = rp[4]
        return self

    def star(self, x, y, ramp):
        """Funkeln 5 x 5 (vier Spitzen)."""
        rp = R[ramp]
        for d in (1, 2):
            for dx, dy in ((0, -d), (-d, 0), (d, 0), (0, d)):
                self.px[(x + dx, y + dy)] = rp[3] if d == 1 else rp[2]
        self.px[(x, y)] = rp[4]
        return self

    def render(self):
        img = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))
        # Kontur um alle Motiv-Pixel (4er-Nachbarschaft), nicht über andere Pixel
        for (x, y) in list(self.solid):
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + dx, y + dy)
                if q not in self.px and 0 <= q[0] < self.n and 0 <= q[1] < self.n:
                    img.putpixel(q, self.ink[(x, y)])
        for (x, y), c in self.px.items():
            if 0 <= x < self.n and 0 <= y < self.n:
                img.putpixel((x, y), c)
        return img


# ------------------------------------------------------------------ Motive

HEART = [
    ".xx...xx.",
    "xhxx.xxxx",
    "xhxxxxxxx",
    "xxxxxxxxx",
    ".xxxxxxx.",
    "..xxxxx..",
    "...xxx...",
    "....x....",
]
HEART_S = ["xx.xx", "xxxxx", ".xxx.", "..x.."]

FLAME = [
    "......x....",
    ".....xx..x.",
    "....xxx.xx.",
    "....xxxxxx.",
    "...xxxxxxx.",
    "..xxxxxxxx.",
    ".xxxxxxxxxx",
    ".xxxxxxxxxx",
    "xxxxxxxxxxx",
    "xxxxxxxxxxx",
    "xxxxxxxxxxx",
    ".xxxxxxxxx.",
    "..xxxxxxx..",
    "...xxxxx...",
]
WISP = [".xx.", "xxxx", "xdxd", "xxxx", "xxx.", ".x..", ]

STAR = [
    "....x....",
    "....x....",
    "...xhx...",
    "...xxx...",
    "xxxxhxxxx",
    "...xxx...",
    "...xxx...",
    "....x....",
    "....x....",
]
STAR_BIG = [
    ".....x.....",
    ".....x.....",
    "....xhx....",
    "....xxx....",
    "...xxxxx...",
    "xxxxxhxxxxx",
    "...xxxxx...",
    "....xxx....",
    "....xxx....",
    ".....x.....",
    ".....x.....",
]

FLOWER = [
    "......xxx......",
    ".....xhxxx.....",
    ".....xxxxx.....",
    ".xxx..xxx..xxx.",
    "xhxxx..x..xxxxx",
    "xxxxxx.c.xxxxxx",
    ".xxxxxcccxxxxx.",
    "...xxcCccxx....",
    "....xxcccx.....",
    "...xxxx.xxxx...",
    "..xxxxx.xxxxx..",
    "..xhxxx.xxxxx..",
    "...xxx...xxx...",
]
PETAL = ["xx", ".x"]
PETAL2 = [".x", "xx"]

NOTES = [
    "...xxxxxxx",
    "...xhhhhxx",
    "...x.....x",
    "...x.....x",
    "...x.....x",
    ".xxx...xxx",
    "xhxx..xhxx",
    "xxxx..xxxx",
    ".xx....xx.",
]
NOTE_S = ["..xx", "..x.", "..x.", "xxx.", "xx.."]

FLAKE = [
    ".....x.....",
    "..x..x..x..",
    "...x.x.x...",
    "....xhx....",
    ".x..xxx..x.",
    "xxxxxhxxxxx",
    ".x..xxx..x.",
    "....xxx....",
    "...x.x.x...",
    "..x..x..x..",
    ".....x.....",
]
FLAKE_S = [".x.", "xxx", ".x."]

GEM = [
    "..xxxxx..",
    ".xhxxxxx.",
    "xhxxxxxxx",
    "xxxxxxxxx",
    "dxxxxxxxd",
    ".xxxxxxx.",
    "..xxxxx..",
    "...xxx...",
    "....x....",
]

TOTEM = [
    "..xxxxx..",
    ".xhxxxxx.",
    ".xeexeex.",
    ".xxxxxxx.",
    ".xxmmmxx.",
    "..xxxxx..",
    "gxxxxxxxg",
    "ggxxhxxgg",
    ".gxxxxxg.",
    "..xxxxx..",
    "..xx.xx..",
]

DROP = [
    "...x...",
    "...x...",
    "..xxx..",
    "..xhx..",
    ".xhxxx.",
    "xhxxxxx",
    "xxxxxxx",
    "xxxxxxx",
    ".xxxxx.",
    "..xxx..",
]
DROP_S = [".x.", "xxx", "xxx", ".x."]

BOLT = [
    ".....xxxx",
    "....xhxx.",
    "...xhxx..",
    "..xhxx...",
    ".xhxxxxxx",
    "xxxxxxxx.",
    "....xxx..",
    "...xxx...",
    "..xxx....",
    "..xx.....",
    ".xx......",
    ".x.......",
]

ORB = [
    "..xxx..",
    ".xhhxx.",
    "xhhxxxx",
    "xhxxxxx",
    "xxxxxxx",
    ".xxxxx.",
    "..xxx..",
]

FLASK = [
    "...cc...",
    "...cc...",
    "...gg...",
    "...gg...",
    "..gxxg..",
    ".gxxxxg.",
    "ghxxxxxg",
    "ghxxxxxg",
    "gxxxxxxg",
    ".gxxxxg.",
    "..gggg..",
]

BOOK = [
    ".xxxxx......xxxxx.",
    "xhxxxxxx..xxxxxxxx",
    "xlllllxxxxxxlllllx",
    "xxxxxxxxxxxxxxxxxx",
    "xllllxxxxxxxxllllx",
    "xxxxxxxxxxxxxxxxxx",
    "cxxxxxxxxxxxxxxxxc",
    "ccccccccxxcccccccc",
    "CCCCCCCCCCCCCCCCCC",
]
RUNE_A = ["x.x", "xxx", "..x"]
RUNE_B = ["xx.", ".x.", ".xx"]
RUNE_C = ["x..", "xxx", "x.x"]

BURST = [
    "x...x...x",
    ".x..x..x.",
    "..x.x.x..",
    "...xhx...",
    "xxxhhhxxx",
    "...xhx...",
    "..x.x.x..",
    ".x..x..x.",
    "x...x...x",
]


FLAME_S = [
    "....x...",
    "...xx.x.",
    "...xxxx.",
    "..xxxxx.",
    ".xxxxxxx",
    "xxxxxxxx",
    "xxxxxxxx",
    "xxxxxxxx",
    ".xxxxxx.",
    "..xxxx..",
]


def bits(i, ramp, plus=(), pair=(), dots=(), stars=(), dot_ramp=None):
    for x, y in plus:
        i.plus(x, y, ramp)
    for x, y in pair:
        i.pair(x, y, ramp)
    for x, y in stars:
        i.star(x, y, ramp)
    for x, y in dots:
        i.dot(x, y, R[dot_ramp or ramp][3])
    return i


def ic_flame():
    i = Icon()
    i.motif(epx(FLAME_S), 1, 11, "glut", shade="radial", core=(7, 14))
    i.streak([(15, 12), (19, 6), (27, 3)], "orange")
    return bits(i, "orange", plus=((22, 10), (26, 7)), pair=(( 19, 15),), dots=((29, 2), (24, 14), (17, 4), (28, 11)),
                dot_ramp="glut")


def ic_soul():
    i = Icon()
    i.motif(epx(FLAME_S), 1, 12, "seele", shade="radial", core=(7, 14))
    i.motif(WISP, 24, 2, "eis")
    i.streak([(15, 13), (18, 8), (23, 7)], "blau")
    return bits(i, "blau", plus=((21, 13),), pair=((26, 12),), dots=((17, 4), (28, 16), (20, 2), (24, 17)), dot_ramp="seele")


def ic_heart():
    i = Icon()
    i.motif(epx(HEART), 1, 12, "rot")
    i.motif(HEART_S, 20, 4, "rosa")
    i.motif(HEART_S, 24, 13, "rosa")
    i.streak([(18, 12), (22, 9), (29, 2)], "rosa", dotted=True)
    return bits(i, "rosa", plus=((27, 21),), pair=((19, 1),), dots=((29, 9), (22, 18), (15, 6), (29, 26)))


def ic_note():
    i = Icon()
    i.motif(epx(NOTES), 0, 13, "gruen")
    i.motif(NOTE_S, 23, 1, "rosa")
    i.streak([(20, 12), (24, 10), (29, 3)], "tuerkis", dotted=True)
    bits(i, "blau", plus=((26, 12), (16, 5)), dots=((29, 8), (21, 3), (27, 17)))
    return bits(i, "lila", dots=((13, 9), (29, 21)))


def ic_happy():
    i = Icon()
    i.motif(epx(GEM), 1, 12, "smaragd")
    i.streak([(18, 12), (22, 7), (29, 3)], "gruen", dotted=True)
    return bits(i, "gruen", stars=((24, 14),), plus=((27, 7),), pair=((20, 3),), dots=((29, 12), (15, 6), (28, 20)))


def ic_snow():
    i = Icon()
    i.motif(epx(FLAKE), 1, 1, "eis")
    i.motif(FLAKE_S, 24, 22, "eis")
    i.streak([(19, 19), (23, 22), (29, 29)], "blau", dotted=True)
    return bits(i, "eis", plus=((27, 15),), pair=((17, 26),), dots=((22, 27), (29, 21), (12, 28), (25, 11)))


def ic_endrod():
    i = Icon()
    i.motif(epx(STAR), 1, 1, "blassgold")
    i.streak([(14, 19), (17, 26), (29, 28)], "gold")
    return bits(i, "blassgold", stars=((25, 20),), plus=((21, 14),), pair=((8, 25),), dots=((29, 24), (27, 14), (12, 29), (5, 21)),
                dot_ramp="gold")


def ic_cherry():
    i = Icon()
    i.motif(epx(FLOWER), 0, -1, "rosa", extra={"c": ("gold", 3), "C": ("gold", 4)})
    i.motif(PETAL, 22, 17, "rosa")
    i.motif(PETAL2, 26, 23, "rosa")
    i.motif(PETAL, 16, 26, "rosa")
    i.streak([(16, 16), (21, 22), (29, 29)], "rosa", dotted=True)
    return bits(i, "rosa", pair=((25, 12),), dots=((29, 18), (21, 28), (13, 23), (27, 29)))


def ic_totem():
    i = Icon()
    i.motif(epx(TOTEM), 1, 9, "gold", extra={"e": ("gruen", 0), "m": ("gold", 0), "g": ("gruen", 2)})
    i.streak([(19, 9), (23, 5), (29, 3)], "gold", dotted=True)
    bits(i, "blassgold", stars=((25, 12),), dots=((29, 9), (20, 2)))
    return bits(i, "gruen", plus=((27, 19),), dots=((21, 16), (16, 4)))


def ic_honey():
    i = Icon()
    i.motif(epx(DROP), 2, 10, "gold")
    i.motif(DROP_S, 21, 6, "gold")
    i.motif(DROP_S, 26, 0, "orange")
    i.streak([(17, 12), (19, 9), (22, 4)], "gold", width=1)
    return bits(i, "gold", pair=((24, 15),), dots=((29, 8), (19, 2), (28, 17), (16, 17)))


def ic_wax():
    i = Icon()
    i.motif(epx(BURST), 0, 12, "orange", outline=False)
    i.streak([(16, 13), (20, 7), (28, 4)], "gold")
    return bits(i, "gold", stars=((24, 12), (27, 3)), plus=((19, 2),), dots=((29, 9), (21, 16), (15, 6), (29, 16)))


def ic_spark():
    i = Icon()
    i.motif(epx(BOLT), 0, 7, "blau")
    i.streak([(18, 10), (22, 5), (29, 2)], "eis", width=1)
    return bits(i, "eis", stars=((25, 11),), plus=((27, 19),), pair=((20, 2),), dots=((29, 7), (21, 16), (16, 4), (29, 25)))


def ic_glow():
    i = Icon()
    i.motif(epx(ORB), 2, 15, "tuerkis")
    i.motif([".x.", "xxx", ".x."], 19, 9, "tuerkis")
    i.motif(["xx", "xx"], 25, 4, "tuerkis")
    i.streak([(15, 15), (18, 13), (20, 11)], "tuerkis", dotted=True)
    return bits(i, "tuerkis", stars=((25, 16),), dots=((29, 1), (21, 4), (16, 8), (29, 11), (20, 21), (29, 22)))


def ic_witch():
    i = Icon()
    i.motif(epx(FLASK), 1, 9, "lila", extra={"c": ("holz", 2), "g": ("glas", 3)})
    i.streak([(12, 8), (17, 3), (24, 4)], "lila")
    return bits(i, "lila", stars=((25, 13),), plus=((28, 5),), pair=((21, 9),), dots=((29, 20), (20, 18), (29, 1), (14, 2)))


def ic_enchant():
    i = Icon()
    i.motif(BOOK, 1, 20, "papier", extra={"l": ("papier", 1), "c": ("violett", 2), "C": ("violett", 1)})
    i.motif(RUNE_A, 8, 13, "lila")
    i.motif(RUNE_C, 14, 10, "violett")
    i.motif(RUNE_B, 19, 6, "lila")
    i.motif(RUNE_C, 25, 1, "violett")
    i.streak([(14, 15), (19, 12), (28, 9)], "lila", width=1)
    return bits(i, "violett", plus=((27, 15),), dots=((23, 10), (29, 6), (17, 2), (24, 20)), dot_ramp="lila")


# Partikel -> (Zeichner, Name für den Bogen)
ICONS = [
    ("flame", ic_flame, "Flammenspur"),
    ("soul_fire_flame", ic_soul, "Seelenfeuer"),
    ("heart", ic_heart, "Herzregen"),
    ("note", ic_note, "Musiknoten"),
    ("happy_villager", ic_happy, "Smaragdfunken"),
    ("snowflake", ic_snow, "Schneefall"),
    ("end_rod", ic_endrod, "Sternenstaub"),
    ("cherry_leaves", ic_cherry, "Kirschblüten"),
    ("totem_of_undying", ic_totem, "Totem-Glanz"),
    ("falling_honey", ic_honey, "Goldtropfen"),
    ("wax_on", ic_wax, "Goldfunken"),
    ("electric_spark", ic_spark, "Glücksfunken"),
    ("glow", ic_glow, "Leuchtstaub"),
    ("witch", ic_witch, "Hexenstaub"),
    ("enchant", ic_enchant, "Zauberschrift"),
]


# Icons aus der Referenz (Kosmetik-Bilder vom 07.12., ausgeschnitten nach tools/assets/trails/ref_<name>.png).
# Wunsch des Besitzers: wo es ein Referenz-Icon gibt, wird es 1:1 übernommen, sonst gilt das gezeichnete.
REF = {
    "flame": "glutspur",
    "soul_fire_flame": "seelenpfad",
    "heart": "herzspur",
    "note": "notenspur",
    "end_rod": "sternenstaub",
    "cherry_leaves": "bluetenpfad",
    "totem_of_undying": "veteranen",
}
# noch ohne eigenen Trail: regenbogen, nexus, endlaeufer
ASSETS = os.path.join(HERE, "assets", "trails")
PIDS = [pid for pid, _fn, _l in ICONS]


def icon_of(pid, fn):
    if pid in REF:
        path = os.path.join(ASSETS, "ref_" + REF[pid] + ".png")
        if os.path.exists(path):
            return Image.open(path).convert("RGBA")
    return fn().render()


def icons():
    return [("p_" + pid, icon_of(pid, fn)) for pid, fn, _ in ICONS]


def sheet(path):
    from PIL import ImageDraw
    cell = 32 * 6 + 24
    cols = 5
    rows = (len(ICONS) + cols - 1) // cols
    img = Image.new("RGBA", (cols * cell, rows * (cell + 24)), (24, 22, 30, 255))
    d = ImageDraw.Draw(img)
    for n, (pid, fn, label) in enumerate(ICONS):
        ic = icon_of(pid, fn)
        x, y = (n % cols) * cell, (n // cols) * (cell + 24)
        tile = Image.new("RGBA", (32 * 6 + 8, 32 * 6 + 8), (40, 36, 52, 255))
        img.alpha_composite(tile, (x + 8, y + 8))
        img.alpha_composite(ic.resize((192, 192), Image.NEAREST), (x + 12, y + 12))
        img.alpha_composite(ic, (x + 8, y + cell - 8))
        img.alpha_composite(ic.resize((64, 64), Image.NEAREST), (x + 48, y + cell - 40))
        d.text((x + 120, y + cell + 2), label, fill=(230, 220, 240, 255))
    img.save(path)


if __name__ == "__main__":
    sheet(sys.argv[1] if len(sys.argv) > 1 else "trail_icons.png")
