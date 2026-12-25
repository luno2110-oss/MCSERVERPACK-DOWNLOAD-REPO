"""Effekte in den Fenstern (v2.07): Neon-Leuchten an Rahmen, Glanz-Streifen, pulsierende Punkte und animierte Icons.

Wie es geht: Minecraft 1.21.11 zeigt Sprites aus dem Block-Atlas als Objekt im Text (Komponente "object"). Ein
eigener Text-Shader (tools/fx_shaders, im Pack als Overlay nur für Pack-Format 75) erkennt diese Effekt-Sprites an
einer Kennung im ersten Pixel und zieht das 8x8-Zeichen auf den ganzen Kasten auf. Die Vertex-Farbe des Zeichens
trägt Lage und Größe (de.kuby.kubyplugins.ui.Canvas#glow usw.), die Sprite-Pixel der ersten Zeile tragen Art,
Leuchtrand und Farbe. Die Zeit kommt aus der Sprite-Animation (.mcmeta): Pixel (1,0) läuft als Uhr (sin, cos) im
Kreis, so pulsiert und wandert es ohne Zeit-Uniform (die gibt es für Text in der Oberfläche nicht).

Kopfzeile jedes Effekt-Sprites (alle Alpha 1, also ohne Shader unsichtbar):
- (0,0) Kennung FF00FE
- (1,0) Uhr: R = 0,5 + 0,5 sin, G = 0,5 + 0,5 cos
- (2,0) R = Art (0 Rahmen, 1 Glanz, 2 Punkt, 3 Icon), G = Leuchtrand in px, B = Schalter (1: Funke läuft rundum)
- (3,0) Farbe des Leuchtens

Ergebnis:
- assets/kuby/textures/block/fx/<name>.png (+ .mcmeta)
- Overlay fx_1_21_11/assets/minecraft/shaders/core/rendertype_text.{vsh,fsh}
- tools/assets/fx/icon_bug_frames.png (Bilder des Käfer-Icons nebeneinander, zum Anschauen)
"""
import json
import math
import os
import shutil

from PIL import Image, ImageDraw

from build_hub_icons import INK, mix, rgb

HERE = os.path.dirname(os.path.abspath(__file__))
OVERLAY = "fx_1_21_11"
SIZE = 32

# Name -> (Art, Leuchtrand, Schalter, Farbe oder (Farbe, zweite Farbe), Takt in Ticks)
EFFECTS = {
    "ring_cyan": (0, 6, 0, "3FC8FF", 60),
    "ring_violet": (0, 6, 1, "C070FF", 80),
    "ring_gold": (0, 6, 1, "FFC84A", 80),
    "band": (1, 0, 0, "FFF4DC", 160),
    # Hervorhebungen für besondere Cosmetics und Shop-Angebote (Canvas.highlight): Glanz in Gold oder Violett,
    # schmales Leuchten (3 px, passt zwischen Kacheln) mit Funke
    "band_gold": (1, 0, 0, "FFE3A0", 160),
    "band_violet": (1, 0, 0, "E8C8FF", 160),
    "ring_gold_soft": (0, 3, 1, "FFC84A", 100),
    "ring_violet_soft": (0, 3, 1, "C070FF", 100),
    # Neon-Röhre (Art 4) für das beste Preis-Leistungs-Angebot: Rand leuchtet ruhig mit Farbverlauf rundum (2);
    # Schalter 1 (kurzes Flackern) ist aus: im Spiel sah die Röhre dann wie halb kaputt aus
    "neon_legend": (4, 6, 3, ("FF7A1F", "FFD84A"), 120),
    "neon_violet": (4, 6, 3, ("B54CFF", "FF5CD0"), 120),
    "neon_pink": (4, 6, 3, ("FF3F9A", "FFB13F"), 120),
    "dot_amber": (2, 3, 0, "FFC23A", 30),
    "dot_green": (2, 3, 0, "6CE86E", 40),
}
# Icons (Art 3): Name -> Funktion, die die Bilder liefert, und die Zeiten je Bild
SIGNATURE = (255, 0, 254, 1)


