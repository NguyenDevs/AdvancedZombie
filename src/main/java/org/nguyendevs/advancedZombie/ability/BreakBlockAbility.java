package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.action.BreakBlockAction;
import org.nguyendevs.advancedZombie.config.BreakBlockConfig;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.ToolProfile;
import org.nguyendevs.advancedZombie.gui.schema.ConfigValidators;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.gui.schema.MapValueType;
import org.nguyendevs.advancedZombie.gui.schema.OptionSchema;
import org.nguyendevs.advancedZombie.path.BlockSnapshot;
import org.nguyendevs.advancedZombie.path.BreakActionFactory;
import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.rule.BreakThroughRule;
import org.nguyendevs.advancedZombie.path.rule.DigDownRule;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public final class BreakBlockAbility implements Ability, Ability.Movement, Ability.Spawn {

    @Override
    public String id() {
        return FeatureIds.BREAK_BLOCK;
    }

    @Override
    public void onSpawn(AbilityContext context) {
        BreakBlockConfig config = context.config().breakBlock();
        if (!config.enabled() || context.zombie().getEquipment() == null) {
            return;
        }
        ItemStack hand = context.zombie().getEquipment().getItemInMainHand();
        if (hand != null && config.toolProfile(hand.getType()) != null) {
            return;
        }
        Material material = config.toolProfile(Material.IRON_PICKAXE) != null
                ? Material.IRON_PICKAXE
                : config.toolMaterials().stream().findFirst().orElse(null);
        if (material == null) {
            return;
        }
        context.zombie().getEquipment().setItemInMainHand(new ItemStack(material));
        context.zombie().getEquipment().setItemInMainHandDropChance(0.0f);
    }

    @Override
    public FeatureSchema featureSchema() {
        String p = "feature.break-block.options.";
        return new FeatureSchema(
                FeatureIds.BREAK_BLOCK,
                "feature.break-block.name",
                "feature.break-block.description",
                Material.DIAMOND_PICKAXE,
                true,
                List.of(
                        OptionSchema.decimal("max-target-distance", p + "max-target-distance.label",
                                p + "max-target-distance.description", Material.ENDER_PEARL, 0.1, 512),
                        OptionSchema.bool("drop-blocks", p + "drop-blocks.label",
                                p + "drop-blocks.description", Material.CHEST),
                        OptionSchema.decimal("hardness-multiplier", p + "hardness-multiplier.label",
                                p + "hardness-multiplier.description", Material.IRON_PICKAXE, 0.01, 100),
                        OptionSchema.decimal("speed-factor", p + "speed-factor.label",
                                p + "speed-factor.description", Material.GOLDEN_PICKAXE, 0.01, 100),
                        OptionSchema.decimal("min-ticks", p + "min-ticks.label",
                                p + "min-ticks.description", Material.CLOCK, 1, 100000),
                        OptionSchema.decimal("break-path-penalty", p + "break-path-penalty.label",
                                p + "break-path-penalty.description", Material.COMPASS, 0.000001, 100000),
                        OptionSchema.stringList("allowed-tools", p + "allowed-tools.label",
                                p + "allowed-tools.description", Material.IRON_PICKAXE, ConfigValidators::toolList),
                        OptionSchema.stringMap("tool-speeds", p + "tool-speeds.label",
                                p + "tool-speeds.description", Material.BLAZE_POWDER,
                                MapValueType.DOUBLE, ConfigValidators::toolSpeedMap),
                        OptionSchema.stringList("pickaxe-blocks", p + "pickaxe-blocks.label",
                                p + "pickaxe-blocks.description", Material.STONE, ConfigValidators::materialList),
                        OptionSchema.stringList("shovel-blocks", p + "shovel-blocks.label",
                                p + "shovel-blocks.description", Material.DIRT, ConfigValidators::materialList),
                        OptionSchema.stringList("axe-blocks", p + "axe-blocks.label",
                                p + "axe-blocks.description", Material.OAK_LOG, ConfigValidators::materialList)
                )
        );
    }

    @Override
    public List<MovementRule> movementRules(AbilityContext context) {
        BreakBlockConfig config = context.config().breakBlock();
        if (!config.enabled()) {
            return List.of();
        }
        ItemStack hand = context.zombie().getEquipment() == null
                ? null
                : context.zombie().getEquipment().getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            return List.of();
        }
        ToolProfile tool = config.toolProfile(hand.getType());
        if (tool == null) {
            return List.of();
        }
        Set<String> allowedNames = new HashSet<>();
        for (Material material : tool.blocks()) {
            allowedNames.add(material.name());
        }
        Predicate<BlockSnapshot> canBreak = snapshot -> allowedNames.contains(snapshot.id());
        ToDoubleFunction<BlockSnapshot> breakTicks = snapshot -> config.breakTicks(tool, snapshot.hardness());

        BreakActionFactory actionFactory = (pos, snapshot, ticks) -> {
            Material expected = Material.matchMaterial(snapshot.id());
            if (expected == null) {
                return failedAction();
            }
            return new BreakBlockAction(
                    context.zombie(),
                    pos,
                    expected,
                    ticks,
                    context.services()::currentTick,
                    context.protection(),
                    hand,
                    config.dropBlocks()
            );
        };

        return List.of(
                new BreakThroughRule(canBreak, breakTicks, actionFactory, config.breakPathPenalty()),
                new DigDownRule(canBreak, breakTicks, actionFactory, config.breakPathPenalty())
        );
    }

    private static Action failedAction() {
        return new Action() {
            @Override
            public Result start() {
                return Result.FAILED;
            }

            @Override
            public Result tick() {
                return Result.FAILED;
            }

            @Override
            public void cancel() {
            }
        };
    }
}
