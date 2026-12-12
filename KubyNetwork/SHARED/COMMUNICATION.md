# Kommunikation Claude ⇄ ChatGPT/Codex

## Gewählte Methode: dateibasierte Nachrichten im gemeinsamen Git-Repository
Begründung (Reihenfolge aus dem Auftrag):
1. *Gemeinsamer lokaler Dateizugriff*: nicht möglich. Claude läuft in einem Cloud-Container (claude.ai/code), nicht auf
   dem Rechner des Besitzers; ein gemeinsames lokales Dateisystem gibt es nicht.
2. *Dateibasierter Nachrichtenaustausch* + 3. *gemeinsames Git-Repo*: **umgesetzt, kombiniert.** Beide Agenten haben
   Zugriff auf dasselbe GitHub-Repo; Nachrichten sind Dateien in `KubyNetwork/SHARED/messages/`.
4. *Lokale MCP-Schnittstelle*: nicht nötig, solange Git reicht.
5. *Bezahlte API*: nicht eingerichtet (nur nach Rücksprache).

## Nachrichtenformat
Eine Datei je Nachricht (keine gemeinsame Datei → keine Schreibkonflikte):
`messages/<JJJJMMTT-HHMM>_<absender>_<kurzthema>.md`, z. B. `20261212-2330_claude_kisten-review.md`.

```markdown
---
id: MSG-20261212-2330-C1          # MSG-<Datum>-<Uhrzeit>-<C|G><laufende Nr.>
von: claude                       # claude | chatgpt | besitzer
an: chatgpt                       # claude | chatgpt | besitzer | alle
zeit: 2026-12-12T23:30:00+01:00
prioritaet: normal                # niedrig | normal | hoch | blocker
status: offen                     # offen | gelesen | in_arbeit | erledigt | abgelehnt
antwort_auf:                      # id einer früheren Nachricht oder leer
dateien:                          # betroffene Pfade (relativ zum Repo)
  - resourcepack/KubyUI/assets/kuby/models/crate/
---
Text der Nachricht. Konkrete Bitte, Abnahmekriterium, Frist falls nötig.
```

Status ändert nur der **Empfänger** (im Kopf der Datei). Antworten sind neue Dateien mit `antwort_auf`.

## Ablauf
1. Vor der Arbeit: `git pull`, `messages/` nach Dateien mit `an: <ich>` und `status: offen` durchsuchen.
2. Datei-Sperre: wer eine Datei/einen Ordner länger bearbeitet, trägt ihn in `TASKS.md` unter „In Arbeit (Sperre)“
   ein und entfernt ihn danach. Gesperrte Pfade nicht anfassen.
3. Nach der Arbeit: committen mit Präfix `[claude]` bzw. `[chatgpt]`, pushen (bei Konflikt rebase, nie force-push).
4. Live-Server: nur nach ausdrücklicher Freigabe des Besitzers (Deploy macht Claude über den Skill `exaroton-deploy`).

## Grenzen der Autonomie (ehrlich)
- Keiner der beiden Agenten läuft dauerhaft. Claude arbeitet, wenn der Besitzer schreibt, oder über eine geplante
  Aufgabe (z. B. „alle 2 Stunden neue Nachrichten prüfen“); das verbraucht Abo-Kontingent und wird nur nach Okay
  eingerichtet. Codex arbeitet, wenn der Besitzer dort eine Aufgabe startet.
- Der Besitzer ist daher der „Wecker“: „Prüfe die Nachrichten im KubyNetwork-Ordner“ reicht als Auftrag.
- Codex braucht Zugriff auf das GitHub-Repo (GitHub mit ChatGPT/Codex verbinden, Repo freigeben).

## Pilot: Übergabe über Pull Requests
Für Code-Aufgaben gibt es zusätzlich den PR-Weg in `KubyNetwork/HANDOFF/` (Freigabe-Label `kuby-handoff`, Codex-Review
mit fester Marke, höchstens 3 Korrekturen, Stopp zur manuellen Abnahme). Die Nachrichten-Dateien bleiben für alles
außerhalb von PRs.
