package br.com.matrixdev.lionlobby.tasks;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.*;
import java.util.stream.Collectors;

public class AnnouncementTask extends BukkitRunnable {

    private final LionLobby plugin;
    private final Random random = new Random();
    private int currentIndex = 0;
    private List<AnnouncementData> announcements;
    private final Map<UUID, Object> activeBossBars = new HashMap<>();

    public AnnouncementTask(LionLobby plugin) {
        this.plugin = plugin;
        loadAnnouncements();
    }

    private void loadAnnouncements() {
        announcements = new ArrayList<>();

        ConfigurationSection config = plugin.getConfigManager()
                .getConfig("anuncios.yml").getConfigurationSection("messages");

        if (config == null) {
            plugin.getLogger().warning("Nenhuma configuração de anúncios encontrada");
            return;
        }

        for (String key : config.getKeys(false)) {
            ConfigurationSection announcementSection = config.getConfigurationSection(key);
            if (announcementSection != null) {
                AnnouncementData data = loadAnnouncementData(key, announcementSection);
                if (data != null) {
                    announcements.add(data);
                }
            }
        }

        plugin.getLogger().info("Carregados " + announcements.size() + " anúncios");
    }

    private AnnouncementData loadAnnouncementData(String key, ConfigurationSection config) {
        try {
            String type = config.getString("type", "chat");
            String message = config.getString("message");
            String title = config.getString("title");
            String subtitle = config.getString("subtitle");
            String color = config.getString("color", "GREEN");
            String style = config.getString("style", "SOLID");
            int duration = config.getInt("duration", 100);
            String permission = config.getString("permission");
            boolean soundEnabled = config.getBoolean("sound", false);
            String soundType = config.getString("sound_type", "success");

            return new AnnouncementData(key, type, message, title, subtitle,
                    color, style, duration, permission, soundEnabled, soundType);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao carregar anúncio " + key + ": " + e.getMessage());
            return null;
        }
    }

    @Override
    public void run() {
        if (!plugin.getConfigManager().getConfig("anuncios.yml")
                .getBoolean("announcements.enabled", true)) {
            return;
        }

        if (announcements == null || announcements.isEmpty()) {
            return;
        }

        if (Bukkit.getOnlinePlayers().isEmpty()) {
            return;
        }

        AnnouncementData announcement = getNextAnnouncement();
        if (announcement != null) {
            sendAnnouncement(announcement);
        }
    }

    private AnnouncementData getNextAnnouncement() {
        boolean randomOrder = plugin.getConfigManager().getConfig("anuncios.yml")
                .getBoolean("announcements.random", true);

        if (randomOrder) {
            return announcements.get(random.nextInt(announcements.size()));
        } else {
            AnnouncementData announcement = announcements.get(currentIndex % announcements.size());
            currentIndex++;
            return announcement;
        }
    }

    private void sendAnnouncement(AnnouncementData announcement) {
        Collection<? extends Player> recipients = getRecipients(announcement);

        if (recipients.isEmpty()) {
            return;
        }

        switch (announcement.getType().toLowerCase()) {
            case "chat":
                sendChatAnnouncement(announcement, recipients);
                break;
            case "actionbar":
                sendActionBarAnnouncement(announcement, recipients);
                break;
            case "title":
                sendTitleAnnouncement(announcement, recipients);
                break;
            case "bossbar":
                sendBossBarAnnouncement(announcement, recipients);
                break;
            default:
                plugin.getLogger().warning("Tipo de anúncio desconhecido: " + announcement.getType());
                break;
        }

        // Reproduzir som se habilitado
        if (announcement.isSoundEnabled()) {
            playSoundForAnnouncement(announcement, recipients);
        }
    }

    private Collection<? extends Player> getRecipients(AnnouncementData announcement) {
        if (announcement.getPermission() == null || announcement.getPermission().isEmpty()) {
            return Bukkit.getOnlinePlayers();
        }

        return Bukkit.getOnlinePlayers().stream()
                .filter(player -> player.hasPermission(announcement.getPermission()))
                .collect(Collectors.toList());
    }

