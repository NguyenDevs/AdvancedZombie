package org.nguyendevs.advancedZombie.config;

public final class TankyMonstersConfig {

    private final boolean enabled;
    private final double damageReductionPercent;

    TankyMonstersConfig(boolean enabled, double damageReductionPercent) {
        this.enabled = enabled;
        this.damageReductionPercent = damageReductionPercent;
    }

    public boolean enabled() {
        return enabled;
    }

    public double damageReductionPercent() {
        return damageReductionPercent;
    }
}
