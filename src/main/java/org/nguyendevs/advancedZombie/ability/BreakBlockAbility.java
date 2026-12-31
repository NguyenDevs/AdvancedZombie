package org.nguyendevs.advancedZombie.ability;

import org.bukkit.Material;
import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.action.BreakBlockAction;
import org.nguyendevs.advancedZombie.config.PluginConfig;
import org.nguyendevs.advancedZombie.config.ToolProfile;
import org.nguyendevs.advancedZombie.path.BlockSnapshot;
import org.nguyendevs.advancedZombie.path.BreakActionFactory;
import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.rule.BreakThroughRule;
import org.nguyendevs.advancedZombie.path.rule.DigDownRule;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.function.Predicate;

public final class BreakBlockAbility implements Ability {

    @Override
    public String id() {
        return "break-block";
    }

    @Override
    public boolean isAvailable(AbilityContext context) {
        return context.tool() != null;
    }

    @Override
    public List<MovementRule> createRules(AbilityContext context) {
        PluginConfig config = context.config();
        ToolProfile tool = context.tool();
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
                    context.currentTick(),
                    context.protection(),
                    context.toolStack(),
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
