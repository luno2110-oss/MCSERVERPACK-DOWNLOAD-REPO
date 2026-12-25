#!/usr/bin/env python3
"""UI 2.0: bewegte Kulissen im Juwelenshop (Archiv „Kuby-Juwelenshop-Animiert-Claude“, ChatGPT Astra, 25.12.2026).

Schatzkammer, Winterburg, Kristallmine, Rubinhalle und Eis bewegen sich hinter Texten, Rahmen und Truhen. Im Pack liegen keine
Bildfolgen: der Text-Shader rechnet Fahnen, Feuer, Wolken, Schnee, Laternen, Kristalle und Lore laufend aus der Uhr des Clients
(GameTime, Umlauf 16 s) nach ui/scenery.js des Archivs (Art 10 in tools/fx_shaders/rendertype_text.fsh). Ins Pack kommt je Motiv ein
Sprite block/fx/stg/k<n>: Grundbild ohne die bewegten Teile, die freigestellten Teile, darunter für jeden Ausschnitt der Vordergrund
der Platte (Rahmen, Krone, Schilder ...), damit er vor der Kulisse bleibt. Kennung 220 + Streifen, Nummer = Motiv * 32 + Ausschnitt.
Ein Streifen je Kachelreihe der Platte: er steht eine Zeile nach seinen Kacheln und vor allem, was auf der Platte liegt.

Wird von build_ui2_jshop.py aufgerufen. Nach einem neuen Entwurf:
    python3 tools/assets/ui2/jshop/kulissen/ausgabe.py <Archiv> <Ausgabe>
    python3 tools/build_ui2_kulisse.py <Ausgabe>

Dazu der Abendmarkt des Itemshops (bazaar, Archiv „Kuby-Itemshop-Animiert-Claude“, Umlauf 60 s, Aufruf in build_ui2_ishop.py):
    python3 tools/assets/ui2/ishop/markt/ausgabe.py <Archiv> <Ausgabe>
    python3 tools/build_ui2_kulisse.py markt <Ausgabe>
"""
import json
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "tools", "assets", "ui2", "jshop", "kulissen")
MARKT = os.path.join(ROOT, "tools", "assets", "ui2", "ishop", "markt")
NAMEN = ["treasury", "castle", "mine", "ruby", "frost", "bazaar"]
# Maße der Sprites (durch 16 teilbar) und Lage der Teile: dieselben Zahlen stehen im Shader (STAGE_SIZE im .vsh, Teile im .fsh)
GROESSE = {"treasury": (1008, 784), "castle": (1264, 1440), "mine": (1264, 832), "ruby": (1264, 976), "frost": (1008, 256), "bazaar": (1008, 784)}
TEILE = {
    "treasury": [("tuch0", 0, 337), ("tuch1", 72, 337), ("tuch2", 146, 337), ("tuch3", 180, 337), ("tuch4", 210, 337), ("tuch5", 240, 337)],
    "castle": [("tuch3", 0, 415), ("tuch4", 80, 415), ("wolke0", 145, 415), ("wolke1", 310, 415), ("wolke2", 510, 415)],
    "mine": [("laterne0", 0, 416), ("laterne1", 66, 416), ("lore0", 122, 416), ("lore1", 236, 416)],
    "ruby": [("tuch0", 0, 415), ("tuch1", 68, 415)],
    "frost": [],
    "bazaar": [("wolken", 0, 336), ("dach0", 360, 336), ("dach1", 656, 336), ("lampe0", 360, 378), ("lampe1", 408, 378), ("wimpel0", 456, 378),
               ("wimpel1", 496, 378), ("laub0", 536, 378), ("laub1", 567, 378), ("laub2", 603, 378), ("laub3", 639, 378), ("laub4", 671, 378),
               ("laub5", 691, 378), ("laub6", 715, 378), ("laub7", 746, 378), ("laub8", 777, 378), ("laub9", 809, 378), ("fahne0", 836, 378),
               ("fahne1", 852, 378), ("fahne2", 862, 378)],
}
SCHIENE = (0, 415)                     # 257 Stellen der Lore, je zwei Bildpunkte
# Platz für den Vordergrund je Ausschnitt: Platte, wievielte Kulisse darauf
VORN = {
    "treasury": [("home_smp", 0, 0, 456)],
    "castle": [("home_sky", 0, 0, 977), ("keys_smp", 0, 0, 604), ("farmpass", 0, 0, 1254), ("pass", 0, 640, 415), ("pass_aktion", 0, 640, 692)],
    "mine": [("store", 0, 0, 550)],
    "ruby": [("pass", 1, 470, 415), ("pass_aktion", 1, 470, 692), ("geschenk", 0, 144, 415)],
    "frost": [("raenge_smp", 0, 0, 125)],
    "bazaar": [("home", 0, 0, 472)],
}
GLEICH = {"home_surv": "home_smp", "keys_surv": "keys_smp", "keys_sky": "keys_smp"}
REIHE, ZEILE, PLATTE = 36, 9, 90       # Kachelhöhe, Zeilenhöhe, Verschiebung der Platten (build_ui2_jshop.py)


