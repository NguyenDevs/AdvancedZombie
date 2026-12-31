package org.nguyendevs.advancedZombie.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MigrationLogicTest {

    @Test
    void computesDisabledWorldsFromKnownWorldsInsteadOfCopyingEnabledList() {
        List<String> disabled = MigrationLogic.computeDisabledWorlds(
                List.of("world", "world_nether", "world_the_end"),
                List.of("world")
        );
        assertEquals(List.of("world_nether", "world_the_end"), disabled);
    }

    @Test
    void wildcardEnabledMeansNothingDisabled() {
        assertEquals(List.of(), MigrationLogic.computeDisabledWorlds(
                List.of("world", "world_nether"),
                List.of("*")
        ));
    }

    @Test
    void emptyEnabledListDisablesExistingWorlds() {
        assertEquals(List.of("world", "world_nether"), MigrationLogic.computeDisabledWorlds(
                List.of("world", "world_nether"),
                List.of()
        ));
    }
}
