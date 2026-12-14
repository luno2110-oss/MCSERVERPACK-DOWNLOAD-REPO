# Server und Deploy
Zurück: [[🏠 Start]]

- Hoster exaroton. Upload über den Skill `exaroton-deploy` bzw. die exaroton-Agent-Sitzung; erst `plan`, dann `deploy`.
- **Upload und Neustart nur nach ausdrücklichem Okay von Luca** – jedes Mal neu.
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
