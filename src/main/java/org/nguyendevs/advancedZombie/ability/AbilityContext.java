package org.nguyendevs.advancedZombie.ability;

import org.bukkit.entity.Zombie;
import org.nguyendevs.advancedZombie.config.ConfigBundle;
import org.nguyendevs.advancedZombie.protection.ProtectionHook;

public final class AbilityContext {

    private final AbilityServices services;
    private final Zombie zombie;

    public AbilityContext(AbilityServices services, Zombie zombie) {
        this.services = services;
        this.zombie = zombie;
    }

    public AbilityServices services() {
        return services;
    }

    public ConfigBundle config() {
        return services.config();
    }

    public ProtectionHook protection() {
        return services.protection();
    }

    public int currentTick() {
        return services.currentTick();
    }

    public Zombie zombie() {
        return zombie;
    }
}
