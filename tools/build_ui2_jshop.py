#!/usr/bin/env python3
"""Juwelenshop (SMP, Survival, Skyblock) nach dem Archiv „Kuby-Juwelenshop-Upgrade“ von ChatGPT Astra, 24.12.2026.

Quelle: tools/assets/ui2/jshop/ (Bilder aus dem Archiv, unverändert). Ergebnis im Pack: Schriften kuby:k/j*, Bilder unter
textures/k/jshop/, Bewegungen unter textures/block/fx/shop/, dazu ui/JewelArt.java. Maße in GUI-Pixeln (360 × 288), drei
Bildpunkte je GUI-Pixel wie im ganzen UI 2.0. Die Zeichenfunktionen (kasten, bild, wand ...) rechnen wie canvas.js im Archiv.

Zwei Sorten Bilder:
- **Platten**: je Seite ein fertiges Bild (Rahmen, Kästen, Kulissen, feste Bilder), in Kacheln zu 40 × 36 zerlegt. Gleiche
  Kacheln gibt es nur einmal. Eine Platte steht zehn Textzeilen über ihrer Stelle (Verschiebung 90 px, oben weniger), damit
  alles andere darüber liegt; jede Kachel liegt so in genau einer Schrift (k/j0, j36, j72, j90).
- **Auflagen**: Tasten, Auswahl, Schilder. Höchstens 85 px hoch je Reihe. Jede steht nur in den Schriften (k/j0 bis j8, Höhe
  mod 9), in denen der Shop sie zeichnet: die Höhen stehen hier dabei. Fehlt eine, meldet es der SELFTEST.
Texte schreibt immer der Server (Schriften der UI 2.0, dazu hier zwei Fassungen ohne Farbverlauf für farbige Namen).

    python3 tools/build_ui2_jshop.py resourcepack/KubyUI
"""
import json
import math
import os
import shutil
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_ui2_kulisse  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "tools", "assets", "ui2", "jshop")
FONT = os.path.join(ROOT, "tools", "assets", "ui2", "menu", "font")
JAVA = os.path.join(ROOT, "KubyCore-v2.0.14", "KubyPlugins", "src", "main", "java", "de", "kuby", "kubyplugins", "ui",
                    "JewelArt.java")
D, W, H = 3, 360, 288
TW, TH, PLATE = 40, 36, 90
GRID = ("starter", "profi", "royal")  # diese Truhen ohne Glättung
KEYS = {"legendaer": "keyleg", "episch": "keyepi", "kampf": "keywar", "kosmetik": "keycos", "selten": "keyrar",
        "keyall": "key_keyall", "insel": "art_key_farm", "paket": "art_kiste_holz"}
# Reihenfolge der Schlüssel je Modus wie in der config.yml (jewelshop-smp.crates usw.)
RACK = {"smp": ["legendaer", "episch", "kampf", "kosmetik", "selten"], "surv": ["episch", "episch", "selten", "legendaer", "keyall"],
        "sky": ["legendaer", "insel", "paket"]}
RANKS = {"smp": [("vip", "#ffdd69"), ("ultimate", "#6aefff"), ("warrior", "#ff727c"), ("legend", "#ffad38")],
         "surv": [("art_rank_platin", "#f5f4ff"), ("art_rank_diamant", "#6aefff"), ("art_rank_smaragd", "#70f6a0"),
                  ("art_rank_netherit", "#e09aff")]}
RANK_Y = [58, 106, 155, 203]
TOKENS = [(25, "#90ceff"), (75, "#e09aff"), (250, "#ffdd69")]

_src = {}


def src(name):
    if name not in _src:
        _src[name] = Image.open(os.path.join(SRC, "teile", name + ".png")).convert("RGBA")
    return _src[name]


def rgba(c, a=1.0):
    c = c.lstrip("#")
    v = tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
    return v + (round(255 * a if len(c) < 8 else int(c[6:8], 16) * a),)


def fit(name, w, h):
    """Bild auf w × h GUI-Pixel eingepasst (center-contain), in Bildpunkten."""
    img = src(name)
    r = min(w / img.width, h / img.height)
    size = (max(1, round(img.width * r * D)), max(1, round(img.height * r * D)))
    if name == "ticket" and size[0] == 153:
        img = img.resize((201, 145), Image.LANCZOS)
    img = img.resize(size, Image.NEAREST if name.split("_")[0] in GRID or img.width <= 24 else Image.LANCZOS)
    return img.rotate(5, Image.BICUBIC, expand=True) if name == "passplus" else img


def gradient(w, h, stops, across=False):
    """Verlauf aus (Stelle, RGBA) von oben nach unten (across: links nach rechts)."""
    n = w if across else h
    line = Image.new("RGBA", (n, 1))
    for i in range(n):
        t = (i + .5) / n
        lo = max([s for s in stops if s[0] <= t], key=lambda s: s[0], default=stops[0])
        hi = min([s for s in stops if s[0] >= t], key=lambda s: s[0], default=stops[-1])
        k = 0 if hi[0] == lo[0] else (t - lo[0]) / (hi[0] - lo[0])
        line.putpixel((i, 0), tuple(round(lo[1][j] + (hi[1][j] - lo[1][j]) * k) for j in range(4)))
    return line.resize((w, h), Image.NEAREST) if across else line.rotate(-90, expand=True).resize((w, h), Image.NEAREST)


