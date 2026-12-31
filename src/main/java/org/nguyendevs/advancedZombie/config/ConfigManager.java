package org.nguyendevs.advancedZombie.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.nguyendevs.advancedZombie.AdvancedZombie;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

public final class ConfigManager {

    private static final List<String> BREAK_BLOCK_KEYS = List.of(
            "max-target-distance",
            "drop-blocks",
            "hardness-multiplier",
            "speed-factor",
            "min-ticks",
            "break-cost-divisor",
            "allowed-tools",
            "tool-speeds",
            "pickaxe-blocks",
            "shovel-blocks",
            "axe-blocks"
    );

    private static final List<String> PERFORMANCE_KEYS = List.of(
            "max-nodes",
            "plans-per-tick",
            "replan-ticks",
            "walk-timeout-ticks"
    );

    private final AdvancedZombie plugin;
    private final File dataFolder;

    public ConfigManager(AdvancedZombie plugin) {
        this.plugin = plugin;
        this.dataFolder = plugin.getDataFolder();
    }

    public ConfigBundle prepareAndLoad(Collection<String> knownWorlds) {
        prepareFiles(knownWorlds);
        return loadAll();
    }

    public ConfigBundle reload() {
        return loadAll();
    }

    private void prepareFiles(Collection<String> knownWorlds) {
        if (!dataFolder.exists() && !dataFolder.mkdirs()) {
            throw new ConfigException("data folder: cannot create " + dataFolder.getAbsolutePath());
        }
        File legacyConfig = new File(dataFolder, "config.yml");
        if (legacyConfig.isFile()) {
            YamlConfiguration existing = readYaml("config.yml", legacyConfig);
            if (isLegacy(existing)) {
                migrateLegacy(legacyConfig, existing, knownWorlds);
            }
        }

        saveResourceIfMissing("config.yml");
        saveResourceIfMissing("profiles.yml");
        for (String featureId : FeatureIds.ALL) {
            saveResourceIfMissing("features/" + featureId + ".yml");
        }
    }

