package org.nguyendevs.advancedZombie.ability;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.nguyendevs.advancedZombie.combat.AttackContext;
import org.nguyendevs.advancedZombie.config.ArmorPiercingConfig;
import org.nguyendevs.advancedZombie.config.FeatureIds;

import java.util.concurrent.ThreadLocalRandom;

public final class ArmorPiercingAbility implements Ability, Ability.Attack {

    @Override
    public String id() {
        return FeatureIds.ARMOR_PIERCING;
    }

    @Override
    public void onAttack(AbilityContext context, AttackContext attack) {
        ArmorPiercingConfig config = context.config().armorPiercing();
        if (!config.enabled() || attack.event().getDamage() <= 0.0) {
            return;
        }
        if (!(attack.target() instanceof Player player)) {
            return;
        }
        GameMode mode = player.getGameMode();
        if (mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) {
            return;
        }
        if (player.isDead() || player.isInvulnerable() || player.isBlocking()) {
            return;
        }
        if (player.getNoDamageTicks() > player.getMaximumNoDamageTicks() / 2) {
            return;
        }
        if (player.getHealth() <= config.leaveHealth()) {
            return;
        }
        if (ThreadLocalRandom.current().nextDouble() * 100.0 >= config.chancePercent()) {
            return;
        }
        attack.applyArmorPiercing(config.healthPercent(), config.leaveHealth());
    }
}
