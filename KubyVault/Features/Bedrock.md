# Bedrock
Zurück: [[🏠 Start]]

- Bedrock-Spieler über **Geyser + Floodgate** (Anleitung `BEDROCK.md`). Server 1.21.11 braucht zusätzlich ViaVersion.
- Alle Kuby-Menüs werden **native Bedrock-Formulare**; eigene Items mit Bild (764 Modelle); Scoreboard mit Logo;
  Angel-Minispiel mit eigener Leiste; 3D-Modelle über **GeyserDisplayEntity** (Attachables aus Java-Modellen).
- Java-only: Info-Leiste, Kino-Szenen (Bedrock bekommt Gewinn direkt), Grafik-Schriften in Hologrammen.
  **Casino für Bedrock gesperrt.**
- Schalter `bedrock.aktiv`, `bedrock.formulare`, `bedrock.scoreboard`. Admin `/kp bedrock`.
- Nach jedem Update `KubyBedrock.mcpack` und `KubyBedrock-Items.json` in die Geyser-Ordner.
- Code `bedrock/*` (Form, Geyser-/Floodgate-Brücke, Kamera), Pack `tools/build_bedrock_pack.py`, Test
  `tools/bedrocktest`; Releases „bedrock“, „bedrock-test“, „bedrock-deps“.
- Luca: Java zuerst, Bedrock zweitrangig. Stand: **auf echtem Gerät noch zu prüfen**.

Verwandt: [[Pack-Aufbau]] · [[Technik]]
