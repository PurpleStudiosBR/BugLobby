package br.com.matrixdev.lionlobby.menus;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.utils.ItemBuilder;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.Arrays;
import java.util.List;

public class BattleMenu implements Listener {

    private final LionLobby plugin;

    public BattleMenu(LionLobby plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void openMenu(Player player) {
        Inventory inventory = Bukkit.createInventory(null, 27,
                ColorUtil.translate("&c⚔ Sistema de Batalhas"));

        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());

        // 1v1 Duel
        ItemStack duelItem = new ItemBuilder(getMaterial("DIAMOND_SWORD", "DIAMOND_SWORD"))
                .setDisplayName("&c⚔ Duelo 1v1")
                .setLore(Arrays.asList(
                        "&7Entre na fila para batalhas",
                        "&7individuais contra outros jogadores!",
                        "",
                        "&aJogadores na fila: &f" + plugin.getQueueManager().getTotalQueueSize(),
                        "&7Fila VIP: &e" + plugin.getQueueManager().getVipQueueSize(),
                        "&7Fila Normal: &f" + plugin.getQueueManager().getNormalQueueSize(),
                        "",
                        "&eClique para entrar na fila!"
                ))
                .addGlow()
                .build();

        // FFA (Future feature)
        ItemStack ffaItem = new ItemBuilder(getMaterial("IRON_SWORD", "IRON_SWORD"))
                .setDisplayName("&6⚡ FFA (Em Breve)")
                .setLore(Arrays.asList(
                        "&7Batalhe contra múltiplos jogadores",
                        "&7em uma arena livre para todos!",
                        "",
                        "&cEm desenvolvimento..."
                ))
                .build();

        // Tournament (Future feature)
        ItemStack tournamentItem = new ItemBuilder(getMaterial("GOLDEN_HELMET", "GOLD_HELMET"))
                .setDisplayName("&e👑 Torneio (Em Breve)")
                .setLore(Arrays.asList(
                        "&7Participe de torneios organizados",
                        "&7e ganhe prêmios especiais!",
                        "",
                        "&cEm desenvolvimento..."
                ))
                .build();

        // Player Stats
        ItemStack statsItem = createStatsItem(data);

        // Ranking
        ItemStack rankingItem = new ItemBuilder(Material.BOOK)
                .setDisplayName("&b📊 Ranking Global")
                .setLore(Arrays.asList(
                        "&7Veja o ranking dos melhores",
                        "&7jogadores do servidor!",
                        "",
                        "&eClique para ver o ranking!"
                ))
                .build();

        // Kit Selector
        ItemStack kitItem = new ItemBuilder(getMaterial("CHEST", "CHEST"))
                .setDisplayName("&a🎒 Seletor de Kits")
                .setLore(Arrays.asList(
                        "&7Escolha seu kit preferido",
                        "&7para as batalhas!",
                        "",
                        "&eClique para escolher!"
                ))
                .build();

        // Queue Status/Leave
        ItemStack queueItem = createQueueItem(player);

        // Player's Rank Display
        ItemStack rankItem = createRankItem(data);

        // Decoration
        ItemStack decoration = new ItemBuilder(getMaterial("RED_STAINED_GLASS_PANE", "STAINED_GLASS_PANE"), 1, (short) 14)
                .setDisplayName(" ")
                .build();

        // Set items in strategic positions
        inventory.setItem(10, duelItem);       // Main feature
        inventory.setItem(12, ffaItem);        // Future feature
        inventory.setItem(14, tournamentItem); // Future feature
        inventory.setItem(16, statsItem);      // Player stats
        inventory.setItem(19, rankingItem);    // Global ranking
        inventory.setItem(21, kitItem);        // Kit selector
        inventory.setItem(23, rankItem);       // Player rank
        inventory.setItem(25, queueItem);      // Queue status

        // Fill empty slots with decoration
        for (int i = 0; i < 27; i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, decoration);
            }
        }

        player.openInventory(inventory);
        SoundUtil.playMenuOpenSound(player);
    }

    private ItemStack createStatsItem(PlayerData data) {
        if (data == null) {
            return new ItemBuilder(Material.BOOK)
                    .setDisplayName("&6📊 Suas Estatísticas")
                    .setLore(Arrays.asList(
                            "&cDados não carregados!",
                            "&7Tente novamente em alguns segundos."
                    ))
                    .build();
        }

        return new ItemBuilder(Material.BOOK)
                .setDisplayName("&6📊 Suas Estatísticas")
                .setLore(Arrays.asList(
                        "&7Vitórias: &a" + data.getWins(),
                        "&7Derrotas: &c" + data.getLosses(),
                        "&7K/D: &e" + String.format("%.2f", data.getKDR()),
                        "&7Taxa de Vitória: &b" + String.format("%.1f%%", data.getWinRate()),
                        "&7Rating: &6" + data.getRating(),
                        "&7Total de Partidas: &f" + (data.getWins() + data.getLosses()),
                        "",
                        "&eClique para mais detalhes!"
                ))
                .build();
    }

    private ItemStack createQueueItem(Player player) {
        if (plugin.getQueueManager().isInQueue(player)) {
            int position = plugin.getQueueManager().getQueuePosition(player);
            return new ItemBuilder(Material.BARRIER)
                    .setDisplayName("&c❌ Sair da Fila")
                    .setLore(Arrays.asList(
                            "&7Você está na posição &e#" + position + " &7da fila",
                            "&7Aguardando partida...",
                            "",
                            "&cClique para sair da fila!"
                    ))
                    .addGlow()
                    .build();
        } else {
            return new ItemBuilder(getMaterial("LIME_STAINED_GLASS_PANE", "STAINED_GLASS_PANE"), 1, (short) 5)
                    .setDisplayName("&a✓ Fora da Fila")
                    .setLore(Arrays.asList(
                            "&7Você não está em nenhuma fila",
                            "&7de batalha no momento.",
                            "",
                            "&7Use o duelo 1v1 para entrar na fila!"
                    ))
                    .build();
        }
    }

    private ItemStack createRankItem(PlayerData data) {
        if (data == null) {
            return new ItemBuilder(getMaterial("CLAY", "CLAY"))
                    .setDisplayName("&6Bronze")
                    .setLore(Arrays.asList(
                            "&7Sua classificação atual",
                            "&7Rating: &6Carregando...",
                            "",
                            "&7Jogue mais partidas para subir!"
                    ))
                    .build();
        }

        String rankName = getRankName(data.getRating());
        String rankColor = getRankColor(data.getRating());
        Material rankMaterial = getRankMaterial(data.getRating());

        return new ItemBuilder(rankMaterial)
                .setDisplayName(rankColor + rankName)
                .setLore(Arrays.asList(
                        "&7Sua classificação atual",
                        "&7Rating: &6" + data.getRating(),
                        "&7Próximo rank: " + getNextRankInfo(data.getRating()),
                        "",
                        "&7Continue jogando para subir de rank!"
                ))
                .addGlow()
                .build();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();

        if (!event.getView().getTitle().equals(ColorUtil.translate("&c⚔ Sistema de Batalhas"))) {
            return;
        }

        event.setCancelled(true);

        if (event.getCurrentItem() == null || !event.getCurrentItem().hasItemMeta()) return;

        int slot = event.getSlot();

        switch (slot) {
            case 10: // 1v1 Duel
                handle1v1Duel(player);
                break;

            case 12: // FFA
                player.sendMessage(ColorUtil.translate("&cFFA ainda não está disponível!"));
                SoundUtil.playErrorSound(player);
                break;

            case 14: // Tournament
                player.sendMessage(ColorUtil.translate("&cTorneios ainda não estão disponíveis!"));
                SoundUtil.playErrorSound(player);
                break;

            case 16: // Stats
                openDetailedStats(player);
                break;

            case 19: // Ranking
                openRankingMenu(player);
                break;

            case 21: // Kit Selector
                openKitSelector(player);
                break;

            case 23: // Rank Info
                showRankInfo(player);
                break;

            case 25: // Queue Status/Leave
                handleQueueAction(player);
                break;
        }
    }

    private void handle1v1Duel(Player player) {
        if (plugin.getQueueManager().isInQueue(player)) {
            player.sendMessage(ColorUtil.translate("&cVocê já está na fila!"));
            SoundUtil.playErrorSound(player);
        } else if (plugin.getBattleManager().isInBattle(player)) {
            player.sendMessage(ColorUtil.translate("&cVocê já está em uma batalha!"));
            SoundUtil.playErrorSound(player);
        } else {
            plugin.getQueueManager().addToQueue(player);
            player.closeInventory();
            SoundUtil.playSuccessSound(player);
        }
    }

    private void handleQueueAction(Player player) {
        if (plugin.getQueueManager().isInQueue(player)) {
            plugin.getQueueManager().removeFromQueue(player);
            player.closeInventory();
            SoundUtil.playSuccessSound(player);
        } else {
            player.sendMessage(ColorUtil.translate("&cVocê não está na fila!"));
            SoundUtil.playErrorSound(player);
        }
    }

    private void openDetailedStats(Player player) {
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage(ColorUtil.translate("&cDados não carregados!"));
            return;
        }

        player.sendMessage(ColorUtil.translate("&7&m----------&r &c⚔ Estatísticas de Batalha &7&m----------"));
        player.sendMessage(ColorUtil.translate("&7Vitórias: &a" + data.getWins()));
        player.sendMessage(ColorUtil.translate("&7Derrotas: &c" + data.getLosses()));
        player.sendMessage(ColorUtil.translate("&7Kills: &e" + data.getKills()));
        player.sendMessage(ColorUtil.translate("&7Deaths: &e" + data.getDeaths()));
        player.sendMessage(ColorUtil.translate("&7K/D Ratio: &b" + String.format("%.2f", data.getKDR())));
        player.sendMessage(ColorUtil.translate("&7Taxa de Vitória: &6" + String.format("%.1f%%", data.getWinRate())));
        player.sendMessage(ColorUtil.translate("&7Rating Atual: &d" + data.getRating()));
        player.sendMessage(ColorUtil.translate("&7Rank: " + getRankColor(data.getRating()) + getRankName(data.getRating())));
        player.sendMessage(ColorUtil.translate("&7Total de Partidas: &f" + (data.getWins() + data.getLosses())));
        player.sendMessage(ColorUtil.translate("&7&m--------------------------------------------------"));

        player.closeInventory();
    }

    private void openRankingMenu(Player player) {
        player.sendMessage(ColorUtil.translate("&bSistema de ranking em desenvolvimento..."));
        player.closeInventory();
    }

    private void openKitSelector(Player player) {
        player.sendMessage(ColorUtil.translate("&aSeletor de kits em desenvolvimento..."));
        player.closeInventory();
    }

    private void showRankInfo(Player player) {
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) return;

        String rankName = getRankName(data.getRating());
        String rankColor = getRankColor(data.getRating());

        player.sendMessage(ColorUtil.translate("&7&m----------&r " + rankColor + "Rank Info &7&m----------"));
        player.sendMessage(ColorUtil.translate("&7Rank Atual: " + rankColor + rankName));
        player.sendMessage(ColorUtil.translate("&7Rating: &6" + data.getRating()));
        player.sendMessage(ColorUtil.translate("&7" + getNextRankInfo(data.getRating())));
        player.sendMessage(ColorUtil.translate("&7&m--------------------------------"));

        player.closeInventory();
    }

    private String getRankName(int rating) {
        if (rating < 1200) return "Bronze";
        else if (rating < 1400) return "Prata";
        else if (rating < 1600) return "Ouro";
        else if (rating < 1800) return "Platina";
        else if (rating < 2000) return "Diamante";
        else if (rating < 2300) return "Mestre";
        else return "Grão-Mestre";
    }

    private String getRankColor(int rating) {
        if (rating < 1200) return "&6"; // Bronze
        else if (rating < 1400) return "&7"; // Prata
        else if (rating < 1600) return "&e"; // Ouro
        else if (rating < 1800) return "&b"; // Platina
        else if (rating < 2000) return "&9"; // Diamante
        else if (rating < 2300) return "&d"; // Mestre
        else return "&4"; // Grão-Mestre
    }

    private Material getRankMaterial(int rating) {
        if (rating < 1200) return getMaterial("CLAY", "CLAY");
        else if (rating < 1400) return getMaterial("IRON_INGOT", "IRON_INGOT");
        else if (rating < 1600) return getMaterial("GOLD_INGOT", "GOLD_INGOT");
        else if (rating < 1800) return getMaterial("DIAMOND", "DIAMOND");
        else if (rating < 2000) return getMaterial("DIAMOND_BLOCK", "DIAMOND_BLOCK");
        else if (rating < 2300) return getMaterial("EMERALD", "EMERALD");
        else return getMaterial("NETHER_STAR", "NETHER_STAR");
    }

    private String getNextRankInfo(int rating) {
        if (rating < 1200) return "Próximo: &7Prata &7(" + (1200 - rating) + " rating restante)";
        else if (rating < 1400) return "Próximo: &eOuro &7(" + (1400 - rating) + " rating restante)";
        else if (rating < 1600) return "Próximo: &bPlatina &7(" + (1600 - rating) + " rating restante)";
        else if (rating < 1800) return "Próximo: &9Diamante &7(" + (1800 - rating) + " rating restante)";
        else if (rating < 2000) return "Próximo: &dMestre &7(" + (2000 - rating) + " rating restante)";
        else if (rating < 2300) return "Próximo: &4Grão-Mestre &7(" + (2300 - rating) + " rating restante)";
        else return "Rank máximo alcançado!";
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
}