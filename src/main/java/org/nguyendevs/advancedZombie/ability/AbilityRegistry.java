package org.nguyendevs.advancedZombie.ability;

import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.nguyendevs.advancedZombie.action.Action;
import org.nguyendevs.advancedZombie.combat.AttackContext;
import org.nguyendevs.advancedZombie.gui.schema.FeatureSchema;
import org.nguyendevs.advancedZombie.path.MovementRule;

import java.util.ArrayList;
import java.util.List;

public final class AbilityRegistry {

    private final List<Ability> abilities;

    public AbilityRegistry(List<Ability> abilities) {
        this.abilities = List.copyOf(abilities);
    }

    public List<String> orderedAbilityIds() {
        List<String> ids = new ArrayList<>(abilities.size());
        for (Ability ability : abilities) {
            ids.add(ability.id());
        }
        return List.copyOf(ids);
    }

    public List<FeatureSchema> featureSchemas() {
        List<FeatureSchema> schemas = new ArrayList<>();
        for (Ability ability : abilities) {
            FeatureSchema schema = ability.featureSchema();
            if (schema != null) {
                schemas.add(schema);
            }
        }
        return List.copyOf(schemas);
    }

    public List<MovementRule> baseMovementRules(AbilityContext context) {
        List<MovementRule> rules = new ArrayList<>();
        for (Ability ability : abilities) {
            if (ability.isBase() && ability instanceof Ability.Movement movement) {
                rules.addAll(movement.movementRules(context));
            }
        }
        return rules;
    }

    public List<MovementRule> movementRules(AbilityContext context) {
        List<MovementRule> rules = new ArrayList<>();
        for (Ability ability : abilities) {
            if (ability instanceof Ability.Movement movement) {
                rules.addAll(movement.movementRules(context));
            }
        }
        return rules;
    }

    public List<Action> fallbackBreakActions(AbilityContext context, LivingEntity target) {
        for (Ability ability : abilities) {
            if (ability instanceof Ability.FallbackBreak hook) {
                List<Action> actions = hook.fallbackBreakActions(context, target);
                if (!actions.isEmpty()) {
                    return actions;
                }
            }
        }
        return List.of();
    }

    public Action assistBreakAction(AbilityContext context, org.bukkit.World world,
            org.nguyendevs.advancedZombie.path.Pos pos, org.bukkit.Material expectedType) {
        for (Ability ability : abilities) {
            if (ability instanceof Ability.AssistBreak hook) {
                Action action = hook.assistBreakAction(context, world, pos, expectedType);
                if (action != null) {
                    return action;
                }
            }
        }
        return null;
    }

    public void fireSpawn(AbilityContext context) {
        for (Ability ability : abilities) {
            if (ability instanceof Ability.Spawn hook) {
                hook.onSpawn(context);
            }
        }
    }

    public void fireDamaged(AbilityContext context, EntityDamageEvent event) {
        for (Ability ability : abilities) {
            if (ability instanceof Ability.Damaged hook) {
                hook.onDamaged(context, event);
            }
        }
    }

    public void fireAttack(AbilityContext context, LivingEntity target, EntityDamageByEntityEvent event) {
        AttackContext attack = new AttackContext(context, target, event);
        for (Ability ability : abilities) {
            if (ability instanceof Ability.Attack hook) {
                hook.onAttack(context, attack);
            }
        }
        attack.resolveAndApply();
    }

    public void fireDeath(AbilityContext context, EntityDeathEvent event) {
        for (Ability ability : abilities) {
            if (ability instanceof Ability.Death hook) {
                hook.onDeath(context, event);
            }
        }
    }

    public void fireMinionAttack(AbilityServices services, EntityDamageByEntityEvent event) {
        for (Ability ability : abilities) {
            if (ability instanceof Ability.MinionAttack hook) {
                hook.onMinionAttack(services, event);
            }
        }
    }

    public void tick(AbilityServices services) {
        for (Ability ability : abilities) {
            if (ability instanceof Ability.Tick hook) {
                hook.tickSkill(services);
            }
        }
    }

    public void clear(AbilityContext context) {
        for (Ability ability : abilities) {
            if (ability instanceof Ability.Cleanup hook) {
                hook.clear(context);
            }
        }
    }

    public void shutdown() {
        for (Ability ability : abilities) {
            if (ability instanceof Ability.Shutdown hook) {
                hook.shutdown();
            }
        }
    }
}
