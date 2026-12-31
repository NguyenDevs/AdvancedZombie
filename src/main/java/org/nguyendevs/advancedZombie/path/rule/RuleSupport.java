package org.nguyendevs.advancedZombie.path.rule;

import org.nguyendevs.advancedZombie.path.BlockSnapshot;
import org.nguyendevs.advancedZombie.path.PathSearchContext;
import org.nguyendevs.advancedZombie.path.Pos;

final class RuleSupport {

    static final int[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    static final int[][] DIAGONALS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    static final int[][] ALL_DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final double BREAK_STEP_DISCOUNT = 0.05;

    private RuleSupport() {
    }

    static double breakStepCost(double baseCost) {
        return Math.max(0.05, baseCost - BREAK_STEP_DISCOUNT);
    }

    static boolean isDiagonal(int dx, int dz) {
        return dx != 0 && dz != 0;
    }

    static boolean sideClearAt(PathSearchContext context, Pos from, int dx, int dz, int yOffset) {
        Pos side1 = from.add(dx, yOffset, 0);
        Pos side2 = from.add(0, yOffset, dz);
        return isClear(context, side1) && isClear(context, side1.up())
                && isClear(context, side2) && isClear(context, side2.up());
    }

    static boolean isLoaded(PathSearchContext context, Pos pos) {
        return context.isLoaded(pos);
    }

    static boolean isClear(PathSearchContext context, Pos pos) {
        BlockSnapshot block = context.block(pos);
        return block.passable() && !block.lava();
    }

    static boolean isStandable(PathSearchContext context, Pos pos) {
        if (!isLoaded(context, pos)) {
            return false;
        }
        if (!isClear(context, pos) || !isClear(context, pos.up())) {
            return false;
        }
        BlockSnapshot support = context.block(pos.down());
        return support.solid() && !support.lava();
    }
}
