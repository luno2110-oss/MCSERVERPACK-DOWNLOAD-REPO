#!/usr/bin/env python3
"""Bilder für das Losbude-Fenster (Präfix lb_, build_jewelshop.SETS): die Lose und Symbole aus den Casino-Texturen.

- lb_los_bronze, lb_los_silber, lb_los_gold: die 16-px-Lose, doppelt (32 x 32, ohne Glätten)
- lb_cherry, lb_lemon, lb_bell, lb_star, lb_seven: die Slot-Symbole (32 x 32)
- lb_cover: verdecktes Rubbelfeld (das 16-px-Feld doppelt)
Quelle: resourcepack/KubyUI/assets/kuby/textures/item/casino/. Ziel: tools/assets/losbude/art_<name>.png.
"""
import os

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "..", "resourcepack", "KubyUI", "assets", "kuby", "textures", "item", "casino")
OUT = os.path.join(HERE, "assets", "losbude")

PARTS = {"los_bronze": "los_bronze", "los_silber": "los_silber", "los_gold": "los_gold", "cover": "los_feld",
         "cherry": "slot_cherry", "lemon": "slot_lemon", "bell": "slot_bell", "star": "slot_star", "seven": "slot_seven"}


def build():
    os.makedirs(OUT, exist_ok=True)
    for name, src in PARTS.items():
        im = Image.open(os.path.join(SRC, src + ".png")).convert("RGBA")
        if im.width < 32:
            im = im.resize((im.width * 2, im.height * 2), Image.NEAREST)
        im.save(os.path.join(OUT, "art_" + name + ".png"))  # Sprite LB_<NAME>
    return len(PARTS)


if __name__ == "__main__":
    print(build(), "Bilder in", OUT)
