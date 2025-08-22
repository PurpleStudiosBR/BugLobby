package br.com.matrixdev.lionlobby.utils;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

public class VersionUtil {

    private static String version;
    private static int versionNumber;
    private static final Map<String, Material> materialCache = new HashMap<>();
    private static final Map<String, Sound> soundCache = new HashMap<>();

    static {
        version = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
        String[] versionParts = version.split("_");
        versionNumber = Integer.parseInt(versionParts[1]);

        initializeMaterialMappings();
        initializeSoundMappings();
    }

    private static void initializeMaterialMappings() {
        // Mapeamentos de materiais entre versões
        if (versionNumber >= 13) {
            // 1.13+ materials
            materialCache.put("STAINED_GLASS_PANE", Material.valueOf("RED_STAINED_GLASS_PANE"));
            materialCache.put("WOOL", Material.valueOf("WHITE_WOOL"));
            materialCache.put("INK_SACK", Material.valueOf("BLACK_DYE"));
            materialCache.put("SKULL_ITEM", Material.valueOf("PLAYER_HEAD"));
        } else {
            // Legacy materials
            try {
                materialCache.put("RED_STAINED_GLASS_PANE", Material.valueOf("STAINED_GLASS_PANE"));
                materialCache.put("WHITE_WOOL", Material.valueOf("WOOL"));
                materialCache.put("BLACK_DYE", Material.valueOf("INK_SACK"));
                materialCache.put("PLAYER_HEAD", Material.valueOf("SKULL_ITEM"));
            } catch (Exception e) {
                // Fallback to available materials
            }
        }
    }

    private static void initializeSoundMappings() {
        // Mapeamentos de sons entre versões
        if (versionNumber >= 9) {
            // 1.9+ sounds
            try {
                soundCache.put("LEVEL_UP", Sound.valueOf("ENTITY_PLAYER_LEVELUP"));
                soundCache.put("CLICK", Sound.valueOf("UI_BUTTON_CLICK"));
                soundCache.put("ENDERMAN_TELEPORT", Sound.valueOf("ENTITY_ENDERMEN_TELEPORT"));
                soundCache.put("ORB_PICKUP", Sound.valueOf("ENTITY_EXPERIENCE_ORB_PICKUP"));
                soundCache.put("VILLAGER_NO", Sound.valueOf("ENTITY_VILLAGER_NO"));
            } catch (Exception e) {
                // Fallback será tratado pelos métodos individuais
            }
        }
    }

    public static int getVersion() {
        return versionNumber;
    }

    public static String getVersionString() {
        return version;
    }

    public static boolean isVersion(int targetVersion) {
        return versionNumber == targetVersion;
    }

    public static boolean isVersionOrNewer(int targetVersion) {
        return versionNumber >= targetVersion;
    }

    public static boolean isVersionOrOlder(int targetVersion) {
        return versionNumber <= targetVersion;
    }

    public static Material getMaterial(String materialName) {
        // Tentar cache primeiro
        Material cached = materialCache.get(materialName);
        if (cached != null) {
            return cached;
        }

        // Tentar material direto
        try {
            return Material.valueOf(materialName);
        } catch (IllegalArgumentException e) {
            // Fallbacks baseados na versão
            return getMaterialFallback(materialName);
        }
    }

    private static Material getMaterialFallback(String materialName) {
        switch (materialName.toLowerCase()) {
            case "player_head":
            case "skull_item":
                return versionNumber >= 13 ? Material.valueOf("PLAYER_HEAD") : Material.valueOf("SKULL_ITEM");

            case "red_stained_glass_pane":
            case "stained_glass_pane":
                if (versionNumber >= 13) {
                    return Material.valueOf("RED_STAINED_GLASS_PANE");
                } else {
                    return Material.valueOf("STAINED_GLASS_PANE");
                }

            case "white_wool":
            case "wool":
                return versionNumber >= 13 ? Material.valueOf("WHITE_WOOL") : Material.valueOf("WOOL");

            case "grass_block":
                return versionNumber >= 13 ? Material.valueOf("GRASS_BLOCK") : Material.valueOf("GRASS");

            case "oak_planks":
                return versionNumber >= 13 ? Material.valueOf("OAK_PLANKS") : Material.valueOf("WOOD");

            default:
                return Material.STONE; // Safe fallback
        }
    }

    public static Sound getSound(String soundName) {
        // Tentar cache primeiro
        Sound cached = soundCache.get(soundName);
        if (cached != null) {
            return cached;
        }

        // Tentar som direto
        try {
            return Sound.valueOf(soundName);
        } catch (IllegalArgumentException e) {
            return getSoundFallback(soundName);
        }
    }

