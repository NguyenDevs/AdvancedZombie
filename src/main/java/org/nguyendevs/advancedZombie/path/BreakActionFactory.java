package org.nguyendevs.advancedZombie.path;

import org.nguyendevs.advancedZombie.action.Action;

@FunctionalInterface
public interface BreakActionFactory {
    Action create(Pos pos, BlockSnapshot block, double breakTicks);
}
