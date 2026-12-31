package org.nguyendevs.advancedZombie.brain;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.ability.AbilityContext;
import org.nguyendevs.advancedZombie.config.ConfigBundle;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.GlobalConfig;
import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.Path;
import org.nguyendevs.advancedZombie.path.PathPlanner;
import org.nguyendevs.advancedZombie.path.PathResult;
import org.nguyendevs.advancedZombie.path.PathStep;
import org.nguyendevs.advancedZombie.path.Pos;
import org.nguyendevs.advancedZombie.path.WorldView;
import org.nguyendevs.advancedZombie.zombie.ZombieProfile;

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

    private final ZombieGoalManager manager;
    private final Zombie zombie;
    private final GoalKey<Zombie> key;

    private UUID memory;
    private int nextTargetSearch;
    private int nextPlanTick;

    private UUID targetId;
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
        ConfigBundle config = manager.config();
        Optional<ZombieProfile> profileOpt = manager.activeProfile(zombie);
        if (profileOpt.isEmpty() || !config.breakBlock().enabled()
                || !profileOpt.get().hasAbility(FeatureIds.BREAK_BLOCK)) {
            return false;
        }
        GlobalConfig global = config.global();
        LivingEntity target = findTarget(config, profileOpt.get(), now);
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

        ZombieProfile profile = profileOpt.get();
        World world = zombie.getWorld();
        Location location = zombie.getLocation();
        Pos start = new Pos(location.getBlockX(), location.getBlockY(), location.getBlockZ());
        Location targetLocation = target.getLocation();
        Pos goal = new Pos(targetLocation.getBlockX(), targetLocation.getBlockY(), targetLocation.getBlockZ());

        AbilityContext abilityContext = manager.context(zombie, profile);
        List<MovementRule> rules = manager.abilities().movementRules(abilityContext);
        PathPlanner planner = manager.planner();
        WorldView view = new BukkitWorldView(world);
        PathResult result = planner.plan(view, start, goal, rules, global.maxNodes());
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
        this.memory = targetId;
        return true;
    }

    @Override
    public boolean shouldStayActive() {
        ConfigBundle config = manager.config();
        Optional<ZombieProfile> profile = manager.activeProfile(zombie);
        if (profile.isEmpty() || !config.breakBlock().enabled()
                || !profile.get().hasAbility(FeatureIds.BREAK_BLOCK)) {
            return false;
        }
        if (pendingActions == null && currentAction == null) {
            return false;
        }
        Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
        double maxSq = config.breakBlock().maxTargetDistance() * config.breakBlock().maxTargetDistance();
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
        ConfigBundle config = manager.config();
        GlobalConfig global = config.global();
        Optional<ZombieProfile> profile = manager.activeProfile(zombie);
        if (profile.isEmpty() || !config.breakBlock().enabled()
                || !profile.get().hasAbility(FeatureIds.BREAK_BLOCK)
                || pendingActions == null || stand == null) {
            fail(global);
            return;
        }
        Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
        double maxSq = config.breakBlock().maxTargetDistance() * config.breakBlock().maxTargetDistance();
        if (!isHuntable(target) || !inRange(target, maxSq)) {
            fail(global);
            return;
        }

        World world = zombie.getWorld();
        Location standCenter = new Location(world, stand.x() + 0.5, stand.y(), stand.z() + 0.5);
        if (currentAction != null) {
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
            if (pendingActions.isEmpty()) {
                pendingActions = null;
                stand = null;
                nextPlanTick = now + global.postActionReplanTicks();
                if (zombie.isValid()) {
                    zombie.getPathfinder().stopPathfinding();
                }
                return;
            }
            if (zombie.getLocation().distanceSquared(standCenter) > WALK_ARRIVE_SQ) {
                if (now - walkStartTick > global.walkTimeoutTicks()) {
                    fail(global);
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
        stand = null;
        targetId = null;
        if (zombie.isValid()) {
            zombie.getPathfinder().stopPathfinding();
        }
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
        stand = null;
        targetId = null;
        nextPlanTick = Bukkit.getCurrentTick() + global.replanTicks();
        if (zombie.isValid()) {
            zombie.getPathfinder().stopPathfinding();
        }
    }

    private LivingEntity findTarget(ConfigBundle config, ZombieProfile profile, int now) {
        if (!profile.hasAbility(FeatureIds.BREAK_BLOCK)) {
            return null;
        }
        double max = config.breakBlock().maxTargetDistance();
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
        int interval = config.global().targetSearchIntervalTicks();
        nextTargetSearch = now + interval;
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
