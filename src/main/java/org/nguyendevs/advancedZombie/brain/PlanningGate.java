package org.nguyendevs.advancedZombie.brain;

public final class PlanningGate {

    private int tick = -1;
    private int plansThisTick;

    public boolean tryAcquire(int currentTick, int limit) {
        if (currentTick != tick) {
            tick = currentTick;
            plansThisTick = 0;
        }
        if (plansThisTick >= limit) {
            return false;
        }
        plansThisTick++;
        return true;
    }
}
