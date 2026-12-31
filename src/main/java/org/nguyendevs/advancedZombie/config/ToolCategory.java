package org.nguyendevs.advancedZombie.config;

import org.bukkit.Material;

public enum ToolCategory {
    PICKAXE("_PICKAXE", "pickaxe-blocks"),
    SHOVEL("_SHOVEL", "shovel-blocks"),
    AXE("_AXE", "axe-blocks");

    private final String suffix;
    private final String blocksKey;

    ToolCategory(String suffix, String blocksKey) {
        this.suffix = suffix;
        this.blocksKey = blocksKey;
    }

    public String suffix() {
        return suffix;
    }

    public String blocksKey() {
        return blocksKey;
    }

    public String tierOf(Material tool) {
        String name = tool.name();
        if (!name.endsWith(suffix)) {
            return null;
        }
        return name.substring(0, name.length() - suffix.length());
    }

    public static ToolCategory of(Material material) {
        for (ToolCategory category : values()) {
            if (material.name().endsWith(category.suffix)) {
                return category;
            }
        }
        return null;
    }
}