class Blatt:
    """Ein Bild in Bildpunkten; alle Maße kommen in GUI-Pixeln."""

    def __init__(self, base=None, w=W, h=H):
        self.im = base.im.copy() if base else Image.new("RGBA", (w * D, h * D), (0, 0, 0, 0))
        self.kulissen = []   # Lage jeder wand() und alles, was danach davor kommt (build_ui2_kulisse.py)

    def mask(self, points, width=0):
        """Maske eines Vielecks (width: nur die Linie), vierfach überabgetastet."""
        xs, ys = [p[0] * D for p in points], [p[1] * D for p in points]
        pad = math.ceil(width) + 2
        x0, y0 = math.floor(min(xs)) - pad, math.floor(min(ys)) - pad
        w, h = math.ceil(max(xs)) + pad - x0, math.ceil(max(ys)) + pad - y0
        m = Image.new("L", (4 * w, 4 * h), 0)
        d = ImageDraw.Draw(m)
        pts = [(4 * (x - x0), 4 * (y - y0)) for x, y in zip(xs, ys)]
        if width:
            d.line(pts + pts[:2], fill=255, width=round(4 * width), joint="curve")
        else:
            d.polygon(pts, fill=255)
        return m.resize((w, h), Image.BOX), x0, y0

    def put(self, layer, x, y, glow=None):
        """glow: (Farbe mit Deckung, Weichheit, Versatz nach unten) wie shadowColor im Browser."""
        if glow:
            color, blur, dy = glow
            c = rgba(color)
            pad = 2 * blur
            a = Image.new("L", (layer.width + 2 * pad, layer.height + 2 * pad), 0)
            a.paste(layer.getchannel("A"), (pad, pad))
            a = a.filter(ImageFilter.GaussianBlur(blur / 2)).point(lambda v: round(v * c[3] / 255))
            shadow = Image.new("RGBA", a.size, c[:3] + (0,))
            shadow.putalpha(a)
            self._over(shadow, x - pad, y - pad + dy)
        self._over(layer, x, y)

    def _over(self, layer, x, y):
        for k in self.kulissen:
            kx, ky, kw, kh = k["box"]
            box = (max(0, kx - x), max(0, ky - y), min(layer.width, kx + kw - x), min(layer.height, ky + kh - y))
            if box[0] < box[2] and box[1] < box[3]:
                k["vorn"].alpha_composite(layer.crop(box), (x + box[0] - kx, y + box[1] - ky))
        cx, cy = max(0, -x), max(0, -y)
        if cx < layer.width and cy < layer.height and x < self.im.width and y < self.im.height:
            layer = layer.crop((cx, cy, min(layer.width, self.im.width - x), min(layer.height, self.im.height - y)))
            self.im.alpha_composite(layer, (x + cx, y + cy))

    def fill(self, points, paint, width=0, glow=None):
        """paint: Farbe oder Funktion (w, h, y0) -> Bild."""
        m, x0, y0 = self.mask(points, width)
        layer = paint(m.width, m.height, y0) if callable(paint) else Image.new("RGBA", m.size, paint)
        layer.putalpha(ImageChops.multiply(layer.getchannel("A"), m))
        self.put(layer, x0, y0, glow)

    def bild(self, name, x, y, w, h, glow=None):
        img = fit(name, w, h)
        self.put(img, round(x * D - img.width / 2), round(y * D - img.height / 2), glow)

    def kasten(self, x, y, w, h, skin="tile"):
        img = src("skin_" + skin)
        b, sw, sh = 24, img.width, img.height
        x0, y0, x1, y1 = round(3 * x - 9), round(3 * y - 9), round(3 * (x + w) + 9), round(3 * (y + h) + 9)
        sx, sy = [0, b, sw - b, sw], [0, b, sh - b, sh]
        dx, dy = [x0, x0 + b, x1 - b, x1], [y0, y0 + b, y1 - b, y1]
        for i in range(3):
            for j in range(3):
                part = img.crop((sx[i], sy[j], sx[i + 1], sy[j + 1]))
                size = (dx[i + 1] - dx[i], dy[j + 1] - dy[j])
                if size[0] > 0 and size[1] > 0:
                    self.put(part if part.size == size else part.resize(size, Image.BILINEAR), dx[i], dy[j])

    def regel(self, x, y, w):
        for color, dy in (("#748db68c", 0), ("#040d1d", 2)):
            self.put(Image.new("RGBA", (round(D * w), 2), rgba(color)), round(D * x), round(D * y) + dy)

    def linie(self, x1, y1, x2, y2, color="#7e99bd", a=1.0):
        w, h = max(2, round(D * abs(x2 - x1))), max(2, round(D * abs(y2 - y1)))
        x, y = round(D * min(x1, x2)), round(D * min(y1, y2))
        self.put(Image.new("RGBA", (w, h), rgba(color, a)), x - (h > 2 >= w), y - (w > 2 >= h))

    def ton(self, x, y, w, h, color, op=.23):
        stops = [(0, rgba(color, op)), (.95, rgba(color, 0)), (1, rgba(color, 0))]
        self.fill(schnitt(x, y, w, h), lambda a, b, _: gradient(a, b, stops, True))

    def wand(self, name, x, y, w, h, dim=.08, anchor=.5):
        img = src(name)
        s = max(w / img.width, h / img.height)
        big = img.resize((round(img.width * s * D), round(img.height * s * D)), Image.LANCZOS)
        bw, bh = round(w * D), round(h * D)
        ox, oy = round((big.width - bw) / 2), round((big.height - bh) * anchor)
        part = big.crop((ox, oy, ox + bw, oy + bh))
        part.alpha_composite(Image.new("RGBA", part.size, rgba("#06102b", dim)))
        x0, y0 = round(x * D), round(y * D)

        def paint(a, b, _):
            layer = Image.new("RGBA", (a, b), (0, 0, 0, 0))
            layer.paste(part, (2, 2))
            return layer
        ecken = schnitt(x0 / D, y0 / D, bw / D, bh / D)
        self.fill(ecken, paint)
        m, mx, my = self.mask(ecken)
        self.kulissen.append(dict(name=name, box=(x0, y0, bw, bh), dim=dim, anker=anchor, vorn=Image.new("RGBA", (bw, bh), (0, 0, 0, 0)),
                                  maske=m.crop((x0 - mx, y0 - my, x0 - mx + bw, y0 - my + bh))))

    def kante(self, x, y, w, h, colors, cut=3, glow=None):
        stops = colors if isinstance(colors[0], tuple) else [(i / (len(colors) - 1), c) for i, c in enumerate(colors)]
        stops = [(t, rgba(c)) for t, c in stops]
        self.fill(schnitt(x, y, w, h, cut), lambda a, b, _: gradient(a, b, stops), 3, glow)

    def stueck(self, x, y, w, h):
        return self.im.crop((x * D, y * D, (x + w) * D, (y + h) * D))


def schnitt(x, y, w, h, c=3):
    return [(x + a, y + b) for a, b in ((0, c), (c, 0), (w - c, 0), (w, c), (w, h - c), (w - c, h), (c, h), (0, h - c))]


# ---------------------------------------------------------------- Platten

def kopf(icon):
    b = Blatt()
    b.bild("rahmen_ohne_linie", 180, 144, 360, 288)
    b.bild(icon, 32, 26, 38, 38)
    b.linie(55, 12, 55, 40, "#b1c8ea", .82)
    b.kasten(235, 15, 81, 23, "dark")
    b.bild("schliessen", 336, 26, 24, 24)
    b.bild("ui_schliessen", 336, 26, 11, 11)
    return b


def eintrag(b, x, y, w, h, icon, size):
    b.kasten(x, y, w, h)
    b.bild(icon, x + w / 2, y + (h - 28) / 2 + 2, min(w - 6, size * 1.24), size)


def taste(b, x, y, w, h, skin, icon=None):
    b.kasten(x, y, w, h, skin)
    if icon:
        s = min(h - 4, w * .24)
        b.bild(icon, x + s / 2 + 5, y + h / 2, s, s)


