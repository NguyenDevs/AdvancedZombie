package org.nguyendevs.advancedZombie.brain;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.Material;
import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.action.BreakBlockAction;
import org.nguyendevs.advancedZombie.ability.AbilityContext;
import org.nguyendevs.advancedZombie.config.ConfigBundle;
import org.nguyendevs.advancedZombie.config.GlobalConfig;
import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.Path;
import org.nguyendevs.advancedZombie.path.PathPlanner;
import org.nguyendevs.advancedZombie.path.PathResult;
import org.nguyendevs.advancedZombie.path.PathStep;
import org.nguyendevs.advancedZombie.path.Pos;
import org.nguyendevs.advancedZombie.path.WorldView;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class ZombieBrainGoal implements Goal<Zombie> {

    private static final double WALK_ARRIVE_SQ = 0.64;
    private static final double PUSHED_AWAY_SQ = 4.0;

    private final ZombieGoalManager manager;
    private final Zombie zombie;
    private final GoalKey<Zombie> key;

    private UUID memory;
    private int nextTargetSearch;
    private int nextPlanTick;

    private UUID targetId;
    private Pos stand;
    private List<PathStep> actionSteps;
    private int actionStepIndex;
    private Deque<Action> pendingActions;
    private Action currentAction;
    private int walkStartTick;
    private int nextMoveTick;

    public ZombieBrainGoal(ZombieGoalManager manager, Zombie zombie, GoalKey<Zombie> key) {
        this.manager = manager;
        this.zombie = zombie;
        this.key = key;
    }

    public Zombie zombie() {
        return zombie;
    }

    public boolean isDigging() {
        return actionSteps != null && !actionSteps.isEmpty();
    }

    public UUID targetId() {
        return targetId;
    }

    public List<AssistTarget> remainingBreakTargets() {
        if (actionSteps == null) {
            return List.of();
        }
        List<AssistTarget> targets = new ArrayList<>();
        for (int i = actionStepIndex; i < actionSteps.size(); i++) {
            for (Action action : actionSteps.get(i).actions()) {
                if (action instanceof BreakBlockAction breakAction) {
                    targets.add(new AssistTarget(breakAction.targetPos(), breakAction.expectedType()));
                }
            }
        }
        return targets;
    }

    public record AssistTarget(Pos pos, Material material) {
    }

    @Override
    public boolean shouldActivate() {
        int now = Bukkit.getCurrentTick();
        if (now < nextPlanTick) {
            return false;
        }
        ConfigBundle config = manager.config();
        if (!manager.isActiveZombie(zombie) || !config.breakBlock().enabled()) {
            return false;
        }
        GlobalConfig global = config.global();
        LivingEntity target = findTarget(config, now);
        if (target == null) {
            nextPlanTick = now + global.replanTicks();
            return false;
        }
        if (!manager.planningGate().tryAcquire(now, global.plansPerTick())) {
            return false;
        }
        int jitter = global.replanJitterTicks() > 0
                ? ThreadLocalRandom.current().nextInt(global.replanJitterTicks() + 1)
                : 0;
        nextPlanTick = now + global.replanTicks() + jitter;

        World world = zombie.getWorld();
        Location location = zombie.getLocation();
        Pos start = new Pos(location.getBlockX(), location.getBlockY(), location.getBlockZ());
        Location targetLocation = target.getLocation();
        Pos goal = new Pos(targetLocation.getBlockX(), targetLocation.getBlockY(), targetLocation.getBlockZ());

        AbilityContext abilityContext = manager.context(zombie);
        PathPlanner planner = manager.planner();
        WorldView view = new BukkitWorldView(world);
        List<MovementRule> walkRules = manager.abilities().baseMovementRules(abilityContext);
        PathResult walkResult = planner.plan(view, start, goal, walkRules, global.maxNodes());
        if (walkResult.path().isPresent()) {
            manager.clearFollower(zombie);
            return false;
        }
        double shareRadius = config.breakBlock().digShareRadius();
        UUID leaderId = shareRadius > 0.0
                ? manager.findDiggerLeader(zombie, target.getUniqueId(), shareRadius)
                : null;
        if (leaderId != null) {
            ZombieBrainGoal leader = manager.goal(leaderId);
            if (leader != null && tryAssistPlan(leader, abilityContext, target, start)) {
                return true;
            }
            nextPlanTick = now + Math.max(5, global.replanTicks() / 2);
            return false;
        }
        List<MovementRule> rules = manager.abilities().movementRules(abilityContext);
        PathResult result = planner.plan(view, start, goal, rules, global.maxNodes());
        if (result.path().isEmpty()) {
            List<Action> fallback = manager.abilities().fallbackBreakActions(abilityContext, target);
            if (fallback.isEmpty()) {
                return false;
            }
            PathStep step = new PathStep(start, start, 0.0, fallback);
            this.actionSteps = List.of(step);
            this.actionStepIndex = 0;
            this.stand = start;
            this.pendingActions = new ArrayDeque<>(fallback);
            manager.clearFollower(zombie);
            this.targetId = target.getUniqueId();
            this.memory = targetId;
            return true;
        }
        Path path = result.path().get();
        List<PathStep> steps = new ArrayList<>();
        for (PathStep step : path.steps()) {
            if (!step.actions().isEmpty()) {
                steps.add(step);
            }
        }
        if (steps.isEmpty()) {
            return false;
        }
        manager.clearFollower(zombie);
        this.actionSteps = steps;
        this.actionStepIndex = 0;
        PathStep first = steps.get(0);
        this.stand = first.from();
        this.pendingActions = new ArrayDeque<>(first.actions());
        this.targetId = target.getUniqueId();
        this.memory = targetId;
        return true;
    }

    private boolean tryAssistPlan(
            ZombieBrainGoal leader,
            AbilityContext context,
            LivingEntity target,
            Pos start
    ) {
        World world = zombie.getWorld();
        Action bestAction = null;
        double bestDistance = Double.MAX_VALUE;
        double maxReachSq = 25.0;
        Location eye = zombie.getEyeLocation();
        for (AssistTarget candidate : leader.remainingBreakTargets()) {
            Block block = world.getBlockAt(candidate.pos().x(), candidate.pos().y(), candidate.pos().z());
            if (block.getType() != candidate.material() || block.isPassable()) {
                continue;
            }
            Location center = block.getLocation().add(0.5, 0.5, 0.5);
            double distance = eye.distanceSquared(center);
            if (distance > maxReachSq || distance >= bestDistance) {
                continue;
            }
            Action action = manager.abilities().assistBreakAction(
                    context, world, candidate.pos(), candidate.material());
            if (action == null) {
                continue;
            }
            bestAction = action;
            bestDistance = distance;
        }
        if (bestAction == null) {
            return false;
        }
        Action action = bestAction;
        PathStep step = new PathStep(start, start, 0.0, List.of(action));
        this.actionSteps = List.of(step);
        this.actionStepIndex = 0;
        this.stand = start;
        this.pendingActions = new ArrayDeque<>(List.of(action));
        this.targetId = target.getUniqueId();
        this.memory = targetId;
        return true;
    }

    @Override
    public boolean shouldStayActive() {
        ConfigBundle config = manager.config();
        if (!manager.isActiveZombie(zombie) || !config.breakBlock().enabled()) {
            return false;
        }
        if (pendingActions == null && currentAction == null) {
            return false;
        }
        LivingEntity target = targetId == null
                ? null
                : Bukkit.getEntity(targetId) instanceof LivingEntity living ? living : null;
        double maxSq = config.breakBlock().maxTargetDistance() * config.breakBlock().maxTargetDistance();
        return isHuntable(target) && inRange(target, maxSq);
    }

    @Override
    public void start() {
        walkStartTick = Bukkit.getCurrentTick();
        nextMoveTick = 0;
        currentAction = null;
    }

    @Override
    public void stop() {
        forceCancel();
    }

    @Override
    public void tick() {
        int now = Bukkit.getCurrentTick();
        ConfigBundle config = manager.config();
        GlobalConfig global = config.global();
        if (!manager.isActiveZombie(zombie) || !config.breakBlock().enabled()
                || pendingActions == null || stand == null) {
            fail(global);
            return;
        }
        LivingEntity target = targetId == null
                ? null
                : Bukkit.getEntity(targetId) instanceof LivingEntity living ? living : null;
        double maxSq = config.breakBlock().maxTargetDistance() * config.breakBlock().maxTargetDistance();
        if (!isHuntable(target) || !inRange(target, maxSq)) {
            fail(global);
            return;
        }

        World world = zombie.getWorld();
        if (currentAction != null) {
            Location standCenter = new Location(world, stand.x() + 0.5, stand.y(), stand.z() + 0.5);
            if (zombie.getLocation().distanceSquared(standCenter) > PUSHED_AWAY_SQ) {
                fail(global);
                return;
            }
            Action.Result result = currentAction.tick();
            if (result == Action.Result.RUNNING) {
                return;
            }
            if (result == Action.Result.FAILED) {
                currentAction.cancel();
                currentAction = null;
                failPlan(global);
                return;
            }
            currentAction = null;
        }

        while (currentAction == null) {
            if (pendingActions == null || pendingActions.isEmpty()) {
                if (advanceActionStep(now)) {
                    continue;
                }
                actionSteps = null;
                pendingActions = null;
                stand = null;
                nextPlanTick = now + global.postActionReplanTicks();
                if (zombie.isValid() && target != null) {
                    zombie.getPathfinder().moveTo(target, 1.0);
                }
                return;
            }
            Location standCenter = new Location(world, stand.x() + 0.5, stand.y(), stand.z() + 0.5);
            if (zombie.getLocation().distanceSquared(standCenter) > WALK_ARRIVE_SQ) {
                if (now - walkStartTick > global.walkTimeoutTicks()) {
                    fail(global);
                    return;
                }
                if (now >= nextMoveTick || !zombie.getPathfinder().hasPath()) {
                    zombie.getPathfinder().moveTo(standCenter, 1.0);
                    nextMoveTick = now + 5;
                }
                return;
            }
            zombie.getPathfinder().stopPathfinding();
            Action next = pendingActions.poll();
            if (next == null) {
                continue;
            }
            Action.Result startResult = next.start();
            if (startResult == Action.Result.FAILED) {
                next.cancel();
                failPlan(global);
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
        actionSteps = null;
        actionStepIndex = 0;
        stand = null;
        targetId = null;
        if (zombie.isValid()) {
            zombie.getPathfinder().stopPathfinding();
        }
    }

    private boolean advanceActionStep(int now) {
        if (actionSteps == null) {
            return false;
        }
        actionStepIndex++;
        if (actionStepIndex >= actionSteps.size()) {
            return false;
        }
        PathStep step = actionSteps.get(actionStepIndex);
        stand = step.from();
        pendingActions = new ArrayDeque<>(step.actions());
        walkStartTick = now;
        nextMoveTick = 0;
        return true;
    }

    private void fail(GlobalConfig global) {
        forceCancel();
        nextPlanTick = Bukkit.getCurrentTick() + global.replanTicks();
    }

    private void failPlan(GlobalConfig global) {
        if (currentAction != null) {
            currentAction.cancel();
            currentAction = null;
        }
        pendingActions = null;
        actionSteps = null;
        actionStepIndex = 0;
        stand = null;
        targetId = null;
        nextPlanTick = Bukkit.getCurrentTick() + global.replanTicks();
        if (zombie.isValid()) {
            zombie.getPathfinder().stopPathfinding();
        }
    }

    private LivingEntity findTarget(ConfigBundle config, int now) {
        double max = config.breakBlock().maxTargetDistance();
        double maxSq = max * max;
        if (now >= nextTargetSearch) {
            nextTargetSearch = now + config.global().targetSearchIntervalTicks();
            Player scanned = scanNearestPlayer(maxSq);
            if (scanned != null) {
                memory = scanned.getUniqueId();
                if (zombie.getTarget() != scanned) {
                    zombie.setTarget(scanned);
                }
                return scanned;
            }
        }

        LivingEntity current = zombie.getTarget();
        if (isHuntable(current) && inRange(current, maxSq)) {
            memory = current.getUniqueId();
            return current;
        }
        if (current != null) {
            zombie.setTarget(null);
        }

        LivingEntity remembered = null;
        if (memory != null) {
            remembered = Bukkit.getEntity(memory) instanceof LivingEntity living ? living : null;
        }
        if (isHuntable(remembered) && inRange(remembered, maxSq)) {
            if (zombie.getTarget() != remembered) {
                zombie.setTarget(remembered);
            }
            return remembered;
        }
        memory = null;
        return null;
    }

    private Player scanNearestPlayer(double maxSq) {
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
        return best;
    }

    private boolean inRange(LivingEntity target, double maxSq) {
        return target.getWorld().equals(zombie.getWorld())
                && target.getLocation().distanceSquared(zombie.getLocation()) <= maxSq;
    }

    private static boolean isHuntable(LivingEntity target) {
        if (target == null || !target.isValid() || target.isDead()) {
            return false;
        }
        if (target instanceof Player player) {
            if (!player.isOnline()) {
                return false;
            }
            GameMode mode = player.getGameMode();
            return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
        }
        return true;
    }
}
