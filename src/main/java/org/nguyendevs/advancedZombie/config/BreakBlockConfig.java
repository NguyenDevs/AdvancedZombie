package org.nguyendevs.advancedZombie.config;

import org.bukkit.Material;

import java.util.Map;
import java.util.Set;

public final class BreakBlockConfig {

    private final boolean enabled;
    private final double maxTargetDistance;
    private final boolean dropBlocks;
    private final double hardnessMultiplier;
    private final double speedFactor;
    private final double minTicks;
    private final double breakCostDivisor;
    private final Map<Material, ToolProfile> tools;

    BreakBlockConfig(
            boolean enabled,
            double maxTargetDistance,
            boolean dropBlocks,
            double hardnessMultiplier,
            double speedFactor,
            double minTicks,
            double breakCostDivisor,
            Map<Material, ToolProfile> tools
    ) {
        this.enabled = enabled;
        this.maxTargetDistance = maxTargetDistance;
        this.dropBlocks = dropBlocks;
        this.hardnessMultiplier = hardnessMultiplier;
        this.speedFactor = speedFactor;
        this.minTicks = minTicks;
        this.breakCostDivisor = breakCostDivisor;
        this.tools = Map.copyOf(tools);
    }

    public boolean enabled() {
        return enabled;
    }

    public double maxTargetDistance() {
        return maxTargetDistance;
    }

    public boolean dropBlocks() {
        return dropBlocks;
    }

    public double hardnessMultiplier() {
        return hardnessMultiplier;
    }

    public double speedFactor() {
        return speedFactor;
    }

    public double minTicks() {
        return minTicks;
    }

    public double breakCostDivisor() {
        return breakCostDivisor;
    }

    public ToolProfile toolProfile(Material material) {
        return tools.get(material);
    }

    public Set<Material> toolMaterials() {
        return tools.keySet();
    }

    public double breakTicks(ToolProfile tool, Material block) {
        return breakTicks(tool, block.getHardness());
    }

    public double breakTicks(ToolProfile tool, double hardness) {
        double raw = hardness * hardnessMultiplier * 20.0 / tool.speed() * speedFactor;
        return Math.max(minTicks, raw);
    }
}
