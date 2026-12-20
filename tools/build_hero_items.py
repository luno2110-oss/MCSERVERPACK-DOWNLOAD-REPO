"""Herobrine-Beute (Luca 20.12.2026, Hero-Icons-V6-Claude.zip): vier finale 16-px-Texturen, bytegenau übernommen.

Quelle: tools/assets/hero_items/<name>.png (nicht nachzeichnen, nicht skalieren).
Ziel im Pack (eigener Ordner, keine Überschneidung mit anderen Einträgen):
  kuby:hero/<name>             Item-Modell (items/hero), vom Plugin per item_model gesetzt (KubySMP HeroItems)
  kuby:item/hero/<name>        flaches Modell (item/generated) und Textur
Aufruf: python3 tools/build_hero_items.py [pack]
"""
import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "assets", "hero_items")
ITEMS = ("hero_ingot", "spectrical_orb", "heronite_stick", "spectrical_upgrade_template")


def write(out):
    idir = os.path.join(out, "assets/kuby/items/hero")
    mdir = os.path.join(out, "assets/kuby/models/item/hero")
    tdir = os.path.join(out, "assets/kuby/textures/item/hero")
    for d in (idir, mdir, tdir):
        os.makedirs(d, exist_ok=True)
    for name in ITEMS:
        shutil.copyfile(os.path.join(SRC, name + ".png"), os.path.join(tdir, name + ".png"))
        with open(os.path.join(mdir, name + ".json"), "w", encoding="utf-8") as fh:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "kuby:item/hero/" + name}}, fh,
                      indent=2)
        with open(os.path.join(idir, name + ".json"), "w", encoding="utf-8") as fh:
            json.dump({"model": {"type": "minecraft:model", "model": "kuby:item/hero/" + name}}, fh, indent=2)
    return len(ITEMS)


if __name__ == "__main__":
    print("ok Hero-Items:", write(sys.argv[1] if len(sys.argv) > 1 else "resourcepack/KubyUI"))
