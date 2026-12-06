#!/usr/bin/env python3
"""Pixelgenaue Analyse von Referenz-Icons (Wunsch des Besitzers: „Analysiere sie bis auf den letzten kleinen Pixel,
verstehe warum die Pixel so gesetzt wurden, die Dichte, die Texturen“).

Misst je Icon:
  Palette      wie viele Farben wirklich gemeint sind (Farben mit kleinem Abstand werden zusammengefasst) und wie stark
               die einzelnen Pixel davon abweichen (Farbrauschen = „gemalte“ Lebendigkeit)
  Materialien  Anteile je Farbfamilie (Gold, Rot, Blau, Stein, Holz, ...), Stufen je Material, Farbton-Drift
  Kontur       Randpixel: dunkel (Kontur), hell (Lichtkante an der Lichtseite), eigenleuchtend (Feuer, Funkeln);
               Konturdicke, Tönung der Kontur je Material
  Innenlinien  dunkle Linien innerhalb der Form (trennen Teile), ihre Helligkeit gegenüber der Kontur
  Licht        Richtung (Helligkeits-Schwerpunkt gegenüber Form-Schwerpunkt), Glanzpixel, wo sie liegen, wie groß
  Funkeln      lose kleine Teile neben der Form: Größe, Kreuzform, Kernfarbe
  Dichte       Füllgrad, Detaildichte (Anteil harter Farbwechsel), Größe gleichfarbiger Flecken, Einzelpixel und
               welche Rolle sie haben (Glanz, Akzent, Rauschen)
  Symmetrie    Form und Farbe gespiegelt
  Dithering    Schachbrett-Anteil

Aufruf:
  python3 tools/icon_db/analyze_icons.py                 # alle Referenz-Sätze (juwelen, gpt), Bericht + Bilder
  python3 tools/icon_db/analyze_icons.py --satz gpt      # nur einen Satz
  python3 tools/icon_db/analyze_icons.py bild.png ...     # beliebige Icons, gibt die Messwerte aus
Ausgabe: tools/icon_db/juwelen/analyse.json, ANALYSE.md, maps_<name>.png, uebersicht.png
"""
import colorsys
import json
import math
import os
import sys
from collections import Counter, defaultdict

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
TOOLS = os.path.dirname(HERE)
OUT = os.path.join(HERE, "juwelen")
REF = os.path.join(TOOLS, "assets", "jewelshop")
NAMES = ["rank_vip", "rank_platin", "rank_devil", "rank_legend", "pack_starter", "pack_profi", "pack_ultimate",
         "crown", "ticket", "crate"]
N4 = ((1, 0), (-1, 0), (0, 1), (0, -1))
N8 = N4 + ((1, 1), (1, -1), (-1, 1), (-1, -1))

# Farbfamilien für die Material-Karte (Farbe zum Anzeigen)
FAMILY_COLOR = {
    "kontur": (20, 20, 20), "weiss": (250, 250, 240), "creme": (250, 236, 170), "gold": (250, 200, 30),
    "orange": (245, 130, 20), "rot": (210, 20, 30), "dunkelrot": (110, 10, 20), "braun": (130, 70, 30),
    "gruen": (30, 190, 40), "cyan": (40, 230, 230), "blau": (30, 90, 230), "violett": (150, 60, 220),
    "pink": (240, 80, 170), "grau": (150, 150, 160), "dunkelgrau": (70, 70, 85),
}


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def hsv(c):
    h, s, v = colorsys.rgb_to_hsv(c[0] / 255, c[1] / 255, c[2] / 255)
    return h * 360, s, v


