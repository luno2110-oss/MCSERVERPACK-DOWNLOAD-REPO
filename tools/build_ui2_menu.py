#!/usr/bin/env python3
"""UI 2.0: Bauteile der Menüs aus den ChatGPT-Archiven ins KubyUI-Pack legen: Hauptmenü (/menu im SMP, Archiv
„Kuby-Menu-Test“), Homes (/homes, Archiv „Kuby-Homes“), beide 22.12.2026, dazu Battlepass und Quests im SMP (Archiv
„Kuby-Battlepass-Schatzkammer“, 23.12.2026), die Spawner (/spawner, Archiv „Kuby-Spawner“, 23.12.2026) und Duelle, Turnier
und Trophäen im SMP (Archiv „Kuby-PvP-V2“, 23.12.2026) und die SMP-Bank (/bank, Archiv „SMP-Bank-Tresorraum“, 31.12.2026).

Die Grafiken aus tools/assets/ui2/menu/assets/ und tools/assets/ui2/homes/pack/ werden unverändert übernommen (dreifache Dichte, keine Neuberechnung)
und als Bitmap-Zeichen eingebunden:
- große Flächen (Rahmen, Reiterleiste, Tasten, Karten, Blätter-Feld, Schließen-Feld) in k/b0..b53 ab U+F500,
  Teile mit höchstens 256 Bildpunkten Breite je Zeichen (der Rahmen als 6 × 8 Zellen wie die Belohnungs-Seite)
- Symbole, Titel und Kachel-Bilder in k/h0..h8 ab U+EB00
Weitere Menüs stehen in SETS und heißen in MenuArt „<menü>/<bild>“ (homes/home); Rahmen, Schließen-Feld und X kommen
vom Hauptmenü. Neue Menüs hinten anhängen, damit sich vorhandene Zeichen nicht verschieben.
Dazu ein durchsichtiges Zeichen von 1 × 9 px (U+F5FF, nur k/b0) als Rand der unsichtbaren Klickreihen: der Client
wertet Leerzeichen nur innerhalb des Rechtecks aus, das die Bild-Zeichen derselben Zeile aufspannen
(ActiveTextCollector.findElementUnderCursor). Canvas.auroraHit setzt es links und rechts in jede Reihe; das gilt für
das Hauptmenü und die Belohnungs-Seite.
Die Schrift (Texte) kommt von der Belohnungs-Seite (tools/build_aurora.py) und wird nur mitbenutzt.

Der tatsächliche Vorschub jedes Zeichens hängt an der letzten nicht durchsichtigen Spalte (Minecraft:
(int)(0.5 + Breite · Höhe / Zellhöhe) + 1). Er steht in der erzeugten Java-Datei ui/MenuArt.java, damit der Code die
Teile genau dorthin legt, wo sie hingehören (auch bei leeren Rändern rechts).

Läuft am Ende von build_headline.main() (nach build_aurora) und einzeln:
    python3 tools/build_ui2_menu.py resourcepack/KubyUI
"""
import json
import os
import shutil
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
UI2 = os.path.join(ROOT, "tools", "assets", "ui2")
JAVA = os.path.join(ROOT, "KubyCore-v2.0.14", "KubyPlugins", "src", "main", "java", "de", "kuby", "kubyplugins", "ui",
                    "MenuArt.java")
BG_BASE, HEAD_BASE = 0xF500, 0xEB00
B_MAX, H_MAX = 53, 8
MIN_H = 7  # kleinste Zeichenhöhe in GUI-Pixeln (= größter ascent)
HIT = 0xF5FF  # durchsichtiges Rand-Zeichen der Klickreihen

# Name, Spalten (Teile nebeneinander), Zeilen. Reihenfolge = Codepunkte (nicht umsortieren, sonst ändern sich die Zeichen).
# Teilung so, dass jedes Teil mit seiner Mitte in genau einer Klickfläche liegt (Reiter, Blättern links/rechts):
# auch die Bilder tragen den Klick der Fläche, in der ihre Mitte liegt.
BG = [("rahmen", 6, 8), ("tabs", 6, 1), ("tabs_kurz", 6, 1), ("marke", 2, 1), ("marke_kurz", 1, 1), ("pager", 2, 1),
      ("taste", 2, 1), ("karte", 1, 1), ("schliessen", 1, 1)]