def bounds_font(out):
    """Schrift kuby:fxb: U+E07F ist ein unsichtbares Zeichen, 512 x 512 Pixel groß (ragt 505 Pixel über die Zeile),
    danach U+E07E mit Vorschub -9. Canvas setzt es an den Anfang jeder Zeile mit Effekten: der Client legt eine
    Textzeile in eine Ebene über allen früheren Zeilen, deren Rahmen sie schneidet, so liegt die Effekt-Zeile über dem
    ganzen Kasten. U+E07D ist dasselbe Zeichen, ragt aber auch 256 Pixel nach unten: für Effekte, die unter späteren
    Zeilen liegen sollen (Canvas, Glyph.cap). Mit U+E07F träfe eine Zeile knapp darunter den Rahmen nicht und rutschte
    im Client unter den Effekt (Trophäen-Schild hinter dem Portal, 25.12.2026). Alpha 1: jeder Text-Shader verwirft den Pixel, die Glyphe zählt trotzdem für den Rahmen."""
    tex = os.path.join(out, "assets/kuby/textures/font")
    os.makedirs(tex, exist_ok=True)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for y in range(64):
        img.putpixel((0, y), (0, 0, 0, 1))
    img.save(os.path.join(tex, "fx_bounds.png"))
    font = os.path.join(out, "assets/kuby/font")
    os.makedirs(font, exist_ok=True)
    with open(os.path.join(font, "fxb.json"), "w", encoding="utf-8") as f:
        json.dump({"providers": [
            {"type": "bitmap", "file": "kuby:font/fx_bounds.png", "height": 512, "ascent": 512, "chars": ["\ue07f"]},
            {"type": "bitmap", "file": "kuby:font/fx_bounds.png", "height": 512, "ascent": 256, "chars": ["\ue07d"]},
            {"type": "space", "advances": {"\ue07e": -9}}]}, f)


def header(px, kind, margin, flags, color, phase):
    px[0, 0] = SIGNATURE
    px[1, 0] = (round(127.5 + 127.5 * math.sin(phase)), round(127.5 + 127.5 * math.cos(phase)), 0, 1)
    px[2, 0] = (kind, margin, flags, 1)
    c1, c2 = (color, color) if isinstance(color, str) else color
    px[3, 0] = rgb(c1) + (1,)
    px[4, 0] = rgb(c2) + (1,)


def effect_strip(kind, margin, flags, color, ticks):
    """Ein Bild je Tick (frametime 1): nur die Kopfzeile, die Uhr läuft einmal im Kreis."""
    img = Image.new("RGBA", (SIZE, SIZE * ticks), (0, 0, 0, 0))
    for i in range(ticks):
        frame = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
        header(frame.load(), kind, margin, flags, color, 2 * math.pi * i / ticks)
        img.paste(frame, (0, SIZE * i))
    return img


# ---------------------------------------------------------------- Käfer-Icon (Bug melden)

SHELL = [rgb(c) for c in ("3B1B57", "592A87", "7538B2", "9146E0", "B571EC", "CF96F4")]
DARK = [rgb(c) for c in ("1E1030", "2C1A44", "3D2759", "533A74", "6E5594")]
NEON = [rgb(c) for c in ("1C6FB8", "2DAEF9", "7CF5FF", "D8FFFF")]
LEG = rgb("6E5594")
LEG_TIP = rgb("4A3566")
FEELER = rgb("8A6FB0")
OUTLINE = mix(rgb("3B1B57"), INK, 0.88)


def _ellipse_mask(box):
    m = Image.new("L", (SIZE, SIZE), 0)
    ImageDraw.Draw(m).ellipse(box, fill=255)
    return m


