"""Prüft die Schriften eines Resource Packs. Ein einziger Fehler in einer Schrift-Datei lässt Minecraft die ganze
Schrift verwerfen, dann erscheinen alle Zeichen als Kästchen.

Aufruf: python3 tools/check_fonts.py <pack-ordner>   (Exit-Code 1 bei Fehlern)
"""
import json
import os
import re
import struct
import sys

# erlaubte Zeichen in Pack-Pfaden (Minecraft „resource location“): Kleinbuchstaben, Ziffern und / . _ -
VALID_PATH = re.compile(r"^[a-z0-9/._-]+$")
VALID_NS = re.compile(r"^[a-z0-9._-]+$")


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(24)
    return struct.unpack(">II", head[16:24])


def check_fonts(root):
    problems = []
    for ns in sorted(os.listdir(os.path.join(root, "assets"))):
        fdir = os.path.join(root, "assets", ns, "font")
        if not os.path.isdir(fdir):
            continue
        files = sorted(os.path.relpath(os.path.join(d, n), fdir) for d, _, ns in os.walk(fdir) for n in ns)
        for fn in files:
            with open(os.path.join(fdir, fn), encoding="utf-8") as f:
                data = json.load(f)
            # Kit-Schriften (k/i*, k/b*): dasselbe Zeichen in zwei Providern heißt, ein Bild fehlt im Spiel (nur der
            # erste gilt). Die Text-Schriften (k/t*) überdecken Vanilla-Zeichen dagegen absichtlich.
            seen = {}
            kit = ns == "kuby" and os.path.basename(fn)[:1] in ("i", "b") and fn.startswith("k" + os.sep)
            for p in (data["providers"] if kit else []):
                if p["type"] == "space":
                    chars = list(p.get("advances", {}))
                elif p["type"] == "bitmap":
                    chars = [ch for row in p["chars"] for ch in row if ch != "\u0000"]
                else:
                    continue
                for ch in chars:
                    if ch in seen and seen[ch] != p.get("file"):
                        problems.append("%s:%s: Zeichen U+%04X doppelt (%s und %s)" % (ns, fn, ord(ch), seen[ch],
                                                                                    p.get("file", "space")))
                    seen.setdefault(ch, p.get("file", "space"))
            for p in data["providers"]:
                if p["type"] != "bitmap":
                    continue
                where = "%s:%s %s" % (ns, fn, p["file"])
                # ein einziger ungültiger Name (z. B. ein Großbuchstabe wie in "tinyCup.png") lässt den Client die GANZE
                # Schrift verwerfen: so fielen im Dezember 2026 alle neun Schriften k/h0 bis k/h8 aus
                pns, _, ppath = p["file"].rpartition(":")
                if not VALID_PATH.match(ppath) or (pns and not VALID_NS.match(pns)):
                    problems.append("%s: ungültiger Name (nur a-z, 0-9 und / . _ - erlaubt)" % where)
                height = p.get("height", 8)
                if p["ascent"] > height:
                    problems.append("%s: ascent %d > height %d" % (where, p["ascent"], height))
                rows = p["chars"]
                if len({len(r) for r in rows}) != 1:
                    problems.append("%s: Zeilen unterschiedlich lang" % where)
                fns, path = p["file"].split(":", 1)
                img = os.path.join(root, "assets", fns, "textures", path)
                if fns == "minecraft" and not os.path.exists(img):
                    continue                    # Vanilla-Textur
                if not os.path.exists(img):
                    problems.append("%s: Textur fehlt" % where)
                    continue
                w, h = png_size(img)
                if w % len(rows[0]) or h % len(rows):
                    problems.append("%s: Bild %dx%d passt nicht zu %dx%d Zeichen" % (where, w, h, len(rows[0]), len(rows)))
                # Minecraft legt Zeichen auf 256 x 256 große Schrift-Seiten; größere Zellen fehlen im Spiel (Kästchen),
                # und alles dahinter in derselben Zeile verrutscht
                elif w // len(rows[0]) > 256 or h // len(rows) > 256:
                    problems.append("%s: Zelle %dx%d größer als 256 px" % (where, w // len(rows[0]), h // len(rows)))
    return problems


def check_atlases(root):
    """Seit 1.21.11 darf ein Modell nur Texturen aus einem Atlas nutzen (block/… oder item/…), sonst verwirft der Client
    es („Multiple atlases used in model“) und zeigt das lila-schwarze Fehlerbild (so passiert an der Glücksrad-Nabe)."""
    import glob
    import json
    problems = []
    for f in glob.glob(os.path.join(root, "assets", "*", "models", "**", "*.json"), recursive=True):
        try:
            with open(f, encoding="utf-8") as fh:
                tex = json.load(fh).get("textures", {})
        except (ValueError, OSError):
            continue
        kinds = set()
        for v in tex.values():
            if isinstance(v, str) and not v.startswith("#"):
                path = v.split(":", 1)[-1]
                kinds.add("item" if path.startswith("item/") else "block" if path.startswith("block/") else path.split("/")[0])
        if len(kinds) > 1:
            problems.append("%s: Texturen aus mehreren Atlanten %s" % (os.path.relpath(f, root), sorted(kinds)))
    return problems


def check_names(root):
    """Jede Datei unter assets/ braucht einen gültigen Namen. Minecraft lehnt Großbuchstaben, Leerzeichen und Umlaute
    ab: eine Textur lädt dann nicht, und eine Schrift oder ein Modell, das sie nutzt, fällt ganz aus."""
    problems = []
    base = os.path.join(root, "assets")
    for d, _, names in os.walk(base):
        for n in names:
            rel = os.path.relpath(os.path.join(d, n), base).replace(os.sep, "/")
            ns, _, path = rel.partition("/")
            if not VALID_NS.match(ns) or not VALID_PATH.match(path):
                problems.append("assets/%s: ungültiger Dateiname (nur a-z, 0-9 und / . _ - erlaubt)" % rel)
    return problems


def check_mips(root):
    """Im Block-Atlas bestimmt die „ungeradeste“ Textur die Mipmap-Stufe für ALLE Blöcke: eine Textur, deren Breite
    oder Höhe nicht durch 16 teilbar ist, senkt die Stufe von 4 auf bis zu 0 („limits mip level from 4 to 0“), dann
    flimmert die ganze Welt in der Ferne. Geprüft werden textures/block/ und die Ordner aus atlases/blocks.json."""
    problems = []
    base = os.path.join(root, "assets")
    folders = {"block"}
    for ns in os.listdir(base):
        atlas = os.path.join(base, ns, "atlases", "blocks.json")
        if os.path.exists(atlas):
            with open(atlas, encoding="utf-8") as f:
                for s in json.load(f).get("sources", []):
                    if s.get("type", "").split(":")[-1] == "directory":
                        folders.add(s["source"])
    for ns in sorted(os.listdir(base)):
        for folder in sorted(folders):
            top = os.path.join(base, ns, "textures", folder)
            for d, _, names in os.walk(top):
                for n in sorted(names):
                    if not n.endswith(".png"):
                        continue
                    path = os.path.join(d, n)
                    w, h = png_size(path)
                    if os.path.exists(path + ".mcmeta"):        # animiert: es zählt die Größe eines Einzelbilds
                        with open(path + ".mcmeta", encoding="utf-8") as f:
                            anim = json.load(f).get("animation")
                        if anim is not None:
                            side = min(w, h)
                            w, h = anim.get("width", side), anim.get("height", side)
                    if w % 16 or h % 16:
                        problems.append("%s: %dx%d im Block-Atlas, Breite und Höhe müssen durch 16 teilbar sein "
                                        "(schaltet sonst die Mipmaps der Welt ab)"
                                        % (os.path.relpath(path, root).replace(os.sep, "/"), w, h))
    return problems


if __name__ == "__main__":
    found = check_fonts(sys.argv[1] if len(sys.argv) > 1 else "resourcepack/KubyUI")
    found += check_atlases(sys.argv[1] if len(sys.argv) > 1 else "resourcepack/KubyUI")
    found += check_names(sys.argv[1] if len(sys.argv) > 1 else "resourcepack/KubyUI")
    found += check_mips(sys.argv[1] if len(sys.argv) > 1 else "resourcepack/KubyUI")
    for x in found:
        print("FEHLER " + x)
    print("Schriften geprüft: " + ("ok" if not found else "%d Fehler" % len(found)))
    sys.exit(1 if found else 0)
