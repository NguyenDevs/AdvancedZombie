package org.nguyendevs.advancedZombie.ability;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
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
import org.nguyendevs.advancedZombie.path.Pos;
import org.nguyendevs.advancedZombie.path.rule.BreakSupportRule;
import org.nguyendevs.advancedZombie.path.rule.BreakThroughRule;
import org.nguyendevs.advancedZombie.path.rule.DigDownRule;
import org.nguyendevs.advancedZombie.path.rule.DigStairDownRule;
import org.nguyendevs.advancedZombie.path.rule.DigStairUpRule;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public final class BreakBlockAbility
        implements Ability, Ability.Movement, Ability.Spawn, Ability.FallbackBreak, Ability.AssistBreak {

    private static final String TOOL_ROLLED_KEY = "break_block_tool_rolled";
    private static final double CROSS_TOOL_SPEED_MULTIPLIER = 0.35;

    @Override
    public String id() {
        return FeatureIds.BREAK_BLOCK;
    }

    @Override
    public void onSpawn(AbilityContext context) {
        BreakBlockConfig config = context.config().breakBlock();
        EntityEquipment equipment = context.zombie().getEquipment();
        if (!config.enabled() || equipment == null) {
            return;
        }
        ItemStack hand = equipment.getItemInMainHand();
        if (hand != null && config.toolProfile(hand.getType()) != null) {
            return;
        }
        NamespacedKey rolledKey = context.services().key(TOOL_ROLLED_KEY);
        PersistentDataContainer data = context.zombie().getPersistentDataContainer();
        if (data.has(rolledKey, PersistentDataType.BYTE)) {
            return;
        }
        data.set(rolledKey, PersistentDataType.BYTE, (byte) 1);
        if (ThreadLocalRandom.current().nextDouble(100.0) >= config.toolChancePercent()) {
            return;
        }
        Material material = chooseTool(config);
        if (material == null) {
            return;
        }
        equipment.setItemInMainHand(new ItemStack(material));
        equipment.setItemInMainHandDropChance(0.0f);
    }

    private static Material chooseTool(BreakBlockConfig config) {
        Map<Material, Double> chances = config.toolChances();
        double total = 0.0;
        for (double weight : chances.values()) {
            if (weight > 0.0) {
                total += weight;
            }
        }
        if (total <= 0.0) {
            return config.toolProfile(Material.IRON_PICKAXE) != null
                    ? Material.IRON_PICKAXE
                    : config.toolMaterials().stream().findFirst().orElse(null);
        }
        double roll = ThreadLocalRandom.current().nextDouble(total);
        Material fallback = null;
        for (Map.Entry<Material, Double> entry : chances.entrySet()) {
            double weight = entry.getValue();
            if (weight <= 0.0) {
                continue;
            }
            fallback = entry.getKey();
            roll -= weight;
            if (roll < 0.0) {
                return entry.getKey();
            }
        }
        return fallback;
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
                        OptionSchema.decimal("dig-share-radius", p + "dig-share-radius.label",
                                p + "dig-share-radius.description", Material.LEAD, 0, 512),
                        OptionSchema.decimal("tool-chance-percent", p + "tool-chance-percent.label",
                                p + "tool-chance-percent.description", Material.EMERALD, 0, 100),
                        OptionSchema.stringMap("tool-chances", p + "tool-chances.label",
                                p + "tool-chances.description", Material.GOLDEN_PICKAXE,
                                MapValueType.DOUBLE, ConfigValidators::toolChanceMap),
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
        BreakSetup setup = setup(context);
        if (setup == null) {
            return List.of();
        }
        double penalty = setup.config().breakPathPenalty();
        return List.of(
                new BreakThroughRule(setup.canBreak(), setup.breakTicks(), setup.actionFactory(), penalty),
                new BreakSupportRule(setup.canBreak(), setup.breakTicks(), setup.actionFactory(), penalty, 4),
                new DigDownRule(setup.canBreak(), setup.breakTicks(), setup.actionFactory(), penalty),
                new DigStairUpRule(setup.canBreak(), setup.breakTicks(), setup.actionFactory(), penalty),
                new DigStairDownRule(setup.canBreak(), setup.breakTicks(), setup.actionFactory(), penalty)
        );
    }

    @Override
    public List<Action> fallbackBreakActions(AbilityContext context, LivingEntity target) {
        BreakSetup setup = setup(context);
        if (setup == null) {
            return List.of();
        }
        Zombie zombie = context.zombie();
        World world = zombie.getWorld();
        if (!target.getWorld().equals(world)) {
            return List.of();
        }
        Location eye = zombie.getEyeLocation();
        Location aim = target.getLocation().add(0.0, Math.min(1.2, target.getHeight() * 0.5), 0.0);
        Vector direction = aim.toVector().subtract(eye.toVector());
        if (direction.lengthSquared() < 0.0001 || !isFinite(direction)) {
            return List.of();
        }
        direction.normalize();
        RayTraceResult hit = world.rayTraceBlocks(eye, direction, 4.5, FluidCollisionMode.NEVER);
        if (hit != null && hit.getHitBlock() != null) {
            Action action = breakActionFor(context, setup, hit.getHitBlock());
            if (action != null) {
                return List.of(action);
            }
        }

        Pos feet = new Pos(
                zombie.getLocation().getBlockX(),
                zombie.getLocation().getBlockY(),
                zombie.getLocation().getBlockZ()
        );
        double dx = target.getX() - zombie.getX();
        double dz = target.getZ() - zombie.getZ();
        int stepX = Math.abs(dx) > 0.5 ? (dx > 0.0 ? 1 : -1) : 0;
        int stepZ = Math.abs(dz) > 0.5 ? (dz > 0.0 ? 1 : -1) : 0;
        List<Pos> candidates = new ArrayList<>(4);
        if (stepX == 0 && stepZ == 0) {
            candidates.add(feet.up().up());
            candidates.add(feet.down());
            candidates.add(feet.down().down());
        } else {
            Pos front = feet.add(stepX, 0, stepZ);
            if (target.getY() > zombie.getY() + 0.5) {
                candidates.add(front.up());
                candidates.add(front.up().up());
                candidates.add(front);
            } else if (target.getY() < zombie.getY() - 0.5) {
                candidates.add(front.down());
                candidates.add(front);
                candidates.add(feet.down());
            } else {
                candidates.add(front);
                candidates.add(front.up());
            }
        }
        for (Pos candidate : candidates) {
            Block block = world.getBlockAt(candidate.x(), candidate.y(), candidate.z());
            Action action = breakActionFor(context, setup, block);
            if (action != null) {
                return List.of(action);
            }
        }
        return List.of();
    }

    private BreakSetup setup(AbilityContext context) {
        BreakBlockConfig config = context.config().breakBlock();
        if (!config.enabled()) {
            return null;
        }
        EntityEquipment equipment = context.zombie().getEquipment();
        if (equipment == null) {
            return null;
        }
        ItemStack hand = equipment.getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            return null;
        }
        ToolProfile tool = config.toolProfile(hand.getType());
        if (tool == null) {
            return null;
        }
        Set<String> allowedNames = new HashSet<>();
        for (Material toolMaterial : config.toolMaterials()) {
            ToolProfile profile = config.toolProfile(toolMaterial);
            if (profile == null) {
                continue;
            }
            for (Material material : profile.blocks()) {
                allowedNames.add(material.name());
            }
        }
        Set<String> ownNames = new HashSet<>();
        for (Material material : tool.blocks()) {
            ownNames.add(material.name());
        }
        if (allowedNames.isEmpty()) {
            return null;
        }
        Predicate<BlockSnapshot> canBreak = snapshot -> allowedNames.contains(snapshot.id());
        ToDoubleFunction<BlockSnapshot> breakTicks = snapshot -> {
            double speed = ownNames.contains(snapshot.id())
                    ? tool.speed()
                    : tool.speed() * CROSS_TOOL_SPEED_MULTIPLIER;
            return config.breakTicks(snapshot.hardness(), Math.max(0.01, speed));
        };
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
        return new BreakSetup(config, canBreak, breakTicks, actionFactory);
    }

    @Override
    public Action assistBreakAction(AbilityContext context, World world, Pos pos, Material expectedType) {
        BreakSetup setup = setup(context);
        if (setup == null) {
            return null;
        }
        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
        if (block.getType() != expectedType || block.isPassable()) {
            return null;
        }
        BlockSnapshot snapshot = snapshot(block);
        if (!snapshot.breakable() || !setup.canBreak().test(snapshot)) {
            return null;
        }
        double ticks = setup.breakTicks().applyAsDouble(snapshot);
        if (!Double.isFinite(ticks) || ticks <= 0.0) {
            return null;
        }
        return setup.actionFactory().create(pos, snapshot, ticks);
    }

    private Action breakActionFor(AbilityContext context, BreakSetup setup, Block block) {
        if (block == null) {
            return null;
        }
        BlockSnapshot snapshot = snapshot(block);
        if (!snapshot.breakable() || !setup.canBreak().test(snapshot)) {
            return null;
        }
        double ticks = setup.breakTicks().applyAsDouble(snapshot);
        if (!Double.isFinite(ticks) || ticks <= 0.0) {
            return null;
        }
        Pos pos = new Pos(block.getX(), block.getY(), block.getZ());
        return setup.actionFactory().create(pos, snapshot, ticks);
    }

    private static BlockSnapshot snapshot(Block block) {
        Material type = block.getType();
        boolean passable = block.isPassable();
        boolean solid = !passable && type.isSolid();
        boolean lava = type == Material.LAVA;
        double hardness = type.getHardness();
        boolean tileEntity = false;
        if (!passable && hardness >= 0.0) {
            tileEntity = block.getState(false) instanceof TileState;
        }
        return new BlockSnapshot(type.name(), passable, solid, lava, hardness, tileEntity);
    }

    private static boolean isFinite(Vector vector) {
        return Double.isFinite(vector.getX()) && Double.isFinite(vector.getY()) && Double.isFinite(vector.getZ());
    }

    private record BreakSetup(
            BreakBlockConfig config,
            Predicate<BlockSnapshot> canBreak,
            ToDoubleFunction<BlockSnapshot> breakTicks,
            BreakActionFactory actionFactory
    ) {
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