    private void migrateLegacy(File configFile, YamlConfiguration old, Collection<String> knownWorlds) {
        File backup = new File(dataFolder, "config.yml.bak-" + System.currentTimeMillis());
        try {
            Files.copy(configFile.toPath(), backup.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
        } catch (IOException exception) {
            throw new ConfigException("config.yml: failed to back up legacy config before migration: "
                    + exception.getMessage());
        }

        YamlConfiguration newGlobal = loadDefaultResource("config.yml");
        YamlConfiguration newBreakBlock = loadDefaultResource("features/break-block.yml");

        List<String> oldEnabledWorlds = readOptionalStringList(old, "enabled-worlds");
        List<String> disabledWorlds = new ArrayList<>();
        if (oldEnabledWorlds != null && !oldEnabledWorlds.contains("*")) {
            Set<String> enabledSet = new LinkedHashSet<>(oldEnabledWorlds);
            for (String worldName : knownWorlds) {
                if (!enabledSet.contains(worldName)) {
                    disabledWorlds.add(worldName);
                }
            }
            Collections.sort(disabledWorlds);
        }
        newGlobal.set("disabled-worlds", disabledWorlds);

        if (old.isBoolean("enabled")) {
            newBreakBlock.set("enabled", old.getBoolean("enabled"));
        }
        for (String key : BREAK_BLOCK_KEYS) {
            String oldPath = "break." + key;
            if (old.contains(oldPath)) {
                copyValue(old, oldPath, newBreakBlock, key);
            }
        }
        for (String key : PERFORMANCE_KEYS) {
            String oldPath = "break." + key;
            if (old.contains(oldPath)) {
                copyValue(old, oldPath, newGlobal, "performance." + key);
            }
        }

        File featuresDir = new File(dataFolder, "features");
        if (!featuresDir.exists() && !featuresDir.mkdirs()) {
            throw new ConfigException("features: cannot create directory " + featuresDir.getAbsolutePath());
        }
        saveYaml(newGlobal, configFile, "config.yml");
        saveYaml(newBreakBlock, new File(featuresDir, "break-block.yml"), "features/break-block.yml");
        plugin.getLogger().info("Migrated legacy config.yml to the new config layout. Backup saved as "
                + backup.getName());
    }

    private ConfigBundle loadAll() {
        GlobalConfig global = loadWithFile("config.yml", ConfigLoader::loadGlobal);
        BreakBlockConfig breakBlock = loadWithFile("features/break-block.yml", ConfigLoader::loadBreakBlock);
        UndeadRageConfig undeadRage = loadWithFile("features/undead-rage.yml", ConfigLoader::loadUndeadRage);
        ForceOfUndeadConfig forceOfUndead = loadWithFile(
                "features/force-of-the-undead.yml", ConfigLoader::loadForceOfUndead);
        MobCriticalStrikesConfig critical = loadWithFile(
                "features/mob-critical-strikes.yml", ConfigLoader::loadMobCriticalStrikes);
        TankyMonstersConfig tanky = loadWithFile(
                "features/tanky-monsters.yml", ConfigLoader::loadTankyMonsters);
        ArmorPiercingConfig armorPiercing = loadWithFile(
                "features/armor-piercing.yml", ConfigLoader::loadArmorPiercing);
        SilverfishSummonConfig silverfish = loadWithFile(
                "features/silverfish-summon.yml", ConfigLoader::loadSilverfishSummon);
        org.nguyendevs.advancedZombie.zombie.ProfilesConfig profiles = loadWithFile(
                "profiles.yml", ConfigLoader::loadProfiles);
        return new ConfigBundle(
                global,
                breakBlock,
                undeadRage,
                forceOfUndead,
                critical,
                tanky,
                armorPiercing,
                silverfish,
                profiles
        );
    }

    private <T> T loadWithFile(String path, Function<FileConfiguration, T> parser) {
        FileConfiguration yaml = loadYaml(path);
        try {
            return parser.apply(yaml);
        } catch (ConfigException exception) {
            throw new ConfigException(path + ": " + exception.getMessage());
        }
    }

    private FileConfiguration loadYaml(String path) {
        File file = new File(dataFolder, path);
        if (!file.isFile()) {
            throw new ConfigException(path + ": file not found");
        }
        return readYaml(path, file);
    }

    private YamlConfiguration readYaml(String path, File file) {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (IOException | InvalidConfigurationException exception) {
            throw new ConfigException(path + ": " + exception.getMessage());
        }
        return yaml;
    }

    private YamlConfiguration loadDefaultResource(String path) {
        InputStream stream = plugin.getResource(path);
        if (stream == null) {
            throw new ConfigException(path + ": bundled default resource not found");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            yaml.load(reader);
        } catch (IOException | InvalidConfigurationException exception) {
            throw new ConfigException(path + ": invalid bundled default: " + exception.getMessage());
        }
        return yaml;
    }

    private void saveResourceIfMissing(String path) {
        File target = new File(dataFolder, path);
        if (target.isFile()) {
            return;
        }
        File parent = target.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new ConfigException(path + ": cannot create directory " + parent.getAbsolutePath());
        }
        if (plugin.getResource(path) == null) {
            throw new ConfigException(path + ": bundled default resource not found");
        }
        plugin.saveResource(path, false);
        if (!target.isFile()) {
            throw new ConfigException(path + ": failed to save default resource");
        }
    }

    private void saveYaml(YamlConfiguration yaml, File file, String path) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new ConfigException(path + ": cannot create directory " + parent.getAbsolutePath());
        }
        try {
            yaml.save(file);
        } catch (IOException exception) {
            throw new ConfigException(path + ": failed to save: " + exception.getMessage());
        }
    }

    private static boolean isLegacy(YamlConfiguration yaml) {
        return yaml.contains("break") || yaml.contains("enabled-worlds");
    }

    private static void copyValue(
            ConfigurationSection source, String sourcePath,
            ConfigurationSection target, String targetPath
    ) {
        if (source.isConfigurationSection(sourcePath)) {
            ConfigurationSection sourceSection = source.getConfigurationSection(sourcePath);
            ConfigurationSection targetSection = target.createSection(targetPath);
            for (String key : sourceSection.getKeys(false)) {
                copyValue(sourceSection, key, targetSection, key);
            }
        } else {
            target.set(targetPath, source.get(sourcePath));
        }
    }

    private static List<String> readOptionalStringList(YamlConfiguration yaml, String path) {
        if (!yaml.contains(path)) {
            return null;
        }
        Object raw = yaml.get(path);
        if (!(raw instanceof List<?> list)) {
            throw new ConfigException("config.yml: " + path + ": expected a list of strings");
        }
        List<String> result = new ArrayList<>(list.size());
        for (Object item : list) {
            if (!(item instanceof String string)) {
                throw new ConfigException("config.yml: " + path + ": expected string entries");
            }
            result.add(string.trim());
        }
        return result;
    }
}
