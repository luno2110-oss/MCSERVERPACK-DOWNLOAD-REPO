"""Neue Truhen-Fenster im Look der UI 2.0 (Luca 23.12.2026: Markt, Orders, Abholbox, Anbieten, Verkaufen): nachtblauer
Rahmen mit Goldecken, Titelschild über dem Fenster, dunkle Item-Felder, unten eine Leiste für die Symbole aus
chest2_icons.py. Maße wie die Vanilla-Truhe: 176 breit, Felder ab (7, 17), Inventar ab 30 + 18 * Reihen. Das Schild
ragt TOP Pixel nach oben heraus. Der untere Teil ist heller, weil das Spiel dort „Inventar“ in Dunkelgrau schreibt."""
import json
import os

from PIL import Image, ImageDraw

import chest2_icons

W, TOP = 176, 13

# Fenster: Reihen gesamt, Reihen für Items, Titel deutsch und englisch, Akzentfarbe
FENSTER = {
    "markt": (6, 4, "MARKT", "MARKET", "FFC23C"),
    "orders": (6, 4, "ORDERS", "ORDERS", "B07CFF"),
    "abholbox": (6, 5, "ABHOLBOX", "PICKUP BOX", "5CB8FF"),
    "anbieten": (4, 2, "ANBIETEN", "SELL ITEM", "FFC23C"),
    "verkaufen": (5, 3, "VERKAUFEN", "SELL", "4FD890"),
}

GLYPHS = {
    "A": ".####. ##..## ##..## ###### ##..## ##..## ##..##", "B": "#####. ##..## ##..## #####. ##..## ##..## #####.",
    "C": ".####. ##..## ##.... ##.... ##.... ##..## .####.", "D": "#####. ##..## ##..## ##..## ##..## ##..## #####.",
    "E": "###### ##.... ##.... #####. ##.... ##.... ######", "F": "###### ##.... ##.... #####. ##.... ##.... ##....",
    "H": "##..## ##..## ##..## ###### ##..## ##..## ##..##", "I": "## ## ## ## ## ## ##",
    "K": "##..## ##.##. ####.. ###... ####.. ##.##. ##..##", "L": "##.... ##.... ##.... ##.... ##.... ##.... ######",
    "M": "##...## ###.### ####### ##.#.## ##...## ##...## ##...##", "N": "##..## ###.## ###### ##.### ##..## ##..## ##..##",
    "O": ".####. ##..## ##..## ##..## ##..## ##..## .####.", "P": "#####. ##..## ##..## #####. ##.... ##.... ##....",
    "R": "#####. ##..## ##..## #####. ####.. ##.##. ##..##", "S": ".##### ##.... ##.... .####. ....## ....## #####.",
    "T": "###### ..##.. ..##.. ..##.. ..##.. ..##.. ..##..", "U": "##..## ##..## ##..## ##..## ##..## ##..## .####.",
    "V": "##..## ##..## ##..## ##..## ##..## .####. ..##..", "X": "##..## ##..## .####. ..##.. .####. ##..## ##..##",
    " ": "... ... ... ... ... ... ...",
}
SCHRIFT = ["FFFBE8", "FFF3CC", "FFE9AE", "FFDB8A", "FFCB66", "F4B348", "DE9330"]


def c(h, a=255):
    return int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def verlauf(d, x0, y0, x1, y1, a, b):
    for y in range(y0, y1 + 1):
        d.line((x0, y, x1, y), fill=mix(c(a), c(b), (y - y0) / max(1, y1 - y0)))


def rund(d, x0, y0, x1, y1, line, r=1):
    """1-px-Linie mit abgeschnittenen Ecken."""
    d.line((x0 + r, y0, x1 - r, y0), fill=line)
    d.line((x0 + r, y1, x1 - r, y1), fill=line)
    d.line((x0, y0 + r, x0, y1 - r), fill=line)
    d.line((x1, y0 + r, x1, y1 - r), fill=line)


def titel(im, text, x_mid, y):
    breite = sum(len(GLYPHS[ch].split()[0]) + 1 for ch in text) - 1
    x0 = x_mid - breite // 2
    for lage, dx, dy in (("k", 0, 1), ("k", 1, 1), ("k", 1, 0), ("k", -1, 0), ("k", 0, -1), ("k", 0, 2), ("t", 0, 0)):
        x = x0
        for ch in text:
            rows = GLYPHS[ch].split()
            for r, line in enumerate(rows):
                for i, p in enumerate(line):
                    if p == "#":
                        im.putpixel((x + i + dx, y + r + dy), c(SCHRIFT[r]) if lage == "t" else c("1C1008"))
            x += len(rows[0]) + 1


