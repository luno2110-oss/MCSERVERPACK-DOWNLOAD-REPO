# Java-Item-Modell oder .bbmodel texturiert mit Blender rendern (Kisten-Prüfung 13.12.2026, ohne Spiel).
# Aufruf: blender -b --python tools/preview3d/blender_render.py -- <modell.json|.bbmodel> <textur.png|-> <out.png> [anim=<name>@<sek>] [yaw=35] [px=420]
import bpy, bmesh, json, math, sys, os, base64, tempfile
from mathutils import Matrix, Vector, Euler

argv = sys.argv[sys.argv.index("--") + 1:]
src, texpath, out = argv[0], argv[1], argv[2]
opts = dict(a.split("=", 1) for a in argv[3:])
yaw = float(opts.get("yaw", "35"))

bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene

data = json.load(open(src, encoding="utf-8"))
is_bb = src.endswith(".bbmodel")

# Textur
if is_bb and texpath == "-":
    t = data["textures"][0]
    raw = base64.b64decode(t["source"].split(",", 1)[1])
    texpath = os.path.join(tempfile.gettempdir(), "bbtex.png")
    open(texpath, "wb").write(raw)
img = bpy.data.images.load(texpath)
TW, TH = img.size
mat = bpy.data.materials.new("m")
mat.use_nodes = True
nt = mat.node_tree
for n in list(nt.nodes): nt.nodes.remove(n)
tex = nt.nodes.new("ShaderNodeTexImage"); tex.image = img; tex.interpolation = "Closest"
emi = nt.nodes.new("ShaderNodeEmission")
mix = nt.nodes.new("ShaderNodeMixShader")
tr = nt.nodes.new("ShaderNodeBsdfTransparent")
outn = nt.nodes.new("ShaderNodeOutputMaterial")
nt.links.new(tex.outputs["Color"], emi.inputs["Color"])
nt.links.new(tex.outputs["Alpha"], mix.inputs[0])
nt.links.new(tr.outputs[0], mix.inputs[1])
nt.links.new(emi.outputs[0], mix.inputs[2])
nt.links.new(mix.outputs[0], outn.inputs["Surface"])
mat.blend_method = "CLIP" if hasattr(mat, "blend_method") else None

if is_bb:
    res = data.get("resolution", {"width": 16, "height": 16})
    UW, UH = res["width"], res["height"]
else:
    UW = UH = 16

verts, faces, uvs, shades = [], [], [], []
FACE_DIRS = {
    "north": ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)),   # -z: von außen gesehen links oben = x hoch
    "south": ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)),
    "west":  ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)),
    "east":  ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)),
    "up":    ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)),
    "down":  ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)),
}
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "west": 0.6, "east": 0.6}


def add_cube(frm, to, faces_d, mtx, uvscale):
    for name, corners in FACE_DIRS.items():
        f = faces_d.get(name)
        if not f or f.get("texture") is None and is_bb:
            continue
        if not is_bb and "uv" not in f:
            continue
        pts = []
        for c in corners:
            p = Vector([frm[i] if c[i] == 0 else to[i] for i in range(3)])
            pts.append(mtx @ p)
        u1, v1, u2, v2 = f["uv"]
        uv = [(u1, v1), (u2, v1), (u2, v2), (u1, v2)]
        rot = int(f.get("rotation", 0)) // 90
        uv = uv[rot:] + uv[:rot] if not is_bb else uv[-rot:] + uv[:-rot] if rot else uv
        base = len(verts)
        verts.extend(pts)
        faces.append((base, base + 1, base + 2, base + 3))
        uvs.append([(u / uvscale[0], 1 - v / uvscale[1]) for u, v in uv])


def rot_matrix(origin, euler_deg):
    o = Vector(origin)
    e = Euler([math.radians(a) for a in euler_deg], "ZYX")
    return Matrix.Translation(o) @ e.to_matrix().to_4x4() @ Matrix.Translation(-o)