HEAD = ["schwerter", "titel_de_0", "titel_de_1", "titel_en_0", "titel_en_1", "gold", "juwelen", "ui_schliessen",
        "spawn", "wildnis", "homes", "enderchest", "guide", "regeln", "support", "einstellungen", "hinweis", "links",
        "rechts",
        # Kachel-Bilder 58 × 47
        "spawner", "quests", "stats", "duelle", "turnier", "trophaeen", "versicherung", "battlepass", "duo_rtp",
        "shop", "markt", "wirtschaft", "boerse", "xp_shop", "taeglich", "team", "tagespot", "freunde", "gluecksrad",
        "spielzeit", "titel", "kits", "kosmetik", "statistik", "cookie_clicker", "erfolge"]


# Homes: Teilung wie Tiles.tsv im Archiv, nur „meer“ in zwei Reihen: der Text oben im Kasten zieht ein 72 px hohes Teil
# in eine Zeile vor dem untersten Rahmen-Teil (Verschiebung höchstens 53 px), der Rahmen läge dann darüber.
HOMES_BG = [("home", 3, 1), ("home_rot", 3, 1), ("frei", 3, 1), ("neu", 3, 1), ("kaufen", 3, 1), ("neu_breit", 5, 1),
            ("meer", 5, 2), ("pfeil", 1, 1), ("aus", 1, 1), ("edit", 1, 1), ("loeschen", 1, 1), ("sicher", 1, 1),
            ("fassung", 1, 1)]
HOMES_HEAD = ["homes", "titel", "ui_bett", "ui_frei", "ui_plus", "ui_xp", "ui_stift", "ui_papierkorb", "hinweis",
              "ui_zurueck", "ui_zurueck_inaktiv", "ui_weiter", "ui_weiter_inaktiv", "gold", "kerbe"]

# SMP-Bank: Spalten wie Teile.tsv im Archiv. Rahmen und Schließen-Feld kommen vom Hauptmenü. Die Wand (ab y 54) bekommt oben 18 px
# durchsichtigen Rand und liegt so in den Reihen des Rahmens (36 px), sonst reicht der Weg des Rahmens darunter nicht. Aus demselben
# Grund stehen die hohen Kästen in Reihen zu 25 und 30 px und die großen Symbole in dreien zu 15 px.
BANK_BG = [("wand", 6, 6, 216, 18), ("reihe", 6, 1), ("saldo", 6, 1), ("zeile0", 6, 1), ("zeile1", 6, 1), ("leer", 6, 6), ("frage", 6, 5),
           ("gastfeld", 2, 1), ("blue20", 1, 1), ("blue84", 1, 1), ("blue111", 3, 1), ("cyan72", 1, 1), ("cyan84", 1, 1),
           ("cyan111", 3, 1), ("gold72", 1, 1), ("gold84", 1, 1), ("red84", 1, 1), ("red111", 3, 1), ("off111", 3, 1)]
BANK_HEAD = ["tresor", "barren16", "konto", "neu", "brief", "ein", "aus", "mitglied", "besitzer", "buch", "gast16", "mitglied16",
             "buch16", "brief16", "briefoff", "stift16", "stiftoff", "raus16", "rausoff", "warnung16", "warnungoff", "links16",
             "rechts16", ("brief45", 1, 3), ("warnung45", 1, 3)]



def _flat(name, menu=""):
    if menu == "pvp" and name.startswith(("banner_", "kasten", "halle", "podest_", "rang", "list_", "schild", "rahmen_", "rail",
                                                "fill_")):
        return True
    return name.startswith(("row_", "btn_", "mine_")) or name in ("hline", "rahmen_hoch")


