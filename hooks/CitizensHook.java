package br.com.matrixdev.lionlobby.hooks;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.menus.BattleMenu;
import br.com.matrixdev.lionlobby.menus.PreferencesMenu;
import br.com.matrixdev.lionlobby.menus.ServerSelectorMenu;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.Inventory;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CitizensHook implements Listener {

    private final LionLobby plugin;
    private NPCRegistry registry;
    private final Map<Integer, NPCData> npcData = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastInteraction = new HashMap<>();
    private boolean isHooked = false;

    public CitizensHook(LionLobby plugin) {
        this.plugin = plugin;
    }

    public void setup() {
        try {
            if (!plugin.getServer().getPluginManager().isPluginEnabled("Citizens")) {
                plugin.getLogger().info("Citizens não encontrado - NPCs desabilitados");
                return;
            }

            this.registry = CitizensAPI.getNPCRegistry();
            plugin.getServer().getPluginManager().registerEvents(this, plugin);

            loadNPCs();
            startNPCUpdateTask();

            this.isHooked = true;
            plugin.getLogger().info("Citizens hook configurado com sucesso!");

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao configurar Citizens hook: " + e.getMessage());
            this.isHooked = false;
        }
    }

    private void loadNPCs() {
        ConfigurationSection npcsConfig = plugin.getConfigManager()
                .getConfig("config.yml").getConfigurationSection("npcs");

        if (npcsConfig == null) {
            plugin.getLogger().info("Nenhuma configuração de NPC encontrada");
            return;
        }

        for (String npcKey : npcsConfig.getKeys(false)) {
            ConfigurationSection npcSection = npcsConfig.getConfigurationSection(npcKey);
            createNPC(npcKey, npcSection);
        }

        plugin.getLogger().info("Carregados " + npcData.size() + " NPCs");
    }

    private void createNPC(String key, ConfigurationSection config) {
        try {
            String name = config.getString("name", "NPC");
            String skin = config.getString("skin");
            String command = config.getString("command");
            String permission = config.getString("permission");

            Location location = getLocationFromConfig(config.getConfigurationSection("location"));
            if (location == null) {
                plugin.getLogger().warning("Localização inválida para NPC: " + key);
                return;
            }

            // Criar NPC
            NPC npc = registry.createNPC(EntityType.PLAYER, ColorUtil.translate(name));

            // Configurar localização
            if (!npc.spawn(location)) {
                plugin.getLogger().warning("Falha ao spawnar NPC: " + key);
                registry.deregister(npc);
                return;
            }

            // Configurar skin usando reflection para compatibilidade
            if (skin != null && !skin.isEmpty()) {
                setSkinWithReflection(npc, skin);
            }

            // Configurar look close usando reflection
            setLookCloseWithReflection(npc);

            // Configurar equipamentos se especificado
            setupNPCEquipment(npc, config.getConfigurationSection("equipment"));

            // Configurar proteção
            npc.setProtected(true);
            npc.data().set("protected", true);

            // Armazenar dados do NPC
            NPCData data = new NPCData(key, command, permission, location);
            npcData.put(npc.getId(), data);

            plugin.getLogger().info("NPC criado: " + key + " (ID: " + npc.getId() + ")");

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao criar NPC " + key + ": " + e.getMessage());
        }
    }

    private void setSkinWithReflection(NPC npc, String skinName) {
        try {
            // Tentar usar Skin trait com reflection
            Class<?> skinClass = Class.forName("net.citizensnpcs.api.trait.trait.Skin");
            Object skinTrait = npc.getOrAddTrait(skinClass);

            // Método setSkinName
            java.lang.reflect.Method setSkinNameMethod = skinClass.getMethod("setSkinName", String.class);
            setSkinNameMethod.invoke(skinTrait, skinName);

        } catch (Exception e) {
            plugin.getLogger().warning("Não foi possível definir skin para NPC (Citizens versão incompatível): " + e.getMessage());
        }
    }

    private void setLookCloseWithReflection(NPC npc) {
        try {
            // Tentar usar LookClose trait com reflection
            Class<?> lookCloseClass = Class.forName("net.citizensnpcs.api.trait.trait.LookClose");
            Object lookCloseTrait = npc.getOrAddTrait(lookCloseClass);

            // Método setEnabled
            java.lang.reflect.Method setEnabledMethod = lookCloseClass.getMethod("setEnabled", boolean.class);
            setEnabledMethod.invoke(lookCloseTrait, true);

            // Método setRange
            java.lang.reflect.Method setRangeMethod = lookCloseClass.getMethod("setRange", double.class);
            setRangeMethod.invoke(lookCloseTrait, 10.0);

        } catch (Exception e) {
            plugin.getLogger().warning("Não foi possível configurar LookClose para NPC (Citizens versão incompatível): " + e.getMessage());
        }
    }

    private void setupNPCEquipment(NPC npc, ConfigurationSection equipmentConfig) {
        if (equipmentConfig == null) return;

        try {
            if (npc.hasTrait(Equipment.class)) {
                Equipment equipment = npc.getOrAddTrait(Equipment.class);

                String helmet = equipmentConfig.getString("helmet");
                if (helmet != null) {
                    equipment.set(Equipment.EquipmentSlot.HELMET, new ItemStack(Material.valueOf(helmet)));
                }

                String chestplate = equipmentConfig.getString("chestplate");
                if (chestplate != null) {
                    equipment.set(Equipment.EquipmentSlot.CHESTPLATE, new ItemStack(Material.valueOf(chestplate)));
                }

                String leggings = equipmentConfig.getString("leggings");
                if (leggings != null) {
                    equipment.set(Equipment.EquipmentSlot.LEGGINGS, new ItemStack(Material.valueOf(leggings)));
                }

                String boots = equipmentConfig.getString("boots");
                if (boots != null) {
                    equipment.set(Equipment.EquipmentSlot.BOOTS, new ItemStack(Material.valueOf(boots)));
                }

                String hand = equipmentConfig.getString("hand");
                if (hand != null) {
                    equipment.set(Equipment.EquipmentSlot.HAND, new ItemStack(Material.valueOf(hand)));
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao configurar equipamentos do NPC: " + e.getMessage());
        }
    }

    @EventHandler
    public void onNPCClick(PlayerInteractEntityEvent event) {
        if (!isHooked || !CitizensAPI.getNPCRegistry().isNPC(event.getRightClicked())) {
            return;
        }

        NPC npc = CitizensAPI.getNPCRegistry().getNPC(event.getRightClicked());
        Player player = event.getPlayer();

        // Verificar cooldown
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();

        if (lastInteraction.containsKey(playerId)) {
            long timeDiff = currentTime - lastInteraction.get(playerId);
            if (timeDiff < 1000) { // 1 segundo de cooldown
                event.setCancelled(true);
                return;
            }
        }

        lastInteraction.put(playerId, currentTime);

        NPCData data = npcData.get(npc.getId());
        if (data == null) {
            event.setCancelled(true);
            return;
        }

        // Verificar permissão
        if (data.getPermission() != null && !player.hasPermission(data.getPermission())) {
            player.sendMessage(ColorUtil.translate("&cVocê não tem permissão para usar este NPC!"));
            SoundUtil.playErrorSound(player);
            event.setCancelled(true);
            return;
        }

        // Executar comando/ação
        executeNPCAction(player, data);
        event.setCancelled(true);
    }

    private void executeNPCAction(Player player, NPCData data) {
        String command = data.getCommand();
        if (command == null || command.isEmpty()) return;

        try {
            // Ações pré-definidas
            switch (command.toLowerCase()) {
                case "server-selector":
                case "serverselector":
                    new ServerSelectorMenu(plugin).openMenu(player);
                    break;

                case "preferences":
                case "pref":
                    new PreferencesMenu(plugin).openMenu(player);
                    break;

                case "battles":
                case "battle":
                    new BattleMenu(plugin).openMenu(player);
                    break;

                case "spawn":
                case "lobby":
                    player.teleport(plugin.getConfigManager().getSpawnLocation());
                    player.sendMessage(ColorUtil.translate("&aVocê foi teleportado para o spawn!"));
                    break;

                default:
                    // Comandos customizados
                    if (command.startsWith("console:")) {
                        String consoleCommand = command.substring(8).replace("{player}", player.getName());
                        plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), consoleCommand);

                    } else if (command.startsWith("player:")) {
                        String playerCommand = command.substring(7).replace("{player}", player.getName());
                        player.performCommand(playerCommand);

                    } else if (command.startsWith("message:")) {
                        String message = command.substring(8).replace("{player}", player.getName());
                        player.sendMessage(ColorUtil.translate(message));

                    } else if (command.startsWith("server:")) {
                        String serverName = command.substring(7);
                        connectToServer(player, serverName);

                    } else {
                        // Comando normal
                        player.performCommand(command.replace("{player}", player.getName()));
                    }
                    break;
            }

            SoundUtil.playSuccessSound(player);

        } catch (Exception e) {
            player.sendMessage(ColorUtil.translate("&cErro ao executar ação do NPC!"));
            plugin.getLogger().warning("Erro ao executar ação do NPC: " + e.getMessage());
        }
    }

    private void connectToServer(Player player, String serverName) {
        // Implementar conexão via BungeeCord
        try {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(b);
            out.writeUTF("Connect");
            out.writeUTF(serverName);

            player.sendPluginMessage(plugin, "BungeeCord", b.toByteArray());
            player.sendMessage(ColorUtil.translate("&aConectando ao servidor &f" + serverName + "&a..."));

        } catch (Exception e) {
            player.sendMessage(ColorUtil.translate("&cErro ao conectar ao servidor!"));
        }
    }

    private void startNPCUpdateTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!isHooked) {
                    cancel();
                    return;
                }

                updateNPCs();
            }
        }.runTaskTimer(plugin, 0L, 1200L); // A cada minuto
    }

    private void updateNPCs() {
        try {
            for (NPC npc : registry) {
                if (npc.isSpawned()) {
                    // Atualizar hologramas/nametags se necessário
                    updateNPCDisplay(npc);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao atualizar NPCs: " + e.getMessage());
        }
    }

    private void updateNPCDisplay(NPC npc) {
        NPCData data = npcData.get(npc.getId());
        if (data == null) return;

        // Atualizar nome com placeholders se necessário
        String name = npc.getName();
        if (name.contains("{online}")) {
            int online = plugin.getServer().getOnlinePlayers().size();
            String newName = name.replace("{online}", String.valueOf(online));
            npc.setName(ColorUtil.translate(newName));
        }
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
            float yaw = (float) config.getDouble("yaw", 0);
            float pitch = (float) config.getDouble("pitch", 0);

            return new Location(world, x, y, z, yaw, pitch);

        } catch (Exception e) {
            return null;
        }
    }

    public void removeAllNPCs() {
        if (!isHooked) return;

        try {
            for (NPC npc : registry) {
                if (npcData.containsKey(npc.getId())) {
                    npc.destroy();
                }
            }
            npcData.clear();

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao remover NPCs: " + e.getMessage());
        }
    }

    public void reloadNPCs() {
        if (!isHooked) return;

        removeAllNPCs();
        loadNPCs();
    }

    public boolean isHooked() {
        return isHooked;
    }

    public int getNPCCount() {
        return npcData.size();
    }

    // Classe para armazenar dados dos NPCs
    private static class NPCData {
        private final String key;
        private final String command;
        private final String permission;
        private final Location location;

        public NPCData(String key, String command, String permission, Location location) {
            this.key = key;
            this.command = command;
            this.permission = permission;
            this.location = location;
        }

        public String getKey() { return key; }
        public String getCommand() { return command; }
        public String getPermission() { return permission; }
        public Location getLocation() { return location; }
    }
}