def home(mode):
    b = kopf("logo")
    if mode == "sky":
        b.kasten(10, 58, 340, 96)
        b.wand("castle", 12, 60, 336, 92, .03, .38)
        b.bild("crown", 180, 95, 80, 61)
        # Karten niedriger als im Entwurf: unten steht wie in den anderen Modi eine Taste (Generatoren für Juwelen)
        eintrag(b, 10, 160, 168, 83, "twin", 48)
        eintrag(b, 182, 160, 168, 83, "logo", 48)
        taste(b, 10, 249, 340, 28, "dark")
        return b
    b.kasten(10, 58, 340, 111)
    b.wand("treasury", 12, 60, 336, 107, 0, 0)
    for d in (-1, 1):
        b.linie(180 + d * 56, 68.5, 180 + d * 76, 68.5, "#ffb43d", .8)
    if mode == "smp":
        eintrag(b, 10, 173, 110, 70, "crown", 37)
        eintrag(b, 125, 173, 110, 70, "twin", 37)
        eintrag(b, 240, 173, 110, 70, "ticket", 41)
    else:
        for i, k in enumerate(("crown", "twin", "art_fp_icon", "art_ov_furniture", "art_ov_pets", "art_tok_25")):
            x, y = 10 + i % 3 * 115, 173 + i // 3 * 37
            b.kasten(x, y, 110, 33)
            b.bild(k, x + 21, y + 16.5, 32, 28)
    taste(b, 10, 249, 168, 28, "dark", "gift")
    taste(b, 182, 249, 168, 28, "green", "Juwelen")
    return b


def pakete():
    b = kopf("stack")
    for i, (k, tone) in enumerate((("starter", "#ff990043"), ("profi", "#328aff56"), ("royal", "#ff731341"))):
        x = 10 + 115 * i
        b.kasten(x, 58, 110, 190)
        b.bild(k, x + 55, 95, 260 / 3, 202 / 3, (tone, 15, 3))
        b.regel(x + 8, 149, 94)
        b.regel(x + 8, 203, 94)
    b.regel(12, 253, 336)
    return b


def raenge(mode):
    b = kopf("crown")
    for i, (k, c) in enumerate(RANKS[mode]):
        y = RANK_Y[i]
        b.kasten(10, y, 340, 45)
        if k == "ultimate":
            b.wand("frost", 12, y + 2, 336, 41, 0, .5)
            b.kante(11.5, y + 1.5, 337, 42, ["#f5feff", "#7eeeff", "#1378dd", "#7febff"])
        else:
            b.ton(12, y + 2, 83, 41, c, .19)
        b.bild(k, 48, y + 22.5, 53, 42)
        b.linie(84, y + 6, 84, y + 39, c, .83)
    b.regel(12, 253, 336)
    return b


def sakura(b, x, w, selected):
    b.ton(x + 1.5, 59.5, w - 3, 54, "#ac3774", .29 if selected else .18)
    b.kante(x + 1.5, 59.5, w - 3, 54, ["#ffe6f4", "#ff83b7", "#d24e90", "#ffc8e7"] if selected
            else ["#ffc7e9", "#d977a7", "#7b466f", "#de86a4"])
    b.bild("sakura_oben", x + 12.6, 71.5, 24, 25.6)
    b.bild("sakura_unten", x + w - 11.35, 89.9, 21.5, 17.5)


def fach(b, mode, i, selected):
    n = len(RACK[mode])
    w = (340 - 4 * (n - 1)) / n
    x, k = 10 + i * (w + 4), RACK[mode][i]
    rosa = k == "kosmetik"
    b.kasten(x, 58, w, 57, "blue" if selected and not rosa else "tile")
    if rosa:
        sakura(b, x, w, selected)
    b.bild(KEYS[k], x + w / 2, 80, 36, 35)
    if selected:
        b.linie(x + 5, 113, x + w - 5, 113, "#ffdd69")
    return x, w


def schluessel(mode):
    b = kopf("twin")
    for i in range(len(RACK[mode])):
        fach(b, mode, i, False)
    b.kasten(10, 120, 340, 128)
    b.wand("castle", 12, 122, 107, 124, .38, .5)
    b.linie(120, 124, 120, 244, "#6280a8")
    b.regel(134, 167, 204)
    for i in range(5):
        b.kasten(134 + i * 41.4, 173, 38.4, 28, "dark")
    b.regel(12, 253, 336)
    return b


def portrait(b, k):
    if k == "kosmetik":
        b.ton(12, 122, 107, 124, "#862a6a", .35)
        b.kante(12.5, 122.5, 106, 123, ["#ffdae8", "#c76a9e", "#935286", "#f19dba"], 2)
        b.bild("sakura_oben", 38.9, 151.2, 54.2, 57.8)
        b.bild("sakura_unten", 93.5, 202.7, 51.8, 42.2)
        b.linie(18, 223.5, 111, 223.5, "#ffb3cf", .53)
    b.bild(KEYS[k], 65, 174 if k == "kosmetik" else 177, 82, 85)


def battlepass(deal):
    b = kopf("ticket")
    for i in range(2):
        x = 10 + 172 * i
        b.kasten(x, 58, 168, 190)
        b.wand("ruby" if i else "castle", x + 2, 60, 164, 92, .08 if i else .2, .52)
        b.put(gradient(492, 120, [(0, rgba("#09142600")), (1, rgba("#08101ef9"))]), (x + 2) * D, 112 * D)
        if i:
            b.kante(x + 1.5, 59.5, 165, 187, ["#ffeb91", "#ffbb33", "#ac671b", "#ffdd67"], 4)
        b.bild("passplus" if i else "ticket", x + 84, 102 if deal else 96, 116 if i else 79,
               (52 if deal else 63) if i else (48 if deal else 55), ("#ff8b0860" if i else "#b0d7ff32", 15, 3))
        b.regel(x + 11, 191, 146)
    b.regel(12, 253, 336)
    return b


def farmpass():
    b = kopf("art_fp_icon")
    b.kasten(10, 58, 340, 65)
    b.wand("castle", 12, 60, 336, 61, .19, .51)
    b.bild("art_fp_icon", 92, 90, 54, 51)
    b.kasten(10, 128, 340, 120)
    b.linie(180, 135, 180, 241, "#8397b7", .56)
    b.regel(12, 253, 336)
    return b


def tokens():
    b = kopf("art_tok_25")
    for i, (n, c) in enumerate(TOKENS):
        y = 58 + i * 65
        b.kasten(10, y, 340, 60)
        b.ton(12, y + 2, 126, 56, c, .14)
        b.bild("art_tok_%d" % n, 50, y + 30, 66, 54)
    b.regel(12, 253, 336)
    return b


def reiter(n, i):
    w = (340 - 3 * (n - 1)) / n
    return 10 + (w + 3) * i, w


