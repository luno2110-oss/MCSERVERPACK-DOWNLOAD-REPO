# Server und Deploy
Zurück: [[🏠 Start]]

- Hoster exaroton. Upload über den Skill `exaroton-deploy` bzw. die exaroton-Agent-Sitzung; erst `plan`, dann `deploy`.
- **Upload und Neustart nur nach ausdrücklichem Okay von Luca** – jedes Mal neu.
- **Live seit 25.12.2026: `ea8d8f76`** auf Apfelsaft (nur Java, ohne Bedrock-Dateien), von der Cloud-Session aufgespielt
  (laut deren Bericht: 6 Kuby-Jars per Größe geprüft, 0 Fehlerzeilen beim Start, Welten, Daten und Configs nicht
  angefasst). Enthält den neuen Itemshop, die Pack-Reparatur, die Tafel-Reparatur und die Korrekturen der Bug-Prüfung.
  Server-Test vorher grün; die Korrekturen der Bug-Prüfung hat vorher niemand im Spiel ausprobiert.
  Offen: Lucas Blick auf Geld, Items und Moduswechsel; `/kp welt einrichten` für Hardcore SMP, falls dort nie gelaufen.
- 13.12.: Stand b48d8ab (alle Kisten-Modelle) wurde auf **Apfelsaft** hochgeladen, 0 Fehler; Kisten-Kinoszene in der
  Server-config aus. **Apfelsaft ist der aktuelle Beta-Server** (Luca, 13.12.).
- Nächster Upload erst, wenn das neue Bug-Fenster fertig ist; Luca bestätigt ihn direkt.
- Noch nicht hochgeladen: d8bea03 (Bug-Jäger-Bestenliste, Beta-Abzeichen). Luca: „machen wir separat“.
- 14.12.: **Simple Voice Chat 2.6.28** auf Apfelsaft (nutzt den Minecraft-Port). exaroton hat nur einen UDP-Port,
  Voice Chat und Geyser schließen sich aus → Luca: „Voice Chat statt Bedrock“. Geyser und Floodgate liegen in
  `/plugins-deaktiviert/` (nicht gelöscht). **Bedrock-Spieler können derzeit nicht joinen**, kein Live-Server für
  Bedrock-Tests. Plugins: 10, alle 6 Kuby-Plugins aktiv.
- 14.12. (später): Luca: **Geyser und Floodgate sind entfernt, der Server ist jetzt Java-only**, damit Simple Voice
  Chat ohne Komplikationen läuft. Beim Deploy das Bedrock-Pack weglassen (der Skill lädt es nur, wenn
  `plugins/Geyser-Spigot/` existiert; sonst `--no-bedrock`). Bedrock-Rückkehr später mit Voice Chat: [[Bedrock]].
- **Live-Stand Apfelsaft (26.12.2026):** Commit `1011005` (main) hochgeladen, 6 Kuby-Jars per Größe geprüft, ohne
  Bedrock-Dateien. Auf Lucas Wunsch **nur hochgeladen, nicht gestartet** – der Server ist aus und lädt den Stand beim
  nächsten Start. Vorher live: `ea8d8f7` (25.12.). Pack-SHA-1 `8156412331ef…` (115 MB).
