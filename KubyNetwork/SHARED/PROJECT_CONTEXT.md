# Projektkontext – Kuby Network (Stand 12.12.2026)

Repository: `github.com/luno2110-oss/mcserverpack-download-repo` (Branch `main`). Alle Angaben unten sind aus Code,
CI-Konfiguration und `TASKLISTE.md` abgelesen; was nicht gemessen wurde, steht als „nicht geprüft“ da.

## 1. Versionen
| Bestandteil | Version | Quelle |
|---|---|---|
| Minecraft / Server | Paper 1.21.11 | `pom.xml` (paper-api 1.21.11-R0.1-SNAPSHOT), `.github/workflows/server-test.yml` |
| Java | 21 | CI `java-version: '21'` |
| Plugin-API | `api-version: '1.21'` | `plugin.yml` |
| KubyCore (KubyPlugins) | 2.0.14 | `plugin.yml` |
| Bedrock | über Geyser + Floodgate (optional), eigener Bedrock-Pack-Build | `BEDROCK.md`, `tools/build_bedrock_pack.py` |
| Hosting | exaroton (Live- und Testserver „Apfelsaft“) | `.claude/skills/exaroton-deploy` |

## 2. Fremd-Plugins
Vollständig in `PLUGINS.md`. Kurz: **empfohlen** LuckPerms; **optional** DiscordSRV, NuVotifier, WorldEdit,
Geyser/Floodgate. Bewusst **nicht** genutzt (Kuby ersetzt sie): EssentialsX, Vault, Multiverse, WorldGuard/
GriefPrevention, Crate-, Jobs-, Shop-, Vote-, Hologramm-, NPC-, Scoreboard-Plugins. softdepend in plugin.yml:
Votifier, NuVotifier, floodgate, Geyser-Spigot, LuckPerms.

## 3. Eigene Plugins
| Jar | Ordner | Umfang (Java-Dateien) |
|---|---|---|
| KubyCore (Pflicht) | `KubyCore-v2.0.14/KubyPlugins` | 329 Dateien, ~98.000 Zeilen |
| KubySurvival | `KubySurvival-v1.0.0` | 94 |
| KubySkyblock | `KubySkyblock-v1.2.0` | 44 |
| KubyJR | `KubyJR-Addon-1.0.2` | 26 |
| KubySMP | `KubySMP-v1.0.2` | 24 |
| KubyScoreboard | `KubyScoreboard-v1.0.2` | 5 |

## 4. Softwarearchitektur (KubyCore)
- Einstieg `de.kuby.kubyplugins.KubyPlugins` (registriert Services, Listener, Befehle).
- Pakete: `service/` (81 Services: Wirtschaft, Modi, Welten, Kisten, Shops, Pässe, Casino-Kern …), `casino/`,
  `command/`, `listener/`, `gui/`, `ui/`, `cinema/`, `intro/`, `beta/`, `bedrock/`, `staff/`, `support/`, `pvp/`,
  `weapon/`, `cookie/`, `editor/`, `tools/`, `util/`.
- **Modi**: Hub, Survival, SMP, Skyblock; Inventar, Geld, Homes und Fortschritt **je Modus** getrennt
  (`ModeService`, `ModeData`). Spielwelt `modes.<m>.world`, leere Spawnwelt je Modus (`worldbuilder.spawn`,
  `WorldService`, `SpawnWorldListener`).
- **UI**: Menüs als Chest-Inventare mit eigener Schrift (Bitmap-Fonts, negative Abstände) und Item-Modellen aus dem
  Pack; Anzeigen über Display-Entities (ItemDisplay/TextDisplay) statt Hologramm-Plugins; NPCs als Mannequins.
- **Addons** greifen über die öffentlichen Services von KubyCore zu (Abhängigkeit `depend: KubyCore`).
- **Pack-Kopplung**: CI schreibt die SHA-1 des Packs ins Jar, `ui.pack-url: auto` lädt genau das passende Pack.

## 5. Daten und Datenbank
- Überwiegend YAML-Dateien je Service im Plugin-Ordner (`YamlConfiguration`), Konfiguration in `config.yml`.
- SQL nur für das Beta-Bug-Belohnungssystem (`beta/BountyStore.java`): SQLite (Standard) oder MySQL;
  Tabellen `kuby_bugs`, `kuby_credits`, `kuby_meta`. Ohne Treiber Rückfall auf Datei.
- Sicherung: `BackupService` stündlich ZIP aller Kuby-Daten (48 Stück + 1/Tag für 14 Tage). Welten sichert der Hoster.

