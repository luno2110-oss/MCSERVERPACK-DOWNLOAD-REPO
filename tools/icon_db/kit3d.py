#!/usr/bin/env python3
"""Pixel-Icons aus kleinen 3D-Körpern (Wunsch des Besitzers: Form und Perspektive wie im Icon-Bogen).

Warum: Der Bogen (tools/icon_db/STIL_GPT.md) zeigt Dinge in 3/4-Ansicht (etwa 30° von rechts, 25° von oben): Deckel
hell, Front mittel, Seite dunkel, pralle runde Körper, helle Lichtkante an außen liegenden Kanten, dunkle Fugen zwischen
Teilen. Flach gezeichnete 2D-Formen treffen das nicht. Hier wird die Form als Distanzfeld (SDF) aus Grundkörpern gebaut,
mit 3x3 Unterabtastung abgetastet und je Pixel in (Material, Lichtstufe) übersetzt. Den Rest macht juwelen_kit.Sprite:
Rampen, getönte Kontur, Rauschen, Glanz, Funkeln.

Einheiten: 1 Einheit = 1 Pixel. y zeigt nach oben, z zur Kamera (bei yaw 0).

  sc = Scene()
  sc.box("holz_hell", size=(24, 14, 16), at=(0, -4, 0), r=1.5, part="kiste", lines=planks)
  sc.cyl("gold", radius=6, height=3, at=(0, 6, 0), rot=(90, 0, 0))
  sp = sc.render(40, 36, yaw=30, pitch=25)        # -> juwelen_kit.Sprite
  img = sp.render(noise=10, fase=(0.06, -0.03))
"""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from juwelen_kit import Sprite  # noqa: E402

METALL = {"gold", "stahl", "eisen", "saphir", "rot", "smaragd", "amethyst", "eis", "glas"}


# ------------------------------------------------------------------------------------------------ Hilfen
def rot_matrix(rx=0.0, ry=0.0, rz=0.0):
    """Drehung in Grad, Reihenfolge x, dann y, dann z (Objekt -> Welt)."""
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X


def sd_poly(px, py, verts):
    """2D-Abstand zu einem Polygon (innen negativ), vektorisiert (nach Inigo Quilez)."""
    v = np.asarray(verts, dtype=float)
    d = (px - v[0, 0]) ** 2 + (py - v[0, 1]) ** 2
    s = np.ones_like(px)
    n = len(v)
    j = n - 1
    for i in range(n):
        ex, ey = v[j, 0] - v[i, 0], v[j, 1] - v[i, 1]
        wx, wy = px - v[i, 0], py - v[i, 1]
        t = np.clip((wx * ex + wy * ey) / (ex * ex + ey * ey), 0, 1)
        bx, by = wx - ex * t, wy - ey * t
        d = np.minimum(d, bx * bx + by * by)
        c1 = py >= v[i, 1]
        c2 = py < v[j, 1]
        c3 = ex * wy > ey * wx
        flip = (c1 & c2 & c3) | (~c1 & ~c2 & ~c3)
        s = np.where(flip, -s, s)
        j = i
    return s * np.sqrt(d)


# ------------------------------------------------------------------------------------------------ Szene
class Prim:
    def __init__(self, fn, mat, at, rot, part, lines, shade, sub=False):
        self.fn, self.mat, self.part, self.lines, self.shade, self.sub = fn, mat, part, lines, shade, sub
        self.t = np.asarray(at, dtype=float)
        r = np.asarray(rot, dtype=float)
        self.R = r if r.shape == (3, 3) else rot_matrix(*rot)     # Winkel (Grad) oder fertige 3x3-Matrix

    def local(self, p):
        return (p - self.t) @ self.R          # = R^T (p - t) für Zeilenvektoren

    def dist(self, p):
        return self.fn(self.local(p))


