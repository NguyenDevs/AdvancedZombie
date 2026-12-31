package org.nguyendevs.advancedZombie;

import com.destroystokyo.paper.entity.ai.GoalKey;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Zombie;
import org.bukkit.plugin.java.JavaPlugin;
import org.nguyendevs.advancedZombie.ability.AbilityRegistry;
import org.nguyendevs.advancedZombie.ability.BreakBlockAbility;
import org.nguyendevs.advancedZombie.ability.WalkAbility;
import org.nguyendevs.advancedZombie.brain.PlanningGate;
import org.nguyendevs.advancedZombie.brain.ZombieGoalManager;
import org.nguyendevs.advancedZombie.brain.ZombieListener;
import org.nguyendevs.advancedZombie.command.AzCommand;
import org.nguyendevs.advancedZombie.config.ConfigException;
import org.nguyendevs.advancedZombie.config.ConfigLoader;
import org.nguyendevs.advancedZombie.config.PluginConfig;
import org.nguyendevs.advancedZombie.path.PathPlanner;
import org.nguyendevs.advancedZombie.protection.CompositeProtectionHook;
import org.nguyendevs.advancedZombie.protection.EntityChangeBlockProtection;
import org.nguyendevs.advancedZombie.protection.ProtectionHook;
import org.nguyendevs.advancedZombie.protection.WorldGuardProtectionHook;

import java.util.ArrayList;
import java.util.List;

public final class AdvancedZombie extends JavaPlugin {

    private PluginConfig config;
    private ZombieGoalManager goalManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        try {
            config = ConfigLoader.load(getConfig());
        } catch (ConfigException exception) {
            getLogger().severe("Invalid config.yml: " + exception.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        NamespacedKey zombieMarkKey = new NamespacedKey(this, "enabled");
        GoalKey<Zombie> goalKey = GoalKey.of(Zombie.class, new NamespacedKey(this, "zombie_brain"));

        AbilityRegistry abilities = new AbilityRegistry(List.of(
                new WalkAbility(),
                new BreakBlockAbility()
        ));
        ProtectionHook protection = createProtection();

        goalManager = new ZombieGoalManager(
                this,
                goalKey,
                zombieMarkKey,
                config,
                abilities,
                protection,
                new PathPlanner(),
                new PlanningGate()
        );
        Bukkit.getPluginManager().registerEvents(new ZombieListener(this, goalManager), this);
        goalManager.start();
        AzCommand.register(this);
    }

    @Override
    public void onDisable() {
        if (goalManager != null) {
            goalManager.shutdown();
        }
        Bukkit.getScheduler().cancelTasks(this);
    }

    public PluginConfig config() {
        return config;
    }

    public ZombieGoalManager goalManager() {
        return goalManager;
    }

    public void reloadPluginConfig() {
        reloadConfig();
        PluginConfig newConfig = ConfigLoader.load(getConfig());
        this.config = newConfig;
        if (goalManager != null) {
            goalManager.reloadConfig(newConfig);
        }
    }

    private ProtectionHook createProtection() {
        List<ProtectionHook> hooks = new ArrayList<>();
        if (Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
            WorldGuardProtectionHook worldGuard = WorldGuardProtectionHook.tryCreate(getLogger());
            if (worldGuard != null) {
                hooks.add(worldGuard);
            }
        }
        hooks.add(new EntityChangeBlockProtection());
        if (hooks.size() == 1) {
            return hooks.get(0);
        }
        return new CompositeProtectionHook(hooks);
    }
}
