package org.nguyendevs.advancedZombie.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ConfigLoader {

    private ConfigLoader() {
    }

    public static PluginConfig load(FileConfiguration config) {
        boolean enabled = requireBoolean(config, "enabled", "enabled");

        List<String> worldList = requireStringList(config, "enabled-worlds", "enabled-worlds");
        Set<String> worlds = new HashSet<>();
        boolean allWorlds = false;
        for (String world : worldList) {
            if (world.isEmpty()) {
                throw new ConfigException("enabled-worlds: world name cannot be empty");
            }
            if (world.equals("*")) {
                allWorlds = true;
            } else {
                worlds.add(world);
            }
        }

        ConfigurationSection breakSection = requireSection(config, "break", "break");
        double maxTargetDistance = positiveDouble(breakSection, "max-target-distance", "break.max-target-distance");
        int maxNodes = positiveInt(breakSection, "max-nodes", "break.max-nodes");
        int plansPerTick = positiveInt(breakSection, "plans-per-tick", "break.plans-per-tick");
        int replanTicks = positiveInt(breakSection, "replan-ticks", "break.replan-ticks");
        int walkTimeoutTicks = positiveInt(breakSection, "walk-timeout-ticks", "break.walk-timeout-ticks");
        boolean dropBlocks = requireBoolean(breakSection, "drop-blocks", "break.drop-blocks");
        double hardnessMultiplier = positiveDouble(breakSection, "hardness-multiplier", "break.hardness-multiplier");
        double speedFactor = positiveDouble(breakSection, "speed-factor", "break.speed-factor");
        double minTicks = positiveDouble(breakSection, "min-ticks", "break.min-ticks");
        double breakCostDivisor = positiveDouble(breakSection, "break-cost-divisor", "break.break-cost-divisor");

        EnumMap<ToolCategory, EnumSet<Material>> categoryBlocks = new EnumMap<>(ToolCategory.class);
        for (ToolCategory category : ToolCategory.values()) {
            String path = category.blocksKey();
            categoryBlocks.put(category, parseMaterials(breakSection, path, "break." + path));
        }

        ConfigurationSection speedsSection = requireSection(breakSection, "tool-speeds", "break.tool-speeds");
        Map<String, Double> speeds = new HashMap<>();
        for (String key : speedsSection.getKeys(false)) {
            String fullPath = "break.tool-speeds." + key;
            double speed = positiveDouble(speedsSection, key, fullPath);
            speeds.put(key.toUpperCase(Locale.ROOT), speed);
        }

        List<String> allowedToolNames = requireStringList(breakSection, "allowed-tools", "break.allowed-tools");
        Map<Material, ToolProfile> tools = new EnumMap<>(Material.class);
        for (String rawName : allowedToolNames) {
            String name = rawName.trim().toUpperCase(Locale.ROOT);
            Material material = Material.matchMaterial(name);
            if (material == null || !material.isItem()) {
                throw new ConfigException("break.allowed-tools: unknown tool material '" + rawName + "'");
            }
            if (tools.containsKey(material)) {
                throw new ConfigException("break.allowed-tools: duplicate tool '" + rawName + "'");
            }
            ToolCategory category = ToolCategory.of(material);
            if (category == null) {
                throw new ConfigException("break.allowed-tools: '" + rawName
                        + "' is not a pickaxe, shovel or axe");
            }
            String tier = category.tierOf(material);
            Double speed = speeds.get(material.name());
            if (speed == null) {
                speed = speeds.get(tier);
            }
            if (speed == null) {
                throw new ConfigException("break.tool-speeds: no speed configured for tool '" + material.name()
                        + "' (tier '" + tier + "')");
            }
            tools.put(material, new ToolProfile(
                    material, category, speed, categoryBlocks.get(category)));
        }

        return new PluginConfig(
                enabled,
                worlds,
                allWorlds,
                maxTargetDistance,
                maxNodes,
                plansPerTick,
                replanTicks,
                walkTimeoutTicks,
                dropBlocks,
                hardnessMultiplier,
                speedFactor,
                minTicks,
                breakCostDivisor,
                tools
        );
    }

    private static ConfigurationSection requireSection(
            ConfigurationSection parent, String key, String displayPath
    ) {
        ConfigurationSection section = parent.getConfigurationSection(key);
        if (section == null) {
            Object raw = parent.get(key);
            if (raw == null) {
                throw new ConfigException(displayPath + ": missing required section");
            }
            throw new ConfigException(displayPath + ": expected a section, got " + describe(raw));
        }
        return section;
    }

    private static boolean requireBoolean(ConfigurationSection section, String key, String displayPath) {
        Object raw = section.get(key);
        if (raw == null) {
            throw new ConfigException(displayPath + ": missing required value");
        }
        if (!(raw instanceof Boolean value)) {
            throw new ConfigException(displayPath + ": expected true/false, got " + describe(raw));
        }
        return value;
    }

    private static double requireNumber(ConfigurationSection section, String key, String displayPath) {
        Object raw = section.get(key);
        if (raw == null) {
            throw new ConfigException(displayPath + ": missing required value");
        }
        if (!(raw instanceof Number number)) {
            throw new ConfigException(displayPath + ": expected a number, got " + describe(raw));
        }
        double value = number.doubleValue();
        if (!Double.isFinite(value)) {
            throw new ConfigException(displayPath + ": expected a finite number");
        }
        return value;
    }

    private static double positiveDouble(ConfigurationSection section, String key, String displayPath) {
        double value = requireNumber(section, key, displayPath);
        if (value <= 0.0) {
            throw new ConfigException(displayPath + ": expected a number greater than 0, got " + value);
        }
        return value;
    }

    private static int positiveInt(ConfigurationSection section, String key, String displayPath) {
        double value = requireNumber(section, key, displayPath);
        if (value != Math.rint(value) || value > Integer.MAX_VALUE || value < 1.0) {
            throw new ConfigException(displayPath + ": expected a positive integer, got " + value);
        }
        return (int) value;
    }

    private static List<String> requireStringList(
            ConfigurationSection section, String key, String displayPath
    ) {
        Object raw = section.get(key);
        if (raw == null) {
            throw new ConfigException(displayPath + ": missing required list");
        }
        if (!(raw instanceof List<?> list)) {
            throw new ConfigException(displayPath + ": expected a list of strings, got " + describe(raw));
        }
        java.util.ArrayList<String> result = new java.util.ArrayList<>(list.size());
        for (Object item : list) {
            if (!(item instanceof String string)) {
                throw new ConfigException(displayPath + ": expected string entries, got " + describe(item));
            }
            result.add(string.trim());
        }
        return result;
    }

    private static EnumSet<Material> parseMaterials(
            ConfigurationSection section, String key, String displayPath
    ) {
        List<String> names = requireStringList(section, key, displayPath);
        EnumSet<Material> materials = EnumSet.noneOf(Material.class);
        for (String rawName : names) {
            String name = rawName.toUpperCase(Locale.ROOT);
            Material material = Material.matchMaterial(name);
            if (material == null || !material.isBlock()) {
                throw new ConfigException(displayPath + ": unknown block material '" + rawName + "'");
            }
            if (!materials.add(material)) {
                throw new ConfigException(displayPath + ": duplicate block material '" + rawName + "'");
            }
        }
        return materials;
    }

    private static String describe(Object value) {
        if (value == null) {
            return "null";
        }
        return value.getClass().getSimpleName() + " (" + value + ")";
    }
}