class Scene:
    def __init__(self):
        self.prims = []
        self._n = 0

    def _add(self, fn, mat, at, rot, part, lines, shade, sub=False):
        self._n += 1
        part = part or "teil%d" % self._n
        self.prims.append(Prim(fn, mat, at, rot, part, lines, shade, sub))
        return self

    # Grundkörper. lines(q) -> bool-Maske in Objekt-Koordinaten: dort eine dunkle Fuge (Bretter, Ziegel, Rillen).
    # shade = Versatz der Lichtstufe für dieses Teil (dunkleres Holz, helleres Band).
    def box(self, mat, size, at=(0, 0, 0), rot=(0, 0, 0), r=0.0, part=None, lines=None, shade=0.0):
        h = np.asarray(size, dtype=float) / 2 - r

        def fn(q):
            d = np.abs(q) - h
            return np.linalg.norm(np.maximum(d, 0), axis=-1) + np.minimum(d.max(axis=-1), 0) - r
        return self._add(fn, mat, at, rot, part, lines, shade)

    def sphere(self, mat, radius, at=(0, 0, 0), part=None, lines=None, shade=0.0, scale=(1, 1, 1)):
        sc = np.asarray(scale, dtype=float)

        def fn(q):
            return (np.linalg.norm(q / sc, axis=-1) - radius) * sc.min()
        return self._add(fn, mat, at, (0, 0, 0), part, lines, shade)

    def cyl(self, mat, radius, height, at=(0, 0, 0), rot=(0, 0, 0), r=0.0, part=None, lines=None, shade=0.0):
        """Zylinder entlang der Objekt-y-Achse."""
        def fn(q):
            dx = np.hypot(q[..., 0], q[..., 2]) - (radius - r)
            dy = np.abs(q[..., 1]) - (height / 2 - r)
            return np.hypot(np.maximum(dx, 0), np.maximum(dy, 0)) + np.minimum(np.maximum(dx, dy), 0) - r
        return self._add(fn, mat, at, rot, part, lines, shade)

    def torus(self, mat, R, r, at=(0, 0, 0), rot=(0, 0, 0), part=None, lines=None, shade=0.0):
        """Ring in der Objekt-xz-Ebene."""
        def fn(q):
            return np.hypot(np.hypot(q[..., 0], q[..., 2]) - R, q[..., 1]) - r
        return self._add(fn, mat, at, rot, part, lines, shade)

    def extrude(self, mat, poly, depth, at=(0, 0, 0), rot=(0, 0, 0), r=0.0, part=None, lines=None, shade=0.0):
        """2D-Polygon (x, y) in z-Richtung ausgezogen, Kanten um r gerundet (prall)."""
        def fn(q):
            d2 = sd_poly(q[..., 0], q[..., 1], poly) + r
            dz = np.abs(q[..., 2]) - (depth / 2 - r)
            return np.hypot(np.maximum(d2, 0), np.maximum(dz, 0)) + np.minimum(np.maximum(d2, dz), 0) - r
        return self._add(fn, mat, at, rot, part, lines, shade)

    def revolve(self, mat, profile, at=(0, 0, 0), rot=(0, 0, 0), part=None, lines=None, shade=0.0, r=0.0):
        """Drehkörper: profile = Polygon in (radius, y), um die y-Achse gedreht (Becher, Kegel, Kugelknauf)."""
        def fn(q):
            return sd_poly(np.hypot(q[..., 0], q[..., 2]), q[..., 1], profile) - r
        return self._add(fn, mat, at, rot, part, lines, shade)

    def poly3d(self, mat, normals, dists, at=(0, 0, 0), rot=(0, 0, 0), part=None, lines=None, shade=0.0, scale=1.0):
        """Konvexer Körper aus Ebenen (Normale n, Abstand d): Edelsteine mit scharfen Facetten."""
        N = np.asarray(normals, dtype=float)
        N = N / np.linalg.norm(N, axis=1, keepdims=True)
        D = np.asarray(dists, dtype=float) * scale

        def fn(q):
            return (q @ N.T - D).max(axis=-1)
        return self._add(fn, mat, at, rot, part, lines, shade)

    def bitmap(self, mat, rows, at=(0, 0, 0), rot=(0, 0, 0), cell=1.0, depth=1.0, part=None, shade=0.0, r=0.15):
        """Pixel-Schrift/Zeichen als kleine Quader ('#' = Block), Mitte bei at, Zeilen von oben nach unten."""
        h, w = len(rows), max(len(r_) for r_ in rows)
        pts = [(x, y) for y, row in enumerate(rows) for x, ch in enumerate(row) if ch == "#"]
        P = np.array([((x - (w - 1) / 2) * cell, ((h - 1) / 2 - y) * cell) for x, y in pts], dtype=float)
        half = np.array([cell / 2 - r, cell / 2 - r, depth / 2 - r])

        def fn(q):
            best = None
            for px_, py_ in P:
                d = np.abs(q - np.array([px_, py_, 0.0])) - half
                v = np.linalg.norm(np.maximum(d, 0), axis=-1) + np.minimum(d.max(axis=-1), 0) - r
                best = v if best is None else np.minimum(best, v)
            return best
        return self._add(fn, mat, at, rot, part or "zeichen%d" % (self._n + 1), None, shade)

    def cut(self, other_fn_scene_prim_index=-1, parts=None):
        """Den zuletzt hinzugefügten Körper als Aussparung verwenden (Schlüsselloch, Fensterhöhle).
        parts = Namen der Teile, aus denen ausgeschnitten wird (sonst aus allen)."""
        pr = self.prims[other_fn_scene_prim_index]
        pr.sub = True
        pr.only = set(parts) if parts else None
        return self

    # ---------------------------------------------------------------- Abstandsfeld
    def field(self, p):
        best = np.full(p.shape[:-1], 1e9)
        idx = np.full(p.shape[:-1], -1)
        subs = [pr for pr in self.prims if pr.sub]
        local = [pr for pr in subs if getattr(pr, "only", None)]
        cache = {}
        for i, pr in enumerate(self.prims):
            if pr.sub:
                continue
            d = pr.dist(p)
            for k, sp in enumerate(local):
                if pr.part in sp.only:
                    if k not in cache:
                        cache[k] = -sp.dist(p)
                    d = np.maximum(d, cache[k])
            m = d < best
            best = np.where(m, d, best)
            idx = np.where(m, i, idx)
        for pr in subs:
            if not getattr(pr, "only", None):
                best = np.maximum(best, -pr.dist(p))
        return best, idx

    # ---------------------------------------------------------------- Rendern
    def render(self, W, H, yaw=30.0, pitch=25.0, scale=1.0, center=(0, 0), light=(-0.55, 0.78, 0.45), ss=3,
               ambient=0.18, diffuse=0.72, spec=0.35, rim=0.28):
        """Orthografische 3/4-Ansicht -> Sprite. light ist in Kamera-Koordinaten (rechts, oben, zur Kamera)."""
        yw, pt = math.radians(yaw), math.radians(pitch)
        c = np.array([math.sin(yw) * math.cos(pt), math.sin(pt), math.cos(yw) * math.cos(pt)])   # zur Kamera
        right = np.cross([0, 1, 0], c)
        right /= np.linalg.norm(right)
        up = np.cross(c, right)
        L = light[0] * right + light[1] * up + light[2] * c
        L /= np.linalg.norm(L)
        Hh = L + c
        Hh /= np.linalg.norm(Hh)
        # Strahlen
        n = ss
        xs = (np.arange(W * n) + 0.5) / n - W / 2
        ys = (np.arange(H * n) + 0.5) / n - H / 2
        U, V = np.meshgrid(xs / scale + center[0], -ys / scale + center[1])
        o = U[..., None] * right + V[..., None] * up + c * 80
        d = -c
        t = np.zeros(U.shape)
        hit = np.zeros(U.shape, bool)
        for _ in range(140):
            p = o + d * t[..., None]
            dist, _ = self.field(p)
            hit |= dist < 0.01
            t = np.where(hit, t, t + np.maximum(dist * 0.9, 0.004))
            if (t > 200).all():
                break
        p = o + d * t[..., None]
        _, pid = self.field(p)
        e = 0.05
        nrm = np.zeros(p.shape)
        for k in range(3):
            dv = np.zeros(3)
            dv[k] = e
            nrm[..., k] = self.field(p + dv)[0] - self.field(p - dv)[0]
        nrm /= np.linalg.norm(nrm, axis=-1, keepdims=True) + 1e-9
        hit &= t < 200
        # Pixel zusammenfassen (Mehrheit der Treffer, Teil = häufigstes)
        sp = Sprite(W, H)
        info = {}
        for y in range(H):
            for x in range(W):
                blk = (slice(y * n, y * n + n), slice(x * n, x * n + n))
                hb = hit[blk]
                if hb.sum() * 2 < n * n:
                    continue
                ids = pid[blk][hb]
                i = np.bincount(ids).argmax()
                sel = hb & (pid[blk] == i)
                nv = nrm[blk][sel].mean(axis=0)
                nv /= np.linalg.norm(nv) + 1e-9
                pos = p[blk][sel].mean(axis=0)
                pr = self.prims[i]
                lam = max(0.0, float(nv @ L))
                s = ambient + diffuse * lam + 0.1 * float(nv @ c) + pr.shade
                if pr.mat in METALL:
                    s += spec * max(0.0, float(nv @ Hh)) ** 12
                line = False
                if pr.lines is not None:
                    q = pr.local(p[blk][sel])
                    line = bool(pr.lines(q).mean() > 0.34)
                info[(x, y)] = (i, nv, pos, float(p[blk][sel][:, 0].mean() * 0 + (pos @ c)))
                sp.m[(x, y)] = [pr.mat, s]
                if line:
                    sp.lines.add((x, y))
        # Kanten: Fuge zwischen Teilen (dunkel, auf das hintere Teil), Lichtkante an außen liegenden Knicken
        for (x, y), (i, nv, pos, depth) in info.items():
            for dx, dy in ((1, 0), (0, 1), (-1, 0), (0, -1)):
                q = (x + dx, y + dy)
                if q not in info:
                    continue
                j, nq, pq, dq = info[q]
                if self.prims[i].part != self.prims[j].part:
                    if depth < dq - 0.5:            # dieses Pixel liegt hinter dem Nachbarn
                        sp.lines.add((x, y))
                elif float(nv @ nq) < 0.75:         # Knick im selben Teil
                    convex = float((nq - nv) @ (pq - pos)) > 0
                    if convex and float(nv @ L) < float(nq @ L):
                        sp.m[(x, y)][1] += rim
        return sp


