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
        for (int[] dir : RuleSupport.ALL_DIRECTIONS) {
            int dx = dir[0];
            int dz = dir[1];
            boolean diagonal = RuleSupport.isDiagonal(dx, dz);
            Pos to = from.add(dx, 0, dz);
            if (!RuleSupport.isLoaded(context, to)) {
                continue;
            }
            BlockSnapshot support = context.block(to.down());
            if (!support.solid() || support.lava()) {
                continue;
            }

            List<Pos> cells = new ArrayList<>(6);
            cells.add(to);
            cells.add(to.up());
            if (diagonal) {
                cells.add(from.add(dx, 0, 0));
                cells.add(from.add(dx, 1, 0));
                cells.add(from.add(0, 0, dz));
                cells.add(from.add(0, 1, dz));
            }

            List<Action> actions = null;
            double extraCost = 0.0;
            boolean failed = false;
            for (Pos cell : new java.util.LinkedHashSet<>(cells)) {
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
                    actions = new ArrayList<>(6);
                }
                actions.add(actionFactory.create(cell, block, ticks));
            }

            if (failed) {
                continue;
            }
            List<Action> stepActions = actions == null ? List.of() : actions;
            double moveCost = diagonal ? 1.4 : 1.0;
            double baseCost = actions == null ? moveCost : RuleSupport.breakStepCost(moveCost);
            sink.accept(to, baseCost + extraCost, stepActions);
        }
    }
}
