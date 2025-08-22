package br.com.matrixdev.lionlobby.commands;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class StaffChatCommand implements CommandExecutor {

    private final LionLobby plugin;
    private final Map<UUID, Boolean> staffChatToggle = new HashMap<>();
    private final Map<UUID, Long> lastMessage = new HashMap<>();

    public StaffChatCommand(LionLobby plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("lionlobby.command.staffchat")) {
            sender.sendMessage(ColorUtil.translate(
                    plugin.getConfigManager().getConfig("messages.yml").getString("commands.no-permission")
            ));
            return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player) {
                toggleStaffChat((Player) sender);
            } else {
                sender.sendMessage(ColorUtil.translate("&cUso: /staffchat <mensagem>"));
            }
            return true;
        }

        // Verificar cooldown anti-spam
        if (sender instanceof Player) {
            Player player = (Player) sender;
            UUID playerId = player.getUniqueId();
            long currentTime = System.currentTimeMillis();

            if (lastMessage.containsKey(playerId)) {
                long timeDiff = currentTime - lastMessage.get(playerId);
                if (timeDiff < 1000) { // 1 segundo de cooldown
                    player.sendMessage(ColorUtil.translate("&cAguarde um momento antes de enviar outra mensagem!"));
                    return true;
                }
            }

            lastMessage.put(playerId, currentTime);
        }

        StringBuilder messageBuilder = new StringBuilder();
        for (String arg : args) {
            messageBuilder.append(arg).append(" ");
        }

        String message = messageBuilder.toString().trim();

        if (message.isEmpty()) {
            sender.sendMessage(ColorUtil.translate("&cMensagem não pode estar vazia!"));
            return true;
        }

        // Verificar se a mensagem não é muito longa
        if (message.length() > 200) {
            sender.sendMessage(ColorUtil.translate("&cMensagem muito longa! Máximo: 200 caracteres."));
            return true;
        }

        sendStaffMessage(sender, message);
        return true;
    }

    private void toggleStaffChat(Player player) {
        UUID playerId = player.getUniqueId();
        boolean currentState = staffChatToggle.getOrDefault(playerId, false);
        boolean newState = !currentState;

        staffChatToggle.put(playerId, newState);

        if (newState) {
            player.sendMessage(ColorUtil.translate("&a&lSTAFF CHAT"));
            player.sendMessage(ColorUtil.translate("&7Modo staff chat &aativado&7!"));
            player.sendMessage(ColorUtil.translate("&7Todas suas mensagens serão enviadas para o staff chat."));
            player.sendMessage(ColorUtil.translate("&7Use &f/sc &7novamente para desativar."));
            SoundUtil.playSuccessSound(player);
        } else {
            player.sendMessage(ColorUtil.translate("&c&lSTAFF CHAT"));
            player.sendMessage(ColorUtil.translate("&7Modo staff chat &cdesativado&7!"));
            player.sendMessage(ColorUtil.translate("&7Suas mensagens voltarão ao chat normal."));
            SoundUtil.playErrorSound(player);
        }
    }

    private void sendStaffMessage(CommandSender sender, String message) {
        String senderName = sender.getName();
        String serverName = getServerName();

        // Formato da mensagem
        String format = plugin.getConfigManager().getConfig("messages.yml")
                .getString("staff-chat.format", "&7[&cSTAFF&7] &f{player}&7: &f{message}");

        // Formato com servidor para BungeeCord
        String bungeeFormat = plugin.getConfigManager().getConfig("messages.yml")
                .getString("staff-chat.bungee-format", "&7[&cSTAFF&7] &7[&e{server}&7] &f{player}&7: &f{message}");

        String formattedMessage = format
                .replace("{player}", senderName)
                .replace("{message}", message)
                .replace("{server}", serverName);

        String bungeeFormattedMessage = bungeeFormat
                .replace("{player}", senderName)
                .replace("{message}", message)
                .replace("{server}", serverName);

        // Adicionar prefixos especiais baseados em permissões
        if (sender.hasPermission("lionlobby.admin")) {
            formattedMessage = formattedMessage.replace(senderName, "&4[ADMIN] &f" + senderName);
            bungeeFormattedMessage = bungeeFormattedMessage.replace(senderName, "&4[ADMIN] &f" + senderName);
        } else if (sender.hasPermission("lionlobby.staff")) {
            formattedMessage = formattedMessage.replace(senderName, "&6[MOD] &f" + senderName);
            bungeeFormattedMessage = bungeeFormattedMessage.replace(senderName, "&6[MOD] &f" + senderName);
        }

        // Enviar para todos os staff members online
        int staffCount = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("lionlobby.command.staffchat")) {
                player.sendMessage(ColorUtil.translate(formattedMessage));

                // Som apenas para quem não enviou a mensagem
                if (!player.equals(sender)) {
                    SoundUtil.playMenuOpenSound(player);
                }

                staffCount++;
            }
        }

        // Enviar para console
        Bukkit.getConsoleSender().sendMessage(ColorUtil.translate(formattedMessage));

        // Tentar enviar via BungeeCord se disponível
        if (plugin.getServer().getPluginManager().isPluginEnabled("BungeeCord") && sender instanceof Player) {
            sendBungeeStaffMessage((Player) sender, bungeeFormattedMessage);
        }

        // Confirmar envio para o remetente
        if (staffCount > 1) {
            sender.sendMessage(ColorUtil.translate("&7Mensagem enviada para &a" + (staffCount - 1) + " &7staff members."));
        } else {
            sender.sendMessage(ColorUtil.translate("&cNenhum outro staff member online!"));
        }

        // Log da mensagem
        plugin.getLogger().info("[STAFF CHAT] " + senderName + ": " + message);
    }

    private void sendBungeeStaffMessage(Player sender, String message) {
        try {
            // Implementar envio via BungeeCord usando o BungeeHook
            // Por enquanto apenas um placeholder

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao enviar mensagem staff via BungeeCord: " + e.getMessage());
        }
    }

    private String getServerName() {
        // Tentar obter nome do servidor via configuração
        String serverName = plugin.getConfigManager().getConfig("config.yml")
                .getString("server-name");

        if (serverName == null || serverName.isEmpty()) {
            serverName = "Lobby";
        }

        return serverName;
    }

    public boolean isInStaffChatMode(Player player) {
        return staffChatToggle.getOrDefault(player.getUniqueId(), false);
    }

    public void handleChatMessage(Player player, String message) {
        if (isInStaffChatMode(player)) {
            // Interceptar mensagem do chat normal e enviar para staff chat
            sendStaffMessage(player, message);
        }
    }

    public void removePlayer(Player player) {
        UUID playerId = player.getUniqueId();
        staffChatToggle.remove(playerId);
        lastMessage.remove(playerId);
    }

    public int getStaffChatUsers() {
        return (int) staffChatToggle.values().stream().filter(Boolean::booleanValue).count();
    }

    public void broadcastStaffMessage(String message) {
        String format = "&7[&c&lSISTEMA&7] &f" + message;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("lionlobby.command.staffchat")) {
                player.sendMessage(ColorUtil.translate(format));
                SoundUtil.playSuccessSound(player);
            }
        }

        Bukkit.getConsoleSender().sendMessage(ColorUtil.translate(format));
        plugin.getLogger().info("[STAFF BROADCAST] " + message);
    }

    // Comandos especiais para admins
    public void handleSpecialCommands(CommandSender sender, String[] args) {
        if (!sender.hasPermission("lionlobby.admin")) return;

        if (args.length >= 2) {
            String subCommand = args[0].toLowerCase();

            switch (subCommand) {
                case "announce":
                case "broadcast":
                    StringBuilder announcement = new StringBuilder();
                    for (int i = 1; i < args.length; i++) {
                        announcement.append(args[i]).append(" ");
                    }
                    broadcastStaffMessage(announcement.toString().trim());
                    break;

                case "clear":
                    clearStaffChat();
                    sender.sendMessage(ColorUtil.translate("&aHistórico do staff chat limpo!"));
                    break;

                case "status":
                    showStaffChatStatus(sender);
                    break;
            }
        }
    }

    private void clearStaffChat() {
        // Enviar mensagens em branco para limpar o chat
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("lionlobby.command.staffchat")) {
                for (int i = 0; i < 20; i++) {
                    player.sendMessage("");
                }
                player.sendMessage(ColorUtil.translate("&7&m----------&r &c&lSTAFF CHAT LIMPO &7&m----------"));
            }
        }
    }

    private void showStaffChatStatus(CommandSender sender) {
        int totalStaff = 0;
        int staffChatActive = 0;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("lionlobby.command.staffchat")) {
                totalStaff++;
                if (isInStaffChatMode(player)) {
                    staffChatActive++;
                }
            }
        }

        sender.sendMessage(ColorUtil.translate("&7&m----------&r &c&lSTAFF CHAT STATUS &7&m----------"));
        sender.sendMessage(ColorUtil.translate("&7Staff Online: &a" + totalStaff));
        sender.sendMessage(ColorUtil.translate("&7Em modo SC: &e" + staffChatActive));
        sender.sendMessage(ColorUtil.translate("&7Servidor: &b" + getServerName()));
        sender.sendMessage(ColorUtil.translate("&7&m----------------------------------------"));
    }
}