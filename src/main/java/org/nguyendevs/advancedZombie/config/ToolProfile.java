package org.nguyendevs.advancedZombie.config;

import org.bukkit.Material;

import java.util.EnumSet;

public final class ToolProfile {

    private final Material material;
    private final ToolCategory category;
    private final double speed;
    private final EnumSet<Material> blocks;

    ToolProfile(Material material, ToolCategory category, double speed, EnumSet<Material> blocks) {
        this.material = material;
        this.category = category;
        this.speed = speed;
        this.blocks = blocks.clone();
    }

    public Material material() {
        return material;
    }

    public ToolCategory category() {
        return category;
    }

    public double speed() {
        return speed;
    }

    public boolean canBreak(Material block) {
        return blocks.contains(block);
    }

    public EnumSet<Material> blocks() {
        return blocks.clone();
    }
}
