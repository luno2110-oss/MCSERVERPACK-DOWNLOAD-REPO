#!/usr/bin/env python3
"""5 Test-Icons nach dem Skill juwelen-icon (Auftrag des Besitzers: Rang, Menü-Icon, UI-Icon, ein Icon, irgendwas).

  1 Rang      rank_kaiser   Amethyst-Schild mit goldenem Rand und Krone, Funkeln in der Gegenfarbe Gold   (30 x 32)
  2 Menü      menu_quests   Schriftrolle aus Pergament mit Holzrollen und rotem Siegel                    (32 x 32)
  3 UI        ui_settings   Zahnrad aus Stahl mit Saphir in der Mitte, klein für Knöpfe und Listen        (18 x 18)
  4 Icon      booster_xp    Trank-Flasche mit grünem, leuchtendem Inhalt und Korken                       (28 x 32)
  5 frei      trophy_bug    goldener Pokal mit Saphir auf Steinsockel (für die Bug-Jäger-Bestenliste)    (32 x 34)

Aufruf: python3 tools/icon_db/juwelen_test5.py [ausgabe-ordner]   (Standard: tools/icon_db/juwelen/test5)
"""
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from juwelen_kit import Sprite  # noqa: E402


def poly(w, h, pts):
    """Polygon als Punktmenge (ohne Kantenglättung)."""
    m = Image.new("1", (w, h), 0)
    ImageDraw.Draw(m).polygon(pts, fill=1)
    px = m.load()
    return {(x, y) for x in range(w) for y in range(h) if px[x, y]}


def erode(pts, n=1):
    for _ in range(n):
        pts = {p for p in pts if all((p[0] + dx, p[1] + dy) in pts for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))}
    return pts


def ring_of(pts):
    """Randreihe einer Form (innen)."""
    return {p for p in pts if any((p[0] + dx, p[1] + dy) not in pts for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))}


def disc_pts(cx, cy, r):
    return {(x, y) for x in range(int(cx - r - 1), int(cx + r + 2)) for y in range(int(cy - r - 1), int(cy + r + 2))
            if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r}


# ---------------------------------------------------------------------------------------------------------------------
def rank_kaiser():
    W, H = 30, 32
    sp = Sprite(W, H)
    shield = poly(W, H, [(2, 4), (8, 3), (14, 1), (15, 1), (21, 3), (27, 4), (27, 15), (24, 22), (15, 30), (14, 30),
                         (5, 22), (2, 15)])
    field = erode(shield, 2)
    sp.fill(shield - field, "gold", base=0.55, amp=0.45, depth=2)              # Goldrand (Wulst)
    sp.fill(field, "amethyst", base=0.42, amp=0.35, depth=5, grad=0.2)        # Feld: Edelstein-Platte
    sp.line(ring_of(field))                                                    # Fassung zwischen Rand und Feld
    # Krone als Wappen in der Mitte: 3 Zacken, Band, je Zacke ein Stein (Muster gleich, mittlerer größer = Bruch)
    crown = poly(W, H, [(8, 19), (8, 11), (11, 14), (14, 8), (15, 8), (18, 14), (21, 11), (21, 19)])
    sp.fill(crown, "gold", base=0.6, amp=0.4, depth=2)
    sp.line(ring_of(crown | {(x, y) for x in range(7, 23) for y in range(7, 21)
                             if (x, y) in field and any((x + dx, y + dy) in crown for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))}) - crown)
    for x in range(8, 22):                                                     # Band der Krone: Innenlinie oben
        sp.line([(x, 17)])
    sp.gem(14, 14, 1, "rot")
    sp.gloss(8, 11)
    sp.gloss(21, 11, (250, 240, 170))
    for gx, gy in ((5, 6), (6, 5), (4, 8)):                                    # Glanzkette am Rand oben links
        sp.gloss(gx, gy, (250, 246, 205))
    sp.gloss(9, 22, (240, 200, 250))                                           # Licht im Stein unten links
    sp.sparkle(26, 2, 5, "gold")
    sp.sparkle(3, 26, 3, "gold")
    sp.sparkle(27, 24, 3, "gold") if False else None
    return sp.render(seed=11)


