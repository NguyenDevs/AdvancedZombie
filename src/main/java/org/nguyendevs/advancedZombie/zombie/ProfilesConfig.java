package org.nguyendevs.advancedZombie.zombie;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class ProfilesConfig {

    private final Map<String, ZombieProfile> profiles;

    public ProfilesConfig(Collection<ZombieProfile> profiles) {
        Map<String, ZombieProfile> map = new LinkedHashMap<>();
        for (ZombieProfile profile : profiles) {
            map.put(profile.name(), profile);
        }
        this.profiles = java.util.Collections.unmodifiableMap(map);
    }

    public Optional<ZombieProfile> profile(String name) {
        return Optional.ofNullable(profiles.get(name));
    }

    public ZombieProfile defaultProfile() {
        return profiles.get("default");
    }

    public Collection<ZombieProfile> all() {
        return profiles.values();
    }

    public Map<String, ZombieProfile> asMap() {
        return profiles;
    }

    public Optional<ZombieProfile> rollSpawn(double rollPercent) {
        double roll = rollPercent;
        for (ZombieProfile profile : profiles.values()) {
            if (profile.spawnChance() <= 0.0) {
                continue;
            }
            if (roll < profile.spawnChance()) {
                return Optional.of(profile);
            }
            roll -= profile.spawnChance();
        }
        return Optional.empty();
    }
}
