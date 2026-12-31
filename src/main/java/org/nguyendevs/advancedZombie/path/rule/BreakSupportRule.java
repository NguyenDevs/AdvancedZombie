package org.nguyendevs.advancedZombie.path.rule;

import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.path.BlockSnapshot;
import org.nguyendevs.advancedZombie.path.BreakActionFactory;
import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.PathSearchContext;
import org.nguyendevs.advancedZombie.path.Pos;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public final class BreakSupportRule implements MovementRule {

    private final Predicate<BlockSnapshot> canBreak;
    private final ToDoubleFunction<BlockSnapshot> breakTicks;
    private final BreakActionFactory actionFactory;
    private final double breakPenalty;
    private final int maxReach;

    public BreakSupportRule(
            Predicate<BlockSnapshot> canBreak,
            ToDoubleFunction<BlockSnapshot> breakTicks,
            BreakActionFactory actionFactory,
            double breakPenalty,
            int maxReach
    ) {
        this.canBreak = canBreak;
        this.breakTicks = breakTicks;
        this.actionFactory = actionFactory;
        this.breakPenalty = breakPenalty;
        this.maxReach = Math.max(1, maxReach);
    }

    @Override
    public String id() {
        return "break-support";
    }

    @Override
    public void expand(PathSearchContext context, Pos from, StepSink sink) {
        Pos goal = context.goal();
        if (!context.block(goal).passable()) {
            return;
        }
        Pos support = goal.down();
        if (!RuleSupport.isLoaded(context, support)) {
            return;
        }
        int dx = Math.abs(from.x() - support.x());
        int dy = Math.abs(from.y() - support.y());
        int dz = Math.abs(from.z() - support.z());
        int horizontal = dx + dz;
        int distance = horizontal + dy;
        if (horizontal > 2 || dy > 2 || distance > maxReach) {
            return;
        }
        if (support.y() <= from.y() && horizontal > 1) {
            return;
        }
        BlockSnapshot block = context.block(support);
        if (block.passable() || block.lava() || !block.breakable() || !canBreak.test(block)) {
            return;
        }
        double ticks = breakTicks.applyAsDouble(block);
        if (!Double.isFinite(ticks) || ticks <= 0.0) {
            return;
        }
        Action action = actionFactory.create(support, block, ticks);
        sink.accept(goal, 1.0 + ticks * breakPenalty, List.of(action));
    }
}