    private void sendChatAnnouncement(AnnouncementData announcement, Collection<? extends Player> recipients) {
        String prefix = plugin.getConfigManager().getConfig("messages.yml").getString("prefix", "");
        String message = processPlaceholders(announcement.getMessage());
        String fullMessage = ColorUtil.translate(prefix + message);

        for (Player player : recipients) {
            player.sendMessage(fullMessage);
        }

        // Log para console
        Bukkit.getConsoleSender().sendMessage(ColorUtil.translate("[ANÚNCIO] " + message));
    }

    private void sendActionBarAnnouncement(AnnouncementData announcement, Collection<? extends Player> recipients) {
        String message = processPlaceholders(announcement.getMessage());
        String translatedMessage = ColorUtil.translate(message);

        for (Player player : recipients) {
            SoundUtil.sendActionBar(player, translatedMessage);
        }
    }

    private void sendTitleAnnouncement(AnnouncementData announcement, Collection<? extends Player> recipients) {
        String title = processPlaceholders(announcement.getTitle());
        String subtitle = processPlaceholders(announcement.getSubtitle());

        String translatedTitle = ColorUtil.translate(title);
        String translatedSubtitle = ColorUtil.translate(subtitle);

        ConfigurationSection settings = plugin.getConfigManager().getConfig("anuncios.yml")
                .getConfigurationSection("settings.title");

        int fadeIn = settings != null ? settings.getInt("fade-in", 10) : 10;
        int stay = settings != null ? settings.getInt("stay", 40) : 40;
        int fadeOut = settings != null ? settings.getInt("fade-out", 10) : 10;

        for (Player player : recipients) {
            try {
                if (getServerVersion() >= 11) {
                    player.sendTitle(translatedTitle, translatedSubtitle, fadeIn, stay, fadeOut);
                } else {
                    sendTitleLegacy(player, translatedTitle, translatedSubtitle, fadeIn, stay, fadeOut);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Erro ao enviar title para " + player.getName() + ": " + e.getMessage());
            }
        }
    }

    private void sendBossBarAnnouncement(AnnouncementData announcement, Collection<? extends Player> recipients) {
        if (getServerVersion() < 9) {
            // BossBar não disponível em versões antigas, usar ActionBar como fallback
            sendActionBarAnnouncement(announcement, recipients);
            return;
        }

        try {
            String message = processPlaceholders(announcement.getMessage());
            String translatedMessage = ColorUtil.translate(message);

            // Usar reflection para BossBar em versões que suportam
            Object bossBar = createBossBar(translatedMessage, announcement.getColor(), announcement.getStyle());

            for (Player player : recipients) {
                addPlayerToBossBar(bossBar, player);
                // Armazenar referência para remoção posterior
                Object oldBar = activeBossBars.put(player.getUniqueId(), bossBar);
                if (oldBar != null) {
                    removePlayerFromBossBar(oldBar, player);
                }
            }

            // Remover BossBar após duração especificada
            new BukkitRunnable() {
                @Override
                public void run() {
                    for (Player player : recipients) {
                        removePlayerFromBossBar(bossBar, player);
                        activeBossBars.remove(player.getUniqueId(), bossBar);
                    }
                    removeAllFromBossBar(bossBar);
                }
            }.runTaskLater(plugin, announcement.getDuration());

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao criar BossBar, usando ActionBar: " + e.getMessage());
            sendActionBarAnnouncement(announcement, recipients);
        }
    }

    private Object createBossBar(String title, String color, String style) throws Exception {
        if (getServerVersion() >= 9) {
            try {
                Class<?> bukkitClass = Class.forName("org.bukkit.Bukkit");
                Class<?> barColorClass = Class.forName("org.bukkit.boss.BarColor");
                Class<?> barStyleClass = Class.forName("org.bukkit.boss.BarStyle");

                Object barColor = parseBarColor(color, barColorClass);
                Object barStyle = parseBarStyle(style, barStyleClass);

                java.lang.reflect.Method createBossBarMethod = bukkitClass.getMethod("createBossBar",
                        String.class, barColorClass, barStyleClass);

                return createBossBarMethod.invoke(null, title, barColor, barStyle);
            } catch (Exception e) {
                throw new Exception("BossBar não suportado nesta versão", e);
            }
        } else {
            throw new Exception("BossBar requer Minecraft 1.9+");
        }
    }

    private Object parseBarColor(String colorName, Class<?> barColorClass) {
        try {
            return Enum.valueOf((Class<Enum>) barColorClass, colorName.toUpperCase());
        } catch (Exception e) {
            return Enum.valueOf((Class<Enum>) barColorClass, "GREEN");
        }
    }

    private Object parseBarStyle(String styleName, Class<?> barStyleClass) {
        try {
            return Enum.valueOf((Class<Enum>) barStyleClass, styleName.toUpperCase());
        } catch (Exception e) {
            return Enum.valueOf((Class<Enum>) barStyleClass, "SOLID");
        }
    }

    private void addPlayerToBossBar(Object bossBar, Player player) {
        try {
            java.lang.reflect.Method addPlayerMethod = bossBar.getClass().getMethod("addPlayer", Player.class);
            addPlayerMethod.invoke(bossBar, player);
        } catch (Exception e) {
            // Ignorar erro silenciosamente
        }
    }

    private void removePlayerFromBossBar(Object bossBar, Player player) {
        try {
            java.lang.reflect.Method removePlayerMethod = bossBar.getClass().getMethod("removePlayer", Player.class);
            removePlayerMethod.invoke(bossBar, player);
        } catch (Exception e) {
            // Ignorar erro silenciosamente
        }
    }

    private void removeAllFromBossBar(Object bossBar) {
        try {
            java.lang.reflect.Method removeAllMethod = bossBar.getClass().getMethod("removeAll");
            removeAllMethod.invoke(bossBar);
        } catch (Exception e) {
            // Ignorar erro silenciosamente
        }
    }

    private void playSoundForAnnouncement(AnnouncementData announcement, Collection<? extends Player> recipients) {
        for (Player player : recipients) {
            switch (announcement.getSoundType().toLowerCase()) {
                case "success":
                    SoundUtil.playSuccessSound(player);
                    break;
                case "error":
                    SoundUtil.playErrorSound(player);
                    break;
                case "menu":
                    SoundUtil.playMenuOpenSound(player);
                    break;
                case "join":
                    SoundUtil.playJoinSound(player);
                    break;
                default:
                    SoundUtil.playSuccessSound(player);
                    break;
            }
        }
    }

    private String processPlaceholders(String text) {
        if (text == null) return "";

        // Placeholders básicos
        text = text.replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()));
        text = text.replace("{max_players}", String.valueOf(Bukkit.getMaxPlayers()));
        text = text.replace("{server_name}", Bukkit.getServerName());

