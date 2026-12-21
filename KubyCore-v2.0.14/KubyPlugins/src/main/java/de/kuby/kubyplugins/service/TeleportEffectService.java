package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Teleport-Effekte (Kosmetik vom Typ TELEPORT). Luca 21.12.2026: „die 3 Sekunden interaktiv ablaufen hören mit einer Art
 * Zahnrad-Klacken und einem positiven Ton. Dabei sollen Partikel als Teleport-Effekt um den Spieler herumfliegen. Jeder
 * Teleport-Effekt soll seine eigene Dichte, Menge, Form und Animation haben.“
 *
 * <p>Während der Wartezeit ruft {@link de.kuby.kubyplugins.util.Teleports} jeden Tick {@link #charge} auf (Partikel in der
 * Form des Effekts plus Klacken, das immer schneller wird), am Ende {@link #chime} (Dur-Akkord) und an Start und Ziel
 * {@link #play} (Abschluss-Explosion in der Form des Effekts). Welche Form ein Effekt hat, folgt aus seinem Partikel, so
 * teilen sich die Varianten aus Shop, Casino und Kisten dieselbe Animation.
 */
public final class TeleportEffectService {

    /** Form und Animation je Effekt (Dichte und Menge stecken in charge/play). */
    public enum Style {
        STANDARD("Steigender Ring", "Ein Ring wandert langsam vom Boden zum Kopf"),
        PORTAL("Doppel-Helix", "Zwei Stränge drehen sich um dich nach oben"),
        FLASH("Blitzschlag", "Blitze zucken um dich herum in den Boden"),
        DRAGON("Drachen-Wellen", "Breite Wellen laufen am Boden nach außen"),
        SOUL("Seelen-Sog", "Drei Arme ziehen sich spiralförmig um dich zusammen"),
        GLOW("Funkelkugel", "Eine Kugel aus Funkeln hüllt dich ein"),
        SPARK("Münzring", "Ein schneller Ring aus Funken kreist um deine Brust");

        public final String shape, description;

        Style(String shape, String description) {
            this.shape = shape;
            this.description = description;
        }
    }

    private final KubyPlugins plugin;

    public TeleportEffectService(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    // ---------- Auswahl ----------

    /** Partikel des gewählten Effekts (sonst teleport.default-particle). */
    public Particle particle(Player p) {
        String id = plugin.cosmetics().activeId(p.getUniqueId(), "TELEPORT");
        if (id != null) {
            CosmeticService.Item it = plugin.cosmetics().find(id);
            if (it != null && it.particle() != null) return it.particle();
        }
        return defaultParticle();
    }

    /** Ohne gewählten Effekt der schlichte Ring, sonst die Form des Effekts. */
    public Style style(Player p) {
        if (plugin.cosmetics().activeId(p.getUniqueId(), "TELEPORT") == null) return Style.STANDARD;
        return styleOf(particle(p));
    }

    public static Style styleOf(Particle pt) {
        if (pt == null) return Style.STANDARD;
        return switch (pt.name()) {
            case "PORTAL", "REVERSE_PORTAL" -> Style.PORTAL;
            case "FLASH" -> Style.FLASH;
            case "DRAGON_BREATH" -> Style.DRAGON;
            case "SOUL", "SOUL_FIRE_FLAME" -> Style.SOUL;
            case "GLOW", "WAX_ON", "WAX_OFF" -> Style.GLOW;
            case "ELECTRIC_SPARK" -> Style.SPARK;
            default -> Style.STANDARD;
        };
    }

    // ---------- Wartezeit ----------

    /**
     * Ein Tick der Wartezeit: Partikel in der Form des Effekts und das Zahnrad-Klacken (erste Sekunde alle 8 Ticks, zweite
     * alle 5, dritte alle 3, die Tonhöhe steigt; volle Sekunden etwas kräftiger).
     */
    public void charge(Player p, Location base, int tick, int total) {
        charge(p, base, tick, total, style(p), particle(p));
        double f = total <= 0 ? 1 : tick / (double) total;
        int every = f < 0.34 ? 8 : f < 0.67 ? 5 : 3;
        if (tick % 20 == 0 && tick > 0) {
            p.playSound(p.getLocation(), Sound.BLOCK_COMPARATOR_CLICK, SoundCategory.MASTER, 0.8f, (float) (0.9 + 0.5 * f));
        } else if (tick % every == 0) {
            p.playSound(p.getLocation(), Sound.BLOCK_TRIPWIRE_CLICK_ON, SoundCategory.MASTER, 0.45f, (float) (1.2 + 0.7 * f));
        }
    }

    /** Nur die Partikel (auch für die Vorschau im Fenster). */
    public void charge(Player p, Location base, int tick, int total, Style s, Particle pt) {
        if (base == null || base.getWorld() == null) return;
        double f = total <= 0 ? 1 : tick / (double) total;
        double t = tick / 20.0;
        switch (s) {
            case STANDARD -> {
                // dünn: ein Ring alle 2 Ticks, 12 Punkte, wandert gleichmäßig nach oben
                if (tick % 2 != 0) return;
                ring(base, 0.1 + 1.9 * f, 0.7, 12, t * 1.5, pt);
            }
            case PORTAL -> {
                // mittel: zwei gegenläufige Punkte je Tick, Höhe läuft im Kreis, Radius 0.8
                for (int strand = 0; strand < 2; strand++) {
                    double a = t * 6 + strand * Math.PI;
                    for (int k = 0; k < 3; k++) {
                        double y = ((tick + k * 3) % 30) / 30.0 * 2.2;
                        dot(base, Math.cos(a - k * 0.35) * 0.8, y, Math.sin(a - k * 0.35) * 0.8, k == 0 ? Particle.REVERSE_PORTAL : pt);
                    }
                }
            }
            case FLASH -> {
                // stoßweise: alle 6 Ticks ein Zickzack-Blitz von 3 Blöcken Höhe in den Boden, sonst nur Knistern
                ThreadLocalRandom r = ThreadLocalRandom.current();
                if (tick % 6 == 0) {
                    double a = r.nextDouble(Math.PI * 2), rad = 1.1 + r.nextDouble(0.4);
                    double x = Math.cos(a) * rad, z = Math.sin(a) * rad;
                    for (double y = 3.0; y >= 0; y -= 0.25) {
                        x += r.nextDouble(-0.18, 0.18);
                        z += r.nextDouble(-0.18, 0.18);
                        dot(base, x, y, z, y > 0.3 ? Particle.END_ROD : Particle.ELECTRIC_SPARK);
                    }
                } else if (r.nextInt(3) == 0) {
                    dot(base, r.nextDouble(-1, 1), r.nextDouble(0, 2), r.nextDouble(-1, 1), Particle.ELECTRIC_SPARK);
                }
            }
            case DRAGON -> {
                // dicht und breit: alle 4 Ticks eine neue Welle, jede wächst 10 Ticks von 0.3 auf 1.8 (24 Punkte)
                for (int wave = 0; wave < 3; wave++) {
                    int age = (tick - wave * 4) % 12;
                    if (age < 0 || age > 10 || tick - wave * 4 < 0) continue;
                    ring(base, 0.08, 0.3 + age * 0.15, 24, age * 0.1, pt);
                }
            }
            case SOUL -> {
                // Sog: drei Arme, der Radius schrumpft von 1.7 auf 0.35, die Arme steigen mit
                double rad = 1.7 - 1.35 * f;
                for (int arm = 0; arm < 3; arm++) {
                    double a = t * 4 + arm * (Math.PI * 2 / 3);
                    double y = 0.2 + 1.6 * f + 0.25 * Math.sin(t * 5 + arm);
                    dot(base, Math.cos(a) * rad, y, Math.sin(a) * rad, Particle.SOUL_FIRE_FLAME);
                    if (tick % 4 == arm) dot(base, Math.cos(a) * rad, y, Math.sin(a) * rad, pt);
                }
            }
            case GLOW -> {
                // locker verteilt: 3 Funkel je Tick auf einer Kugelschale um die Brust, die Kugel zieht sich leicht zusammen
                ThreadLocalRandom r = ThreadLocalRandom.current();
                double rad = 1.4 - 0.4 * f;
                for (int k = 0; k < 3; k++) {
                    double u = r.nextDouble(-1, 1), a = r.nextDouble(Math.PI * 2), s2 = Math.sqrt(1 - u * u);
                    dot(base, Math.cos(a) * s2 * rad, 1.0 + u * rad, Math.sin(a) * s2 * rad, k == 0 ? Particle.WAX_ON : pt);
                }
            }
            case SPARK -> {
                // schnell: 6 Punkte kreisen auf Brusthöhe, jeder mit kurzem Schweif; je näher der Teleport, desto schneller
                double speed = 5 + 9 * f;
                for (int k = 0; k < 6; k++) {
                    double a = t * speed + k * (Math.PI / 3);
                    dot(base, Math.cos(a), 1.1, Math.sin(a), pt);
                    dot(base, Math.cos(a - 0.25) * 0.97, 1.1, Math.sin(a - 0.25) * 0.97, Particle.WAX_OFF);
                }
            }
        }
    }

    /** Positiver Abschluss nach der Wartezeit: kurzer Dur-Akkord. */
    public void chime(Player p) {
        Location l = p.getLocation();
        p.playSound(l, Sound.BLOCK_NOTE_BLOCK_CHIME, SoundCategory.MASTER, 0.7f, 1.0f);
        p.playSound(l, Sound.BLOCK_NOTE_BLOCK_CHIME, SoundCategory.MASTER, 0.55f, 1.26f);
        p.playSound(l, Sound.BLOCK_NOTE_BLOCK_CHIME, SoundCategory.MASTER, 0.5f, 1.5f);
        p.playSound(l, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.MASTER, 0.8f, 1.2f);
    }

    /** Abgebrochen (bewegt, Kampf): tiefer, kurzer Ton. */
    public void cancelSound(Player p) {
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, SoundCategory.MASTER, 0.7f, 0.6f);
    }

    // ---------- Start und Ziel ----------

    /** Abschluss-Explosion an Start und Ziel, in der Form des Effekts. */
    public void play(Player p, Location at) {
        burst(at, style(p), particle(p));
        de.kuby.kubyplugins.util.Sfx.play(plugin, p, de.kuby.kubyplugins.util.Sfx.Kind.TELEPORT);
    }

    public void burst(Location at, Style s, Particle pt) {
        if (at == null || at.getWorld() == null) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        switch (s) {
            case STANDARD -> {
                for (int i = 0; i < 3; i++) ring(at, 0.2 + i * 0.8, 0.8, 16, i, pt);
            }
            case PORTAL -> {
                // senkrechtes Oval wie ein Portal, 36 Punkte
                for (int i = 0; i < 36; i++) {
                    double a = i * Math.PI * 2 / 36;
                    dot(at, Math.cos(a) * 0.8, 1.1 + Math.sin(a) * 1.2, 0, pt);
                }
            }
            case FLASH -> {
                spawn(at.clone().add(0, 1, 0), Particle.FLASH, 1, 0, 0, 0, 0);
                spawn(at.clone().add(0, 1, 0), Particle.END_ROD, 40, 0.1, 0.1, 0.1, 0.25);
            }
            case DRAGON -> spawn(at.clone().add(0, 0.2, 0), pt, 70, 1.4, 0.1, 1.4, 0.02);
            case SOUL -> {
                for (double y = 0; y < 2.6; y += 0.15) dot(at, 0, y, 0, Particle.SOUL_FIRE_FLAME);
                spawn(at.clone().add(0, 1, 0), pt, 20, 0.4, 0.8, 0.4, 0.03);
            }
            case GLOW -> {
                for (int i = 0; i < 50; i++) {
                    double u = r.nextDouble(-1, 1), a = r.nextDouble(Math.PI * 2), s2 = Math.sqrt(1 - u * u);
                    dot(at, Math.cos(a) * s2 * 1.2, 1.0 + u * 1.2, Math.sin(a) * s2 * 1.2, i % 5 == 0 ? Particle.WAX_ON : pt);
                }
            }
            case SPARK -> {
                // Fontäne nach oben
                spawn(at.clone().add(0, 0.5, 0), pt, 35, 0.15, 0.6, 0.15, 0.25);
                ring(at, 0.1, 1.0, 12, 0, Particle.WAX_OFF);
            }
        }
    }

    // ---------- Zeichnen ----------

    private void ring(Location base, double y, double radius, int n, double turn, Particle pt) {
        for (int i = 0; i < n; i++) {
            double a = turn + i * Math.PI * 2 / n;
            dot(base, Math.cos(a) * radius, y, Math.sin(a) * radius, pt);
        }
    }

    private void dot(Location base, double x, double y, double z, Particle pt) {
        spawn(base.clone().add(x, y, z), pt, 1, 0, 0, 0, 0);
    }

    /** Partikel mit passenden Zusatzdaten (Farbe, Stärke); Partikel mit unbekannten Daten werden übersprungen. */
    private void spawn(Location at, Particle pt, int count, double dx, double dy, double dz, double speed) {
        Class<?> type = pt.getDataType();
        Object data;
        if (type == Void.class) data = null;
        else if (type == Float.class) data = 1.0f;
        else if (type == Color.class) data = Color.WHITE;
        else if (type == Integer.class) data = 0;
        else if (type == Particle.DustOptions.class) data = new Particle.DustOptions(Color.WHITE, 1f);
        else return;
        try {
            de.kuby.kubyplugins.util.Fx.particle(plugin, at, pt, count, dx, dy, dz, speed, data);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private Particle defaultParticle() {
        try {
            return Particle.valueOf(plugin.getConfig().getString("teleport.default-particle", "PORTAL").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return Particle.PORTAL;
        }
    }
}
