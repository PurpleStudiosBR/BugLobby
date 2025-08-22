package br.com.matrixdev.lionlobby.commands;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.menus.PreferencesMenu;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PreferencesCommand implements CommandExecutor {

    private final LionLobby plugin;
    private final Map<UUID, Long> lastUsage = new HashMap<>();

    public PreferencesCommand(LionLobby plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ColorUtil.translate(
                    plugin.getConfigManager().getConfig("messages.yml")
                            .getString("commands.only-players", "&cApenas jogadores podem usar este comando!")
            ));
            return true;
        }

        Player player = (Player) sender;

        // Verificar cooldown para evitar spam
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();

        if (lastUsage.containsKey(playerId)) {
            long timeDiff = currentTime - lastUsage.get(playerId);
            if (timeDiff < 2000) { // 2 segundos de cooldown
                player.sendMessage(ColorUtil.translate("&cAguarde um momento antes de usar novamente!"));
                return true;
            }
        }

        lastUsage.put(playerId, currentTime);

        // Verificar se os dados do jogador estão carregados
        PlayerData data = plugin.getCacheManager().getPlayerData(playerId);
        if (data == null) {
            player.sendMessage(ColorUtil.translate("&cSeus dados ainda estão sendo carregados! Tente novamente em alguns segundos."));
            return true;
        }

        if (args.length == 0) {
            // Abrir menu de preferências
            openPreferencesMenu(player);
            return true;
        }

        // Comandos de preferências via chat
        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "doublejump":
            case "dj":
                toggleDoubleJump(player);
                break;

            case "chat":
                toggleChat(player);
                break;

            case "fireworks":
            case "fogos":
                toggleFireworks(player);
                break;

            case "fly":
            case "voar":
                if (player.hasPermission("lionlobby.vip")) {
                    toggleFly(player);
                } else {
                    player.sendMessage(ColorUtil.translate("&cVocê precisa ser VIP para usar esta opção!"));
                }
                break;

            case "reset":
                if (args.length > 1 && args[1].equalsIgnoreCase("confirm")) {
                    resetPreferences(player);
                } else {
                    player.sendMessage(ColorUtil.translate("&cISTO IRÁ RESETAR TODAS SUAS PREFERÊNCIAS!"));
                    player.sendMessage(ColorUtil.translate("&7Use &f/preferences reset confirm &7para confirmar."));
                }
                break;

            case "info":
            case "status":
                showPreferencesInfo(player);
                break;

            case "help":
                showHelp(player);
                break;

            default:
                player.sendMessage(ColorUtil.translate("&cOpção inválida! Use &f/preferences help &cpara ver os comandos."));
                break;
        }

        return true;
    }

    private void openPreferencesMenu(Player player) {
        try {
            new PreferencesMenu(plugin).openMenu(player);
        } catch (Exception e) {
            player.sendMessage(ColorUtil.translate("&cErro ao abrir menu de preferências!"));
            plugin.getLogger().warning("Erro ao abrir menu de preferências para " + player.getName() + ": " + e.getMessage());
        }
    }

    private void toggleDoubleJump(Player player) {
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage(ColorUtil.translate("&cDados não carregados!"));
            return;
        }

        boolean newValue = !data.isDoubleJump();
        data.setDoubleJump(newValue);

        String message = newValue ?
                plugin.getConfigManager().getConfig("messages.yml").getString("preferences.double-jump-enabled") :
                plugin.getConfigManager().getConfig("messages.yml").getString("preferences.double-jump-disabled");

        player.sendMessage(ColorUtil.translate(message));

        if (newValue) {
            player.setAllowFlight(true);
            SoundUtil.playSuccessSound(player);
        } else {
            player.setAllowFlight(false);
            player.setFlying(false);
            SoundUtil.playErrorSound(player);
        }

        plugin.getDatabaseManager().savePlayerData(data);
    }

    private void toggleChat(Player player) {
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage(ColorUtil.translate("&cDados não carregados!"));
            return;
        }

        boolean newValue = !data.isChatEnabled();
        data.setChatEnabled(newValue);

        String message = newValue ?
                plugin.getConfigManager().getConfig("messages.yml").getString("preferences.chat-enabled") :
                plugin.getConfigManager().getConfig("messages.yml").getString("preferences.chat-disabled");

        player.sendMessage(ColorUtil.translate(message));

        if (newValue) {
            SoundUtil.playSuccessSound(player);
        } else {
            SoundUtil.playErrorSound(player);
        }

        plugin.getDatabaseManager().savePlayerData(data);
    }

    private void toggleFireworks(Player player) {
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage(ColorUtil.translate("&cDados não carregados!"));
            return;
        }

        boolean newValue = !data.isJoinFireworks();
        data.setJoinFireworks(newValue);

        String message = newValue ?
                plugin.getConfigManager().getConfig("messages.yml").getString("preferences.fireworks-enabled") :
                plugin.getConfigManager().getConfig("messages.yml").getString("preferences.fireworks-disabled");

        player.sendMessage(ColorUtil.translate(message));

        if (newValue) {
            SoundUtil.playSuccessSound(player);
        } else {
            SoundUtil.playErrorSound(player);
        }

        plugin.getDatabaseManager().savePlayerData(data);
    }

    private void toggleFly(Player player) {
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage(ColorUtil.translate("&cDados não carregados!"));
            return;
        }

        boolean newValue = !data.isFlyEnabled();
        data.setFlyEnabled(newValue);

        if (newValue) {
            player.setAllowFlight(true);
            player.sendMessage(ColorUtil.translate("&aVoo ativado!"));
            SoundUtil.playSuccessSound(player);
        } else {
            player.setAllowFlight(false);
            player.setFlying(false);
            player.sendMessage(ColorUtil.translate("&cVoo desativado!"));
            SoundUtil.playErrorSound(player);
        }

        plugin.getDatabaseManager().savePlayerData(data);
    }

    private void resetPreferences(Player player) {
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage(ColorUtil.translate("&cDados não carregados!"));
            return;
        }

        // Resetar para valores padrão
        data.setDoubleJump(true);
        data.setChatEnabled(true);
        data.setJoinFireworks(true);
        data.setFlyEnabled(false);

        // Aplicar configurações no jogador
        player.setAllowFlight(true);
        player.setFlying(false);

        player.sendMessage(ColorUtil.translate("&a&lPREFERÊNCIAS RESETADAS"));
        player.sendMessage(ColorUtil.translate("&7Todas suas preferências foram restauradas para os valores padrão."));

        SoundUtil.playSuccessSound(player);
        plugin.getDatabaseManager().savePlayerData(data);
    }

    private void showPreferencesInfo(Player player) {
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage(ColorUtil.translate("&cDados não carregados!"));
            return;
        }

        player.sendMessage(ColorUtil.translate("&7&m----------&r &a⚙ Suas Preferências &7&m----------"));
        player.sendMessage(ColorUtil.translate("&7Double Jump: " + (data.isDoubleJump() ? "&aAtivado" : "&cDesativado")));
        player.sendMessage(ColorUtil.translate("&7Chat: " + (data.isChatEnabled() ? "&aAtivado" : "&cDesativado")));
        player.sendMessage(ColorUtil.translate("&7Fogos de Artifício: " + (data.isJoinFireworks() ? "&aAtivado" : "&cDesativado")));

        if (player.hasPermission("lionlobby.vip")) {
            player.sendMessage(ColorUtil.translate("&7Voo: " + (data.isFlyEnabled() ? "&aAtivado" : "&cDesativado")));
        }

        player.sendMessage(ColorUtil.translate("&7Total de Logins: &e" + data.getTotalLogins()));
        player.sendMessage(ColorUtil.translate("&7&m------------------------------------------"));
        player.sendMessage(ColorUtil.translate("&7Use &f/preferences &7para abrir o menu."));
    }

    private void showHelp(Player player) {
        player.sendMessage(ColorUtil.translate("&7&m----------&r &a⚙ Comandos de Preferências &7&m----------"));
        player.sendMessage(ColorUtil.translate("&a/preferences &7- Abre o menu de preferências"));
        player.sendMessage(ColorUtil.translate("&a/preferences doublejump &7- Alterna double jump"));
        player.sendMessage(ColorUtil.translate("&a/preferences chat &7- Alterna chat"));
        player.sendMessage(ColorUtil.translate("&a/preferences fireworks &7- Alterna fogos de artifício"));

        if (player.hasPermission("lionlobby.vip")) {
            player.sendMessage(ColorUtil.translate("&a/preferences fly &7- Alterna voo &7(VIP)"));
        }

        player.sendMessage(ColorUtil.translate("&a/preferences info &7- Mostra suas preferências"));
        player.sendMessage(ColorUtil.translate("&a/preferences reset &7- Reseta preferências"));
        player.sendMessage(ColorUtil.translate("&7&m----------------------------------------------"));
    }

    public void removePlayer(Player player) {
        lastUsage.remove(player.getUniqueId());
    }
}