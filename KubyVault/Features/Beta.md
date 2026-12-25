# Beta
Zurück: [[🏠 Start]] · Wunsch: [[Offene Wünsche#Bug-Fenster polieren]]

## Mechanik
- Beta-Start **12.12.2026 18:30** (`beta.beta-start`), offizieller Start leer (`beta.offizieller-start`, Beispiel
  „2027-01-10 18:00“). Anleitung `BETA.md`.
- Tester-Rolle `/kp beta add <Spieler>`, Aufgabenbereich `/kp beta rolle <Spieler> survival,skyblock` oder
  `kuby.beta.bereich.<bereich>`; Gruppe `beta` (`kuby.beta`).
- **`/feedback`**: Formular 7 Seiten, 42 Sterne-Fragen + 9 Textfragen; erstes Formular 50 Juwelen.
- **`/bug`**: Fenster mit vier Reitern (seit 13.12.2026, `beta/BugScreen.java`): **Melden** (Art, Bereich,
  Beschreibung, ohne Scrollen), **Meine Bugs** (Karten mit Status-Symbol und Juwelen, 5 je Seite), **Bug-Jäger**
  (Podest Top 3, Plätze 4–10, eigener Platz), **Belohnungen** (Stufen, Boni, Abzeichen). Gleicher Kopf mit Käfer und
  deinen Juwelen. Seit 25.12.2026 neu gezeichnet: [[Pilot Bug-Menü]] (Testzweig). Diagnose automatisch (Ort, Modus, TPS, Ping, Plattform, Item, letzte 5 Befehle). Grenzen 15/Tag,
  30 s, mind. 10 Zeichen.
- **Bug-Belohnung** (Juwelen, Auszahlung zum offiziellen Start): Normal 100, Schädlich 300, Gefährlich 550,
  Deep Exploit 1.000, Besonders 2.000, Doppelt 10, Kein Bug 0; **+300** im eigenen Aufgabenbereich; kein Deckel.
  Datenbank SQLite `plugins/KubyCore/beta-belohnungen.db` (übersteht Welt-Reset).
- Bewerten: `/kadmin bugs`, `/kp beta bewerten <Nr> <Stufe>`, `behoben`, `gutschrift`, `belohnungen`, `export`.
- **Verwalten (14.12.2026):** im Fenster jeder Meldung Kategorie ändern (feste oder eigene) und Stand setzen: Neu,
  In Bearbeitung, Bearbeitet, Abgebrochen / Archiviert. Knopf „Kategorie & Stand“ ohne Bewertung/Juwelen. Reiter Offen,
  Bewertet, In Arbeit, Bearbeitet, Archiv, Alle (Archiv nur im Archiv). Bearbeitet + bestätigt = behoben (Melder
  bekommt Bescheid). Feld `work` in `BountyStore.Bug`, Logik `BugBounty.manage/matches`.
- **Bug-Jäger-Bestenliste**: Top 10 im /bug-Fenster und als Hologramm (`/kp beta bestenliste hier|aus`); Top 3 zum
  Start: Titel „Epic Tester“, Gruppe epic_tester, 150.000 $ (Survival).
- **Beta-Abzeichen** für alle Teilnehmer: Titel „Beta-Tester“, Hut „Beta-Kappe“, Spur „Beta-Funken“ (nicht käuflich).
- **Beta-Modus** (`/kp beta modus an|aus`): Casino-Gebäude zu, Test-Casino offen, keine Voicelines.
  `beta.gesperrt: [cosmetics, moebel, pets]` (Team kommt hinein).

## Stand
- Läuft. Bug-Fenster poliert (13.12.2026), Luca prüft es nach dem Upload im Spiel. Offen: Menü-Icon der Beta-Kappe
  (zeigt Stern, braucht vollen Pack-Build), Probeabend mit 3–5 Spielern.

Verwandt: [[Admin]] · [[Casino]] · [[Cosmetics, Pets und Möbel]]
