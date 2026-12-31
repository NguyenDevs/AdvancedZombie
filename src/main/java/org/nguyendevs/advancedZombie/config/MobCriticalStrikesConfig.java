package org.nguyendevs.advancedZombie.config;

public final class MobCriticalStrikesConfig {

    private final boolean enabled;
    private final double chancePercent;
    private final double damagePercent;

    MobCriticalStrikesConfig(boolean enabled, double chancePercent, double damagePercent) {
        this.enabled = enabled;
        this.chancePercent = chancePercent;
        this.damagePercent = damagePercent;
    }

    public boolean enabled() {
        return enabled;
    }

    public double chancePercent() {
        return chancePercent;
    }

    public double damagePercent() {
        return damagePercent;
    }
}
