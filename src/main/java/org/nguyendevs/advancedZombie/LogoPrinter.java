package org.nguyendevs.advancedZombie;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

public final class LogoPrinter {

    private LogoPrinter() {
    }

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
        for (String line : lines) {
            Component component = org.nguyendevs.advancedZombie.message.ColorParser.parse(line);
            Bukkit.getConsoleSender().sendMessage(component);
        }
    }
}