# Diese Flächen anders teilen (Reihen, Höhe samt Rand): ein großes Symbol darf die unterste Reihe nicht berühren, sonst
# muss sie in eine zu frühe Zeile und der Rahmen darunter schafft den Weg nicht mehr.
SPLIT = {"row_204_102": (3, 123), "row_guild_66": (3, 72), "row_82_56": (2, 70), "row_111_55": (2, 92), "row_342_62": (2, 110),
         # Spawner-Übersicht: Karten auf dem großen Kasten auf dem Rahmen. Die Reihen von Kasten, Rahmen und Banner sind so
         # gewählt, dass keine zwei Kartenreihen dieselbe Kastenreihe und denselben Rahmenteil brauchen.
         "row_tray": (3, 162), "rahmen_hoch": (6, 324), "mine_90": (4, 96),
         # PvP: gleiche Teilung wie „rahmen“ (Turnier)
         "rahmen_ohne_linie": (8, 288),
         # Wappen auf den Karten der Belohnungen: zwei Reihen, sonst zieht das ganze Wappen die untere Kartenhälfte zu weit hoch
         **{"liga%d" % i: (2, 52) for i in range(6)}}

# PvP: Kulisse, Wappen mit Licht und Kasten kommen im Archiv in Teilen, deren Kanten versetzt zu den Rahmenreihen (36 px) liegen.
# Übereinander reicht der Weg von 53 px dann nicht. Darum werden sie hier ohne Änderung der Pixel zu Bildern zusammengesetzt,
# die an einer Rahmenreihe anfangen: Name -> (Teile je Spalte und Reihe, Oberkante im Archiv, Oberkante des Bilds, Größe).
PVP_JOIN = {"halle": ([["halle_%d_%d" % (i, j) for i in range(3)] for j in range(2)], 74, 72, 216),
            "kasten": ([["box_%d_0" % i for i in range(3)]], 185, 180, 108),
            **{"rang%d" % t: ([["rang%d_%d" % (t, i) for i in range(2)]], 79, 72, 108) for t in range(6)}}
