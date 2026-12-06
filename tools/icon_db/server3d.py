#!/usr/bin/env python3
"""Alle selbst gezeichneten Server-Icons neu im Stil des Icon-Bogens, als 3D-Körper (kit3d).

Auftrag des Besitzers (06.12.2026): „Mit dem Wissen zeichnest du bitte nochmal alle Icons neu, die wir aktuell auf dem
Server haben … alle außer die, die du von den damaligen Referenzen hattest.“

Neu gebaut werden die eigenen Zeichnungen:
  hb_  Hauptmenü, Insel, OneBlock, Kategorien (tools/assets/hub)       - Stufen _t2 bis _t4 wie bisher (Funkel-Sterne)
  ck_  Cookie Clicker (tools/assets/cookie)
  ev_  Event-Kopfbilder (tools/assets/events, *_head)
Nicht angefasst: alles aus den Referenzen (js_, jss_, pt_, rg_, fr_, su_, ib_, pf_, pw_, qu_, Battlepass, Guide,
Einstellungen, Hilfe-Icons), die Generator-Grafiken (Lieblingsstil des Besitzers), Gesichter, Schriftzüge, Knöpfe und
Mini-Symbole unter 20 px.

Jedes neue Icon hat genau die Größe des alten (die Dialoge setzen die Bilder nach ihrer Größe).
Ausgabe nur zum Anschauen: tools/icon_db/server_neu/<satz>/art_<name>.png und Vergleichsbögen alt | neu.
Ins Pack kommt erst etwas nach Freigabe durch den Besitzer.

Aufruf: python3 tools/icon_db/server3d.py [name ...]
"""
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
TOOLS = os.path.dirname(HERE)
sys.path.insert(0, HERE)
sys.path.insert(0, TOOLS)
from kit3d import Scene, fit, planks, rot_matrix  # noqa: E402

FASE = (0.05, -0.03)
OUT = os.path.join(HERE, "server_neu")
SETS = {"hb": "hub", "ck": "cookie", "ev": "events"}


def R(*a):
    return rot_matrix(*a)


def on(rot, local, at=(0, 0, 0)):
    """Punkt im gedrehten Objektraum -> Welt (für Teile, die auf einer gedrehten Fläche sitzen)."""
    return tuple(np.asarray(at, dtype=float) + R(*rot) @ np.asarray(local, dtype=float))


def star_pts(r_out, r_in, n=5, a0=90.0):
    return [((r_out if i % 2 == 0 else r_in) * math.cos(math.radians(a0) + i * math.pi / n),
             (r_out if i % 2 == 0 else r_in) * math.sin(math.radians(a0) + i * math.pi / n)) for i in range(2 * n)]


def circle_pts(r, n=24, cx=0.0, cy=0.0):
    return [(cx + r * math.cos(2 * math.pi * i / n), cy + r * math.sin(2 * math.pi * i / n)) for i in range(n)]


def heart_pts(s=1.0, n=40):
    out = []
    for i in range(n):
        t = 2 * math.pi * i / n
        x = 16 * math.sin(t) ** 3
        y = 13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)
        out.append((x * s, (y + 2) * s))
    return out


# ================================================================================================= Teile
def coin(sc, mat="gold", R_=7.0, h=2.2, at=(0, 0, 0), rot=(90, 0, 0), emblem="stern", part=None, emat=None):
    """Münze: Zylinder (Achse = Objekt-y, mit rot=(90,0,0) zeigt die Fläche zur Kamera), Randrille, Prägung."""
    part = part or "muenze%d" % len(sc.prims)
    sc.cyl(mat, R_, h, at=at, rot=rot, r=0.7, part=part,
           lines=lambda q: (np.abs(np.hypot(q[:, 0], q[:, 2]) - (R_ - 1.6)) < 0.45) & (np.abs(q[:, 1]) > h / 2 - 0.5))
    if emblem == "stern":
        loc = (0, 0, h / 2 + 0.15)
        sc.extrude(emat or mat, star_pts(R_ * 0.55, R_ * 0.24), 0.9, at=on(rot, (0, h / 2, 0), at),
                   rot=(rot[0] - 90, rot[1], rot[2]), r=0.25, part=part + "_s", shade=0.1)
    elif emblem == "plus":
        pass
    return sc


def cookie(sc, R_=9.0, h=3.2, at=(0, 0, 0), rot=(90, 0, 0), mat="keks", chips=7, seed=3, part="keks", chip="schoko"):
    sc.cyl(mat, R_, h, at=at, rot=rot, r=1.3, part=part)
    rnd = np.random.RandomState(seed)
    pts = [(0.0, 0.0)]
    while len(pts) < chips:
        a, r = rnd.uniform(0, 2 * math.pi), rnd.uniform(0.25, 0.75) * R_
        p = (r * math.cos(a), r * math.sin(a))
        if all(math.hypot(p[0] - q[0], p[1] - q[1]) > R_ * 0.38 for q in pts):
            pts.append(p)
    for i, (x, z) in enumerate(pts[1:] if chips > 1 else pts):
        sc.sphere(chip, R_ * 0.13, at=on(rot, (x, h / 2 - 0.2, z), at), part="chip%d_%s" % (i, part))
    return sc


def grass_block(sc, size=14.0, at=(0, 0, 0), top="blatt", side="holz", part="block"):
    s = size
    sc.box(side, (s, s, s), at=at, r=0.6, part=part, shade=0.05,
           lines=lambda q: ((q[:, 0] * 1.7 + q[:, 2] * 0.9 + q[:, 1] * 3.1) % 4.3 < 0.7) & (q[:, 1] < s / 2 - 3))
    sc.box(top, (s + 0.4, 3.2, s + 0.4), at=(at[0], at[1] + s / 2 - 1.4, at[2]), r=0.6, part=part + "_gras", shade=0.08)
    return sc


def chest(sc, wood="leder", band="gold", w=22.0, h=10.0, d=14.0, at=(0, 0, 0), open_=0.0, content=None, lock=True):
    """Truhe: Kasten, gewölbter Deckel (open_ in Grad nach hinten), Goldbänder, Schloss, optional Inhalt-Haufen."""
    x0, y0, z0 = at
    sc.box(wood, (w, h, d), at=(x0, y0 - h / 2, z0), r=0.8, part="kasten",
           lines=planks(1, 3.6, 1.0, lo=-h / 2 + 1, hi=h / 2 - 1))
    hinge = np.array([x0, y0, z0 - d / 2])
    rot = (-open_, 0, 0)
    lid_c = hinge + R(*rot) @ np.array([0, 0, d / 2])
    lid_rot = R(-open_, 0, 0) @ R(0, 0, 90)          # erst quer legen, dann um das Scharnier aufklappen
    sc.cyl(wood, d / 2, w, at=tuple(lid_c), rot=lid_rot, r=0.8, part="deckel",
           lines=planks(2, 3.0, 0.5, lo=-d / 2 + 1, hi=d / 2 - 1))
    if open_ > 0:
        # Deckel ist ein halber Zylinder: untere Hälfte wegschneiden (in Deckel-Koordinaten unter der Scharnier-Ebene)
        sc.box(wood, (w + 4, d, d + 4), at=tuple(hinge + R(*rot) @ np.array([0, -d / 2, d / 2])), rot=rot).cut(
            parts=["deckel", "deckelband"])
    for sx in (-1, 1):
        bx = x0 + sx * (w / 2 - 3.2)
        sc.box(band, (2.6, h + 0.6, d + 0.6), at=(bx, y0 - h / 2, z0), r=0.5, part="band")
        sc.cyl(band, d / 2 + 0.4, 2.6, at=tuple(np.array([bx, lid_c[1], lid_c[2]])), rot=lid_rot, r=0.5,
               part="deckelband")
    sc.box(band, (w + 0.8, 1.8, d + 0.8), at=(x0, y0 - h + 0.6, z0), r=0.5, part="sockel")
    if lock:
        sc.box(band, (4.2, 5.0, 1.8), at=(x0, y0 - 1.2, z0 + d / 2 + 0.4), r=0.7, part="schloss", shade=0.1,
               lines=lambda q: (np.abs(q[:, 0]) < 0.6) & (q[:, 1] < 0.8) & (q[:, 1] > -1.8) & (q[:, 2] > 0.3))
    if content:
        rnd = np.random.RandomState(5)
        for i in range(content.get("n", 14)):
            mat = content["mats"][i % len(content["mats"])]
            x = rnd.uniform(-w / 2 + 2.5, w / 2 - 2.5)
            z = rnd.uniform(-d / 2 + 2.5, d / 2 - 2.5)
            yy = y0 + 0.5 + (1 - (abs(x - x0) / (w / 2)) ** 2) * content.get("hump", 3.5) + rnd.uniform(-0.5, 0.8)
            r_ = content.get("r", 2.2) * rnd.uniform(0.85, 1.15)
            if content.get("coins") and i % 3 == 0:
                sc.cyl("gold", r_ * 1.1, 1.0, at=(x, yy, z), rot=(rnd.uniform(-35, 35), 0, rnd.uniform(-35, 35)),
                       r=0.3, part="inhalt%d" % i)
            else:
                sc.sphere(mat, r_, at=(x, yy, z), part="inhalt%d" % i, shade=0.05)
    return sc


def trophy(sc, mat="gold", base="holz", gem="smaragd", at=(0, 0, 0), s=1.0):
    def S(v):
        return [(a * s, b * s) for a, b in v]
    x, y, z = at
    cup = S([(0, 1.5), (2.5, 1.5), (6.5, 4.0), (9.0, 8.5), (9.8, 15.5), (8.4, 15.5), (7.8, 9.5), (5.5, 5.8), (0, 4.8)])
    sc.revolve(mat, cup, at=at, part="becher", r=0.3 * s)
    sc.revolve(mat, S([(0, -5.5), (1.8, -5.5), (1.4, 1.8), (0, 1.8)]), at=at, part="stiel")
    sc.revolve(mat, S([(0, -8.0), (5.6, -8.0), (5.6, -6.8), (2.2, -5.2), (0, -5.2)]), at=at, part="fuss", r=0.3 * s)
    sc.box(base, (15 * s, 5.0 * s, 11 * s), at=(x, y - 10.8 * s, z), r=0.8 * s, part="sockel", shade=0.12)
    sc.box(mat, (8 * s, 2.4 * s, 1.0 * s), at=(x, y - 10.8 * s, z + 5.4 * s), r=0.4 * s, part="plakette")
    for sx in (-1, 1):
        sc.torus(mat, 3.6 * s, 1.05 * s, at=(x + sx * 10.6 * s, y + 10.5 * s, z), rot=(90, 0, 0), part="henkel")
    if gem:
        sc.sphere(gem, 3.0 * s, at=(x, y + 9.0 * s, z + 8.4 * s), part="stein", scale=(1, 1.15, 0.5))
    return sc


