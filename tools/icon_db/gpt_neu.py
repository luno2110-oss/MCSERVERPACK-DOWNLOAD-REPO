#!/usr/bin/env python3
"""Neue Icons im Stil des Icon-Bogens vom Besitzer (tools/assets/gpt_icons, „So sollen unsere Icons aussehen“).

Zwei Wege:
  1. Farbvarianten: ein vorhandenes Bogen-Icon, eine Farbfamilie (Farbton-Bereich) wird auf eine andere Rampe gelegt.
     Die Helligkeitsfolge bleibt, also bleiben Kontur, Fase, Glanz und Rauschen des Originals erhalten.
     Beispiel: Kistenschlüssel in vier Steinfarben, Tränke, Geschenke, Banner.
  2. Neue Motive als kleine 3D-Körper (kit3d.py, Motive in gpt_motive3d.py): 3/4-Ansicht wie im Bogen, pralle
     Formen, Lichtkante an Knicken, Fugen zwischen Teilen; danach Rampen, getönte Kontur, Rauschen, Funkeln aus
     juwelen_kit. Größe wie der Bogen (34 bis 42 px).

Nichts davon kommt automatisch ins Pack: Ausgabe nach tools/icon_db/gpt/neu/ zum Anschauen.
Aufruf: python3 tools/icon_db/gpt_neu.py [ausgabe-ordner]
"""
import colorsys
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from juwelen_kit import RAMPS, rgb  # noqa: E402

SRC = os.path.join(os.path.dirname(HERE), "assets", "gpt_icons")


# ------------------------------------------------------------------------------------------------ Farbvarianten
def _hue_in(h, rng):
    a, b = rng
    return a <= h <= b if a <= b else (h >= a or h <= b)


def recolor(name, ramp, hue, sat_min=0.35, keep_dark=40):
    """Pixel der Farbfamilie `hue` (Grad-Bereich, darf über 0 laufen) auf `ramp` legen, nach Helligkeitsrang.
    Sehr dunkle Pixel (Kontur) bleiben, damit die Silhouette gleich bleibt."""
    im = Image.open(os.path.join(SRC, "art_%s.png" % name)).convert("RGBA")
    px = im.load()
    sel, dark = [], []
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if not a:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            l = 0.299 * r + 0.587 * g + 0.114 * b
            if s >= sat_min and _hue_in(h * 360, hue):
                if l > keep_dark:
                    sel.append((x, y, l))
                elif l > 12:
                    dark.append((x, y, l))
    if not sel:
        raise ValueError("keine Pixel in %s für Farbton %s" % (name, hue))
    lo = min(s[2] for s in sel)
    hi = max(s[2] for s in sel)
    cols = [rgb(c) for c in ramp]
    out = im.copy()
    op = out.load()
    for x, y, l in sel:
        t = (l - lo) / max(1.0, hi - lo) * (len(cols) - 1)
        i = min(len(cols) - 2, int(t))
        f = t - i
        c = tuple(int(cols[i][k] * (1 - f) + cols[i + 1][k] * f) for k in range(3))
        op[x, y] = c + (255,)
    # dunkle Familien-Töne (getönte Kontur, Schatten in Falten): dunkelste Rampenstufe, abgedunkelt wie die Vorlage
    for x, y, l in dark:
        k = l / max(1.0, lo)
        op[x, y] = tuple(int(v * 0.55 * k + 4) for v in cols[0]) + (255,)
    return out


# zusätzliche Rampen nur für Varianten (dunkel -> hell)
RAMPS = dict(RAMPS)
RAMPS["zitrone"] = ["#7A4A00", "#B07800", "#E0A800", "#F5CE0A", "#F9E83D", "#FAF689", "#FBFAD0"]
RAMPS["amethyst_hell"] = RAMPS["amethyst"][1:]   # ohne die fast schwarze Stufe, sonst kippt der Stein in Linien
RAMPS["rosa"] = ["#5E0638", "#8E0E58", "#C21C7C", "#E83C9E", "#F56EBE", "#FAA6D8", "#FCE0F0"]

