package org.nguyendevs.advancedZombie.ability;

import org.nguyendevs.advancedZombie.path.MovementRule;

import java.util.ArrayList;
import java.util.List;

public final class AbilityRegistry {

    private final List<Ability> abilities;

    public AbilityRegistry(List<Ability> abilities) {
        this.abilities = List.copyOf(abilities);
    }

    public List<MovementRule> rulesFor(AbilityContext context) {
        List<MovementRule> rules = new ArrayList<>();
        for (Ability ability : abilities) {
            if (ability.isAvailable(context)) {
                rules.addAll(ability.createRules(context));
            }
        }
        return rules;
    }
}
