# Juwelenshop-Icons: Pixel-Analyse (gemessen)

Erzeugt von `tools/icon_db/analyze_icons.py` aus den 10 Grafiken in `tools/assets/jewelshop/art_*.png`. Bildtafeln je Icon: `maps_<name>.png` (Original, gemeinte Palette, Materialien, Kontur, Glanz, Helligkeit). Die Deutung (warum die Pixel so sitzen) steht in `STIL_JUWELEN.md`.

## Mittelwerte über alle 10

| Messwert | Mittel | Bedeutung |
|---|---|---|
| Farben exakt / gemeint | 804.764 / 38.691 | fast jeder Pixel hat seine eigene Farbe, gemeint sind wenige |
| Farbrauschen (RGB-Abstand zur gemeinten Farbe) | 8.785 | leichtes Rauschen, unsichtbar als Muster, macht die Flächen „gemalt“ |
| Rand: dunkel / Lichtkante / offen | 0.599 / 0.03 / 0.371 | Kontur ist selektiv |
| Innenlinien-Anteil | 0.151 | dunkle Linien trennen Teile |
| Glanz-Anteil | 0.066 | so viel der Fläche ist Glanz |
| Detaildichte (harte Wechsel je Nachbarpaar) | 0.438 | |
| Füllgrad der Bounding-Box | 0.65 | |
| mittlere Fleckgröße (gleiche gemeinte Farbe) | 1.702 px | |
| Einzelpixel-Anteil | 0.47 | |
| Symmetrie Form / Farbe | 0.844 / 0.246 | |
| Dithering | 0.005 | |

## Je Icon

| Icon | Größe | Pixel | Farben exakt/gemeint | Rauschen | Kontur d/l/o | Dicke 1px | Innenl. | Glanz | Detail | Fleck | Einzelpx | Sym. Form/Farbe | Licht oben-unten / links-rechts | Funkeln |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| amethyst | 35x31 | 677 | 674/34 | 9.9 | 0.80/0.00/0.20 | 0.72 | 0.213 | 0.079 | 0.446 | 1.5 | 0.497 | 0.89/0.13 | +27 / +25 | 2 |
| angel | 39x36 | 526 | 516/46 | 8.6 | 0.72/0.02/0.25 | 0.73 | 0.148 | 0.049 | 0.584 | 1.4 | 0.587 | 0.47/0.05 | -25 / -7 | 0 |
| axt | 34x38 | 648 | 640/29 | 8.9 | 0.68/0.03/0.29 | 0.85 | 0.077 | 0.113 | 0.458 | 1.6 | 0.461 | 0.94/0.39 | +25 / +27 | 0 |
| banner_rot | 38x34 | 860 | 831/33 | 8.2 | 0.81/0.04/0.16 | 0.77 | 0.265 | 0.015 | 0.413 | 2.1 | 0.356 | 0.94/0.46 | -5 / +6 | 0 |
| banner_violett | 39x34 | 866 | 859/52 | 8.7 | 0.89/0.00/0.11 | 0.8 | 0.226 | 0.044 | 0.539 | 1.8 | 0.445 | 0.99/0.52 | +9 / +6 | 0 |
| barren_eisen | 37x28 | 700 | 623/15 | 7.1 | 0.34/0.06/0.59 | 0.79 | 0.024 | 0.109 | 0.267 | 2.5 | 0.286 | 0.77/0.18 | +32 / +38 | 0 |
| barren_gold | 39x30 | 740 | 709/28 | 7.5 | 0.59/0.04/0.37 | 0.76 | 0.014 | 0.043 | 0.293 | 2.5 | 0.320 | 0.76/0.17 | +18 / +30 | 0 |
| beutel_blau | 38x37 | 1006 | 1000/48 | 8.9 | 0.59/0.03/0.38 | 0.76 | 0.147 | 0.036 | 0.417 | 1.6 | 0.507 | 0.90/0.20 | -11 / +25 | 0 |
| beutel_geld | 37x38 | 987 | 973/32 | 9.2 | 0.65/0.07/0.29 | 0.77 | 0.071 | 0.033 | 0.388 | 1.8 | 0.399 | 0.96/0.29 | -4 / +26 | 0 |
| beutel_gold | 37x36 | 1020 | 1001/27 | 9.2 | 0.68/0.00/0.32 | 0.78 | 0.101 | 0.017 | 0.369 | 1.8 | 0.425 | 0.95/0.23 | -6 / +25 | 0 |
| beutel_gruen | 37x36 | 989 | 970/30 | 8.9 | 0.57/0.01/0.42 | 0.75 | 0.124 | 0.011 | 0.320 | 2.0 | 0.392 | 0.95/0.22 | -12 / +26 | 0 |
| beutel_rot | 37x36 | 1011 | 993/27 | 9.1 | 0.75/0.01/0.24 | 0.71 | 0.214 | 0.012 | 0.337 | 1.8 | 0.419 | 0.95/0.24 | -17 / +25 | 0 |
| beutel_violett | 37x35 | 977 | 975/66 | 10.0 | 0.59/0.01/0.39 | 0.71 | 0.206 | 0.019 | 0.382 | 1.5 | 0.551 | 0.95/0.17 | -12 / +28 | 0 |
| buch | 42x38 | 1052 | 1035/38 | 9.5 | 0.52/0.04/0.43 | 0.77 | 0.099 | 0.156 | 0.488 | 1.7 | 0.444 | 0.92/0.36 | +48 / +2 | 4 |
| edelstein_blau | 35x28 | 674 | 671/34 | 9.4 | 0.72/0.00/0.28 | 0.69 | 0.205 | 0.093 | 0.473 | 1.5 | 0.521 | 0.90/0.21 | +30 / +20 | 0 |
| edelstein_gruen | 36x27 | 667 | 657/35 | 8.6 | 0.72/0.00/0.28 | 0.66 | 0.147 | 0.087 | 0.405 | 1.8 | 0.403 | 0.91/0.23 | +25 / +14 | 0 |
| edelstein_rot | 36x27 | 680 | 672/29 | 8.5 | 0.76/0.02/0.22 | 0.48 | 0.397 | 0.062 | 0.425 | 1.6 | 0.466 | 0.92/0.27 | +28 / +18 | 0 |
| erz_amethyst | 34x32 | 822 | 816/51 | 9.6 | 0.53/0.01/0.46 | 0.64 | 0.262 | 0.045 | 0.435 | 1.4 | 0.583 | 0.94/0.17 | +35 / +25 | 0 |
| erz_diamant | 37x30 | 687 | 681/54 | 9.3 | 0.44/0.02/0.55 | 0.71 | 0.150 | 0.066 | 0.492 | 1.4 | 0.596 | 0.77/0.16 | +34 / +9 | 1 |
| erz_gold | 34x32 | 707 | 699/51 | 8.6 | 0.46/0.02/0.52 | 0.58 | 0.130 | 0.016 | 0.386 | 1.5 | 0.523 | 0.84/0.19 | +22 / +20 | 0 |
| erz_redstone | 33x30 | 647 | 643/53 | 9.0 | 0.46/0.00/0.54 | 0.5 | 0.168 | 0.002 | 0.401 | 1.4 | 0.594 | 0.81/0.17 | +27 / +16 | 0 |
| erz_smaragd | 35x32 | 691 | 683/37 | 8.3 | 0.49/0.01/0.50 | 0.62 | 0.119 | 0.013 | 0.391 | 1.5 | 0.514 | 0.81/0.21 | +25 / +14 | 2 |
| fernrohr | 38x37 | 634 | 613/33 | 8.6 | 0.76/0.03/0.21 | 0.62 | 0.215 | 0.046 | 0.496 | 1.4 | 0.549 | 0.57/0.09 | +39 / -1 | 0 |
| geschenk_gold | 43x41 | 1241 | 1213/41 | 8.7 | 0.38/0.09/0.53 | 0.7 | 0.068 | 0.179 | 0.362 | 2.0 | 0.360 | 0.90/0.21 | +17 / +32 | 1 |
| geschenk_rot | 36x38 | 1078 | 1045/33 | 8.2 | 0.74/0.01/0.26 | 0.64 | 0.291 | 0.008 | 0.354 | 2.2 | 0.328 | 0.97/0.34 | -14 / +31 | 0 |
| globus | 34x41 | 978 | 973/66 | 8.6 | 0.67/0.01/0.32 | 0.76 | 0.158 | 0.020 | 0.489 | 1.5 | 0.547 | 0.91/0.10 | +43 / +37 | 0 |
| holz | 39x33 | 828 | 823/29 | 9.4 | 0.51/0.02/0.46 | 0.63 | 0.185 | 0.020 | 0.490 | 1.4 | 0.575 | 0.82/0.17 | -11 / +52 | 3 |
| karte | 41x34 | 1118 | 1077/23 | 8.4 | 0.70/0.04/0.27 | 0.8 | 0.029 | 0.122 | 0.374 | 2.0 | 0.371 | 0.90/0.30 | +4 / +6 | 0 |
| kiste_eisen | 37x34 | 910 | 894/39 | 8.1 | 0.31/0.04/0.65 | 0.63 | 0.195 | 0.029 | 0.375 | 1.6 | 0.455 | 0.87/0.15 | +14 / +39 | 0 |
| kiste_holz | 37x34 | 1034 | 1004/18 | 8.3 | 0.62/0.00/0.38 | 0.65 | 0.253 | 0.006 | 0.359 | 1.7 | 0.411 | 0.93/0.22 | +10 / +34 | 0 |
| kompass | 33x40 | 906 | 902/43 | 9.5 | 0.59/0.06/0.35 | 0.72 | 0.149 | 0.205 | 0.476 | 1.5 | 0.522 | 0.94/0.39 | +5 / +17 | 0 |
| lagerfeuer | 35x39 | 752 | 750/52 | 8.5 | 0.42/0.00/0.58 | 0.68 | 0.146 | 0.044 | 0.418 | 1.4 | 0.538 | 0.92/0.43 | +38 / +4 | 5 |
| laterne | 37x40 | 800 | 789/35 | 9.6 | 0.60/0.03/0.37 | 0.58 | 0.217 | 0.035 | 0.416 | 1.7 | 0.412 | 0.91/0.28 | -55 / +24 | 2 |
| lore_diamant | 40x37 | 1020 | 1010/48 | 8.9 | 0.58/0.01/0.41 | 0.5 | 0.257 | 0.037 | 0.481 | 1.4 | 0.531 | 0.87/0.17 | +31 / +19 | 0 |
| lore_gold | 40x37 | 1009 | 992/47 | 9.5 | 0.47/0.06/0.47 | 0.59 | 0.126 | 0.056 | 0.514 | 1.4 | 0.540 | 0.87/0.17 | +41 / +22 | 0 |
| lore_kohle | 39x36 | 968 | 957/34 | 8.3 | 0.52/0.04/0.43 | 0.44 | 0.222 | 0.041 | 0.392 | 1.7 | 0.424 | 0.85/0.22 | +19 / +20 | 0 |
| muenzen | 34x27 | 693 | 689/31 | 9.2 | 0.55/0.07/0.39 | 0.77 | 0.095 | 0.043 | 0.507 | 1.5 | 0.514 | 0.92/0.33 | +17 / +19 | 0 |
| rang_lorbeer | 39x33 | 762 | 752/41 | 8.8 | 0.53/0.06/0.41 | 0.74 | 0.081 | 0.079 | 0.625 | 1.3 | 0.664 | 0.90/0.37 | +14 / +16 | 0 |
| rucksack | 39x39 | 1159 | 1135/34 | 9.2 | 0.63/0.02/0.36 | 0.58 | 0.242 | 0.009 | 0.390 | 1.8 | 0.409 | 0.89/0.27 | +10 / +33 | 0 |
| sanduhr | 26x35 | 748 | 736/48 | 9.1 | 0.62/0.03/0.35 | 0.62 | 0.155 | 0.090 | 0.417 | 1.9 | 0.380 | 0.91/0.32 | -12 / +37 | 0 |
| schild | 32x36 | 836 | 821/29 | 8.6 | 0.56/0.07/0.37 | 0.85 | 0.102 | 0.158 | 0.440 | 1.8 | 0.435 | 0.98/0.25 | +25 / +48 | 0 |
| schloss_gold | 29x36 | 762 | 738/25 | 8.2 | 0.73/0.01/0.26 | 0.82 | 0.072 | 0.073 | 0.360 | 2.5 | 0.274 | 0.92/0.36 | -5 / +14 | 0 |
| schloss_offen | 28x36 | 699 | 637/15 | 8.2 | 0.54/0.01/0.46 | 0.85 | 0.062 | 0.133 | 0.344 | 2.7 | 0.242 | 0.88/0.26 | -3 / +16 | 0 |
| schluessel_gold | 34x37 | 588 | 584/37 | 9.3 | 0.65/0.03/0.31 | 0.74 | 0.108 | 0.055 | 0.613 | 1.3 | 0.650 | 0.36/0.02 | +4 / +14 | 1 |
| schluessel_prunk | 35x37 | 627 | 624/41 | 9.3 | 0.46/0.05/0.49 | 0.74 | 0.089 | 0.044 | 0.680 | 1.2 | 0.753 | 0.44/0.08 | +2 / +9 | 2 |
| schluessel_silber | 34x37 | 568 | 564/27 | 7.8 | 0.48/0.05/0.46 | 0.69 | 0.135 | 0.128 | 0.639 | 1.2 | 0.663 | 0.32/0.03 | +22 / -0 | 1 |
| schriftrolle | 39x37 | 944 | 931/33 | 8.6 | 0.54/0.05/0.41 | 0.81 | 0.078 | 0.167 | 0.403 | 1.6 | 0.453 | 0.73/0.21 | +22 / +3 | 1 |
| schwerter | 37x35 | 797 | 787/37 | 8.8 | 0.62/0.03/0.35 | 0.77 | 0.068 | 0.177 | 0.501 | 1.5 | 0.566 | 0.93/0.37 | +51 / +9 | 0 |
| spitzhacke | 38x37 | 506 | 503/56 | 8.6 | 0.65/0.03/0.33 | 0.75 | 0.134 | 0.126 | 0.583 | 1.3 | 0.628 | 0.23/0.04 | +32 / -6 | 0 |
| trank_blau | 29x38 | 728 | 717/65 | 8.7 | 0.50/0.04/0.47 | 0.85 | 0.150 | 0.092 | 0.442 | 1.8 | 0.428 | 0.96/0.39 | -0 / +31 | 1 |
| trank_gruen | 29x37 | 724 | 708/57 | 8.1 | 0.60/0.05/0.35 | 0.88 | 0.082 | 0.075 | 0.413 | 1.8 | 0.429 | 0.96/0.42 | +4 / +30 | 2 |
| trank_rot | 29x38 | 735 | 712/57 | 8.5 | 0.64/0.07/0.29 | 0.91 | 0.217 | 0.069 | 0.424 | 1.8 | 0.436 | 0.97/0.46 | +24 / +24 | 2 |
| trank_violett | 31x38 | 740 | 732/58 | 8.9 | 0.57/0.04/0.39 | 0.81 | 0.206 | 0.095 | 0.455 | 1.8 | 0.438 | 0.92/0.32 | +3 / +30 | 1 |
| wegweiser | 31x39 | 704 | 690/18 | 9.2 | 0.67/0.05/0.28 | 0.7 | 0.078 | 0.003 | 0.369 | 2.2 | 0.281 | 0.86/0.45 | +12 / +9 | 0 |
| zelt | 45x40 | 875 | 839/29 | 8.5 | 0.75/0.01/0.24 | 0.65 | 0.107 | 0.025 | 0.366 | 2.0 | 0.379 | 0.85/0.12 | -6 / +24 | 0 |

