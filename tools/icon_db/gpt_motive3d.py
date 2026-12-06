#!/usr/bin/env python3
"""Die 8 neuen Motive im Stil des Icon-Bogens, als 3D-Körper gebaut (kit3d) statt flach gezeichnet.

Rückmeldung des Besitzers zur ersten Fassung (2D): „farblich gut bis ok, aber von Form und Perspektive am Ziel vom
Artstyle vorbei.“ Deshalb gilt hier für alle Motive:
- 3/4-Ansicht wie im Bogen: Kästen etwa 30° von rechts und 25° von oben (Kiste, Lore, Geschenk, Barren), runde
  Dinge etwas von oben, damit Öffnung und Dicke sichtbar sind (Münzstapel, Krone, Pokal);
- pralle, gerundete Körper (Kantenradius), Lichtkante an außen liegenden Knicken, dunkle Fugen zwischen Teilen;
- flache Dinge (Herz, Stern, Ticket) leicht gedreht und gekippt, damit man ihre Dicke sieht.
"""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from kit3d import Scene, planks  # noqa: E402

FASE = (0.05, -0.03)   # die 3D-Beleuchtung macht die Form; die Bild-Fase nur noch als Hauch


def truhe():
    sc = Scene()
    body = (24, 12, 15)
    sc.box("leder", size=body, at=(0, -5, 0), r=1.0, part="kasten",
           lines=planks(1, 4.0, 1.0, lo=-5.5, hi=5.5, skip=lambda q: (np.abs(q[:, 0]) < 1.2) & (q[:, 1] < -1)))
    sc.cyl("leder", radius=7.5, height=24, at=(0, 1.0, 0), rot=(0, 0, 90), r=1.0, part="deckel",
           lines=planks(2, 3.2, 0.6, lo=-6, hi=6))
    for x in (-8.0, 8.0):
        sc.box("gold", size=(3, 12.6, 15.6), at=(x, -5, 0), r=0.6, part="band")
        sc.cyl("gold", radius=8.1, height=3, at=(x, 1.0, 0), rot=(0, 0, 90), r=0.6, part="band")
    sc.box("gold", size=(24.8, 2.2, 15.8), at=(0, -10.4, 0), r=0.6, part="sockel")
    sc.box("gold", size=(24.8, 1.6, 15.8), at=(0, 0.6, 0), r=0.5, part="rand")
    sc.box("gold", size=(5, 6.5, 2.0), at=(0, -0.8, 7.6), r=0.8, part="schloss", shade=0.08,
           lines=lambda q: (np.abs(q[:, 0]) < 0.7) & (q[:, 1] < 1.2) & (q[:, 1] > -2.2) & (q[:, 2] > 0.5))
    sp = sc.render(42, 38, yaw=30, pitch=24, center=(0, -2.5), scale=1.32)
    sp.sparkle(36, 3, 5, "eis")
    sp.sparkle(3, 27, 3, "eis")
    return sp.render(noise=10, seed=21, fase=FASE)


def krone():
    sc = Scene()
    band = [(8.6, -4.5), (11.0, -4.5), (11.0, 2.5), (8.6, 2.5)]
    sc.revolve("gold", band, at=(0, -3, 0), part="reif", r=0.4,
               lines=lambda q: np.abs(q[:, 1] - (-1.0)) < 0.5)
    sc.sphere("rot", 8.0, at=(0, -3.5, 0), part="samt", shade=-0.12, scale=(1, 0.55, 1))
    for k in range(5):
        ang = k * 72.0                         # 0 = vorne (+z)
        a = math.radians(ang)
        x, z = 9.9 * math.sin(a), 9.9 * math.cos(a)
        tall = 9.0 if k == 0 else 7.6           # vordere Zacke höher (Bruch der Wiederholung)
        plate = [(-4.6, 0), (4.6, 0), (0.8, tall - 1.2), (0, tall), (-0.8, tall - 1.2)]
        sc.extrude("gold", plate, 2.0, at=(x, -0.8, z), rot=(0, ang, 0), part="zacke%d" % k, r=0.5)
        sc.sphere("gold", 1.8, at=(x, -0.8 + tall - 0.3, z), part="kugel%d" % k, shade=0.06)
    sc.sphere("saphir", 2.3, at=(0, -1.5, 11.0), part="stein_m", scale=(1, 1.1, 0.6))
    for sx in (-1, 1):
        a = math.radians(38 * sx)
        sc.sphere("rot", 1.6, at=(11.0 * math.sin(a), -1.5, 11.0 * math.cos(a)), part="stein%d" % sx,
                  scale=(1, 1, 0.6))
    sp = sc.render(42, 36, yaw=0, pitch=14, center=(0, 1.8), scale=1.4)
    sp.sparkle(34, 3, 5, "saphir")
    sp.sparkle(3, 28, 3, "saphir")
    return sp.render(noise=10, seed=5, fase=FASE)


