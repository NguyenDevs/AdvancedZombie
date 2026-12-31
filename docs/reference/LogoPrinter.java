package org.nguyendevs.advancedZombie;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.plugin.Plugin;

public final class LogoPrinter {

    private LogoPrinter() {}

    public static void printLogo(Plugin plugin) {
        String[] lines = {
                "",
                "&a    █████╗ ██████╗ ██╗   ██╗ █████╗ ███╗   ██╗ ██████╗███████╗██████╗ ",
                "&a   ██╔══██╗██╔══██╗██║   ██║██╔══██╗████╗  ██║██╔════╝██╔════╝██╔══██╗",
                "&a   ███████║██║  ██║██║   ██║███████║██╔██╗ ██║██║     █████╗  ██║  ██║",
                "&a   ██╔══██║██║  ██║╚██╗ ██╔╝██╔══██║██║╚██╗██║██║     ██╔══╝  ██║  ██║",
                "&a   ██║  ██║██████╔╝ ╚████╔╝ ██║  ██║██║ ╚████║╚██████╗███████╗██████╔╝",
                "&a   ╚═╝  ╚═╝╚═════╝   ╚═══╝  ╚═╝  ╚═╝╚═╝  ╚═══╝ ╚═════╝╚══════╝╚═════╝ ",
                "",
                "&2   ███████╗ ██████╗ ███╗   ███╗██████╗ ██╗███████╗",
                "&2   ╚══███╔╝██╔═══██╗████╗ ████║██╔══██╗██║██╔════╝",
                "&2     ███╔╝ ██║   ██║██╔████╔██║██████╔╝██║█████╗  ",
                "&2    ███╔╝  ██║   ██║██║╚██╔╝██║██╔══██╗██║██╔══╝  ",
                "&2   ███████╗╚██████╔╝██║ ╚═╝ ██║██████╔╝██║███████╗",
                "&2   ╚══════╝ ╚═════╝ ╚═╝     ╚═╝╚═════╝ ╚═╝╚══════╝",
                "",
                "&2         Advanced Zombie",
                "&6         Version " + plugin.getPluginMeta().getVersion(),
                "&b         Development by NguyenDevs",
                ""
        };

        ConsoleCommandSender console = Bukkit.getConsoleSender();
        LegacyComponentSerializer serializer = LegacyComponentSerializer.legacyAmpersand();
        for (String line : lines) {
            console.sendMessage(serializer.deserialize(line));
        }
    }
}
