package org.nguyendevs.advancedZombie.ability;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.nguyendevs.advancedZombie.combat.AttackContext;
import org.nguyendevs.advancedZombie.config.ArmorPiercingConfig;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;
import org.nguyendevs.advancedZombie.sound.SoundEffect;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class ArmorPiercingAbility implements Ability, Ability.Attack {

    @Override
    public String id() {
        return FeatureIds.ARMOR_PIERCING;
    }

    @Override
    public FeatureSchema featureSchema() {
        String p = "feature.armor-piercing.options.";
        return new FeatureSchema(
                FeatureIds.ARMOR_PIERCING,
                "feature.armor-piercing.name",
                "feature.armor-piercing.description",
                Material.NETHERITE_AXE,
                true,
                List.of(
                        OptionSchema.decimal("chance-percent",
                                p + "chance-percent.label", p + "chance-percent.description",
                                Material.ENDER_EYE, 0, 100),
                        OptionSchema.decimal("health-percent",
                                p + "health-percent.label", p + "health-percent.description",
                                Material.REDSTONE, 0.01, 100),
                        OptionSchema.decimal("leave-health",
                                p + "leave-health.label", p + "leave-health.description",
                                Material.GOLDEN_APPLE, 0.1, 1024)
                )
        );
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
        Location location = player.getLocation().add(0.0, player.getHeight() * 0.6, 0.0);
        player.getWorld().spawnParticle(
                Particle.CRIT, location, 18, 0.3, 0.5, 0.3, 0.1);
        player.getWorld().spawnParticle(
                Particle.DAMAGE_INDICATOR, location, 6, 0.2, 0.2, 0.2, 0.1);
        SoundEffect.ARMOR_PIERCING.play(location);
    }
}
