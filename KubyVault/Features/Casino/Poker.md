# Poker
Zurück: [[Casino]]

- Texas Hold'em, bis 6 Spieler, Tische grün/rot/violett (Blinds und Höchst-Buy-in aus `casino.tische`).
- Buy-in ab 40 BB (`min-buyin-bb`), Zugzeit 30 s (violett 40 s). `/poker sitzen <Chips>`, `/poker aufstehen` nimmt
  Stack mit. Aktionen als Klick-Knöpfe im Chat. Ursprünglich VIP-Lounge.
- SELFTEST prüft Handbewertung aller neun Blattklassen bei jedem Start (v2.02).
- Code: `casino/PokerTable.java`, `service/PokerService.java`.
- Stand: Test im Spiel offen.
