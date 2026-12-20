#!/usr/bin/env python3
"""Herobrine-Beute (Luca 20.12.2026): Hero Ingot, Spectrical Orb, Heronite-Stab, Spectrical-Upgrade-Vorlage.

3D-Körper im Stil des Icon-Bogens (kit3d), Farben aus Herobrines Seelenfeuer (türkis/eis) und dem Orb (amethyst/saphir).
Ausgabe 32 x 32 nach tools/icon_db/gpt/neu/hero_<name>.png und Kontaktbogen hero_uebersicht.png. Ins Pack erst nach
Freigabe durch den Besitzer.
Aufruf: python3 tools/icon_db/hero_icons.py
"""
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from kit3d import Scene, fit, planks, rot_matrix  # noqa: E402

FASE = (0.05, -0.03)
W = H = 32


def ingot():
    """Barren wie ein Netheritbarren, aber aus Seelenfeuer: Trapez-Profil, eine Rille, Glanzkante oben."""
    sc = Scene()
    prof = [(-11.0, -3.6), (11.0, -3.6), (8.6, 3.6), (-8.6, 3.6)]
    sc.extrude("tuerkis", prof, 9.0, rot=(0, 0, 0), r=0.9, part="barren",
               lines=lambda q: (np.abs(q[:, 0] - 3.5) < 0.45) & (q[:, 1] > -2.6) & (q[:, 2] > 3.2))
    sc.box("eis", size=(12.0, 0.8, 4.0), at=(-1.0, 3.7, 0), r=0.3, part="glanz", shade=0.12)
    sp = fit(sc, W, H, yaw=32, pitch=30, pad=1)
    sp.sparkle(26, 4, 5, "eis")
    return sp.render(noise=9, seed=31, fase=FASE)


def orb():
    """Kugel aus violettem Seelenlicht mit saphirblauem Band, leuchtet von innen."""
    sc = Scene()
    sc.sphere("amethyst", 10.0, part="kugel")
    sc.torus("saphir", 10.3, 1.0, rot=(70, 0, 25), part="band", shade=0.05)
    sc.torus("saphir", 10.3, 0.8, rot=(-60, 0, -35), part="band2", shade=-0.05)
    sc.sphere("eis", 3.2, at=(-3.6, 3.8, 8.0), part="kern", shade=0.2)
    sp = fit(sc, W, H, yaw=20, pitch=16, pad=2)
    sp.sparkle(27, 4, 5, "amethyst")
    sp.sparkle(4, 26, 3, "saphir")
    return sp.render(noise=8, seed=7, fase=FASE)


def stab():
    """Schräger Stab (wie ein Stock), Ringe an beiden Enden, Seelenfeuer-Kern; ein Ring bewusst breiter."""
    sc = Scene()
    rot = (0, 0, -45)
    R = rot_matrix(*rot)
    sc.cyl("tuerkis", 1.9, 26.0, rot=rot, r=0.6, part="schaft",
           lines=planks(1, 5.5, 0.4, width=0.6, lo=-9, hi=9, skip=lambda q: np.abs(q[:, 1]) < 2))
    for y, h in ((12.0, 2.4), (-11.0, 3.4)):
        sc.cyl("netherit", 2.5, h, at=tuple(R @ np.array([0, y, 0])), rot=rot, r=0.5, part="ring%d" % int(y))
    sp = fit(sc, W, H, yaw=10, pitch=12, pad=1)
    sp.sparkle(25, 25, 3, "eis")
    return sp.render(noise=8, seed=12, fase=FASE)


def vorlage():
    """Schmiedevorlage wie die Netherit-Upgrade-Vorlage: dunkle Platte mit Ecken, türkise Rune, violetter Stein."""
    sc = Scene()
    w, h = 9.0, 12.0
    plate = [(-w, -h + 2), (-w + 2, -h), (w - 2, -h), (w, -h + 2), (w, h - 2), (w - 2, h), (-w + 2, h), (-w, h - 2)]
    rot = (-18, 14, 6)
    R = rot_matrix(*rot)
    sc.extrude("netherit", plate, 2.2, rot=rot, r=0.6, part="platte",
               lines=lambda q: ((np.abs(np.abs(q[:, 0]) - 6.6) < 0.45) | (np.abs(np.abs(q[:, 1]) - 9.6) < 0.45)) & (q[:, 2] > 0.4))
    rune = [(0, 7.0), (4.2, 0), (0, -7.0), (-4.2, 0)]
    sc.extrude("tuerkis", rune, 1.2, at=tuple(R @ np.array([0, 0, 1.2])), rot=rot, r=0.3, part="rune",
               lines=lambda q: (np.abs(q[:, 1]) < 0.4) & (np.abs(q[:, 0]) < 2.6))
    sc.sphere("amethyst", 1.7, at=tuple(R @ np.array([0, 0, 1.9])), part="stein", shade=0.1, scale=(1, 1, 0.6))
    sp = fit(sc, W, H, yaw=0, pitch=0, pad=1)
    sp.sparkle(26, 3, 5, "eis")
    return sp.render(noise=8, seed=19, fase=FASE)


NEU = [("hero_ingot", ingot), ("spectrical_orb", orb), ("heronite_stab", stab), ("spectrical_vorlage", vorlage)]


def bogen(bilder, out):
    """Kontaktbogen: jedes Icon 8-fach und in Originalgröße, dazu zwei Referenzen aus dem Icon-Bogen."""
    refs = []
    for n in ("art_barren_gold", "art_edelstein_blau"):
        p = os.path.join(os.path.dirname(HERE), "assets", "gpt_icons", n + ".png")
        if os.path.exists(p):
            refs.append((n.replace("art_", "ref: "), Image.open(p).convert("RGBA")))
    alle = bilder + refs
    Z = 6
    cell = 44 * Z
    sheet = Image.new("RGBA", (cell * len(alle) + 20, cell + 90), (33, 24, 16, 255))
    for i, (name, im) in enumerate(alle):
        big = im.resize((im.width * Z, im.height * Z), Image.NEAREST)
        x = 10 + i * cell + (cell - big.width) // 2
        sheet.alpha_composite(big, (x, 10 + (cell - big.height) // 2))
        sheet.alpha_composite(im, (10 + i * cell + cell // 2 - im.width // 2, cell + 30))
    sheet.save(out)


def main():
    out = os.path.join(HERE, "gpt", "neu")
    os.makedirs(out, exist_ok=True)
    bilder = []
    for name, fn in NEU:
        im = fn()
        im.save(os.path.join(out, name + ".png"))
        bilder.append((name, im))
        print(name, im.size)
    bogen(bilder, os.path.join(HERE, "gpt", "hero_uebersicht.png"))


if __name__ == "__main__":
    main()
