package org.nguyendevs.suddendeath.Features.mob.hostile;

import com.destroystokyo.paper.entity.ai.Goal;
import com.destroystokyo.paper.entity.ai.GoalKey;
import com.destroystokyo.paper.entity.ai.GoalType;
import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.inventory.ItemStack;
import org.nguyendevs.suddendeath.Features.base.AbstractFeature;
import org.nguyendevs.suddendeath.Hook.CustomFlag;
import org.nguyendevs.suddendeath.Utils.Feature;

import java.util.*;

public class ZombieBreakBlockFeature extends AbstractFeature {

    private static final int MAX_NODES = 600;
    private static final int PLANS_PER_TICK = 3;
    private static final int REPLAN_TICKS = 20;
    private static final int WALK_TIMEOUT = 100;
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final Map<String, Set<Material>> materialCache = new HashMap<>();
    private GoalKey<Zombie> key;
    private int planTick, plansThisTick;

    private record Pos(int x, int y, int z) {
        static Pos of(Location l) { return new Pos(l.getBlockX(), l.getBlockY(), l.getBlockZ()); }
        Pos add(int dx, int dy, int dz) { return new Pos(x + dx, y + dy, z + dz); }
        Block block(World w) { return w.getBlockAt(x, y, z); }
    }

    private record Node(Pos pos, double g, double f) {}

    /** Đứng ở {@code stand} rồi đập lần lượt các block trong {@code blocks}. */
    private record Dig(Pos stand, Deque<Block> blocks) {}

    @Override
    public String getName() {
        return "Zombie Break Block";
    }

    @Override
    protected void onEnable() {
        key = GoalKey.of(Zombie.class, new NamespacedKey(plugin, "break_block"));
        Bukkit.getWorlds().forEach(w -> w.getEntitiesByClass(Zombie.class).forEach(this::attach));
    }