def ecke(im, x, y, sx, sy):
    """Goldene Stufen-Ecke wie in den Menüs der UI 2.0 (sx, sy = Richtung ins Fenster)."""
    form = ["kkkkkkkk.", "kYYYyyyGk", "kYyyGGGgk", "kYyGkkkk.", "kyGk.....", "kyGk.....", "kyGk.....", "kGgk.....", ".kk......"]
    pal = {"k": "1A0E04", "Y": "FFF0A8", "y": "FFC93C", "G": "E08E1C", "g": "9A5410"}
    for j, r in enumerate(form):
        for i, ch in enumerate(r):
            if ch != ".":
                im.putpixel((x + i * sx, y + j * sy), c(pal[ch]))


def feld(d, x, y, dunkel=True):
    """Item-Feld 18 x 18: vertieft, Licht unten rechts."""
    innen, kante, licht = ("0B1122", "050811", "2A3A62") if dunkel else ("55658A", "33405E", "A9B8D6")
    d.rectangle((x, y, x + 17, y + 17), fill=c(innen))
    d.line((x, y, x + 16, y), fill=c(kante))
    d.line((x, y, x, y + 16), fill=c(kante))
    d.line((x + 1, y + 17, x + 17, y + 17), fill=c(licht))
    d.line((x + 17, y + 1, x + 17, y + 17), fill=c(licht))
    if dunkel:                                      # ganz leichter Schimmer in der Mitte, damit leere Felder nicht tot sind
        d.rectangle((x + 4, y + 4, x + 13, y + 13), fill=c("0E162B"))


