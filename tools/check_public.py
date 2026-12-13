#!/usr/bin/env python3
"""Prüft vor dem Commit, ob versehentlich Privates ins öffentliche Repo käme (Besitzer 13.12.2026).

Durchsucht die zum Commit vorgemerkten Dateien (git diff --cached) nach E-Mail-Adressen, API-Schlüsseln, Tokens,
privaten Schlüsseln und Passwort-Zuweisungen sowie nach Pfaden, die privat bleiben sollen. Ausgabe: Fundstellen;
Rückgabe 1, wenn etwas gefunden wurde. Aufruf: python3 tools/check_public.py [--all]  (--all: alle getrackten Dateien)
"""
import re
import subprocess
import sys

MUSTER = {
    "E-Mail": re.compile(r"[\w.+-]+@(?!example\.|anthropic\.com|users\.noreply)[\w-]+\.[a-z]{2,}", re.I),
    "GitHub-Token": re.compile(r"gh[pousr]_[A-Za-z0-9]{20,}"),
    "API-Schlüssel": re.compile(r"(sk-[A-Za-z0-9_-]{20,}|xi-api-key\s*[:=]\s*\S{10,}|AKIA[0-9A-Z]{16})"),
    "Privater Schlüssel": re.compile(r"-----BEGIN [A-Z ]*PRIVATE KEY-----"),
    "Passwort": re.compile(r"(passwor[dt]|password)\s*[:=]\s*[\"']?[^\s\"'{}<>]{6,}", re.I),
    "Bearer-Token": re.compile(r"Bearer\s+[A-Za-z0-9._-]{24,}"),
}
PRIVAT = re.compile(r"(^|/)(Privat|Sitzungsverlauf)/|\.privat\.md$|(^|/)\.env")
TEXT = (".md", ".yml", ".yaml", ".json", ".py", ".java", ".txt", ".properties", ".sh", ".toml", ".cfg", ".xml")


def dateien(alle):
    cmd = ["git", "ls-files"] if alle else ["git", "diff", "--cached", "--name-only", "--diff-filter=ACM"]
    return [f for f in subprocess.run(cmd, capture_output=True, text=True).stdout.splitlines() if f]


def main():
    alle = "--all" in sys.argv
    funde = []
    for f in dateien(alle):
        if PRIVAT.search(f):
            funde.append((f, 0, "privater Pfad"))
            continue
        if not f.endswith(TEXT):
            continue
        try:
            with open(f, encoding="utf-8", errors="ignore") as fh:
                for n, zeile in enumerate(fh, 1):
                    for name, rx in MUSTER.items():
                        if rx.search(zeile):
                            funde.append((f, n, name))
        except OSError:
            pass
    for f, n, name in funde:
        print("%s:%d  %s" % (f, n, name))
    print("Prüfung öffentlich: %d Fundstelle(n)" % len(funde))
    return 1 if funde else 0


if __name__ == "__main__":
    sys.exit(main())