## 6. Schnittstellen
- Befehle: `/kp …` (Admin), `/kadmin` (Admin-Panel), Spielerbefehle siehe `plugin.yml`.
- Externe: LuckPerms-API (Gruppen anlegen, Ränge), DiscordSRV (nur Abfrage), NuVotifier-Events, Geyser/Floodgate,
  exaroton-API (nur Deploy-Werkzeug, Schlüssel liegt als Netzwerk-Secret der Cloud-Umgebung, nie im Repo).

## 7. Resource-Pack
- Quelle: `resourcepack/KubyUI` (Namespaces `kuby`, `kubyplugins`, `minecraft`). CI zippt es zu `KubyUI-Pack.zip`.
- Gebaut von Python-Skripten in `tools/` (`build_ui_pack.py` ruft die Einzel-Builder auf: Menüs, Icons, Casino,
  Kisten-Modelle `build_crate_models.py`, Schriften …). Prüfung `tools/check_fonts.py` (keine Schriftzelle > 256 px).
- Item-Definitionen `assets/kuby/items/...` (1.21.4+-Format), Modelle `assets/kuby/models/...`.
- Stilregeln für Grafiken: `CLAUDE.md`, `tools/icon_db/STYLE.md`, `STIL_GPT.md`, `STIL_JUWELEN.md`.

## 8. Werkzeuge
GitHub Actions (Build, Server-Test mit SELFTEST, Bedrock-Test, Belastungstest mit 10 Bots, Client-Bilder, Shader-
Bilder), Maven, Python 3 (Pillow) für Pack und Grafik, Blockbench-Dateien (`.bbmodel`, Umwandlung
`tools/bbmodel_to_java.py`), Playwright/Chromium für Bilder, exaroton-Deploy (`tools/exaroton_deploy.py`).

## 9. Funktionen
**Umgesetzt (Auszug)**: Wirtschaft je Modus, Juwelen/Tokens, Juwelen-/XP-/Token-Shop mit Angeboten, Battlepass/
Skypass, Kisten mit 3D-Modellen (7 Modelle) und virtuellen Schlüsseln, Casino (Slots, Roulette, Blackjack, Poker,
Plinko, Pferderennen, Billard, Glücksrad, KI-Gäste), Angeln, Jobs/Level, Claims, Handel, Markt, Aufträge, Quests,
Erfolge, Votes, Beta-Bug-Belohnung, LuckPerms-Ränge, Changelog-Fenster, Cutscenes, NPCs, Spawnwelten, Deko-Schutz.
Vollständige Liste mit Status: `TASKLISTE.md`.

**Geplant/offen**: Bug-Jäger-Bestenliste, Beta-Tester-Abzeichen, Beta-Willkommen, Einführung, Cosmetics-Überarbeitung,
Scrollbalken-Feinschliff, Kisten-Animationen (bbmodel-Animationen liegen bereit), Dungeons (Survival), Farmpass.

## 10. Bekannte Einschränkungen
- Vieles ist nur per CI (Bots, Selbsttest) geprüft, nicht mit echten Spielern (TASKLISTE Abschnitt B).
- Casino für Bedrock gesperrt; Item-Display-Modelle auf Bedrock eingeschränkt.
- Menüs hängen an GUI-Größe (2–4 geprüft im CI-Bild, nicht auf allen Auflösungen).
- Kein vollständiger Pack-Build im Cloud-Container möglich (Speicher), nur Einzel-Builder.
- Java-Modelle: Würfel nur −16..32, Drehung nur eine Achse in 22,5°-Schritten.

## 11. Architekturentscheidungen (Kurzfassung, Details in DECISIONS.md)
Eigene Basis statt Fremd-Plugins (getrennte Daten je Modus, keine doppelten Befehle); Display-Entities statt
Hologramm/NPC-Plugins; Pack-Prüfsumme im Jar; YAML statt Datenbank außer bei Bug-Belohnungen.

## 12. Getestete Ansätze mit Ergebnis
- CI-Server-Test je Push: SELFTEST mit 0 Fehlern, „[Scrollen] gesamt: 0 von 569“ (Stand 2b596a7).
- Belastungstest 10 Bots, 4 Minuten (Befehle, Menüs, Angeln, /bug) – grün.
- KI-Casino-Gäste: 3 Gäste an allen 9 Tischen, 0 Sitzfehler (CI, 2b596a7).
- Schriftzellen > 256 px führten zu Kästchen → auf ≤ 128 px je Zeichen begrenzt (9.7).

## 13. Langfristige Ziele
Stabiler Netzwerkbetrieb mit vier Modi, Premium-Optik (eigene Grafiken im festgelegten Stil), Bedrock-Unterstützung,
spätere Erweiterungen (Dungeons, weitere Casino-Spiele, Events).
