# Statistik und Duo-RTP: Quellen
Aus dem Archiv „Kuby-Stats-Duo-RTP-Claude.zip“ (ChatGPT Astra, 25.12.2026).

- `teile/`: Bilder unverändert. Kästen und Tasten sind dieselben wie in `../jshop/teile` und `../ishop/teile`.
- `bewegung/`: die 19 Bildfolgen des Archivs auf 20 Bilder je Sekunde umgepackt (jedes Bild nur einmal). `bewegung.json` nennt je Folge
  Lage und Größe in Bildpunkten (Fenster 1080 × 864), Spalten im Bogen, das Bild je Tick und die Dauer. `_karten`: je Tick und Seite
  sichtbarer Anteil, Versatz x und y der Namenskarte.

Gebaut wird mit `python3 tools/build_ui2_duo.py resourcepack/KubyUI` (läuft auch im Pack-Build nach dem Itemshop).