def regal(icon, n):
    b = kopf(icon)
    for i in range(n):
        x, w = reiter(n, i)
        b.kasten(x, 58, w, 18, "dark")
    b.regel(12, 253, 336)
    return b


def geschenk():
    b = kopf("gift")
    b.kasten(10, 58, 340, 189)
    b.wand("ruby", 12, 60, 108, 185, .32)
    b.bild("gift", 66, 154, 84, 86)
    b.kasten(134, 115, 141, 23, "dark")
    b.regel(12, 253, 336)
    return b


def store():
    b = kopf("logo")
    b.kasten(10, 58, 340, 94)
    b.wand("mine", 12, 60, 336, 90, 0, .5)
    b.bild("logo", 180, 94, 63, 59)
    for i in range(3):
        b.kasten(10 + 115 * i, 157, 110, 59)
    b.regel(12, 253, 336)
    return b


# ---------------------------------------------------------------- Auflagen

OVERLAYS = []


def auflage(name, img, ys, rows=None, hollow=False):
    """ys: Oberkanten, an denen der Shop das Bild zeichnet (None: überall). rows: Höhen der Reihen."""
    w, h = img.width // D, img.height // D
    if img.width % D or img.height % D:
        raise SystemExit("%s: nicht dreifache Dichte" % name)
    rows = rows or [h]
    if sum(rows) != h or max(rows) > 85:
        raise SystemExit("%s: Reihen passen nicht (%d)" % (name, h))
    OVERLAYS.append(dict(name=name, img=img, ys=ys, rows=rows, hollow=hollow, w=w, h=h))


def leer(w, h):
    return Blatt(w=w, h=h)


def auflagen(plates):
    # Tasten: Bild 3 px größer je Seite (Schatten). Höhen = Oberkante der Taste
    def btn(w, h, skins, ys, icon=None, name=None):
        for s in skins:
            b = leer(w + 6, h + 6)
            taste(b, 3, 3, w, h, s, icon)
            auflage(name or "btn_%d_%d_%s" % (w, h, s), b.im, [y - 3 for y in ys])

    foot = [259]
    btn(76, 19, ["red"], foot)
    for w, s in ((79, "dark"), (142, "dark"), (138, "gold"), (144, "dark"), (80, "dark")):
        btn(w, 19, [s], foot, "ui_zurueck")
    btn(150, 19, ["green"], foot)
    btn(97, 19, ["dark"], foot)
    for s in ("dark", "off"):
        for side, icon in (("l", "ui_zurueck"), ("r", "ui_weiter")):
            b = leer(34, 25)
            b.kasten(3, 3, 28, 19, s)
            b.bild(icon, 3 + 14, 3 + 9.5, 8, 11)
            auflage("blatt_%s_%s" % (side, s), b.im, [256])
    btn(98, 17, ["gold", "green", "off"], [227])
    btn(81, 16, ["gold", "blue", "green", "off"], [y + 23 for y in RANK_Y])
    btn(108, 22, ["gold", "green", "off"], [207])
    btn(146, 23, ["gold", "blue", "green", "off"], [216])
    btn(102, 21, ["gold", "green", "off"], [90, 155, 220])
    btn(72, 14, ["gold", "green", "off"], [144, 230])
    btn(57, 23, ["green"], [115])
    btn(65, 20, ["dark"], [165])
    btn(128, 22, ["green"], [202])
    btn(200, 20, ["green", "off"], [224])

    for n in (16, 15, 12, 9):
        b = leer(n, n)
        b.bild("Juwelen", n / 2, n / 2, n, n)
        auflage("juwel%d" % n, b.im, None)
    b = leer(10, 11)
    b.bild("ui_schloss", 5, 5.5, 10, 11)
    auflage("schloss", b.im, None)
    for k, art in KEYS.items():
        b = leer(14, 14)
        b.bild(art, 7, 7, 14, 14)
        auflage("key14_" + k, b.im, None)

    # Schatzkammer: Truhen mit Lichtschein, je Platz mit dem Stück Kulisse dahinter
    base = plates["home_smp"]
    icons = ("starter", "profi", "royal")
    tones = ("#ff95125d", "#347bff68", "#ff922567")
    for j, x in enumerate((108, 180, 252)):
        for i, k in enumerate(icons):
            for lead in ((False, True) if j == 1 else (False,)):
                b = Blatt(base)
                y, w, h = ((382 - 76) / 3, 196, 152) if lead else ((414 - 68) / 3, 174, 136)
                b.bild(k + ("_hero" if lead else "_small"), x, y, w / 3, h / 3, (tones[i], 15, 3))
                r = (144, 76, 72, 58) if lead else (x - 35, 87, 70, 58)
                auflage("truhe_%d_%s%s" % (j, k, "_gross" if lead else ""), b.stueck(*r), [r[1]])
    b = Blatt(base)
    top = 147
    for sign in (1, -1):
        for pts, c in (([(23, 3), (37, 3), (34.5, 8), (37, 12), (24, 12)], "#f8b733"),
                       ([(24, 4), (35, 4), (33, 8), (35, 11), (24, 11)], "#ad182c"), ([(28, 9), (28, 12), (23, 9)], "#5a1219")):
            b.fill([(180 + sign * x, top + y) for x, y in pts], rgba(c), glow=("#080514", 5, 3))
    path = schnitt(151, top, 58, 10, 1.5)
    red = [(0, rgba("#e74439")), (.28, rgba("#ce232a")), (1, rgba("#730d20"))]
    b.fill(path, lambda a, h, _: gradient(a, h, red), glow=("#080514", 5, 3))
    b.fill(path, rgba("#ffcb5b"), 3)
    auflage("siegel", b.stueck(141, 143, 78, 19), [143])

    # Vorteilspakete: Goldkante des Preis-Leistungs-Siegers, rotes Schild oben rechts
    b = leer(110, 190)
    b.kante(1.5, 1.5, 107, 187, [(0, "#fff2a1"), (.09, "#f5b740"), (.49, "#b17132"), (.84, "#e6ad47"), (1, "#fad66c")], 4,
            ("#ffaf2366", 6, 0))
    b.linie(8, 91.33, 102, 91.33, "#ffcb65", .86)
    auflage("goldkante", b.im, [58], [60, 60, 70], True)
    b = leer(43, 41)
    pts = [(41 + x, 1 + y) for x, y in ((-39, 1), (-4, 1), (-1, 4), (-1, 35), (-19, 27), (-28, 18))]
    b.fill(pts, lambda a, h, _: gradient(a, h, [(0, rgba("#dc2838")), (1, rgba("#740e20"))]), glow=("#080319", 6, 4))
    b.fill(pts, rgba("#ffae3c"), 3)
    auflage("eckschild", b.im, [57])
    b = leer(55, 15)
    b.fill(schnitt(1, 1, 53, 13, 2), rgba("#931933"))
    b.fill(schnitt(1, 1, 53, 13, 2), rgba("#ffae55"), 2.4)
    auflage("band", b.im, [y + 3 for y in RANK_Y] + [131, 62])

    # Schlüssel: gewähltes Fach, großes Bild links, gewählte Menge
    for mode in RACK:
        for i in range(len(RACK[mode])):
            b = Blatt(plates["keys_" + mode])
            x, w = fach(b, mode, i, True)
            x0, x1 = math.floor(x) - 3, math.ceil(x + w) + 3
            auflage("fach_%s_%d" % (mode, i), b.stueck(x0, 55, x1 - x0, 63), [55])
            OVERLAYS[-1]["x"] = x0
    for k in KEYS:
        b = Blatt(plates["keys_smp"])
        burg = dict(plates["keys_smp"].kulissen[0], vorn=Image.new("RGBA", (107 * D, 124 * D), (0, 0, 0, 0)))
        b.kulissen = [burg]
        portrait(b, k)
        auflage("bild_" + k, b.stueck(12, 122, 107, 124), [122], [84, 40])
        auflage("frei_" + k, burg["vorn"], [122], [84, 40])   # ohne Hintergrund, vor der bewegten Burg
    for i in range(5):
        b = Blatt(plates["keys_smp"])
        x = 134 + i * 41.4
        b.kasten(x, 173, 38.4, 28, "blue")
        x0, x1 = math.floor(x) - 3, math.ceil(x + 38.4) + 3
        auflage("menge_%d" % i, b.stueck(x0, 170, x1 - x0, 34), [170])
        OVERLAYS[-1]["x"] = x0

    # Möbel und Pets: Reiter und Kachel
    for page, n in (("moebel", 7), ("pets", 6)):
        for i in range(n):
            b = Blatt(plates[page])
            x, w = reiter(n, i)
            b.kasten(x, 58, w, 18, "blue")
            x0, x1 = math.floor(x) - 3, math.ceil(x + w) + 3
            auflage("reiter_%s_%d" % (page, i), b.stueck(x0, 55, x1 - x0, 24), [55])
            OVERLAYS[-1]["x"] = x0
    b = leer(88, 88)
    b.kasten(3, 3, 82, 82)
    auflage("kachel", b.im, [77, 163], [64, 24])

    # Quittung: Kasten und das Bild des gekauften Artikels
    b = leer(262, 190)
    b.kasten(3, 3, 256, 184)
    auflage("quittung", b.im, [49], [78, 50, 62])
    for k in ("starter", "profi", "royal", "ticket", "passplus", "vip", "ultimate", "warrior", "legend", "art_rank_platin",
              "art_rank_diamant", "art_rank_smaragd", "art_rank_netherit", "art_tok_25", "art_tok_75", "art_tok_250",
              "art_ov_furniture", "art_ov_pets", *KEYS.values()):
        b = leer(88, 66)
        b.bild(k, 44, 33, 85, 63)
        auflage("gekauft_" + k, b.im, [59])


