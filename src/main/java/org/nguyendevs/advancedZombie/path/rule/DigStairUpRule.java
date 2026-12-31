package org.nguyendevs.advancedZombie.path.rule;

import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.path.BlockSnapshot;
import org.nguyendevs.advancedZombie.path.BreakActionFactory;
import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.PathSearchContext;
import org.nguyendevs.advancedZombie.path.Pos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public final class DigStairUpRule implements MovementRule {

    private final Predicate<BlockSnapshot> canBreak;
    private final ToDoubleFunction<BlockSnapshot> breakTicks;
    private final BreakActionFactory actionFactory;
    private final double breakPenalty;

    public DigStairUpRule(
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
        return "dig-stair-up";
    }

    @Override
    public void expand(PathSearchContext context, Pos from, StepSink sink) {
        for (int[] dir : RuleSupport.DIRECTIONS) {
            Pos step = from.add(dir[0], 0, dir[1]);
            BlockSnapshot stepBlock = context.block(step);
            if (!stepBlock.solid() || stepBlock.lava()) {
                continue;
            }
            Pos to = from.add(dir[0], 1, dir[1]);
            if (!RuleSupport.isLoaded(context, to)) {
                continue;
            }
            List<Action> actions = new ArrayList<>(4);
            double extraCost = 0.0;
            boolean failed = false;
            for (Pos cell : List.of(from.up(), from.up().up(), to, to.up())) {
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
                actions.add(actionFactory.create(cell, block, ticks));
            }
            if (failed || actions.isEmpty()) {
                continue;
            }
            sink.accept(to, RuleSupport.breakStepCost(1.0) + extraCost, List.copyOf(actions));
        }
    }
}
