# Bedrock
Zurück: [[🏠 Start]]

> **Stand 14.12.2026: Der Server ist Java-only.** Geyser und Floodgate sind vom Server entfernt (Luca). Grund: Wir
> nutzen **Simple Voice Chat** und wollen erst einmal keine Komplikationen (exaroton hat nur einen UDP-Port, Voice
> Chat und Geyser vertragen sich dort nicht). Bedrock-Spieler können nicht joinen. Der Bedrock-Code bleibt im Plugin
> (`bedrock.aktiv`), wird aber nicht gepflegt oder getestet, bis Bedrock zurückkommt. **Ziel für später:** beide
> Seiten wieder verbinden, und zwar zusammen mit Simple Voice Chat (siehe [[Offene Wünsche]]).

- Bedrock-Spieler über **Geyser + Floodgate** (Anleitung `BEDROCK.md`). Server 1.21.11 braucht zusätzlich ViaVersion.
- Alle Kuby-Menüs werden **native Bedrock-Formulare**; eigene Items mit Bild (764 Modelle); Scoreboard mit Logo;
  Angel-Minispiel mit eigener Leiste; 3D-Modelle über **GeyserDisplayEntity** (Attachables aus Java-Modellen).
- Java-only: Info-Leiste, Kino-Szenen (Bedrock bekommt Gewinn direkt), Grafik-Schriften in Hologrammen.
  **Casino für Bedrock gesperrt.**
- Schalter `bedrock.aktiv`, `bedrock.formulare`, `bedrock.scoreboard`. Admin `/kp bedrock`.
- Nach jedem Update `KubyBedrock.mcpack` und `KubyBedrock-Items.json` in die Geyser-Ordner.
- Code `bedrock/*` (Form, Geyser-/Floodgate-Brücke, Kamera), Pack `tools/build_bedrock_pack.py`, Test
  `tools/bedrocktest`; Releases „bedrock“, „bedrock-test“, „bedrock-deps“.
- Absichtlich unsichtbare Item-Bilder (Klickflächen wie `kuby:truhe/leer`) stehen in `INVISIBLE` im Pack-Bau und bekommen ein
  durchsichtiges Icon, sonst sähe man auf Bedrock ein Blatt Papier.
- Luca: Java zuerst, Bedrock zweitrangig. Stand: **auf echtem Gerät noch zu prüfen**.

Verwandt: [[Pack-Aufbau]] · [[Technik]]