def menu_quests():
    W, H = 32, 32
    sp = Sprite(W, H)
    paper = poly(W, H, [(6, 7), (25, 7), (25, 24), (6, 24)])
    sp.fill(paper, "pergament", base=0.6, amp=0.3, depth=3, grad=0.3)
    for x in range(6, 26):                                                      # Schatten der oberen Rolle
        sp.put(x, 9, "pergament", 0.18)
        sp.put(x, 10, "pergament", 0.35) if (x, 10) not in () else None
    for y in range(9, 23):                                                      # Wellung: rechte Bahn dunkler
        sp.put(24, y, "pergament", 0.3)
        sp.put(23, y, "pergament", 0.45)
        sp.put(7, y, "pergament", 0.85)                                         # linke Bahn im Licht
    for fx, fy in ((11, 21), (12, 21), (18, 11), (8, 18), (20, 15)):            # Fasern und Flecken (Alter)
        sp.put(fx, fy, "pergament", 0.3)
    sp.put(6, 22, "pergament", 0.2)                                             # abgegriffene Ecke
    # Schriftzeilen: gleichmäßig alle 3 px, die letzte kürzer (Bruch)
    for y, x1 in ((10, 22), (13, 22), (16, 22), (19, 15)):
        sp.line([(x, y) for x in range(9, x1 + 1) if not (x == 13 and y == 13)])
    # Rollen oben und unten: Holz-Zylinder mit runden Enden
    for y0 in (4, 23):
        roll = poly(W, H, [(4, y0), (27, y0), (28, y0 + 1), (28, y0 + 3), (27, y0 + 4), (4, y0 + 4), (3, y0 + 3), (3, y0 + 1)])
        sp.fill(roll, "holz", base=0.55, amp=0.45, depth=2, grad=0.5)
        sp.line([(x, y0 + 2) for x in range(6, 26) if x % 7 != 3])               # Maserung, Lücken versetzt
        sp.line([(x, y0 + 3) for x in (9, 10, 17, 18, 19)])
        for x in (3, 28):                                                       # Endkappen Gold
            for y in range(y0 + 1, y0 + 4):
                sp.put(x, y, "gold", 0.75 if y == y0 + 1 else 0.45)
    # Siegel: rote Wachsscheibe unten rechts über Papier und Rolle
    sp.disc(22, 21.5, 3.6, "rot", base=0.45, spread=0.7)
    sp.line([(21, 21), (22, 20), (23, 21), (22, 22)])                          # Prägung (Raute)
    sp.gloss(20, 19)
    sp.sparkle(29, 13, 5, "eis")
    sp.sparkle(2, 16, 3, "eis")
    return sp.render(seed=5)


def ui_settings():
    W, H = 18, 18
    sp = Sprite(W, H)
    cx, cy = 8.5, 8.5
    gear = disc_pts(cx, cy, 6.0)
    for k in range(8):                                                          # 8 Zähne, gleichmäßig
        a = k * math.pi / 4
        for t in (6.0, 7.0, 7.9):
            for o in (-0.9, 0.0, 0.9):
                x = cx + t * math.cos(a) - o * math.sin(a)
                y = cy + t * math.sin(a) + o * math.cos(a)
                gear.add((int(x), int(y)))
    hole = disc_pts(cx, cy, 2.2)
    sp.fill(gear - hole, "stahl", base=0.5, amp=0.2, depth=2, grad=0.0)
    sp.line(ring_of(disc_pts(cx, cy, 4.6)) - hole)                              # Nabe abgesetzt
    sp.gem(8, 8, 1, "saphir")
    sp.gloss(4, 4)
    return sp.render(noise=11, seed=3)