SPLIT.update({n: (h // 36, h) for n, (_, _, _, h) in PVP_JOIN.items()})


def _join_pvp():
    src, dst = os.path.join(UI2, "pvp", "teile"), os.path.join(UI2, "pvp", "pack")
    for name, (rows, y, top, h) in PVP_JOIN.items():
        imgs = [[Image.open(os.path.join(src, n + ".png")).convert("RGBA") for n in row] for row in rows]
        out = Image.new("RGBA", (sum(i.width for i in imgs[0]), 3 * h), (0, 0, 0, 0))
        py = 3 * (y - top)
        for row in imgs:
            px = 0
            for i in row:
                out.paste(i, (px, py))
                px += i.width
            py += row[0].height
        out.save(os.path.join(dst, name + ".png"))
    # Belohnungen: alle sechs Karten in einem Streifen je ausgewählter Liga (Karten liegen mit ihren Schatten übereinander,
    # Lage wie rewards() in Layout.java: Schatten 3 px, ausgewählte Karte 5 px höher)
    os.makedirs(os.path.join(UI2, "pvp", "karten"), exist_ok=True)
    for sel in range(6):
        out = Image.new("RGBA", (3 * 345, 3 * 108), (0, 0, 0, 0))
        for i in range(6):
            card = Image.open(os.path.join(src, "row_klasse%d_%d.png" % (i, i == sel))).convert("RGBA")
            out.alpha_composite(card, (3 * 57 * i, 3 * ((79 if i == sel else 84) - 3 - 72)))
        out.save(os.path.join(UI2, "pvp", "karten", "karten%d.png" % sel))
# Gleiche Pixel wie ein früheres Bild, aber absichtlich anders geteilt
OWN = ("rahmen_hoch",)


def _split(w, h):
    """Teilung einer Grafik (GUI-Pixel): Spalten bis 85 px (256 Bildpunkte), Reihen bis 50 px. Höher geht nicht: der Text
    oben auf einer Fläche zieht sie in eine frühe Zeile, und der Rahmen darunter lässt sich nur 53 px verschieben (siehe
    „meer“ bei den Homes). Geht die Höhe nicht auf, kommt unten durchsichtiger Rand dazu."""
    cols = next(c for c in range(1, 20) if w % c == 0 and w // c <= 85)
    rows = -(-h // 50)
    return cols, rows, max(MIN_H, -(-h // rows) * rows)


def _folder(menu):
    """Alle Dateien eines Menüs nach Namen sortiert (Battlepass und Quests, Spawner)."""
    flats, icons = [], []
    for f in sorted(os.listdir(os.path.join(UI2, menu, "pack"))):
        name = f[:-4]
        with Image.open(os.path.join(UI2, menu, "pack", f)) as img:
            cols, rows, h = _split(img.width // 3, img.height // 3)
        rows, h = SPLIT.get(name, (rows, h))
        (flats if _flat(name, menu) else icons).append((name, cols, rows, h))
    return flats, icons


# Vorsatz des Namens, Quelle unter tools/assets/ui2, Ordner im Pack, Flächen, Symbole, erstes Flächen-Zeichen (None =
# nach dem vorigen Menü). U+F500 bis U+F5FE reicht für den Battlepass nicht, U+F600 bis U+F7AF ist in k/b* frei.
# Bilder, die ein früheres Menü schon hat (gleiche Pixel), bekommen kein eigenes Zeichen, nur den Namen.
_join_pvp()
SETS = [("", "menu/assets", "k/ui2menu", BG, HEAD, None), ("homes/", "homes/pack", "k/ui2homes", HOMES_BG, HOMES_HEAD, None),
        ("pass/", "pass/pack", "k/ui2pass", *_folder("pass"), 0xF600),
        ("spawner/", "spawner/pack", "k/ui2spawner", *_folder("spawner"), 0xF6C5),
        ("pvp/", "pvp/pack", "k/ui2pvp", *_folder("pvp"), 0xEE37),
        ("pvp/", "pvp/karten", "k/ui2pvp", [("karten%d" % i, 5, 3, 108) for i in range(6)], [], 0xED82),
        ("bank/", "bank/assets", "k/ui2bank", BANK_BG, BANK_HEAD, 0xEF37)]
BG_END = 0xF7AF
ENDS = {"pvp/pack": 0xEF35, "pvp/karten": 0xEE35, "bank/assets": 0xEFFF}  # U+EE36 und U+EF36 sind in k/b* belegt
INK_ICONS = ("gold10", "check12", "juwelen12")  # stehen mit Text zusammen mittig (Ui2.start)


def _ink(img, x0, y0, w, h):
    """Breite bis zur letzten Spalte mit Deckung (wie Minecraft getActualGlyphWidth)."""
    a = img.getchannel("A")
    for x in range(w - 1, -1, -1):
        if a.crop((x0 + x, y0, x0 + x + 1, y0 + h)).getbbox():
            return x + 1
    return 0


def _sprites():
    out = []
    code = BG_BASE
    head = HEAD_BASE
    known = {}
    for prefix, src, tex, flats, icons, base in SETS:
        if base is not None:
            code = base
        for bg, group in ((True, flats), (False, icons)):
            for entry in group:
                if isinstance(entry, str):
                    entry = (entry, 1, 1)
                name, cols, rows = entry[:3]
                path = os.path.join(UI2, src, name + ".png")
                # Pack-Pfade dürfen nur a-z, 0-9 und / . _ - enthalten: ein Großbuchstabe ("tinyCup.png") lässt den
                # Client die ganze Schrift verwerfen. Der Name im Code (MenuArt) bleibt, nur die Datei wird klein
                s = dict(name=prefix + name, src=path, file="%s/%s.png" % (tex, name.lower()), bg=bg, cols=cols,
                         rows=rows,
                         high=entry[3] if len(entry) > 3 else None, lead=entry[4] if len(entry) > 4 else 0)
                with Image.open(path) as img:
                    key = (img.size, img.convert("RGBA").tobytes())
                twin = known.get(key) if base is not None and name not in OWN else None
                if twin is not None:
                    out.append(dict(name=s["name"], twin=twin))
                    continue
                known.setdefault(key, s)
                s["code"] = code if bg else head
                if bg:
                    code += cols * rows
                else:
                    head += cols * rows
                out.append(s)
        if code > (HIT if base is None else 1 + ENDS.get(src, BG_END)):
            raise SystemExit("zu viele Flächen-Zeichen")
    for s in out:
        if "twin" in s:
            continue
        img = Image.open(s["src"])
        if img.mode != "RGBA":
            raise SystemExit("%s: Alphakanal fehlt" % s["name"])
        high = 3 * max(MIN_H, s["high"] or 0)
        if img.height < high:
            # Minecraft lehnt Zeichen ab, deren ascent (bis 7) größer als die Höhe ist: unten durchsichtig auffüllen
            # (auch damit sich hohe Flächen in gleich hohe Reihen teilen lassen)
            tall = Image.new("RGBA", (img.width, high), (0, 0, 0, 0))
            tall.paste(img, (0, 3 * s["lead"]))
            img = s["padded"] = tall
        pw, ph = img.width // s["cols"], img.height // s["rows"]
        if pw * s["cols"] != img.width or ph * s["rows"] != img.height or pw > 256 or ph > 256:
            raise SystemExit("%s: Teile passen nicht (%dx%d in %d x %d)" % (s["name"], img.width, img.height, s["cols"], s["rows"]))
        if pw % 3 or ph % 3:
            raise SystemExit("%s: nicht dreifache Dichte" % s["name"])
        s.update(w=img.width // 3, h=img.height // 3, pw=pw // 3, ph=ph // 3)
        adv, top, bot = [], [], []
        alpha = img.getchannel("A")
        for r in range(s["rows"]):
            for c in range(s["cols"]):
                ink = _ink(img, c * pw, r * ph, pw, ph)
                adv.append(int(0.5 + ink * (ph / 3) / ph) + 1)
                box = alpha.crop((c * pw, r * ph, (c + 1) * pw, (r + 1) * ph)).getbbox()
                # sichtbare Zeilen in GUI-Pixeln (für die Überdeckungs-Prüfung der Zeilen-Zuordnung)
                top.append(box[1] // 3 if box else 0)
                bot.append(-(-box[3] // 3) if box else 0)
        s.update(adv=adv, top=top, bot=bot)
    for i, s in enumerate(out):
        if "twin" in s:
            out[i] = dict(s["twin"], name=s["name"], shared=True)
    return out


def _ink_java():
    """AuroraInk: sichtbarer Rand je Buchstabe (Bildpunkte, Deckung > 127 und Helligkeit >= 100), damit Überschriften nach dem
    sichtbaren Schriftbild mittig stehen (bannerStart im Archiv). Zeichenkette je Schrift: links und rechts je Zeichen."""
    fdir = os.path.join(UI2, "menu", "font")
    faces, seen = [], {}
    with open(os.path.join(fdir, "metrics.tsv"), encoding="utf-8") as f:
        for line in f.read().splitlines()[1:]:
            face, _, cell, index, code, _ = line.split("\t")
            if face not in seen:
                seen[face] = (int(cell), {})
                faces.append(face)
            seen[face][1][int(index)] = int(code)
    rows = []
    for i, face in enumerate(faces):
        img = Image.open(os.path.join(fdir, "type%d.png" % i)).convert("RGBA")
        cell, chars = seen[face]
        gw, gh = img.width // 16, 3 * cell
        out = []
        for n in range(max(chars) + 1):
            box = img.crop((n % 16 * gw, n // 16 * gh, n % 16 * gw + gw, n // 16 * gh + gh))
            px = box.load()
            xs = [x for x in range(gw) if any(px[x, y][3] > 127 and max(px[x, y][:3]) >= 100 for y in range(gh))]
            out.append((min(xs), max(xs) + 1) if xs else (0, 0))
        if max(b for _, b in out) > 90:
            raise SystemExit("AuroraInk: Buchstabe zu breit")
        text = "".join("\\u%04x" % (0x100 + v) for pair in out for v in pair)
        rows.append('            "%s"' % text)
    if faces != ["TITLE", "FEATURE", "STRONG", "REGULAR", "COMPACT", "SMALL", "FIGURE", "LABEL"]:
        raise SystemExit("AuroraInk: Schriften vertauscht")
    return """package de.kuby.kubyplugins.ui;

/**
 * Sichtbarer linker und rechter Rand jedes Buchstabens der UI-2.0-Schrift in Bildpunkten (ein Drittel GUI-Pixel). ERZEUGT von
 * tools/build_ui2_menu.py aus den Schriftbildern, nicht von Hand ändern.
 */
final class AuroraInk {
    private AuroraInk() {}

    /** Je Schrift (Reihenfolge wie Aurora.Face) zwei Zeichen je Buchstabe: 0x100 + links, 0x100 + rechts. */
    private static final String[] INK = {
%s
    };

    static int left(Aurora.Face f, char ch) {
        return INK[f.ordinal()].charAt(2 * Aurora.ABC.indexOf(ch)) - 0x100;
    }

    /** 0: leeres Zeichen. */
    static int right(Aurora.Face f, char ch) {
        return INK[f.ordinal()].charAt(2 * Aurora.ABC.indexOf(ch) + 1) - 0x100;
    }
}
""" % ",\n".join(rows)


def _chars(s):
    rows = []
    for r in range(s["rows"]):
        rows.append("".join(chr(s["code"] + r * s["cols"] + c) for c in range(s["cols"])))
    return rows


def _mine(p):
    return any(p.get("file", "").startswith("kuby:%s/" % s[2]) for s in SETS)


def _java(sprites):
    # je Menü eine Methode: ein einziger static-Block würde zu groß (64 KB Grenze der JVM)
    lines, calls, last = [], [], None
    inks = []
    for name in INK_ICONS:
        a = Image.open(os.path.join(UI2, "pass", "pack", name + ".png")).getchannel("A").point(lambda v: 255 if v > 127 else 0)
        inks.append('            case "pass/%s" -> %d;' % (name, a.getbbox()[0]))
    for s in sprites:
        part = s["name"].split("/")[0] if "/" in s["name"] else "menu"
        if part != last:
            if last is not None:
                lines.append("    }\n")
            lines.append("    private static void %s() {" % part)
            calls.append("        %s();" % part)
            last = part
        arr = lambda v: "new int[]{%s}" % ", ".join(str(a) for a in v)  # noqa: E731
        lines.append('        put(new Art("%s", %s, 0x%04X, %d, %d, %d, %d, %d, %s, %s, %s));'
                     % (s["name"], "true" if s["bg"] else "false", s["code"], s["w"], s["h"], s["cols"], s["pw"], s["ph"],
                        arr(s["adv"]), arr(s["top"]), arr(s["bot"])))
    return """package de.kuby.kubyplugins.ui;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Zeichen der UI-2.0-Grafiken: Hauptmenü (Name ohne Vorsatz), Homes („homes/…“), Battlepass und Quests („pass/…“), Spawner („spawner/…“), PvP („pvp/…“), SMP-Bank („bank/…“). ERZEUGT von
 * tools/build_ui2_menu.py aus tools/assets/ui2/, nicht von Hand ändern: Codepunkte, Größen in GUI-Pixeln und der tatsächliche Vorschub
 * je Teil (letzte deckende Spalte) passen genau zu den Schriften im Pack.
 */
public final class MenuArt {
    private MenuArt() {}

    /** Erstes Zeichen des Rahmens (6 × 8 Zellen zu 60 × 36, wie die Fläche der Belohnungs-Seite). */
    public static final int FRAME = 0x%04X;

    /** Durchsichtiges Zeichen (1 × 9 px, Vorschub 1, nur k/b0): spannt die unsichtbaren Klickreihen auf. */
    public static final char HIT = 0x%04X;

    /**
     * Grafik: Fläche (Schrift k/b, verschiebbar bis 53 px) oder Symbol (k/h, bis 8 px); erstes Zeichen; Größe; Teile
     * nebeneinander (cols) und deren Größe (pw × ph); je Teil (Zeile für Zeile) der Vorschub und die erste und letzte
     * sichtbare Zeile (top bis bot, ohne durchsichtige Ränder; für die Zeilen-Zuordnung im Canvas).
     */
    public record Art(String name, boolean bg, int code, int w, int h, int cols, int pw, int ph, int[] adv, int[] top,
                      int[] bot) {
        public int rows() {
            return h / ph;
        }
    }

    private static final Map<String, Art> ART = new LinkedHashMap<>();

    private static void put(Art a) {
        ART.put(a.name(), a);
    }

    static {
%s
    }

%s
    }

    /** Grafik nach Dateiname (ohne .png, weitere Menüs mit Vorsatz wie „homes/“), null wenn unbekannt. */
    public static Art get(String name) {
        return ART.get(name);
    }

    public static Map<String, Art> all() {
        return ART;
    }

    /** Erster sichtbarer Bildpunkt (Drittel GUI-Pixel, Deckung > 127) der Symbole, die mit Text zusammen mittig stehen. */
    static int ink(String name) {
        return switch (name) {
%s
            default -> 0;
        };
    }
}
""" % (BG_BASE, HIT, "\n".join(calls), "\n".join(lines), "\n".join(inks))


def apply(pack, write_java=True):
    sprites = _sprites()
    tex = os.path.join(pack, "assets/kuby/textures")
    for s in sprites:
        if s.get("shared"):
            continue
        os.makedirs(os.path.dirname(os.path.join(tex, s["file"])), exist_ok=True)
        if "padded" in s:
            s["padded"].save(os.path.join(tex, s["file"]))
        else:
            shutil.copyfile(s["src"], os.path.join(tex, s["file"]))
    Image.new("RGBA", (1, 9), (0, 0, 0, 0)).save(os.path.join(tex, "k/ui2menu/klick.png"))
    fdir = os.path.join(pack, "assets/kuby/font/k")
    fonts = [("b%d" % i, i, True) for i in range(B_MAX + 1)] + [("h%d" % i, i, False) for i in range(H_MAX + 1)]
    for name, shift, bg in fonts:
        path = os.path.join(fdir, name + ".json")
        if not os.path.exists(path):
            raise SystemExit("fehlt: %s (erst build_kit/build_headline laufen lassen)" % path)
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        keep = [p for p in data["providers"] if not _mine(p)]
        used = set()
        for p in keep:
            for row in p.get("chars", []):
                used |= set(row)
            used |= set(p.get("advances", {}))
        extra = []
        for s in sprites:
            if s["bg"] != bg or s.get("shared"):
                continue
            rows = _chars(s)
            clash = used & set("".join(rows))
            if clash:
                raise SystemExit("%s: Zeichen doppelt belegt: %s" % (name, sorted("%04X" % ord(c) for c in clash)[:8]))
            extra.append({"type": "bitmap", "file": "kuby:" + s["file"], "height": s["ph"],
                          "ascent": 7 - shift, "chars": rows})
        if name == "b0":
            if chr(HIT) in used:
                raise SystemExit("b0: Klick-Zeichen doppelt belegt")
            extra.append({"type": "bitmap", "file": "kuby:k/ui2menu/klick.png", "height": 9, "ascent": 7,
                          "chars": [chr(HIT)]})
        data["providers"] = keep + extra
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=True, separators=(",", ":"))
    if write_java:
        with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
            f.write(_java(sprites))
        with open(os.path.join(os.path.dirname(JAVA), "AuroraInk.java"), "w", encoding="utf-8", newline="\n") as f:
            f.write(_ink_java())
    print("ok UI 2.0 Menüs:", len(sprites), "Grafiken,", len(fonts), "Schriften")


if __name__ == "__main__":
    apply(sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "resourcepack", "KubyUI"))
