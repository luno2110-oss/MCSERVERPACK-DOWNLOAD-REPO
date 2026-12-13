#!/usr/bin/env python3
"""Bewegliche Modelle aus Blockbench (Wumpus, Kisten): Knochen, alle Animationen und Kontroll-Matrizen als JSON für
das Plugin (service/RigData.java), dazu die Aufteilung der Würfel auf Teile (je bewegtem Knochen ein Item-Modell).

Regeln wie in Blockbench (BoneAnimator.displayRotation/displayPosition):
  Keyframe-Werte gelten gespiegelt: Drehung (-x, -y, +z), Verschiebung (-x, +y, +z). Das wird beim Einlesen
  umgerechnet (_keys), JSON und Plugin rechnen danach nur noch „Ruhe + Wert“. Fehlte bis 13.12.2026: der Deckel
  klappte nach vorne durch die Kiste (Lucas Analyse: uppercase −107,5° um (0, 11.2, 8.7) muss nach oben/hinten).
  Knochen-Drehung = Euler ZYX aus (Ruhe-Drehung + Keyframe)
  Knochen-Matrix  = Eltern · T(Ursprung + Verschiebung) · R · S · T(-Ursprung)   (S = Größe aus dem Kanal „scale“)
  Teil-Matrix     = A · Knochen(t) · Knochen(Ruhe)^-1 · A^-1,  A(p) = (p + OFFSET - 8) / 16  (Anzeige-Raum)
Ein Knochen bekommt ein eigenes Teil, wenn er in irgendeiner Animation Keyframes hat; unbewegte Knochen hängen am
nächsten bewegten Vorfahren, der Rest ist der Körper (Teil -1).
"""
import json
import math

import numpy as np


def _euler_zyx(r):
    x, y, z = (math.radians(a) for a in r)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def slug(name):
    s = "".join(ch if ch.isalnum() else "_" for ch in name.lower()).strip("_")
    return s or "teil"


def _keys(animator, channel):
    out = []
    for k in (animator or {}).get("keyframes", []):
        if k.get("channel") != channel:
            continue
        dp = (k.get("data_points") or [{}])[0]
        v = []
        for a in "xyz":
            try:
                v.append(round(float(str(dp.get(a, 0) or 0).strip() or 0), 5))
            except (TypeError, ValueError):   # Molang-Ausdrücke kann das Plugin nicht
                v.append(1.0 if channel == "scale" else 0.0)
        if channel == "rotation":             # Blockbench: bone.rotation[x|y] -= Wert, [z] += Wert
            v[0], v[1] = -v[0] + 0.0, -v[1] + 0.0
        elif channel == "position":           # Blockbench: bone.position.x -= Wert
            v[0] = -v[0] + 0.0
        out.append([round(float(k.get("time", 0)), 5)] + v + [k.get("interpolation", "linear")])
    out.sort(key=lambda r: r[0])
    return out


