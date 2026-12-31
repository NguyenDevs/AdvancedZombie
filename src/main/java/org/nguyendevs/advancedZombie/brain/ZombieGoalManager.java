package org.nguyendevs.advancedZombie.brain;

import com.destroystokyo.paper.entity.ai.GoalKey;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Zombie;
import org.bukkit.scheduler.BukkitTask;
import org.nguyendevs.advancedZombie.AdvancedZombie;
import org.nguyendevs.advancedZombie.ability.AbilityContext;
import org.nguyendevs.advancedZombie.ability.AbilityRegistry;
import org.nguyendevs.advancedZombie.ability.AbilityServices;
import org.nguyendevs.advancedZombie.config.ConfigBundle;
import org.nguyendevs.advancedZombie.path.PathPlanner;
import org.nguyendevs.advancedZombie.protection.ProtectionHook;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ZombieGoalManager {

    private final AdvancedZombie plugin;
    private final GoalKey<Zombie> key;
    private final AbilityRegistry abilities;
    private final ProtectionHook protection;
    private final PathPlanner planner;
    private final PlanningGate planningGate;
    private final Map<UUID, ZombieBrainGoal> goals = new HashMap<>();
    private ConfigBundle config;
    private BukkitTask maintenanceTask;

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

    public AbilityServices services() {
        return services(config);
    }

    private AbilityServices services(ConfigBundle bundle) {
        return new AbilityServices(plugin, bundle, protection, Bukkit::getCurrentTick);
    }

    public AbilityContext context(Zombie zombie) {
        return new AbilityContext(services(), zombie);
    }

    public boolean isActiveZombie(Zombie zombie) {
        return zombie.isValid() && !zombie.isDead()
                && isWorldEnabled(zombie);
    }

    public boolean isWorldEnabled(Zombie zombie) {
        return config.global().isWorldEnabled(zombie.getWorld().getName());
    }

    public void start() {
        attachAllLoaded();
        if (maintenanceTask == null) {
            maintenanceTask = Bukkit.getScheduler().runTaskTimer(plugin, this::maintain, 20L, 20L);
        }
    }

    private void attachAllLoaded() {
        for (World world : Bukkit.getWorlds()) {
            if (!config.global().isWorldEnabled(world.getName())) {
                continue;
            }
            for (Zombie zombie : world.getEntitiesByClass(Zombie.class)) {
                attachIfCandidate(zombie);
            }
        }
    }

    private void maintain() {
        goals.entrySet().removeIf(entry -> {
            ZombieBrainGoal goal = entry.getValue();
            Zombie zombie = goal.zombie();
            return !zombie.isValid() || zombie.isDead();
        });
        for (World world : Bukkit.getWorlds()) {
            if (!config.global().isWorldEnabled(world.getName())) {
                continue;
            }
            for (Zombie zombie : world.getEntitiesByClass(Zombie.class)) {
                if (!isActiveZombie(zombie)) {
                    continue;
                }
                if (goals.get(zombie.getUniqueId()) == null
                        || !Bukkit.getMobGoals().hasGoal(zombie, key)) {
                    attach(zombie);
                } else {
                    abilities.fireSpawn(context(zombie));
                }
            }
        }
    }

    public void attachIfCandidate(Zombie zombie) {
        if (isActiveZombie(zombie)) {
            attach(zombie);
        }
    }

    public void attach(Zombie zombie) {
        if (!isActiveZombie(zombie)) {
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
        Bukkit.getMobGoals().addGoal(zombie, 0, goal);
        goals.put(id, goal);
        abilities.fireSpawn(context(zombie));
    }

    public void forceCancel(Zombie zombie) {
        ZombieBrainGoal goal = goals.get(zombie.getUniqueId());
        if (goal != null) {
            goal.forceCancel();
        }
    }

    public void clearAbilities(Zombie zombie) {
        abilities.clear(new AbilityContext(services(), zombie));
    }

    public void forget(Zombie zombie) {
        ZombieBrainGoal goal = goals.remove(zombie.getUniqueId());
        if (goal != null) {
            goal.forceCancel();
        }
        abilities.clear(new AbilityContext(services(), zombie));
        if (zombie.isValid() && Bukkit.getMobGoals().hasGoal(zombie, key)) {
            Bukkit.getMobGoals().removeGoal(zombie, key);
        }
    }

    public void reloadConfig(ConfigBundle newConfig) {
        ConfigBundle oldConfig = this.config;
        List<Zombie> tracked = new ArrayList<>();
        for (ZombieBrainGoal goal : new ArrayList<>(goals.values())) {
            Zombie zombie = goal.zombie();
            tracked.add(zombie);
            if (zombie.isValid()) {
                abilities.clear(new AbilityContext(services(oldConfig), zombie));
                goal.forceCancel();
                if (Bukkit.getMobGoals().hasGoal(zombie, key)) {
                    Bukkit.getMobGoals().removeGoal(zombie, key);
                }
            }
        }
        goals.clear();
        this.config = newConfig;
        for (Zombie zombie : tracked) {
            if (zombie.isValid()) {
                attachIfCandidate(zombie);
            }
        }
    }

    public void shutdown() {
        if (maintenanceTask != null) {
            maintenanceTask.cancel();
            maintenanceTask = null;
        }
        List<ZombieBrainGoal> snapshot = new ArrayList<>(goals.values());
        goals.clear();
        for (ZombieBrainGoal goal : snapshot) {
            Zombie zombie = goal.zombie();
            goal.forceCancel();
            if (zombie.isValid()) {
                abilities.clear(new AbilityContext(services(), zombie));
                if (Bukkit.getMobGoals().hasGoal(zombie, key)) {
                    Bukkit.getMobGoals().removeGoal(zombie, key);
                }
            }
        }
        abilities.shutdown();
    }
}
