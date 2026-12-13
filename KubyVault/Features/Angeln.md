# Angeln
Zurück: [[🏠 Start]] · Modus: [[Survival]]

## Zweck und Mechanik
- **Nur Survival**, Addon **KubySurvival** (`/angeln`). Neu gebaut, weil der alte Code fehlte.
- **72 Fischarten** (12 je Gewässer) auf 6 Gewässern: Flüsse & Seen, Ozean, Warme, Kalte, Sumpf & Höhlen, Mythen &
  Zone; 6 Seltenheiten + 6-Sterne-Secret. Varianten Silber 1,2 % / Gold 0,3 % / Diamant 0,04 %.
- **Angel-Level 1–100** (Level L ab 35·L·(L−1) Punkten), Ränge Anfänger → Legende; alle 10 Level ein Token.
- **Fang-Minispiel** mit Leiste (Links-/Rechtsklick), „1 zu N“-Animation, Freikaufen.
- **Fischbuch** (`/angeln buch`): x/72, volle Gewässer-Seite 3.000 Coins + 2 Tokens.
- **Rute & Upgrades**: Glückshaken +4 %/Stufe (5), Schnellspule −4 % Wartezeit (5), Schatzsinn +0,5 % (3),
  Großfang-Rolle (3); Auto-Verkauf 150 Tokens.
- **Angel-Shop**: 14 Angeln, Holz 250 $ (+2 % Glück) … bis Juwelen-Angeln Rainbow 1.000 / Void 1.500 Juwelen.
  Gekauft = für immer („Holen“).
- **Köder**: Regenwurm, Glitzer-, Nacht-, Goldköder (kaufen 10er oder basteln).
- **Fischhändler** (`/angeln haendler`, NPC `/kp angel haendler`), Fische des Tages +50 %, Kleinfisch-Budget 150.000.
- **Tagesaufträge** (3/Tag, Bonus 1 Token + 3 Köder), Bestenliste, Turnier (`/kp angel turnier start <Min>`).
- **Angelpass** (eigener Pass, v1.54, `/angeln pass`, nur Survival, Werte `angeln.angelpass`) und **Angelboost**
  (450 Tokens, +400 % Glück für 5 Min., Werte `angeln.boost`): **beide aktiv** (Entscheidung Luca 13.12.2026, im Code
  geprüft, kein Abschalter). Code: `KubySurvival-v1.0.0/…/angeln/` (AngelPass, AngelPassScreen, AngelMenus).
  Hinweis: Die Kauf-Nachricht des Boosts nennt fest „+400 %“. Ändert man `angeln.boost.glueck`, stimmt der Text nicht mehr.
- **Angelwelt** `angelwelt` (Unter-Modus): Dorfteich, Klarer Bergsee (ab Steinangel, Lv 5), Mangroven-Sumpf (Kupfer,
  Lv 8), Korallen-Lagune … Werte `angeln.welt.gewaesser.<id>`; geschützt, kein Fallschaden.
- **Angel-Zonen** in Survival: `/kp angel pos1|pos2`, `/kp angel zone erstellen <id>`, `/kp angel holo`.

## Befehle
`/angeln [buch|rute|koeder|haendler|shop|gewaesser|welt]`; Admin `/kp angel …`.

## Grafik
- `tools/build_fish.py` (Fisch-Icons, Icon-Datenbank-Stil), `build_fishgame.py` (Minispiel-Leiste),
  `build_angel_icons.py`, `build_angel_rods.py`; Pack `resourcepack/KubyUI/assets/kuby/textures/fishgame`.
- Hauptmenü `/angeln` pixelgenau nach Clip (Profil, Heute, sechs Kacheln, „Zur Angel-Zone“).

## Referenzen
- Clips „Angeln.Casino.zip“ (ANGEL REF).

## Stand
- Fertig im Code, **Test im Spiel offen** (Minispiel-Belastungstest in CI grün).

Verwandt: [[Survival]] · [[Shops und Währungen]] · [[Scoreboard und Info-Leiste]]
