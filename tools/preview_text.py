"""Vorschau für Dialog-Text mit eigenen Schriften: zeichnet eine Text-Komponente (JSON) wie Minecraft.

Aufruf: python3 tools/preview_text.py <komponente.json> <pack-ordner> <vanilla-ordner> <bild.png> [skala]
Nur zum Entwickeln. Meldet außerdem Zeichen einer Zeile, die sich mit verschiedenen Texturen überdecken
(nur zur Info: ab 1.21.6 zeichnet Minecraft eine Zeile in Textreihenfolge).
"""
import json
import os
import sys

from PIL import Image

NAMED = {"black": 0x000000, "dark_blue": 0x0000AA, "dark_green": 0x00AA00, "dark_aqua": 0x00AAAA,
         "dark_red": 0xAA0000, "dark_purple": 0xAA00AA, "gold": 0xFFAA00, "gray": 0xAAAAAA, "dark_gray": 0x555555,
         "blue": 0x5555FF, "green": 0x55FF55, "aqua": 0x55FFFF, "red": 0xFF5555, "light_purple": 0xFF55FF,
         "yellow": 0xFFFF55, "white": 0xFFFFFF}


class Fonts:
    def __init__(self, roots):
        self.roots = roots
        self.cache = {}
        self.images = {}

    def path(self, kind, ident, ext):
        ns, p = ident.split(":", 1) if ":" in ident else ("minecraft", ident)
        for r in self.roots:
            f = os.path.join(r, "assets", ns, kind, p + ext)
            if os.path.exists(f):
                return f
        return None

    def image(self, ident):
        if ident not in self.images:
            ns, p = ident.split(":", 1)
            f = None
            for r in self.roots:
                c = os.path.join(r, "assets", ns, "textures", p)
                if os.path.exists(c):
                    f = c
                    break
            self.images[ident] = Image.open(f).convert("RGBA") if f else None
        return self.images[ident]

    def providers(self, font):
        if font in self.cache:
            return self.cache[font]
        f = self.path("font", font, ".json")
        out = []
        if f:
            for p in json.load(open(f, encoding="utf-8"))["providers"]:
                if p["type"] == "reference":
                    out.extend(self.providers(p["id"]))
                elif p["type"] in ("space", "bitmap"):
                    out.append(p)
        self.cache[font] = out
        return out

    def glyph(self, font, ch):
        """(advance, image oder None, ascent, scale, texture-id)"""
        for p in self.providers(font):
            if p["type"] == "space":
                if ch in p["advances"]:
                    return p["advances"][ch], None, 0, 1, None
                continue
            for r, row in enumerate(p["chars"]):
                c = row.find(ch)
                if c >= 0:
                    img = self.image(p["file"])
                    if img is None:
                        return 6, None, 0, 1, None
                    cw = img.width // len(row)
                    chh = img.height // len(p["chars"])
                    cell = img.crop((c * cw, r * chh, (c + 1) * cw, (r + 1) * chh))
                    h = p.get("height", 8)
                    scale = h / chh
                    bbox = cell.getchannel("A").getbbox()
                    w = bbox[2] if bbox else 0
                    adv = int(0.5 + w * scale) + 1
                    if scale != 1:
                        cell = cell.resize((max(1, round(cw * scale)), max(1, round(chh * scale))), Image.NEAREST)
                    return adv, cell, p["ascent"], scale, (p["file"], font)
        return 6, None, 0, 1, None


def color_of(v):
    if v is None:
        return None
    if isinstance(v, str):
        if v.startswith("#"):
            return int(v[1:], 16)
        return NAMED.get(v, 0xFFFFFF)
    return v


