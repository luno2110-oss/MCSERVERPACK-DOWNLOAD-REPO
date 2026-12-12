# Kuby Network – gemeinsamer Arbeitsbereich (Claude + ChatGPT/Codex)

Einstieg für beide Agenten. Zuerst lesen: `SHARED/PROJECT_CONTEXT.md`, dann `SHARED/COMMUNICATION.md`.

| Ordner | Inhalt | Hauptverantwortung |
|---|---|---|
| `SHARED/` | Kontext, Kommunikation, Aufgaben, Entscheidungen, Changelog, Qualitätsstandards, Nachrichten | beide |
| `REFERENCES/` | freigegebene Vorlagen (Bilder, Videos-Standbilder, Links) mit kurzer Beschreibung | ChatGPT |
| `ASSETS/` | Modelle, Texturen, Animationen, UI-Entwürfe vor der Übernahme ins Pack | ChatGPT |
| `SPECIFICATIONS/` | Feature-Spezifikationen mit Abnahmekriterien | ChatGPT (Entwurf), Claude (technische Prüfung) |
| `PLUGINS/` | technische Notizen und Schnittstellen zu den Plugins (Code liegt weiter in `KubyCore-v2.0.14/` usw.) | Claude |
| `REVIEWS/` | Code- und Visual-Reviews, je Review eine Datei | beide |

Der eigentliche Code und das Pack bleiben an ihren bisherigen Orten (siehe PROJECT_CONTEXT.md, Abschnitt 4 und 7);
`KubyNetwork/` ist die Abstimmungsebene darüber. Keine Zugangsdaten in diesen Ordner.
