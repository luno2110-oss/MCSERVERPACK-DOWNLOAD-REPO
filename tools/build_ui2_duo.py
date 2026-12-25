#!/usr/bin/env python3
"""Statistik (/stats im SMP) und Duo-RTP nach dem Archiv „Kuby-Stats-Duo-RTP“ von ChatGPT Astra, 25.12.2026.

Quelle: tools/assets/ui2/duo/ (teile/ unverändert, bewegung/ auf 20 Bilder je Sekunde umgepackt: schneller spielt der Client
Bildfolgen nicht ab). Dieselbe Technik wie Juwelen- und Itemshop (Platten und Auflagen, siehe build_ui2_jshop.py) mit eigenen
Schriften kuby:k/u*, Bildern unter textures/k/duo/, Bewegungen unter textures/block/fx/duo/ und der Code-Seite ui/DuoArt.java.

Neu gegenüber den Shops:
- eigene Kennungen im Text-Shader (248 und 246: Kacheln mit 32 px, 250: 64 px), damit die Nummern der Shops frei bleiben;
- ziehende Wolken (Kennung 247, Art 6): ein Bild mit Himmel, Wolkenband und Abdunklung, nur die Uhr darin läuft. Vier Bilder,
  zwischen denen der Client überblendet, statt tausender Einzelbilder;
- Klingenlicht beim Einblenden der Namen („blitz“): Kacheln 28 × 18 in der Schrift k/u-8, je Schritt vom Server geschickt.

    python3 tools/build_ui2_duo.py resourcepack/KubyUI
"""
import json
import math
import os
import shutil
import sys

from PIL import Image, ImageChops

import build_ui2_ishop as I
import build_ui2_jshop as J
from build_ui2_jshop import D, Blatt, adv, gradient, ink, leer, rgba, schnitt

SRC = os.path.join(J.ROOT, "tools", "assets", "ui2", "duo")
FONT = os.path.join(J.ROOT, "tools", "assets", "ui2", "menu", "font")
JAVA = os.path.join(os.path.dirname(J.JAVA), "DuoArt.java")
LIGA = ["#ffb27b", "#dfeeff", "#ffd359", "#67ffdc", "#6deaff", "#ed96ff"]
AQUA, VIOLETT = "#6aefff", "#e09aff"
RATE = .65                      # Tempo der Umgebung im Entwurf
SCHILDER = [58, 67, 75, 83, 96, 104]
KARTE_Y, BLITZ_W, BLITZ_H = 148, 28, 18


def rund(v):
    return math.floor(v + .5)


def teil(name):
    key = "duo:" + name
    if key not in J._src:
        p = os.path.join(SRC, "teile", name + ".png")
        J._src[key] = Image.open(p).convert("RGBA")
    return J._src[key]


def bild(b, name, x, y, w, h=None):
    """sprite() aus canvas.js: eingepasst, Mitte x, y."""
    h = h or w
    img = teil(name)
    r = min(w / img.width, h / img.height)
    iw, ih = img.width * r, img.height * r
    img = img.resize((max(1, rund(iw * D)), max(1, rund(ih * D))), Image.NEAREST if img.width <= 24 else Image.LANCZOS)
    b.put(img, rund((x - iw / 2) * D), rund((y - ih / 2) * D))


def kasten(b, x, y, w, h, skin):
    if skin == "violet":
        I.teil("skin_violet")
    b.kasten(x, y, w, h, skin)


def flach(b, x, y, w, h, color):
    b.put(Image.new("RGBA", (max(1, rund(3 * w)), max(1, rund(3 * h))), rgba(color)), rund(3 * x), rund(3 * y))


def form(b, x, y, w, h, farben, rand, kante, c=3):
    """shape() aus engine.js: Fläche, 5 px dunkler Rand, 2 px helle Kante."""
    p = schnitt(x, y, w, h, c)
    stops = [(i / max(1, len(farben) - 1), rgba(f)) for i, f in enumerate(farben)]
    b.fill(p, (lambda a, h2, _: gradient(a, h2, stops)) if len(farben) > 1 else rgba(farben[0]))
    b.fill(p, rgba(rand), 5)
    b.fill(p, rgba(kante), 2)


def taste(b, x, y, w, h, skin, icon):
    kasten(b, x, y, w, h, skin)
    s = min(h - 4, w * .24)
    bild(b, icon, x + s / 2 + 5, y + h / 2, s)


