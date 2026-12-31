package org.nguyendevs.advancedZombie.path;

public record Pos(int x, int y, int z) {

    public Pos add(int dx, int dy, int dz) {
        return new Pos(x + dx, y + dy, z + dz);
    }

    public Pos up() {
        return new Pos(x, y + 1, z);
    }

    public Pos down() {
        return new Pos(x, y - 1, z);
    }
}
