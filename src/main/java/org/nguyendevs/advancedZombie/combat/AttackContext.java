package org.nguyendevs.advancedZombie.combat;

import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.nguyendevs.advancedZombie.ability.AbilityContext;

public final class AttackContext {

    private final AbilityContext abilityContext;
    private final LivingEntity target;
    private final EntityDamageByEntityEvent event;
    private final double originalDamage;

    private boolean armorPiercing;
    private double armorPiercingPercent;
    private double armorPiercingLeaveHealth;
    private boolean critical;
    private double criticalBonusPercent;

    public AttackContext(
            AbilityContext abilityContext,
            LivingEntity target,
            EntityDamageByEntityEvent event
    ) {
        this.abilityContext = abilityContext;
        this.target = target;
        this.event = event;
        this.originalDamage = event.getDamage();
    }

    public AbilityContext abilityContext() {
        return abilityContext;
    }

    public LivingEntity target() {
        return target;
    }

    public EntityDamageByEntityEvent event() {
        return event;
    }

    public void applyArmorPiercing(double healthPercent, double leaveHealth) {
        this.armorPiercing = true;
        this.armorPiercingPercent = healthPercent;
        this.armorPiercingLeaveHealth = leaveHealth;
    }

    public void applyCritical(double bonusPercent) {
        this.critical = true;
        this.criticalBonusPercent = bonusPercent;
    }

    public boolean hasModification() {
        return armorPiercing || critical;
    }

    public void resolveAndApply() {
        if (!hasModification() || event.isCancelled() || originalDamage <= 0.0) {
            return;
        }
        double resolved = CombatMath.resolveAttackDamage(
                originalDamage,
                armorPiercing,
                target.getHealth(),
                armorPiercingPercent,
                armorPiercingLeaveHealth,
                critical,
                criticalBonusPercent
        );
        event.setDamage(resolved);
        if (armorPiercing) {
            if (event.isApplicable(EntityDamageByEntityEvent.DamageModifier.ARMOR)) {
                event.setDamage(EntityDamageByEntityEvent.DamageModifier.ARMOR, 0.0);
            }
            if (event.isApplicable(EntityDamageByEntityEvent.DamageModifier.MAGIC)) {
                event.setDamage(EntityDamageByEntityEvent.DamageModifier.MAGIC, 0.0);
            }
        }
    }
}
