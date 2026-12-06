# Juwelenshop-Icons: Pixel-Analyse (gemessen)

Erzeugt von `tools/icon_db/analyze_icons.py` aus den 10 Grafiken in `tools/assets/jewelshop/art_*.png`. Bildtafeln je Icon: `maps_<name>.png` (Original, gemeinte Palette, Materialien, Kontur, Glanz, Helligkeit). Die Deutung (warum die Pixel so sitzen) steht in `STIL_JUWELEN.md`.

## Mittelwerte über alle 10

| Messwert | Mittel | Bedeutung |
|---|---|---|
| Farben exakt / gemeint | 851.9 / 33.6 | fast jeder Pixel hat seine eigene Farbe, gemeint sind wenige |
| Farbrauschen (RGB-Abstand zur gemeinten Farbe) | 7.71 | leichtes Rauschen, unsichtbar als Muster, macht die Flächen „gemalt“ |
| Rand: dunkel / Lichtkante / offen | 0.817 / 0.015 / 0.169 | Kontur ist selektiv |
| Innenlinien-Anteil | 0.248 | dunkle Linien trennen Teile |
| Glanz-Anteil | 0.054 | so viel der Fläche ist Glanz |
| Detaildichte (harte Wechsel je Nachbarpaar) | 0.491 | |
| Füllgrad der Bounding-Box | 0.682 | |
| mittlere Fleckgröße (gleiche gemeinte Farbe) | 1.8 px | |
| Einzelpixel-Anteil | 0.447 | |
| Symmetrie Form / Farbe | 0.897 / 0.319 | |
| Dithering | 0.005 | |

## Je Icon

| Icon | Größe | Pixel | Farben exakt/gemeint | Rauschen | Kontur d/l/o | Dicke 1px | Innenl. | Glanz | Detail | Fleck | Einzelpx | Sym. Form/Farbe | Licht oben-unten / links-rechts | Funkeln |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| rank_vip | 26x32 | 534 | 505/36 | 8.0 | 0.90/0.00/0.10 | 0.77 | 0.105 | 0.081 | 0.589 | 1.4 | 0.590 | 0.99/0.56 | +37 / +19 | 0 |
| rank_platin | 31x32 | 702 | 639/34 | 8.0 | 0.96/0.00/0.04 | 0.73 | 0.148 | 0.144 | 0.494 | 1.7 | 0.440 | 0.99/0.42 | +3 / +32 | 0 |
| rank_devil | 23x32 | 387 | 328/21 | 7.6 | 0.79/0.00/0.21 | 0.31 | 0.434 | 0.003 | 0.420 | 1.5 | 0.499 | 0.97/0.62 | +8 / +9 | 0 |
| rank_legend | 31x29 | 502 | 474/27 | 8.5 | 0.59/0.01/0.40 | 0.72 | 0.227 | 0.026 | 0.575 | 1.4 | 0.522 | 0.79/0.12 | +2 / +37 | 0 |
| pack_starter | 35x40 | 1123 | 1007/28 | 7.4 | 0.91/0.01/0.09 | 0.81 | 0.297 | 0.023 | 0.430 | 1.8 | 0.401 | 0.86/0.24 | -7 / +18 | 0 |
| pack_profi | 35x40 | 1128 | 1036/48 | 7.9 | 0.85/0.01/0.14 | 0.64 | 0.406 | 0.051 | 0.503 | 1.6 | 0.474 | 0.84/0.20 | +2 / +13 | 0 |
| pack_ultimate | 37x40 | 1123 | 1102/49 | 9.2 | 0.39/0.12/0.49 | 0.8 | 0.243 | 0.062 | 0.657 | 1.2 | 0.687 | 0.90/0.15 | +6 / +22 | 6 |
| crown | 43x46 | 1341 | 1169/41 | 7.0 | 0.90/0.00/0.10 | 0.76 | 0.211 | 0.041 | 0.467 | 2.0 | 0.347 | 0.96/0.46 | +6 / +11 | 4 |
| ticket | 47x44 | 1286 | 1055/24 | 6.8 | 0.99/0.00/0.01 | 0.49 | 0.098 | 0.037 | 0.389 | 2.6 | 0.270 | 0.75/0.30 | +12 / +4 | 4 |
| crate | 48x45 | 1413 | 1204/28 | 6.7 | 0.89/0.01/0.11 | 0.77 | 0.315 | 0.072 | 0.381 | 2.8 | 0.238 | 0.92/0.12 | +6 / +24 | 2 |

