package org.nguyendevs.advancedZombie.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SilverfishMathTest {

    @Test
    void randomCountAlwaysStaysWithinInclusiveRange() {
        assertEquals(2, SilverfishMath.count(2, 4, 0.0));
        assertEquals(2, SilverfishMath.count(2, 4, 0.33));
        assertEquals(3, SilverfishMath.count(2, 4, 0.34));
        assertEquals(4, SilverfishMath.count(2, 4, 0.67));
        assertEquals(4, SilverfishMath.count(2, 4, 0.999));
        assertEquals(4, SilverfishMath.count(2, 4, 1.0));
        assertEquals(3, SilverfishMath.count(3, 3, 0.5));

        for (int i = 0; i < 1000; i++) {
            int value = SilverfishMath.count(1, 6, i / 1000.0);
            assertTrue(value >= 1 && value <= 6);
        }
    }

    @Test
    void debuffDurationStaysWithinMinMaxRange() {
        assertEquals(60, SilverfishMath.debuffTicks(3.0, 8.0, 0.0));
        assertEquals(110, SilverfishMath.debuffTicks(3.0, 8.0, 0.5));
        assertEquals(160, SilverfishMath.debuffTicks(3.0, 8.0, 1.0));
        for (int i = 0; i <= 100; i++) {
            int ticks = SilverfishMath.debuffTicks(3.0, 8.0, i / 100.0);
            assertTrue(ticks >= 60 && ticks <= 160);
        }
    }
}
