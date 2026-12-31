package org.nguyendevs.advancedZombie.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.nguyendevs.advancedZombie.AdvancedZombie;
import org.nguyendevs.advancedZombie.config.ConfigException;
import org.nguyendevs.advancedZombie.config.PluginConfig;

import java.util.List;
import java.util.Locale;

public final class AzCommand {

    private AzCommand() {
    }

    public static void register(AdvancedZombie plugin) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands commands = event.registrar();

            LiteralArgumentBuilder<CommandSourceStack> spawn = Commands.literal("spawn")
                    .requires(Commands.hasPermission("advancedzombie.command.spawn"))
                    .executes(context -> spawn(plugin, context.getSource(), "IRON_PICKAXE"))
                    .then(Commands.argument("tool", StringArgumentType.word())
                            .suggests((context, builder) -> {
                                for (Material material : plugin.config().toolMaterials()) {
                                    builder.suggest(material.name());
                                }
                                return builder.buildFuture();
                            })
                            .executes(context -> spawn(
                                    plugin,
                                    context.getSource(),
                                    StringArgumentType.getString(context, "tool")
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

    private static int spawn(AdvancedZombie plugin, CommandSourceStack source, String toolName) {
        CommandSender sender = source.getSender();
        if (!(sender instanceof Player player)) {
            source.sendFailure(Component.text("Only players can use /az spawn."));
            return 0;
        }
        PluginConfig config = plugin.config();
        Material material = Material.matchMaterial(toolName.trim().toUpperCase(Locale.ROOT));
        if (material == null || config.toolProfile(material) == null) {
            source.sendFailure(Component.text("Unknown or disabled tool: " + toolName));
            return 0;
        }
        Location location = player.getLocation();
        Zombie zombie = player.getWorld().spawn(location, Zombie.class, spawned -> {
            plugin.goalManager().mark(spawned);
            if (spawned.getEquipment() != null) {
                spawned.getEquipment().setItemInMainHand(new ItemStack(material));
                spawned.getEquipment().setItemInMainHandDropChance(0.0f);
            }
            spawned.setTarget(player);
        });
        plugin.goalManager().attach(zombie);
        source.sendSuccess(Component.text("Spawned AdvancedZombie with " + material.name()), false);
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
