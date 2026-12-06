#!/usr/bin/env python3
"""Icon-Bogen des Besitzers („So sollen unsere Icons aussehen“, mit ChatGPT erstellt) in einzelne, pixelgenaue Icons
zerlegen.

Der Bogen ist hochskalierte Pixel-Art mit weichen Kanten (KI-Bild): ein Original-Pixel ist 3,22 Bildpunkte groß
(gemessen per FFT der Helligkeitskanten, x und y gleich). Je Icon wird die Rasterphase gesucht, bei der die Kanten auf
den Zellgrenzen liegen und die Zellmitten ruhig sind; jede Zelle bekommt den Median ihrer Mitte. Hintergrund
(#211810) wird durchsichtig, Reste vom weichen Schein am Rand fallen weg.

Aufruf: python3 tools/extract_gpt_icons.py <bogen.png> [ausgabe-ordner]   (Standard: tools/assets/gpt_icons)
"""
import os
import sys

import numpy as np
from PIL import Image

PITCH = 3.22
BG = np.array([33, 24, 16], dtype=float)
NAMES = [
    ["rang_lorbeer", "schild", "banner_rot", "banner_violett", "schwerter", "axt", "spitzhacke", "angel",
     "schriftrolle", "buch", "trank_rot", "trank_blau", "trank_violett"],
    ["trank_gruen", "schluessel_gold", "schluessel_silber", "schluessel_prunk", "schloss_gold", "schloss_offen",
     "muenzen", "edelstein_blau", "edelstein_rot", "edelstein_gruen", "amethyst", "barren_gold", "barren_eisen", "holz"],
    ["erz_diamant", "erz_gold", "erz_redstone", "erz_smaragd", "erz_amethyst", "lore_diamant", "lore_gold",
     "lore_kohle", "beutel_geld", "beutel_blau", "beutel_rot", "beutel_gruen", "beutel_violett", "beutel_gold"],
    ["sanduhr", "laterne", "lagerfeuer", "zelt", "wegweiser", "karte", "kompass", "fernrohr", "globus", "rucksack",
     "kiste_holz", "kiste_eisen", "geschenk_rot", "geschenk_gold"],
]


def runs(a, gap):
    out, s = [], None
    for i, v in enumerate(a):
        if v > 0 and s is None:
            s = i
        if v == 0 and s is not None:
            out.append([s, i])
            s = None
    if s is not None:
        out.append([s, len(a)])
    merged = []
    for r in out:
        if merged and r[0] - merged[-1][1] < gap:
            merged[-1][1] = r[1]
        else:
            merged.append(r)
    return merged


def native(crop):
    """Bestes Raster für einen Ausschnitt suchen und auf Original-Pixel zurückrechnen."""
    L = crop.mean(axis=2)
    gx = np.abs(np.diff(L, axis=1))
    gy = np.abs(np.diff(L, axis=0))
    h, w = L.shape
    best = None
    for px in np.linspace(0, PITCH, 12, endpoint=False):
        xs = np.arange(w - 1) + 1.0
        dx = np.abs(((xs - px) / PITCH + 0.5) % 1 - 0.5) * PITCH       # Abstand zur nächsten Zellgrenze
        sx = gx[:, dx < 0.5].mean() - gx[:, dx > 1.1].mean()
        for py in np.linspace(0, PITCH, 12, endpoint=False):
            ys = np.arange(h - 1) + 1.0
            dy = np.abs(((ys - py) / PITCH + 0.5) % 1 - 0.5) * PITCH
            sy = gy[dy < 0.5, :].mean() - gy[dy > 1.1, :].mean()
            if best is None or sx + sy > best[0]:
                best = (sx + sy, px, py)
    _, px, py = best
    nx = int((w - px) // PITCH)
    ny = int((h - py) // PITCH)
    out = np.zeros((ny, nx, 4), dtype=np.uint8)
    for j in range(ny):
        for i in range(nx):
            cx = px + (i + 0.5) * PITCH
            cy = py + (j + 0.5) * PITCH
            x0, x1 = int(round(cx - 0.8)), int(round(cx + 0.8))
            y0, y1 = int(round(cy - 0.8)), int(round(cy + 0.8))
            cell = crop[max(0, y0):min(h, y1 + 1), max(0, x0):min(w, x1 + 1)].reshape(-1, 3)
            c = np.median(cell, axis=0)
            if np.sqrt(((c - BG) ** 2).sum()) < 26 and c.sum() > BG.sum() - 20:
                continue                       # Hintergrund; dunkler als er = halb getroffene Kontur, bleibt
            out[j, i, :3] = np.clip(c, 0, 255)
            out[j, i, 3] = 255
    return out


def clean(a):
    """Einzelne Schein-Reste entfernen: deckende Pixel nahe der Hintergrundfarbe ohne deckende Nachbarn."""
    h, w = a.shape[:2]
    keep = a.copy()
    for y in range(h):
        for x in range(w):
            if a[y, x, 3] == 0:
                continue
            n = sum(1 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
                    if 0 <= x + dx < w and 0 <= y + dy < h and a[y + dy, x + dx, 3])
            d = np.sqrt(((a[y, x, :3].astype(float) - BG) ** 2).sum())
            if n == 0 and d < 60:
                keep[y, x] = 0
    return keep


def trim(a):
    ys, xs = np.nonzero(a[:, :, 3])
    if len(xs) == 0:
        return a
    return a[ys.min():ys.max() + 1, xs.min():xs.max() + 1]


def main(sheet, outdir):
    im = np.asarray(Image.open(sheet).convert("RGB")).astype(float)
    fg = np.abs(im - BG).sum(axis=2) > 40
    bands = runs(fg.sum(axis=1) > 2, 10)
    bands = [b for b in bands if b[1] - b[0] > 60]
    assert len(bands) == len(NAMES), "Reihen: %d" % len(bands)
    os.makedirs(outdir, exist_ok=True)
    n = 0
    for (a, b), names in zip(bands, NAMES):
        cols = runs(fg[a:b].sum(axis=0), 14)
        assert len(cols) == len(names), "Reihe %d: %d Icons statt %d" % (a, len(cols), len(names))
        for (x0, x1), name in zip(cols, names):
            pad = 7
            crop = im[max(0, a - pad):b + pad, max(0, x0 - pad):x1 + pad]
            arr = trim(clean(native(crop)))
            Image.fromarray(arr, "RGBA").save(os.path.join(outdir, "art_%s.png" % name))
            n += 1
    print("ausgeschnitten:", n, "->", outdir)


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else os.path.join(here, "assets", "gpt_icons"))
