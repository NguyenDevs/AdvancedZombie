package org.nguyendevs.advancedZombie.ability;

import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.nguyendevs.advancedZombie.config.PluginConfig;
import org.nguyendevs.advancedZombie.config.ToolProfile;
import org.nguyendevs.advancedZombie.protection.ProtectionHook;

import java.util.function.IntSupplier;

public final class AbilityContext {

    private final Zombie zombie;
    private final PluginConfig config;
    private final ToolProfile tool;
    private final ItemStack toolStack;
    private final ProtectionHook protection;
    private final IntSupplier currentTick;

    public AbilityContext(
            Zombie zombie,
            PluginConfig config,
            ToolProfile tool,
            ItemStack toolStack,
            ProtectionHook protection,
            IntSupplier currentTick
    ) {
        this.zombie = zombie;
        this.config = config;
        this.tool = tool;
        this.toolStack = toolStack;
        this.protection = protection;
        this.currentTick = currentTick;
    }

    public Zombie zombie() {
        return zombie;
    }

    public PluginConfig config() {
        return config;
    }

    public ToolProfile tool() {
        return tool;
    }

    public ItemStack toolStack() {
        return toolStack;
    }

    public ProtectionHook protection() {
        return protection;
    }

    public IntSupplier currentTick() {
        return currentTick;
    }
}