def hourglass(sc, frame="holz_hell", glass="glas", sand="gold", at=(0, 0, 0), s=1.0):
    x, y, z = at
    for sy in (-1, 1):
        sc.cyl(frame, 8.0 * s, 2.4 * s, at=(x, y + sy * 12.0 * s, z), r=0.6 * s, part="platte%d" % sy)
    for a in (45, 135, 225, 315):
        sc.cyl(frame, 0.9 * s, 22 * s, at=(x + 6.2 * s * math.cos(math.radians(a)), y,
                                           z + 6.2 * s * math.sin(math.radians(a))), part="stab")
    prof = [(0, -10.8), (5.2, -10.8), (5.0, -6), (1.2, -0.6), (1.2, 0.6), (5.0, 6), (5.2, 10.8), (0, 10.8)]
    sc.revolve(glass, [(a * s, b * s) for a, b in prof], at=at, part="glas", shade=0.15)
    sc.revolve(sand, [(0, -10.6 * s), (4.8 * s, -10.6 * s), (4.4 * s, -7.5 * s), (0, -5.0 * s)], at=at, part="sand1",
               shade=0.05)
    sc.revolve(sand, [(0, 1.5 * s), (2.6 * s, 4.0 * s), (4.2 * s, 6.5 * s), (0, 6.5 * s)], at=at, part="sand2",
               shade=0.05)
    return sc


def house(sc, wall="holz_hell", roof="rot", at=(0, 0, 0), w=20.0, h=13.0, d=16.0, door="holz", window="feuer"):
    x, y, z = at
    sc.box(wall, (w, h, d), at=(x, y - h / 2, z), r=0.6, part="wand",
           lines=planks(1, 3.2, 0.4, lo=-h / 2 + 0.5, hi=h / 2 - 0.5))
    sc.extrude(wall, [(-w / 2, 0.2), (w / 2, 0.2), (0, w * 0.45)], d - 1, at=(x, y, z), part="giebel", r=0.3)
    for sx in (-1, 1):
        sc.box(roof, (w * 0.78, 2.0, d + 3.5), at=(x + sx * w * 0.31, y + w * 0.24, z), rot=(0, 0, -sx * 40), r=0.6,
               part="dach", lines=planks(0, 3.0, 0.5))
    sc.box(door, (w * 0.25, h * 0.6, 1.2), at=(x - w * 0.22, y - h * 0.7, z + d / 2 + 0.2), r=0.4, part="tuer",
           shade=0.15)
    sc.box(window, (w * 0.28, h * 0.38, 1.0), at=(x + w * 0.22, y - h * 0.4, z + d / 2 + 0.2), r=0.3,
           part="fenster", shade=0.55, lines=lambda q: (np.abs(q[:, 0]) < 0.45) | (np.abs(q[:, 1]) < 0.45))
    return sc


def stall(sc, roof_a="rot", roof_b="weiss", counter="holz_hell", goods=("rot", "blatt", "gold"), at=(0, 0, 0)):
    """Marktstand: Theke, zwei Pfosten, gestreiftes Vordach, Waren auf der Theke."""
    x, y, z = at
    sc.box(counter, (24, 9, 10), at=(x, y - 9.5, z), r=0.6, part="theke",
           lines=planks(0, 4.0, 0.6, lo=-11, hi=11))
    for sx in (-1, 1):
        sc.box("holz", (1.8, 20, 1.8), at=(x + sx * 11, y, z + 3.5), r=0.4, part="pfosten")
    for i in range(6):
        sc.box(roof_a if i % 2 == 0 else roof_b, (26 / 6 + 0.02, 2.2, 13), at=(x - 13 + 26 / 12 + i * 26 / 6, y + 10.5,
                                                                              z + 1.5),
               rot=(16, 0, 0), r=0.3, part="dach%d" % i)
        sc.sphere(roof_a if i % 2 == 0 else roof_b, 2.15, at=(x - 13 + 26 / 12 + i * 26 / 6, y + 8.2, z + 7.8),
                  part="dach%d" % i, scale=(1, 0.8, 0.6))
    for i, m in enumerate(goods):
        sc.sphere(m, 2.4, at=(x - 7 + i * 7, y - 2.6, z + 1.0), part="ware%d" % i)
    return sc


def sword(sc, blade="eis", hilt="gold", grip="holz", at=(0, 0, 0), rot=(0, 0, 0), L=22.0):
    x = np.asarray(at, dtype=float)

    def P(v):
        return on(rot, v, x)
    sc.extrude(blade, [(-1.8, 0), (1.8, 0), (1.8, L * 0.62), (0, L * 0.72), (-1.8, L * 0.62)], 1.4, at=P((0, 0, 0)),
               rot=rot, r=0.3, part="klinge%d" % len(sc.prims),
               lines=lambda q: (np.abs(q[:, 0]) < 0.35) & (q[:, 1] > 1.5) & (q[:, 1] < L * 0.6))
    sc.box(hilt, (8.5, 1.8, 2.2), at=P((0, -0.6, 0)), rot=rot, r=0.5, part="parier%d" % len(sc.prims))
    sc.cyl(grip, 0.95, 5.0, at=P((0, -4.0, 0)), rot=rot, part="griff%d" % len(sc.prims))
    sc.sphere(hilt, 1.5, at=P((0, -7.0, 0)), part="knauf%d" % len(sc.prims))
    return sc


def pickaxe(sc, head="eis", handle="holz", at=(0, 0, 0), rot=(0, 0, 0), L=22.0):
    x = np.asarray(at, dtype=float)

    def P(v):
        return on(rot, v, x)
    sc.cyl(handle, 1.0, L, at=P((0, 0, 0)), rot=rot, part="stiel%d" % len(sc.prims), lines=planks(1, 4.0, 0.5))
    pts = [(-11, -2.5), (-6, 1.0), (0, 2.4), (6, 1.0), (11, -2.5), (9, -1.5), (3, 0.0), (0, 0.2), (-3, 0.0), (-9, -1.5)]
    sc.extrude(head, pts, 2.4, at=P((0, L / 2 - 1.0, 0)), rot=rot, r=0.4, part="kopf%d" % len(sc.prims))
    return sc


def axe(sc, head="stahl", handle="holz", at=(0, 0, 0), rot=(0, 0, 0), L=22.0):
    x = np.asarray(at, dtype=float)

    def P(v):
        return on(rot, v, x)
    sc.cyl(handle, 1.0, L, at=P((0, 0, 0)), rot=rot, part="stiel%d" % len(sc.prims))
    pts = [(0, 4.5), (5, 6.5), (8, 7.5), (8.5, 0), (8, -7.5), (5, -6.5), (0, -4.5)]
    sc.extrude(head, pts, 2.0, at=P((0.5, L / 2 - 4.5, 0)), rot=rot, r=0.4, part="kopf%d" % len(sc.prims))
    return sc


def bolt(sc, mat="gold", at=(0, 0, 0), rot=(0, 0, 0), s=1.0):
    pts = [(1.5, 9), (-4, 0.5), (0, 0.5), (-2, -9), (4.5, 1.0), (0.5, 1.0), (3.5, 9)]
    sc.extrude(mat, [(a * s, b * s) for a, b in pts], 2.2 * s, at=at, rot=rot, r=0.4 * s, part="blitz%d" % len(sc.prims),
               shade=0.12)
    return sc


def arrow_up(sc, mat="blatt", at=(0, 0, 0), rot=(0, 0, 0), s=1.0):
    pts = [(0, 9), (7, 1.5), (3, 1.5), (3, -8), (-3, -8), (-3, 1.5), (-7, 1.5)]
    sc.extrude(mat, [(a * s, b * s) for a, b in pts], 3.0 * s, at=at, rot=rot, r=0.6 * s,
               part="pfeil%d" % len(sc.prims))
    return sc


def clover(sc, at=(0, 0, 0), rot=(0, 0, 0), s=1.0, mat="blatt"):
    for k in range(4):
        a = math.radians(45 + 90 * k)
        sc.extrude(mat, heart_pts(0.2 * s), 1.8 * s, at=on(rot, (3.4 * s * math.cos(a), 3.4 * s * math.sin(a), 0), at),
                   rot=(rot[0], rot[1], rot[2] + 90 * k - 45), r=0.6 * s, part="blatt%d" % k,
                   lines=lambda q: np.abs(q[:, 0]) < 0.35 * s)
    sc.extrude(mat, [(-0.7 * s, 0), (0.7 * s, 0), (2.6 * s, -8.5 * s), (1.4 * s, -8.8 * s)], 1.2 * s,
               at=on(rot, (0, 0, -0.2 * s), at), rot=rot, r=0.3 * s, part="stiel", shade=-0.15)
    return sc


def stopwatch(sc, at=(0, 0, 0), rot=(0, 0, 0), s=1.0, case="stahl", face="pergament", hand="rot"):
    sc.cyl(case, 11 * s, 5 * s, at=at, rot=(rot[0] + 90, rot[1], rot[2]), r=1.6 * s, part="gehaeuse")
    sc.cyl(face, 8.6 * s, 1.0 * s, at=on(rot, (0, 0, 2.3 * s), at), rot=(rot[0] + 90, rot[1], rot[2]), part="blatt",
           shade=0.12, lines=lambda q: (np.hypot(q[:, 0], q[:, 2]) > 6.6 * s) &
           ((np.degrees(np.arctan2(q[:, 2], q[:, 0])) % 30) < 6))
    sc.box(case, (3.2 * s, 3 * s, 3.2 * s), at=on(rot, (0, 12.2 * s, 0), at), rot=rot, r=0.6 * s, part="krone")
    sc.box(case, (2.4 * s, 2.4 * s, 2.4 * s), at=on(rot, (8.2 * s, 8.6 * s, 0), at), rot=(rot[0], rot[1], rot[2] - 45),
           r=0.5 * s, part="knopf")
    sc.extrude(hand, [(0, -0.8), (5.5, 0.0), (0, 0.8)], 0.8 * s, at=on(rot, (0, 0, 3.0 * s), at),
               rot=(rot[0], rot[1], rot[2] + 50), part="zeiger")
    sc.extrude("netherit", [(0, -0.6), (0.6, 0), (0, 4.6), (-0.6, 0)], 0.8 * s, at=on(rot, (0, 0, 3.0 * s), at),
               rot=rot, part="zeiger2")
    return sc


# ================================================================================================= Hub-Motive
def m_angeln():
    # vom Besitzer gewählt: die erste Fassung (lange Rute, Fisch am Haken)
    sc = Scene()
    sc.cyl("holz", 0.9, 30, at=(-2, 1, 0), rot=(0, 0, -42), part="rute", lines=planks(1, 5.0, 0.6))
    sc.torus("stahl", 1.6, 0.6, at=(-10.5, -7.5, 1.2), rot=(90, 0, 0), part="rolle")
    sc.cyl("weiss", 0.25, 13, at=(9.7, 4.5, 0), part="schnur", shade=0.2)
    body = [(-6, 0), (-3, 3.0), (2, 3.4), (6, 1.2), (6, -1.2), (2, -3.4), (-3, -3.0)]
    sc.extrude("saphir", body, 4.2, at=(9.5, -5.5, 0), rot=(0, 25, 75), r=1.8, part="fisch")
    sc.extrude("saphir", [(0, 0), (4, 3.4), (4, -3.4)], 1.4, at=on((0, 25, 75), (5.6, 0, 0), (9.5, -5.5, 0)),
               rot=(0, 25, 75), r=0.4, part="flosse", shade=-0.08)
    sc.sphere("weiss", 0.9, at=on((0, 25, 75), (-3.2, 1.0, 2.0), (9.5, -5.5, 0)), part="auge")
    return sc, dict(yaw=10, pitch=8)


