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

public class PreferencesMenu implements Listener {

    private final LionLobby plugin;

    public PreferencesMenu(LionLobby plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void openMenu(Player player) {
        Inventory inventory = Bukkit.createInventory(null, 27,
                ColorUtil.translate("&a⚙ Preferências Pessoais"));

        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage(ColorUtil.translate("&cErro ao carregar suas preferências!"));
            return;
        }

        // Double Jump
        ItemStack doubleJumpItem = createToggleItem(
                Material.FEATHER,
                "Double Jump",
                "Permite usar double jump no lobby",
                data.isDoubleJump()
        );

        // Chat
        ItemStack chatItem = createToggleItem(
                Material.PAPER,
                "Chat do Lobby",
                "Permite ver mensagens do chat",
                data.isChatEnabled()
        );

        // Fireworks
        ItemStack fireworksItem = createToggleItem(
                getMaterial("FIREWORK_ROCKET", "FIREWORK"),
                "Fogos de Artifício",
                "Mostra fogos ao entrar no lobby",
                data.isJoinFireworks()
        );

        // Player Stats
        ItemStack statsItem = new ItemBuilder(Material.BOOK)
                .setDisplayName("&6📊 Suas Estatísticas")
                .setLore(
                        "&7Vitórias: &a" + data.getWins(),
                        "&7Derrotas: &c" + data.getLosses(),
                        "&7K/D: &e" + String.format("%.2f", data.getKDR()),
                        "&7Taxa de Vitória: &b" + String.format("%.1f%%", data.getWinRate()),
                        "&7Rating: &6" + data.getRating(),
                        "&7Total de Logins: &f" + data.getTotalLogins()
                )
                .build();

        // Decoration
        ItemStack decoration = new ItemBuilder(getMaterial("GRAY_STAINED_GLASS_PANE", "STAINED_GLASS_PANE"), 1, (short) 7)
                .setDisplayName(" ")
                .build();

        // Set items
        inventory.setItem(10, doubleJumpItem);
        inventory.setItem(12, chatItem);
        inventory.setItem(14, fireworksItem);
        inventory.setItem(16, statsItem);

        // Fill empty slots with decoration
        for (int i = 0; i < 27; i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, decoration);
            }
        }

        player.openInventory(inventory);
        SoundUtil.playMenuOpenSound(player);
    }

    private ItemStack createToggleItem(Material material, String name, String description, boolean enabled) {
        ItemBuilder builder = new ItemBuilder(material)
                .setDisplayName((enabled ? "&a✓ " : "&c✗ ") + name + " &7(" + (enabled ? "Ativado" : "Desativado") + ")")
                .setLore(
                        "&7" + description,
                        "",
                        "&eClique para " + (enabled ? "desativar" : "ativar")
                );

        if (enabled) {
            builder.addGlow();
        }

        return builder.build();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();

        if (!event.getView().getTitle().equals(ColorUtil.translate("&a⚙ Preferências Pessoais"))) {
            return;
        }

        event.setCancelled(true);

        if (event.getCurrentItem() == null || !event.getCurrentItem().hasItemMeta()) return;

        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) return;

        int slot = event.getSlot();
        boolean changed = false;
        String message = "";

        switch (slot) {
            case 10: // Double Jump
                data.setDoubleJump(!data.isDoubleJump());
                message = data.isDoubleJump() ?
                        "&aDouble jump ativado!" : "&cDouble jump desativado!";
                changed = true;
                break;

            case 12: // Chat
                data.setChatEnabled(!data.isChatEnabled());
                message = data.isChatEnabled() ?
                        "&aChat ativado!" : "&cChat desativado!";
                changed = true;
                break;

            case 14: // Fireworks
                data.setJoinFireworks(!data.isJoinFireworks());
                message = data.isJoinFireworks() ?
                        "&aFogos de artifício ativados!" : "&cFogos de artifício desativados!";
                changed = true;
                break;
        }

        if (changed) {
            player.sendMessage(ColorUtil.translate(message));
            SoundUtil.playSuccessSound(player);
            plugin.getDatabaseManager().savePlayerData(data);

            // Refresh menu
            openMenu(player);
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
}