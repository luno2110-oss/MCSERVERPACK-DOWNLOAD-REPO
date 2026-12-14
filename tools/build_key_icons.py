"""Kisten-Schlüssel von GPT (Luca 14.12.2026, Kuby-Keys.zip): 20 Schlüssel-Icons, je Kisten-Modell eins.

Quelle: tools/assets/keys_gpt/<name>_key.png (64 x 64, unverändert aus PNG-64 des Zips; Design nicht nachzeichnen).
Ziel im Pack (wie im Zip, eigener Ordner, keine Überschneidung mit kuby:crate/<element>_key):
  kuby:keys/<name>_key                 Item-Modell (items/keys), für das Item im Inventar, in der Hand, beim Öffnen
  kuby:item/keys/<name>_key            Modell (item/generated) und Textur
Für die Menüs (Dialog-Kit) kommen dieselben 64-px-Bilder als Icons KEY_<NAME> in die Schrift (build_kit hires_icons):
bei GUI-Größe 4 zeigt ein 16-px-Icon das Bild 1:1.
Zuordnung Kiste -> Schlüssel im Plugin: Schlüssel des Kisten-Modells (CrateService.keyModelOf), item_model.json im
Quellordner ist die Liste von GPT. astro und frost haben (noch) keine eigene Kiste, sind aber im Pack und per
crates.<modus>.<id>.schluessel wählbar.
Aufruf: python3 tools/build_key_icons.py [pack]
"""
import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "assets", "keys_gpt")
# Reihenfolge = Reihenfolge der Kit-Icons (neue Schlüssel immer hinten anhängen)
KEYS = ("dragon", "chronos", "royal", "sakura", "astro", "frost", "kitsune", "abyss", "honey", "phantom", "grove",
        "phoenix", "yule", "earth", "fire", "water", "wind", "pink_green", "purple_light_purple", "red_golden")


def write(out):
    idir = os.path.join(out, "assets/kuby/items/keys")
    mdir = os.path.join(out, "assets/kuby/models/item/keys")
    tdir = os.path.join(out, "assets/kuby/textures/item/keys")
    for d in (idir, mdir, tdir):
        os.makedirs(d, exist_ok=True)
    for name in KEYS:
        base = name + "_key"
        shutil.copyfile(os.path.join(SRC, base + ".png"), os.path.join(tdir, base + ".png"))
        with open(os.path.join(mdir, base + ".json"), "w", encoding="utf-8") as fh:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "kuby:item/keys/" + base}}, fh,
                      indent=2)
        with open(os.path.join(idir, base + ".json"), "w", encoding="utf-8") as fh:
            json.dump({"model": {"type": "minecraft:model", "model": "kuby:item/keys/" + base}}, fh, indent=2)
    return len(KEYS)


def icons():
    """[(Icon-Name, Bild 64 x 64)] für build_kit (hires_icons): KEY_DRAGON, KEY_CHRONOS ..."""
    from PIL import Image
    out = []
    for name in KEYS:
        img = Image.open(os.path.join(SRC, name + "_key.png")).convert("RGBA")
        assert img.size == (64, 64), name + ": Schlüssel-Bild muss 64 x 64 sein"
        out.append(("key_" + name, img))
    return out


if __name__ == "__main__":
    target = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "resourcepack", "KubyUI")
    print("Schlüssel-Modelle:", write(target))