def m_bank():
    sc = Scene()
    sc.box("weiss", (26, 2.4, 14), at=(0, -11, 0), r=0.5, part="stufe1")
    sc.box("weiss", (23, 2.0, 12), at=(0, -9, 0), r=0.5, part="stufe2")
    for i in range(4):
        sc.cyl("weiss", 1.6, 13, at=(-8.4 + i * 5.6, -1.6, 3.2), r=0.3, part="saeule%d" % i,
               lines=lambda q: (np.abs(np.degrees(np.arctan2(q[:, 2], q[:, 0])) % 60) < 9))
    sc.box("stein", (21, 13, 6), at=(0, -1.6, -2.8), r=0.4, part="wand", shade=-0.1)
    sc.box("weiss", (25, 2.4, 13), at=(0, 6.0, 0), r=0.5, part="gebaelk")
    sc.extrude("weiss", [(-13, 0), (13, 0), (0, 7.5)], 12, at=(0, 7.2, 0), r=0.5, part="giebel")
    coin(sc, R_=2.8, h=1.2, at=(0, 10.2, 6.4), emblem=None, part="giebelmuenze")
    return sc, dict(yaw=24, pitch=14)


def m_boerse():
    sc = Scene()
    sc.box("holz", (28, 20, 2.6), at=(0, 2, 0), r=0.8, part="rahmen")
    sc.box("netherit", (24.5, 16.5, 1.0), at=(0, 2, 1.1), r=0.2, part="tafel", shade=-0.05,
           lines=lambda q: (np.abs(q[:, 1] % 4.0) < 0.35) & (q[:, 2] > 0.2))
    up = [(-10, -4), (-6, -1), (-3, -3), (1, 2), (4, 0), (9, 6)]
    for (a, b), (c, d) in zip(up, up[1:]):
        L = math.hypot(c - a, d - b)
        sc.box("blatt" if d >= b else "rot", (L + 1.0, 1.4, 1.0), at=((a + c) / 2, 2 + (b + d) / 2, 1.8),
               rot=(0, 0, math.degrees(math.atan2(d - b, c - a))), r=0.3, part="kurve%d" % a, shade=0.25)
    sc.extrude("blatt", [(0, 2.4), (2.4, -1.4), (-2.4, -1.4)], 1.0, at=(9.8, 8.6, 1.8), rot=(0, 0, -30), part="spitze",
               shade=0.25)
    for sx in (-1, 1):
        sc.cyl("holz", 1.0, 9, at=(sx * 8, -11, -1), rot=(0, 0, sx * 12), part="bein")
    return sc, dict(yaw=18, pitch=8)


def m_c_bloecke():
    sc = Scene()
    sc.box("stein", (11, 11, 11), at=(-6.5, -4, -2), r=0.5, part="stein",
           lines=lambda q: ((np.floor(q[:, 0] / 3.6) + np.floor(q[:, 1] / 3.6) + np.floor(q[:, 2] / 3.6)) % 3 == 0) &
           (np.abs(q).max(axis=1) > 5.0) & ((q[:, 0] * 7.1 + q[:, 1] * 3.3 + q[:, 2] * 5.7) % 4.1 < 0.8))
    grass_block(sc, 11, at=(6.0, -4.5, 1.0), part="gras")
    sc.box("rot", (10, 10, 10), at=(-0.5, 6.0, -1.0), r=0.5, part="rot", shade=0.05,
           lines=lambda q: (np.abs(q[:, 0]) < 0.4) | (np.abs(q[:, 1]) < 0.4) | (np.abs(q[:, 2]) < 0.4))
    return sc, dict(yaw=32, pitch=22)


def m_c_daily():
    sc = Scene()
    sc.box("weiss", (22, 22, 2.4), at=(0, -1, 0), r=0.8, part="blatt",
           lines=lambda q: (((q[:, 0] + 11) % 5.0 < 0.5) | ((q[:, 1] + 11) % 5.0 < 0.5)) & (q[:, 1] < 4.5) &
           (q[:, 2] > 0.3))
    sc.box("rot", (22.4, 6.5, 3.0), at=(0, 8.0, 0), r=0.8, part="kopf")
    for sx in (-1, 1):
        sc.cyl("stahl", 1.1, 5.5, at=(sx * 6, 11.5, 0.8), part="ring%d" % sx)
    sc.extrude("blatt", [(-6, 0), (-3, -3.5), (6, 5.5), (3.5, 7), (-3, 0.5), (-4.5, 2)], 2.0, at=(1.5, -5, 2.4),
               r=0.5, part="haken", shade=0.15)
    return sc, dict(yaw=16, pitch=8)


def m_c_deko():
    sc = Scene()
    sc.revolve("leder", [(0, -12), (5.6, -12), (7.2, -3), (8.2, -3), (8.2, -0.5), (0, -0.5)], part="topf", r=0.4,
               lines=lambda q: np.abs(q[:, 1] + 3.4) < 0.45)
    sc.revolve("holz", [(0, -1), (7.0, -1), (7.0, -0.2), (0, -0.2)], part="erde", shade=-0.1)
    sc.cyl("blatt", 0.8, 10, at=(0, 4, 0), part="stiel")
    sc.extrude("blatt", heart_pts(0.17), 1.2, at=(-3.2, 2.5, 0.5), rot=(0, 20, 120), r=0.5, part="blatt1")
    sc.extrude("blatt", heart_pts(0.17), 1.2, at=(3.2, 4.0, 0.5), rot=(0, -20, -120), r=0.5, part="blatt2")
    for k in range(5):
        a = math.radians(90 + k * 72)
        sc.sphere("rosa", 2.6, at=(2.9 * math.cos(a), 10.5 + 2.9 * math.sin(a), 0.8), part="bluete", scale=(1, 1, 0.55))
    sc.sphere("gold", 1.7, at=(0, 10.5, 1.8), part="mitte")
    return sc, dict(yaw=14, pitch=12)


def m_c_essen():
    sc = Scene()
    sc.revolve("rot", [(0, -9.5), (4, -10), (8.5, -6), (9.6, 0), (8.0, 6.5), (3.0, 8.0), (0, 5.8)], part="apfel", r=0.6)
    sc.cyl("holz", 0.8, 5, at=(0.4, 8.5, 0), rot=(0, 0, -12), part="stiel")
    sc.extrude("blatt", [(0, 0), (3, 2.2), (7, 1.4), (4, -1.2)], 1.0, at=(1.2, 9.6, 0.4), rot=(0, 0, 18), r=0.4,
               part="blatt", shade=0.08)
    return sc, dict(yaw=12, pitch=14)


def m_c_redstone():
    """Redstone-Erz: Steinblock mit Rissen, darin eingelassene rote Erz-Nester (Klumpen aus kleinen Würfeln)."""
    sc = Scene()
    sc.box("stein", (16, 16, 16), at=(0, 0, 0), r=0.6, part="erz",
           lines=lambda q: (np.abs(q[:, 0] - 0.6 * q[:, 1] - 2) < 0.4) & (q[:, 1] > 2) |
           (np.abs(q[:, 2] + 0.5 * q[:, 0] + 3) < 0.4) & (q[:, 0] < -2) |
           (np.abs(q[:, 1] + 0.7 * q[:, 2] - 1) < 0.4) & (q[:, 2] > 3))
    nester = {  # Fläche: (Achse, Vorzeichen) -> Liste von Nestern (u, v)
        (2, 1): [(-4.0, 3.5), (3.5, -3.0), (4.5, 4.5)],
        (0, 1): [(2.5, 4.0), (-3.5, -3.5)],
        (1, 1): [(-3.0, 3.0), (3.5, -2.5)],
    }
    rnd = np.random.RandomState(7)
    k = 0
    for (ax, sg), lst in nester.items():
        for u, v in lst:
            for du, dv in [(0, 0), (1.6, 0), (0, -1.6), (-1.2, 1.4)][: rnd.randint(2, 5)]:
                p = [0.0, 0.0, 0.0]
                o = [i for i in range(3) if i != ax]
                p[ax] = sg * 7.9
                p[o[0]], p[o[1]] = u + du, v + dv
                sc.box("rot", (1.9, 1.9, 1.9), at=tuple(p), r=0.3, part="nest%d" % k, shade=0.15 - 0.15 * (du != 0))
                k += 1
    return sc, dict(yaw=32, pitch=24)


def m_c_suche():
    sc = Scene()
    sc.torus("gold", 7.0, 1.7, at=(-3, 3, 0), rot=(90, 0, 0), part="ring")
    sc.cyl("glas", 6.6, 0.8, at=(-3, 3, 0), rot=(90, 0, 0), part="linse", shade=0.25)
    sc.cyl("holz", 1.8, 11, at=(6.5, -6.5, 0), rot=(0, 0, 45), r=0.8, part="griff")
    return sc, dict(yaw=12, pitch=10)


def m_duelle():
    sc = Scene()
    sword(sc, at=(-1, 1, 0), rot=(0, 0, -42), L=26)
    sword(sc, at=(1, 1, 2.0), rot=(0, 0, 42), L=26)
    return sc, dict(yaw=8, pitch=6)


def m_duo_rtp():
    sc = Scene()
    sc.box("rot", (16, 16, 16), at=(-2, -2, 0), r=2.6, part="wuerfel")
    for p in [(0, 0, 8.1), (-4, 4, 8.1), (4, -4, 8.1), (8.1, 4, 0), (8.1, -4, 0), (-4, 8.1, -4), (4, 8.1, 4),
              (0, 8.1, 0)]:
        sc.sphere("weiss", 1.5, at=(p[0] - 2, p[1] - 2, p[2]), part="auge%d" % len(sc.prims), shade=0.1)
    bolt(sc, at=(8.5, 8.5, 6), rot=(0, 0, -15), s=0.8)
    return sc, dict(yaw=30, pitch=26)


def cage_gem(sc, gem="eis", frame="gold"):
    sc.poly3d(gem, [(0, 1, 0)] + [(math.cos(a) * 0.6, 0.5, math.sin(a) * 0.6) for a in np.linspace(0, 2 * math.pi, 8,
                                                                                                    endpoint=False)]
              + [(math.cos(a) * 0.7, -0.8, math.sin(a) * 0.7) for a in np.linspace(0.4, 2 * math.pi + 0.4, 8,
                                                                                     endpoint=False)],
              [4.4] + [6.2] * 8 + [6.0] * 8, at=(0, 0, 0), part="kristall", shade=0.1)
    for sx in (-1, 1):
        for sy in (-1, 1):
            for sz in (-1, 1):
                sc.sphere(frame, 1.9, at=(sx * 8, sy * 8, sz * 8), part="ecke", shade=0.08)
    for ax in range(3):
        for a in (-1, 1):
            for b in (-1, 1):
                p = [0, 0, 0]
                p[(ax + 1) % 3] = a * 8
                p[(ax + 2) % 3] = b * 8
                rot = [(0, 0, 90), (0, 0, 0), (90, 0, 0)][ax]
                sc.cyl(frame, 1.05, 16, at=tuple(p), rot=rot, part="stab", shade=-0.12)
    return sc


def m_generator():
    sc = Scene()
    cage_gem(sc)
    return sc, dict(yaw=30, pitch=24)


