package br.com.matrixdev.lionlobby.listeners;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.menus.ServerSelectorMenu;
import br.com.matrixdev.lionlobby.menus.PreferencesMenu;
import br.com.matrixdev.lionlobby.menus.BattleMenu;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerInteractListener implements Listener {

    private final LionLobby plugin;
    private final Map<UUID, Long> doubleJumpCooldown = new HashMap<>();
    private final Map<UUID, Long> lastInteraction = new HashMap<>();

    public PlayerInteractListener(LionLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        // Cooldown para evitar spam
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if (lastInteraction.containsKey(playerId)) {
            if (currentTime - lastInteraction.get(playerId) < 100) { // 100ms cooldown
                return;
            }
        }
        lastInteraction.put(playerId, currentTime);

        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) {
            handleSpecialBlocks(event);
            return;
        }

        String displayName = ColorUtil.strip(item.getItemMeta().getDisplayName());

        // Hotbar items
        if (displayName.contains("Seletor de Servidores")) {
            event.setCancelled(true);
            new ServerSelectorMenu(plugin).openMenu(player);

        } else if (displayName.contains("Preferências")) {
            event.setCancelled(true);
            new PreferencesMenu(plugin).openMenu(player);

        } else if (displayName.contains("Batalhas")) {
            event.setCancelled(true);
            new BattleMenu(plugin).openMenu(player);

        } else {
            // Custom commands from config
            handleCustomCommands(player, displayName);
        }
    }

    private void handleSpecialBlocks(PlayerInteractEvent event) {
        if (event.getAction() != Action.PHYSICAL) return;
        if (event.getClickedBlock() == null) return;

        Material blockType = event.getClickedBlock().getType();
        Location blockLoc = event.getClickedBlock().getLocation();
        Player player = event.getPlayer();

        // Jump pads
        if (isJumpPad(blockType)) {
            Material belowBlock = blockLoc.clone().subtract(0, 1, 0).getBlock().getType();

            if (belowBlock == Material.SLIME_BLOCK) {
                Vector velocity = player.getLocation().getDirection();
                velocity.multiply(2.0);
                velocity.setY(Math.max(1.5, velocity.getY()));
                player.setVelocity(velocity);

                SoundUtil.playSuccessSound(player);
                spawnJumpParticles(player.getLocation());

                event.setCancelled(true);
            } else if (belowBlock == getMaterial("EMERALD_BLOCK", "EMERALD_BLOCK")) {
                // Super jump pad
                Vector velocity = player.getLocation().getDirection();
                velocity.multiply(3.0);
                velocity.setY(Math.max(2.5, velocity.getY()));
                player.setVelocity(velocity);

                SoundUtil.playBattleStartSound(player);
                spawnSuperJumpParticles(player.getLocation());

                event.setCancelled(true);
            }
        }
    }

    private void handleCustomCommands(Player player, String itemName) {
        // Implementar comandos customizados baseados no nome do item
        // Esta função pode ser expandida conforme necessário
    }

    @EventHandler
    public void onPlayerToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();

        // Permitir voo criativo/espectador
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        // Não interferir em batalhas
        if (plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        // Verificar se double jump está habilitado
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null || !data.isDoubleJump()) {
            event.setCancelled(true);
            return;
        }

        // Verificar se double jump está habilitado globalmente
        if (!plugin.getConfigManager().getConfig("config.yml").getBoolean("double-jump.enabled", true)) {
            event.setCancelled(true);
            return;
        }

        event.setCancelled(true);

        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();

        // Verificar cooldown
        if (doubleJumpCooldown.containsKey(playerId)) {
            long lastJump = doubleJumpCooldown.get(playerId);
            int cooldown = plugin.getConfigManager().getConfig("config.yml")
                    .getInt("double-jump.cooldown", 2) * 1000;

            if (currentTime - lastJump < cooldown) {
                long remaining = (lastJump + cooldown - currentTime) / 1000;
                player.sendMessage(ColorUtil.translate("&cAguarde " + remaining + " segundos para usar o double jump novamente!"));
                return;
            }
        }

        doubleJumpCooldown.put(playerId, currentTime);

        // Aplicar double jump
        Vector velocity = player.getLocation().getDirection();
        velocity.multiply(1.5);
        velocity.setY(1.2);
        player.setVelocity(velocity);

        // Desabilitar voo temporariamente
        player.setAllowFlight(false);
        player.setFlying(false);

        // Reabilitar voo após um tempo
        new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline() && player.getGameMode() != GameMode.CREATIVE) {
                    player.setAllowFlight(true);
                }
            }
        }.runTaskLater(plugin, 10L);

        // Efeitos
        if (plugin.getConfigManager().getConfig("config.yml").getBoolean("double-jump.sound", true)) {
            SoundUtil.playSuccessSound(player);
        }

        if (plugin.getConfigManager().getConfig("config.yml").getBoolean("double-jump.particles", true)) {
            spawnDoubleJumpParticles(player.getLocation());
        }
    }

    private boolean isJumpPad(Material material) {
        return material.name().contains("PRESSURE_PLATE") ||
                material == getMaterial("LIGHT_WEIGHTED_PRESSURE_PLATE", "GOLD_PLATE") ||
                material == getMaterial("HEAVY_WEIGHTED_PRESSURE_PLATE", "IRON_PLATE");
    }

    private void spawnDoubleJumpParticles(Location location) {
        try {
            if (getServerVersion() >= 9) {
                // Usar reflection para Particle
                Class<?> particleClass = Class.forName("org.bukkit.Particle");
                Object cloudParticle = Enum.valueOf((Class<Enum>) particleClass, "CLOUD");

                java.lang.reflect.Method spawnParticleMethod = location.getWorld().getClass().getMethod(
                        "spawnParticle", particleClass, Location.class, int.class, double.class, double.class, double.class, double.class);

                spawnParticleMethod.invoke(location.getWorld(), cloudParticle, location, 10, 0.5, 0.1, 0.5, 0.1);
            } else {
                // Para versões antigas
                location.getWorld().playEffect(location, Effect.SMOKE, 1);
            }
        } catch (Exception e) {
            // Fallback para versões muito antigas
            location.getWorld().playEffect(location, Effect.SMOKE, 1);
        }
    }

    private void spawnJumpParticles(Location location) {
        try {
            if (getServerVersion() >= 9) {
                Class<?> particleClass = Class.forName("org.bukkit.Particle");
                Object happyParticle = Enum.valueOf((Class<Enum>) particleClass, "VILLAGER_HAPPY");

                java.lang.reflect.Method spawnParticleMethod = location.getWorld().getClass().getMethod(
                        "spawnParticle", particleClass, Location.class, int.class, double.class, double.class, double.class, double.class);

                spawnParticleMethod.invoke(location.getWorld(), happyParticle, location, 15, 0.5, 0.2, 0.5, 0.1);
            } else {
                location.getWorld().playEffect(location, Effect.HAPPY_VILLAGER, 1);
            }
        } catch (Exception e) {
            // Fallback
            location.getWorld().playEffect(location, Effect.HAPPY_VILLAGER, 1);
        }
    }

    private void spawnSuperJumpParticles(Location location) {
        try {
            if (getServerVersion() >= 9) {
                Class<?> particleClass = Class.forName("org.bukkit.Particle");
                Object sparkParticle = Enum.valueOf((Class<Enum>) particleClass, "FIREWORKS_SPARK");
                Object flameParticle = Enum.valueOf((Class<Enum>) particleClass, "FLAME");

                java.lang.reflect.Method spawnParticleMethod = location.getWorld().getClass().getMethod(
                        "spawnParticle", particleClass, Location.class, int.class, double.class, double.class, double.class, double.class);

                spawnParticleMethod.invoke(location.getWorld(), sparkParticle, location, 20, 0.5, 0.2, 0.5, 0.1);
                spawnParticleMethod.invoke(location.getWorld(), flameParticle, location, 10, 0.3, 0.1, 0.3, 0.05);
            } else {
                location.getWorld().playEffect(location, Effect.FIREWORKS_SPARK, 1);
                location.getWorld().playEffect(location, Effect.MOBSPAWNER_FLAMES, 1);
            }
        } catch (Exception e) {
            // Fallback
            location.getWorld().playEffect(location, Effect.FIREWORKS_SPARK, 1);
        }
    }

    private Material getMaterial(String newName, String oldName) {
        try {
            return Material.valueOf(newName);
        } catch (IllegalArgumentException e) {
            try {
                return Material.valueOf(oldName);
            } catch (IllegalArgumentException ex) {
                return Material.STONE;
            }
        }
    }

    private int getServerVersion() {
        String version = org.bukkit.Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
        String[] versionParts = version.split("_");
        return Integer.parseInt(versionParts[1]);
    }
}