#!/usr/bin/env python3
"""Packt das KubyUI-Pack so, wie es an die Spieler geht (CI: build.yml und ui2-skalen.yml).

1. Schriften, Dateinamen und Block-Texturen prüfen (check_fonts).
2. Kopie des Packs anlegen und darin die nie gebrauchten Verschiebungen der großen Flächen-Bilder streichen
   (prune_fonts, Tabelle ui-font-usage.txt). Das Repo bleibt vollständig.
3. Bilder der Kopie verlustfrei neu packen (oxipng, jedes Pixel bleibt gleich; spart rund ein Fünftel der Bild-Größe
   beim Herunterladen). Nur wenn das Python-Paket pyoxipng installiert ist (CI), sonst wird der Schritt übersprungen.
4. Die Kopie noch einmal prüfen und mit festen Zeitstempeln, fester Reihenfolge und höchster Kompression zippen:
   die SHA-1 ändert sich nur, wenn sich wirklich etwas am Pack ändert.

Aufruf: python3 tools/pack_zip.py <ziel.zip> [pack-ordner]     gibt als letzte Zeile "sha1=<...>" aus
"""
import hashlib
import os
import shutil
import sys
import tempfile
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import check_fonts  # noqa: E402
import font_usage  # noqa: E402
import prune_fonts  # noqa: E402

STAMP = (2026, 1, 1, 0, 0, 0)


def check(pack):
    found = (check_fonts.check_fonts(pack) + check_fonts.check_atlases(pack) + check_fonts.check_names(pack)
             + check_fonts.check_mips(pack))
    for x in found[:60]:
        print("FEHLER " + x)
    if found:
        raise SystemExit("Pack-Prüfung: %d Fehler" % len(found))


def _squeeze(path):
    import oxipng
    with open(path, "rb") as f:
        raw = f.read()
    try:
        out = oxipng.optimize_from_memory(raw, level=3, strip=oxipng.StripChunks.safe())
    except Exception:        # ein Bild, das oxipng nicht mag, bleibt wie es ist
        return 0
    if len(out) >= len(raw):
        return 0
    with open(path, "wb") as f:
        f.write(out)
    return len(raw) - len(out)


def squeeze_pngs(pack):
    """Verlustfrei: gleiche Pixel, kleinere Datei. Gibt die gesparten Bytes zurück (None = pyoxipng fehlt)."""
    try:
        import oxipng  # noqa: F401
    except ImportError:
        return None
    files = [os.path.join(d, n) for d, _, names in os.walk(pack) for n in names if n.endswith(".png")]
    from multiprocessing import Pool
    with Pool() as pool:
        return sum(pool.imap_unordered(_squeeze, files, chunksize=16))


def write_zip(pack, target):
    names = []
    for d, _, files in os.walk(pack):
        for n in files:
            names.append(os.path.relpath(os.path.join(d, n), pack).replace(os.sep, "/"))
    os.makedirs(os.path.dirname(os.path.abspath(target)), exist_ok=True)
    with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for name in sorted(names):
            info = zipfile.ZipInfo(name, STAMP)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o644 << 16
            info.create_system = 3
            with open(os.path.join(pack, name), "rb") as f:
                z.writestr(info, f.read(), compresslevel=9)
    return len(names)


def main(argv):
    if not argv:
        print(__doc__)
        return 1
    target = argv[0]
    pack = argv[1] if len(argv) > 1 else os.path.join(HERE, "..", "resourcepack", "KubyUI")
    check(pack)
    tmp = tempfile.mkdtemp(prefix="kubyui-")
    try:
        out = os.path.join(tmp, "KubyUI")
        shutil.copytree(pack, out)
        table = font_usage.read_table(font_usage.TABLE)
        removed, kept = prune_fonts.prune(out, table)
        print("Schrift-Einträge gestrichen: %d, geblieben: %d (Tabelle: %d Zeichen)" % (removed, kept, len(table)))
        saved = squeeze_pngs(out)
        print("Bilder verlustfrei neu gepackt: " + ("übersprungen (pyoxipng fehlt)" if saved is None
                                                    else "%.1f MB gespart" % (saved / 1e6)))
        check(out)
        n = write_zip(out, target)
    finally:
        shutil.rmtree(tmp, ignore_errors=True)
    with open(target, "rb") as f:
        sha = hashlib.sha1(f.read()).hexdigest()
    print("%d Dateien, %.1f MB" % (n, os.path.getsize(target) / 1e6))
    print("sha1=" + sha)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
