"""UI-Inventar: listet jedes Menü aller Kuby-Plugins mit Aufbau-Bausteinen (für die neue UI, Zwischenphase 21.12.2026).

Liest den Java-Code (kein Server nötig) und schreibt KubyVault/UI-Neu/UI-Inventar.md:
- Dialog-Menüs (Canvas): je Datei die Bildschirm-Methoden, Breite/Höhe, Kasten-, Knopf-, Balken-Stile, Icons,
  Knopf-Beschriftungen und Überschriften.
- Truhen-Menüs (GuiMenu): Titel und Reihen.

Aufruf: python3 tools/ui_inventar.py
"""
import os
import re
import sys
from collections import Counter, OrderedDict

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
OUT = os.path.join(ROOT, "KubyVault", "UI-Neu", "UI-Inventar.md")
ADDONS = OrderedDict([
    ("KubyCore", "KubyCore-v2.0.14/KubyPlugins/src/main/java"),
    ("KubySMP", "KubySMP-v1.0.2/KubySMP/src/main/java"),
    ("KubySurvival", "KubySurvival-v1.0.0/KubySurvival/src/main/java"),
    ("KubySkyblock", "KubySkyblock-v1.2.0/KubySkyblock/src/main/java"),
    ("KubyScoreboard", "KubyScoreboard-v1.0.2/KubyScoreboard/src/main/java"),
    ("KubyJR", "KubyJR-Addon-1.0.2"),
])
SKIP = ("/ui/Canvas.java", "/ui/KitDemo.java")

RE_STYLE = {
    "Kästen": re.compile(r"KitData\.Box\.([A-Z0-9_]+)"),
    "Knöpfe": re.compile(r"KitData\.Button\.([A-Z0-9_]+)"),
    "Kleine Knöpfe": re.compile(r"KitData\.Small\.([A-Z0-9_]+)"),
    "Balken": re.compile(r"KitData\.Fill\.([A-Z0-9_]+)"),
    "Icons": re.compile(r"KitData\.Icon\.([A-Z0-9_]+)"),
    "Mini-Icons": re.compile(r"KitData\.SmallIcon\.([A-Z0-9_]+)"),
    "Sprites": re.compile(r"KitData\.Sprite\.([A-Z0-9_]+)"),
    "Streifen": re.compile(r"KitData\.Strip\.([A-Z0-9_]+)"),
}
RE_LABEL = [
    re.compile(r"\.(?:button|smallButton|labelButton)\([^;\n]*?,\s*\"([^\"]{1,40})\""),
    re.compile(r"new Btn\(\"([^\"]{1,40})\""),
    re.compile(r"(?:gold|btn|chip|tab)\([^;\n]*?\"([^\"]{1,30})\"\s*,\s*nav\.go"),
]
RE_HEAD = [
    re.compile(r"\.heading\(\"([^\"]+)\""),
    re.compile(r"\.(?:title|headline)\(\s*-?\w+\s*,\s*-?\w+\s*,\s*\"([^\"]+)\""),
]
RE_CONST = re.compile(r"(?:static final int|int)\s+([^;]*\b(?:W|H|WIDTH|HEIGHT|W_[A-Z]+|H_[A-Z]+)\s*=\s*\d+[^;]*);")
RE_SHOW = re.compile(r"UiDialog\.show\([^;]*?,\s*(\d{2,3}|[A-Z_]+)\)")
RE_METHOD = re.compile(r"\n    (?:public |private |protected |static |final )*(?:[\w<>\[\], .]+) (\w+)\(([^)]*)\)\s*(?:throws [\w, ]+)?\{")
RE_DOC = re.compile(r"/\*\*(.*?)\*/\s*(?:@\w+\s*)*(?:public |final |abstract )*(?:final )?(?:class|record|enum|interface) ", re.S)
RE_GUIMENU = re.compile(r"class (\w+) extends GuiMenu")
RE_SUPER = re.compile(r"super\(([^;]{0,240})\);")


def clean_doc(d):
    d = re.sub(r"\s*\n\s*\*\s?", " ", d).strip(" *")
    d = re.sub(r"\{@link #?([^}]+)\}", r"\1", d)
    d = re.sub(r"<[^>]+>", "", d)
    first = re.split(r"(?<=[.!])\s", d, maxsplit=1)[0]
    return first[:220]


def methods_with_canvas(src):
    out = []
    ms = list(RE_METHOD.finditer(src))
    for i, m in enumerate(ms):
        end = ms[i + 1].start() if i + 1 < len(ms) else len(src)
        body = src[m.end():end]
        if "new Canvas(" in body:
            heads = [h for r in RE_HEAD for h in r.findall(body)]
            out.append((m.group(1), heads[:2]))
    return out


def fmt_counter(c, n=14):
    items = [f"{k}" + (f"×{v}" if v > 1 else "") for k, v in c.most_common(n)]
    more = len(c) - n
    return ", ".join(items) + (f" … (+{more})" if more > 0 else "")


