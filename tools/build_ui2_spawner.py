#!/usr/bin/env python3
"""UI 2.0: Spawner mit glimmenden Käfigen und bewegter Kristallmine (Archiv „Kuby-Spawner-Claude“, ChatGPT Astra, 25.12.2026).

Anders als die übrigen Bewegungen liegen hier keine Bildfolgen im Pack: der Text-Shader berechnet Glut, Funken, Wasser, Flamme,
Laternen, Fernlore und Kristalle laufend aus der Uhr des Clients (GameTime), Zeile für Zeile nach ui/glut.js und ui/mine.js des
Archivs (Arten 8 und 9 in tools/fx_shaders/rendertype_text.fsh). Ins Pack kommen nur die Einzelteile als Sprites block/fx/spw/:
- g<Nummer>: Käfig (dunkle Stufe), helle Stufe, Maske. Nummern: Qualität * 26 + Tier, 104 Titel, 105 Zähler. Kennung 200 + Platz.
- h<Nummer>: Mine (0: mine_90, 1: mine_63, 2: mine_51), darunter Lichtkarte, Laternen, Lore. Kennung 216 + Streifen (die Streifen
  sind die Reihen des Standbilds „spawner/mine_…“, damit Texte darüber und der Rahmen darunter bleiben).

    python3 tools/build_ui2_spawner.py resourcepack/KubyUI          Sprites und ui/SpawnerArt.java
    python3 tools/build_ui2_spawner.py uebernehmen <Archiv> <Ausgabe von mine/ausgabe.py>     nach einem neuen Entwurf
"""
import os
import shutil
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_ui2_jshop as J  # noqa: E402
import build_ui2_menu as M  # noqa: E402

SRC = os.path.join(J.ROOT, "tools", "assets", "ui2", "spawner")
JAVA = os.path.join(os.path.dirname(J.JAVA), "SpawnerArt.java")
MINEN = [("mine_90", 0, 640), ("mine_63", 40, 480), ("mine_51", 58, 352)]
# Fernlore: x, y, Breite, Höhe, Farbe um den Schienenpunkt (viaduct in ui/mine.js)
LORE = [(-6, -6, 12, 4, "1c1732"), (-5, -2, 10, 1, "30243e"), (-4, -1, 2, 2, "121430"), (3, -1, 2, 2, "121430"), (-4, -8, 3, 2, "264e7a"),
        (-2, -9, 3, 3, "3777a3"), (2, -8, 2, 2, "3a719a"), (-1, -9, 1, 1, "70a5bb"), (-7, -6, 14, 1, "483451"), (4, -5, 1, 4, "76526a"),
        (6, -6, 2, 2, "ffb950"), (7, -6, 1, 1, "ffe9b0")]


def lade(*p):
    return Image.open(os.path.join(SRC, *p)).convert("RGBA")


def tiere():
    return sorted(f[7:-4] for f in os.listdir(os.path.join(SRC, "pack")) if f.startswith("cage_0_"))


def hash_(name):
    h = 2166136261
    for c in name:
        h = (h ^ ord(c)) * 16777619 & 0xFFFFFFFF
    return h


def sprite(w, h, tag, kennung, art, *werte):
    """Leeres Sprite mit Steuer-Pixeln in der ersten Reihe; Seiten durch 16 teilbar, sonst verliert der ganze Atlas Mipmaps."""
    assert w % 16 == 0 and h % 16 == 0
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for i, c in enumerate(((255, tag, kennung), (128, 255, 0), (art, 0, 0)) + werte):
        img.putpixel((i, 0), c + (1,))
    return img


