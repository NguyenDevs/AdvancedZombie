package org.nguyendevs.advancedZombie.config;

import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ConfigLoader {

    private ConfigLoader() {
    }

    public static GlobalConfig loadGlobal(FileConfiguration config) {
        boolean updateCheck = requireBoolean(config, "update-check", "update-check");
        boolean debug = requireBoolean(config, "debug", "debug");
        List<String> disabledWorldNames = requireStringList(config, "disabled-worlds", "disabled-worlds");
        Set<String> disabledWorlds = new HashSet<>();
        for (String world : disabledWorldNames) {
            if (world.isEmpty()) {
                throw new ConfigException("disabled-worlds: world name cannot be empty");
            }
            disabledWorlds.add(world);
        }
        ConfigurationSection performance = requireSection(config, "performance", "performance");
        int maxNodes = positiveInt(performance, "max-nodes", "performance.max-nodes");
        int plansPerTick = positiveInt(performance, "plans-per-tick", "performance.plans-per-tick");
        int replanTicks = positiveInt(performance, "replan-ticks", "performance.replan-ticks");
        int replanJitter = nonNegativeInt(performance, "replan-jitter-ticks", "performance.replan-jitter-ticks");
        int postActionReplan = positiveInt(performance, "post-action-replan-ticks", "performance.post-action-replan-ticks");
        int walkTimeout = positiveInt(performance, "walk-timeout-ticks", "performance.walk-timeout-ticks");
        int targetSearch = positiveInt(performance, "target-search-interval-ticks",
                "performance.target-search-interval-ticks");
        ConfigurationSection gui = requireSection(config, "gui", "gui");
        int guiInputTimeout = positiveInt(gui, "input-timeout-seconds", "gui.input-timeout-seconds");
        return new GlobalConfig(
                disabledWorlds,
                updateCheck,
                debug,
                maxNodes,
                plansPerTick,
                replanTicks,
                replanJitter,
                postActionReplan,
                walkTimeout,
                targetSearch,
                guiInputTimeout
        );
    }

    public static BreakBlockConfig loadBreakBlock(FileConfiguration config) {
        boolean enabled = requireBoolean(config, "enabled", "enabled");
        double maxTargetDistance = positiveDouble(config, "max-target-distance", "max-target-distance");
        boolean dropBlocks = requireBoolean(config, "drop-blocks", "drop-blocks");
        double hardnessMultiplier = positiveDouble(config, "hardness-multiplier", "hardness-multiplier");
        double speedFactor = positiveDouble(config, "speed-factor", "speed-factor");
        double minTicks = positiveDouble(config, "min-ticks", "min-ticks");
        double breakPathPenalty = positiveDouble(config, "break-path-penalty", "break-path-penalty");
        double digShareRadius = nonNegativeDouble(config, "dig-share-radius", "dig-share-radius");
        double toolChancePercent = percent(config, "tool-chance-percent", "tool-chance-percent");

        EnumMap<ToolCategory, EnumSet<Material>> categoryBlocks = new EnumMap<>(ToolCategory.class);
        for (ToolCategory category : ToolCategory.values()) {
            String path = category.blocksKey();
            categoryBlocks.put(category, parseMaterials(config, path, path));
        }

        ConfigurationSection speedsSection = requireSection(config, "tool-speeds", "tool-speeds");
        Map<String, Double> speeds = new HashMap<>();
        for (String key : speedsSection.getKeys(false)) {
            double speed = positiveDouble(speedsSection, key, "tool-speeds." + key);
            speeds.put(key.toUpperCase(Locale.ROOT), speed);
        }

        List<String> allowedToolNames = requireStringList(config, "allowed-tools", "allowed-tools");
        Map<Material, ToolProfile> tools = new EnumMap<>(Material.class);
        for (String rawName : allowedToolNames) {
            String name = rawName.trim().toUpperCase(Locale.ROOT);
            Material material = Material.matchMaterial(name);
            if (material == null || !material.isItem()) {
                throw new ConfigException("allowed-tools: unknown tool material '" + rawName + "'");
            }
            if (tools.containsKey(material)) {
                throw new ConfigException("allowed-tools: duplicate tool '" + rawName + "'");
            }
            ToolCategory category = ToolCategory.of(material);
            if (category == null) {
                throw new ConfigException("allowed-tools: '" + rawName
                        + "' is not a pickaxe, shovel or axe");
            }
            String tier = category.tierOf(material);
            Double speed = speeds.get(material.name());
            if (speed == null) {
                speed = speeds.get(tier);
            }
            if (speed == null) {
                throw new ConfigException("tool-speeds: no speed configured for tool '" + material.name()
                        + "' (tier '" + tier + "')");
            }
            tools.put(material, new ToolProfile(material, category, speed, categoryBlocks.get(category)));
        }

        ConfigurationSection chancesSection = requireSection(config, "tool-chances", "tool-chances");
        Map<Material, Double> rawChances = new EnumMap<>(Material.class);
        for (String key : chancesSection.getKeys(false)) {
            double chance = positiveDouble(chancesSection, key, "tool-chances." + key);
            Material material = Material.matchMaterial(key.trim().toUpperCase(Locale.ROOT));
            if (material == null || !material.isItem()) {
                throw new ConfigException("tool-chances: unknown tool material '" + key + "'");
            }
            if (ToolCategory.of(material) == null) {
                throw new ConfigException("tool-chances: '" + key + "' is not a pickaxe, shovel or axe");
            }
            rawChances.put(material, chance);
        }
        Map<Material, Double> toolChances = new EnumMap<>(Material.class);
        for (Material tool : tools.keySet()) {
            Double chance = rawChances.get(tool);
            if (chance != null) {
                toolChances.put(tool, chance);
            }
        }

        return new BreakBlockConfig(
                enabled,
                maxTargetDistance,
                dropBlocks,
                hardnessMultiplier,
                speedFactor,
                minTicks,
                breakPathPenalty,
                digShareRadius,
                toolChancePercent,
                tools,
                toolChances
        );
    }

    public static ZombieAttributesConfig loadZombieAttributes(FileConfiguration config) {
        boolean enabled = requireBoolean(config, "enabled", "enabled");
        ConfigurationSection attributesSection = requireSection(config, "attributes", "attributes");
        Map<Attribute, Double> attributes = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        for (String key : attributesSection.getKeys(false)) {
            Attribute attribute = ZombieAttributesConfig.parseAttribute(key);
            if (attribute == null) {
                throw new ConfigException("attributes: unknown attribute '" + key + "'");
            }
            if (!seen.add(attribute.getKey().toString())) {
                throw new ConfigException("attributes: duplicate attribute '" + key + "'");
            }
            double value = nonNegativeDouble(attributesSection, key, "attributes." + key);
            attributes.put(attribute, value);
        }
        return new ZombieAttributesConfig(enabled, attributes);
    }

    public static UndeadRageConfig loadUndeadRage(FileConfiguration config) {
        boolean enabled = requireBoolean(config, "enabled", "enabled");
        double duration = positiveDouble(config, "duration-seconds", "duration-seconds");
        double damageBonus = nonNegativeDouble(config, "damage-bonus-percent", "damage-bonus-percent");
        double speedBonus = nonNegativeDouble(config, "speed-bonus-percent", "speed-bonus-percent");
        return new UndeadRageConfig(enabled, duration, damageBonus, speedBonus);
    }

    public static ForceOfUndeadConfig loadForceOfUndead(FileConfiguration config) {
        boolean enabled = requireBoolean(config, "enabled", "enabled");
        double bonus = nonNegativeDouble(config, "damage-bonus-percent", "damage-bonus-percent");
        return new ForceOfUndeadConfig(enabled, bonus);
    }

    public static MobCriticalStrikesConfig loadMobCriticalStrikes(FileConfiguration config) {
        boolean enabled = requireBoolean(config, "enabled", "enabled");
        double chance = percent(config, "chance-percent", "chance-percent");
        double damage = nonNegativeDouble(config, "damage-percent", "damage-percent");
        return new MobCriticalStrikesConfig(enabled, chance, damage);
    }

    public static TankyMonstersConfig loadTankyMonsters(FileConfiguration config) {
        boolean enabled = requireBoolean(config, "enabled", "enabled");
        double chance = percent(config, "chance-percent", "chance-percent");
        double reduction = percent(config, "damage-reduction-percent", "damage-reduction-percent");
        return new TankyMonstersConfig(enabled, chance, reduction);
    }

    public static ArmorPiercingConfig loadArmorPiercing(FileConfiguration config) {
        boolean enabled = requireBoolean(config, "enabled", "enabled");
        double chance = percent(config, "chance-percent", "chance-percent");
        double healthPercent = positivePercent(config, "health-percent", "health-percent");
        double leaveHealth = positiveDouble(config, "leave-health", "leave-health");
        return new ArmorPiercingConfig(enabled, chance, healthPercent, leaveHealth);
    }

    public static SilverfishSummonConfig loadSilverfishSummon(FileConfiguration config) {
        boolean enabled = requireBoolean(config, "enabled", "enabled");
        double chance = percent(config, "chance-percent", "chance-percent");
        int minCount = nonNegativeInt(config, "min-count", "min-count");
        int maxCount = nonNegativeInt(config, "max-count", "max-count");
        if (maxCount < minCount) {
            throw new ConfigException("max-count: must be >= min-count (" + minCount + "), got " + maxCount);
        }
        ConfigurationSection parasite = requireSection(config, "parasite", "parasite");
        double parasiteChance = percent(parasite, "chance-percent", "parasite.chance-percent");
        double parasiteMinDuration = positiveDouble(parasite, "min-duration-seconds", "parasite.min-duration-seconds");
        double parasiteMaxDuration = positiveDouble(parasite, "max-duration-seconds", "parasite.max-duration-seconds");
        if (parasiteMaxDuration < parasiteMinDuration) {
            throw new ConfigException("parasite.max-duration-seconds: must be >= parasite.min-duration-seconds ("
                    + parasiteMinDuration + "), got " + parasiteMaxDuration);
        }
        int infestedAmplifier = nonNegativeInt(parasite, "infested-amplifier", "parasite.infested-amplifier");
        int weaknessAmplifier = nonNegativeInt(parasite, "weakness-amplifier", "parasite.weakness-amplifier");
        if (infestedAmplifier > 255 || weaknessAmplifier > 255) {
            throw new ConfigException("parasite amplifiers must be <= 255");
        }
        return new SilverfishSummonConfig(
                enabled,
                chance,
                minCount,
                maxCount,
                parasiteChance,
                parasiteMinDuration,
                parasiteMaxDuration,
                infestedAmplifier,
                weaknessAmplifier
        );
    }

    public static void validateFeature(String featureId, FileConfiguration config) {
        switch (featureId) {
            case FeatureIds.ZOMBIE_ATTRIBUTES -> loadZombieAttributes(config);
            case FeatureIds.BREAK_BLOCK -> loadBreakBlock(config);
            case FeatureIds.UNDEAD_RAGE -> loadUndeadRage(config);
            case FeatureIds.FORCE_OF_THE_UNDEAD -> loadForceOfUndead(config);
            case FeatureIds.MOB_CRITICAL_STRIKES -> loadMobCriticalStrikes(config);
            case FeatureIds.TANKY_MONSTERS -> loadTankyMonsters(config);
            case FeatureIds.ARMOR_PIERCING -> loadArmorPiercing(config);
            case FeatureIds.SILVERFISH_SUMMON -> loadSilverfishSummon(config);
            default -> throw new ConfigException("unknown feature id '" + featureId + "'");
        }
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

    private static double nonNegativeDouble(ConfigurationSection section, String key, String displayPath) {
        double value = requireNumber(section, key, displayPath);
        if (value < 0.0) {
            throw new ConfigException(displayPath + ": expected a number >= 0, got " + value);
        }
        return value;
    }

    private static double percent(ConfigurationSection section, String key, String displayPath) {
        double value = requireNumber(section, key, displayPath);
        if (value < 0.0 || value > 100.0) {
            throw new ConfigException(displayPath + ": expected a percentage between 0 and 100, got " + value);
        }
        return value;
    }

    private static double positivePercent(ConfigurationSection section, String key, String displayPath) {
        double value = requireNumber(section, key, displayPath);
        if (value <= 0.0 || value > 100.0) {
            throw new ConfigException(displayPath + ": expected a percentage greater than 0 and <= 100, got " + value);
        }
        return value;
    }

    private static int nonNegativeInt(ConfigurationSection section, String key, String displayPath) {
        double value = requireNumber(section, key, displayPath);
        if (value != Math.rint(value) || value > Integer.MAX_VALUE || value < 0.0) {
            throw new ConfigException(displayPath + ": expected an integer >= 0, got " + value);
        }
        return (int) value;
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
        List<String> result = new ArrayList<>(list.size());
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
