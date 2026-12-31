package org.nguyendevs.advancedZombie.path;

public final class PathSearchContext {

    private final WorldView world;
    private final Pos goal;

    public PathSearchContext(WorldView world, Pos goal) {
        this.world = world;
        this.goal = goal;
    }

    public BlockSnapshot block(Pos pos) {
        return world.blockAt(pos.x(), pos.y(), pos.z());
    }

    public boolean isLoaded(Pos pos) {
        return world.isChunkLoaded(pos.x() >> 4, pos.z() >> 4);
    }

    public Pos goal() {
        return goal;
    }
}
