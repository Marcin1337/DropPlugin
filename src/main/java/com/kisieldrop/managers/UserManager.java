package com.kisieldrop.managers;

import com.kisieldrop.Main;
import com.kisieldrop.mysql.Database;
import org.bukkit.entity.Player;
import com.kisieldrop.objects.User;
import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class UserManager {

    private final Database database;
    private final Map<UUID, User> userCache = new ConcurrentHashMap<>();

    public UserManager(Database database) {
        this.database = database;
    }

    public void loadUser(Player player) {
        Bukkit.getScheduler().runTaskAsynchronously(Main.getInstance(), () -> {
            User user = database.getUserByUUID(player.getUniqueId().toString());
            if (user == null) {
                user = new User(player.getName(), player.getUniqueId().toString(), 0L, true, new ArrayList<>());
                database.createUser(user);
            }
            userCache.put(player.getUniqueId(), user);
        });
    }

    public void saveUser(Player player) {
        User user = userCache.get(player.getUniqueId());
        if (user != null) {
            Bukkit.getScheduler().runTaskAsynchronously(Main.getInstance(), () -> {
                database.updateUser(user);
                userCache.remove(player.getUniqueId());
            });
        }
    }

    public User getUser(Player player) {
        return userCache.get(player.getUniqueId());
    }

    public void addUserToCache(UUID uuid, User user) {
        userCache.put(uuid, user);
    }

    public void removeUserFromCache(UUID uuid) {
        userCache.remove(uuid);
    }
}