"""Bilder der SMP-Spawner (15.12.2026) im Stil der Skyblock-Generatoren (Lucas Lieblingsstil): derselbe Käfig je Qualität
(Normal, Silber, Gold, Diamant) aus build_generator_art.art, in der Mitte statt des Symbols der Kopf des Mobs als kleiner
Würfel in 3/4-Ansicht (Front, Deckel hell, Seite dunkel, 1 px Kontur), wie das kleine drehende Tier im Spawner.
Glühen im Käfig in der Farbe des Tiers.

Die Köpfe kommen aus den Vanilla-Texturen (KUBY_VANILLA = Ordner mit assets/minecraft/...), wie die Item-Bilder beim
Pack-Bau. Tiere ohne passenden Kopf (Magmawürfel, Silberfischchen, Kaninchen) bekommen ein gezeichnetes Symbol.

Ergebnis: tools/assets/spawners/art_<tier>[_<qualität>].png (32 px) und uebersicht.png (Kontaktbogen, 4-fach).
Ins Pack (Sprites sp_<tier>...) erst nach Freigabe durch Luca; bis dahin zeigt das Menü den Mob-Generator-Käfig.
"""
import os
import sys

from PIL import Image, ImageDraw

import build_generator_art as gen
from build_hub_icons import Art, mix, rgb, INK

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "assets", "spawners")

# Tier -> (Textur, Front x,y,w,h, Deckel x,y,w,h, Seite x,y,w,h, Maßstab, Glühen, Zusatz-Ebenen)
STD = ((8, 8, 8, 8), (8, 0, 8, 8), (0, 8, 8, 8))
HEADS = {
    "zombie": ("zombie/zombie.png",) + STD + (1, "7AD86A"),
    "husk": ("zombie/husk.png",) + STD + (1, "E8C87A"),
    "drowned": ("zombie/drowned.png",) + STD + (1, "5AD8C8"),
    "skeleton": ("skeleton/skeleton.png",) + STD + (1, "E8E4DA"),
    "stray": ("skeleton/stray.png",) + STD + (1, "9AD8F0"),
    "wither_skeleton": ("skeleton/wither_skeleton.png",) + STD + (1, "8A6AF0"),
    "creeper": ("creeper/creeper.png",) + STD + (1, "6AF06A"),
    "enderman": ("enderman/enderman.png",) + STD + (1, "C86AF0"),
    "blaze": ("blaze.png",) + STD + (1, "FFB02A"),
    "zombified_piglin": ("piglin/zombified_piglin.png", (8, 8, 10, 8), (8, 0, 10, 8), (0, 8, 8, 8), 1, "F0A08A"),
    "witch": ("witch.png", (8, 8, 8, 10), (8, 0, 8, 8), (0, 8, 8, 10), 1, "B06AF0"),
    "iron_golem": ("iron_golem/iron_golem.png", (8, 8, 8, 10), (8, 0, 8, 8), (0, 8, 8, 10), 1, "D8D8D0"),
    "pig": ("pig/temperate_pig.png",) + STD + (1, "F0A0B0"),
    "cow": ("cow/temperate_cow.png", (6, 6, 8, 8), (6, 0, 8, 6), (0, 6, 6, 8), 1, "D8B890"),
    "mooshroom": ("cow/red_mooshroom.png", (6, 6, 8, 8), (6, 0, 8, 6), (0, 6, 6, 8), 1, "F06A5A"),
    "chicken": ("chicken/temperate_chicken.png", (3, 3, 4, 6), (3, 0, 4, 3), (0, 3, 3, 6), 2, "FFE070"),
    "sheep": ("sheep/sheep.png", (8, 8, 6, 6), (8, 0, 6, 8), (0, 8, 8, 6), 1, "F0F0F0"),
    "spider": ("spider/spider.png", (40, 12, 8, 8), (40, 4, 8, 8), (32, 12, 8, 8), 1, "F05A5A"),
    "cave_spider": ("spider/cave_spider.png", (40, 12, 8, 8), (40, 4, 8, 8), (32, 12, 8, 8), 1, "5AB8F0"),
    "slime": ("slime/slime.png",) + STD + (1, "8AF06A"),
    "squid": ("squid/squid.png", (12, 12, 12, 16), (12, 0, 12, 12), (0, 12, 12, 16), 0.5, "5A8AF0"),
    "glow_squid": ("squid/glow_squid.png", (12, 12, 12, 16), (12, 0, 12, 12), (0, 12, 12, 16), 0.5, "5AF0D8"),
    "guardian": ("guardian.png", (16, 16, 12, 12), (16, 0, 12, 16), (0, 16, 16, 12), 0.67, "5AD8C8"),
}
# Leuchtende Augen (eigene Textur, gleiche Stelle wie der Kopf)
EYES = {"enderman": "enderman/enderman_eyes.png", "spider": "spider_eyes.png", "cave_spider": "spider_eyes.png"}
# Zusätze vorn auf dem Gesicht: Tier -> [(Textur-Rechteck, Ziel x,y im Gesicht)]
EXTRA = {
    "pig": [((17, 17, 4, 3), (2, 4))],
    "chicken": [((16, 2, 4, 2), (0, 2)), ((16, 6, 2, 2), (1, 4))],
}
SYMBOLS = {"magma_cube": "FF8A3A", "silverfish": "B8C2CC", "rabbit": "D8B890"}


