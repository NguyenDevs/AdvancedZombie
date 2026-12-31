package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Zombie;
import org.nguyendevs.advancedZombie.combat.CombatMath;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.ForceOfUndeadConfig;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;
import org.nguyendevs.advancedZombie.sound.SoundEffect;

import java.util.List;

public final class ForceOfUndeadAbility implements Ability, Ability.Spawn, Ability.Cleanup {

    private static final String MODIFIER_KEY = "force_of_the_undead_attack_damage";

    @Override
    public String id() {
        return FeatureIds.FORCE_OF_THE_UNDEAD;
    }

    @Override
    public FeatureSchema featureSchema() {
        String p = "feature.force-of-the-undead.options.";
        return new FeatureSchema(
                FeatureIds.FORCE_OF_THE_UNDEAD,
                "feature.force-of-the-undead.name",
                "feature.force-of-the-undead.description",
                Material.NETHERITE_SWORD,
                true,
                List.of(OptionSchema.decimal("damage-bonus-percent",
                        p + "damage-bonus-percent.label", p + "damage-bonus-percent.description",
                        Material.IRON_SWORD, 0, 10000))
        );
    }

    @Override
    public void onSpawn(AbilityContext context) {
        ForceOfUndeadConfig config = context.config().forceOfUndead();
        AttributeInstance instance = context.zombie().getAttribute(Attribute.ATTACK_DAMAGE);
        if (instance == null) {
            return;
        }
        NamespacedKey key = context.services().key(MODIFIER_KEY);
        instance.removeModifier(key);
        if (!config.enabled() || config.damageBonusPercent() <= 0.0) {
            return;
        }
        instance.addTransientModifier(new AttributeModifier(
                key,
                CombatMath.scalarModifier(config.damageBonusPercent()),
                AttributeModifier.Operation.ADD_SCALAR
        ));
        Zombie zombie = context.zombie();
        if (zombie.getTicksLived() <= 40) {
            Location location = zombie.getLocation().add(0.0, zombie.getHeight() * 0.55, 0.0);
            zombie.getWorld().spawnParticle(
                    Particle.ENCHANTED_HIT, location, 16, 0.35, 0.5, 0.35, 0.05);
            SoundEffect.FORCE_OF_THE_UNDEAD.play(location);
        }
    }

    @Override
    public void clear(AbilityContext context) {
        removeModifier(context.services().key(MODIFIER_KEY), context.zombie());
    }

    private static void removeModifier(NamespacedKey key, Zombie zombie) {
        AttributeInstance instance = zombie.getAttribute(Attribute.ATTACK_DAMAGE);
        if (instance != null) {
            instance.removeModifier(key);
        }
    }
}
