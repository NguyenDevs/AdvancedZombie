package org.nguyendevs.advancedZombie.ability;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Zombie;
import org.nguyendevs.advancedZombie.combat.CombatMath;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.ForceOfUndeadConfig;

public final class ForceOfUndeadAbility implements Ability, Ability.Spawn, Ability.Cleanup {

    private static final String MODIFIER_KEY = "force_of_the_undead_attack_damage";

    @Override
    public String id() {
        return FeatureIds.FORCE_OF_THE_UNDEAD;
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
