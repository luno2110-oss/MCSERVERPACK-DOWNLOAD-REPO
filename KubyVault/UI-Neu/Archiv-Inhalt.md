# Archiv-Inhalt
Zurück: [[UI-Neu Start]] · Ablauf: [[Archiv-Import-Plan]]

Wird beim Sichten jedes Archivs gefüllt (Schritt 1 und 2 im [[Archiv-Import-Plan]]).

## Kuby-UI-2.0-Belohnungen.zip (21.12.2026) → [[Pilot Belohnungen]]
Grundlage ist ChatGPTs eigener Teststand „Kuby UI 1.5“ (nicht in unserem Repo). Übernommen wurde nur die
Belohnungen-Seite.

| Datei | Größe (px) | Art | Menü | passt | Grund / Abweichung |
|---|---|---|---|---|---|
| `testserver/KubyUI-Pack.zip` → `k/aurora/landscape.png` | 1080 × 864 | Bild-Fläche, 48 Teile à 180 × 108 | Belohnungen | ja | 3 Texturpixel je GUI-Pixel |
| `k/aurora/type0..7.png` | 432–816 breit | 8 Schriftschnitte (U+E600…) | Belohnungen | ja | |
| `k/aurora/symbol0..4.png` | 24 × 30 … 147 × 24 | Juwel, Pokal, X, Zierlinie | Belohnungen | ja | |
| `src/beta/RewardPanel.java`, `src/ui/Aurora.java` | – | Code | Belohnungen | ja | unverändert |
| `src/ui/Canvas.java`, `src/beta/BugScreen.java` | – | Code (1.5) | alle Bug-Reiter | teils | nur Aurora-Methoden übernommen; Rest braucht `FrameSpec` aus 1.5 |
| `KubyType`, `FrameSpec`, `KubyLayout` | – | nur im Test-Jar | – | KubyType ja | KubyType nachgebaut; FrameSpec/KubyLayout (1.5-Rahmen) nicht übernommen |
| `k/window_v2.png`, `marks*.png`, `references.png`, `sign*.png` | – | 1.5-Rahmen | andere Reiter | nein | gehören zum 1.5-Design der anderen Seiten |
| `art/premium.png` | 1402 × 1122 | Quell-Illustration | Belohnungen | – | fertig geschnitten im Pack enthalten |

## Fehlt noch im Archiv
-