def zahl(v, n):
    v = round(v)
    assert 0 <= v < 256 ** n, v
    return tuple(v >> 8 * i & 255 for i in reversed(range(n)))


def streifen(y, h):
    """Kulisse von y bis y + h (GUI-Pixel) in Streifen (oben, Höhe, Textzeile), je einer für Kachelreihen in derselben Zeile."""
    out = []
    for r in range(y // REIHE, (y + h - 1) // REIHE + 1):
        zeile = (r * REIHE - min(PLATTE, r * REIHE)) // ZEILE + 1
        a, b = max(y, r * REIHE), min(y + h, (r + 1) * REIHE)
        if out and out[-1][2] == zeile:
            out[-1] = (out[-1][0], b - out[-1][0], zeile)
        else:
            out.append((a, b - a, zeile))
    return out


def vordergrund(platte, k):
    """Was die Platte vor ihrer Kulisse zeichnet. An den schrägen Ecken steht dort die fertige Platte."""
    x, y, w, h = k["box"]
    vorn = k["vorn"].copy()
    fertig = platte.im.crop((x, y, x + w, y + h))
    fertig.putalpha(255)
    rand = k["maske"].point(lambda v: 255 if v < 255 else 0)
    vorn.paste(fertig, (0, 0), rand)
    return vorn


def quelle(name, teil=None):
    if name == "bazaar":
        return os.path.join(MARKT, (teil or "grund") + ".png")
    return os.path.join(SRC, "teil_%s_%s.png" % (name, teil) if teil else "grund_%s.png" % name)


def apply(pack, platten, namen=NAMEN[:5]):
    """Schreibt die Sprites der Motive und liefert je Platte die Streifen: (Sprite, Nummer, Kennung, x, y, w, h, Zeile)."""
    out = os.path.join(pack, "assets/kuby/textures/block/fx/stg")
    os.makedirs(out, exist_ok=True)
    stellen = {}
    for m, name in enumerate(NAMEN):
        if name not in namen:
            continue
        w, h = GROESSE[name]
        assert w % 16 == 0 and h % 16 == 0
        img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        belegt = [(0, 0, w, 1)]

        def setze(teil, x, y):
            box = (x, y, x + teil.width, y + teil.height)
            assert box[2] <= w and box[3] <= h and not any(box[0] < b[2] and b[0] < box[2] and box[1] < b[3] and b[1] < box[3] for b in belegt), (name, box)
            belegt.append(box)
            img.paste(teil, (x, y))

        grund = Image.open(quelle(name)).convert("RGBA")
        setze(grund, 0, 1)
        for teil, x, y in TEILE[name]:
            setze(Image.open(quelle(name, teil)).convert("RGBA"), x, y + 1)
        if name == "mine":
            with open(os.path.join(SRC, "schiene.json"), encoding="utf-8") as f:
                gleis = Image.new("RGBA", (514, 1))
                for i, (x, y, b) in enumerate(json.load(f)):
                    v = zahl(x * 64, 2) + zahl(y * 128, 2) + zahl(b * 1024, 2)
                    gleis.putpixel((2 * i, 0), v[:3] + (255,))
                    gleis.putpixel((2 * i + 1, 0), v[3:] + (255,))
            setze(gleis, SCHIENE[0], SCHIENE[1] + 1)
        kopf = [(255, m, 220), (128, 255, 0), (10, m, 0)]
        for n, (platte, i, vx, vy) in enumerate(VORN[name]):
            k = platten[platte].kulissen[i]
            assert k["name"] == name
            x, y, bw, bh = k["box"]
            setze(vordergrund(platten[platte], k), vx, vy + 1)
            oben = y // 3
            hoch = -(-(y + bh) // 3) - oben
            assert x % 3 == 0 and bw % 3 == 0
            teile = streifen(oben, hoch)
            assert len(teile) <= 5
            faktor = max(bw / grund.width, bh / grund.height)
            sx, sy = (grund.width - bw / faktor) / 2, (grund.height - bh / faktor) * k["anker"]
            kopf += [zahl(bw, 2) + (round(k["dim"] * 255),), zahl(bh, 2) + (y - oben * 3,), zahl(vx, 2) + (0,), zahl(vy, 2) + (0,),
                     zahl(sx * 4096, 3), zahl(sy * 4096, 3), zahl(2 ** 22 / faktor, 3)]
            kopf += [(teile[s][0] - oben, teile[s][1], 0) if s < len(teile) else (0, 0, 0) for s in range(5)]
            stellen.setdefault(platte, []).extend(("stg/k%d" % m, m * 32 + n, 220 + s, x // 3, a, bw // 3, b, z)
                                                  for s, (a, b, z) in enumerate(teile))
        for i, c in enumerate(kopf):
            img.putpixel((i, 0), c + (1,))
        img.save(os.path.join(out, "k%d.png" % m), optimize=True)
    for a, b in GLEICH.items() if NAMEN[0] in namen else ():
        x = platten[a].kulissen[0]
        assert x["box"] == platten[b].kulissen[0]["box"] and x["vorn"].tobytes() == platten[b].kulissen[0]["vorn"].tobytes(), a
        stellen[a] = stellen[b]
    print("ok Kulissen: %d Motive, %d Seiten" % (len(namen), len(stellen)))
    return stellen


def uebernehmen_markt(ausgabe):
    """Grundbild mit den beiden Masken in der Deckkraft (ohne Himmel 255, Himmel 128 weniger, Wasserfall 64 weniger) und die Teile."""
    grund = Image.open(os.path.join(ausgabe, "grund.png")).convert("RGB")
    deck = Image.new("L", grund.size, 255)
    for datei, x, y, v in (("maske_himmel", 324, 0, 128), ("maske_wasser", 501, 113, 64)):
        maske = Image.open(os.path.join(ausgabe, datei + ".png")).getchannel("A").point(lambda a: 255 if a > 127 else 0)
        weniger = deck.crop((x, y, x + maske.width, y + maske.height)).point(lambda a, v=v: a - v)
        deck.paste(weniger, (x, y), maske)
    grund.putalpha(deck)
    grund.save(os.path.join(MARKT, "grund.png"), optimize=True)
    for t, _, _ in TEILE["bazaar"]:
        Image.open(os.path.join(ausgabe, t + ".png")).convert("RGBA").save(os.path.join(MARKT, t + ".png"), optimize=True)


def uebernehmen(ausgabe):
    with open(os.path.join(ausgabe, "liste.json"), encoding="utf-8") as f:
        teile = json.load(f)["teile"]
    for name in NAMEN[:5]:
        img = Image.open(os.path.join(ausgabe, "grund_%s.png" % name)).convert("RGBA")
        assert img.getextrema()[3] == (255, 255)
        if name == "castle":
            # Deckkraft des Grundbilds: 255, wo Wolken ziehen dürfen, sonst 128
            m = Image.new("L", (img.width * 4, img.height * 4), 128)
            for t in teile:
                if t["szene"] == name and t["art"] == "wolke":
                    ImageDraw.Draw(m).polygon([(4 * x - .5, 4 * y - .5) for x, y in t["extra"][2]], fill=255)
            img.putalpha(m.resize(img.size, Image.BOX))
        img.save(os.path.join(SRC, "grund_%s.png" % name), optimize=True)
        for t, _, _ in TEILE[name]:
            Image.open(os.path.join(ausgabe, "teil_%s_%s.png" % (name, t))).convert("RGBA").save(
                os.path.join(SRC, "teil_%s_%s.png" % (name, t)), optimize=True)
    gleis = next(t["extra"] for t in teile if t["art"] == "schiene")
    with open(os.path.join(SRC, "schiene.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump([[round(v, 4) for v in p[:3]] for p in gleis], f, separators=(",", ":"))


if __name__ == "__main__":
    if sys.argv[1] == "markt":
        uebernehmen_markt(sys.argv[2])
    else:
        uebernehmen(sys.argv[1])
