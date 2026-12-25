#!/usr/bin/env python3
"""Itemshop (Server-Shop im SMP) nach dem Archiv „Kuby-Itemshop“ von ChatGPT Astra, 24.12.2026.

Quelle: tools/assets/ui2/ishop/ (unverändert aus dem Archiv). Dieselbe Technik wie der Juwelenshop (Platten und Auflagen, siehe
build_ui2_jshop.py), aber eigene Schriften kuby:k/s*, Bilder unter textures/k/ishop/ und die Code-Seite ui/ItemShopArt.java. Die
Bewegungen liegen beim Juwelenshop (textures/block/fx/shop/, Nummern ab 128), darum läuft dieser Bau immer nach ihm.

Item-Bilder: ein Bogen mit allen 479 Materialien des Shops (Zellen 64 × 64) und einer mit den 13 Kuby-Werkzeugen. Der Client
vergrößert sie auf 25 px (Bereiche), 29 px (Daily), 48 px (Wochenende) und 58 px (Rückfrage).

    python3 tools/build_ui2_ishop.py resourcepack/KubyUI
"""
import json
import math
import os
import shutil
import sys

from PIL import Image

import build_ui2_jshop as J
import build_ui2_kulisse
from build_ui2_jshop import D, H, PLATE, TH, TW, W, Blatt, adv, ink, leer, rgba, schnitt, spur, streifen

SRC = os.path.join(J.ROOT, "tools", "assets", "ui2", "ishop")
JAVA = os.path.join(os.path.dirname(J.JAVA), "ItemShopArt.java")
FARBE = {"blocks": "#ffbb73", "food": "#aff071", "redstone": "#ff7774", "deco": "#f8a5da", "daily": "#72ffcb", "weekend": "#edabff"}
BEREICHE = ["blocks", "food", "redstone", "deco", "daily", "weekend"]
REITER = [50, 45, 56, 48, 47, 74]
GLOW = ("#030313cf", 6, 4)
FUSS = ["ui_zurueck", "search", "box", "sell"]
# Größe eines Item-Bilds und die Oberkanten, an denen der Shop es zeichnet
ITEMS = {25: (81, 156), 29: (81, 167), 48: (104,), 58: (65,)}
MARKE = 128


def rund(v):
    return math.floor(v + .5)


def teil(name):
    p = os.path.join(SRC, "teile", name + ".png")
    if name not in J._src and os.path.exists(p):
        J._src[name] = Image.open(p).convert("RGBA")
    return J.src(name)


def bild(b, name, x, y, w, h=None, glow=None):
    """sprite() aus canvas.js: eingepasst, Mitte x, y, ohne Glättung."""
    h = h or w
    img = teil(name)
    r = min(w / img.width, h / img.height)
    iw, ih = img.width * r, img.height * r
    img = img.resize((max(1, rund(iw * D)), max(1, rund(ih * D))), Image.LANCZOS if name == "schliessen" else Image.NEAREST)
    b.put(img, rund((x - iw / 2) * D), rund((y - ih / 2) * D), glow)


def taste(b, x, y, w, h, skin, icon=None):
    teil("skin_" + skin)
    b.kasten(x, y, w, h, skin)
    if icon:
        s = min(h - 4, w * .24)
        bild(b, icon, x + s / 2 + 5, y + h / 2, s)


def schild(b, cx, cy, w, h, c):
    x, y = cx - w / 2, cy - h / 2
    b.fill(schnitt(x, y, w, h), rgba("#080a1bf5"), glow=("#02010c", 6, 4))
    b.kante(x, y, w, h, [c, c + "98"])


# ---------------------------------------------------------------- Platten

def kopf(icon, size=36):
    b = Blatt()
    bild(b, "rahmen_ohne_linie", 180, 144, 360, 288)
    bild(b, icon, 31, 26, size, glow=GLOW)
    b.linie(54, 12, 54, 41, "#8ca9d4", .85)
    bild(b, "money", 237, 18, 14)
    bild(b, "Juwelen", 237, 34, 11, 12)
    bild(b, "schliessen", 336, 26, 24)
    bild(b, "ui_schliessen", 336, 26, 11)
    return b


