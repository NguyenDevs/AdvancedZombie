package org.nguyendevs.advancedZombie.gui.schema;

import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.potion.PotionEffectType;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.ZombieAttributesConfig;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ConfigValidators {

    private ConfigValidators() {
    }

    public static String worldList(Object value) {
        for (Object entry : (List<?>) value) {
            if (String.valueOf(entry).trim().isEmpty()) {
                return "validation.empty-key";
            }
        }
        return null;
    }

    public static String materialList(Object value) {
        List<?> list = (List<?>) value;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Object entry : list) {
            String name = String.valueOf(entry).trim();
            if (!seen.add(name.toUpperCase(Locale.ROOT))) {
                return "validation.duplicate";
            }
            Material material = Material.matchMaterial(name);
            if (material == null || !material.isBlock()) {
                return "validation.unknown-material";
            }
        }
        return null;
    }

    public static String toolList(Object value) {
        List<?> list = (List<?>) value;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Object entry : list) {
            String name = String.valueOf(entry).trim();
            if (!seen.add(name.toUpperCase(Locale.ROOT))) {
                return "validation.duplicate";
            }
            Material material = Material.matchMaterial(name);
            if (material == null || !material.isItem()) {
                return "validation.unknown-item";
            }
            String materialName = material.name();
            if (!materialName.endsWith("_PICKAXE")
                    && !materialName.endsWith("_SHOVEL")
                    && !materialName.endsWith("_AXE")) {
                return "validation.not-tool";
            }
        }
        return null;
    }

    public static String toolSpeedMap(Object value) {
        Map<?, ?> map = (Map<?, ?>) value;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (String.valueOf(entry.getKey()).trim().isEmpty()) {
                return "validation.empty-key";
            }
            try {
                double number = Double.parseDouble(String.valueOf(entry.getValue()));
                if (!Double.isFinite(number) || number <= 0.0) {
                    return "validation.positive-number";
                }
            } catch (NumberFormatException exception) {
                return "validation.number";
            }
        }
        return null;
    }

    public static String toolChanceMap(Object value) {
        Map<?, ?> map = (Map<?, ?>) value;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String name = String.valueOf(entry.getKey()).trim();
            if (name.isEmpty()) {
                return "validation.empty-key";
            }
            Material material = Material.matchMaterial(name);
            if (material == null || !material.isItem()) {
                return "validation.unknown-item";
            }
            String materialName = material.name();
            if (!materialName.endsWith("_PICKAXE")
                    && !materialName.endsWith("_SHOVEL")
                    && !materialName.endsWith("_AXE")) {
                return "validation.not-tool";
            }
            try {
                double number = Double.parseDouble(String.valueOf(entry.getValue()));
                if (!Double.isFinite(number) || number <= 0.0) {
                    return "validation.positive-number";
                }
            } catch (NumberFormatException exception) {
                return "validation.number";
            }
        }
        return null;
    }

    public static String attributeMap(Object value) {
        Map<?, ?> map = (Map<?, ?>) value;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String name = String.valueOf(entry.getKey()).trim();
            if (name.isEmpty()) {
                return "validation.empty-key";
            }
            Attribute attribute = ZombieAttributesConfig.parseAttribute(name);
            if (attribute == null) {
                return "validation.unknown-attribute";
            }
            try {
                double number = Double.parseDouble(String.valueOf(entry.getValue()));
                if (!Double.isFinite(number) || number < 0.0) {
                    return "validation.non-negative-number";
                }
            } catch (NumberFormatException exception) {
                return "validation.number";
            }
        }
        return null;
    }

    public static String abilityList(Object value) {
        List<?> list = (List<?>) value;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Object entry : list) {
            String id = String.valueOf(entry).trim();
            if (!FeatureIds.ALL_SET.contains(id)) {
                return "validation.unknown-ability";
            }
            if (!seen.add(id)) {
                return "validation.duplicate";
            }
        }
        return null;
    }

    public static String itemOrEmpty(Object value) {
        String name = String.valueOf(value).trim();
        if (name.isEmpty()) {
            return null;
        }
        Material material = Material.matchMaterial(name);
        if (material == null || !material.isItem()) {
            return "validation.unknown-item";
        }
        return null;
    }
}
