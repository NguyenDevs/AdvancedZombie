package org.nguyendevs.advancedZombie.ability;

import org.bukkit.event.entity.EntityDamageEvent;
import org.nguyendevs.advancedZombie.combat.CombatMath;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.TankyMonstersConfig;

public final class TankyMonstersAbility implements Ability, Ability.Damaged {

    @Override
    public String id() {
        return FeatureIds.TANKY_MONSTERS;
    }

    @Override
    public void onDamaged(AbilityContext context, EntityDamageEvent event) {
        TankyMonstersConfig config = context.config().tankyMonsters();
        if (!config.enabled() || event.getDamage() <= 0.0) {
            return;
        }
        if (!CombatMath.isReducibleDamageCause(event.getCause().name())) {
            return;
        }
        event.setDamage(CombatMath.applyDamageReduction(event.getDamage(), config.damageReductionPercent()));
    }
}
