package org.nguyendevs.advancedZombie.protection;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.event.entity.EntityChangeBlockEvent;

public final class EntityChangeBlockProtection implements ProtectionHook {

    @Override
    public boolean allowBreak(Block block, Entity entity) {
        EntityChangeBlockEvent event = new EntityChangeBlockEvent(
                entity, block, Material.AIR.createBlockData());
        return event.callEvent();
    }
}