def kopf(icon):
    b = Blatt()
    rahmen = teil("rahmen_ohne_linie")
    b.put(rahmen.resize((1080, 864), Image.LANCZOS) if rahmen.size != (1080, 864) else rahmen, 0, 0)
    b.put(rahmen.crop((666, 39, 675, 138)), 675, 39)
    b.put(rahmen.crop((27, 165, 1053, 174)), 27, 153)
    bild(b, icon, 27, 22, 32)
    b.linie(47, 10, 47, 35, "#b7c8e3", 1)
    kasten(b, 327, 12, 20, 20, "dark")
    bild(b, "ui_schliessen", 337, 22, 10)
    b.regel(10, 41, 340)
    return b


def wand(b, name, h):
    J._src[name] = teil(name)
    b.wand(name, 11, 46, 338, h, 0, .5)


# ---------------------------------------------------------------- Platten

def statistik(still):
    b = kopf("ledger")
    kasten(b, 218, 8, 101, 28, "dark")
    bild(b, "sand", 232, 22, 18, 22)
    form(b, 10.3, 45.3, 339.4, 102.4, ["#0c1123"], "#02040e", "#9eafd0", 4)
    wand(b, "summit", 101)
    if still:        # Klinge und Vögel gehören zu den Bewegungen: ohne sie das erste Bild
        for k in ("stats-zauber", "stats-voegel"):
            m = folgen()[k]
            b.put(folge(k)[0], m["x"], m["y"])
    dunkel = [(0, rgba("#061025cb")), (.63, rgba("#071025a6")), (1, rgba("#0b102000"))]
    lage = Image.new("RGBA", b.im.size, (0, 0, 0, 0))
    lage.paste(gradient(539, 303, dunkel, True), (36, 138))
    lage.paste(Image.new("RGBA", (3, 303), dunkel[0][1]), (33, 138))
    m, x0, y0 = b.mask(schnitt(11, 46, 338, 101))
    ganz = Image.new("L", b.im.size, 0)
    ganz.paste(m, (x0, y0))
    lage.putalpha(ImageChops.multiply(lage.getchannel("A"), ganz))
    b.put(lage, 0, 0)
    bild(b, "cup", 82, 90, 13, 14)
    form(b, 25, 108, 137, 6.6, ["#090e25"], "#040619", "#8291ab", 1.3)
    form(b, 10.4, 153.5, 339.2, 88.5, ["#1e2b43", "#101b2c", "#142135", "#0e1929"], "#040718", "#8095b9", 4)
    for x in (123, 237):
        b.linie(x, 160, x, 235, "#536783", .7)
    for x in (18, 131, 245):
        b.linie(x, 198, x + 97, 198, "#536783", .7)
    for i, (icon, ton) in enumerate((("swords", "#70f6a0"), ("skull", "#ff727c"), ("target", AQUA), ("k_xp", "#70f6a0"),
                                     ("bars", "#ffdd69"), ("ballot", VIOLETT))):
        x, y = (11, 124, 238)[i % 3], 176 if i < 3 else 220
        b.ton(x + 1.5, y - 21, 102, 42, ton, .035)
        bild(b, icon, x + 22, y, 31)
    taste(b, 10, 250, 72, 26, "dark", "ui_zurueck")
    taste(b, 86, 250, 92, 26, "blue", "cup")
    taste(b, 182, 250, 93, 26, "gold", "bars")
    taste(b, 279, 250, 71, 26, "violet", "dice")
    return b


def duo():
    b = kopf("gates")
    kasten(b, 238, 9, 81, 26, "dark")
    bild(b, "arena", 253, 22, 21)
    form(b, 10.3, 45.3, 339.4, 139.4, ["#0c1123"], "#02040e", "#9eafd0", 4)
    wand(b, "rift", 138)
    for d, x, c in ((-1, 144, AQUA), (1, 205, VIOLETT)):
        b.linie(x, 107, x + 11, 107, c, 1)
        flach(b, x + (11 if d > 0 else -1), 105.7, 2.4, 2.4, c)
    b.regel(10, 241, 340)
    taste(b, 10, 250, 97, 26, "dark", "ui_zurueck")
    return b


# ---------------------------------------------------------------- Auflagen

def karten():
    with open(os.path.join(SRC, "bewegung", "bewegung.json"), encoding="utf-8") as f:
        return json.load(f)["_karten"]