def pokal():
    sc = Scene()
    cup = [(0, 1.5), (2.5, 1.5), (6.5, 4.0), (9.0, 8.5), (9.8, 15.5), (8.4, 15.5), (7.8, 9.5), (5.5, 5.8), (0, 4.8)]
    sc.revolve("gold", cup, part="becher", r=0.3, lines=lambda q: np.abs(q[:, 1] - 13.4) < 0.45)
    sc.revolve("gold", [(0, -5.5), (1.8, -5.5), (1.4, 1.8), (0, 1.8)], part="stiel")
    sc.revolve("gold", [(0, -8.0), (5.6, -8.0), (5.6, -6.8), (2.2, -5.2), (0, -5.2)], part="fuss", r=0.3)
    sc.box("holz", size=(15, 5.0, 11), at=(0, -10.8, 0), r=0.8, part="sockel", shade=0.12)
    sc.box("gold", size=(8, 2.4, 1.0), at=(0, -10.8, 5.4), r=0.4, part="plakette")
    for sx in (-1, 1):
        sc.torus("gold", 3.6, 1.05, at=(sx * 10.6, 10.5, 0), rot=(90, 0, 0), part="henkel")
    sc.sphere("smaragd", 3.0, at=(0, 9.0, 8.4), part="stein", scale=(1, 1.15, 0.5))
    sp = sc.render(38, 42, yaw=18, pitch=16, center=(0, 2.0), scale=1.25)
    sp.sparkle(32, 3, 7, "saphir")
    sp.sparkle(3, 18, 5, "saphir")
    sp.sparkle(32, 26, 3, "saphir")
    return sp.render(noise=10, seed=4, fase=FASE)


def zahnrad():
    sc = Scene()
    pts = []
    teeth = 8
    for i in range(teeth * 4):
        a = 2 * math.pi * i / (teeth * 4)
        r = 14.0 if (i % 4) in (1, 2) else 11.2
        pts.append((r * math.cos(a), r * math.sin(a)))
    sc.extrude("stahl", pts, 6.0, part="rad", r=1.0, lines=lambda q: np.abs(np.hypot(q[:, 0], q[:, 1]) - 8.6) < 0.55)
    sc.cyl("gold", radius=5.6, height=8.0, rot=(90, 0, 0), r=1.2, part="nabe")
    sc.sphere("saphir", 2.4, at=(0, 0, 4.2), part="stein", scale=(1, 1, 0.6))
    sp = sc.render(40, 40, yaw=24, pitch=22, center=(0, 0), scale=1.22)
    sp.sparkle(32, 3, 5, "gold")
    return sp.render(noise=10, seed=8, fase=FASE)


def herz():
    sc = Scene()
    pts = []
    for i in range(48):
        t = 2 * math.pi * i / 48
        x = 16 * math.sin(t) ** 3
        y = 13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)
        pts.append((x * 0.82, y * 0.82 + 1.0))
    sc.extrude("rot", pts, 9.0, rot=(-8, 18, -8), part="herz", r=3.6)
    sp = sc.render(38, 36, yaw=0, pitch=8, center=(0, 0.5), scale=1.12)
    sp.sparkle(30, 3, 5, "gold")
    sp.sparkle(3, 27, 3, "gold")
    return sp.render(noise=8, seed=11, fase=FASE)


