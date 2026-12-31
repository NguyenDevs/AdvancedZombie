package org.nguyendevs.advancedZombie.path;

import org.nguyendevs.advancedZombie.action.Action;

import java.util.List;

public interface MovementRule {

    String id();

    void expand(PathSearchContext context, Pos from, StepSink sink);

    @FunctionalInterface
    interface StepSink {
        void accept(Pos to, double cost, List<Action> actions);
    }
}
