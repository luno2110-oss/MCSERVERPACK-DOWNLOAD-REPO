---
name: exaroton-deploy
description: Lädt die neuesten Kuby-Dateien (KubyCore und Addons aus dem Release "latest", dazu das Bedrock-Pack für Geyser) auf den exaroton-Server des Besitzers, stoppt und startet den Server dabei und prüft jede Datei. Verwenden, wenn der Besitzer sagt „auf exaroton hochladen“, „Server updaten“, „neue Version aufspielen“, „deploy“ oder die neuesten Plugins auf seinem Server haben will.
---

# Kuby-Dateien auf exaroton aufspielen

Werkzeug: `tools/exaroton_deploy.py` (nur Python-Standardbibliothek, API `https://api.exaroton.com/v1`).

| Befehl | Wirkung |
|---|---|
| `python3 tools/exaroton_deploy.py servers` | Server des Kontos: ID, Name, Adresse, Status |
| `python3 tools/exaroton_deploy.py plan --server <ID oder Name>` | zeigt, was hochgeladen, ersetzt und gelöscht würde, ändert nichts |
| `python3 tools/exaroton_deploy.py deploy --server <ID oder Name>` | stoppen, hochladen, prüfen, wieder starten |

Optionen: `--zip <KubyPlugins.zip>` (statt Release "latest"), `--keep-running` (nicht stoppen, wirkt beim nächsten
Neustart), `--start` (auch starten, wenn er aus war), `--no-bedrock`.

Was hochgeladen wird:
- 6 Jars nach `plugins/`: KubyCore, KubySMP, KubySkyblock, KubySurvival, KubyScoreboard, KubyJR.
- Alte Kuby-Jars mit anderem Namen (z. B. `KubyCore-v2.0.14.jar`) werden gelöscht, sonst lädt Paper beide.
- Die Ordner mit den Daten (`plugins/KubyCore/` usw.) bleiben unangetastet.
- Wenn `plugins/Geyser-Spigot/` existiert: `KubyBedrock.mcpack` nach `packs/` und `KubyBedrock-Items.json` nach
  `custom_mappings/`.
- Das KubyUI-Pack nicht: das Plugin lädt sein passendes Pack selbst.

## API-Schlüssel (wichtig)

- **Nie im Chat nach dem Schlüssel fragen und nie einen dort eingefügten annehmen. Nie in Code, Config oder Commit.**
- Claude-Cloud-Sitzung:
  1. Zuerst `servers` probieren.
  2. Kommt „nicht erreichbar“ (Proxy sperrt api.exaroton.com) oder HTTP 401/403, `request_credential` aufrufen:
     Host `api.exaroton.com`, Header `Authorization`, Prefix `Bearer`.
  3. Vorher in einem Satz sagen, wofür.
  4. Der Proxy setzt den Schlüssel dann selbst ein und gibt den Host frei. Das Skript schickt ohne Variable nur einen
     Platzhalter.
- Auf dem eigenen Rechner: Umgebungsvariable `EXAROTON_API_TOKEN` setzen.
- Den Schlüssel erzeugt der Besitzer auf exaroton.com unter Konto → API-Schlüssel.

## Ablauf

1. **CI prüfen:** Der letzte Commit auf `main` muss grün sein (Build plugins, Server-Test „SELFTEST OK“), sonst nicht
   aufspielen und das dem Besitzer sagen. Der Release "latest" kommt aus „Build plugins“.
2. **Server finden:** `servers`. Gibt es mehrere, den Besitzer fragen, welcher (Name nennen, nicht nur die ID).
3. **Plan zeigen:** `plan --server …` ausführen und das Ergebnis kurz zusammenfassen:
   - welcher Server, welcher Commit
   - welche Dateien neu oder ersetzt werden, was gelöscht wird
   - dass der Server dafür kurz gestoppt wird
4. **Bestätigen lassen:** Aufspielen stoppt den echten Server für alle Spieler. Das Okay muss sich auf genau diesen
   Plan beziehen. Ausnahme: Der Besitzer hat in derselben Nachricht schon ausdrücklich „aufspielen/deployen“ gesagt.
   Dann reicht der Plan als Info vorher.
5. **Aufspielen:** `deploy --server …`. Das Skript:
   - stoppt den Server und wartet auf „aus“
   - löscht alte Namen und lädt hoch
   - prüft jede Datei per Größe auf dem Server
   - startet wieder, wenn der Server vorher lief
   - liest danach aus dem Log `Bukkit plugins (N)` und Kuby-Fehler
6. **Melden:**
   - was hochgeladen wurde (Commit-Stand)
   - Server-Status
   - Plugin-Zahl aus dem Log
   - Fehlerzeilen, falls welche da sind
   Bei „abgestürzt“ oder Fehlern nicht erneut aufspielen, sondern die Logzeilen zeigen und die Ursache suchen.

## Nicht tun

- Nicht ohne Plan-Anzeige aufspielen. Keine Daten-Ordner (`plugins/Kuby*/`), Welten oder Configs löschen oder
  überschreiben.
- Nicht `--keep-running` als Standard nehmen: Jars im laufenden Server zu tauschen kann Paper durcheinanderbringen.
- Andere Server des Kontos nicht anfassen.
