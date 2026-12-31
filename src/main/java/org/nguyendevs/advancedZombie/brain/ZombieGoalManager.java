package org.nguyendevs.advancedZombie.brain;

import com.destroystokyo.paper.entity.ai.GoalKey;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Zombie;
import org.bukkit.persistence.PersistentDataType;
import org.nguyendevs.advancedZombie.AdvancedZombie;
import org.nguyendevs.advancedZombie.ability.AbilityRegistry;
import org.nguyendevs.advancedZombie.config.PluginConfig;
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
    private final NamespacedKey markKey;
    private final AbilityRegistry abilities;
    private final ProtectionHook protection;
    private final PathPlanner planner;
    private final PlanningGate planningGate;
    private final Map<UUID, ZombieBrainGoal> goals = new HashMap<>();
    private PluginConfig config;

    public ZombieGoalManager(
            AdvancedZombie plugin,
            GoalKey<Zombie> key,
            NamespacedKey markKey,
            PluginConfig config,
            AbilityRegistry abilities,
            ProtectionHook protection,
            PathPlanner planner,
            PlanningGate planningGate
    ) {
        this.plugin = plugin;
        this.key = key;
        this.markKey = markKey;
        this.config = config;
        this.abilities = abilities;
        this.protection = protection;
        this.planner = planner;
        this.planningGate = planningGate;
    }

    public PluginConfig config() {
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

    public NamespacedKey markKey() {
        return markKey;
    }

    public boolean isMarked(Zombie zombie) {
        return zombie.getPersistentDataContainer().has(markKey, PersistentDataType.BYTE);
    }

    public void mark(Zombie zombie) {
        zombie.getPersistentDataContainer().set(markKey, PersistentDataType.BYTE, (byte) 1);
    }

    public boolean isCandidate(Zombie zombie) {
        if (!zombie.isValid() || zombie.isDead()) {
            return false;
        }
        return config.isActiveFor(zombie.getWorld().getName(), isMarked(zombie));
    }

    public void start() {
        for (World world : Bukkit.getWorlds()) {
            for (Zombie zombie : world.getEntitiesByClass(Zombie.class)) {
                attachIfCandidate(zombie);
            }
        }
    }

    public void attachIfCandidate(Zombie zombie) {
        if (isCandidate(zombie)) {
            attach(zombie);
        }
    }

    public void attach(Zombie zombie) {
        if (!zombie.isValid()) {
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
    }

    public void forceCancel(Zombie zombie) {
        ZombieBrainGoal goal = goals.get(zombie.getUniqueId());
        if (goal != null) {
            goal.forceCancel();
        }
    }

    public void forget(Zombie zombie) {
        ZombieBrainGoal goal = goals.remove(zombie.getUniqueId());
        if (goal != null) {
            goal.forceCancel();
        }
        if (zombie.isValid() && Bukkit.getMobGoals().hasGoal(zombie, key)) {
            Bukkit.getMobGoals().removeGoal(zombie, key);
        }
    }

    public void reloadConfig(PluginConfig newConfig) {
        this.config = newConfig;
        for (World world : Bukkit.getWorlds()) {
            for (Zombie zombie : world.getEntitiesByClass(Zombie.class)) {
                if (isCandidate(zombie)) {
                    attach(zombie);
                } else {
                    ZombieBrainGoal goal = goals.remove(zombie.getUniqueId());
                    if (goal != null) {
                        goal.forceCancel();
                    }
                    if (zombie.isValid() && Bukkit.getMobGoals().hasGoal(zombie, key)) {
                        Bukkit.getMobGoals().removeGoal(zombie, key);
                    }
                }
            }
        }
    }

    public void shutdown() {
        List<ZombieBrainGoal> snapshot = new ArrayList<>(goals.values());
        goals.clear();
        for (ZombieBrainGoal goal : snapshot) {
            goal.forceCancel();
            Zombie zombie = goal.zombie();
            if (zombie.isValid() && Bukkit.getMobGoals().hasGoal(zombie, key)) {
                Bukkit.getMobGoals().removeGoal(zombie, key);
            }
        }
    }
}
