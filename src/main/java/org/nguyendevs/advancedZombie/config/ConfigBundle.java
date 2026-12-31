package org.nguyendevs.advancedZombie.config;

import org.nguyendevs.advancedZombie.zombie.ProfilesConfig;

public final class ConfigBundle {

    private final GlobalConfig global;
    private final BreakBlockConfig breakBlock;
    private final UndeadRageConfig undeadRage;
    private final ForceOfUndeadConfig forceOfUndead;
    private final MobCriticalStrikesConfig mobCriticalStrikes;
    private final TankyMonstersConfig tankyMonsters;
    private final ArmorPiercingConfig armorPiercing;
    private final SilverfishSummonConfig silverfishSummon;
    private final ProfilesConfig profiles;

    ConfigBundle(
            GlobalConfig global,
            BreakBlockConfig breakBlock,
            UndeadRageConfig undeadRage,
            ForceOfUndeadConfig forceOfUndead,
            MobCriticalStrikesConfig mobCriticalStrikes,
            TankyMonstersConfig tankyMonsters,
            ArmorPiercingConfig armorPiercing,
            SilverfishSummonConfig silverfishSummon,
            ProfilesConfig profiles
    ) {
        this.global = global;
        this.breakBlock = breakBlock;
        this.undeadRage = undeadRage;
        this.forceOfUndead = forceOfUndead;
        this.mobCriticalStrikes = mobCriticalStrikes;
        this.tankyMonsters = tankyMonsters;
        this.armorPiercing = armorPiercing;
        this.silverfishSummon = silverfishSummon;
        this.profiles = profiles;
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

    public ProfilesConfig profiles() {
        return profiles;
    }
}