def family(c):
    """Farbfamilie eines Pixels (gleiche Einteilung wie im Bericht)."""
    h, s, v = hsv(c)
    L = lum(c)
    if L < 34 or (v < 0.2):
        return "kontur"
    if s < 0.16:
        if L > 225:
            return "weiss"
        return "grau" if L > 105 else "dunkelgrau"
    if s < 0.42 and L > 200 and 30 <= h <= 75:
        return "creme"
    if h < 12 or h >= 340:
        return "dunkelrot" if v < 0.55 else "rot"
    if h < 33:
        if v < 0.6:
            return "braun"
        return "orange"
    if h < 68:
        return "braun" if v < 0.55 else "gold"
    if h < 160:
        return "gruen"
    if h < 195:
        return "cyan"
    if h < 255:
        return "blau"
    if h < 300:
        return "violett"
    return "pink"


def dist(a, b):
    return math.sqrt(sum((a[i] - b[i]) ** 2 for i in range(3)))


def cluster_palette(colors, tol=22.0):
    """Gierige Zusammenfassung: Farben mit Abstand < tol gehören zu einer gemeinten Farbe (Mittelwert, gewichtet)."""
    cnt = Counter(colors)
    centers = []  # [sum_r, sum_g, sum_b, n]
    assign = {}
    for c, n in cnt.most_common():
        best, bd = None, tol
        for i, ce in enumerate(centers):
            m = (ce[0] / ce[3], ce[1] / ce[3], ce[2] / ce[3])
            d = dist(c, m)
            if d < bd:
                best, bd = i, d
        if best is None:
            centers.append([c[0] * n, c[1] * n, c[2] * n, n])
            best = len(centers) - 1
        else:
            ce = centers[best]
            ce[0] += c[0] * n
            ce[1] += c[1] * n
            ce[2] += c[2] * n
            ce[3] += n
        assign[c] = best
    pal = [(round(ce[0] / ce[3]), round(ce[1] / ce[3]), round(ce[2] / ce[3])) for ce in centers]
    return pal, assign, [ce[3] for ce in centers]


def components(points):
    """Zusammenhängende Teile (8er-Nachbarschaft) einer Punktmenge."""
    pts = set(points)
    out = []
    while pts:
        start = pts.pop()
        comp, stack = [start], [start]
        while stack:
            x, y = stack.pop()
            for dx, dy in N8:
                q = (x + dx, y + dy)
                if q in pts:
                    pts.remove(q)
                    comp.append(q)
                    stack.append(q)
        out.append(comp)
    return out


def hexc(c):
    return "#%02X%02X%02X" % tuple(c[:3])


