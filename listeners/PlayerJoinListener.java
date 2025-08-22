package br.com.matrixdev.lionlobby.listeners;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.ItemBuilder;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitRunnable;

public class PlayerJoinListener implements Listener {

    private final LionLobby plugin;

    public PlayerJoinListener(LionLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        event.setJoinMessage(null);

        new BukkitRunnable() {
            @Override
            public void run() {
                setupPlayer(player);
            }
        }.runTask(plugin);

        plugin.getDatabaseManager().getPlayerData(player.getUniqueId())
                .thenAccept(data -> {
                    if (data == null) {
                        data = new PlayerData(player.getUniqueId(), player.getName());
                    }
                    data.setLastLogin(System.currentTimeMillis());
                    data.setTotalLogins(data.getTotalLogins() + 1);

                    plugin.getCacheManager().setPlayerData(player.getUniqueId(), data);
                    plugin.getDatabaseManager().savePlayerData(data);

                    if (data.isJoinFireworks()) {
                        new BukkitRunnable() {
                            @Override
                            public void run() {
                                spawnFireworks(player);
                            }
                        }.runTaskLater(plugin, 20L);
                    }
                });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        event.setQuitMessage(null);

        PlayerData data = plugin.getCacheManager().getPlayerData(event.getPlayer().getUniqueId());
        if (data != null) {
            plugin.getDatabaseManager().savePlayerData(data);
        }

        plugin.getCacheManager().removePlayerData(event.getPlayer().getUniqueId());
    }

    private void setupPlayer(Player player) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setExp(0);
        player.setLevel(0);
        player.setFlying(false);
        player.setAllowFlight(true);

        giveHotbarItems(player);

        sendJoinMessages(player);
        SoundUtil.playJoinSound(player);

        if (plugin.getConfigManager().getConfig("config.yml").getBoolean("lobby.teleport-on-join")) {
            player.teleport(plugin.getConfigManager().getSpawnLocation());
        }
    }

    private void giveHotbarItems(Player player) {
        ConfigurationSection hotbarConfig = plugin.getConfigManager()
                .getConfig("config.yml").getConfigurationSection("hotbar");

        if (hotbarConfig == null) return;

        for (String itemKey : hotbarConfig.getKeys(false)) {
            ConfigurationSection itemConfig = hotbarConfig.getConfigurationSection(itemKey);

            if (!itemConfig.getBoolean("enabled", true)) continue;

            int slot = itemConfig.getInt("slot", 0);
            Material material = Material.valueOf(itemConfig.getString("material", "STONE"));
            String name = itemConfig.getString("name", "");
            List<String> lore = itemConfig.getStringList("lore");

            ItemStack item = new ItemBuilder(material)
                    .setDisplayName(name)
                    .setLore(lore)
                    .build();

            player.getInventory().setItem(slot, item);
        }

        player.updateInventory();
    }

    private void sendJoinMessages(Player player) {
        ConfigurationSection joinConfig = plugin.getConfigManager()
                .getConfig("messages.yml").getConfigurationSection("join");

        if (joinConfig == null) return;

        // Title
        if (joinConfig.getBoolean("title.enabled", true)) {
            String title = joinConfig.getString("title.title", "")
                    .replace("{player}", player.getName());
            String subtitle = joinConfig.getString("title.subtitle", "")
                    .replace("{player}", player.getName());

            int fadeIn = joinConfig.getInt("title.fade-in", 10);
            int stay = joinConfig.getInt("title.stay", 40);
            int fadeOut = joinConfig.getInt("title.fade-out", 10);

            player.sendTitle(ColorUtil.translate(title), ColorUtil.translate(subtitle),
                    fadeIn, stay, fadeOut);
        }

        // ActionBar
        if (joinConfig.getBoolean("actionbar.enabled", true)) {
            String message = joinConfig.getString("actionbar.message", "")
                    .replace("{player}", player.getName());

            new BukkitRunnable() {
                @Override
                public void run() {
                    SoundUtil.sendActionBar(player, ColorUtil.translate(message));
                }
            }.runTaskLater(plugin, 40L);
        }

        // Chat
        if (joinConfig.getBoolean("chat.enabled", false)) {
            String message = joinConfig.getString("chat.message", "")
                    .replace("{player}", player.getName());

            player.getServer().broadcastMessage(ColorUtil.translate(message));
        }
    }

    private void spawnFireworks(Player player) {
        if (!plugin.getConfigManager().getConfig("config.yml")
                .getBoolean("fireworks.enabled", true)) {
            return;
        }

        Location loc = player.getLocation();

        Firework firework = (Firework) player.getWorld().spawnEntity(loc, EntityType.FIREWORK);
        FireworkMeta meta = firework.getFireworkMeta();

        FireworkEffect.Builder builder = FireworkEffect.builder()
                .with(FireworkEffect.Type.BALL_LARGE)
                .withColor(Color.GREEN, Color.LIME)
                .withFade(Color.WHITE)
                .flicker(true)
                .trail(true);

        meta.addEffect(builder.build());
        meta.setPower(1);
        firework.setFireworkMeta(meta);

        new BukkitRunnable() {
            @Override
            public void run() {
                firework.detonate();
            }
        }.runTaskLater(plugin, 10L);
    }
}