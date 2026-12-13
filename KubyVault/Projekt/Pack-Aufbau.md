# Pack-Aufbau
Zurück: [[🏠 Start]] · [[Technik]]

- Pack **KubyUI** in `resourcepack/KubyUI` (Namespace `kuby`: `textures/{block,cine,entity,fishgame,font,fx,gui,item,
  k,sym}`, Shader `fx_1_21_11`). KubyCore verschickt das Pack selbst; CI schreibt die SHA-1 ins Jar (Pack passt immer
  zum Plugin). Ohne Pack: Truhen-Menüs und Text-Scoreboard.
- **Bauen**: `KUBY_VANILLA=<vanilla-assets> python3 tools/build_ui_pack.py resourcepack/KubyUI` (baut auch
  Item-Bilder und Kategorie-Titel), danach `python3 tools/check_fonts.py`. **Nie den kompletten Build im Container**
  (Absturz) – nur Einzel-Skripte. Vanilla-Assets: Release „vanilla-assets“.
- **Builder je Bereich** (`tools/build_*.py`): ui_pack (Hauptlauf), casino*, roulette_*, slot_themes, plinko, race,
  wheel, billard, losbude_art, techno*, fish, fishgame, angel_*, crate_models, hats, pets, furniture, trail_icons,
  battlepass, skypass, jewelshop, xpshop, settings, guide, help_icons, hub_icons, menu_icons, item_icons, item_names,
  headline, title, logo(s), buttons, scroller, chest_bg, trade_ui, infobar_sky, sb_pack, sb_casino, event_art,
  event_items, cookie_art, generator_art, people, skins, cinema, cine_sounds, wumpus, bedrock_pack, pbr, fx, pause_menu,
  kit, sym.
- **Extraktoren** (`tools/extract_*.py`): schneiden Grafiken pixelgenau aus Referenzbildern (battlepass, friends,
  guide, infobar, jewelshop[_survival], playtime, profile, pwarps, quests, rules, settings, support) → `tools/assets/…`.
- **Modelle**: `tools/bbmodel_to_java.py`, `bbmodel_import.py` (Blockbench → Java), `kuby_models.py`,
  `furniture_models.py`; Grenzen: Würfel −16..32, Drehung eine Achse in 22,5°.
- **Icon-Werkzeuge**: `tools/icon_db/` (STYLE.md, refpal.py, kit3d.py, gpt_neu.py, juwelen_kit.py, icon_check.py).
- **Prüfen**: `tools/check_fonts.py` (Schriftzellen ≤ 256 px, keine doppelten Zeichen), `tools/preview3d`
  (Client-Nachbau), `tools/clientshot`.

Verwandt: [[Menü-System]] · [[Grafik-Stil]] · [[Bedrock]]
