package org.nguyendevs.advancedZombie.path.rule;

import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.PathSearchContext;
import org.nguyendevs.advancedZombie.path.Pos;

import java.util.List;

public final class JumpRule implements MovementRule {

    @Override
    public String id() {
        return "jump";
    }

    @Override
    public void expand(PathSearchContext context, Pos from, StepSink sink) {
        Pos overHead = from.add(0, 2, 0);
        if (!RuleSupport.isLoaded(context, overHead) || !RuleSupport.isClear(context, overHead)) {
            return;
        }
        for (int[] dir : RuleSupport.DIRECTIONS) {
            Pos to = from.add(dir[0], 1, dir[1]);
            if (!RuleSupport.isLoaded(context, to)) {
                continue;
            }
            if (!RuleSupport.isClear(context, to) || !RuleSupport.isClear(context, to.up())) {
                continue;
            }
            if (!RuleSupport.isStandable(context, to)) {
                continue;
            }
            sink.accept(to, 1.5, List.of());
        }
    }
}
