package org.nguyendevs.advancedZombie.brain;

import com.destroystokyo.paper.entity.ai.GoalKey;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Zombie;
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
    private final Map<UUID, UUID> followerLeaders = new HashMap<>();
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

    public UUID findDiggerLeader(Zombie zombie, UUID targetId, double radius) {
        UUID selfId = zombie.getUniqueId();
        UUID assigned = followerLeaders.get(selfId);
        if (assigned != null) {
            ZombieBrainGoal assignedGoal = goals.get(assigned);
            if (assignedGoal != null && assignedGoal.isDigging()
                    && targetId.equals(assignedGoal.targetId())) {
                Zombie leader = assignedGoal.zombie();
                if (leader.isValid() && leader.getWorld().equals(zombie.getWorld())) {
                    return assigned;
                }
            }
            followerLeaders.remove(selfId);
        }
        double radiusSq = radius * radius;
        ZombieBrainGoal best = null;
        double bestDistance = Double.MAX_VALUE;
        for (ZombieBrainGoal goal : goals.values()) {
            if (goal.zombie() == zombie || !goal.isDigging()) {
                continue;
            }
            if (!targetId.equals(goal.targetId())) {
                continue;
            }
            Zombie other = goal.zombie();
            if (!other.isValid() || !other.getWorld().equals(zombie.getWorld())) {
                continue;
            }
            double distance = other.getLocation().distanceSquared(zombie.getLocation());
            if (distance <= radiusSq && distance < bestDistance) {
                bestDistance = distance;
                best = goal;
            }
        }
        if (best == null) {
            return null;
        }
        UUID leaderId = best.zombie().getUniqueId();
        followerLeaders.put(selfId, leaderId);
        return leaderId;
    }

    public void clearFollower(Zombie zombie) {
        followerLeaders.remove(zombie.getUniqueId());
    }

    public ZombieBrainGoal goal(UUID id) {
        return goals.get(id);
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
        UUID removedId = zombie.getUniqueId();
        followerLeaders.remove(removedId);
        followerLeaders.entrySet().removeIf(entry -> entry.getValue().equals(removedId));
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
        followerLeaders.clear();
        this.config = newConfig;
        for (Zombie zombie : tracked) {
            if (zombie.isValid()) {
                attachIfCandidate(zombie);
            }
        }
    }

    public void shutdown() {
        List<ZombieBrainGoal> snapshot = new ArrayList<>(goals.values());
        goals.clear();
        followerLeaders.clear();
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
