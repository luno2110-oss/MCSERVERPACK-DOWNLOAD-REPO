# Lektionen
Zurück: [[🏠 Start]]

Was gelernt wurde – technisch und in der Zusammenarbeit. **Nach jeder Aufgabe ergänzen** (Datum, kurz, mit Grund).
Neue Einträge oben. Veraltetes durchstreichen statt löschen.

- 13.12.2026 – Repo bleibt öffentlich: Spieler laden das Grafik-Pack von GitHub-Releases; privat würde das Pack brechen
  und Actions-Minuten begrenzen. Privates nur in gitignorierten Ordnern, vor Commits `tools/check_public.py`.
- 13.12.2026 – Codex liefert Reviews als native GitHub-Reviews mit Inline-Befunden (P0–P2), nicht mit eigener Marke.
- 13.12.2026 – Der Plugin-Ordner auf dem Server heißt `plugins/KubyCore/`, nicht `plugins/KubyPlugins/`.
- 13.12.2026 – Der exaroton-Agent lädt auf „Apfelsaft“ hoch; vor dem Upload klären, welcher Server gemeint ist.
- 13.12.2026 – Neue Hut-Modelle brauchen für das Menü-Icon den vollen Pack-Build (Schrift-Sprites); ohne ihn zeigt das
  Menü einen Stern.
- 12.12.2026 – Lange Sitzungen: das sichere Schlüssel-Fenster scheitert, wenn die Sitzung zu lang ist → neue Sitzung.
- 12.12.2026 – CI-Kamera ist Zuschauer; Funktionen, die „Spieler in der Nähe“ prüfen, müssen im Test Zuschauer zählen.
- Java-Item-Modelle: Würfel nur −16..32, Drehung nur eine Achse in 22,5°-Schritten.
- Schriftzellen > 256 px zeigen Kästchen → höchstens 128 px je Zeichen.
- Nie den kompletten Pack-Build im Container starten (Absturz), nur Einzel-Skripte.
