package org.nguyendevs.advancedZombie.ability;

import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.rule.FallRule;
import org.nguyendevs.advancedZombie.path.rule.JumpRule;
import org.nguyendevs.advancedZombie.path.rule.WalkRule;

import java.util.List;

public final class WalkAbility implements Ability, Ability.Movement {

    private static final List<MovementRule> RULES = List.of(
            new WalkRule(),
            new JumpRule(),
            new FallRule()
    );

    @Override
    public String id() {
        return "walk";
    }

    @Override
    public boolean isBase() {
        return true;
    }

    @Override
    public List<MovementRule> movementRules(AbilityContext context) {
        return RULES;
    }
}
