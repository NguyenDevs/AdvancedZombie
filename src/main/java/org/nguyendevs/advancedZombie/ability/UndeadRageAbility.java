package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.nguyendevs.advancedZombie.combat.CombatMath;
import org.nguyendevs.advancedZombie.combat.UndeadRageMath;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.UndeadRageConfig;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;
import org.bukkit.Material;
import java.util.List;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class UndeadRageAbility
        implements Ability, Ability.Damaged, Ability.Tick, Ability.Cleanup, Ability.Shutdown {

    private final Map<UUID, Long> activeUntil = new HashMap<>();

    @Override
    public String id() {
        return FeatureIds.UNDEAD_RAGE;
    }

    @Override
    public FeatureSchema featureSchema() {
        String p = "feature.undead-rage.options.";
        return new FeatureSchema(
                FeatureIds.UNDEAD_RAGE,
                "feature.undead-rage.name",
                "feature.undead-rage.description",
                Material.BLAZE_POWDER,
                true,
                List.of(
                        OptionSchema.decimal("duration-seconds", p + "duration-seconds.label",
                                p + "duration-seconds.description", Material.CLOCK, 0.05, 3600),
                        OptionSchema.decimal("damage-bonus-percent", p + "damage-bonus-percent.label",
                                p + "damage-bonus-percent.description", Material.IRON_SWORD, 0, 10000),
                        OptionSchema.decimal("speed-bonus-percent", p + "speed-bonus-percent.label",
                                p + "speed-bonus-percent.description", Material.SUGAR, 0, 10000)
                )
        );
    }

    @Override
    public void onDamaged(AbilityContext context, EntityDamageEvent event) {
        UndeadRageConfig config = context.config().undeadRage();
        if (!config.enabled() || !(event instanceof EntityDamageByEntityEvent) || event.getDamage() <= 0.0) {
            return;
        }
        Zombie zombie = context.zombie();
        if (!zombie.isValid() || zombie.isDead()) {
            return;
        }
        long expiresAt = (long) context.currentTick() + UndeadRageMath.durationTicks(config.durationSeconds());
        applyModifiers(context.services(), zombie, config);
        activeUntil.put(zombie.getUniqueId(), expiresAt);
    }

    @Override
    public void tickSkill(AbilityServices services) {
        if (activeUntil.isEmpty()) {
            return;
        }
        UndeadRageConfig config = services.config().undeadRage();
        if (!config.enabled()) {
            clearAll(services);
            return;
        }
        int now = services.currentTick();
        Iterator<Map.Entry<UUID, Long>> iterator = activeUntil.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Long> entry = iterator.next();
            if (UndeadRageMath.isActive(entry.getValue(), now)) {
                continue;
            }
            Entity entity = Bukkit.getEntity(entry.getKey());
            if (entity instanceof Zombie zombie && zombie.isValid()) {
                removeModifiers(services, zombie);
            }
            iterator.remove();
        }
    }

    @Override
    public void clear(AbilityContext context) {
        activeUntil.remove(context.zombie().getUniqueId());
        removeModifiers(context.services(), context.zombie());
    }

    @Override
    public void shutdown() {
        activeUntil.clear();
    }

    private void clearAll(AbilityServices services) {
        for (UUID id : activeUntil.keySet()) {
            Entity entity = Bukkit.getEntity(id);
            if (entity instanceof Zombie zombie && zombie.isValid()) {
                removeModifiers(services, zombie);
            }
        }
        activeUntil.clear();
    }

    private void applyModifiers(AbilityServices services, Zombie zombie, UndeadRageConfig config) {
        applyScalar(
                zombie,
                Attribute.ATTACK_DAMAGE,
                services.key("undead_rage_attack_damage"),
                config.damageBonusPercent()
        );
        applyScalar(
                zombie,
                Attribute.MOVEMENT_SPEED,
                services.key("undead_rage_movement_speed"),
                config.speedBonusPercent()
        );
    }

    private void applyScalar(Zombie zombie, Attribute attribute, org.bukkit.NamespacedKey key, double percent) {
        AttributeInstance instance = zombie.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(key);
        if (percent <= 0.0) {
            return;
        }
        instance.addTransientModifier(new AttributeModifier(
                key,
                CombatMath.scalarModifier(percent),
                AttributeModifier.Operation.ADD_SCALAR
        ));
    }

    private void removeModifiers(AbilityServices services, Zombie zombie) {
        AttributeInstance attack = zombie.getAttribute(Attribute.ATTACK_DAMAGE);
        if (attack != null) {
            attack.removeModifier(services.key("undead_rage_attack_damage"));
        }
        AttributeInstance speed = zombie.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(services.key("undead_rage_movement_speed"));
        }
    }
}
