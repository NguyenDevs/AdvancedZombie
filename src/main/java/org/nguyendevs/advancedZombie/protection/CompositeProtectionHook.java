package org.nguyendevs.advancedZombie.protection;

import org.bukkit.block.Block;
import org.bukkit.entity.Entity;

import java.util.List;

public final class CompositeProtectionHook implements ProtectionHook {

    private final List<ProtectionHook> hooks;

    public CompositeProtectionHook(List<ProtectionHook> hooks) {
        this.hooks = List.copyOf(hooks);
    }

    @Override
    public boolean allowBreak(Block block, Entity entity) {
        for (ProtectionHook hook : hooks) {
            if (!hook.allowBreak(block, entity)) {
                return false;
            }
        }
        return true;
    }
}
