package de.kuby.kubysmp.service;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubyplugins.util.Sfx;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Raid-Versicherung für Kisten. Der Besitzer zahlt eine Prämie (Anteil am Wert des Inhalts) für eine begrenzte Laufzeit.
 * Wird die Kiste von einem anderen Spieler geraidet (abgebaut oder gesprengt), bekommt er eine Auszahlung.
 * Versicherte Kisten werden mit einem Schutzrahmen aus Partikeln markiert.
 * <p>
 * Gegen Versicherungsbetrug: nur selbst aufgestellte Kisten (Besitzer-Markierung beim Setzen), nur im SMP; ausgezahlt
 * wird nach dem Inhalt beim Raid (höchstens der versicherte Wert, höchstens insurance.max-auszahlung); nichts, wenn
 * Besitzer, Freunde, Team oder eine unbekannte Ursache die Kiste zerstören; höchstens insurance.auszahlungen-pro-tag
 * Auszahlungen je Besitzer. Jede Auszahlung steht im Server-Log. Früher zählte der Wert beim Abschluss: Kiste füllen,
 * versichern, ausräumen, von einem Zweitkonto abbauen lassen oder selbst sprengen = 50 % Auszahlung ohne Verlust.
 */
public final class RaidInsuranceService {

    public record Policy(UUID owner, long expires, long value, String world, int x, int y, int z) {}

    private static final long DAY_MS = 86_400_000L;

    private final KubyPlugins plugin;
    private final File file;
    private final Map<String, Policy> policies = new HashMap<>();
    /** Letzte Auszahlungen je Besitzer (Zeitstempel), für die Tagesgrenze. */
    private final Map<UUID, List<Long>> payouts = new HashMap<>();
    private final org.bukkit.NamespacedKey ownerKey;

