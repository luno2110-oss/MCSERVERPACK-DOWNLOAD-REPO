package de.kuby.kubysmp.gui;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.staff.KadminScreens;
import de.kuby.kubyplugins.staff.KadminScreens.Btn;
import de.kuby.kubyplugins.staff.KadminScreens.Page;
import de.kuby.kubyplugins.staff.KadminScreens.Row;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import de.kuby.kubysmp.boss.HeroItems;
import de.kuby.kubysmp.boss.PulsivBoost;
import de.kuby.kubysmp.boss.SeelenBogen;
import de.kuby.kubysmp.waffen.Waffen;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Kadmin „Custom Waffen“ (Luca 21.12.2026): alle eigenen Waffen und Ausrüstungsteile auf einen Blick, mit „Geben“ an
 * dich selbst oder einen gewählten Spieler (landet in der Abholbox, wenn das Inventar voll ist). Die vier legendären
 * Waffen gibt es nur einmal: Geben fragt nach, weil das bisherige Stück dann wirkungslos wird. Alles andere sind
 * Test-Exemplare, die nicht mitzählen (Seelenbögen, Streitkolben, FE-15).
 */
public final class WaffenMenu {

    private static final TextColor RED = TextColor.color(0xFF5A5A), PURPLE = TextColor.color(0xB08CFF),
            CYAN = TextColor.color(0x14FFF7), ORANGE = TextColor.color(0xFFB02E), GOLD = TextColor.color(0xF2DA90),
            GRAY = TextColor.color(0xACA48E);

    /** Für wen gibt der Admin gerade (fehlt = sich selbst). */
    private static final Map<UUID, UUID> EMPFAENGER = new HashMap<>();

    private record Eintrag(Material icon, String name, TextColor farbe, String info, String art, Supplier<ItemStack> item,
                           Waffen.Typ einmalig) {}

    private final KubyPlugins core;
    private final Waffen waffen;
    private final HeroItems hero;

    public WaffenMenu(KubyPlugins core, Waffen waffen, HeroItems hero) {
        this.core = core;
        this.waffen = waffen;
        this.hero = hero;
    }

    private KadminScreens k() {
        return core.staffMenus() == null ? null : core.staffMenus().screens();
    }

    private List<Eintrag> eintraege() {
        List<Eintrag> l = new ArrayList<>();
        l.add(new Eintrag(Material.NETHERITE_SWORD, "Drachenklinge", RED, "Lifesteal, Swipe of Doom, Last Punish", "Einmalig",
                () -> waffen.create(Waffen.Typ.DRACHENKLINGE), Waffen.Typ.DRACHENKLINGE));
        l.add(new Eintrag(Material.MACE, "Götterhammer", GOLD, "God Slam, Super Jump, Thors Rage", "Einmalig",
                () -> waffen.create(Waffen.Typ.HAMMER), Waffen.Typ.HAMMER));
        l.add(new Eintrag(Material.NETHERITE_SWORD, "Kraftschwert", ORANGE, "Spiral Defence, Dark Sprint, Holder of the Hill", "Einmalig",
                () -> waffen.create(Waffen.Typ.KRAFTSCHWERT), Waffen.Typ.KRAFTSCHWERT));
        l.add(new Eintrag(Material.NETHERITE_SWORD, "Enderschwert", PURPLE, "Telekette, Teleport-Schritt, Enderbruch", "Einmalig",
                () -> waffen.create(Waffen.Typ.ENDERSCHWERT), Waffen.Typ.ENDERSCHWERT));
        l.add(new Eintrag(Material.MACE, "Herobrines Streitkolben", PURPLE, "Seelen-Geschosse, Himmelssprung, Ult Rage", "Test",
                () -> hero.testItem("streitkolben", 1), null));
        l.add(new Eintrag(Material.BOW, "Seelenbogen I", CYAN, "Verfolgungs-Geschosse, blau", "Test", () -> hero.testBogen(1), null));
        l.add(new Eintrag(Material.BOW, "Seelenbogen II", ORANGE, "Feuer, schneller, 25 % Doppelschuss", "Test", () -> hero.testBogen(2), null));
        l.add(new Eintrag(Material.BOW, "Seelenbogen III", PURPLE, "Jagt Elytra-Flieger, Überschallknall", "Test", () -> hero.testBogen(3), null));
        l.add(new Eintrag(Material.SPECTRAL_ARROW, "Seelenpfeile ×16", CYAN, "Munition für alle Seelenbögen", "Item", () -> hero.testItem("pfeil", 16), null));
        if (core.weapons() != null)
            l.add(new Eintrag(Material.NETHERITE_SWORD, "Heiliges Schwert", GOLD, "Sternenschlag, +50 % gegen Untote", "Item",
                    () -> core.weapons().holySword(), null));
        l.add(new Eintrag(Material.ELYTRA, "FE-15 Elytra", RED, "Flares + Pulsive Boost, 22 Flares, 5 Raketen", "Test",
                () -> PulsivBoost.fe15(0), null));
        l.add(new Eintrag(Material.FIREWORK_ROCKET, "Heronite-Raketen ×3", CYAN, "Pulsive Boost: ein Überschall-Stoß", "Item",
                () -> PulsivBoost.rakete(3), null));
        l.add(new Eintrag(Material.ENCHANTED_BOOK, "Buch: Flares", ORANGE, "Elytra lenkt Seelenbogen-III-Geschosse ab", "Item",
                SeelenBogen::flaresBuch, null));
        l.add(new Eintrag(Material.ENCHANTED_BOOK, "Buch: Pulsive Boost", PURPLE, "Elytra-Stoß mit Heronite-Raketen", "Item",
                PulsivBoost::pulsivBuch, null));
        l.add(new Eintrag(Material.HEART_OF_THE_SEA, "Spectrical Orb", PURPLE, "Zutat für Seelenpfeile, Stufe 3, Raketen", "Item",
                hero::orb, null));
        l.add(new Eintrag(Material.ECHO_SHARD, "Hero Ingots ×5", CYAN, "Zutat für Stab, Vorlage, Stufe 2", "Item", () -> hero.barren(5), null));
        return l;
    }

