package org.nguyendevs.advancedZombie.brain;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.nguyendevs.advancedZombie.AdvancedZombie;

public final class ZombieListener implements Listener {

    private final AdvancedZombie plugin;
    private final ZombieGoalManager manager;

    public ZombieListener(AdvancedZombie plugin, ZombieGoalManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler
    public void onAddToWorld(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie)) {
            return;
        }
        if (!plugin.isEnabled()) {
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (plugin.isEnabled() && zombie.isValid()) {
                manager.attachIfCandidate(zombie);
            }
        });
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (event.getEntity() instanceof Zombie zombie) {
            manager.forceCancel(zombie);
        }
    }

    @EventHandler
    public void onRemoveFromWorld(EntityRemoveFromWorldEvent event) {
        if (event.getEntity() instanceof Zombie zombie) {
            manager.forget(zombie);
        }
    }

    @EventHandler
    public void onEntitiesUnload(EntitiesUnloadEvent event) {
        for (org.bukkit.entity.Entity entity : event.getEntities()) {
            if (entity instanceof Zombie zombie) {
                manager.forget(zombie);
            }
        }
    }
}
