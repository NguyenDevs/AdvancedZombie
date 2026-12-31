package org.nguyendevs.advancedZombie.gui;

import org.junit.jupiter.api.Test;
import org.nguyendevs.advancedZombie.config.FeatureIds;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiSlotsTest {

    @Test
    void contentSlotArraysAreUniqueAndInsideContentArea() {
        Set<GuiSlots> buttonSlots = Set.of(
                GuiSlots.BUTTON_PREV, GuiSlots.BUTTON_BACK, GuiSlots.BUTTON_PAGE,
                GuiSlots.BUTTON_CLOSE, GuiSlots.BUTTON_NEXT, GuiSlots.MAIN_GENERAL, GuiSlots.MAIN_CLOSE
        );
        for (GuiSlots value : GuiSlots.values()) {
            int[] slots = value.slots();
            if (buttonSlots.contains(value)) {
                assertEquals(1, slots.length);
                assertTrue(slots[0] >= 45 && slots[0] < 54, value.name());
                continue;
            }
            assertTrue(slots.length > 0, value.name());
            Set<Integer> seen = new HashSet<>();
            for (int slot : slots) {
                assertTrue(slot >= 0 && slot < 45, value.name() + " slot " + slot);
                assertTrue(seen.add(slot), value.name() + " duplicate slot " + slot);
            }
        }
    }

    @Test
    void everyFeatureHasSlotList() {
        for (String id : FeatureIds.ALL) {
            GuiSlots slots = GuiSlots.forFeature(id);
            assertTrue(slots.slots().length > 0);
        }
        assertTrue(GuiSlots.MAIN_FEATURES.slots().length >= FeatureIds.ALL.size());
        assertEquals(3, GuiSlots.FEATURE_TANKY_MONSTERS.slots().length);
        assertEquals(12, GuiSlots.FEATURE_SILVERFISH_SUMMON.slots().length);
        assertEquals(12, GuiSlots.FEATURE_BREAK_BLOCK.slots().length);
        assertEquals(11, GuiSlots.GENERAL_CONFIG.slots().length);
        assertEquals(4, GuiSlots.MAIN_FEATURES.slots()[0]);
        assertEquals(9, GuiSlots.FEATURE_ZOMBIE_ATTRIBUTES.slots().length);
    }
}
