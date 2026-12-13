#!/usr/bin/env python3
"""Bewegliche Kisten (13.12.2026, Besitzer: „Alles Crates die es gibt elementials und die neuen haben Animationen das
auch intigrieren!“). Je Kiste mit Blockbench-Datei: Teil-Modelle (je bewegtem Knochen eins, der Rest ist der Körper)
in den Pack und Knochen plus Animationen als JSON ins Plugin (resources/crates/rig_<kiste>.json). Das Plugin
(service/CrateRigs.java) setzt die Teile über die Kiste und spielt: idle in Schleife (falls vorhanden), shake, wenn
ein Spieler mit passendem Schlüssel nahe ist, open beim Öffnen.

Würfel werden wie in tools/bbmodel_to_java.py umgewandelt (Gruppen-Drehung eingerechnet, freie Winkel ab 1.21.11,
gleiche Verkleinerung für alle Teile), die Bewegung rechnet tools/rig_build.py.
Aufruf: python3 tools/build_crate_rigs.py [<pack>]
"""
import json
import os
import shutil
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import bbmodel_to_java as b2j  # noqa: E402
import rig_build as rb  # noqa: E402

A = os.path.join(HERE, "assets")
CRATES = {
    "earth": os.path.join(A, "crates_elemental", "bbmodel", "earth_crate.bbmodel"),
    "fire": os.path.join(A, "crates_elemental", "bbmodel", "fire_crate.bbmodel"),
    "water": os.path.join(A, "crates_elemental", "bbmodel", "water_crate.bbmodel"),
    "wind": os.path.join(A, "crates_elemental", "bbmodel", "wind_crate.bbmodel"),
    "pink_green": os.path.join(A, "crates_series", "bbmodel", "pink_green_block.bbmodel"),
    "red_golden": os.path.join(A, "crates_series", "bbmodel", "red_golden_block.bbmodel"),
    "purple_light_purple": os.path.join(A, "crates_series", "bbmodel", "purple_light_purple_block.bbmodel"),
    "sakura": os.path.join(A, "crates_v5", "bbmodel", "sakura.bbmodel"),
    "dragon": os.path.join(A, "crates_v5", "bbmodel", "dragon.bbmodel"),
    "royal": os.path.join(A, "crates_v5", "bbmodel", "royal.bbmodel"),
    "chronos": os.path.join(A, "crates_v5", "bbmodel", "chronos.bbmodel"),
}
# Kisten VII (13.12., Kuby-Seven.zip): idle 6 s, shake, open, open_shaking, full, 360
for _n in ("kitsune", "abyss", "honey", "phantom", "grove", "phoenix", "yule"):
    CRATES[_n] = os.path.join(A, "crates_v7", "bbmodel", _n + ".bbmodel")
RES = os.path.join(os.path.dirname(HERE), "KubyCore-v2.0.14", "KubyPlugins", "src", "main", "resources", "crates")


def build(name, src, out):
    with open(src, encoding="utf-8") as fh:
        bb = json.load(fh)
    bones, anims, owner = rb.rig(bb)
    off = (8.0, 0.0, 8.0) if bb.get("meta", {}).get("model_format") == "free" else (0.0, 0.0, 0.0)
    mdir = os.path.join(out, "assets/kuby/models/crate")
    tdir = os.path.join(out, "assets/kuby/textures/item/crate")
    idir = os.path.join(out, "assets/kuby/items/crate")
    for d in (mdir, tdir, idir):
        os.makedirs(d, exist_ok=True)
    prefix = "rig_" + name
    for d in (mdir, idir):                     # Teile eines älteren Stands wegräumen
        for old in os.listdir(d):
            if old.startswith(prefix + "_") and old.endswith(".json"):
                os.remove(os.path.join(d, old))
    tmp = tempfile.mkdtemp()
    try:
        _n, _b, k = b2j.convert(src, tmp, "ganz", tex_name=prefix)
        shutil.copyfile(os.path.join(tmp, prefix + ".png"), os.path.join(tdir, prefix + ".png"))
        groups = {}
        for e in bb.get("elements", []):
            o = owner.get(e.get("uuid"))
            if o is not None:
                groups.setdefault(o, set()).add(e["uuid"])
        parts, used = [], set()
        for p in sorted(groups, key=lambda x: (x >= 0, x)):
            slug = "koerper" if p < 0 else rb.slug(bones[p]["name"])
            while slug in used:
                slug += "_2"
            n, _b, _k = b2j.convert(src, tmp, "teil", keep=groups[p], k_fixed=k, tex_name=prefix)
            if n == 0:
                continue
            used.add(slug)
            pname = prefix + "_" + slug
            shutil.copyfile(os.path.join(tmp, "teil.json"), os.path.join(mdir, pname + ".json"))
            with open(os.path.join(idir, pname + ".json"), "w", encoding="utf-8") as fh:
                json.dump({"model": {"type": "minecraft:model", "model": "kuby:crate/" + pname}}, fh)
            parts.append({"name": slug, "model": "kuby:crate/" + pname, "bone": p})
        if not any(p["bone"] < 0 for p in parts):
            pname = prefix + "_koerper"
            with open(os.path.join(mdir, pname + ".json"), "w", encoding="utf-8") as fh:
                json.dump({"textures": {"particle": "kuby:item/crate/" + prefix}, "elements": []}, fh)
            with open(os.path.join(idir, pname + ".json"), "w", encoding="utf-8") as fh:
                json.dump({"model": {"type": "minecraft:model", "model": "kuby:crate/" + pname}}, fh)
            parts.insert(0, {"name": "koerper", "model": "kuby:crate/" + pname, "bone": -1})
    finally:
        shutil.rmtree(tmp, ignore_errors=True)
    # Nur Knochen behalten, die ein Teil braucht (die bewegten und ihre Vorfahren); Indizes neu zählen
    need = set()
    for p in parts:
        b = p["bone"]
        while b >= 0:
            need.add(b)
            b = bones[b]["parent"]
    order = [i for i in range(len(bones)) if i in need]
    remap = {old: new for new, old in enumerate(order)}
    nb = [dict(bones[i], parent=remap.get(bones[i]["parent"], -1)) for i in order]
    na = [dict(a, bones={str(remap[int(i)]): c for i, c in a["bones"].items() if int(i) in remap}) for a in anims]
    for p in parts:
        p["bone"] = remap.get(p["bone"], -1)
    os.makedirs(RES, exist_ok=True)
    idle = "idle" if any(a["name"] == "idle" for a in anims) else None
    rb.write_json(os.path.join(RES, prefix + ".json"), os.path.relpath(src, os.path.dirname(HERE)).replace("\\", "/")
                  + " (gebaut von tools/build_crate_rigs.py)", off, nb, na, parts, {"idle": idle} if idle else None, k)
    return len(parts), [a["name"] for a in anims], k


if __name__ == "__main__":
    pack = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(HERE), "resourcepack", "KubyUI")
    for name, src in CRATES.items():
        print(name, *build(name, src, pack))
