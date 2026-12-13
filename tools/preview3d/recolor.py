"""Textur einer Kiste umfärben (Farbvarianten, 13.12.2026). Aufruf:
blender -b --python tools/preview3d/recolor.py -- <quelle.png> <ziel.png> hue:<grad>|set:<grad>|steel:<saettigung>
Die sieben Varianten in tools/assets/crates_varianten (Quelle und Wert siehe Kisten.md im Vault)."""
import bpy, sys, numpy as np, colorsys
a = sys.argv[sys.argv.index("--") + 1:]
src, dst, mode = a[0], a[1], a[2]
img = bpy.data.images.load(src)
w, h = img.size
px = np.array(img.pixels[:], dtype=np.float32).reshape(-1, 4)
rgb = px[:, :3]
mx = rgb.max(1); mn = rgb.min(1); d = mx - mn
hue = np.zeros_like(mx)
m = d > 1e-6
r, g, b = rgb[:, 0], rgb[:, 1], rgb[:, 2]
i = m & (mx == r); hue[i] = ((g[i] - b[i]) / d[i]) % 6
i = m & (mx == g) & ~(mx == r); hue[i] = (b[i] - r[i]) / d[i] + 2
i = m & (mx == b) & ~(mx == r) & ~(mx == g); hue[i] = (r[i] - g[i]) / d[i] + 4
hue = hue / 6.0
sat = np.where(mx > 0, d / np.maximum(mx, 1e-6), 0); val = mx
kind, amt = mode.split(":")
amt = float(amt)
if kind == "hue":
    hue = (hue + amt / 360.0) % 1.0
elif kind == "set":        # alle farbigen Pixel auf einen Farbton, Sättigung leicht gedämpft
    hue = np.where(sat > 0.12, amt / 360.0, hue)
elif kind == "steel":      # Silber/Stahl: Sättigung stark runter, kühler Ton
    hue = np.where(sat > 0.12, 210 / 360.0, hue); sat = sat * amt
hi = (hue * 6.0)
k = lambda n: (n + hi) % 6
f = lambda n: val - val * sat * np.clip(np.minimum(k(n), 4 - k(n)), 0, 1)
out = np.stack([f(5), f(3), f(1)], 1)
px[:, :3] = out
img2 = bpy.data.images.new("o", w, h, alpha=True)
img2.pixels[:] = px.ravel()
img2.filepath_raw = dst; img2.file_format = "PNG"; img2.save()
