package org.nguyendevs.advancedZombie.ability;

import org.nguyendevs.advancedZombie.combat.AttackContext;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.MobCriticalStrikesConfig;

import java.util.concurrent.ThreadLocalRandom;

public final class MobCriticalStrikesAbility implements Ability, Ability.Attack {

    @Override
    public String id() {
        return FeatureIds.MOB_CRITICAL_STRIKES;
    }

    @Override
    public void onAttack(AbilityContext context, AttackContext attack) {
        MobCriticalStrikesConfig config = context.config().mobCriticalStrikes();
        if (!config.enabled() || attack.event().getDamage() <= 0.0) {
            return;
        }
        if (ThreadLocalRandom.current().nextDouble() * 100.0 >= config.chancePercent()) {
            return;
        }
        attack.applyCritical(config.damagePercent());
    }
}
