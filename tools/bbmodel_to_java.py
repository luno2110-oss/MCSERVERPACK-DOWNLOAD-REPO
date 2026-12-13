"""Blockbench-Datei (.bbmodel, Format java_block oder free, nur Würfel) in ein Java-Item-Modell (JSON) plus Textur
(PNG) umwandeln. Drehungen: beliebiger Winkel und mehrere Achsen je Würfel (ab Minecraft 1.21.11, Kisten V5).
Ragt das Modell über -16..32 hinaus, wird es um (8, 0, 8) so weit verkleinert, dass es passt (Faktor in der Ausgabe).

Aufruf: python3 tools/bbmodel_to_java.py <datei.bbmodel> <ziel-ordner> <name> [display-vorlage.bbmodel]
Ergebnis: <ziel>/<name>.json und <ziel>/<name>.png. Die Textur-Referenz im Modell ist "kuby:item/crate/<name>".
"""
import base64
import json
import math
import os
import sys

AXES = ("x", "y", "z")


def _mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def _app(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def _euler(deg):
    """Drehung wie Blockbench und Minecraft 1.21.11 (x, y, z in Grad): R = Rx · Ry · Rz."""
    x, y, z = (math.radians(a) for a in deg)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
    ry = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
    rz = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]
    return _mul(_mul(rx, ry), rz)


def _angles(r):
    """Gegenstück zu _euler: Winkel (x, y, z) in Grad aus der Matrix."""
    b = math.asin(max(-1.0, min(1.0, r[0][2])))
    if abs(r[0][2]) < 0.99999:
        a = math.atan2(-r[1][2], r[2][2])
        c = math.atan2(-r[0][1], r[0][0])
    else:
        a, c = math.atan2(r[2][1], r[1][1]), 0.0
    return [round(math.degrees(v), 4) for v in (a, b, c)]


