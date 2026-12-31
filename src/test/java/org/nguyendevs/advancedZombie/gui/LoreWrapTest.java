package org.nguyendevs.advancedZombie.gui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoreWrapTest {

    @Test
    void wrapsLongTextAtWidth() {
        List<String> lines = LoreWrap.wrap("STONE, COBBLESTONE, DEEPSLATE, GRANITE, DIORITE, ANDESITE", 24);
        assertTrue(lines.size() > 1);
        for (String line : lines) {
            assertTrue(line.length() <= 24);
        }
        assertEquals("STONE, COBBLESTONE,", lines.get(0));
    }

    @Test
    void handlesEmptyAndLongSingleToken() {
        assertEquals(List.of(""), LoreWrap.wrap("", 10));
        List<String> lines = LoreWrap.wrap("ABCDEFGHIJKLMNOPQRSTUVWXYZ", 10);
        assertEquals(List.of("ABCDEFGHIJ", "KLMNOPQRST", "UVWXYZ"), lines);
    }
}
