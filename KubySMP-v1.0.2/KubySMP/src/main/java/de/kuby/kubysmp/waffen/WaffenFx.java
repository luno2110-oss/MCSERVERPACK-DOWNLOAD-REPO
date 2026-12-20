package de.kuby.kubysmp.waffen;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.FallingBlock;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Partikel und Block-Effekte der legendären Waffen. Blöcke fliegen nur als Bild, die Welt bleibt heil (kein Griefing). */
final class WaffenFx {

    static final Color BLUT = Color.fromRGB(0x6A000C);
    static final Color DUNKELROT = Color.fromRGB(0x3A0006);
    static final Color SCHWARZ = Color.fromRGB(0x120204);
    static final Color ROT = Color.fromRGB(0xE01E2E);
    static final Color GOLD = Color.fromRGB(0xFFC83A);
    static final Color HELLROT = Color.fromRGB(0xFF7A6A);
    static final Color HELLGOLD = Color.fromRGB(0xFFF0A0);
    static final Color DONNER = Color.fromRGB(0x7FC8FF);
    static final Color ORANGE = Color.fromRGB(0xFF8A2A);

    private final Waffen w;

    WaffenFx(Waffen w) {
        this.w = w;
    }

    static void dust(Location l, Color c, float size, int n, double spread) {
        l.getWorld().spawnParticle(Particle.DUST, l, n, spread, spread, spread, 0, new Particle.DustOptions(c, size), true);
    }

    static void p(Location l, Particle part, int n, double spread, double speed) {
        l.getWorld().spawnParticle(part, l, n, spread, spread, spread, speed, null, true);
    }

    /**
     * Punkte eines Klingen-Bogens vor dem Spieler: Winkel von -halb bis +halb (Grad), Abstand von innen bis außen
     * (Klingenlänge). Kippung = Neigung des Bogens (0 waagerecht).
     */
    static List<Location> bogen(Location eye, double halb, double innen, double aussen, double kipp, int schritte) {
        List<Location> out = new ArrayList<>();
        Vector dir = eye.getDirection().normalize();
        Vector right = dir.clone().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() < 1e-4) right = new Vector(1, 0, 0);
        right.normalize();
        Vector up = right.clone().crossProduct(dir).normalize();
        for (int i = 0; i <= schritte; i++) {
            double a = Math.toRadians(-halb + 2 * halb * i / schritte);
            Vector arm = dir.clone().multiply(Math.cos(a)).add(right.clone().multiply(Math.sin(a)));
            arm.add(up.clone().multiply(Math.sin(a) * Math.tan(Math.toRadians(kipp))));
            arm.normalize();
            for (double r = innen; r <= aussen + 1e-6; r += 0.55) out.add(eye.clone().add(arm.clone().multiply(r)));
        }
        return out;
    }

    /** Dunkle Schwung-Spur (Schwarz, Blutrot, Rauch und ein paar Flammen). */
    static void dunkleSpur(Location l, boolean dicht) {
        dust(l, BLUT, 1.7f, 1, 0.04);
        dust(l, SCHWARZ, 1.3f, 1, 0.08);
        if (dicht || ThreadLocalRandom.current().nextInt(3) == 0) p(l, Particle.SMOKE, 1, 0.05, 0.01);
        if (ThreadLocalRandom.current().nextInt(6) == 0) p(l, Particle.FLAME, 1, 0.03, 0.005);
        if (ThreadLocalRandom.current().nextInt(10) == 0) p(l, Particle.LARGE_SMOKE, 1, 0.05, 0.01);
    }

    /** Ring aus Partikeln. */
    static void ring(Location c, double r, Color col, float size, int punkte) {
        for (int i = 0; i < punkte; i++) {
            double a = Math.PI * 2 * i / punkte;
            dust(c.clone().add(Math.cos(a) * r, 0.1, Math.sin(a) * r), col, size, 1, 0);
        }
    }

    /** Roter Blitz: echter Blitz-Effekt (ohne Schaden und Feuer) und eine rote Säule darin. */
    static void roterBlitz(Location l) {
        l.getWorld().strikeLightningEffect(l);
        for (double y = 0; y < 14; y += 0.5) {
            Location q = l.clone().add(ThreadLocalRandom.current().nextDouble(-0.25, 0.25), y, ThreadLocalRandom.current().nextDouble(-0.25, 0.25));
            dust(q, ROT, 2.2f, 1, 0.05);
            if (((int) (y * 2)) % 3 == 0) dust(q, SCHWARZ, 1.6f, 1, 0.1);
        }
        p(l.clone().add(0, 0.3, 0), Particle.EXPLOSION, 1, 0.2, 0);
    }

    static void goldBlitz(Location l) {
        l.getWorld().strikeLightningEffect(l);
        for (double y = 0; y < 10; y += 0.6) dust(l.clone().add(0, y, 0), DONNER, 1.8f, 1, 0.08);
        p(l.clone().add(0, 0.4, 0), Particle.ELECTRIC_SPARK, 20, 0.6, 0.2);
    }

    /** Blöcke rund um einen Punkt fliegen als Bild weg (der echte Block bleibt liegen). */
    void bloeckeFliegen(Location mitte, double radius, int anzahl, double kraft) {
        World world = mitte.getWorld();
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        for (int i = 0; i < anzahl; i++) {
            double a = rnd.nextDouble(Math.PI * 2), r = rnd.nextDouble(radius);
            Location at = mitte.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            Block b = boden(at);
            if (b == null) continue;
            BlockData data = b.getBlockData();
            FallingBlock fb = world.spawn(b.getLocation().add(0.5, 1.02, 0.5), FallingBlock.class, f -> {
                f.setBlockData(data);
                f.setDropItem(false);
                f.setHurtEntities(false);
                f.setCancelDrop(true);
                f.setPersistent(false);
                f.getPersistentDataContainer().set(w.keyFx, PersistentDataType.BYTE, (byte) 1);
            });
            Vector out = at.toVector().subtract(mitte.toVector());
            if (out.lengthSquared() < 1e-3) out = new Vector(rnd.nextDouble(-1, 1), 0, rnd.nextDouble(-1, 1));
            out.normalize().multiply(kraft * rnd.nextDouble(0.25, 0.6));
            fb.setVelocity(out.setY(kraft * rnd.nextDouble(0.55, 1.0)));
            w.plugin().getServer().getScheduler().runTaskLater(w.plugin(), () -> {
                if (fb.isValid()) fb.remove();
            }, 60L);
            world.spawnParticle(Particle.BLOCK, b.getLocation().add(0.5, 1, 0.5), 8, 0.3, 0.1, 0.3, 0, data, true);
        }
    }

    /** Oberster fester Block an dieser Stelle (höchstens 4 Blöcke unter dem Punkt), ohne Kisten und Bedrock. */
    static Block boden(Location at) {
        Block b = at.getBlock();
        for (int i = 0; i < 6 && !b.getType().isSolid(); i++) b = b.getRelative(0, -1, 0);
        for (int i = 0; i < 3 && b.getRelative(0, 1, 0).getType().isSolid(); i++) b = b.getRelative(0, 1, 0);
        Material m = b.getType();
        if (!m.isSolid() || m == Material.BEDROCK || m == Material.BARRIER || b.getState() instanceof org.bukkit.block.TileState)
            return null;
        return b;
    }
}
