#!/usr/bin/env python3
"""Streicht aus den Flächen-Schriften k/b0 bis k/b53 eines (kopierten) Packs die Bild-Einträge, die laut
ui-font-usage.txt in dieser Verschiebung nie gebraucht werden. Der Client liest jedes Bild je Eintrag neu ein: ohne das
Ausdünnen sind es über 800 Megapixel allein für diese Schriften, das ist der größte Teil der Ladezeit des Packs.

Läuft in der CI auf einer Kopie des Packs direkt vor dem Zippen (.github/workflows/build.yml). Die Dateien im Repo bleiben
vollständig: die Bau-Werkzeuge und das Bedrock-Pack arbeiten weiter mit allen Verschiebungen.

Aufruf: python3 tools/prune_fonts.py <pack-ordner>      (Tabelle: tools/font_usage.py)

Ein Eintrag fällt nur weg, wenn ALLE seine Zeichen in der Tabelle stehen und keines diese Verschiebung nennt. So kann
das Plugin (ui/FontUsage.java, liest dieselbe Tabelle) nie ein Zeichen in einer gestrichenen Verschiebung zeichnen.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import font_usage  # noqa: E402


def prune(pack, table):
    fdir = os.path.join(pack, "assets/kuby/font/k")
    removed = kept = 0
    for shift in range(font_usage.SHIFTS):
        path = os.path.join(fdir, "b%d.json" % shift)
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        out = []
        for p in data["providers"]:
            if p["type"] == "bitmap":
                chars = {ord(c) for row in p["chars"] for c in row if c != "\u0000"}
                if chars and all(c in table for c in chars) and not any(shift in table[c] for c in chars):
                    removed += 1
                    continue
                kept += 1
            out.append(p)
        if len(out) != len(data["providers"]):
            data["providers"] = out
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                json.dump(data, f, separators=(",", ":"))
    return removed, kept


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)
    table = font_usage.read_table(font_usage.TABLE)
    removed, kept = prune(sys.argv[1], table)
    print("Schrift-Einträge gestrichen: %d, geblieben: %d (Tabelle: %d Zeichen)" % (removed, kept, len(table)))
