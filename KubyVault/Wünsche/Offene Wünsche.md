# Offene Wünsche (Stand 13.12.2026)
Zurück: [[🏠 Start]]

Reihenfolge nach Absprache; vor jedem Punkt kurz mit Luca abstimmen.

## Beta-Vorbereitung
Was für den Start noch fehlt, klärt Luca. Upload separat und nur mit Okay ([[Server und Deploy]]).

## Wumpus-NPC: Animation fehlt (13.12.2026)
Luca: „Die animation vom Wumpus NPC fehlt“. Prüfen, ob das Modell (`tools/assets/kuby_models/wumpus.bbmodel`) eine
Animation hat und warum sie nicht läuft. Danach beheben oder melden, was fehlt. Kommt nach dem Bug-Fenster.

## Größe und Position präziser einstellen (13.12.2026)
Luca: „Das ich die Größe und Position Präziser im Menü anpassen kann“. Vermutlich das NPC-Menü (z. B. Wumpus):
feinere Schritte, eventuell exakte Werte eingeben. Welches Menü gemeint ist, notfalls kurz nachfragen. Derselbe
Baustein soll ins Kisten-Menü (siehe unten).

## Kisten-Menü
Ein **komplettes Admin-Menü für jede Kiste**, in dem sich *alles* anpassen lässt:
- Inhalte und Chancen (Items aus dem Inventar hineinlegen, Chancen ändern)
- Größe, Drehung, Position (x/y/z in kleinen Schritten), Modell
- Hologramm: Text, Höhe, an/aus
- Schlüssel, Animation
- **Beim Öffnen verschwindet das Hologramm über der Kiste und kommt am Ende des Zuges wieder.**
Siehe [[Kisten]].

## ~~Bug-Fenster polieren~~ (umgesetzt 13.12.2026, Luca prüft im Spiel)
Luca: „ich weiß es soll nur einen technischen Nutzen erfüllen, aber ich hasse unfertige Dinge.“ Umgesetzt: vier
Reiter, Meldungen als Karten mit Status-Symbol, Bestenliste mit Podest, Belohnungen mit Abzeichen. Feedback abwarten.
Siehe [[Beta]].

## Ränge, die nicht verkauft werden
Luca hat Ränge gesehen, die nicht zum Verkauf stehen. Geprüft: alle 8 Spieler-Ränge (VIP–Legend, Platin–Netherit)
haben einen Kauf-Befehl. **Offen:** welche Ränge Luca meint (Screenshot erbeten).

## Alte Menüs mit eigener UI
Alte Features ohne eigene Oberfläche bekommen eine: **Sell-Multiplikator, Wochenmeta** und weitere (erst Liste aller
Standard-Truhen-Menüs erstellen). **Nicht zu wiederholter Stil – variieren.** Manche Menüs als „normale“ UI, siehe
[[Referenzen#Normale Menüs]].

## Neue Referenzen
Luca hat neue Referenzen, die er zeigen möchte – nach der Beta-Vorbereitung. Ablegen unter [[Referenzen]].

## Weiter offen (älter)
Beta-Willkommen + Rundgang im Aufgabenbereich, Einführung, Cosmetics überarbeiten, Scrollbalken mit Funken,
Kisten-Animationen, Dungeons (Survival), Menü-Icon Beta-Kappe.