## Rampen je Icon und Material (dunkel -> hell)

**amethyst** · Kontur #1C0725 (kuehl), je Material: violett #1C0726

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| violett | 26 | `#380A6F` `#4E0D71` `#520593` `#481B5B` `#680E84` `#6C07AA` `#641C98` `#7D09BF` `#910DCF` `#6D3178` `#8120B1` `#901FC0` `#A615DC` `#AC2BCE` `#C423EF` `#C039E0` `#D43CE7` `#DD3DF8` `#DB4DF2` `#EC62F9` `#CC97D7` `#F27EFA` `#E38AEF` `#F69AFA` `#E3B0F1` `#F8B6FA` | 174 | 7 | +31° | 0.91 -> 0.27 |
| grau | 2 | `#F6D6F9` `#FBF4FB` | 19 | 19 | +5° | 0.14 -> 0.03 |

Funkeln: 7x8 (30 px, Kern #FDF8FE mittig), 4x6 (13 px, Kern #D439D9 mittig)

Einzelpixel-Rollen: {'uebergang': 139, 'glanz': 67, 'akzent_dunkel': 80, 'kante': 29} · Glanz-Flecken nach Größe: {2: 2, 3: 1, 6: 4} · Glanz liegt vor Dunkel unten rechts: 0.43

**angel** · Kontur #150B06 (warm), je Material: gold #160B04, braun #170B05, grau #160D08, rot #240E0C

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 17 | `#A03A04` `#A44E02` `#DF3A0B` `#BE5504` `#B35A20` `#C16918` `#CD732D` `#D37909` `#E18029` `#DD9306` `#E7983F` `#EFAD07` `#F2AC54` `#F8CA12` `#F7DD84` `#FCF12C` `#FDF0B8` | 155 | 10 | +28° | 0.98 -> 0.27 |
| grau | 14 | `#332E2E` `#37383F` `#514C4A` `#5A5E60` `#6F6E6B` `#837D77` `#908D8C` `#A3A19F` `#ACAEB0` `#BFC0BE` `#CBC8C3` `#DADBD9` `#F2F2E7` `#FCFBF8` | 204 | 16 | +45° | 0.10 -> 0.02 |
| rot | 7 | `#8B0609` `#A00304` `#CA0204` `#882513` `#AE1511` `#C5130B` `#F00E0C` | 35 | 6 | +2° | 0.96 -> 0.95 |
| braun | 6 | `#501B0B` `#6F270F` `#7D2806` `#5A371D` `#923B13` `#715D4F` | 56 | 11 | +11° | 0.86 -> 0.30 |

Einzelpixel-Rollen: {'uebergang': 114, 'akzent_dunkel': 85, 'glanz': 79, 'kante': 30} · Glanz-Flecken nach Größe: {1: 5, 2: 1, 3: 1, 6: 2} · Glanz liegt vor Dunkel unten rechts: 0.22

**axt** · Kontur #100D0E (neutral), je Material: blau #100F12, gold #130B06, rot #130704, braun #0C0503, grau #0E1015

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 11 | `#242E3F` `#2E3A51` `#3E4555` `#3E4C65` `#485975` `#56647E` `#5E6E8A` `#6A778C` `#73849C` `#809AB3` `#96B1C6` | 126 | 13 | -12° | 0.43 -> 0.24 |
| gold | 6 | `#A53813` `#AA4804` `#9E5113` `#D26E08` `#E29002` `#FBE172` | 136 | 27 | +33° | 0.88 -> 0.55 |
| grau | 5 | `#919CAB` `#AEBCCA` `#C6D1DB` `#DBE4E9` `#F3F7F6` | 91 | 23 | -50° | 0.15 -> 0.02 |
| braun | 4 | `#4B1805` `#442518` `#6A240C` `#8A3B06` | 40 | 13 | +8° | 0.93 -> 0.96 |

Einzelpixel-Rollen: {'akzent_dunkel': 94, 'uebergang': 101, 'glanz': 81, 'kante': 23} · Glanz-Flecken nach Größe: {1: 4, 2: 3, 3: 1, 4: 2, 5: 1, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.36

**banner_rot** · Kontur #200703 (warm), je Material: gold #2C0B03, braun #110805, rot #220402

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 15 | `#AC4304` `#CB4A02` `#C35C02` `#DE6801` `#F65C0C` `#DF8402` `#EF9503` `#F0AC05` `#FAC005` `#F8D707` `#F8DE24` `#F4DD48` `#FCF138` `#FAED67` `#FBF796` | 146 | 10 | +35° | 0.98 -> 0.40 |
| rot | 10 | `#6E0706` `#8D0206` `#AC0307` `#971404` `#CB030C` `#E1050D` `#C91B06` `#E02309` `#EE3710` `#F63E1E` | 76 | 8 | +8° | 0.95 -> 0.88 |
| braun | 4 | `#4F1B06` `#662206` `#7E2903` `#8B3404` | 32 | 11 | +4° | 0.92 -> 0.97 |

Einzelpixel-Rollen: {'akzent_dunkel': 73, 'uebergang': 113, 'glanz': 78, 'kante': 42} · Glanz-Flecken nach Größe: {1: 5, 2: 4} · Glanz liegt vor Dunkel unten rechts: 0.22

**banner_violett** · Kontur #1D0625 (kuehl), je Material: gold #30073D, braun #080505, violett #16061E, pink #120317

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| violett | 18 | `#44036F` `#431550` `#490886` `#58066C` `#60087B` `#5A0A96` `#6B099A` `#7B09AB` `#8B09BD` `#9214B0` `#9811C6` `#A611D4` `#5E4F6E` `#9E22CE` `#B716E0` `#DB46EE` `#E565EA` `#F17CF5` | 138 | 8 | +22° | 0.97 -> 0.49 |
| gold | 11 | `#CA6D04` `#DE8806` `#DE861E` `#DF8830` `#E1A214` `#ECA006` `#E4A12C` `#EA9566` `#EFB21C` `#F6C92A` `#F7EE3A` | 95 | 10 | +25° | 0.98 -> 0.77 |
| pink | 6 | `#510350` `#9E0C9E` `#E42EDB` `#E849D8` `#DD58C6` `#EF99E8` | 153 | 30 | +4° | 0.96 -> 0.36 |
| grau | 5 | `#AAB1C2` `#BAC3CE` `#D1D6DC` `#EAEFEE` `#F7F8F9` | 71 | 18 | -12° | 0.12 -> 0.01 |
| braun | 4 | `#682F1F` `#743306` `#8D3205` `#865441` | 35 | 12 | +3° | 0.70 -> 0.51 |
| blau | 3 | `#74728E` `#888FA9` `#97A0B6` | 42 | 21 | -22° | 0.20 -> 0.17 |

Einzelpixel-Rollen: {'akzent_dunkel': 125, 'uebergang': 152, 'glanz': 89, 'kante': 19} · Glanz-Flecken nach Größe: {1: 1, 2: 1, 3: 2, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.2

**barren_eisen** · Kontur #17181F (kuehl), je Material: blau #15161D, grau #191922

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| grau | 9 | `#6F7283` `#848795` `#9797A1` `#A3A5AE` `#B5B6BC` `#C3C3C7` `#D1D1D4` `#E3E1E0` `#F5F4F4` | 129 | 16 | +129° | 0.15 -> 0.00 |
| blau | 5 | `#1F2333` `#30354A` `#3F465C` `#4C536A` `#565D72` | 58 | 14 | -3° | 0.39 -> 0.25 |

Einzelpixel-Rollen: {'kante': 31, 'glanz': 43, 'akzent_dunkel': 66, 'uebergang': 60} · Glanz-Flecken nach Größe: {1: 3, 2: 3, 4: 2, 6: 5} · Glanz liegt vor Dunkel unten rechts: 0.54

**barren_gold** · Kontur #140D05 (warm), je Material: gold #150D04, braun #100B06

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 21 | `#9A3004` `#9D4103` `#A75802` `#BD5603` `#996B09` `#CF6902` `#DC7B04` `#CF9C10` `#EB9703` `#F5A702` `#EEA53A` `#E2C12A` `#FAC105` `#FAD523` `#FBE00B` `#F8DF5E` `#F6DE7E` `#F9EC4E` `#F7E29B` `#FBF270` `#FCF2BE` | 164 | 8 | +33° | 0.97 -> 0.25 |
| braun | 4 | `#401F02` `#5C2502` `#792C02` `#5E3F04` | 28 | 9 | +11° | 0.97 -> 0.96 |
| grau | 2 | `#FCF7E1` `#FCFCF8` | 6 | 6 | +11° | 0.11 -> 0.02 |

Einzelpixel-Rollen: {'uebergang': 89, 'akzent_dunkel': 70, 'glanz': 64, 'kante': 14} · Glanz-Flecken nach Größe: {1: 2, 2: 3, 3: 1, 5: 1, 6: 2} · Glanz liegt vor Dunkel unten rechts: 0.56

**beutel_blau** · Kontur #140F17 (kuehl), je Material: braun #180C06, cyan #191C40, gold #180B07, blau #0C1539

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 16 | `#0320A5` `#162A4D` `#0120C5` `#073082` `#033496` `#0335C5` `#0541A8` `#023EDA` `#0661BD` `#045CE8` `#066AD5` `#0580ED` `#079EF5` `#1FA2F8` `#07B8F8` `#25C0F7` | 113 | 8 | -34° | 0.98 -> 0.85 |
| gold | 11 | `#9E4A0D` `#AC570F` `#B9620F` `#C46F16` `#D87D0C` `#D9881F` `#EC950F` `#E69D2B` `#F7B61C` `#F8C334` `#F7D447` | 114 | 11 | +23° | 0.92 -> 0.71 |
| braun | 7 | `#451A0A` `#452920` `#5C2308` `#6C2C08` `#65331E` `#7C350A` `#8D3F0C` | 44 | 7 | +7° | 0.86 -> 0.91 |
| cyan | 6 | `#05C5FC` `#3FE1FA` `#53EDFB` `#88F3F8` `#A5EFF8` `#C2F8FA` | 86 | 17 | -11° | 0.98 -> 0.22 |
| grau | 2 | `#E5F7FA` `#F9F7F8` | 6 | 6 | +141° | 0.08 -> 0.01 |

Einzelpixel-Rollen: {'glanz': 117, 'akzent_dunkel': 138, 'uebergang': 197, 'kante': 58} · Glanz-Flecken nach Größe: {1: 6, 2: 4, 3: 2, 4: 1, 5: 1, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.27

**beutel_geld** · Kontur #150B05 (warm), je Material: gold #160C05, braun #140B04

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 24 | `#9E5418` `#A55E08` `#B26720` `#C37002` `#D47002` `#C17A2B` `#CC8421` `#DE8804` `#D48F37` `#EE9B03` `#DFA045` `#E8A034` `#E8AE53` `#F2B807` `#F4B549` `#F9CC09` `#F3C366` `#FBE219` `#F8D47C` `#FBE430` `#F8E246` `#FBE498` `#FAF064` `#F9F2CB` | 140 | 6 | +24° | 0.85 -> 0.18 |
| braun | 6 | `#4B1D05` `#6B2704` `#60320B` `#7A3D0E` `#924605` `#8B4915` | 47 | 9 | +6° | 0.93 -> 0.85 |

Einzelpixel-Rollen: {'glanz': 103, 'uebergang': 164, 'akzent_dunkel': 107, 'kante': 20} · Glanz-Flecken nach Größe: {1: 5, 2: 3, 4: 1, 5: 1, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.36

**beutel_gold** · Kontur #160B04 (warm), je Material: braun #110803, gold #1A0D03

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 20 | `#A55006` `#B65E07` `#C46F0C` `#D46E03` `#CD7C17` `#DB870A` `#DD8D23` `#EF9004` `#E69C30` `#EEA40E` `#F1AA2D` `#F7BB0A` `#F4B942` `#F8CE22` `#F9D30C` `#FAD83E` `#FBED2E` `#FBED5A` `#FAF07E` `#FAF6B1` | 142 | 8 | +29° | 0.96 -> 0.29 |
| braun | 4 | `#641702` `#562404` `#722F04` `#8A3D05` | 34 | 11 | +12° | 0.98 -> 0.96 |

Einzelpixel-Rollen: {'uebergang': 198, 'glanz': 96, 'kante': 22, 'akzent_dunkel': 117} · Glanz-Flecken nach Größe: {1: 2, 2: 4, 3: 1, 4: 1} · Glanz liegt vor Dunkel unten rechts: 0.25

**beutel_gruen** · Kontur #110D04 (warm), je Material: gruen #091603, braun #120A03, gold #140E05

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gruen | 13 | `#083B02` `#065A02` `#047101` `#1A7A04` `#088902` `#04A602` `#398D10` `#1AAB03` `#0BB902` `#12D403` `#3ACB08` `#29E206` `#4DED12` | 127 | 11 | -10° | 0.97 -> 0.92 |
| braun | 8 | `#3D1C04` `#4B2506` `#6B2F06` `#544208` `#823B07` `#6D5107` `#5E6206` `#7D7202` | 69 | 10 | +29° | 0.93 -> 0.98 |
| gold | 7 | `#A05209` `#BB6B0D` `#C47510` `#D18112` `#E49920` `#EDA930` `#F1B520` | 85 | 14 | +14° | 0.94 -> 0.87 |

Einzelpixel-Rollen: {'glanz': 78, 'uebergang': 171, 'kante': 51, 'akzent_dunkel': 88} · Glanz-Flecken nach Größe: {1: 2, 2: 2, 5: 1} · Glanz liegt vor Dunkel unten rechts: 0.2

**beutel_rot** · Kontur #1C0A04 (warm), je Material: gold #1B0B04, braun #160A04, rot #350704

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 12 | `#9A3A06` `#A24E09` `#B05B0A` `#C16A0D` `#F35321` `#D58113` `#E2921A` `#F0A41C` `#F2B230` `#FBA770` `#F2B646` `#F8D038` | 122 | 11 | +26° | 0.96 -> 0.77 |
| rot | 7 | `#7A0704` `#9F0605` `#B60507` `#9A160B` `#D30A0A` `#ED0E0A` `#F23216` | 63 | 10 | +6° | 0.97 -> 0.91 |
| braun | 3 | `#5A2005` `#752E07` `#893A06` | 29 | 15 | +5° | 0.94 -> 0.96 |

Einzelpixel-Rollen: {'akzent_dunkel': 91, 'uebergang': 234, 'glanz': 72, 'kante': 27} · Glanz-Flecken nach Größe: {1: 4, 2: 2, 4: 1} · Glanz liegt vor Dunkel unten rechts: 0.29

**beutel_violett** · Kontur #160B19 (kuehl), je Material: violett #170B1D, gold #140A15, pink #190B1B, rot #160C1E, braun #110C09

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| violett | 30 | `#361B3C` `#46078E` `#381E5E` `#4C107B` `#6503AF` `#4B2466` `#690D95` `#572683` `#6F16AE` `#5E2F6C` `#8A0BC8` `#9E08DF` `#8C1FB6` `#951BCF` `#763B86` `#7E379E` `#A72ECD` `#9247A7` `#9642BC` `#A243E2` `#9A5DA0` `#9E5AB0` `#C73AF2` `#BF4CCB` `#AC61BA` `#D268E0` `#B384C3` `#DB80ED` `#F2A5F8` `#F4C4F9` | 178 | 6 | +5° | 0.55 -> 0.21 |
| gold | 9 | `#AC7A22` `#C78F67` `#D09832` `#CB997E` `#DDA628` `#DB9F54` `#DCAE75` `#D7AB92` `#EBBC5C` | 64 | 8 | +2° | 0.80 -> 0.61 |
| pink | 9 | `#4D0C4C` `#4C294B` `#5C3459` `#8E4E6C` `#8D4A8C` `#9D5B81` `#AE6CA4` `#AC738B` `#BB83A2` | 112 | 14 | +26° | 0.84 -> 0.30 |
| rot | 6 | `#543034` `#6A3F3A` `#7E4950` `#A86572` `#B88074` `#BD868B` | 92 | 18 | +1° | 0.43 -> 0.29 |
| braun | 4 | `#462820` `#61361A` `#864D31` `#915C48` | 58 | 19 | +4° | 0.54 -> 0.50 |
| grau | 2 | `#F7E3F5` `#FCF7FA` | 14 | 14 | +18° | 0.08 -> 0.02 |

Einzelpixel-Rollen: {'uebergang': 297, 'akzent_dunkel': 107, 'kante': 49, 'glanz': 85} · Glanz-Flecken nach Größe: {1: 1, 2: 3, 3: 1, 4: 1, 5: 1} · Glanz liegt vor Dunkel unten rechts: 0.14

**buch** · Kontur #170C04 (warm), je Material: gold #180C03, braun #180C04

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 27 | `#AC4904` `#9D580E` `#AC6204` `#B2691B` `#C56507` `#B97803` `#CE7806` `#C37D26` `#EF7B04` `#D68806` `#D28F32` `#DA9726` `#F19204` `#DC9D06` `#E3A844` `#F5B008` `#F1BE20` `#EDB95C` `#F6C509` `#F9C950` `#F7D06D` `#F9E20E` `#F9E73B` `#F8DA84` `#FAE59D` `#FAF279` `#FCF0B7` | 142 | 6 | +25° | 0.98 -> 0.27 |
| braun | 6 | `#482006` `#5E2A07` `#7C2206` `#783A08` `#824A0B` `#924408` | 44 | 9 | +2° | 0.92 -> 0.95 |
| grau | 2 | `#FBF7D3` `#FAFAF6` | 6 | 6 | +6° | 0.16 -> 0.02 |

Funkeln: 7x8 (24 px, Kern #F9FEFA mittig), 6x6 (21 px, Kern #FCFAFE mittig), 5x5 (13 px, Kern #F9F9FD mittig), 4x5 (11 px, Kern #FAFBF3 mittig)

Einzelpixel-Rollen: {'uebergang': 152, 'akzent_dunkel': 143, 'glanz': 109, 'kante': 31} · Glanz-Flecken nach Größe: {1: 1, 2: 3, 3: 2, 6: 5} · Glanz liegt vor Dunkel unten rechts: 0.36

**edelstein_blau** · Kontur #08132F (kuehl), je Material: blau #061334, cyan #0B1F47

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 15 | `#001E95` `#022E89` `#012CA9` `#133956` `#0035C2` `#013FB6` `#094591` `#014DCA` `#015FDA` `#046FCB` `#027DE7` `#038CDC` `#03A3F4` `#0AB5EF` `#2BA9E6` | 104 | 7 | -28° | 1.00 -> 0.81 |
| cyan | 12 | `#173439` `#06CDF7` `#0CE6F9` `#25DAF7` `#44E4F9` `#30F1FB` `#69E4F6` `#4EF6FB` `#70F6FB` `#87F1FA` `#ACF0F9` `#C3F8FB` | 189 | 17 | -6° | 0.60 -> 0.22 |
| grau | 2 | `#E0FAFB` `#F6FCFC` | 8 | 8 | -2° | 0.11 -> 0.02 |

Einzelpixel-Rollen: {'glanz': 82, 'uebergang': 149, 'akzent_dunkel': 88, 'kante': 32} · Glanz-Flecken nach Größe: {1: 2, 2: 1, 3: 1, 6: 4} · Glanz liegt vor Dunkel unten rechts: 0.5

**edelstein_gruen** · Kontur #0B1805 (warm), je Material: gruen #091905

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gruen | 29 | `#044903` `#1F3B0C` `#036602` `#14740E` `#038302` `#049F02` `#229C0E` `#0AC203` `#4F9E39` `#14DC01` `#25DF06` `#43D20A` `#3DE20F` `#30F403` `#6CDE09` `#4EF307` `#6FD941` `#64ED0C` `#5FED31` `#8EF509` `#A1F71B` `#A7F04B` `#B8F03D` `#CAF187` `#D3FB4E` `#CEF2A8` `#CFF6B6` `#E9FA88` `#E5F7C2` | 191 | 7 | -39° | 0.96 -> 0.21 |
| grau | 2 | `#F4F8E4` `#F8FCF8` | 6 | 6 | +48° | 0.08 -> 0.02 |
| gold | 2 | `#E8F5A6` `#F5F7CF` | 10 | 10 | -7° | 0.32 -> 0.16 |

Einzelpixel-Rollen: {'uebergang': 114, 'kante': 25, 'glanz': 70, 'akzent_dunkel': 60} · Glanz-Flecken nach Größe: {1: 1, 3: 1, 4: 1, 5: 2, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.62

**edelstein_rot** · Kontur #1C0604 (warm), je Material: rot #230603

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| rot | 15 | `#6A0305` `#890305` `#A20306` `#841B0A` `#B80307` `#D30608` `#AF1A0D` `#E90707` `#F21C0B` `#BE381F` `#F43011` `#F9491F` `#CF6553` `#F95B3A` `#ED6E5C` | 112 | 8 | +9° | 0.97 -> 0.61 |
| gold | 8 | `#FB6C13` `#F98054` `#FB9B5F` `#F99A74` `#F6B090` `#F6BCA5` `#FCC772` `#FAD0BF` | 78 | 11 | -6° | 0.92 -> 0.24 |
| grau | 3 | `#FADFD9` `#F9EDE7` `#FCF8F5` | 18 | 9 | +15° | 0.13 -> 0.03 |

Einzelpixel-Rollen: {'akzent_dunkel': 60, 'uebergang': 148, 'glanz': 62, 'kante': 47} · Glanz-Flecken nach Größe: {1: 1, 2: 2, 3: 1, 5: 1, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.5

**erz_amethyst** · Kontur #1B1725 (kuehl), je Material: grau #1A151A, blau #191724, violett #231933

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| violett | 31 | `#49146C` `#5A0C74` `#3B2357` `#621192` `#502860` `#7A09B3` `#6C1E80` `#5C2A7C` `#880CC3` `#8018A2` `#8B22B4` `#A610DB` `#723B91` `#833791` `#79518B` `#BD26DC` `#B03AC6` `#9A48B8` `#D12CE8` `#925CAE` `#827395` `#D044E7` `#BA5DC5` `#9B73AB` `#D74FF0` `#C667D7` `#DF6DF0` `#BA90BF` `#F16AF8` `#C99CD7` `#EF93F2` | 140 | 5 | +22° | 0.81 -> 0.39 |
| grau | 9 | `#90899B` `#A399AE` `#B3AEB8` `#C7BCCA` `#D6D0D7` `#E3DDDD` `#F9DBF9` `#EDE7EC` `#FAF6F8` | 106 | 13 | +67° | 0.12 -> 0.02 |
| blau | 5 | `#2C293F` `#393550` `#4C4761` `#5A5671` `#6F6A82` | 66 | 16 | +4° | 0.35 -> 0.18 |
| pink | 2 | `#E386E1` `#F6B7F4` | 37 | 37 | +1° | 0.41 -> 0.26 |

Einzelpixel-Rollen: {'akzent_dunkel': 114, 'glanz': 98, 'uebergang': 217, 'kante': 50} · Glanz-Flecken nach Größe: {1: 3, 2: 3, 3: 4, 5: 2, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.46

**erz_diamant** · Kontur #14161B (kuehl), je Material: cyan #142035, blau #131823, braun #1C1815, grau #191616

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 27 | `#16253E` `#0D315A` `#083C77` `#303541` `#03479C` `#1D4A79` `#3A4555` `#0C5B95` `#045CAA` `#285B7C` `#4B586D` `#1468B6` `#0971AB` `#306390` `#21699F` `#456785` `#0A7AC3` `#0283DC` `#616E84` `#417CA5` `#2A8AC0` `#089FE4` `#768491` `#25A2D6` `#7A90A7` `#4EB2D8` `#78BFDD` | 138 | 5 | -20° | 0.65 -> 0.46 |
| grau | 13 | `#534F4E` `#666361` `#696E73` `#78787E` `#8E8883` `#9C9AA0` `#A8A6AA` `#ADB2BA` `#BCBFC4` `#D1DADB` `#E6E4DC` `#D8EBEE` `#EDF8F8` | 165 | 14 | +168° | 0.06 -> 0.04 |
| cyan | 9 | `#08C0F2` `#1EB9EC` `#30D1F0` `#1CDAF7` `#5BE8F7` `#80DFED` `#79F2FA` `#A3EFF6` `#C3F5F8` | 88 | 11 | -9° | 0.97 -> 0.21 |
| braun | 2 | `#3D352F` `#48413A` | 12 | 12 | +4° | 0.23 -> 0.19 |

Funkeln: 1x1 (1 px, Kern #4E3E24 mittig)

Einzelpixel-Rollen: {'uebergang': 158, 'glanz': 85, 'akzent_dunkel': 100, 'kante': 66} · Glanz-Flecken nach Größe: {1: 7, 2: 3, 3: 2, 4: 3, 6: 2} · Glanz liegt vor Dunkel unten rechts: 0.35

**erz_gold** · Kontur #1B171A (neutral), je Material: violett #1F1C1F, blau #19181D, grau #191618, gold #26130C, braun #1A1719

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 24 | `#9B4A08` `#B65704` `#A56018` `#CA6203` `#BF6E0F` `#A6773A` `#DA7305` `#BF842D` `#9D8E7F` `#E78B05` `#DF9418` `#C69B45` `#C7A465` `#F1AA05` `#E5BD3A` `#F7BB1C` `#F6C70B` `#EEC94C` `#F9DA2E` `#FAE11A` `#F9ED47` `#FAEE63` `#F9F3A9` `#F9F8C8` | 152 | 7 | +32° | 0.95 -> 0.20 |
| braun | 13 | `#48240F` `#41291F` `#50362F` `#6C300B` `#673518` `#843A02` `#70482E` `#884718` `#904B29` `#705D54` `#806347` `#955F3B` `#93735C` | 78 | 6 | +3° | 0.79 -> 0.37 |
| grau | 12 | `#33323A` `#403E49` `#504D57` `#5E4F50` `#615E66` `#756E74` `#837F85` `#948F8F` `#A4A2A3` `#B4A79E` `#B5B4B4` `#FAF8EC` | 196 | 18 | +164° | 0.14 -> 0.06 |

Einzelpixel-Rollen: {'uebergang': 150, 'kante': 66, 'akzent_dunkel': 80, 'glanz': 74} · Glanz-Flecken nach Größe: {1: 4, 2: 2, 3: 1} · Glanz liegt vor Dunkel unten rechts: 0.29

**erz_redstone** · Kontur #2D191E (warm), je Material: rot #3F1518, blau #22202A, grau #251E24, gold #570D14

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| rot | 27 | `#66090D` `#4A1A1C` `#382226` `#7B0609` `#6C1926` `#6F1B17` `#9A0A0D` `#81180D` `#5B2F35` `#98171D` `#BC0B07` `#B6131B` `#D40D09` `#5B4140` `#8A2C32` `#C91A01` `#A62B2E` `#B93011` `#EB1A0A` `#C72D1C` `#93454D` `#71595E` `#AD4440` `#916065` `#E14A25` `#B75E52` `#AB7472` | 95 | 4 | +5° | 0.91 -> 0.33 |
| gold | 12 | `#9D3816` `#E3380C` `#DA580E` `#F45A04` `#F26C0E` `#E97F06` `#F6980A` `#EBA335` `#ECA358` `#F6B806` `#F2BD24` `#FCE221` | 129 | 12 | +38° | 0.86 -> 0.87 |
| grau | 9 | `#38343D` `#484048` `#564C55` `#595665` `#69646F` `#786A79` `#7F7881` `#968A8E` `#9F9A9E` | 102 | 13 | +45° | 0.15 -> 0.03 |

Einzelpixel-Rollen: {'kante': 98, 'akzent_dunkel': 57, 'uebergang': 172, 'glanz': 57} · Glanz-Flecken nach Größe: {1: 1} · Glanz liegt vor Dunkel unten rechts: 0.0

**erz_smaragd** · Kontur #171912 (warm), je Material: gruen #11230E, grau #191513, kontur #181816, braun #11170A

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gruen | 23 | `#0F400B` `#095D07` `#1D5016` `#0A7D05` `#217212` `#366525` `#525C32` `#217A2B` `#079A01` `#4C6C42` `#318921` `#1F980B` `#08AD04` `#4D8A40` `#649C08` `#0ECC03` `#29DA08` `#19EA02` `#49D513` `#65F40E` `#9EF733` `#A8F91F` `#B2F144` | 159 | 7 | -34° | 0.83 -> 0.72 |
| grau | 10 | `#383534` `#474342` `#5C5853` `#6D6867` `#7E7876` `#8D8986` `#A29A93` `#AEA5A4` `#BEB7B5` `#DFE8DB` | 174 | 19 | +86° | 0.07 -> 0.06 |

Funkeln: 2x1 (2 px, Kern #110F0B mittig), 2x1 (2 px, Kern #292728 mittig)

Einzelpixel-Rollen: {'glanz': 75, 'uebergang': 126, 'akzent_dunkel': 72, 'kante': 80} · Glanz-Flecken nach Größe: {1: 4, 2: 1, 3: 1} · Glanz liegt vor Dunkel unten rechts: 0.5

**fernrohr** · Kontur #170A05 (warm), je Material: braun #110703, gold #1D0B05, grau #190805, rot #1D0A06

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 18 | `#9A410B` `#AC4614` `#B14F06` `#AB6119` `#BE5915` `#B46305` `#CB6509` `#BB7A09` `#D87A0B` `#E19005` `#E49520` `#EFA307` `#F6BC0E` `#FCDC12` `#EED4A5` `#FEF230` `#F9F49F` `#FEFDCB` | 162 | 10 | +36° | 0.93 -> 0.20 |
| braun | 6 | `#531D09` `#691F0C` `#7F2D08` `#6C402A` `#794607` `#985105` | 51 | 10 | +15° | 0.89 -> 0.97 |
| rot | 2 | `#73241C` `#8F3321` | 18 | 18 | +4° | 0.76 -> 0.77 |
| blau | 2 | `#0E65B3` `#3BB3ED` | 66 | 66 | -9° | 0.92 -> 0.75 |

Einzelpixel-Rollen: {'uebergang': 144, 'glanz': 72, 'akzent_dunkel': 82, 'kante': 50} · Glanz-Flecken nach Größe: {2: 4, 3: 1, 4: 1, 5: 1, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.38

**geschenk_gold** · Kontur #230F06 (warm), je Material: gold #2E1205, grau #180C08, braun #1D0E07

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 19 | `#AA4802` `#BE5702` `#AB6906` `#D06D03` `#BE7803` `#DD8203` `#C59220` `#EB9403` `#D89D0C` `#E2AF0D` `#F5AA03` `#F7BB06` `#FACE0F` `#FCE206` `#FBE722` `#EFDCA0` `#F8E75B` `#F9EB7C` `#F9F08F` | 138 | 8 | +30° | 0.99 -> 0.43 |
| grau | 12 | `#3D3E42` `#575355` `#6A6567` `#7D7575` `#8D8C92` `#9B9BA3` `#A9A8AE` `#B9BABD` `#CECED0` `#E3E4E4` `#FAF5DF` `#F7F7F6` | 185 | 17 | -168° | 0.08 -> 0.00 |
| braun | 7 | `#491906` `#681E04` `#63300A` `#832A04` `#7A4308` `#963C04` `#945008` | 55 | 9 | +14° | 0.92 -> 0.95 |

Funkeln: 5x6 (13 px, Kern #F2F9F2 mittig)

Einzelpixel-Rollen: {'uebergang': 148, 'glanz': 103, 'akzent_dunkel': 142, 'kante': 49} · Glanz-Flecken nach Größe: {1: 1, 2: 6, 3: 2, 6: 6} · Glanz liegt vor Dunkel unten rechts: 0.4

**geschenk_rot** · Kontur #170903 (warm), je Material: gold #160A02, rot #180604, braun #230B06

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 14 | `#A54705` `#B24F04` `#916009` `#AA6E05` `#CE7702` `#D38D16` `#E79703` `#F6AA03` `#F8BA08` `#FCB680` `#FACC1A` `#F8D64A` `#FBE42B` `#FCF54C` | 136 | 10 | +33° | 0.97 -> 0.70 |
| rot | 9 | `#710409` `#86040B` `#AA070B` `#C6050A` `#D30B13` `#C61D15` `#EB0D15` `#F11E19` `#F13820` | 71 | 9 | +10° | 0.96 -> 0.87 |
| braun | 5 | `#591B06` `#702603` `#634207` `#8E3705` `#844703` | 38 | 10 | +16° | 0.93 -> 0.98 |

Einzelpixel-Rollen: {'uebergang': 214, 'glanz': 58, 'kante': 29, 'akzent_dunkel': 53} · Glanz-Flecken nach Größe: {1: 1, 2: 1, 3: 2} · Glanz liegt vor Dunkel unten rechts: 0.75

**globus** · Kontur #130B07 (warm), je Material: blau #0E0D13, gold #130903, braun #160A05, gruen #10180D

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 20 | `#A34A02` `#BA5C02` `#946924` `#9E6A0A` `#997F0A` `#CF7203` `#AB9808` `#DE8804` `#C2A907` `#E69D0B` `#F1B209` `#DFC10B` `#F5C50E` `#CADD0B` `#F7D321` `#F6D243` `#DFEA0C` `#F3E915` `#F2EA30` `#F7F05E` | 133 | 7 | +30° | 0.99 -> 0.62 |
| blau | 16 | `#042B6D` `#022E8A` `#14324D` `#002FA9` `#054095` `#0242BA` `#07558D` `#0755AF` `#0263C8` `#106CA9` `#0C6CC0` `#0278D9` `#038BE7` `#0B91CA` `#2588CF` `#089EE3` | 82 | 6 | -19° | 0.96 -> 0.96 |
| cyan | 10 | `#0F413D` `#2D737C` `#15B5DA` `#08C1F3` `#0CD6FA` `#34E0F8` `#65E6F9` `#76E9FA` `#8BEAF9` `#B4F1FA` | 174 | 19 | +12° | 0.77 -> 0.28 |
| braun | 7 | `#4D1A04` `#631E03` `#622D04` `#792A03` `#8F3C04` `#85600D` `#77761E` | 70 | 12 | +41° | 0.95 -> 0.75 |
| gruen | 6 | `#1E4824` `#046111` `#0E6130` `#287610` `#7EB604` `#77CD04` | 101 | 20 | -43° | 0.58 -> 0.98 |

Einzelpixel-Rollen: {'glanz': 106, 'uebergang': 264, 'akzent_dunkel': 121, 'kante': 44} · Glanz-Flecken nach Größe: {1: 4, 2: 1, 6: 2} · Glanz liegt vor Dunkel unten rechts: 0.29

**holz** · Kontur #1F0C06 (warm), je Material: gold #230E06, braun #230D06, rot #170703

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 19 | `#A2440B` `#A2451D` `#B54405` `#B8560B` `#BE5726` `#CB6908` `#D07818` `#E08610` `#EE9609` `#EFA62E` `#F6B841` `#F5C407` `#F7BE57` `#FACE57` `#F6E616` `#FAD46A` `#FBE27D` `#FBE993` `#FDF3B0` | 149 | 8 | +30° | 0.93 -> 0.30 |
| braun | 6 | `#4E210B` `#5F1C08` `#75260B` `#8A3515` `#963206` `#834105` | 34 | 7 | +9° | 0.86 -> 0.96 |

Funkeln: 3x3 (6 px, Kern #E69201 mittig), 4x2 (6 px, Kern #FCBF4F mittig), 1x1 (1 px, Kern #6C3108 mittig)

Einzelpixel-Rollen: {'glanz': 113, 'uebergang': 164, 'kante': 73, 'akzent_dunkel': 119} · Glanz-Flecken nach Größe: {1: 3, 2: 3, 3: 1, 4: 1} · Glanz liegt vor Dunkel unten rechts: 0.38

**karte** · Kontur #140D06 (warm), je Material: braun #120C07, gold #140C06

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 15 | `#9A4B0F` `#A65A14` `#B16819` `#C3751A` `#C1832D` `#D28523` `#DA9938` `#E8A433` `#E9B04B` `#EDBD5C` `#F7C650` `#F5CB68` `#F8D57B` `#FADE8D` `#FBEAA8` | 140 | 10 | +22° | 0.90 -> 0.33 |
| braun | 5 | `#402008` `#5D1E04` `#6F3009` `#88430F` `#8E5719` | 58 | 14 | +6° | 0.88 -> 0.82 |
| rot | 2 | `#AA1304` `#C92F0D` | 27 | 27 | +5° | 0.98 -> 0.94 |

Einzelpixel-Rollen: {'uebergang': 184, 'akzent_dunkel': 131, 'glanz': 82, 'kante': 18} · Glanz-Flecken nach Größe: {1: 11, 2: 5, 3: 5, 6: 9} · Glanz liegt vor Dunkel unten rechts: 0.6

**kiste_eisen** · Kontur #23171A (warm), je Material: blau #1D181F, grau #18171E, braun #371204, gold #240E07

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| grau | 11 | `#393039` `#635B63` `#7B7E8E` `#898C9A` `#989BA8` `#AAACB8` `#BEB2AD` `#BBBCC4` `#C8C9CE` `#DCDDE0` `#F0F0F0` | 188 | 19 | +60° | 0.16 -> 0.00 |
| gold | 9 | `#9A552E` `#B3570F` `#AE5E29` `#BE6218` `#CE7126` `#D9791E` `#D78432` `#A99B8C` `#E8A145` | 71 | 9 | +12° | 0.70 -> 0.70 |
| braun | 8 | `#3F271D` `#5B1E07` `#62331A` `#722F0A` `#883607` `#7E431C` `#964511` `#82746C` | 74 | 11 | +4° | 0.54 -> 0.17 |
| blau | 6 | `#272B3D` `#31364D` `#404559` `#484E66` `#5F6477` `#6D7387` | 72 | 14 | -3° | 0.36 -> 0.19 |

Einzelpixel-Rollen: {'kante': 106, 'akzent_dunkel': 98, 'glanz': 77, 'uebergang': 133} · Glanz-Flecken nach Größe: {1: 5, 2: 2, 3: 3, 4: 2} · Glanz liegt vor Dunkel unten rechts: 0.42

**kiste_holz** · Kontur #1B0B04 (warm), je Material: gold #1B0B03, braun #1F0B03

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 10 | `#AA5405` `#B2660D` `#C76D06` `#D77F09` `#E7890B` `#DF9015` `#ED9F10` `#F7AF0F` `#F6B422` `#F9E8A9` | 129 | 14 | +18° | 0.97 -> 0.32 |
| braun | 5 | `#461703` `#5B2104` `#6D2904` `#803705` `#964906` | 54 | 13 | +10° | 0.96 -> 0.96 |

Einzelpixel-Rollen: {'glanz': 94, 'uebergang': 180, 'akzent_dunkel': 101, 'kante': 50} · Glanz-Flecken nach Größe: {1: 4, 2: 1} · Glanz liegt vor Dunkel unten rechts: 0.8

**kompass** · Kontur #1E0D05 (warm), je Material: braun #1A0C05, gold #210F03, rot #250906

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 28 | `#9C3D04` `#AB4C07` `#9A5918` `#BF6405` `#A46A31` `#B2750E` `#D37A05` `#BD823B` `#BB9052` `#E58D08` `#D29C4E` `#EFA806` `#E7B512` `#E0AB5E` `#F7BD07` `#E4BE71` `#F6C71E` `#E6D03E` `#E0C48D` `#FBDC18` `#F3D386` `#FBE42F` `#F8E345` `#FAE55D` `#FAE19A` `#FAF389` `#FAECB3` `#FBF5CF` | 160 | 6 | +29° | 0.97 -> 0.18 |
| braun | 10 | `#461906` `#5F210E` `#4C2A17` `#503204` `#783206` `#862E12` `#98371C` `#814D12` `#914E07` `#835D2D` | 63 | 7 | +16° | 0.91 -> 0.66 |
| grau | 2 | `#D3E7EB` `#FAF9F1` | 23 | 23 | -137° | 0.10 -> 0.04 |

Einzelpixel-Rollen: {'uebergang': 213, 'kante': 29, 'glanz': 98, 'akzent_dunkel': 133} · Glanz-Flecken nach Größe: {1: 4, 2: 2, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.22

**lagerfeuer** · Kontur #261418 (warm), je Material: rot #4F0C07, blau #1B1D29, grau #16141C, gold #3A0C06

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 19 | `#BF2E02` `#A74C04` `#DC3E02` `#C14F02` `#B75F08` `#F34901` `#E06402` `#F55C02` `#CB730C` `#F67601` `#DE800E` `#F89702` `#F0A222` `#FBBD03` `#FADA07` `#FBEA21` `#FBEE40` `#FCF160` `#FBF486` | 149 | 8 | +42° | 0.99 -> 0.47 |
| rot | 10 | `#640D05` `#9A0B04` `#7C1C04` `#AB0A04` `#C10703` `#D40B03` `#E60C04` `#DA2004` `#EF1A03` `#F32E02` | 62 | 7 | +6° | 0.95 -> 0.99 |
| grau | 10 | `#606371` `#6F7282` `#818594` `#9699A1` `#A6A6AC` `#AFB0B8` `#BDB8B6` `#C8C7C7` `#E6E4DD` `#FBFBF4` | 150 | 17 | -169° | 0.15 -> 0.03 |
| blau | 4 | `#292D40` `#373B4C` `#41455A` `#4C5168` | 36 | 12 | -0° | 0.36 -> 0.27 |
| braun | 2 | `#5A1F04` `#923503` | 30 | 30 | +2° | 0.96 -> 0.98 |

Funkeln: 3x4 (10 px, Kern #FAD707 mittig), 3x6 (9 px, Kern #FAA601 mittig), 2x2 (3 px, Kern #E57100 mittig), 1x1 (1 px, Kern #8C5102 mittig), 1x1 (1 px, Kern #A94702 mittig)

Einzelpixel-Rollen: {'uebergang': 198, 'akzent_dunkel': 62, 'kante': 71, 'glanz': 61} · Glanz-Flecken nach Größe: {1: 1, 2: 2, 3: 1, 4: 1, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.17

**laterne** · Kontur #1B0C05 (warm), je Material: gold #1D0D04, braun #1E0D06

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 24 | `#9C2102` `#C13D01` `#A8510A` `#B7561A` `#D94F02` `#B06405` `#CE5F23` `#BD6E1F` `#C87005` `#E87403` `#D78107` `#E69537` `#F29A03` `#EB9A20` `#F7BB08` `#F3B927` `#F9CD11` `#F7D54E` `#FBE00E` `#F9E430` `#F9E767` `#F9E684` `#FAF14A` `#FBF4A4` | 171 | 7 | +43° | 0.99 -> 0.35 |
| braun | 7 | `#441906` `#3A2607` `#5C2007` `#6F2B07` `#8E3606` `#7A4D12` `#974508` | 51 | 8 | +7° | 0.91 -> 0.95 |

Funkeln: 3x3 (6 px, Kern #CC7E04 mittig), 1x2 (2 px, Kern #AA6F06 mittig)

Einzelpixel-Rollen: {'akzent_dunkel': 75, 'uebergang': 114, 'glanz': 102, 'kante': 35} · Glanz-Flecken nach Größe: {1: 2, 5: 1, 6: 2} · Glanz liegt vor Dunkel unten rechts: 0.4

**lore_diamant** · Kontur #1A0E10 (warm), je Material: gold #25100B, cyan #161A2B, blau #0E1120, braun #1D0D09, rot #1E0C0B

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 13 | `#04277D` `#23283B` `#03299D` `#023BBA` `#025BCC` `#4A525C` `#035FE6` `#0276E0` `#0276F3` `#038CE8` `#059AF5` `#05A7E6` `#1AAEEC` | 98 | 8 | -25° | 0.97 -> 0.89 |
| gold | 10 | `#A53E1C` `#BE3F1B` `#9A5426` `#AD5124` `#BF5924` `#CA6C2D` `#D27A2C` `#DA914F` `#DEA752` `#F5D070` | 119 | 13 | +28° | 0.83 -> 0.54 |
| cyan | 8 | `#07BEF6` `#12D6F7` `#23E8FA` `#3DE3F6` `#60D4F3` `#67F2F6` `#ADFAF8` `#C6F4F6` | 89 | 13 | -12° | 0.97 -> 0.20 |
| braun | 4 | `#6D210E` `#72301A` `#833318` `#923D18` | 29 | 10 | +6° | 0.87 -> 0.84 |
| rot | 3 | `#43160E` `#442021` `#591E12` | 12 | 6 | +1° | 0.79 -> 0.80 |
| grau | 3 | `#636470` `#B1B1BA` `#F0FBFB` | 147 | 73 | -55° | 0.12 -> 0.04 |

Einzelpixel-Rollen: {'akzent_dunkel': 141, 'uebergang': 194, 'glanz': 130, 'kante': 77} · Glanz-Flecken nach Größe: {1: 7, 2: 5, 4: 4, 5: 1} · Glanz liegt vor Dunkel unten rechts: 0.29

**lore_gold** · Kontur #1A0E06 (warm), je Material: gold #201207, braun #140A04, grau #160E0A

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 30 | `#9E4602` `#BA5302` `#9E6107` `#B16C02` `#9C781A` `#8E7C34` `#D96F01` `#A48836` `#CD7F02` `#B28C07` `#B0911C` `#E38603` `#C6A10C` `#BDA02B` `#EF9A03` `#CAAE3F` `#DCB007` `#CFB527` `#F2B504` `#F8C80A` `#E6CE1B` `#F7D427` `#FADD0F` `#F4E041` `#E8DF96` `#FBE931` `#FAEE60` `#F8F1A7` `#FBF784` `#F8F6C8` | 153 | 5 | +31° | 0.99 -> 0.19 |
| braun | 11 | `#441903` `#3C2A12` `#5C2603` `#4C3914` `#473E2D` `#792F02` `#584B1F` `#963301` `#6E4808` `#8B4C03` `#776931` | 68 | 7 | +28° | 0.96 -> 0.59 |
| grau | 3 | `#424044` `#ECE8D1` `#FAFAED` | 184 | 92 | +150° | 0.06 -> 0.05 |

Einzelpixel-Rollen: {'uebergang': 187, 'akzent_dunkel': 143, 'kante': 87, 'glanz': 128} · Glanz-Flecken nach Größe: {1: 6, 2: 7, 3: 5, 4: 1, 5: 2, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.14

**lore_kohle** · Kontur #181013 (warm), je Material: braun #210D08, blau #14151F, grau #101017, gold #2E150D, rot #1A0E15

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 8 | `#A1481F` `#B25426` `#9C6A4D` `#C6612A` `#D86B2E` `#BA7A5B` `#C88F67` `#DC9B66` | 74 | 11 | +8° | 0.81 -> 0.54 |
| grau | 7 | `#3A3C40` `#989AA4` `#AAACB5` `#C1C4C9` `#D1D1D3` `#E0E2E4` `#F3F4F5` | 184 | 31 | -10° | 0.09 -> 0.01 |
| blau | 6 | `#262C40` `#353E57` `#49526A` `#62687D` `#707587` `#7C8294` | 86 | 17 | -1° | 0.41 -> 0.16 |
| braun | 6 | `#432517` `#592512` `#783017` `#6C3726` `#8E3C1A` `#804F40` | 48 | 10 | -5° | 0.66 -> 0.50 |
| rot | 3 | `#44160C` `#412D2A` `#5E3E38` | 36 | 18 | -1° | 0.82 -> 0.40 |

Einzelpixel-Rollen: {'uebergang': 119, 'kante': 101, 'akzent_dunkel': 109, 'glanz': 81} · Glanz-Flecken nach Größe: {1: 9, 2: 2, 4: 1, 5: 1, 6: 2} · Glanz liegt vor Dunkel unten rechts: 0.2

**muenzen** · Kontur #130B04 (warm), je Material: gold #130B04, braun #110C06

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 20 | `#9D3D02` `#AC4A01` `#A16606` `#BF5C02` `#D57402` `#F27E08` `#D78D08` `#E88F02` `#F2A803` `#E9B227` `#F9B010` `#F9C506` `#EDCF58` `#FADB0C` `#FCE021` `#FAE340` `#FCEB5F` `#F8E9A4` `#FBEF87` `#FCF8BC` | 159 | 8 | +33° | 0.99 -> 0.25 |
| braun | 6 | `#641C01` `#412F03` `#522B05` `#7A2C02` `#654304` `#8C4704` | 38 | 8 | +13° | 0.99 -> 0.97 |
| grau | 2 | `#FDFADA` `#FDFBEE` | 3 | 3 | -3° | 0.14 -> 0.06 |

Einzelpixel-Rollen: {'uebergang': 141, 'glanz': 105, 'akzent_dunkel': 86, 'kante': 24} · Glanz-Flecken nach Größe: {1: 5, 2: 2, 3: 3, 4: 3} · Glanz liegt vor Dunkel unten rechts: 0.38

**rang_lorbeer** · Kontur #120D07 (warm), je Material: gold #130C06, gruen #070705, grau #0F1210, braun #110C07

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 24 | `#9C4D06` `#945D0B` `#B64E03` `#B0690A` `#D45902` `#927431` `#CB6604` `#E06F04` `#C48604` `#E28004` `#BB951F` `#D99E14` `#F19903` `#EFAD07` `#F5CA09` `#F0C728` `#D7CCA2` `#EAD281` `#F4D95D` `#F7E328` `#F1E446` `#F3E895` `#F6EF7C` `#F9F4BA` | 146 | 6 | +27° | 0.96 -> 0.25 |
| braun | 8 | `#3E2B0D` `#5C2C08` `#6C2E02` `#733F08` `#943205` `#64442E` `#833C06` `#815B17` | 49 | 7 | +2° | 0.79 -> 0.82 |
| grau | 6 | `#343C38` `#A2A79C` `#C5D7CA` `#E1E2D8` `#F3F2D7` `#F8FAF3` | 192 | 38 | -73° | 0.13 -> 0.03 |

Einzelpixel-Rollen: {'kante': 69, 'glanz': 137, 'akzent_dunkel': 148, 'uebergang': 152} · Glanz-Flecken nach Größe: {1: 8, 2: 12, 3: 2, 4: 1, 5: 1, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.04

**rucksack** · Kontur #1B0B06 (warm), je Material: braun #1D0C05, gold #1A0B05, rot #230B0A, blau #0A0B0E

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 20 | `#985A05` `#AC5706` `#C36507` `#C07D06` `#B88014` `#D37707` `#E3880B` `#D8980B` `#EDA11F` `#EDA50B` `#F3B906` `#EDBA21` `#F1BB3F` `#F2C033` `#F0CB0F` `#F9D530` `#F6D15D` `#FADB75` `#F9E645` `#F9E68F` | 127 | 7 | +15° | 0.97 -> 0.43 |
| braun | 8 | `#5E1F07` `#502A08` `#6D240E` `#733004` `#84330C` `#7E4906` `#974206` `#8B442A` | 39 | 6 | -0° | 0.93 -> 0.70 |
| rot | 2 | `#571A1A` `#6E231D` | 12 | 12 | +4° | 0.70 -> 0.74 |

Einzelpixel-Rollen: {'glanz': 125, 'uebergang': 174, 'akzent_dunkel': 125, 'kante': 50} · Glanz-Flecken nach Größe: {1: 7, 4: 1} · Glanz liegt vor Dunkel unten rechts: 0.38

**sanduhr** · Kontur #180C06 (warm), je Material: braun #160A04, grau #13100F, gold #2B1104

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 21 | `#9D410E` `#AC4D15` `#A26210` `#BA5A0C` `#BC5D1C` `#9A7D5A` `#CC7414` `#DE7C0F` `#F0762C` `#D88B25` `#E59B14` `#E9A034` `#DEAC5E` `#F3B816` `#F5BB39` `#F2C24D` `#F5C565` `#F7D27B` `#F7D791` `#FAEAAB` `#F9F2CF` | 153 | 8 | +29° | 0.91 -> 0.17 |
| grau | 10 | `#3D3F45` `#474C53` `#555A5F` `#788289` `#8B9DA4` `#BCB2AE` `#B8C2CA` `#CDDBDE` `#D7E8ED` `#F1F5F4` | 181 | 20 | -60° | 0.12 -> 0.02 |
| blau | 10 | `#2E3138` `#455E74` `#637585` `#78899B` `#7D97B4` `#8FA7C0` `#8CB5D1` `#9FBECF` `#A8C9DC` `#B8D6E1` | 157 | 18 | -26° | 0.18 -> 0.18 |
| braun | 5 | `#431907` `#5B1C0B` `#4F2C0A` `#742710` `#8B360F` | 40 | 10 | +1° | 0.90 -> 0.89 |

Einzelpixel-Rollen: {'uebergang': 144, 'kante': 28, 'akzent_dunkel': 52, 'glanz': 60} · Glanz-Flecken nach Größe: {1: 3, 4: 3, 5: 1, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.12

**schild** · Kontur #111217 (kuehl), je Material: blau #111114, grau #10141D

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 15 | `#1E2337` `#053A90` `#2D3547` `#0446A9` `#3F4A63` `#035ABD` `#0265D5` `#545F77` `#0277E6` `#048FEB` `#697085` `#1C93D8` `#6C7B94` `#02A2EF` `#7C8394` | 95 | 7 | -6° | 0.45 -> 0.16 |
| grau | 7 | `#8D93A3` `#9FA3B0` `#AFB1BB` `#C5C7CC` `#D9DADC` `#ECECEC` `#F5F9F9` | 101 | 17 | -44° | 0.13 -> 0.02 |
| cyan | 3 | `#09BBF6` `#0BDDF9` `#27D3FA` | 24 | 12 | -4° | 0.96 -> 0.84 |

Einzelpixel-Rollen: {'glanz': 67, 'uebergang': 161, 'akzent_dunkel': 111, 'kante': 25} · Glanz-Flecken nach Größe: {1: 5, 2: 1, 3: 2, 5: 1, 6: 4} · Glanz liegt vor Dunkel unten rechts: 0.08

**schloss_gold** · Kontur #160B04 (warm), je Material: gold #160B03, braun #150B04

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 17 | `#9B4002` `#AF5603` `#C66602` `#D27803` `#E08502` `#EF9802` `#F6AD03` `#FABF07` `#ECC41A` `#FADC12` `#F9D064` `#FBE327` `#F9DC7B` `#FAEA5E` `#F9EB91` `#FAF1A5` `#FBF4C9` | 157 | 10 | +27° | 0.99 -> 0.20 |
| braun | 4 | `#551A02` `#6B2605` `#812F07` `#764304` | 34 | 11 | +16° | 0.98 -> 0.97 |

Einzelpixel-Rollen: {'uebergang': 95, 'kante': 16, 'glanz': 52, 'akzent_dunkel': 46} · Glanz-Flecken nach Größe: {2: 1, 4: 1, 5: 1, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.33

**schloss_offen** · Kontur #0D0D11 (kuehl), je Material: blau #0E0D11, grau #0C0E13

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 7 | `#283044` `#323B51` `#3E4760` `#50586E` `#626B7F` `#7A8293` `#858FA4` | 94 | 16 | -2° | 0.41 -> 0.19 |
| grau | 6 | `#9698A5` `#A6A6AF` `#BDBDC4` `#CED0D3` `#E1E1E2` `#F8F8F8` | 95 | 19 | +128° | 0.09 -> 0.00 |

Einzelpixel-Rollen: {'uebergang': 80, 'glanz': 18, 'akzent_dunkel': 45, 'kante': 26} · Glanz-Flecken nach Größe: {1: 1, 3: 2, 4: 2, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.62

**schluessel_gold** · Kontur #190C04 (warm), je Material: gold #190C03, braun #150D05

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 23 | `#A94702` `#BA5902` `#A76D12` `#CD6C03` `#B8790D` `#D18004` `#E78604` `#EE9C05` `#E4B410` `#E7AD35` `#F5B204` `#F7C80D` `#F5C82C` `#F4D144` `#FADC0E` `#FBE828` `#F8E06A` `#F9E650` `#F6E58F` `#F9ED75` `#FAF395` `#FAF6AF` `#FBF6C9` | 150 | 7 | +29° | 0.99 -> 0.20 |
| braun | 6 | `#432004` `#5B2004` `#782A04` `#653605` `#7D3903` `#953E03` | 42 | 8 | -2° | 0.94 -> 0.98 |
| rot | 5 | `#5F0A04` `#820A04` `#990805` `#CE0905` `#ED0D08` | 45 | 11 | -3° | 0.96 -> 0.97 |

Funkeln: 1x2 (2 px, Kern #563908 mittig)

Einzelpixel-Rollen: {'uebergang': 154, 'glanz': 106, 'kante': 30, 'akzent_dunkel': 91} · Glanz-Flecken nach Größe: {1: 4, 2: 4, 3: 1, 5: 1, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.09

**schluessel_prunk** · Kontur #170D07 (warm), je Material: gold #180C04, braun #100904, gruen #0E1A1A

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 24 | `#A04302` `#BD4603` `#C25D02` `#AA700A` `#967A28` `#D86002` `#C07409` `#D87503` `#A9A41F` `#E88A03` `#D59908` `#E7A223` `#EFA606` `#D2B85D` `#EDBB14` `#F6C60B` `#F4D42A` `#F7DB14` `#F5E142` `#FAEB28` `#FBF25E` `#F7F07D` `#FAF7A4` `#F9F6B9` | 152 | 7 | +32° | 0.99 -> 0.26 |
| braun | 7 | `#441B06` `#622503` `#4A3010` `#813504` `#6A5415` `#85540B` `#7E6D16` | 67 | 11 | +30° | 0.91 -> 0.83 |
| grau | 3 | `#AAB9AD` `#FBF8D9` `#FEFEF9` | 74 | 37 | -72° | 0.08 -> 0.02 |

Funkeln: 6x4 (15 px, Kern #FAF76A mittig), 3x2 (4 px, Kern #E4AD02 mittig)

Einzelpixel-Rollen: {'uebergang': 145, 'glanz': 115, 'kante': 65, 'akzent_dunkel': 133} · Glanz-Flecken nach Größe: {1: 8, 2: 2, 4: 1, 6: 1} · Glanz liegt vor Dunkel unten rechts: 0.17

**schluessel_silber** · Kontur #111218 (kuehl), je Material: blau #111219, grau #12131B

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 14 | `#042384` `#0D3052` `#242A3B` `#31384A` `#3C455A` `#015BE4` `#4C5469` `#026BF2` `#0077E2` `#5F697E` `#2280B3` `#61799A` `#717A8C` `#838C9D` | 102 | 8 | -6° | 0.97 -> 0.17 |
| grau | 7 | `#959DAE` `#A7AEBD` `#BAC0CB` `#CFD4DC` `#E1E6EB` `#D7F8F9` `#F4F7F8` | 90 | 15 | -26° | 0.14 -> 0.02 |
| cyan | 2 | `#01BAF4` `#ACF1F8` | 84 | 84 | -9° | 1.00 -> 0.31 |

Funkeln: 5x4 (13 px, Kern #D6F3F7 mittig)

Einzelpixel-Rollen: {'akzent_dunkel': 119, 'uebergang': 124, 'glanz': 90, 'kante': 35} · Glanz-Flecken nach Größe: {1: 4, 2: 4, 3: 1, 5: 2, 6: 5} · Glanz liegt vor Dunkel unten rechts: 0.44

**schriftrolle** · Kontur #190A05 (warm), je Material: gold #190B05, braun #0F0B06, rot #400604

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 15 | `#A55C19` `#A46724` `#BA6A15` `#B87529` `#CB852E` `#D6933C` `#DB991F` `#E1A64C` `#DDB56A` `#EBB558` `#F4C76E` `#F9D783` `#FBE298` `#FBEDAC` `#FDF5C9` | 136 | 10 | +22° | 0.85 -> 0.21 |
| braun | 8 | `#472108` `#642F0B` `#82280E` `#67431B` `#7E3F0D` `#7A5021` `#915112` `#8C581E` | 55 | 8 | +8° | 0.89 -> 0.79 |
| rot | 6 | `#5E0B06` `#760B06` `#B3100A` `#D90D09` `#F11A11` `#F4411E` | 79 | 16 | +6° | 0.94 -> 0.88 |

Funkeln: 4x7 (17 px, Kern #F2B706)

Einzelpixel-Rollen: {'uebergang': 175, 'akzent_dunkel': 134, 'glanz': 68, 'kante': 43} · Glanz-Flecken nach Größe: {1: 2, 6: 4} · Glanz liegt vor Dunkel unten rechts: 0.5

**schwerter** · Kontur #110B08 (warm), je Material: grau #131215, blau #0E0C0B, gold #120903, braun #110803

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 14 | `#9E4A02` `#B24402` `#AE5F03` `#C85F03` `#D26E04` `#E37502` `#D38307` `#E79106` `#ECA405` `#F4B808` `#F7D009` `#FCE528` `#FAF13E` `#FAEF58` | 134 | 10 | +28° | 0.99 -> 0.65 |
| blau | 9 | `#2A303F` `#3D3F4E` `#48566A` `#616E80` `#77869D` `#8496AC` `#90A2B4` `#95B1C3` `#A2C7D5` | 142 | 18 | -26° | 0.33 -> 0.24 |
| grau | 7 | `#3A3C3B` `#A5ABB5` `#A9B4C0` `#BCC6CE` `#C9D5DA` `#DCE4E8` `#F4F7F7` | 187 | 31 | +30° | 0.03 -> 0.01 |
| braun | 4 | `#5B2305` `#792A02` `#973202` `#854704` | 34 | 11 | +10° | 0.95 -> 0.97 |

Einzelpixel-Rollen: {'akzent_dunkel': 130, 'uebergang': 168, 'kante': 32, 'glanz': 121} · Glanz-Flecken nach Größe: {1: 8, 2: 1, 3: 1, 6: 2} · Glanz liegt vor Dunkel unten rechts: 0.5

**spitzhacke** · Kontur #120F14 (kuehl), je Material: blau #0B101C, cyan #0A1F39, rot #240B07, braun #130A06, gold #140904, grau #101221

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 20 | `#212E51` `#0F3763` `#0C3899` `#114679` `#05599D` `#0957B7` `#185E88` `#305885` `#1F629C` `#0371BD` `#3C6596` `#0382D3` `#4B729F` `#4A7EB1` `#0499E4` `#06B3ED` `#18B5EA` `#64A2C7` `#3CBAE4` `#A8C3D0` | 142 | 8 | -24° | 0.59 -> 0.19 |
| cyan | 10 | `#04D2F5` `#11DEF3` `#2EDCF6` `#50D7EB` `#7ACEE4` `#4AEEFA` `#61EFF8` `#88EFFA` `#9BF2FA` `#BEE5EC` | 66 | 7 | +0° | 0.98 -> 0.19 |
| gold | 8 | `#9C3618` `#9F4B0C` `#AE4B1B` `#BE620C` `#C66A1C` `#D97A1E` `#EECB96` `#FCEA9F` | 150 | 21 | +35° | 0.85 -> 0.37 |
| grau | 5 | `#4D4741` `#D0E4EA` `#D3F8F8` `#F8F6D5` `#EFF7F7` | 172 | 43 | +150° | 0.16 -> 0.03 |
| rot | 4 | `#481910` `#58190C` `#4A2C2A` `#722212` | 18 | 6 | +0° | 0.78 -> 0.84 |
| braun | 2 | `#5E2F0B` `#854C1F` | 31 | 31 | +0° | 0.88 -> 0.77 |

Einzelpixel-Rollen: {'glanz': 74, 'kante': 40, 'akzent_dunkel': 79, 'uebergang': 125} · Glanz-Flecken nach Größe: {1: 4, 2: 3, 3: 2, 4: 1, 6: 4} · Glanz liegt vor Dunkel unten rechts: 0.29

**trank_blau** · Kontur #101013 (kuehl), je Material: grau #14161C, blau #101216, gold #0D0904

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| blau | 30 | `#05217B` `#022A97` `#232D3C` `#163754` `#0135B7` `#2F3949` `#0B418C` `#0643A0` `#19486E` `#31435C` `#0748B5` `#0252CE` `#2E5F81` `#4A576E` `#036EE0` `#3F6D96` `#147CCE` `#1B81B8` `#0284EF` `#3779B4` `#567389` `#0398F4` `#76868E` `#03B3F8` `#6894AB` `#3BA5CB` `#63A5BB` `#83A0AE` `#44B9ED` `#9AB8CC` | 142 | 5 | -22° | 0.96 -> 0.25 |
| cyan | 11 | `#14B5E5` `#08C5F6` `#1ED3F8` `#0BDDFB` `#2CE2F7` `#49E8F7` `#64E8F5` `#A6CFDA` `#BDE4EC` `#96F8FA` `#B7F3FA` | 88 | 9 | -8° | 0.91 -> 0.27 |
| grau | 9 | `#5C6461` `#6A7073` `#79877B` `#A5AB95` `#B8CACE` `#C1D6DB` `#D7E2E4` `#D6F5F6` `#F4F9F8` | 150 | 19 | +10° | 0.08 -> 0.02 |
| gold | 7 | `#AB4C0A` `#C05B0C` `#A5662D` `#CF690F` `#E29721` `#ED9705` `#F6ECBB` | 136 | 23 | +25° | 0.94 -> 0.24 |
| braun | 3 | `#5F2108` `#7A3008` `#60462F` | 26 | 13 | +11° | 0.92 -> 0.51 |

Funkeln: 4x3 (8 px, Kern #0AB8E2 mittig)

Einzelpixel-Rollen: {'akzent_dunkel': 94, 'uebergang': 125, 'kante': 18, 'glanz': 71} · Glanz-Flecken nach Größe: {1: 6, 2: 5, 6: 4} · Glanz liegt vor Dunkel unten rechts: 0.53

**trank_gruen** · Kontur #100D09 (warm), je Material: blau #0E0C08, cyan #0C0A09, braun #1F1008, gold #1B1207, grau #0D0C09

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gruen | 23 | `#1C470C` `#025A04` `#2E3F39` `#31531C` `#047505` `#21651A` `#436235` `#039403` `#198811` `#54715E` `#0AB204` `#458B36` `#08CC04` `#56A95E` `#1BD906` `#33D406` `#53D310` `#3FED05` `#52EC04` `#8ABD8A` `#7FE80A` `#96BFB0` `#B6DCC0` | 154 | 7 | +32° | 0.83 -> 0.17 |
| gold | 10 | `#A04C09` `#B65C0D` `#D3760C` `#C58423` `#A0A467` `#D89F2A` `#EC9D08` `#FAF663` `#F3F48E` `#F1F4B5` | 142 | 16 | +36° | 0.94 -> 0.26 |
| grau | 9 | `#809498` `#929BA0` `#9DA9AB` `#B0CEB0` `#B4C8C7` `#CEDCD3` `#E3EEE4` `#EFF9D3` `#F7FAF5` | 106 | 13 | -94° | 0.16 -> 0.02 |
| cyan | 6 | `#495658` `#4A676F` `#65787E` `#67898F` `#7DABA9` `#A2C5C3` | 104 | 21 | -11° | 0.17 -> 0.18 |
| braun | 5 | `#44230C` `#682206` `#7D3008` `#903A0B` `#814A16` | 42 | 11 | +4° | 0.82 -> 0.83 |

Funkeln: 2x2 (3 px, Kern #1E8F1E mittig), 2x2 (3 px, Kern #1A7C04 mittig)

Einzelpixel-Rollen: {'uebergang': 116, 'akzent_dunkel': 88, 'glanz': 82, 'kante': 22} · Glanz-Flecken nach Größe: {1: 3, 2: 4, 3: 1, 6: 2} · Glanz liegt vor Dunkel unten rechts: 0.5

**trank_rot** · Kontur #120C09 (warm), je Material: grau #140D0B, gold #100905, blau #0E0A08

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 20 | `#A04506` `#B6550B` `#F34B07` `#CC710B` `#B4841A` `#FC6D09` `#DE8B08` `#A49772` `#D88A5D` `#E6886D` `#E9A007` `#D19D8F` `#E2A861` `#FDA628` `#C2B4A2` `#F5C830` `#D8C6B3` `#F2CF77` `#F0CFBF` `#F0DE8C` | 129 | 7 | +25° | 0.96 -> 0.42 |
| grau | 12 | `#3D403F` `#534E52` `#5C646C` `#777F88` `#8F8D8C` `#94A2A9` `#ADAFAE` `#BABEC2` `#D5D7D4` `#E7E7E4` `#F4EAD7` `#FAF8F5` | 185 | 17 | -124° | 0.05 -> 0.02 |
| rot | 10 | `#7F0505` `#9F0505` `#BA0404` `#513531` `#DB0304` `#CD120E` `#EE0E0A` `#E02510` `#E03B21` `#E36950` | 97 | 11 | +10° | 0.96 -> 0.65 |
| braun | 10 | `#401D0F` `#59200A` `#732406` `#56360C` `#703B0E` `#673F21` `#8A3507` `#6A5136` `#80541F` `#7C5735` | 56 | 6 | +12° | 0.77 -> 0.57 |

Funkeln: 2x2 (4 px, Kern #AB2B02 mittig), 2x1 (2 px, Kern #551D05 mittig)

Einzelpixel-Rollen: {'glanz': 86, 'uebergang': 122, 'akzent_dunkel': 95, 'kante': 15} · Glanz-Flecken nach Größe: {1: 13, 4: 2, 6: 3} · Glanz liegt vor Dunkel unten rechts: 0.44

**trank_violett** · Kontur #130E10 (warm), je Material: blau #110F0F, rot #0F0B09, grau #0E0C0F, violett #361836

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| violett | 17 | `#341654` `#47078D` `#4B1270` `#5F0A9E` `#740BB0` `#8B0AC8` `#543A82` `#7D259F` `#A610DA` `#B420E2` `#C41EF0` `#AB4ECA` `#CE34F5` `#E53EFA` `#8D7CB2` `#E274F2` `#EE97F6` | 150 | 9 | +26° | 0.74 -> 0.39 |
| grau | 10 | `#3E3F42` `#7E8293` `#9D90AA` `#A4A7B9` `#B4C0CF` `#D8C8E1` `#CAD2DA` `#D9E1E9` `#F2E4F6` `#FAF8FA` | 186 | 21 | +75° | 0.06 -> 0.01 |
| blau | 10 | `#30314A` `#39306A` `#3E3E5E` `#4A516E` `#58607C` `#655C93` `#6356C4` `#6C798E` `#788BA2` `#8D9DAE` | 103 | 11 | -27° | 0.35 -> 0.19 |
| rot | 10 | `#5D271A` `#612537` `#732525` `#803343` `#993C25` `#9C4A48` `#A6505F` `#BA5943` `#D095A8` `#D2B5B0` | 135 | 15 | -3° | 0.72 -> 0.16 |
| gold | 3 | `#A05635` `#DD7B48` `#E28527` | 46 | 23 | +12° | 0.67 -> 0.83 |
| pink | 2 | `#3A1729` `#733E58` | 45 | 45 | +1° | 0.60 -> 0.46 |

Funkeln: 6x4 (11 px, Kern #9025B4 mittig)

Einzelpixel-Rollen: {'akzent_dunkel': 111, 'uebergang': 115, 'glanz': 75, 'kante': 18} · Glanz-Flecken nach Größe: {1: 6, 2: 3, 6: 4} · Glanz liegt vor Dunkel unten rechts: 0.46

**wegweiser** · Kontur #170B04 (warm), je Material: braun #160A04, gold #190C04

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 13 | `#AF5607` `#BC6109` `#CA6E0B` `#D38017` `#DC810D` `#E69218` `#F1A711` `#F0A828` `#E9B03C` `#F7C329` `#F5CF4F` `#F5D56D` `#F4D786` | 111 | 9 | +16° | 0.96 -> 0.45 |
| braun | 4 | `#491905` `#612406` `#792F05` `#934106` | 46 | 15 | +8° | 0.93 -> 0.96 |

Einzelpixel-Rollen: {'akzent_dunkel': 52, 'kante': 26, 'uebergang': 84, 'glanz': 36} · Glanz-Flecken nach Größe: {1: 2} · Glanz liegt vor Dunkel unten rechts: 0.5

**zelt** · Kontur #170A04 (warm), je Material: gold #170B04, rot #120403, braun #0F0704

| Material | Stufen | Farben | Spanne | Schritt | Farbton-Drift | Sättigung dunkel -> hell |
|---|---|---|---|---|---|---|
| gold | 17 | `#994706` `#AC580A` `#C06707` `#D3840C` `#E99105` `#DA9525` `#EBA21E` `#EEA607` `#EFAF37` `#EABA20` `#F5BB40` `#F8C858` `#F9DB4D` `#F9D85D` `#FBE079` `#FCED94` `#FAF1AD` | 148 | 9 | +26° | 0.96 -> 0.31 |
| rot | 5 | `#850507` `#A40306` `#C40408` `#E40C0B` `#F4130F` | 42 | 11 | +2° | 0.96 -> 0.94 |
| braun | 3 | `#5A1C03` `#772D03` `#883C05` | 33 | 16 | +8° | 0.97 -> 0.96 |

Einzelpixel-Rollen: {'akzent_dunkel': 92, 'uebergang': 140, 'glanz': 78, 'kante': 22} · Glanz-Flecken nach Größe: {1: 6, 2: 8} · Glanz liegt vor Dunkel unten rechts: 0.43

