package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Material;
import org.nguyendevs.advancedZombie.combat.AttackContext;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.MobCriticalStrikesConfig;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class MobCriticalStrikesAbility implements Ability, Ability.Attack {

    @Override
    public String id() {
        return FeatureIds.MOB_CRITICAL_STRIKES;
    }

    @Override
    public FeatureSchema featureSchema() {
        String p = "feature.mob-critical-strikes.options.";
        return new FeatureSchema(
                FeatureIds.MOB_CRITICAL_STRIKES,
                "feature.mob-critical-strikes.name",
                "feature.mob-critical-strikes.description",
                Material.IRON_AXE,
                true,
                List.of(
                        OptionSchema.decimal("chance-percent",
                                p + "chance-percent.label", p + "chance-percent.description",
                                Material.ENDER_EYE, 0, 100),
                        OptionSchema.decimal("damage-percent",
                                p + "damage-percent.label", p + "damage-percent.description",
                                Material.DIAMOND_SWORD, 0, 10000)
                )
        );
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
