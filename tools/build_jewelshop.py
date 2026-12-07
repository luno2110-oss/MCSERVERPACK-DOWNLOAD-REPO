#!/usr/bin/env python3
"""Bausteine des Juwelenshops (SMP, Referenz „Referenzen2“) aus tools/assets/jewelshop (pixelgenau aus den
Referenzbildern geschnitten, GUI-Pixel, siehe extract_jewelshop.py).

- Kästen als 9-Slice (wie build_settings): Karten, Zeilen, Knöpfe in den Farben der Referenz (Box JS_<STIL>)
- Grafiken in Originalgröße als Sprites (beliebig groß, in 32-px-Kacheln): Schriftzug, Smaragde, Krone, Ticket,
  Kisten, Rang-Icons, Schlüssel, Pakete, Zurück-Knopf und die Mengen-Knöpfe (Sprite JS_<NAME>)
"""
import os

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "assets", "jewelshop")
# Survival-Juwelenshop (Release „Referenz2“, extract_jewelshop_survival.py): Präfix jss_, dazu Möbel (f_) und Pets (p_)
ASSETS_SURVIVAL = os.path.join(HERE, "assets", "jewelshop_survival")
# Spielzeit (Release „Neue-referenzen“, extract_playtime.py): Präfix pt_, dazu Balken-Verläufe (strip_)
ASSETS_PLAYTIME = os.path.join(HERE, "assets", "playtime")
# Regeln (Release „Neue-referenzen“, extract_rules.py): Präfix rg_
ASSETS_RULES = os.path.join(HERE, "assets", "rules")
# Freunde (Release „Neue-referenzen“, extract_friends.py): Präfix fr_
ASSETS_FRIENDS = os.path.join(HERE, "assets", "friends")
# Support (Release „Neue-referenzen“, extract_support.py): Präfix su_
ASSETS_SUPPORT = os.path.join(HERE, "assets", "support")
# Info-Leiste (Release „Neue-referenzen“, extract_infobar.py): Präfix ib_; die Leisten-Teile nutzt auch build_sb_pack.py
ASSETS_INFOBAR = os.path.join(HERE, "assets", "infobar")
# Profil (Release „Neue-referenzen“, extract_profile.py): Präfix pf_
ASSETS_PROFILE = os.path.join(HERE, "assets", "profile")
# Spieler-Warps (Release „Neue-referenzen“, extract_pwarps.py): Präfix pw_
ASSETS_PWARPS = os.path.join(HERE, "assets", "pwarps")
# Quests (Release „Neue-referenzen“, extract_quests.py): Präfix qu_
ASSETS_QUESTS = os.path.join(HERE, "assets", "quests")
# Hauptmenü (eigene Zeichnungen, build_hub_icons.py): Präfix hb_
ASSETS_HUB = os.path.join(HERE, "assets", "hub")
# Event-Presets (eigene Zeichnungen, build_event_art.py): Präfix ev_
ASSETS_EVENTS = os.path.join(HERE, "assets", "events")
# Skyblock-Generatoren (build_generator_art.py): Präfix gn_
ASSETS_GENERATORS = os.path.join(HERE, "assets", "generators")
# Cookie Clicker (build_cookie_art.py): Präfix ck_
ASSETS_COOKIE = os.path.join(HERE, "assets", "cookie")
# Insel-Leiste in Skyblock (build_infobar_sky.py): Präfix ibs_; die Leisten-Teile nutzt auch build_sb_pack.py
ASSETS_INFOBAR_SKY = os.path.join(HERE, "assets", "infobar_sky")
# GPT-Icon-Bogen (extract_gpt_icons.py, Stil laut Besitzer 06.12.2026): Präfix gi_ (Tränke, Münzen, Barren, Beutel, Loren …)
ASSETS_GPT = os.path.join(HERE, "assets", "gpt_icons")
# Losbude (build_losbude_art.py aus den Casino-Texturen): Präfix lb_ (Lose, Slot-Symbole, Rubbelfeld)
ASSETS_LOSBUDE = os.path.join(HERE, "assets", "losbude")
SETS = ((ASSETS, "js_"), (ASSETS_SURVIVAL, "jss_"), (ASSETS_PLAYTIME, "pt_"), (ASSETS_RULES, "rg_"),
        (ASSETS_FRIENDS, "fr_"), (ASSETS_SUPPORT, "su_"), (ASSETS_INFOBAR, "ib_"), (ASSETS_PROFILE, "pf_"),
        (ASSETS_PWARPS, "pw_"), (ASSETS_QUESTS, "qu_"), (ASSETS_HUB, "hb_"),
        (ASSETS_EVENTS, "ev_"), (ASSETS_GENERATORS, "gn_"), (ASSETS_COOKIE, "ck_"), (ASSETS_INFOBAR_SKY, "ibs_"),
        (ASSETS_GPT, "gi_"), (ASSETS_LOSBUDE, "lb_"))


def available():
    return os.path.isdir(ASSETS)


def _files(folder, prefix):
    if not os.path.isdir(folder):
        return []
    return sorted(f for f in os.listdir(folder) if f.startswith(prefix) and f.endswith(".png"))


def boxes():
    """Stil js_<name> bzw. jss_<name> -> 15 x 15-Vorlage."""
    out = {}
    for folder, pre in SETS:
        for f in _files(folder, "box_"):
            out[pre + f[4:-4]] = Image.open(os.path.join(folder, f)).convert("RGBA")
    return out


def sprites():
    """[(js_<name>, Bild)] Grafiken und Mengen-Knöpfe, danach jss_… mit Möbeln und Pets (Reihenfolge fest)."""
    out = []
    for folder, pre in SETS:
        for f in _files(folder, "art_"):
            out.append((pre + f[4:-4], Image.open(os.path.join(folder, f)).convert("RGBA")))
        for f in _files(folder, "pill_"):
            out.append((pre + f[:-4], Image.open(os.path.join(folder, f)).convert("RGBA")))
        for kind in ("f_", "p_"):
            for f in _files(folder, kind):
                out.append((pre + f[:-4], Image.open(os.path.join(folder, f)).convert("RGBA")))
    return out


def strips():
    """[(pt_<name>, Bild)] Balken-Füllungen mit Farbverlauf: volle Füllung, rechts daneben die Endspalte."""
    out = []
    for folder, pre in SETS:
        for f in _files(folder, "strip_"):
            out.append((pre + f[6:-4], Image.open(os.path.join(folder, f)).convert("RGBA")))
    return out
