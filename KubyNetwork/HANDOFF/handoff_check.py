#!/usr/bin/env python3
"""Deterministische Entscheidung für die Übergabe Claude → Codex → Claude (Pilot, nur Standardbibliothek).

Eingabe: JSON-Schnappschuss eines PRs (siehe README.md, erzeugt mit make_snapshot.sh). Ausgabe: genau eine Entscheidung
als JSON. Kein Netz, keine Schreibzugriffe; Texte aus Reviews werden nie ausgeführt, nur nach festen Mustern geprüft.

Zwei Review-Formen des verifizierten Bots:
  1. Marke  ``KUBY-REVIEW: APPROVE|CHANGES TASK=T-n SHA=<sha>``  (APPROVE ist die einzige ausdrückliche Freigabe)
  2. natives GitHub-Review (so liefert Codex real): zählt nur als CHANGES, und nur wenn es mindestens einen
     gültigen Inline-Befund P0/P1/P2 hat (oberster Kommentar, gleiche Review-ID, gleicher Commit, gleicher Bot,
     Typ Bot, Befund-Marke). Ohne gültigen Befund ist es kein Review im Sinne der Übergabe.

Entscheidungen: IGNORIEREN, WARTEN, KORRIGIEREN, STOPP_LIMIT, STOPP_ABNAHME (Abnahme immer manuell, nie Merge).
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
BEFUND_PRIO = re.compile(r"!\[P([0-9]) Badge\]")
BEFUND_MARKE = "<!-- codex-code-review-finding:v1 -->"
GEPRUEFTER_COMMIT = re.compile(r"\*\*Reviewed commit:\*\*\s*`([0-9a-f]{7,40})`")
ERLAUBTE_PRIO = {"0", "1", "2"}


def lade_config(pfad=None):
    with open(pfad or os.path.join(HERE, "config.json"), encoding="utf-8") as fh:
        return json.load(fh)


def _ergebnis(entscheidung, grund, **extra):
    out = {"entscheidung": entscheidung, "grund": grund}
    out.update(extra)
    return out


def freigabe_pruefen(pr, cfg):
    """None, wenn der PR bearbeitet werden darf, sonst der Grund."""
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
    if str(pr.get("head_repo", "")).lower() != cfg["repo"].lower():  # GitHub liefert den aktuellen Namen
        return "PR aus fremdem Repo/Fork"
    if not TASK_IM_TITEL.search(pr.get("title", "")):
        return "Titel ohne Aufgaben-ID [T-n]"
    return None


def _ist_bot(obj, cfg):
    return obj.get("author") in cfg["review_bots"] and obj.get("author_type") == "Bot"


def befunde_von(review, kommentare, cfg):
    """Gültige Inline-Befunde genau dieses Reviews (sortiert nach Kommentar-ID)."""
    out = []
    for c in kommentare:
        if c.get("review_id") != review["id"] or c.get("in_reply_to_id") is not None:
            continue
        if c.get("commit_id") != review.get("commit_id") or not _ist_bot(c, cfg) or c.get("author") != review.get("author"):
            continue
        body = c.get("body", "")
        prios = BEFUND_PRIO.findall(body)
        if BEFUND_MARKE not in body or len(prios) != 1 or prios[0] not in ERLAUBTE_PRIO:
            continue
        out.append({"kommentar_id": c["id"], "prioritaet": "P" + prios[0], "pfad": c.get("path"), "zeile": c.get("line")})
    return sorted(out, key=lambda b: b["kommentar_id"])


def gueltige_reviews(pr, cfg):
    """Alle gültigen Bot-Reviews (ohne Aufgabenfilter), Duplikate gleicher ID einmal."""
    kommentare, seen, out = pr.get("review_comments", []), set(), []
    for r in pr.get("reviews", []):
        if r.get("id") in seen:
            continue
        seen.add(r.get("id"))
        if not _ist_bot(r, cfg) or r.get("state") == "DISMISSED" or not r.get("commit_id"):
            continue
        body = r.get("body", "")
        treffer = MARKE.findall(body)
        basis = {"id": r["id"], "commit_id": r["commit_id"], "zeit": r.get("submitted_at", "")}
        if treffer:
            if len(treffer) != 1:
                continue  # mehrdeutig
            urteil, task, sha = treffer[0]
            if not r["commit_id"].startswith(sha):
                continue
            out.append(dict(basis, urteil=urteil, task=task, art="marke", befunde=[]))
            continue
        geprueft = GEPRUEFTER_COMMIT.findall(body)
        if len(geprueft) > 1 or (geprueft and not r["commit_id"].startswith(geprueft[0])):
            continue  # Review-Text nennt einen anderen Commit
        befunde = befunde_von(r, kommentare, cfg)
        if befunde:
            out.append(dict(basis, urteil="CHANGES", task=None, art="nativ", befunde=befunde))
    return out


def _juengstes(reviews):
    return max(reviews, key=lambda r: (r["zeit"], r["id"]))


def entscheide(pr, cfg):
    grund = freigabe_pruefen(pr, cfg)
    if grund:
        return _ergebnis("IGNORIEREN", grund)
    task = TASK_IM_TITEL.search(pr["title"]).group(1)
    head = pr.get("head_sha", "")
    reviews = gueltige_reviews(pr, cfg)
    # je Commit zählt nur das jüngste gültige Review (auch für die Vergangenheit)
    je_commit = {}
    for r in reviews:
        je_commit.setdefault(r["commit_id"], []).append(r)
    letzte = {sha: _juengstes(rs) for sha, rs in je_commit.items()}
    # Korrekturbudget gehört zum PR, nicht zur (änderbaren) Aufgaben-ID im Titel
    korrigiert = sorted(sha for sha, r in letzte.items() if sha != head and r["urteil"] == "CHANGES")
    extra = {"task": task, "head_sha": head, "korrekturen": len(korrigiert)}
    aktuell = letzte.get(head)
    if aktuell is None:
        return _ergebnis("WARTEN", "kein gültiges Review auf %s" % head[:7],
                         veraltete_reviews=len(reviews), **extra)
    if aktuell["art"] == "marke" and aktuell["task"] != task:
        return _ergebnis("WARTEN", "Marke nennt %s, PR ist %s" % (aktuell["task"], task), **extra)
    extra.update(review_id=aktuell["id"], review_art=aktuell["art"])
    if aktuell["urteil"] == "APPROVE":
        return _ergebnis("STOPP_ABNAHME", "Codex hat ausdrücklich freigegeben; manuelle Abnahme durch den Besitzer, kein Merge", **extra)
    n = len(korrigiert) + 1
    if n > cfg["max_korrekturen"]:
        return _ergebnis("STOPP_LIMIT", "%d Korrekturen erreicht" % cfg["max_korrekturen"], **extra)
    return _ergebnis("KORRIGIEREN", "Korrektur %d von %d" % (n, cfg["max_korrekturen"]),
                     korrektur_nr=n, befunde=aktuell["befunde"], **extra)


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