def karte(seite, offen):
    """Namenskarte mit 3 px Rand; offen: noch kein Gegner (Portal-Bild statt Liga-Wappen)."""
    b = leer(126, 34)
    x, y = 3, 3
    form(b, x, y, 120, 28, ["#341a51" if seite else "#0a384a", "#0d1629", "#090d1d"], "#020519", VIOLETT if seite else AQUA, 3)
    b.linie(x + 3, y + 1, x + 117, y + 1, "#c462ff" if seite else "#40deff", .57)
    b.linie(x + 3, y + 27, x + 117, y + 27, "#273146", .5)
    b.linie(x + 30, y + 4, x + 30, y + 24, "#0a0c1a", 1)
    b.linie(x + 30.7, y + 4, x + 30.7, y + 24, "#7d4ca0" if seite else "#386684", .48)
    if offen:
        bild(b, "gates", x + 15, y + 14, 21)
    return b


def anschnitt(img, seite, clip, dx):
    """Diagonaler Anschnitt beim Hereinfahren (nameCut in insignia.js): Fläche 378 × 180, die Karte beginnt bei y = 78."""
    d = clip * 482
    m, x0, y0 = leer(126, 60).mask([(0, 0), ((d - 104) / 3 + 104 / 3, 0), ((d - 104) / 3, 60), (0, 60)])
    ganz = Image.new("L", (378, 180), 0)
    ganz.paste(m, (x0, y0))
    if seite:
        ganz = ganz.transpose(Image.FLIP_LEFT_RIGHT)
    # was dabei noch neben dem Bild liegt (33 bis 1047), bleibt weg
    x = (222 if seite else 18) * D - 9 + D * rund(dx / 3)
    rand = Image.new("L", ganz.size, 0)
    rand.paste(255, (max(0, 33 - x), 0, min(378, 1047 - x), 180))
    ganz = ImageChops.multiply(ganz, rand)
    out = img.copy()
    out.putalpha(ImageChops.multiply(out.getchannel("A"), ganz.crop((0, 78, 378, 180))))
    return out


def auflagen():
    out = []

    def lege(name, img, ys, rows=None):
        w, h = img.width // D, img.height // D
        out.append(dict(name=name, img=img, ys=ys, rows=rows or [h], w=w, h=h))

    # Statistik
    for i, c in enumerate(LIGA):
        b = leer(50, 50)
        bild(b, "liga%d" % i, 25, 25, 49)
        lege("wappen_%d" % i, b.im, [54])
        b = leer(28, 28)
        bild(b, "liga%d" % i, 14, 14, 26)
        lege("liga_%d" % i, b.im, None)
        # Balken in voller Länge; was fehlt, deckt „rest_“ ab. Oben 11 px leer: so liegt er eine Zeile unter dem Glanz
        b = leer(135, 16)
        voll = gradient(405, 14, [(0, rgba("#fff9e4")), (1 / 3, rgba(c)), (2 / 3, rgba(c)), (1, rgba("#271733"))])
        b.put(voll, 0, 33)
        lege("balken_%d" % i, b.im, [98])
    for n in (64, 32, 16, 8, 4, 2, 1):
        lege("rest_%d" % n, Image.new("RGBA", (3 * n, 15), rgba("#090e25")), [109])
    for name, a, c in (("an", "#107044", "#70f6a0"), ("aus", "#43516c", "#b7c5df")):
        b = leer(5, 5)
        flach(b, 0, .5, 4, 4, a)
        flach(b, 0, .2, 3.8, 3.4, c)
        lege("punkt_" + name, b.im, [30])

    # Duo-RTP
    for name in ("vs", "vs-gold"):
        b = leer(56, 32)
        b.put(teil(name).resize((168, 92), Image.NEAREST), 0, 2)
        lege(name.replace("-", "_"), b.im, [91])
    hoehen = sorted({KARTE_Y} | {KARTE_Y + rund(k[s][2] / 3) for k in karten() for s in (0, 1) if k[s][0] > 0})
    for s in (0, 1):
        for offen in (False, True):
            lege("karte_%d%s" % (s, "_offen" if offen else ""), karte(s, offen).im, [KARTE_Y] if offen else hoehen)
        for t, k in enumerate(karten()):
            if 0 < k[s][0] < 1:
                lege("schnitt_%d_%d" % (s, t), anschnitt(karte(s, False).im, s, k[s][0], k[s][1]), [KARTE_Y + rund(k[s][2] / 3)])
    for w in SCHILDER:
        b = leer(w + 34, 28)
        mid = (w + 34) / 2
        for n in (-1, 1):
            z = mid + n * (w / 2 + 5)
            b.fill([(z, 13.63), (z + 10 * n, 13.63), (z + 10 * n, 14.37), (z, 14.37)], rgba("#090819"))
            b.linie(z, 14, z + 10 * n, 14, "#ffb74c", .85)
            flach(b, z + 10 * n - 1.25, 12.75, 2.5, 2.5, "#ffdf75")
        x = mid - w / 2
        form(b, x, 3, w, 22, ["#51321a", "#291a13", "#170f16"], "#080413", "#ffbe3d", 3)
        b.linie(x + 3, 4, x + w - 3, 4, "#fff5b4", .6)
        bild(b, "cup", x + 13, 14, 18.3)
        lege("schild_%d" % w, b.im, [y - KARTE_Y + 122 for y in hoehen])
    b = leer(26, 24)
    bild(b, "swords", 13, 12, 24, 23)
    lege("schwerter", b.im, [154])
    b = leer(26, 24)
    bild(b, "sand", 13, 12, 19, 21)
    lege("sanduhr", b.im, [154])
    for s, c in (("l", "#396982"), ("r", "#64548a")):
        for n in (64, 32, 16, 8, 4, 2, 1):
            img = Image.new("RGBA", (3 * n, 9), (0, 0, 0, 0))
            img.paste(Image.new("RGBA", (3 * n, 2), rgba(c, .67)), (0, 2))
            lege("strich_%s_%d" % (s, n), img, [203])
    for s, c in (("l", AQUA), ("r", VIOLETT)):
        b = leer(3, 3)
        flach(b, 0, 0, 2.6, 2.6, c)
        lege("raute_" + s, b.im, [203])
    for skin in ("blue", "red", "off"):
        b = leer(244, 32)
        kasten(b, 3, 3, 238, 26, skin)
        lege("knopf_" + skin, b.im, [247])
    for k in ("gates", "check"):
        b = leer(20, 20)
        bild(b, k, 10, 10, 19)
        lege("bild_" + k, b.im, [253])
    return out


