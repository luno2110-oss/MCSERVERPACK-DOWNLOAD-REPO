package de.kuby.kubysmp.listener;

import de.kuby.kubysmp.service.SkillService;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.entity.Player;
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

/** Stats (SMP): Wirkung beim Betreten und Weltwechsel setzen, Hunger-Vorrat der Ausdauer. */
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
}
