package org.nguyendevs.advancedZombie.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class MigrationLogic {

    private MigrationLogic() {
    }

    public static List<String> computeDisabledWorlds(
            Collection<String> knownWorlds,
            List<String> oldEnabledWorlds
    ) {
        if (oldEnabledWorlds == null || oldEnabledWorlds.contains("*")) {
            return List.of();
        }
        Set<String> enabled = new HashSet<>(oldEnabledWorlds);
        List<String> disabled = new ArrayList<>();
        for (String world : knownWorlds) {
            if (!enabled.contains(world)) {
                disabled.add(world);
            }
        }
        Collections.sort(disabled);
        return List.copyOf(disabled);
    }
}
