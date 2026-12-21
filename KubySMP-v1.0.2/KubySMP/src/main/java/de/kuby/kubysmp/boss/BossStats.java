package de.kuby.kubysmp.boss;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Boss-Statistik (Luca 20.12.2026) für Boss-Menü und Bestenliste: Siege je Boss und Schwierigkeit, Versuche, beste Zeit,
 * besiegte Rage-Stufen. Liegt in {@code plugins/KubySMP/boss/statistik.yml}. Boss-Schlüssel ist z. B. „herobrine“,
 * weitere Bosse kommen einfach dazu.
 */
public final class BossStats {

    public record Eintrag(UUID id, String name, long wert) {}

    private final File datei;
    private final YamlConfiguration y;

    public BossStats(File ordner) {
        this.datei = new File(ordner, "statistik.yml");
        this.y = YamlConfiguration.loadConfiguration(datei);
    }

    private String pfad(UUID id, String boss) {
        return "spieler." + id + "." + boss;
    }

    private void name(Player p) {
        y.set("spieler." + p.getUniqueId() + ".name", p.getName());
    }

    /** Kampf beginnt: zählt für jeden einen Versuch. */
    public void versuch(List<Player> spieler, String boss) {
        for (Player p : spieler) {
            name(p);
            String k = pfad(p.getUniqueId(), boss) + ".versuche";
            y.set(k, y.getInt(k) + 1);
        }
        speichern();
    }

    /** Sieg: Sieg je Schwierigkeit, beste Zeit (Sekunden), Rage-Sieg. */
    public void sieg(List<Player> spieler, String boss, Schwierigkeit d, long sekunden, boolean rage) {
        for (Player p : spieler) {
            name(p);
            String b = pfad(p.getUniqueId(), boss);
            y.set(b + ".siege." + d.id(), y.getInt(b + ".siege." + d.id()) + 1);
            long alt = y.getLong(b + ".bestzeit." + d.id(), 0);
            if (alt == 0 || sekunden < alt) y.set(b + ".bestzeit." + d.id(), sekunden);
            if (rage) y.set(b + ".rage", y.getInt(b + ".rage") + 1);
        }
        speichern();
    }

    public int siege(UUID id, String boss, Schwierigkeit d) {
        return y.getInt(pfad(id, boss) + ".siege." + d.id());
    }

    public int siegeGesamt(UUID id, String boss) {
        int n = 0;
        for (Schwierigkeit d : Schwierigkeit.values()) n += siege(id, boss, d);
        return n;
    }

    public int versuche(UUID id, String boss) {
        return y.getInt(pfad(id, boss) + ".versuche");
    }

    public int rage(UUID id, String boss) {
        return y.getInt(pfad(id, boss) + ".rage");
    }

    /** Beste Zeit in Sekunden, 0 = noch kein Sieg */
    public long bestzeit(UUID id, String boss, Schwierigkeit d) {
        return y.getLong(pfad(id, boss) + ".bestzeit." + d.id(), 0);
    }

    /** Bestenliste nach Siegen (d == null: alle Schwierigkeiten zusammen), meiste zuerst. */
    public List<Eintrag> topSiege(String boss, Schwierigkeit d, int n) {
        List<Eintrag> out = new ArrayList<>();
        for (UUID id : spieler()) {
            long w = d == null ? siegeGesamt(id, boss) : siege(id, boss, d);
            if (w > 0) out.add(new Eintrag(id, name(id), w));
        }
        out.sort(Comparator.comparingLong(Eintrag::wert).reversed());
        return out.size() > n ? out.subList(0, n) : out;
    }

    /** Bestenliste nach schnellster Zeit auf einer Schwierigkeit, schnellste zuerst. */
    public List<Eintrag> topZeit(String boss, Schwierigkeit d, int n) {
        List<Eintrag> out = new ArrayList<>();
        for (UUID id : spieler()) {
            long w = bestzeit(id, boss, d);
            if (w > 0) out.add(new Eintrag(id, name(id), w));
        }
        out.sort(Comparator.comparingLong(Eintrag::wert));
        return out.size() > n ? out.subList(0, n) : out;
    }

    /** Platz in der Siege-Bestenliste (1 = erster), 0 = nicht drin */
    public int platz(UUID id, String boss) {
        List<Eintrag> alle = topSiege(boss, null, Integer.MAX_VALUE);
        for (int i = 0; i < alle.size(); i++) if (alle.get(i).id().equals(id)) return i + 1;
        return 0;
    }

    private List<UUID> spieler() {
        List<UUID> out = new ArrayList<>();
        ConfigurationSection s = y.getConfigurationSection("spieler");
        if (s == null) return out;
        for (String k : s.getKeys(false)) {
            try {
                out.add(UUID.fromString(k));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return out;
    }

    private String name(UUID id) {
        String n = y.getString("spieler." + id + ".name");
        return n == null ? "?" : n;
    }

    public static String zeit(long sek) {
        return sek <= 0 ? "–" : (sek / 60) + ":" + String.format("%02d", sek % 60);
    }

    /** Statistik löschen (Siege, Bestzeiten, Versuche, Rage); id null = alle Spieler. Admin-Reset. */
    public void zuruecksetzen(UUID id) {
        if (id == null) y.set("spieler", null);
        else y.set("spieler." + id, null);
        speichern();
    }

    private void speichern() {
        try {
            y.save(datei);
        } catch (IOException ignored) {
        }
    }
}
