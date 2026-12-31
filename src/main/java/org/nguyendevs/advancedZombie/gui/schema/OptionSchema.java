package org.nguyendevs.advancedZombie.gui.schema;

import org.bukkit.Material;
import org.nguyendevs.advancedZombie.gui.input.ParseError;
import org.nguyendevs.advancedZombie.gui.input.ValueParser;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class OptionSchema {

    private final String path;
    private final String labelKey;
    private final String descriptionKey;
    private final OptionType type;
    private final Material icon;
    private final double min;
    private final double max;
    private final boolean hasRange;
    private final MapValueType mapValueType;
    private final ValueValidator validator;

    private OptionSchema(
            String path,
            String labelKey,
            String descriptionKey,
            OptionType type,
            Material icon,
            double min,
            double max,
            boolean hasRange,
            MapValueType mapValueType,
            ValueValidator validator
    ) {
        this.path = path;
        this.labelKey = labelKey;
        this.descriptionKey = descriptionKey;
        this.type = type;
        this.icon = icon;
        this.min = min;
        this.max = max;
        this.hasRange = hasRange;
        this.mapValueType = mapValueType;
        this.validator = validator;
    }

    public static OptionSchema bool(String path, String labelKey, String descriptionKey, Material icon) {
        return new OptionSchema(path, labelKey, descriptionKey, OptionType.BOOLEAN, icon,
                0, 0, false, MapValueType.STRING, null);
    }

    public static OptionSchema integer(
            String path, String labelKey, String descriptionKey, Material icon, int min, int max
    ) {
        return new OptionSchema(path, labelKey, descriptionKey, OptionType.INTEGER, icon,
                min, max, true, MapValueType.STRING, null);
    }

    public static OptionSchema decimal(
            String path, String labelKey, String descriptionKey, Material icon, double min, double max
    ) {
        return new OptionSchema(path, labelKey, descriptionKey, OptionType.DOUBLE, icon,
                min, max, true, MapValueType.STRING, null);
    }

    public static OptionSchema string(
            String path, String labelKey, String descriptionKey, Material icon, ValueValidator validator
    ) {
        return new OptionSchema(path, labelKey, descriptionKey, OptionType.STRING, icon,
                0, 0, false, MapValueType.STRING, validator);
    }

    public static OptionSchema stringList(
            String path, String labelKey, String descriptionKey, Material icon, ValueValidator validator
    ) {
        return new OptionSchema(path, labelKey, descriptionKey, OptionType.STRING_LIST, icon,
                0, 0, false, MapValueType.STRING, validator);
    }

    public static OptionSchema stringMap(
            String path,
            String labelKey,
            String descriptionKey,
            Material icon,
            MapValueType mapValueType,
            ValueValidator validator
    ) {
        return new OptionSchema(path, labelKey, descriptionKey, OptionType.STRING_MAP, icon,
                0, 0, false, mapValueType, validator);
    }

    public String path() {
        return path;
    }

    public String labelKey() {
        return labelKey;
    }

    public String descriptionKey() {
        return descriptionKey;
    }

    public OptionType type() {
        return type;
    }

    public Material icon() {
        return icon;
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    public boolean hasRange() {
        return hasRange;
    }

    public MapValueType mapValueType() {
        return mapValueType;
    }

    public EditOutcome parseInput(String raw) {
        switch (type) {
            case INTEGER -> {
                ValueParser.ParseResult<Integer> r = ValueParser.parseInteger(raw, min, max);
                if (!r.ok()) {
                    return new EditOutcome(null, r.error(), null);
                }
                return new EditOutcome(r.value(), ParseError.NONE, null);
            }
            case DOUBLE -> {
                ValueParser.ParseResult<Double> r = ValueParser.parseDouble(raw, min, max);
                if (!r.ok()) {
                    return new EditOutcome(null, r.error(), null);
                }
                return new EditOutcome(r.value(), ParseError.NONE, null);
            }
            case STRING -> {
                String value = raw == null ? "" : raw.trim();
                String error = validator == null ? null : validator.validate(value);
                return new EditOutcome(value, ParseError.NONE, error);
            }
            case STRING_LIST -> {
                ValueParser.ParseResult<List<String>> r = ValueParser.parseList(raw);
                if (!r.ok()) {
                    return new EditOutcome(null, r.error(), null);
                }
                String error = validator == null ? null : validator.validate(r.value());
                return new EditOutcome(r.value(), ParseError.NONE, error);
            }
            case STRING_MAP -> {
                ValueParser.ParseResult<Map<String, String>> r = ValueParser.parseMap(raw);
                if (!r.ok()) {
                    return new EditOutcome(null, r.error(), null);
                }
                String error = validator == null ? null : validator.validate(r.value());
                if (error != null) {
                    return new EditOutcome(null, ParseError.NONE, error);
                }
                Map<String, Object> converted = new LinkedHashMap<>();
                for (Map.Entry<String, String> entry : r.value().entrySet()) {
                    try {
                        switch (mapValueType) {
                            case DOUBLE -> converted.put(entry.getKey(), Double.parseDouble(entry.getValue()));
                            case INTEGER -> converted.put(entry.getKey(), Integer.parseInt(entry.getValue()));
                            case STRING -> converted.put(entry.getKey(), entry.getValue());
                        }
                    } catch (NumberFormatException exception) {
                        String key = mapValueType == MapValueType.INTEGER
                                ? "validation.integer"
                                : "validation.number";
                        return new EditOutcome(null, ParseError.NONE, key);
                    }
                }
                return new EditOutcome(converted, ParseError.NONE, null);
            }
            default -> {
                return new EditOutcome(null, ParseError.NONE, "validation.integer");
            }
        }
    }

    public record EditOutcome(Object storedValue, ParseError parseError, String validationKey) {
        public boolean ok() {
            return parseError == ParseError.NONE && validationKey == null;
        }
    }
}
