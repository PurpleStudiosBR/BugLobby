package br.com.matrixdev.lionlobby.menus;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.utils.ItemBuilder;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.List;

public class ServerSelectorMenu implements Listener {

    private final LionLobby plugin;

    public ServerSelectorMenu(LionLobby plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void openMenu(Player player) {
        ConfigurationSection menuConfig = plugin.getConfigManager()
                .getConfig("menus.yml").getConfigurationSection("server-selector");

        String title = ColorUtil.translate(menuConfig.getString("title", "&aSelector de Servidores"));
        int size = menuConfig.getInt("size", 27);

        Inventory inventory = Bukkit.createInventory(null, size, title);

        ConfigurationSection serversConfig = plugin.getConfigManager()
                .getConfig("servers.yml").getConfigurationSection("servers");

        if (serversConfig != null) {
            for (String serverKey : serversConfig.getKeys(false)) {
                ConfigurationSection server = serversConfig.getConfigurationSection(serverKey);
                addServerItem(inventory, server);
            }
        }

        addDecorationItems(inventory, menuConfig);

        player.openInventory(inventory);
        SoundUtil.playMenuOpenSound(player);
    }

    private void addServerItem(Inventory inventory, ConfigurationSection server) {
        try {
            Material material = Material.valueOf(server.getString("material", "GRASS_BLOCK"));
            String name = ColorUtil.translate(server.getString("name", "Servidor"));
            List<String> lore = server.getStringList("lore");
            int slot = server.getInt("slot", 0);
            boolean glow = server.getBoolean("glow", false);

            // Replace placeholders in lore
            String serverName = server.getString("server", "unknown");
            for (int i = 0; i < lore.size(); i++) {
                String line = lore.get(i);
                line = line.replace("{" + serverName + "_online}", getServerOnline(serverName));
                line = line.replace("{" + serverName + "_status}", getServerStatus(serverName));
                lore.set(i, line);
            }

            ItemBuilder builder = new ItemBuilder(material)
                    .setDisplayName(name)
                    .setLore(ColorUtil.translate(lore));

            if (glow) {
                builder.addGlow();
            }

            ItemStack item = builder.build();
            inventory.setItem(slot, item);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao criar item do servidor: " + e.getMessage());
        }
    }

    private void addDecorationItems(Inventory inventory, ConfigurationSection config) {
        ConfigurationSection decoration = config.getConfigurationSection("decoration");
        if (decoration == null) return;

        try {
            Material material = Material.valueOf(decoration.getString("material", "GRAY_STAINED_GLASS_PANE"));
            String name = decoration.getString("name", " ");

            ItemStack decorationItem = new ItemBuilder(material)
                    .setDisplayName(name)
                    .build();

            List<Integer> slots = decoration.getIntegerList("slots");
            for (int slot : slots) {
                if (slot < inventory.getSize()) {
                    inventory.setItem(slot, decorationItem);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao adicionar decoração: " + e.getMessage());
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();
        String title = event.getView().getTitle();

        ConfigurationSection menuConfig = plugin.getConfigManager()
                .getConfig("menus.yml").getConfigurationSection("server-selector");

        if (!title.equals(ColorUtil.translate(menuConfig.getString("title", "&aSelector de Servidores")))) {
            return;
        }

        event.setCancelled(true);

        if (event.getClickedInventory() == null || event.getCurrentItem() == null) return;

        int slot = event.getSlot();

        ConfigurationSection serversConfig = plugin.getConfigManager()
                .getConfig("servers.yml").getConfigurationSection("servers");

        if (serversConfig == null) return;

        for (String serverKey : serversConfig.getKeys(false)) {
            ConfigurationSection server = serversConfig.getConfigurationSection(serverKey);

            if (server.getInt("slot") == slot) {
                String serverName = server.getString("server");
                connectToServer(player, serverName);
                break;
            }
        }
    }

    private void connectToServer(Player player, String serverName) {
        if (serverName == null || serverName.isEmpty()) {
            player.sendMessage(ColorUtil.translate("&cServidor não configurado!"));
            return;
        }

        SoundUtil.playServerConnectSound(player);
        player.closeInventory();

        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(b);
            out.writeUTF("Connect");
            out.writeUTF(serverName);

            player.sendPluginMessage(plugin, "BungeeCord", b.toByteArray());

            player.sendMessage(ColorUtil.translate("&aConectando ao servidor &f" + serverName + "&a..."));

        } catch (Exception e) {
            player.sendMessage(ColorUtil.translate("&cErro ao conectar ao servidor!"));
            plugin.getLogger().warning("Erro ao conectar jogador ao servidor: " + e.getMessage());
        }
    }

    private String getServerOnline(String serverName) {
        // Implementar busca de jogadores online via BungeeCord
        // Por enquanto retorna valor fixo
        return "?";
    }

    private String getServerStatus(String serverName) {
        // Implementar verificação de status via BungeeCord
        // Por enquanto retorna Online
        return ColorUtil.translate("&aOnline");
    }
}