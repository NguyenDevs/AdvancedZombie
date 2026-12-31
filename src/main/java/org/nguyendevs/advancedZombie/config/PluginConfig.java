package org.nguyendevs.advancedZombie.config;

import org.bukkit.Material;

import java.util.Map;
import java.util.Set;

public final class PluginConfig {

    private final boolean enabled;
    private final Set<String> enabledWorlds;
    private final boolean allWorlds;
    private final double maxTargetDistance;
    private final int maxNodes;
    private final int plansPerTick;
    private final int replanTicks;
    private final int walkTimeoutTicks;
    private final boolean dropBlocks;
    private final double hardnessMultiplier;
    private final double speedFactor;
    private final double minTicks;
    private final double breakCostDivisor;
    private final Map<Material, ToolProfile> tools;

    PluginConfig(
            boolean enabled,
            Set<String> enabledWorlds,
            boolean allWorlds,
            double maxTargetDistance,
            int maxNodes,
            int plansPerTick,
            int replanTicks,
            int walkTimeoutTicks,
            boolean dropBlocks,
            double hardnessMultiplier,
            double speedFactor,
            double minTicks,
            double breakCostDivisor,
            Map<Material, ToolProfile> tools
    ) {
        this.enabled = enabled;
        this.enabledWorlds = Set.copyOf(enabledWorlds);
        this.allWorlds = allWorlds;
        this.maxTargetDistance = maxTargetDistance;
        this.maxNodes = maxNodes;
        this.plansPerTick = plansPerTick;
        this.replanTicks = replanTicks;
        this.walkTimeoutTicks = walkTimeoutTicks;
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

    public boolean isWorldEnabled(String worldName) {
        return allWorlds || enabledWorlds.contains(worldName);
    }

    public boolean isActiveFor(String worldName, boolean markedByPdc) {
        return enabled && (markedByPdc || isWorldEnabled(worldName));
    }

    public double maxTargetDistance() {
        return maxTargetDistance;
    }

    public int maxNodes() {
        return maxNodes;
    }

    public int plansPerTick() {
        return plansPerTick;
    }

    public int replanTicks() {
        return replanTicks;
    }

    public int walkTimeoutTicks() {
        return walkTimeoutTicks;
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
