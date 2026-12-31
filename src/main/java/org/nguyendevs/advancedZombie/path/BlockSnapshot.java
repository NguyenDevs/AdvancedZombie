package org.nguyendevs.advancedZombie.path;

public record BlockSnapshot(
        String id,
        boolean passable,
        boolean solid,
        boolean lava,
        double hardness,
        boolean tileEntity
) {

    public static final BlockSnapshot AIR = new BlockSnapshot("AIR", true, false, false, 0.0, false);

    public boolean breakable() {
        return !passable && !lava && !tileEntity && hardness >= 0.0;
    }
}
