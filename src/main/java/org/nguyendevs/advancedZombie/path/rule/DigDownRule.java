package org.nguyendevs.advancedZombie.path.rule;

import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.path.BlockSnapshot;
import org.nguyendevs.advancedZombie.path.BreakActionFactory;
import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.PathSearchContext;
import org.nguyendevs.advancedZombie.path.Pos;

import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.function.Predicate;

public final class DigDownRule implements MovementRule {

    private final Predicate<BlockSnapshot> canBreak;
    private final ToDoubleFunction<BlockSnapshot> breakTicks;
    private final BreakActionFactory actionFactory;
    private final double breakPenalty;

    public DigDownRule(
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
        return "dig-down";
    }

    @Override
    public void expand(PathSearchContext context, Pos from, StepSink sink) {
        Pos to = from.down();
        if (!RuleSupport.isLoaded(context, to)) {
            return;
        }
        BlockSnapshot block = context.block(to);
        if (block.lava() || block.passable() || !block.breakable() || !canBreak.test(block)) {
            return;
        }
        double ticks = breakTicks.applyAsDouble(block);
        if (!Double.isFinite(ticks) || ticks <= 0.0) {
            return;
        }
        BlockSnapshot support = context.block(to.down());
        if (!support.solid() || support.lava()) {
            return;
        }
        Action action = actionFactory.create(to, block, ticks);
        sink.accept(to, RuleSupport.breakStepCost(1.0) + ticks * breakPenalty, List.of(action));
    }
}
