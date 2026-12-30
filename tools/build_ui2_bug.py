#!/usr/bin/env python3
"""UI 2.0: Bug-Menü (/bug) aus dem Archiv „Kuby-Bugmenue-Claude“ (ChatGPT Astra, 25.12.2026).

Zwei Schritte:
1. Aufnehmen (nur nach einem neuen Entwurf, braucht Edge): tools/assets/ui2/bug/ausgabe/ausgabe.py zeichnet mit dem Code des Entwurfs
   Platten, Auflagen und jede Bewegung mit 20 Bildern je Sekunde; „build_ui2_bug.py aufnehmen <Ordner>“ zerlegt die Bewegungen in
   Kacheln, wirft (fast) gleiche Bilder zusammen und legt alles unter tools/assets/ui2/bug/ ab.
2. Bauen (bei jedem Pack-Bau): Platten und Auflagen als Schriften kuby:k/v*, Bewegungen als Sprites block/fx/bug/, Code-Seite
   ui/BugArt.java. Technik wie tools/build_ui2_duo.py; die Wolken laufen im Text-Shader (Kennung 247, Nummern 2 bis 4).
"""
import json
import math
import os
import re
import shutil
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_ui2_duo as U  # noqa: E402
import build_ui2_jshop as J  # noqa: E402

D = J.D
SRC = os.path.join(J.ROOT, "tools", "assets", "ui2", "bug")
JAVA = os.path.join(os.path.dirname(J.JAVA), "BugArt.java")
TICKS = 554, 4800                      # Umlauf der Nacht und des Abends
FIRST_A = 208                          # davor liegen die Kacheln von Statistik und Duo-RTP (Kennung 248)
FIRST_B = 12                           # ebenso (Kennung 250)
KLEINE = 300                           # so viele 32er-Kacheln höchstens (256 mit Kennung 246, dazu der Rest von 248)
# Reihenfolge der Bewegungen einer Szene: Stufe, Namen
SZENEN = {
    "nacht": [["n_mond"], ["n_stern", "n_schnuppe"], ["#2"], ["n_fahne", "n_fluss", "n_baum"], ["n_feder"], ["e_lantern"]],
    "lupe": [["e_lens", "e_wing"]],
    "sand": [["e_sand"]],
    "jaeger": [["#3"], ["h_schein"], ["h_voegel"], ["h_band"], ["h_pflanze"], ["h_glas"], ["h_licht"], ["h_funke"], ["h_glanz"]],
    "lohn": [["#4"], ["r_schein"], ["r_schnuppe"], ["r_grund"], ["r_pflanze"], ["r_licht"], ["r_sterne"], ["r_spur"], ["r_glanz"]],
}


def bild(*name):
    return Image.open(os.path.join(SRC, *name)).convert("RGBA")


# ---------------------------------------------------------------- Aufnehmen

def zusammen(a, grenze):
    """Bilder, die sich höchstens um grenze (von 255) unterscheiden, einmal: Nummer je Bild, behaltene Bilder."""
    import numpy as np
    p = a.astype(np.int16)
    p[..., :3] = p[..., :3] * a[..., 3:] // 255
    f = p.reshape(len(a), -1)
    keep, index = [], []
    for i in range(len(f)):
        if keep:
            d = np.abs(f[keep] - f[i]).max(1)
            j = int(d.argmin())
            if d[j] <= grenze:
                index.append(j)
                continue
        keep.append(i)
        index.append(len(keep) - 1)
    return index, keep