    private Player empfaenger(Player admin) {
        UUID id = EMPFAENGER.get(admin.getUniqueId());
        Player z = id == null ? null : Bukkit.getPlayer(id);
        return z == null ? admin : z;
    }

    public void open(Player p) {
        open(p, 0);
    }

    public void open(Player p, int seite) {
        if (!p.hasPermission("kuby.admin")) {
            Msg.send(p, "<red>Nur für Admins.");
            return;
        }
        List<Eintrag> alle = eintraege();
        if (k() == null || !core.uiPack().active(p)) {
            Msg.send(p, "<gray>Custom Waffen (zum Geben das Kuby-Pack aktivieren oder /waffe gib, /boss herobrine give):");
            for (Eintrag e : alle) Msg.send(p, "<dark_gray>• <white>" + e.name() + " <dark_gray>· " + e.art());
            return;
        }
        int per = KadminScreens.PER, seiten = Math.max(1, (alle.size() + per - 1) / per);
        int s = Math.max(0, Math.min(seite, seiten - 1));
        Player ziel = empfaenger(p);
        boolean selbst = ziel.equals(p);
        List<Row> rows = new ArrayList<>();
        for (Eintrag e : alle.subList(s * per, Math.min(alle.size(), s * per + per))) {
            String wert = e.einmalig() != null ? "einmalig" : e.art().equals("Test") ? "Test-Stück" : null;
            TextColor wertFarbe = e.einmalig() != null ? RED : GRAY;
            Btn geben = new Btn(selbst ? "Mir geben" : "Geben", true, pl -> geben(pl, e, s),
                    e.einmalig() != null ? "Neu ausgeben: das bisherige Stück wird wirkungslos" : "In dein Inventar (sonst Abholbox)");
            rows.add(new Row(e.icon(), e.name(), e.farbe(), e.info(), wert, wertFarbe, List.of(geben), null, e.info()));
        }
        List<Btn> top = new ArrayList<>();
        top.add(new Btn(selbst ? "Für: dich" : "Für: " + ziel.getName(), false, pl -> k().ask(pl, "Empfänger",
                "Name eines Spielers, der online ist (leer = du selbst)", selbst ? "" : ziel.getName(), 16, (q, name) -> {
                    String n = name == null ? "" : name.trim();
                    if (n.isEmpty()) EMPFAENGER.remove(q.getUniqueId());
                    else {
                        Player o = Bukkit.getPlayerExact(n);
                        if (o == null) {
                            Sfx.play(core, q, Sfx.Kind.ERROR);
                            Msg.send(q, "<red>" + Msg.escape(n) + " ist nicht online.");
                        } else EMPFAENGER.put(q.getUniqueId(), o.getUniqueId());
                    }
                    open(q, s);
                }, q -> open(q, s)), "Anderen Spieler als Empfänger wählen"));
        top.add(new Btn("Wer hat was?", false, pl -> {
            de.kuby.kubyplugins.ui.UiDialog.close(pl);
            pl.performCommand("waffe info");
            pl.performCommand("boss fe15 info");
        }, "Träger der Drachenklinge und vergebene FE-15 im Chat"));
        k().show(p, new Page(KitData.Icon.NETHERITE_SWORD, "Custom Waffen", alle.size() + " Waffen und Teile · Geben an "
                + (selbst ? "dich" : ziel.getName()), top, rows, s, seiten,
                s > 0 ? pl -> open(pl, s - 1) : null, s < seiten - 1 ? pl -> open(pl, s + 1) : null,
                pl -> {
                    if (core.staffMenus() != null) core.staffMenus().kadmin(pl);
                }, null));
    }

    private void geben(Player admin, Eintrag e, int seite) {
        if (e.einmalig() != null) {
            k().confirm(admin, e.name() + " neu ausgeben", "Es gibt sie nur einmal: das bisherige Stück wird sofort wirkungslos.",
                    "Ausgeben", pl -> wirklichGeben(pl, e, seite), pl -> open(pl, seite));
            return;
        }
        wirklichGeben(admin, e, seite);
    }

    private void wirklichGeben(Player admin, Eintrag e, int seite) {
        Player ziel = empfaenger(admin);
        ItemStack it = e.item().get();
        if (it == null) {
            Sfx.play(core, admin, Sfx.Kind.ERROR);
            Msg.send(admin, "<red>" + e.name() + " konnte nicht gebaut werden.");
            open(admin, seite);
            return;
        }
        var rest = ziel.getInventory().addItem(it);
        rest.values().forEach(x -> core.abholbox().give(ziel, x));
        Sfx.play(core, admin, Sfx.Kind.SUCCESS);
        Msg.send(admin, "<green>" + e.name() + " an " + (ziel.equals(admin) ? "dich" : ziel.getName()) + " gegeben"
                + (rest.isEmpty() ? "." : " (Inventar voll, liegt in der Abholbox)."));
        if (!ziel.equals(admin)) Msg.send(ziel, "<gray>Ein Admin hat dir <white>" + e.name() + "</white> gegeben.");
        core.getLogger().info("[Waffen-Menü] " + admin.getName() + " gab " + e.name() + " an " + ziel.getName());
        open(admin, seite);
    }
}
