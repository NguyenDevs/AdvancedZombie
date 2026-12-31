package org.nguyendevs.advancedZombie.config;

import java.util.Set;

public final class GlobalConfig {

    private final Set<String> disabledWorlds;
    private final boolean updateCheck;
    private final boolean debug;
    private final int maxNodes;
    private final int plansPerTick;
    private final int replanTicks;
    private final int replanJitterTicks;
    private final int postActionReplanTicks;
    private final int walkTimeoutTicks;
    private final int targetSearchIntervalTicks;
    private final int guiInputTimeoutSeconds;

    GlobalConfig(
            Set<String> disabledWorlds,
            boolean updateCheck,
            boolean debug,
            int maxNodes,
            int plansPerTick,
            int replanTicks,
            int replanJitterTicks,
            int postActionReplanTicks,
            int walkTimeoutTicks,
            int targetSearchIntervalTicks,
            int guiInputTimeoutSeconds
    ) {
        this.disabledWorlds = Set.copyOf(disabledWorlds);
        this.updateCheck = updateCheck;
        this.debug = debug;
        this.maxNodes = maxNodes;
        this.plansPerTick = plansPerTick;
        this.replanTicks = replanTicks;
        this.replanJitterTicks = replanJitterTicks;
        this.postActionReplanTicks = postActionReplanTicks;
        this.walkTimeoutTicks = walkTimeoutTicks;
        this.targetSearchIntervalTicks = targetSearchIntervalTicks;
        this.guiInputTimeoutSeconds = guiInputTimeoutSeconds;
    }

    public boolean isWorldEnabled(String worldName) {
        return !disabledWorlds.contains(worldName);
    }

    public Set<String> disabledWorlds() {
        return disabledWorlds;
    }

    public boolean updateCheck() {
        return updateCheck;
    }

    public boolean debug() {
        return debug;
    }

    public int maxNodes() {
        return maxNodes;
    }

    public int plansPerTick() {
        return plansPerTick;
    }

    public int replanTicks() {
        return replanTicks;
    }

    public int replanJitterTicks() {
        return replanJitterTicks;
    }

    public int postActionReplanTicks() {
        return postActionReplanTicks;
    }

    public int walkTimeoutTicks() {
        return walkTimeoutTicks;
    }

    public int targetSearchIntervalTicks() {
        return targetSearchIntervalTicks;
    }

    public int guiInputTimeoutSeconds() {
        return guiInputTimeoutSeconds;
    }
}