    private static Sound getSoundFallback(String soundName) {
        if (versionNumber >= 9) {
            switch (soundName.toLowerCase()) {
                case "level_up":
                    return Sound.valueOf("ENTITY_PLAYER_LEVELUP");
                case "click":
                    return Sound.valueOf("UI_BUTTON_CLICK");
                case "enderman_teleport":
                    return Sound.valueOf("ENTITY_ENDERMEN_TELEPORT");
                case "orb_pickup":
                    return Sound.valueOf("ENTITY_EXPERIENCE_ORB_PICKUP");
                case "villager_no":
                    return Sound.valueOf("ENTITY_VILLAGER_NO");
                default:
                    return Sound.valueOf("UI_BUTTON_CLICK");
            }
        } else {
            switch (soundName.toLowerCase()) {
                case "entity_player_levelup":
                    return Sound.valueOf("LEVEL_UP");
                case "ui_button_click":
                    return Sound.valueOf("CLICK");
                case "entity_endermen_teleport":
                    return Sound.valueOf("ENDERMAN_TELEPORT");
                case "entity_experience_orb_pickup":
                    return Sound.valueOf("ORB_PICKUP");
                case "entity_villager_no":
                    return Sound.valueOf("VILLAGER_NO");
                default:
                    return Sound.valueOf("CLICK");
            }
        }
    }

