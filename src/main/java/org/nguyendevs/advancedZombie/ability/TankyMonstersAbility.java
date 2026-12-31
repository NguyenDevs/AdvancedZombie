package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.event.entity.EntityDamageEvent;
import org.nguyendevs.advancedZombie.combat.CombatMath;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.TankyMonstersConfig;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;
import org.nguyendevs.advancedZombie.sound.SoundEffect;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class TankyMonstersAbility implements Ability, Ability.Damaged {

    @Override
    public String id() {
        return FeatureIds.TANKY_MONSTERS;
    }

    @Override
    public FeatureSchema featureSchema() {
        String p = "feature.tanky-monsters.options.";
        return new FeatureSchema(
                FeatureIds.TANKY_MONSTERS,
                "feature.tanky-monsters.name",
                "feature.tanky-monsters.description",
                Material.SHIELD,
                true,
                List.of(
                        OptionSchema.decimal("chance-percent",
                                p + "chance-percent.label", p + "chance-percent.description",
                                Material.ENDER_EYE, 0, 100),
                        OptionSchema.decimal("damage-reduction-percent",
                                p + "damage-reduction-percent.label",
                                p + "damage-reduction-percent.description",
                                Material.IRON_CHESTPLATE, 0, 100))
        );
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
        if (ThreadLocalRandom.current().nextDouble() * 100.0 >= config.chancePercent()) {
            return;
        }
        double original = event.getDamage();
        double reduced = CombatMath.applyDamageReduction(original, config.damageReductionPercent());
        event.setDamage(reduced);
        if (reduced < original) {
            Location location = context.zombie().getLocation()
                    .add(0.0, context.zombie().getHeight() * 0.5, 0.0);
            context.zombie().getWorld().spawnParticle(
                    Particle.ENCHANTED_HIT, location, 8, 0.3, 0.4, 0.3, 0.05);
            SoundEffect.TANKY_MONSTERS.play(location);
        }
    }
}
