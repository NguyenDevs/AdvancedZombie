package org.nguyendevs.advancedZombie.gui.schema;

import org.bukkit.Material;

import java.util.List;

public final class FeatureSchema {

    private final String id;
    private final String labelKey;
    private final String descriptionKey;
    private final Material icon;
    private final boolean hasEnabled;
    private final List<OptionSchema> options;

    public FeatureSchema(
            String id,
            String labelKey,
            String descriptionKey,
            Material icon,
            boolean hasEnabled,
            List<OptionSchema> options
    ) {
        this.id = id;
        this.labelKey = labelKey;
        this.descriptionKey = descriptionKey;
        this.icon = icon;
        this.hasEnabled = hasEnabled;
        this.options = List.copyOf(options);
    }

    public String id() {
        return id;
    }

    public String labelKey() {
        return labelKey;
    }

    public String descriptionKey() {
        return descriptionKey;
    }

    public Material icon() {
        return icon;
    }

    public boolean hasEnabled() {
        return hasEnabled;
    }

    public List<OptionSchema> options() {
        return options;
    }
}
