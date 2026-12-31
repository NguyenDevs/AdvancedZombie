package org.nguyendevs.advancedZombie.combat;

public final class UndeadRageMath {

    private UndeadRageMath() {
    }

    public static int durationTicks(double seconds) {
        return (int) Math.ceil(seconds * 20.0);
    }

    public static boolean isActive(long expiresAtTick, long currentTick) {
        return currentTick < expiresAtTick;
    }
}
