#!/usr/bin/env python3
"""Handelstisch (v2.07, Wunsch des Besitzers: „eine komplette Custom UI, die zum Traden passt und nicht wie eine Liste
aufgebaut ist“).

Das Fenster bleibt eine Truhe mit 6 Reihen (echte Items brauchen echte Slots), aber der Hintergrund ist ein Handelstisch
von oben, kein Raster mehr:

    Reihe 0   [Kopf] Namensschild  [Lampe] (Waage) [Lampe]  Namensschild [Kopf]
    Reihe 1-3 grünes Filz-Tablett 4 x 3 (dein Angebot) | Waagen-Säule | blaues Tablett 4 x 3 (Partner)
    Reihe 4   [Geldschale] [+100] [+1k] [+10k]  Säule  Geld-Schild des Partners [Geldschale]
    Reihe 5   ( Annehmen-Knopf, 3 Felder ) ( Status-Schild ) ( Abbrechen-Knopf, 3 Felder )

Wechselnde Teile (Lampen, Countdown, Knöpfe, Geld) sind Items mit eigenem Modell kuby:trade/<name> (16 px), alles
andere steht im Hintergrund. Leere Knopf-Felder tragen kuby:trade/blank (unsichtbar, aber mit Tooltip).
Farben: Nussholz und Messing wie die Generator-Grafiken (Tiefe, Nieten an den Ecken, Glühen aus den Lampen).

Bauen: draw() für build_chest_bg (Hintergrund), write_models(<pack>) für die Items.
"""
import json
import os

from PIL import Image, ImageDraw

W = 176
ROWS = 6
H = 114 + 18 * ROWS


