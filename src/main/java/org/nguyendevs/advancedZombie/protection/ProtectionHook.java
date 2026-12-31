package org.nguyendevs.advancedZombie.protection;

import org.bukkit.block.Block;
import org.bukkit.entity.Entity;

public interface ProtectionHook {

    boolean allowBreak(Block block, Entity entity);
}
