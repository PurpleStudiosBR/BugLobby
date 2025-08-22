package br.com.matrixdev.lionlobby.managers;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.PlayerData;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.file.FileConfiguration;
import java.sql.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class DatabaseManager {

    private final LionLobby plugin;
    private HikariDataSource dataSource;

    public DatabaseManager(LionLobby plugin) {
        this.plugin = plugin;
        setupDatabase();
        createTables();
    }

    private void setupDatabase() {
        HikariConfig config = new HikariConfig();
        FileConfiguration dbConfig = plugin.getConfigManager().getConfig("database.yml");

        if (dbConfig.getBoolean("mysql.enabled")) {
            String host = dbConfig.getString("mysql.host");
            int port = dbConfig.getInt("mysql.port");
            String database = dbConfig.getString("mysql.database");
            String username = dbConfig.getString("mysql.username");
            String password = dbConfig.getString("mysql.password");

            config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database);
            config.setUsername(username);
            config.setPassword(password);
            config.addDataSourceProperty("useSSL", "false");
            config.addDataSourceProperty("autoReconnect", "true");
        } else {
            config.setJdbcUrl("jdbc:sqlite:" + plugin.getDataFolder() + "/database.db");
        }

        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);

        dataSource = new HikariDataSource(config);
    }

    private void createTables() {
        CompletableFuture.runAsync(() -> {
            try (Connection conn = dataSource.getConnection();
                 Statement stmt = conn.createStatement()) {

                stmt.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS player_data (" +
                                "uuid VARCHAR(36) PRIMARY KEY," +
                                "name VARCHAR(16) NOT NULL," +
                                "doubleJump BOOLEAN DEFAULT true," +
                                "chatEnabled BOOLEAN DEFAULT true," +
                                "flyEnabled BOOLEAN DEFAULT false," +
                                "joinFireworks BOOLEAN DEFAULT true," +
                                "lastLogin BIGINT DEFAULT 0," +
                                "totalLogins INT DEFAULT 0," +
                                "wins INT DEFAULT 0," +
                                "losses INT DEFAULT 0," +
                                "kills INT DEFAULT 0," +
                                "deaths INT DEFAULT 0," +
                                "rating INT DEFAULT 1000" +
                                ")"
                );

            } catch (SQLException e) {
                plugin.getLogger().severe("Erro ao criar tabelas: " + e.getMessage());
            }
        });
    }

    public CompletableFuture<PlayerData> getPlayerData(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(
                         "SELECT * FROM player_data WHERE uuid = ?")) {

                stmt.setString(1, uuid.toString());
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    PlayerData data = new PlayerData(
                            UUID.fromString(rs.getString("uuid")),
                            rs.getString("name")
                    );
                    data.setDoubleJump(rs.getBoolean("doubleJump"));
                    data.setChatEnabled(rs.getBoolean("chatEnabled"));
                    data.setFlyEnabled(rs.getBoolean("flyEnabled"));
                    data.setJoinFireworks(rs.getBoolean("joinFireworks"));
                    data.setLastLogin(rs.getLong("lastLogin"));
                    data.setTotalLogins(rs.getInt("totalLogins"));
                    data.setWins(rs.getInt("wins"));
                    data.setLosses(rs.getInt("losses"));
                    data.setKills(rs.getInt("kills"));
                    data.setDeaths(rs.getInt("deaths"));
                    data.setRating(rs.getInt("rating"));
                    return data;
                }

            } catch (SQLException e) {
                plugin.getLogger().severe("Erro ao buscar dados do jogador: " + e.getMessage());
            }
            return null;
        });
    }

    public CompletableFuture<Void> savePlayerData(PlayerData data) {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = dataSource.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(
                         "INSERT INTO player_data (uuid, name, doubleJump, chatEnabled, flyEnabled, joinFireworks, lastLogin, totalLogins, wins, losses, kills, deaths, rating) " +
                                 "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE " +
                                 "name = VALUES(name), doubleJump = VALUES(doubleJump), chatEnabled = VALUES(chatEnabled), " +
                                 "flyEnabled = VALUES(flyEnabled), joinFireworks = VALUES(joinFireworks), " +
                                 "lastLogin = VALUES(lastLogin), totalLogins = VALUES(totalLogins), " +
                                 "wins = VALUES(wins), losses = VALUES(losses), kills = VALUES(kills), " +
                                 "deaths = VALUES(deaths), rating = VALUES(rating)")) {

                stmt.setString(1, data.getUuid().toString());
                stmt.setString(2, data.getName());
                stmt.setBoolean(3, data.isDoubleJump());
                stmt.setBoolean(4, data.isChatEnabled());
                stmt.setBoolean(5, data.isFlyEnabled());
                stmt.setBoolean(6, data.isJoinFireworks());
                stmt.setLong(7, data.getLastLogin());
                stmt.setInt(8, data.getTotalLogins());
                stmt.setInt(9, data.getWins());
                stmt.setInt(10, data.getLosses());
                stmt.setInt(11, data.getKills());
                stmt.setInt(12, data.getDeaths());
                stmt.setInt(13, data.getRating());

                stmt.executeUpdate();

            } catch (SQLException e) {
                plugin.getLogger().severe("Erro ao salvar dados do jogador: " + e.getMessage());
            }
        });
    }

    public void closeConnection() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}