def home():
    b = kopf("stall", 39)
    b.kasten(10, 55, 340, 104)
    teil("bazaar")
    b.wand("bazaar", 12, 57, 336, 100, 0, .49)
    for k, x, size in (("daily", 84, 37), ("weekend", 276, 38)):
        bild(b, k, x, 111, size, glow=GLOW)
        schild(b, x, 142, 107, 25, FARBE[k])
    for i, k in enumerate(BEREICHE[:4]):
        x = 10 + 86 * i
        b.kasten(x, 164, 82, 75)
        b.ton(x + 1.6, 165.5, 78.8, 72, FARBE[k], .1)
        bild(b, "circuit" if k == "redstone" else k, x + 41, 189, 44, glow=GLOW)
    for i, k in enumerate(("search", "box", "sell", "market")):
        taste(b, 10 + 86 * i, 246, 82, 29, "dark", k)
    return b


def seite(page):
    """Bereich oder Suche ohne Karten: Kopf, Reiter (oder Suchfeld), Fußleiste."""
    b = kopf("circuit" if page == "redstone" else page)
    if page == "search":
        b.kasten(10, 55, 260, 18, "dark")
        taste(b, 275, 55, 75, 18, "gold", "search")
    else:
        x = 10
        for k, w in zip(BEREICHE, REITER):
            b.kasten(x, 55, w, 18, "dark")
            if k == page:
                b.linie(x + 1, 72.5, x + w - 1, 72.5, FARBE[k], 1)
                b.linie(x + 1, 73.4, x + w - 1, 73.4, FARBE[k], .65)
            x += w + 4
    for i, k in enumerate(FUSS):
        taste(b, 10 + 86 * i, 252, 82, 23, "off" if k == page else "dark", k)
    return b


def karte(b, x, y, art):
    if art == "regal":
        b.kasten(x, y, 82, 72)
    elif art == "daily":
        b.kasten(x, y, 110, 82)
        b.ton(x + 1, y + 1, 108, 80, FARBE["daily"], .12)
    else:
        b.kasten(x, y, 82, 125)
        b.ton(x + 1, y + 1, 80, 123, FARBE["weekend"], .12)
        b.kante(x + 1, y + 1, 80, 123, ["#ac89d8", "#4b4d71"])
        b.regel(x + 8, y + 59, 66)


