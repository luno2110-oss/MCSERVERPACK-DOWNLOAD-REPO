#!/usr/bin/env python3
"""Zeichen-Kit im Stil der Juwelenshop-Icons (Analyse: tools/icon_db/juwelen/ANALYSE.md, Deutung: STIL_JUWELEN.md).

Gezeichnet wird nicht mit Farben, sondern mit Material und Lichtstufe je Pixel (0 = dunkelste Rampenstufe, 1 = hellste).
Erst render() macht daraus Farben und setzt die Arbeitsschritte, die die Referenzen ausmachen:

  1. Fase       die Reihe direkt innen an der Kontur: oben/links 1 bis 2 Stufen heller, unten/rechts dunkler
                (gemessen: oben - unten +10 bis +78, links - rechts +4 bis +77 Helligkeit)
  2. Kontur     1 px außen, fast schwarz, in der Farbe des Materials daneben getönt (Gold warm #0A0601, Stahl/Saphir
                kühl #0C0E1C, Rot #1F0303, Grün #042203); Eigenleuchtendes (Feuer, Funkeln) bekommt keine Kontur
  3. Funkeln    4-Spitzen-Sterne neben der Form, ohne Kontur: weißer Kern, Arme in der Akzentfarbe, Spitzen dunkel
                (3, 5 oder 7 px, 2 bis 4 je Icon, ungleich groß, nie symmetrisch verteilt)
  4. Rauschen   jeder Pixel weicht leicht ab (RGB-Abstand im Mittel 7, gemessen 6,7 bis 9,2): die Flächen wirken
                gemalt statt flach, ohne als Muster sichtbar zu werden. Kontur und Glanz bleiben ruhig.

Beispiel (Münze mit Saphir): siehe demo() unten, Aufruf: python3 tools/icon_db/juwelen_kit.py demo
"""
import math
import os
import random
import sys

from PIL import Image

