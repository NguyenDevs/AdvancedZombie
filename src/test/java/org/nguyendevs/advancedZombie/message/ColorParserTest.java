package org.nguyendevs.advancedZombie.message;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColorParserTest {

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void convertsBasicLegacyCodesAmpersandAndSection() {
        assertEquals("<green>Hello <bold>World <red>!", ColorParser.convertLegacy("&aHello &lWorld §c!"));
        assertEquals("Hello World !", plain(ColorParser.parse("&aHello &lWorld §c!")));
    }

    @Test
    void convertsSixDigitHexAmpersand() {
        assertEquals("<#FF0000>red", ColorParser.convertLegacy("&#FF0000red"));
        assertEquals("red", plain(ColorParser.parse("&#FF0000red")));
    }

    @Test
    void keepsInlineMiniMessageHex() {
        assertEquals("<#00FF00>green", ColorParser.convertLegacy("<#00FF00>green"));
        assertEquals("green", plain(ColorParser.parse("<#00FF00>green")));
    }

    @Test
    void convertsLegacySpacedHexBothAmpersandAndSection() {
        assertEquals("<#FF0000>hex", ColorParser.convertLegacy("&x&F&F&0&0&0&0hex"));
        assertEquals("<#00FF00>hex", ColorParser.convertLegacy("§x§0§0§F§F§0§0hex"));
        assertEquals("hexhex", plain(ColorParser.parse("&x&F&F&0&0&0&0hex§x§0§0§F§F§0§0hex")));
    }

    @Test
    void supportsGradientTag() {
        String gradient = "<gradient:#FF0000:#FFAA00:#FFFF00>chữ</gradient>";
        assertEquals(gradient, ColorParser.convertLegacy(gradient));
        assertEquals("chữ", plain(ColorParser.parse(gradient)));
    }

    @Test
    void supportsMixedFormats() {
        String input = "&#FF0000A &lB §aC <#00FF00>D "
                + "<gradient:#FF0000:#00FF00>E</gradient> &x&0&0&F&F&F&F&lF";
        String converted = ColorParser.convertLegacy(input);
        assertTrue(converted.contains("<#FF0000>A"));
        assertTrue(converted.contains("<bold>B"));
        assertTrue(converted.contains("<green>C"));
        assertTrue(converted.contains("<#00FF00>D"));
        assertTrue(converted.contains("<gradient:#FF0000:#00FF00>E</gradient>"));
        assertTrue(converted.contains("<#00FFFF><bold>F"));
        assertEquals("A B C D E F", plain(ColorParser.parse(input)));
    }

    @Test
    void placeholderValuesAreNotParsedAsTags() {
        Component parsed = ColorParser.parse("&aHello {name}", Map.of("name", "<red>&cX"));
        assertEquals("Hello <red>&cX", plain(parsed));
        assertFalse(hasRedStyle(parsed));
    }

    private static boolean hasRedStyle(Component component) {
        if (component.style().color() != null
                && component.style().color().value() == 0xFF0000) {
            return true;
        }
        for (Component child : component.children()) {
            if (hasRedStyle(child)) {
                return true;
            }
        }
        return false;
    }

    @Test
    void prefixPlaceholderKeepsPrefixColor() {
        Component prefix = ColorParser.parse("&c[P]");
        Component parsed = ColorParser.parse("{prefix}&aHi", Map.of(), prefix);
        assertEquals("[P]Hi", plain(parsed));
    }
}
