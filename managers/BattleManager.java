package br.com.matrixdev.lionlobby.managers;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.BattleData;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.ItemBuilder;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class BattleManager {

    private final LionLobby plugin;
    private final Map<UUID, BattleData> activeBattles = new ConcurrentHashMap<>();
    private final Map<String, ArenaData> arenas = new HashMap<>();
    private final Set<UUID> playersInBattle = ConcurrentHashMap.newKeySet();
    private final Set<String> availableArenas = ConcurrentHashMap.newKeySet();

    public BattleManager(LionLobby plugin) {
        this.plugin = plugin;
        loadArenas();
    }

    private void loadArenas() {
        ConfigurationSection arenasConfig = plugin.getConfigManager()
                .getConfig("battles.yml").getConfigurationSection("arenas");

        if (arenasConfig == null) return;

        for (String arenaKey : arenasConfig.getKeys(false)) {
            ConfigurationSection arenaSection = arenasConfig.getConfigurationSection(arenaKey);
            ArenaData arena = loadArenaData(arenaKey, arenaSection);

            if (arena != null) {
                arenas.put(arenaKey, arena);
                availableArenas.add(arenaKey);
            }
        }

        plugin.getLogger().info("Carregadas " + arenas.size() + " arenas de batalha.");
    }

    private ArenaData loadArenaData(String name, ConfigurationSection config) {
        try {
            String worldName = config.getString("world");
            World world = plugin.getServer().getWorld(worldName);

            if (world == null) {
                plugin.getLogger().warning("Mundo não encontrado para arena " + name + ": " + worldName);
                return null;
            }

            Location spawn1 = getLocationFromConfig(config.getConfigurationSection("spawn1"), world);
            Location spawn2 = getLocationFromConfig(config.getConfigurationSection("spawn2"), world);
            Location lobby = getLocationFromConfig(config.getConfigurationSection("lobby"), world);

            return new ArenaData(name, world, spawn1, spawn2, lobby);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao carregar arena " + name + ": " + e.getMessage());
            return null;
        }
    }

    public void startBattle(Player player1, Player player2) {
        String arenaName = getAvailableArena();
        if (arenaName == null) {
            player1.sendMessage(ColorUtil.translate("&cNenhuma arena disponível no momento!"));
            player2.sendMessage(ColorUtil.translate("&cNenhuma arena disponível no momento!"));
            return;
        }

        ArenaData arena = arenas.get(arenaName);
        UUID battleId = UUID.randomUUID();
        BattleData battle = new BattleData(battleId, player1, player2);
        battle.setArenaName(arenaName);

        activeBattles.put(battleId, battle);
        playersInBattle.add(player1.getUniqueId());
        playersInBattle.add(player2.getUniqueId());
        availableArenas.remove(arenaName);

        prepareBattle(battle, arena);
    }

    private void prepareBattle(BattleData battle, ArenaData arena) {
        Player player1 = battle.getPlayer1();
        Player player2 = battle.getPlayer2();

        // Salvar estado dos jogadores
        savePlayerState(player1);
        savePlayerState(player2);

        // Teleportar para arena
        player1.teleport(arena.getSpawn1());
        player2.teleport(arena.getSpawn2());

        // Limpar efeitos e status
        clearPlayerEffects(player1);
        clearPlayerEffects(player2);

        // Dar kits
        giveKit(player1, "warrior");
        giveKit(player2, "warrior");

        // Iniciar countdown
        startCountdown(battle);
    }

    private void startCountdown(BattleData battle) {
        Player player1 = battle.getPlayer1();
        Player player2 = battle.getPlayer2();

        new BukkitRunnable() {
            int countdown = 5;

            @Override
            public void run() {
                if (!player1.isOnline() || !player2.isOnline()) {
                    endBattle(battle.getBattleId(), null);
                    cancel();
                    return;
                }

                if (countdown > 0) {
                    String message = "&a&l" + countdown;
                    String subtitle = "&7Prepare-se para a batalha!";

                    player1.sendTitle(ColorUtil.translate(message), ColorUtil.translate(subtitle), 0, 20, 5);
                    player2.sendTitle(ColorUtil.translate(message), ColorUtil.translate(subtitle), 0, 20, 5);

                    SoundUtil.playMenuOpenSound(player1);
                    SoundUtil.playMenuOpenSound(player2);

                    countdown--;
                } else {
                    player1.sendTitle(ColorUtil.translate("&a&lLUTE!"), ColorUtil.translate("&7Boa sorte!"), 0, 30, 10);
                    player2.sendTitle(ColorUtil.translate("&a&lLUTE!"), ColorUtil.translate("&7Boa sorte!"), 0, 30, 10);

                    SoundUtil.playBattleStartSound(player1);
                    SoundUtil.playBattleStartSound(player2);

                    battle.setStatus(BattleData.BattleStatus.ACTIVE);

                    // Iniciar timeout da batalha
                    startBattleTimeout(battle);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void startBattleTimeout(BattleData battle) {
        int timeout = plugin.getConfigManager().getConfig("battles.yml")
                .getInt("battles.match-timeout", 600);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (activeBattles.containsKey(battle.getBattleId())) {
                    battle.getPlayer1().sendMessage(ColorUtil.translate("&cA batalha terminou por tempo limite!"));
                    battle.getPlayer2().sendMessage(ColorUtil.translate("&cA batalha terminou por tempo limite!"));
                    endBattle(battle.getBattleId(), null);
                }
            }
        }.runTaskLater(plugin, timeout * 20L);
    }

    public void endBattle(UUID battleId, Player winner) {
        BattleData battle = activeBattles.get(battleId);
        if (battle == null) return;

        Player player1 = battle.getPlayer1();
        Player player2 = battle.getPlayer2();
        Player loser = null;

        if (winner != null) {
            loser = battle.getPlayer1().equals(winner) ? battle.getPlayer2() : battle.getPlayer1();

            winner.sendTitle(ColorUtil.translate("&a&lVITÓRIA!"), ColorUtil.translate("&7Você venceu a batalha!"), 0, 40, 20);
            loser.sendTitle(ColorUtil.translate("&c&lDERROTA!"), ColorUtil.translate("&7Você perdeu a batalha!"), 0, 40, 20);

            SoundUtil.playSuccessSound(winner);
            SoundUtil.playErrorSound(loser);

            // Atualizar estatísticas
            updateBattleStats(winner, loser);
        } else {
            // Empate por tempo
            player1.sendTitle(ColorUtil.translate("&e&lEMPATE!"), ColorUtil.translate("&7Tempo esgotado!"), 0, 40, 20);
            player2.sendTitle(ColorUtil.translate("&e&lEMPATE!"), ColorUtil.translate("&7Tempo esgotado!"), 0, 40, 20);
        }

        // Aguardar antes de teleportar de volta
        new BukkitRunnable() {
            @Override
            public void run() {
                restorePlayerState(player1);
                restorePlayerState(player2);

                player1.teleport(plugin.getConfigManager().getSpawnLocation());
                player2.teleport(plugin.getConfigManager().getSpawnLocation());

                playersInBattle.remove(player1.getUniqueId());
                playersInBattle.remove(player2.getUniqueId());

                availableArenas.add(battle.getArenaName());
                activeBattles.remove(battleId);
            }
        }.runTaskLater(plugin, 80L);
    }

    private void updateBattleStats(Player winner, Player loser) {
        // Atualizar estatísticas do vencedor
        plugin.getDatabaseManager().getPlayerData(winner.getUniqueId()).thenAccept(winnerData -> {
            if (winnerData != null) {
                winnerData.setWins(winnerData.getWins() + 1);
                winnerData.setKills(winnerData.getKills() + 1);

                // Sistema ELO
                PlayerData loserData = plugin.getCacheManager().getPlayerData(loser.getUniqueId());
                if (loserData != null) {
                    int[] newRatings = calculateEloRating(winnerData.getRating(), loserData.getRating(), true);
                    winnerData.setRating(newRatings[0]);
                    loserData.setRating(newRatings[1]);

                    plugin.getDatabaseManager().savePlayerData(winnerData);
                    plugin.getDatabaseManager().savePlayerData(loserData);

                    winner.sendMessage(ColorUtil.translate("&a+15 Rating (" + newRatings[0] + ")"));
                    loser.sendMessage(ColorUtil.translate("&c-10 Rating (" + newRatings[1] + ")"));
                }
            }
        });

        // Atualizar estatísticas do perdedor
        plugin.getDatabaseManager().getPlayerData(loser.getUniqueId()).thenAccept(loserData -> {
            if (loserData != null) {
                loserData.setLosses(loserData.getLosses() + 1);
                loserData.setDeaths(loserData.getDeaths() + 1);
                plugin.getDatabaseManager().savePlayerData(loserData);
            }
        });
    }

    private int[] calculateEloRating(int rating1, int rating2, boolean player1Won) {
        double kFactor = 32.0;
        double expectedScore1 = 1.0 / (1.0 + Math.pow(10.0, (rating2 - rating1) / 400.0));
        double expectedScore2 = 1.0 - expectedScore1;

        double actualScore1 = player1Won ? 1.0 : 0.0;
        double actualScore2 = 1.0 - actualScore1;

        int newRating1 = (int) Math.round(rating1 + kFactor * (actualScore1 - expectedScore1));
        int newRating2 = (int) Math.round(rating2 + kFactor * (actualScore2 - expectedScore2));

        return new int[]{newRating1, newRating2};
    }

    private void giveKit(Player player, String kitName) {
        ConfigurationSection kitConfig = plugin.getConfigManager()
                .getConfig("battles.yml").getConfigurationSection("kits." + kitName);

        if (kitConfig == null) return;

        player.getInventory().clear();

        ConfigurationSection items = kitConfig.getConfigurationSection("items");
        if (items != null) {
            for (String itemKey : items.getKeys(false)) {
                String itemData = items.getString(itemKey);
                ItemStack item = parseItemString(itemData);

                if (item != null) {
                    switch (itemKey.toLowerCase()) {
                        case "helmet":
                            player.getInventory().setHelmet(item);
                            break;
                        case "chestplate":
                            player.getInventory().setChestplate(item);
                            break;
                        case "leggings":
                            player.getInventory().setLeggings(item);
                            break;
                        case "boots":
                            player.getInventory().setBoots(item);
                            break;
                        default:
                            player.getInventory().addItem(item);
                            break;
                    }
                }
            }
        }

        player.updateInventory();
    }

    private ItemStack parseItemString(String itemString) {
        try {
            String[] parts = itemString.split(":");
            Material material = Material.valueOf(parts[0]);
            int amount = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;

            return new ItemStack(material, amount);
        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao parsear item: " + itemString);
            return null;
        }
    }

    private void savePlayerState(Player player) {
        // Implementar salvamento do estado do jogador se necessário
        // Por enquanto apenas limpar
    }

    private void restorePlayerState(Player player) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setLevel(0);
        player.setExp(0);
        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(true);

        clearPlayerEffects(player);

        // Dar itens do lobby de volta
        giveHotbarItems(player);
    }

    private void clearPlayerEffects(Player player) {
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }

        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setGameMode(GameMode.ADVENTURE);
    }

    private void giveHotbarItems(Player player) {
        // Implementar dar itens do hotbar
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

    private String getAvailableArena() {
        return availableArenas.isEmpty() ? null : availableArenas.iterator().next();
    }

    private Location getLocationFromConfig(ConfigurationSection config, World world) {
        if (config == null) return null;

        double x = config.getDouble("x");
        double y = config.getDouble("y");
        double z = config.getDouble("z");
        float yaw = (float) config.getDouble("yaw", 0);
        float pitch = (float) config.getDouble("pitch", 0);

        return new Location(world, x, y, z, yaw, pitch);
    }

    public boolean isInBattle(Player player) {
        return playersInBattle.contains(player.getUniqueId());
    }

    public BattleData getBattle(Player player) {
        return activeBattles.values().stream()
                .filter(battle -> battle.hasPlayer(player))
                .findFirst()
                .orElse(null);
    }

    public int getActiveBattlesCount() {
        return activeBattles.size();
    }

    // Arena data class
    private static class ArenaData {
        private final String name;
        private final World world;
        private final Location spawn1;
        private final Location spawn2;
        private final Location lobby;

        public ArenaData(String name, World world, Location spawn1, Location spawn2, Location lobby) {
            this.name = name;
            this.world = world;
            this.spawn1 = spawn1;
            this.spawn2 = spawn2;
            this.lobby = lobby;
        }

        public String getName() { return name; }
        public World getWorld() { return world; }
        public Location getSpawn1() { return spawn1; }
        public Location getSpawn2() { return spawn2; }
        public Location getLobby() { return lobby; }
    }
}