def kaefig(name, tag):
    grund, glut = lade("pack", name + ".png"), lade("glut", name + ".png")
    w = grund.width
    assert grund.size == (w, w) and glut.size == (3 * w, w) and w % 3 == 0
    lo, hi, maske = (glut.crop((i * w, 0, i * w + w, w)) for i in range(3))
    # außerhalb der Glut bleibt das Bild, dort braucht es keine zweite Stufe
    frei = maske.getchannel("A").point(lambda v: 255 if v else 0)
    lo = Image.composite(lo, grund, frei)
    hi = Image.composite(hi, Image.new("RGBA", hi.size, (0, 0, 0, 0)), frei)
    maske = Image.merge("RGBA", maske.split()[:3] + (frei,))
    maske = Image.composite(maske, Image.new("RGBA", hi.size, (0, 0, 0, 0)), frei)
    shift, phase = hash_(name) >> 16, hash_("feuer/" + name) >> 16
    seite = {117: 240, 129: 272, 45: 96}[w]
    img = sprite(seite, seite, tag, 200, 8, (w, w // 3, 0), (shift >> 8, shift & 255, 0), (phase >> 8, phase & 255, 0))
    for teil, x, y in ((lo, 0, 0), (hi, w, 0), (maske, 0, w)):
        img.paste(teil, (x, 1 + y))
    return img


def mine(tag, name, off, hoch):
    grund, licht = lade("mine", name + "_grund.png"), lade("mine", name + "_licht.png")
    w, h = grund.size
    reihen, ganz = M.SPLIT.get(name) or M._split(w // 3, h // 3)[1:]
    img = sprite(1056, hoch, tag, 216, 9, (w >> 8, w & 255, ganz // reihen), (h >> 8, h & 255, off))
    img.paste(grund, (0, 1))
    img.paste(licht, (0, 1 + h))
    if off < 50:
        img.paste(lade("mine", name + "_laterne0.png"), (0, 1 + 2 * h))
        img.paste(lade("mine", name + "_laterne1.png"), (56, 1 + 2 * h))
        for x, y, b, l, c in LORE:
            img.paste(tuple(bytes.fromhex(c)) + (255,), (96 + x, 1 + 2 * h + 10 + y, 96 + x + b, 1 + 2 * h + 10 + y + l))
    return img


def apply(pack, write_java=True):
    out = os.path.join(pack, "assets/kuby/textures/block/fx/spw")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    namen = tiere()
    assert len(namen) == 26
    for i, name in enumerate(["cage_%d_%s" % (q, t) for q in range(4) for t in namen] + ["cage_header", "cage_count"]):
        kaefig(name, i).save(os.path.join(out, "g%d.png" % i), optimize=True)
    for i, (name, off, hoch) in enumerate(MINEN):
        mine(i, name, off, hoch).save(os.path.join(out, "h%d.png" % i), optimize=True)
    print("ok Spawner: 106 Käfige mit Glut, 3 Minen, %.1f MB" % (sum(e.stat().st_size for e in os.scandir(out)) / 1e6))
    if not write_java:
        return
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("""package de.kuby.kubyplugins.ui;

import java.util.List;

/** Bewegte Bilder im Spawner-Menü. ERZEUGT von tools/build_ui2_spawner.py, nicht von Hand ändern. */
final class SpawnerArt {
    private SpawnerArt() {}

    private static final List<String> MOBS = List.of(%s);
    private static final List<String> MINES = List.of(%s);

    /** Sprite unter block/fx/spw/ zu einem Bild des Satzes „spawner/“, null: steht still. */
    static String live(String name) {
        if (name.equals("cage_header")) return "g104";
        if (name.equals("cage_count")) return "g105";
        if (name.startsWith("mine_")) return MINES.contains(name) ? "h" + MINES.indexOf(name) : null;
        int mob = name.startsWith("cage_") ? MOBS.indexOf(name.substring(7)) : -1;
        return mob < 0 ? null : "g" + ((name.charAt(5) - '0') * 26 + mob);
    }
}
""" % (", ".join('"%s"' % n for n in namen), ", ".join('"%s"' % n for n, _, _ in MINEN)))


# Vanilla-Bilder der Drops aus der Tafel des Archivs (dort aus dem Client gezeichnet), Symbole, Käfige und Glut
def uebernehmen(archiv, ausgabe):
    pack = os.path.join(SRC, "pack")
    tafel = Image.open(os.path.join(archiv, "ui", "Inventar.png")).convert("RGBA")
    with open(os.path.join(archiv, "ui", "Material.tsv"), encoding="utf-8") as f:
        for name, _, x, y, w, h in (z.split("\t") for z in f.read().splitlines()[1:]):
            if not name.startswith(("item_", "small_", "loot_")) and name not in ("gold", "hopper"):
                continue
            tafel.crop((int(x), int(y), int(x) + int(w), int(y) + int(h))).save(os.path.join(pack, name + ".png"))
    os.makedirs(os.path.join(SRC, "glut"), exist_ok=True)
    for f in sorted(os.listdir(os.path.join(archiv, "assets"))):
        if f.startswith(("cage_", "control_")) or f in ("btn_342_28_amber.png", "menu_gold.png"):
            shutil.copyfile(os.path.join(archiv, "assets", f), os.path.join(pack, f))
    for f in os.listdir(os.path.join(archiv, "glut")):
        shutil.copyfile(os.path.join(archiv, "glut", f), os.path.join(SRC, "glut", f))
    for name, off, _ in MINEN:
        grund = Image.open(os.path.join(ausgabe, name + "_grund.png")).convert("RGBA")
        grund.save(os.path.join(SRC, "mine", name + "_grund.png"), optimize=True)
        with open(os.path.join(ausgabe, name + "_licht.raw"), "rb") as f:
            licht = Image.frombytes("RGBA", grund.size, f.read())
        licht.putalpha(licht.getchannel("A").point(lambda v: max(1, v)))
        licht.save(os.path.join(SRC, "mine", name + "_licht.png"), optimize=True)
        for i in range(2 if off < 50 else 0):
            shutil.copyfile(os.path.join(ausgabe, "%s_laterne%d.png" % (name, i)), os.path.join(SRC, "mine", "%s_laterne%d.png" % (name, i)))


if __name__ == "__main__":
    if len(sys.argv) > 3 and sys.argv[1] == "uebernehmen":
        uebernehmen(sys.argv[2], sys.argv[3])
    else:
        apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(J.ROOT, "resourcepack", "KubyUI"))
