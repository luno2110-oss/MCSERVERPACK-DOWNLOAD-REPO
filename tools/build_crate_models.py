"""Elemental-Kisten (Erde, Feuer, Wasser, Wind) und ihre Schlüssel als Item-Modelle ins Pack (Besitzer 11.12.).

Quelle: tools/assets/crates_elemental (Modelle und Texturen aus dem gekauften Elemental-Crates-Pack, Fassung 1.21.4+;
die .bbmodel-Dateien mit den Animationen liegen für später in bbmodel/). Ziel im Pack:
  kuby:crate/<element>_block  (Kiste, auf einer ItemDisplay über dem unsichtbaren Kisten-Block)
  kuby:crate/<element>_key    (Schlüssel)
Aufruf: python3 tools/build_crate_models.py [pack]
"""
import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "assets", "crates_elemental")
ELEMENTS = ("earth", "fire", "water", "wind")
# Zweite Reihe (Besitzer 12.12., aus .bbmodel umgewandelt mit tools/bbmodel_to_java.py, fertig in crates_series):
# Vote grün, Keyall rot-gold, Kosmetik lila
SERIES_SRC = os.path.join(HERE, "assets", "crates_series")
SERIES = ("pink_green", "red_golden", "purple_light_purple")
# Kisten V5 von Luca (13.12., Kuby-V5.zip), nur die Kiste (kein Schlüssel). Umgewandelt mit tools/bbmodel_to_java.py,
# das die Gruppen-Drehungen einrechnet und freie Winkel nutzt (geht erst ab Minecraft 1.21.11).
V5_SRC = os.path.join(HERE, "assets", "crates_v5")
V5 = ("sakura", "dragon", "royal", "chronos")
# Kisten VII von Luca (13.12., Kuby-Seven.zip, „Hier sind die 7 Crates“) für die sieben Kisten ohne eigenes Modell
# (SMP Vote, Keyall, Selten, Episch, Spawner; Skyblock Vote, Legendär). Umgewandelt wie V5.
V7_SRC = os.path.join(HERE, "assets", "crates_v7")
V7 = ("kitsune", "abyss", "honey", "phantom", "grove", "phoenix", "yule")


def write(out):
    mdir = os.path.join(out, "assets/kuby/models/crate")
    tdir = os.path.join(out, "assets/kuby/textures/item/crate")
    idir = os.path.join(out, "assets/kuby/items/crate")
    for d in (mdir, tdir, idir):
        os.makedirs(d, exist_ok=True)
    n = 0
    for el in ELEMENTS:
        for part in ("block", "key"):
            src = "%s_crate_%s" % (el, part)
            with open(os.path.join(SRC, "models", src + ".json"), encoding="utf-8") as fh:
                m = json.load(fh)
            tex = m.get("textures", {})
            for k, v in list(tex.items()):
                name = v.split("/")[-1].split(":")[-1]
                tex[k] = "kuby:item/crate/" + name
            if tex:
                # ohne "particle" meldet der Client bei jedem Laden „Missing texture references“
                tex.setdefault("particle", next(iter(tex.values())))
            with open(os.path.join(mdir, "%s_%s.json" % (el, part)), "w", encoding="utf-8") as fh:
                json.dump(m, fh, separators=(",", ":"))
            shutil.copyfile(os.path.join(SRC, "textures", src + ".png"), os.path.join(tdir, src + ".png"))
            with open(os.path.join(idir, "%s_%s.json" % (el, part)), "w", encoding="utf-8") as fh:
                json.dump({"model": {"type": "minecraft:model", "model": "kuby:crate/%s_%s" % (el, part)}}, fh)
            n += 1
    for name in SERIES:
        for part in ("block", "key"):
            base = "%s_%s" % (name, part)
            shutil.copyfile(os.path.join(SERIES_SRC, base + ".json"), os.path.join(mdir, base + ".json"))
            shutil.copyfile(os.path.join(SERIES_SRC, base + ".png"), os.path.join(tdir, base + ".png"))
            with open(os.path.join(idir, base + ".json"), "w", encoding="utf-8") as fh:
                json.dump({"model": {"type": "minecraft:model", "model": "kuby:crate/" + base}}, fh)
            n += 1
    for src_dir, name in [(V5_SRC, x) for x in V5] + [(V7_SRC, x) for x in V7]:
        base = name + "_block"
        shutil.copyfile(os.path.join(src_dir, base + ".json"), os.path.join(mdir, base + ".json"))
        shutil.copyfile(os.path.join(src_dir, base + ".png"), os.path.join(tdir, base + ".png"))
        with open(os.path.join(idir, base + ".json"), "w", encoding="utf-8") as fh:
            json.dump({"model": {"type": "minecraft:model", "model": "kuby:crate/" + base}}, fh)
        n += 1
    return n


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "resourcepack", "KubyUI")
    print("Kisten-Modelle:", write(out))
