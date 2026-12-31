package org.nguyendevs.advancedZombie.config;

import java.util.List;
import java.util.Set;

public final class FeatureIds {

    public static final String BREAK_BLOCK = "break-block";
    public static final String UNDEAD_RAGE = "undead-rage";
    public static final String FORCE_OF_THE_UNDEAD = "force-of-the-undead";
    public static final String MOB_CRITICAL_STRIKES = "mob-critical-strikes";
    public static final String TANKY_MONSTERS = "tanky-monsters";
    public static final String ARMOR_PIERCING = "armor-piercing";
    public static final String SILVERFISH_SUMMON = "silverfish-summon";
    public static final String ZOMBIE_ATTRIBUTES = "zombie-attributes";

    public static final List<String> ALL = List.of(
            ZOMBIE_ATTRIBUTES,
            BREAK_BLOCK,
            UNDEAD_RAGE,
            FORCE_OF_THE_UNDEAD,
            MOB_CRITICAL_STRIKES,
            TANKY_MONSTERS,
            ARMOR_PIERCING,
            SILVERFISH_SUMMON
    );

    public static final Set<String> ALL_SET = Set.copyOf(ALL);

    private FeatureIds() {
    }
}