def rig(bb):
    """(bones, anims, owner): Knochen in Outliner-Reihenfolge, Animationen mit Kanälen je Knochen-Index, Teil je
    Element-UUID (Index des nächsten bewegten Knochens, -1 = Körper). Gruppen „hitbox“ und versteckte fallen weg."""
    gdata = {g["uuid"]: g for g in bb.get("groups", []) if isinstance(g, dict)}
    raw = bb.get("animations") or []
    bones, owner, uuids, skip = [], {}, [], set()

    def walk(node, parent, hidden):
        if isinstance(node, str):
            if hidden:
                skip.add(node)
            owner[node] = parent
            return
        g = dict(gdata.get(node.get("uuid"), {}))
        for k in ("name", "origin", "rotation", "visibility"):
            if k in node and k not in g:
                g[k] = node[k]
        hid = hidden or g.get("name", "").lower() == "hitbox" or g.get("visibility") is False
        i = len(bones)
        bones.append({"name": g.get("name", "?"), "parent": parent,
                      "origin": [float(x) for x in g.get("origin", [0, 0, 0])],
                      "rotation": [float(x) for x in g.get("rotation", [0, 0, 0])]})
        uuids.append(node.get("uuid"))
        for c in node.get("children", []):
            walk(c, i, hid)

    for n in bb.get("outliner", []):
        walk(n, -1, False)
    anims, moving = [], set()
    for a in raw:
        chans = {}
        for i, u in enumerate(uuids):
            an = (a.get("animators") or {}).get(u)
            c = {}
            for ch, nm in (("rotation", "rot"), ("position", "pos"), ("scale", "sca")):
                k = _keys(an, ch)
                if k:
                    c[nm] = k
            if c:
                chans[str(i)] = c
                moving.add(i)
        anims.append({"name": a.get("name", "animation"), "length": round(float(a.get("length", 0) or 0), 5),
                      "loop": a.get("loop") == "loop", "bones": chans})
    # Teil je Würfel: nächster bewegter Vorfahr
    part_of = []
    for i, b in enumerate(bones):
        p = b["parent"]
        part_of.append(i if i in moving else (part_of[p] if p >= 0 else -1))
    owner = {u: (part_of[p] if p >= 0 else -1) for u, p in owner.items() if u not in skip}
    return bones, anims, owner


def value(keys, t, default=0.0):
    if not keys:
        return [default] * 3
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


def _m4(r=None, t=(0, 0, 0), s=(1, 1, 1)):
    m = np.eye(4)
    m[:3, :3] = (r if r is not None else np.eye(3)) @ np.diag(s)
    m[:3, 3] = t
    return m


def bone_matrices(bones, anim=None, t=None):
    out = []
    for i, b in enumerate(bones):
        o = np.array(b["origin"], dtype=float)
        rot, pos, sca = np.array(b["rotation"], dtype=float), np.zeros(3), np.ones(3)
        c = (anim or {}).get("bones", {}).get(str(i)) if t is not None else None
        if c:
            rot = rot + np.array(value(c.get("rot"), t))
            pos = np.array(value(c.get("pos"), t))
            sca = np.array(value(c.get("sca"), t, 1.0))
        m = _m4(t=o + pos) @ _m4(_euler_zyx(rot), s=sca) @ _m4(t=-o)
        out.append(m if b["parent"] < 0 else out[b["parent"]] @ m)
    return out


def part_matrix(bones, offset, bone, anim, t, k=1.0):
    """k: Verkleinerung des Modells um (8, 0, 8) wie in bbmodel_to_java (Kisten über 32 hoch)."""
    if bone < 0:
        return np.eye(4)
    c = np.array([8.0, 0.0, 8.0])
    s = (np.diag([1 / 16, 1 / 16, 1 / 16, 1.0]) @ _m4(t=c - 8) @ np.diag([k, k, k, 1.0])
         @ _m4(t=np.array(offset, dtype=float) - c))
    a = bone_matrices(bones, anim, t)[bone]
    r = bone_matrices(bones)[bone]
    return s @ a @ np.linalg.inv(r) @ np.linalg.inv(s)


def write_json(path, source, offset, bones, anims, parts, extra=None, k=1.0):
    """Rig-JSON fürs Plugin; Kontroll-Matrizen für drei Zeitpunkte jeder Animation (der Selbsttest rechnet nach)."""
    check = []
    for a in anims:
        for f in (0.2, 0.5, 0.85):
            t = round(a["length"] * f, 4)
            for p in parts:
                if p["bone"] < 0:
                    continue
                m = part_matrix(bones, offset, p["bone"], a, t, k)
                check.append({"anim": a["name"], "t": t, "part": p["name"],
                              "m": [round(float(x), 5) for x in m[:3, :].flatten()]})
    out = {"source": source, "offset": list(offset), "k": k, "bones": bones, "anims": anims, "parts": parts, "check": check}
    out.update(extra or {})
    with open(path, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")
