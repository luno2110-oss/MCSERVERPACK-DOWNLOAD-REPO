# Ränge und Kits
Zurück: [[🏠 Start]] · Wunsch: [[Offene Wünsche#Ränge, die nicht verkauft werden]]

## Ränge (LuckPerms, `luckperms.gruppen`, automatisch angelegt)
| Gruppe | Gewicht | erbt | Recht |
|---|---|---|---|
| beta | 5 | – | kuby.beta |
| vip / ultimate / warrior / legend | 10/20/30/40 | Kette | kuby.rank.<name> (legend + kuby.gluecksrad.vip) |
| platin / diamant / smaragd / netherit | 11/21/31/41 | Kette | kuby.rank.<name> |
| media | 50 | – | kuby.media |
| builder | 60 | – | kuby.hub.edit, worldedit.*, kuby.casino.bau |
| supporter | 70 | – | kuby.staff, kuby.report.see |
| moderator | 80 | supporter | kuby.support.team, kuby.alerts.see, kuby.alts.see |
| admin | 90 | moderator | kuby.admin, kuby.hub.edit |
| owner | 100 | admin | * |

- SMP-Ränge VIP–Legend, Survival-Ränge Platin–Netherit (Kauf im Juwelenshop, Aufstieg zahlt nur Unterschied, setzt
  Gruppe + Rang-Pet). Rang-Erkennung: `group.<rang>` oder `kuby.rank.<rang>` (beides geht). Prüfen: `/kp luckperms`.
- Zusätzlich: epic_tester (Bug-Jäger Top 3), DJ/DJ+ (Technobunker – Gruppe ungeprüft).

## Kits (`kits`, `/kits`, ändern `/kits bearbeiten`)
- SMP: Mitglied 30 Min, VIP 60, Ultimate 120, Warrior 180, Legend 240 (höhere Ränge dürfen niedrigere).
- Survival: Starter, Platin, Diamant, Smaragd, Netherit (je 24 h). Skyblock: Inselstart (24 h).
- Inhalte sind ein Vorschlag (v2.07), im Spiel ansehen.

## Stand
- LuckPerms-Anbindung ungetestet mit echtem LuckPerms. Offen: Lucas Frage zu nicht verkauften Rängen.

Verwandt: [[Admin]] · [[Shops und Währungen]]

## Kits abgeschwächt (19.12.2026)
Tester: Starter- und kleine Rang-Kits zu stark. SMP-Kits jetzt einmal am Tag: Mitglied = Lederrüstung + Steinwerkzeug,
VIP = Kettenrüstung + Eisenschwert/-spitzhacke, Ultimate = Eisenrüstung ohne Verzauberung, Schärfe/Effizienz 1, Bogen,
1 Goldapfel. Warrior und Legend unverändert. Bestehende Server: einmal ersetzt (`kits-balance-1912` in kits-config.yml).
