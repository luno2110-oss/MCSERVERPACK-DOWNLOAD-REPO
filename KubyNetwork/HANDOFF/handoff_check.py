#!/usr/bin/env python3
"""Deterministische Entscheidung für die Übergabe Claude → Codex → Claude (Pilot, nur Standardbibliothek).

Eingabe: ein JSON-Schnappschuss eines PRs (Format siehe README.md, Beispiele in tests/fixtures). Ausgabe: genau eine
Entscheidung als JSON. Das Skript liest nichts aus dem Netz, schreibt nichts und führt keine Inhalte aus Kommentaren
aus: Review-Texte werden nur nach der festen Marke ``KUBY-REVIEW:`` durchsucht.

Entscheidungen:
  IGNORIEREN   PR ist nicht freigegeben (Label, Autor, Branch, Zustand) → nichts tun
  WARTEN       kein gültiges Review auf dem aktuellen Commit → nichts tun
  KORRIGIEREN  gültiges CHANGES-Review, Korrektur Nr. n (n ≤ max) → Claude korrigiert genau die Befunde
  STOPP_LIMIT  CHANGES nach max Korrekturen → Label setzen, Besitzer entscheidet
  STOPP_ABNAHME gültiges APPROVE → nichts mergen, Besitzer nimmt manuell ab

Aufruf: python3 handoff_check.py snapshot.json [--config config.json]
"""
import argparse
import json
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
MARKE = re.compile(r"^\s*KUBY-REVIEW:\s*(APPROVE|CHANGES)\s+TASK=(T-\d+)\s+SHA=([0-9a-f]{7,40})\s*$", re.M)
TASK_IM_TITEL = re.compile(r"\[(T-\d+)\]")


def lade_config(pfad=None):
    with open(pfad or os.path.join(HERE, "config.json"), encoding="utf-8") as fh:
        return json.load(fh)


def _ergebnis(entscheidung, grund, **extra):
    out = {"entscheidung": entscheidung, "grund": grund}
    out.update(extra)
    return out


def freigabe_pruefen(pr, cfg):
    """Gibt None zurück, wenn der PR bearbeitet werden darf, sonst den Grund."""
    if pr.get("state") != "open":
        return "PR nicht offen"
    if pr.get("merged"):
        return "PR bereits gemergt"
    if cfg["freigabe_label"] not in pr.get("labels", []):
        return "Label '%s' fehlt (keine ausdrückliche Freigabe)" % cfg["freigabe_label"]
    if pr.get("author") not in cfg["pr_autoren"]:
        return "Autor '%s' nicht freigegeben" % pr.get("author")
    if not str(pr.get("head_ref", "")).startswith(cfg["branch_praefix"]):
        return "Branch nicht '%s…'" % cfg["branch_praefix"]
    if str(pr.get("head_repo", "")).lower() != cfg["repo"].lower():  # GitHub liefert den aktuellen Repo-Namen, Schreibweise egal
        return "PR aus fremdem Repo/Fork"
    if not TASK_IM_TITEL.search(pr.get("title", "")):
        return "Titel ohne Aufgaben-ID [T-n]"
    return None


def gueltige_reviews(pr, cfg, task):
    """Nur Reviews des verifizierten Bots mit korrekter Marke; Duplikate (gleiche id) einmal."""
    seen, out = set(), []
    for r in pr.get("reviews", []):
        if r.get("id") in seen:
            continue
        seen.add(r.get("id"))
        if r.get("author") not in cfg["review_bots"] or r.get("author_type") != "Bot":
            continue
        treffer = MARKE.findall(r.get("body", ""))
        if len(treffer) != 1:
            continue  # keine oder mehrdeutige Marke → ungültig
        urteil, t, sha = treffer[0]
        if t != task or not r.get("commit_id", "").startswith(sha):
            continue  # Marke passt nicht zum Commit, an dem das Review hängt
        out.append({"id": r["id"], "urteil": urteil, "commit_id": r["commit_id"], "zeit": r.get("submitted_at", "")})
    return out


def entscheide(pr, cfg):
    grund = freigabe_pruefen(pr, cfg)
    if grund:
        return _ergebnis("IGNORIEREN", grund)
    task = TASK_IM_TITEL.search(pr["title"]).group(1)
    reviews = gueltige_reviews(pr, cfg, task)
    head = pr.get("head_sha", "")
    # Korrekturen = verschiedene frühere Commits mit gültigem CHANGES (veraltete Reviews zählen nur hier)
    korrigiert = sorted({r["commit_id"] for r in reviews if r["urteil"] == "CHANGES" and r["commit_id"] != head})
    aktuell = [r for r in reviews if r["commit_id"] == head]
    if not aktuell:
        veraltet = len(reviews)
        return _ergebnis("WARTEN", "kein gültiges Review auf %s" % head[:7], task=task,
                         veraltete_reviews=veraltet, korrekturen=len(korrigiert))
    letztes = max(aktuell, key=lambda r: (r["zeit"], r["id"]))  # Duplikate auf demselben Commit: das jüngste zählt
    if letztes["urteil"] == "APPROVE":
        return _ergebnis("STOPP_ABNAHME", "Codex hat freigegeben; manuelle Abnahme durch den Besitzer, kein Merge",
                         task=task, review_id=letztes["id"], korrekturen=len(korrigiert))
    n = len(korrigiert) + 1
    if n > cfg["max_korrekturen"]:
        return _ergebnis("STOPP_LIMIT", "%d Korrekturen erreicht" % cfg["max_korrekturen"], task=task,
                         review_id=letztes["id"], korrekturen=len(korrigiert))
    return _ergebnis("KORRIGIEREN", "Korrektur %d von %d" % (n, cfg["max_korrekturen"]), task=task,
                     review_id=letztes["id"], korrektur_nr=n)


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("snapshot")
    ap.add_argument("--config")
    a = ap.parse_args(argv)
    with open(a.snapshot, encoding="utf-8") as fh:
        pr = json.load(fh)
    print(json.dumps(entscheide(pr, lade_config(a.config)), ensure_ascii=False, sort_keys=True))
    return 0


if __name__ == "__main__":
    sys.exit(main())
