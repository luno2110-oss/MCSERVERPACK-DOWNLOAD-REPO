#!/usr/bin/env python3
"""Tabelle „welche Flächen-Grafik braucht welche Verschiebung“ für die Ladezeit des Packs.

Der Client liest ein Bild für JEDEN Schrift-Eintrag neu ein. Die Flächen-Schriften k/b0 bis k/b53 enthielten jedes Bild
54-mal (einmal je Verschiebung); gebraucht werden je Bild nur wenige. Diese Tabelle nennt je Zeichen die Verschiebungen,
die im ausgelieferten Pack bleiben:

  KubyCore-v2.0.14/KubyPlugins/src/main/resources/ui-font-usage.txt

Das Plugin liest sie (ui/FontUsage.java) und zeichnet gelistete Zeichen nur in diesen Verschiebungen;
tools/prune_fonts.py streicht beim Packen (CI) alle anderen Einträge. Beide nutzen dieselbe Datei, darum passen Pack und
Plugin eines Builds immer zusammen.

Woher die Daten kommen: der Server schreibt beim Selbsttest und beim Stoppen plugins/KubyCore/font-usage-seen.txt (alles,
was die Menüs gezeichnet haben). Der CI-Server-Test legt die Datei als Artefakt „font-usage“ ab.

Aufruf:
  python3 tools/font_usage.py <font-usage-seen.txt> [weitere ...]     Tabelle neu schreiben (alte Einträge bleiben)
  python3 tools/font_usage.py --frisch <font-usage-seen.txt> ...      alte Einträge verwerfen
  python3 tools/font_usage.py --stand                                 nur zeigen, was die Tabelle spart

Regeln:
* Nur einzelne große Bilder (mindestens 10 000 Pixel, höchstens 64 Zeichen): die Sammelbilder des alten Baukastens
  (segs9, caps9) bleiben in allen Verschiebungen.
* Ein Bild, das im Lauf nie gezeichnet wurde, kommt nicht in die Tabelle und bleibt in allen Verschiebungen (sicher).
* Je Bild gilt eine Menge für alle seine Zeichen: alles Gesehene, dazu dieselbe Lage in früheren Zeilen (+9, +18, ...).
  Liegt in einem anderen Zustand des Menüs etwas weiter oben über dem Bild, rückt es eine Zeile früher: die gibt es dann.
* Meldet der Selbsttest „Schrift-Tabelle veraltet“, das Artefakt des Laufs holen und dieses Werkzeug neu laufen lassen.
"""
import json
import os
import struct
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
PACK = os.path.join(HERE, "..", "resourcepack", "KubyUI")
TABLE = os.path.join(HERE, "..", "KubyCore-v2.0.14", "KubyPlugins", "src", "main", "resources", "ui-font-usage.txt")
SHIFTS = 54            # KitData.B_MAX + 1
LINE = 9               # Canvas.LINE
MIN_PIXELS = 10000
MAX_CHARS = 64


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(24)
    return struct.unpack(">II", head[16:24])


def read_table(path):
    """Datei 'XXXX 0,9,18-20' -> {zeichen: {verschiebungen}}"""
    out = {}
    if not os.path.exists(path):
        return out
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            parts = line.split(None, 1)
            shifts = set()
            for part in (parts[1].split(",") if len(parts) > 1 else []):
                part = part.strip()
                if not part:
                    continue
                dash = part.find("-", 1)
                a = int(part if dash < 0 else part[:dash])
                b = a if dash < 0 else int(part[dash + 1:])
                shifts |= set(range(a, b + 1))
            out.setdefault(int(parts[0], 16), set()).update(s for s in shifts if 0 <= s < SHIFTS)
    return out


def providers(pack=PACK):
    """Bild-Einträge der Flächen-Schrift (aus k/b0.json): (datei, zeichen, pixel)"""
    with open(os.path.join(pack, "assets/kuby/font/k/b0.json"), encoding="utf-8") as f:
        data = json.load(f)
    out = []
    for p in data["providers"]:
        if p["type"] != "bitmap":
            continue
        ns, path = p["file"].split(":", 1)
        img = os.path.join(pack, "assets", ns, "textures", path)
        if not os.path.exists(img):
            continue
        w, h = png_size(img)
        chars = sorted({ord(c) for row in p["chars"] for c in row if c != "\u0000"})
        out.append((p["file"], chars, w * h))
    return out


def prunable(chars, pixels):
    return pixels >= MIN_PIXELS and len(chars) <= MAX_CHARS


def fmt(shifts):
    return ",".join(str(s) for s in sorted(shifts))


def build(seen, old):
    """Je Bild: Gesehenes aller seiner Zeichen (und der alten Tabelle), dazu frühere Zeilen derselben Lage."""
    table, rows = {}, []
    for file, chars, pixels in providers():
        if not prunable(chars, pixels):
            continue
        base = set()
        for c in chars:
            base |= seen.get(c, set()) | old.get(c, set())
        if not base:
            continue
        full = set()
        for s in base:
            full |= set(range(s, SHIFTS, LINE))
        for c in chars:
            table[c] = full
        rows.append((file, pixels, len(base), len(full)))
    return table, rows


def report(rows, total):
    before = sum(p for _, p, _, _ in rows) * SHIFTS / 1e6
    after = sum(p * n for _, p, _, n in rows) / 1e6
    print("Bilder in der Tabelle: %d, eingelesene Megapixel dieser Bilder: %.0f -> %.0f" % (len(rows), before, after))
    print("Flächen-Schriften gesamt: %.0f -> %.0f Megapixel" % (total, total - before + after))


def main(argv):
    fresh = "--frisch" in argv
    files = [a for a in argv if not a.startswith("--")]
    old = {} if fresh else read_table(TABLE)
    seen = {}
    for f in files:
        for c, s in read_table(f).items():
            seen.setdefault(c, set()).update(s)
    table, rows = build(seen, old)
    total = sum(p for _, _, p in providers()) * SHIFTS / 1e6
    report(rows, total)
    if "--stand" in argv:
        return 0
    if not files:
        print(__doc__)
        return 1
    with open(TABLE, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Erzeugt von tools/font_usage.py, nicht von Hand ändern.\n")
        f.write("# Zeichen der Flächen-Schrift (k/b) und die Verschiebungen, in denen ihr Bild im Pack bleibt.\n")
        f.write("# Zeichen, die hier fehlen, liegen in allen Verschiebungen im Pack.\n")
        for c in sorted(table):
            f.write("%04X %s\n" % (c, fmt(table[c])))
    print("geschrieben: %s (%d Zeichen)" % (os.path.relpath(TABLE), len(table)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
