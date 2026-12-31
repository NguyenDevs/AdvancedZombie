package org.nguyendevs.advancedZombie.command;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.nguyendevs.advancedZombie.AdvancedZombie;
import org.nguyendevs.advancedZombie.config.ConfigException;
import org.nguyendevs.advancedZombie.config.FeatureIds;
import org.nguyendevs.advancedZombie.sound.SoundEffect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class AzCommand {

    public static final String PERM_HELP = "advancedzombie.command.help";
    public static final String PERM_GUI = "advancedzombie.command.gui";
    public static final String PERM_RELOAD = "advancedzombie.command.reload";
    public static final String PERM_FEATURE = "advancedzombie.command.feature";

    private AzCommand() {
    }

    public static void register(AdvancedZombie plugin) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register(
                        "advancedzombie",
                        "AdvancedZombie management commands",
                        List.of("az"),
                        new Handler(plugin)
                ));
    }

    private static final class Handler implements BasicCommand {

        private final AdvancedZombie plugin;

        private Handler(AdvancedZombie plugin) {
            this.plugin = plugin;
        }

        @Override
        public void execute(CommandSourceStack source, String[] args) {
            CommandSender sender = source.getSender();
            if (args.length == 0) {
                handleHelp(sender);
                return;
            }
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "help" -> {
                    if (args.length != 1) {
                        syntaxError(sender, plugin.messageService().raw("general.help.help-usage"));
                        return;
                    }
                    handleHelp(sender);
                }
                case "gui" -> {
                    if (args.length != 1) {
                        syntaxError(sender, plugin.messageService().raw("general.help.gui-usage"));
                        return;
                    }
                    handleGui(sender);
                }
                case "reload" -> {
                    if (args.length != 1) {
                        syntaxError(sender, plugin.messageService().raw("general.help.reload-usage"));
                        return;
                    }
                    handleReload(sender);
                }
                case "feature" -> handleFeature(sender, args);
                default -> {
                    sender.sendMessage(plugin.messageService().get(
                            "general.command.unknown-subcommand", "value", args[0]));
                    SoundEffect.COMMAND_SYNTAX_ERROR.play(sender);
                }
            }
        }

        @Override
        public Collection<String> suggest(CommandSourceStack source, String[] args) {
            CommandSender sender = source.getSender();
            List<String> result = new ArrayList<>();
            if (args.length <= 1) {
                String prefix = args.length == 1 ? args[0].toLowerCase(Locale.ROOT) : "";
                for (String sub : List.of("help", "gui", "reload", "feature")) {
                    if (canUseSub(sender, sub) && sub.startsWith(prefix)) {
                        result.add(sub);
                    }
                }
                return result;
            }
            if (!args[0].equalsIgnoreCase("feature") || !has(sender, PERM_FEATURE)) {
                return result;
            }
            if (args.length == 2) {
                String prefix = args[1].toLowerCase(Locale.ROOT);
                for (String id : FeatureIds.ALL) {
                    if (id.startsWith(prefix)) {
                        result.add(id);
                    }
                }
            } else if (args.length == 3) {
                String prefix = args[2].toLowerCase(Locale.ROOT);
                if ("on".startsWith(prefix)) {
                    result.add("on");
                }
                if ("off".startsWith(prefix)) {
                    result.add("off");
                }
            }
            return result;
        }

        private boolean canUseSub(CommandSender sender, String sub) {
            return switch (sub) {
                case "help" -> has(sender, PERM_HELP);
                case "gui" -> sender instanceof Player && has(sender, PERM_GUI);
                case "reload" -> has(sender, PERM_RELOAD);
                case "feature" -> has(sender, PERM_FEATURE);
                default -> false;
            };
        }

        private void handleHelp(CommandSender sender) {
            if (!has(sender, PERM_HELP)) {
                permissionDenied(sender);
                return;
            }
            sender.sendMessage(plugin.messageService().get("general.help.header"));
            if (canUseSub(sender, "help")) {
                helpEntry(sender, "help");
            }
            if (canUseSub(sender, "gui")) {
                helpEntry(sender, "gui");
            }
            if (canUseSub(sender, "reload")) {
                helpEntry(sender, "reload");
            }
            if (canUseSub(sender, "feature")) {
                helpEntry(sender, "feature");
            }
            SoundEffect.COMMAND_SUCCESS.play(sender);
        }

        private void helpEntry(CommandSender sender, String name) {
            sender.sendMessage(plugin.messageService().get(
                    "general.help.entry",
                    "usage", plugin.messageService().raw("general.help." + name + "-usage"),
                    "description", plugin.messageService().raw("general.help." + name + "-description")
            ));
        }

        private void handleGui(CommandSender sender) {
            if (!has(sender, PERM_GUI)) {
                permissionDenied(sender);
                return;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.messageService().get("general.player-only"));
                return;
            }
            if (!player.hasPermission("advancedzombie.gui.view")) {
                permissionDenied(player);
                return;
            }
            plugin.guiManager().openMain(player);
        }

        private void handleReload(CommandSender sender) {
            if (!has(sender, PERM_RELOAD)) {
                permissionDenied(sender);
                return;
            }
            try {
                plugin.reloadPluginConfig();
                sender.sendMessage(plugin.messageService().get("general.command.reload"));
                SoundEffect.COMMAND_RELOAD.play(sender);
            } catch (ConfigException exception) {
                plugin.getLogger().warning("Config reload failed: " + exception.getMessage());
                sender.sendMessage(plugin.messageService().get(
                        "general.command.error", "error", exception.getMessage()));
                SoundEffect.COMMAND_ERROR.play(sender);
            }
        }

        private void handleFeature(CommandSender sender, String[] args) {
            if (!has(sender, PERM_FEATURE)) {
                permissionDenied(sender);
                return;
            }
            if (args.length != 3) {
                syntaxError(sender, plugin.messageService().raw("general.feature.usage"));
                return;
            }
            String feature = args[1].toLowerCase(Locale.ROOT);
            if (!FeatureIds.ALL_SET.contains(feature)) {
                sender.sendMessage(plugin.messageService().get(
                        "general.feature.unknown",
                        "feature", args[1],
                        "features", String.join(", ", FeatureIds.ALL)
                ));
                SoundEffect.COMMAND_ERROR.play(sender);
                return;
            }
            String state = args[2].toLowerCase(Locale.ROOT);
            boolean enabled;
            if (state.equals("on")) {
                enabled = true;
            } else if (state.equals("off")) {
                enabled = false;
            } else {
                sender.sendMessage(plugin.messageService().get(
                        "general.feature.invalid-state", "value", args[2]));
                SoundEffect.COMMAND_SYNTAX_ERROR.play(sender);
                return;
            }
            String path = "features/" + feature + ".yml";
            String owner = ownerId(sender);
            if (!plugin.configLocks().tryLock(path, owner)) {
                sender.sendMessage(plugin.messageService().get(
                        "general.feature.locked", "file", path));
                SoundEffect.COMMAND_ERROR.play(sender);
                return;
            }
            try {
                plugin.setFeatureEnabled(feature, enabled);
                sender.sendMessage(plugin.messageService().get(
                        enabled ? "general.feature.enabled" : "general.feature.disabled",
                        "feature", feature));
                SoundEffect.COMMAND_SUCCESS.play(sender);
            } catch (ConfigException exception) {
                plugin.getLogger().warning("Could not update feature " + feature + ": " + exception.getMessage());
                sender.sendMessage(plugin.messageService().get(
                        "general.feature.save-failed",
                        "feature", feature,
                        "error", exception.getMessage()
                ));
                SoundEffect.COMMAND_ERROR.play(sender);
            } finally {
                plugin.configLocks().release(path, owner);
            }
        }

        private void syntaxError(CommandSender sender, String usage) {
            sender.sendMessage(plugin.messageService().get(
                    "general.command.syntax-error", "usage", usage));
            SoundEffect.COMMAND_SYNTAX_ERROR.play(sender);
        }

        private void permissionDenied(CommandSender sender) {
            sender.sendMessage(plugin.messageService().get("general.no-permission"));
            SoundEffect.PERMISSION_DENIED.play(sender);
        }

        private static boolean has(CommandSender sender, String permission) {
            return sender instanceof ConsoleCommandSender || sender.hasPermission(permission);
        }

        private static String ownerId(CommandSender sender) {
            if (sender instanceof Player player) {
                return "player:" + player.getUniqueId();
            }
            return "console";
        }
    }
}