        // Placeholders do plugin
        text = text.replace("{queue_size}", String.valueOf(plugin.getQueueManager().getTotalQueueSize()));
        text = text.replace("{battles_active}", String.valueOf(plugin.getBattleManager().getActiveBattlesCount()));

        // Data e hora
        if (text.contains("{time}")) {
            String time = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
            text = text.replace("{time}", time);
        }

        if (text.contains("{date}")) {
            String date = new java.text.SimpleDateFormat("dd/MM/yyyy").format(new java.util.Date());
            text = text.replace("{date}", date);
        }

        // PlaceholderAPI se disponível
        if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            try {
                Class<?> placeholderAPIClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
                java.lang.reflect.Method setPlaceholdersMethod = placeholderAPIClass.getMethod("setPlaceholders",
                        org.bukkit.OfflinePlayer.class, String.class);
                text = (String) setPlaceholdersMethod.invoke(null, null, text);
            } catch (Exception e) {
                // Ignorar se PlaceholderAPI não estiver disponível
            }
        }

        return text;
    }

    private void sendTitleLegacy(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        try {
            // Usar reflection para versões antigas
            Object titleComponent = createChatComponent(title);
            Object subtitleComponent = createChatComponent(subtitle);

            Object connection = getConnection(player);

            // Enviar title
            Object titlePacket = createTitlePacket("TITLE", titleComponent);
            sendPacket(connection, titlePacket);

            // Enviar subtitle
            Object subtitlePacket = createTitlePacket("SUBTITLE", subtitleComponent);
            sendPacket(connection, subtitlePacket);

            // Enviar times
            Object timesPacket = createTimesPacket(fadeIn, stay, fadeOut);
            sendPacket(connection, timesPacket);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao enviar title legacy: " + e.getMessage());
        }
    }

    // Métodos auxiliares para reflection
    private Object createChatComponent(String text) throws Exception {
        String versionString = getVersionString();
        Class<?> chatComponentTextClass = Class.forName("net.minecraft.server." + versionString + ".ChatComponentText");
        return chatComponentTextClass.getConstructor(String.class).newInstance(text);
    }

    private Object getConnection(Player player) throws Exception {
        Object handle = player.getClass().getMethod("getHandle").invoke(player);
        return handle.getClass().getField("playerConnection").get(handle);
    }

    private Object createTitlePacket(String action, Object component) throws Exception {
        String versionString = getVersionString();
        Class<?> packetClass = Class.forName("net.minecraft.server." + versionString + ".PacketPlayOutTitle");
        Class<?> actionClass = Class.forName("net.minecraft.server." + versionString + ".PacketPlayOutTitle$EnumTitleAction");

        Object actionEnum = Enum.valueOf((Class<Enum>) actionClass, action);

        return packetClass.getConstructor(actionClass,
                        Class.forName("net.minecraft.server." + versionString + ".IChatBaseComponent"))
                .newInstance(actionEnum, component);
    }

    private Object createTimesPacket(int fadeIn, int stay, int fadeOut) throws Exception {
        String versionString = getVersionString();
        Class<?> packetClass = Class.forName("net.minecraft.server." + versionString + ".PacketPlayOutTitle");
        Class<?> actionClass = Class.forName("net.minecraft.server." + versionString + ".PacketPlayOutTitle$EnumTitleAction");

        Object actionEnum = Enum.valueOf((Class<Enum>) actionClass, "TIMES");

        return packetClass.getConstructor(actionClass,
                        Class.forName("net.minecraft.server." + versionString + ".IChatBaseComponent"),
                        int.class, int.class, int.class)
                .newInstance(actionEnum, null, fadeIn, stay, fadeOut);
    }

    private void sendPacket(Object connection, Object packet) throws Exception {
        String versionString = getVersionString();
        java.lang.reflect.Method sendPacketMethod = connection.getClass().getMethod("sendPacket",
                Class.forName("net.minecraft.server." + versionString + ".Packet"));
        sendPacketMethod.invoke(connection, packet);
    }

    private int getServerVersion() {
        String version = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
        String[] versionParts = version.split("_");
        return Integer.parseInt(versionParts[1]);
    }

    private String getVersionString() {
        return Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
    }

    public void reloadAnnouncements() {
        loadAnnouncements();
    }

    public void clearActiveBossBars() {
        for (Object bossBar : activeBossBars.values()) {
            removeAllFromBossBar(bossBar);
        }
        activeBossBars.clear();
    }

    @Override
    public void cancel() {
        clearActiveBossBars();
        super.cancel();
    }

    // Classe para dados de anúncios
    private static class AnnouncementData {
        private final String key;
        private final String type;
        private final String message;
        private final String title;
        private final String subtitle;
        private final String color;
        private final String style;
        private final int duration;
        private final String permission;
        private final boolean soundEnabled;
        private final String soundType;

        public AnnouncementData(String key, String type, String message, String title, String subtitle,
                                String color, String style, int duration, String permission,
                                boolean soundEnabled, String soundType) {
            this.key = key;
            this.type = type;
            this.message = message;
            this.title = title;
            this.subtitle = subtitle;
            this.color = color;
            this.style = style;
            this.duration = duration;
            this.permission = permission;
            this.soundEnabled = soundEnabled;
            this.soundType = soundType;
        }

        // Getters
        public String getKey() { return key; }
        public String getType() { return type; }
        public String getMessage() { return message; }
        public String getTitle() { return title; }
        public String getSubtitle() { return subtitle; }
        public String getColor() { return color; }
        public String getStyle() { return style; }
        public int getDuration() { return duration; }
        public String getPermission() { return permission; }
        public boolean isSoundEnabled() { return soundEnabled; }
        public String getSoundType() { return soundType; }
    }
}