if is_bb:
    by_uuid = {e["uuid"]: e for e in data["elements"]}
    anim_name, anim_t = None, 0.0
    if "anim" in opts:
        anim_name, anim_t = opts["anim"].split("@"); anim_t = float(anim_t)
    anim = next((a for a in data.get("animations", []) if a["name"] == anim_name), None)

    # Blockbench 5: Name, Ursprung und Drehung der Gruppen stehen in "groups", der Outliner hat nur die UUID
    gdata = {g["uuid"]: g for g in data.get("groups", []) if isinstance(g, dict)}

    def kf_value(bone, channel, uuid=None):
        if not anim: return Vector((0, 0, 0))
        an = anim.get("animators", {})
        for k, a in an.items():
            if k == uuid or (bone is not None and a.get("name") == bone):
                kfs = sorted([k for k in a.get("keyframes", []) if k["channel"] == channel], key=lambda k: k["time"])
                if not kfs: return Vector((0, 0, 0))
                def val(k):
                    dp = k["data_points"][0]
                    return Vector([float(str(dp[c]).strip() or 0) if str(dp[c]).strip().replace('.', '', 1).replace('-', '', 1).isdigit() else 0.0 for c in "xyz"])
                if anim_t <= kfs[0]["time"]: return val(kfs[0])
                for i in range(len(kfs) - 1):
                    a0, a1 = kfs[i], kfs[i + 1]
                    if a0["time"] <= anim_t <= a1["time"]:
                        s = (anim_t - a0["time"]) / max(1e-9, a1["time"] - a0["time"])
                        if a0.get("interpolation") == "step": s = 0
                        return val(a0).lerp(val(a1), s)
                return val(kfs[-1])
        return Vector((0, 0, 0))

    def walk(node, parent):
        if isinstance(node, str):
            e = by_uuid.get(node)
            if not e or e.get("visibility") is False or e.get("type", "cube") != "cube": return
            m = parent @ rot_matrix(e.get("origin", [0, 0, 0]), e.get("rotation", [0, 0, 0]))
            infl = e.get("inflate", 0)
            frm = [a - infl for a in e["from"]]; to = [b + infl for b in e["to"]]
            add_cube(frm, to, e["faces"], m, (UW, UH))
            return
        node = {**gdata.get(node.get("uuid"), {}), **node}
        if node.get("visibility") is False: return
        name, uid = node.get("name"), node.get("uuid")
        # Blockbench spiegelt Keyframes: Drehung (-x, -y, +z), Verschiebung (-x, +y, +z) (13.12.2026)
        kr, kp = kf_value(name, "rotation", uid), kf_value(name, "position", uid)
        rot = Vector(node.get("rotation", [0, 0, 0])) + Vector((-kr.x, -kr.y, kr.z))
        pos = Vector((-kp.x, kp.y, kp.z))
        o = Vector(node.get("origin", [0, 0, 0]))
        m = parent @ Matrix.Translation(o + pos) @ Euler([math.radians(a) for a in rot], "ZYX").to_matrix().to_4x4() @ Matrix.Translation(-o)
        for c in node.get("children", []): walk(c, m)

    for n in data["outliner"]:
        if isinstance(n, dict) and n.get("name") == "hitbox": continue
        walk(n, Matrix.Translation(Vector((8, 0, 8))))
else:
    # Teile eines beweglichen Modells (tools/rig_preview.py): [{"model": Pfad, "m": 16 Zahlen in Modell-Einheiten}]
    if isinstance(data, list):
        pieces = [(json.load(open(p["model"], encoding="utf-8")), Matrix([p["m"][i * 4:i * 4 + 4] for i in range(4)])) for p in data]
    else:
        pieces = [(data, Matrix.Identity(4))]
    for mdl, base in pieces:
      for e in mdl.get("elements", []):
        m = Matrix.Identity(4)
        r = e.get("rotation")
        if r:
            ax = r.get("axis")
            if ax:
                eu = [0, 0, 0]; eu["xyz".index(ax)] = r["angle"]
            else:
                eu = [r.get("x", 0), r.get("y", 0), r.get("z", 0)]
            m = rot_matrix(r["origin"], eu)
        add_cube(e["from"], e["to"], e.get("faces", {}), base @ m, (16, 16))

me = bpy.data.meshes.new("m")
# Minecraft (x, y hoch, z) -> Blender (x, -z, y)
me.from_pydata([(v.x / 16, -v.z / 16, v.y / 16) for v in verts], [], faces)
uvl = me.uv_layers.new()
for i, poly in enumerate(me.polygons):
    for j, li in enumerate(poly.loop_indices):
        uvl.data[li].uv = uvs[i][j]
me.materials.append(mat)
ob = bpy.data.objects.new("m", me)
scene.collection.objects.link(ob)

# Kamera 3/4 von vorne (Süden = +z in MC = -y in Blender)
xs = [v.co for v in me.vertices]
lo = Vector([min(c[i] for c in xs) for i in range(3)]); hi = Vector([max(c[i] for c in xs) for i in range(3)])
ctr = (lo + hi) / 2; size = (hi - lo).length
cam = bpy.data.cameras.new("c"); cam.type = "ORTHO"; cam.ortho_scale = size * 1.05
co = bpy.data.objects.new("c", cam); scene.collection.objects.link(co); scene.camera = co
a = math.radians(yaw)
d = Vector((math.sin(a), -math.cos(a), 0.75)).normalized()
co.location = ctr + d * size * 3
co.rotation_euler = (ctr - co.location).to_track_quat("-Z", "Y").to_euler()
scene.render.engine = "BLENDER_EEVEE" if "BLENDER_EEVEE" in [e.identifier for e in bpy.types.RenderSettings.bl_rna.properties["engine"].enum_items] else "BLENDER_EEVEE_NEXT"
scene.render.resolution_x = scene.render.resolution_y = int(opts.get("px", "420"))
scene.render.film_transparent = False
world = bpy.data.worlds.new("w"); scene.world = world; world.color = (0.12, 0.12, 0.15)
scene.view_settings.view_transform = "Standard"
scene.render.filepath = out
bpy.ops.render.render(write_still=True)
print("OK", len(faces), "Flächen", out)
