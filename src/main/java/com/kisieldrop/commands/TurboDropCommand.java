package com.kisieldrop.commands;

import com.kisieldrop.Main;
import com.kisieldrop.managers.UserManager;
import com.kisieldrop.mysql.Database;
import com.kisieldrop.objects.User;
import com.kisieldrop.utils.HexUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import java.sql.SQLException;

import com.kisieldrop.mysql.Database;
import com.kisieldrop.objects.User;
import com.kisieldrop.utils.HexUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import java.sql.SQLException;

public class TurboDropCommand implements CommandExecutor {

    private final UserManager userManager;

    public TurboDropCommand(UserManager userManager) {
        this.userManager = userManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String s, @NotNull String[] args) {
        Player player = (Player) sender;

        if (!player.hasPermission("kisieldrop.admin")) {
            player.sendMessage(HexUtil.color("&cBrak Uprawnień."));
            return true;
        }

        if (args.length != 2) {
            player.sendMessage(HexUtil.color("&cPoprawne Użycie: /turbodrop <gracz/serwer> <czas>"));
            return true;
        }

        if(args[0].equalsIgnoreCase("serwer")) {
            long time;
            try {
                time = Long.parseLong(args[1]);
            } catch (NumberFormatException exception) {
                player.sendMessage(HexUtil.color("&cNieprawidłowy format czasu."));
                return true;
            }

            FileConfiguration configuration = Main.getInstance().getConfig();
            configuration.set("turbodrop", System.currentTimeMillis() + time);
            Main.getInstance().saveConfig();
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            player.sendMessage(HexUtil.color("&cPodany gracz jest offline."));
            return true;
        }

        long time;
        try {
            time = Long.parseLong(args[1]);
        } catch (NumberFormatException exception) {
            player.sendMessage(HexUtil.color("&cNieprawidłowy format czasu."));
            return true;
        }

        User user = userManager.getUser(target);
        if (user == null) {
            player.sendMessage(HexUtil.color("&cWystąpił błąd podczas pobierania danych gracza. Spróbuj ponownie."));
            return true;
        }
        user.setTurboDrop(System.currentTimeMillis() + time);
        player.sendMessage(HexUtil.color("&aTurboDrop został nadany dla gracza &6" + target.getName() + "&a."));

        // The user object is updated in the cache. It will be saved to the database asynchronously on player quit.
        // No direct database call is needed here.

        return true;
    }
}
