package org.nguyendevs.advancedZombie.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.potion.PotionEffectType;
import org.nguyendevs.advancedZombie.zombie.ProfilesConfig;
import org.nguyendevs.advancedZombie.zombie.ZombieProfile;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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
        double breakCostDivisor = positiveDouble(config, "break-cost-divisor", "break-cost-divisor");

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

        return new BreakBlockConfig(
                enabled,
                maxTargetDistance,
                dropBlocks,
                hardnessMultiplier,
                speedFactor,
                minTicks,
                breakCostDivisor,
                tools
        );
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
        double reduction = percent(config, "damage-reduction-percent", "damage-reduction-percent");
        return new TankyMonstersConfig(enabled, reduction);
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
        ConfigurationSection debuff = requireSection(config, "debuff", "debuff");
        double minDuration = positiveDouble(debuff, "min-duration-seconds", "debuff.min-duration-seconds");
        double maxDuration = positiveDouble(debuff, "max-duration-seconds", "debuff.max-duration-seconds");
        if (maxDuration < minDuration) {
            throw new ConfigException("debuff.max-duration-seconds: must be >= debuff.min-duration-seconds ("
                    + minDuration + "), got " + maxDuration);
        }
        ConfigurationSection effectsSection = requireSection(debuff, "effects", "debuff.effects");
        Map<PotionEffectType, Integer> effects = new LinkedHashMap<>();
        for (String key : effectsSection.getKeys(false)) {
            String path = "debuff.effects." + key;
            PotionEffectType type = PotionEffectType.getByName(key.toUpperCase(Locale.ROOT));
            if (type == null) {
                throw new ConfigException(path + ": unknown potion effect '" + key + "'");
            }
            if (effects.containsKey(type)) {
                throw new ConfigException(path + ": duplicate potion effect '" + key + "'");
            }
            int amplifier = nonNegativeInt(effectsSection, key, path);
            if (amplifier > 255) {
                throw new ConfigException(path + ": amplifier must be <= 255, got " + amplifier);
            }
            effects.put(type, amplifier);
        }
        return new SilverfishSummonConfig(
                enabled,
                chance,
                minCount,
                maxCount,
                minDuration,
                maxDuration,
                effects
        );
    }

    public static void validateFeature(String featureId, FileConfiguration config) {
        switch (featureId) {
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

    public static ProfilesConfig loadProfiles(FileConfiguration config) {
        ConfigurationSection profilesSection = requireSection(config, "profiles", "profiles");
        Set<String> names = new LinkedHashSet<>(profilesSection.getKeys(false));
        if (names.isEmpty()) {
            throw new ConfigException("profiles: at least one profile is required");
        }
        List<ZombieProfile> profiles = new ArrayList<>();
        double totalSpawnChance = 0.0;
        for (String name : names) {
            ConfigurationSection section = requireSection(profilesSection, name, "profiles." + name);
            String basePath = "profiles." + name;
            List<String> abilityNames = requireStringList(section, "abilities", basePath + ".abilities");
            Set<String> abilities = new LinkedHashSet<>();
            for (String rawAbility : abilityNames) {
                String ability = rawAbility.trim();
                if (ability.isEmpty()) {
                    throw new ConfigException(basePath + ".abilities: ability id cannot be empty");
                }
                if (!FeatureIds.ALL_SET.contains(ability)) {
                    throw new ConfigException(basePath + ".abilities: unknown ability '" + ability + "'");
                }
                if (!abilities.add(ability)) {
                    throw new ConfigException(basePath + ".abilities: duplicate ability '" + ability + "'");
                }
            }
            double spawnChance = percent(section, "spawn-chance", basePath + ".spawn-chance");
            totalSpawnChance += spawnChance;
            String toolName = null;
            if (section.contains("tool")) {
                Object rawTool = section.get("tool");
                if (!(rawTool instanceof String toolString)) {
                    throw new ConfigException(basePath + ".tool: expected a material name string, got "
                            + describe(rawTool));
                }
                String trimmed = toolString.trim();
                if (!trimmed.isEmpty()) {
                    Material toolMaterial = Material.matchMaterial(trimmed.toUpperCase(Locale.ROOT));
                    if (toolMaterial == null || !toolMaterial.isItem()) {
                        throw new ConfigException(basePath + ".tool: unknown item material '" + toolString + "'");
                    }
                    toolName = toolMaterial.name();
                }
            }
            profiles.add(new ZombieProfile(name, abilities, spawnChance, toolName));
        }
        if (!names.contains("default")) {
            throw new ConfigException("profiles.default: missing required profile 'default'");
        }
        if (totalSpawnChance > 100.0 + 1.0E-9) {
            throw new ConfigException("profiles: total spawn-chance must be <= 100, got " + totalSpawnChance);
        }
        return new ProfilesConfig(profiles);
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