ROT = (330, 18)
GOLD = (22, 62)
BLAU = (170, 260)
VARIANTEN = [
    # Kistenschlüssel je Seltenheit (Stein im Griff), Basis: goldener Schlüssel mit Rubin
    ("schluessel_saphir", "schluessel_gold", "saphir", ROT),
    ("schluessel_smaragd", "schluessel_gold", "smaragd", ROT),
    ("schluessel_amethyst", "schluessel_gold", "amethyst_hell", ROT),
    # Tränke (Booster): Rot -> Gold (Glück), Eis (Flug), Orange-Feuer (Hitze)
    ("trank_gold", "trank_rot", "zitrone", ROT),
    ("trank_eis", "trank_rot", "eis", ROT),
    ("trank_rosa", "trank_rot", "rosa", ROT),
    # Geschenke: Schleife umfärben
    ("geschenk_blau", "geschenk_rot", "saphir", ROT),
    ("geschenk_violett", "geschenk_rot", "amethyst_hell", ROT),
    ("geschenk_gruen", "geschenk_rot", "smaragd", ROT),
    # Banner: Stoff umfärben (Krone bleibt Gold)
    ("banner_blau", "banner_rot", "saphir", ROT),
    ("banner_gruen", "banner_rot", "smaragd", ROT),
    # Edelsteine und Metall
    ("edelstein_gelb", "edelstein_rot", "gold", ROT),
    ("edelstein_violett", "edelstein_blau", "amethyst_hell", BLAU),
    ("schloss_eisen", "schloss_gold", "eisen", GOLD),
    ("barren_kupfer", "barren_gold", "leder", GOLD),
]


# ------------------------------------------------------------------------------------------------ neue Motive
# Seit der Rückmeldung des Besitzers („Form und Perspektive am Ziel vorbei“) als 3D-Körper gebaut: gpt_motive3d.py
from gpt_motive3d import NEU  # noqa: E402


def overview(out_png, groups, z=4, cols=14):
    """Kontaktbogen auf dem dunklen Kastenton: je Gruppe Titel, Icons in z-fach mit Namen, darunter 1x und 2x."""
    from PIL import ImageDraw, ImageFont
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
        big = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    except OSError:
        font = big = ImageFont.load_default()
    cell = 46 * z
    rows = []
    for title, items in groups:
        rows.append(("t", title))
        for i in range(0, len(items), cols):
            rows.append(("i", items[i:i + cols]))
    hgt = sum(44 if k == "t" else cell + 22 + 50 + 30 for k, _ in rows) + 10
    img = Image.new("RGB", (cols * cell + 20, hgt), (40, 30, 20))
    d = ImageDraw.Draw(img)
    y = 10
    for k, v in rows:
        if k == "t":
            d.text((14, y + 8), v, fill=(250, 226, 150), font=big)
            y += 44
            continue
        for i, (name, im) in enumerate(v):
            x0 = 10 + i * cell
            big_im = im.resize((im.width * z, im.height * z), Image.NEAREST)
            img.paste(big_im, (x0 + (cell - big_im.width) // 2, y + (cell - big_im.height) // 2), big_im)
            d.text((x0 + 6, y + cell + 2), name, fill=(220, 210, 190), font=font)
            img.paste(im, (x0 + 10, y + cell + 22), im)
            two = im.resize((im.width * 2, im.height * 2), Image.NEAREST)
            img.paste(two, (x0 + 60, y + cell + 22), two)
        y += cell + 22 + 50 + 30
    img = img.crop((0, 0, img.width, y))
    img.save(out_png)


def main(out):
    os.makedirs(out, exist_ok=True)
    var, neu = [], []
    for name, src, ramp, hue in VARIANTEN:
        im = recolor(src, RAMPS[ramp], hue)
        im.save(os.path.join(out, "art_%s.png" % name))
        var.append((name, im))
    for name, fn in NEU:
        im = fn()
        im.save(os.path.join(out, "art_%s.png" % name))
        neu.append((name, im))
    bogen = [(f[4:-4], Image.open(os.path.join(SRC, f)).convert("RGBA"))
             for f in sorted(os.listdir(SRC)) if f.startswith("art_")]
    overview(os.path.join(os.path.dirname(out), "uebersicht.png"),
             [("Neu gezeichnet im Bogen-Stil (%d)" % len(neu), neu),
              ("Farbvarianten aus dem Bogen (%d)" % len(var), var),
              ("Bogen des Besitzers, pixelgenau ausgeschnitten (%d)" % len(bogen), bogen)])
    print("gespeichert:", len(VARIANTEN), "Varianten,", len(NEU), "neue Motive ->", out)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "gpt", "neu"))
