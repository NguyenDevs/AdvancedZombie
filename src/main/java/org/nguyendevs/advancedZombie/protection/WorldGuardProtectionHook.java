package org.nguyendevs.advancedZombie.protection;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.logging.Logger;

public final class WorldGuardProtectionHook implements ProtectionHook {

    private final Logger logger;
    private final Object regionQuery;
    private final Method testState;
    private final Object buildFlag;
    private final Class<?> stateFlagClass;

    private WorldGuardProtectionHook(
            Logger logger,
            Object regionQuery,
            Method testState,
            Object buildFlag,
            Class<?> stateFlagClass
    ) {
        this.logger = logger;
        this.regionQuery = regionQuery;
        this.testState = testState;
        this.buildFlag = buildFlag;
        this.stateFlagClass = stateFlagClass;
    }

    public static WorldGuardProtectionHook tryCreate(Logger logger) {
        Plugin worldGuard = Bukkit.getPluginManager().getPlugin("WorldGuard");
        if (worldGuard == null) {
            return null;
        }
        try {
            ClassLoader loader = worldGuard.getClass().getClassLoader();
            Class<?> worldGuardPlugin = Class.forName(
                    "com.sk89q.worldguard.bukkit.WorldGuardPlugin", true, loader);
            Object pluginInstance = worldGuardPlugin.getMethod("inst").invoke(null);
            Object regionContainer = worldGuardPlugin.getMethod("getRegionContainer").invoke(pluginInstance);
            Object query = regionContainer.getClass().getMethod("createQuery").invoke(regionContainer);

            Class<?> flagsClass = Class.forName(
                    "com.sk89q.worldguard.protection.flags.Flags", true, loader);
            Object buildFlag = flagsClass.getField("BUILD").get(null);
            Class<?> stateFlagClass = Class.forName(
                    "com.sk89q.worldguard.protection.flags.StateFlag", true, loader);

            Method testState = null;
            for (Method method : query.getClass().getMethods()) {
                if (!method.getName().equals("testState") || method.getParameterCount() != 3) {
                    continue;
                }
                Class<?>[] types = method.getParameterTypes();
                if (types[0].equals(Location.class)
                        && types[2].isArray()
                        && types[2].getComponentType().isAssignableFrom(stateFlagClass)) {
                    testState = method;
                    break;
                }
            }
            if (testState == null) {
                logger.warning("WorldGuard found but its RegionQuery#testState signature was not recognized; "
                        + "WorldGuard hook disabled.");
                return null;
            }
            return new WorldGuardProtectionHook(logger, query, testState, buildFlag, stateFlagClass);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            logger.warning("WorldGuard found but hook setup failed: " + e);
            return null;
        }
    }

    @Override
    public boolean allowBreak(Block block, Entity entity) {
        try {
            Object flagArray = Array.newInstance(stateFlagClass, 1);
            Array.set(flagArray, 0, buildFlag);
            Object result = testState.invoke(regionQuery, block.getLocation(), null, flagArray);
            return !Boolean.FALSE.equals(result);
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.warning("WorldGuard hook check failed, allowing event protection to decide: " + e);
            return true;
        }
    }
}