    public RaidInsuranceService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "insurance.yml");
        this.ownerKey = new org.bukkit.NamespacedKey(plugin, "kisten_besitzer");
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        org.bukkit.configuration.ConfigurationSection ps = yml.getConfigurationSection("auszahlungen");
        if (ps != null) {
            for (String k : ps.getKeys(false)) {
                try {
                    payouts.put(UUID.fromString(k), new ArrayList<>(ps.getLongList(k)));
                } catch (IllegalArgumentException ignored) {
                    // kaputter Eintrag
                }
            }
        }
        for (String k : yml.getKeys(false)) {
            if (k.equals("auszahlungen")) continue;
            try {
                Policy pol = new Policy(UUID.fromString(yml.getString(k + ".owner")),
                        yml.getLong(k + ".expires"), yml.getLong(k + ".value"),
                        yml.getString(k + ".world"), yml.getInt(k + ".x"), yml.getInt(k + ".y"), yml.getInt(k + ".z"));
                policies.put(key(pol.world(), pol.x(), pol.y(), pol.z()), pol);
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Versicherung " + k + " übersprungen: " + e.getMessage());
            }
        }
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::showFrames, 40L, 40L);
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::expire, 1200L, 1200L);
    }

    private static String key(String world, int x, int y, int z) {
        return world + ";" + x + ";" + y + ";" + z;
    }

    private static String keyOf(Block b) {
        return key(b.getWorld().getName(), b.getX(), b.getY(), b.getZ());
    }

    public synchronized Policy at(Block b) {
        return policies.get(keyOf(b));
    }

    public synchronized List<Policy> ownedBy(UUID id) {
        List<Policy> list = new ArrayList<>();
        for (Policy pol : policies.values()) {
            if (pol.owner().equals(id) && pol.world().equals(plugin.modes().worldOf(plugin.modes().modeOf(id)))) list.add(pol);
        }
        return list;
    }

    public int premiumPercent() { return plugin.getConfig().getInt("insurance.premium-percent", 10); }
    public int payoutPercent() { return plugin.getConfig().getInt("insurance.payout-percent", 50); }
    public int days() { return plugin.getConfig().getInt("insurance.days", 1); }

    /** Auszahlung für eine Police. */
    public long payoutOf(Policy pol) {
        return Math.round(pol.value() * payoutPercent() / 100.0);
    }

    /** Besitzer-Markierung einer Kiste (beim Aufstellen gesetzt). */
    public void markOwner(Block b, UUID owner) {
        if (b.getState() instanceof org.bukkit.block.TileState ts) {
            ts.getPersistentDataContainer().set(ownerKey, org.bukkit.persistence.PersistentDataType.STRING, owner.toString());
            ts.update();
        }
    }

    private UUID ownerOf(Block b) {
        if (!(b.getState() instanceof org.bukkit.block.TileState ts)) return null;
        String s = ts.getPersistentDataContainer().get(ownerKey, org.bukkit.persistence.PersistentDataType.STRING);
        try {
            return s == null ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Gibt null bei Erfolg zurück, sonst eine Fehlermeldung. Versichert wird diese eine Kiste (bei Doppelkisten die
     *  Hälfte, auf die man schaut), denn nur deren Inhalt fällt beim Abbau heraus. */
    public synchronized String insure(Player p, Block b) {
        if (!(b.getState() instanceof Chest chest)) return "Das ist keine Kiste.";
        if (!de.kuby.kubyplugins.service.ModeService.SMP.equals(plugin.modes().modeOf(p.getUniqueId()))) return "Versichern geht nur im SMP.";
        if (!p.getUniqueId().equals(ownerOf(b))) return "Versichern kannst du nur Kisten, die du selbst aufgestellt hast.";
        if (policies.containsKey(keyOf(b))) return "Diese Kiste ist schon versichert.";
        int max = plugin.getConfig().getInt("insurance.max-chests", 3);
        if (ownedBy(p.getUniqueId()).size() >= max) return "Du hast schon " + max + " versicherte Kisten.";

        long value = valueOf(chest.getBlockInventory());
        long minPremium = plugin.getConfig().getLong("insurance.min-premium", 50);
        long premium = Math.max(minPremium, Math.round(value * premiumPercent() / 100.0));
        if (!plugin.economy().withdraw(p.getUniqueId(), premium)) {
            return "Die Prämie kostet " + Msg.coins(premium) + "$.";
        }
        long expires = System.currentTimeMillis() + days() * DAY_MS;
        policies.put(keyOf(b), new Policy(p.getUniqueId(), expires, value,
                b.getWorld().getName(), b.getX(), b.getY(), b.getZ()));
        save();
        Msg.send(p, "<gray>Prämie: <gold>" + Msg.coins(premium) + "$ <gray>für <white>" + days()
                + " Tag(e) <gray>bei einem versicherten Wert von <gold>" + Msg.coins(value) + "$");
        return null;
    }

    /** Gibt null bei Erfolg zurück. Keine Erstattung der Prämie. */
    public synchronized String cancel(UUID owner, Policy pol) {
        String k = key(pol.world(), pol.x(), pol.y(), pol.z());
        Policy current = policies.get(k);
        if (current == null || !current.owner().equals(owner)) return "Diese Versicherung existiert nicht mehr.";
        policies.remove(k);
        save();
        return null;
    }

    /** Wert des Inhalts nach Verkaufspreisen. */
    public long valueOf(Inventory inv) {
        // Verkaufswert wie bei /sell (alle Items haben einen Preis). Früher nur die alte worth-Liste: eine Kiste voller
        // Diamantrüstung oder Netherit galt als „leer“ und brachte beim Raid nichts (Bug-Suche 14.12.2026)
        double sum = 0;
        for (ItemStack it : inv.getContents()) {
            if (it != null) sum += plugin.sell().stackValue(it);
        }
        return (long) Math.floor(sum);
    }

    /** Spieler hat die Kiste zerstört (oder gesprengt, wenn bekannt ist, wer). Null = unbekannte Ursache: keine Auszahlung. */
    public void onBreak(Block b, Player breaker) {
        claim(b, breaker);
    }

    /** Explosion hat die Kiste zerstört; source: wer sie ausgelöst hat (null = unbekannt, dann keine Auszahlung). */
    public void onExplode(Block b, Player source) {
        claim(b, source);
    }

    private synchronized void claim(Block b, Player breaker) {
        Policy pol = policies.remove(keyOf(b));
        if (pol == null) return;
        save();
        String where = pol.x() + " / " + pol.y() + " / " + pol.z();
        Player owner = Bukkit.getPlayer(pol.owner());
        String reason = null;
        if (breaker == null) reason = "Ursache unbekannt";
        else if (breaker.getUniqueId().equals(pol.owner())) reason = "selbst zerstört";
        else if (plugin.friends().areFriends(breaker.getUniqueId(), pol.owner())) reason = "von einem Freund zerstört";
        else if (plugin.alts() != null && plugin.alts().blocks(breaker.getUniqueId(), pol.owner())) reason = "vom eigenen Zweitkonto (gleiche IP)";
        else {
            var tb = plugin.teams().of(breaker.getUniqueId());
            var to = plugin.teams().of(pol.owner());
            if (tb != null && to != null && tb.name().equals(to.name())) reason = "von einem Teammitglied zerstört";
        }
        long now = System.currentTimeMillis();
        List<Long> recent = payouts.computeIfAbsent(pol.owner(), k -> new ArrayList<>());
        recent.removeIf(t -> now - t > DAY_MS);
        int perDay = plugin.getConfig().getInt("insurance.auszahlungen-pro-tag", 1);
        if (reason == null && perDay > 0 && recent.size() >= perDay) reason = "Tagesgrenze erreicht";
        // nach dem Inhalt beim Raid, höchstens der versicherte Wert und höchstens die Obergrenze
        long current = b.getState() instanceof Chest chest ? valueOf(chest.getBlockInventory()) : 0;
        long amount = Math.min(Math.round(Math.min(pol.value(), current) * payoutPercent() / 100.0),
                plugin.getConfig().getLong("insurance.max-auszahlung", 50_000));
        if (reason == null && amount <= 0) reason = "Kiste war leer";
        if (reason != null) {
            plugin.getLogger().info("[Versicherung] Keine Auszahlung (" + reason + ") für " + Bukkit.getOfflinePlayer(pol.owner()).getName()
                    + " bei " + pol.world() + " " + where + (breaker == null ? "" : ", zerstört von " + breaker.getName()));
            if (owner != null) Msg.send(owner, "<gray>Deine versicherte Kiste bei " + where + " ist zerstört (" + reason + "), keine Auszahlung.");
            return;
        }
        recent.add(now);
        save();
        plugin.modes().depositIn(pol.owner(), de.kuby.kubyplugins.service.ModeService.SMP, amount);
        plugin.getLogger().info("[Versicherung] Auszahlung " + amount + " an " + Bukkit.getOfflinePlayer(pol.owner()).getName()
                + " (Kiste bei " + pol.world() + " " + where + ", geraidet von " + breaker.getName() + ")");
        if (owner != null) {
            Msg.send(owner, "<red>Deine versicherte Kiste bei " + where + " wurde geraidet! <gold>+"
                    + Msg.coins(amount) + "$ <gray>Auszahlung.");
            Sfx.play(plugin, owner, Sfx.Kind.DRUM_LOW);
        }
        if (breaker != null) {
            Msg.send(breaker, "<gray>Du hast eine versicherte Kiste geraidet. Der Besitzer bekommt eine Auszahlung.");
        }
        plugin.notifications().send("notify.broadcast", "<red>Raid-Alarm <gray>bei einer versicherten Kiste ("
                + Msg.escape(where) + ")");
    }

    /** Partikelrahmen um jede versicherte Kiste, sichtbar für Spieler in der Nähe. */
    private synchronized void showFrames() {
        for (Policy pol : policies.values()) {
            World w = Bukkit.getWorld(pol.world());
            if (w == null) continue;
            Location center = new Location(w, pol.x() + 0.5, pol.y(), pol.z() + 0.5);
            boolean near = false;
            for (Player p : w.getPlayers()) {
                if (p.getLocation().distanceSquared(center) < 24 * 24) { near = true; break; }
            }
            if (!near) continue;
            double y = pol.y() + 1.1;
            for (double dx : new double[]{-0.1, 1.1}) {
                for (double dz : new double[]{-0.1, 1.1}) {
                    w.spawnParticle(Particle.HAPPY_VILLAGER, pol.x() + dx, y, pol.z() + dz, 2, 0, 0, 0, 0);
                }
            }
        }
    }

    /** Entfernt abgelaufene Policen und benachrichtigt den Besitzer. */
    private synchronized void expire() {
        long now = System.currentTimeMillis();
        List<Policy> gone = new ArrayList<>();
        for (Map.Entry<String, Policy> e : new ArrayList<>(policies.entrySet())) {
            if (e.getValue().expires() <= now) {
                gone.add(e.getValue());
                policies.remove(e.getKey());
            }
        }
        if (gone.isEmpty()) return;
        save();
        for (Policy pol : gone) {
            Player owner = Bukkit.getPlayer(pol.owner());
            if (owner != null) {
                Msg.send(owner, "<gray>Die Versicherung für die Kiste bei " + pol.x() + " / " + pol.y() + " / "
                        + pol.z() + " ist abgelaufen.");
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration out = new YamlConfiguration();
        int i = 0;
        for (Policy pol : policies.values()) {
            String k = "p" + (i++);
            out.set(k + ".owner", pol.owner().toString());
            out.set(k + ".expires", pol.expires());
            out.set(k + ".value", pol.value());
            out.set(k + ".world", pol.world());
            out.set(k + ".x", pol.x());
            out.set(k + ".y", pol.y());
            out.set(k + ".z", pol.z());
        }
        payouts.forEach((id, l) -> {
            if (!l.isEmpty()) out.set("auszahlungen." + id, l);
        });
        try {
            plugin.getDataFolder().mkdirs();
            out.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("insurance.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }
}
