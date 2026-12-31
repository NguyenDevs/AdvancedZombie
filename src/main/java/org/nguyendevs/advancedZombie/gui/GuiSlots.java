package org.nguyendevs.advancedZombie.gui;

import org.nguyendevs.advancedZombie.config.FeatureIds;

/**
 * Hardcoded GUI slot positions. Edit this enum to move items around.
 */
public enum GuiSlots {
    MAIN_FEATURES(4, 10, 12, 14, 16, 29, 31, 33),
    FEATURE_ZOMBIE_ATTRIBUTES(4, 10, 11, 12, 19, 20, 21, 29, 30),
    FEATURE_BREAK_BLOCK(4, 11, 13, 15, 17, 20, 22, 24, 26, 28, 29, 31, 33, 35, 39),
    FEATURE_UNDEAD_RAGE(4, 20, 22, 24),
    FEATURE_FORCE_OF_THE_UNDEAD(4, 22),
    FEATURE_MOB_CRITICAL_STRIKES(4, 21, 23),
    FEATURE_TANKY_MONSTERS(4, 21, 23),
    FEATURE_ARMOR_PIERCING(4, 20, 22, 24),
    FEATURE_SILVERFISH_SUMMON(4, 11, 13, 15, 20, 22, 24, 29, 31, 33, 39, 41),
    FEATURE_DEFAULT(1, 3, 5, 7, 19, 21, 23, 25, 37, 39, 41, 43),
    GENERAL_CONFIG(1, 3, 5, 7, 19, 21, 23, 25, 38, 40, 42),

    BUTTON_PREV(45),
    BUTTON_BACK(47),
    BUTTON_PAGE(49),
    BUTTON_CLOSE(51),
    BUTTON_NEXT(53),
    MAIN_GENERAL(47),
    MAIN_CLOSE(51);

    private final int[] slots;

    GuiSlots(int... slots) {
        this.slots = slots;
    }

    public int[] slots() {
        return slots.clone();
    }

    public int slot() {
        return slots[0];
    }

    public static GuiSlots forFeature(String featureId) {
        if (featureId == null) {
            return FEATURE_DEFAULT;
        }
        return switch (featureId) {
            case FeatureIds.ZOMBIE_ATTRIBUTES -> FEATURE_ZOMBIE_ATTRIBUTES;
            case FeatureIds.BREAK_BLOCK -> FEATURE_BREAK_BLOCK;
            case FeatureIds.UNDEAD_RAGE -> FEATURE_UNDEAD_RAGE;
            case FeatureIds.FORCE_OF_THE_UNDEAD -> FEATURE_FORCE_OF_THE_UNDEAD;
            case FeatureIds.MOB_CRITICAL_STRIKES -> FEATURE_MOB_CRITICAL_STRIKES;
            case FeatureIds.TANKY_MONSTERS -> FEATURE_TANKY_MONSTERS;
            case FeatureIds.ARMOR_PIERCING -> FEATURE_ARMOR_PIERCING;
            case FeatureIds.SILVERFISH_SUMMON -> FEATURE_SILVERFISH_SUMMON;
            default -> FEATURE_DEFAULT;
        };
    }
}
