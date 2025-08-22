package br.com.matrixdev.lionlobby.managers;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.hooks.CitizensHook;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.ItemBuilder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.EulerAngle;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class NPCManager implements Listener {

    private final LionLobby plugin;
    private final CitizensHook citizensHook;
    private final Map<UUID, CustomNPC> customNPCs = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastInteraction = new HashMap<>();
    private boolean citizensEnabled = false;

    public NPCManager(LionLobby plugin) {
        this.plugin = plugin;
        this.citizensHook = new CitizensHook(plugin);

        // Verificar se Citizens está disponível
        if (plugin.getServer().getPluginManager().isPluginEnabled("Citizens")) {
            citizensHook.setup();
            citizensEnabled = citizensHook.isHooked();
        }

        // Registrar listeners para NPCs customizados
        plugin.getServer().getPluginManager().registerEvents(this, plugin);

        // Carregar NPCs
        loadNPCs();

        // Iniciar task de atualização
        startUpdateTask();
    }

    private void loadNPCs() {
        ConfigurationSection npcsConfig = plugin.getConfigManager()
                .getConfig("config.yml").getConfigurationSection("custom-npcs");

        if (npcsConfig == null) return;

        for (String npcKey : npcsConfig.getKeys(false)) {
            ConfigurationSection npcSection = npcsConfig.getConfigurationSection(npcKey);
            createCustomNPC(npcKey, npcSection);
        }

        plugin.getLogger().info("Carregados " + customNPCs.size() + " NPCs customizados");
    }

    private void createCustomNPC(String key, ConfigurationSection config) {
        try {
            String type = config.getString("type", "armorstand");
            String name = config.getString("name", "NPC");
            String command = config.getString("command");
            String permission = config.getString("permission");

            Location location = getLocationFromConfig(config.getConfigurationSection("location"));
            if (location == null) {
                plugin.getLogger().warning("Localização inválida para NPC customizado: " + key);
                return;
            }

            switch (type.toLowerCase()) {
                case "armorstand":
                    createArmorStandNPC(key, name, command, permission, location, config);
                    break;

                case "rotating_head":
                    createRotatingHeadNPC(key, name, command, permission, location, config);
                    break;

                case "huge_item":
                    createHugeItemNPC(key, name, command, permission, location, config);
                    break;

                default:
                    plugin.getLogger().warning("Tipo de NPC desconhecido: " + type);
                    break;
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao criar NPC customizado " + key + ": " + e.getMessage());
        }
    }

    private void createArmorStandNPC(String key, String name, String command, String permission,
                                     Location location, ConfigurationSection config) {

        ArmorStand armorStand = (ArmorStand) location.getWorld().spawnEntity(location, EntityType.ARMOR_STAND);

        // Configurações básicas
        armorStand.setCustomName(ColorUtil.translate(name));
        armorStand.setCustomNameVisible(true);
        armorStand.setGravity(false);
        armorStand.setCanPickupItems(false);
        armorStand.setRemoveWhenFarAway(false);
        armorStand.setBasePlate(false);
        armorStand.setArms(true);

        // Configurar equipamentos
        setupArmorStandEquipment(armorStand, config.getConfigurationSection("equipment"));

        // Configurar poses
        setupArmorStandPoses(armorStand, config.getConfigurationSection("poses"));

        // Configurar invisibilidade se especificado
        if (config.getBoolean("invisible", false)) {
            armorStand.setVisible(false);
        }

        // Criar dados do NPC
        CustomNPC npc = new CustomNPC(key, CustomNPCType.ARMOR_STAND, armorStand.getUniqueId(),
                command, permission, location);
        customNPCs.put(armorStand.getUniqueId(), npc);

        plugin.getLogger().info("ArmorStand NPC criado: " + key);
    }

    private void createRotatingHeadNPC(String key, String name, String command, String permission,
                                       Location location, ConfigurationSection config) {

        ArmorStand armorStand = (ArmorStand) location.getWorld().spawnEntity(location, EntityType.ARMOR_STAND);

        // Configurações para cabeça rotativa
        armorStand.setCustomName(ColorUtil.translate(name));
        armorStand.setCustomNameVisible(true);
        armorStand.setGravity(false);
        armorStand.setVisible(false);
        armorStand.setBasePlate(false);
        armorStand.setArms(false);

        // Configurar cabeça
        String headTexture = config.getString("head_texture");
        String headPlayer = config.getString("head_player");

        ItemStack head;
        if (headTexture != null) {
            head = new ItemBuilder(Material.PLAYER_HEAD)
                    .setSkullTexture(headTexture)
                    .build();
        } else if (headPlayer != null) {
            head = new ItemBuilder(Material.PLAYER_HEAD)
                    .setSkullOwner(headPlayer)
                    .build();
        } else {
            head = new ItemStack(Material.PLAYER_HEAD);
        }

        armorStand.setHelmet(head);

        // Criar dados do NPC
        CustomNPC npc = new CustomNPC(key, CustomNPCType.ROTATING_HEAD, armorStand.getUniqueId(),
                command, permission, location);
        npc.setRotationSpeed(config.getDouble("rotation_speed", 2.0));
        customNPCs.put(armorStand.getUniqueId(), npc);

        plugin.getLogger().info("Rotating Head NPC criado: " + key);
    }

    private void createHugeItemNPC(String key, String name, String command, String permission,
                                   Location location, ConfigurationSection config) {

        ArmorStand armorStand = (ArmorStand) location.getWorld().spawnEntity(location, EntityType.ARMOR_STAND);

        // Configurações para item gigante
        armorStand.setCustomName(ColorUtil.translate(name));
        armorStand.setCustomNameVisible(true);
        armorStand.setGravity(false);
        armorStand.setVisible(false);
        armorStand.setBasePlate(false);
        armorStand.setArms(true);

        // Configurar item
        String itemMaterial = config.getString("item", "DIAMOND");
        ItemStack item = new ItemStack(Material.valueOf(itemMaterial));
        armorStand.setItemInMainHand(item);

        // Pose para mostrar o item
        armorStand.setRightArmPose(new EulerAngle(Math.toRadians(-10), Math.toRadians(0), Math.toRadians(10)));

        // Criar dados do NPC
        CustomNPC npc = new CustomNPC(key, CustomNPCType.HUGE_ITEM, armorStand.getUniqueId(),
                command, permission, location);
        npc.setFloatHeight(config.getDouble("float_height", 0.1));
        customNPCs.put(armorStand.getUniqueId(), npc);

        plugin.getLogger().info("Huge Item NPC criado: " + key);
    }

    private void setupArmorStandEquipment(ArmorStand armorStand, ConfigurationSection equipmentConfig) {
        if (equipmentConfig == null) return;

        try {
            String helmet = equipmentConfig.getString("helmet");
            if (helmet != null) {
                armorStand.setHelmet(new ItemStack(Material.valueOf(helmet)));
            }

            String chestplate = equipmentConfig.getString("chestplate");
            if (chestplate != null) {
                armorStand.setChestplate(new ItemStack(Material.valueOf(chestplate)));
            }

            String leggings = equipmentConfig.getString("leggings");
            if (leggings != null) {
                armorStand.setLeggings(new ItemStack(Material.valueOf(leggings)));
            }

            String boots = equipmentConfig.getString("boots");
            if (boots != null) {
                armorStand.setBoots(new ItemStack(Material.valueOf(boots)));
            }

            String mainHand = equipmentConfig.getString("main_hand");
            if (mainHand != null) {
                armorStand.setItemInMainHand(new ItemStack(Material.valueOf(mainHand)));
            }

            String offHand = equipmentConfig.getString("off_hand");
            if (offHand != null) {
                armorStand.setItemInOffHand(new ItemStack(Material.valueOf(offHand)));
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao configurar equipamentos do ArmorStand: " + e.getMessage());
        }
    }

    private void setupArmorStandPoses(ArmorStand armorStand, ConfigurationSection posesConfig) {
        if (posesConfig == null) return;

        try {
            // Configurar poses dos membros
            if (posesConfig.contains("head")) {
                List<Double> headPose = posesConfig.getDoubleList("head");
                if (headPose.size() >= 3) {
                    armorStand.setHeadPose(new EulerAngle(
                            Math.toRadians(headPose.get(0)),
                            Math.toRadians(headPose.get(1)),
                            Math.toRadians(headPose.get(2))
                    ));
                }
            }

            if (posesConfig.contains("body")) {
                List<Double> bodyPose = posesConfig.getDoubleList("body");
                if (bodyPose.size() >= 3) {
                    armorStand.setBodyPose(new EulerAngle(
                            Math.toRadians(bodyPose.get(0)),
                            Math.toRadians(bodyPose.get(1)),
                            Math.toRadians(bodyPose.get(2))
                    ));
                }
            }

            if (posesConfig.contains("left_arm")) {
                List<Double> leftArmPose = posesConfig.getDoubleList("left_arm");
                if (leftArmPose.size() >= 3) {
                    armorStand.setLeftArmPose(new EulerAngle(
                            Math.toRadians(leftArmPose.get(0)),
                            Math.toRadians(leftArmPose.get(1)),
                            Math.toRadians(leftArmPose.get(2))
                    ));
                }
            }

            if (posesConfig.contains("right_arm")) {
                List<Double> rightArmPose = posesConfig.getDoubleList("right_arm");
                if (rightArmPose.size() >= 3) {
                    armorStand.setRightArmPose(new EulerAngle(
                            Math.toRadians(rightArmPose.get(0)),
                            Math.toRadians(rightArmPose.get(1)),
                            Math.toRadians(rightArmPose.get(2))
                    ));
                }
            }

            if (posesConfig.contains("left_leg")) {
                List<Double> leftLegPose = posesConfig.getDoubleList("left_leg");
                if (leftLegPose.size() >= 3) {
                    armorStand.setLeftLegPose(new EulerAngle(
                            Math.toRadians(leftLegPose.get(0)),
                            Math.toRadians(leftLegPose.get(1)),
                            Math.toRadians(leftLegPose.get(2))
                    ));
                }
            }

            if (posesConfig.contains("right_leg")) {
                List<Double> rightLegPose = posesConfig.getDoubleList("right_leg");
                if (rightLegPose.size() >= 3) {
                    armorStand.setRightLegPose(new EulerAngle(
                            Math.toRadians(rightLegPose.get(0)),
                            Math.toRadians(rightLegPose.get(1)),
                            Math.toRadians(rightLegPose.get(2))
                    ));
                }
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao configurar poses do ArmorStand: " + e.getMessage());
        }
    }

    @EventHandler
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        ArmorStand armorStand = event.getRightClicked();

        if (customNPCs.containsKey(armorStand.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityInteract(PlayerInteractAtEntityEvent event) {
        Entity entity = event.getRightClicked();
        Player player = event.getPlayer();

        if (!(entity instanceof ArmorStand)) return;

        CustomNPC npc = customNPCs.get(entity.getUniqueId());
        if (npc == null) return;

        // Verificar cooldown
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();

        if (lastInteraction.containsKey(playerId)) {
            long timeDiff = currentTime - lastInteraction.get(playerId);
            if (timeDiff < 1000) {
                event.setCancelled(true);
                return;
            }
        }

        lastInteraction.put(playerId, currentTime);

        // Verificar permissão
        if (npc.getPermission() != null && !player.hasPermission(npc.getPermission())) {
            player.sendMessage(ColorUtil.translate("&cVocê não tem permissão para usar este NPC!"));
            event.setCancelled(true);
            return;
        }

        // Executar comando
        executeNPCCommand(player, npc.getCommand());
        event.setCancelled(true);
    }

    private void executeNPCCommand(Player player, String command) {
        if (command == null || command.isEmpty()) return;

        // Usar a mesma lógica do CitizensHook
        if (citizensHook.isHooked()) {
            // Delegar para CitizensHook se disponível
            // citizensHook.executeCommand(player, command);
        } else {
            // Executar comando básico
            if (command.startsWith("console:")) {
                String consoleCommand = command.substring(8).replace("{player}", player.getName());
                plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), consoleCommand);
            } else if (command.startsWith("player:")) {
                String playerCommand = command.substring(7).replace("{player}", player.getName());
                player.performCommand(playerCommand);
            } else {
                player.performCommand(command.replace("{player}", player.getName()));
            }
        }
    }

    private void startUpdateTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                updateCustomNPCs();
            }
        }.runTaskTimer(plugin, 0L, 5L); // A cada 0.25 segundos para animações suaves
    }

    private void updateCustomNPCs() {
        for (CustomNPC npc : customNPCs.values()) {
            Entity entity = plugin.getServer().getEntity(npc.getEntityId());
            if (entity == null || !(entity instanceof ArmorStand)) continue;

            ArmorStand armorStand = (ArmorStand) entity;

            switch (npc.getType()) {
                case ROTATING_HEAD:
                    updateRotatingHead(armorStand, npc);
                    break;

                case HUGE_ITEM:
                    updateHugeItem(armorStand, npc);
                    break;

                default:
                    break;
            }
        }
    }

    private void updateRotatingHead(ArmorStand armorStand, CustomNPC npc) {
        float currentYaw = armorStand.getLocation().getYaw();
        float newYaw = (float) (currentYaw + npc.getRotationSpeed());

        Location newLocation = armorStand.getLocation();
        newLocation.setYaw(newYaw);
        armorStand.teleport(newLocation);
    }

    private void updateHugeItem(ArmorStand armorStand, CustomNPC npc) {
        Location baseLocation = npc.getLocation();
        double floatOffset = Math.sin(System.currentTimeMillis() / 1000.0) * npc.getFloatHeight();

        Location newLocation = baseLocation.clone();
        newLocation.setY(baseLocation.getY() + floatOffset);

        armorStand.teleport(newLocation);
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
        for (CustomNPC npc : customNPCs.values()) {
            Entity entity = plugin.getServer().getEntity(npc.getEntityId());
            if (entity != null) {
                entity.remove();
            }
        }
        customNPCs.clear();

        if (citizensEnabled) {
            citizensHook.removeAllNPCs();
        }
    }

    public void reloadNPCs() {
        removeAllNPCs();
        loadNPCs();

        if (citizensEnabled) {
            citizensHook.reloadNPCs();
        }
    }

    public int getTotalNPCCount() {
        int total = customNPCs.size();
        if (citizensEnabled) {
            total += citizensHook.getNPCCount();
        }
        return total;
    }

    // Enums e classes auxiliares
    public enum CustomNPCType {
        ARMOR_STAND,
        ROTATING_HEAD,
        HUGE_ITEM
    }

    private static class CustomNPC {
        private final String key;
        private final CustomNPCType type;
        private final UUID entityId;
        private final String command;
        private final String permission;
        private final Location location;
        private double rotationSpeed = 2.0;
        private double floatHeight = 0.1;

        public CustomNPC(String key, CustomNPCType type, UUID entityId, String command,
                         String permission, Location location) {
            this.key = key;
            this.type = type;
            this.entityId = entityId;
            this.command = command;
            this.permission = permission;
            this.location = location;
        }

        // Getters and setters
        public String getKey() { return key; }
        public CustomNPCType getType() { return type; }
        public UUID getEntityId() { return entityId; }
        public String getCommand() { return command; }
        public String getPermission() { return permission; }
        public Location getLocation() { return location; }
        public double getRotationSpeed() { return rotationSpeed; }
        public void setRotationSpeed(double rotationSpeed) { this.rotationSpeed = rotationSpeed; }
        public double getFloatHeight() { return floatHeight; }
        public void setFloatHeight(double floatHeight) { this.floatHeight = floatHeight; }
    }
}