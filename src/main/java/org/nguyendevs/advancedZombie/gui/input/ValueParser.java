package org.nguyendevs.advancedZombie.gui.input;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ValueParser {

    private ValueParser() {
    }

    public static ParseResult<Integer> parseInteger(String raw, double min, double max) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return new ParseResult<>(null, ParseError.INTEGER);
        }
        long parsed;
        try {
            parsed = Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return new ParseResult<>(null, ParseError.INTEGER);
        }
        if (parsed < Integer.MIN_VALUE || parsed > Integer.MAX_VALUE) {
            return new ParseResult<>(null, ParseError.RANGE);
        }
        if (parsed < min || parsed > max) {
            return new ParseResult<>(null, ParseError.RANGE);
        }
        return new ParseResult<>((int) parsed, ParseError.NONE);
    }

    public static ParseResult<Double> parseDouble(String raw, double min, double max) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return new ParseResult<>(null, ParseError.NUMBER);
        }
        double parsed;
        try {
            parsed = Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            return new ParseResult<>(null, ParseError.NUMBER);
        }
        if (!Double.isFinite(parsed)) {
            return new ParseResult<>(null, ParseError.NUMBER);
        }
        if (parsed < min || parsed > max) {
            return new ParseResult<>(null, ParseError.RANGE);
        }
        return new ParseResult<>(parsed, ParseError.NONE);
    }

    public static ParseResult<List<String>> parseList(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return new ParseResult<>(new ArrayList<>(), ParseError.NONE);
        }
        String[] parts = value.split(",", -1);
        List<String> result = new ArrayList<>(parts.length);
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                return new ParseResult<>(null, ParseError.LIST_ITEM);
            }
            result.add(trimmed);
        }
        return new ParseResult<>(result, ParseError.NONE);
    }

    public static ParseResult<Map<String, String>> parseMap(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return new ParseResult<>(new LinkedHashMap<>(), ParseError.NONE);
        }
        String[] parts = value.split(",", -1);
        Map<String, String> result = new LinkedHashMap<>();
        for (String part : parts) {
            String trimmed = part.trim();
            int colon = trimmed.indexOf(':');
            if (trimmed.isEmpty() || colon <= 0 || colon == trimmed.length() - 1) {
                return new ParseResult<>(null, ParseError.MAP_FORMAT);
            }
            String key = trimmed.substring(0, colon).trim();
            String entryValue = trimmed.substring(colon + 1).trim();
            if (key.isEmpty() || entryValue.isEmpty()) {
                return new ParseResult<>(null, ParseError.MAP_FORMAT);
            }
            if (result.containsKey(key)) {
                return new ParseResult<>(null, ParseError.MAP_DUPLICATE);
            }
            result.put(key, entryValue);
        }
        return new ParseResult<>(result, ParseError.NONE);
    }

    public record ParseResult<T>(T value, ParseError error) {
        public boolean ok() {
            return error == ParseError.NONE;
        }
    }
}