def _shade(ramp, x, y, box, lift=0.0):
    """Stufe aus der Rampe: Licht oben links, nach unten dunkler (harte Stufen, keine Zwischenfarben)."""
    x0, y0, x1, y1 = box
    nx = (x + 0.5 - (x0 + x1 + 1) / 2) / max(1.0, (x1 - x0 + 1) / 2)
    ny = (y + 0.5 - (y0 + y1 + 1) / 2) / max(1.0, (y1 - y0 + 1) / 2)
    v = 0.55 - 0.32 * nx - 0.42 * ny + lift
    i = max(0, min(len(ramp) - 2, int(v * (len(ramp) - 1))))
    return ramp[i]


def bug_frame(f):
    """Bild f von 8: Fühler zucken, Beine trippeln, Neon-Flecken pulsieren, ein Funkeln oben rechts."""
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    sh = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    ImageDraw.Draw(sh).ellipse((6, 26, 26, 31), fill=(0, 0, 0, 80))
    img.alpha_composite(sh)
    px = img.load()

    sway = (0, 0, 0, 1, 2, 1, 0, 0)[f]
    step = (0, 0, 1, 0, 1, 0, 0, 0)[f]
    glow = (0.55, 0.7, 0.85, 1.0, 0.9, 0.75, 0.6, 0.5)[f]

    # Beine (hinter dem Körper): drei Paare, Spitzen dunkler; beim Trippeln heben sich L1, R2, L3 bzw. R1, L2, R3
    legs = [((10, 10), (7, 8), (5, 5)), ((9, 16), (5, 15), (3, 17)), ((10, 23), (6, 25), (4, 28))]
    for i, pts in enumerate(legs):
        for side in (0, 1):
            lift = step if (i + side) % 2 == 0 else 0
            p = [(x if side == 0 else 31 - x, y - (lift if k == 2 else 0)) for k, (x, y) in enumerate(pts)]
            d = ImageDraw.Draw(img)
            d.line([p[0], p[1]], fill=LEG + (255,))
            d.line([p[1], p[2]], fill=LEG_TIP + (255,))

    parts = [((7, 11, 24, 28), SHELL, 0.0), ((10, 7, 21, 13), DARK, 0.3), ((12, 4, 19, 9), DARK, 0.15)]
    union = Image.new("L", (SIZE, SIZE), 0)
    for box, ramp, lift in parts:
        m = _ellipse_mask(box)
        mp = m.load()
        for y in range(SIZE):
            for x in range(SIZE):
                if mp[x, y] >= 128:
                    px[x, y] = _shade(ramp, x, y, box, lift) + (255,)
        union.paste(255, (0, 0), m)
    up = union.load()

    # Naht zwischen den Flügeldecken, links im Schatten der rechten Decke
    for y in range(13, 28):
        if up[15, y] >= 128:
            px[15, y] = DARK[0] + (255,)
        if up[16, y] >= 128 and y > 14:
            px[16, y] = SHELL[1] + (255,)
    # Kante Halsschild / Flügeldecken
    for x in range(9, 23):
        if up[x, 13] >= 128:
            px[x, 13] = DARK[1] + (255,)

    # Neon-Flecken: zwei je Seite, gleich verteilt; der untere rechte ist kleiner (bewusster Bruch)
    spots = [((11, 16), 2), ((12, 22), 2), ((19, 16), 2), ((18, 23), 1)]
    halo = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    hp = halo.load()
    for (sx, sy), s in spots:
        cx, cy = sx + (s - 1) / 2, sy + (s - 1) / 2
        for y in range(SIZE):
            for x in range(SIZE):
                if up[x, y] < 128:
                    continue
                d = math.hypot(x - cx, y - cy)
                if d < 3.2:
                    a = (1 - d / 3.2) * 0.55 * glow
                    r, g, b, _ = px[x, y]
                    c = mix((r, g, b), NEON[1], a)
                    hp[x, y] = c + (255,)
    img.alpha_composite(halo)
    for (sx, sy), s in spots:
        for dy in range(s):
            for dx in range(s):
                core = NEON[3] if (dx, dy) == (0, 0) and glow > 0.8 else NEON[2]
                px[sx + dx, sy + dy] = core + (255,)
        if s == 2:
            px[sx + 1, sy + 1] = NEON[1] + (255,)

    # Kontur um den Körper, fast schwarz in Violett; an der Lichtseite (oben links) eine Stufe heller
    edge = []
    for y in range(SIZE):
        for x in range(SIZE):
            if up[x, y] >= 128:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                xx, yy = x + dx, y + dy
                if 0 <= xx < SIZE and 0 <= yy < SIZE and up[xx, yy] >= 128:
                    edge.append((x, y))
                    break
    for x, y in edge:
        lit = x < 13 and y < 17
        px[x, y] = (mix(OUTLINE, SHELL[0], 0.45) if lit else OUTLINE) + (255,)

    # Glanz oben links auf Decke und Halsschild
    for x, y, c in ((10, 14, SHELL[5]), (11, 13, SHELL[4]), (9, 15, SHELL[4]), (13, 8, DARK[4]), (14, 5, DARK[3])):
        if up[x, y] >= 128:
            px[x, y] = c + (255,)

    # Fühler (vor allem anderen): zwei Bögen, schwingen nach außen
    for side in (0, 1):
        pts = [(14, 4), (12, 2), (9 - sway, 1)]
        if side:
            pts = [(31 - x, y) for x, y in pts]
        d = ImageDraw.Draw(img)
        d.line(pts[:2], fill=FEELER + (255,))
        d.line(pts[1:], fill=LEG + (255,))
        tip = pts[2]
        px[tip[0], tip[1]] = NEON[1] + (255,)

    # Funkeln oben rechts (weißer Kern, farbiges Kreuz)
    spark = (0, 0, 0, 0, 1, 2, 1, 0)[f]
    if spark:
        x, y = 27, 7
        px[x, y] = (255, 255, 255, 255)
        for i in range(1, spark + 1):
            for dx, dy in ((i, 0), (-i, 0), (0, i), (0, -i)):
                px[x + dx, y + dy] = NEON[2] + (255 if i < spark else 170,)
    # Kopfzeile: die ersten vier Pixel bleiben für den Shader frei
    for x in range(4):
        px[x, 0] = (0, 0, 0, 0)
    return img


