package org.nguyendevs.advancedZombie.zombie;

import java.util.Set;

public final class ZombieProfile {

    private final String name;
    private final Set<String> abilities;
    private final double spawnChance;
    private final String toolName;

    public ZombieProfile(String name, Set<String> abilities, double spawnChance, String toolName) {
        this.name = name;
        this.abilities = Set.copyOf(abilities);
        this.spawnChance = spawnChance;
        this.toolName = toolName;
    }

    public String name() {
        return name;
    }

    public Set<String> abilities() {
        return abilities;
    }

    public boolean hasAbility(String id) {
        return abilities.contains(id);
    }

    public double spawnChance() {
        return spawnChance;
    }

    public String toolName() {
        return toolName;
    }
}
