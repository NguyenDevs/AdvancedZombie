package org.nguyendevs.advancedZombie.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DamageReductionMathTest {

    @Test
    void reducesDamageByConfiguredPercent() {
        assertEquals(10.0, CombatMath.applyDamageReduction(10.0, 0.0), 1.0E-9);
        assertEquals(7.0, CombatMath.applyDamageReduction(10.0, 30.0), 1.0E-9);
        assertEquals(0.0, CombatMath.applyDamageReduction(10.0, 100.0), 1.0E-9);
        assertEquals(0.0, CombatMath.applyDamageReduction(10.0, 150.0), 1.0E-9);
    }

    @Test
    void voidAndKillAreNotReducible() {
        assertFalse(CombatMath.isReducibleDamageCause("VOID"));
        assertFalse(CombatMath.isReducibleDamageCause("KILL"));
        assertTrue(CombatMath.isReducibleDamageCause("FALL"));
        assertTrue(CombatMath.isReducibleDamageCause("ENTITY_ATTACK"));
    }
}