ICONS = {
    "icon_bug": (bug_frame, 8, [20, 3, 3, 3, 3, 3, 3, 3]),
}


def icon_strip(fn, n):
    img = Image.new("RGBA", (SIZE, SIZE * n), (0, 0, 0, 0))
    for i in range(n):
        fr = fn(i)
        header(fr.load(), 3, 0, 0, "FFFFFF", 0.0)
        img.paste(fr, (0, SIZE * i))
    return img


def build(out):
    tex = os.path.join(out, "assets/kuby/textures/block/fx")
    os.makedirs(tex, exist_ok=True)
    for name, (kind, margin, flags, color, ticks) in EFFECTS.items():
        effect_strip(kind, margin, flags, color, ticks).save(os.path.join(tex, name + ".png"))
        with open(os.path.join(tex, name + ".png.mcmeta"), "w", encoding="utf-8") as f:
            json.dump({"animation": {"frametime": 1}}, f)
    bounds_font(out)
    # Shader-Vorhang der Öffnen-Animation (v2.07) wieder entfernt: Reste aus älteren Bauten löschen
    for f in os.listdir(tex):
        if f.startswith("curtain_") and f.endswith(".png"):
            os.remove(os.path.join(tex, f))
    for f in ("assets/kuby/font/curtain.json", OVERLAY + "/assets/kuby/font/curtain.json", OVERLAY + "/assets/kuby/font/curtain.ttf",
              OVERLAY + "/assets/kuby/textures/font/curtain_bounds.png",
              OVERLAY + "/assets/minecraft/shaders/core/rendertype_text_intensity.vsh",
              OVERLAY + "/assets/minecraft/shaders/core/rendertype_text_intensity.fsh"):
        if os.path.exists(os.path.join(out, f)):
            os.remove(os.path.join(out, f))
    for name, (fn, n, times) in ICONS.items():
        icon_strip(fn, n).save(os.path.join(tex, name + ".png"))
        with open(os.path.join(tex, name + ".png.mcmeta"), "w", encoding="utf-8") as f:
            json.dump({"animation": {"frames": [{"index": i, "time": t} for i, t in enumerate(times)]}}, f)
    # Vorschau der Icon-Bilder
    prev = os.path.join(HERE, "assets", "fx")
    os.makedirs(prev, exist_ok=True)
    for name, (fn, n, _) in ICONS.items():
        sheet = Image.new("RGBA", (SIZE * n, SIZE), (0, 0, 0, 0))
        for i in range(n):
            sheet.paste(fn(i), (SIZE * i, 0))
        sheet.save(os.path.join(prev, name + "_frames.png"))
    # Rangschimmer der PvP-Wappen (Archiv „Kuby-Rangschimmer“, 23.12.2026): fertige Bilder, je Wappen 9 bzw. 4 Kacheln mit
    # derselben Uhr (Canvas.rankShimmer). Unverändert kopieren, die Steuerpixel der ersten Zeile müssen genau stimmen
    ranks = os.path.join(HERE, "assets", "ui2", "pvp", "schimmer", "pack", "assets/kuby/textures/block/fx")
    for f in sorted(os.listdir(ranks)):
        shutil.copyfile(os.path.join(ranks, f), os.path.join(out, "assets/kuby/textures/block/fx", f))
    # Lichtpartikel: Steuertags und Nutzdaten unverändert übernehmen.
    rel = "assets/kuby/textures/block/fx/motes"
    motes = os.path.join(HERE, "assets", "ui2", "pvp", "partikel", "pack", rel)
    os.makedirs(os.path.join(out, rel), exist_ok=True)
    for i in range(1, 207):
        for suffix in (".png", ".png.mcmeta"):
            name = str(i) + suffix
            shutil.copyfile(os.path.join(motes, name), os.path.join(out, rel, name))
    rise = os.path.join(HERE, "assets", "ui2", "pvp", "aufstieg", "frames")
    rise_files = [str(n) + "_" + str(t) + ".png" for n in range(1, 6) for t in [40,41,42,43,44,45,46,47,48,49,50,51,52,53,54,55,56,57,58,59,60,61,62,63,64,65,66,67,68,69,70,71,72,73,74,75,76,77,78,79,80,81,82,83,84,85,86,87,88,89,90,91,92,93,94,95,96,97,98]]
    rise_out = os.path.join(out, "assets/kuby/textures/block/fx/rise")
    os.makedirs(rise_out, exist_ok=True)
    for name in rise_files:
        shutil.copyfile(os.path.join(rise, name), os.path.join(rise_out, name))
    # Shader als Overlay nur für 1.21.11 (Pack-Format 75): ältere oder neuere Clients behalten den Vanilla-Shader
    core = os.path.join(out, OVERLAY, "assets/minecraft/shaders/core")
    os.makedirs(core, exist_ok=True)
    for f in ("rendertype_text.vsh", "rendertype_text.fsh"):
        shutil.copyfile(os.path.join(HERE, "fx_shaders", f), os.path.join(core, f))
    return len(EFFECTS) + len(ICONS) + len(os.listdir(ranks)) // 2 + 206 + len(rise_files)


def overlay_entry():
    """Eintrag für pack.mcmeta. Nur die neue Schreibweise: 1.21.11 verwirft Overlays mit "formats" ganz
    ("deprecated starting from pack format 65"), ältere Clients übergehen den Eintrag (kein Shader, Pack lädt)."""
    return {"directory": OVERLAY, "min_format": 75, "max_format": 75}


if __name__ == "__main__":
    import sys

    print("ok fx:", build(sys.argv[1] if len(sys.argv) > 1 else "resourcepack/KubyUI"))
