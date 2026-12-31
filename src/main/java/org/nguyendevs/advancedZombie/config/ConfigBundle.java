package org.nguyendevs.advancedZombie.config;

public final class ConfigBundle {

    private final GlobalConfig global;
    private final BreakBlockConfig breakBlock;
    private final UndeadRageConfig undeadRage;
    private final ForceOfUndeadConfig forceOfUndead;
    private final MobCriticalStrikesConfig mobCriticalStrikes;
    private final TankyMonstersConfig tankyMonsters;
    private final ArmorPiercingConfig armorPiercing;
    private final SilverfishSummonConfig silverfishSummon;
    private final ZombieAttributesConfig zombieAttributes;

    ConfigBundle(
            GlobalConfig global,
            BreakBlockConfig breakBlock,
            UndeadRageConfig undeadRage,
            ForceOfUndeadConfig forceOfUndead,
            MobCriticalStrikesConfig mobCriticalStrikes,
            TankyMonstersConfig tankyMonsters,
            ArmorPiercingConfig armorPiercing,
            SilverfishSummonConfig silverfishSummon,
            ZombieAttributesConfig zombieAttributes
    ) {
        this.global = global;
        this.breakBlock = breakBlock;
        this.undeadRage = undeadRage;
        this.forceOfUndead = forceOfUndead;
        this.mobCriticalStrikes = mobCriticalStrikes;
        this.tankyMonsters = tankyMonsters;
        this.armorPiercing = armorPiercing;
        this.silverfishSummon = silverfishSummon;
        this.zombieAttributes = zombieAttributes;
    }

    public GlobalConfig global() {
        return global;
    }

    public BreakBlockConfig breakBlock() {
        return breakBlock;
    }

    public UndeadRageConfig undeadRage() {
        return undeadRage;
    }

    public ForceOfUndeadConfig forceOfUndead() {
        return forceOfUndead;
    }

    public MobCriticalStrikesConfig mobCriticalStrikes() {
        return mobCriticalStrikes;
    }

    public TankyMonstersConfig tankyMonsters() {
        return tankyMonsters;
    }

    public ArmorPiercingConfig armorPiercing() {
        return armorPiercing;
    }

    public SilverfishSummonConfig silverfishSummon() {
        return silverfishSummon;
    }

    public ZombieAttributesConfig zombieAttributes() {
        return zombieAttributes;
    }

    public boolean featureEnabled(String featureId) {
        return switch (featureId) {
            case FeatureIds.ZOMBIE_ATTRIBUTES -> zombieAttributes.enabled();
            case FeatureIds.BREAK_BLOCK -> breakBlock.enabled();
            case FeatureIds.UNDEAD_RAGE -> undeadRage.enabled();
            case FeatureIds.FORCE_OF_THE_UNDEAD -> forceOfUndead.enabled();
            case FeatureIds.MOB_CRITICAL_STRIKES -> mobCriticalStrikes.enabled();
            case FeatureIds.TANKY_MONSTERS -> tankyMonsters.enabled();
            case FeatureIds.ARMOR_PIERCING -> armorPiercing.enabled();
            case FeatureIds.SILVERFISH_SUMMON -> silverfishSummon.enabled();
            default -> false;
        };
    }
}
