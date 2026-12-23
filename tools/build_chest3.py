"""Lager und Läden im Look der neuen Truhen (Luca 24.12.2026: Enderchest, Team-Lager, Totenkiste, Laden, Dein Laden,
Köpfe, Rucksack). Rahmenteile, Schrift und Maße aus build_chest2, Symbole aus chest2_icons. Nach build_chest2.build
aufrufen: die Zeichen in kuby:chest zählen hinter dessen Fenstern weiter (ChestBg.WINDOWS)."""
import json
import os

from PIL import Image, ImageDraw

import build_chest2 as B

W, TOP, c, mix = B.W, B.TOP, B.c, B.mix
B.GLYPHS.update({
 "G": ".####. ##..## ##.... ##.### ##..## ##..## .####.", "-": "..... ..... ..... ##### ##### ..... .....",
 "Ö": B.GLYPHS["O"], "Y": "##..## ##..## ##..## .####. ..##.. ..##.. ..##..",
})
KLEIN = {"G": ".####...#.###..#.###", "M": "#...###.###.#.##...##...#", "A": ".##.#..######..##..#", "B": "###.#..####.#..####.", "C": ".####...#...#....###", "D": "###.#..##..##..####.",
 "E": "#####...###.#...####", "F": "#####...###.#...#...", "H": "#..##..######..##..#", "I": "#####", "K": "#..##.#.##..#.#.#..#",
 "L": "#...#...#...#...####", "N": "#..###.##.###..##..#", "O": ".##.#..##..##..#.##.", "P": "###.#..####.#...#...",
 "R": "###.#..####.#.#.#..#", "S": ".####....##....####.", "T": "###.#..#..#..#.", "U": "#..##..##..##..#.##.",
 "V": "#..##..##..#.##..##.", "W": "#...##...##.#.##.#.#.#.#.", "Y": "#.##.#.#..#..#.", " ": ".........."}