def zerlege(auftrag):
    import numpy as np
    pfad, name, m = auftrag
    n = len(range(0, m["n"], m["step"]))
    a = np.fromfile(os.path.join(pfad, name + ".raw"), np.uint8).reshape(n, m["h"], m["w"], 4)
    a = np.where(a[..., 3:] > 2, a, 0).astype(np.uint8)
    grenze = 3 if re.search("mond|schein|licht|lantern", name) else 6
    ys, xs = np.where(a[..., 3].any(0))
    if not len(ys):
        return name, []
    x0, x1, y0, y1 = int(xs.min()), int(xs.max()) + 1, int(ys.min()), int(ys.max()) + 1
    out = []

    def kachel(size, x, y):
        b = a[:, y:min(y + (62 if size == 64 else 31), y1), x:min(x + size, x1)]
        if not b.size or not b[..., 3].any():
            return None
        index, keep = zusammen(b, grenze)
        return size, x, y, b[keep], index
    for y in range(y0, y1, 62):
        for x in range(x0, x1, 64):
            gross = kachel(64, x, y)
            if not gross:
                continue
            klein = [k for k in (kachel(32, x + i * 32, y + j * 31) for j in (0, 1) for i in (0, 1)) if k]
            wahl = []
            for teile in ([gross], klein):
                fertig = []
                for size, kx, ky, bilder, index in teile:
                    order = []
                    for i in index:
                        if order and order[-1][0] == i:
                            order[-1][1] += m["step"]
                        else:
                            order.append([i, m["step"]])
                    fertig.append((dict(size=size, x=m["x"] + kx, y=m["y"] + ky, w=bilder.shape[2], h=bilder.shape[1], order=order), bilder))
                wahl.append(fertig)
            out.append(wahl)
    return name, out