def frage(page, base):
    """Rückfrage: die Seite dahinter abgedunkelt, davor der Kasten mit seinen beiden Tasten."""
    b = Blatt(base)
    for i in range(4 if page == "weekend" else 8):
        if page == "weekend":
            karte(b, 10 + 86 * i, 97, "weekend")
        else:
            karte(b, 10 + 86 * (i % 4), 78 + 75 * (i // 4), "regal")
    b.put(Image.new("RGBA", b.im.size, rgba("#030717d8")), 0, 0)
    b.kasten(51, 54, 258, 180)
    b.kante(52, 55, 256, 178, ["#ffe7a4", "#b87523"])
    b.kasten(61, 188, 95, 25, "dark")
    b.kasten(160, 188, 139, 25, "gold")
    if page == "weekend":
        bild(b, "weekend", 180, 94, 58, glow=GLOW)
    return b


# ---------------------------------------------------------------- Auflagen

def auflagen():
    out = []

    def lege(name, img, ys, rows=None):
        w, h = img.width // D, img.height // D
        out.append(dict(name=name, img=img, ys=ys, rows=rows or [h], w=w, h=h))

    def btn(w, h, skins, ys, icon=None, name=None):
        for s in skins:
            b = leer(w + 6, h + 6)
            taste(b, 3, 3, w, h, s, icon)
            # der obere Rand ist durchsichtig: ohne ihn liegt die Taste nicht über dem Preis davor
            lege(name or "btn_%d_%d_%s" % (w, h, s), b.stueck(0, 3, w + 6, h + 3), ys)

    for art, w, h, ys, rows in (("regal", 82, 72, (78, 153), None), ("daily", 110, 82, (78, 164), [66, 22]),
                                ("weekend", 82, 125, (97,), [66, 65])):
        b = leer(w + 6, h + 6)
        karte(b, 3, 3, art)
        lege("karte_" + art, b.im, [y - 3 for y in ys], rows)
    btn(74, 13, ["blue", "red", "off"], [134, 209])
    btn(102, 14, ["green", "off"], [143, 229])
    btn(74, 20, ["gold", "off"], [195])
    btn(187, 20, ["violet"], [227], "Juwelen", "wuerfeln")
    btn(187, 20, ["off"], [227], "Juwelen", "wuerfeln_aus")
    b = leer(88, 40)      # goldene Abholbox der Übersicht, das Schild für die Anzahl ragt oben heraus
    taste(b, 3, 8, 82, 29, "gold", "box")
    schild(b, 77, 8, 16, 10, "#ffdd69")
    lege("box_voll_home", b.im, [238])
    btn(82, 23, ["gold"], [252], "box", "box_voll")
    for skin in ("dark", "off"):
        for side, icon in (("l", "ui_zurueck"), ("r", "ui_weiter")):
            btn(23, 14, [skin], [231], icon, "blatt_%s_%s" % (side, skin))
    b = leer(9, 10)
    bild(b, "Juwelen", 4.5, 5, 9, 10)
    lege("preis", b.im, [129, 215])
    b = leer(258, 9)
    b.regel(0, 0, 258)
    lege("strich", b.im, [238])
    b = leer(56, 56)
    bild(b, "search", 28, 28, 44, glow=GLOW)
    lege("leer", b.im, [105])
    # Zeiger der Uhr für Spieler, deren Client die Bewegungen nicht zeigt
    m = manifest()["dial"]
    b = leer(24, 24)
    b.put(bogen("dial", m)(None, 0).resize((72, 72), Image.NEAREST), 0, 0)
    lege("zeiger", b.im, [101, 16])
    return out


# ---------------------------------------------------------------- Bewegungen

def manifest():
    with open(os.path.join(SRC, "effekte", "manifest.json"), encoding="utf-8") as f:
        return {t["id"]: t for t in json.load(f)["tracks"]}


def bogen(ident, m):
    sheet = Image.open(os.path.join(SRC, "effekte", m["file"])).convert("RGBA")
    w, h = m["framePx"]

    def frame(_, i):
        x, y = i % m["cols"] * w, i // m["cols"] * h
        return sheet.crop((x, y, x + w, y + h))
    return frame


def szenen(m):
    """Der Client spielt Bewegungen nur als Endlosschleife. Was im Entwurf beim Überfahren mit der Maus läuft (Blöcke, Essen,
    Redstone, Deko), kommt hier alle 9,6 s einmal nacheinander; Ankunft und Neuwurf wiederholen sich, solange die Meldung steht."""
    def mitte(ident, x, y, loop=None, **k):
        w, h = m[ident]["drawPx"]
        return spur(ident, x - w / 2, y - h / 2, w, h, loop or m[ident]["ms"], **k)
    shop = [mitte("dial", 252, 340), mitte("jewel", 814, 351, at=950)]   # Laternen und Wasser: Kulisse
    for (k, x, y), at in zip((("blocks", 152, 533), ("food", 389, 518), ("redstone", 708, 565), ("deco", 901, 583)),
                             (900, 3300, 5700, 8000)):
        shop.append(mitte(k, x, y, 9600, at=at))
    return {"start": (0, 0, shop), "uhr": (0, 0, [mitte("dial", 93, 85)]), "ankunft": (0, 0, [mitte("arrival", 590, 790, 1200)]),
            "neuwurf": (0, 0, [mitte("shuffle", 153 + 258 * j, 384, 1200, at=50 * round(86 * j * .88 / 50)) for j in range(4)])}


def glanz(vanilla, meta):
    """Verzauberungsglanz des goldenen Apfels (drawGlint in effects.js), 16 × 16 Punkte, 48 GUI-Pixel groß."""
    it, z = meta["materials"]["ENCHANTED_GOLDEN_APPLE"], meta["cell"]
    form = vanilla.crop((it["column"] * z, it["row"] * z, it["column"] * z + z, it["row"] * z + z)).resize((16, 16), Image.NEAREST)

    def frame(_, i):
        t, img = i / 54, Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y in range(16):
            for x in range(16):
                if form.getpixel((x, y))[3] < 128:
                    continue
                v = (.18 + .49 * (.5 + .5 * math.cos((x + y * .6) * .65 + t * math.tau * 2)) ** 3
                     + .24 * (.5 + .5 * math.sin((y - x * .35) * .8 - t * math.tau * 3)) ** 4)
                img.putpixel((x, y), (128, 46, 246, round(255 * v)))
        return img
    return frame


def effekte(pack, vanilla, meta):
    out = os.path.join(pack, "assets/kuby/textures/block/fx/shop")
    for f in os.listdir(out):
        if int(f[1:].split(".")[0]) >= MARKE:
            os.remove(os.path.join(out, f))
    m, tags = manifest(), {32: MARKE, 64: MARKE}
    frames = {k: bogen(k, v) for k, v in m.items()}
    result = []
    for name, (ox, oy, spuren) in szenen(m).items():
        tiles = []
        for s in spuren:
            tiles += streifen(out, tags, s, m[s["id"]]["frames"], m[s["id"]]["ms"], lambda s, i: frames[s["id"]](s, i), ox, oy)
        result.append((name, tiles))
    s = spur("glanz", 0, 0, 144, 144, 5400, step=2)
    result.append(("glanz", streifen(out, tags, s, 54, 5400, glanz(vanilla, meta), 0, 0)))
    return result


# ---------------------------------------------------------------- Schriften und Java

def apply(pack, write_java=True):
    plates = {"home": home()}
    for k in BEREICHE + ["search"]:
        plates[k] = seite(k)
    for k in BEREICHE[:4] + ["search", "weekend"]:
        plates["frage_" + k] = frage(k, plates[k])
    tex = os.path.join(pack, "assets/kuby/textures/k/ishop")
    shutil.rmtree(tex, ignore_errors=True)
    os.makedirs(tex)
    codes = J.Codes()
    fonts = {s: [] for s in list(range(9)) + [36, 72, 90]}
    java_plates, advs = J.kacheln(plates, codes, fonts, tex)
    java_arts = J.reihen(auflagen(), codes, fonts, tex)

    # Item-Bilder
    with open(os.path.join(SRC, "items", "_vanilla.json"), encoding="utf-8") as f:
        meta = json.load(f)
    vanilla = Image.open(os.path.join(SRC, "items", "_vanilla.png")).convert("RGBA")
    vanilla.save(os.path.join(tex, "items.png"), optimize=True)
    cell, cols, rows = meta["cell"], meta["cols"], meta["rows"]
    pens = lambda img: img.getchannel("A").getbbox()[2]  # noqa: E731
    ids, places = [], {}
    for k, m in meta["materials"].items():
        x, y = m["column"] * cell, m["row"] * cell
        places[m["row"], m["column"]] = len(ids)
        ids.append((k, cell, pens(vanilla.crop((x, y, x + cell, y + cell)))))
    tools = sorted(f for f in os.listdir(os.path.join(SRC, "items")) if not f.startswith("_"))
    first, sheet = len(ids), None
    for i, f in enumerate(tools):
        img = Image.open(os.path.join(SRC, "items", f)).convert("RGBA")
        sheet = sheet or Image.new("RGBA", (img.width * len(tools), img.height), (0, 0, 0, 0))
        sheet.paste(img, (i * img.width, 0))
        ids.append((f[:-4], img.width, pens(img)))
    sheet.save(os.path.join(tex, "werkzeuge.png"))
    base = {}
    for size, ys in ITEMS.items():
        base[size] = codes.take(len(ids))
        chars = ["".join(chr(base[size] + places[r, c]) if (r, c) in places else "\0" for c in range(cols)) for r in range(rows)]
        own = ["".join(chr(base[size] + first + i) for i in range(len(tools)))]
        for s in sorted({y % 9 for y in ys}):
            fonts[s] += [dict(file="items", height=size, chars=chars, shift=s), dict(file="werkzeuge", height=size, chars=own, shift=s)]

    fdir = os.path.join(pack, "assets/kuby/font/k")
    with open(os.path.join(fdir, "h0.json"), encoding="utf-8") as f:
        space = [p for p in json.load(f)["providers"] if p["type"] == "space"]
    for shift, entries in fonts.items():
        out = space + [{"type": "bitmap", "file": "kuby:k/ishop/%s.png" % e["file"], "height": e["height"], "ascent": 7 - shift,
                        "chars": e["chars"]} for e in entries]
        with open(os.path.join(fdir, "s%d.json" % shift), "w", encoding="utf-8") as f:
            json.dump({"providers": out}, f, ensure_ascii=True, separators=(",", ":"))
    fx = effekte(pack, vanilla, meta)
    kulissen = build_ui2_kulisse.apply(pack, plates, ["bazaar"])   # der Abendmarkt der Übersicht
    if write_java:
        with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
            f.write(java(java_plates, advs, java_arts, ids, base, fx, kulissen))
    print("ok Itemshop: %d Seiten, %d Kacheln, %d Auflagen, %d Items, %d Bewegungs-Kacheln"
          % (len(plates), len(advs), len(java_arts), len(ids), sum(len(t) for _, t in fx)))


def java(plates, advs, arts, ids, base, fx, kulissen):
    def text(v):
        return "".join("\\u%04x" % c for c in v)
    order = sorted(advs)
    words = [" ".join("%s:%d:%d" % i for i in ids[n:n + 5]) for n in range(0, len(ids), 5)]
    return """package de.kuby.kubyplugins.ui;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.kuby.kubyplugins.ui.JewelArt.Art;
import de.kuby.kubyplugins.ui.JewelArt.Fx;
import de.kuby.kubyplugins.ui.JewelArt.Row;
import de.kuby.kubyplugins.ui.JewelArt.Stage;

/**
 * Bilder des Itemshops (Schriften kuby:k/s*). ERZEUGT von tools/build_ui2_ishop.py aus tools/assets/ui2/ishop/, nicht von Hand
 * ändern. Aufbau wie {@link JewelArt}.
 */
public final class ItemShopArt {
    private ItemShopArt() {}

    /** Item-Bild: Nummer im Bogen, Zellgröße, letzte deckende Spalte. */
    private record Item(int index, int cell, int pen) {}

    private static final Map<String, String> PLATES = new LinkedHashMap<>();
    private static final Map<String, Art> ARTS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new HashMap<>();
    private static final Map<String, List<Fx>> FX = new LinkedHashMap<>();
    private static final Map<String, List<Stage>> STAGES = new LinkedHashMap<>();
    private static final String TILE_CODES = "%s";
    private static final String TILE_ADV = "%s";
    /** Material oder Kuby-Werkzeug : Zellgröße : letzte deckende Spalte. */
    private static final String IDS = %s;

    private static void put(Art a) {
        ARTS.put(a.name(), a);
    }

    static {
%s
%s
%s
        for (String s : IDS.split(" ")) {
            String[] p = s.split(":");
            ITEMS.put(p[0], new Item(ITEMS.size(), Integer.parseInt(p[1]), Integer.parseInt(p[2])));
        }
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

    /** Gibt es ein Bild für dieses Material (Bukkit-Name) oder Kuby-Werkzeug? */
    public static boolean has(String id) {
        return ITEMS.containsKey(id);
    }

    /** Zeichen des Item-Bilds in 25, 29, 48 oder 58 px. */
    static char itemCode(String id, int size) {
        return (char) (ITEMS.get(id).index() + switch (size) {
%s
            default -> throw new IllegalArgumentException("Item-Bild gibt es nicht in " + size + " px");
        });
    }

    static int itemAdvance(String id, int size) {
        Item it = ITEMS.get(id);
        return (int) (.5 + it.pen() * (double) size / it.cell()) + 1;
    }

    public static List<Fx> fx(String scene) {
        return FX.getOrDefault(scene, List.of());
    }

    /** Bewegte Kulissen einer Platte. */
    static List<Stage> stages(String plate) {
        return STAGES.getOrDefault(plate, List.of());
    }
}
""" % (text(order), text(0x100 + advs[c] for c in order), "\n            + ".join('"%s%s"' % (w, " " if i < len(words) - 1 else "")
                                                                                    for i, w in enumerate(words)),
       "\n".join('        PLATES.put("%s", "%s");' % (n, text(c)) for n, c in plates), "\n".join(J.java_arts(arts)),
       "\n".join('        FX.put("%s", List.of(%s));' % (n, ", ".join('new Fx("%s", %d, %d, %d, %d)' % t for t in ts)) for n, ts in fx) + "\n"
       + "\n".join('        STAGES.put("%s", List.of(%s));' % (n, ", ".join('new Stage("%s", %d, %d, %d, %d, %d, %d, %d)' % t for t in ts))
                   for n, ts in kulissen.items()),
       "\n".join("            case %d -> 0x%04X;" % i for i in base.items()))


if __name__ == "__main__":
    apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(J.ROOT, "resourcepack", "KubyUI"))
