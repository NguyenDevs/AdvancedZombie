package org.nguyendevs.advancedZombie.config;

import org.bukkit.potion.PotionEffectType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SilverfishSummonConfig {

    private final boolean enabled;
    private final double chancePercent;
    private final int minCount;
    private final int maxCount;
    private final double minDebuffDurationSeconds;
    private final double maxDebuffDurationSeconds;
    private final Map<PotionEffectType, Integer> debuffEffects;

    SilverfishSummonConfig(
            boolean enabled,
            double chancePercent,
            int minCount,
            int maxCount,
            double minDebuffDurationSeconds,
            double maxDebuffDurationSeconds,
            Map<PotionEffectType, Integer> debuffEffects
    ) {
        this.enabled = enabled;
        this.chancePercent = chancePercent;
        this.minCount = minCount;
        this.maxCount = maxCount;
        this.minDebuffDurationSeconds = minDebuffDurationSeconds;
        this.maxDebuffDurationSeconds = maxDebuffDurationSeconds;
        this.debuffEffects = Collections.unmodifiableMap(new LinkedHashMap<>(debuffEffects));
    }

    public boolean enabled() {
        return enabled;
    }

    public double chancePercent() {
        return chancePercent;
    }

    public int minCount() {
        return minCount;
    }

    public int maxCount() {
        return maxCount;
    }

    public double minDebuffDurationSeconds() {
        return minDebuffDurationSeconds;
    }

    public double maxDebuffDurationSeconds() {
        return maxDebuffDurationSeconds;
    }

    public Map<PotionEffectType, Integer> debuffEffects() {
        return debuffEffects;
    }
}
