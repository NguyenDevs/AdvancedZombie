package org.nguyendevs.advancedZombie;

import com.destroystokyo.paper.entity.ai.GoalKey;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Zombie;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.nguyendevs.advancedZombie.ability.AbilityRegistry;
import org.nguyendevs.advancedZombie.ability.ArmorPiercingAbility;
import org.nguyendevs.advancedZombie.ability.BreakBlockAbility;
import org.nguyendevs.advancedZombie.ability.ForceOfUndeadAbility;
import org.nguyendevs.advancedZombie.ability.MobCriticalStrikesAbility;
import org.nguyendevs.advancedZombie.ability.SilverfishSummonAbility;
import org.nguyendevs.advancedZombie.ability.TankyMonstersAbility;
import org.nguyendevs.advancedZombie.ability.UndeadRageAbility;
import org.nguyendevs.advancedZombie.ability.WalkAbility;
import org.nguyendevs.advancedZombie.ability.ZombieAttributesAbility;
import org.nguyendevs.advancedZombie.brain.AbilityListener;
import org.nguyendevs.advancedZombie.brain.PlanningGate;
import org.nguyendevs.advancedZombie.brain.ZombieGoalManager;
import org.nguyendevs.advancedZombie.brain.ZombieListener;
import org.nguyendevs.advancedZombie.command.AzCommand;
import org.nguyendevs.advancedZombie.config.ConfigBundle;
import org.nguyendevs.advancedZombie.config.ConfigException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.nguyendevs.advancedZombie.config.ConfigLoader;
import org.nguyendevs.advancedZombie.config.ConfigLockManager;
import org.nguyendevs.advancedZombie.config.ConfigManager;
import org.nguyendevs.advancedZombie.gui.GuiManager;
import org.nguyendevs.advancedZombie.message.MessageService;
import org.nguyendevs.advancedZombie.path.PathPlanner;
import org.nguyendevs.advancedZombie.protection.CompositeProtectionHook;
import org.nguyendevs.advancedZombie.protection.EntityChangeBlockProtection;
import org.nguyendevs.advancedZombie.protection.ProtectionHook;
import org.nguyendevs.advancedZombie.protection.WorldGuardProtectionHook;

import java.util.ArrayList;
import java.util.List;

public final class AdvancedZombie extends JavaPlugin {

    private ConfigManager configManager;
    private ConfigBundle config;
    private MessageService messageService;
    private ConfigLockManager configLocks;
    private GuiManager guiManager;
    private ZombieGoalManager goalManager;
    private BukkitTask tickerTask;

    @Override
    public void onEnable() {
        LogoPrinter.printLogo(this);
        configManager = new ConfigManager(this);
        List<String> knownWorlds = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            knownWorlds.add(world.getName());
        }
        try {
            config = configManager.prepareAndLoad(knownWorlds);
        } catch (ConfigException exception) {
            getLogger().severe("Configuration error: " + exception.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        messageService = new MessageService(this);
        messageService.load();
        configLocks = new ConfigLockManager();
        guiManager = new GuiManager(this);
        Bukkit.getPluginManager().registerEvents(guiManager, this);
        guiManager.start();

        GoalKey<Zombie> goalKey = GoalKey.of(Zombie.class, new NamespacedKey(this, "zombie_brain"));
        AbilityRegistry abilities = new AbilityRegistry(List.of(
                new WalkAbility(),
                new ZombieAttributesAbility(),
                new BreakBlockAbility(),
                new UndeadRageAbility(),
                new ForceOfUndeadAbility(),
                new MobCriticalStrikesAbility(),
                new TankyMonstersAbility(),
                new ArmorPiercingAbility(),
                new SilverfishSummonAbility()
        ));
        ProtectionHook protection = createProtection();

        goalManager = new ZombieGoalManager(
                this,
                goalKey,
                config,
                abilities,
                protection,
                new PathPlanner(),
                new PlanningGate()
        );
        Bukkit.getPluginManager().registerEvents(new ZombieListener(this, goalManager), this);
        Bukkit.getPluginManager().registerEvents(new AbilityListener(this, goalManager), this);
        goalManager.start();
        AzCommand.register(this);
        tickerTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (goalManager != null) {
                goalManager.abilities().tick(goalManager.services());
            }
        }, 1L, 1L);
    }

    @Override
    public void onDisable() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
        if (guiManager != null) {
            guiManager.closeAll();
        }
        if (configLocks != null) {
            configLocks.clear();
        }
        if (goalManager != null) {
            goalManager.shutdown();
        }
        Bukkit.getScheduler().cancelTasks(this);
    }

    public ConfigBundle config() {
        return config;
    }

    public ZombieGoalManager goalManager() {
        return goalManager;
    }

    public MessageService messageService() {
        return messageService;
    }

    public ConfigLockManager configLocks() {
        return configLocks;
    }

    public GuiManager guiManager() {
        return guiManager;
    }

    public ConfigManager configManager() {
        return configManager;
    }

    public void reloadPluginConfig() {
        ConfigBundle newConfig = configManager.reload();
        messageService.load();
        goalManager.reloadConfig(newConfig);
        this.config = newConfig;
    }

    public void setFeatureEnabled(String featureId, boolean enabled) {
        String path = "features/" + featureId + ".yml";
        YamlConfiguration yaml = configManager.readUserFile(path);
        yaml.set("enabled", enabled);
        try {
            ConfigLoader.validateFeature(featureId, yaml);
        } catch (ConfigException exception) {
            throw new ConfigException(path + ": " + exception.getMessage());
        }
        configManager.saveUserFile(path, yaml);
        reloadPluginConfig();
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
