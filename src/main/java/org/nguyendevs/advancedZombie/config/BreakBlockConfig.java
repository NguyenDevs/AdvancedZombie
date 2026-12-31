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
    private final double breakPathPenalty;
    private final double digShareRadius;
    private final double toolChancePercent;
    private final Map<Material, ToolProfile> tools;
    private final Map<Material, Double> toolChances;

    BreakBlockConfig(
            boolean enabled,
            double maxTargetDistance,
            boolean dropBlocks,
            double hardnessMultiplier,
            double speedFactor,
            double minTicks,
            double breakPathPenalty,
            double digShareRadius,
            double toolChancePercent,
            Map<Material, ToolProfile> tools,
            Map<Material, Double> toolChances
    ) {
        this.enabled = enabled;
        this.maxTargetDistance = maxTargetDistance;
        this.dropBlocks = dropBlocks;
        this.hardnessMultiplier = hardnessMultiplier;
        this.speedFactor = speedFactor;
        this.minTicks = minTicks;
        this.breakPathPenalty = breakPathPenalty;
        this.digShareRadius = digShareRadius;
        this.toolChancePercent = toolChancePercent;
        this.tools = Map.copyOf(tools);
        this.toolChances = Map.copyOf(toolChances);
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

    public double breakPathPenalty() {
        return breakPathPenalty;
    }

    public double digShareRadius() {
        return digShareRadius;
    }

    public double toolChancePercent() {
        return toolChancePercent;
    }

    public ToolProfile toolProfile(Material material) {
        return tools.get(material);
    }

    public Set<Material> toolMaterials() {
        return tools.keySet();
    }

    public Map<Material, Double> toolChances() {
        return toolChances;
    }

    public double breakTicks(ToolProfile tool, Material block) {
        return breakTicks(tool, block.getHardness());
    }

    public double breakTicks(ToolProfile tool, double hardness) {
        return breakTicks(hardness, tool.speed());
    }

    public double breakTicks(double hardness, double speed) {
        double raw = hardness * hardnessMultiplier * 20.0 / speed * speedFactor;
        return Math.max(minTicks, raw);
    }
}