def booster_xp():
    W, H = 28, 32
    sp = Sprite(W, H)
    body = disc_pts(13.5, 21.0, 9.0)
    neck = poly(W, H, [(10, 7), (17, 7), (17, 13), (10, 13)])
    lip = poly(W, H, [(9, 5), (18, 5), (18, 7), (9, 7)])
    glass = body | neck
    liquid = {p for p in body if p[1] >= 18 or (p[1] >= 17 and 8 < p[0] < 19)}
    sp.fill(glass - liquid, "glas", base=0.22, amp=0.34, depth=2, grad=0.1)     # leeres Glas: innen dunkel, Rand hell
    sp.fill(liquid, "smaragd", base=0.55, amp=0.3, depth=4, grad=0.3)           # Trank
    for (x, y) in liquid:                                                       # Leuchten aus der Mitte des Tranks
        g = math.hypot(x - 13.5, y - 22.5)
        if g < 3.2:
            sp.put(x, y, "smaragd", 0.92 if g < 1.6 else 0.78)
    for (x, y) in liquid:                                                       # Glaswand vor dem Trank: 1 px Glas
        if (x - 1, y) not in glass or (x + 1, y) not in glass or (x, y + 1) not in glass:
            sp.put(x, y, "glas", 0.55 if x < 13 else 0.3)
    sp.line([(x, y) for (x, y) in liquid if (x, y - 1) not in liquid and (x, y - 1) in glass])   # Spiegel
    sp.fill(lip, "glas", base=0.55, amp=0.4, depth=1)
    cork = poly(W, H, [(10, 1), (17, 1), (17, 4), (10, 4)])
    sp.fill(cork, "holz", base=0.6, amp=0.4, depth=2, grad=0.3)
    sp.line([(12, 2), (15, 3)])                                                 # Korkporen
    for gx, gy in ((8, 15), (7, 16), (7, 17), (12, 9)):                         # Glasglanz: Streifen links
        sp.gloss(gx, gy, (232, 252, 250))
    sp.line([(x, 13) for x in range(10, 18)])                                   # Absatz Hals/Bauch
    for x in range(10, 18):                                                     # Band um den Hals mit Knoten
        sp.put(x, 9, "rot", 0.7 if x < 13 else 0.45)
        sp.put(x, 10, "rot", 0.35)
    sp.put(18, 10, "rot", 0.5)
    sp.put(19, 11, "rot", 0.3)
    sp.put(18, 11, "rot", 0.6)
    for bx, by in ((16, 21), (10, 24), (18, 26), (12, 20), (15, 27)):           # Blasen im Trank
        sp.gloss(bx, by, (200, 250, 205))
    sp.sparkle(24, 9, 5, "amethyst")
    sp.sparkle(3, 6, 3, "amethyst")
    return sp.render(seed=9)


def trophy_bug():
    W, H = 32, 34
    sp = Sprite(W, H)
    cup = poly(W, H, [(7, 3), (24, 3), (24, 9), (22, 15), (18, 19), (13, 19), (9, 15), (7, 9)])
    stem = poly(W, H, [(14, 19), (17, 19), (17, 23), (14, 23)])
    foot = poly(W, H, [(11, 23), (20, 23), (21, 25), (10, 25)])
    base = poly(W, H, [(7, 26), (24, 26), (24, 31), (7, 31)])
    handles = set()
    for cx in (6.0, 25.0):
        handles |= {p for p in disc_pts(cx, 8.5, 4.2) if p not in disc_pts(cx, 8.5, 2.2)}
    handles -= cup
    sp.fill(handles, "gold", base=0.45, amp=0.3, depth=1)
    sp.fill(cup, "gold", base=0.46, amp=0.34, depth=5, grad=0.16)
    sp.fill(stem | foot, "gold", base=0.5, amp=0.45, depth=2)
    sp.fill(base, "stein", base=0.58, amp=0.3, depth=2, grad=0.1)
    sp.line([(x, 28) for x in range(8, 24) if x != 19])                          # Fuge im Sockel, einmal unterbrochen
    sp.line([(15, y) for y in range(29, 31)])
    sp.line([(x, 4) for x in range(8, 24)])                                     # Lippe des Bechers
    sp.gem(15, 10, 3, "saphir")
    for gx, gy in ((9, 6), (9, 7), (9, 8), (10, 11)):                           # Glanzkette links am Becher
        sp.gloss(gx, gy, (250, 246, 205))
    sp.gloss(8, 5)
    sp.sparkle(28, 2, 7, "eis")
    sp.sparkle(3, 18, 5, "eis")
    sp.sparkle(27, 21, 3, "eis")
    return sp.render(seed=4)


ICONS = [("rank_kaiser", rank_kaiser), ("menu_quests", menu_quests), ("ui_settings", ui_settings),
         ("booster_xp", booster_xp), ("trophy_bug", trophy_bug)]


def main(out):
    os.makedirs(out, exist_ok=True)
    for name, fn in ICONS:
        fn().save(os.path.join(out, name + ".png"))
    print("gespeichert:", out)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "juwelen", "test5"))
