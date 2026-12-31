package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.action.BreakBlockAction;
import org.nguyendevs.advancedZombie.config.BreakBlockConfig;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.config.ToolProfile;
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

public final class BreakBlockAbility implements Ability, Ability.Movement {

    @Override
    public String id() {
        return FeatureIds.BREAK_BLOCK;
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
                new BreakThroughRule(canBreak, breakTicks, actionFactory, config.breakCostDivisor()),
                new DigDownRule(canBreak, breakTicks, actionFactory, config.breakCostDivisor())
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
