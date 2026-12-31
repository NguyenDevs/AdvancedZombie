package org.nguyendevs.advancedZombie.path;

import org.nguyendevs.advancedZombie.action.Action;

import java.util.List;

public record PathStep(Pos from, Pos to, double cost, List<Action> actions) {

    public PathStep {
        actions = List.copyOf(actions);
    }
}
