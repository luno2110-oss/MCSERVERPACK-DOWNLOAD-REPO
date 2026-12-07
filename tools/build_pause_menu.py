"""Pause-Menü (Esc) im Stil der Chaos-Referenz vom 07.12.: KUBY-Logo über den Knöpfen, eigene Knopftexte und ein
Discord-Banner unter dem letzten Knopf. Nur über das Resourcepack (Sprachdateien und Standard-Schrift):

- Das Logo ist eine Glyphe der Standard-Schrift (minecraft:default, Zeichen U+F8F0), die weit über die Grundlinie
  ragt. Sie steht im Text des obersten Knopfs („Weiter auf Kuby“). Minecraft 1.21.11 setzt das Knopf-Raster bei 25 %
  der freien Höhe und lässt über dem ersten Knopf 50 px frei (PauseScreen.MENU_PADDING_TOP); die Überschrift „Spielmenü“
  steht dagegen fest bei y = 40. Am Knopf hängt das Logo also bei jeder Fenstergröße direkt über den Knöpfen.
- Das Banner (U+F8F1) hängt genauso unter dem Text des letzten Knopfs („Bis bald auf Kuby!“) und ragt nach unten.
- Leerzeichen mit eigener Breite (U+F8F2 ...) schieben Logo und Banner mittig über den Knopf und den Text zurück, so
  bleibt die gemessene Textbreite die des Knopftexts (sonst würde Minecraft den Text scrollen und abschneiden).
- Die Überschrift „Spielmenü“ ist leer (sie läge bei kleinen Fenstern im Logo).

Ergebnis: assets/minecraft/font/default.json (Provider werden mit Vanilla zusammengeführt), Texturen unter
assets/kuby/textures/font/pause_*.png, assets/minecraft/lang/{de_de,en_us,en_gb,de_at,de_ch}.json.
"""
import json
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

LOGO, BANNER = "", ""
SPACE_FIRST = 0xF8F2
SCALE = 2           # Logo-Pixel je GUI-Pixel
BTN_TEXT_DY = 6     # Knopftext beginnt 6 px unter der Knopf-Oberkante (Knopf 20 hoch, Text 9)

TEXTS = {
    "de": dict(back="Weiter auf Kuby", bye="Bis bald auf Kuby!", line1=("TRITT UNSEREM ", "DISCORD", " BEI"),
               line2="für Events, Updates und Vorteile!"),
    "en": dict(back="Continue on Kuby", bye="See you on Kuby!", line1=("JOIN OUR ", "DISCORD", ""),
               line2="for events, updates and perks!"),
}
LANGS = {"de_de": "de", "de_at": "de", "de_ch": "de", "en_us": "en", "en_gb": "en"}


def logo_image(pack=None):
    """Schriftzug „KUBY NETWORK“ (Besitzer 07.12.: „Kuby Network bitte“) im Stil der Scoreboard-Logos: KUBY in Gold,
    NETWORK in Silber darunter (build_sb_pack.logo, schmale Buchstaben wie bei SKYBLOCK), zugeschnitten."""
    import build_sb_pack
    img = build_sb_pack.logo("NETWORK", font=build_sb_pack.NARROW)
    img.load()[img.width - 1, img.height - 1] = (0, 0, 0, 0)
    return img.crop(img.getbbox())


