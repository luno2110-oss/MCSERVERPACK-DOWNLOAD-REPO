# Hinweise für Claude (KubyCore-Plugins)

## Icons und Grafiken zeichnen

Wenn ein eigenes Icon oder eine Grafik gezeichnet werden soll, **immer zuerst die Icon-Datenbank der Referenzen nutzen**
(Wunsch des Besitzers):

- `tools/icon_db/STYLE.md`: gemessene Regeln aus ~800 Referenz-Bildern (Kontur, Rampen, Licht, Symmetrie, Hex-Verhalten)
  und die häufigsten Farbrampen je Farbfamilie mit Hex-Werten.
- `tools/icon_db/sheets/<satz>.png`: Kontaktbögen aller Referenz-Icons (4-fach) zum Anschauen vor dem Zeichnen.
- `tools/icon_db/refpal.py`: Rampen und Konturfarben aus den Referenzen holen, z. B. `refpal.ramp("gold", 5)`,
  `refpal.nearest_ramp("#4DA22F")`, `python3 tools/icon_db/refpal.py ramps blau`.
- Neu bauen nach neuen Referenzen: `python3 tools/icon_db/build_icon_db.py` (Referenz-Sätze in `SETS`).
- **So sollen unsere Icons aussehen (Besitzer, 06.12.2026):** der Icon-Bogen in `tools/assets/gpt_icons/` (55 Icons,
  Deutung `tools/icon_db/STIL_GPT.md`, neue Icons im selben Stil mit `tools/icon_db/gpt_neu.py`). Neue Motive als
  3D-Körper in 3/4-Ansicht bauen (`tools/icon_db/kit3d.py`), nicht flach zeichnen. Neues erst nach
  Freigabe durch den Besitzer ins Pack.
- Premium-, Shop- und Rang-Icons: Skill `juwelen-icon` (`.claude/skills/juwelen-icon/SKILL.md`). Grundlage ist die
  Pixel-Analyse der 10 Juwelenshop-Grafiken (`tools/icon_db/STIL_JUWELEN.md`), gezeichnet wird mit
  `tools/icon_db/juwelen_kit.py`, geprüft mit `python3 tools/icon_db/icon_check.py neu.png`.

Stil-Regeln (vom Besitzer, dazu die Messwerte in STYLE.md):

1. Der Stil ist so gefüllt wie in den Referenzen: jeder Pixel hat einen Sinn und einen Grund, da zu sein. Keine
   verwaisten Einzelpixel, kein Rauschen, keine weichen Zwischenfarben ohne Rolle.
2. Linien, Schatten und Farben wie in den Referenzen: 1 px Kontur (fast schwarz, leicht getönt), Farben aus Rampen mit
   3 bis 5 Stufen, Licht oben links, Lichter wärmer, Schatten kühler.
3. Auf Muster und wiederholte Patterns achten (Nieten, Bretter, Streifen gleichmäßig) und sie bewusst einmal brechen.
4. Symmetrie ist wichtig, ebenso das Brechen der Symmetrie (Form symmetrisch, Licht und ein Detail asymmetrisch).
5. Professionell wirken lassen: klare Silhouette, lesbar auch in 16 px, vor dem Abgeben mit den Referenzen auf einem
   Kontaktbogen vergleichen.
6. **Lieblingsstil des Besitzers** („DIESEN ARTSTYLE LIEBE ICH!!!“): die Skyblock-Generator-Grafiken
   (`tools/build_generator_art.py`, Bilder in `tools/assets/generators/`). Neue Icons, wo es passt, daran ausrichten:
   Tiefe durch Ebenen (hinten dunkel, Motiv in der Mitte, vorne Rahmen), Glühen aus dem Inneren, das die Teile nahe der
   Mitte einfärbt, durchscheinende Stäbe oder Teile vor dem Motiv, weicher Bodenschatten, Funken und Funkeln darüber,
   Nieten an den Ecken, gedeckte tiefe Farben statt flacher Sättigung. Details in `tools/icon_db/STYLE.md`.

## Arbeitsablauf

- **Vault pflegen (Besitzer: „mit der Zeit mit ihm lernen“):** vor einer Aufgabe die passenden Vault-Notizen lesen; danach
  die betroffene Feature-Notiz aktualisieren und Neues in `KubyVault/Lernen/Lektionen.md` bzw. `Vorlieben.md` eintragen
  (auch Korrekturen von Luca). Lücken, die beim Arbeiten auffallen, gleich schließen.
- Wissensbasis: Obsidian-Vault `KubyVault/` (Start: `KubyVault/🏠 Start.md`, offene Wünsche: `KubyVault/Wünsche/Offene Wünsche.md`).
- Repo ist öffentlich: vor jedem Commit `python3 tools/check_public.py`; Privates nur in gitignorierten Ordnern
  (`KubyVault/Privat/`, `Sitzungsverlauf/`), nie Zugangsdaten in Dateien.

- Bei jedem Update für die Spieler: oben in `KubyCore-v2.0.14/KubyPlugins/src/main/resources/changelog.yml` eine neue
  Version mit den neuen Features eintragen (id größer als die vorige), sie erscheint dann beim Betreten. Nur
  Relevantes für Spieler; Admin-Themen (Befehle, Einrichtung, Casino-Admin) in einen Abschnitt mit `admin: true`, den
  nur Admins sehen.
- Nach jeder Änderung: `TASKLISTE.md` aktualisieren, auf `main` committen und pushen, CI prüfen (Build plugins,
  Server-Test, SELFTEST mit 0 Fehlern), dann KubyPlugins.zip, KubyUI-Pack.zip, TASKLISTE.md und ein Übersichtsbild
  liefern.
- Auf den exaroton-Server aufspielen: Skill `exaroton-deploy` (`.claude/skills/exaroton-deploy/SKILL.md`), immer erst
  `plan` zeigen, dann nach Okay `deploy`.
- Pack neu bauen: `KUBY_VANILLA=<vanilla-assets> python3 tools/build_ui_pack.py resourcepack/KubyUI` (baut auch
  Item-Bilder und Kategorie-Titel), danach `python3 tools/check_fonts.py`.
