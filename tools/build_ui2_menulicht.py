#!/usr/bin/env python3
"""UI 2.0: Licht im Hauptmenü (/menu im SMP, Archiv „Hauptmenue-Bewegung“, ChatGPT, 30.12.2026).

Himmel, Rand, Klingen, Karten und Reiter rechnet der Text-Shader laufend aus der Uhr des Clients (GameTime) nach licht/src/licht.js
(Art 12 in tools/fx_shaders/rendertype_text.fsh), nur der Hinweis ist eine Bildfolge. Die Bilder aus menu/assets und die Masken aus
menu/licht bleiben unverändert. Sprites block/fx/mnu/m<Nummer>:
- 0 Rahmen (darunter Rot: Maske Rand, Grün: Maske Himmel), Kennung 180 + Reihe des Standbilds
- 1 Schwerter, ab 5 Kartenbilder (daneben die Maske), 2 und 3 Marke am Reiter (darunter die Maske), Kennung 190 + Platz der Karte
- 4 Hinweis, dahinter die Deckkraft der 80 Bilder, je drei in Rot, Grün und Blau eines Felds
- ab 31 kleine Symbole der Tasten (Art 6, ohne Licht)
- ab 36 Bilder aus /homes (Art 7, Archiv „Homes-Bewegung“, ChatGPT, 31.12.2026, unverändert unter homes/licht), siehe homes()
Bewegte Motive (Entwurf ChatGPT, licht/Icons.json und licht/icons, 30.12.2026): Unter dem Bild liegen die Einzelbilder ab 01 als Raster,
sie ersetzen den Ausschnitt x, y, w, h ganz. Bild 00 ist das Bild selbst. Steuer-Pixel (5,0) x, y, w und (6,0) h, Spalten, ab (8,0) je Tick
der gemeinsamen Schleife (200 Ticks, Versatz eingerechnet) die Nummer des Einzelbilds.
Neue Bilder hinten anhängen. Die Größen stehen als MENU_SIZE in rendertype_text.vsh, der Bau vergleicht sie und nennt die richtige Zeile.

    python3 tools/build_ui2_menulicht.py resourcepack/KubyUI          Sprites und ui/MenuLight.java
"""
import json
import os
import re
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
         "spielzeit", "titel", "kits", "kosmetik", "statistik", "cookie_clicker", "erfolge",
         "spawn", "wildnis", "homes", "enderchest", "einstellungen",
         "homes/homes", "homes/meer", "homes/ui_xp"]
KLEIN = 31  # ab hier Symbole der Tasten
HOMES = 36  # ab hier /homes
SEITEN = [(1088, 1744), (272, 128), (320, 64), (256, 64), (368, 208)]  # ab Nummer 5 rechnet seite()
RUNDE = 200  # Ticks je Schleife, wie in rendertype_text.vsh
RUNDE_HOMES = 2400  # gemeinsame Runde der Schleifen in /homes, ebenso
HREIHEN = {"homes/meer": 2}  # Reihen des Standbilds, wie SETS in build_ui2_menu.py
SHADER = os.path.join(M.ROOT, "tools", "fx_shaders", "rendertype_text.vsh")
with open(os.path.join(LICHT, "Icons.json"), encoding="utf-8") as f:
    ICONS = json.load(f)
HLICHT = os.path.join(M.UI2, "homes", "licht")
with open(os.path.join(HLICHT, "Bewegung.json"), encoding="utf-8") as f:
    HPLAN = json.load(f)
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


