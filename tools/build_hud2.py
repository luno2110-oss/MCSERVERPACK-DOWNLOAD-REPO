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

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets", "hud2")
SRC, CLEAR = os.path.join(ROOT, "pack"), os.path.join(ROOT, "klar")


PAD = 3          # Rand um jedes Zeichen in Bildpunkten (= 1 Pixel im Spiel): Platz für die Kontur, das Raster bleibt
CELL = (30, 27)  # Zeichenfeld in type0..2.png


def outlined(path):
    """Buchstaben mit dünner schwarzer Kontur rundherum (Luca 23.12.2026): der helle Körper bleibt, wie er im Archiv ist, der
    bläuliche Schatten rechts und unten fällt weg. 1 Bildpunkt = 1/3 Pixel im Spiel. Ein fast unsichtbarer Messpunkt macht jedes
    Zeichen für Minecraft genau 2 Pixel breiter als im Archiv (HudMetrics.ADV); KubyHud.run zieht sie wieder ab."""
    src = Image.open(path).convert("RGBA")
    cols, rows = src.width // CELL[0], src.height // CELL[1]
    cw, ch = CELL[0] + 2 * PAD, CELL[1] + 2 * PAD
    out = Image.new("RGBA", (cols * cw, rows * ch))
    a, b = src.load(), out.load()
    for r in range(rows):
        for c in range(cols):
            body, ink = {}, 0
            for y in range(CELL[1]):
                for x in range(CELL[0]):
                    p = a[c * CELL[0] + x, r * CELL[1] + y]
                    if p[3]:
                        ink = max(ink, x + 1)
                    if p[3] > 128 and p[2] > 128:
                        body[c * cw + PAD + x, r * ch + PAD + y] = p[:3] + (255,)
            for x, y in body:
                for dx in (-1, 0, 1):
                    for dy in (-1, 0, 1):
                        b[x + dx, y + dy] = (0, 0, 0, 255)
            for q, p in body.items():
                b[q] = p
            if ink:
                b[c * cw + 3 * (int(0.5 + ink / 3) + 1) + 2, r * ch + ch - 1] = (0, 0, 0, 1)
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
            p["ascent"] += PAD // 3
            p["height"] += 2 * PAD // 3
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
