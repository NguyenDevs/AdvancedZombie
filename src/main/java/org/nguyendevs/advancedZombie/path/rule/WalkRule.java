package org.nguyendevs.advancedZombie.path.rule;

import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.PathSearchContext;
import org.nguyendevs.advancedZombie.path.Pos;

import java.util.List;

public final class WalkRule implements MovementRule {

    @Override
    public String id() {
        return "walk";
    }

    @Override
    public void expand(PathSearchContext context, Pos from, StepSink sink) {
        for (int[] dir : RuleSupport.DIRECTIONS) {
            Pos to = from.add(dir[0], 0, dir[1]);
            if (!RuleSupport.isStandable(context, to)) {
                continue;
            }
            sink.accept(to, 1.0, List.of());
        }
    }
}
