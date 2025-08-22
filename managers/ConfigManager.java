package br.com.matrixdev.lionlobby.managers;

import br.com.matrixdev.lionlobby.LionLobby;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ConfigManager {

    private final LionLobby plugin;
    private final Map<String, FileConfiguration> configs = new HashMap<>();

    public ConfigManager(LionLobby plugin) {
        this.plugin = plugin;
        loadConfigs();
    }

    private void loadConfigs() {
        String[] configFiles = {
                "config.yml", "messages.yml", "menus.yml",
                "servers.yml", "battles.yml", "anuncios.yml", "database.yml"
        };

        for (String fileName : configFiles) {
            File file = new File(plugin.getDataFolder(), fileName);
            if (!file.exists()) {
                plugin.saveResource(fileName, false);
            }
            configs.put(fileName, YamlConfiguration.loadConfiguration(file));
        }
    }

    public FileConfiguration getConfig(String fileName) {
        return configs.get(fileName);
    }

    public void reloadConfigs() {
        configs.clear();
        loadConfigs();
    }

    public Location getSpawnLocation() {
        FileConfiguration config = getConfig("config.yml");
        String worldName = config.getString("spawn.world", "world");
        World world = plugin.getServer().getWorld(worldName);

        if (world == null) {
            world = plugin.getServer().getWorlds().get(0);
        }

        double x = config.getDouble("spawn.x", 0.5);
        double y = config.getDouble("spawn.y", 100.0);
        double z = config.getDouble("spawn.z", 0.5);
        float yaw = (float) config.getDouble("spawn.yaw", 0.0);
        float pitch = (float) config.getDouble("spawn.pitch", 0.0);

        return new Location(world, x, y, z, yaw, pitch);
    }

    public void saveConfig(String fileName) {
        try {
            File file = new File(plugin.getDataFolder(), fileName);
            configs.get(fileName).save(file);
        } catch (Exception e) {
            plugin.getLogger().severe("Erro ao salvar configuração " + fileName + ": " + e.getMessage());
        }
    }
}