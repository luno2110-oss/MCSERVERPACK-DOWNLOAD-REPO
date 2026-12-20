package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.gui.GuiMenu;
import de.kuby.kubyplugins.util.Items;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.SmallCaps;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Boss-Menü (Luca 20.12.2026, /boss): Boss-Halle mit den eigenen Siegen, Bestenliste, erneut kämpfen mit Wahl der
 * Schwierigkeit (Leicht / Mittel / Schwer, darunter /// Unmöglich ///) und die Versammlung, in der Spieler Anfragen
 * für einen Bosskampf stellen und beitreten.
 */
public final class BossMenu {

    private static final String BOSS = "herobrine";

    private BossMenu() {
    }

    /** Mit Pack das eigene Fenster ({@link BossScreens}), sonst die Truhen. */
    public static void oeffnen(Player p, BossArena arena, BossAltar altar) {
        if (arena.core().uiPack().active(p)) BossScreens.halle(p, arena, altar);
        else new Halle(arena, altar).open(p);
    }

    public static void versammlung(Player p, BossArena arena, BossAltar altar) {
        if (arena.core().uiPack().active(p)) BossScreens.versammlungen(p, arena, altar);
        else new Versammlungen(arena, altar).open(p);
    }

    static ItemStack herobrineKopf(String name, List<String> lore) {
        ItemStack it = Items.make(Material.PLAYER_HEAD, name, lore);
        it.setData(DataComponentTypes.PROFILE, ResolvableProfile.resolvableProfile().name("MHF_Herobrine").build());
        return it;
    }

    static ItemStack glanz(ItemStack it) {
        ItemMeta m = it.getItemMeta();
        m.setEnchantmentGlintOverride(true);
        it.setItemMeta(m);
        return it;
    }

    private static void fehler(Player p, String err) {
        if (err == null) return;
        p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_VILLAGER_NO, 0.8f, 1f);
        Msg.send(p, "<red>" + err);
    }

    private static List<String> statistik(BossArena arena, UUID id) {
        BossStats s = arena.stats();
        List<String> l = new ArrayList<>();
        for (Schwierigkeit d : Schwierigkeit.values())
            l.add("<gray>" + d.bunt() + "<gray>: <white>" + s.siege(id, BOSS, d) + "×  <dark_gray>Bestzeit " + BossStats.zeit(s.bestzeit(id, BOSS, d)));
        l.add("<gray>Rage überstanden: <#FF7A1A>" + s.rage(id, BOSS) + "×");
        l.add("<gray>Versuche: <white>" + s.versuche(id, BOSS));
        int platz = s.platz(id, BOSS);
        l.add("<gray>Platz in der Bestenliste: " + (platz == 0 ? "<dark_gray>–" : "<gold>#" + platz));
        return l;
    }

    // ---------- Boss-Halle ----------

    static final class Halle extends GuiMenu {
        private final BossArena arena;
        private final BossAltar altar;

        Halle(BossArena arena, BossAltar altar) {
            super(arena.core(), Msg.parse("<dark_gray>" + SmallCaps.of("Boss-Halle")), 5);
            this.arena = arena;
            this.altar = altar;
        }

        @Override
        protected void build(Player p) {
            UUID id = p.getUniqueId();
            BossStats s = arena.stats();
            set(4, Items.make(Material.NETHER_STAR, "<#14FFF7>" + SmallCaps.of("Boss-Halle"), List.of(
                    "<gray>Deine Bosssiege: <white>" + s.siegeGesamt(id, BOSS),
                    "<gray>Wähle einen Boss, sieh dir die",
                    "<gray>Bestenliste an oder such Mitstreiter.")), null);

            List<String> lore = new ArrayList<>();
            Herobrine k = arena.kampf();
            lore.add(k == null ? "<green>ruht – bereit zum Kampf" : "<red>kämpft gerade <dark_gray>(" + arena.stufe().name + ", " + arena.teilnehmer().size() + " Spieler)");
            lore.add("");
            lore.addAll(statistik(arena, id));
            lore.add("");
            lore.add(arena.hatBesiegt(id) || p.hasPermission("kuby.admin") ? "<yellow>Klick: Schwierigkeit wählen und kämpfen" : "<gray>Erst über den Altar besiegen <dark_gray>(Bruchstein, Gold,");
            if (!arena.hatBesiegt(id) && !p.hasPermission("kuby.admin")) lore.add("<dark_gray>Netherrack und Feuer). Versammlungen gehen schon!");
            set(20, herobrineKopf("<#14FFF7><b>Herobrine", lore), e -> new HerobrineWahl(arena, altar, Schwierigkeit.MITTEL).open(p));

            int offen = arena.versammlung().offen().size();
            set(22, Items.make(Material.BELL, "<gold>" + SmallCaps.of("Versammlung"), List.of(
                    "<gray>Anfragen für einen Bosskampf.",
                    "<gray>Offen: <white>" + offen,
                    "",
                    "<yellow>Klick: ansehen und beitreten")), e -> new Versammlungen(arena, altar).open(p));

            set(24, Items.make(Material.GOLDEN_HELMET, "<gold>" + SmallCaps.of("Bestenliste"), List.of(
                    "<gray>Wer hat die meisten Siege,",
                    "<gray>wer war am schnellsten?",
                    "",
                    "<yellow>Klick: öffnen")), e -> new Bestenliste(arena, altar, null, false).open(p));

            set(31, Items.make(Material.STRUCTURE_VOID, "<dark_gray>Weitere Bosse folgen …", List.of()), null);
            set(40, Items.make(Material.BARRIER, "<red>" + SmallCaps.of("Schließen"), List.of()), e -> p.closeInventory());
        }
    }

    // ---------- Herobrine: Schwierigkeit wählen ----------

    static final class HerobrineWahl extends GuiMenu {
        private final BossArena arena;
        private final BossAltar altar;
        private Schwierigkeit wahl;

        HerobrineWahl(BossArena arena, BossAltar altar, Schwierigkeit wahl) {
            super(arena.core(), Msg.parse("<dark_gray>" + SmallCaps.of("Herobrine")), 6);
            this.arena = arena;
            this.altar = altar;
            this.wahl = wahl;
        }

        private List<String> beschreibung(Schwierigkeit d) {
            return switch (d) {
                case LEICHT -> List.of("<gray>Wenig Schaden, langsame Angriffe,", "<gray>schwache Wächter.", "<gold>50.000 Coins · 5.600 XP", "<dark_gray>kein Götterhammer");
                case MITTEL -> List.of("<gray>Der normale Kampf.", "<gold>250.000 Coins · 10.000 XP");
                case SCHWER -> List.of("<gray>Mehr Schaden, 4 Skelett-Ritter,", "<gray>6 Wächter (bis 8) und danach",
                        "<#FF7A1A>Herobrine Rage<gray>: Flammenstufe mit", "<gray>Drachen- und Enderschwert.", "<gold>750.000 Coins · 30.000 XP", "<gold>+ 3 zufällige Schlüssel");
                case UNMOEGLICH -> List.of("<gray>Rüstung fast egal, extremer Schaden,", "<gray>Angriffe doppelt so schnell, kaum Zeit",
                        "<gray>zum Ausweichen, bricht Schilde, Drain.", "<gray>Heilt sich, wenn ihn 5 s keiner trifft.",
                        "<gray>Keine natürliche Regeneration.", "<gray>Startet in der Blut-Phase mit 4 Wither", "<gray>und 4 Wächtern als Wache.",
                        "<gray>Pfeile prallen ab, Streitkolben −25 %.", "<gray>Danach <#FF7A1A>Herobrine Rage<gray>.", "<gold>1,2 Mio. Coins · 85.000 XP", "<gold>+ 5 Schlüssel + 1.100 Juwelen");
            };
        }

        private ItemStack knopf(Schwierigkeit d, Material m, UUID id) {
            List<String> lore = new ArrayList<>(beschreibung(d));
            lore.add("");
            lore.add("<gray>Deine Siege: <white>" + arena.stats().siege(id, BOSS, d) + "  <dark_gray>Bestzeit " + BossStats.zeit(arena.stats().bestzeit(id, BOSS, d)));
            lore.add(d == wahl ? "<green>▶ ausgewählt" : "<yellow>Klick: auswählen");
            ItemStack it = Items.make(m, (d == wahl ? "<b>" : "") + d.bunt(), lore);
            return d == wahl ? glanz(it) : it;
        }

        @Override
        protected void build(Player p) {
            UUID id = p.getUniqueId();
            set(4, herobrineKopf("<#14FFF7><b>Herobrine", statistik(arena, id)), null);
            // Leicht / Mittel / Schwer, darunter  ///   Unmöglich   ///  (Lucas Anordnung)
            set(20, knopf(Schwierigkeit.LEICHT, Material.LIME_CONCRETE, id), e -> waehle(p, Schwierigkeit.LEICHT));
            set(22, knopf(Schwierigkeit.MITTEL, Material.YELLOW_CONCRETE, id), e -> waehle(p, Schwierigkeit.MITTEL));
            set(24, knopf(Schwierigkeit.SCHWER, Material.ORANGE_CONCRETE, id), e -> waehle(p, Schwierigkeit.SCHWER));
            ItemStack strich = Items.make(Material.RED_STAINED_GLASS_PANE, "<#B5122B>///", List.of());
            for (int s : new int[]{28, 29, 30, 32, 33, 34}) set(s, strich, null);
            set(31, knopf(Schwierigkeit.UNMOEGLICH, Material.WITHER_SKELETON_SKULL, id), e -> waehle(p, Schwierigkeit.UNMOEGLICH));

            boolean darf = arena.hatBesiegt(id) || p.hasPermission("kuby.admin");
            set(47, Items.make(darf ? Material.NETHERITE_SWORD : Material.GRAY_DYE, darf ? "<green><b>" + SmallCaps.of("Jetzt kämpfen") : "<gray>" + SmallCaps.of("Jetzt kämpfen"),
                    darf ? List.of("<gray>Schwierigkeit: " + wahl.bunt(), "<gray>Das Ritual beginnt, wo du stehst.", "<gray>Alle in 40 Blöcken kommen mit.", "", "<yellow>Klick: Herobrine rufen")
                            : List.of("<gray>Erst wer Herobrine am Altar besiegt", "<gray>hat, kann ihn hier erneut rufen.", "<gray>Tritt bis dahin einer Versammlung bei!")),
                    e -> {
                        if (!darf) {
                            fehler(p, "Erst wer Herobrine besiegt hat, kann ihn erneut rufen.");
                            return;
                        }
                        p.closeInventory();
                        fehler(p, altar.herausfordern(p, wahl));
                    });
            set(49, Items.make(Material.ARROW, "<gray>" + SmallCaps.of("Zurück"), List.of()), e -> new Halle(arena, altar).open(p));
            set(51, Items.make(Material.BELL, "<gold><b>" + SmallCaps.of("Versammlung eröffnen"), List.of(
                    "<gray>Schwierigkeit: " + wahl.bunt(),
                    "<gray>Alle im SMP bekommen eine Anfrage",
                    "<gray>und können beitreten. Du startest.",
                    "",
                    "<yellow>Klick: Anfrage stellen")), e -> {
                String err = arena.versammlung().eroeffnen(p, wahl);
                if (err != null) fehler(p, err);
                else new Runde(arena, altar, id).open(p);
            });
        }

        private void waehle(Player p, Schwierigkeit d) {
            wahl = d;
            refresh(p);
        }
    }

    // ---------- Bestenliste ----------

    static final class Bestenliste extends GuiMenu {
        private final BossArena arena;
        private final BossAltar altar;
        private final Schwierigkeit stufe;      // null = alle
        private final boolean zeit;

        Bestenliste(BossArena arena, BossAltar altar, Schwierigkeit stufe, boolean zeit) {
            super(arena.core(), Msg.parse("<dark_gray>" + SmallCaps.of("Bestenliste")), 6);
            this.arena = arena;
            this.altar = altar;
            this.stufe = zeit && stufe == null ? Schwierigkeit.MITTEL : stufe;
            this.zeit = zeit;
        }

        @Override
        protected void build(Player p) {
            // Reiter: Gesamt, je Schwierigkeit; rechts Siege oder Bestzeit
            if (!zeit) set(1, tab(Material.NETHER_STAR, "<white>Gesamt", stufe == null), e -> new Bestenliste(arena, altar, null, false).open(p));
            Material[] mats = {Material.LIME_CONCRETE, Material.YELLOW_CONCRETE, Material.ORANGE_CONCRETE, Material.WITHER_SKELETON_SKULL};
            Schwierigkeit[] ds = Schwierigkeit.values();
            for (int i = 0; i < ds.length; i++) {
                Schwierigkeit d = ds[i];
                set(2 + i, tab(mats[i], d.bunt(), d == stufe), e -> new Bestenliste(arena, altar, d, zeit).open(p));
            }
            set(7, Items.make(zeit ? Material.CLOCK : Material.GOLDEN_SWORD, zeit ? "<aqua>Schnellste Siege" : "<gold>Meiste Siege",
                    List.of("<yellow>Klick: " + (zeit ? "meiste Siege" : "schnellste Siege") + " zeigen")),
                    e -> new Bestenliste(arena, altar, zeit ? null : stufe, !zeit).open(p));

            List<BossStats.Eintrag> liste = zeit ? arena.stats().topZeit(BOSS, stufe, 10) : arena.stats().topSiege(BOSS, stufe, 10);
            int[] slots = {20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
            if (liste.isEmpty()) set(22, Items.make(Material.PAPER, "<gray>Noch keine Einträge", List.of("<dark_gray>Sei der Erste!")), null);
            for (int i = 0; i < liste.size(); i++) {
                BossStats.Eintrag en = liste.get(i);
                String farbe = i == 0 ? "<gold>" : i == 1 ? "<#C8C8C8>" : i == 2 ? "<#CD7F32>" : "<white>";
                String wert = zeit ? BossStats.zeit(en.wert()) : en.wert() + " Siege";
                set(slots[i], Items.head(Bukkit.getOfflinePlayer(en.id()), farbe + "#" + (i + 1) + " " + en.name(),
                        List.of("<gray>" + (zeit ? "Bestzeit: <aqua>" : "Siege: <white>") + wert,
                                "<gray>Rage überstanden: <#FF7A1A>" + arena.stats().rage(en.id(), BOSS) + "×")), null);
            }
            UUID id = p.getUniqueId();
            long meins = zeit ? arena.stats().bestzeit(id, BOSS, stufe) : stufe == null ? arena.stats().siegeGesamt(id, BOSS) : arena.stats().siege(id, BOSS, stufe);
            set(48, Items.head(p, "<white>Du", List.of("<gray>" + (zeit ? "Bestzeit: <aqua>" + BossStats.zeit(meins) : "Siege: <white>" + meins),
                    "<gray>Platz gesamt: " + (arena.stats().platz(id, BOSS) == 0 ? "<dark_gray>–" : "<gold>#" + arena.stats().platz(id, BOSS)))), null);
            set(49, Items.make(Material.ARROW, "<gray>" + SmallCaps.of("Zurück"), List.of()), e -> new Halle(arena, altar).open(p));
        }

        private static ItemStack tab(Material m, String name, boolean an) {
            ItemStack it = Items.make(m, (an ? "<b>" : "") + name, List.of(an ? "<green>▶ angezeigt" : "<yellow>Klick: anzeigen"));
            return an ? glanz(it) : it;
        }
    }

    // ---------- Versammlung ----------

    static final class Versammlungen extends GuiMenu {
        private final BossArena arena;
        private final BossAltar altar;

        Versammlungen(BossArena arena, BossAltar altar) {
            super(arena.core(), Msg.parse("<dark_gray>" + SmallCaps.of("Versammlung")), 6);
            this.arena = arena;
            this.altar = altar;
        }

        @Override
        protected void build(Player p) {
            Versammlung v = arena.versammlung();
            set(4, Items.make(Material.BELL, "<gold>" + SmallCaps.of("Versammlung"), List.of(
                    "<gray>Hier stehen alle Anfragen für einen",
                    "<gray>Bosskampf. Tritt bei, der Gastgeber",
                    "<gray>startet, wenn alle bereit sind.")), null);
            List<Versammlung.Runde> runden = v.offen();
            int[] slots = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
            if (runden.isEmpty()) set(22, Items.make(Material.PAPER, "<gray>Gerade keine Versammlung offen", List.of(
                    "<dark_gray>Eröffne selbst eine über Herobrine.")), null);
            for (int i = 0; i < runden.size() && i < slots.length; i++) {
                Versammlung.Runde r = runden.get(i);
                List<String> lore = new ArrayList<>();
                lore.add("<gray>Boss: <#14FFF7>Herobrine");
                lore.add("<gray>Schwierigkeit: " + r.stufe.bunt());
                lore.add("<gray>Spieler: <white>" + r.mitglieder.size() + "/" + Versammlung.MAX);
                for (UUID m : r.mitglieder) {
                    String n = Bukkit.getOfflinePlayer(m).getName();
                    lore.add("<dark_gray>• <white>" + (n == null ? "?" : n));
                }
                lore.add("<dark_gray>verfällt in " + r.restMinuten() + " min");
                lore.add("");
                boolean drin = r.mitglieder.contains(p.getUniqueId());
                lore.add(drin ? "<yellow>Klick: öffnen" : "<green>Klick: beitreten");
                set(slots[i], Items.head(Bukkit.getOfflinePlayer(r.gastgeber), "<white>" + r.name() + "s Versammlung", lore), e -> {
                    if (!drin) {
                        String err = v.beitreten(p, r.gastgeber);
                        if (err != null) {
                            fehler(p, err);
                            return;
                        }
                    }
                    new Runde(arena, altar, r.gastgeber).open(p);
                });
            }
            set(48, Items.make(Material.WRITABLE_BOOK, "<gold>" + SmallCaps.of("Neue Versammlung"), List.of(
                    "<gray>Schwierigkeit wählen und",
                    "<gray>eine Anfrage stellen.", "", "<yellow>Klick: weiter")), e -> new HerobrineWahl(arena, altar, Schwierigkeit.MITTEL).open(p));
            set(49, Items.make(Material.ARROW, "<gray>" + SmallCaps.of("Zurück"), List.of()), e -> new Halle(arena, altar).open(p));
        }
    }

    static final class Runde extends GuiMenu {
        private final BossArena arena;
        private final BossAltar altar;
        private final UUID gastgeber;

        Runde(BossArena arena, BossAltar altar, UUID gastgeber) {
            super(arena.core(), Msg.parse("<dark_gray>" + SmallCaps.of("Versammlung")), 4);
            this.arena = arena;
            this.altar = altar;
            this.gastgeber = gastgeber;
        }

        @Override
        protected void build(Player p) {
            Versammlung v = arena.versammlung();
            Versammlung.Runde r = v.von(gastgeber);
            if (r == null) {
                set(13, Items.make(Material.BARRIER, "<red>Diese Versammlung gibt es nicht mehr", List.of()), null);
                set(31, Items.make(Material.ARROW, "<gray>" + SmallCaps.of("Zurück"), List.of()), e -> new Versammlungen(arena, altar).open(p));
                return;
            }
            set(4, herobrineKopf("<white>" + r.name() + "s Versammlung", List.of(
                    "<gray>Schwierigkeit: " + r.stufe.bunt(),
                    "<gray>Spieler: <white>" + r.mitglieder.size() + "/" + Versammlung.MAX,
                    "<dark_gray>verfällt in " + r.restMinuten() + " min")), null);
            int slot = 9;
            for (UUID m : r.mitglieder) {
                if (slot > 26) break;
                String n = Bukkit.getOfflinePlayer(m).getName();
                boolean online = Bukkit.getPlayer(m) != null;
                set(slot++, Items.head(Bukkit.getOfflinePlayer(m), (online ? "<white>" : "<gray>") + (n == null ? "?" : n),
                        List.of(m.equals(r.gastgeber) ? "<gold>Gastgeber" : "<gray>dabei", online ? "<green>online" : "<red>offline")), null);
            }
            boolean host = r.gastgeber.equals(p.getUniqueId());
            if (host) {
                set(29, Items.make(Material.NETHERITE_SWORD, "<green><b>" + SmallCaps.of("Kampf starten"), List.of(
                        "<gray>Alle Mitglieder im SMP kommen", "<gray>sofort mit in die Arena.", "", "<yellow>Klick: los geht's")), e -> {
                    p.closeInventory();
                    String err = v.starten(p);
                    if (err != null) fehler(p, err);
                });
                set(33, Items.make(Material.RED_DYE, "<red>" + SmallCaps.of("Auflösen"), List.of()), e -> {
                    v.verlassen(p);
                    new Versammlungen(arena, altar).open(p);
                });
            } else if (r.mitglieder.contains(p.getUniqueId())) {
                set(33, Items.make(Material.RED_DYE, "<red>" + SmallCaps.of("Verlassen"), List.of()), e -> {
                    v.verlassen(p);
                    new Versammlungen(arena, altar).open(p);
                });
            }
            set(31, Items.make(Material.ARROW, "<gray>" + SmallCaps.of("Zurück"), List.of()), e -> new Versammlungen(arena, altar).open(p));
        }
    }
}
