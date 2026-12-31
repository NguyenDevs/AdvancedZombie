package org.nguyendevs.advancedZombie.config;

public final class ArmorPiercingConfig {

    private final boolean enabled;
    private final double chancePercent;
    private final double healthPercent;
    private final double leaveHealth;

    ArmorPiercingConfig(boolean enabled, double chancePercent, double healthPercent, double leaveHealth) {
        this.enabled = enabled;
        this.chancePercent = chancePercent;
        this.healthPercent = healthPercent;
        this.leaveHealth = leaveHealth;
    }

    public boolean enabled() {
        return enabled;
    }

    public double chancePercent() {
        return chancePercent;
    }

    public double healthPercent() {
        return healthPercent;
    }

    public double leaveHealth() {
        return leaveHealth;
    }
}