# Rampen aus den 10 Referenzen (dunkel -> hell), je 6 bis 8 Stufen, gemessen mit analyze_icons.py
RAMPS = {
    # Gold: Farbton wandert von Rotbraun-Orange zu Zitronengelb (+33°), Sättigung fällt erst ganz oben (Creme-Licht)
    "gold": ["#9C4200", "#CC6801", "#E98001", "#F8AD02", "#F8E308", "#F9F43D", "#FAF689", "#F9F7CC"],
    # Rot (Samt, Kiste, Rubin): Farbton nur leicht Richtung Orange (+9°), bleibt satt bis zur vorletzten Stufe
    "rot": ["#680312", "#830414", "#B00617", "#D10B19", "#E31117", "#F93E1E", "#FA6A4A"],
    # Saphir: Navy -> Königsblau -> Himmelblau -> Eisweiß, Licht kippt Richtung Cyan (-25°)
    "saphir": ["#012A59", "#001EC2", "#003AEC", "#0258F7", "#037AF4", "#039DF5", "#33F2FA", "#B0F0F8"],
    # Eis/Diamant (Cyan): sehr helle obere Hälfte, Sättigung fällt auf 0,2
    "eis": ["#006A87", "#0296B0", "#03B0C2", "#02C9D8", "#07E4EB", "#6AF2F5", "#C0EFF8"],
    "smaragd": ["#053704", "#035708", "#01760C", "#019714", "#02B81B", "#06DF36", "#7AF79A"],
    # Stahl/Silber (Kistenbänder, Platin-Krone): kühles Blaugrau, oben fast Weiß mit Cyan-Hauch
    "stahl": ["#25293E", "#373B52", "#585B74", "#80849B", "#AEB3C2", "#D5D9E2", "#F5F8F9"],
    # Stein (Kronensockel): Grau mit Lila-Stich, Lichtkante creme
    "stein": ["#3A3946", "#55545F", "#696875", "#7F7D87", "#9B979C", "#C0BBBB", "#E8E3D8"],
    # Holz (Truhe): warmes Braun, wenig Spanne; Maserung = Innenlinien in Stufe 0
    "holz": ["#3A1404", "#481B05", "#5C2813", "#672A00", "#823700", "#964500", "#B05A1A"],
    # Amethyst (neu nach den Stein-Regeln: harter Sprung nach Hell, Licht blasser und leicht Richtung Rosa)
    "amethyst": ["#2A0654", "#45087E", "#6312A8", "#8423CF", "#A443EE", "#C77BFA", "#F0D2FD"],
    # Pergament (neu nach den Stoff-Regeln: kurze, matte Rampe, warm, Licht creme)
    "pergament": ["#6B4A22", "#8C6630", "#B08A48", "#CDA865", "#E3C687", "#F2DFAE", "#FAF0D2"],
    # Glas (neu): innen dunkles Petrol (man sieht durch), Kanten und Glanz hell und kühl
    "glas": ["#0B2430", "#123A48", "#1D5566", "#2F7A8A", "#5FAFBF", "#A9E3EC", "#E6FBFD"],
    # Feuer (Legend, Teufel): eigenleuchtend, Rot -> Orange -> Gelb, keine Kontur
    "feuer": ["#AB2901", "#D84C00", "#DC6E00", "#F68402", "#F7C104", "#FADD20", "#F8EA62"],
    # aus dem Icon-Bogen des Besitzers (tools/icon_db/gpt): helles Kistenholz, fast Gold, Fugen dunkelbraun
    "holz_hell": ["#5B2104", "#803705", "#AA5405", "#C76D06", "#E7890B", "#F7AF0F", "#F9D77A"],
    # Eisen der Eisenkiste und Laterne: Blaugrau, Licht fast weiß
    "eisen": ["#272B3D", "#404559", "#5F6477", "#898C9A", "#AAACB8", "#C8C9CE", "#F0F0F0"],
    # Dachziegel / Leder (Rucksack, Zelt-Dach): rotbraun, matt
    "leder": ["#4A1A08", "#6E2A0C", "#923C12", "#B5541C", "#CF7432", "#E39A58", "#F2C08A"],
    # für die Server-Icons in 3D (server3d.py): Rosa, Türkis, Weiß/Schnee, Netherit, Blattgrün, Orange, Keks, Schoko
    "rosa": ["#5E0638", "#8E0E58", "#C21C7C", "#E83C9E", "#F56EBE", "#FAA6D8", "#FCE0F0"],
    "tuerkis": ["#04383C", "#075A5C", "#0B8580", "#12AEA3", "#2AD3C2", "#7CEEDF", "#CFFBF4"],
    "weiss": ["#5A6478", "#7C879C", "#A3ADC0", "#C7CFDC", "#E2E8F0", "#F2F6FA", "#FCFDFE"],
    "netherit": ["#1A1418", "#2A2228", "#3B3139", "#4E434C", "#665A63", "#857984", "#ABA0A9"],
    "blatt": ["#0E3A08", "#18580C", "#237A12", "#33A01A", "#4FC226", "#86E04A", "#C6F58C"],
    "orange": ["#6A1E02", "#9A3404", "#CC5206", "#EE720C", "#F8962A", "#FBBE62", "#FDE2A8"],
    "keks": ["#5A2A0C", "#7E4214", "#A35E1E", "#C47E32", "#DCA050", "#EEC27C", "#F8E0AE"],
    "schoko": ["#1E0C06", "#2E140A", "#45200F", "#5E2E16", "#7A4020", "#9A5A34", "#BC7E54"],
    "haut": ["#6A3A22", "#94563A", "#BE7A56", "#DA9C74", "#EEBC94", "#F8D6B4", "#FCEBD6"],
}
# Konturfarbe je Material (gemessen am Rand neben dem Material)
INK = {"gold": "#0A0601", "rot": "#1F0303", "saphir": "#0C0E1C", "eis": "#001148", "smaragd": "#042203",
       "stahl": "#0C0E1C", "stein": "#0C0D19", "holz": "#0B0501", "feuer": None, "amethyst": "#12041F",
       "pergament": "#140B03", "glas": "#06141A",
       "holz_hell": "#150B05", "eisen": "#111217", "leder": "#170903", "rosa": "#1E0414", "tuerkis": "#021616",
       "weiss": "#10131C", "netherit": "#0A080A", "blatt": "#041402", "orange": "#1C0802", "keks": "#170903",
       "schoko": "#0A0402", "haut": "#1A0C06"}
