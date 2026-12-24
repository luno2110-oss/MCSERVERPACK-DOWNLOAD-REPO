package de.kuby.kubysmp.bank;

import de.kuby.kubyplugins.util.Msg;
import de.kuby.kubysmp.KubySMP;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.profile.PlayerTextures;

/**
 * Bankier im SMP: Figur mit dem Bankier-Skin aus dem Pack, Rechtsklick öffnet die Bank. Setzen und entfernen mit
 * /kp smpbank bankier und /kp smpbank entfernen. Eigene Markierung, damit er nichts mit dem Bankier in Survival zu tun hat.
 */
public final class BankNpc implements Listener {

    private final NamespacedKey npcKey, signKey;
    private final BankMenus menus;

    public BankNpc(KubySMP addon, BankMenus menus) {
        this.npcKey = new NamespacedKey(addon, "smp_bankier");
        this.signKey = new NamespacedKey(addon, "smp_bankier_schild");
        this.menus = menus;
    }

    /** /kp smpbank bankier | entfernen */
    public void admin(Player p, String[] args) {
        if (!p.hasPermission("kuby.admin")) {
            Msg.send(p, "<red>Nur Admins.");
            return;
        }
        String sub = args.length == 0 ? "" : args[args.length - 1].toLowerCase(java.util.Locale.ROOT);
        if (sub.equals("bankier")) {
            spawn(p.getLocation());
            Msg.send(p, "<green>Bankier steht. <gray>Weg damit: <white>/kp smpbank entfernen <gray>(im Umkreis von 5 Blöcken)");
        } else if (sub.equals("entfernen")) {
            Msg.send(p, "<gray>Entfernte Bankiers: <white>" + remove(p.getLocation(), 5));
        } else Msg.send(p, "<gray>/kp smpbank bankier | entfernen");
    }

    private void spawn(Location at) {
        Location loc = at.clone();
        loc.setPitch(0);
        Entity npc = loc.getWorld().spawn(loc, Mannequin.class, m -> {
            m.setProfile(ResolvableProfile.resolvableProfile().name("Bankier")
                    .skinPatch(sp -> sp.body(Key.key("kuby", "entity/survival/bankier")).model(PlayerTextures.SkinModel.CLASSIC)).build());
            m.setImmovable(true);
            m.setDescription(null);
            m.setAI(false);
            m.setInvulnerable(true);
            m.setSilent(true);
            m.setCollidable(false);
            m.setPersistent(true);
            m.setRemoveWhenFarAway(false);
            m.setCustomNameVisible(false);
            m.getPersistentDataContainer().set(npcKey, PersistentDataType.BYTE, (byte) 1);
        });
        Location top = loc.clone().add(0, 2.15, 0);
        top.setYaw(0);
        top.getWorld().spawn(top, TextDisplay.class, d -> {
            d.text(Msg.parse("<#F2C84A><b>BANKIER</b></#F2C84A>\n<gray>Rechtsklick · Bank und Konten"));
            d.setBillboard(Display.Billboard.VERTICAL);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setShadowed(true);
            d.setPersistent(true);
            d.getPersistentDataContainer().set(signKey, PersistentDataType.STRING, npc.getUniqueId().toString());
        });
    }

    private int remove(Location l, double radius) {
        int n = 0;
        for (Mannequin m : l.getWorld().getNearbyEntitiesByType(Mannequin.class, l, radius)) {
            if (!is(m)) continue;
            String own = m.getUniqueId().toString();
            for (TextDisplay d : m.getWorld().getNearbyEntitiesByType(TextDisplay.class, m.getLocation(), 4)) {
                if (own.equals(d.getPersistentDataContainer().get(signKey, PersistentDataType.STRING))) d.remove();
            }
            m.remove();
            n++;
        }
        return n;
    }

    private boolean is(Entity e) {
        return e.getPersistentDataContainer().has(npcKey, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onClick(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || !is(e.getRightClicked())) return;
        e.setCancelled(true);
        menus.open(e.getPlayer());
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (is(e.getEntity())) e.setCancelled(true);
    }
}
