package br.com.matrixdev.lionlobby.managers;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.scheduler.BukkitRunnable;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class HologramManager {

    private final LionLobby plugin;
    private final Map<String, HologramData> holograms = new ConcurrentHashMap<>();
    private HologramProvider provider;
    private boolean isEnabled = false;

    public HologramManager(LionLobby plugin) {
        this.plugin = plugin;
        detectHologramProvider();
        loadHolograms();
        startUpdateTask();
    }

    private void detectHologramProvider() {
        if (plugin.getServer().getPluginManager().isPluginEnabled("DecentHolograms")) {
            provider = HologramProvider.DECENT_HOLOGRAMS;
            plugin.getLogger().info("Usando DecentHolograms para hologramas");
            isEnabled = true;
        } else if (plugin.getServer().getPluginManager().isPluginEnabled("HolographicDisplays")) {
            provider = HologramProvider.HOLOGRAPHIC_DISPLAYS;
            plugin.getLogger().info("Usando HolographicDisplays para hologramas");
            isEnabled = true;
        } else {
            provider = HologramProvider.CUSTOM;
            plugin.getLogger().info("Usando sistema customizado de hologramas (ArmorStands)");
            isEnabled = true;
        }
    }

    private void loadHolograms() {
        ConfigurationSection hologramsConfig = plugin.getConfigManager()
                .getConfig("config.yml").getConfigurationSection("holograms");

        if (hologramsConfig == null) {
            plugin.getLogger().info("Nenhuma configuração de holograma encontrada");
            return;
        }

        for (String hologramKey : hologramsConfig.getKeys(false)) {
            ConfigurationSection hologramSection = hologramsConfig.getConfigurationSection(hologramKey);
            createHologram(hologramKey, hologramSection);
        }

        plugin.getLogger().info("Carregados " + holograms.size() + " hologramas");
    }

    private void createHologram(String id, ConfigurationSection config) {
        try {
            Location location = getLocationFromConfig(config.getConfigurationSection("location"));
            if (location == null) {
                plugin.getLogger().warning("Localização inválida para holograma: " + id);
                return;
            }

            List<String> lines = config.getStringList("lines");
            if (lines.isEmpty()) {
                plugin.getLogger().warning("Nenhuma linha especificada para holograma: " + id);
                return;
            }

            // Processar placeholders nas linhas
            List<String> processedLines = new ArrayList<>();
            for (String line : lines) {
                processedLines.add(processPlaceholders(line));
            }

            switch (provider) {
                case DECENT_HOLOGRAMS:
                    createDecentHologram(id, location, processedLines);
                    break;

                case HOLOGRAPHIC_DISPLAYS:
                    createHolographicDisplaysHologram(id, location, processedLines);
                    break;

                case CUSTOM:
                    createCustomHologram(id, location, processedLines);
                    break;
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao criar holograma " + id + ": " + e.getMessage());
        }
    }

    private void createDecentHologram(String id, Location location, List<String> lines) {
        try {
            Class<?> dhapiClass = Class.forName("eu.decentsoftware.holograms.api.DHAPI");
            Method createMethod = dhapiClass.getMethod("createHologram", String.class, Location.class, List.class);

            List<String> translatedLines = new ArrayList<>();
            for (String line : lines) {
                translatedLines.add(ColorUtil.translate(line));
            }

            Object hologram = createMethod.invoke(null, id, location, translatedLines);

            HologramData data = new HologramData(id, location, lines, hologram, HologramProvider.DECENT_HOLOGRAMS);
            holograms.put(id, data);

            plugin.getLogger().info("DecentHolograms holograma criado: " + id);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao criar holograma DecentHolograms " + id + ": " + e.getMessage());
            // Fallback para sistema customizado
            createCustomHologram(id, location, lines);
        }
    }

    private void createHolographicDisplaysHologram(String id, Location location, List<String> lines) {
        try {
            Class<?> hologramsAPIClass = Class.forName("com.gmail.filoghost.holographicdisplays.api.HologramsAPI");
            Method createMethod = hologramsAPIClass.getMethod("createHologram",
                    Class.forName("org.bukkit.plugin.Plugin"), Location.class);

            Object hologram = createMethod.invoke(null, plugin, location);

            Class<?> hologramClass = hologram.getClass();
            Method appendTextLineMethod = hologramClass.getMethod("appendTextLine", String.class);

            for (String line : lines) {
                appendTextLineMethod.invoke(hologram, ColorUtil.translate(line));
            }

            HologramData data = new HologramData(id, location, lines, hologram, HologramProvider.HOLOGRAPHIC_DISPLAYS);
            holograms.put(id, data);

            plugin.getLogger().info("HolographicDisplays holograma criado: " + id);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao criar holograma HolographicDisplays " + id + ": " + e.getMessage());
            // Fallback para sistema customizado
            createCustomHologram(id, location, lines);
        }
    }

    private void createCustomHologram(String id, Location location, List<String> lines) {
        try {
            List<ArmorStand> armorStands = new ArrayList<>();

            double yOffset = 0.0;
            for (int i = lines.size() - 1; i >= 0; i--) {
                String line = lines.get(i);
                if (line.trim().isEmpty()) {
                    yOffset += 0.25; // Espaço vazio
                    continue;
                }

                Location lineLocation = location.clone().add(0, yOffset, 0);
                ArmorStand armorStand = (ArmorStand) location.getWorld().spawnEntity(lineLocation, EntityType.ARMOR_STAND);

                // Configurar ArmorStand
                armorStand.setCustomName(ColorUtil.translate(line));
                armorStand.setCustomNameVisible(true);
                armorStand.setVisible(false);
                armorStand.setGravity(false);
                armorStand.setCanPickupItems(false);
                armorStand.setRemoveWhenFarAway(false);
                armorStand.setBasePlate(false);
                armorStand.setArms(false);
                armorStand.setSmall(true);

                armorStands.add(armorStand);
                yOffset += 0.25; // Espaçamento entre linhas
            }

            HologramData data = new HologramData(id, location, lines, armorStands, HologramProvider.CUSTOM);
            holograms.put(id, data);

            plugin.getLogger().info("Holograma customizado criado: " + id + " (" + armorStands.size() + " linhas)");

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao criar holograma customizado " + id + ": " + e.getMessage());
        }
    }

    public void updateHologram(String id, List<String> newLines) {
        HologramData data = holograms.get(id);
        if (data == null) {
            plugin.getLogger().warning("Holograma não encontrado para atualização: " + id);
            return;
        }

        try {
            // Processar placeholders
            List<String> processedLines = new ArrayList<>();
            for (String line : newLines) {
                processedLines.add(processPlaceholders(line));
            }

            switch (data.getProvider()) {
                case DECENT_HOLOGRAMS:
                    updateDecentHologram(id, processedLines);
                    break;

                case HOLOGRAPHIC_DISPLAYS:
                    updateHolographicDisplaysHologram(data, processedLines);
                    break;

                case CUSTOM:
                    updateCustomHologram(data, processedLines);
                    break;
            }

            data.setLines(processedLines);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao atualizar holograma " + id + ": " + e.getMessage());
        }
    }

    private void updateDecentHologram(String id, List<String> newLines) {
        try {
            Class<?> dhapiClass = Class.forName("eu.decentsoftware.holograms.api.DHAPI");
            Method updateMethod = dhapiClass.getMethod("updateHologram", String.class, List.class);

            List<String> translatedLines = new ArrayList<>();
            for (String line : newLines) {
                translatedLines.add(ColorUtil.translate(line));
            }

            updateMethod.invoke(null, id, translatedLines);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao atualizar DecentHolograms: " + e.getMessage());
        }
    }

    private void updateHolographicDisplaysHologram(HologramData data, List<String> newLines) {
        try {
            Object hologram = data.getHologramObject();
            Class<?> hologramClass = hologram.getClass();

            // Limpar linhas existentes
            Method clearMethod = hologramClass.getMethod("clearLines");
            clearMethod.invoke(hologram);

            // Adicionar novas linhas
            Method appendTextLineMethod = hologramClass.getMethod("appendTextLine", String.class);
            for (String line : newLines) {
                appendTextLineMethod.invoke(hologram, ColorUtil.translate(line));
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao atualizar HolographicDisplays: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void updateCustomHologram(HologramData data, List<String> newLines) {
        try {
            List<ArmorStand> armorStands = (List<ArmorStand>) data.getHologramObject();

            // Remover ArmorStands existentes
            for (ArmorStand armorStand : armorStands) {
                armorStand.remove();
            }

            // Recriar holograma
            createCustomHologram(data.getId(), data.getLocation(), newLines);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao atualizar holograma customizado: " + e.getMessage());
        }
    }

    public void removeHologram(String id) {
        HologramData data = holograms.remove(id);
        if (data == null) return;

        try {
            switch (data.getProvider()) {
                case DECENT_HOLOGRAMS:
                    removeDecentHologram(id);
                    break;

                case HOLOGRAPHIC_DISPLAYS:
                    removeHolographicDisplaysHologram(data);
                    break;

                case CUSTOM:
                    removeCustomHologram(data);
                    break;
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao remover holograma " + id + ": " + e.getMessage());
        }
    }

    private void removeDecentHologram(String id) {
        try {
            Class<?> dhapiClass = Class.forName("eu.decentsoftware.holograms.api.DHAPI");
            Method removeMethod = dhapiClass.getMethod("removeHologram", String.class);
            removeMethod.invoke(null, id);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao remover DecentHolograms: " + e.getMessage());
        }
    }

    private void removeHolographicDisplaysHologram(HologramData data) {
        try {
            Object hologram = data.getHologramObject();
            Class<?> hologramClass = hologram.getClass();
            Method deleteMethod = hologramClass.getMethod("delete");
            deleteMethod.invoke(hologram);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao remover HolographicDisplays: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void removeCustomHologram(HologramData data) {
        try {
            List<ArmorStand> armorStands = (List<ArmorStand>) data.getHologramObject();
            for (ArmorStand armorStand : armorStands) {
                armorStand.remove();
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao remover holograma customizado: " + e.getMessage());
        }
    }

    private void startUpdateTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                updateAllHolograms();
            }
        }.runTaskTimer(plugin, 0L, 200L); // A cada 10 segundos
    }

    private void updateAllHolograms() {
        for (HologramData data : holograms.values()) {
            List<String> originalLines = data.getOriginalLines();
            List<String> updatedLines = new ArrayList<>();

            boolean needsUpdate = false;
            for (String line : originalLines) {
                String processedLine = processPlaceholders(line);
                updatedLines.add(processedLine);

                // Verificar se houve mudança
                if (!processedLine.equals(line)) {
                    needsUpdate = true;
                }
            }

            if (needsUpdate) {
                updateHologram(data.getId(), updatedLines);
            }
        }
    }

    private String processPlaceholders(String text) {
        if (text == null) return "";

        // Placeholders básicos
        text = text.replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()));
        text = text.replace("{max_players}", String.valueOf(Bukkit.getMaxPlayers()));
        text = text.replace("{server_name}", Bukkit.getServerName());

        // Placeholders do plugin
        text = text.replace("{queue_size}", String.valueOf(plugin.getQueueManager().getTotalQueueSize()));
        text = text.replace("{battles_active}", String.valueOf(plugin.getBattleManager().getActiveBattlesCount()));

        // Data e hora
        if (text.contains("{time}")) {
            String time = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
            text = text.replace("{time}", time);
        }

        if (text.contains("{date}")) {
            String date = new java.text.SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());
            text = text.replace("{date}", date);
        }

        // PlaceholderAPI se disponível
        if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            try {
                Class<?> placeholderAPIClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
                Method setPlaceholdersMethod = placeholderAPIClass.getMethod("setPlaceholders",
                        org.bukkit.OfflinePlayer.class, String.class);

                // Usar null como player para placeholders globais
                text = (String) setPlaceholdersMethod.invoke(null, null, text);

            } catch (Exception e) {
                // Ignorar erro se PlaceholderAPI não estiver disponível
            }
        }

        return text;
    }

    private Location getLocationFromConfig(ConfigurationSection config) {
        if (config == null) return null;

        try {
            String worldName = config.getString("world");
            if (worldName == null) return null;

            org.bukkit.World world = plugin.getServer().getWorld(worldName);
            if (world == null) return null;

            double x = config.getDouble("x");
            double y = config.getDouble("y");
            double z = config.getDouble("z");

            return new Location(world, x, y, z);

        } catch (Exception e) {
            return null;
        }
    }

    public void removeAllHolograms() {
        for (String id : new ArrayList<>(holograms.keySet())) {
            removeHologram(id);
        }
        holograms.clear();
    }

    public void reloadHolograms() {
        removeAllHolograms();
        loadHolograms();
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public HologramProvider getProvider() {
        return provider;
    }

    public int getHologramCount() {
        return holograms.size();
    }

    public Set<String> getHologramIds() {
        return new HashSet<>(holograms.keySet());
    }

    // Enums e classes auxiliares
    public enum HologramProvider {
        DECENT_HOLOGRAMS,
        HOLOGRAPHIC_DISPLAYS,
        CUSTOM
    }

    private static class HologramData {
        private final String id;
        private final Location location;
        private final List<String> originalLines;
        private List<String> lines;
        private final Object hologramObject;
        private final HologramProvider provider;

        public HologramData(String id, Location location, List<String> lines,
                            Object hologramObject, HologramProvider provider) {
            this.id = id;
            this.location = location;
            this.originalLines = new ArrayList<>(lines);
            this.lines = new ArrayList<>(lines);
            this.hologramObject = hologramObject;
            this.provider = provider;
        }

        // Getters and setters
        public String getId() { return id; }
        public Location getLocation() { return location; }
        public List<String> getOriginalLines() { return originalLines; }
        public List<String> getLines() { return lines; }
        public void setLines(List<String> lines) { this.lines = new ArrayList<>(lines); }
        public Object getHologramObject() { return hologramObject; }
        public HologramProvider getProvider() { return provider; }
    }
}