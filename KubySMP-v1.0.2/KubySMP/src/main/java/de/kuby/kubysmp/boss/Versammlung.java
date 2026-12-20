package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.service.ModeService;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Versammlung (Luca 20.12.2026): Spieler stellen im Boss-Menü eine Anfrage für einen Bosskampf, andere treten bei, der
 * Gastgeber startet. Eröffnen darf, wer Herobrine schon besiegt hat (wie das Herausfordern), beitreten darf jeder im SMP.
 * Eine Versammlung verfällt nach 15 Minuten.
 */
public final class Versammlung {

    public static final int MAX = 12;
    private static final long DAUER = 15 * 60_000L;

    public static final class Runde {
        public final UUID gastgeber;
        public final Schwierigkeit stufe;
        public final Set<UUID> mitglieder = new LinkedHashSet<>();
        public final long seit = System.currentTimeMillis();

        Runde(UUID gastgeber, Schwierigkeit stufe) {
            this.gastgeber = gastgeber;
            this.stufe = stufe;
            mitglieder.add(gastgeber);
        }

        public String name() {
            String n = Bukkit.getOfflinePlayer(gastgeber).getName();
            return n == null ? "?" : n;
        }

        public long restMinuten() {
            return Math.max(0, (seit + DAUER - System.currentTimeMillis()) / 60_000L);
        }
    }

    private final BossArena arena;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, Runde> runden = new LinkedHashMap<>();

    public Versammlung(BossArena arena) {
        this.arena = arena;
    }

    /** Offene Versammlungen (abgelaufene fallen dabei weg). */
    public List<Runde> offen() {
        long jetzt = System.currentTimeMillis();
        runden.values().removeIf(r -> r.seit + DAUER < jetzt || Bukkit.getPlayer(r.gastgeber) == null);
        return new ArrayList<>(runden.values());
    }

    public Runde von(UUID gastgeber) {
        offen();
        return runden.get(gastgeber);
    }

    /** In welcher Versammlung ist der Spieler (als Gastgeber oder Mitglied)? */
    public Runde drin(UUID id) {
        for (Runde r : offen()) if (r.mitglieder.contains(id)) return r;
        return null;
    }

    private boolean imSmp(Player p) {
        return arena.core().modes().belongsTo(ModeService.SMP, p.getWorld()) && !arena.istArena(p.getWorld());
    }

    /** Null = ok, sonst Fehlertext */
    public String eroeffnen(Player p, Schwierigkeit d) {
        if (!imSmp(p)) return "Versammlungen gibt es nur im SMP.";
        if (!arena.hatBesiegt(p.getUniqueId()) && !p.hasPermission("kuby.admin"))
            return "Eine Versammlung eröffnen kann, wer Herobrine schon besiegt hat. Beitreten kannst du aber!";
        if (drin(p.getUniqueId()) != null) return "Du bist schon in einer Versammlung.";
        Runde r = new Runde(p.getUniqueId(), d);
        runden.put(p.getUniqueId(), r);
        String text = "<#14FFF7><b>BOSS</b> <dark_gray>▶ <white>" + p.getName() + " <gray>ruft zur Versammlung gegen <#14FFF7>Herobrine</#14FFF7> ("
                + d.bunt() + "<gray>) <click:run_command:'/boss beitreten " + p.getName() + "'><hover:show_text:'<gray>Klick: beitreten'>"
                + "<green><b>[Beitreten]</b></green></hover></click>";
        for (Player o : Bukkit.getOnlinePlayers())
            if (imSmp(o) || o.equals(p)) {
                o.sendMessage(mm.deserialize(text));
                if (!o.equals(p)) o.playSound(o.getLocation(), Sound.BLOCK_BELL_USE, 0.6f, 0.8f);
            }
        return null;
    }

    public String beitreten(Player p, UUID gastgeber) {
        Runde r = von(gastgeber);
        if (r == null) return "Diese Versammlung gibt es nicht mehr.";
        if (!imSmp(p)) return "Beitreten geht nur im SMP.";
        Runde alt = drin(p.getUniqueId());
        if (alt == r) return "Du bist schon dabei.";
        if (alt != null) return "Du bist schon in der Versammlung von " + alt.name() + ".";
        if (r.mitglieder.size() >= MAX) return "Die Versammlung ist voll (" + MAX + ").";
        r.mitglieder.add(p.getUniqueId());
        an(r, "<white>" + p.getName() + " <gray>ist der Versammlung beigetreten <dark_gray>(" + r.mitglieder.size() + "/" + MAX + ")");
        return null;
    }

    /** Verlassen; der Gastgeber löst damit die Versammlung auf. */
    public void verlassen(Player p) {
        Runde r = drin(p.getUniqueId());
        if (r == null) return;
        if (r.gastgeber.equals(p.getUniqueId())) {
            an(r, "<gray>Die Versammlung von " + r.name() + " wurde aufgelöst.");
            runden.remove(r.gastgeber);
        } else {
            r.mitglieder.remove(p.getUniqueId());
            an(r, "<white>" + p.getName() + " <gray>hat die Versammlung verlassen.");
            p.sendMessage(mm.deserialize("<#14FFF7><b>BOSS</b> <dark_gray>▶ <gray>Du hast die Versammlung verlassen."));
        }
    }

    /** Gastgeber startet: alle Mitglieder, die im SMP online sind, kommen mit. */
    public String starten(Player p) {
        Runde r = von(p.getUniqueId());
        if (r == null) return "Du hast keine offene Versammlung.";
        if (arena.kampf() != null) return "Herobrine kämpft gerade schon gegen andere Spieler.";
        List<Player> rein = new ArrayList<>();
        for (UUID id : r.mitglieder) {
            Player m = Bukkit.getPlayer(id);
            if (m != null && imSmp(m) && !m.isDead()) rein.add(m);
        }
        if (rein.isEmpty()) return "Niemand aus der Versammlung ist im SMP.";
        for (Player m : rein) {
            m.playSound(m.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 0.8f, 0.6f);
            BossArena.ominoes(m);
        }
        String err = arena.starte(rein, r.stufe);
        if (err == null) runden.remove(r.gastgeber);
        return err;
    }

    private void an(Runde r, String text) {
        for (UUID id : r.mitglieder) {
            Player m = Bukkit.getPlayer(id);
            if (m != null) m.sendMessage(mm.deserialize("<#14FFF7><b>BOSS</b> <dark_gray>▶ " + text));
        }
    }
}