def m_groesse():
    sc = Scene()
    grass_block(sc, 12, at=(0, -1, 0))
    for d in range(4):
        a = d * 90
        sc.extrude("gold", [(0, 4.2), (4, 0), (-4, 0)], 2.4, at=on((0, 0, a), (0, 9.5, 0), (0, -1, 6.5)), rot=(0, 0, a),
                   r=0.5, part="pfeil%d" % d, shade=0.12)
    return sc, dict(yaw=22, pitch=20)


def m_grundstuecke():
    sc = Scene()
    sc.box("holz", (22, 7, 18), at=(0, -6, 0), r=0.6, part="erde",
           lines=lambda q: (np.abs((q[:, 0] * 0.7 + q[:, 2] * 0.3) % 5.5 - 2.7) < 0.35) & (q[:, 1] < 2))
    sc.box("blatt", (22.4, 2.6, 18.4), at=(0, -2.0, 0), r=0.6, part="wiese")
    for x in (-10.2, 10.2):
        for z in (-8.2, 8.2):
            sc.box("holz_hell", (1.8, 5, 1.8), at=(x, 1.2, z), r=0.3, part="pfahl")
    for z in (-8.2, 8.2):
        sc.box("holz_hell", (20.4, 0.9, 0.7), at=(0, 2.3, z), r=0.2, part="latte_x")
    for x in (-10.2, 10.2):
        sc.box("holz_hell", (0.7, 0.9, 16.4), at=(x, 2.3, 0), r=0.2, part="latte_z")
    sc.cyl("stahl", 0.7, 11, at=(2, 4.0, 0), part="mast")
    sc.extrude("rot", [(0, 0), (8, -2.4), (0, -4.8)], 1.0, at=(2.6, 9.4, 0), rot=(0, -30, 0), r=0.3, part="fahne")
    return sc, dict(yaw=32, pitch=30)


def m_haustiere():
    sc = Scene()
    sc.extrude("haut", [(0, -6), (6, -3), (6.5, 1), (3, 3.5), (-3, 3.5), (-6.5, 1), (-6, -3)], 4, at=(0, -4, 0), r=2.0,
               part="ballen")
    for k, (x, y) in enumerate([(-8, 3.5), (-3, 8), (3, 8), (8, 3.5)]):
        sc.sphere("haut", 3.0, at=(x, y, 0), part="zeh%d" % k, scale=(1, 1.2, 0.7))
    sc.extrude("rosa", [(0, -3.2), (3.6, -1.5), (3.6, 0.8), (1.6, 2), (-1.6, 2), (-3.6, 0.8), (-3.6, -1.5)], 1.0,
               at=(0, -4.5, 2.2), r=0.5, part="kissen")
    return sc, dict(yaw=10, pitch=10)


def m_heiraten():
    sc = Scene()
    sc.torus("gold", 6.5, 1.8, at=(-4, -1, 0), rot=(70, 20, 0), part="ring1")
    sc.torus("stahl", 6.5, 1.8, at=(4.5, -1, 1), rot=(70, -25, 0), part="ring2")
    sc.poly3d("rosa", [(0, 1, 0), (1, 0.3, 0), (-1, 0.3, 0), (0, 0.3, 1), (0, 0.3, -1), (0.7, -1, 0), (-0.7, -1, 0),
                       (0, -1, 0.7), (0, -1, -0.7)], [1.2, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0, 2.0],
              at=(-4, 8.6, 0), part="stein")
    return sc, dict(yaw=10, pitch=14)


def island(sc, top="blatt", rock="stein", at=(0, 0, 0), tree=True, snow=False):
    x, y, z = at
    sc.revolve(rock, [(0, -14), (2, -12), (6.5, -6), (11, -0.5), (11.5, 0.5), (0, 0.5)], at=(x, y, z), part="fels",
               lines=lambda q: (np.abs((q[:, 1] + 20) % 4.2) < 0.5) & (q[:, 1] < -1))
    sc.revolve("holz", [(0, 0), (11.2, 0), (11.4, 1.6), (0, 1.6)], at=(x, y, z), part="erde", shade=0.05)
    sc.revolve("weiss" if snow else top, [(0, 1.4), (11.6, 1.4), (11.2, 3.0), (0, 3.0)], at=(x, y, z), part="wiese")
    if tree:
        sc.cyl("holz", 1.1, 8, at=(x + 2, y + 6.5, z - 1), part="stamm")
        sc.sphere("blatt", 4.6, at=(x + 2, y + 12.0, z - 1), part="krone")
    return sc


def m_insel():
    sc = Scene()
    island(sc)
    return sc, dict(yaw=24, pitch=20)


def m_is_besuch():
    sc = Scene()
    sc.cyl("holz", 1.2, 26, at=(0, 0, 0), part="pfahl", lines=planks(1, 5.0, 0.5))
    sc.extrude("holz_hell", [(-8, -2.6), (5, -2.6), (8.5, 0), (5, 2.6), (-8, 2.6)], 1.8, at=(1, 7.5, 1.4), r=0.4,
               part="schild1", lines=lambda q: np.abs(q[:, 1]) < 0.4)
    sc.extrude("holz_hell", [(8, -2.6), (-5, -2.6), (-8.5, 0), (-5, 2.6), (8, 2.6)], 1.8, at=(-1, 0.5, 1.4), r=0.4,
               part="schild2", lines=lambda q: np.abs(q[:, 1]) < 0.4)
    sc.box("blatt", (10, 2.0, 8), at=(0, -12.5, 0), r=0.8, part="gras")
    return sc, dict(yaw=18, pitch=12)


def m_is_biom():
    sc = Scene()
    sc.revolve("stein", [(0, -12), (2, -10), (6, -5), (10, -0.5), (10.5, 0.5), (0, 0.5)], part="fels",
               lines=lambda q: (np.abs((q[:, 1] + 20) % 4.2) < 0.5) & (q[:, 1] < -1))
    sc.revolve("weiss", [(0, 0.4), (10.6, 0.4), (10.2, 2.4), (0, 2.4)], part="schnee")
    sc.box("gold", (10.5, 2.0, 21), at=(5.4, 1.5, 0), r=0.4, part="sand")
    sc.revolve("smaragd", [(0, 0), (4.4, 0), (0, 11)], at=(-4, 2.4, -1), part="tanne", r=0.3,
               lines=lambda q: np.abs((q[:, 1]) % 3.6) < 0.45)
    sc.cyl("blatt", 1.3, 9, at=(5.5, 7, -1), r=0.5, part="kaktus")
    sc.cyl("blatt", 0.9, 4, at=(7.5, 8.5, -1), r=0.4, part="kaktusarm")
    return sc, dict(yaw=22, pitch=18)


def m_is_limits():
    sc = Scene()
    sc.torus("rot", 9.5, 2.6, rot=(90, 0, 0), part="ring")
    sc.cyl("weiss", 7.4, 2.0, rot=(90, 0, 0), part="feld", shade=0.05)
    sc.box("rot", (13, 3.0, 2.6), at=(0, 0, 0.6), r=0.6, part="balken")
    return sc, dict(yaw=12, pitch=10)


def m_is_pokal():
    sc = Scene()
    trophy(sc, gem="rot")
    return sc, dict(yaw=18, pitch=14)


def m_is_spawn():
    sc = Scene()
    sc.box("blatt", (8, 8, 8), at=(0, 11, 0), r=0.6, part="kopf", shade=-0.05)
    sc.bitmap("netherit", ["#..#", "....", ".##."], at=(0, 10.5, 4.3), cell=1.9, depth=0.8, part="gesicht")
    sc.box("tuerkis", (8, 11, 4.5), at=(0, 1.0, 0), r=0.4, part="koerper")
    for sx in (-1, 1):
        sc.box("blatt", (3.4, 3.4, 10), at=(sx * 5.8, 4.5, 3.2), r=0.4, part="arm%d" % sx, shade=-0.05)
        sc.box("amethyst", (3.8, 11, 4.2), at=(sx * 2.0, -10, 0), r=0.4, part="bein%d" % sx)
    return sc, dict(yaw=28, pitch=12)


def m_is_wachstum():
    sc = Scene()
    sc.cyl("blatt", 0.9, 14, at=(-3, -4, 0), part="stiel")
    sc.extrude("blatt", [(0, 0), (4, 3.5), (9, 3.0), (5, -0.6)], 1.2, at=(-3, 1, 0), rot=(0, 10, 25), r=0.5,
               part="blatt1")
    sc.extrude("blatt", [(0, 0), (-4, 3.5), (-9, 3.0), (-5, -0.6)], 1.2, at=(-3, -2.5, 0), rot=(0, -10, -20), r=0.5,
               part="blatt2")
    sc.box("holz", (14, 3, 8), at=(-3, -11.5, 0), r=1.0, part="erde")
    arrow_up(sc, mat="gold", at=(8, 2, 1), s=0.75)
    return sc, dict(yaw=14, pitch=12)


def m_jobs():
    sc = Scene()
    axe(sc, at=(2, 0, 0), rot=(0, 0, 40), L=26)
    pickaxe(sc, at=(-2, 0, 1.6), rot=(0, 0, -40), L=26)
    return sc, dict(yaw=8, pitch=6)


def m_kosmetik():
    sc = Scene()
    sc.cyl("netherit", 12, 1.8, at=(0, -7, 0), r=0.8, part="krempe")
    sc.revolve("amethyst", [(0, -6.5), (7.5, -6.5), (7.0, 8), (0, 8)], part="hut", r=0.8, shade=-0.05)
    sc.revolve("rosa", [(0, -5.8), (7.8, -5.8), (7.7, -2.6), (0, -2.6)], part="band")
    sc.sphere("gold", 1.4, at=(5.0, -4.2, 6.2), part="schnalle")
    return sc, dict(yaw=18, pitch=18)


def m_markt():
    sc = Scene()
    stall(sc, roof_a="rot", roof_b="weiss", goods=("rot", "blatt", "orange"))
    return sc, dict(yaw=24, pitch=14)


def m_menu():
    sc = Scene()
    sc.cyl("gold", 12, 3.4, rot=(90, 0, 0), r=1.2, part="gehaeuse")
    sc.cyl("pergament", 9.4, 1.0, at=(0, 0, 1.6), rot=(90, 0, 0), part="blatt", shade=0.1,
           lines=lambda q: (np.hypot(q[:, 0], q[:, 2]) > 7.4) & ((np.degrees(np.arctan2(q[:, 2], q[:, 0])) % 45) < 8))
    sc.extrude("rot", [(0, 7.5), (1.8, 0), (-1.8, 0)], 0.9, at=(0, 0, 2.4), rot=(0, 0, -35), r=0.2, part="nadel_n",
               shade=0.1)
    sc.extrude("weiss", [(0, -7.5), (1.8, 0), (-1.8, 0)], 0.9, at=(0, 0, 2.4), rot=(0, 0, -35), r=0.2, part="nadel_s")
    sc.sphere("gold", 1.3, at=(0, 0, 3.0), part="achse")
    sc.torus("gold", 2.0, 0.8, at=(0, 13.4, 0), rot=(90, 0, 0), part="oese")
    return sc, dict(yaw=12, pitch=8)