EMISSIVE = {"feuer"}
LIGHT = (-0.6, -0.8)  # Licht von oben links (Bildschirm: y nach unten)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


class Sprite:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.m = {}          # (x, y) -> [material, stufe 0..1]
        self.fixed = {}      # (x, y) -> Farbe (Glanz, Funkeln): kein Rauschen, keine Fase
        self.lines = set()   # Innenlinien
        self.sparkles = []

    # ---------- Formen ----------
    def put(self, x, y, mat, s):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.m[(x, y)] = [mat, max(0.0, min(1.0, s))]

    def rect(self, x0, y0, x1, y1, mat, base=0.55, top=0.25, grad=0.25):
        """Fläche: oberste Reihe heller (Lichtkante), nach unten dunkler, links etwas heller als rechts."""
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                t = (y - y0) / max(1, y1 - y0)
                u = (x - x0) / max(1, x1 - x0)
                s = base + grad * (0.5 - t) + 0.12 * (0.5 - u) + (top if y == y0 else 0)
                self.put(x, y, mat, s)

    def disc(self, cx, cy, r, mat, base=0.5, spread=0.5):
        """Scheibe/Kugel: Licht nach der Form von oben links, Rand unten rechts dunkel."""
        for y in range(int(cy - r - 1), int(cy + r + 2)):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                dx, dy = (x + 0.5 - cx) / r, (y + 0.5 - cy) / r
                d = dx * dx + dy * dy
                if d <= 1.0:
                    nz = math.sqrt(1 - d)
                    s = base + spread * ((dx * LIGHT[0] + dy * LIGHT[1]) * 0.7 + (nz - 0.5) * 0.6)
                    self.put(x, y, mat, s)

    def fill(self, pts, mat, base=0.5, amp=0.4, depth=4, grad=0.12):
        """Beliebige Form (Menge von Punkten), Licht nach der Form: jeder Pixel bekommt eine Normale aus dem Abstand
        zum Rand (Kissen-Form). Kanten zum Licht hin (oben links) heller, abgewandte dunkler; die Mitte flacher.
        depth = wie viele Pixel vom Rand die Wölbung reicht, grad = zusätzlicher Verlauf oben hell -> unten dunkel."""
        pts = set(pts)
        dist = {}
        frontier = [p for p in pts if any((p[0] + dx, p[1] + dy) not in pts for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
        for p in frontier:
            dist[p] = 1
        k = 1
        while frontier:
            nxt = []
            for (x, y) in frontier:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    q = (x + dx, y + dy)
                    if q in pts and q not in dist:
                        dist[q] = k + 1
                        nxt.append(q)
            frontier = nxt
            k += 1
        ys = [p[1] for p in pts]
        y0, y1 = min(ys), max(ys)
        for (x, y) in pts:
            d = dist[(x, y)]
            gx = dist.get((x + 1, y), 0) - dist.get((x - 1, y), 0)
            gy = dist.get((x, y + 1), 0) - dist.get((x, y - 1), 0)
            n = math.hypot(gx, gy) or 1.0
            nx, ny = -gx / n, -gy / n                      # Normale nach außen
            lit = nx * LIGHT[0] + ny * LIGHT[1]
            # die äußerste Reihe hellt render() schon als Fase auf: hier erst ab der zweiten Reihe voll wölben,
            # sonst addiert sich beides und die Kante springt zu hart (gemessen: Fase über +80)
            fall = max(0.0, 1.0 - (d - 1) / depth) * (0.45 if d == 1 else 1.0)
            t = (y - y0) / max(1, y1 - y0)
            self.put(x, y, mat, base + amp * lit * fall + grad * (0.5 - t))

    def ring(self, cx, cy, r0, r1, mat, base=0.6):
        """Ring (Münzrand, Reif): Innen- und Außenkante gegenläufig beleuchtet wie ein Wulst."""
        for y in range(int(cy - r1 - 1), int(cy + r1 + 2)):
            for x in range(int(cx - r1 - 1), int(cx + r1 + 2)):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if r0 <= d <= r1:
                    a = math.atan2(y + 0.5 - cy, x + 0.5 - cx)
                    lit = math.cos(a) * LIGHT[0] + math.sin(a) * LIGHT[1]   # +1 = Seite zum Licht (oben links)
                    mid = (d - r0) / max(0.01, r1 - r0)
                    s = base + 0.35 * lit * (1 if mid > 0.5 else -0.6)
                    self.put(x, y, mat, s)

    def gem(self, cx, cy, r, mat):
        """Edelstein im Schliff: Tafel (oben Mitte hell), Facette oben links am hellsten, unten rechts am dunkelsten,
        1 Glanzpixel weiß oben links, 1 Gegenlicht unten rechts (Licht tritt durch den Stein)."""
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                if abs(x - cx) + abs(y - cy) <= r:
                    dx, dy = x - cx, y - cy
                    if abs(dx) + abs(dy) <= r // 2:
                        s = 0.62 - 0.08 * (dx + dy)            # Tafel
                    elif dx <= 0 and dy <= 0:
                        s = 0.9                                 # Lichtfacette
                    elif dx > 0 and dy > 0:
                        s = 0.12                                # Schattenfacette
                    else:
                        s = 0.42
                    self.put(x, y, mat, s)
        # Fassung: Innenlinie um den Stein in seiner dunkelsten Stufe (Referenz: Saphire der Krone, Teufelsauge)
        for y in range(cy - r - 1, cy + r + 2):
            for x in range(cx - r - 1, cx + r + 2):
                if abs(x - cx) + abs(y - cy) == r + 1 and (x, y) in self.m:
                    self.m[(x, y)] = [mat, 0.0]
                    self.lines.add((x, y))
        self.fixed[(cx - max(1, r // 2), cy - max(1, r // 2))] = (252, 252, 250)
        if r >= 3:
            self.put(cx + r // 2, cy + r // 2 - 1, mat, 0.8)   # Gegenlicht

    def line(self, pts, mat=None):
        """Innenlinie (trennt Teile, Maserung, Perforation): dunkelste Stufe, nicht Kontur-Schwarz."""
        for x, y in pts:
            if (x, y) in self.m:
                self.lines.add((x, y))
                if mat:
                    self.m[(x, y)][0] = mat

    def gloss(self, x, y, color=(252, 252, 246)):
        self.fixed[(x, y)] = color

    def sparkle(self, x, y, size, mat="gold"):
        """4-Spitzen-Stern ohne Kontur. size 3/5/7: weißer Kern, helle Arme, Spitzen in dunkler Akzentstufe."""
        self.sparkles.append((x, y, size, mat))

    # ---------- Rendern ----------
    def render(self, noise=11.0, seed=1, fase=(0.22, -0.12)):
        """fase = (Aufhellung oben/links, Abdunklung unten/rechts) der Randreihe innen. Juwelenshop: kräftig
        (0.22, -0.12); Icon-Bogen des Besitzers (gpt): weicher (0.10, -0.06)."""
        rnd = random.Random(seed)
        img = Image.new("RGBA", (self.w, self.h), (0, 0, 0, 0))
        px = img.load()
        body = set(self.m)

        def color(mat, s):
            ramp = RAMPS[mat]
            return rgb(ramp[max(0, min(len(ramp) - 1, round(s * (len(ramp) - 1))))])

        edge_out = {}
        for (x, y), (mat, s) in self.m.items():
            # Fase: Reihe innen an der Außenkante
            open_up = (x, y - 1) not in body
            open_left = (x - 1, y) not in body
            open_down = (x, y + 1) not in body
            open_right = (x + 1, y) not in body
            if mat not in EMISSIVE:
                if open_up or open_left:
                    s += fase[0]
                if open_down or open_right:
                    s += fase[1]
            if (x, y) in self.lines:
                c = color(mat, 0.0)
                c = tuple(int(v * 0.6) for v in c)
            else:
                c = color(mat, s)
            px[x, y] = c + (255,)
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + dx, y + dy)
                if q not in body and 0 <= q[0] < self.w and 0 <= q[1] < self.h and INK.get(mat):
                    # Konturfarbe: vom hellsten Nachbarn (das Material, das man dahinter sieht)
                    if q not in edge_out or lum(c) > edge_out[q][1]:
                        edge_out[q] = (rgb(INK[mat]), lum(c))
        for q, (c, _) in edge_out.items():
            px[q] = c + (255,)
        # Rauschen: Helligkeit je Pixel leicht verschieben (Farbton bleibt), Kontur ruhig lassen
        for (x, y) in body:
            if (x, y) in self.fixed:
                continue
            r, g, b, a = px[x, y]
            k = rnd.gauss(0, noise * 0.55)
            j = [rnd.gauss(0, noise * 0.25) for _ in range(3)]
            px[x, y] = tuple(max(0, min(250, int(v + k + j[i]))) for i, v in enumerate((r, g, b))) + (255,)
        for (x, y), c in self.fixed.items():
            if 0 <= x < self.w and 0 <= y < self.h:
                px[x, y] = tuple(c) + (255,)
        for (x, y, size, mat) in self.sparkles:
            ramp = RAMPS[mat]
            arm = size // 2
            for i in range(-arm, arm + 1):
                for (qx, qy) in ((x + i, y), (x, y + i)):
                    if not (0 <= qx < self.w and 0 <= qy < self.h):
                        continue
                    d = abs(i)
                    if d == 0:
                        c = (252, 252, 252)
                    elif d == arm and arm > 1:
                        c = rgb(ramp[1])                      # Spitze dunkel
                    elif d == 1:
                        c = rgb(ramp[-2])                     # innen fast weiß
                    else:
                        c = rgb(ramp[len(ramp) // 2])
                    px[qx, qy] = c + (255,)
            if size >= 7:   # große Sterne: Diagonal-Schimmer am Kern
                for dx, dy in ((1, 1), (-1, -1), (1, -1), (-1, 1)):
                    qx, qy = x + dx, y + dy
                    if 0 <= qx < self.w and 0 <= qy < self.h and px[qx, qy][3] == 0:
                        px[qx, qy] = rgb(ramp[-3]) + (150,)
        return img


def demo():
    """Neues Icon nach dem Workflow: goldene Münze mit Saphir, Gravur-Ring, zwei Funkeln."""
    sp = Sprite(32, 32)
    sp.disc(15.5, 16.5, 11.5, "gold", base=0.42, spread=0.7)      # 1 Silhouette + Grundlicht
    sp.ring(15.5, 16.5, 9.0, 11.5, "gold", base=0.62)             # 2 Wulst-Rand
    for (x, y), v in list(sp.m.items()):                            # 2b Feld vertieft: eine Stufe tiefer, Boden
        d = math.hypot(x + 0.5 - 15.5, y + 0.5 - 16.5)              #    oben links hell wie alles, nur die Wand
        if d < 8.4:                                                 #    oben links (im Schatten des Rands) dunkel
            v[1] = 0.5 - 0.22 * ((x - 15.5) + (y - 16.5)) / 12
            if d > 6.9 and (x - 15.5) + (y - 16.5) < -3:
                v[1] = 0.22
    ring_line = [(x, y) for x in range(32) for y in range(32)
                 if 8.4 <= math.hypot(x + 0.5 - 15.5, y + 0.5 - 16.5) < 9.2]
    sp.line(ring_line)                                              # 3 Innenlinie trennt Rand und Feld
    sp.gem(15, 16, 4, "saphir")                                     # 4 Motiv: Stein im Schliff
    for gx, gy in ((9, 11), (10, 10)):                              # 5 Glanz: kurzer Bogen oben links
        sp.gloss(gx, gy, (250, 246, 205))
    sp.gloss(8, 13, (250, 238, 150))
    sp.sparkle(26, 6, 7, "gold")                                    # 6 Funkeln: ungleich groß, asymmetrisch
    sp.sparkle(5, 26, 3, "gold")
    return sp.render(seed=7)


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "demo":
        out = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                                                  "juwelen", "demo_muenze.png")
        demo().save(out)
        print("gespeichert:", out)