def scan():
    dialogs, chests = OrderedDict(), OrderedDict()
    totals = {k: Counter() for k in RE_STYLE}
    for addon, rel in ADDONS.items():
        base = os.path.join(ROOT, rel)
        if not os.path.isdir(base):
            continue
        for dp, _, files in os.walk(base):
            if "/build/" in dp.replace("\\", "/") or "/target/" in dp.replace("\\", "/"):
                continue
            for f in sorted(files):
                if not f.endswith(".java"):
                    continue
                path = os.path.join(dp, f)
                relp = os.path.relpath(path, base).replace("\\", "/")
                if any(relp.endswith(s.lstrip("/")) for s in SKIP):
                    continue
                src = open(path, encoding="utf-8", errors="replace").read()
                doc = RE_DOC.search(src)
                doc = clean_doc(doc.group(1)) if doc else ""
                if "new Canvas(" in src or "KadminScreens.Page(" in src or "new Page(" in src and "KadminScreens" in src:
                    styles = {k: Counter(r.findall(src)) for k, r in RE_STYLE.items()}
                    for k in styles:
                        totals[k].update(styles[k])
                    labels = []
                    for r in RE_LABEL:
                        for l in r.findall(src):
                            if l not in labels and not l.startswith("<"):
                                labels.append(l)
                    consts = [c.strip() for c in RE_CONST.findall(src)][:4]
                    shows = sorted(set(RE_SHOW.findall(src)))
                    dialogs.setdefault(addon, []).append(dict(
                        file=relp, doc=doc, methods=methods_with_canvas(src), styles=styles, labels=labels,
                        consts=consts, shows=shows, actions=src.count(".action("), pager="pager" in src,
                        tabs=bool(re.search(r"\btabs?\(", src)), lines=src.count("\n")))
                for m in RE_GUIMENU.finditer(src):
                    sup = RE_SUPER.search(src, m.end())
                    title = ""
                    rows = ""
                    if sup:
                        lit = re.findall(r"\"([^\"]+)\"", sup.group(1))
                        title = lit[0] if lit else sup.group(1)[:60]
                        nums = re.findall(r"\b(\d)\b", sup.group(1))
                        rows = nums[0] if nums else ""
                    chests.setdefault(addon, []).append(dict(file=relp, cls=m.group(1), doc=doc, title=title, rows=rows,
                                                             bg="ChestBg" in src))
    return dialogs, chests, totals


def write(dialogs, chests, totals):
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    nd = sum(len(v) for v in dialogs.values())
    nm = sum(len(d["methods"]) for v in dialogs.values() for d in v)
    nc = sum(len(v) for v in chests.values())
    L = []
    L.append("# UI-Inventar (automatisch)")
    L.append("Zurück: [[UI-Neu Start]] · Erzeugt von `tools/ui_inventar.py` aus dem Code (nicht von Hand ändern, neu "
             "erzeugen). Stand: 21.12.2026.")
    L.append("")
    L.append(f"**{nd} Dateien mit Dialog-Menüs** (Canvas, Grafik-Pack) mit **{nm} Bildschirm-Methoden**, dazu "
             f"**{nc} Truhen-Menüs** (GuiMenu). Der Server-Test baut daraus 786 Dialog-Varianten.")
    L.append("")
    L.append("Spalten: *Bildschirme* = Methoden, die ein Canvas bauen (in Klammern die Überschrift, wenn fest im Code). "
             "*Maße* = Breite/Höhe-Konstanten und Dialog-Höhen aus `UiDialog.show`. *Klickflächen* = Anzahl "
             "`action(...)` im Code. Stil-Namen = Einträge in `KitData` (siehe [[UI-Technik für das Archiv]]).")
    L.append("")
    L.append("## Verwendung der Bausteine über alle Menüs")
    for k, c in totals.items():
        if c:
            L.append(f"- **{k}** ({len(c)} verschiedene): {fmt_counter(c, 40)}")
    L.append("")
    for addon, items in dialogs.items():
        L.append(f"## Dialog-Menüs: {addon} ({len(items)} Dateien)")
        L.append("")
        for d in items:
            L.append(f"### `{d['file']}`")
            if d["doc"]:
                L.append(f"{d['doc']}")
            if d["methods"]:
                ms = []
                for name, heads in d["methods"]:
                    ms.append(name + (" („" + "“, „".join(heads) + "“)" if heads else ""))
                L.append(f"- Bildschirme ({len(ms)}): " + ", ".join(ms))
            maße = []
            if d["consts"]:
                maße.append("; ".join(d["consts"]))
            if d["shows"]:
                maße.append("Dialog-Höhe " + "/".join(d["shows"]))
            if maße:
                L.append("- Maße: " + " · ".join(maße))
            extra = []
            if d["pager"]:
                extra.append("Blättern")
            if d["tabs"]:
                extra.append("Reiter")
            L.append(f"- Klickflächen: {d['actions']}" + (" · " + ", ".join(extra) if extra else "")
                     + f" · {d['lines']} Zeilen Code")
            for k, c in d["styles"].items():
                if c:
                    L.append(f"- {k}: {fmt_counter(c)}")
            if d["labels"]:
                L.append("- Knöpfe: " + ", ".join(f"„{l}“" for l in d["labels"][:30])
                         + (f" … (+{len(d['labels']) - 30})" if len(d["labels"]) > 30 else ""))
            L.append("")
    L.append("## Truhen-Menüs (GuiMenu)")
    L.append("Normale Minecraft-Truhen: nur wo Items hinein/heraus müssen, sonst Ersatz ohne Pack. Hintergrund mit Pack: "
             "`ChestBg` (Spalte *eigener Hintergrund*).")
    L.append("")
    for addon, items in chests.items():
        L.append(f"### {addon} ({len(items)})")
        L.append("| Klasse | Datei | Titel | Reihen | eigener Hintergrund |")
        L.append("|---|---|---|---|---|")
        for c in items:
            L.append(f"| {c['cls']} | `{c['file']}` | {c['title'].replace('|', '/')} | {c['rows']} | {'ja' if c['bg'] else ''} |")
        L.append("")
    open(OUT, "w", encoding="utf-8").write("\n".join(L) + "\n")
    print(f"{OUT}: {nd} Dialog-Dateien, {nm} Bildschirme, {nc} Truhen")


if __name__ == "__main__":
    write(*scan())