    public static void sendActionBar(Player player, String message) {
        try {
            if (versionNumber >= 11) {
                // Use Spigot API para 1.11+
                player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                        new net.md_5.bungee.api.chat.TextComponent(message));
            } else {
                // Use reflection para versões antigas
                Object chatComponent = createChatComponent(message);
                Object packet = createActionBarPacket(chatComponent);
                sendPacket(player, packet);
            }
        } catch (Exception e) {
            // Fallback para mensagem normal
            player.sendMessage(message);
        }
    }

    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        try {
            if (versionNumber >= 11) {
                // API nativa do Spigot
                player.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
            } else {
                // Reflection para versões antigas
                sendTitleLegacy(player, title, subtitle, fadeIn, stay, fadeOut);
            }
        } catch (Exception e) {
            // Fallback para ActionBar
            sendActionBar(player, title + (subtitle != null ? " - " + subtitle : ""));
        }
    }

    private static void sendTitleLegacy(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) throws Exception {
        // Title packet
        if (title != null && !title.isEmpty()) {
            Object titleComponent = createChatComponent(title);
            Object titlePacket = createTitlePacket(getTitleAction("TITLE"), titleComponent);
            sendPacket(player, titlePacket);
        }

        // Subtitle packet
        if (subtitle != null && !subtitle.isEmpty()) {
            Object subtitleComponent = createChatComponent(subtitle);
            Object subtitlePacket = createTitlePacket(getTitleAction("SUBTITLE"), subtitleComponent);
            sendPacket(player, subtitlePacket);
        }

        // Times packet
        Object timesPacket = createTimesPacket(fadeIn, stay, fadeOut);
        sendPacket(player, timesPacket);
    }

    public static Object createChatComponent(String text) throws Exception {
        Class<?> chatComponentTextClass = getNMSClass("ChatComponentText");
        return chatComponentTextClass.getConstructor(String.class).newInstance(text);
    }

    public static Object createActionBarPacket(Object chatComponent) throws Exception {
        Class<?> packetClass = getNMSClass("PacketPlayOutChat");

        if (versionNumber >= 8) {
            return packetClass.getConstructor(
                    getNMSClass("IChatBaseComponent"),
                    byte.class
            ).newInstance(chatComponent, (byte) 2);
        } else {
            return packetClass.getConstructor(
                    getNMSClass("IChatBaseComponent"),
                    boolean.class
            ).newInstance(chatComponent, true);
        }
    }

    public static Object createTitlePacket(Object action, Object component) throws Exception {
        Class<?> packetClass = getNMSClass("PacketPlayOutTitle");

        if (versionNumber >= 17) {
            return packetClass.getConstructor(
                    getNMSClass("PacketPlayOutTitle$EnumTitleAction"),
                    getNMSClass("IChatBaseComponent")
            ).newInstance(action, component);
        } else {
            return packetClass.getConstructor(
                    getNMSClass("EnumTitleAction"),
                    getNMSClass("IChatBaseComponent")
            ).newInstance(action, component);
        }
    }

    public static Object createTimesPacket(int fadeIn, int stay, int fadeOut) throws Exception {
        Class<?> packetClass = getNMSClass("PacketPlayOutTitle");

        if (versionNumber >= 17) {
            return packetClass.getConstructor(int.class, int.class, int.class)
                    .newInstance(fadeIn, stay, fadeOut);
        } else {
            Object action = getTitleAction("TIMES");
            return packetClass.getConstructor(
                    getNMSClass("EnumTitleAction"),
                    getNMSClass("IChatBaseComponent"),
                    int.class, int.class, int.class
            ).newInstance(action, null, fadeIn, stay, fadeOut);
        }
    }

    public static Object getTitleAction(String action) throws Exception {
        if (versionNumber >= 17) {
            Class<?> actionClass = getNMSClass("PacketPlayOutTitle$EnumTitleAction");
            return Enum.valueOf((Class<Enum>) actionClass, action);
        } else {
            Class<?> actionClass = getNMSClass("EnumTitleAction");
            return Enum.valueOf((Class<Enum>) actionClass, action);
        }
    }

    public static Object createTabHeaderFooterPacket(Object header, Object footer) throws Exception {
        Class<?> packetClass = getNMSClass("PacketPlayOutPlayerListHeaderFooter");
        Object packet = packetClass.newInstance();

        Field headerField = packetClass.getDeclaredField("header");
        Field footerField = packetClass.getDeclaredField("footer");

        headerField.setAccessible(true);
        footerField.setAccessible(true);

        headerField.set(packet, header);
        footerField.set(packet, footer);

        return packet;
    }

    public static Object getConnection(Player player) throws Exception {
        Object handle = player.getClass().getMethod("getHandle").invoke(player);
        Field connectionField = handle.getClass().getField("playerConnection");
        return connectionField.get(handle);
    }

    public static void sendPacket(Player player, Object packet) throws Exception {
        Object connection = getConnection(player);
        sendPacket(connection, packet);
    }

    public static void sendPacket(Object connection, Object packet) throws Exception {
        Method sendPacketMethod = connection.getClass().getMethod("sendPacket", getNMSClass("Packet"));
        sendPacketMethod.invoke(connection, packet);
    }

    public static Class<?> getNMSClass(String name) throws ClassNotFoundException {
        return Class.forName("net.minecraft.server." + version + "." + name);
    }

    public static Class<?> getCraftBukkitClass(String name) throws ClassNotFoundException {
        return Class.forName("org.bukkit.craftbukkit." + version + "." + name);
    }

    public static boolean hasClass(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static boolean hasNMSClass(String name) {
        return hasClass("net.minecraft.server." + version + "." + name);
    }

    public static boolean hasCraftBukkitClass(String name) {
        return hasClass("org.bukkit.craftbukkit." + version + "." + name);
    }

    public static String getServerSoftware() {
        String serverName = Bukkit.getName();
        String serverVersion = Bukkit.getVersion();

        if (serverName.contains("Paper")) {
            return "Paper";
        } else if (serverName.contains("Spigot")) {
            return "Spigot";
        } else if (serverName.contains("CraftBukkit")) {
            return "CraftBukkit";
        } else {
            return "Unknown (" + serverName + ")";
        }
    }

    public static boolean isPaper() {
        return Bukkit.getName().contains("Paper");
    }

    public static boolean isSpigot() {
        return Bukkit.getName().contains("Spigot");
    }

    public static String getFullVersionInfo() {
        return String.format("Minecraft %s (%s v%s) - %s",
                getMinecraftVersion(),
                getServerSoftware(),
                Bukkit.getBukkitVersion(),
                version);
    }

    public static String getMinecraftVersion() {
        String bukkitVersion = Bukkit.getBukkitVersion();
        return bukkitVersion.split("-")[0];
    }

    public static boolean supportsHex() {
        return versionNumber >= 16;
    }

    public static boolean supportsBossBar() {
        return versionNumber >= 9;
    }

    public static boolean supportsActionBar() {
        return versionNumber >= 8;
    }

    public static boolean supportsTitle() {
        return versionNumber >= 8;
    }

    public static boolean supportsParticles() {
        return versionNumber >= 9;
    }

    public static Map<String, Object> getVersionInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("version", versionNumber);
        info.put("versionString", version);
        info.put("minecraftVersion", getMinecraftVersion());
        info.put("serverSoftware", getServerSoftware());
        info.put("bukkitVersion", Bukkit.getBukkitVersion());
        info.put("supportsHex", supportsHex());
        info.put("supportsBossBar", supportsBossBar());
        info.put("supportsActionBar", supportsActionBar());
        info.put("supportsTitle", supportsTitle());
        info.put("supportsParticles", supportsParticles());
        return info;
    }
}