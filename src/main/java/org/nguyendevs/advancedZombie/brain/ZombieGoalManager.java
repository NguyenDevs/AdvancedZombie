package org.nguyendevs.advancedZombie.brain;

import com.destroystokyo.paper.entity.ai.GoalKey;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.nguyendevs.advancedZombie.AdvancedZombie;
import org.nguyendevs.advancedZombie.ability.AbilityContext;
import org.nguyendevs.advancedZombie.ability.AbilityRegistry;
import org.nguyendevs.advancedZombie.ability.AbilityServices;
import org.nguyendevs.advancedZombie.config.ConfigBundle;
import org.nguyendevs.advancedZombie.path.PathPlanner;
import org.nguyendevs.advancedZombie.protection.ProtectionHook;
import org.nguyendevs.advancedZombie.zombie.ZombieProfile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class ZombieGoalManager {

    private final AdvancedZombie plugin;
    private final GoalKey<Zombie> key;
    private final NamespacedKey profileKey;
    private final NamespacedKey legacyMarkKey;
    private final AbilityRegistry abilities;
    private final ProtectionHook protection;
    private final PathPlanner planner;
    private final PlanningGate planningGate;
    private final Map<UUID, ZombieBrainGoal> goals = new HashMap<>();
    private ConfigBundle config;

    public ZombieGoalManager(
            AdvancedZombie plugin,
            GoalKey<Zombie> key,
            ConfigBundle config,
            AbilityRegistry abilities,
            ProtectionHook protection,
            PathPlanner planner,
            PlanningGate planningGate
    ) {
        this.plugin = plugin;
        this.key = key;
        this.profileKey = new NamespacedKey(plugin, "profile");
        this.legacyMarkKey = new NamespacedKey(plugin, "enabled");
        this.config = config;
        this.abilities = abilities;
        this.protection = protection;
        this.planner = planner;
        this.planningGate = planningGate;
    }

    public ConfigBundle config() {
        return config;
    }

    public AbilityRegistry abilities() {
        return abilities;
    }

    public ProtectionHook protection() {
        return protection;
    }

    public PathPlanner planner() {
        return planner;
    }

    public PlanningGate planningGate() {
        return planningGate;
    }

    public NamespacedKey profileKey() {
        return profileKey;
    }

    public AbilityServices services() {
        return services(config);
    }

    private AbilityServices services(ConfigBundle bundle) {
        return new AbilityServices(plugin, bundle, protection, Bukkit::getCurrentTick);
    }

    public AbilityContext context(Zombie zombie, ZombieProfile profile) {
        return new AbilityContext(services(), zombie, profile);
    }

    public Optional<ZombieProfile> storedProfile(Zombie zombie) {
        String name = zombie.getPersistentDataContainer().get(profileKey, PersistentDataType.STRING);
        if (name != null) {
            Optional<ZombieProfile> profile = config.profiles().profile(name);
            if (profile.isPresent()) {
                return profile;
            }
        }
        if (zombie.getPersistentDataContainer().has(legacyMarkKey, PersistentDataType.BYTE)) {
            ZombieProfile defaultProfile = config.profiles().defaultProfile();
            if (defaultProfile != null) {
                zombie.getPersistentDataContainer().set(profileKey, PersistentDataType.STRING, defaultProfile.name());
                return Optional.of(defaultProfile);
            }
        }
        return Optional.empty();
    }

    public Optional<ZombieProfile> activeProfile(Zombie zombie) {
        if (!zombie.isValid() || zombie.isDead()) {
            return Optional.empty();
        }
        String worldName = zombie.getWorld().getName();
        if (!config.global().isWorldEnabled(worldName)) {
            return Optional.empty();
        }
        return storedProfile(zombie);
    }

    public void assignProfile(Zombie zombie, ZombieProfile profile) {
        zombie.getPersistentDataContainer().set(profileKey, PersistentDataType.STRING, profile.name());
        String toolName = profile.toolName();
        if (toolName != null && zombie.getEquipment() != null) {
            Material material = Material.matchMaterial(toolName);
            if (material != null && material.isItem()) {
                zombie.getEquipment().setItemInMainHand(new ItemStack(material));
                zombie.getEquipment().setItemInMainHandDropChance(0.0f);
            }
        }
    }

    public void start() {
        for (World world : Bukkit.getWorlds()) {
            for (Zombie zombie : world.getEntitiesByClass(Zombie.class)) {
                attachIfCandidate(zombie);
            }
        }
    }

    public void attachIfCandidate(Zombie zombie) {
        if (activeProfile(zombie).isPresent()) {
            attach(zombie);
        }
    }

    public void attach(Zombie zombie) {
        if (!zombie.isValid()) {
            return;
        }
        Optional<ZombieProfile> profile = activeProfile(zombie);
        if (profile.isEmpty()) {
            return;
        }
        UUID id = zombie.getUniqueId();
        ZombieBrainGoal existing = goals.get(id);
        if (existing != null && Bukkit.getMobGoals().hasGoal(zombie, key)) {
            return;
        }
        if (Bukkit.getMobGoals().hasGoal(zombie, key)) {
            Bukkit.getMobGoals().removeGoal(zombie, key);
        }
        ZombieBrainGoal goal = new ZombieBrainGoal(this, zombie, key);
        Bukkit.getMobGoals().addGoal(zombie, 1, goal);
        goals.put(id, goal);
        abilities.fireSpawn(context(zombie, profile.get()));
    }

    public void forceCancel(Zombie zombie) {
        ZombieBrainGoal goal = goals.get(zombie.getUniqueId());
        if (goal != null) {
            goal.forceCancel();
        }
    }

    public void clearAbilities(Zombie zombie) {
        storedProfile(zombie).ifPresent(profile ->
                abilities.clear(new AbilityContext(services(), zombie, profile)));
    }

    public void forget(Zombie zombie) {
        ZombieBrainGoal goal = goals.remove(zombie.getUniqueId());
        if (goal != null) {
            goal.forceCancel();
        }
        storedProfile(zombie).ifPresent(profile ->
                abilities.clear(new AbilityContext(services(), zombie, profile)));
        if (zombie.isValid() && Bukkit.getMobGoals().hasGoal(zombie, key)) {
            Bukkit.getMobGoals().removeGoal(zombie, key);
        }
    }

    public void reloadConfig(ConfigBundle newConfig) {
        ConfigBundle oldConfig = this.config;
        List<TrackedZombie> tracked = new ArrayList<>();
        for (ZombieBrainGoal goal : new ArrayList<>(goals.values())) {
            Zombie zombie = goal.zombie();
            tracked.add(new TrackedZombie(zombie, storedProfileWith(oldConfig, zombie)));
            if (zombie.isValid()) {
                storedProfileWith(oldConfig, zombie).ifPresent(profile ->
                        abilities.clear(new AbilityContext(services(oldConfig), zombie, profile)));
                goal.forceCancel();
                if (Bukkit.getMobGoals().hasGoal(zombie, key)) {
                    Bukkit.getMobGoals().removeGoal(zombie, key);
                }
            }
        }
        goals.clear();
        this.config = newConfig;
        for (TrackedZombie entry : tracked) {
            Zombie zombie = entry.zombie();
            if (zombie.isValid()) {
                attachIfCandidate(zombie);
            }
        }
    }

    public void shutdown() {
        List<ZombieBrainGoal> snapshot = new ArrayList<>(goals.values());
        goals.clear();
        for (ZombieBrainGoal goal : snapshot) {
            Zombie zombie = goal.zombie();
            if (zombie.isValid()) {
                storedProfile(zombie).ifPresent(profile ->
                        abilities.clear(new AbilityContext(services(), zombie, profile)));
                goal.forceCancel();
                if (Bukkit.getMobGoals().hasGoal(zombie, key)) {
                    Bukkit.getMobGoals().removeGoal(zombie, key);
                }
            } else {
                goal.forceCancel();
            }
        }
        abilities.shutdown();
    }

    private Optional<ZombieProfile> storedProfileWith(ConfigBundle bundle, Zombie zombie) {
        String name = zombie.getPersistentDataContainer().get(profileKey, PersistentDataType.STRING);
        if (name != null) {
            Optional<ZombieProfile> profile = bundle.profiles().profile(name);
            if (profile.isPresent()) {
                return profile;
            }
        }
        if (zombie.getPersistentDataContainer().has(legacyMarkKey, PersistentDataType.BYTE)) {
            ZombieProfile defaultProfile = bundle.profiles().defaultProfile();
            if (defaultProfile != null) {
                return Optional.of(defaultProfile);
            }
        }
        return Optional.empty();
    }

    private record TrackedZombie(Zombie zombie, Optional<ZombieProfile> oldProfile) {
    }
}
