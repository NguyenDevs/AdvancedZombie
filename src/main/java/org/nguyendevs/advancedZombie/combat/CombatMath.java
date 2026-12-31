package org.nguyendevs.advancedZombie.combat;

public final class CombatMath {

    private CombatMath() {
    }

    public static double scalarModifier(double percent) {
        return percent / 100.0;
    }

    public static double applyCritical(double baseDamage, double bonusPercent) {
        return baseDamage * (1.0 + bonusPercent / 100.0);
    }

    public static double armorPiercingDamage(double currentHealth, double healthPercent, double leaveHealth) {
        if (currentHealth <= leaveHealth) {
            return 0.0;
        }
        double desired = currentHealth * healthPercent / 100.0;
        double cap = currentHealth - leaveHealth;
        return Math.max(0.0, Math.min(desired, cap));
    }

    public static double resolveAttackDamage(
            double baseDamage,
            boolean armorPiercing,
            double currentHealth,
            double armorPiercingPercent,
            double armorPiercingLeaveHealth,
            boolean critical,
            double criticalBonusPercent
    ) {
        double damage = armorPiercing
                ? armorPiercingDamage(currentHealth, armorPiercingPercent, armorPiercingLeaveHealth)
                : baseDamage;
        if (critical) {
            damage = applyCritical(damage, criticalBonusPercent);
        }
        if (armorPiercing) {
            double cap = Math.max(0.0, currentHealth - armorPiercingLeaveHealth);
            damage = Math.min(damage, cap);
        }
        return Math.max(0.0, damage);
    }

    public static double applyDamageReduction(double damage, double reductionPercent) {
        double clamped = Math.max(0.0, Math.min(100.0, reductionPercent));
        return Math.max(0.0, damage * (1.0 - clamped / 100.0));
    }

    public static boolean isReducibleDamageCause(String causeName) {
        return !causeName.equals("VOID") && !causeName.equals("KILL");
    }
}
