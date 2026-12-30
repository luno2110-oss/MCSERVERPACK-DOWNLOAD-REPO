#!/usr/bin/env python3
"""UI 2.0: bewegte Arena-Banner in Duelle und Turnier (Archiv „Kuby-Duelle-Turnier-Claude“, ChatGPT Astra, 25.12.2026).

Fahnen, Girlanden, Feuer, Wolken, Eis und Licht rechnet der Text-Shader laufend aus der Uhr des Clients (GameTime, Umlauf 16 s)
nach Quelle/arena.js des Archivs (Art 11 in tools/fx_shaders/rendertype_text.fsh), im Pack liegen keine Bildfolgen. Je Banner ein
Sprite block/fx/pvp/h<n> (3 Duelle, 4 Turnier): das Banner ohne Fahnen und Flammen (Deckkraft 254: Eis), darunter die Stoffe
mit einer Tabelle je Reihe, die Girlanden mit einer Tabelle je Spalte und der Bergkamm. Kennung 216 + Reihe wie bei den Minen der
Spawner: der Effekt steht genau in Zeile und Ebene des Standbilds „pvp/banner_…“, alles darüber bleibt unberührt.

Dazu h5, das Nordlicht in „Mein Rang“ (Archiv „Kuby-Trophaeen-Banner-Claude“, Motiv 2 der Art 11): Teile und Aufnahme liegen in
tools/assets/ui2/pvp/nord/ (nach einem neuen Entwurf nord/ausgabe.py, dann NORTH_STARS aus nord/lage.txt in den Shader).

    python3 tools/build_ui2_arena.py resourcepack/KubyUI                    Sprites ins Pack
    python3 tools/assets/ui2/pvp/arena/ausgabe.py <Archiv> <Ausgabe>        nach einem neuen Entwurf, danach
    python3 tools/build_ui2_arena.py uebernehmen <Ausgabe>                  Zahlen für den Shader stehen dann in lage.txt
"""
import json
import os
import shutil
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "tools", "assets", "ui2", "pvp", "arena")
NORD = os.path.join(ROOT, "tools", "assets", "ui2", "pvp", "nord")
STILL = os.path.join(ROOT, "tools", "assets", "ui2", "pvp", "pack")
SHADER = os.path.join(ROOT, "tools", "fx_shaders", "rendertype_text.fsh")
# Name im Entwurf, Datei, Nummer, Höhe des Sprites (auch im .vsh), Höhe einer Reihe des Standbilds (GUI-Pixel, MenuArt)
BANNER = [("Duelle", "duelle", 3, 224, 26), ("Turnier", "turnier", 4, 320, 35)]
BREIT = 1056


def apply(pack):
    out = os.path.join(pack, "assets/kuby/textures/block/fx/pvp")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    with open(SHADER, encoding="utf-8") as f:
        shader = f.read()
    for ordner in (SRC, NORD):
        with open(os.path.join(ordner, "lage.txt"), encoding="utf-8") as f:
            for zeile in f.read().splitlines():
                if zeile not in shader:
                    raise SystemExit("Shader passt nicht zu lage.txt: " + zeile)
    for _, datei, nr, _, _ in BANNER:
        shutil.copyfile(os.path.join(SRC, datei + ".png"), os.path.join(out, "h%d.png" % nr))
    shutil.copyfile(os.path.join(NORD, "halle.png"), os.path.join(out, "h5.png"))
    print("ok Arena: 3 Banner, %.1f MB" % (sum(e.stat().st_size for e in os.scandir(out)) / 1e6))


