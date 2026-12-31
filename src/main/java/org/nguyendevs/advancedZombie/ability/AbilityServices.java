package org.nguyendevs.advancedZombie.ability;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;
import org.nguyendevs.advancedZombie.config.ConfigBundle;
import org.nguyendevs.advancedZombie.protection.ProtectionHook;

import java.util.function.IntSupplier;

public final class AbilityServices {

    private final Plugin plugin;
    private final ConfigBundle config;
    private final ProtectionHook protection;
    private final IntSupplier currentTick;

    public AbilityServices(Plugin plugin, ConfigBundle config, ProtectionHook protection, IntSupplier currentTick) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
        this.currentTick = currentTick;
    }

    public Plugin plugin() {
        return plugin;
    }

    public ConfigBundle config() {
        return config;
    }

    public ProtectionHook protection() {
        return protection;
    }

    public int currentTick() {
        return currentTick.getAsInt();
    }

    public NamespacedKey key(String key) {
        return new NamespacedKey(plugin, key);
    }
}
