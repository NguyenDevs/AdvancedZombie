package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Zombie;
import org.bukkit.persistence.PersistentDataType;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.ZombieAttributesConfig;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;

import java.util.List;
import java.util.Map;

public final class ZombieAttributesAbility implements Ability, Ability.Spawn {

    private static final String APPLIED_KEY = "zombie_attributes_applied";

    @Override
    public String id() {
        return FeatureIds.ZOMBIE_ATTRIBUTES;
    }

    @Override
    public FeatureSchema featureSchema() {
        String p = "feature.zombie-attributes.options.attributes.";
        return new FeatureSchema(
                FeatureIds.ZOMBIE_ATTRIBUTES,
                "feature.zombie-attributes.name",
                "feature.zombie-attributes.description",
                Material.ZOMBIE_HEAD,
                true,
                List.of(
                        OptionSchema.decimal("attributes.MAX_HEALTH",
                                p + "MAX_HEALTH.label", p + "MAX_HEALTH.description",
                                Material.GOLDEN_APPLE, 0.1, 100000),
                        OptionSchema.decimal("attributes.FOLLOW_RANGE",
                                p + "FOLLOW_RANGE.label", p + "FOLLOW_RANGE.description",
                                Material.SPYGLASS, 0, 512),
                        OptionSchema.decimal("attributes.MOVEMENT_SPEED",
                                p + "MOVEMENT_SPEED.label", p + "MOVEMENT_SPEED.description",
                                Material.FEATHER, 0, 10),
                        OptionSchema.decimal("attributes.ATTACK_DAMAGE",
                                p + "ATTACK_DAMAGE.label", p + "ATTACK_DAMAGE.description",
                                Material.IRON_SWORD, 0, 10000),
                        OptionSchema.decimal("attributes.ARMOR",
                                p + "ARMOR.label", p + "ARMOR.description",
                                Material.IRON_CHESTPLATE, 0, 10000),
                        OptionSchema.decimal("attributes.ARMOR_TOUGHNESS",
                                p + "ARMOR_TOUGHNESS.label", p + "ARMOR_TOUGHNESS.description",
                                Material.NETHERITE_CHESTPLATE, 0, 10000),
                        OptionSchema.decimal("attributes.KNOCKBACK_RESISTANCE",
                                p + "KNOCKBACK_RESISTANCE.label", p + "KNOCKBACK_RESISTANCE.description",
                                Material.SHIELD, 0, 1),
                        OptionSchema.decimal("attributes.SPAWN_REINFORCEMENTS",
                                p + "SPAWN_REINFORCEMENTS.label", p + "SPAWN_REINFORCEMENTS.description",
                                Material.ZOMBIE_SPAWN_EGG, 0, 1)
                )
        );
    }

    @Override
    public void onSpawn(AbilityContext context) {
        ZombieAttributesConfig config = context.config().zombieAttributes();
        Zombie zombie = context.zombie();
        if (!config.enabled() || config.attributes().isEmpty()) {
            return;
        }
        for (Map.Entry<Attribute, Double> entry : config.attributes().entrySet()) {
            AttributeInstance instance = zombie.getAttribute(entry.getKey());
            if (instance == null) {
                continue;
            }
            double value = entry.getValue();
            if (!Double.isFinite(value) || value < 0.0) {
                continue;
            }
            if (Double.compare(instance.getBaseValue(), value) != 0.0) {
                instance.setBaseValue(value);
            }
        }

        NamespacedKey appliedKey = context.services().key(APPLIED_KEY);
        boolean firstApply = !zombie.getPersistentDataContainer().has(appliedKey, PersistentDataType.BYTE);
        AttributeInstance maxHealth = zombie.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            double max = maxHealth.getValue();
            if (max > 0.0) {
                if (firstApply) {
                    zombie.setHealth(max);
                } else if (zombie.getHealth() > max) {
                    zombie.setHealth(max);
                }
            }
        }
        if (firstApply) {
            zombie.getPersistentDataContainer().set(appliedKey, PersistentDataType.BYTE, (byte) 1);
        }
    }
}
