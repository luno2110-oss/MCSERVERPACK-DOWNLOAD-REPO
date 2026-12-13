# Arbeitsregeln
Zurück: [[🏠 Start]]

- Antworten auf Deutsch, kurz und verständlich.
- Nach jeder Änderung: `TASKLISTE.md` aktualisieren, auf `main` committen und pushen, CI prüfen (Build, Server-Test,
  SELFTEST 0 Fehler).
- Spieler-Updates: neue Version oben in `changelog.yml` (max. 4 Abschnitte, 10 Punkte); Admin-Themen mit `admin: true`.
- Upload/Neustart des Servers nur nach ausdrücklichem Okay.
- Sparsam mit Credits; Bilder/Übersichten nur, wenn gewünscht. Generierungs-Dienste (ElevenLabs, Higgsfield, ForgeGUI)
  nicht ungefragt.
- Keine Zugangsdaten in Chat oder Repo. Kein Chaos-SMP-Branding kopieren (nur Aufbau als Referenz).
- Neue Grafik erst nach Freigabe durch Luca ins Pack. Qualität vor Tempo, nichts Unfertiges.

## Öffentlich und privat sauber trennen
Das Repo ist öffentlich (Grafik-Pack wird von dort geladen). Deshalb:
- **Privat bleibt lokal:** `KubyVault/Privat/` und `Sitzungsverlauf/` sind in `.gitignore`, ebenso `.env`, `*.privat.md`,
  `*secret*`, `*.key`. Persönliches, Gesprächsverläufe, Server-Zugänge nur dort oder in Lucas lokalem Vault.
- **Vor jedem Commit:** `python3 tools/check_public.py` (prüft vorgemerkte Dateien auf E-Mails, Schlüssel, Tokens,
  Passwörter und private Pfade; `--all` für alles). Bei Fundstellen nicht committen.
- Zugangsdaten nur als Netzwerk-Secret der Cloud-Umgebung, nie in Dateien.
