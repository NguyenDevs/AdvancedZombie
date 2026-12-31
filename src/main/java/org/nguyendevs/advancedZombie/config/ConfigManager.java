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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class ConfigManager {

    private static final List<String> BREAK_BLOCK_KEYS = List.of(
            "max-target-distance",
            "drop-blocks",
            "hardness-multiplier",
            "speed-factor",
            "min-ticks",
            "break-path-penalty",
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
        return loadAllWithMerge();
    }

    public ConfigBundle reload() {
        return loadAllWithMerge();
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
        for (String path : allConfigPaths()) {
            saveResourceIfMissing(path);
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
        newGlobal.set("disabled-worlds", MigrationLogic.computeDisabledWorlds(knownWorlds, oldEnabledWorlds));

        if (old.isBoolean("enabled")) {
            newBreakBlock.set("enabled", old.getBoolean("enabled"));
        }
        for (String key : BREAK_BLOCK_KEYS) {
            String oldPath = "break." + key;
            if (old.contains(oldPath)) {
                copyValue(old, oldPath, newBreakBlock, key);
            }
        }
        if (old.contains("break.break-cost-divisor")) {
            double divisor = old.getDouble("break.break-cost-divisor");
            if (Double.isFinite(divisor) && divisor > 0.0) {
                newBreakBlock.set("break-path-penalty", 1.0 / divisor);
            }
        }
        for (String key : PERFORMANCE_KEYS) {
            String oldPath = "break." + key;
            if (old.contains(oldPath)) {
                copyValue(old, oldPath, newGlobal, "performance." + key);
            }
        }

        saveYaml(newGlobal, configFile, "config.yml");
        saveYaml(newBreakBlock, new File(dataFolder, "features/break-block.yml"), "features/break-block.yml");
        plugin.getLogger().info("Migrated legacy config.yml to the new config layout. Backup saved as "
                + backup.getName());
    }

    private ConfigBundle loadAllWithMerge() {
        Map<String, YamlConfiguration> configs = new LinkedHashMap<>();
        Map<String, YamlConfiguration> changed = new LinkedHashMap<>();
        for (String path : allConfigPaths()) {
            File file = new File(dataFolder, path);
            if (!file.isFile()) {
                throw new ConfigException(path + ": file not found");
            }
            YamlConfiguration user = readYaml(path, file);
            YamlConfiguration defaults = loadDefaultResource(path);
            if (ConfigMerger.mergeMissing(defaults, user)) {
                changed.put(path, user);
            }
            configs.put(path, user);
        }

        ConfigBundle bundle = new ConfigBundle(
                parse(configs, "config.yml", ConfigLoader::loadGlobal),
                parse(configs, "features/break-block.yml", ConfigLoader::loadBreakBlock),
                parse(configs, "features/undead-rage.yml", ConfigLoader::loadUndeadRage),
                parse(configs, "features/force-of-the-undead.yml", ConfigLoader::loadForceOfUndead),
                parse(configs, "features/mob-critical-strikes.yml", ConfigLoader::loadMobCriticalStrikes),
                parse(configs, "features/tanky-monsters.yml", ConfigLoader::loadTankyMonsters),
                parse(configs, "features/armor-piercing.yml", ConfigLoader::loadArmorPiercing),
                parse(configs, "features/silverfish-summon.yml", ConfigLoader::loadSilverfishSummon),
                parse(configs, "features/zombie-attributes.yml", ConfigLoader::loadZombieAttributes)
        );

        for (Map.Entry<String, YamlConfiguration> entry : changed.entrySet()) {
            saveYaml(entry.getValue(), new File(dataFolder, entry.getKey()), entry.getKey());
            plugin.getLogger().info("Added missing default keys/comments to " + entry.getKey());
        }
        return bundle;
    }

    private <T> T parse(
            Map<String, YamlConfiguration> configs,
            String path,
            Function<FileConfiguration, T> parser
    ) {
        try {
            return parser.apply(configs.get(path));
        } catch (ConfigException exception) {
            throw new ConfigException(path + ": " + exception.getMessage());
        }
    }

    private static List<String> allConfigPaths() {
        List<String> paths = new ArrayList<>();
        paths.add("config.yml");
        for (String featureId : FeatureIds.ALL) {
            paths.add("features/" + featureId + ".yml");
        }
        return paths;
    }

    public YamlConfiguration readUserFile(String path) {
        File file = new File(dataFolder, path);
        if (!file.isFile()) {
            throw new ConfigException(path + ": file not found");
        }
        return readYaml(path, file);
    }

    public void saveUserFile(String path, YamlConfiguration yaml) {
        saveYaml(yaml, new File(dataFolder, path), path);
    }

    private YamlConfiguration readYaml(String path, File file) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().parseComments(true);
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
        yaml.options().parseComments(true);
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
        File temp = null;
        try {
            File directory = parent == null ? dataFolder : parent;
            temp = File.createTempFile(file.getName() + ".", ".tmp", directory);
            yaml.save(temp);
            try {
                Files.move(temp.toPath(), file.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            temp = null;
        } catch (IOException exception) {
            throw new ConfigException(path + ": failed to save: " + exception.getMessage());
        } finally {
            if (temp != null && temp.exists() && !temp.delete()) {
                plugin.getLogger().warning(path + ": could not delete temporary file " + temp.getName());
            }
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
