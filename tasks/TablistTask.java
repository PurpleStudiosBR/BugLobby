package br.com.matrixdev.lionlobby.tasks;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TablistTask extends BukkitRunnable {

    private final LionLobby plugin;
    private final Map<UUID, Long> lastUpdate = new HashMap<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
    private int animationFrame = 0;

    public TablistTask(LionLobby plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        if (!plugin.getConfigManager().getConfig("config.yml")
                .getBoolean("tablist.enabled", true)) {
            return;
        }

        String rawHeader = plugin.getConfigManager().getConfig("config.yml")
                .getString("tablist.header", "");
        String rawFooter = plugin.getConfigManager().getConfig("config.yml")
                .getString("tablist.footer", "");

        for (Player player : Bukkit.getOnlinePlayers()) {
            // Verificar se precisa atualizar (evitar spam)
            UUID playerId = player.getUniqueId();
            long currentTime = System.currentTimeMillis();

            if (lastUpdate.containsKey(playerId)) {
                long timeDiff = currentTime - lastUpdate.get(playerId);
                if (timeDiff < 2000) { // Atualizar no máximo a cada 2 segundos por jogador
                    continue;
                }
            }

            String header = processPlaceholders(rawHeader, player);
            String footer = processPlaceholders(rawFooter, player);

            setHeaderFooter(player, header, footer);
            lastUpdate.put(playerId, currentTime);
        }

        animationFrame = (animationFrame + 1) % 4;
    }

    private String processPlaceholders(String text, Player player) {
        if (text == null || text.isEmpty()) return "";

        // Placeholders básicos
        text = text.replace("{player}", player.getName());
        text = text.replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()));
        text = text.replace("{max_players}", String.valueOf(Bukkit.getMaxPlayers()));
        text = text.replace("{server_name}", Bukkit.getServerName());
        text = text.replace("{time}", timeFormat.format(new Date()));
        text = text.replace("{date}", dateFormat.format(new Date()));

        // Placeholders do plugin
        text = text.replace("{queue_size}", String.valueOf(plugin.getQueueManager().getTotalQueueSize()));
        text = text.replace("{battles_active}", String.valueOf(plugin.getBattleManager().getActiveBattlesCount()));

        // Placeholders específicos do jogador
        PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());
        if (data != null) {
            text = text.replace("{player_wins}", String.valueOf(data.getWins()));
            text = text.replace("{player_losses}", String.valueOf(data.getLosses()));
            text = text.replace("{player_rating}", String.valueOf(data.getRating()));
            text = text.replace("{player_rank}", getRankName(data.getRating()));
            text = text.replace("{player_rank_color}", getRankColor(data.getRating()));
        }

        // Status do jogador
        if (plugin.getBattleManager().isInBattle(player)) {
            text = text.replace("{player_status}", "⚔ Em Batalha");
        } else if (plugin.getQueueManager().isInQueue(player)) {
            int position = plugin.getQueueManager().getQueuePosition(player);
            text = text.replace("{player_status}", "⏳ Fila #" + position);
        } else {
            text = text.replace("{player_status}", "✓ Lobby");
        }

        // Permissões
        if (player.hasPermission("lionlobby.admin")) {
            text = text.replace("{player_rank_prefix}", "&4[ADMIN] ");
        } else if (player.hasPermission("lionlobby.staff")) {
            text = text.replace("{player_rank_prefix}", "&6[MOD] ");
        } else if (player.hasPermission("lionlobby.vip")) {
            text = text.replace("{player_rank_prefix}", "&d[VIP] ");
        } else {
            text = text.replace("{player_rank_prefix}", "");
        }

        // Animação no header/footer
        text = processAnimations(text);

        // PlaceholderAPI se disponível
        if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            text = setPlaceholderAPIPlaceholders(player, text);
        }

        return ColorUtil.translate(text);
    }

    private String processAnimations(String text) {
        // Animação de pontos
        if (text.contains("{dots}")) {
            String[] dots = {".", "..", "...", ""};
            text = text.replace("{dots}", dots[animationFrame % dots.length]);
        }

        // Animação de barras
        if (text.contains("{bars}")) {
            String[] bars = {"|", "/", "-", "\\"};
            text = text.replace("{bars}", bars[animationFrame % bars.length]);
        }

        // Animação de cores
        if (text.contains("{rainbow}")) {
            String[] colors = {"&c", "&6", "&e", "&a", "&b", "&9", "&d"};
            text = text.replace("{rainbow}", colors[animationFrame % colors.length]);
        }

        return text;
    }

    private void setHeaderFooter(Player player, String header, String footer) {
        try {
            int version = getServerVersion();

            if (version >= 8) {
                // Para 1.8+
                Object headerComponent = createChatComponent(header);
                Object footerComponent = createChatComponent(footer);
                Object packet = createTabHeaderFooterPacket(headerComponent, footerComponent);
                sendPacket(player, packet);

            } else {
                // Para versões muito antigas, não fazer nada
                return;
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao definir header/footer da tablist para " +
                    player.getName() + ": " + e.getMessage());
        }
    }

    private Object createChatComponent(String text) throws Exception {
        String versionString = getVersionString();

        // Tentar usar IChatBaseComponent$ChatSerializer primeiro (1.8+)
        try {
            Class<?> chatSerializerClass = Class.forName("net.minecraft.server." + versionString + ".IChatBaseComponent$ChatSerializer");
            Method method = chatSerializerClass.getMethod("a", String.class);
            return method.invoke(null, "{\"text\":\"" + escapeJson(text) + "\"}");
        } catch (Exception e) {
            // Fallback para ChatComponentText
            Class<?> chatComponentTextClass = Class.forName("net.minecraft.server." + versionString + ".ChatComponentText");
            return chatComponentTextClass.getConstructor(String.class).newInstance(text);
        }
    }

    private Object createTabHeaderFooterPacket(Object header, Object footer) throws Exception {
        String versionString = getVersionString();

        try {
            Class<?> packetClass = Class.forName("net.minecraft.server." + versionString + ".PacketPlayOutPlayerListHeaderFooter");
            Object packet = packetClass.newInstance();

            // Definir header
            try {
                Field headerField = packetClass.getDeclaredField("header");
                headerField.setAccessible(true);
                headerField.set(packet, header);
            } catch (NoSuchFieldException e) {
                Field headerField = packetClass.getDeclaredField("a");
                headerField.setAccessible(true);
                headerField.set(packet, header);
            }

            // Definir footer
            try {
                Field footerField = packetClass.getDeclaredField("footer");
                footerField.setAccessible(true);
                footerField.set(packet, footer);
            } catch (NoSuchFieldException e) {
                Field footerField = packetClass.getDeclaredField("b");
                footerField.setAccessible(true);
                footerField.set(packet, footer);
            }

            return packet;

        } catch (Exception e) {
            // Para versões mais recentes, tentar construtor direto
            Class<?> packetClass = Class.forName("net.minecraft.server." + versionString + ".PacketPlayOutPlayerListHeaderFooter");
            try {
                Constructor<?> constructor = packetClass.getConstructor(
                        Class.forName("net.minecraft.server." + versionString + ".IChatBaseComponent"),
                        Class.forName("net.minecraft.server." + versionString + ".IChatBaseComponent")
                );
                return constructor.newInstance(header, footer);
            } catch (NoSuchMethodException ex) {
                // Usar construtor vazio e definir campos
                Object packet = packetClass.newInstance();
                Field headerField = packetClass.getDeclaredField("header");
                Field footerField = packetClass.getDeclaredField("footer");
                headerField.setAccessible(true);
                footerField.setAccessible(true);
                headerField.set(packet, header);
                footerField.set(packet, footer);
                return packet;
            }
        }
    }

    private void sendPacket(Player player, Object packet) throws Exception {
        Object handle = player.getClass().getMethod("getHandle").invoke(player);

        try {
            Field connectionField = handle.getClass().getField("playerConnection");
            Object connection = connectionField.get(handle);
            Method sendPacketMethod = connection.getClass().getMethod("sendPacket",
                    Class.forName("net.minecraft.server." + getVersionString() + ".Packet"));
            sendPacketMethod.invoke(connection, packet);
        } catch (NoSuchFieldException e) {
            // Para versões mais recentes
            Field connectionField = handle.getClass().getField("b");
            Object connection = connectionField.get(handle);
            Method sendPacketMethod = connection.getClass().getMethod("sendPacket",
                    Class.forName("net.minecraft.server." + getVersionString() + ".Packet"));
            sendPacketMethod.invoke(connection, packet);
        }
    }

    private String setPlaceholderAPIPlaceholders(Player player, String text) {
        try {
            Class<?> placeholderAPIClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            Method setPlaceholdersMethod = placeholderAPIClass.getMethod("setPlaceholders",
                    org.bukkit.OfflinePlayer.class, String.class);
            return (String) setPlaceholdersMethod.invoke(null, player, text);
        } catch (Exception e) {
            return text;
        }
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
        if (rating < 1200) return "&6";
        else if (rating < 1400) return "&7";
        else if (rating < 1600) return "&e";
        else if (rating < 1800) return "&b";
        else if (rating < 2000) return "&9";
        else if (rating < 2300) return "&d";
        else return "&4";
    }

    private int getServerVersion() {
        String version = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
        String[] versionParts = version.split("_");
        return Integer.parseInt(versionParts[1]);
    }

    private String getVersionString() {
        return Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    public void removePlayer(Player player) {
        lastUpdate.remove(player.getUniqueId());
    }

    public void clearAll() {
        lastUpdate.clear();
    }

    @Override
    public void cancel() {
        clearAll();
        super.cancel();
    }
}