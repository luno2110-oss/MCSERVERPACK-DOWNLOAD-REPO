#!/usr/bin/env python3
"""UI 2.0: fertige Pack-Teile aus dem Archiv „Kuby-UI-2.0-Belohnungen“ (ChatGPT, 21.12.2026) ins KubyUI-Pack legen.

Die Teile werden unverändert übernommen (keine Neuberechnung, keine kleinere Auflösung):
- 14 Texturen nach assets/kuby/textures/k/aurora/ (Bild-Fläche 1080 × 864 = 360 × 288 GUI-Pixel in dreifacher
  Auflösung, 8 Schriftschnitte, 5 Symbole)
- je Schrift die Provider aus fonts.json, angehängt an k/b0..b53 (Bild-Fläche ab U+F7B0) und k/h0..h8 (Schrift ab
  U+E600, Symbole ab U+EA00, Leerzeichen U+F2FF)

Läuft am Ende von build_headline.main() (also bei jedem Pack-Bau, nachdem build_kit die Ordner geleert hat) und
einzeln: python3 tools/build_aurora.py resourcepack/KubyUI
Die Code-Seite (Codepunkte, Laufweiten) steht in ui/Aurora.java und ui/KubyType.java; beides gehört zusammen.
"""
import json
import os
import shutil
import sys

SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets", "ui2", "belohnungen")


def _aurora(p):
    return "kuby:k/aurora/" in p.get("file", "") or (p.get("type") == "space" and list(p.get("advances", {})) == ["\uf2ff"])


def apply(pack):
    tex = os.path.join(pack, "assets/kuby/textures/k/aurora")
    os.makedirs(tex, exist_ok=True)
    pngs = sorted(f for f in os.listdir(SRC) if f.endswith(".png"))
    for f in pngs:
        shutil.copyfile(os.path.join(SRC, f), os.path.join(tex, f))
    with open(os.path.join(SRC, "fonts.json"), encoding="utf-8") as f:
        fonts = json.load(f)
    fdir = os.path.join(pack, "assets/kuby/font/k")
    for name, extra in fonts.items():
        path = os.path.join(fdir, name + ".json")
        if not os.path.exists(path):
            raise SystemExit("fehlt: %s (erst build_kit/build_headline laufen lassen)" % path)
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        used = set()
        for p in data["providers"]:
            if _aurora(p):
                continue
            for row in p.get("chars", []):
                used |= set(row)
            used |= set(p.get("advances", {}))
        used.discard("\u0000")
        mine = set()
        for p in extra:
            for row in p.get("chars", []):
                mine |= set(row)
            mine |= set(p.get("advances", {}))
        mine.discard("\u0000")
        clash = used & mine
        if clash:
            raise SystemExit("%s: Zeichen doppelt belegt: %s" % (name, sorted("%04X" % ord(c) for c in clash)[:8]))
        data["providers"] = [p for p in data["providers"] if not _aurora(p)] + extra
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=True, separators=(",", ":"))
    print("ok UI 2.0 Belohnungen:", len(pngs), "Texturen,", len(fonts), "Schriften")


if __name__ == "__main__":
    apply(sys.argv[1] if len(sys.argv) > 1 else "resourcepack/KubyUI")