def rgb(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


INK = rgb("1E1208")
# Nussholz (Licht oben links, Schatten unten rechts)
WOOD = [rgb(c) for c in ("2E1C0E", "4A2E18", "62401F", "7A5430", "9A6E40", "C49A62")]
# Messing / Gold
BRASS = [rgb(c) for c in ("5A3A0C", "8A5E14", "C08A24", "E0B040", "F4D67A", "FCF0C0")]
# Filz: grün (du), blau (Partner)
GREEN = [rgb(c) for c in ("13281A", "1C3A24", "27502F", "34663C", "4A8452", "7CB880")]
BLUE = [rgb(c) for c in ("101C30", "182A44", "223A5C", "2E4C74", "426890", "7CA0C8")]
RED = [rgb(c) for c in ("3A0C0C", "5E1414", "8A1E1A", "B43226", "D85A40", "F4A08A")]
GLASS = [rgb(c) for c in ("0E0A06", "1A140C", "2A2216")]


def slot_xy(row, col):
    return 7 + 18 * col, 17 + 18 * row


# ---------------------------------------------------------------------------------------------------------------------
# Hintergrund
# ---------------------------------------------------------------------------------------------------------------------

def bevel(d, x0, y0, x1, y1, ramp, lo=1, mid=2, hi=4, ink=True):
    """Erhabene Fläche: Kontur, Licht oben links, Schatten unten rechts."""
    d.rectangle((x0, y0, x1, y1), fill=ramp[mid])
    d.line((x0 + 1, y0 + 1, x1 - 1, y0 + 1), fill=ramp[hi])
    d.line((x0 + 1, y0 + 1, x0 + 1, y1 - 1), fill=ramp[hi])
    d.line((x0 + 1, y1 - 1, x1 - 1, y1 - 1), fill=ramp[lo])
    d.line((x1 - 1, y0 + 1, x1 - 1, y1 - 1), fill=ramp[lo])
    if ink:
        d.rectangle((x0, y0, x1, y1), outline=INK)


def recess(d, x0, y0, x1, y1, ramp, base=1):
    """Vertiefung: Schatten oben links, Licht unten rechts."""
    d.rectangle((x0, y0, x1, y1), fill=ramp[base])
    d.line((x0, y0, x1, y0), fill=ramp[0])
    d.line((x0, y0, x0, y1), fill=ramp[0])
    d.line((x0 + 1, y1, x1, y1), fill=ramp[base + 2])
    d.line((x1, y0 + 1, x1, y1), fill=ramp[base + 2])


def rivet(d, x, y):
    """Messing-Niete 3 x 3 mit Glanz oben links."""
    d.rectangle((x - 1, y - 1, x + 1, y + 1), fill=BRASS[2])
    d.point((x - 1, y - 1), fill=BRASS[5])
    d.point((x, y - 1), fill=BRASS[4])
    d.point((x - 1, y), fill=BRASS[4])
    d.point((x + 1, y + 1), fill=BRASS[0])


def wood_face(d, x0, y0, x1, y1, seed=0):
    """Holzfläche mit Maserung: Brettfugen alle 9 px, je Brett eine Maserlinie; eine Fuge springt (bewusst gebrochen)."""
    d.rectangle((x0, y0, x1, y1), fill=WOOD[3])
    y = y0
    k = 0
    while y <= y1:
        # Maserung: kurze helle und dunkle Striche, versetzt je Brett
        for x in range(x0 + (k * 7 + seed) % 11, x1, 13):
            d.line((x, y + 3, min(x1, x + 5), y + 3), fill=WOOD[4])
            if x + 6 <= x1:
                d.line((x + 6, y + 5, min(x1, x + 9), y + 5), fill=WOOD[2])
        if y + 8 <= y1:
            d.line((x0, y + 8, x1, y + 8), fill=WOOD[1])
        y += 9
        k += 1


def felt(d, x0, y0, x1, y1, ramp):
    """Filz-Tablett: Messingrand, innen Filz mit feinem Licht oben links, Ecknieten."""
    bevel(d, x0, y0, x1, y1, BRASS, lo=1, mid=3, hi=4)
    d.rectangle((x0 + 2, y0 + 2, x1 - 2, y1 - 2), fill=ramp[2])
    d.line((x0 + 2, y0 + 2, x1 - 2, y0 + 2), fill=ramp[0])
    d.line((x0 + 2, y0 + 2, x0 + 2, y1 - 2), fill=ramp[0])
    for cx, cy in ((x0 + 1, y0 + 1), (x1 - 1, y0 + 1), (x0 + 1, y1 - 1), (x1 - 1, y1 - 1)):
        d.point((cx, cy), fill=BRASS[5] if (cx, cy) == (x0 + 1, y0 + 1) else BRASS[1])


def felt_slot(d, x, y, ramp):
    """Ablagefeld auf dem Filz: nur vier Eckmarken wie auf einem Spieltisch und eine Spur Schatten, kein Raster."""
    d.point((x + 9, y + 9), fill=ramp[2])
    for (px, py, dx, dy) in ((x + 2, y + 2, 1, 1), (x + 15, y + 2, -1, 1), (x + 2, y + 15, 1, -1), (x + 15, y + 15, -1, -1)):
        d.point((px, py), fill=ramp[4])
        d.point((px + dx, py), fill=ramp[3])
        d.point((px, py + dy), fill=ramp[3])


def socket(d, x, y, ring=BRASS):
    """Runde Fassung 18 x 18 (Kopf, Lampe, Geldschale): Messingring, dunkles Glas innen."""
    cx, cy = x + 8.5, y + 8.5
    for yy in range(y, y + 18):
        for xx in range(x, x + 18):
            r = ((xx - cx) ** 2 + (yy - cy) ** 2) ** 0.5
            if r <= 9.2:
                if r > 8.2:
                    col = INK
                elif r > 6.6:
                    lit = (xx - cx) + (yy - cy) < 0
                    col = ring[4] if lit else ring[1]
                    if r > 7.6:
                        col = ring[3] if lit else ring[2]
                else:
                    col = GLASS[1] if (xx - cx) + (yy - cy) > -4 else GLASS[2]
                d.point((xx, yy), fill=col)


def plaque(d, x0, y0, x1, y1, ramp, arrow=0):
    """Schild: Holz mit farbiger Einlage und Messingnieten; arrow 1 = Pfeil nach rechts, -1 = nach links (Tauschrichtung)."""
    bevel(d, x0, y0, x1, y1, WOOD, lo=1, mid=2, hi=4)
    recess(d, x0 + 3, y0 + 3, x1 - 3, y1 - 3, ramp, base=1)
    cy = y0 + (y1 - y0) // 2
    if arrow:
        ax0, ax1 = x0 + 7, x1 - 7
        d.line((ax0, cy, ax1, cy), fill=BRASS[3])
        d.line((ax0, cy + 1, ax1, cy + 1), fill=BRASS[1])
        tip = ax1 if arrow > 0 else ax0
        for k in range(1, 4):
            d.point((tip - arrow * k, cy - k), fill=BRASS[4])
            d.point((tip - arrow * k, cy + 1 + k), fill=BRASS[1])
        d.point((ax0 if arrow > 0 else ax1, cy), fill=BRASS[5])
    rivet(d, x0 + 2, y0 + 2)
    rivet(d, x1 - 2, y1 - 2)


def button(d, x0, y0, x1, y1, ramp):
    """Breiter Knopf über drei Felder: Kontur, Licht oben, Schatten unten, Glanzkante links."""
    bevel(d, x0, y0, x1, y1, ramp, lo=1, mid=3, hi=4)
    d.line((x0 + 2, y0 + 2, x0 + 6, y0 + 2), fill=ramp[5])
    d.line((x0 + 2, y1 - 2, x1 - 2, y1 - 2), fill=ramp[2])
    # Messingecken
    for px, py in ((x0, y0), (x1, y0), (x0, y1), (x1, y1)):
        d.point((px, py), fill=BRASS[2])


def draw():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # --- Rahmen und Tischplatte (Nussholz, Messingkante, Nieten) ---
    d.rounded_rectangle((0, 0, W - 1, H - 1), radius=3, fill=INK)
    d.rounded_rectangle((1, 1, W - 2, H - 2), radius=2, fill=BRASS[2])
    d.line((3, 1, W - 4, 1), fill=BRASS[4])
    d.line((1, 3, 1, H - 4), fill=BRASS[4])
    d.line((3, H - 2, W - 4, H - 2), fill=BRASS[1])
    d.line((W - 2, 3, W - 2, H - 4), fill=BRASS[1])
    d.rectangle((3, 3, W - 4, H - 4), fill=INK)
    wood_face(d, 4, 4, W - 5, H - 5)
    for x, y in ((6, 6), (W - 7, 6), (6, H - 7), (W - 7, H - 7)):
        rivet(d, x, y)
    # Titelleiste: dunkleres Brett, darunter Messinglinie
    d.rectangle((4, 4, W - 5, 15), fill=WOOD[2])
    d.line((4, 4, W - 5, 4), fill=WOOD[4])
    d.line((5, 15, W - 6, 15), fill=BRASS[3])
    d.line((5, 16, W - 6, 16), fill=WOOD[1])
    for x, y in ((6, 6), (W - 7, 6)):
        rivet(d, x, y)

    # --- Tisch-Bereich (Reihen 0 bis 5) ---
    tx0, ty0 = 6, 17
    tx1, ty1 = W - 7, 17 + 18 * 6 - 1
    d.rectangle((tx0, ty0, tx1, ty1), fill=WOOD[2])
    d.line((tx0, ty0, tx1, ty0), fill=WOOD[1])

    # Reihe 0: Köpfe, Namensschilder, Lampen, Waage
    for col in (0, 8):
        socket(d, *slot_xy(0, col))
    x, y = slot_xy(0, 1)
    plaque(d, x - 1, y + 2, x + 36 + 1, y + 15, GREEN, arrow=1)
    x, y = slot_xy(0, 6)
    plaque(d, x - 1, y + 2, x + 36 + 1, y + 15, BLUE, arrow=-1)
    for col in (3, 5):
        socket(d, *slot_xy(0, col))

    # Waagen-Säule (Spalte 4, Reihen 0 bis 4): Messing mit Fassungen für den Countdown
    gx, gy = slot_xy(0, 4)
    bevel(d, gx + 5, gy + 10, gx + 12, gy + 18 * 5 - 2, BRASS, lo=1, mid=2, hi=4)
    # Waagbalken oben über Spalte 3 bis 5, mit Schalen-Ketten zu den Lampen
    d.line((gx - 12, gy + 3, gx + 29, gy + 3), fill=BRASS[3])
    d.line((gx - 12, gy + 4, gx + 29, gy + 4), fill=BRASS[1])
    d.line((gx - 12, gy + 2, gx + 29, gy + 2), fill=INK)
    d.line((gx - 12, gy + 5, gx + 29, gy + 5), fill=INK)
    # Drehpunkt (Krone) mittig
    bevel(d, gx + 4, gy, gx + 13, gy + 8, BRASS, lo=1, mid=3, hi=5)
    d.point((gx + 8, gy + 3), fill=BRASS[5])
    for r in range(1, 5):
        socket(d, *slot_xy(r, 4))
    # Fuß der Säule in Reihe 4 unten
    bx, by = slot_xy(4, 4)
    bevel(d, bx + 1, by + 15, bx + 16, by + 17, BRASS, lo=1, mid=2, hi=4)

    # Tabletts (Reihen 1 bis 3): grün links, blau rechts; Felder weich vertieft
    for col0, ramp in ((0, GREEN), (5, BLUE)):
        x0, y0 = slot_xy(1, col0)
        felt(d, x0 - 2, y0 - 2, x0 + 18 * 4 + 1, y0 + 18 * 3 + 1, ramp)
        for r in range(3):
            for c in range(4):
                felt_slot(d, *slot_xy(1 + r, col0 + c), ramp)

    # Reihe 4: Geld. Links Schale und drei Messing-Knöpfe, rechts Schild und Schale des Partners
    socket(d, *slot_xy(4, 0))
    for c in (1, 2, 3):
        x, y = slot_xy(4, c)
        bevel(d, x + 1, y + 1, x + 16, y + 16, WOOD, lo=1, mid=2, hi=4)
        d.rectangle((x + 3, y + 3, x + 14, y + 14), fill=WOOD[1])
    x, y = slot_xy(4, 5)
    plaque(d, x, y + 2, x + 18 * 3 - 1, y + 15, BLUE)
    socket(d, *slot_xy(4, 8))

    # Reihe 5: drei breite Knöpfe
    x, y = slot_xy(5, 0)
    button(d, x, y, x + 18 * 3 - 1, y + 17, GREEN)
    x, y = slot_xy(5, 3)
    bevel(d, x, y, x + 18 * 3 - 1, y + 17, WOOD, lo=1, mid=2, hi=4)
    recess(d, x + 3, y + 3, x + 18 * 3 - 4, y + 14, WOOD, base=1)
    rivet(d, x + 2, y + 2)
    rivet(d, x + 18 * 3 - 3, y + 15)
    x, y = slot_xy(5, 6)
    button(d, x, y, x + 18 * 3 - 1, y + 17, RED)

    # --- Spieler-Inventar: normale Slots in Holz ---
    inv = 30 + 18 * ROWS
    for r in range(3):
        for c in range(9):
            inv_slot(d, 7 + 18 * c, inv + 18 * r)
    for c in range(9):
        inv_slot(d, 7 + 18 * c, inv + 58)
    return img


def inv_slot(d, x, y):
    d.rectangle((x, y, x + 17, y + 17), fill=WOOD[2])
    d.line((x, y, x + 16, y), fill=WOOD[0])
    d.line((x, y, x, y + 16), fill=WOOD[0])
    d.line((x + 1, y + 17, x + 17, y + 17), fill=WOOD[4])
    d.line((x + 17, y + 1, x + 17, y + 17), fill=WOOD[4])


# ---------------------------------------------------------------------------------------------------------------------
# Items (16 px)
# ---------------------------------------------------------------------------------------------------------------------

def _img():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def orb(ramp, glow):
    """Leuchtende Lampe für die Fassungen: Kugel mit Glanz oben links, Glühen außen."""
    im = _img()
    px = im.load()
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            r = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if r <= 5.6:
                t = ((x - cx) + (y - cy)) / 11.0          # -0.5 oben links .. 0.5 unten rechts
                i = 4 if t < -0.25 else 3 if t < 0.05 else 2 if t < 0.3 else 1
                if r > 4.8:
                    i = max(0, i - 1)
                px[x, y] = ramp[i]
            elif glow and r <= 6.8:
                c = ramp[3]
                px[x, y] = (c[0], c[1], c[2], 90)
    px[5, 4] = ramp[5]
    px[6, 4] = ramp[5]
    px[5, 5] = ramp[5]
    return im


def dark_orb():
    im = _img()
    px = im.load()
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            r = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if r <= 5.6:
                t = ((x - cx) + (y - cy)) / 11.0
                px[x, y] = rgb("3A3024") if t < -0.2 else rgb("2A2218") if t < 0.2 else rgb("1C160E")
    px[5, 5] = rgb("5A4C38")
    return im


def check(ramp, lit):
    im = _img()
    d = ImageDraw.Draw(im)
    pts = [(2, 8), (6, 12), (13, 3)]
    d.line(pts, fill=INK, width=5)
    d.line(pts, fill=ramp[4] if lit else ramp[3], width=3)
    d.line([(3, 8), (6, 11)], fill=ramp[5])
    if lit:
        for p in ((13, 11), (11, 13)):
            d.point(p, fill=rgb("FCF0C0"))
    return im


def cross():
    im = _img()
    d = ImageDraw.Draw(im)
    for a, b in (((3, 3), (12, 12)), ((12, 3), (3, 12))):
        d.line((a, b), fill=INK, width=5)
    for a, b in (((3, 3), (12, 12)), ((12, 3), (3, 12))):
        d.line((a, b), fill=RED[4], width=3)
    d.line(((4, 4), (6, 6)), fill=RED[5])
    return im


def coins(n):
    """Münzstapel: n = 1 (+100), 2 (+1.000), 3 (+10.000), 4 (Geldschale voll)."""
    im = _img()
    d = ImageDraw.Draw(im)
    stacks = {1: [(5, 1)], 2: [(3, 2), (8, 1)], 3: [(2, 2), (6, 4), (10, 2)], 4: [(1, 3), (5, 5), (9, 4), (12, 2)]}[n]
    base = 13
    for sx, h in stacks:
        for k in range(h):
            y = base - 3 * k
            d.ellipse((sx - 1, y - 2, sx + 5, y + 2), fill=INK)
            d.ellipse((sx, y - 1, sx + 4, y + 1), fill=BRASS[3])
            d.line((sx + 1, y - 1, sx + 3, y - 1), fill=BRASS[5])
            d.line((sx + 1, y + 1, sx + 3, y + 1), fill=BRASS[1])
    return im


def hourglass(running):
    im = _img()
    d = ImageDraw.Draw(im)
    d.rectangle((3, 1, 12, 2), fill=WOOD[4], outline=None)
    d.rectangle((3, 13, 12, 14), fill=WOOD[2])
    d.line((3, 0, 12, 0), fill=INK)
    d.line((3, 15, 12, 15), fill=INK)
    glass = [(4, 3), (11, 3), (8, 8), (11, 12), (4, 12), (7, 8)]
    d.polygon(glass, fill=rgb("A8C8D8", 140), outline=INK)
    sand = BRASS[4]
    if running:
        d.polygon([(6, 5), (9, 5), (8, 7), (7, 7)], fill=sand)
        d.line((7, 8, 7, 11), fill=sand)
        d.polygon([(5, 12), (10, 12), (8, 10), (7, 10)], fill=sand)
    else:
        d.polygon([(5, 4), (10, 4), (8, 7), (7, 7)], fill=sand)
    d.point((5, 4), fill=rgb("FCF0C0"))
    return im


def scale():
    """Waage für das Feld in der Mitte (über der Säule): Krone mit Glanz."""
    im = _img()
    d = ImageDraw.Draw(im)
    d.polygon([(4, 12), (11, 12), (10, 6), (5, 6)], fill=BRASS[2], outline=INK)
    d.polygon([(3, 7), (5, 3), (7, 6), (8, 2), (9, 6), (11, 3), (12, 7)], fill=BRASS[3], outline=INK)
    d.line((5, 8, 10, 8), fill=BRASS[4])
    d.point((8, 9), fill=rgb("5FE3A0"))
    d.point((6, 4), fill=BRASS[5])
    return im


def blank():
    """Unsichtbar, aber nicht leer: ein Pixel mit Alpha 1, sonst überspringt der Bedrock-Pack-Bau das Modell."""
    im = _img()
    im.putpixel((8, 8), (30, 18, 8, 1))
    return im


ITEMS = {
    "blank": blank,
    "lamp_off": dark_orb,
    "lamp_red": lambda: orb(RED, False),
    "lamp_green": lambda: orb(GREEN[1:] + [rgb("B8F0B0")], True),
    "lamp_gold": lambda: orb(BRASS, True),
    "ok": lambda: check(GREEN[1:] + [rgb("C8F4C0")], False),
    "ok_on": lambda: check(GREEN[1:] + [rgb("E8FFE0")], True),
    "cancel": cross,
    "coins_1": lambda: coins(1),
    "coins_2": lambda: coins(2),
    "coins_3": lambda: coins(3),
    "coins_full": lambda: coins(4),
    "wait": lambda: hourglass(False),
    "run": lambda: hourglass(True),
    "scale": scale,
}


def write_models(out):
    tdir = os.path.join(out, "assets/kuby/textures/item/trade")
    mdir = os.path.join(out, "assets/kuby/models/item/trade")
    idir = os.path.join(out, "assets/kuby/items/trade")
    for dd in (tdir, mdir, idir):
        os.makedirs(dd, exist_ok=True)
    for name, fn in ITEMS.items():
        fn().save(os.path.join(tdir, name + ".png"))
        with open(os.path.join(mdir, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "kuby:item/trade/" + name}}, f)
        with open(os.path.join(idir, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"model": {"type": "minecraft:model", "model": "kuby:item/trade/" + name}}, f)
    return list(ITEMS)


def preview(path):
    """Vorschau in 3-fach mit Beispiel-Items (zum Ansehen vor dem Abgeben)."""
    bg = draw()
    sheet = bg.copy()
    place = {(0, 3): "lamp_green", (0, 5): "lamp_red", (0, 4): "scale", (1, 4): "lamp_gold", (2, 4): "lamp_gold",
             (3, 4): "lamp_off", (4, 4): "lamp_off", (4, 0): "coins_full", (4, 1): "coins_1", (4, 2): "coins_2",
             (4, 3): "coins_3", (4, 8): "coins_full", (5, 1): "ok", (5, 4): "run", (5, 7): "cancel"}
    for (r, c), name in place.items():
        x, y = slot_xy(r, c)
        sheet.alpha_composite(ITEMS[name](), (x + 1, y + 1))
    big = sheet.resize((W * 3, H * 3), Image.NEAREST)
    big.save(path)


if __name__ == "__main__":
    import sys
    preview(sys.argv[1] if len(sys.argv) > 1 else "trade_preview.png")
