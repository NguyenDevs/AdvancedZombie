package org.nguyendevs.advancedZombie.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ForceOfUndeadMathTest {

    @Test
    void convertsPercentToScalarModifier() {
        assertEquals(0.0, CombatMath.scalarModifier(0.0), 1.0E-9);
        assertEquals(0.2, CombatMath.scalarModifier(20.0), 1.0E-9);
        assertEquals(1.5, CombatMath.scalarModifier(150.0), 1.0E-9);
    }
}