def analyze(img, name="icon"):
    img = img.convert("RGBA")
    w, h = img.size
    px = img.load()
    solid = {(x, y) for x in range(w) for y in range(h) if px[x, y][3] >= 128}
    col = {p: px[p][:3] for p in solid}
    half = sum(1 for x in range(w) for y in range(h) if 0 < px[x, y][3] < 128)
    r = {"name": name, "size": [w, h], "pixel": len(solid)}

    # ---------- Teile: Hauptkörper und lose Funkeln ----------
    comps = sorted(components(solid), key=len, reverse=True)
    body = set(comps[0]) if comps else set()
    sparkle_comps = [c for c in comps[1:] if len(c) <= 40]
    other = [c for c in comps[1:] if len(c) > 40]
    for c in other:
        body |= set(c)

    # ---------- Palette ----------
    pal, assign, counts = cluster_palette([col[p] for p in solid])
    noise = [dist(col[p], pal[assign[col[p]]]) for p in solid]
    exact = len(set(col.values()))
    order = sorted(range(len(pal)), key=lambda i: -counts[i])
    main_pal = [i for i in order if counts[i] >= max(2, len(solid) * 0.004)]
    r["farben_exakt"] = exact
    r["farben_gemeint"] = len(main_pal)
    r["farben_selten"] = len(pal) - len(main_pal)
    r["rauschen_mittel"] = round(sum(noise) / max(1, len(noise)), 1)
    r["rauschen_max"] = round(max(noise) if noise else 0, 1)
    r["palette"] = [{"hex": hexc(pal[i]), "anteil": round(counts[i] / len(solid), 3), "familie": family(pal[i])}
                    for i in main_pal]

    # ---------- Materialien und Rampen ----------
    fam = {p: family(col[p]) for p in solid}
    famc = Counter(fam.values())
    r["materialien"] = {k: round(v / len(solid), 3) for k, v in famc.most_common()}
    ramps = {}
    groups = defaultdict(list)
    for i in main_pal:
        groups[family(pal[i])].append(pal[i])
    # Rampen-Familien: Rot+Dunkelrot, Gold+Orange+Creme, Grau+Weiß+Dunkelgrau gehören zusammen
    join = {"dunkelrot": "rot", "orange": "gold", "creme": "gold", "weiss": "grau", "dunkelgrau": "grau"}
    merged = defaultdict(list)
    for f, cs in groups.items():
        if f == "kontur":
            continue
        merged[join.get(f, f)] += cs
    for f, cs in merged.items():
        cs = sorted(set(cs), key=lum)
        if len(cs) < 2:
            continue
        hs = [hsv(c) for c in cs]
        steps = [round(lum(cs[i + 1]) - lum(cs[i]), 1) for i in range(len(cs) - 1)]
        dh = hs[-1][0] - hs[0][0]
        if dh > 180:
            dh -= 360
        if dh < -180:
            dh += 360
        ramps[f] = {"stufen": len(cs), "farben": [hexc(c) for c in cs],
                    "hell_dunkel": round(lum(cs[-1]) - lum(cs[0]), 1),
                    "schritt_mittel": round(sum(steps) / len(steps), 1),
                    "farbton_drift": round(dh, 1),
                    "saett_dunkel": round(hs[0][1], 2), "saett_hell": round(hs[-1][1], 2)}
    r["rampen"] = ramps

    # ---------- Kontur ----------
    border = [p for p in body if any((p[0] + dx, p[1] + dy) not in solid for dx, dy in N4)]
    dark_b = [p for p in border if lum(col[p]) < 45]
    light_b = [p for p in border if lum(col[p]) > 200]
    self_b = [p for p in border if 45 <= lum(col[p]) <= 200]
    r["rand_pixel"] = len(border)
    r["kontur_dunkel"] = round(len(dark_b) / max(1, len(border)), 3)
    r["kontur_licht"] = round(len(light_b) / max(1, len(border)), 3)
    r["kontur_offen"] = round(len(self_b) / max(1, len(border)), 3)
    # wo liegen die hellen Randpixel (Lichtkante)? Winkel vom Schwerpunkt
    cx = sum(p[0] for p in body) / max(1, len(body))
    cy = sum(p[1] for p in body) / max(1, len(body))

    def side(ps):
        c = Counter()
        for x, y in ps:
            a = math.degrees(math.atan2(y - cy, x - cx))
            c["oben" if -135 <= a < -45 else "rechts" if -45 <= a < 45 else "unten" if 45 <= a < 135 else "links"] += 1
        tot = sum(c.values()) or 1
        return {k: round(v / tot, 2) for k, v in c.items()}

    r["lichtkante_seiten"] = side(light_b)
    r["offene_kontur_seiten"] = side(self_b)
    # Dicke: wie viele dunkle Pixel liegen von einem dunklen Randpixel nach innen in Folge
    thick = []
    for (x, y) in dark_b:
        ox, oy = 0, 0
        for dx, dy in N4:
            if (x + dx, y + dy) not in solid:
                ox, oy = -dx, -dy
                break
        t, q = 1, (x + ox, y + oy)
        while q in body and lum(col[q]) < 45 and t < 4:
            t += 1
            q = (q[0] + ox, q[1] + oy)
        thick.append(t)
    tc = Counter(thick)
    r["kontur_dicke"] = {str(k): round(v / max(1, len(thick)), 2) for k, v in sorted(tc.items())}
    # Tönung der Kontur
    if dark_b:
        mr = sum(col[p][0] for p in dark_b) / len(dark_b)
        mg = sum(col[p][1] for p in dark_b) / len(dark_b)
        mb = sum(col[p][2] for p in dark_b) / len(dark_b)
        r["kontur_farbe"] = hexc((round(mr), round(mg), round(mb)))
        r["kontur_toenung"] = "warm" if mr > mb + 2 else "kuehl" if mb > mr + 2 else "neutral"
    # Konturfarbe je angrenzendem Material (Stein kühl, Gold warm, ...)
    tint = defaultdict(list)
    for p in dark_b:
        nb = [col[(p[0] + dx, p[1] + dy)] for dx, dy in N4 if (p[0] + dx, p[1] + dy) in body
              and lum(col[(p[0] + dx, p[1] + dy)]) >= 45]
        if nb:
            tint[join.get(family(max(nb, key=lum)), family(max(nb, key=lum)))].append(col[p])
    r["kontur_je_material"] = {f: hexc(tuple(round(sum(c[i] for c in cs) / len(cs)) for i in range(3)))
                               for f, cs in tint.items() if len(cs) >= 4}

    # Fase: die Reihe direkt innen an der dunklen Kontur, getrennt nach Seite (oben/links gegen unten/rechts)
    darkset = set(dark_b)
    bevel = defaultdict(list)
    for p in body:
        if p in darkset or lum(col[p]) < 45:
            continue
        for dx, dy, s in ((0, -1, "oben"), (-1, 0, "links"), (0, 1, "unten"), (1, 0, "rechts")):
            if (p[0] + dx, p[1] + dy) in darkset:
                bevel[s].append(lum(col[p]))
    r["fase_helligkeit"] = {s: round(sum(v) / len(v), 1) for s, v in bevel.items() if v}
    if bevel.get("oben") and bevel.get("unten"):
        r["fase_oben_minus_unten"] = round(sum(bevel["oben"]) / len(bevel["oben"])
                                           - sum(bevel["unten"]) / len(bevel["unten"]), 1)
    if bevel.get("links") and bevel.get("rechts"):
        r["fase_links_minus_rechts"] = round(sum(bevel["links"]) / len(bevel["links"])
                                             - sum(bevel["rechts"]) / len(bevel["rechts"]), 1)

    # ---------- Innenlinien ----------
    inner_dark = [p for p in body if p not in border and lum(col[p]) < 60]
    r["innenlinien_anteil"] = round(len(inner_dark) / max(1, len(body)), 3)
    if inner_dark:
        r["innenlinien_hell"] = round(sum(lum(col[p]) for p in inner_dark) / len(inner_dark), 1)

    # ---------- Licht ----------
    L = {p: lum(col[p]) for p in body}
    tot = sum(L.values()) or 1
    lx = sum(p[0] * L[p] for p in body) / tot
    ly = sum(p[1] * L[p] for p in body) / tot
    bw = max(p[0] for p in body) - min(p[0] for p in body) + 1
    bh = max(p[1] for p in body) - min(p[1] for p in body) + 1
    r["licht_versatz"] = [round((lx - cx) / bw, 3), round((ly - cy) / bh, 3)]  # negativ = links / oben
    top = [L[p] for p in body if p[1] < cy]
    bot = [L[p] for p in body if p[1] >= cy]
    lef = [L[p] for p in body if p[0] < cx]
    rig = [L[p] for p in body if p[0] >= cx]
    r["oben_minus_unten"] = round(sum(top) / max(1, len(top)) - sum(bot) / max(1, len(bot)), 1)
    r["links_minus_rechts"] = round(sum(lef) / max(1, len(lef)) - sum(rig) / max(1, len(rig)), 1)
    r["helligkeit"] = {"min": round(min(L.values()), 1), "max": round(max(L.values()), 1),
                       "mittel": round(tot / len(body), 1),
                       "std": round(math.sqrt(sum((v - tot / len(body)) ** 2 for v in L.values()) / len(body)), 1)}
    # Glanz: sehr helle Pixel, die heller als ihre Nachbarn im Mittel sind
    gloss = [p for p in body if L[p] > 215 and hsv(col[p])[1] < 0.45]
    gcomps = components(gloss)
    r["glanz_pixel"] = len(gloss)
    r["glanz_anteil"] = round(len(gloss) / max(1, len(body)), 3)
    r["glanz_flecken"] = len(gcomps)
    r["glanz_fleck_groesse"] = dict(sorted(Counter(min(len(c), 6) for c in gcomps).items()))
    r["glanz_seiten"] = side(gloss)
    # Glanz oben links innerhalb seiner Fläche? Anteil der Glanzflecken, deren Nachbarn rechts/unten dunkler sind
    ul = 0
    for c in gcomps:
        ext = [(x + 1, y + 1) for x, y in c if (x + 1, y + 1) in body and (x + 1, y + 1) not in gloss]
        exu = [(x - 1, y - 1) for x, y in c if (x - 1, y - 1) in body and (x - 1, y - 1) not in gloss]
        if ext and exu:
            if sum(L[q] for q in ext) / len(ext) < sum(L[q] for q in exu) / len(exu):
                ul += 1
    r["glanz_vor_dunkel_unten_rechts"] = round(ul / max(1, len(gcomps)), 2)

    # ---------- Funkeln ----------
    sp = []
    for c in sparkle_comps:
        xs = [p[0] for p in c]
        ys = [p[1] for p in c]
        sw, sh = max(xs) - min(xs) + 1, max(ys) - min(ys) + 1
        brightest = max(c, key=lambda p: lum(col[p]))
        mx, my = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
        cross = sum(1 for p in c if abs(p[0] - mx) < 1 or abs(p[1] - my) < 1) / len(c)
        sp.append({"pixel": len(c), "breite": sw, "hoehe": sh, "kreuz": round(cross, 2),
                   "kern": hexc(col[brightest]), "kern_mitte": abs(brightest[0] - mx) <= 1 and abs(brightest[1] - my) <= 1,
                   "spitzen": hexc(min(c, key=lambda p: lum(col[p])) and col[min(c, key=lambda p: lum(col[p]))])})
    r["funkeln"] = sp

    # ---------- Dichte, Flecken, Einzelpixel ----------
    r["fuellgrad_bbox"] = round(len(body) / (bw * bh), 3)
    q = {p: assign[col[p]] for p in solid}
    hard = 0
    pairs = 0
    for (x, y) in body:
        for dx, dy in ((1, 0), (0, 1)):
            nb = (x + dx, y + dy)
            if nb in body:
                pairs += 1
                if abs(L[(x, y)] - L[nb]) > 40 or dist(col[(x, y)], col[nb]) > 70:
                    hard += 1
    r["detaildichte"] = round(hard / max(1, pairs), 3)
    patches = []
    seen = set()
    for p in body:
        if p in seen:
            continue
        comp, stack = [p], [p]
        seen.add(p)
        while stack:
            a = stack.pop()
            for dx, dy in N4:
                b = (a[0] + dx, a[1] + dy)
                if b in body and b not in seen and q[b] == q[p]:
                    seen.add(b)
                    comp.append(b)
                    stack.append(b)
        patches.append(comp)
    sizes = [len(c) for c in patches]
    r["flecken"] = len(patches)
    r["fleck_mittel"] = round(sum(sizes) / max(1, len(sizes)), 1)
    singles = [c[0] for c in patches if len(c) == 1]
    roles = Counter()
    for p in singles:
        nbL = [L[(p[0] + dx, p[1] + dy)] for dx, dy in N4 if (p[0] + dx, p[1] + dy) in body]
        if not nbL:
            continue
        m = sum(nbL) / len(nbL)
        if L[p] > m + 35:
            roles["glanz"] += 1
        elif L[p] < m - 35:
            roles["akzent_dunkel"] += 1
        elif p in border:
            roles["kante"] += 1
        else:
            roles["uebergang"] += 1
    r["einzelpixel"] = len(singles)
    r["einzelpixel_anteil"] = round(len(singles) / max(1, len(body)), 3)
    r["einzelpixel_rolle"] = dict(roles)

    # ---------- Symmetrie, Dithering ----------
    minx, maxx = min(p[0] for p in body), max(p[0] for p in body)
    mirror = sum(1 for (x, y) in body if (minx + maxx - x, y) in body) / max(1, len(body))
    cm = sum(1 for (x, y) in body if (minx + maxx - x, y) in body and dist(col[(x, y)], col[(minx + maxx - x, y)]) < 40)
    r["symmetrie_form"] = round(mirror, 2)
    r["symmetrie_farbe"] = round(cm / max(1, len(body)), 2)
    checker = 0
    for (x, y) in body:
        if all(n in body for n in ((x + 1, y), (x, y + 1), (x + 1, y + 1))):
            a, b, c2, d = q[(x, y)], q[(x + 1, y)], q[(x, y + 1)], q[(x + 1, y + 1)]
            if a == d and b == c2 and a != b:
                checker += 1
    r["dithering"] = round(checker / max(1, len(body)), 3)
    r["halbtransparent"] = half
    return r, {"pal": pal, "assign": assign, "fam": fam, "border": (dark_b, light_b, self_b), "gloss": gloss,
               "inner": inner_dark, "sparkles": sparkle_comps, "singles": singles, "body": body}


