package org.nguyendevs.advancedZombie.ability;

import org.nguyendevs.advancedZombie.path.MovementRule;
import org.nguyendevs.advancedZombie.path.rule.FallRule;
import org.nguyendevs.advancedZombie.path.rule.JumpRule;
import org.nguyendevs.advancedZombie.path.rule.WalkRule;

import java.util.List;

public final class WalkAbility implements Ability {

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
    public boolean isAvailable(AbilityContext context) {
        return true;
    }

    @Override
    public List<MovementRule> createRules(AbilityContext context) {
        return RULES;
    }
}
