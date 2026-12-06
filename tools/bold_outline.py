"""Dicke, präsente Kontur für Icons (Test des Besitzers: „Mache die schwarzen Ränder zum Testen bei 10 Icons mal dicker
und präsenter“).

Aus der 1-px-Kontur wird eine 2-px-Kontur:
- außen kommt ein Ring dazu (4er-Nachbarschaft, damit die Ecken rund bleiben und keine Klötze entstehen),
- die vorhandene dunkle Randlinie wird satt fast schwarz (Halbdunkel am Rand wird zur Kontur),
- wo die Grafik den Bildrand berührt und außen kein Platz ist, wird die Randreihe innen zur Kontur. So bleiben Größe
  und Lage der Grafik im Menü gleich (Canvas und KitData unverändert).
Die Konturfarbe ist fast schwarz und leicht in der Farbe des Nachbarpixels getönt (STYLE.md: nie reines #000000).
Halbdurchsichtige Schein-Pixel um die Grafik fallen weg, damit die neue Kante scharf bleibt.
"""
from PIL import Image

# die 10 Testgrafiken (Juwelenshop, tools/assets/jewelshop/art_<name>.png)
TEST_JEWELSHOP = {"rank_vip", "rank_platin", "rank_devil", "rank_legend", "pack_starter", "pack_profi",
                  "pack_ultimate", "crown", "ticket", "crate"}

N4 = ((1, 0), (-1, 0), (0, 1), (0, -1))


def _lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def _ink(c):
    """Fast schwarz, leicht in Richtung der Nachbarfarbe getönt."""
    return (int(6 + c[0] * 0.07), int(5 + c[1] * 0.06), int(6 + c[2] * 0.07), 255)


def bold(img, dark=110):
    img = img.convert("RGBA")
    w, h = img.size
    src = img.load()
    solid = [[src[x, y][3] >= 128 for y in range(h)] for x in range(w)]
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = out.load()
    for x in range(w):
        for y in range(h):
            if solid[x][y]:
                px[x, y] = src[x, y][:3] + (255,)
    for x in range(w):
        for y in range(h):
            if solid[x][y]:
                c = src[x, y]
                at_edge = x in (0, w - 1) or y in (0, h - 1)
                outer = any(0 <= x + dx < w and 0 <= y + dy < h and not solid[x + dx][y + dy] for dx, dy in N4)
                # Randpixel: dunkle werden satte Kontur; am Bildrand (außen kein Platz) jede Randreihe
                if (outer and _lum(c) < dark) or (at_edge and (outer or _lum(c) < dark * 1.6)):
                    px[x, y] = _ink(c)
                continue
            nb = [src[x + dx, y + dy] for dx, dy in N4 if 0 <= x + dx < w and 0 <= y + dy < h and solid[x + dx][y + dy]]
            if nb:
                # Ring außen, getönt nach dem hellsten Nachbarn (der gibt die Farbe der Fläche dahinter)
                px[x, y] = _ink(max(nb, key=_lum))
    return out


if __name__ == "__main__":
    import sys

    bold(Image.open(sys.argv[1])).save(sys.argv[2])
