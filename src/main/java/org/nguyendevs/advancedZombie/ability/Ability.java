package org.nguyendevs.advancedZombie.ability;

import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.combat.AttackContext;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.path.MovementRule;

import java.util.List;

public interface Ability {

    String id();

    default boolean isBase() {
        return false;
    }

    default FeatureSchema featureSchema() {
        return null;
    }

    interface Spawn {
        void onSpawn(AbilityContext context);
    }

    interface Damaged {
        void onDamaged(AbilityContext context, EntityDamageEvent event);
    }

    interface Attack {
        void onAttack(AbilityContext context, AttackContext attack);
    }

    interface Death {
        void onDeath(AbilityContext context, EntityDeathEvent event);
    }

    interface Tick {
        void tickSkill(AbilityServices services);
    }

    interface Movement {
        List<MovementRule> movementRules(AbilityContext context);
    }

    interface Cleanup {
        void clear(AbilityContext context);
    }

    interface Shutdown {
        void shutdown();
    }

    interface MinionAttack {
        void onMinionAttack(AbilityServices services, EntityDamageByEntityEvent event);
    }

    interface FallbackBreak {
        List<Action> fallbackBreakActions(AbilityContext context, LivingEntity target);
    }

    interface AssistBreak {
        Action assistBreakAction(AbilityContext context, org.bukkit.World world,
                org.nguyendevs.advancedZombie.path.Pos pos, org.bukkit.Material expectedType);
    }
}
