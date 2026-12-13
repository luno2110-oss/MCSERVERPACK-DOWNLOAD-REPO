#!/usr/bin/env python3
"""Pose eines beweglichen Modells als Teile-Liste für blender_render.py (Prüfung der Kisten-Rigs, 13.12.2026).
Aufruf: python3 tools/preview3d/rig_preview.py <rig.json> <pack> <animation> <sekunde> <aus.parts.json>
Die Teil-Matrizen kommen aus tools/rig_build.py (dieselbe Rechnung wie service/RigData.java)."""
import json
import os
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
import rig_build as rb  # noqa: E402

rig_path, pack, anim_name, t, out = sys.argv[1], sys.argv[2], sys.argv[3], float(sys.argv[4]), sys.argv[5]
rig = json.load(open(rig_path, encoding="utf-8"))
anim = next((a for a in rig["anims"] if a["name"] == anim_name), None)
to_model = np.diag([16.0, 16, 16, 1]) @ np.array([[1, 0, 0, 0.5], [0, 1, 0, 0.5], [0, 0, 1, 0.5], [0, 0, 0, 1]])
res = []
for p in rig["parts"]:
    ns, path = p["model"].split(":", 1)
    m = rb.part_matrix(rig["bones"], rig["offset"], p["bone"], anim, t, rig.get("k", 1.0))
    mm = to_model @ m @ np.linalg.inv(to_model)
    res.append({"model": os.path.join(pack, "assets", ns, "models", path + ".json"), "m": [float(x) for x in mm.flatten()]})
json.dump(res, open(out, "w", encoding="utf-8"))
