package org.nguyendevs.advancedZombie.path.rule;

import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.path.BlockSnapshot;
import org.nguyendevs.advancedZombie.path.BreakActionFactory;
import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.PathSearchContext;
import org.nguyendevs.advancedZombie.path.Pos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.function.Predicate;

public final class BreakThroughRule implements MovementRule {

    private final Predicate<BlockSnapshot> canBreak;
    private final ToDoubleFunction<BlockSnapshot> breakTicks;
    private final BreakActionFactory actionFactory;
    private final double breakPenalty;

    public BreakThroughRule(
            Predicate<BlockSnapshot> canBreak,
            ToDoubleFunction<BlockSnapshot> breakTicks,
            BreakActionFactory actionFactory,
            double breakPenalty
    ) {
        this.canBreak = canBreak;
        this.breakTicks = breakTicks;
        this.actionFactory = actionFactory;
        this.breakPenalty = breakPenalty;
    }

    @Override
    public String id() {
        return "break-through";
    }

    @Override
    public void expand(PathSearchContext context, Pos from, StepSink sink) {
        for (int[] dir : RuleSupport.DIRECTIONS) {
            Pos to = from.add(dir[0], 0, dir[1]);
            if (!RuleSupport.isLoaded(context, to)) {
                continue;
            }
            BlockSnapshot support = context.block(to.down());
            if (!support.solid() || support.lava()) {
                continue;
            }

            List<Action> actions = null;
            double extraCost = 0.0;
            boolean failed = false;

            for (Pos cell : List.of(to, to.up())) {
                BlockSnapshot block = context.block(cell);
                if (block.lava()) {
                    failed = true;
                    break;
                }
                if (block.passable()) {
                    continue;
                }
                if (!block.breakable() || !canBreak.test(block)) {
                    failed = true;
                    break;
                }
                double ticks = breakTicks.applyAsDouble(block);
                if (!Double.isFinite(ticks) || ticks <= 0.0) {
                    failed = true;
                    break;
                }
                extraCost += ticks * breakPenalty;
                if (actions == null) {
                    actions = new ArrayList<>(2);
                }
                actions.add(actionFactory.create(cell, block, ticks));
            }

            if (failed) {
                continue;
            }
            List<Action> stepActions = actions == null ? List.of() : actions;
            double baseCost = actions == null ? 1.0 : RuleSupport.breakStepCost(1.0);
            sink.accept(to, baseCost + extraCost, stepActions);
        }
    }
}