def mc_head(sc, at, skin="haut", hair="holz", shirt="saphir", eyes="saphir", s=1.0, part="kopf"):
    x, y, z = at
    sc.box(skin, (8 * s, 8 * s, 8 * s), at=at, r=0.5 * s, part=part)
    sc.box(hair, (8.4 * s, 2.6 * s, 8.4 * s), at=(x, y + 3.0 * s, z), r=0.4 * s, part=part + "_haar")
    sc.bitmap(eyes, ["#..#"], at=(x, y + 0.2 * s, z + 4.1 * s), cell=1.6 * s, depth=0.6 * s, part=part + "_augen")
    sc.box(shirt, (10 * s, 6 * s, 5 * s), at=(x, y - 7 * s, z), r=0.8 * s, part=part + "_shirt")


def m_mitglieder():
    sc = Scene()
    mc_head(sc, (-5, 0, -3), hair="holz", shirt="saphir", part="a")
    mc_head(sc, (5, 2, 2), hair="orange", shirt="blatt", eyes="smaragd", part="b")
    return sc, dict(yaw=20, pitch=10)


def m_ob_beute():
    sc = Scene()
    chest(sc, open_=105, content=dict(mats=["rot", "smaragd", "gold", "saphir"], n=16, r=2.2, hump=3.5, coins=True))
    return sc, dict(yaw=26, pitch=26)


def m_ob_cooldown():
    sc = Scene()
    stopwatch(sc)
    return sc, dict(yaw=14, pitch=8)


def m_ob_geld():
    sc = Scene()
    coin(sc, R_=10, h=3.0, at=(-2, 2, 0), rot=(90, 0, 0))
    sc.box("blatt", (10, 3.4, 3.0), at=(8, -7, 4), r=0.8, part="plus")
    sc.box("blatt", (3.4, 10, 3.0), at=(8, -7, 4), r=0.8, part="plus")
    return sc, dict(yaw=14, pitch=10)


def m_ob_glueck():
    sc = Scene()
    sc.cyl("gold", 12, 3.0, rot=(90, 0, 0), r=1.0, part="muenze",
           lines=lambda q: (np.abs(np.hypot(q[:, 0], q[:, 2]) - 10.2) < 0.45) & (q[:, 1] > 1.0))
    clover(sc, at=(0, 0, 2.4), s=1.15)
    return sc, dict(yaw=12, pitch=8)


def m_ob_tempo():
    sc = Scene()
    pickaxe(sc, at=(-2, 0, 0), rot=(0, 0, 40), L=26)
    bolt(sc, at=(8, -5, 4), rot=(0, 0, -10), s=0.9)
    return sc, dict(yaw=8, pitch=6)


def m_ob_xp():
    sc = Scene()
    sc.sphere("blatt", 9.5, at=(-2, 1, 0), part="kugel", shade=0.05)
    sc.sphere("gold", 3.2, at=(-4.2, 3.4, 7.2), part="kern", shade=0.3)
    sc.sphere("blatt", 3.2, at=(9.5, -7.5, 2), part="klein1", shade=0.05)
    sc.sphere("blatt", 2.2, at=(10.2, 9, -1), part="klein2", shade=0.05)
    return sc, dict(yaw=10, pitch=10)


def m_oneblock():
    sc = Scene()
    grass_block(sc, 18)
    return sc, dict(yaw=32, pitch=26)


def m_shop():
    sc = Scene()
    stall(sc, roof_a="rot", roof_b="weiss", goods=("smaragd", "gold", "saphir"))
    return sc, dict(yaw=-22, pitch=14)


def m_spielzeit():
    sc = Scene()
    hourglass(sc)
    return sc, dict(yaw=20, pitch=14)


def m_st_end():
    sc = Scene()
    sc.box("weiss", (20, 7, 20), at=(0, -4, 0), r=0.6, part="rahmen", shade=-0.05,
           lines=lambda q: (np.abs(q[:, 1]) < 0.4))
    sc.box("smaragd", (12.5, 1.0, 12.5), at=(0, -0.3, 0), r=0.2, part="loch", shade=-0.35)
    for x, z in [(-7, 7), (0, 7), (7, 7), (7, 0)]:
        sc.sphere("smaragd", 1.7, at=(x, 0.6, z + 0.6 * np.sign(z)), part="auge%d%d" % (x, z), shade=0.2)
    sc.extrude("weiss", star_pts(4, 1.6, 4), 1.2, at=(0, 7.5, 0), rot=(0, 30, 0), r=0.3, part="stern", shade=0.2)
    return sc, dict(yaw=30, pitch=30)


def m_st_nether():
    sc = Scene()
    for k, (size, at) in enumerate([((18, 4.4, 4.5), (0, 11.8, 0)), ((18, 4.4, 4.5), (0, -11.8, 0)),
                                    ((4.4, 19.2, 4.5), (-6.8, 0, 0)), ((4.4, 19.2, 4.5), (6.8, 0, 0))]):
        sc.box("netherit", size, at=at, r=0.6, part="rahmen%d" % k,
               lines=lambda q: (np.abs(q[:, 0] % 4.4 - 2.2) > 1.85) | (np.abs(q[:, 1] % 4.4 - 2.2) > 1.85))
    sc.box("amethyst", (9.6, 19.6, 1.2), at=(0, 0, 0), r=0.2, part="portal", shade=0.2,
           lines=lambda q: ((q[:, 0] * 1.3 + q[:, 1]) % 5.0 < 0.8) & (q[:, 2] > 0.2))
    return sc, dict(yaw=24, pitch=8)


def m_tagespot():
    sc = Scene()
    sc.revolve("eisen", [(0, -9), (6, -9), (9.6, -4), (10, 2), (9.4, 4.5), (8.0, 4.5), (8.3, 1.0), (0, 1.0)],
               part="kessel", r=0.6)
    sc.torus("eisen", 9.2, 1.0, at=(0, 4.6, 0), part="rand")
    rnd = np.random.RandomState(2)
    for i in range(11):
        a, r = rnd.uniform(0, 2 * math.pi), rnd.uniform(0, 6)
        sc.cyl("gold", 2.6, 1.0, at=(r * math.cos(a), 4.0 + (6 - r) * 0.5 + rnd.uniform(0, 1), r * math.sin(a)),
               rot=(rnd.uniform(-30, 30), 0, rnd.uniform(-30, 30)), r=0.3, part="muenze%d" % i)
    for sx in (-1, 1):
        sc.cyl("eisen", 1.3, 3, at=(sx * 5, -10, 3), part="fuss%d" % sx)
    return sc, dict(yaw=20, pitch=28)


def m_titel():
    sc = Scene()
    sc.box("rot", (28, 9, 2.2), r=0.8, part="band", lines=lambda q: (np.abs(np.abs(q[:, 1]) - 3.0) < 0.4) &
           (q[:, 2] > 0.4))
    for sx in (-1, 1):
        sc.extrude("rot", [(0, 4), (6, 4), (3.5, 0), (6, -4), (0, -4)] if sx > 0 else
                   [(0, 4), (-6, 4), (-3.5, 0), (-6, -4), (0, -4)], 2.0, at=(sx * 15.5, -1.6, -1.6), r=0.5,
                   part="ende%d" % sx, shade=-0.15)
    sc.extrude("gold", star_pts(4.2, 1.8), 1.2, at=(0, 0, 1.4), r=0.3, part="stern", shade=0.1)
    return sc, dict(yaw=0, pitch=4)


def m_trade():
    sc, opt = m_boerse()
    return sc, dict(yaw=-18, pitch=8)


def m_turnier():
    sc = Scene()
    sc.revolve("holz", [(0, -14), (2.0, -14), (1.9, 0), (0, 0)], part="stiel", r=0.4,
               lines=lambda q: np.abs(q[:, 1] + 7) < 0.45)
    sc.revolve("gold", [(0, -1), (2.8, -1), (4.8, 2.4), (5.4, 5), (0, 5)], part="fackel", r=0.4)
    sc.torus("gold", 2.4, 0.8, at=(0, -7, 0), part="ring")
    for k, (x, y, r_, sh) in enumerate([(0, 9.0, 5.0, -0.45), (-2.0, 13.5, 2.8, -0.4), (2.2, 15.5, 1.8, -0.4)]):
        sc.sphere("feuer", r_, at=(x, y, 0), part="flamme%d" % k, scale=(1, 1.35, 1), shade=sh)
    sc.sphere("feuer", 2.6, at=(0, 8.2, 3.0), part="kern", shade=0.35, scale=(1, 1.3, 1))
    return sc, dict(yaw=12, pitch=10)


def m_versicherung():
    sc = Scene()
    shield = [(-10, 11), (10, 11), (10, 0), (6, -8), (0, -13), (-6, -8), (-10, 0)]
    sc.extrude("stahl", shield, 4.0, r=1.4, part="rand")
    sc.extrude("saphir", [(x * 0.8, y * 0.8 + 0.4) for x, y in shield], 4.6, r=1.2, part="feld")
    sc.extrude("weiss", [(-6, 0), (-3, -3.5), (6, 5.5), (3.5, 7), (-3, 0.5), (-4.5, 2)], 1.6, at=(0, -1.2, 2.4),
               r=0.4, part="haken", shade=0.15)
    return sc, dict(yaw=14, pitch=8)


def m_wirtschaft():
    sc = Scene()
    for k, (x, z, n) in enumerate([(-5, -2, 5), (5, -1, 3), (0, 5, 2)]):
        for i in range(n):
            sc.cyl("gold", 5.4, 2.0, at=(x + (i % 2) * 0.5, -10 + i * 2.1, z), r=0.6, part="stapel%d_%d" % (k, i),
                   lines=lambda q: np.abs(np.hypot(q[:, 0], q[:, 2]) - 4.2) < 0.4)
    coin(sc, R_=6.5, h=2.0, at=(4, 6, 3), rot=(80, 0, -20))
    return sc, dict(yaw=24, pitch=24)


HUB_A = {"angeln": m_angeln, "bank": m_bank, "boerse": m_boerse, "c_bloecke": m_c_bloecke, "c_daily": m_c_daily,
         "c_deko": m_c_deko, "c_essen": m_c_essen, "c_redstone": m_c_redstone, "c_suche": m_c_suche,
         "duelle": m_duelle, "duo_rtp": m_duo_rtp, "generator": m_generator, "groesse": m_groesse,
         "grundstuecke": m_grundstuecke, "haustiere": m_haustiere, "heiraten": m_heiraten, "insel": m_insel,
         "is_besuch": m_is_besuch, "is_biom": m_is_biom, "is_limits": m_is_limits, "is_pokal": m_is_pokal,
         "is_spawn": m_is_spawn, "is_wachstum": m_is_wachstum,
         "jobs": m_jobs, "kosmetik": m_kosmetik, "markt": m_markt, "menu": m_menu, "mitglieder": m_mitglieder,
         "ob_beute": m_ob_beute, "ob_cooldown": m_ob_cooldown, "ob_geld": m_ob_geld, "ob_glueck": m_ob_glueck,
         "ob_tempo": m_ob_tempo, "ob_xp": m_ob_xp, "oneblock": m_oneblock, "shop": m_shop, "spielzeit": m_spielzeit,
         "st_end": m_st_end, "st_nether": m_st_nether, "tagespot": m_tagespot, "titel": m_titel, "trade": m_trade,
         "turnier": m_turnier, "versicherung": m_versicherung, "wirtschaft": m_wirtschaft}

