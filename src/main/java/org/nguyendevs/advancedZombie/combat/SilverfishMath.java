package org.nguyendevs.advancedZombie.combat;

public final class SilverfishMath {

    private SilverfishMath() {
    }

    public static int count(int min, int max, double unit) {
        if (max <= min) {
            return min;
        }
        int span = max - min + 1;
        double clamped = Math.max(0.0, Math.min(1.0, unit));
        int offset = (int) Math.floor(clamped * span);
        if (offset >= span) {
            offset = span - 1;
        }
        return min + offset;
    }

    public static int debuffTicks(double minSeconds, double maxSeconds, double unit) {
        double clamped = Math.max(0.0, Math.min(1.0, unit));
        double seconds = minSeconds + (maxSeconds - minSeconds) * clamped;
        return Math.max(1, (int) Math.ceil(seconds * 20.0));
    }
}
