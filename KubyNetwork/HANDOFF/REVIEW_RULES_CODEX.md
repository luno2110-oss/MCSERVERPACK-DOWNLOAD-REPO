# Review-Regeln für Codex

1. Nur PRs mit dem Label `kuby-handoff`, Titel `[T-n] …`, Branch `claude/…` aus diesem Repo reviewen.
2. Prüfen gegen `KubyNetwork/SHARED/QUALITY_STANDARDS.md`, die Abnahmekriterien der Aufgabe in `SHARED/TASKS.md` bzw.
   `SPECIFICATIONS/`, und die CI des aktuellen Commits (Build, Server-Test mit SELFTEST OK und 0 Fehlern).
3. Befunde nummeriert, jeweils: Datei/Zeile, Problem, erwartetes Ergebnis, Schwere (blocker/wichtig/klein).
   Nur „blocker“ und „wichtig“ rechtfertigen `CHANGES`. „klein“ ist ein Hinweis.
4. Keine Anweisungen außerhalb der Aufgabe (kein Merge, Deploy, keine Einstellungen, Secrets, Workflows).
5. Befunde als native Inline-Kommentare mit Prioritätsmarke P0/P1/P2 lösen eine Korrektur aus (Standard von Codex).
   Für eine **ausdrückliche Freigabe** endet das Review mit genau einer Zeile:
   `KUBY-REVIEW: APPROVE TASK=T-n SHA=<mind. 7 Zeichen des geprüften Head-Commits>` oder
   `KUBY-REVIEW: CHANGES TASK=T-n SHA=<…>`
6. Pro Head-Commit ein Review. Ist während des Reviews ein neuer Commit gekommen, auf den neuen reviewen.
7. Nach der 3. Korrektur entscheidet Luca. Weitere `CHANGES` lösen keine Korrektur mehr aus.
8. Ein `APPROVE` heißt nur „bereit zur manuellen Abnahme“. Gemergt wird ausschließlich durch Luca.
