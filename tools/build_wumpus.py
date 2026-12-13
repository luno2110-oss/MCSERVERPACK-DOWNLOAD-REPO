#!/usr/bin/env python3
"""Discord-Statue: Wumpus als Item-Modell aus Quadern (kuby:deco/wumpus), nach der Referenz (Aufnahme 06.52.59 aus
„Referenzen2“): großer Kopf mit Ohren, leicht zur Seite geneigt, Gesicht mit schwarzen Augen und heller Schnauze,
Körper mit hellem Bauch, ein Arm seitlich ausgestreckt, der andere hängt, zwei kurze Beine. Knapp ein Block hoch.

Koordinaten in Modell-Einheiten (16 = 1 Block), Füße bei y = 0, Mitte x = z = 8. Vorne = Norden (kleines z), wie bei
den Hüten: das ItemDisplay dreht um 180 Grad, die Vorderseite zeigt dann in Blickrichtung der Anzeige.

Textur 32 x 32 (1 Texel = 1/2 UV-Einheit): Gesicht, Bauch und Ohr-Innenseite als Bilder, sonst Farbfelder.
Aufruf: python3 tools/build_wumpus.py [<pack>] [<vorschau.png>]
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = 32

BASE = "7B8FE2"       # Fell
SIDE = "6E80D6"       # etwas dunkler (Beine, Unterseiten)
LIGHT = "B9C3EE"      # Schnauze, Bauch, Ohr innen
DARK = "4E5BB8"       # Nasenlöcher, Rand der Schnauze
EYE = "17181F"


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


class Atlas:
    """Textur mit Bildern (Gesicht usw.) und einfarbigen Feldern; uv() gibt UV in 0..16 zurück."""

    def __init__(self):
        self.img = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))
        self.spots = {}
        self.x, self.y, self.row_h = 0, 0, 0

    def add(self, name, rows, palette):
        h, w = len(rows), len(rows[0])
        if self.x + w > TEX:
            self.x, self.y, self.row_h = 0, self.y + self.row_h, 0
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                self.img.putpixel((self.x + i, self.y + j), rgb(palette[ch]))
        self.spots[name] = (self.x, self.y, w, h)
        self.x += w
        self.row_h = max(self.row_h, h)

    def solid(self, name, color):
        self.add(name, ["cc", "cc"], {"c": color})

    def uv(self, name, mirror=False):
        x, y, w, h = self.spots[name]
        k = 16 / TEX
        if name.startswith("solid:"):
            # Mitte des Feldes, damit beim Filtern nichts Fremdes hineinläuft
            return [(x + 0.5) * k, (y + 0.5) * k, (x + 1.5) * k, (y + 1.5) * k]
        u0, u1 = x * k, (x + w) * k
        return [u1, y * k, u0, (y + h) * k] if mirror else [u0, y * k, u1, (y + h) * k]


def atlas():
    a = Atlas()
    pal = {".": BASE, "l": LIGHT, "d": DARK, "e": EYE}
    # Gesicht 12 x 7 (Vorderseite des Kopfes): Augen schwarz, Schnauze hell mit Nasenlöchern
    a.add("face", [
        "............",
        "..e......e..",
        "..e......e..",
        "...llllll...",
        "...ldlldl...",
        "....llll....",
        "............",
    ], pal)
    # Bauch 6 x 5 (Vorderseite des Körpers)
    a.add("belly", [
        "......",
        ".llll.",
        ".llll.",
        "..ll..",
        "......",
    ], pal)
    # Ohr innen 3 x 5
    a.add("ear", [
        "...",
        ".l.",
        ".l.",
        ".l.",
        "...",
    ], pal)
    for name, col in (("base", BASE), ("side", SIDE), ("light", LIGHT)):
        a.solid("solid:" + name, col)
    return a


class Model:
    def __init__(self, at):
        self.at = at
        self.elements = []

    def box(self, f, t, color="base", front=None, rot=None, front_mirror=False):
        fs = {}
        for d in ("north", "south", "east", "west", "up", "down"):
            name = "solid:" + (color if d != "down" else "side")
            uv = self.at.uv(name)
            if d == "north" and front:
                uv = self.at.uv(front, front_mirror)
            fs[d] = {"texture": "#t", "uv": [round(v, 4) for v in uv]}
        el = {"from": [round(v, 3) for v in f], "to": [round(v, 3) for v in t], "faces": fs}
        if rot:
            axis, angle, origin = rot
            el["rotation"] = {"axis": axis, "angle": angle, "origin": list(origin)}
        self.elements.append(el)


def model(at):
    m = Model(at)
    head_rot = ("z", 22.5, (8, 7.5, 8))
    # Beine
    m.box((5.75, 0, 7.25), (7.25, 3, 8.75), "side")
    m.box((8.75, 0, 7.25), (10.25, 3, 8.75), "side")
    # Körper mit Bauch
    m.box((5, 3, 6), (11, 7.5, 10), "base", front="belly")
    # Arm rechts (vom Betrachter; Modell-x klein, die Anzeige spiegelt): hängt herunter
    m.box((3, 3.5, 7), (5, 7.5, 9), "base")
    # Arm links (vom Betrachter): winkt seitlich, leicht nach unten
    m.box((11, 5.5, 7), (15, 7.5, 9), "base", rot=("z", -22.5, (11, 6.5, 8)))
    # Kopf, Gesicht vorne (Norden), zur Seite geneigt
    m.box((2, 7.5, 4.5), (14, 14.5, 11.5), "base", front="face", rot=head_rot)
    # Ohren mit heller Innenseite
    m.box((-1, 9, 6), (2, 14, 9), "base", front="ear", rot=head_rot)
    m.box((14, 9, 6), (17, 14, 9), "base", front="ear", rot=head_rot, front_mirror=True)
    return {
        "textures": {"t": "kuby:item/deco/wumpus", "particle": "kuby:item/deco/wumpus"},
        "elements": m.elements,
        "display": {"fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}},
    }


# Wumpus des Besitzers (Kuby_Models.zip, Blockbench): wird bevorzugt, sonst der gezeichnete aus Quadern
BBMODEL = os.path.join(HERE, "assets", "kuby_models", "wumpus.bbmodel")


def model_bb():
    """Wumpus aus dem Blockbench-Modell (Grundhaltung, ohne Animation): Füße auf y = 0, Mitte x = 8, z ≈ 8,
    Gesicht nach Norden. Gibt (Textur, Modell)."""
    sys.path.insert(0, HERE)
    import bbmodel_import as bi
    bb = bi.load(BBMODEL)
    tex = bi.textures(bb)[0][1]
    els, _err = bi.elements(bb, offset=(8, 0, 7.3), tex_keys=["#t"], max_err=0.5)
    return tex, {
        "textures": {"t": "kuby:item/deco/wumpus", "particle": "kuby:item/deco/wumpus"},
        "elements": els,
        "display": {"fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}},
    }


# =====================================================================================================================
# Animation (13.12.2026, Besitzer: „Die animation vom Wumpus NPC fehlt“). Das Blockbench-Modell hat eine Animation
# (Arme, Beine, Kopf, Ohren, Augen, Nase, Deko über dem Kopf). Item-Modelle können sich nicht bewegen, darum wird der
# Wumpus in Teile zerlegt: je Knochen mit Keyframes ein eigenes Item-Modell (kuby:deco/wumpus_<teil>), unbewegte
# Knochen hängen am nächsten bewegten Vorfahren, der Rest bildet den Körper. Die Teile behalten die Lage aus dem
# Gesamtmodell (gleiche Koordinaten), das Plugin dreht und verschiebt jedes Teil mit einer Matrix
# (service/WumpusRig.java). Knochen und Keyframes landen als JSON in den Plugin-Ressourcen (deco/wumpus_rig.json).
#
# Regeln wie in Blockbench (an Wumpus geprüft: so tritt das linke Bein 14 bis 27 Grad aus, statt sich zu überschlagen):
#   Knochen-Drehung = Euler ZYX aus (Ruhe-Drehung + Keyframe), nicht vorzeichen-gedreht
#   Knochen-Matrix  = Eltern · T(Ursprung + Verschiebung) · R · T(-Ursprung)
#   Teil-Matrix     = S · Knochen(t) · Knochen(Ruhe)^-1 · S^-1,  S(p) = (p + OFFSET - 8) / 16  (Anzeige-Raum)
# Zur Kontrolle stehen Teil-Matrizen für drei Zeitpunkte im JSON („check“); der Selbsttest rechnet sie in Java nach.
# =====================================================================================================================
OFFSET = (8, 0, 7.3)
RIG_OUT = os.path.join(os.path.dirname(HERE), "KubyCore-v2.0.14", "KubyPlugins", "src", "main", "resources", "deco",
                       "wumpus_rig.json")
CHECK_TIMES = (0.6, 1.5, 2.9)


def _slug(name):
    s = "".join(ch if ch.isalnum() else "_" for ch in name.lower()).strip("_")
    return s or "teil"


def rig_bones(bb):
    """Knochen in Outliner-Reihenfolge (Eltern vor Kindern) und Teil je Element-UUID (Index des nächsten bewegten
    Knochens, -1 = Körper). Keyframes: [Zeit, x, y, z, Interpolation], nach Zeit sortiert."""
    gdata = {g["uuid"]: g for g in bb.get("groups", []) if isinstance(g, dict)}
    anims = bb.get("animations") or []
    animators = anims[0].get("animators", {}) if anims else {}

    def keys(uuid, channel):
        out = []
        for k in (animators.get(uuid) or {}).get("keyframes", []):
            if k.get("channel") != channel:
                continue
            dp = (k.get("data_points") or [{}])[0]
            v = []
            for a in "xyz":
                try:
                    v.append(round(float(dp.get(a, 0) or 0), 5))
                except (TypeError, ValueError):   # Molang-Ausdrücke kann das Plugin nicht: 0
                    v.append(0.0)
            out.append([round(float(k.get("time", 0)), 5)] + v + [k.get("interpolation", "linear")])
        out.sort(key=lambda r: r[0])
        return out

    bones, owner = [], {}

    def walk(node, parent, part):
        if isinstance(node, str):
            owner[node] = part
            return
        g = dict(gdata.get(node.get("uuid"), {}))
        for k in ("name", "origin", "rotation"):
            if k in node and k not in g:
                g[k] = node[k]
        i = len(bones)
        rot, pos = keys(node.get("uuid"), "rotation"), keys(node.get("uuid"), "position")
        bones.append({"name": g.get("name", "?"), "parent": parent,
                      "origin": [float(x) for x in g.get("origin", [0, 0, 0])],
                      "rotation": [float(x) for x in g.get("rotation", [0, 0, 0])], "rot": rot, "pos": pos})
        mine = i if (rot or pos) else part
        for c in node.get("children", []):
            walk(c, i, mine)

    for n in bb.get("outliner", []):
        walk(n, -1, -1)
    return bones, owner


def _value(keys, t):
    """Wert eines Kanals zur Zeit t (linear oder Catmull-Rom wie in Blockbench, vor dem ersten/nach dem letzten
    Keyframe gehalten)."""
    if not keys:
        return [0.0, 0.0, 0.0]
    if t <= keys[0][0]:
        return list(keys[0][1:4])
    if t >= keys[-1][0]:
        return list(keys[-1][1:4])
    i = 0
    while i < len(keys) - 2 and t > keys[i + 1][0]:
        i += 1
    a, b = keys[i], keys[i + 1]
    w = (t - a[0]) / (b[0] - a[0]) if b[0] > a[0] else 0.0
    if a[4] == "step":
        return list(a[1:4])
    if a[4] == "catmullrom" or b[4] == "catmullrom":
        p0 = keys[i - 1] if i > 0 else a
        p3 = keys[i + 2] if i + 2 < len(keys) else b
        out = []
        for j in (1, 2, 3):
            v0, v1 = (b[j] - p0[j]) * 0.5, (p3[j] - a[j]) * 0.5
            w2, w3 = w * w, w * w * w
            out.append((2 * a[j] - 2 * b[j] + v0 + v1) * w3 + (-3 * a[j] + 3 * b[j] - 2 * v0 - v1) * w2 + v0 * w + a[j])
        return out
    return [a[j] + (b[j] - a[j]) * w for j in (1, 2, 3)]


def _m4(r=None, t=(0, 0, 0)):
    m = np.eye(4)
    if r is not None:
        m[:3, :3] = r
    m[:3, 3] = t
    return m


def bone_matrices(bones, t=None):
    """Absolute Matrix je Knochen in Blockbench-Koordinaten; t=None: Ruhe-Haltung."""
    import bbmodel_import as bi
    out = []
    for b in bones:
        o = np.array(b["origin"], dtype=float)
        rot = np.array(b["rotation"], dtype=float)
        pos = np.zeros(3)
        if t is not None:
            rot = rot + np.array(_value(b["rot"], t))
            pos = np.array(_value(b["pos"], t))
        m = _m4(t=o + pos) @ _m4(bi.euler_zyx(rot)) @ _m4(t=-o)
        out.append(m if b["parent"] < 0 else out[b["parent"]] @ m)
    return out


def part_matrix(bones, bone, t):
    """Matrix eines Teils im Anzeige-Raum (Einheit Block, Mitte der Anzeige = Modell-Punkt 8, 8, 8)."""
    if bone < 0:
        return np.eye(4)
    s = np.diag([1 / 16, 1 / 16, 1 / 16, 1.0]) @ _m4(t=np.array(OFFSET, dtype=float) - 8)
    a = bone_matrices(bones, t)[bone]
    r = bone_matrices(bones, None)[bone]
    return s @ a @ np.linalg.inv(r) @ np.linalg.inv(s)


def write_rig(out, rig_out=RIG_OUT):
    """Teil-Modelle in den Pack, Knochen und Keyframes als JSON in die Plugin-Ressourcen."""
    sys.path.insert(0, HERE)
    import bbmodel_import as bi
    bb = bi.load(BBMODEL)
    bones, owner = rig_bones(bb)
    anims = bb.get("animations") or []
    if not anims:
        return
    mdir = os.path.join(out, "assets/kuby/models/item/deco")
    idir = os.path.join(out, "assets/kuby/items/deco")
    order = []
    for el in bb.get("elements", []):
        o = owner.get(el.get("uuid"), -1)
        if o not in order:
            order.append(o)
    parts, used = [], set()
    for p in order:
        sub = dict(bb)
        sub["elements"] = [el for el in bb.get("elements", []) if owner.get(el.get("uuid"), -1) == p]
        els, _err = bi.elements(sub, offset=OFFSET, tex_keys=["#t"], max_err=0.5)
        if not els:
            continue
        slug = "koerper" if p < 0 else _slug(bones[p]["name"])
        while slug in used:
            slug += "_2"
        used.add(slug)
        name = "wumpus_" + slug
        mdl = {"textures": {"t": "kuby:item/deco/wumpus", "particle": "kuby:item/deco/wumpus"}, "elements": els,
               "display": {"fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}}}
        with open(os.path.join(mdir, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(mdl, f, separators=(",", ":"))
        with open(os.path.join(idir, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"model": {"type": "minecraft:model", "model": "kuby:item/deco/" + name}}, f)
        parts.append({"name": slug, "model": "kuby:deco/" + name, "bone": p})
    check = []
    for t in CHECK_TIMES:
        for part in parts:
            m = part_matrix(bones, part["bone"], t)
            check.append({"t": t, "part": part["name"], "m": [round(float(x), 5) for x in m[:3, :].flatten()]})
    rig = {"source": "tools/assets/kuby_models/wumpus.bbmodel (gebaut von tools/build_wumpus.py)",
           "offset": list(OFFSET), "length": round(float(anims[0].get("length", 0)), 5),
           "bones": bones, "parts": parts, "check": check}
    os.makedirs(os.path.dirname(rig_out), exist_ok=True)
    with open(rig_out, "w", encoding="utf-8") as f:
        json.dump(rig, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")


def write(out):
    tdir = os.path.join(out, "assets/kuby/textures/item/deco")
    mdir = os.path.join(out, "assets/kuby/models/item/deco")
    idir = os.path.join(out, "assets/kuby/items/deco")
    for d in (tdir, mdir, idir):
        os.makedirs(d, exist_ok=True)
    if os.path.isfile(BBMODEL):
        img, mdl = model_bb()
    else:
        at = atlas()
        img, mdl = at.img, model(at)
    img.save(os.path.join(tdir, "wumpus.png"))
    with open(os.path.join(mdir, "wumpus.json"), "w", encoding="utf-8") as f:
        json.dump(mdl, f, separators=(",", ":"))
    with open(os.path.join(idir, "wumpus.json"), "w", encoding="utf-8") as f:
        json.dump({"model": {"type": "minecraft:model", "model": "kuby:item/deco/wumpus"}}, f)
    if os.path.isfile(BBMODEL):
        write_rig(out)


def preview(out, path, w=480, h=600):
    """Rendert die Statue von vorne leicht von oben (wie in der Referenz) mit Sockel-Andeutung."""
    sys.path.insert(0, os.path.join(HERE, "preview3d"))
    import r3d  # noqa: E402
    if out not in r3d.ROOTS:
        r3d.ROOTS.insert(0, out)
    target = np.array([0.0, 0.55, 0.0])
    cam = target + np.array([0.0, 0.35, 2.6])
    rs = r3d.Raster(w, h, cam, target, 40, bg=(0.45, 0.45, 0.47))
    quads = r3d.model_quads("kuby:item/deco/wumpus")
    # ItemDisplay: Ry(pi) · Modell (-0.5 zentriert), Füße auf y = 0 (Anzeige bei Boden + 0.5)
    r3d.draw_quads(rs, r3d.tr(0, 0.5, 0) @ r3d.ry(math.pi) @ r3d.tr(-0.5, -0.5, -0.5), quads)
    img = (np.clip(rs.img, 0, 1) * 255).astype(np.uint8)
    Image.fromarray(img).save(path)


if __name__ == "__main__":
    target = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(HERE), "resourcepack/KubyUI")
    write(target)
    if len(sys.argv) > 2:
        preview(target, sys.argv[2])
    print("ok wumpus")
