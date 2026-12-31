package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Silverfish;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.nguyendevs.advancedZombie.combat.SilverfishMath;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.SilverfishSummonConfig;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class SilverfishSummonAbility implements Ability, Ability.Death, Ability.MinionAttack {

    private static final String SUMMONED_SILVERFISH_KEY = "summoned_silverfish";

    @Override
    public String id() {
        return FeatureIds.SILVERFISH_SUMMON;
    }

    @Override
    public void onDeath(AbilityContext context, EntityDeathEvent event) {
        SilverfishSummonConfig config = context.config().silverfishSummon();
        if (!config.enabled()) {
            return;
        }
        if (ThreadLocalRandom.current().nextDouble() * 100.0 >= config.chancePercent()) {
            return;
        }
        int count = SilverfishMath.count(
                config.minCount(),
                config.maxCount(),
                ThreadLocalRandom.current().nextDouble()
        );
        Zombie zombie = context.zombie();
        World world = zombie.getWorld();
        Location location = zombie.getLocation();
        for (int i = 0; i < count; i++) {
            world.spawn(location, Silverfish.class, silverfish ->
                    silverfish.getPersistentDataContainer().set(
                            context.services().key(SUMMONED_SILVERFISH_KEY),
                            PersistentDataType.BYTE,
                            (byte) 1
                    ));
        }
    }

    @Override
    public void onMinionAttack(AbilityServices services, EntityDamageByEntityEvent event) {
        SilverfishSummonConfig config = services.config().silverfishSummon();
        if (!config.enabled()) {
            return;
        }
        if (!(event.getDamager() instanceof Silverfish silverfish)
                || !silverfish.getPersistentDataContainer().has(
                services.key(SUMMONED_SILVERFISH_KEY), PersistentDataType.BYTE)) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity victim)) {
            return;
        }
        if (!services.config().global().isWorldEnabled(victim.getWorld().getName())) {
            return;
        }
        int ticks = SilverfishMath.debuffTicks(
                config.minDebuffDurationSeconds(),
                config.maxDebuffDurationSeconds(),
                ThreadLocalRandom.current().nextDouble()
        );
        for (Map.Entry<PotionEffectType, Integer> entry : config.debuffEffects().entrySet()) {
            victim.addPotionEffect(new PotionEffect(entry.getKey(), ticks, entry.getValue()));
        }
    }
}
