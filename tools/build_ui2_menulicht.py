#!/usr/bin/env python3
"""UI 2.0: Licht im Hauptmenü (/menu im SMP, Archiv „Hauptmenue-Bewegung“, ChatGPT, 30.12.2026).

Himmel, Rand, Klingen, Karten und Reiter rechnet der Text-Shader laufend aus der Uhr des Clients (GameTime) nach licht/src/licht.js
(Art 12 in tools/fx_shaders/rendertype_text.fsh), nur der Hinweis ist eine Bildfolge. Die Bilder aus menu/assets und die Masken aus
menu/licht bleiben unverändert. Sprites block/fx/mnu/m<Nummer>:
- 0 Rahmen (darunter Rot: Maske Rand, Grün: Maske Himmel), Kennung 180 + Reihe des Standbilds
- 1 Schwerter, ab 5 Kartenbilder (daneben die Maske), 2 und 3 Marke am Reiter (darunter die Maske), Kennung 190 + Platz der Karte
- 4 Hinweis, dahinter die Deckkraft der 80 Bilder, je drei in Rot, Grün und Blau eines Felds
Neue Größen oder Nummern unter 5 auch in rendertype_text.vsh eintragen, neue Kartenbilder hinten anhängen.

    python3 tools/build_ui2_menulicht.py resourcepack/KubyUI          Sprites und ui/MenuLight.java
"""
import os
import shutil
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_ui2_menu as M  # noqa: E402

BILD = os.path.join(M.UI2, "menu", "assets")
LICHT = os.path.join(M.UI2, "menu", "licht")
JAVA = os.path.join(os.path.dirname(M.JAVA), "MenuLight.java")
NAMEN = ["rahmen", "schwerter", "marke", "marke_kurz", "hinweis",
         "spawner", "quests", "stats", "duelle", "turnier", "trophaeen", "versicherung", "battlepass", "duo_rtp",
         "shop", "markt", "wirtschaft", "boerse", "xp_shop", "taeglich", "team", "tagespot", "freunde", "gluecksrad",
         "spielzeit", "titel", "kits", "kosmetik", "statistik", "cookie_clicker", "erfolge"]
# Größe des Sprites wie in rendertype_text.vsh, ab Nummer 5 immer die letzte
SEITEN = [(1088, 1744), (272, 128), (320, 64), (256, 64), (368, 208), (352, 144)]
HIMMEL = (18, 18)
FARBE = (255, 133, 57)  # Hinweis, steht im Shader


def lade(*p):
    return Image.open(os.path.join(*p)).convert("RGBA")


def maske(name):
    return lade(LICHT, "masken", name + ".png").getchannel("A")


def deckend(name, bild, m, x=0, y=0):
    """Das Licht wird auf das Bild addiert: das stimmt nur, wo es ganz deckt."""
    a = bild.getchannel("A").crop((x, y, x + m.width, y + m.height)).tobytes()
    if any(v and b < 255 for v, b in zip(m.tobytes(), a)):
        raise SystemExit("%s: Maske liegt auf durchscheinenden Bildpunkten" % name)


def sprite(nr):
    name = NAMEN[nr]
    bild = lade(BILD, name + ".png")
    w, h = bild.size
    art = min(nr, 5)
    img = Image.new("RGBA", SEITEN[art], (0, 0, 0, 0))
    voll = Image.new("L", (w, h), 255)
    null = Image.new("L", (w, h), 0)
    felder = [((0, 0), bild)]
    if art == 0:
        rand, himmel = maske("rand"), Image.new("L", (w, h), 0)
        himmel.paste(maske("himmel"), HIMMEL)
        deckend(name, bild, rand)
        deckend(name, bild, himmel)
        felder.append(((0, h), Image.merge("RGBA", (rand, himmel, null, voll))))
    elif art == 4:
        folge = [lade(LICHT, "hinweis", "%02d.png" % i) for i in range(80)]
        for f in folge:
            deckend(name, bild, f.getchannel("A"))
            if f.getextrema()[:3] != tuple((c, c) for c in FARBE):
                raise SystemExit("Hinweis: andere Farbe als im Shader")
        for i in range(0, 80, 3):
            k = 1 + i // 3
            teile = [f.getchannel("A") for f in folge[i:i + 3]]
            felder.append(((k % 7 * w, k // 7 * h), Image.merge("RGBA", teile + [null] * (3 - len(teile)) + [voll])))
    else:
        m = maske(name)
        deckend(name, bild, m)
        felder.append(((0, h) if art in (2, 3) else (w, 0), Image.merge("RGBA", (m, null, null, voll))))
    reihe = h // 3 // (8 if art == 0 else 1)
    for i, c in enumerate([(255, nr, 180), (128, 255, 0), (12, art, 0), (w >> 8, w & 255, reihe), (h >> 8, h & 255, 0)]):
        img.putpixel((i, 0), c + (1,))
    for (x, y), teil in felder:
        assert x + teil.width <= img.width and 1 + y + teil.height <= img.height, name
        img.paste(teil, (x, 1 + y))
    return img


def apply(pack, write_java=True):
    out = os.path.join(pack, "assets/kuby/textures/block/fx/mnu")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    for nr in range(len(NAMEN)):
        sprite(nr).save(os.path.join(out, "m%d.png" % nr), optimize=True)
    print("ok Licht im Hauptmenü: %d Bilder, %.1f MB" % (len(NAMEN), sum(e.stat().st_size for e in os.scandir(out)) / 1e6))
    if not write_java:
        return
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("""package de.kuby.kubyplugins.ui;

import java.util.List;

/** Bilder des Hauptmenüs mit bewegtem Licht. ERZEUGT von tools/build_ui2_menulicht.py, nicht von Hand ändern. */
final class MenuLight {
    private MenuLight() {}

    private static final List<String> NAMES = List.of(%s);

    /** Nummer des Sprites unter block/fx/mnu/m…, -1: steht still. */
    static int number(String name) {
        return NAMES.indexOf(name);
    }
}
""" % ", ".join('"%s"' % n for n in NAMEN))


if __name__ == "__main__":
    apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(M.ROOT, "resourcepack", "KubyUI"))
