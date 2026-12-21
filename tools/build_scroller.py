#!/usr/bin/env python3
"""Eigener Scrollbalken für alle Dialog-Fenster (v2.07, Wunsch des Besitzers „das Scrollwheel ist immer noch wie sonst“).

Überschreibt die Vanilla-Sprites widget/scroller (Griff) und widget/scroller_background (Schiene), beide 6 x 32 mit
9-Slice wie in Vanilla. Farben aus dem goldenen Knopf (build_buttons, tools/assets/vanilla_ui/button_ref.png):
- Griff: Goldstab mit dunkler Kontur, Licht links (hell), Schatten rechts (dunkel), oben und unten eine Kappe; die Mitte
  wiederholt sich (stretch_inner aus) mit einer Kerbe alle 4 px, so liest er sich als Griff wie ein Zahnrad-Holz
- Schiene: tiefes Braun mit Innenschatten oben links, dunkle Kontur
Bauen (aus tools/build_ui_pack.py): write(<pack>)
"""
import json
import os

from PIL import Image

INK = (48, 32, 9)
GOLD_HI = (234, 206, 126)
GOLD_LIGHT = (234, 184, 53)
GOLD = (225, 153, 33)
GOLD_DARK = (183, 112, 14)
GOLD_DEEP = (112, 68, 7)
TRACK = (34, 24, 12)
TRACK_SHADOW = (22, 15, 7)
TRACK_EDGE = (58, 42, 20)
W, H = 6, 32
CAP = 3
# 9-Slice-Ränder je Seite. Seit 1.21.x lehnt der Client einen Sprite ohne Mitte ab („Nine-sliced texture has no
# horizontal center slice: 3 + 3 >= 6“) und zeichnet dann die lila-schwarze Fehltextur. Darum links/rechts nur 2 px
# (Kontur + Licht bzw. Schatten + Kontur), oben die Kappe (3), unten 5, damit die Mitte (Zeilen 3..26) genau
# 6 Kerben-Perioden zu 4 px hat und sich nahtlos wiederholt.
HANDLE_BORDER = {"left": 2, "top": CAP, "right": 2, "bottom": 5}
TRACK_BORDER = 2


def handle():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    for y in range(H):
        for x in range(W):
            if x in (0, W - 1) or y in (0, H - 1):
                px[x, y] = INK + (255,)
                continue
            # Spalten: Licht links, Mitte Gold, rechts Schatten
            col = {1: GOLD_LIGHT, 2: GOLD, 3: GOLD, 4: GOLD_DARK}[x]
            if y == 1:
                col = GOLD_HI if x < 4 else GOLD_LIGHT        # Kappe oben: Glanz
            elif y == H - 2:
                col = GOLD_DEEP                               # Kappe unten: Schatten
            elif CAP <= y < H - CAP and (y - CAP) % 4 == 3 and 1 < x < 4:
                col = GOLD_DARK                               # Kerbe alle 4 px (wiederholt sich beim Strecken)
            elif CAP <= y < H - CAP and (y - CAP) % 4 == 0 and 1 < x < 4:
                col = GOLD_LIGHT                              # Licht über der Kerbe
            px[x, y] = col + (255,)
    # Glanzpunkt oben links (einmal, nicht in der Wiederholung)
    px[1, 1] = (250, 236, 190, 255)
    return img


def track():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    for y in range(H):
        for x in range(W):
            if x in (0, W - 1) or y in (0, H - 1):
                px[x, y] = INK + (255,)
            elif x == 1 or y == 1:
                px[x, y] = TRACK_SHADOW + (255,)               # Innenschatten oben links
            elif x == W - 2:
                px[x, y] = TRACK_EDGE + (255,)                 # Lichtkante rechts
            else:
                px[x, y] = TRACK + (255,)
    return img


def write(pack):
    d = os.path.join(pack, "assets", "minecraft", "textures", "gui", "sprites", "widget")
    os.makedirs(d, exist_ok=True)
    for name, img, border in (("scroller", handle(), HANDLE_BORDER), ("scroller_background", track(), TRACK_BORDER)):
        b = border if isinstance(border, dict) else {"left": border, "top": border, "right": border, "bottom": border}
        assert b["left"] + b["right"] < W and b["top"] + b["bottom"] < H, f"9-Slice ohne Mitte: {name} {b}"
        img.save(os.path.join(d, name + ".png"))
        meta = {"gui": {"scaling": {"type": "nine_slice", "width": W, "height": H, "border": border,
                                    "stretch_inner": False}}}
        with open(os.path.join(d, name + ".png.mcmeta"), "w") as f:
            json.dump(meta, f, indent=2)
    print("ok Scrollbalken (widget/scroller, widget/scroller_background)")


if __name__ == "__main__":
    import sys
    write(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "resourcepack", "KubyUI"))