# ---------------------------------------------------------------- Schriften und Java

SKIP = {0xEE36, 0xEF36, 0xF2FF} | set(range(0xF801, 0xF81B))


class Codes:
    def __init__(self):
        self.at = 0xE100   # davor die beiden Schriften ohne Verlauf

    def take(self, n):
        """n Zeichen hintereinander."""
        while any(c in SKIP for c in range(self.at, self.at + n)):
            self.at += 1
        self.at += n
        if self.at > 0xF8FF:
            raise SystemExit("zu viele Zeichen im Juwelenshop")
        return self.at - n


def ink(img):
    box = img.getchannel("A").getbbox()
    return (0, 0, 0) if not box else (box[2], box[1] // D, -(-box[3] // D))


def adv(px, texel):
    """Vorschub wie Minecraft: (int)(0.5 + letzte deckende Spalte × Größe) + 1."""
    return int(.5 + px * texel) + 1


def neutral(face, white):
    """Schriftbild ohne Farbverlauf (ink() in canvas.js): zeigt die Farbe aus dem Code, Kontur und Schatten bleiben dunkel."""
    img = Image.open(os.path.join(FONT, "type%d.png" % face)).convert("RGBA")
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if not a or max(r, g, b) < 56:
                continue
            lum = r * .55 + g * .45 if face == 0 else r * .52 + b * .48
            v = min(255, round(lum * 255 / white))
            px[x, y] = (v, v, v, a)
    return img


def kacheln(plates, codes, fonts, tex):
    """Kacheln der Platten: je Verschiebung ein Bogen, gleiche Kacheln einmal."""
    cols, rows = W // TW, H // TH
    tiles = {0: {}, 36: {}, 72: {}, 90: {}}
    java_plates = []
    for name, b in plates.items():
        text = []
        for r in range(rows):
            shift = min(PLATE, r * TH)
            for c in range(cols):
                t = b.stueck(c * TW, r * TH, TW, TH)
                known = tiles[shift]
                key = t.tobytes()
                if key not in known:
                    known[key] = (codes.take(1), t)
                text.append(known[key][0])
        java_plates.append((name, text))
    advs = {}
    for shift, known in tiles.items():
        cells = list(known.values())
        n = 8
        sheet = Image.new("RGBA", (n * TW * D, -(-len(cells) // n) * TH * D), (0, 0, 0, 0))
        chars = [["\0"] * n for _ in range(-(-len(cells) // n))]
        for i, (code, t) in enumerate(cells):
            sheet.paste(t, (i % n * TW * D, i // n * TH * D))
            chars[i // n][i % n] = chr(code)
            advs[code] = adv(ink(t)[0], 1 / D)
        sheet.save(os.path.join(tex, "platte%d.png" % shift))
        fonts[shift].append(dict(file="platte%d" % shift, height=TH, chars=["".join(r) for r in chars], shift=shift))
    return java_plates, advs


def reihen(overlays, codes, fonts, tex):
    """Auflagen: je Reihe eine Datei."""
    java_arts = []
    for o in overlays:
        n = -(-o["w"] // 85)
        cw = -(-o["w"] // n)
        parts, y0 = [], 0
        for r, h in enumerate(o["rows"]):
            img = Image.new("RGBA", (n * cw * D, max(h, 9) * D), (0, 0, 0, 0))
            img.paste(o["img"].crop((0, y0 * D, o["img"].width, (y0 + h) * D)), (0, 0))
            file = o["name"] + ("_%d" % r if len(o["rows"]) > 1 else "")
            img.save(os.path.join(tex, file + ".png"))
            code = codes.take(n)
            shifts = range(9) if o["ys"] is None else sorted({(y + y0) % 9 for y in o["ys"]})
            for s in shifts:
                fonts[s].append(dict(file=file, height=max(h, 9), chars=["".join(chr(code + c) for c in range(n))], shift=s))
            box = [ink(img.crop((c * cw * D, 0, (c + 1) * cw * D, img.height))) for c in range(n)]
            parts.append((y0, h, code, [adv(b[0], 1 / D) for b in box], sum(1 << s for s in shifts)))
            y0 += h
        java_arts.append((o, cw, parts))
    return java_arts


def apply(pack, write_java=True):
    OVERLAYS.clear()
    plates = {"home_smp": home("smp"), "home_surv": home("surv"), "home_sky": home("sky"), "pakete": pakete(),
              "raenge_smp": raenge("smp"), "raenge_surv": raenge("surv"), "keys_smp": schluessel("smp"),
              "keys_surv": schluessel("surv"), "keys_sky": schluessel("sky"), "pass": battlepass(False),
              "pass_aktion": battlepass(True), "farmpass": farmpass(), "tokens": tokens(), "moebel": regal("art_ov_furniture", 7),
              "pets": regal("art_ov_pets", 6), "geschenk": geschenk(), "store": store()}
    auflagen(plates)
    tex = os.path.join(pack, "assets/kuby/textures/k/jshop")
    shutil.rmtree(tex, ignore_errors=True)
    os.makedirs(tex)
    codes = Codes()
    fonts = {s: [] for s in list(range(9)) + [36, 72, 90]}

    java_plates, advs = kacheln(plates, codes, fonts, tex)
    java_arts = reihen(OVERLAYS, codes, fonts, tex)

    # Möbel und Pets (30 × 30 Pixel): der Client vergrößert sie, 40 px auf der Seite, 60 px auf der Quittung
    java_items = []
    for folder, sheet_name in (("moebel", "f"), ("pets", "p")):
        files = sorted(os.listdir(os.path.join(SRC, folder)))
        n = 16
        lines = -(-len(files) // n)
        sheet = Image.new("RGBA", (30 * n, 30 * lines), (0, 0, 0, 0))
        base = {40: codes.take(len(files)), 60: codes.take(len(files))}
        pens = []
        for i, f in enumerate(files):
            img = Image.open(os.path.join(SRC, folder, f)).convert("RGBA")
            sheet.paste(img, (i % n * 30, i // n * 30))
            pens.append(img.getchannel("A").getbbox()[2])
        sheet.save(os.path.join(tex, sheet_name + ".png"))
        for size, ys in ((40, (81, 167)), (60, (62,))):
            chars = ["".join(chr(base[size] + r * n + c) if r * n + c < len(files) else "\0" for c in range(n)) for r in range(lines)]
            for s in sorted({y % 9 for y in ys}):
                fonts[s].append(dict(file=sheet_name, height=size, chars=chars, shift=s))
        java_items += [(f[:-4], base[40] + i, adv(pens[i], 40 / 30), base[60] + i, adv(pens[i], 2)) for i, f in enumerate(files)]

    for face, white in ((0, 231), (1, 215)):
        neutral(face, white).save(os.path.join(tex, "schrift%d.png" % face))
    fdir = os.path.join(pack, "assets/kuby/font/k")
    with open(os.path.join(fdir, "h0.json"), encoding="utf-8") as f:
        h0 = json.load(f)["providers"]
    space = [p for p in h0 if p["type"] == "space"]
    letters = {i: [p for p in h0 if p.get("file") == "kuby:k/aurora/type%d.png" % i][0] for i in (0, 1)}
    for shift, entries in fonts.items():
        out = list(space)
        for e in entries:
            out.append({"type": "bitmap", "file": "kuby:k/jshop/%s.png" % e["file"], "height": e["height"], "ascent": 7 - shift,
                        "chars": e["chars"]})
        if shift < 9:
            for face, p in letters.items():
                out.append({"type": "bitmap", "file": "kuby:k/jshop/schrift%d.png" % face, "height": p["height"], "ascent": 7 - shift,
                            "chars": ["".join(chr(ord(c) - 0xE600 + 0xE000) if c != "\0" else c for c in row) for row in p["chars"]]})
        with open(os.path.join(fdir, "j%d.json" % shift), "w", encoding="utf-8") as f:
            json.dump({"providers": out}, f, ensure_ascii=True, separators=(",", ":"))
    fx = effekte(pack)
    kulissen = build_ui2_kulisse.apply(pack, plates)
    if write_java:
        with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
            f.write(java(java_plates, advs, java_arts, java_items, fx, kulissen))
    print("ok Juwelenshop: %d Seiten, %d Kacheln, %d Auflagen, %d Artikel, %d Bewegungs-Kacheln"
          % (len(plates), len(advs), len(java_arts), len(java_items), sum(len(t) for _, t in fx)))


# ---------------------------------------------------------------- Bewegungen

TICK = 50


def spur(ident, x, y, w, h, loop, offset=0, at=0, mirror=False, step=1):
    return dict(id=ident, x=x, y=y, w=w, h=h, loop=loop, offset=offset, at=at, mirror=mirror, step=step)


def szenen():
    """Bewegungen je Szene (Ausgangspunkt ox, oy in GUI-Pixeln: dort setzt der Code die Szene hin). Lage und Zeiten aus
    regie.js. Der Client spielt sie als Endlosschleife, die nicht beim Öffnen beginnt: was im Entwurf einmal beim Öffnen
    läuft (Paketlinie, Schilder, Pass), kommt hier ruhig alle 9,6 s wieder."""
    out = {}
    home = []   # die Fackeln brennen in der Kulisse (build_ui2_kulisse.py)
    for x, y, d, phase in ((246, 308, 52, 450), (408, 328, 40, 1520), (306, 205, 36, 0), (675, 329, 46, 810), (838, 326, 54, 2050),
                           (440, 277, 59, 3500), (682, 309, 47, 4340), (644, 293, 57, 5150), (411, 326, 52, 6500),
                           (774, 205, 34, 7100), (247, 304, 58, 7600), (432, 333, 37, 8510), (839, 328, 46, 9000)):
        home.append(spur("funkeln", x - d // 2, y - d // 2, d, d, 9600, (9600 - phase) % 9600))
    for x, y, d, off in ((81, 314, 54, 1490), (182, 369, 66, 90), (201, 396, 56, 2890), (967, 313, 64, 3510), (945, 338, 52, 2110),
                         (885, 383, 62, 710)):
        home.append(spur("schatzstern", x - d // 2, y - d // 2, d, d, 4200, off, mirror=x > 540))
    out["schatzkammer"] = (0, 0, home)
    out["krone"] = (0, 0, [spur("kronenlicht", 398, 226, 284, 176, 9600, at=500)])
    out["siegel"] = (0, 0, [spur("siegelkante", 424, 427, 232, 62, 9600, at=2370)])
    # Starter oder Profi in der Mitte: gleiche Größe wie materialCue (Truhe 196 px breit)
    for mat, art in (("muenzrand", "starter"), ("eissplitter", "profi")):
        w, h = 2 * round(144 * 196 / 260), 2 * round(112 * 196 / 260)
        out["truhe_" + art] = (0, 0, [spur(mat, round(540 - w / 2), round(306 - h / 2), w, h, 9600, at=500)])
    stars = []
    for x, y, d, phase in ((108, 243, 54, 350), (660, 316, 44, 1240), (809, 236, 48, 2620), (453, 243, 53, 3620), (315, 318, 50, 4660),
                           (1005, 315, 57, 5470), (86, 281, 41, 6510), (433, 280, 48, 7640), (779, 279, 42, 8670)):
        stars.append(spur("funkeln", x - d // 2, y - d // 2, d, d, 9600, (9600 - phase) % 9600))
    out["pakete"] = (0, 0, stars)
    out["paketlinie"] = (10, 58, [spur("paketlinie", 29, 408, 332, 80, 9600, at=245)])
    out["eckschild"] = (120, 58, [spur("aktionsband", 360 - 127, 174 - 11, 144, 126, 9600, at=1820)])
    out["band"] = (184, 62, [spur("bonus", 552 - 14, 186 - 16, 186, 72, 9600, at=290)])
    out["eiskrone"] = (0, 0, [spur("eiskrone", 33, 324, 222, 126, 9500, at=315)])
    out["premium"] = (0, 0, [spur("goldflug", round(798 - 184), round(288 - 100), 368, 200, 9600, at=440)])
    s = 52 / 63
    w, h = round(368 * s), round(200 * s)
    out["premium_aktion"] = (0, 0, [spur("goldflug", round(798 - w / 2), round(306 - h / 2), w, h, 9600, at=2200)])
    out["ernte"] = (0, 0, [spur("ernte", 40, 551, 220, 198, 9600, at=310)])
    out["fluegel"] = (0, 0, [spur("fluegel", round(3 * (10 + 68.8 + 32.4)) - 60, 169, 154, 104, 9600, at=420)])
    bx = round(3 * (10 + 3 * 68.8 + 12.6)) - 95 + 59
    kx = round(3 * (10 + 3 * 68.8 + 32.4)) - 95
    del bx
    out["sakura_fach"] = (0, 0, [spur("sakurawind", kx, 190, 79, 109, 5400, 1430, step=2),
                                 spur("bluetenflug", kx + 121, 231, 68, 67, 9000, 5150, step=2)])
    out["sakura_bild"] = (0, 0, [spur("sakurawind", 36, 397, 90, 132, 5400, 130, step=2),
                                 spur("bluetenflug", 201, 504, 76, 83, 9000, 670, step=2)])
    out["lorbeer"] = (0, 0, [spur("lorbeer", 340, 165, 400, 222, 4800, at=0)])
    return out


def effekte(pack):
    """Atlas-Bilder mit .mcmeta: je Kachel ein Streifen. Erste Bildzeile = Steuerpixel für tools/fx_shaders (Art 5)."""
    with open(os.path.join(SRC, "effekte", "manifest.json"), encoding="utf-8") as f:
        assets = json.load(f)["assets"]
    out = os.path.join(pack, "assets/kuby/textures/block/fx/shop")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    tags = {32: 0, 64: 0}

    def bild(s, i):
        a = assets[s["id"]]
        fw, fh = a["frameWidth"], a["frameHeight"]
        x, y = i % a["columns"] * fw, i // a["columns"] * fh
        return _atlas(os.path.join(SRC, "effekte", s["id"] + ".png")).crop((x, y, x + fw, y + fh))
    result = []
    for name, (ox, oy, spuren) in szenen().items():
        tiles = []
        for s in spuren:
            a = assets[s["id"]]
            tiles += streifen(out, tags, s, a["frames"], a["durationMs"], bild, ox, oy)
        result.append((name, tiles))
    if max(tags.values()) > 128:
        raise SystemExit("zu viele Bewegungen (ab 128 gehören sie dem Itemshop)")
    return result


_atlanten = {}


def _atlas(path):
    if path not in _atlanten:
        _atlanten[path] = Image.open(path).convert("RGBA")
    return _atlanten[path]


def streifen(out, tags, s, n, dur, bild, ox, oy):
    """Eine Bewegung (spur) als Atlas-Streifen mit .mcmeta schreiben. bild(s, i): Einzelbild i von n. Liefert die Kacheln
    (Datei, x, y, w, h)."""
    ticks = round(s["loop"] / TICK)
    seq = []
    for t in range(ticks):
        dt = (t // s["step"] * s["step"] * TICK - s["at"] + s["offset"]) % s["loop"]
        seq.append(int(dt * n / dur) if dt < dur else -1)
    frames = {i: bild(s, i) for i in sorted({i for i in seq if i >= 0})}
    fw, fh = next(iter(frames.values())).size
    if s["mirror"]:
        frames = {i: f.transpose(Image.FLIP_LEFT_RIGHT) for i, f in frames.items()}
    box = None
    for f in frames.values():
        b = f.getchannel("A").getbbox()
        if b:
            box = b if box is None else (min(box[0], b[0]), min(box[1], b[1]), max(box[2], b[2]), max(box[3], b[3]))
    bw, bh = box[2] - box[0], box[3] - box[1]
    size = 32 if bw <= 32 and bh <= 31 else 64
    kx, ky = s["w"] / fw, s["h"] / fh
    tiles = []
    for ty in range(box[1], box[3], size - 1):
        for tx in range(box[0], box[2], size):
            cw, ch = min(size, box[2] - tx), min(size - 1, box[3] - ty)
            cut = {i: f.crop((tx, ty, tx + cw, ty + ch)) for i, f in frames.items()}
            if not any(c.getchannel("A").getbbox() for c in cut.values()):
                continue
            tag = tags[size]
            tags[size] += 1
            if tag > 255:
                raise SystemExit("zu viele Bewegungen")
            # Lage in GUI-Pixeln; der Bruchteil geht in die Steuerpixel
            x, y = (s["x"] + tx * kx) / D - ox, (s["y"] + ty * ky) / D - oy
            gx, gy = math.floor(x), math.floor(y)
            w, h = cw * kx / D, ch * ky / D
            gh = math.ceil(y - gy + h)
            head = [(255, tag, 252 if size == 32 else 251), (128, 255, 0), (5, 0, 0),
                    (int(w), int(w % 1 * 256), gh), (int(h), int(h % 1 * 256), 0),
                    (int((x - gx) * 256), int((y - gy) * 256), 0), (cw, ch, 0)]
            strip, index, order = [], {}, []
            for i in seq:
                img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
                for px, c in enumerate(head):
                    img.putpixel((px, 0), c + (1,))
                if i >= 0:
                    img.paste(cut[i], (0, 1))
                key = img.tobytes()
                if key not in index:
                    index[key] = len(strip)
                    strip.append(img)
                if order and order[-1]["index"] == index[key]:
                    order[-1]["time"] += 1
                else:
                    order.append({"index": index[key], "time": 1})
            long = Image.new("RGBA", (size, size * len(strip)), (0, 0, 0, 0))
            for j, img in enumerate(strip):
                long.paste(img, (0, j * size))
            file = "%s%d" % ("a" if size == 32 else "b", tag)
            long.save(os.path.join(out, file + ".png"))
            with open(os.path.join(out, file + ".png.mcmeta"), "w", encoding="utf-8") as f:
                json.dump({"animation": {"frames": order}}, f, separators=(",", ":"))
            tiles.append((file, gx, gy, math.ceil(x - gx + w), gh))
    return tiles


def java_arts(arts):
    arr = lambda v: ", ".join(str(a) for a in v)  # noqa: E731
    art = []
    for o, cw, parts in arts:
        rows = ", ".join("new Row(%d, %d, 0x%04X, 0x%X, %s)" % (y, h, code, mask, arr(a)) for y, h, code, a, mask in parts)
        art.append('        put(new Art("%s", %d, %d, %d, %d, %s, %s));' % (o["name"], o["w"], o["h"], cw, o.get("x", -1),
                                                                      "true" if o.get("hollow") else "false", rows))
    return art


def java(plates, advs, arts, items, fx, kulissen):
    def text(v):
        return "".join("\\u%04x" % c for c in v)
    lines = []
    for name, codes in plates:
        lines.append('        PLATES.put("%s", "%s");' % (name, text(codes)))
    art = java_arts(arts)
    blocks = [art[i:i + 60] for i in range(0, len(art), 60)]
    methods = "\n\n".join("    private static void arts%d() {\n%s\n    }" % (i, "\n".join(b)) for i, b in enumerate(blocks))
    order = sorted(advs)
    return """package de.kuby.kubyplugins.ui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bilder des Juwelenshops (Schriften kuby:k/j*). ERZEUGT von tools/build_ui2_jshop.py aus tools/assets/ui2/jshop/, nicht von
 * Hand ändern: Zeichen, Größen in GUI-Pixeln und der tatsächliche Vorschub passen genau zu den Schriften im Pack.
 */
public final class JewelArt {
    private JewelArt() {}

    /** Kacheln der Platten: %d × %d, %d nebeneinander; Verschiebung höchstens %d. */
    public static final int TILE_W = %d, TILE_H = %d, COLS = %d, SHIFT = %d;

    /** Reihe einer Auflage: Abstand von oben, Höhe, erstes Zeichen, Höhen y mod 9 mit Zeichen im Pack (Bits), Vorschub je Teil. */
    public record Row(int y, int h, int code, int mask, int... adv) {}

    /** Auflage; cell: Breite je Teil; x: feste Lage (-1: frei); hollow: innen durchsichtig (Goldkante). */
    public record Art(String name, int w, int h, int cell, int x, boolean hollow, Row... rows) {
        /** Kann das Bild mit der Oberkante y gezeichnet werden? */
        public boolean at(int y) {
            for (Row r : rows) if ((r.mask() >> Math.floorMod(y + r.y(), 9) & 1) == 0) return false;
            return true;
        }
    }

    /** Möbel- oder Pet-Bild: Zeichen und Vorschub in 40 px (Seite) und 60 px (Quittung). */
    public record Item(char small, int smallAdv, char big, int bigAdv) {}

    /** Kachel einer Bewegung: Atlas-Bild, Lage ab dem Ausgangspunkt der Szene, belegte Fläche. */
    public record Fx(String sprite, int x, int y, int w, int h) {}

    /** Streifen einer bewegten Kulisse: Atlas-Bild, Nummer und Kennung für den Shader, Lage, Textzeile zwischen Platte und Inhalt. */
    public record Stage(String sprite, int code, int mark, int x, int y, int w, int h, int line) {}

    private static final Map<String, List<Stage>> STAGES = new LinkedHashMap<>();
    private static final Map<String, String> PLATES = new LinkedHashMap<>();
    private static final Map<String, Art> ARTS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static final Map<String, List<Fx>> FX = new LinkedHashMap<>();
    private static final String TILE_CODES = "%s";
    private static final String TILE_ADV = "%s";

    private static void put(Art a) {
        ARTS.put(a.name(), a);
    }

    private static void item(String id, int small, int smallAdv, int big, int bigAdv) {
        ITEMS.put(id, new Item((char) small, smallAdv, (char) big, bigAdv));
    }

    static {
%s
%s
        items();
        fx();
        stages();
    }

%s

    private static void items() {
%s
    }

    private static void fx() {
%s
    }

    private static void stages() {
%s
    }

    /** Zeichen einer Platte, Zeile für Zeile; null wenn unbekannt. */
    public static String plate(String name) {
        return PLATES.get(name);
    }

    public static java.util.Set<String> plates() {
        return PLATES.keySet();
    }

    static int tileAdvance(char c) {
        return TILE_ADV.charAt(java.util.Arrays.binarySearch(TILE_CODES.toCharArray(), c)) - 0x100;
    }

    public static Art get(String name) {
        return ARTS.get(name);
    }

    public static Map<String, Art> all() {
        return ARTS;
    }

    /** Artikelbild nach Dateiname („f_stuhl_blau“, „p_baby_creeper“); null wenn unbekannt. */
    public static Item item(String id) {
        return ITEMS.get(id);
    }

    public static List<Fx> fx(String scene) {
        return FX.getOrDefault(scene, List.of());
    }

    /** Bewegte Kulissen einer Platte. */
    public static List<Stage> stages(String plate) {
        return STAGES.getOrDefault(plate, List.of());
    }
}
""" % (TW, TH, W // TW, PLATE, TW, TH, W // TW, PLATE, text(order), text(0x100 + advs[c] for c in order), "\n".join(lines),
       "\n".join("        arts%d();" % i for i in range(len(blocks))), methods,
       "\n".join('        item("%s", 0x%04X, %d, 0x%04X, %d);' % i for i in items),
       "\n".join('        FX.put("%s", List.of(%s));' % (n, ", ".join('new Fx("%s", %d, %d, %d, %d)' % t for t in ts)) for n, ts in fx),
       "\n".join('        STAGES.put("%s", List.of(%s));' % (n, ", ".join('new Stage("%s", %d, %d, %d, %d, %d, %d, %d)' % t for t in ts))
                 for n, ts in kulissen.items()))


if __name__ == "__main__":
    apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "resourcepack", "KubyUI"))
