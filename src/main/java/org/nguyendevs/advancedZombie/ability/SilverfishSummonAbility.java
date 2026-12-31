package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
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
import org.nguyendevs.advancedZombie.gui.schema.ConfigValidators;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.gui.schema.MapValueType;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;
import org.nguyendevs.advancedZombie.sound.SoundEffect;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class SilverfishSummonAbility implements Ability, Ability.Death, Ability.MinionAttack {

    private static final String SUMMONED_SILVERFISH_KEY = "summoned_silverfish";

    @Override
    public String id() {
        return FeatureIds.SILVERFISH_SUMMON;
    }

    @Override
    public FeatureSchema featureSchema() {
        String p = "feature.silverfish-summon.options.";
        return new FeatureSchema(
                FeatureIds.SILVERFISH_SUMMON,
                "feature.silverfish-summon.name",
                "feature.silverfish-summon.description",
                Material.INFESTED_STONE,
                true,
                List.of(
                        OptionSchema.decimal("chance-percent",
                                p + "chance-percent.label", p + "chance-percent.description",
                                Material.ENDER_EYE, 0, 100),
                        OptionSchema.integer("min-count",
                                p + "min-count.label", p + "min-count.description",
                                Material.SILVERFISH_SPAWN_EGG, 0, Integer.MAX_VALUE),
                        OptionSchema.integer("max-count",
                                p + "max-count.label", p + "max-count.description",
                                Material.SILVERFISH_SPAWN_EGG, 0, Integer.MAX_VALUE),
                        OptionSchema.decimal("debuff.min-duration-seconds",
                                p + "debuff.min-duration-seconds.label",
                                p + "debuff.min-duration-seconds.description",
                                Material.CLOCK, 0.05, 3600),
                        OptionSchema.decimal("debuff.max-duration-seconds",
                                p + "debuff.max-duration-seconds.label",
                                p + "debuff.max-duration-seconds.description",
                                Material.CLOCK, 0.05, 3600),
                        OptionSchema.stringMap("debuff.effects",
                                p + "debuff.effects.label", p + "debuff.effects.description",
                                Material.SPIDER_EYE, MapValueType.INTEGER, ConfigValidators::debuffEffectsMap),
                        OptionSchema.decimal("parasite.chance-percent",
                                p + "parasite.chance-percent.label", p + "parasite.chance-percent.description",
                                Material.SCULK_CATALYST, 0, 100),
                        OptionSchema.decimal("parasite.min-duration-seconds",
                                p + "parasite.min-duration-seconds.label",
                                p + "parasite.min-duration-seconds.description",
                                Material.CLOCK, 0.05, 3600),
                        OptionSchema.decimal("parasite.max-duration-seconds",
                                p + "parasite.max-duration-seconds.label",
                                p + "parasite.max-duration-seconds.description",
                                Material.CLOCK, 0.05, 3600),
                        OptionSchema.integer("parasite.infested-amplifier",
                                p + "parasite.infested-amplifier.label",
                                p + "parasite.infested-amplifier.description",
                                Material.SCULK_CATALYST, 0, 255),
                        OptionSchema.integer("parasite.weakness-amplifier",
                                p + "parasite.weakness-amplifier.label",
                                p + "parasite.weakness-amplifier.description",
                                Material.FERMENTED_SPIDER_EYE, 0, 255)
                )
        );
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
        Location center = location.clone().add(0.0, 0.5, 0.0);
        world.spawnParticle(Particle.SMOKE, center, 24, 0.4, 0.3, 0.4, 0.05);
        SoundEffect.SILVERFISH_SUMMON.play(center);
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
        Location location = victim.getLocation().add(0.0, victim.getHeight() * 0.55, 0.0);
        victim.getWorld().spawnParticle(Particle.SCULK_SOUL, location, 12, 0.3, 0.4, 0.3, 0.05);
        SoundEffect.SILVERFISH_DEBUFF.play(location);
        if (victim instanceof Player player
                && ThreadLocalRandom.current().nextDouble() * 100.0 < config.parasiteChancePercent()) {
            int parasiteTicks = SilverfishMath.debuffTicks(
                    config.parasiteMinDurationSeconds(),
                    config.parasiteMaxDurationSeconds(),
                    ThreadLocalRandom.current().nextDouble()
            );
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.INFESTED, parasiteTicks, config.parasiteInfestedAmplifier()));
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.WEAKNESS, parasiteTicks, config.parasiteWeaknessAmplifier()));
            player.getWorld().spawnParticle(
                    Particle.SCULK_SOUL, location, 18, 0.35, 0.45, 0.35, 0.05);
            player.getWorld().spawnParticle(
                    Particle.DAMAGE_INDICATOR, location, 6, 0.25, 0.25, 0.25, 0.05);
            SoundEffect.SILVERFISH_PARASITE.play(location);
            if (silverfish.isValid()) {
                silverfish.setHealth(0.0);
            }
        }
    }
}
