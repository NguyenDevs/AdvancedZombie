package org.nguyendevs.advancedZombie.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CriticalStrikeMathTest {

    @Test
    void addsConfiguredPercentOfBaseDamage() {
        assertEquals(10.0, CombatMath.applyCritical(10.0, 0.0), 1.0E-9);
        assertEquals(15.0, CombatMath.applyCritical(10.0, 50.0), 1.0E-9);
        assertEquals(12.5, CombatMath.applyCritical(10.0, 25.0), 1.0E-9);
    }
}
