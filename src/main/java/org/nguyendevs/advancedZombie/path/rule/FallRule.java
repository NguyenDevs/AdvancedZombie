package org.nguyendevs.advancedZombie.path.rule;

import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.PathSearchContext;
import org.nguyendevs.advancedZombie.path.Pos;

import java.util.List;

public final class FallRule implements MovementRule {

    @Override
    public String id() {
        return "fall";
    }

    @Override
    public void expand(PathSearchContext context, Pos from, StepSink sink) {
        for (int[] dir : RuleSupport.ALL_DIRECTIONS) {
            int dx = dir[0];
            int dz = dir[1];
            Pos to = from.add(dx, -1, dz);
            if (!RuleSupport.isStandable(context, to)) {
                continue;
            }
            boolean diagonal = RuleSupport.isDiagonal(dx, dz);
            if (diagonal && (!RuleSupport.sideClearAt(context, from, dx, dz, 0)
                    || !RuleSupport.sideClearAt(context, from, dx, dz, -1))) {
                continue;
            }
            sink.accept(to, diagonal ? 1.6 : 1.2, List.of());
        }
    }
}