package org.nguyendevs.advancedZombie.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public final class ConfigMerger {

    private ConfigMerger() {
    }

    public static boolean mergeMissing(FileConfiguration defaults, FileConfiguration target) {
        return mergeSection(defaults, defaults, target, "");
    }

    private static boolean mergeSection(
            ConfigurationSection defaultsSection,
            FileConfiguration defaultsRoot,
            FileConfiguration target,
            String prefix
    ) {
        boolean changed = false;
        for (String key : defaultsSection.getKeys(false)) {
            String full = prefix.isEmpty() ? key : prefix + "." + key;
            if (defaultsSection.isConfigurationSection(key)) {
                if (!target.contains(full)) {
                    target.createSection(full);
                    changed = true;
                }
                changed |= mergeComments(defaultsRoot, target, full);
                if (target.isConfigurationSection(full)) {
                    changed |= mergeSection(
                            defaultsSection.getConfigurationSection(key),
                            defaultsRoot,
                            target,
                            full
                    );
                }
            } else if (!target.contains(full)) {
                target.set(full, defaultsSection.get(key));
                changed = true;
                changed |= mergeComments(defaultsRoot, target, full);
            } else {
                changed |= mergeComments(defaultsRoot, target, full);
            }
        }
        return changed;
    }

    private static boolean mergeComments(
            FileConfiguration defaults,
            FileConfiguration target,
            String path
    ) {
        boolean changed = false;
        List<String> defaultComments = defaults.getComments(path);
        if (defaultComments != null && !defaultComments.isEmpty()) {
            List<String> existing = target.getComments(path);
            if (existing == null || existing.isEmpty()) {
                target.setComments(path, defaultComments);
                changed = true;
            }
        }
        List<String> defaultInline = defaults.getInlineComments(path);
        if (defaultInline != null && !defaultInline.isEmpty()) {
            List<String> existing = target.getInlineComments(path);
            if (existing == null || existing.isEmpty()) {
                target.setInlineComments(path, defaultInline);
                changed = true;
            }
        }
        return changed;
    }
}
