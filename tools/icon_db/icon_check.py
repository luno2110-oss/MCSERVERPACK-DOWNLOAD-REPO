#!/usr/bin/env python3
"""Prüft ein neues Icon gegen die gemessenen Werte der 10 Juwelenshop-Referenzen (tools/icon_db/juwelen/analyse.json).

Aufruf: python3 tools/icon_db/icon_check.py bild.png [bild2.png ...]
Je Messwert: Bereich der Referenzen (min bis max, etwas Spielraum) und ob das Icon darin liegt. Dazu harte Fehler, die
in keiner Referenz vorkommen (halbtransparente Kantenpixel an der Form, Dithering, reines #000000/#FFFFFF in Flächen).
Rückgabe 1, wenn ein harter Fehler gefunden wurde.
"""
import json
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from analyze_icons import analyze  # noqa: E402

# (Schlüssel, Beschreibung, Spielraum)
CHECKS = [
    ("kontur_dunkel", "Anteil dunkler Randpixel (Kontur)", 0.05),
    ("fase_oben_minus_unten", "Fase: innen oben heller als unten", 5),
    ("fase_links_minus_rechts", "Fase: innen links heller als rechts", 3),
    ("links_minus_rechts", "Licht: links heller als rechts", 3),
    ("innenlinien_anteil", "Innenlinien-Anteil", 0.03),
    ("glanz_anteil", "Glanz-Anteil", 0.01),
    ("detaildichte", "Detaildichte (harte Wechsel)", 0.05),
    ("rauschen_mittel", "Farbrauschen (RGB)", 1.5),
    ("farben_gemeint", "gemeinte Farben", 6),
    ("symmetrie_farbe", "Farb-Symmetrie (Licht bricht sie)", 0.08),
    ("fuellgrad_bbox", "Füllgrad", 0.08),
]


def ranges():
    res = json.load(open(os.path.join(HERE, "juwelen", "analyse.json"), encoding="utf-8"))
    out = {}
    for k, _, pad in CHECKS:
        v = [r[k] for r in res if isinstance(r.get(k), (int, float))]
        out[k] = (min(v) - pad, max(v) + pad)
    return out


def check(path):
    img = Image.open(path).convert("RGBA")
    r, aux = analyze(img, os.path.basename(path))
    rg = ranges()
    print("==", path, "(%dx%d, %d Pixel)" % (img.width, img.height, r["pixel"]))
    soft = 0
    for k, desc, _ in CHECKS:
        v = r.get(k)
        lo, hi = rg[k]
        ok = v is not None and lo <= v <= hi
        soft += 0 if ok else 1
        print("  %-4s %-42s %8s   Referenz %.3g bis %.3g" % ("ok" if ok else "!!", desc, v, lo, hi))
    hard = []
    if r["halbtransparent"] > 0:
        hard.append("%d halbtransparente Pixel (Referenzen: 0; nur Funkel-Schimmer darf Alpha haben)" % r["halbtransparent"])
    if r["dithering"] > 0.02:
        hard.append("Dithering %.3f (Referenzen höchstens 0,012)" % r["dithering"])
    body = aux["body"]
    px = img.load()
    pure = sum(1 for p in body if px[p][:3] in ((0, 0, 0), (255, 255, 255)))
    if pure > max(3, len(body) * 0.02):
        hard.append("%d Pixel reines #000000/#FFFFFF (Referenzen: Kontur getönt, Licht max. 0xFA-0xFC)" % pure)
    if r["kontur_dunkel"] < 0.35:
        hard.append("kaum Kontur (%.2f): Form verschwimmt auf dunklem Kasten" % r["kontur_dunkel"])
    for h in hard:
        print("  FEHLER", h)
    print("  -> %d Abweichungen, %d Fehler" % (soft, len(hard)))
    return len(hard)


if __name__ == "__main__":
    bad = sum(check(p) for p in sys.argv[1:])
    sys.exit(1 if bad else 0)
