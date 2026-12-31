package org.nguyendevs.advancedZombie.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArmorPiercingMathTest {

    @Test
    void takesConfiguredPercentOfCurrentHealth() {
        assertEquals(2.5, CombatMath.armorPiercingDamage(20.0, 12.5, 1.0), 1.0E-9);
        assertEquals(0.0, CombatMath.armorPiercingDamage(1.0, 50.0, 1.0), 1.0E-9);
        assertEquals(0.0, CombatMath.armorPiercingDamage(0.5, 50.0, 1.0), 1.0E-9);
    }

    @Test
    void armorPiercingNeverReducesHealthAtOrBelowLeaveHealth() {
        double damage = CombatMath.armorPiercingDamage(4.0, 100.0, 1.0);
        assertEquals(3.0, damage, 1.0E-9);
        assertEquals(1.0, 4.0 - damage, 1.0E-9);
    }

    @Test
    void combinedHitOrderIsArmorPiercingThenCriticalThenNonLethalCap() {
        // Base 100 is replaced by 25% of 20 HP = 5, then +50% crit = 7.5, cap = 20 - 1 = 19.
        double result = CombatMath.resolveAttackDamage(100.0, true, 20.0, 25.0, 1.0, true, 50.0);
        assertEquals(7.5, result, 1.0E-9);

        // A huge crit must still be capped so armor piercing cannot kill.
        double lethal = CombatMath.resolveAttackDamage(100.0, true, 4.0, 100.0, 1.0, true, 500.0);
        assertEquals(3.0, lethal, 1.0E-9);
        assertEquals(1.0, 4.0 - lethal, 1.0E-9);
    }
}
