#!/usr/bin/env python3
"""UI 2.0: Bewegungen der beiden Questbanner im SMP aus dem Archiv „Kuby-Quests-Claude“ (ChatGPT Astra, 25.12.2026).

Abendtal (Übersicht, Serie) und Gildenhaus (Team). Die Bannerbilder selbst bleiben die aus dem Battlepass-Satz (pass/row_trail_66,
pass/row_guild_66). Zwei Schritte wie beim Bug-Menü (tools/build_ui2_bug.py, dieselben Werkzeuge):
1. Aufnehmen (nur nach einem neuen Entwurf, braucht Edge): tools/assets/ui2/quest/ausgabe/ausgabe.py <Archiv> <Ordner>, danach
   „build_ui2_quest.py aufnehmen <Ordner>“.
2. Bauen (bei jedem Pack-Bau): Sprites block/fx/qst/ (32 px: Kennung 245, 64 px: 250 ab 128, Himmel: 247 mit Nummer 5 und 6) und
   ui/QuestArt.java.
"""
import json
import os
import re
import shutil
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_ui2_bug as B  # noqa: E402
import build_ui2_duo as U  # noqa: E402
import build_ui2_jshop as J  # noqa: E402

SRC = os.path.join(J.ROOT, "tools", "assets", "ui2", "quest")
JAVA = os.path.join(os.path.dirname(J.JAVA), "QuestArt.java")
TAKT = 960                             # Umlauf des Himmels: 48 Sekunden
FIRST_B = 128                          # davor liegen Duo-RTP und Bug-Menü (Kennung 250)
# Reihenfolge im Entwurf: Himmel, Fahnen, Wasser, Pflanzen, Stoffe, Lichter, Klinge, Funken
OBEN = ["wasser", "pflanze", "stoff", "schein", "kern", "klinge", "funke"]
SZENEN = {"tal": ("a", 5, (18, 156), [["sonne"], ["vogel"], ["fleck"], ["fahne"]]),
          "gilde": ("g", 6, (18, 240), [["stern", "schnuppe"], ["fahne"]])}


def mit_ordner(fn, *args):
    """Die Werkzeuge des Bug-Menüs mit dem Ordner und den Bändern der Banner."""
    alt = B.SRC, B.KLEINE, dict(B.INFO)
    B.SRC, B.KLEINE = SRC, 256
    try:
        return fn(*args)
    finally:
        B.SRC, B.KLEINE = alt[:2]
        B.INFO.clear()
        B.INFO.update(alt[2])


def bewegungen(pack):
    out = os.path.join(pack, "assets/kuby/textures/block/fx/qst")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    with open(os.path.join(SRC, "bewegung.json"), encoding="utf-8") as f:
        B.INFO.update(json.load(f))
    k = U.Kacheln(out)
    k.tags.update(b=FIRST_B, e=0)
    result, texel = {}, 0
    for szene, (v, tag, lage, unten) in SZENEN.items():
        B.LAGE[v] = lage
        liste = result[szene] = [B.wolken(out, tag, v, TAKT, True, True)]
        for gruppe in unten + [[n] for n in OBEN]:
            for name in gruppe:
                for folge in sorted((n for n in B.INFO["folgen"] if re.fullmatch(v + "_" + name + r"\d*", n)), key=lambda n: (len(n), n)):
                    m = B.INFO["folgen"][folge]
                    bogen, z, cols = B.bild("bewegung", folge + ".png"), m["zelle"], m["cols"]
                    for t in m["kacheln"]:
                        bilder = [bogen.crop((c % cols * z, c // cols * z, c % cols * z + t["w"], c // cols * z + t["h"]))
                                  for c in range(t["ab"], t["ab"] + t["n"])]
                        texel += t["n"] * t["size"] ** 2
                        liste.append(k.schreibe(t["size"], (0, 0, t["w"], t["h"]), [bilder[c] for c, dauer in t["order"] for _ in range(dauer)],
                                                t["x"], t["y"], "b" if t["size"] == 64 else "e"))
    print("ok Questbanner: %d Kacheln (32 px), %d (64 px), %.1f Mio. Bildpunkte" % (k.tags["e"], k.tags["b"] - FIRST_B, texel / 1e6))
    return result


def apply(pack, write_java=True):
    fx = mit_ordner(bewegungen, pack)
    if not write_java:
        return
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("""package de.kuby.kubyplugins.ui;

import java.util.List;
import java.util.Map;

import de.kuby.kubyplugins.ui.JewelArt.Fx;

/** Bewegungen der Questbanner im SMP. ERZEUGT von tools/build_ui2_quest.py aus tools/assets/ui2/quest/, nicht von Hand ändern. */
final class QuestArt {
    private QuestArt() {}

    private static final Map<String, List<Fx>> FX = Map.of(
%s);

    static List<Fx> fx(String scene) {
        return FX.get(scene);
    }
}
""" % ",\n".join('            "%s", List.of(new Fx[]{%s})' % (n, ", ".join('new Fx("%s", %d, %d, %d, %d)' % t for t in ts)) for n, ts in fx.items()))


if __name__ == "__main__":
    if len(sys.argv) > 2 and sys.argv[1] == "aufnehmen":
        mit_ordner(B.aufnehmen, sys.argv[2])
    else:
        apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(J.ROOT, "resourcepack", "KubyUI"))