class Ascii:
    """Vanilla-Schrift (8 px) zum Zeichnen des Banners, Breiten wie im Spiel."""

    def __init__(self, vroot):
        import build_kit
        self.glyphs = {}
        for p in build_kit.vanilla_providers(vroot):
            if p.get("height", 8) != 8:
                continue
            img = Image.open(os.path.join(vroot, "assets/minecraft/textures", p["file"].split(":", 1)[1])).convert("RGBA")
            rows = p["chars"]
            cw, ch = img.width // len(rows[0]), img.height // len(rows)
            for j, row in enumerate(rows):
                for i, c in enumerate(row):
                    if c in self.glyphs or c == "\u0000":
                        continue
                    cell = img.crop((i * cw, j * ch, (i + 1) * cw, (j + 1) * ch))
                    if cw != 8:
                        cell = cell.resize((8, 8), Image.NEAREST)
                    bb = cell.getchannel("A").getbbox()
                    self.glyphs[c] = (cell, (bb[2] if bb else 0) + 1)
        self.widths = build_kit.text_widths(vroot)

    def width(self, s):
        return sum(self.widths.get(c, 6) for c in s)

    UML = {"ä": "a", "ö": "o", "ü": "u", "Ä": "A", "Ö": "O", "Ü": "U"}

    def draw(self, img, x, y, s, color, shadow=True):
        for c in s:
            if c in self.UML:  # Umlaut: Grundbuchstabe und zwei Punkte darüber
                base = self.UML[c]
                top = 0 if base.islower() else -1
                for dx in (0, 4):
                    for ox, oy, col in ((1, 1, tuple(v // 4 for v in color)), (0, 0, color)):
                        if shadow or (ox, oy) == (0, 0):
                            img.putpixel((x + dx + ox, y + top + oy), col + (255,))
                x = self.draw(img, x, y, base, color, shadow)
                continue
            if c == " ":
                x += 4
                continue
            cell, adv = self.glyphs.get(c, (None, 6))
            if cell is not None:
                a = cell.getchannel("A")
                if shadow:
                    sh = Image.new("RGBA", cell.size, tuple(v // 4 for v in color) + (255,))
                    img.paste(sh, (x + 1, y + 1), a)
                col = Image.new("RGBA", cell.size, color + (255,))
                img.paste(col, (x, y), a)
            x += self.widths.get(c, adv)
        return x


def banner_image(font, t):
    """Banner 204 x 40 im goldenen Kasten der Kuby-Dialoge, zwei Zeilen, DISCORD in Blurple."""
    import build_kit
    img = build_kit.draw_box(204, 40, "gold").convert("RGBA")
    pre, mid, post = t["line1"]
    w1 = font.width(pre + mid + post)
    x = (204 - w1) // 2
    x = font.draw(img, x, 9, pre, (255, 236, 180))
    x = font.draw(img, x, 9, mid, (114, 137, 255))
    font.draw(img, x, 9, post, (255, 236, 180))
    w2 = font.width(t["line2"])
    font.draw(img, (204 - w2) // 2, 22, t["line2"], (235, 220, 190))
    return img


def build(out, vroot):
    font = Ascii(vroot)
    tex = os.path.join(out, "assets/kuby/textures/font")
    os.makedirs(tex, exist_ok=True)

    # Logo: Zelle = Logo oben, darunter frei, damit die Glyphe weit über die Grundlinie ragen darf (ascent <= height)
    logo = logo_image(out)
    lw, lh = logo.size
    pad = 10
    cell = Image.new("RGBA", (lw, lh + pad), (0, 0, 0, 0))
    cell.alpha_composite(logo, (0, 0))
    cell.save(os.path.join(tex, "pause_logo.png"))
    logo_h = (lh + pad) * SCALE
    # Unterkante des Logos 4 px über dem Knopf: Oberkante = Knopf - 4 - lh*SCALE; Text-Oberkante = Knopf + 6,
    # Glyphen-Oberkante = Text-Oberkante + 7 - ascent
    logo_ascent = BTN_TEXT_DY + 7 + 4 + lh * SCALE
    assert logo_ascent <= logo_h, (logo_ascent, logo_h)
    logo_adv = lw * SCALE + 1

    providers = [{"type": "bitmap", "file": "kuby:font/pause_logo.png", "height": logo_h, "ascent": logo_ascent,
                  "chars": [LOGO]}]

    spaces = {}

    def space(adv):
        for ch, a in spaces.items():
            if a == adv:
                return ch
        ch = chr(SPACE_FIRST + len(spaces))
        spaces[ch] = adv
        return ch

    def framed(glyph, glyph_w, text):
        """Glyphe mittig über dem Text, danach zurück zum Textanfang: gemessene Breite = Breite des Texts."""
        tw = font.width(text)
        s1 = (tw - glyph_w) // 2
        return space(s1) + glyph + space(-(s1 + glyph_w)) + text

    langs = {}
    banners = {}
    for code in sorted(TEXTS):
        t = TEXTS[code]
        b = banner_image(font, t)
        name = "pause_banner_%s.png" % code
        b.save(os.path.join(tex, name))
        ch = BANNER if code == "de" else "\uf8ef"
        banners[code] = ch
        # Banner 6 px unter dem Knopf: Knopf-Unterkante = Text-Oberkante + 14; Oberkante Banner = Text + 20
        providers.append({"type": "bitmap", "file": "kuby:font/" + name, "height": 40, "ascent": 7 - 20,
                          "chars": [ch]})
        langs[code] = {
            "menu.game": "",
            "menu.returnToGame": framed(LOGO, logo_adv, t["back"]),
            "menu.disconnect": framed(ch, 205, t["bye"]),
        }
    providers.insert(0, {"type": "space", "advances": spaces})

    fdir = os.path.join(out, "assets/minecraft/font")
    os.makedirs(fdir, exist_ok=True)
    with open(os.path.join(fdir, "default.json"), "w", encoding="utf-8") as f:
        json.dump({"providers": providers}, f, ensure_ascii=False, indent=1)
    ldir = os.path.join(out, "assets/minecraft/lang")
    os.makedirs(ldir, exist_ok=True)
    for lang, code in LANGS.items():
        with open(os.path.join(ldir, lang + ".json"), "w", encoding="utf-8") as f:
            json.dump(langs[code], f, ensure_ascii=False, indent=1)
    print("ok Pause-Menü: Logo %dx%d, Banner de/en, %d Sprachen" % (lw * SCALE, lh * SCALE, len(LANGS)))


def preview(out, vroot, path):
    """Grobe Vorschau 1x (GUI-Pixel) wie bei 1080p, GUI-Größe 2: Knöpfe, Logo, Banner."""
    build(out, vroot)
    import build_kit
    font = Ascii(vroot)
    W, H = 427, 240
    img = Image.new("RGBA", (W, H), (40, 46, 40, 255))
    grid_h = 50 + 20 + 4 * 24
    top = int((H - grid_h) * 0.25) + 50
    cx = W // 2
    logo = Image.open(os.path.join(out, "assets/kuby/textures/font/pause_logo.png"))
    logo = logo.resize((logo.width * SCALE, logo.height * SCALE), Image.NEAREST)
    lh = logo_image(out).height * SCALE
    img.alpha_composite(logo, (cx - logo.width // 2, top - 4 - lh))
    rows = [("Weiter auf Kuby", 204)], [("Fortschritte", 98), ("Statistiken", 98)], \
        [("Feedback ...", 98), ("Server-Links ...", 98)], [("Optionen ...", 98), ("Spieler melden", 98)], \
        [("Bis bald auf Kuby!", 204)]
    y = top
    for row in rows:
        x = cx - 102
        for label, w in row:
            btn = Image.open(os.path.join(out, "assets/minecraft/textures/gui/sprites/widget/button.png")).convert("RGBA")
            b = Image.new("RGBA", (w, 20))
            b.alpha_composite(btn.crop((0, 0, w - 6, 20)), (0, 0))
            b.alpha_composite(btn.crop((194, 0, 200, 20)), (w - 6, 0))
            img.alpha_composite(b, (x, y))
            font.draw(img, x + (w - font.width(label)) // 2, y + 6, label, (255, 255, 255))
            x += w + 6
        y += 24
    banner = Image.open(os.path.join(out, "assets/kuby/textures/font/pause_banner_de.png"))
    img.alpha_composite(banner, (cx - 102, y - 24 + 26))
    img.resize((W * 3, H * 3), Image.NEAREST).save(path)


if __name__ == "__main__":
    pack = sys.argv[1] if len(sys.argv) > 1 else "resourcepack/KubyUI"
    v = os.environ["KUBY_VANILLA"]
    if len(sys.argv) > 2:
        preview(pack, v, sys.argv[2])
    else:
        build(pack, v)
