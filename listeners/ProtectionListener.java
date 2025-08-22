package br.com.matrixdev.lionlobby.listeners;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.weather.WeatherChangeEvent;
import java.util.List;

public class ProtectionListener implements Listener {

    private final LionLobby plugin;

    public ProtectionListener(LionLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("lionlobby.bypass.protection")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("lionlobby.bypass.protection")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        Player player = (Player) event.getEntity();

        // Permitir dano em batalhas
        if (plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        // Teleportar se cair no void
        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            event.setCancelled(true);
            player.teleport(getSpawnLocation());
            player.sendMessage(ColorUtil.translate("&7Você foi teleportado de volta ao spawn!"));
            return;
        }

        // Cancelar dano se proteção estiver ativa
        if (plugin.getConfigManager().getConfig("config.yml").getBoolean("lobby.disable-damage", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        Player player = (Player) event.getEntity();

        // Permitir fome em batalhas
        if (plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        // Cancelar fome se proteção estiver ativa
        if (plugin.getConfigManager().getConfig("config.yml").getBoolean("lobby.disable-hunger", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();

        if (plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        if (!player.hasPermission("lionlobby.bypass.protection")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerPickupItem(PlayerPickupItemEvent event) {
        Player player = event.getPlayer();

        if (plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        if (!player.hasPermission("lionlobby.bypass.protection")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();
        String title = event.getView().getTitle();

        // Permitir cliques em menus customizados
        if (title.contains("Seletor") || title.contains("Preferências") ||
                title.contains("Batalha") || title.contains("Ranking")) {
            return;
        }

        // Permitir em batalhas
        if (plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        if (!player.hasPermission("lionlobby.bypass.protection")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onWeatherChange(WeatherChangeEvent event) {
        if (plugin.getConfigManager().getConfig("config.yml").getBoolean("lobby.disable-weather", true)) {
            if (event.toWeatherState()) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (plugin.getConfigManager().getConfig("config.yml").getBoolean("lobby.disable-mob-spawning", true)) {
            if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL ||
                    event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.SPAWNER ||
                    event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CHUNK_GEN ||
                    event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.DEFAULT) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onEntityExplode(EntityExplodeEvent event) {
        if (plugin.getConfigManager().getConfig("config.yml").getBoolean("lobby.disable-explosions", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String command = event.getMessage().toLowerCase();

        if (player.hasPermission("lionlobby.bypass.protection")) {
            return;
        }

        List<String> blockedCommands = plugin.getConfigManager()
                .getConfig("config.yml").getStringList("blocked-commands");

        for (String blocked : blockedCommands) {
            if (command.startsWith("/" + blocked.toLowerCase())) {
                event.setCancelled(true);
                player.sendMessage(ColorUtil.translate("&cComando bloqueado no lobby!"));
                return;
            }
        }
    }

    @EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());

        // Verificar se o jogador desabilitou o chat
        if (data != null && !data.isChatEnabled()) {
            event.setCancelled(true);
            player.sendMessage(ColorUtil.translate("&cVocê desabilitou o chat nas suas preferências!"));
            return;
        }

        // Verificar se o chat está habilitado globalmente
        if (!plugin.getConfigManager().getConfig("config.yml").getBoolean("chat.enabled", true)) {
            event.setCancelled(true);
            player.sendMessage(ColorUtil.translate("&cO chat está desabilitado no lobby!"));
            return;
        }

        // Aplicar formato do chat
        String format;
        if (player.hasPermission("lionlobby.staff")) {
            format = plugin.getConfigManager().getConfig("config.yml")
                    .getString("chat.staff-format", "&7[&cStaff&7] &f{player}&7: &f{message}");
        } else {
            format = plugin.getConfigManager().getConfig("config.yml")
                    .getString("chat.format", "&7[&aLobby&7] &f{player}&7: &f{message}");
        }

        format = format.replace("{player}", player.getName())
                .replace("{message}", event.getMessage());

        event.setFormat(ColorUtil.translate(format));
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();

        if (plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        if (!player.hasPermission("lionlobby.bypass.protection")) {
            // Permitir apenas interação com NPCs do Citizens
            if (!isNPC(event.getRightClicked())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location to = event.getTo();

        if (to == null) return;

        // Verificar limites do mundo (se configurado)
        FileConfiguration config = plugin.getConfigManager().getConfig("config.yml");
        if (config.contains("world-border")) {
            double maxDistance = config.getDouble("world-border.size", 1000.0);
            Location spawn = getSpawnLocation();

            if (to.distance(spawn) > maxDistance) {
                event.setCancelled(true);
                player.sendMessage(ColorUtil.translate("&cVocê atingiu o limite do lobby!"));
            }
        }
    }

    private Location getSpawnLocation() {
        FileConfiguration config = plugin.getConfigManager().getConfig("config.yml");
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

    private boolean isNPC(org.bukkit.entity.Entity entity) {
        try {
            // Verificar se é NPC do Citizens
            Class<?> citizensAPI = Class.forName("net.citizensnpcs.api.CitizensAPI");
            Object registry = citizensAPI.getMethod("getNPCRegistry").invoke(null);
            boolean isNPC = (boolean) registry.getClass().getMethod("isNPC", org.bukkit.entity.Entity.class).invoke(registry, entity);
            return isNPC;
        } catch (Exception e) {
            return false;
        }
    }
}