    @Override
    protected void onDisable() {
        Bukkit.getWorlds().forEach(w -> w.getEntitiesByClass(Zombie.class)
                .forEach(z -> Bukkit.getMobGoals().removeGoal(z, key)));
        materialCache.clear();
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof Zombie zombie)
            Bukkit.getScheduler().runTask(plugin, () -> attach(zombie));
    }

    private void attach(Zombie zombie) {
        if (zombie.isValid() && !Bukkit.getMobGoals().hasGoal(zombie, key))
            Bukkit.getMobGoals().addGoal(zombie, 1, new BreakGoal(zombie));
    }

    private final class BreakGoal implements Goal<Zombie> {
        private final Zombie zombie;
        private UUID memory;
        private Dig dig;
        private Block current;
        private int startTick, digStart, lastEffect, nextPlan, nextSearch;

        BreakGoal(Zombie zombie) {
            this.zombie = zombie;
        }

        @Override
        public boolean shouldActivate() {
            int now = Bukkit.getCurrentTick();
            if (now < nextPlan || !Feature.ZOMBIE_BREAK_BLOCK.isEnabled(zombie.getWorld())) return false;

            Material tool = zombie.getEquipment().getItemInMainHand().getType();
            if (!isTool(tool)) {
                nextPlan = now + REPLAN_TICKS;
                return false;
            }
            LivingEntity target = findTarget(now);
            if (target == null) {
                nextPlan = now + REPLAN_TICKS;
                return false;
            }
            if (planTick != now) {
                planTick = now;
                plansThisTick = 0;
            }
            if (plansThisTick >= PLANS_PER_TICK) return false;
            plansThisTick++;
            nextPlan = now + REPLAN_TICKS + RANDOM.nextInt(10);

            dig = plan(zombie, Pos.of(target.getLocation()), tool);
            return dig != null;
        }

        @Override
        public boolean shouldStayActive() {
            return dig != null && zombie.isValid() && isTool(zombie.getEquipment().getItemInMainHand().getType());
        }

        @Override
        public void start() {
            startTick = Bukkit.getCurrentTick();
            current = null;
        }

        @Override
        public void stop() {
            clearDamage();
            zombie.getPathfinder().stopPathfinding();
            dig = null;
            current = null;
        }

        @Override
        public void tick() {
            int now = Bukkit.getCurrentTick();
            World world = zombie.getWorld();
            Location stand = new Location(world, dig.stand.x + 0.5, dig.stand.y, dig.stand.z + 0.5);

            if (current == null && zombie.getLocation().distanceSquared(stand) > 1.0) {
                if (now - startTick > WALK_TIMEOUT) dig = null;
                else zombie.getPathfinder().moveTo(stand, 1.0);
                return;
            }

            ItemStack tool = zombie.getEquipment().getItemInMainHand();
            if (current == null) {
                current = dig.blocks.poll();
                if (current == null || !canDig(current, tool.getType())) {
                    dig = null;
                    return;
                }
                digStart = lastEffect = now;
                zombie.getPathfinder().stopPathfinding();
            }
            // bị đẩy ra xa hoặc block đã đổi
            if (current.isPassable() || zombie.getLocation().distanceSquared(stand) > 4.0) {
                dig = null;
                return;
            }

            zombie.lookAt(current.getLocation().add(0.5, 0.5, 0.5));
            double total = breakTicks(tool.getType(), current.getType());
            float progress = (float) Math.min(1.0, (now - digStart) / total);

            if (progress < 1f) {
                sendDamage(progress);
                if (now - lastEffect >= 4) {
                    lastEffect = now;
                    zombie.swingMainHand();
                    world.playSound(current.getLocation(),
                            current.getBlockData().getSoundGroup().getHitSound(), 1f, 1.5f);
                }
                return;
            }

            clearDamage();
            destroy(zombie, current, tool);
            current = null;
            if (dig.blocks.isEmpty()) {
                dig = null;
                nextPlan = now + 2;
            }
        }

        private LivingEntity findTarget(int now) {
            double max = Feature.ZOMBIE_BREAK_BLOCK.getDouble("max-target-distance");
            double maxSq = max * max;
            LivingEntity target = zombie.getTarget();
            if (target instanceof Player p && !isHuntable(p)) {
                zombie.setTarget(null);
                target = null;
            }
            if (target instanceof Player || target instanceof Villager) {
                if (target instanceof Player) memory = target.getUniqueId();
                return target;
            }

            Player remembered = memory == null ? null : Bukkit.getPlayer(memory);
            if (remembered == null || !inRange(remembered, maxSq)) {
                memory = null;
                if (now < nextSearch) return null;
                nextSearch = now + 40;
                remembered = zombie.getWorld().getPlayers().stream()
                        .filter(p -> inRange(p, maxSq))
                        .min(Comparator.comparingDouble(
                                (Player p) -> p.getLocation().distanceSquared(zombie.getLocation())))
                        .orElse(null);
            }
            if (remembered != null) {
                memory = remembered.getUniqueId();
                zombie.setTarget(remembered);
            }
            return remembered;
        }

        private boolean inRange(Player p, double maxSq) {
            return isHuntable(p) && p.getWorld().equals(zombie.getWorld())
                    && p.getLocation().distanceSquared(zombie.getLocation()) <= maxSq;
        }

        private void sendDamage(float progress) {
            for (Player p : zombie.getTrackedBy())
                p.sendBlockDamage(current.getLocation(), progress, zombie);
        }

        private void clearDamage() {
            if (current != null) sendDamage(0f);
        }

        @Override
        public GoalKey<Zombie> getKey() {
            return key;
        }

        @Override
        public EnumSet<GoalType> getTypes() {
            return EnumSet.of(GoalType.MOVE, GoalType.LOOK);
        }
    }

    /* ---------- A*: đi, nhảy 1, rơi 1, đập, đào xuống ---------- */

    private Dig plan(Zombie zombie, Pos goal, Material tool) {
        World world = zombie.getWorld();
        Pos start = Pos.of(zombie.getLocation());
        var open = new PriorityQueue<Node>(Comparator.comparingDouble(Node::f));
        var cost = new HashMap<Pos, Double>();
        var parent = new HashMap<Pos, Pos>();
        open.add(new Node(start, 0, distance(start, goal)));
        cost.put(start, 0.0);
        Pos best = start;
        int left = MAX_NODES;

        while (!open.isEmpty() && left > 0) {
            Node n = open.poll();
            Pos p = n.pos();
            if (n.g() > cost.get(p)) continue;
            left--;
            if (distance(p, goal) < distance(best, goal)) best = p;
            if (p.equals(goal)) break;

            List<Pos> next = new ArrayList<>(13);
            for (int[] d : DIRS)
                for (int dy = -1; dy <= 1; dy++) next.add(p.add(d[0], dy, d[1]));
            next.add(p.add(0, -1, 0));

            for (Pos to : next) {
                if (!loaded(world, to) || !to.add(0, -1, 0).block(world).getType().isSolid()) continue;
                double c = 1;
                for (Pos cell : cells(p, to)) c += cellCost(cell.block(world), tool);
                double g = n.g() + c;
                if (g >= cost.getOrDefault(to, Double.POSITIVE_INFINITY)) continue;
                cost.put(to, g);
                parent.put(to, p);
                open.add(new Node(to, g, g + distance(to, goal)));
            }
        }

        LinkedList<Pos> path = new LinkedList<>();
        for (Pos p = best; p != null; p = parent.get(p)) path.addFirst(p);

        // bước đầu tiên trên đường có block chắn
        Pos from = null;
        for (Pos to : path) {
            if (from != null) {
                Deque<Block> blocks = new ArrayDeque<>();
                for (Pos cell : cells(from, to)) {
                    Block b = cell.block(world);
                    if (!b.isPassable()) blocks.add(b);
                }
                if (!blocks.isEmpty()) return new Dig(from, blocks);
            }
            from = to;
        }
        return null; // đường thông: để AI vanilla tự đuổi
    }

    /** Các ô phải trống để đi từ from sang to, xếp từ trên xuống. */
    private List<Pos> cells(Pos from, Pos to) {
        if (from.x == to.x && from.z == to.z) return List.of(to);
        if (to.y > from.y) return List.of(from.add(0, 2, 0), to.add(0, 1, 0), to);
        if (to.y < from.y) return List.of(to.add(0, 2, 0), to.add(0, 1, 0), to);
        return List.of(to.add(0, 1, 0), to);
    }

    private double cellCost(Block b, Material tool) {
        if (b.getType() == Material.LAVA) return Double.POSITIVE_INFINITY;
        if (b.isPassable()) return 0;
        return canDig(b, tool) ? breakTicks(tool, b.getType()) / 5 : Double.POSITIVE_INFINITY;
    }

    private static double distance(Pos a, Pos b) {
        return Math.max(Math.abs(a.x - b.x) + Math.abs(a.z - b.z), Math.abs(a.y - b.y));
    }

    private static boolean loaded(World w, Pos p) {
        return w.isChunkLoaded(p.x >> 4, p.z >> 4);
    }

    /* ---------- block, công cụ ---------- */

    private boolean canDig(Block block, Material tool) {
        Material type = block.getType();
        if (type.getHardness() < 0 || !breakable(tool).contains(type)) return false;
        if (block.getState() instanceof TileState) return false; // rương, lò...
        Location loc = block.getLocation();
        return plugin.getWorldGuard().isFlagAllowedAtLocation(loc, CustomFlag.SDS_BREAK)
                && !plugin.getClaimManager().isClaimed(loc);
    }

    private Set<Material> breakable(Material tool) {
        String name = tool.name();
        String path = name.endsWith("_PICKAXE") ? "breakable-pickaxe-blocks"
                : name.endsWith("_SHOVEL") ? "breakable-shovel-blocks" : "breakable-axe-blocks";
        return materialCache.computeIfAbsent(Feature.ZOMBIE_BREAK_BLOCK.getString(path), list -> {
            Set<Material> set = EnumSet.noneOf(Material.class);
            for (String s : list.split(",")) {
                Material m = Material.matchMaterial(s.trim());
                if (m != null) set.add(m);
            }
            return set;
        });
    }

    private void destroy(Zombie zombie, Block block, ItemStack tool) {
        if (!new EntityChangeBlockEvent(zombie, block, Material.AIR.createBlockData()).callEvent()) return;

        World world = block.getWorld();
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        world.spawnParticle(Particle.BLOCK, center, 30, 0.3, 0.3, 0.3, block.getBlockData());
        world.playSound(center, block.getBlockData().getSoundGroup().getBreakSound(), 1f, 1f);
        zombie.swingMainHand();

        List<Item> drops = new ArrayList<>();
        if (Feature.ZOMBIE_BREAK_BLOCK.getBoolean("drop-blocks"))
            for (ItemStack stack : block.getDrops(tool)) drops.add(world.dropItemNaturally(center, stack));
        block.setType(Material.AIR);

        double seconds = Feature.ZOMBIE_BREAK_BLOCK.getDouble("drop-remove-interval");
        if (seconds > 0 && !drops.isEmpty())
            Bukkit.getScheduler().runTaskLater(plugin,
                    () -> drops.forEach(Entity::remove), (long) (seconds * 20));
    }

    private static double breakTicks(Material tool, Material block) {
        String name = tool.name();
        double speed = name.startsWith("NETHERITE") ? 9 : name.startsWith("DIAMOND") ? 8
                : name.startsWith("GOLDEN") ? 12 : name.startsWith("IRON") ? 6
                : name.startsWith("STONE") ? 4 : name.startsWith("WOODEN") ? 2 : 1;
        return Math.max(5, block.getHardness() * 1.5 * 20 / speed * 0.25);
    }

    private static boolean isTool(Material m) {
        String n = m.name();
        return n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL") || n.endsWith("_AXE");
    }

    private static boolean isHuntable(Player p) {
        GameMode mode = p.getGameMode();
        return !p.isDead() && (mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE);
    }
}
