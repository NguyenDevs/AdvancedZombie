package org.nguyendevs.advancedZombie.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UndeadRageMathTest {

    @Test
    void convertsConfiguredSecondsToTicks() {
        assertEquals(100, UndeadRageMath.durationTicks(5.0));
        assertEquals(2, UndeadRageMath.durationTicks(0.1));
        assertEquals(1, UndeadRageMath.durationTicks(0.01));
    }

    @Test
    void activeUntilExpiryTick() {
        assertTrue(UndeadRageMath.isActive(100, 0));
        assertTrue(UndeadRageMath.isActive(100, 99));
        assertFalse(UndeadRageMath.isActive(100, 100));
        assertFalse(UndeadRageMath.isActive(100, 101));
    }
}
