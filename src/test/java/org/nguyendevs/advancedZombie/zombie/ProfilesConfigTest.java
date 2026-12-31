package org.nguyendevs.advancedZombie.zombie;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfilesConfigTest {

    @Test
    void selectsProfileByCumulativeSpawnChance() {
        ZombieProfile a = new ZombieProfile("a", Set.of("break-block"), 20.0, null);
        ZombieProfile b = new ZombieProfile("b", Set.of("break-block"), 30.0, null);
        ZombieProfile c = new ZombieProfile("c", Set.of("break-block"), 10.0, null);
        ProfilesConfig config = new ProfilesConfig(List.of(a, b, c));

        assertEquals("a", config.rollSpawn(0.0).orElseThrow().name());
        assertEquals("a", config.rollSpawn(19.99).orElseThrow().name());
        assertEquals("b", config.rollSpawn(20.0).orElseThrow().name());
        assertEquals("b", config.rollSpawn(49.99).orElseThrow().name());
        assertEquals("c", config.rollSpawn(50.0).orElseThrow().name());
        assertEquals("c", config.rollSpawn(59.99).orElseThrow().name());
        assertTrue(config.rollSpawn(60.0).isEmpty());
    }

    @Test
    void zeroChanceProfileIsNeverSelected() {
        ZombieProfile zero = new ZombieProfile("zero", Set.of("break-block"), 0.0, null);
        ZombieProfile only = new ZombieProfile("only", Set.of("break-block"), 5.0, null);
        ProfilesConfig config = new ProfilesConfig(List.of(zero, only));

        assertEquals("only", config.rollSpawn(0.0).orElseThrow().name());
        assertEquals("only", config.rollSpawn(4.99).orElseThrow().name());
        assertTrue(config.rollSpawn(5.0).isEmpty());
    }
}
