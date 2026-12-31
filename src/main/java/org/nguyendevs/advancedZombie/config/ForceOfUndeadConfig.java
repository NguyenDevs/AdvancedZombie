package org.nguyendevs.advancedZombie.config;

public final class ForceOfUndeadConfig {

    private final boolean enabled;
    private final double damageBonusPercent;

    ForceOfUndeadConfig(boolean enabled, double damageBonusPercent) {
        this.enabled = enabled;
        this.damageBonusPercent = damageBonusPercent;
    }

    public boolean enabled() {
        return enabled;
    }

    public double damageBonusPercent() {
        return damageBonusPercent;
    }
}
