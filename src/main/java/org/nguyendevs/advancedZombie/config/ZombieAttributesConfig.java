package org.nguyendevs.advancedZombie.config;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;

import java.util.Locale;
import java.util.Map;

public final class ZombieAttributesConfig {

    private final boolean enabled;
    private final Map<Attribute, Double> attributes;

    ZombieAttributesConfig(boolean enabled, Map<Attribute, Double> attributes) {
        this.enabled = enabled;
        this.attributes = Map.copyOf(attributes);
    }

    public boolean enabled() {
        return enabled;
    }

    public Map<Attribute, Double> attributes() {
        return attributes;
    }

    public static Attribute parseAttribute(String raw) {
        if (raw == null) {
            return null;
        }
        String name = raw.trim().toLowerCase(Locale.ROOT);
        if (name.isEmpty()) {
            return null;
        }
        String normalized = name.indexOf(':') < 0 ? "minecraft:" + name : name;
        NamespacedKey key = NamespacedKey.fromString(normalized);
        if (key == null) {
            return null;
        }
        return Registry.ATTRIBUTE.get(key);
    }
}
