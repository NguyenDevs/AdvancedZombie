package org.nguyendevs.advancedZombie.path;

public interface WorldView {

    BlockSnapshot blockAt(int x, int y, int z);

    boolean isChunkLoaded(int chunkX, int chunkZ);
}
