package br.com.matrixdev.lionlobby.utils;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.PlayerData;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MessageUtil {

    private final LionLobby plugin;
    private final Map<UUID, Long> lastMessageTime = new HashMap<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");

    public MessageUtil(LionLobby plugin) {
        this.plugin = plugin;
    }

    /**
     * Envia mensagens de boas-vindas quando o jogador entra
     */
    public void sendJoinMessages(Player player) {
        FileConfiguration config = plugin.getConfigManager().getConfig("messages.yml");

        // Title
        if (config.getBoolean("join.title.enabled", true)) {
            String title = processPlaceholders(config.getString("join.title.title", ""), player);
            String subtitle = processPlaceholders(config.getString("join.title.subtitle", ""), player);

            int fadeIn = config.getInt("join.title.fade-in", 10);
            int stay = config.getInt("join.title.stay", 40);
            int fadeOut = config.getInt("join.title.fade-out", 10);

            VersionUtil.sendTitle(player, ColorUtil.translate(title), ColorUtil.translate(subtitle),
                    fadeIn, stay, fadeOut);
        }

        // ActionBar
        if (config.getBoolean("join.actionbar.enabled", true)) {
            String message = processPlaceholders(config.getString("join.actionbar.message", ""), player);

            // Enviar após um pequeno delay para não conflitar com title
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                VersionUtil.sendActionBar(player, ColorUtil.translate(message));
            }, 60L);
        }

        // Chat
        if (config.getBoolean("join.chat.enabled", false)) {
            String message = processPlaceholders(config.getString("join.chat.message", ""), player);

            // Apenas para staff se configurado
            if (config.getBoolean("join.chat.staff-only", true)) {
                sendToStaff(ColorUtil.translate(message));
            } else {
                plugin.getServer().broadcastMessage(ColorUtil.translate(message));
            }
        }
    }

    /**
     * Envia uma mensagem usando uma chave do arquivo de mensagens
     */
    public void sendMessage(Player player, String key) {
        sendMessage(player, key, new String[0]);
    }

    /**
     * Envia uma mensagem com substituições de placeholder
     */
    public void sendMessage(Player player, String key, String... replacements) {
        FileConfiguration config = plugin.getConfigManager().getConfig("messages.yml");
        String message = config.getString(key);

        if (message == null || message.isEmpty()) {
            if (plugin.getConfigManager().getConfig("config.yml").getBoolean("settings.debug", false)) {
                plugin.getLogger().warning("Mensagem não encontrada: " + key);
            }
            return;
        }

        // Processar substituições
        for (int i = 0; i < replacements.length - 1; i += 2) {
            message = message.replace(replacements[i], replacements[i + 1]);
        }

        // Processar placeholders
        message = processPlaceholders(message, player);

        // Adicionar prefixo se necessário
        String prefix = config.getString("prefix", "");
        if (!prefix.isEmpty() && !message.startsWith(prefix)) {
            message = prefix + message;
        }

        player.sendMessage(ColorUtil.translate(message));
    }

    /**
     * Obtém uma mensagem processada sem enviar
     */
    public String getMessage(String key) {
        return getMessage(key, null, new String[0]);
    }

    /**
     * Obtém uma mensagem processada com placeholders
     */
    public String getMessage(String key, Player player, String... replacements) {
        FileConfiguration config = plugin.getConfigManager().getConfig("messages.yml");
        String message = config.getString(key, "");

        if (message.isEmpty()) {
            return "";
        }

        // Processar substituições
        for (int i = 0; i < replacements.length - 1; i += 2) {
            message = message.replace(replacements[i], replacements[i + 1]);
        }

        // Processar placeholders
        if (player != null) {
            message = processPlaceholders(message, player);
        } else {
            message = processGlobalPlaceholders(message);
        }

        return ColorUtil.translate(message);
    }

    /**
     * Envia mensagem para todos os staff members online
     */
    public void sendToStaff(String message) {
        String formattedMessage = ColorUtil.translate(message);

        plugin.getServer().getOnlinePlayers().stream()
                .filter(player -> player.hasPermission("lionlobby.staff"))
                .forEach(player -> player.sendMessage(formattedMessage));

        // Log no console
        plugin.getServer().getConsoleSender().sendMessage(formattedMessage);
    }

    /**
     * Envia mensagem para todos os admins online
     */
    public void sendToAdmins(String message) {
        String formattedMessage = ColorUtil.translate(message);

        plugin.getServer().getOnlinePlayers().stream()
                .filter(player -> player.hasPermission("lionlobby.admin"))
                .forEach(player -> player.sendMessage(formattedMessage));

        plugin.getServer().getConsoleSender().sendMessage(formattedMessage);
    }

    /**
     * Broadcast com permissão específica
     */
    public void broadcastWithPermission(String message, String permission) {
        String formattedMessage = ColorUtil.translate(message);

        plugin.getServer().getOnlinePlayers().stream()
                .filter(player -> player.hasPermission(permission))
                .forEach(player -> player.sendMessage(formattedMessage));
    }

    /**
     * Envia mensagem com cooldown anti-spam
     */
    public boolean sendMessageWithCooldown(Player player, String key, long cooldownMs) {
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();

        if (lastMessageTime.containsKey(playerId)) {
            long timeDiff = currentTime - lastMessageTime.get(playerId);
            if (timeDiff < cooldownMs) {
                return false; // Ainda em cooldown
            }
        }

        sendMessage(player, key);
        lastMessageTime.put(playerId, currentTime);
        return true;
    }

    /**
     * Processa placeholders em uma mensagem
     */
    private String processPlaceholders(String message, Player player) {
        if (message == null || message.isEmpty()) return "";

        // Placeholders básicos do jogador
        message = message.replace("{player}", player.getName());
        message = message.replace("{player_display}", player.getDisplayName());
        message = message.replace("{player_uuid}", player.getUniqueId().toString());

        // Placeholders de permissão
        if (player.hasPermission("lionlobby.admin")) {
            message = message.replace("{player_rank}", "Admin");
            message = message.replace("{player_rank_color}", "&4");
        } else if (player.hasPermission("lionlobby.staff")) {
            message = message.replace("{player_rank}", "Staff");
            message = message.replace("{player_rank_color}", "&6");
        } else if (player.hasPermission("lionlobby.vip")) {
            message = message.replace("{player_rank}", "VIP");
            message = message.replace("{player_rank_color}", "&d");
        } else {
            message = message.replace("{player_rank}", "Jogador");
            message = message.replace("{player_rank_color}", "&7");
        }

        // Placeholders de dados do jogador
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data != null) {
            message = message.replace("{player_wins}", String.valueOf(data.getWins()));
            message = message.replace("{player_losses}", String.valueOf(data.getLosses()));
            message = message.replace("{player_rating}", String.valueOf(data.getRating()));
            message = message.replace("{player_kills}", String.valueOf(data.getKills()));
            message = message.replace("{player_deaths}", String.valueOf(data.getDeaths()));
            message = message.replace("{player_kdr}", String.format("%.2f", data.getKDR()));
            message = message.replace("{player_winrate}", String.format("%.1f", data.getWinRate()));
            message = message.replace("{player_total_logins}", String.valueOf(data.getTotalLogins()));
        }

        // Status do jogador
        if (plugin.getBattleManager().isInBattle(player)) {
            message = message.replace("{player_status}", "Em Batalha");
        } else if (plugin.getQueueManager().isInQueue(player)) {
            int position = plugin.getQueueManager().getQueuePosition(player);
            message = message.replace("{player_status}", "Fila #" + position);
        } else {
            message = message.replace("{player_status}", "Lobby");
        }

        // Processar placeholders globais
        message = processGlobalPlaceholders(message);

        // PlaceholderAPI se disponível
        if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            message = setPlaceholderAPIPlaceholders(player, message);
        }

        return message;
    }

    /**
     * Processa placeholders globais (sem jogador específico)
     */
    private String processGlobalPlaceholders(String message) {
        // Placeholders do servidor
        message = message.replace("{online}", String.valueOf(plugin.getServer().getOnlinePlayers().size()));
        message = message.replace("{max_players}", String.valueOf(plugin.getServer().getMaxPlayers()));
        message = message.replace("{server_name}", plugin.getServer().getName());
        message = message.replace("{server_version}", plugin.getServer().getVersion());

        // Placeholders do plugin
        message = message.replace("{queue_size}", String.valueOf(plugin.getQueueManager().getTotalQueueSize()));
        message = message.replace("{battles_active}", String.valueOf(plugin.getBattleManager().getActiveBattlesCount()));
        message = message.replace("{plugin_version}", plugin.getDescription().getVersion());

        // Data e hora
        message = message.replace("{time}", timeFormat.format(new Date()));
        message = message.replace("{date}", dateFormat.format(new Date()));
        message = message.replace("{timestamp}", String.valueOf(System.currentTimeMillis()));

        // Placeholders de sistema
        message = message.replace("{java_version}", System.getProperty("java.version"));
        message = message.replace("{os_name}", System.getProperty("os.name"));

        return message;
    }

    /**
     * Integração com PlaceholderAPI
     */
    private String setPlaceholderAPIPlaceholders(Player player, String message) {
        try {
            Class<?> placeholderAPIClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            java.lang.reflect.Method setPlaceholdersMethod = placeholderAPIClass.getMethod("setPlaceholders",
                    org.bukkit.OfflinePlayer.class, String.class);
            return (String) setPlaceholdersMethod.invoke(null, player, message);
        } catch (Exception e) {
            return message;
        }
    }

    /**
     * Cria uma barra de progresso textual
     */
    public String createProgressBar(double percentage, int length, String progressChar, String emptyChar,
                                    String progressColor, String emptyColor) {
        StringBuilder bar = new StringBuilder();
        int progressChars = (int) Math.round((percentage / 100.0) * length);

        bar.append(progressColor);
        for (int i = 0; i < progressChars; i++) {
            bar.append(progressChar);
        }

        bar.append(emptyColor);
        for (int i = progressChars; i < length; i++) {
            bar.append(emptyChar);
        }

        return ColorUtil.translate(bar.toString());
    }

    /**
     * Formata tempo em formato legível
     */
    public String formatTime(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return days + "d " + (hours % 24) + "h " + (minutes % 60) + "m";
        } else if (hours > 0) {
            return hours + "h " + (minutes % 60) + "m " + (seconds % 60) + "s";
        } else if (minutes > 0) {
            return minutes + "m " + (seconds % 60) + "s";
        } else {
            return seconds + "s";
        }
    }

    /**
     * Formata números grandes (1000 -> 1k)
     */
    public String formatNumber(long number) {
        if (number < 1000) {
            return String.valueOf(number);
        } else if (number < 1000000) {
            return String.format("%.1fk", number / 1000.0);
        } else if (number < 1000000000) {
            return String.format("%.1fM", number / 1000000.0);
        } else {
            return String.format("%.1fB", number / 1000000000.0);
        }
    }

    /**
     * Verifica se uma string contém palavras banidas
     */
    public boolean containsBannedWords(String message) {
        FileConfiguration config = plugin.getConfigManager().getConfig("config.yml");
        java.util.List<String> bannedWords = config.getStringList("chat.banned-words");

        if (bannedWords.isEmpty()) return false;

        String lowerMessage = message.toLowerCase();
        for (String word : bannedWords) {
            if (lowerMessage.contains(word.toLowerCase())) {
                return true;
            }
        }

        return false;
    }

    /**
     * Limpa cache de mensagens de um jogador
     */
    public void clearPlayerCache(UUID playerId) {
        lastMessageTime.remove(playerId);
    }

    /**
     * Limpa todo o cache de mensagens
     */
    public void clearAllCache() {
        lastMessageTime.clear();
    }
}