package org.nguyendevs.advancedZombie.ability;

import org.nguyendevs.advancedZombie.path.MovementRule;

import java.util.List;

public interface Ability {

    String id();

    boolean isAvailable(AbilityContext context);

    List<MovementRule> createRules(AbilityContext context);
}