# ------------------------------------------------------------------------------------------------ Einpassen
def fit(sc, W, H, yaw=30.0, pitch=24.0, box=None, pad=1, **kw):
    """Szene so groß wie möglich in die Kachel W x H (bzw. box = (x0, y0, x1, y1), Ränder inklusive) setzen.
    Erst grob abtasten (Maßstab 1, ohne Unterabtastung), dann Maßstab und Mitte so wählen, dass die Form die Box füllt."""
    G = 160
    sp0 = sc.render(G, G, yaw=yaw, pitch=pitch, scale=1.0, center=(0, 0), ss=1)
    xs = [p[0] for p in sp0.m]
    ys = [p[1] for p in sp0.m]
    if not xs:
        return sc.render(W, H, yaw=yaw, pitch=pitch, **kw)
    ox0, ox1, oy0, oy1 = min(xs), max(xs) + 1, min(ys), max(ys) + 1
    uc = (ox0 + ox1) / 2 - G / 2
    vc = -((oy0 + oy1) / 2 - G / 2)
    if box is None:
        box = (0, 0, W, H)
    bx0, by0, bx1, by1 = box[0] + pad, box[1] + pad, box[2] - pad, box[3] - pad
    s = min((bx1 - bx0) / (ox1 - ox0), (by1 - by0) / (oy1 - oy0))
    tx, ty = (bx0 + bx1) / 2, (by0 + by1) / 2
    center = (uc - (tx - W / 2) / s, vc + (ty - H / 2) / s)
    return sc.render(W, H, yaw=yaw, pitch=pitch, scale=s, center=center, **kw)


# ------------------------------------------------------------------------------------------------ Muster
def planks(axis=1, every=5.0, offset=0.0, width=1.0, skip=None, lo=-1e9, hi=1e9):
    """Bretter/Fugen: Linie alle `every` Einheiten entlang der Achse, nur zwischen lo und hi (sonst wird eine Deckfläche,
    die genau auf einer Fuge liegt, ganz dunkel). skip(q) -> Maske, wo die Fuge bewusst unterbrochen ist."""
    def fn(q):
        a = q[:, axis]
        v = (a + offset) % every
        m = (v < width) & (a > lo) & (a < hi)
        if skip is not None:
            m &= ~skip(q)
        return m
    return fn
