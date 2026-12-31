package org.nguyendevs.advancedZombie.brain;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.nguyendevs.advancedZombie.AdvancedZombie;
import org.nguyendevs.advancedZombie.ability.AbilityContext;
import org.nguyendevs.advancedZombie.ability.AbilityServices;

public final class AbilityListener implements Listener {

    private final AdvancedZombie plugin;
    private final ZombieGoalManager manager;

    public AbilityListener(AdvancedZombie plugin, ZombieGoalManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        AbilityServices services = manager.services();
        if (event.getEntity() instanceof Zombie victim && manager.isActiveZombie(victim)) {
            AbilityContext context = manager.context(victim);
            manager.abilities().fireDamaged(context, event);
        }
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) {
            return;
        }
        if (byEntity.getDamager() instanceof Zombie attacker
                && byEntity.getEntity() instanceof LivingEntity target
                && manager.isActiveZombie(attacker)) {
            AbilityContext context = manager.context(attacker);
            manager.abilities().fireAttack(context, target, byEntity);
        } else if (byEntity.getDamager() instanceof LivingEntity) {
            manager.abilities().fireMinionAttack(services, byEntity);
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)) {
            return;
        }
        if (manager.isWorldEnabled(zombie)) {
            manager.abilities().fireDeath(manager.context(zombie), event);
        }
        manager.clearAbilities(zombie);
    }
}
