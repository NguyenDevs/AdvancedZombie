package org.nguyendevs.advancedZombie.action;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundGroup;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.nguyendevs.advancedZombie.path.Pos;
import org.nguyendevs.advancedZombie.protection.ProtectionHook;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntSupplier;

public final class BreakBlockAction implements Action {

    private final Zombie zombie;
    private final World world;
    private final Pos pos;
    private final Material expectedType;
    private final double totalTicks;
    private final IntSupplier currentTick;
    private final ProtectionHook protection;
    private final ItemStack tool;
    private final boolean dropBlocks;
    private final Set<UUID> viewers = new HashSet<>();

    private boolean started;
    private int startTick;
    private int lastEffect;

    public BreakBlockAction(
            Zombie zombie,
            Pos pos,
            Material expectedType,
            double totalTicks,
            IntSupplier currentTick,
            ProtectionHook protection,
            ItemStack tool,
            boolean dropBlocks
    ) {
        this.zombie = zombie;
        this.world = zombie.getWorld();
        this.pos = pos;
        this.expectedType = expectedType;
        this.totalTicks = totalTicks;
        this.currentTick = currentTick;
        this.protection = protection;
        this.tool = tool == null ? new ItemStack(Material.AIR) : tool;
        this.dropBlocks = dropBlocks;
    }

    @Override
    public Result start() {
        if (!zombie.isValid() || zombie.isDead() || !(totalTicks > 0.0)) {
            return Result.FAILED;
        }
        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
        if (!matches(block)) {
            return block.getType().isAir() || block.isPassable() ? Result.DONE : Result.FAILED;
        }
        started = true;
        startTick = currentTick.getAsInt();
        lastEffect = startTick - 4;
        zombie.getPathfinder().stopPathfinding();
        zombie.lookAt(block.getLocation().add(0.5, 0.5, 0.5));
        return Result.RUNNING;
    }

    @Override
    public Result tick() {
        if (!started) {
            return Result.FAILED;
        }
        if (!zombie.isValid() || zombie.isDead()) {
            cancel();
            return Result.FAILED;
        }
        if (zombie.getEquipment() == null
                || zombie.getEquipment().getItemInMainHand().getType() != tool.getType()) {
            clearCracks();
            started = false;
            return Result.FAILED;
        }
        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
        if (!matches(block)) {
            clearCracks();
            started = false;
            return block.getType().isAir() || block.isPassable() ? Result.DONE : Result.FAILED;
        }

        int now = currentTick.getAsInt();
        double progress = Math.min(1.0, (now - startTick) / totalTicks);
        if (progress >= 1.0) {
            if (!protection.allowBreak(block, zombie)) {
                clearCracks();
                started = false;
                return Result.FAILED;
            }
            destroy(block);
            started = false;
            return Result.DONE;
        }

        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        zombie.lookAt(center);
        sendCracks(block, (float) progress);
        if (now - lastEffect >= 4) {
            lastEffect = now;
            zombie.swingMainHand();
            world.playSound(center, block.getBlockSoundGroup().getHitSound(), 1.0f, 1.5f);
        }
        return Result.RUNNING;
    }

    @Override
    public void cancel() {
        started = false;
        clearCracks();
    }

    private boolean matches(Block block) {
        return block.getType() == expectedType && !block.isPassable();
    }

    public Pos targetPos() {
        return pos;
    }

    public Material expectedType() {
        return expectedType;
    }

    private Location blockLocation() {
        return new Location(world, pos.x(), pos.y(), pos.z());
    }

    private void sendCracks(Block block, float progress) {
        Location location = block.getLocation();
        for (Player viewer : zombie.getTrackedBy()) {
            viewers.add(viewer.getUniqueId());
            viewer.sendBlockDamage(location, progress, zombie);
        }
    }

    private void clearCracks() {
        if (viewers.isEmpty() && zombie.getTrackedBy().isEmpty()) {
            return;
        }
        Location location = blockLocation();
        Set<UUID> targets = new HashSet<>(viewers);
        for (Player viewer : zombie.getTrackedBy()) {
            targets.add(viewer.getUniqueId());
        }
        for (UUID id : targets) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                player.sendBlockDamage(location, 0.0f, zombie);
            }
        }
        viewers.clear();
    }

    private void destroy(Block block) {
        BlockData oldData = block.getBlockData();
        SoundGroup soundGroup = block.getBlockSoundGroup();
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        List<ItemStack> drops = new ArrayList<>();
        if (dropBlocks) {
            Collection<ItemStack> raw = block.getDrops(tool, zombie);
            for (ItemStack stack : raw) {
                if (stack != null && !stack.getType().isAir()) {
                    drops.add(stack);
                }
            }
        }

        clearCracks();
        zombie.swingMainHand();
        world.playSound(center, soundGroup.getBreakSound(), 1.0f, 1.0f);
        world.spawnParticle(Particle.BLOCK, center, 30, 0.3, 0.3, 0.3, oldData);
        block.setType(Material.AIR);
        for (ItemStack stack : drops) {
            world.dropItemNaturally(center, stack);
        }
    }
}