def flatten(comp, style, out):
    if isinstance(comp, str):
        out.extend((ch, style) for ch in comp)
        return
    if isinstance(comp, list):
        for c in comp:
            flatten(c, style, out)
        return
    st = dict(style)
    for k in ("color", "font", "bold", "shadow_color"):
        if k in comp:
            st[k] = comp[k]
    if "click_event" in comp or "clickEvent" in comp:
        st["click"] = True
    if "sprite" in comp:
        # Sprite-Objekt (8 px breit); Effekt-Sprites zeichnet fx_overlay wie der Shader im Pack
        out.append(("\uE000", dict(st, sprite=comp["sprite"])))
    text = comp.get("text", "")
    out.extend((ch, st) for ch in text)
    for c in comp.get("extra", []):
        flatten(c, st, out)


def tint(cell, rgb, alpha_scale=1.0):
    r, g, b = (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255
    px = cell.load()
    out = Image.new("RGBA", cell.size, (0, 0, 0, 0))
    po = out.load()
    for y in range(cell.height):
        for x in range(cell.width):
            cr, cg, cb, ca = px[x, y]
            if ca:
                po[x, y] = (cr * r // 255, cg * g // 255, cb * b // 255, int(ca * alpha_scale))
    return out


def fx_header(root, sprite):
    """Kopfzeile eines Effekt-Sprites (tools/build_fx.py): Art, Rand, Schalter, Farbe; None ohne Kennung."""
    ns, path = sprite.split(":", 1)
    f = os.path.join(root, "assets", ns, "textures", path + ".png")
    if not os.path.exists(f):
        return None
    im = Image.open(f).convert("RGBA")
    px = im.load()
    if px[0, 0] != (255, 0, 254, 1):
        return None
    k = px[2, 0]
    return {"type": k[0], "margin": k[1], "flags": k[2], "color": px[3, 0][:3], "color2": px[4, 0][:3], "img": im.crop((0, 0, 32, 32))}


def fx_draw(img, fx, x0, y0, w, h, t=0.18):
    """Bild des Effekts zur Zeit t (0..1 im Takt), wie rendertype_text.fsh (Pixel für Pixel)."""
    import math
    m, col, typ = fx["margin"], fx["color"], fx["type"]
    t = (t - (x0 / 1100 + y0 / 1700)) % 1.0  # versetzt nach Lage wie im Shader
    pulse = 0.5 + 0.5 * math.sin(t * 2 * math.pi)
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    lp = layer.load()

    def put(px_, py_, c, a):
        if 0 <= px_ < img.width and 0 <= py_ < img.height and a > 0.004:
            lp[px_, py_] = tuple(int(v) for v in c) + (int(min(1.0, a) * 255),)
    for ly in range(-m, h + m):
        for lx in range(-m, w + m):
            qx, qy = lx + 0.5, ly + 0.5
            gx, gy = x0 + lx, y0 + ly
            if typ == 0:
                dx = max(-qx, qx - w, 0.0)
                dy = max(-qy, qy - h, 0.0)
                d = math.hypot(dx, dy)
                if d <= 0 or d > m:
                    continue
                k = 1 - (d - 0.5) / m
                a = k * k * (0.22 + 0.16 * pulse) + (0.10 + 0.10 * pulse if d < 1.5 else 0)
                c = col
                if fx["flags"] & 1:
                    # Funke rundum wie im Shader (around(): im Uhrzeigersinn ab oben links)
                    cx, cy = min(max(qx, 0), w), min(max(qy, 0), h)
                    ddx, ddy = abs(qx - cx), abs(qy - cy)
                    if cy <= 0 or (qy < 0 and ddy >= ddx):
                        pos = cx
                    elif cx >= w:
                        pos = w + cy
                    elif cy >= h:
                        pos = w + h + (w - cx)
                    else:
                        pos = 2 * w + h + (h - cy)
                    sv = (pos / (2 * (w + h)) - t) % 1.0
                    sp = (sv - 0.985) / 0.015 if sv > 0.985 else 0.0
                    tail = (sv - 0.9) / 0.1 if sv > 0.9 else 0.0
                    sp = max(sp, tail * 0.45) * min(max(1 - (d - 0.5) / 3, 0), 1)
                    a += sp * 0.7
                    c = tuple(col[i] + ((255, 247, 230)[i] - col[i]) * sp * 0.6 for i in range(3))
                put(gx, gy, c, min(a, 0.85))
            elif typ == 1:
                if qx < 2 or qy < 2 or qx > w - 2 or qy > h - 2:
                    continue
                run = t / 0.5
                if run > 1:
                    continue
                center = run * (w + h * 0.7 + 40) - 20
                sv = qx + (h - qy) * 0.7
                dd = abs(sv - center)
                a = 0.26 if dd < 3 else 0.12 if dd < 7 else 0
                if abs(sv - center + 13) < 1.5:
                    a = max(a, 0.14)
                put(gx, gy, col, a)
            elif typ == 2:
                cx, cy = w / 2, h / 2
                d = math.hypot(qx - cx, qy - cy)
                r = min(w, h) / 2
                if d <= r:
                    c = tuple(min(255, v * (0.75 + 0.5 * pulse) + 40 * pulse) for v in col)
                    put(gx, gy, c, 1)
                elif d - r <= m:
                    k = 1 - (d - r) / m
                    put(gx, gy, col, k * k * 0.55 * pulse)
            elif typ == 3:
                if 0 <= lx < w and 0 <= ly < h:
                    c = fx["img"].getpixel((int(qx / w * 32), int(qy / h * 32)))
                    if c[3] >= 26:
                        lp[gx, gy] = c
            elif typ == 4:
                hum = 0.9 + 0.1 * math.sin(t * 2 * math.pi * 3)
                if fx["flags"] & 1 and (0.70 < t < 0.715 or 0.735 < t < 0.745):
                    hum *= 0.35
                c = col
                if fx["flags"] & 2:
                    cx, cy = min(max(qx, 0), w), min(max(qy, 0), h)
                    ddx, ddy = abs(qx - cx), abs(qy - cy)
                    if cy <= 0 or (qy < 0 and ddy >= ddx):
                        pos = cx
                    elif cx >= w:
                        pos = w + cy
                    elif cy >= h:
                        pos = w + h + (w - cx)
                    else:
                        pos = 2 * w + h + (h - cy)
                    g = 0.5 + 0.5 * math.sin((pos / (2 * (w + h)) - t) * 2 * math.pi * 2)
                    c = tuple(col[i] + (fx["color2"][i] - col[i]) * g for i in range(3))
                rr = min(9.0, min(w, h) / 2)
                ex, ey = abs(qx - w / 2) - (w / 2 - rr), abs(qy - h / 2) - (h / 2 - rr)
                sd = math.hypot(max(ex, 0), max(ey, 0)) + min(max(ex, ey), 0) - rr
                dout = sd
                if dout <= 0:
                    din = -sd
                    if din < 1:
                        put(gx, gy, c, 0.8 * hum)
                    elif din < 2:
                        put(gx, gy, tuple(v + (255 - v) * 0.6 for v in c), 0.95 * hum)
                    elif din < 3:
                        put(gx, gy, tuple(min(255, v * 1.15 + 13) for v in c), 0.9 * hum)
                    elif din < 6:
                        k = 1 - (din - 3) / 3
                        put(gx, gy, c, k * k * 0.22 * hum)
                elif dout <= m:
                    k = 1 - (dout - 0.5) / m
                    a = k * k * 0.6 * hum
                    if 0 <= qx <= w and 0 <= qy <= h:
                        bgc = (18, 15, 26)
                        put(gx, gy, tuple(bgc[i] + (c[i] - bgc[i]) * a for i in range(3)), 1.0)
                    else:
                        put(gx, gy, c, a)
    img.alpha_composite(layer)


def render(comp, fonts, bg=(42, 60, 100, 255), margin=8):
    chars = []
    flatten(comp, {"font": "minecraft:default", "color": "white"}, chars)
    lines = [[]]
    for ch, st in chars:
        if ch == "\n":
            lines.append([])
        else:
            lines[-1].append((ch, st))
    width = 0
    for line in lines:
        x = 0
        mx = 0
        for ch, st in line:
            adv = 8 if "sprite" in st else fonts.glyph(st.get("font", "minecraft:default"), ch)[0]
            x += adv + (1 if st.get("bold") else 0)
            mx = max(mx, x)
        width = max(width, x)
    H = len(lines) * 9 + 2 * margin + 40
    img = Image.new("RGBA", (width + 2 * margin, H), bg)
    conflicts = []
    effects = []
    for li, line in enumerate(lines):
        x = 0
        y0 = margin + li * 9
        drawn = []
        for ch, st in line:
            if "sprite" in st:
                fx = fx_header(fonts.roots[0], st["sprite"])
                c = color_of(st.get("color")) or 0
                if fx is not None:
                    effects.append((fx, margin + x, y0 + ((c >> 16) & 255) - 128, (c >> 8 & 255) * 2, (c & 255) * 2))
                x += 8
                continue
            font = st.get("font", "minecraft:default")
            adv, cell, ascent, scale, tex = fonts.glyph(font, ch)
            bold = bool(st.get("bold"))
            if cell is not None:
                col = color_of(st.get("color")) or 0xFFFFFF
                top = y0 + 7 - ascent
                left = margin + x
                sh = st.get("shadow_color")
                if sh is None or (isinstance(sh, int) and (sh >> 24) & 255):
                    shc = ((col >> 16 & 255) // 4 << 16) | ((col >> 8 & 255) // 4 << 8) | ((col & 255) // 4)
                    s = tint(cell, shc)
                    img.alpha_composite(s, (left + 1, top + 1))
                    if bold:
                        img.alpha_composite(s, (left + 2, top + 1))
                g = tint(cell, col)
                img.alpha_composite(g, (left, top))
                if bold:
                    img.alpha_composite(g, (left + 1, top))
                drawn.append((left, top, cell, tex))
            x += adv + (1 if bold else 0)
        # gleiche Zeile, verschiedene Texturen, deckende Pixel übereinander
        for i in range(len(drawn)):
            for j in range(i + 1, len(drawn)):
                a, b = drawn[i], drawn[j]
                if a[3] == b[3]:
                    continue
                ax, ay, ac, _ = a
                bx, by, bc, _ = b
                x0, y0b = max(ax, bx), max(ay, by)
                x1, y1 = min(ax + ac.width, bx + bc.width), min(ay + ac.height, by + bc.height)
                if x0 >= x1 or y0b >= y1:
                    continue
                pa, pb = ac.load(), bc.load()
                bad = False
                for yy in range(y0b, y1):
                    for xx in range(x0, x1):
                        qa = pa[xx - ax, yy - ay]
                        qb = pb[xx - bx, yy - by]
                        if qa[3] and qb[3] and qa != qb:
                            bad = True
                            break
                    if bad:
                        break
                if bad:
                    conflicts.append((li, ax - margin, ay - margin, bx - margin, by - margin))
    for fx, ex, ey, ew, eh in effects:
        fx_draw(img, fx, ex, ey, ew, eh)
    return img, conflicts


if __name__ == "__main__":
    comp = json.load(open(sys.argv[1], encoding="utf-8"))
    fonts = Fonts([sys.argv[2], sys.argv[3]])
    img, conflicts = render(comp, fonts)
    scale = int(sys.argv[5]) if len(sys.argv) > 5 else 3
    img = img.resize((img.width * scale, img.height * scale), Image.NEAREST)
    img.save(sys.argv[4])
    print("Bild", img.size, "Überlappungen in einer Zeile (Info)", len(conflicts))
    for c in conflicts[:20]:
        print("  Zeile %d: (%d,%d) / (%d,%d)" % c)