def uebernehmen(ausgabe):
    fahnen, girlanden = [], []
    for m, (name, datei, nr, hoch, reihe) in enumerate(BANNER):
        with open(os.path.join(ausgabe, name + ".json"), encoding="utf-8") as f:
            d = json.load(f)
        w, h = d["w"], d["h"]

        def roh(art):
            with open(os.path.join(ausgabe, "%s_%s.raw" % (name, art)), "rb") as f:
                return Image.frombytes("RGBA", (w, h), f.read())
        clean, original = roh("clean"), roh("original")
        still = Image.new("RGBA", (w, h))
        for i in range(3):
            still.paste(Image.open(os.path.join(STILL, "banner_%d_%d.png" % (m, i))).convert("RGBA"), (348 * i, 0))
        innen = (17, 17, w - 17, h - 17)
        assert still.crop(innen).tobytes() == original.crop(innen).tobytes() and still.crop(innen).getextrema()[3] == (255, 255)
        grund = still.copy()
        grund.paste(clean.crop(innen), innen[:2])
        for eis in d["ice"]:
            for k in eis["edge"]:
                x, y = k % w, k // w
                assert 17 <= x < w - 17
                if 17 <= y < h - 17:
                    grund.putpixel((x, y), grund.getpixel((x, y))[:3] + (254,))
        img = Image.new("RGBA", (BREIT, hoch), (0, 0, 0, 0))
        for i, c in enumerate([(255, nr, 216), (128, 255, 0), (11, 0, 0), (w >> 8, w & 255, reihe), (h >> 8, h & 255, m)]):
            img.putpixel((i, 0), c + (1,))
        img.paste(grund, (0, 1))
        at, tief = 0, 0
        for f in d["flags"]:
            rows = [r for r in f["rows"] if r["strip"]]
            xs = [s[2] for r in rows for s in r["strip"]]
            x0, y0, b = min(xs), rows[0]["y"], max(xs) - min(xs) + 1
            oben, weg = f["oben"], f["unten"] - f["oben"]
            for r in rows:
                assert abs(min(1, max(0, (r["y"] - oben) / weg)) - r["v"]) < 1e-9
                z = 1 + h + r["y"] - y0
                for i, j, x, _ in r["strip"]:
                    assert i == r["y"] * w + x
                    img.putpixel((at + x - x0, z), original.getpixel((j % w, j // w))[:3] + (255,))
                # linker und rechter Rand der Bahn: f = (x - links) / (rechts - links)
                a, e = r["strip"][0], r["strip"][-1]
                links, spanne = r["left"], r["right"] - r["left"]
                assert all(abs((s[2] - links) / spanne - s[3]) < 1e-9 for s in r["strip"])
                img.putpixel((at + b, z), (a[2] - x0, e[2] - x0, links - x0 + 16, 255))
                img.putpixel((at + b + 1, z), (spanne, 0, 0, 255))
            fahnen.append(((f["l"], round(oben, 1), round(oben + weg, 1), f["amp"]), (x0, y0, b, len(rows)), at))
            at += b + 2
            tief = max(tief, len(rows))
        gruppen = []
        for s in d["swags"]:
            if gruppen and s["x"] - gruppen[-1][-1]["x"] < 9:
                gruppen[-1].append(s)
            else:
                gruppen.append([s])
        for g in gruppen:
            # f = (x - x0) / (x1 - x0), das Ende kann im Entwurf fehlen
            x0 = g[0]["x"] - (0 if g[0]["f"] == 0 else round(g[0]["f"] * (g[-1]["x"] - g[0]["x"]) / (g[-1]["f"] - g[0]["f"])))
            x1 = x0 + round((g[-1]["x"] - g[0]["x"]) / (g[-1]["f"] - g[0]["f"]))
            y0 = min(s["first"] for s in g)
            for s in g:
                assert abs((s["x"] - x0) / (x1 - x0) - s["f"]) < 1e-9
                for y in range(s["first"], s["last"] + 3):
                    img.putpixel((at + s["x"] - x0, 2 + h + y - y0), original.getpixel((s["x"], y))[:3] + (255,))
                img.putpixel((at + s["x"] - x0, 1 + h), (s["first"] - y0, s["last"] - y0, 0, 255))
                tief = max(tief, 1 + s["last"] + 3 - y0)
            girlanden.append((x0, x1, y0, at))
            at += x1 - x0 + 1
        assert at <= BREIT and 1 + h + tief + (m == 0) <= hoch, (at, tief)
        if m == 0:
            for x, v in enumerate(d["ridge"]):
                if v is not None:
                    v = round(v * 256)
                    img.putpixel((x, hoch - 1), (v >> 8, v & 255, 0, 255))
        img.save(os.path.join(SRC, datei + ".png"), optimize=True)
        print(name, img.size, "Breite", at, "Tiefe", tief)
    z = lambda v: ("%g" % v) + ("" if "." in "%g" % v else ".0")  # noqa: E731
    zeilen = ["    vec4(%s), " % ", ".join(z(v) for v in a) for a, _, _ in fahnen], ["    ivec4(%d, %d, %d, %d), " % b for _, b, _ in fahnen]
    with open(os.path.join(SRC, "lage.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("const vec4 BANNER[11] = vec4[11](%s);\n" % "".join(zeilen[0]).replace("    ", "").rstrip(", "))
        f.write("const ivec4 BANNER_BOX[11] = ivec4[11](%s);\n" % "".join(zeilen[1]).replace("    ", "").rstrip(", "))
        f.write("const int BANNER_AT[11] = int[11](%s);\n" % ", ".join(str(c) for _, _, c in fahnen))
        f.write("const ivec4 SWAG[4] = ivec4[4](%s);\n" % ", ".join("ivec4(%d, %d, %d, %d)" % g for g in girlanden))


if __name__ == "__main__":
    if len(sys.argv) > 2 and sys.argv[1] == "uebernehmen":
        uebernehmen(sys.argv[2])
    else:
        apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "resourcepack", "KubyUI"))
