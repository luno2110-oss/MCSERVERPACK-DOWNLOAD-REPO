package de.kuby.kubysmp.listener;

import de.kuby.kubysmp.service.SkillService;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.Material;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

/** Stats (SMP): Wirkung beim Betreten und Weltwechsel setzen, Hunger-Vorrat, Bluten (Schwertmeister), Bogenschütze. */
public final class SkillListener implements Listener {

    private final SkillService skills;

    public SkillListener(SkillService skills) {
        this.skills = skills;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        skills.apply(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        skills.apply(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        skills.apply(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        skills.forget(e.getPlayer().getUniqueId());
        skills.stopBleeding(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        if (skills.active(e.getEntity())) skills.onDeath(e.getEntity().getUniqueId());
    }

    /** HIGH: nach dem Kern (der z. B. am Spawn den Hunger festhält), damit ein abgebrochener Wechsel nichts verbraucht. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player p) || !skills.active(p)) return;
        if (skills.reserveMax(p.getUniqueId()) <= 0) return;
        int old = p.getFoodLevel(), now = e.getFoodLevel();
        ItemStack item = e.getItem();
        if (item != null) {
            // Essen: was über die volle Leiste geht, kommt in den Vorrat
            int target = now;
            FoodProperties fp = item.getData(DataComponentTypes.FOOD);
            if (fp != null) target = Math.max(target, old + fp.nutrition());
            if (target > 20) skills.onOverflow(p, target - 20);
            return;
        }
        if (now < old) e.setFoodLevel(skills.onHungerDrop(p, old, now));
    }

    /** Schwertmeister: ein Schwerttreffer (kein Schwung-Nebentreffer) lässt Spieler und Mobs bluten. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (!(e.getDamager() instanceof Player p) || !(e.getEntity() instanceof LivingEntity target)) return;
        if (target instanceof ArmorStand || target.isDead()) return;
        Material hand = p.getInventory().getItemInMainHand().getType();
        if (!hand.name().endsWith("_SWORD")) return;
        skills.bleed(p, target);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAnyDeath(EntityDeathEvent e) {
        skills.stopBleeding(e.getEntity().getUniqueId());
    }

    /**
     * Bogenschütze: schneller voll gespannt (die Spannkraft zählt mehr), Pfeile fliegen weiter und treffen härter.
     * Der Schaden eines Pfeils wächst in Minecraft mit seinem Tempo, darum wird der Grundschaden um die Reichweite
     * wieder geteilt, damit nur der Schaden-Bonus zählt.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent e) {
        if (!(e.getEntity() instanceof Player p) || !(e.getProjectile() instanceof AbstractArrow arrow)) return;
        if (e.getBow() == null || e.getBow().getType() != Material.BOW || !skills.active(p)) return;
        if (skills.level(p.getUniqueId(), de.kuby.kubysmp.service.SkillService.Skill.BOGEN) <= 0) return;
        double force = Math.max(0.05, e.getForce());
        double power = Math.min(1.0, force * skills.bowDraw(p));
        double range = skills.bowRange(p);
        arrow.setVelocity(arrow.getVelocity().multiply(power / force * range));
        arrow.setDamage(arrow.getDamage() * skills.bowDamage(p) / range);
        if (power >= 1.0) arrow.setCritical(true);
    }
}
