"""Juwelen-Lore (grün) aus der Diamant-Lore des GPT-Bogens: Blautöne der Steine auf die Grüntöne der grünen Edelsteine
umfärben (Helligkeit bleibt, Farbton und Sättigung aus der Rampe von art_edelstein_gruen). Holz und Eisen bleiben."""
import colorsys
import os

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
GPT = os.path.join(HERE, "..", "assets", "gpt_icons")


def green_ramp():
    img = Image.open(os.path.join(GPT, "art_edelstein_gruen.png")).convert("RGBA")
    ramp = []
    for r, g, b, a in img.get_flattened_data():
        if a < 255:
            continue
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        if 0.22 < h < 0.5 and s > 0.3:
            ramp.append((v, h, s))
    ramp.sort()
    return ramp


def main():
    ramp = green_ramp()
    src = Image.open(os.path.join(GPT, "art_lore_diamant.png")).convert("RGBA")
    out = src.copy()
    px = out.load()
    # Helligkeit nach Rang abbilden (die Steine in der Lore sind heller als die grünen Edelsteine)
    blues = sorted(colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)[2] for r, g, b, a in src.get_flattened_data()
                   if a and 0.5 < colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)[0] < 0.72
                   and colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)[1] > 0.35)
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if 0.5 < h < 0.72 and s > 0.35:
                # nächste Helligkeit in der grünen Rampe: deren Farbton und Sättigung
                rank = sum(1 for bv in blues if bv < v) / max(1, len(blues) - 1)
                gv, gh, gs = ramp[min(len(ramp) - 1, round(rank * (len(ramp) - 1)))]
                nr, ng, nb = colorsys.hsv_to_rgb(gh, gs, gv)
                px[x, y] = (round(nr * 255), round(ng * 255), round(nb * 255), a)
    out.save(os.path.join(GPT, "art_lore_juwel.png"))
    print("art_lore_juwel.png", out.size)


if __name__ == "__main__":
    main()