def stern():
    sc = Scene()
    pts = []
    for i in range(10):
        a = math.pi / 2 + i * math.pi / 5
        r = 15.5 if i % 2 == 0 else 7.0
        pts.append((r * math.cos(a), r * math.sin(a)))
    sc.extrude("gold", pts, 6.0, rot=(-10, 22, -6), part="stern", r=2.2)
    sp = sc.render(40, 38, yaw=0, pitch=8, center=(0, 0.5), scale=1.15)
    sp.sparkle(32, 3, 5, "amethyst")
    sp.sparkle(4, 30, 3, "amethyst")
    return sp.render(noise=8, seed=3, fase=FASE)


def haus():
    sc = Scene()
    sc.box("holz_hell", size=(20, 13, 16), at=(0, -6, 0), r=0.6, part="wand",
           lines=planks(1, 3.2, 0.4, lo=-6, hi=6, skip=lambda q: (q[:, 0] > 1.5) & (q[:, 0] < 3.0)))
    sc.extrude("holz_hell", [(-10, 0.2), (10, 0.2), (0, 9.0)], 15.0, at=(0, 0, 0), part="giebel", r=0.3,
               lines=planks(1, 3.2, 0.2, lo=0.5, hi=8))
    for sx in (-1, 1):
        sc.box("rot", size=(15.5, 2.0, 19.5), at=(sx * 6.2, 4.8, 0), rot=(0, 0, -sx * 40), r=0.6, part="dach", shade=-0.05,
               lines=planks(0, 3.0, 0.5))
    sc.box("stein", size=(3.2, 6, 3.2), at=(-5.5, 9.5, -3), r=0.5, part="kamin", shade=0.05)
    sc.box("holz", size=(5, 8, 1.2), at=(-4.5, -8.5, 8.2), r=0.4, part="tuer", shade=0.15)
    sc.box("feuer", size=(6, 5.6, 1.0), at=(4.0, -5.0, 8.2), r=0.3, part="fenster", shade=0.55,
           lines=lambda q: (np.abs(q[:, 0]) < 0.5) | (np.abs(q[:, 1]) < 0.5))
    sp = sc.render(42, 40, yaw=30, pitch=22, center=(0, -1.0), scale=1.3)
    sp.put(17, 28, "gold", 0.9)
    sp.sparkle(34, 4, 5, "eis")
    return sp.render(noise=9, seed=6, fase=FASE)


def ticket():
    sc = Scene()
    w, h = 15.0, 8.5
    pts = [(-w, -h), (w, -h), (w, -2.6), (w - 2.4, 0), (w, 2.6), (w, h), (-w, h), (-w, 2.6), (-w + 2.4, 0),
           (-w, -2.6)]
    perf = lambda q: (np.abs(q[:, 0] - 7.5) < 0.6) & ((q[:, 1] % 3.2) < 1.4) & (q[:, 2] > 0.2)
    rows = lambda q: ((np.abs(q[:, 1] - 5.2) < 0.5) | (np.abs(q[:, 1] + 5.2) < 0.5)) & (q[:, 0] < 5.5) & \
        (q[:, 0] > -12) & (q[:, 2] > 0.2)
    sc.extrude("pergament", pts, 2.4, rot=(-20, 10, 10), part="ticket", r=0.6, lines=lambda q: perf(q) | rows(q))
    star = []
    for i in range(10):
        a = math.pi / 2 + i * math.pi / 5
        r = 5.0 if i % 2 == 0 else 2.2
        star.append((r * math.cos(a), r * math.sin(a)))
    # Stempel: auf der Vorderseite (Objektraum des Tickets, z = +1.2), gleiche Drehung
    from kit3d import rot_matrix
    sc.extrude("rot", star, 1.4, at=tuple(rot_matrix(-20, 10, 10) @ np.array([-3.0, 0.0, 1.3])), rot=(-20, 10, 10),
               part="stempel", r=0.3)
    sp = sc.render(42, 34, yaw=0, pitch=0, center=(0, 0), scale=1.25)
    sp.sparkle(35, 2, 5, "saphir")
    return sp.render(noise=8, seed=12, fase=FASE)


NEU = [("truhe", truhe), ("krone", krone), ("pokal", pokal), ("zahnrad", zahnrad), ("herz", herz),
       ("stern", stern), ("haus", haus), ("ticket", ticket)]
