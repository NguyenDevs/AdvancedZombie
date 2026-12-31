package org.nguyendevs.advancedZombie.gui;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiLayoutTest {

    @Test
    void emptyLayoutHasNoSlots() {
        assertTrue(GuiLayout.slots(0).isEmpty());
    }

    @Test
    void slotsAreUniqueInContentAreaAndSpread() {
        for (int count = 1; count <= 45; count++) {
            List<Integer> slots = GuiLayout.slots(count);
            assertEquals(count, slots.size());
            assertEquals(count, new HashSet<>(slots).size());
            for (int slot : slots) {
                assertTrue(slot >= 0 && slot < 45);
            }
        }
    }

    @Test
    void singleItemIsCenteredAndManyItemsUseMultipleRows() {
        assertEquals(List.of(22), GuiLayout.slots(1));
        List<Integer> seven = GuiLayout.slots(7);
        assertEquals(7, seven.size());
        assertTrue(seven.stream().anyMatch(slot -> slot >= 9));
        assertTrue(seven.stream().anyMatch(slot -> slot >= 27));
        assertFalse(seven.stream().allMatch(slot -> slot < 9));
    }
}
