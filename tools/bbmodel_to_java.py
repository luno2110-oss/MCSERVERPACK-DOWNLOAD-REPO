"""Blockbench-Datei (.bbmodel, Format java_block oder free, nur Würfel, Drehung je Würfel auf einer Achse in 22,5°)
in ein Java-Item-Modell (JSON) plus Textur (PNG) umwandeln.

Aufruf: python3 tools/bbmodel_to_java.py <datei.bbmodel> <ziel-ordner> <name> [display-vorlage.bbmodel]
Ergebnis: <ziel>/<name>.json und <ziel>/<name>.png. Die Textur-Referenz im Modell ist "kuby:item/crate/<name>".
"""
import base64
import json
import os
import sys

AXES = ("x", "y", "z")


def convert(src, out_dir, name, display_from=None):
    with open(src, encoding="utf-8") as fh:
        d = json.load(fh)
    res = d.get("resolution", {"width": 16, "height": 16})
    tw, th = res.get("width", 16), res.get("height", 16)
    tex = d["textures"][0]
    os.makedirs(out_dir, exist_ok=True)
    raw = tex["source"].split(",", 1)[1]
    with open(os.path.join(out_dir, name + ".png"), "wb") as fh:
        fh.write(base64.b64decode(raw))
    els = []
    lo, hi = 99.0, -99.0
    # Format „free“ (Besitzer 13.12.: rot-goldene und lila Kiste „komplett fehlerhaft“): Blockbench legt die Mitte auf
    # 0, Java auf 8. Ohne Verschiebung stand die Kiste einen halben Block versetzt auf der Block-Ecke. Dazu den
    # unsichtbaren Würfel der Gruppe „hitbox“ weglassen (gab im Spiel Streifen).
    off = (8.0, 0.0, 8.0) if d.get("meta", {}).get("model_format") == "free" else (0.0, 0.0, 0.0)
    skip = set()

    def collect(node, inside):
        if isinstance(node, str):
            if inside:
                skip.add(node)
            return
        hb = inside or node.get("name", "").lower() == "hitbox"
        for ch in node.get("children", []):
            collect(ch, hb)

    for n in d.get("outliner", []):
        collect(n, False)
    for e in d["elements"]:
        if e.get("type", "cube") != "cube" or e.get("visibility") is False or e.get("uuid") in skip:
            continue
        frm = [round(v + off[i], 4) for i, v in enumerate(e["from"])]
        to = [round(v + off[i], 4) for i, v in enumerate(e["to"])]
        lo, hi = min(lo, *frm, *to), max(hi, *frm, *to)
        el = {"from": frm, "to": to, "faces": {}}
        rot = e.get("rotation", [0, 0, 0])
        nz = [(i, a) for i, a in enumerate(rot) if abs(a) > 1e-6]
        if len(nz) > 1:
            raise ValueError("%s: Würfel %s dreht um mehr als eine Achse" % (src, e.get("name")))
        if nz:
            i, a = nz[0]
            el["rotation"] = {"angle": a, "axis": AXES[i], "origin": [round(v + off[j], 4) for j, v in enumerate(e.get("origin", [0, 8, 0] if any(off) else [8, 8, 8]))]}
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
    model = {"texture_size": [tw, th], "textures": {"0": "kuby:item/crate/" + name, "particle": "kuby:item/crate/" + name},
             "elements": els}
    disp = d.get("display")
    if not disp and display_from:
        with open(display_from, encoding="utf-8") as fh:
            disp = json.load(fh).get("display")
    if disp:
        model["display"] = {k: {kk: vv for kk, vv in v.items() if kk in ("rotation", "translation", "scale")} for k, v in disp.items()}
    with open(os.path.join(out_dir, name + ".json"), "w", encoding="utf-8") as fh:
        json.dump(model, fh, separators=(",", ":"))
    return len(els), (lo, hi)


if __name__ == "__main__":
    print(convert(sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4] if len(sys.argv) > 4 else None))