## Rampen je Icon und Material (dunkel -> hell)

**rank_vip** · Kontur #0E0702 (warm), je Material: rot #190601, gold #090601, braun #080401, grau #080703

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 20 | `#B73700` `#915203` `#AD5002` `#C84701` `#D16201` `#E66301` `#E77A02` `#F87405` `#F59003` `#F8B203` `#F9C31C` `#F9D209` `#F6C670` `#F9DF1E` `#F9ED32` `#FBEA4F` `#FAEE64` `#FAF17D` `#FBEE94` `#FBF4AF` | 151 | 8 | +36° | 1.00 -> 0.30 |
| rot | 5 | `#810101` `#C10600` `#DD0301` `#F60702` `#F52D05` | 61 | 15 | +10° | 0.99 -> 0.98 |
| braun | 5 | `#491602` `#382F0E` `#582A01` `#7B2300` `#903000` | 36 | 9 | +3° | 0.97 -> 1.00 |
| grau | 2 | `#FAF7E0` `#FBFAF7` | 5 | 5 | -8° | 0.10 -> 0.02 |

Einzelpixel-Rollen: {'uebergang': 107, 'akzent_dunkel': 98, 'glanz': 94, 'kante': 16} · Glanz-Flecken nach Größe: {1: 2, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.2

**rank_platin** · Kontur #070B0F (kuehl), je Material: blau #04050A, grau #090C0D

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 19 | `#102B36` `#0A2A65` `#023481` `#223238` `#283A5A` `#034BA8` `#38434A` `#2C456D` `#405476` `#016BE2` `#586272` `#566A8B` `#0495F3` `#667A9B` `#03B0F5` `#7C8FAF` `#8EA0BE` `#A6B6CF` `#BCD7E7` | 173 | 10 | +5° | 0.70 -> 0.19 |
| cyan | 5 | `#05CBF7` `#0BEDF9` `#33F2FA` `#5AF5FA` `#B0F0F8` | 73 | 18 | -4° | 0.98 -> 0.29 |
| grau | 4 | `#74787F` `#BFCBDF` `#D6DFEC` `#F1F4F6` | 124 | 41 | -14° | 0.09 -> 0.02 |

Einzelpixel-Rollen: {'glanz': 87, 'uebergang': 127, 'akzent_dunkel': 84, 'kante': 11} · Glanz-Flecken nach Größe: {1: 10, 2: 1, 4: 2, 5: 1, 6: 4} · Glanz liegt vor Dunkel unten rechts: 0.28

**rank_devil** · Kontur #1A0302 (warm), je Material: rot #1F0303

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| rot | 9 | `#810101` `#791408` `#A10101` `#BD0603` `#D00102` `#F20703` `#E02402` `#F72209` `#F63E1E` | 74 | 9 | +9° | 0.99 -> 0.88 |
| gold | 8 | `#DE3B02` `#F93E02` `#F95402` `#F57301` `#FB8C00` `#FAC805` `#FAE409` `#FBE61B` | 112 | 16 | +39° | 0.99 -> 0.89 |

Einzelpixel-Rollen: {'glanz': 26, 'uebergang': 107, 'kante': 46, 'akzent_dunkel': 14} · Glanz-Flecken nach Größe: {1: 1} · Glanz liegt vor Dunkel unten rechts: 1.0

**rank_legend** · Kontur #190800 (warm), je Material: rot #1F0800, gold #160800

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 13 | `#AB2901` `#C23C01` `#D84C00` `#F93E02` `#DC6E00` `#F36502` `#F68402` `#F7A303` `#F7C104` `#FBD90A` `#FADD20` `#FAEA2F` `#F8EA62` | 147 | 12 | +40° | 0.99 -> 0.60 |
| rot | 8 | `#870400` `#780F01` `#A70301` `#C70400` `#E20400` `#C01A00` `#F71401` `#E42A02` | 50 | 7 | +9° | 1.00 -> 0.99 |

Einzelpixel-Rollen: {'uebergang': 98, 'glanz': 70, 'akzent_dunkel': 68, 'kante': 25} · Glanz-Flecken nach Größe: {1: 5, 2: 2, 4: 1} · Glanz liegt vor Dunkel unten rechts: 0.38

**pack_starter** · Kontur #0C0601 (warm), je Material: gold #0C0601, braun #0B0501

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 17 | `#9E502A` `#AB5201` `#B56302` `#B35D31` `#C96901` `#E07E01` `#ED8F01` `#F59C02` `#E3AC03` `#F8B004` `#F6CD03` `#F9E408` `#F9E439` `#FAF025` `#FAF456` `#F9F6A9` `#F9F7CE` | 144 | 9 | +38° | 0.73 -> 0.17 |
| braun | 7 | `#481B05` `#5C2813` `#672A00` `#823700` `#76381F` `#894426` `#964500` | 47 | 8 | +8° | 0.93 -> 1.00 |

Einzelpixel-Rollen: {'glanz': 123, 'uebergang': 201, 'akzent_dunkel': 112, 'kante': 14} · Glanz-Flecken nach Größe: {1: 10, 2: 2, 3: 4} · Glanz liegt vor Dunkel unten rechts: 0.38

**pack_profi** · Kontur #070C20 (kuehl), je Material: blau #040A22, gold #06090C, grau #0B1119, cyan #001148

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 16 | `#012A59` `#001EC2` `#25293E` `#0028D9` `#373B52` `#003AEC` `#0049CD` `#464B64` `#0258F7` `#585B74` `#037AF4` `#0394CE` `#6B6F85` `#039DF5` `#80849B` `#04B6F2` | 100 | 7 | -17° | 0.99 -> 0.98 |
| cyan | 10 | `#006A87` `#017C9D` `#0296B0` `#03B0C2` `#02C9D8` `#23D3F5` `#07E4EB` `#48F2F3` `#6AF2F5` `#C0EFF8` | 148 | 16 | -3° | 1.00 -> 0.23 |
| grau | 7 | `#999EB1` `#AEB3C2` `#C2C6D2` `#D5D9E2` `#ECEEF2` `#DEF7F9` `#F5F8F9` | 88 | 15 | -32° | 0.14 -> 0.02 |
| braun | 4 | `#4E200D` `#6C311B` `#7F3C20` `#954A27` | 49 | 16 | +2° | 0.83 -> 0.74 |

Einzelpixel-Rollen: {'uebergang': 227, 'glanz': 129, 'akzent_dunkel': 148, 'kante': 31} · Glanz-Flecken nach Größe: {1: 14, 2: 6, 3: 2, 4: 2, 5: 2, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.33

**pack_ultimate** · Kontur #161204 (warm), je Material: gold #1C0C02, braun #120601, gruen #042203

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 17 | `#9C5800` `#B35601` `#AF6B02` `#C46A01` `#DB7000` `#CA7C02` `#E68502` `#F39802` `#E0B107` `#F7B603` `#F9DC09` `#F9EA20` `#F9F03E` `#F9F062` `#FAF379` `#FAF696` `#F6F5C3` | 141 | 9 | +25° | 1.00 -> 0.21 |
| gruen | 7 | `#053704` `#035708` `#01760C` `#019714` `#02B81B` `#06DF36` `#1AF04B` | 123 | 20 | +15° | 0.93 -> 0.89 |
| braun | 5 | `#4A2100` `#632A01` `#823701` `#794703` `#944400` | 43 | 11 | +1° | 1.00 -> 1.00 |
| rot | 5 | `#90020C` `#AD0211` `#C50512` `#EC1315` `#F5CCC6` | 170 | 42 | +12° | 0.99 -> 0.19 |
| cyan | 5 | `#01B8EA` `#06D0F3` `#17DFF8` `#A2F4F9` `#C9F8FA` | 99 | 25 | -10° | 1.00 -> 0.20 |
| blau | 4 | `#0028CE` `#0257A2` `#006CBF` `#028CD3` | 60 | 20 | -28° | 1.00 -> 0.99 |

Funkeln: 1x1 (1 px, Kern #857047 mittig), 1x1 (1 px, Kern #6A544E mittig), 1x1 (1 px, Kern #8A7030 mittig), 1x1 (1 px, Kern #775512 mittig), 1x1 (1 px, Kern #CCAE28 mittig), 1x1 (1 px, Kern #FAEC74 mittig)

Einzelpixel-Rollen: {'uebergang': 223, 'glanz': 253, 'akzent_dunkel': 265, 'kante': 21} · Glanz-Flecken nach Größe: {1: 29, 2: 5, 3: 1, 4: 1, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.46

**crown** · Kontur #0C0A0D (neutral), je Material: blau #0C0E1C, gold #0A0601, grau #0C0D19

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 14 | `#9C4200` `#B25300` `#CC6801` `#E07B01` `#CE8A03` `#EF9702` `#F8AD02` `#FBA648` `#F7C604` `#F8E308` `#FAEF1D` `#F9F43D` `#F9F461` `#FAF689` | 149 | 12 | +32° | 1.00 -> 0.45 |
| grau | 8 | `#696875` `#7F7D87` `#9B979C` `#AAA6A9` `#C0BBBB` `#D1CBCA` `#F9F7D4` `#FAF9F4` | 143 | 20 | +165° | 0.11 -> 0.02 |
| rot | 5 | `#780206` `#900207` `#A50008` `#DA030B` `#F5140A` | 48 | 12 | +5° | 0.98 -> 0.96 |
| blau | 4 | `#36384B` `#404255` `#014FD3` `#535464` | 28 | 9 | +2° | 0.28 -> 0.17 |
| braun | 3 | `#3F2E0B` `#692700` `#823500` | 23 | 11 | -16° | 0.83 -> 1.00 |

Funkeln: 7x7 (18 px, Kern #FCFCFC mittig), 6x6 (14 px, Kern #FCFCF8 mittig), 5x6 (14 px, Kern #FCFCFC mittig), 5x6 (12 px, Kern #FBFCFC mittig)

Einzelpixel-Rollen: {'glanz': 153, 'uebergang': 166, 'akzent_dunkel': 113, 'kante': 13} · Glanz-Flecken nach Größe: {1: 5, 2: 8, 3: 3, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.32

**ticket** · Kontur #090806 (warm), je Material: grau #030200, braun #060301, gold #060201

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 15 | `#AE4600` `#A75A02` `#C75D00` `#D66A01` `#C27B02` `#E98001` `#D69C02` `#F3A501` `#FABE02` `#FAE002` `#FAF00E` `#F9F32C` `#FAF359` `#FAF8AA` `#F9F7CC` | 150 | 11 | +33° | 1.00 -> 0.18 |
| blau | 3 | `#0F3748` `#0295DE` `#04ABE8` | 83 | 42 | -2° | 0.79 -> 0.98 |
| braun | 2 | `#641F00` `#7A2A00` | 13 | 13 | +2° | 1.00 -> 1.00 |

Funkeln: 7x8 (26 px, Kern #FCFBFB mittig), 7x8 (21 px, Kern #FCFCFC mittig), 5x6 (16 px, Kern #F4FAFB mittig), 5x6 (14 px, Kern #EBF7FB mittig)

Einzelpixel-Rollen: {'akzent_dunkel': 87, 'kante': 20, 'uebergang': 100, 'glanz': 120} · Glanz-Flecken nach Größe: {1: 10, 2: 2, 5: 1, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.19

**crate** · Kontur #0D0402 (warm), je Material: gold #0C0501, braun #040200, grau #130605, rot #150103

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 10 | `#A84A01` `#B85D03` `#F65302` `#FA5D21` `#F18C01` `#F8A502` `#F8BF03` `#F8D905` `#F7E507` `#F7EE1B` | 123 | 14 | +31° | 0.99 -> 0.89 |
| rot | 9 | `#680312` `#830414` `#980517` `#B00617` `#D10B19` `#E31117` `#F62817` `#F93E1E` `#E76C7A` | 112 | 14 | +2° | 0.97 -> 0.53 |
| braun | 4 | `#4D1F09` `#652501` `#7E3201` `#943E01` | 38 | 13 | +6° | 0.88 -> 0.99 |

Funkeln: 6x7 (19 px, Kern #FAF718 mittig), 5x5 (13 px, Kern #F8F77A mittig)

Einzelpixel-Rollen: {'uebergang': 149, 'akzent_dunkel': 87, 'glanz': 76, 'kante': 17} · Glanz-Flecken nach Größe: {1: 4, 2: 1, 3: 2, 5: 1, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.55

