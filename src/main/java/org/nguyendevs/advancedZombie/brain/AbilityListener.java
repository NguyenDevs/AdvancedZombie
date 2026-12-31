package org.nguyendevs.advancedZombie.brain;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.nguyendevs.advancedZombie.AdvancedZombie;
import org.nguyendevs.advancedZombie.ability.AbilityContext;
import org.nguyendevs.advancedZombie.ability.AbilityServices;
import org.nguyendevs.advancedZombie.zombie.ZombieProfile;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public final class AbilityListener implements Listener {

    private final AdvancedZombie plugin;
    private final ZombieGoalManager manager;

    public AbilityListener(AdvancedZombie plugin, ZombieGoalManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)) {
            return;
        }
        if (!plugin.config().global().isWorldEnabled(zombie.getWorld().getName())) {
            return;
        }
        if (manager.storedProfile(zombie).isPresent()) {
            return;
        }
        double roll = ThreadLocalRandom.current().nextDouble() * 100.0;
        manager.config().profiles().rollSpawn(roll).ifPresent(profile -> manager.assignProfile(zombie, profile));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        AbilityServices services = manager.services();
        if (event.getEntity() instanceof Zombie victim) {
            Optional<ZombieProfile> profile = manager.activeProfile(victim);
            if (profile.isPresent()) {
                AbilityContext context = manager.context(victim, profile.get());
                manager.abilities().fireDamaged(context, event);
            }
        }
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) {
            return;
        }
        if (byEntity.getDamager() instanceof Zombie attacker
                && byEntity.getEntity() instanceof LivingEntity target) {
            Optional<ZombieProfile> profile = manager.activeProfile(attacker);
            if (profile.isPresent()) {
                AbilityContext context = manager.context(attacker, profile.get());
                manager.abilities().fireAttack(context, target, byEntity);
            }
        } else if (byEntity.getDamager() instanceof LivingEntity) {
            manager.abilities().fireMinionAttack(services, byEntity);
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)) {
            return;
        }
        Optional<ZombieProfile> profile = manager.activeProfile(zombie);
        if (profile.isPresent()) {
            manager.abilities().fireDeath(manager.context(zombie, profile.get()), event);
        }
        manager.clearAbilities(zombie);
    }
}
