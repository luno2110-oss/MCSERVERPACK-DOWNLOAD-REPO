#!/usr/bin/env python3
"""Scoreboard in UI 2.0 (Archiv „Kuby-Scoreboard-Transparent-Claude“, ChatGPT 23.12.2026): übernimmt die fertigen Bilder und die
Schrift kubyplugins:hud2 (Fassung Glas) unverändert aus tools/assets/hud2/pack ins Pack. Die Fassung Klar hat nur andere Kacheln
(tools/assets/hud2/klar) und bekommt dafür die Schrift kubyplugins:hud2_klar, die Buchstaben sind dieselben. Gegenstück im Code: KubyScoreboard, KubyHud und HudMetrics
(Buchstabenbreiten und Kacheln müssen zusammenpassen). Das alte Aussehen (Schrift kubyplugins:sb) bleibt daneben bestehen.

    python3 tools/build_hud2.py resourcepack/KubyUI
"""
import json
import os
import shutil
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets", "hud2")
SRC, CLEAR = os.path.join(ROOT, "pack"), os.path.join(ROOT, "klar")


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
        shutil.copyfile(os.path.join(SRC, name), os.path.join(tex, name))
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
