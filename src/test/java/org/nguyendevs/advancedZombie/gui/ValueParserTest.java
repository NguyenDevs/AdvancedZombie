package org.nguyendevs.advancedZombie.gui;

import org.junit.jupiter.api.Test;
import org.nguyendevs.advancedZombie.gui.input.ParseError;
import org.nguyendevs.advancedZombie.gui.input.ValueParser;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValueParserTest {

    @Test
    void parsesIntegersAndEnforcesRange() {
        assertEquals(5, ValueParser.parseInteger(" 5 ", 1, 10).value());
        assertEquals(ParseError.INTEGER, ValueParser.parseInteger("abc", 1, 10).error());
        assertEquals(ParseError.INTEGER, ValueParser.parseInteger("", 1, 10).error());
        assertEquals(ParseError.RANGE, ValueParser.parseInteger("0", 1, 10).error());
        assertEquals(ParseError.RANGE, ValueParser.parseInteger("11", 1, 10).error());
    }

    @Test
    void parsesDoublesAndEnforcesRange() {
        assertEquals(2.5, ValueParser.parseDouble("2.5", 0.0, 100.0).value(), 1.0E-9);
        assertEquals(ParseError.NUMBER, ValueParser.parseDouble("NaN", 0.0, 100.0).error());
        assertEquals(ParseError.NUMBER, ValueParser.parseDouble("1e999", 0.0, 100.0).error());
        assertEquals(ParseError.RANGE, ValueParser.parseDouble("100.1", 0.0, 100.0).error());
    }

    @Test
    void parsesListsAndRejectsEmptyEntries() {
        ValueParser.ParseResult<List<String>> list = ValueParser.parseList("STONE, DIRT , GRASS_BLOCK");
        assertTrue(list.ok());
        assertEquals(List.of("STONE", "DIRT", "GRASS_BLOCK"), list.value());
        assertTrue(ValueParser.parseList("").ok());
        assertTrue(ValueParser.parseList("   ").value().isEmpty());
        assertEquals(ParseError.LIST_ITEM, ValueParser.parseList("STONE,,DIRT").error());
    }

    @Test
    void parsesStringMapsAndRejectsBadOrDuplicateEntries() {
        ValueParser.ParseResult<Map<String, String>> map = ValueParser.parseMap("WOODEN:2.0, IRON:6.0");
        assertTrue(map.ok());
        assertEquals("2.0", map.value().get("WOODEN"));
        assertEquals("6.0", map.value().get("IRON"));
        assertTrue(ValueParser.parseMap("").value().isEmpty());
        assertEquals(ParseError.MAP_FORMAT, ValueParser.parseMap("NOVALUE").error());
        assertEquals(ParseError.MAP_FORMAT, ValueParser.parseMap(":2.0").error());
        assertEquals(ParseError.MAP_DUPLICATE, ValueParser.parseMap("A:1, A:2").error());
    }

    @Test
    void parseErrorsAreNotOk() {
        assertFalse(ValueParser.parseInteger("x", 0, 1).ok());
        assertTrue(ValueParser.parseInteger("1", 0, 1).ok());
    }
}
