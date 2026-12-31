package org.nguyendevs.advancedZombie.message;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ColorParser {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final Pattern HEX_LEGACY_X = Pattern.compile("(?i)&x((?:&[0-9a-f]){6})");
    private static final Pattern HEX_AMP = Pattern.compile("(?i)&#([0-9a-f]{6})");
    private static final Pattern LEGACY_CODE = Pattern.compile("(?i)&([0-9a-fk-or])");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z0-9_]+)}");

    private ColorParser() {
    }

    public static String convertLegacy(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String normalized = input.replace('\u00A7', '&');

        Matcher hexX = HEX_LEGACY_X.matcher(normalized);
        StringBuilder afterX = new StringBuilder();
        while (hexX.find()) {
            String group = hexX.group(1);
            StringBuilder hex = new StringBuilder(6);
            for (int i = 0; i < group.length(); i++) {
                char c = group.charAt(i);
                if (c != '&') {
                    hex.append(c);
                }
            }
            hexX.appendReplacement(afterX, Matcher.quoteReplacement("<#" + hex + ">"));
        }
        hexX.appendTail(afterX);
        normalized = afterX.toString();

        normalized = HEX_AMP.matcher(normalized).replaceAll("<#$1>");

        Matcher matcher = LEGACY_CODE.matcher(normalized);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String code = matcher.group(1).toLowerCase(Locale.ROOT);
            matcher.appendReplacement(out, Matcher.quoteReplacement(toMiniMessageTag(code)));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String toMiniMessageTag(String code) {
        return switch (code) {
            case "0" -> "<black>";
            case "1" -> "<dark_blue>";
            case "2" -> "<dark_green>";
            case "3" -> "<dark_aqua>";
            case "4" -> "<dark_red>";
            case "5" -> "<dark_purple>";
            case "6" -> "<gold>";
            case "7" -> "<gray>";
            case "8" -> "<dark_gray>";
            case "9" -> "<blue>";
            case "a" -> "<green>";
            case "b" -> "<aqua>";
            case "c" -> "<red>";
            case "d" -> "<light_purple>";
            case "e" -> "<yellow>";
            case "f" -> "<white>";
            case "k" -> "<obfuscated>";
            case "l" -> "<bold>";
            case "m" -> "<strikethrough>";
            case "n" -> "<underlined>";
            case "o" -> "<italic>";
            case "r" -> "<reset>";
            default -> "";
        };
    }

    public static Component parse(String raw) {
        return parse(raw, Map.of());
    }

    public static Component parse(String raw, Map<String, String> placeholders) {
        return parse(raw, placeholders, null);
    }

    public static Component parse(String raw, Map<String, String> placeholders, Component prefix) {
        String template = raw == null ? "" : raw;
        List<TagResolver> resolvers = new ArrayList<>();
        if (prefix != null) {
            String token = "azphprefix";
            template = template.replace("{prefix}", "<" + token + ">");
            resolvers.add(Placeholder.component(token, prefix));
        }

        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder replaced = new StringBuilder();
        int index = 0;
        while (matcher.find()) {
            String name = matcher.group(1);
            if (!placeholders.containsKey(name)) {
                matcher.appendReplacement(replaced, Matcher.quoteReplacement(matcher.group()));
                continue;
            }
            String token = "azph" + index++;
            matcher.appendReplacement(replaced, Matcher.quoteReplacement("<" + token + ">"));
            resolvers.add(Placeholder.unparsed(token, placeholders.get(name)));
        }
        matcher.appendTail(replaced);

        String converted = convertLegacy(replaced.toString());
        TagResolver resolver = resolvers.isEmpty()
                ? TagResolver.empty()
                : TagResolver.resolver(resolvers);
        return MINI.deserialize(converted, resolver);
    }
}
