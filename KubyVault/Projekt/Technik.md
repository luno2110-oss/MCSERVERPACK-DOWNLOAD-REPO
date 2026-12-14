# Technik
Zurück: [[🏠 Start]]

- **Server:** Paper 1.21.11, Java 21, **Java-only** seit 14.12.2026 (Geyser/Floodgate entfernt wegen Simple Voice Chat, siehe [[Bedrock]]).
- **Eigene Plugins:** KubyCore 2.0.14 (Pflicht, ~330 Java-Dateien) + Addons KubySurvival, KubySkyblock, KubySMP,
  KubyJR, KubyScoreboard. Ordner auf dem Server: `plugins/KubyCore/`.
- **Fremd-Plugins:** empfohlen LuckPerms; optional DiscordSRV, NuVotifier, WorldEdit. Bewusst **nicht**: Essentials,
  Vault, Multiverse, WorldGuard, Crate-/Shop-/Hologramm-/NPC-Plugins (siehe `PLUGINS.md`).
- **Daten:** YAML je Service; SQL (SQLite/MySQL) nur für Bug-Belohnungen (`kuby_bugs`, `kuby_credits`, `kuby_meta`).
- **Pack:** `resourcepack/KubyUI`, gebaut von Python-Skripten in `tools/` (nie den kompletten Build im Container
  starten, nur einzelne Skripte). CI schreibt die Pack-Prüfsumme ins Jar.
- **CI (GitHub Actions):** Build, Server-Test mit SELFTEST (0 Fehler, „[Scrollen] gesamt: 0 von N“), Bedrock-, Belastungs-,
  Bild-Tests. Repo: `luno2110-oss/MCSERVERPACK-DOWNLOAD-REPO` (öffentlich, Actions kostenlos).
- Ausführlich: `KubyNetwork/SHARED/PROJECT_CONTEXT.md`.