def convert(src, out_dir, name, display_from=None, keep=None, k_fixed=None, tex_name=None):
    """keep: nur diese Würfel (UUIDs, für bewegliche Teile, tools/build_crate_rigs.py); k_fixed: Verkleinerung des
    ganzen Modells (alle Teile gleich); tex_name: gemeinsame Textur der Teile."""
    tex_name = tex_name or name
    with open(src, encoding="utf-8") as fh:
        d = json.load(fh)
    res = d.get("resolution", {"width": 16, "height": 16})
    tw, th = res.get("width", 16), res.get("height", 16)
    tex = d["textures"][0]
    os.makedirs(out_dir, exist_ok=True)
    raw = tex["source"].split(",", 1)[1]
    with open(os.path.join(out_dir, tex_name + ".png"), "wb") as fh:
        fh.write(base64.b64decode(raw))
    els = []
    lo, hi = 99.0, -99.0
    # Format „free“ (Besitzer 13.12.: rot-goldene und lila Kiste „komplett fehlerhaft“): Blockbench legt die Mitte auf
    # 0, Java auf 8. Ohne Verschiebung stand die Kiste einen halben Block versetzt auf der Block-Ecke. Dazu den
    # unsichtbaren Würfel der Gruppe „hitbox“ weglassen (gab im Spiel Streifen).
    off = (8.0, 0.0, 8.0) if d.get("meta", {}).get("model_format") == "free" else (0.0, 0.0, 0.0)
    skip = set()
    # Gedrehte Gruppen (Kisten V5: Drachenflügel, Zahnräder, Lilien) gibt es im Java-Format nicht: ihre Drehung wird in
    # jeden Würfel eingerechnet (Würfel verschoben, Drehung um mehrere Achsen). Versteckte Gruppen fallen weg.
    ident = ([[1, 0, 0], [0, 1, 0], [0, 0, 1]], [0.0, 0.0, 0.0])
    place = {}

    def collect(node, inside, m=ident):
        if isinstance(node, str):
            if inside:
                skip.add(node)
            place[node] = m
            return
        hb = inside or node.get("name", "").lower() == "hitbox" or node.get("visibility") is False
        rot = node.get("rotation", [0, 0, 0])
        if any(abs(a) > 1e-6 for a in rot):
            o = node.get("origin", [0, 0, 0])
            g = _euler(rot)
            go = _app(g, o)
            gt = [o[i] - go[i] for i in range(3)]          # p -> G p + gt (Drehung um o)
            pr, pt = m
            m = (_mul(pr, g), [a + b for a, b in zip(_app(pr, gt), pt)])
        for ch in node.get("children", []):
            collect(ch, hb, m)

    for n in d.get("outliner", []):
        collect(n, False)
    # Über 32 hoch oder 24 zur Seite (Sakura V5: 33,4 hoch): gleichmäßig um (8, 0, 8) verkleinern, sonst lehnt Java ab
    k = 1.0
    # Gruppen-Drehung einrechnen: Würfel um d verschieben, Drehung R' = Gruppe · Würfel
    baked = {}
    for e in d["elements"]:
        m = place.get(e.get("uuid"), ident)
        oe = e.get("origin", [0, 8, 0] if any(off) else [8, 8, 8])
        re_ = _euler(e.get("rotation", [0, 0, 0]))
        if m is ident:
            baked[e.get("uuid")] = (e["from"], e["to"], oe, e.get("rotation", [0, 0, 0]))
            continue
        r2 = _mul(m[0], re_)
        reo = _app(re_, oe)
        c = [a + b for a, b in zip(_app(m[0], [oe[i] - reo[i] for i in range(3)]), m[1])]
        r2o = _app(r2, oe)
        dd = [c[i] + r2o[i] - oe[i] for i in range(3)]
        baked[e.get("uuid")] = ([e["from"][i] + dd[i] for i in range(3)], [e["to"][i] + dd[i] for i in range(3)],
                                [oe[i] + dd[i] for i in range(3)], _angles(r2))
    for e in d["elements"]:
        if e.get("uuid") in skip:
            continue
        for v in baked[e.get("uuid")][:2]:
            for i in range(3):
                r = v[i] + off[i] - (0 if i == 1 else 8)
                lim = (31.9 if r > 0 else 15.9) if i == 1 else 23.9
                if abs(r) > lim:
                    k = min(k, lim / abs(r))

    if k_fixed is not None:
        k = k_fixed

    def sc(v):
        return [round((x + off[i] - (0 if i == 1 else 8)) * k + (0 if i == 1 else 8), 4) for i, x in enumerate(v)]
    for e in d["elements"]:
        if e.get("type", "cube") != "cube" or e.get("visibility") is False or e.get("uuid") in skip:
            continue
        if keep is not None and e.get("uuid") not in keep:
            continue
        bf, bt, bo, rot = baked[e.get("uuid")]
        frm = sc(bf)
        to = sc(bt)
        lo, hi = min(lo, *frm, *to), max(hi, *frm, *to)
        el = {"from": frm, "to": to, "faces": {}}
        nz = [(i, a) for i, a in enumerate(rot) if abs(a) > 1e-4]
        origin = sc(bo)
        if len(nz) > 1:
            # 1.21.11: mehrere Achsen als x/y/z in einem Eintrag
            el["rotation"] = {"x": rot[0], "y": rot[1], "z": rot[2], "origin": origin}
        elif nz:
            i, a = nz[0]
            el["rotation"] = {"angle": a, "axis": AXES[i], "origin": origin}
        for face, f in e.get("faces", {}).items():
            if f.get("texture") is None:
                continue
            u = f["uv"]
            fj = {"uv": [round(u[0] * 16 / tw, 4), round(u[1] * 16 / th, 4), round(u[2] * 16 / tw, 4), round(u[3] * 16 / th, 4)],
                  "texture": "#0"}
            if f.get("rotation"):
                fj["rotation"] = f["rotation"]
            el["faces"][face] = fj
        if el["faces"]:
            els.append(el)
    if lo < -16 or hi > 32:
        raise ValueError("%s: Würfel außerhalb -16..32 (%.1f..%.1f), Java lehnt das Modell ab" % (src, lo, hi))
    model = {"texture_size": [tw, th], "textures": {"0": "kuby:item/crate/" + tex_name, "particle": "kuby:item/crate/" + tex_name},
             "elements": els}
    disp = d.get("display") if keep is None else None
    if not disp and display_from:
        with open(display_from, encoding="utf-8") as fh:
            disp = json.load(fh).get("display")
    if disp and keep is None:
        model["display"] = {k: {kk: vv for kk, vv in v.items() if kk in ("rotation", "translation", "scale")} for k, v in disp.items()}
    with open(os.path.join(out_dir, name + ".json"), "w", encoding="utf-8") as fh:
        json.dump(model, fh, separators=(",", ":"))
    return len(els), (lo, hi), round(k, 4)


if __name__ == "__main__":
    print(convert(sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4] if len(sys.argv) > 4 else None))
