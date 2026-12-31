package org.nguyendevs.advancedZombie.message;

import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.nguyendevs.advancedZombie.config.ConfigMerger;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

public final class MessageService {

    private final Plugin plugin;
    private final Logger logger;
    private File file;
    private YamlConfiguration userConfig = new YamlConfiguration();
    private YamlConfiguration defaultConfig = new YamlConfiguration();
    private Component prefix = Component.empty();
    private final Set<String> warnedKeys = new HashSet<>();

    public MessageService(Plugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    public void load() {
        file = new File(plugin.getDataFolder(), "message.yml");
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            logger.warning("Could not create plugin data folder for message.yml");
        }
        if (!file.isFile() && plugin.getResource("message.yml") != null) {
            plugin.saveResource("message.yml", false);
        }
        defaultConfig = loadResource();
        userConfig = new YamlConfiguration();
        userConfig.options().parseComments(true);
        boolean loaded = false;
        if (file != null && file.isFile()) {
            try {
                userConfig.load(file);
                loaded = true;
            } catch (Exception exception) {
                logger.warning("message.yml: failed to load: " + exception.getMessage());
            }
        } else {
            logger.warning("message.yml: file not found, using bundled defaults");
        }
        if (loaded && ConfigMerger.mergeMissing(defaultConfig, userConfig)) {
            try {
                userConfig.save(file);
                logger.info("Added missing default keys to message.yml");
            } catch (IOException exception) {
                logger.warning("message.yml: failed to save missing default keys: " + exception.getMessage());
            }
        }
        warnedKeys.clear();
        String prefixRaw = raw("prefix");
        prefix = ColorParser.parse(prefixRaw);
    }

    public Component parse(String raw) {
        return ColorParser.parse(raw, Map.of(), prefix);
    }

    public Component get(String key, Object... placeholders) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            map.put(String.valueOf(placeholders[i]), String.valueOf(placeholders[i + 1]));
        }
        return ColorParser.parse(raw(key), map, prefix);
    }

    public String raw(String key) {
        String value = userConfig.getString(key);
        if (value != null) {
            return value;
        }
        value = defaultConfig.getString(key);
        if (value != null) {
            if (warnedKeys.add(key)) {
                logger.warning("message.yml: missing key '" + key + "', using default value");
            }
            return value;
        }
        if (warnedKeys.add(key)) {
            logger.warning("message.yml: missing key '" + key + "' and no default value exists");
        }
        return key;
    }

    private YamlConfiguration loadResource() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().parseComments(true);
        InputStream stream = plugin.getResource("message.yml");
        if (stream == null) {
            logger.warning("Bundled message.yml resource missing");
            return yaml;
        }
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            yaml.load(reader);
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException exception) {
            logger.warning("Bundled message.yml is invalid: " + exception.getMessage());
        }
        return yaml;
    }
}
