package org.nguyendevs.advancedZombie.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.nguyendevs.advancedZombie.AdvancedZombie;
import org.nguyendevs.advancedZombie.config.ConfigException;
import org.nguyendevs.advancedZombie.zombie.ZombieProfile;

import java.util.List;
import java.util.Optional;

public final class AzCommand {

    private AzCommand() {
    }

    public static void register(AdvancedZombie plugin) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands commands = event.registrar();

            LiteralArgumentBuilder<CommandSourceStack> spawn = Commands.literal("spawn")
                    .requires(Commands.hasPermission("advancedzombie.command.spawn"))
                    .executes(context -> spawn(plugin, context.getSource(), "default"))
                    .then(Commands.argument("profile", StringArgumentType.word())
                            .suggests((context, builder) -> {
                                for (String name : plugin.config().profiles().asMap().keySet()) {
                                    builder.suggest(name);
                                }
                                return builder.buildFuture();
                            })
                            .executes(context -> spawn(
                                    plugin,
                                    context.getSource(),
                                    StringArgumentType.getString(context, "profile")
                            )));

            LiteralArgumentBuilder<CommandSourceStack> reload = Commands.literal("reload")
                    .requires(Commands.hasPermission("advancedzombie.command.reload"))
                    .executes(context -> reload(plugin, context.getSource()));

            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("az")
                    .then(spawn)
                    .then(reload);

            commands.register(root.build(), "AdvancedZombie commands", List.of("advancedzombie"));
        });
    }

    private static int spawn(AdvancedZombie plugin, CommandSourceStack source, String profileName) {
        CommandSender sender = source.getSender();
        if (!(sender instanceof Player player)) {
            source.sendFailure(Component.text("Only players can use /az spawn."));
            return 0;
        }
        Optional<ZombieProfile> profile = plugin.config().profiles().profile(profileName);
        if (profile.isEmpty()) {
            source.sendFailure(Component.text("Unknown zombie profile: " + profileName + ". Available: "
                    + String.join(", ", plugin.config().profiles().asMap().keySet())));
            return 0;
        }
        Location location = player.getLocation();
        ZombieProfile zombieProfile = profile.get();
        Zombie zombie = player.getWorld().spawn(
                location,
                Zombie.class,
                org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.CUSTOM,
                false,
                spawned -> plugin.goalManager().assignProfile(spawned, zombieProfile)
        );
        plugin.goalManager().assignProfile(zombie, zombieProfile);
        plugin.goalManager().attach(zombie);
        zombie.setTarget(player);
        source.sendSuccess(Component.text("Spawned AdvancedZombie with profile '" + zombieProfile.name() + "'"), false);
        return 1;
    }

    private static int reload(AdvancedZombie plugin, CommandSourceStack source) {
        try {
            plugin.reloadPluginConfig();
            source.sendSuccess(Component.text("AdvancedZombie config reloaded."), false);
            return 1;
        } catch (ConfigException exception) {
            plugin.getLogger().warning("Config reload failed: " + exception.getMessage());
            source.sendFailure(Component.text("Config reload failed: " + exception.getMessage()));
            return 0;
        }
    }
}