def vanilla():
    v = os.environ.get("KUBY_VANILLA", "")
    for base in (v, os.path.join(v, "assets", "minecraft", "textures", "entity")):
        if base and os.path.isdir(os.path.join(base, "zombie")):
            return base
    if v and os.path.isdir(os.path.join(v, "assets")):
        return os.path.join(v, "assets", "minecraft", "textures", "entity")
    sys.exit("KUBY_VANILLA zeigt nicht auf die Vanilla-Assets (assets/minecraft/textures/entity)")


def _crop(tex, r, scale):
    x, y, w, h = r
    s = 64 / 64
    img = tex.crop((x, y, x + w, y + h))
    if scale != 1:
        img = img.resize((max(1, round(w * scale)), max(1, round(h * scale))), Image.NEAREST)
    return img


def _shade(img, f, warm=False):
    px = img.load()
    for yy in range(img.height):
        for xx in range(img.width):
            r, g, b, a = px[xx, yy]
            if not a:
                continue
            if f >= 1:
                c = mix((r, g, b), (255, 244, 220) if warm else (255, 255, 255), f - 1)
            else:
                c = mix((r, g, b), (18, 20, 34), 1 - f)
            px[xx, yy] = c + (a,)
    return img


def head(kind, root):
    """16-px-Bild: Kopf als Würfel in 3/4-Ansicht, Licht oben links (Deckel warm hell, Seite rechts kühl dunkel)."""
    path, front, top, side, scale, _glow = HEADS[kind]
    tex = Image.open(os.path.join(root, path)).convert("RGBA")
    k = 1  # UV-Angaben in Pixeln der Textur (auch bei der 128er Eisengolem-Textur)
    sc = lambda r: tuple(round(v * k) for v in r)
    fs = scale / k
    fr = _crop(tex, sc(front), fs)
    eyes = EYES.get(kind)
    if eyes:
        et = Image.open(os.path.join(root, eyes)).convert("RGBA")
        fr.alpha_composite(_crop(et, sc(front), fs))
    for r, (dx, dy) in EXTRA.get(kind, []):
        fr.alpha_composite(_crop(tex, sc(r), fs), (round(dx * scale), round(dy * scale)))
    fw, fh = fr.size
    d = max(3, min(5, fw // 2))  # Tiefe des Würfels in Pixeln (Deckel und Seite)
    tp = _shade(_crop(tex, sc(top), fs).resize((fw, d), Image.NEAREST), 1.18, warm=True)
    sd = _shade(_crop(tex, sc(side), fs).resize((d, fh), Image.NEAREST), 0.62)
    W = fw + d + 2
    Hh = fh + d + 2
    img = Image.new("RGBA", (W, Hh), (0, 0, 0, 0))
    ox, oy = 1, 1 + d
    img.alpha_composite(fr, (ox, oy))
    # Deckel: Zeile i (von unten) um i+1 nach rechts verschoben
    tpx = tp.load()
    px = img.load()
    for row in range(d):
        yy = oy - 1 - row
        src = d - 1 - row
        for xx in range(fw):
            c = tpx[xx, src]
            if c[3]:
                px[ox + xx + row + 1, yy] = c
    # Seite: Spalte j um j+1 nach oben verschoben
    spx = sd.load()
    for col in range(d):
        for yy in range(fh):
            c = spx[col, yy]
            if c[3]:
                px[ox + fw + col, oy + yy - col - 1] = c
    # Lichtkante oben links an der Front, Kontur außen fast schwarz (kühl getönt)
    for xx in range(fw):
        c = px[ox + xx, oy]
        if c[3]:
            px[ox + xx, oy] = mix(c[:3], (255, 246, 226), 0.22) + (c[3],)
    ink = mix((26, 22, 40), INK, 0.5)
    mask = [[px[x, y][3] > 40 for x in range(W)] for y in range(Hh)]
    for y in range(Hh):
        for x in range(W):
            if mask[y][x]:
                continue
            if any(0 <= x + dx < W and 0 <= y + dy < Hh and mask[y + dy][x + dx] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = ink + (255,)
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    if W > 16 or Hh > 16:
        img = img.resize((min(W, 16), min(Hh, 16)), Image.NEAREST)
    out.alpha_composite(img, ((16 - img.width) // 2, (16 - img.height) // 2))
    return out


def symbol(kind):
    """Gezeichnetes Symbol für Tiere ohne passenden Würfel-Kopf."""
    a = Art(16)
    if kind == "magma_cube":
        a.rect(2, 3, 13, 13, "6A1E10")
        a.rect(3, 6, 12, 8, "FF8A3A", mode="soft", edge=False)
        a.rect(3, 10, 12, 11, "E85A20", mode="soft", edge=False)
        a.dots([(5, 7), (10, 7)], "FFE070")
        a.dots([(3, 4), (4, 4)], "A83A1A")
    elif kind == "silverfish":
        a.ellipse(1, 5, 14, 11, "8A96A8")
        a.line([(4, 6), (4, 10)], "5C6676", 1, mode="flat", edge=False)
        a.line([(8, 5), (8, 11)], "5C6676", 1, mode="flat", edge=False)
        a.line([(11, 6), (11, 10)], "5C6676", 1, mode="flat", edge=False)
        a.dots([(2, 7)], "1A1A20")
        a.dots([(5, 6), (9, 6)], "D8E2EE")
    else:  # rabbit
        a.ellipse(3, 6, 12, 14, "B08A60")
        a.rect(4, 1, 5, 7, "B08A60")
        a.rect(10, 1, 11, 7, "B08A60")
        a.dots([(5, 9), (10, 9)], "1A1A20")
        a.dots([(7, 11), (8, 11)], "F0A0B0")
        a.dots([(4, 2), (10, 2)], "E8C8A8")
    return a.render()


class _Core:
    def __init__(self, img):
        self.img = img

    def render(self):
        return self.img


def build():
    root = vanilla()
    os.makedirs(OUT, exist_ok=True)
    kinds = list(HEADS) + list(SYMBOLS)
    sheet_rows = []
    for kind in kinds:
        core = head(kind, root) if kind in HEADS else symbol(kind)
        key = "sp_" + kind
        gen.CORES[key] = lambda n=16, c=core: _Core(c)
        gen.GLOW[key] = HEADS[kind][5] if kind in HEADS else SYMBOLS[kind]
        row = []
        for q in gen.QUALITIES:
            img = gen.art(key, q)
            name = kind if q == "normal" else kind + "_" + q
            img.save(os.path.join(OUT, "art_%s.png" % name))
            row.append(img)
        sheet_rows.append((kind, row))
    # Kontaktbogen 4-fach: eine Zeile je Tier, vier Qualitäten
    cell = 32 * 4 + 8
    sheet = Image.new("RGBA", (cell * 4 + 150, cell * len(sheet_rows)), (33, 24, 16, 255))
    dr = ImageDraw.Draw(sheet)
    for i, (kind, row) in enumerate(sheet_rows):
        dr.text((6, i * cell + cell // 2 - 6), kind, fill=(230, 220, 200, 255))
        for j, img in enumerate(row):
            sheet.alpha_composite(img.resize((128, 128), Image.NEAREST), (150 + j * cell + 4, i * cell + 4))
    sheet.save(os.path.join(OUT, "uebersicht.png"))
    return kinds


if __name__ == "__main__":
    print(len(build()), "Spawner-Bilder je 4 Qualitäten nach", OUT)
