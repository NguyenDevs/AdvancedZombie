package org.nguyendevs.advancedZombie.gui;

import org.junit.jupiter.api.Test;
import org.nguyendevs.advancedZombie.gui.schema.MapValueType;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OptionSchemaTest {

    @Test
    void validatesIntegerAndDoubleRanges() {
        OptionSchema integer = OptionSchema.integer("count", "l", "d", null, 1, 5);
        assertTrue(integer.parseInput("3").ok());
        assertEquals(3, integer.parseInput("3").storedValue());
        assertEquals("3", String.valueOf(integer.parseInput("3").storedValue()));
        assertFalse(integer.parseInput("6").ok());
        assertFalse(integer.parseInput("abc").ok());

        OptionSchema decimal = OptionSchema.decimal("chance", "l", "d", null, 0, 100);
        assertEquals(25.5, decimal.parseInput("25.5").storedValue());
        assertFalse(decimal.parseInput("-0.1").ok());
    }

    @Test
    void validatesListsAndMapsWithCustomValidators() {
        OptionSchema list = OptionSchema.stringList("items", "l", "d", null,
                value -> ((List<?>) value).contains("BAD") ? "validation.unknown-item" : null);
        OptionSchema.EditOutcome goodList = list.parseInput("STONE, DIRT");
        assertTrue(goodList.ok());
        assertEquals(List.of("STONE", "DIRT"), goodList.storedValue());
        OptionSchema.EditOutcome badList = list.parseInput("STONE, BAD");
        assertFalse(badList.ok());
        assertEquals("validation.unknown-item", badList.validationKey());

        OptionSchema map = OptionSchema.stringMap("speeds", "l", "d", null,
                MapValueType.DOUBLE,
                value -> ((Map<?, ?>) value).containsKey("BAD") ? "validation.positive-number" : null);
        OptionSchema.EditOutcome goodMap = map.parseInput("WOODEN:2.0, IRON:6.5");
        assertTrue(goodMap.ok());
        Map<?, ?> stored = (Map<?, ?>) goodMap.storedValue();
        assertEquals(2.0, stored.get("WOODEN"));
        assertEquals(6.5, stored.get("IRON"));
        assertFalse(map.parseInput("BAD:1").ok());
        assertEquals("validation.number", map.parseInput("WOODEN:abc").validationKey());
    }

    @Test
    void stringValidatorRejectsInvalidValue() {
        OptionSchema string = OptionSchema.string("tool", "l", "d", null,
                value -> String.valueOf(value).contains("BAD") ? "validation.unknown-item" : null);
        assertTrue(string.parseInput("IRON_PICKAXE").ok());
        assertTrue(string.parseInput("").ok());
        assertFalse(string.parseInput("BAD").ok());
    }
}