def klein(im, text, xm, y, col):
    gl = [(KLEIN[z], len(KLEIN[z]) // 5) for z in text]
    x = xm - (sum(w + 1 for _, w in gl) - 1) // 2
    for g, w in gl:
        for i, p in enumerate(g):
            if p == "#":
                im.putpixel((x + i % w, y + i // w + 1), c("060A16"))
        x += w + 1
    x = xm - (sum(w + 1 for _, w in gl) - 1) // 2
    for g, w in gl:
        for i, p in enumerate(g):
            if p == "#": im.putpixel((x + i % w, y + i // w), mix(c("FFFFFF"), c(col), .15 + .16 * (i // w)))
        x += w + 1

def raute(d, m, akzent, x0=12, x1=W - 13, mitte=True):
    k = c("060A16")
    for x in range(x0, x1 + 1):
        t = 1 - abs(x - 87.5) / 76
        d.point((x, m - 1), fill=mix(c("16203F"), c(akzent), max(0, min(1, t * 1.1)) * .75))
        d.point((x, m), fill=mix(c("131C38"), k, max(0, min(1, t * 2))))
    if mitte:
        for j, w in enumerate((0, 1, 2, 3, 2, 1, 0)): d.line((87 - w, m - 4 + j, 88 + w, m - 4 + j), fill=k)
        for j, w in enumerate((0, 1, 2, 1, 0)):
            d.line((87 - w, m - 3 + j, 88 + w, m - 3 + j), fill=mix(c("FFFFFF"), c(akzent), .35 + j * .16) if j < 4 else mix(c(akzent), k, .4))

def goldfeld(d, x, y):
    """Einzelnes Item-Feld mit Goldrand (Ware)."""
    d.rectangle((x - 3, y - 3, x + 20, y + 20), fill=c("1A0E04"))
    for i, h in ((2, "E8A52C"), (1, "8E5212")):
        d.rectangle((x - i, y - i, x + 17 + i, y + 17 + i), fill=c(h))
    d.line((x - 2, y - 2, x + 19, y - 2), fill=c("FFE08A")); d.line((x - 2, y - 2, x - 2, y + 19), fill=c("FFD060"))
    for p in ((x - 3, y - 3), (x + 20, y - 3), (x - 3, y + 20), (x + 20, y + 20)): d.point(p, fill=c("101832"))
    B.feld(d, x, y)

def platte(d, x0, y0, x1, y1, col):
    """Farbige Fläche hinter einem großen Knopf."""
    k = c("060A16")
    d.rectangle((x0, y0, x1, y1), fill=k)
    B.verlauf(d, x0 + 1, y0 + 1, x1 - 1, y1 - 1, *[ "%02X%02X%02X" % mix(c("16203F"), c(col), t)[:3] for t in (.38, .14)])
    B.rund(d, x0 + 1, y0 + 1, x1 - 1, y1 - 1, mix(c("16203F"), c(col), .75))
    d.line((x0 + 2, y0 + 1, x1 - 2, y0 + 1), fill=mix(c(col), c("FFFFFF"), .35))
    for p in ((x0, y0), (x1, y0), (x0, y1), (x1, y1), (x0 + 1, y0 + 1), (x1 - 1, y0 + 1), (x0 + 1, y1 - 1), (x1 - 1, y1 - 1)): d.point(p, fill=k)

def fenster(reihen, titel, akzent, leiste=True, felder=None, teile=None, tabs=False):
    """felder = Anzahl Item-Felder (None = keine)."""
    h = 114 + 18 * reihen; o = TOP; inv = 17 + 18 * reihen; k, linie = c("060A16"), c("4A64A4")
    im = Image.new("RGBA", (W, h + TOP), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    B.verlauf(d, 1, o + 1, W - 2, o + inv + 1, "1B2850", "101832"); B.verlauf(d, 1, o + inv + 2, W - 2, o + h - 2, "8493B6", "65759A")
    B.rund(d, 0, o, W - 1, o + h - 1, k); B.rund(d, 1, o + 1, W - 2, o + h - 2, linie)
    d.line((3, o + 2, W - 4, o + 2), fill=c("2C3E74"))
    d.line((2, o + inv + 1, W - 3, o + inv + 1), fill=k); d.line((2, o + inv + 2, W - 3, o + inv + 2), fill=c("B4C2DE"))
    if felder:
        ir = reihen - (1 if leiste else 0)
        d.rectangle((5, o + 15, W - 6, o + 17 + 18 * ir), fill=k); B.rund(d, 5, o + 15, W - 6, o + 18 + 18 * ir, linie)
        for i in range(ir * 9):
            x, y = 7 + 18 * (i % 9), o + 17 + 18 * (i // 9)
            if i < felder: B.feld(d, x, y)
        if felder < ir * 9:                       # fester Beschlag statt Feldern, die es nicht gibt
            x0, y0 = 7 + 18 * (felder % 9), o + 17 + 18 * (ir - 1)
            B.verlauf(d, x0, y0, W - 8, y0 + 17, "2A3A6C", "18234A"); B.rund(d, x0, y0, W - 8, y0 + 17, c("4A64A4"), 0)
            d.line((x0, y0 + 17, W - 8, y0 + 17), fill=c("0A1024")); d.line((W - 8, y0, W - 8, y0 + 17), fill=c("0A1024"))
            for px in (x0 + 3, W - 12):
                for py in (y0 + 3, y0 + 13): d.point((px, py), fill=c("FFD060")); d.point((px + 1, py), fill=c("B06A18")); d.point((px, py + 1), fill=c("B06A18")); d.point((px + 1, py + 1), fill=c("6E3E10"))
            m = (x0 + W - 8) // 2; ym = y0 + 8
            for j, w in enumerate((0, 1, 2, 3, 2, 1, 0)): d.line((m - w, ym - 3 + j, m + 1 + w, ym - 3 + j), fill=k)
            for j, w in enumerate((0, 1, 2, 1, 0)): d.line((m - w, ym - 2 + j, m + 1 + w, ym - 2 + j), fill=mix(c("FFFFFF"), c(akzent), .35 + j * .16) if j < 4 else mix(c(akzent), k, .4))
        if tabs:                                  # erste Reihe = Reiter in der Akzentfarbe
            for s in range(9):
                x, y = 7 + 18 * s, o + 17
                B.verlauf(d, x, y, x + 17, y + 17, "3A2A66", "20193F"); d.line((x, y, x + 17, y), fill=c("7A58B8")); d.line((x, y, x, y + 17), fill=c("5A4290")); d.line((x + 17, y + 1, x + 17, y + 17), fill=c("0E0A20"))
            d.line((6, o + 34, W - 7, o + 34), fill=c("D0A0FF")); d.line((6, o + 35, W - 7, o + 35), fill=k)
        d.line((6, o + 16, W - 7, o + 16), fill=k)
    if teile: teile(im, d, o)
    if leiste:
        ly = o + 17 + 18 * (reihen - 1)
        d.rectangle((5, ly - 1, W - 6, ly + 17), fill=k); B.verlauf(d, 6, ly, W - 7, ly + 17, "22325F", "162247")
        d.line((6, ly, W - 7, ly), fill=linie); B.rund(d, 5, ly - 1, W - 6, ly + 18, k)
        for s in range(1, 9):
            d.line((6 + 18 * s, ly + 4, 6 + 18 * s, ly + 13), fill=c("111A38")); d.line((7 + 18 * s, ly + 4, 7 + 18 * s, ly + 13), fill=c("30437A"))
    d.line((2, o + inv + 1, W - 3, o + inv + 1), fill=k)
    for r in range(3):
        for s in range(9): B.feld(d, 7 + 18 * s, o + 30 + 18 * reihen + 18 * r, False)
    for s in range(9): B.feld(d, 7 + 18 * s, o + 88 + 18 * reihen, False)
    for x, y, a, b in ((0, o, 1, 1), (W - 1, o, -1, 1), (0, o + h - 1, 1, -1), (W - 1, o + h - 1, -1, -1)): B.ecke(im, x, y, a, b)
    x0, x1, y1 = 30, W - 31, 24                   # Titelschild
    B.verlauf(d, x0 + 1, 1, x1 - 1, y1 - 1, "2A3B72", "121B3A"); B.rund(d, x0, 0, x1, y1, c("1A0E04"), 2)
    d.point([(x0 + 1, 1), (x1 - 1, 1), (x0 + 1, y1 - 1), (x1 - 1, y1 - 1)], fill=c("1A0E04"))
    d.line((x0 + 2, 1, x1 - 2, 1), fill=c("FFE08A")); d.line((x0 + 1, 2, x0 + 1, y1 - 2), fill=c("F2B436"))
    d.line((x1 - 1, 2, x1 - 1, y1 - 2), fill=c("C87A1A")); d.line((x0 + 2, y1 - 1, x1 - 2, y1 - 1), fill=c("A85E14"))
    B.rund(d, x0 + 2, 2, x1 - 2, y1 - 2, c("0A1024"), 0)
    for sx in (x0 + 7, x1 - 7):
        for i, j in ((0, -2), (-1, -1), (0, -1), (1, -1), (-2, 0), (-1, 0), (0, 0), (1, 0), (2, 0), (-1, 1), (0, 1), (1, 1), (0, 2)):
            im.putpixel((sx + i, 12 + j), mix(c("FFFFFF"), c(akzent), .25) if (i, j) in ((-1, -1), (0, -1), (-1, 0)) else c(akzent) if i + j < 1 else mix(c(akzent), k, .45))
    B.titel(im, titel, W // 2, 9)
    if "Ö" in titel:                              # Punkte über dem O
        x = W // 2 - (sum(len(B.GLYPHS[z].split()[0]) + 1 for z in titel) - 1) // 2 + sum(len(B.GLYPHS[z].split()[0]) + 1 for z in titel[:titel.index("Ö")])
        d.rectangle((x, 5, x + 5, 8), fill=c("1C1008"))
        for q in (x + 1, x + 4): d.line((q, 6, q, 7), fill=c("FFFBE8"))
    return im

def knopffeld(d, x, y, col):
    d.rectangle((x - 2, y - 2, x + 19, y + 19), fill=c("060A16")); d.rectangle((x - 1, y - 1, x + 18, y + 18), fill=mix(c("16203F"), c(col), .8))
    d.line((x - 1, y - 1, x + 18, y - 1), fill=mix(c(col), c("FFFFFF"), .5)); d.rectangle((x, y, x + 17, y + 17), fill=mix(c("060A16"), c(col), .18))

def kunde(a, b):
    def t(im, d, o):
        y = o + 15
        for x0, col, txt in ((6, "4FD890", a), (115, "FF8A6A", b)):
            platte(d, x0, y, x0 + 54, y + 57, col)
            knopffeld(d, x0 + 19, o + 35, col); klein(im, txt, x0 + 28, y + 9, col)
        # Ware in der Mitte, Pfeile: links bekommt der Kunde die Ware, rechts gibt er sie ab
        goldfeld(d, 79, o + 35)
        for x, s, col in ((68, -1, "4FD890"), (107, 1, "FF8A6A")):
            for i in range(4):
                h = 3 - i; xx = x + s * i
                d.line((xx, o + 44 - h - 1, xx, o + 44 + h + 1), fill=c("060A16"))
                d.line((xx, o + 44 - h, xx, o + 44 + h), fill=mix(c("FFFFFF"), c(col), .45 + i * .15))
        raute(d, o + 23, "4FD890", 68, 107); raute(d, o + 66, "4FD890", 68, 107)
    return t

def chef(menge, texte):
    def t(im, d, o):
        raute(d, o + 26, "4FD890", 48, 72, False); raute(d, o + 26, "4FD890", 103, 127, False)
        goldfeld(d, 79, o + 17); knopffeld(d, 25, o + 17, "5CB8FF"); knopffeld(d, 133, o + 17, "FF5A5A")
        klein(im, menge, 88, o + 44, "8FB4F0")
        d.rectangle((23, o + 51, 152, o + 72), fill=c("060A16")); B.rund(d, 23, o + 51, 152, o + 72, c("4A64A4"))
        for s in range(1, 8):
            if s != 4: B.feld(d, 7 + 18 * s, o + 53)
        B.verlauf(d, 79, o + 53, 96, o + 70, "22325F", "162247")
        for j, w in enumerate((0, 1, 2, 1, 0)): d.line((87 - w, o + 60 + j, 88 + w, o + 60 + j), fill=mix(c("FFFFFF"), c("4FD890"), .35 + j * .16) if j < 4 else mix(c("4FD890"), c("060A16"), .4))
        for i, (txt, col) in enumerate(zip(texte, ("4FD890", "FFC23C", "FF8A6A"))):
            x0 = 6 + 55 * i - (i == 2)
            platte(d, x0, o + 76, x0 + 54, o + 124, col); klein(im, txt, 34 + 54 * i, o + 80, col); knopffeld(d, 25 + 54 * i, o + 89, col)
    return t

# Reihenfolge wie ChestBg.WINDOWS; der Rucksack hat ein Bild je Größe (1 bis 6 Reihen). Wert: Reihen, Zeichenfunktion
FENSTER = {
    "enderchest": (6, lambda en: fenster(6, "ENDER CHEST" if en else "ENDERCHEST", "3FE0C0", felder=45)),
    "teamlager": (4, lambda en: fenster(4, "TEAM STORAGE" if en else "TEAM-LAGER", "5CB8FF", felder=27)),
    "totenkiste": (6, lambda en: fenster(6, "GRAVE CHEST" if en else "TOTENKISTE", "FF6A5A", felder=41)),
    "laden": (3, lambda en: fenster(3, "SHOP" if en else "LADEN", "4FD890", leiste=False,
                                    teile=kunde(*(("BUY", "SELL") if en else ("KAUFEN", "VERKAUFEN"))))),
    "dein_laden": (6, lambda en: fenster(6, "YOUR SHOP" if en else "DEIN LADEN", "4FD890", leiste=False, teile=chef(
        "AMOUNT PER TRADE" if en else "MENGE PRO HANDEL",
        ("SELL PRICE", "CASH", "BUY PRICE") if en else ("VERKAUF", "KASSE", "ANKAUF")))),
    "koepfe": (6, lambda en: fenster(6, "HEADS" if en else "KÖPFE", "B47CF2", felder=45, tabs=True)),
}
for _r in range(1, 7):
    FENSTER["rucksack%d" % _r] = (_r, lambda en, r=_r: fenster(r, "BACKPACK" if en else "RUCKSACK", "FFA24C", leiste=False, felder=9 * r))


def build(out):
    tex = os.path.join(out, "assets/kuby/textures/gui/chest")
    font = os.path.join(out, "assets/kuby/font/chest.json")
    with open(font, encoding="utf-8") as f:
        data = json.load(f)
    erste = 0xE100 + 2 * len(B.FENSTER)
    for i, (name, (reihen, malen)) in enumerate(FENSTER.items()):
        for en in (0, 1):
            datei = "neu_%s_%s.png" % (name, "en" if en else "de")
            im = malen(bool(en))
            assert im.size == (W, 114 + 18 * reihen + TOP), name
            im.save(os.path.join(tex, datei))
            data["providers"].append({"type": "bitmap", "file": "kuby:gui/chest/" + datei, "height": im.height,
                                      "ascent": 13 + TOP, "chars": [chr(erste + 2 * i + en)]})
    with open(font, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=True, separators=(",", ":"))
    return list(FENSTER)


if __name__ == "__main__":
    import sys
    print("ok Lager und Läden:", ", ".join(build(sys.argv[1])))
