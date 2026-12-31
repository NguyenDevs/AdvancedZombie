package org.nguyendevs.advancedZombie.brain;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.ability.AbilityContext;
import org.nguyendevs.advancedZombie.config.PluginConfig;
import org.nguyendevs.advancedZombie.config.ToolProfile;
import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.Path;
import org.nguyendevs.advancedZombie.path.PathPlanner;
import org.nguyendevs.advancedZombie.path.PathResult;
import org.nguyendevs.advancedZombie.path.PathStep;
import org.nguyendevs.advancedZombie.path.Pos;
import org.nguyendevs.advancedZombie.path.WorldView;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class ZombieBrainGoal implements Goal<Zombie> {

    private static final double WALK_ARRIVE_SQ = 1.0;
    private static final double PUSHED_AWAY_SQ = 4.0;
    private static final int TARGET_SEARCH_INTERVAL = 40;

    private final ZombieGoalManager manager;
    private final Zombie zombie;
    private final GoalKey<Zombie> key;

    private UUID memory;
    private int nextTargetSearch;
    private int nextPlanTick;

    private UUID targetId;
    private Material plannedToolMaterial;
    private Pos stand;
    private Deque<Action> pendingActions;
    private Action currentAction;
    private int walkStartTick;

    public ZombieBrainGoal(ZombieGoalManager manager, Zombie zombie, GoalKey<Zombie> key) {
        this.manager = manager;
        this.zombie = zombie;
        this.key = key;
    }

    public Zombie zombie() {
        return zombie;
    }

    @Override
    public boolean shouldActivate() {
        int now = Bukkit.getCurrentTick();
        if (now < nextPlanTick) {
            return false;
        }
        PluginConfig config = manager.config();
        if (!config.enabled() || !zombie.isValid() || zombie.isDead() || !manager.isCandidate(zombie)) {
            return false;
        }
        ToolProfile tool = currentToolProfile(config);
        if (tool == null) {
            nextPlanTick = now + config.replanTicks();
            return false;
        }
        LivingEntity target = findTarget(config, now);
        if (target == null) {
            nextPlanTick = now + config.replanTicks();
            return false;
        }
        if (!manager.planningGate().tryAcquire(now, config.plansPerTick())) {
            return false;
        }
        nextPlanTick = now + config.replanTicks() + ThreadLocalRandom.current().nextInt(10);

        World world = zombie.getWorld();
        Location location = zombie.getLocation();
        Pos start = new Pos(location.getBlockX(), location.getBlockY(), location.getBlockZ());
        Location targetLocation = target.getLocation();
        Pos goal = new Pos(targetLocation.getBlockX(), targetLocation.getBlockY(), targetLocation.getBlockZ());

        AbilityContext abilityContext = new AbilityContext(
                zombie,
                config,
                tool,
                mainHand(),
                manager.protection(),
                Bukkit::getCurrentTick
        );
        List<MovementRule> rules = manager.abilities().rulesFor(abilityContext);
        WorldView view = new BukkitWorldView(world);
        PathPlanner planner = manager.planner();
        PathResult result = planner.plan(view, start, goal, rules, config.maxNodes());
        if (result.path().isEmpty()) {
            return false;
        }
        Optional<PathStep> blocking = result.path().map(Path::firstStepWithActions).orElse(Optional.empty());
        if (blocking.isEmpty()) {
            return false;
        }

        PathStep step = blocking.get();
        this.stand = step.from();
        this.pendingActions = new ArrayDeque<>(step.actions());
        this.targetId = target.getUniqueId();
        this.plannedToolMaterial = tool.material();
        this.memory = targetId;
        return true;
    }

    @Override
    public boolean shouldStayActive() {
        PluginConfig config = manager.config();
        if (!config.enabled() || !zombie.isValid() || zombie.isDead() || !manager.isCandidate(zombie)) {
            return false;
        }
        if (pendingActions == null && currentAction == null) {
            return false;
        }
        ToolProfile tool = currentToolProfile(config);
        if (tool == null || plannedToolMaterial == null || tool.material() != plannedToolMaterial) {
            return false;
        }
        Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
        double maxSq = config.maxTargetDistance() * config.maxTargetDistance();
        return isHuntable(target) && inRange(target, maxSq);
    }

    @Override
    public void start() {
        walkStartTick = Bukkit.getCurrentTick();
        currentAction = null;
    }

    @Override
    public void stop() {
        forceCancel();
    }

    @Override
    public void tick() {
        int now = Bukkit.getCurrentTick();
        PluginConfig config = manager.config();
        if (!zombie.isValid() || zombie.isDead() || pendingActions == null || stand == null) {
            fail(config);
            return;
        }
        ToolProfile tool = currentToolProfile(config);
        if (tool == null || plannedToolMaterial == null || tool.material() != plannedToolMaterial) {
            fail(config);
            return;
        }
        Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
        double maxSq = config.maxTargetDistance() * config.maxTargetDistance();
        if (!isHuntable(target) || !inRange(target, maxSq)) {
            fail(config);
            return;
        }

        World world = zombie.getWorld();
        Location standCenter = new Location(world, stand.x() + 0.5, stand.y(), stand.z() + 0.5);
        if (currentAction != null) {
            if (zombie.getLocation().distanceSquared(standCenter) > PUSHED_AWAY_SQ) {
                fail(config);
                return;
            }
            Action.Result result = currentAction.tick();
            if (result == Action.Result.RUNNING) {
                return;
            }
            if (result == Action.Result.FAILED) {
                currentAction.cancel();
                currentAction = null;
                failPlan(config);
                return;
            }
            currentAction = null;
        }

        while (currentAction == null) {
            if (pendingActions.isEmpty()) {
                pendingActions = null;
                stand = null;
                nextPlanTick = now + 2;
                if (zombie.isValid()) {
                    zombie.getPathfinder().stopPathfinding();
                }
                return;
            }
            if (zombie.getLocation().distanceSquared(standCenter) > WALK_ARRIVE_SQ) {
                if (now - walkStartTick > config.walkTimeoutTicks()) {
                    fail(config);
                    return;
                }
                zombie.getPathfinder().moveTo(standCenter, 1.0);
                return;
            }
            Action next = pendingActions.poll();
            if (next == null) {
                continue;
            }
            Action.Result startResult = next.start();
            if (startResult == Action.Result.FAILED) {
                next.cancel();
                failPlan(config);
                return;
            }
            currentAction = next;
            if (startResult == Action.Result.DONE) {
                currentAction = null;
                continue;
            }
            return;
        }
    }

    @Override
    public GoalKey<Zombie> getKey() {
        return key;
    }

    @Override
    public EnumSet<GoalType> getTypes() {
        return EnumSet.of(GoalType.MOVE, GoalType.LOOK);
    }

    public void forceCancel() {
        if (currentAction != null) {
            currentAction.cancel();
            currentAction = null;
        }
        pendingActions = null;
        stand = null;
        targetId = null;
        plannedToolMaterial = null;
        if (zombie.isValid()) {
            zombie.getPathfinder().stopPathfinding();
        }
    }

    private void fail(PluginConfig config) {
        forceCancel();
        nextPlanTick = Bukkit.getCurrentTick() + config.replanTicks();
    }

    private void failPlan(PluginConfig config) {
        if (currentAction != null) {
            currentAction.cancel();
            currentAction = null;
        }
        pendingActions = null;
        stand = null;
        targetId = null;
        plannedToolMaterial = null;
        nextPlanTick = Bukkit.getCurrentTick() + config.replanTicks();
        if (zombie.isValid()) {
            zombie.getPathfinder().stopPathfinding();
        }
    }

    private ItemStack mainHand() {
        if (zombie.getEquipment() == null) {
            return null;
        }
        return zombie.getEquipment().getItemInMainHand();
    }

    private ToolProfile currentToolProfile(PluginConfig config) {
        ItemStack hand = mainHand();
        if (hand == null || hand.getType().isAir()) {
            return null;
        }
        return config.toolProfile(hand.getType());
    }

    private LivingEntity findTarget(PluginConfig config, int now) {
        double max = config.maxTargetDistance();
        double maxSq = max * max;
        LivingEntity current = zombie.getTarget();
        if (current instanceof Player player) {
            if (isHuntable(player) && inRange(player, maxSq)) {
                memory = player.getUniqueId();
                return player;
            }
            zombie.setTarget(null);
        }

        Player remembered = memory == null ? null : Bukkit.getPlayer(memory);
        if (remembered != null && isHuntable(remembered) && inRange(remembered, maxSq)) {
            if (zombie.getTarget() != remembered) {
                zombie.setTarget(remembered);
            }
            return remembered;
        }
        memory = null;

        if (now < nextTargetSearch) {
            return null;
        }
        nextTargetSearch = now + TARGET_SEARCH_INTERVAL;
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Player player : zombie.getWorld().getPlayers()) {
            if (!isHuntable(player) || !inRange(player, maxSq)) {
                continue;
            }
            double distance = player.getLocation().distanceSquared(zombie.getLocation());
            if (distance < bestDistance) {
                bestDistance = distance;
                best = player;
            }
        }
        if (best != null) {
            memory = best.getUniqueId();
            zombie.setTarget(best);
        }
        return best;
    }

    private boolean inRange(Player player, double maxSq) {
        return player.getWorld().equals(zombie.getWorld())
                && player.getLocation().distanceSquared(zombie.getLocation()) <= maxSq;
    }

    private static boolean isHuntable(Player player) {
        if (player == null || !player.isOnline() || player.isDead()) {
            return false;
        }
        GameMode mode = player.getGameMode();
        return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
    }
}
