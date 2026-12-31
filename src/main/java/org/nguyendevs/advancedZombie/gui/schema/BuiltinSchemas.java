package org.nguyendevs.advancedZombie.gui.schema;

import org.bukkit.Material;

import java.util.List;

public final class BuiltinSchemas {

    private BuiltinSchemas() {
    }

    public static FeatureSchema globalConfig() {
        String prefix = "config-menu.options.";
        return new FeatureSchema(
                "config",
                "gui.general.title",
                "gui.general.title",
                Material.COMPARATOR,
                false,
                List.of(
                        OptionSchema.stringList("disabled-worlds",
                                prefix + "disabled-worlds.label", prefix + "disabled-worlds.description",
                                Material.BARRIER, ConfigValidators::worldList),
                        OptionSchema.bool("update-check",
                                prefix + "update-check.label", prefix + "update-check.description",
                                Material.SPYGLASS),
                        OptionSchema.bool("debug",
                                prefix + "debug.label", prefix + "debug.description",
                                Material.REDSTONE_TORCH),
                        OptionSchema.integer("performance.max-nodes",
                                prefix + "performance.max-nodes.label", prefix + "performance.max-nodes.description",
                                Material.COMPASS, 1, Integer.MAX_VALUE),
                        OptionSchema.integer("performance.plans-per-tick",
                                prefix + "performance.plans-per-tick.label",
                                prefix + "performance.plans-per-tick.description",
                                Material.CLOCK, 1, Integer.MAX_VALUE),
                        OptionSchema.integer("performance.replan-ticks",
                                prefix + "performance.replan-ticks.label",
                                prefix + "performance.replan-ticks.description",
                                Material.CLOCK, 1, Integer.MAX_VALUE),
                        OptionSchema.integer("performance.replan-jitter-ticks",
                                prefix + "performance.replan-jitter-ticks.label",
                                prefix + "performance.replan-jitter-ticks.description",
                                Material.CLOCK, 0, Integer.MAX_VALUE),
                        OptionSchema.integer("performance.post-action-replan-ticks",
                                prefix + "performance.post-action-replan-ticks.label",
                                prefix + "performance.post-action-replan-ticks.description",
                                Material.CLOCK, 1, Integer.MAX_VALUE),
                        OptionSchema.integer("performance.walk-timeout-ticks",
                                prefix + "performance.walk-timeout-ticks.label",
                                prefix + "performance.walk-timeout-ticks.description",
                                Material.CLOCK, 1, Integer.MAX_VALUE),
                        OptionSchema.integer("performance.target-search-interval-ticks",
                                prefix + "performance.target-search-interval-ticks.label",
                                prefix + "performance.target-search-interval-ticks.description",
                                Material.CLOCK, 1, Integer.MAX_VALUE),
                        OptionSchema.integer("gui.input-timeout-seconds",
                                prefix + "gui.input-timeout-seconds.label",
                                prefix + "gui.input-timeout-seconds.description",
                                Material.WRITABLE_BOOK, 1, 3600)
                )
        );
    }

    public static FeatureSchema profile() {
        String prefix = "profile-menu.options.";
        return new FeatureSchema(
                "profile",
                "gui.profile.title",
                "gui.profile.title",
                Material.PLAYER_HEAD,
                false,
                List.of(
                        OptionSchema.stringList("abilities",
                                prefix + "abilities.label", prefix + "abilities.description",
                                Material.ENCHANTED_BOOK, ConfigValidators::abilityList),
                        OptionSchema.decimal("spawn-chance",
                                prefix + "spawn-chance.label", prefix + "spawn-chance.description",
                                Material.EGG, 0, 100),
                        OptionSchema.string("tool",
                                prefix + "tool.label", prefix + "tool.description",
                                Material.DIAMOND_PICKAXE, ConfigValidators::itemOrEmpty)
                )
        );
    }
}