# ================================================================================================= Cookie Clicker
def ck_cookie():
    sc = Scene()
    cookie(sc, R_=12, h=4.0, chips=8, seed=3)
    return sc, dict(yaw=12, pitch=10)


def ck_gold():
    sc = Scene()
    cookie(sc, R_=12, h=4.0, chips=8, seed=6, mat="gold", chip="orange")
    return sc, dict(yaw=12, pitch=10, sparkles=[(26, 2, 5, "gold"), (2, 24, 3, "gold")])


def ck_b_bank():
    sc = Scene()
    sc.box("stahl", (22, 22, 14), r=1.4, part="tresor")
    sc.cyl("eisen", 8.0, 2.0, at=(-1, 0, 7.4), rot=(90, 0, 0), r=0.6, part="tuer",
           lines=lambda q: np.abs(np.hypot(q[:, 0], q[:, 2]) - 6.4) < 0.4)
    cookie(sc, R_=4.6, h=1.8, at=(-1, 0, 8.8), chips=4, seed=2, part="keks")
    sc.box("gold", (2.0, 6.0, 2.0), at=(9.4, 0, 7.4), r=0.5, part="griff", shade=0.1)
    for sx in (-1, 1):
        for sy in (-1, 1):
            sc.sphere("eisen", 0.9, at=(sx * 9.2, sy * 9.2, 7.1), part="niete%d%d" % (sx, sy), shade=0.15)
    return sc, dict(yaw=14, pitch=10)


def ck_b_blech():
    sc = Scene()
    sc.box("stahl", (30, 1.6, 20), r=0.5, part="blech")
    sc.box("stahl", (27, 1.4, 17), at=(0, 0.8, 0), r=0.4, part="mulde", shade=-0.2)
    k = 0
    for i in range(3):
        for j in range(2):
            cookie(sc, R_=3.8, h=1.6, at=(-8.5 + i * 8.5 + (j * 0.6), 2.0, -4.2 + j * 8.4), rot=(0, 0, 0), chips=3,
                   seed=k + 1, part="keks%d" % k)
            k += 1
    return sc, dict(yaw=28, pitch=40)


def ck_b_fabrik():
    sc = Scene()
    sc.box("rot", (24, 12, 14), at=(0, -6, 0), r=0.5, part="halle", lines=planks(1, 3.0, 0.5, lo=-5.5, hi=5.5))
    for i in range(3):
        sc.extrude("rot", [(0, 0), (8, 0), (8, 6.5)], 14, at=(-12 + i * 8, 0, 0), r=0.4, part="saege%d" % i,
                   shade=-0.08 * (i % 2))
    for i in range(4):
        sc.box("gold", (3.2, 3.2, 1), at=(-8.4 + i * 5.6, -3.4, 7.1), r=0.3, part="fenster%d" % i, shade=0.4)
    sc.box("holz", (6, 6, 1), at=(0, -9.0, 7.1), r=0.4, part="tor")
    cookie(sc, R_=2.4, h=1.0, at=(0, -9.0, 7.9), chips=2, part="tor_keks")
    sc.cyl("rot", 2.0, 12, at=(9, 6, -3), r=0.4, part="schlot", lines=lambda q: np.abs(q[:, 1] - 3) < 0.45)
    for k, (x, y, r_) in enumerate([(9.5, 13, 2.4), (11.5, 15.5, 1.8)]):
        sc.sphere("weiss", r_, at=(x, y, -3), part="rauch%d" % k)
    return sc, dict(yaw=22, pitch=12)


def ck_b_lehrling():
    sc = Scene()
    sc.box("haut", (16, 14, 14), r=1.0, part="kopf")
    for sx in (-1, 1):
        sc.box("netherit", (2.2, 2.6, 1), at=(sx * 3.8, 1.0, 7.1), r=0.3, part="auge%d" % sx)
        sc.box("rosa", (2.6, 1.6, 1), at=(sx * 5.4, -2.6, 7.0), r=0.4, part="wange%d" % sx, shade=0.1)
    sc.box("leder", (5, 1.2, 1), at=(0, -3.4, 7.1), r=0.4, part="mund")
    sc.cyl("weiss", 8.6, 4.5, at=(0, 9.0, 0), r=0.8, part="huthand")
    for k, (x, z) in enumerate([(-5.5, 0), (0, 1.0), (5.5, 0), (0, -4)]):
        sc.sphere("weiss", 5.6, at=(x, 14.0, z), part="puff%d" % k, shade=0.05 * (k % 2))
    sc.box("rot", (18, 4, 14), at=(0, -9, 0), r=1.0, part="kragen")
    return sc, dict(yaw=14, pitch=8)


def ck_b_loeffel():
    sc = Scene()
    rot = (0, 0, 45)
    sc.cyl("holz_hell", 1.3, 22, at=on(rot, (0, -6, 0)), rot=rot, r=0.5, part="stiel",
           lines=lambda q: np.abs(q[:, 1] + 6) < 0.4)
    sc.sphere("holz_hell", 6.5, at=on(rot, (0, 9, 0)), part="kelle", scale=(1, 1.2, 0.45))
    cookie(sc, R_=4.2, h=1.8, at=tuple(np.array(on(rot, (0, 9, 0))) + np.array([0, 0, 2.6])), chips=3, seed=4)
    return sc, dict(yaw=10, pitch=8)


def ck_b_muehle():
    sc = Scene()
    sc.revolve("holz_hell", [(0, -14), (7, -14), (5.2, 6), (0, 6)], part="turm", r=0.4,
               lines=planks(1, 4.0, 0.5, lo=-13, hi=5))
    sc.revolve("rot", [(0, 5.5), (6.6, 5.5), (0, 12.5)], part="dach", r=0.4)
    sc.box("holz", (3.6, 6, 1.4), at=(0, -11, 6.2), rot=(-6, 0, 0), r=0.5, part="tuer")
    sc.cyl("saphir", 1.4, 1, at=(0, 0, 5.8), rot=(84, 0, 0), part="fenster", shade=0.3)
    for k in range(4):
        a = 45 + 90 * k
        sc.box("holz", (1.0, 15, 0.8), at=on((0, 0, a), (0, 7.5, 0), (0, 6, 7.4)), rot=(0, 0, a), r=0.3,
               part="holm%d" % k)
        sc.box("pergament", (4.2, 11, 0.6), at=on((0, 0, a), (2.6, 9.0, 0), (0, 6, 7.9)), rot=(0, 0, a), r=0.3,
               part="fluegel%d" % k, shade=0.05 * (k % 2))
    sc.sphere("holz", 1.4, at=(0, 6, 8.4), part="nabe")
    return sc, dict(yaw=14, pitch=8)