def maps(img, r, aux, z=10):
    """Bildtafel: Original · gemeinte Palette · Materialien · Kontur (dunkel/Licht/offen) · Glanz+Einzelpixel ·
    Helligkeit."""
    img = img.convert("RGBA")
    w, h = img.size
    panels = []
    bg = (34, 30, 40, 255)

    def panel(fn):
        p = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        pp = p.load()
        for x in range(w):
            for y in range(h):
                if img.getpixel((x, y))[3] >= 128:
                    pp[x, y] = fn((x, y), img.getpixel((x, y))[:3]) + (255,)
        return p

    pal, assign = aux["pal"], aux["assign"]
    dark_b, light_b, self_b = (set(s) for s in aux["border"])
    gloss, singles, inner = set(aux["gloss"]), set(aux["singles"]), set(aux["inner"])
    panels.append(("Original", img))
    panels.append(("Palette (gemeint)", panel(lambda p, c: pal[assign[c]])))
    panels.append(("Materialien", panel(lambda p, c: FAMILY_COLOR[family(c)])))

    def kontur(p, c):
        if p in dark_b:
            return (255, 60, 60)
        if p in light_b:
            return (255, 245, 150)
        if p in self_b:
            return (60, 200, 255)
        if p in inner:
            return (200, 60, 200)
        g = int(lum(c) * 0.25)
        return (g, g, g)

    panels.append(("Kontur rot · Lichtkante gelb · offen blau · Innenlinie lila", panel(kontur)))

    def glanz(p, c):
        if p in gloss:
            return (255, 255, 255)
        if p in singles:
            return (255, 120, 0)
        g = int(lum(c) * 0.3)
        return (g, g, g)

    panels.append(("Glanz weiß · Einzelpixel orange", panel(glanz)))
    panels.append(("Helligkeit", panel(lambda p, c: (int(lum(c)),) * 3)))
    pw, ph = w * z, h * z
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
    except OSError:
        font = ImageFont.load_default()
    out = Image.new("RGBA", (len(panels) * (pw + 12) + 12, ph + 40), bg)
    d = ImageDraw.Draw(out)
    for i, (title, p) in enumerate(panels):
        x0 = 12 + i * (pw + 12)
        d.text((x0, 6), title if len(title) < pw // 7 else title[: pw // 7 - 1] + "…", font=font, fill=(220, 214, 230))
        out.alpha_composite(p.resize((pw, ph), Image.NEAREST), (x0, 30))
    return out


def report(results):
    """ANALYSE.md: Zahlen je Icon und was sie bedeuten."""
    def avg(key):
        v = [r[key] for r in results if isinstance(r.get(key), (int, float))]
        return round(sum(v) / len(v), 3) if v else 0

    lines = ["# Juwelenshop-Icons: Pixel-Analyse (gemessen)", "",
             "Erzeugt von `tools/icon_db/analyze_icons.py` aus den 10 Grafiken in `tools/assets/jewelshop/art_*.png`. "
             "Bildtafeln je Icon: `maps_<name>.png` (Original, gemeinte Palette, Materialien, Kontur, Glanz, Helligkeit). "
             "Die Deutung (warum die Pixel so sitzen) steht in `STIL_JUWELEN.md`.", "",
             "## Mittelwerte über alle 10", "",
             "| Messwert | Mittel | Bedeutung |", "|---|---|---|",
             "| Farben exakt / gemeint | %s / %s | fast jeder Pixel hat seine eigene Farbe, gemeint sind wenige |"
             % (avg("farben_exakt"), avg("farben_gemeint")),
             "| Farbrauschen (RGB-Abstand zur gemeinten Farbe) | %s | leichtes Rauschen, unsichtbar als Muster, macht die Flächen „gemalt“ |" % avg("rauschen_mittel"),
             "| Rand: dunkel / Lichtkante / offen | %s / %s / %s | Kontur ist selektiv |" % (avg("kontur_dunkel"), avg("kontur_licht"), avg("kontur_offen")),
             "| Innenlinien-Anteil | %s | dunkle Linien trennen Teile |" % avg("innenlinien_anteil"),
             "| Glanz-Anteil | %s | so viel der Fläche ist Glanz |" % avg("glanz_anteil"),
             "| Detaildichte (harte Wechsel je Nachbarpaar) | %s | |" % avg("detaildichte"),
             "| Füllgrad der Bounding-Box | %s | |" % avg("fuellgrad_bbox"),
             "| mittlere Fleckgröße (gleiche gemeinte Farbe) | %s px | |" % avg("fleck_mittel"),
             "| Einzelpixel-Anteil | %s | |" % avg("einzelpixel_anteil"),
             "| Symmetrie Form / Farbe | %s / %s | |" % (avg("symmetrie_form"), avg("symmetrie_farbe")),
             "| Dithering | %s | |" % avg("dithering"), ""]
    lines += ["## Je Icon", "", "| Icon | Größe | Pixel | Farben exakt/gemeint | Rauschen | Kontur d/l/o | Dicke 1px | "
              "Innenl. | Glanz | Detail | Fleck | Einzelpx | Sym. Form/Farbe | Licht oben-unten / links-rechts | Funkeln |",
              "|" + "---|" * 15]
    for r in results:
        lines.append("| %s | %dx%d | %d | %d/%d | %.1f | %.2f/%.2f/%.2f | %s | %.3f | %.3f | %.3f | %.1f | %.3f | %.2f/%.2f | %+.0f / %+.0f | %d |" % (
            r["name"], r["size"][0], r["size"][1], r["pixel"], r["farben_exakt"], r["farben_gemeint"],
            r["rauschen_mittel"], r["kontur_dunkel"], r["kontur_licht"], r["kontur_offen"],
            r["kontur_dicke"].get("1", 0), r["innenlinien_anteil"], r["glanz_anteil"], r["detaildichte"],
            r["fleck_mittel"], r["einzelpixel_anteil"], r["symmetrie_form"], r["symmetrie_farbe"],
            r["oben_minus_unten"], r["links_minus_rechts"], len(r["funkeln"])))
    lines += ["", "## Rampen je Icon und Material (dunkel -> hell)", ""]
    for r in results:
        lines.append("**%s** · Kontur %s (%s), je Material: %s" % (
            r["name"], r.get("kontur_farbe", "-"), r.get("kontur_toenung", "-"),
            ", ".join("%s %s" % (k, v) for k, v in r["kontur_je_material"].items()) or "-"))
        lines.append("")
        lines.append("| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |")
        lines.append("|---|---|---|---|---|---|---|")
        for f, rp in sorted(r["rampen"].items(), key=lambda kv: -kv[1]["stufen"]):
            lines.append("| %s | %d | %s | %.0f | %.0f | %+.0f° | %.2f -> %.2f |" % (
                f, rp["stufen"], " ".join("`%s`" % c for c in rp["farben"]), rp["hell_dunkel"], rp["schritt_mittel"],
                rp["farbton_drift"], rp["saett_dunkel"], rp["saett_hell"]))
        lines.append("")
        if r["funkeln"]:
            lines.append("Funkeln: " + ", ".join("%dx%d (%d px, Kern %s%s)" % (
                s["breite"], s["hoehe"], s["pixel"], s["kern"], " mittig" if s["kern_mitte"] else "") for s in r["funkeln"]))
            lines.append("")
        lines.append("Einzelpixel-Rollen: %s · Glanz-Flecken nach Größe: %s · Glanz liegt vor Dunkel unten rechts: %s"
                     % (r["einzelpixel_rolle"], r["glanz_fleck_groesse"], r["glanz_vor_dunkel_unten_rechts"]))
        lines.append("")
    return "\n".join(lines) + "\n"


# Referenz-Sätze: Name -> (Bild-Ordner, Ausgabe-Ordner, Icon-Namen oder None für alle art_*.png)
SAETZE = {
    "juwelen": (REF, OUT, NAMES),
    # Bogen des Besitzers („So sollen unsere Icons aussehen“), mit tools/extract_gpt_icons.py ausgeschnitten
    "gpt": (os.path.join(TOOLS, "assets", "gpt_icons"), os.path.join(HERE, "gpt"), None),
}


def build(satz):
    ref, out, names = SAETZE[satz]
    if names is None:
        names = sorted(f[4:-4] for f in os.listdir(ref) if f.startswith("art_") and f.endswith(".png"))
    os.makedirs(out, exist_ok=True)
    results = []
    sheet = []
    for n in names:
        img = Image.open(os.path.join(ref, "art_%s.png" % n)).convert("RGBA")
        r, aux = analyze(img, n)
        results.append(r)
        m = maps(img, r, aux)
        if satz == "juwelen":
            m.save(os.path.join(out, "maps_%s.png" % n))
        sheet.append(m)
    with open(os.path.join(out, "analyse.json"), "w", encoding="utf-8") as f:
        json.dump(results, f, ensure_ascii=False, indent=1)
    with open(os.path.join(out, "ANALYSE.md"), "w", encoding="utf-8") as f:
        f.write(report(results))
    if satz == "juwelen":
        W = max(m.width for m in sheet)
        H = sum(m.height for m in sheet)
        ov = Image.new("RGBA", (W, H), (34, 30, 40, 255))
        y = 0
        for m in sheet:
            ov.alpha_composite(m, (0, y))
            y += m.height
        ov.save(os.path.join(out, "uebersicht.png"))
    print("analysiert:", len(results), "->", out)


def main(argv):
    if argv and argv[0] == "--satz":
        build(argv[1])
        return
    if argv:
        for f in argv:
            r, _ = analyze(Image.open(f), os.path.basename(f))
            print(json.dumps(r, ensure_ascii=False, indent=1))
        return
    for satz in SAETZE:
        build(satz)


if __name__ == "__main__":
    main(sys.argv[1:])