def draw(name, englisch=False):
    reihen, items, de, en, akzent = FENSTER[name]
    h = 114 + 18 * reihen
    im = Image.new("RGBA", (W, h + TOP), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    o = TOP
    inv = 17 + 18 * reihen                          # ab hier der helle Teil fürs Inventar
    k, linie, licht = c("060A16"), c("4A64A4"), c("8FA9E4")
    # Fenster
    verlauf(d, 1, o + 1, W - 2, o + inv + 1, "1B2850", "101832")
    verlauf(d, 1, o + inv + 2, W - 2, o + h - 2, "8493B6", "65759A")
    rund(d, 0, o, W - 1, o + h - 1, k)
    rund(d, 1, o + 1, W - 2, o + h - 2, linie)
    d.line((3, o + 2, W - 4, o + 2), fill=c("2C3E74"))
    d.line((2, o + inv + 1, W - 3, o + inv + 1), fill=k)
    d.line((2, o + inv + 2, W - 3, o + inv + 2), fill=c("B4C2DE"))
    # Item-Bereich
    d.rectangle((5, o + 15, W - 6, o + 17 + 18 * items), fill=k)
    rund(d, 5, o + 15, W - 6, o + 18 + 18 * items, linie)
    for r in range(items):
        for s in range(9):
            feld(d, 7 + 18 * s, o + 17 + 18 * r)
    d.line((6, o + 16, W - 7, o + 16), fill=k)
    # Leiste
    ly = o + 17 + 18 * (reihen - 1)
    if reihen - items > 1:
        m = o + 17 + 18 * items + 9                 # freie Reihe: Zierlinie mit Raute in der Akzentfarbe
        for x in range(12, W - 12):
            t = 1 - abs(x - W / 2 + .5) / (W / 2 - 12)
            d.point((x, m - 1), fill=mix(c("16203F"), c(akzent), min(1, t * 1.1) * .75))
            d.point((x, m), fill=mix(c("131C38"), c("060A16"), min(1, t * 2)))
        for j, w in enumerate((0, 1, 2, 3, 2, 1, 0)):
            d.line((88 - w - 1, m - 4 + j, 87 + w + 1, m - 4 + j), fill=k)
        for j, w in enumerate((0, 1, 2, 1, 0)):
            d.line((87 - w, m - 3 + j, 88 + w, m - 3 + j),
                   fill=mix(c("FFFFFF"), c(akzent), .35 + j * .16) if j < 4 else mix(c(akzent), k, .4))
    d.rectangle((5, ly - 1, W - 6, ly + 17), fill=k)
    verlauf(d, 6, ly, W - 7, ly + 17, "22325F", "162247")
    d.line((6, ly, W - 7, ly), fill=c("4A64A4"))
    rund(d, 5, ly - 1, W - 6, ly + 18, k)
    for s in range(1, 9):                           # feine Trennung je Knopf
        d.line((6 + 18 * s, ly + 4, 6 + 18 * s, ly + 13), fill=c("111A38"))
        d.line((7 + 18 * s, ly + 4, 7 + 18 * s, ly + 13), fill=c("30437A"))
    d.line((2, o + inv + 1, W - 3, o + inv + 1), fill=k)
    # Inventar
    for r in range(3):
        for s in range(9):
            feld(d, 7 + 18 * s, o + 30 + 18 * reihen + 1 + 18 * r - 1, False)
    for s in range(9):
        feld(d, 7 + 18 * s, o + 88 + 18 * reihen, False)
    # Goldecken
    ecke(im, 0, o, 1, 1)
    ecke(im, W - 1, o, -1, 1)
    ecke(im, 0, o + h - 1, 1, -1)
    ecke(im, W - 1, o + h - 1, -1, -1)
    # Titelschild
    x0, x1, y1 = 30, W - 31, 24
    verlauf(d, x0 + 1, 1, x1 - 1, y1 - 1, "2A3B72", "121B3A")
    rund(d, x0, 0, x1, y1, c("1A0E04"), 2)
    d.point([(x0 + 1, 1), (x1 - 1, 1), (x0 + 1, y1 - 1), (x1 - 1, y1 - 1)], fill=c("1A0E04"))
    d.line((x0 + 2, 1, x1 - 2, 1), fill=c("FFE08A"))
    d.line((x0 + 1, 2, x0 + 1, y1 - 2), fill=c("F2B436"))
    d.line((x1 - 1, 2, x1 - 1, y1 - 2), fill=c("C87A1A"))
    d.line((x0 + 2, y1 - 1, x1 - 2, y1 - 1), fill=c("A85E14"))
    rund(d, x0 + 2, 2, x1 - 2, y1 - 2, c("0A1024"), 0)
    for sx, q in ((x0 + 7, 0), (x1 - 7, 1)):        # Nieten in der Akzentfarbe
        for i, j in ((0, -2), (-1, -1), (0, -1), (1, -1), (-2, 0), (-1, 0), (0, 0), (1, 0), (2, 0), (-1, 1), (0, 1), (1, 1), (0, 2)):
            im.putpixel((sx + i, 12 + j), mix(c("FFFFFF"), c(akzent), .25) if (i, j) in ((-1, -1), (0, -1), (-1, 0))
                        else c(akzent) if i + j < 1 else mix(c(akzent), k, .45))
    titel(im, en if englisch else de, W // 2, 9)
    return im


def build(out):
    """Bilder (kuby:gui/chest/neu_<fenster>_<de|en>.png), ihre Zeichen in kuby:chest (ab E100, siehe ChestBg.window) und die
    Symbole als Items kuby:truhe/<name>. Nach build_chest_bg aufrufen, das schreibt chest.json neu."""
    tex = os.path.join(out, "assets/kuby/textures/gui/chest")
    font = os.path.join(out, "assets/kuby/font/chest.json")
    with open(font, encoding="utf-8") as f:
        data = json.load(f)
    data["providers"] = [p for p in data["providers"] if "/neu_" not in p.get("file", "")]
    for i, name in enumerate(FENSTER):
        for en in (0, 1):
            datei = "neu_%s_%s.png" % (name, "en" if en else "de")
            im = draw(name, bool(en))
            im.save(os.path.join(tex, datei))
            data["providers"].append({"type": "bitmap", "file": "kuby:gui/chest/" + datei, "height": im.height,
                                      "ascent": 13 + TOP, "chars": [chr(0xE100 + 2 * i + en)]})
    with open(font, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=True, separators=(",", ":"))
    symbole = {name: chest2_icons.icon(name) for name in chest2_icons.ICONS}
    symbole["rechts"] = symbole["links"].transpose(Image.FLIP_LEFT_RIGHT)
    for name in ("ja", "verkaufen", "holen", "links", "stufe", "kaufen"):   # noch nicht möglich: grau
        symbole[name + "_grau"] = chest2_icons.icon(name, True)
    symbole["rechts_grau"] = symbole["links_grau"].transpose(Image.FLIP_LEFT_RIGHT)
    symbole["leer"] = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for teil in ("textures/item", "models/item", "items"):
        os.makedirs(os.path.join(out, "assets/kuby", teil, "truhe"), exist_ok=True)
    for name, im in symbole.items():
        im.save(os.path.join(out, "assets/kuby/textures/item/truhe", name + ".png"))
        with open(os.path.join(out, "assets/kuby/models/item/truhe", name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "kuby:item/truhe/" + name}}, f)
        with open(os.path.join(out, "assets/kuby/items/truhe", name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"model": {"type": "minecraft:model", "model": "kuby:item/truhe/" + name}}, f)
    return sorted(symbole)


if __name__ == "__main__":
    import sys
    print("ok neue Truhen:", ", ".join(build(sys.argv[1])))
