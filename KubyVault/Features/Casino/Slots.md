# Slots
Zurück: [[Casino]]

- Automat aus Anzeigen: drei Walzen als Trommeln, Gewinnlinie mit orangen Pfeilen, Hebel, Hocker. Fünf
  **Themen** (`casino/SlotTheme.java`): Frucht „SLOTS“, Gold „GOLDRAUSCH“, Neon „NEON 7“, Ozean „TIEFSEE“, Vulkan
  „VULKAN“ (Grafik `tools/build_slot_themes.py`; Goldrausch/Tiefsee-Symbole v2.07 überarbeitet).
- Werte (`casino.slots`): Jackpot je Automat Start 20.000, 2 % je Dreh; drei Siebener = Automaten-Jackpot.
  Rückfluss ohne Jackpot ca. 92 % (Taskliste). `kino: true` – bei zwei gleichen Kamera auf letzte Walze;
  `tempo-wechsel: true` – Drehzeit wechselt jede Runde (Wunsch Luca: „damit es nicht so langweilig“).
- Aufbau: Pult (1 hoch, 3 breit) vor eine Wand, auf Wand über Pult-Mitte schauen, `/casino slots automat [Breite]`
  (Standard 2,7).
- Bekannter Fehler behoben: Vignette der Slots-Szene blieb stehen (v2.07).
- Stand: Test im Spiel offen.
