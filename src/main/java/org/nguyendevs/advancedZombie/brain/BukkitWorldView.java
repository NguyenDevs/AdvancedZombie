package org.nguyendevs.advancedZombie.brain;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.nguyendevs.advancedZombie.path.BlockSnapshot;
import org.nguyendevs.advancedZombie.path.Pos;
import org.nguyendevs.advancedZombie.path.WorldView;

import java.util.HashMap;
import java.util.Map;

public final class BukkitWorldView implements WorldView {

    private final World world;
    private final Map<Pos, BlockSnapshot> cache = new HashMap<>();

    public BukkitWorldView(World world) {
        this.world = world;
    }

    @Override
    public BlockSnapshot blockAt(int x, int y, int z) {
        return cache.computeIfAbsent(new Pos(x, y, z), this::read);
    }

    @Override
    public boolean isChunkLoaded(int chunkX, int chunkZ) {
        return world.isChunkLoaded(chunkX, chunkZ);
    }

    private BlockSnapshot read(Pos pos) {
        if (pos.y() < world.getMinHeight() || pos.y() >= world.getMaxHeight()) {
            return BlockSnapshot.AIR;
        }
        Block block = world.getBlockAt(pos.x(), pos.y(), pos.z());
        Material type = block.getType();
        boolean passable = block.isPassable();
        boolean solid = !passable && type.isSolid();
        boolean lava = type == Material.LAVA;
        double hardness = type.getHardness();
        boolean tileEntity = false;
        if (!passable && hardness >= 0.0) {
            BlockState state = block.getState(false);
            tileEntity = state instanceof TileState;
        }
        return new BlockSnapshot(type.name(), passable, solid, lava, hardness, tileEntity);
    }
}
