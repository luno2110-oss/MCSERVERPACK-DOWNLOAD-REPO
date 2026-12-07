#!/usr/bin/env python3
"""Schrift für den Vorhang der Öffnen-Animation (v2.07): ein TrueType-Font mit 75 Zeichen aus Pixel-Quadraten.

Warum TrueType: der Client zeichnet die Menüs ohne Tiefentest und sortiert alle Text-Glyphen nach Pipeline und dann nach
Textur (zufällige Reihenfolge je Sitzung). Ein Sprite-Vorhang liegt so mal über, mal unter einzelnen Teilen. TrueType-
Zeichen sind Graustufen-Glyphen und laufen über die Pipeline gui_text_intensity, die erst nach allen normalen
Text-Glyphen kommt: der Vorhang liegt damit sicher über dem ganzen Menü.

Jedes Zeichen ist 14 x 16 Raster-Pixel groß (Schrift-Größe 8, Oversample 2: 7 x 8 Pixel im Menü, Vorschub 8):
- Zeile 0: Kennung (Bitmuster SIGNATURE), damit der Shader nur dieses Zeichen als Vorhang nimmt
- Zeile 1: Spalten 1-2 Art (0 = normal 8 Ticks, 1 = Zeitlupe 80 Ticks, 2 = stehend), Spalten 3-9 Wert (7 Bit, höchstes
  zuerst): Startzeit Bits 10-14 (Art 0, 1) oder Fortschritt in Prozent (Art 2)
- Zeile 15, Spalte 0: gesetzt (damit die Glyphe immer volle 16 Zeilen hoch ist)
Zeichen: U+E000+v normal, U+E020+v Zeitlupe, U+E040+n stehend (n Zehntel).

Ergebnis: tools/assets/fx/curtain.ttf (build_fx.py kopiert sie als kuby:font/curtain.ttf ins Pack). Braucht fontTools.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "assets", "fx", "curtain.ttf")
SIGNATURE = [1, 0, 1, 1, 0, 0, 1, 0, 1, 1, 1, 0, 0, 1]
W, H, UNIT = 14, 16, 64          # 16 Raster-Pixel je Geviert, 1024 Einheiten je Geviert
BASE = 14                         # Grundlinie unter Zeile 13 (Oberkante 14 Pixel über der Grundlinie)


def pattern(kind, value):
    rows = [[0] * W for _ in range(H)]
    rows[0] = list(SIGNATURE)
    rows[1][0] = 1
    rows[1][1] = (kind >> 1) & 1
    rows[1][2] = kind & 1
    for i in range(7):
        rows[1][3 + i] = (value >> (6 - i)) & 1
    rows[H - 1][0] = 1
    return rows


def chars():
    out = {}
    for v in range(32):
        out[0xE000 + v] = pattern(0, v)
        out[0xE020 + v] = pattern(1, v)
    for n in range(11):
        out[0xE040 + n] = pattern(2, n * 10)
    return out


def build(path=OUT):
    from fontTools.fontBuilder import FontBuilder
    from fontTools.pens.ttGlyphPen import TTGlyphPen

    cmap, glyphs, metrics = {}, {}, {}
    order = [".notdef"]
    pen = TTGlyphPen(None)
    glyphs[".notdef"] = pen.glyph()
    metrics[".notdef"] = (1024, 0)
    for cp, rows in sorted(chars().items()):
        name = "uni%04X" % cp
        order.append(name)
        cmap[cp] = name
        pen = TTGlyphPen(None)
        for r, row in enumerate(rows):
            c = 0
            while c < W:
                if not row[c]:
                    c += 1
                    continue
                e = c
                while e < W and row[e]:
                    e += 1
                x0, x1 = c * UNIT, e * UNIT
                y1, y0 = (BASE - r) * UNIT, (BASE - r - 1) * UNIT
                # TrueType: Außenkontur im Uhrzeigersinn
                pen.moveTo((x0, y0))
                pen.lineTo((x0, y1))
                pen.lineTo((x1, y1))
                pen.lineTo((x1, y0))
                pen.closePath()
                c = e
        glyphs[name] = pen.glyph()
        metrics[name] = (1024, 0)
    fb = FontBuilder(1024, isTTF=True)
    fb.setupGlyphOrder(order)
    fb.setupCharacterMap(cmap)
    fb.setupGlyf(glyphs)
    fb.setupHorizontalMetrics(metrics)
    fb.setupHorizontalHeader(ascent=BASE * UNIT, descent=-(H - BASE) * UNIT)
    fb.setupNameTable({"familyName": "KubyCurtain", "styleName": "Regular"})
    fb.setupOS2(sTypoAscender=BASE * UNIT, sTypoDescender=-(H - BASE) * UNIT, usWinAscent=BASE * UNIT,
                usWinDescent=(H - BASE) * UNIT)
    fb.setupPost()
    os.makedirs(os.path.dirname(path), exist_ok=True)
    fb.save(path)
    return path


if __name__ == "__main__":
    print(build(sys.argv[1] if len(sys.argv) > 1 else OUT))
