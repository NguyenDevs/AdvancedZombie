package org.nguyendevs.advancedZombie.config;

public final class TankyMonstersConfig {

    private final boolean enabled;
    private final double chancePercent;
    private final double damageReductionPercent;

    TankyMonstersConfig(boolean enabled, double chancePercent, double damageReductionPercent) {
        this.enabled = enabled;
        this.chancePercent = chancePercent;
        this.damageReductionPercent = damageReductionPercent;
    }

    public boolean enabled() {
        return enabled;
    }

    public double chancePercent() {
        return chancePercent;
    }

    public double damageReductionPercent() {
        return damageReductionPercent;
    }
}
