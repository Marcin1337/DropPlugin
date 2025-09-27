package com.kisieldrop.mysql;

import com.google.gson.Gson;
import com.kisieldrop.Main;
import com.kisieldrop.objects.User;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.*;
import java.util.List;

public class Database {

    private HikariDataSource dataSource;
    private final String tableName;

    public Database() {
        this.tableName = Main.getInstance().getConfig().getString("mysql.table", "kisiel_drop");
    }

    public void initializeDatabase() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:mysql://" +
                Main.getInstance().getConfig().getString("mysql.host") + ":" +
                Main.getInstance().getConfig().getInt("mysql.port") + "/" +
                Main.getInstance().getConfig().getString("mysql.database"));
        config.setUsername(Main.getInstance().getConfig().getString("mysql.username"));
        config.setPassword(Main.getInstance().getConfig().getString("mysql.password"));
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.setMaximumPoolSize(10);
        config.setConnectionTimeout(30000);

        this.dataSource = new HikariDataSource(config);

        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            String sql = "CREATE TABLE IF NOT EXISTS " + this.tableName + " (playerName varchar(16), uuid varchar(36) PRIMARY KEY, turboDrop bigint, isCancelled boolean, disableDrops text)";
            statement.execute(sql);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    public User getUserByUUID(String uuid) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM " + this.tableName + " WHERE uuid = ?")) {
            statement.setString(1, uuid);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Gson gson = new Gson();
                    List<String> disableDrops = gson.fromJson(resultSet.getString("disableDrops"), List.class);
                    return new User(resultSet.getString("playerName"), resultSet.getString("uuid"), resultSet.getLong("turboDrop"), resultSet.getBoolean("isCancelled"), disableDrops);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void createUser(User user) {
        Gson gson = new Gson();
        String disableDropsJson = gson.toJson(user.getDisableDrops());

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("INSERT INTO " + this.tableName + " (playerName, uuid, turboDrop, isCancelled, disableDrops) VALUES (?, ?, ?, ?, ?)")) {
            statement.setString(1, user.getPlayerName());
            statement.setString(2, user.getUuid());
            statement.setLong(3, user.getTurboDrop());
            statement.setBoolean(4, user.isCancelled());
            statement.setString(5, disableDropsJson);
            statement.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void updateUser(User user) {
        Gson gson = new Gson();
        String disableDropsJson = gson.toJson(user.getDisableDrops());

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("UPDATE " + this.tableName + " SET turboDrop = ?, isCancelled = ?, disableDrops = ? WHERE uuid = ?")) {
            statement.setLong(1, user.getTurboDrop());
            statement.setBoolean(2, user.isCancelled());
            statement.setString(3, disableDropsJson);
            statement.setString(4, user.getUuid());
            statement.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}