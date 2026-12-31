package org.nguyendevs.advancedZombie.config;

public final class UndeadRageConfig {

    private final boolean enabled;
    private final double durationSeconds;
    private final double damageBonusPercent;
    private final double speedBonusPercent;

    UndeadRageConfig(boolean enabled, double durationSeconds, double damageBonusPercent, double speedBonusPercent) {
        this.enabled = enabled;
        this.durationSeconds = durationSeconds;
        this.damageBonusPercent = damageBonusPercent;
        this.speedBonusPercent = speedBonusPercent;
    }

    public boolean enabled() {
        return enabled;
    }

    public double durationSeconds() {
        return durationSeconds;
    }

    public double damageBonusPercent() {
        return damageBonusPercent;
    }

    public double speedBonusPercent() {
        return speedBonusPercent;
    }
}