# ---------------------------------------------------------------- Bewegungen

_folgen = {}


def folgen():
    if not _folgen:
        with open(os.path.join(SRC, "bewegung", "bewegung.json"), encoding="utf-8") as f:
            _folgen.update(json.load(f))
    return _folgen


def folge(ident):
    """Bilder einer Folge, eines je Tick."""
    m = folgen()[ident]
    if "liste" not in m:
        sheet = Image.open(os.path.join(SRC, "bewegung", ident + ".png")).convert("RGBA")
        n = max(m["bilder"]) + 1
        bilder = [sheet.crop((i % m["cols"] * m["w"], i // m["cols"] * m["h"], (i % m["cols"] + 1) * m["w"],
                              (i // m["cols"] + 1) * m["h"])) for i in range(n)]
        m["liste"] = [bilder[i] for i in m["bilder"]]
    return m["liste"]


def clamp(v):
    return max(0., min(1., v))


def beat(t, period, delay, duration):
    return math.sin(math.pi * clamp(((t + period - delay) % period) / duration)) ** 2


class Funke:
    """Kleine Lichter aus engine.js (glow, glint, pixel) auf einem Ausschnitt; Koordinaten in Bildpunkten des Fensters."""

    def __init__(self, x, y, w, h):
        self.x, self.y, self.im = x, y, Image.new("RGBA", (w, h), (0, 0, 0, 0))

    def rect(self, x, y, w, h, color, a=1.):
        if a < .003:
            return
        layer = Image.new("RGBA", self.im.size, (0, 0, 0, 0))
        layer.paste(rgba(color, clamp(a)), (rund(x - self.x), rund(y - self.y), rund(x - self.x) + w, rund(y - self.y) + h))
        self.im.alpha_composite(layer)

    def glow(self, x, y, r, color, v):
        if v < .002:
            return
        layer = Image.new("RGBA", self.im.size, (0, 0, 0, 0))
        px, c = layer.load(), rgba(color)[:3]
        for j in range(layer.height):
            for i in range(layer.width):
                d = math.hypot(i + .5 + self.x - x, j + .5 + self.y - y) / r
                if d < 1:
                    a = 1 - (1 - 144 / 255) * d / .24 if d < .24 else 144 / 255 * (1 - (d - .24) / .76)
                    px[i, j] = c + (round(255 * a * min(1, v)),)
        self.im.alpha_composite(layer)

    def glint(self, x, y, s, color, f):
        if f < .012:
            return
        self.glow(x, y, 6.6 * s, color, .43 * f)
        n, a, b, v = max(1, rund(s * 1.5 * f)), rund(x / 2) * 2, rund(y / 2) * 2, clamp(1.7 * f)
        self.rect(a - 1, b - 2 * n, 2, n * 4 + 2, color, v)
        self.rect(a - 2 * n, b - 1, n * 4 + 2, 2, color, v)
        self.rect(a - 3, b - 3, 6, 6, "#fffee8", v)
        if n >= 5:
            self.rect(a - 5, b - 1, 10, 2, "#fffee8", v)
            self.rect(a - 1, b - 5, 2, 10, "#fffee8", v)


def lichter(x, y, w, h, period, malen, step=2):
    """Bilder je Tick für ein Licht mit der Periode in Sekunden der Umgebung (Tempo RATE)."""
    ticks = round(period / RATE * 20)
    out, letztes = [], None
    for t in range(ticks):
        if t % step == 0 or letztes is None:
            f = Funke(x, y, w, h)
            malen(f, t / ticks * period)
            letztes = f.im
        out.append(letztes)
    return out


STERNE = [(176, 5), (230, 43), (381, 15), (418, 82), (291, 16), (298, 36), (532, 33), (573, 52), (612, 9), (639, 18), (813, 36), (788, 53)]


class Kacheln:
    """Schreibt Bildfolgen als Atlas-Kacheln und vergibt die Nummern."""
    SORTEN = {"a": (32, 248), "d": (32, 246), "b": (64, 250), "e": (32, 245), "f": (32, 239)}

    def __init__(self, out):
        self.out, self.tags, self.texel = out, {"a": 0, "d": 0, "b": 0}, 0

    def lege(self, bilder, x, y, liste):
        """bilder: je Tick eines, x, y in Bildpunkten. Je 64er-Feld die Größe, die weniger Speicher braucht."""
        w, h = bilder[0].size
        einmal = {id(b): b for b in bilder}
        kasten_ = [b.getchannel("A").getbbox() for b in einmal.values()]
        kasten_ = [b for b in kasten_ if b]
        x0, y0 = min(b[0] for b in kasten_), min(b[1] for b in kasten_)
        x1, y1 = max(b[2] for b in kasten_), max(b[3] for b in kasten_)
        for ty in range(y0, y1, 62):
            for tx in range(x0, x1, 64):
                def teile(size, ax, ay):
                    box = (ax, ay, min(ax + size, x1), min(ay + (62 if size == 64 else 31), y1))
                    if box[0] >= box[2] or box[1] >= box[3]:
                        return None
                    cut = {i: b.crop(box) for i, b in einmal.items()}
                    arten = {c.tobytes() for c in cut.values()}
                    if not any(c.getchannel("A").getbbox() for c in cut.values()):
                        return None
                    return size, box, cut, len(arten) * size * size
                gross = teile(64, tx, ty)
                if not gross:
                    continue
                klein = [k for k in (teile(32, tx + i * 32, ty + j * 31) for j in (0, 1) for i in (0, 1)) if k]
                for size, box, cut, kosten in ([gross] if gross[3] <= sum(k[3] for k in klein) else klein):
                    self.texel += kosten
                    liste.append(self.schreibe(size, box, [cut[id(b)] for b in bilder], x + box[0], y + box[1]))

    def schreibe(self, size, box, folge_, x, y, art=None):
        art = art or ("b" if size == 64 else "a" if self.tags["a"] < 256 else "d")
        tag, mark = self.tags[art], self.SORTEN[art][1]
        self.tags[art] += 1
        if tag > 255:
            raise SystemExit("zu viele Bewegungen")
        cw, ch = box[2] - box[0], box[3] - box[1]
        gx, gy = x // D, y // D
        w, h = cw / D, ch / D
        gh = math.ceil(y / D - gy + h)
        head = [(255, tag, mark), (128, 255, 0), (5, 0, 0), (int(w), int(w % 1 * 256), gh), (int(h), int(h % 1 * 256), 0),
                (int((x / D - gx) * 256), int((y / D - gy) * 256), 0), (cw, ch, 0)]
        strip, index, order = [], {}, []
        for c in folge_:
            key = c.tobytes()
            if key not in index:
                index[key] = len(strip)
                strip.append(steuer(size, size, head, c))
            if order and order[-1]["index"] == index[key]:
                order[-1]["time"] += 1
            else:
                order.append({"index": index[key], "time": 1})
        sichern(self.out, art + str(tag), strip, {"frames": order})
        return art + str(tag), gx, gy, math.ceil(x / D - gx + w), gh


def steuer(w, h, head, bild_=None):
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for i, c in enumerate(head):
        img.putpixel((i, 0), c + (1,))
    if bild_:
        img.paste(bild_, (0, 1))
    return img


def sichern(out, name, strip, animation):
    w, h = strip[0].size
    lang = Image.new("RGBA", (w, h * len(strip)), (0, 0, 0, 0))
    for i, s in enumerate(strip):
        lang.paste(s, (0, i * h))
    lang.save(os.path.join(out, name + ".png"))
    with open(os.path.join(out, name + ".png.mcmeta"), "w", encoding="utf-8") as f:
        json.dump({"animation": animation}, f, separators=(",", ":"))


WOLKEN = {"rift": (0, 704, 112, 170, 844, 52, 660, 5.8), "summit": (1, 336, 128, 343, 669, 63, 308, 4.7)}


def wolken(out, key):
    """Himmel ohne Wolken (Deckkraft: Maske), darunter ein nahtloses Wolkenband und eine Zeile Abdunklung. Maße der Bilder stehen
    fest im Shader (tools/fx_shaders/rendertype_text.vsh, Kennung 247)."""
    tag, w, h, x0, x1, ch, wdh, tempo = WOLKEN[key]
    grund, wolke, maske = (teil("%s-%s" % (key, k)) for k in ("base", "cloud", "mask"))
    cw = x1 - x0
    himmel = grund.crop((x0, 0, x1, ch)).convert("RGB").convert("RGBA")
    himmel.putalpha(maske.getchannel("A").crop((x0, 0, x1, ch)).point(lambda v: max(1, v)))
    band = Image.new("RGBA", (wdh, ch), (0, 0, 0, 0))
    for k in range(-3, 5):
        stueck = Image.new("RGBA", band.size, (0, 0, 0, 0))
        stueck.paste(wolke, (-x0 + k * wdh, 0))
        band.alpha_composite(stueck)
    x, y = 33 + x0, 138
    gx, gy = x // D, y // D
    bw, bh = cw / D, ch / D
    gh = math.ceil(y / D - gy + bh)
    strip = []
    for uhr in ((0, 0), (255, 0), (255, 255), (0, 255)):
        img = steuer(w, h, [(255, tag, 247), uhr + (0,), (6, 0, 0), (int(bw), int(bw % 1 * 256), gh), (int(bh), int(bh % 1 * 256), 0),
                            (int((x / D - gx) * 256), 0, 0), (cw // 256, cw % 256, ch), (wdh // 256, wdh % 256, 0)])
        img.paste(himmel, (0, 1))
        img.paste(band, (0, 1 + ch))
        stops = [(0, rgba("#061025cb")), (.63, rgba("#071025a6")), (1, rgba("#0b102000"))]
        for i in range(cw):
            t = (x0 + i - 3) / 539
            c = (0, 0, 0, 1)
            if key == "summit" and t < 1:
                a, b = (stops[0], stops[1]) if t < .63 else (stops[1], stops[2])
                k = (t - a[0]) / (b[0] - a[0])
                c = tuple(round(a[1][j] + (b[1][j] - a[1][j]) * k) for j in range(4))
            img.putpixel((i, 1 + 2 * ch), c[:3] + (max(1, c[3]),))
        strip.append(img)
    zeit = round(wdh / (tempo * RATE) * 20 / 4)
    sichern(out, "c%d" % tag, strip, {"interpolate": True, "width": w, "height": h,
                                      "frames": [{"index": i, "time": zeit} for i in range(4)]})
    return "c%d" % tag, gx, gy, math.ceil(x / D - gx + bw), gh


def szenen(pack):
    out = os.path.join(pack, "assets/kuby/textures/block/fx/duo")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    k = Kacheln(out)
    result = {}

    def szene(name, *idents):
        liste = result.setdefault(name, [])
        for ident in idents:
            m = folgen()[ident]
            k.lege(folge(ident), m["x"], m["y"], liste)

    result["stats_himmel"] = [wolken(out, "summit")]
    szene("stats_voegel", "stats-voegel")
    szene("stats", "stats-flagge", "stats-fluss", "stats-wasser", "stats-wind", "stats-gras-klippe", "stats-gras-schwert",
          "stats-gras-weg", "stats-gras-zaun", "stats-gras-mauer", "stats-gras-vorne")
    for x, y, p in ((688, 119, 2), (617, 159, 0), (660, 132, 5), (705, 114, 1.3)):
        x, y = x + 33, y + 138
        k.lege(lichter(x - 13, y - 13, 26, 26, 7.3, lambda f, t: f.glow(x, y, 12, "#ffba52", .43 * beat(t, 7.3, p, 2.4))),
               x - 13, y - 13, result["stats"])
    szene("stats_zauber", "stats-zauber")
    for i, c in enumerate(LIGA):
        k.lege(lichter(108 - 16, 210 - 15, 32, 31, 8, lambda f, t: f.glint(108, 210, 2.7, c, beat(t, 8, 1.36, 1.06))), 92, 195,
               result.setdefault("wappen_%d" % i, []))
    glanz = []
    for t in range(98):
        f = Funke(78, 327, 405, 14)
        f.rect(78 + t / 98 * (405 + 24) - 24, 327, 12, 14, "#ffffff", .42)
        glanz.append(f.im)
    k.lege(glanz, 78, 327, result.setdefault("balken", []))

    result["duo_himmel"] = [wolken(out, "rift")]
    sterne = result.setdefault("duo_sterne", [])
    for i, (x, y) in enumerate(STERNE):
        x, y, p = x + 33, y + 138, 6.1 + i * .11

        def malen(f, t):
            v = beat(t, p, i * .73 % 6, 1.65)
            if i % 3 == 0:
                f.glint(x, y, 1.6, "#a8cdff", v * .83)
            else:
                f.rect(x, y, 2, 2, "#ffffff", v * .81)
        oben = max(138, y - 11)
        k.lege(lichter(x - 11, oben, 22, y + 11 - oben, p, malen), x - 11, oben, sterne)

    def schnuppe(f, t):
        q = ((t + 12) % 18) / 1.25
        for i in range(22):
            p = q - i * .016
            if q >= 1 or p < 0:
                break
            f.rect(510 - p * 113, 149 + p * 52, 3, 2 if i <= 2 else 1, "#ffffff" if i == 0 else "#abdbff",
                   math.sin(q * math.pi) * (1 - i / 22))
    k.lege(lichter(396, 148, 118, 56, 18, schnuppe, 1), 396, 148, sterne)
    szene("duo", "duo-wasser-links", "duo-wasser-rechts", "duo-portal-links", "duo-portal-rechts")
    szene("duo_suche", "duo-suche")
    print("ok Statistik/Duo-RTP: Bewegungen %d + %d Kacheln (32 px), %d (64 px), %.1f Mio. Bildpunkte"
          % (k.tags["a"], k.tags["d"], k.tags["b"], k.texel / 1e6))
    return result


# ---------------------------------------------------------------- Klingenlicht

def blitz(codes, tex, fonts):
    """Je Seite und Schritt (Tick) die belegten Kacheln: Platz im Feld, Zeichen, Vorschub."""
    zellen, java_ = {}, []
    for ident in ("duo-schnitt-links", "duo-schnitt-rechts"):
        m = folgen()[ident]
        ox, spalten = m["x"] // D, -(-m["w"] // (BLITZ_W * D))
        schritte = []
        for img in folge(ident):
            eintrag = []
            for p in range(spalten * 8):
                x, y = p % spalten * BLITZ_W * D, p // spalten * BLITZ_H * D
                t = img.crop((x, y, x + BLITZ_W * D, y + BLITZ_H * D))
                a = t.getchannel("A").point(lambda v: v if v >= 26 else 0)     # darunter zeigt der Text-Shader nichts
                if not a.getbbox():
                    continue
                t.putalpha(a)
                key = t.tobytes()
                if key not in zellen:
                    zellen[key] = (codes.take(1), t)
                eintrag.append((p, zellen[key][0]))
            schritte.append(eintrag)
        java_.append((ox, spalten, schritte))
    n = 16
    liste = list(zellen.values())
    zeilen = -(-len(liste) // n)
    sheet = Image.new("RGBA", (n * BLITZ_W * D, zeilen * BLITZ_H * D), (0, 0, 0, 0))
    chars = [["\0"] * n for _ in range(zeilen)]
    advs = {}
    for i, (code, t) in enumerate(liste):
        sheet.paste(t, (i % n * BLITZ_W * D, i // n * BLITZ_H * D))
        chars[i // n][i % n] = chr(code)
        advs[code] = adv(ink(t)[0], 1 / D)
    sheet.save(os.path.join(tex, "blitz.png"), optimize=True)
    fonts[-8].append(dict(file="blitz", height=BLITZ_H, chars=["".join(r) for r in chars], shift=-8))
    return [(ox, sp, [[(p, c, advs[c]) for p, c in e] for e in s]) for ox, sp, s in java_], len(liste)


# ---------------------------------------------------------------- Schriften und Java

def apply(pack, write_java=True):
    plates = {"stats": statistik(False), "stats_still": statistik(True), "duo": duo()}
    tex = os.path.join(pack, "assets/kuby/textures/k/duo")
    shutil.rmtree(tex, ignore_errors=True)
    os.makedirs(tex)
    codes = J.Codes()
    fonts = {s: [] for s in [-8] + list(range(9)) + [36, 72, 90]}
    java_plates, advs = J.kacheln(plates, codes, fonts, tex)
    arts = J.reihen(auflagen(), codes, fonts, tex)
    licht, n = blitz(codes, tex, fonts)
    # farbige Überschriften ohne Verlauf: dieselben Schriftbilder wie im Juwelenshop (Schriften k/j*)
    fdir = os.path.join(pack, "assets/kuby/font/k")
    with open(os.path.join(fdir, "h0.json"), encoding="utf-8") as f:
        space = [p for p in json.load(f)["providers"] if p["type"] == "space"]
    for shift, entries in fonts.items():
        out = space + [{"type": "bitmap", "file": "kuby:k/duo/%s.png" % e["file"], "height": e["height"], "ascent": 7 - shift,
                        "chars": e["chars"]} for e in entries]
        with open(os.path.join(fdir, "u%d.json" % shift), "w", encoding="utf-8") as f:
            json.dump({"providers": out}, f, ensure_ascii=True, separators=(",", ":"))
    fx = szenen(pack)
    if write_java:
        with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
            f.write(java(java_plates, advs, arts, licht, fx))
    print("ok Statistik/Duo-RTP: %d Kacheln, %d Auflagen, %d Kacheln Klingenlicht" % (len(advs), len(arts), n))


def java(plates, advs, arts, licht, fx):
    def text(v):
        return "".join("\\u%04x" % c for c in v)
    order = sorted(advs)
    flash = []
    for s, (ox, spalten, schritte) in enumerate(licht):
        for t, e in enumerate(schritte):
            if e:
                flash.append('        BLITZ[%d][%d] = "%s";' % (s, t, text(v for p, c, a in e for v in (0x100 + p, c, 0x100 + a))))
    return """package de.kuby.kubyplugins.ui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.kuby.kubyplugins.ui.JewelArt.Art;
import de.kuby.kubyplugins.ui.JewelArt.Fx;
import de.kuby.kubyplugins.ui.JewelArt.Row;

/**
 * Bilder von Statistik und Duo-RTP (Schriften kuby:k/u*). ERZEUGT von tools/build_ui2_duo.py aus tools/assets/ui2/duo/, nicht von
 * Hand ändern. Aufbau wie {@link JewelArt}.
 */
public final class DuoArt {
    private DuoArt() {}

    /** Schritte (Ticks) des Einblendens und je Schritt, je Seite: sichtbarer Anteil in Promille, Versatz in GUI-Pixeln. */
    public static final int STEPS = %d;
    private static final int[][] CARD = {%s};
    /** Breiten der Trophäen-Schilder. */
    static final int[] SIGNS = {%s};
    /** Klingenlicht: Kachelgröße, linke Kante und Spalten je Seite; je Schritt Platz, Zeichen, Vorschub. */
    static final int FLASH_W = %d, FLASH_H = %d;
    static final int[] FLASH_X = {%s}, FLASH_COLS = {%s};
    private static final String[][] BLITZ = new String[2][%d];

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
%s
        flash();
    }

    private static void flash() {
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

    static String flash(int side, int step) {
        String s = step < 0 || step >= STEPS ? null : BLITZ[side][step];
        return s == null ? "" : s;
    }

    /** Lage der Namenskarte im Schritt step: {sichtbar in Promille, dx, dy}. */
    static int[] card(int side, int step) {
        int[] c = CARD[Math.min(step, STEPS - 1)];
        return new int[]{c[side * 3], c[side * 3 + 1], c[side * 3 + 2]};
    }
}
""" % (len(karten()), ", ".join("{%s}" % ", ".join("%d, %d, %d" % (rund(c * 1000), rund(dx / 3), rund(dy / 3)) for c, dx, dy in k)
                                for k in karten()),
       ", ".join(map(str, SCHILDER)), BLITZ_W, BLITZ_H, ", ".join(str(v[0]) for v in licht), ", ".join(str(v[1]) for v in licht),
       len(karten()), text(order), text(0x100 + advs[c] for c in order),
       "\n".join('        PLATES.put("%s", "%s");' % (n, text(c)) for n, c in plates), "\n".join(J.java_arts(arts)),
       "\n".join('        FX.put("%s", List.of(%s));' % (n, ", ".join('new Fx("%s", %d, %d, %d, %d)' % t for t in ts))
                 for n, ts in fx.items()), "\n".join(flash))


if __name__ == "__main__":
    apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(J.ROOT, "resourcepack", "KubyUI"))
