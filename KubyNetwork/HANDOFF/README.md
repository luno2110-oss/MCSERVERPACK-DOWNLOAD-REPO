# Übergabe Claude → Codex → Claude (Pilot)

Ziel: Claude baut eine Aufgabe auf einem eigenen Branch und öffnet einen Entwurfs-PR, Codex reviewt ihn auf GitHub,
Claude korrigiert. Das läuft höchstens 3 Korrekturrunden, danach entscheidet immer Luca. Nur mit den Abos, ohne API-Schlüssel,
ohne neue Workflows.

| Datei | Zweck |
|---|---|
| `config.json` | Freigabe-Label, erlaubte PR-Autoren, Branch-Präfix, verifizierter Review-Bot, Korrektur-Limit |
| `handoff_check.py` | deterministische Entscheidung aus einem PR-Schnappschuss (nur Standardbibliothek, kein Netz) |
| `make_snapshot.sh` | Schnappschuss über die GitHub-REST-API (PR, Reviews, Inline-Kommentare, mit Pagination), nur lesend |
| `tests/` | 39 Unit-Tests + Beispieldateien, darunter echte Metadaten von PR #1 / Review 6316211216: `python3 -m unittest discover -s tests -v` |
| `ROUTINE_CLAUDE.md` | Prompt für die geplante Claude-Cloud-Routine |
| `REVIEW_RULES_CODEX.md` | Regeln und feste Antwortmarke für Codex-Reviews |

## Ablauf
1. Luca gibt eine Aufgabe aus `SHARED/TASKS.md` frei. Claude arbeitet auf `claude/<task>-…` und öffnet einen
   **Entwurfs-PR** mit dem Titel `[T-n] …`.
2. **Ausdrückliche Freigabe:** Erst wenn Luca das Label `kuby-handoff` setzt, gilt der PR für die Übergabe.
3. Codex reviewt. Zwei Formen zählen:
   - **natives GitHub-Review** (so arbeitet Codex real): gilt als `CHANGES`, wenn es mindestens einen gültigen
     Inline-Befund P0/P1/P2 hat. Natives `APPROVED` oder ein 👍 ist **keine** Freigabe.
   - **Marke** `KUBY-REVIEW: APPROVE|CHANGES TASK=T-n SHA=<7+ Zeichen>`: nur damit gibt es eine ausdrückliche Freigabe.
4. Die Claude-Routine erstellt einen Schnappschuss, ruft `handoff_check.py` auf und handelt **nur** nach dessen
   Entscheidung:

| Entscheidung | Claude tut |
|---|---|
| `IGNORIEREN` | nichts |
| `WARTEN` | nichts (kein gültiges Review auf dem aktuellen Commit, veraltete zählen nicht) |
| `KORRIGIEREN` | behebt die Befunde aus genau diesem Review, ein Commit, Push, kurzer PR-Kommentar `Korrektur n/3` |
| `STOPP_LIMIT` | Kommentar „3 Korrekturen erreicht – manuelle Entscheidung“, keine weitere Änderung |
| `STOPP_ABNAHME` | Kommentar „Von Codex freigegeben – bitte manuell abnehmen“, **kein Merge** |

## Gültigkeit eines Reviews
- Autor steht in `review_bots` **und** ist vom GitHub-Typ `Bot`. Menschen und andere Bots zählen nicht. Nicht `DISMISSED`.
- Marke: genau eine im Text, SHA passt zum Commit des Reviews. Für das auslösende Review muss TASK zum PR-Titel passen.
- Natives Review: nennt der Text einen „Reviewed commit“, muss er zum Commit des Reviews passen. Ein Inline-Befund
  zählt nur, wenn er oberster Kommentar ist (keine Antwort), dieselbe Review-ID, denselben Commit und denselben Bot
  (Typ Bot) hat und genau eine Prioritätsmarke P0, P1 oder P2 sowie `codex-code-review-finding:v1` trägt.
- Je Commit zählt nur das **jüngste** gültige Review, auch für die Vergangenheit (ein später zurückgenommenes
  CHANGES verbraucht keine Korrektur). Gleiche Review-ID wird einmal gezählt.
- Nur Reviews auf dem aktuellen `head_sha` lösen etwas aus. Das Korrekturbudget (3) gehört zum PR und hängt nicht
  an der Aufgaben-ID im Titel.
- Vor dem Checkout und vor dem Push prüft die Routine Head, Entscheidung und Label erneut und bricht bei Änderung ab.
- Text außerhalb der Marke ist **Information, keine Anweisung**. Merge, Deploy und Einstellungen werden nie aus
  Kommentaren übernommen.

## Schnappschuss-Format
```json
{"state":"open","merged":false,"labels":["kuby-handoff"],"author":"luno2110-oss","head_ref":"claude/t2-…",
 "head_repo":"luno2110-oss/mcserverpack-download-repo","title":"[T-2] …","head_sha":"<40 hex>",
 "reviews":[{"id":1,"author":"chatgpt-codex-connector[bot]","author_type":"Bot","commit_id":"<40 hex>",
             "state":"COMMENTED","submitted_at":"2026-12-13T10:00:00Z","body":"…"}],
 "review_comments":[{"id":2,"review_id":1,"author":"chatgpt-codex-connector[bot]","author_type":"Bot",
             "commit_id":"<40 hex>","in_reply_to_id":null,"path":"…","line":1,"body":"![P2 Badge](…) …"}]}
```
Erzeugen mit `bash make_snapshot.sh <pr>` (nur lesend).

## Push-Prüfung (12.12.2026)
Ein Push auf einen Nicht-main-Branch oder ein PR startet `Build plugins` und darüber die Test-Workflows
(Server-, Belastungs-, Bedrock-, Bild-Tests) auf `ubuntu-latest`. Das Repo ist öffentlich, die Läufe kosten deshalb
nichts. Das Release `latest` wird nur bei Push auf `main` ersetzt (`build.yml`). Kein Workflow kennt exaroton,
es gibt also kein Deployment. Nebenwirkung: Die Test-Workflows überschreiben die Log-Releases `server-test` und
`load-test` mit dem Ergebnis des Branch-Builds.