def homes(nr):
    """Bild aus /homes: darunter die Maske (Rot See, Grün Sterne, Blau Nummer des Motivs), darunter je Motiv eine Zeile und sein Raster
    mit den Einzelbildern ab 01. Zeile: x (zwei Stellen) und y; w, h, Spalten; Zeile des Rasters (zwei Stellen); Ticks der Schleife;
    ab 8 je Tick (Versatz eingerechnet) die Nummer des Einzelbilds, 0 ist das Bild selbst."""
    name = NAMEN[nr].split("/")[1]
    bild = lade(M.UI2, "homes", "pack", name + ".png")
    w, h = bild.size
    motive = [(k, v) for k, v in HPLAN["icons"].items() if v["source"] == name]
    mind = -(-max(w, 8 + max(sum(d for _, d in v["playlist"]) for _, v in motive)) // 16) * 16

    def flaeche(b):  # kleinstes Sprite wie in seite()
        return b * -(-(1 + 2 * h + len(motive) + sum(-(-max(n for n, _ in v["playlist"]) // min(b // v["w"], 255)) * v["h"]
                                                     for _, v in motive)) // 16) * 16
    breit = min(range(mind, max(mind, 1024) + 1, 16), key=flaeche)
    see, sterne, nummer = (Image.new("L", (w, h), 0) for _ in range(3))
    for l in HPLAN["licht"]:
        if l["source"] != name:
            continue
        m = Image.open(os.path.join(HLICHT, l["mask"])).convert("L")
        deckend(l["mask"], bild, m)
        {"see": see, "sterne": sterne}[l["kind"]].paste(m)
        if RUNDE_HOMES % l["ticks"]:
            raise SystemExit("%s: Umlauf passt nicht in die Runde" % l["kind"])
    felder, zeilen, unten = [((0, 0), bild)], [], 2 * h + len(motive)
    for i, (k, v) in enumerate(motive):
        x, y, fw, fh = (v[s] for s in "xywh")
        folge = [lade(HLICHT, "icons", k, "%02d.png" % n) for n in range(1 + max(n for n, _ in v["playlist"]))]
        if any(f.size != (fw, fh) for f in folge) or folge[0].tobytes() != bild.crop((x, y, x + fw, y + fh)).tobytes():
            raise SystemExit("%s: Einzelbilder passen nicht zum Bild" % k)
        for m in (see, sterne, nummer):
            if m.crop((x, y, x + fw, y + fh)).getbbox():
                raise SystemExit("%s: Ausschnitt liegt auf Licht oder einem anderen Motiv" % k)
        nummer.paste(i + 1, (x, y, x + fw, y + fh))
        ticks = [n for n, dauer in v["playlist"] for _ in range(dauer)]
        runde, spalten = len(ticks), min(breit // fw, 255)
        if runde > 255 or RUNDE_HOMES % runde:
            raise SystemExit("%s: Schleife hat %d Ticks" % (k, runde))
        zeilen.append([(x >> 8, x & 255, y), (fw, fh, spalten), (unten >> 8, unten & 255, 0), (runde, 0, 0)] + [(0, 0, 0)] * 4
                      + [(ticks[(t + v["offset"]) % runde], 0, 0) for t in range(runde)])
        for n, f in enumerate(folge[1:]):
            felder.append(((n % spalten * fw, unten + n // spalten * fh), f))
        unten += -(-(len(folge) - 1) // spalten) * fh
    felder.append(((0, h), Image.merge("RGBA", (see, sterne, nummer, Image.new("L", (w, h), 255)))))
    img = Image.new("RGBA", (breit, -(-(1 + unten) // 16) * 16), (0, 0, 0, 0))
    for i, zeile in enumerate(zeilen):
        for t, c in enumerate(zeile):
            img.putpixel((t, 1 + 2 * h + i), c + (255,))
    return img, felder, (w, h)


def seite(nr):
    """Kleinstes Sprite (Vielfache von 16) für Bild, Maske und Einzelbilder: Breite, Höhe, Spalten des Rasters."""
    if nr >= HOMES:
        return homes(nr)[0].size + (0,)
    if nr < 5:
        return SEITEN[nr] + (0,)
    w, h = lade(BILD, NAMEN[nr] + ".png").size
    breit = max(8 + RUNDE, w if nr >= KLEIN else 2 * w)
    icon = ICONS.get(NAMEN[nr])
    if not icon:
        return -(-breit // 16) * 16, -(-(1 + h) // 16) * 16, 0
    n, wahl = max(b for b, _ in icon["playlist"]), []
    for b in range(-(-breit // 16) * 16, 1025, 16):
        spalten = b // icon["w"]
        hoch = -(-(1 + h - (-n // spalten) * icon["h"]) // 16) * 16
        wahl.append((b * hoch, b, hoch, spalten))
    return min(wahl)[1:]


def bewegung(name, bild, m):
    """Einzelbilder und je Tick ihre Nummer, geprüft gegen Bild und Maske."""
    icon = ICONS[name]
    x, y, w, h = (icon[k] for k in "xywh")
    folge = [lade(LICHT, "icons", name, "%02d.png" % i) for i in range(1 + max(b for b, _ in icon["playlist"]))]
    if any(f.size != (w, h) for f in folge) or folge[0].tobytes() != bild.crop((x, y, x + w, y + h)).tobytes():
        raise SystemExit("%s: Einzelbilder passen nicht zum Bild" % name)
    if m:
        for f in folge:
            ganz = bild.copy()
            ganz.paste(f, (x, y))
            deckend(name, ganz, m)
    ticks = [b for b, dauer in icon["playlist"] for _ in range(dauer)]
    if len(ticks) != RUNDE:
        raise SystemExit("%s: Schleife hat %d Ticks" % (name, len(ticks)))
    return folge, [ticks[(t + icon["offset"]) % RUNDE] for t in range(RUNDE)]


def sprite(nr):
    if nr >= HOMES:
        img, felder, (w, h) = homes(nr)
        return fertig(nr, img, felder, w, h, 7, HREIHEN.get(NAMEN[nr], 1), [])
    name = NAMEN[nr]
    bild = lade(BILD, name + ".png")
    w, h = bild.size
    art = 6 if nr >= KLEIN else min(nr, 5)
    breit, hoch, spalten = seite(nr)
    img = Image.new("RGBA", (breit, hoch), (0, 0, 0, 0))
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
    elif art < 6:
        m = maske(name)
        deckend(name, bild, m)
        felder.append(((0, h) if art in (2, 3) else (w, 0), Image.merge("RGBA", (m, null, null, voll))))
    steuer = []
    if name in ICONS:
        folge, ticks = bewegung(name, bild, m if art == 5 else None)
        x, y, fw, fh = (ICONS[name][k] for k in "xywh")
        steuer = [(x, y, fw), (fh, spalten, 0), (0, 0, 0)] + [(t, 0, 0) for t in ticks]
        for i, f in enumerate(folge[1:]):
            felder.append(((i % spalten * fw, h + i // spalten * fh), f))
    return fertig(nr, img, felder, w, h, art, 8 if art == 0 else 1, steuer)


def fertig(nr, img, felder, w, h, art, reihen, steuer):
    """Steuer-Pixel in die oberste Zeile, darunter die Felder."""
    name = NAMEN[nr]
    if h % (3 * reihen):
        raise SystemExit("%s: Höhe ist kein Vielfaches von %d" % (name, 3 * reihen))
    reihe = h // 3 // reihen
    for i, c in enumerate([(255, nr, 180), (128, 255, 0), (12, art, 0), (w >> 8, w & 255, reihe), (h >> 8, h & 255, 0)] + steuer):
        img.putpixel((i, 0), c + (1,))
    for (x, y), teil in felder:
        assert x + teil.width <= img.width and 1 + y + teil.height <= img.height, name
        img.paste(teil, (x, 1 + y))
    return img


def groessen():
    """MENU_SIZE im Shader muss zu den Sprites passen, sonst findet er seine Ecken nicht."""
    soll = ["ivec2(%d, %d)" % seite(nr)[:2] for nr in range(len(NAMEN))]
    with open(SHADER, encoding="utf-8") as f:
        ist = re.search(r"MENU_SIZE\[(\d+)\] = ivec2\[\]\((.*?)\);", f.read(), re.S)
    if not ist or int(ist[1]) != len(soll) or re.findall(r"ivec2\(\d+, \d+\)", ist[2]) != soll:
        raise SystemExit("rendertype_text.vsh: MENU_SIZE[%d] = ivec2[](%s);" % (len(soll), ", ".join(soll)))


def apply(pack, write_java=True):
    groessen()
    out = os.path.join(pack, "assets/kuby/textures/block/fx/mnu")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    for nr in range(len(NAMEN)):
        sprite(nr).save(os.path.join(out, "m%d.png" % nr), optimize=True)
    print("ok Licht im Hauptmenü und in /homes: %d Bilder, %.1f MB" % (len(NAMEN), sum(e.stat().st_size for e in os.scandir(out)) / 1e6))
    if not write_java:
        return
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("""package de.kuby.kubyplugins.ui;

import java.util.List;

/** Bilder des Hauptmenüs und der Homes-Seite mit bewegtem Licht. ERZEUGT von tools/build_ui2_menulicht.py, nicht von Hand ändern. */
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
