package de.kuby.kubyplugins.beta;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.CosmeticService;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.UUID;

/**
 * Beta-Abzeichen und Bug-Jäger-Preis (Besitzer 13.12.2026), vergeben ab dem offiziellen Start (beim Start für alle
 * online, sonst beim nächsten Einloggen), jeweils nur einmal:
 * <ul>
 *   <li>Wer in der Beta mitgemacht hat (Beta-Tester oder mindestens ein gemeldeter Bug): Titel „Beta-Tester“,
 *       Hut „Beta-Kappe“ und Spur „Beta-Funken“. Gibt es danach nie wieder.</li>
 *   <li>Die Top 3 der Bug-Jäger zum Start (Juwelen aus Bug-Belohnungen): Titel „Epic Tester“, LuckPerms-Gruppe
 *       epic_tester (wenn LuckPerms läuft) und {@code beta.epic-tester-geld} (Standard 150.000) im aktuellen Modus.</li>
 * </ul>
 */
public final class BetaAwards {

    private BetaAwards() {}

    static boolean participated(KubyPlugins plugin, BugBounty bb, Player p) {
        if (plugin.beta() != null && plugin.beta().isTester(p)) return true;
        return !bb.bugsOf(p.getUniqueId()).isEmpty();
    }

    static boolean isTop3(BugBounty bb, UUID id) {
        String top = bb.meta("top3");
        return top != null && !top.isEmpty() && Arrays.asList(top.split(",")).contains(id.toString());
    }

    public static void grant(KubyPlugins plugin, BugBounty bb, Player p) {
        UUID id = p.getUniqueId();
        if (plugin.tags() == null || plugin.cosmetics() == null) return;
        boolean badge = participated(plugin, bb, p) && bb.meta("badge-" + id) == null;
        boolean epic = isTop3(bb, id) && bb.meta("epic-" + id) == null;
        if (!badge && !epic) return;
        if (badge) {
            bb.setMeta("badge-" + id, String.valueOf(System.currentTimeMillis()));
            plugin.tags().grant(id, "beta_tester");
            for (String raw : CosmeticService.BETA) {
                CosmeticService.Item it = plugin.cosmetics().find(raw.substring(0, raw.indexOf(';')));
                if (it != null) plugin.cosmetics().grant(id, it);
            }
            plugin.getLogger().info("Beta-Abzeichen an " + p.getName() + " (Titel, Beta-Kappe, Beta-Funken)");
        }
        long money = plugin.getConfig().getLong("beta.epic-tester-geld", 150_000L);
        if (epic) {
            bb.setMeta("epic-" + id, String.valueOf(System.currentTimeMillis()));
            plugin.tags().grant(id, "epic_tester");
            if (money > 0 && plugin.economy() != null) {
                // Geld ist je Modus getrennt: in der Lobby ginge es verloren, dann in den Geld-Modus der Bestenliste
                String mode = plugin.modes().modeOf(id);
                if (de.kuby.kubyplugins.service.ModeService.HUB.equals(mode)) {
                    mode = plugin.getConfig().getString("beta.bestenliste.geld-modus", de.kuby.kubyplugins.service.ModeService.SURVIVAL);
                }
                plugin.modes().depositIn(id, mode, money);
            }
            if (Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp creategroup epic_tester");
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user " + p.getName() + " parent add epic_tester");
            }
            plugin.getLogger().info("Epic Tester: " + p.getName() + " (Top 3 Bug-Jäger, +" + money + ")");
        }
        boolean both = badge && epic;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            Sfx.play(plugin, p, Sfx.Kind.EPIC);
            p.showTitle(Title.title(Msg.parse(epic ? "<b><gradient:#FFD25A:#FF8A3D>EPIC TESTER</gradient></b>" : "<b><gradient:#7CF5FF:#B98CFF>BETA-TESTER</gradient></b>"),
                    Msg.parse(epic ? "<gray>Top 3 der Bug-Jäger · danke!" : "<gray>Dein Abzeichen für immer"),
                    Title.Times.times(java.time.Duration.ofMillis(300), java.time.Duration.ofMillis(4000), java.time.Duration.ofMillis(700))));
            if (badge) Msg.send(p, BugBounty.PREFIX + "<white>Danke fürs Mitmachen! Für immer deins: Titel <aqua>Beta-Tester</aqua>, "
                    + "Hut <aqua>Beta-Kappe</aqua> und Spur <aqua>Beta-Funken</aqua>. <gray>Anlegen unter /tags und /cosmetics. Gibt es nie wieder.");
            if (epic) Msg.send(p, BugBounty.PREFIX + "<gold>Du bist unter den Top 3 der Bug-Jäger: Titel <b>Epic Tester</b> und +"
                    + Msg.coins(money) + "$!");
        }, both ? 160L : 140L);
    }
}