def aufnehmen(pfad):
    import concurrent.futures as cf
    with open(os.path.join(pfad, "meta.json"), encoding="utf-8") as f:
        meta = json.load(f)
    for ordner in ("platten", "auflagen", "wolken", "bewegung"):
        os.makedirs(os.path.join(SRC, ordner), exist_ok=True)
    for f in sorted(os.listdir(pfad)):
        ziel = {"p_": "platten", "a_": "auflagen", "b_": "wolken"}.get(f[:2])
        if ziel and f.endswith(".png"):
            Image.open(os.path.join(pfad, f)).convert("RGBA").save(os.path.join(SRC, ziel, f[2:]), optimize=True)
    # Funkeln nach dem Speichern: läuft einmal ab, deshalb als Auflagen statt als Schleife
    import numpy as np
    m = meta.get("f_e_saved")
    for i, b in enumerate(() if not m else np.fromfile(os.path.join(pfad, "f_e_saved.raw"), np.uint8).reshape(m["n"], m["h"], m["w"], 4)):
        img = Image.new("RGBA", (54, 96), (0, 0, 0, 0))
        img.paste(Image.fromarray(b), (0, 0))
        img.save(os.path.join(SRC, "auflagen", "saved_%d.png" % i), optimize=True)
    aufgaben = [(pfad, k, m) for k, m in meta.items() if k.startswith("f_") and k != "f_e_saved"]
    info, texel = {}, 0
    with cf.ProcessPoolExecutor(min(8, os.cpu_count())) as ex:
        alle = list(ex.map(zerlege, aufgaben))
        # je 64er-Feld die sparsamere Teilung; sind es zu viele kleine Kacheln, zuerst die Felder groß nehmen, die am wenigsten kosten
        felder = [(sum(len(b) for _, b in klein), len(gross[0][1]) * 4, len(klein), n, i)
                  for n, (_, liste) in enumerate(alle) for i, (gross, klein) in enumerate(liste)]
        gross_ = {(n, i) for k, g, _, n, i in felder if g <= k}
        zahl = sum(z for *_, z, n, i in felder if (n, i) not in gross_)
        for k, g, z, n, i in sorted(felder, key=lambda f: (f[1] - f[0]) / f[2]):
            if zahl <= KLEINE:
                break
            if (n, i) not in gross_:
                gross_.add((n, i))
                zahl -= z
        for n, (name, liste) in enumerate(alle):
            kacheln = [k for i, (gross, klein) in enumerate(liste) for k in (gross if (n, i) in gross_ else klein)]
            if not kacheln:
                continue
            zelle = max(k["size"] for k, _ in kacheln)
            zahl_ = sum(len(b) for _, b in kacheln)
            cols = 2048 // zelle
            bogen = Image.new("RGBA", (min(zahl_, cols) * zelle, -(-zahl_ // cols) * zelle), (0, 0, 0, 0))
            i = 0
            for k, bilder in kacheln:
                k["ab"], k["n"] = i, len(bilder)
                texel += len(bilder) * k["size"] ** 2
                for b in bilder:
                    bogen.paste(Image.fromarray(b), (i % cols * zelle, i // cols * zelle))
                    i += 1
            bogen.save(os.path.join(SRC, "bewegung", name[2:] + ".png"), optimize=True)
            info[name[2:]] = dict(zelle=zelle, cols=cols, kacheln=[k for k, _ in kacheln])
    baender = {k[2:]: v for k, v in meta.items() if k.startswith("b_")}
    with open(os.path.join(SRC, "bewegung.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(dict(baender=baender, folgen=info), f, separators=(",", ":"))
    print("ok aufgenommen: %d Bewegungen, %d Kacheln, %.1f Mio. Bildpunkte" % (len(info), sum(len(v["kacheln"]) for v in info.values()), texel / 1e6))


# ---------------------------------------------------------------- Auflagen

def auflagen():
    out = []
    for f in sorted(os.listdir(os.path.join(SRC, "auflagen"))):
        name = f[:-4]
        img = bild("auflagen", f)
        ys = ([68 + 35 * i for i in range(5)] if name.startswith("zeile_") else [73] if name.startswith("kopf_")
              else [97 + (img.height // D - 1) * i for i in range(4 if img.height // D < 50 else 2)] if name.startswith("gold_")
              else [146] if name.startswith("icon_") else [250, 253] if name.startswith("blatt_")
              else [252] if name.startswith("taste_") else [15] if name.startswith("juwel_") else [71] if name.startswith("saved_")
              else [241] if name == "info" else None)
        if name.startswith("gold_"):   # 33 px hohe Tasten stehen alle 37, 68 px hohe alle 73
            hoch = img.height // D > 50
            ys = [97 + (73 if hoch else 37) * i for i in range(2 if hoch else 4)]
        # was unter 10 % deckt, zeigt der Text-Shader nicht
        out.append(dict(name=name, img=img, ys=ys, rows=[img.height // D], w=img.width // D, h=img.height // D))
    return out


# ---------------------------------------------------------------- Bewegungen

# linke obere Ecke des Himmels im Fenster (Bildpunkte); die Questbanner tragen sich in tools/build_ui2_quest.py ein
LAGE = {"n": (36, 216), "h": (0, 225), "r": (0, 480)}


def wolken(out, tag, szene, takt, grund, links=False):
    """Himmel (oder nur seine Maske) mit mehreren Wolkenbändern, die in einem Umlauf je genau einmal durchlaufen.
    links: Die Uhr läuft rückwärts, die Wolken ziehen nach links."""
    maske = bild("wolken", szene + "_maske.png").getchannel("A")
    ox, oy = LAGE[szene]
    x0, y0, x1, y1 = maske.getbbox()
    x0, x1 = max(x0, 31 if szene in "hr" else 0), min(x1, 1048)
    cw, ch = x1 - x0, y1 - y0
    baender = []
    k = 0
    while os.path.exists(os.path.join(SRC, "wolken", "%s_wolke%d.png" % (szene, k))):
        b = bild("wolken", "%s_wolke%d.png" % (szene, k))
        m = INFO["baender"].get("%s_wolke%d" % (szene, k), dict(oben=0, deck=1))
        box = b.getchannel("A").getbbox()
        streifen = b.crop((0, box[1], b.width, box[3]))
        # Spalte 0 des Bands liegt unter Spalte 0 des Ausschnitts
        rolle = Image.new("RGBA", streifen.size)
        s = x0 % b.width
        rolle.paste(streifen.crop((s, 0, b.width, streifen.height)), (0, 0))
        if s:
            rolle.paste(streifen.crop((0, 0, s, streifen.height)), (b.width - s, 0))
        top = m["oben"] + box[1] - y0
        if top < 0:
            rolle, top = rolle.crop((0, -top, rolle.width, rolle.height)), 0
        baender.append((rolle, top, round(255 * m["deck"])))
        k += 1
    w = -(-max(cw, *(b.width for b, _, _ in baender)) // 16) * 16
    hoch = 2 + ch + sum(b.height for b, _, _ in baender)
    h = -(-hoch // 16) * 16
    x, y = ox + x0, oy + y0
    gx, gy = x // D, y // D
    bw, bh = cw / D, ch / D
    gh = math.ceil(y / D - gy + bh)
    kopf = [None, None, (7, len(baender), 0 if grund else 1), (int(bw) % 256, int(bw % 1 * 256), gh), (int(bh), int(bh % 1 * 256), int(bw) // 256),
            (int((x / D - gx) * 256), int((y / D - gy) * 256), 0), (cw // 256, cw % 256, ch)]
    for b, top, deck in baender:
        kopf += [(b.width // 256, b.width % 256, b.height), (top, deck, 0)]
    himmel = bild("wolken", szene + "_himmel.png").convert("RGB").convert("RGBA") if grund else Image.new("RGBA", maske.size)
    himmel.putalpha(maske.point(lambda v: max(1, v)))
    himmel = himmel.crop((x0, y0, x1, y1))
    strip = []
    for uhr in ((0, 0), (255, 0), (255, 255), (0, 255)):
        kopf[0], kopf[1] = (255, tag, 247), uhr + (0,)
        img = U.steuer(w, h, kopf)
        img.paste(himmel, (0, 1))
        r = 1 + ch
        for b, _, _ in baender:
            img.paste(b, (0, r))
            r += b.height
        for i in range(cw):            # Wolken vor dem Mond sind heller
            img.putpixel((i, r), (round(255 * max(0, 1 - abs(x0 + i - 333) / 103)) if szene == "n" else 0, 0, 0, 255))
        strip.append(img)
    zeiten = [round(takt * (i + 1) / 4) - round(takt * i / 4) for i in range(4)]
    U.sichern(out, "c%d" % tag, strip, {"interpolate": True, "width": w, "height": h,
                                        "frames": [{"index": (4 - i) % 4 if links else i, "time": zeiten[i]} for i in range(4)]})
    with open(os.path.join(J.ROOT, "tools", "fx_shaders", "rendertype_text.vsh"), encoding="utf-8") as f:
        if "vec2(%d.0, %d.0)" % (w, h) not in f.read():
            raise SystemExit("Wolkenbild %d: Maße %d × %d stehen nicht im Shader (rendertype_text.vsh, Kennung 247)" % (tag, w, h))
    return "c%d" % tag, gx, gy, math.ceil(x / D - gx + bw), gh


INFO = {}


def bewegungen(pack):
    out = os.path.join(pack, "assets/kuby/textures/block/fx/bug")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    with open(os.path.join(SRC, "bewegung.json"), encoding="utf-8") as f:
        INFO.update(json.load(f))
    k = U.Kacheln(out)
    k.tags.update(a=FIRST_A, b=FIRST_B, d=0)
    result, texel = {}, 0
    for szene, stufen in SZENEN.items():
        for i, namen in enumerate(stufen):
            liste = result.setdefault("%s%d" % (szene, i), [])
            for name in namen:
                if name[0] == "#":
                    tag = int(name[1:])
                    liste.append(wolken(out, tag, "nhr"[tag - 2], TICKS[tag > 2], tag == 4))
                    continue
                for folge in sorted((n for n in INFO["folgen"] if re.fullmatch(name + r"\d*", n)), key=lambda n: (len(n), n)):
                    m = INFO["folgen"][folge]
                    bogen, z, cols = bild("bewegung", folge + ".png"), m["zelle"], m["cols"]
                    for t in m["kacheln"]:
                        bilder = [bogen.crop((c % cols * z, c // cols * z, c % cols * z + t["w"], c // cols * z + t["h"]))
                                  for c in range(t["ab"], t["ab"] + t["n"])]
                        texel += t["n"] * t["size"] ** 2
                        # Die Vorlage hat 256 Nummern je Größe: erst die freien 32er-Nummern (Kennung 246), dann den Rest von 248
                        art = "b" if t["size"] == 64 else "d" if k.tags["d"] < 256 else "a"
                        if k.tags[art] > 255:
                            raise SystemExit("zu viele Bewegungen (%s)" % art)
                        folge_ = [bilder[c] for c, dauer in t["order"] for _ in range(dauer)]
                        liste.append(schreibe(k, art, t, folge_))
    if k.tags["b"] > 128:
        raise SystemExit("zu viele große Kacheln: ab 128 liegen die Questbanner (tools/build_ui2_quest.py)")
    print("ok Bug-Menü: Bewegungen %d + %d Kacheln (32 px), %d (64 px), %.1f Mio. Bildpunkte"
          % (k.tags["d"], k.tags["a"] - FIRST_A, k.tags["b"] - FIRST_B, texel / 1e6))
    return result


def schreibe(k, art, t, folge):
    """Kacheln.schreibe mit fester Sorte."""
    voll = k.tags["a"]
    if art == "d":
        k.tags["a"] = 256
    try:
        return k.schreibe(t["size"], (0, 0, t["w"], t["h"]), folge, t["x"], t["y"])
    finally:
        if art == "d":
            k.tags["a"] = voll


# ---------------------------------------------------------------- Schriften und Java

def apply(pack, write_java=True):
    plates = {}
    for f in sorted(os.listdir(os.path.join(SRC, "platten"))):
        b = J.Blatt()
        b.im = bild("platten", f)
        plates[f[:-4]] = b
    # Fläche der Quest- und Battlepass-Seiten mit bewegtem Banner (tools/build_ui2_quest.py): als Platte liegen Rahmen und Banner so früh im Text, dass die
    # Bewegungen darüber und die Schrift darüber Platz haben
    quelle = os.path.join(J.ROOT, "tools", "assets", "ui2", "pass", "pack")
    schatz = os.path.join(J.ROOT, "tools", "assets", "ui2", "schatz", "wolken")
    for name, ordner, banner, y in (("quest_tal", quelle, "row_trail_66", 156), ("quest_gilde", quelle, "row_guild_66", 240),
                                    ("quest_schatz", schatz, "p_grund", 237), ("quest_schatz_still", quelle, "row_vault_51", 237),
                                    ("quest_schatz_hoch", schatz, "q_grund", 237), ("quest_schatz_hoch_still", quelle, "row_vault_80", 237)):
        b = J.Blatt()
        b.im = Image.open(os.path.join(quelle, "rahmen.png")).convert("RGBA")
        b.im.alpha_composite(Image.open(os.path.join(ordner, banner + ".png")).convert("RGBA"), (18, y))
        plates[name] = b
    # Podest der Trophäen-Rangliste: dieselbe Szene wie „jaeger“, drei Bildpunkte tiefer. „podest.png“ ist das Standbild ohne die
    # Teile, die sich bewegen (Bänder, Sterne, Himmel).
    pvp = os.path.join(J.ROOT, "tools", "assets", "ui2", "pvp")
    for name in ("quest_podest", "quest_podest_still"):
        b = J.Blatt()
        b.im = Image.open(os.path.join(pvp, "pack", "rahmen_ohne_linie.png")).convert("RGBA")
        if name.endswith("_still"):
            for i in range(3):
                for j in range(2):
                    b.im.alpha_composite(Image.open(os.path.join(pvp, "pack", "podest_%d_%d.png" % (i, j))).convert("RGBA"),
                                         (18 + 348 * i, 219 + 306 * j))
        else:
            b.im.alpha_composite(Image.open(os.path.join(pvp, "nord", "podest.png")).convert("RGBA"), (18, 219))
        plates[name] = b
    tex = os.path.join(pack, "assets/kuby/textures/k/bug")
    shutil.rmtree(tex, ignore_errors=True)
    os.makedirs(tex)
    codes = J.Codes()
    fonts = {s: [] for s in list(range(9)) + [36, 72, 90]}
    java_plates, advs = J.kacheln(plates, codes, fonts, tex)
    arts = J.reihen(auflagen(), codes, fonts, tex)
    fdir = os.path.join(pack, "assets/kuby/font/k")
    with open(os.path.join(fdir, "h0.json"), encoding="utf-8") as f:
        space = [p for p in json.load(f)["providers"] if p["type"] == "space"]
    for shift, entries in fonts.items():
        out = space + [{"type": "bitmap", "file": "kuby:k/bug/%s.png" % e["file"], "height": e["height"], "ascent": 7 - shift,
                        "chars": e["chars"]} for e in entries]
        with open(os.path.join(fdir, "v%d.json" % shift), "w", encoding="utf-8") as f:
            json.dump({"providers": out}, f, ensure_ascii=True, separators=(",", ":"))
    fx = bewegungen(pack)
    if write_java:
        with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
            f.write(java(java_plates, advs, arts, fx))
    print("ok Bug-Menü: %d Platten, %d Kacheln, %d Auflagen" % (len(plates), len(advs), len(arts)))


def java(plates, advs, arts, fx):
    def text(v):
        return "".join("\\u%04x" % c for c in v)
    order = sorted(advs)
    return """package de.kuby.kubyplugins.ui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.kuby.kubyplugins.ui.JewelArt.Art;
import de.kuby.kubyplugins.ui.JewelArt.Fx;
import de.kuby.kubyplugins.ui.JewelArt.Row;

/**
 * Bilder des Bug-Menüs (Schriften kuby:k/v*). ERZEUGT von tools/build_ui2_bug.py aus tools/assets/ui2/bug/, nicht von Hand ändern.
 * Aufbau wie {@link JewelArt}. Bewegungen heißen nach Szene und Stufe („nacht0“ unten bis „nacht5“ oben).
 */
public final class BugArt {
    private BugArt() {}

    private static final Map<String, String> PLATES = new LinkedHashMap<>();
    private static final Map<String, Art> ARTS = new LinkedHashMap<>();
    private static final Map<String, List<Fx>> FX = new LinkedHashMap<>();
    private static final String TILE_CODES = "%s";
    private static final String TILE_ADV = "%s";

    private static void put(Art a) {
        ARTS.put(a.name(), a);
    }

    static {
%s
%s
        scenes();
    }

    private static void scenes() {
%s
    }

    static String plate(String name) {
        return PLATES.get(name);
    }

    static int tileAdvance(char c) {
        return TILE_ADV.charAt(java.util.Arrays.binarySearch(TILE_CODES.toCharArray(), c)) - 0x100;
    }

    public static Art get(String name) {
        return ARTS.get(name);
    }

    static Map<String, Art> all() {
        return ARTS;
    }

    public static List<Fx> fx(String scene) {
        return FX.getOrDefault(scene, List.of());
    }
}
""" % (text(order), text(0x100 + advs[c] for c in order),
       "\n".join('        PLATES.put("%s", "%s");' % (n, text(c)) for n, c in plates), "\n".join(J.java_arts(arts)),
       "\n".join('        FX.put("%s", List.of(new Fx[]{%s}));' % (n, ", ".join('new Fx("%s", %d, %d, %d, %d)' % t for t in ts))
                 for n, ts in fx.items()))


if __name__ == "__main__":
    if len(sys.argv) > 2 and sys.argv[1] == "aufnehmen":
        aufnehmen(sys.argv[2])
    else:
        apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(J.ROOT, "resourcepack", "KubyUI"))