def ck_b_ofen():
    sc = Scene()
    sc.box("stein", (26, 4, 16), at=(0, -12, 0), r=0.6, part="sockel")
    sc.revolve("stein", [(0, -10), (12, -10), (12, -2), (10, 4), (6, 8), (0, 9)], part="kuppel", r=0.5,
               lines=lambda q: ((q[:, 1] + 10) % 3.6 < 0.45) |
               (((np.degrees(np.arctan2(q[:, 2], q[:, 0])) + 15 * ((q[:, 1] + 10) // 3.6 % 2)) % 30) < 2.8))
    sc.extrude("feuer", [(-6, -10), (6, -10), (6, -4), (4, -1), (0, 0), (-4, -1), (-6, -4)], 4, at=(0, 0, 10.2),
               r=0.4, part="glut", shade=0.1)
    sc.box("stahl", (11, 1.0, 4), at=(0, -6.8, 12), r=0.3, part="blech")
    for k, x in enumerate((-3.2, 0.2, 3.4)):
        cookie(sc, R_=1.9, h=1.0, at=(x, -5.6, 12.6), chips=2, seed=k, part="keks%d" % k)
    sc.box("stein", (4.4, 9, 4.4), at=(7, 10, -3), r=0.5, part="schlot")
    return sc, dict(yaw=18, pitch=14)


def ck_b_schoko():
    sc = Scene()
    sc.revolve("stahl", [(0, -14), (12, -14), (12, -12.4), (3, -11.4), (2, 8), (0, 8)], part="fuss", r=0.4)
    for k, (y, r_) in enumerate([(-8, 11), (-1, 8), (5, 5.2)]):
        sc.revolve("stahl", [(0, y - 1.2), (r_, y - 1.2), (r_ + 0.4, y + 0.6), (0, y + 0.6)], part="schale%d" % k,
                   r=0.4)
        sc.revolve("schoko", [(0, y + 0.4), (r_ - 0.6, y + 0.4), (r_ + 0.7, y - 0.4), (r_ + 0.8, y - 5.6),
                              (r_ - 0.2, y - 5.0), (0, y - 0.4)], part="fluss%d" % k, r=0.5, shade=0.08 - 0.06 * k,
                   lines=lambda q: (np.degrees(np.arctan2(q[:, 2], q[:, 0])) % 40) < 4)
    sc.sphere("schoko", 2.6, at=(0, 10.0, 0), part="spitze", scale=(1, 1.3, 1))
    return sc, dict(yaw=10, pitch=18)


def ck_b_schuessel():
    sc = Scene()
    sc.revolve("saphir", [(0, -9), (7, -9), (12.5, -2), (13.5, 3), (12, 3), (11, -1.5), (0, -1.5)], part="schuessel",
               r=0.6, lines=lambda q: np.abs(q[:, 1] - 0.6) < 0.45)
    sc.torus("weiss", 12.8, 1.0, at=(0, 3.2, 0), part="rand")
    sc.sphere("keks", 11.0, at=(0, -0.5, 0), part="teig", scale=(1, 0.55, 1))
    for k, (x, z) in enumerate([(-4, 3), (3, 5), (5, -2), (-2, -4)]):
        sc.sphere("schoko", 1.2, at=(x, 4.4 - 0.05 * (x * x + z * z) ** 0.5, z), part="chip%d" % k)
    sc.cyl("holz_hell", 0.9, 16, at=(4, 9, -2), rot=(0, 0, -25), r=0.3, part="loeffel")
    return sc, dict(yaw=16, pitch=24)


def ck_b_sterne():
    sc = Scene()
    cookie(sc, R_=9.5, h=3.6, chips=6, seed=9)
    sc.torus("gold", 14.5, 1.3, rot=(18, 0, -16), part="ring")
    sc.sphere("weiss", 2.4, at=(14, 11, -2), part="mond")
    return sc, dict(yaw=10, pitch=14, sparkles=[(3, 3, 3, "gold")])


def ck_b_zauber():
    sc = Scene()
    sc.revolve("netherit", [(0, -10), (7, -10), (11.5, -5), (12, 0), (10.5, 4.5), (9.2, 4.5), (9.6, 0.5), (0, 0.5)],
               part="kessel", r=0.6, shade=0.25)
    sc.torus("netherit", 9.8, 1.1, at=(0, 4.6, 0), part="rand", shade=0.3)
    sc.cyl("amethyst", 9.4, 1.0, at=(0, 3.6, 0), part="trank", shade=0.25)
    for k, (x, z, r_) in enumerate([(-4, 2, 1.8), (3, 4, 1.3), (5, -3, 1.6), (-2, -5, 1.1)]):
        sc.sphere("amethyst", r_, at=(x, 4.6, z), part="blase%d" % k, shade=0.35)
    for sx in (-1, 1):
        sc.cyl("netherit", 1.4, 3, at=(sx * 6, -11, 2), part="fuss%d" % sx, shade=0.2)
    cookie(sc, R_=4.4, h=1.8, at=(0, 13, 1), chips=3, seed=4, part="schwebekeks")
    return sc, dict(yaw=14, pitch=20, sparkles=[(3, 6, 3, "amethyst")])


def ck_b_zeitofen():
    sc = Scene()
    hourglass(sc, sand="keks")
    return sc, dict(yaw=18, pitch=12)


def ck_b_zeppelin():
    sc = Scene()
    sc.sphere("rot", 7.0, at=(0, 4, 0), part="huelle", scale=(2.1, 1, 1),
              lines=lambda q: (np.abs(q[:, 0] % 6.0 - 3.0) < 0.35) & (np.abs(q[:, 0]) < 12))
    for k, rot in enumerate([(0, 0, 0), (90, 0, 0)]):
        sc.extrude("rot", [(0, 0), (5, 4.5), (6, 4.5), (6, -4.5), (5, -4.5)], 1.0, at=(13, 4, 0), rot=rot, r=0.3,
                   part="leitwerk%d" % k, shade=-0.15)
    sc.box("holz", (11, 4.5, 6), at=(-1, -7, 0), r=0.6, part="gondel", lines=planks(0, 3.0, 0.4, lo=-5, hi=5))
    for sx in (-1, 1):
        sc.cyl("stahl", 0.3, 4, at=(sx * 4 - 1, -3.6, 2.6), part="seil%d" % sx)
    for k, x in enumerate((-4, -0.5, 3)):
        cookie(sc, R_=1.8, h=0.9, at=(x, -4.4, 1.0 - k), chips=2, seed=k, part="ladung%d" % k)
    return sc, dict(yaw=18, pitch=8)


def ck_b_zucker():
    sc = Scene()
    for k, (x, z, h) in enumerate([(-6, -2, 26), (0, -5, 30), (5.5, 0, 22)]):
        sc.cyl("blatt", 1.9, h, at=(x, h / 2 - 13, z), r=0.4, part="rohr%d" % k, shade=-0.06 * k,
               lines=lambda q: (q[:, 1] % 6.0) < 0.6)
        sc.extrude("blatt", [(0, 0), (5, 3), (4.5, 4.5)], 0.6, at=(x + 1.6, h / 2 - 15 + 5 * k, z), r=0.2,
                   part="blatt%d" % k, shade=-0.1)
    sc.revolve("weiss", [(0, -13), (9, -13), (0, -4)], at=(7, 0, 6), part="zuckerberg", r=0.3,
               lines=lambda q: ((q[:, 1] * 3.1 + np.arctan2(q[:, 2], q[:, 0]) * 7) % 5.0) < 0.4)
    return sc, dict(yaw=14, pitch=12)


def ck_m_aufstieg():
    import gpt_motive3d as G
    sc = Scene()
    # Krone wie im Bogen-Motiv, aber Kekse als Steine
    band = [(8.6, -4.5), (11.0, -4.5), (11.0, 2.5), (8.6, 2.5)]
    sc.revolve("gold", band, at=(0, -3, 0), part="reif", r=0.4, lines=lambda q: np.abs(q[:, 1] + 1.0) < 0.5)
    sc.sphere("rot", 8.0, at=(0, -3.5, 0), part="samt", shade=-0.12, scale=(1, 0.55, 1))
    for k in range(5):
        ang = k * 72.0
        a = math.radians(ang)
        x, z = 9.9 * math.sin(a), 9.9 * math.cos(a)
        tall = 9.0 if k == 0 else 7.6
        sc.extrude("gold", [(-4.6, 0), (4.6, 0), (0.8, tall - 1.2), (0, tall), (-0.8, tall - 1.2)], 2.0,
                   at=(x, -0.8, z), rot=(0, ang, 0), part="zacke%d" % k, r=0.5)
        sc.sphere("gold", 1.8, at=(x, -0.8 + tall - 0.3, z), part="kugel%d" % k, shade=0.06)
    cookie(sc, R_=2.8, h=1.2, at=(0, -1.4, 11.4), chips=2, part="keks_m")
    for sx in (-1, 1):
        a = math.radians(38 * sx)
        sc.sphere("saphir", 1.6, at=(11.0 * math.sin(a), -1.5, 11.0 * math.cos(a)), part="stein%d" % sx,
                  scale=(1, 1, 0.6))
    del G
    return sc, dict(yaw=0, pitch=14)


def ck_m_erfolge():
    sc = Scene()
    trophy(sc, gem=None)
    cookie(sc, R_=3.6, h=1.4, at=(0, 9.5, 9.6), chips=3, part="keks")
    return sc, dict(yaw=14, pitch=12)


def ck_m_gebaeude():
    sc = Scene()
    house(sc, wall="holz_hell", roof="rot", window="saphir")
    cookie(sc, R_=3.4, h=1.4, at=(0, 6.0, 8.2), chips=3, part="giebelkeks")
    return sc, dict(yaw=22, pitch=12)


def ck_m_hilfe():
    sc = Scene()
    sc.box("pergament", (17, 22, 5.4), at=(0.6, 0, -0.2), r=0.5, part="seiten",
           lines=lambda q: (np.abs(q[:, 2] % 1.2) < 0.3) & (q[:, 0] > 7.4))
    sc.box("rot", (18, 23, 1.4), at=(0, 0, 3.0), r=0.6, part="deckel_v")
    sc.box("rot", (18, 23, 1.4), at=(0, 0, -3.4), r=0.6, part="deckel_h", shade=-0.1)
    sc.cyl("rot", 3.4, 23, at=(-9, 0, -0.2), r=0.6, part="ruecken", shade=-0.05)
    sc.bitmap("gold", [".###.", "##.##", "...##", "..##.", "..#..", ".....", "..#.."], at=(0.4, 0.8, 3.9), cell=1.9,
              depth=0.9, part="frage")
    return sc, dict(yaw=18, pitch=8)


def ck_m_klick():
    sc = Scene()
    cookie(sc, R_=10, h=3.6, at=(3, -2, 0), chips=6, seed=5)
    sc.extrude("weiss", [(0, 0), (0, -11), (2.8, -8.4), (4.8, -12.6), (6.6, -11.8), (4.6, -7.6), (8.4, -7.4)], 2.0,
               at=(-9.5, 10.5, 5), rot=(0, 0, 14), r=0.4, part="zeiger", shade=0.1)
    return sc, dict(yaw=8, pitch=8, sparkles=[(3, 3, 3, "gold")])


def ck_m_laden():
    sc = Scene()
    stall(sc, roof_a="rot", roof_b="weiss", goods=("keks", "keks", "gold"))
    return sc, dict(yaw=20, pitch=14)


def ck_m_rangliste():
    sc = Scene()
    for k, (x, h, mat, num) in enumerate([(-10.2, 10, "stahl", ["##", ".#", "##", "#.", "##"]),
                                          (0, 15, "gold", [".#", "##", ".#", ".#", ".#"]),
                                          (10.2, 7.5, "orange", ["##", ".#", "##", ".#", "##"])]):
        sc.box(mat, (10.2, h, 7), at=(x, -14 + h / 2, 0), r=0.5, part="stufe%d" % k, shade=0.05 * (k == 1))
        sc.bitmap("netherit", num, at=(x, -14 + h - 4.0, 3.7), cell=1.2, depth=0.6, part="zahl%d" % k, shade=0.2)
    cookie(sc, R_=3.2, h=1.4, at=(0, 4.4, 0), chips=3, part="sieger")
    return sc, dict(yaw=4, pitch=8)


def ck_m_regen():
    sc = Scene()
    for k, (x, y, z, r_) in enumerate([(-6, 7, 0, 5.6), (1, 9.5, -1, 7.0), (8, 7, 0, 5.2), (-1, 6, 2, 5.2)]):
        sc.sphere("weiss", r_, at=(x, y, z), part="wolke%d" % k, shade=-0.04 * (k % 2))
    sc.box("weiss", (20, 4, 8), at=(1, 4, 0), r=2.0, part="wolke_boden", shade=-0.08)
    for k, (x, y, a) in enumerate([(-8, -6, 10), (0, -10, -15), (8, -5, 20), (-3, -2.5, 0)]):
        cookie(sc, R_=3.0, h=1.3, at=(x, y, 3), rot=(90, 0, a), chips=3, seed=k, part="regen%d" % k)
    return sc, dict(yaw=10, pitch=10)


def ck_m_statistik():
    sc = Scene()
    sc.box("weiss", (24, 24, 3), r=1.0, part="tafel", shade=-0.05)
    sc.box("stahl", (20, 20, 1.0), at=(0, 0, 1.4), r=0.3, part="feld", shade=0.45)
    for k, (h, mat) in enumerate([(6, "orange"), (11, "blatt"), (8, "rot"), (15, "gold")]):
        sc.box(mat, (3.6, h, 2.4), at=(-6.6 + k * 4.4, -8 + h / 2, 2.6), r=0.4, part="balken%d" % k)
    return sc, dict(yaw=16, pitch=10)


def ck_m_upgrades():
    sc = Scene()
    arrow_up(sc, s=1.5)
    cookie(sc, R_=4.0, h=1.6, at=(0, -6, 3.2), chips=3, part="keks")
    return sc, dict(yaw=14, pitch=10)


CK = {k[3:]: v for k, v in dict(globals()).items() if k.startswith("ck_") and callable(v)}


# ================================================================================================= Event-Köpfe
def ev_ostern_head():
    sc = Scene()
    sc.revolve("holz_hell", [(0, -10), (9, -10), (12.5, 1), (11, 1), (8.2, -8.4), (0, -8.4)], part="korb", r=0.6,
               lines=lambda q: ((q[:, 1] + 10) % 2.8 < 0.5) | (((np.degrees(np.arctan2(q[:, 2], q[:, 0])) +
                                                                  20 * ((q[:, 1] + 10) // 2.8 % 2)) % 40) < 4))
    sc.torus("holz", 12.0, 1.1, at=(0, 1.0, 0), part="rand")
    for k, (x, z, mat) in enumerate([(-5.5, 1, "rosa"), (0, 3, "saphir"), (5.5, 1, "gold"), (-2, -4, "tuerkis"),
                                     (3.5, -4, "amethyst_hell" if False else "amethyst")]):
        sc.sphere(mat, 3.6, at=(x, 3.0 + 0.6 * (k % 2), z), part="ei%d" % k, scale=(1, 1.35, 1), shade=0.15,
                  lines=lambda q: np.abs(q[:, 1]) < 0.45)
    sc.torus("holz", 9.0, 1.0, at=(0, 2.0, -1), rot=(90, 0, 0), part="henkel")
    sc.box("weiss", (24, 12, 24), at=(0, -6, 0)).cut(parts=["henkel"])
    return sc, dict(yaw=14, pitch=24, sparkles=[(27, 2, 5, "gold")])


def ev_silvester_head():
    sc = Scene()
    sc.cyl("rot", 3.6, 12, at=(0, -4, 0), r=0.5, part="rakete",
           lines=lambda q: np.abs(np.abs(q[:, 1]) - 3) < 0.45)
    sc.revolve("gold", [(0, 2), (4.0, 2), (0, 7.5)], part="spitze", r=0.3)
    sc.cyl("holz_hell", 0.7, 9, at=(0, -14, 0), part="stab")
    rnd = np.random.RandomState(3)
    cols = ["gold", "rosa", "tuerkis", "blatt", "saphir", "orange"]
    for k in range(12):
        a = 2 * math.pi * k / 12
        for j, rr in enumerate((7.5, 11.5)):
            sc.sphere(cols[(k + j) % len(cols)], 1.1 - 0.3 * j,
                      at=(rr * math.cos(a), 15 + rr * math.sin(a), rnd.uniform(-1, 1)), part="funke%d_%d" % (k, j),
                      shade=0.3)
    sc.sphere("gold", 2.0, at=(0, 15, 0), part="kern", shade=0.4)
    return sc, dict(yaw=10, pitch=8)


def ev_sommer_head():
    sc = Scene()
    sc.cyl("gold", 10, 4.0, rot=(90, 0, 0), r=1.8, part="sonne", shade=0.05)
    for k in range(10):
        a = 360 / 10 * k
        sc.extrude("orange", [(-2.6, 0), (2.6, 0), (0, 4.6 + 1.2 * (k % 2))], 2.2,
                   at=on((0, 0, a), (0, 10.4, 0)), rot=(0, 0, a), r=0.5, part="strahl%d" % k, shade=0.1)
    for sx in (-1, 1):
        sc.extrude("netherit", [(-3.6, 1.4), (3.6, 1.4), (3.0, -1.6), (0, -2.6), (-3.0, -1.6)], 1.2,
                   at=(sx * 4.0, 1.6, 2.6), r=0.4, part="glas%d" % sx, shade=0.15)
    sc.box("netherit", (3, 0.9, 1), at=(0, 2.4, 2.8), r=0.3, part="steg")
    sc.extrude("leder", [(-4, 0), (4, 0), (3, -1.4), (0, -2.0), (-3, -1.4)], 0.8, at=(0, -3.6, 2.4), r=0.3,
               part="laecheln")
    return sc, dict(yaw=10, pitch=8)


def ev_valentinstag_head():
    sc = Scene()
    sc.extrude("rosa", heart_pts(0.62), 7.0, at=(0, -3, 0), r=2.6, part="herz",
               lines=lambda q: np.abs(q[:, 0] + q[:, 1] * 0.0 - 4.5) < 0.0)
    rot = (0, 25, 38)
    sc.cyl("holz_hell", 0.6, 34, at=(0, -1, 0), rot=(0, 25, 52), part="pfeil", shade=0.1)
    tip = on((0, 25, 52), (0, 17.5, 0), (0, -1, 0))
    sc.revolve("stahl", [(0, 0), (2.0, 0), (0, 3.8)], at=tip, rot=(0, 25, 52), part="spitze", r=0.2)
    tail = on((0, 25, 52), (0, -16, 0), (0, -1, 0))
    for k in range(2):
        sc.extrude("weiss", [(0, 0), (2.4, -1), (2.4, 3), (0, 4)], 0.6, at=tail, rot=(0, 25 + 90 * k, 52), r=0.2,
                   part="feder%d" % k)
    del rot
    return sc, dict(yaw=10, pitch=8, sparkles=[(27, 25, 5, "rosa")])


def ev_weihnachten_head():
    sc = Scene()
    for k, (y0, r_, h) in enumerate([(-8, 11, 9), (-2, 8.6, 8), (3.5, 6.0, 7.5)]):
        sc.revolve("blatt", [(0, y0), (r_, y0), (0, y0 + h)], part="ebene%d" % k, r=0.5, shade=-0.06 * k,
                   lines=lambda q: np.abs(q[:, 1] % 2.8) < 0.0)
    sc.cyl("holz", 2.0, 5, at=(0, -10, 0), part="stamm")
    sc.extrude("gold", star_pts(3.6, 1.6), 1.6, at=(0, 13, 0), r=0.4, part="stern", shade=0.2)
    cols = ["rot", "saphir", "gold", "rot", "tuerkis", "gold"]
    for k, (x, y, z) in enumerate([(-6, -6, 5), (4, -5, 7), (0, -1, 6), (-4, 1, 3.5), (3, 3, 3.2), (-1, 6, 2.6)]):
        sc.sphere(cols[k], 1.2, at=(x, y, z + 1.2), part="kugel%d" % k, shade=0.25)
    sc.box("rot", (7, 6, 7), at=(9, -10.5, 4), r=0.5, part="geschenk",
           lines=lambda q: (np.abs(q[:, 0]) < 0.8) | (np.abs(q[:, 2]) < 0.8))
    sc.box("gold", (1.4, 6.3, 7.3), at=(9, -10.5, 4), r=0.3, part="schleife")
    return sc, dict(yaw=12, pitch=10, sparkles=[(2, 4, 3, "gold"), (27, 8, 3, "weiss")])


EV = {k[3:]: v for k, v in dict(globals()).items() if k.startswith("ev_") and callable(v)}


MOTIVE = {"hb": dict(HUB_A), "ck": CK, "ev": EV}


# ================================================================================================= Bauen
def build_one(prefix, name):
    folder = os.path.join(TOOLS, "assets", SETS[prefix])
    old = Image.open(os.path.join(folder, "art_%s.png" % name)).convert("RGBA")
    W, H = old.size
    sc, opt = MOTIVE[prefix][name]()
    opt = dict(opt)
    noise = opt.pop("noise", 9)
    sparkles = opt.pop("sparkles", [])
    sp = fit(sc, W, H, **opt)
    for x, y, size, mat in sparkles:
        sp.sparkle(min(x, W - 2), min(y, H - 2), size, mat)
    return old, sp.render(noise=noise, seed=len(name), fase=FASE)


def tiers(img):
    """Stufen 2 bis 4 wie bisher (hub_pixel_icons.tier: Sterne gold, lila, Regenbogen auf der 32-px-Kachel)."""
    import hub_pixel_icons as px
    tile = px.centered(img)
    return {t: px.tier(tile, t) for t in (2, 3, 4)}


def main(names=None):
    import build_hub_icons  # noqa: F401  (Pfad für hub_pixel_icons)
    import hub_pixel_icons as px
    done = {}
    for prefix, motifs in MOTIVE.items():
        out = os.path.join(OUT, SETS[prefix])
        os.makedirs(out, exist_ok=True)
        for name in motifs:
            if names and name not in names:
                continue
            old, new = build_one(prefix, name)
            new.save(os.path.join(out, "art_%s.png" % name))
            done.setdefault(prefix, []).append((name, old, new))
            if prefix == "hb" and name in px.UPGRADE_ICONS:
                for t, im in tiers(new).items():
                    im.save(os.path.join(out, "art_%s_t%d.png" % (name, t)))
    return done


# Bewertung des Besitzers (06.12.2026): diese neuen Icons ersetzen die alten im Pack, alle übrigen bleiben alt.
FREIGABE = {
    "hb": ["angeln", "bank", "boerse", "c_bloecke", "c_deko", "c_redstone", "duo_rtp", "groesse", "grundstuecke",
           "is_besuch", "is_biom", "is_limits", "is_pokal", "kosmetik", "markt", "mitglieder", "ob_beute",
           "ob_cooldown", "ob_glueck", "shop", "spielzeit", "titel", "turnier", "versicherung"],
    "ck": ["cookie", "gold", "b_bank", "b_blech", "b_fabrik", "b_muehle", "b_ofen", "b_schoko", "b_schuessel",
           "b_sterne", "b_zauber", "b_zeitofen", "b_zeppelin", "b_zucker", "m_aufstieg", "m_erfolge", "m_gebaeude",
           "m_hilfe", "m_klick", "m_laden", "m_regen"],
    "ev": ["ostern_head", "silvester_head", "sommer_head", "valentinstag_head", "weihnachten_head"],
}


def apply(prefix, outdir):
    """Freigegebene Icons (fertig gerendert in server_neu) über die alten Zeichnungen legen, Hub samt Stufen _t2.._t4.
    Wird am Ende von build_hub_icons.build, build_cookie_art.build und build_event_art.build aufgerufen."""
    import shutil
    src = os.path.join(OUT, SETS[prefix])
    done = []
    for name in FREIGABE[prefix]:
        for f in ["art_%s.png" % name] + ["art_%s_t%d.png" % (name, t) for t in (2, 3, 4)]:
            if os.path.exists(os.path.join(src, f)) and (f.startswith("art_%s." % name) or
                                                          os.path.exists(os.path.join(outdir, f))):
                shutil.copyfile(os.path.join(src, f), os.path.join(outdir, f))
        done.append(name)
    return done


KEPT = {"boerse", "kosmetik", "haustiere", "markt"}   # alte Fassung hatte der Besitzer früher ausdrücklich behalten


def sheet(items, out_png, title, z=4, cols=6):
    """Alt | Neu nebeneinander, 4-fach, darunter Name sowie 1x; Bewertungs-Nummer je Paar."""
    from PIL import ImageDraw, ImageFont
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
        big = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 20)
    except OSError:
        font = big = ImageFont.load_default()
    cell = 34 * z
    pw = cell * 2 + 24
    ph = cell + 54
    rows = (len(items) + cols - 1) // cols
    img = Image.new("RGB", (cols * pw + 10, rows * ph + 50), (40, 30, 20))
    d = ImageDraw.Draw(img)
    d.text((12, 12), title, fill=(250, 226, 150), font=big)
    for i, (name, old, new) in enumerate(items):
        x0 = 10 + (i % cols) * pw
        y0 = 50 + (i // cols) * ph
        d.rectangle((x0 - 2, y0 - 2, x0 + pw - 14, y0 + ph - 8), outline=(70, 56, 40))
        for k, im in enumerate((old, new)):
            b = im.resize((im.width * z, im.height * z), Image.NEAREST)
            img.paste(b, (x0 + k * cell + (cell - b.width) // 2, y0 + (cell - b.height) // 2), b)
            img.paste(im, (x0 + k * cell + 4, y0 + cell + 4), im)
        d.text((x0 + 40, y0 + cell + 6), "%d  %s" % (i + 1, name), fill=(230, 220, 200), font=font)
        d.text((x0 + 4, y0 - 1), "alt", fill=(150, 140, 120), font=font)
        d.text((x0 + cell + 4, y0 - 1), "neu", fill=(250, 226, 150), font=font)
        if name in KEPT:
            d.text((x0 + 40, y0 + cell + 22), "(alt war von dir behalten)", fill=(240, 150, 120), font=font)
    img.save(out_png)


if __name__ == "__main__":
    d = main(sys.argv[1:] or None)
    if not sys.argv[1:]:
        titel = {"hb": "Hub-Icons", "ck": "Cookie Clicker", "ev": "Event-Köpfe"}
        for prefix, items in d.items():
            sheet(items, os.path.join(OUT, "vergleich_%s.png" % SETS[prefix]),
                  "%s: links alt, rechts neu in 3D (%d)" % (titel[prefix], len(items)))
    print({k: len(v) for k, v in d.items()})
