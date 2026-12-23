#!/usr/bin/env python3
"""Scoreboard in UI 2.0 (Archiv „Kuby-Scoreboard-Transparent-Claude“, ChatGPT 23.12.2026): übernimmt die fertigen Bilder und die
Schrift kubyplugins:hud2 (Fassung Glas) aus tools/assets/hud2/pack ins Pack; nur die Buchstaben bekommen eine schwarze Kontur. Die Fassung Klar hat nur andere Kacheln
(tools/assets/hud2/klar) und bekommt dafür die Schrift kubyplugins:hud2_klar, die Buchstaben sind dieselben. Gegenstück im Code: KubyScoreboard, KubyHud und HudMetrics
(Buchstabenbreiten und Kacheln müssen zusammenpassen). Das alte Aussehen (Schrift kubyplugins:sb) bleibt daneben bestehen.

    python3 tools/build_hud2.py resourcepack/KubyUI
"""
import json
import os
import shutil
import sys

from PIL import Image, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets", "hud2")
SRC, CLEAR = os.path.join(ROOT, "pack"), os.path.join(ROOT, "klar")


CELL = (30, 27)     # Zeichenfeld in den Bildern aus dem Archiv (3 Bildpunkte je Pixel im Spiel)
FINE = 5            # jeder Bildpunkt wird 5 x 5 groß: 15 Bildpunkte je Pixel im Spiel
EDGE = 8            # Kontur 8/15 Pixel: bei GUI 2, 3 und 4 überall genau 1, 2 und 2 Bildschirmpunkte dick (siehe outlined)
PAD, WIDE = 15, 120  # Platz rundherum (1 Pixel im Spiel), Feldbreite


def outlined(path):
    """Buchstaben mit schwarzer Kontur rundherum (Luca 23.12.2026): der helle Körper bleibt, wie er im Archiv ist, der bläuliche
    Schatten rechts und unten fällt weg.

    Eine Kontur von 1/3 Pixel (das Raster des Archivs) wird bei GUI 4 mal 1, mal 2 Bildschirmpunkte dick und sieht dann wie ein
    Schatten aus. Die Kanten liegen auf Dritteln eines Pixels; dafür ist jede Dicke zwischen 0,5 und 0,5417 Pixel bei GUI 2, 3
    und 4 auf allen Seiten gleich dick. 8/15 ist die gröbste Teilung, die das trifft.

    Ein fast unsichtbarer Messpunkt macht jedes Zeichen für Minecraft genau 2 Pixel breiter als im Archiv (HudMetrics.ADV);
    KubyHud.run zieht sie wieder ab."""
    src = Image.open(path).convert("RGBA")
    cols, rows = src.width // CELL[0], src.height // CELL[1]
    high = CELL[1] * FINE + 2 * PAD
    out = Image.new("RGBA", (cols * WIDE, rows * high))
    for r in range(rows):
        for c in range(cols):
            cell = src.crop((c * CELL[0], r * CELL[1], (c + 1) * CELL[0], (r + 1) * CELL[1]))
            box = cell.getchannel("A").getbbox()
            if box is None:
                continue
            advance = int(0.5 + box[2] / 3) + 1
            body = Image.new("L", cell.size)
            body.putdata([255 if p[3] > 128 and p[2] > 128 else 0 for p in cell.getdata()])
            right = body.getbbox()[2]
            if 3 * advance - right < 2:
                raise ValueError(f"{path}: Zeichen {r},{c} hat rechts zu wenig Platz für die Kontur")
            size = (cell.width * FINE, cell.height * FINE)
            mask = Image.new("L", (size[0] + 2 * PAD, high))
            mask.paste(body.resize(size, Image.NEAREST), (PAD, PAD))
            glyph = Image.new("RGBA", mask.size)
            glyph.paste((0, 0, 0, 255), (0, 0), mask.filter(ImageFilter.MaxFilter(2 * EDGE + 1)))
            fine = Image.new("RGBA", mask.size)
            fine.paste(cell.convert("RGB").resize(size, Image.NEAREST), (PAD, PAD))
            glyph.paste(fine, (0, 0), mask)
            glyph.putpixel((15 * (advance + 1) - 1, high - 1), (0, 0, 0, 1))
            if glyph.getbbox()[2] != 15 * (advance + 1):
                raise ValueError(f"{path}: Zeichen {r},{c} ist breiter als gedacht")
            out.paste(glyph.crop((0, 0, WIDE, high)), (c * WIDE, r * high))
    return out


def build(out):
    base = os.path.join(out, "assets", "kubyplugins")
    tex = os.path.join(base, "textures", "hud2")
    shutil.rmtree(tex, ignore_errors=True)
    os.makedirs(tex)
    os.makedirs(os.path.join(base, "font"), exist_ok=True)
    with open(os.path.join(SRC, "hud2.json"), encoding="utf-8") as f:
        font = json.load(f)
    files = [p["file"].split("/")[1] for p in font["providers"] if p["type"] == "bitmap"]
    for name in files:
        if name.startswith("type"):
            outlined(os.path.join(SRC, name)).save(os.path.join(tex, name), optimize=True)
        else:
            shutil.copyfile(os.path.join(SRC, name), os.path.join(tex, name))
    for p in font["providers"]:
        if p["type"] == "bitmap" and "/type" in p["file"]:
            p["ascent"] += 1
            p["height"] += 2
    with open(os.path.join(base, "font", "hud2.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(font, f, ensure_ascii=True, indent=1)
    tex = os.path.join(base, "textures", "hud2_klar")
    shutil.rmtree(tex, ignore_errors=True)
    os.makedirs(tex)
    clear = {"providers": []}
    for p in font["providers"]:
        if p["type"] == "bitmap":
            name = p["file"].split("/")[1]
            if name.startswith("type"):
                continue
            shutil.copyfile(os.path.join(CLEAR, name), os.path.join(tex, name))
            p = dict(p, file="kubyplugins:hud2_klar/" + name)
        clear["providers"].append(p)
    with open(os.path.join(base, "font", "hud2_klar.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(clear, f, ensure_ascii=True, indent=1)
    print("ok Scoreboard UI 2.0:", len(files), "Bilder Glas,", len(clear["providers"]) - 1, "Bilder Klar")


if __name__ == "__main__":
    build(sys.argv[1])
