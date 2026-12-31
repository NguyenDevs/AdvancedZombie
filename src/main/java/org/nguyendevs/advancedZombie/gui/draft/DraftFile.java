package org.nguyendevs.advancedZombie.gui.draft;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DraftFile {

    private final String path;
    private final YamlConfiguration yaml;
    private boolean dirty;

    public DraftFile(String path, YamlConfiguration yaml) {
        this.path = path;
        this.yaml = yaml;
    }

    public String path() {
        return path;
    }

    public YamlConfiguration yaml() {
        return yaml;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markClean() {
        dirty = false;
    }

    public boolean getBoolean(String path, boolean fallback) {
        return yaml.getBoolean(path, fallback);
    }

    public int getInt(String path, int fallback) {
        return yaml.getInt(path, fallback);
    }

    public double getDouble(String path, double fallback) {
        return yaml.getDouble(path, fallback);
    }

    public String getString(String path, String fallback) {
        return yaml.getString(path, fallback);
    }

    public List<String> getStringList(String path) {
        return new ArrayList<>(yaml.getStringList(path));
    }

    public Map<String, String> getStringMap(String path) {
        Map<String, String> result = new LinkedHashMap<>();
        ConfigurationSection section = yaml.getConfigurationSection(path);
        if (section == null) {
            return result;
        }
        for (String key : section.getKeys(false)) {
            result.put(key, String.valueOf(section.get(key)));
        }
        return result;
    }

    public Object getRaw(String path) {
        return yaml.get(path);
    }

    public void setValue(String path, Object value) {
        yaml.set(path, value);
        dirty = true;
    }

    public void setStringList(String path, List<String> values) {
        yaml.set(path, new ArrayList<>(values));
        dirty = true;
    }

    public void setStringMap(String path, Map<String, Object> values) {
        ConfigurationSection section = yaml.getConfigurationSection(path);
        if (section != null) {
            for (String key : new ArrayList<>(section.getKeys(false))) {
                if (!values.containsKey(key)) {
                    yaml.set(path + "." + key, null);
                }
            }
        }
        if (yaml.getConfigurationSection(path) == null) {
            yaml.createSection(path);
        }
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            yaml.set(path + "." + entry.getKey(), entry.getValue());
        }
        dirty = true;
    }
}
