package br.com.matrixdev.lionlobby.utils;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import java.lang.reflect.Method;

public class SoundUtil {

    private static int version = getServerVersion();

    public static void playJoinSound(Player player) {
        try {
            if (version >= 9) {
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
            } else {
                player.playSound(player.getLocation(), Sound.valueOf("LEVEL_UP"), 1.0f, 1.0f);
            }
        } catch (Exception e) {
            // Fallback silencioso
        }
    }

    public static void playMenuOpenSound(Player player) {
        try {
            if (version >= 9) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.0f);
            } else {
                player.playSound(player.getLocation(), Sound.valueOf("CLICK"), 0.5f, 1.0f);
            }
        } catch (Exception e) {
            // Fallback silencioso
        }
    }

    public static void playServerConnectSound(Player player) {
        try {
            if (version >= 9) {
                player.playSound(player.getLocation(), Sound.ENTITY_ENDERMEN_TELEPORT, 1.0f, 1.0f);
            } else {
                player.playSound(player.getLocation(), Sound.valueOf("ENDERMAN_TELEPORT"), 1.0f, 1.0f);
            }
        } catch (Exception e) {
            // Fallback silencioso
        }
    }

    public static void playSuccessSound(Player player) {
        try {
            if (version >= 9) {
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
            } else {
                player.playSound(player.getLocation(), Sound.valueOf("ORB_PICKUP"), 1.0f, 1.0f);
            }
        } catch (Exception e) {
            // Fallback silencioso
        }
    }

    public static void playErrorSound(Player player) {
        try {
            if (version >= 9) {
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            } else {
                player.playSound(player.getLocation(), Sound.valueOf("VILLAGER_NO"), 1.0f, 1.0f);
            }
        } catch (Exception e) {
            // Fallback silencioso
        }
    }

    public static void playBattleStartSound(Player player) {
        try {
            if (version >= 11) {
                player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.7f, 1.5f);
            } else if (version >= 9) {
                player.playSound(player.getLocation(), Sound.ENTITY_ENDERDRAGON_GROWL, 0.7f, 1.5f);
            } else {
                player.playSound(player.getLocation(), Sound.valueOf("ENDERDRAGON_GROWL"), 0.7f, 1.5f);
            }
        } catch (Exception e) {
            // Fallback silencioso
        }
    }

    public static void sendActionBar(Player player, String message) {
        try {
            if (version >= 11) {
                // Use Spigot API for 1.11+
                player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                        new net.md_5.bungee.api.chat.TextComponent(message));
            } else {
                // Use reflection for older versions
                Object chatComponent = createChatComponent(message);
                Object packet = createActionBarPacket(chatComponent);
                sendPacket(player, packet);
            }
        } catch (Exception e) {
            // Fallback to chat message
            player.sendMessage(message);
        }
    }

    private static Object createChatComponent(String message) throws Exception {
        Class<?> chatComponentTextClass = Class.forName("net.minecraft.server." + getServerVersion() + ".ChatComponentText");
        return chatComponentTextClass.getConstructor(String.class).newInstance(message);
    }

    private static Object createActionBarPacket(Object chatComponent) throws Exception {
        String versionString = org.bukkit.Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
        Class<?> packetClass = Class.forName("net.minecraft.server." + versionString + ".PacketPlayOutChat");

        if (version >= 8) {
            return packetClass.getConstructor(
                    Class.forName("net.minecraft.server." + versionString + ".IChatBaseComponent"),
                    byte.class
            ).newInstance(chatComponent, (byte) 2);
        } else {
            return packetClass.getConstructor(
                    Class.forName("net.minecraft.server." + versionString + ".IChatBaseComponent"),
                    boolean.class
            ).newInstance(chatComponent, true);
        }
    }

    private static void sendPacket(Player player, Object packet) throws Exception {
        Object handle = player.getClass().getMethod("getHandle").invoke(player);
        Object playerConnection = handle.getClass().getField("playerConnection").get(handle);
        Method sendPacket = playerConnection.getClass().getMethod("sendPacket",
                Class.forName("net.minecraft.server." + getServerVersionString() + ".Packet"));
        sendPacket.invoke(playerConnection, packet);
    }

    private static int getServerVersion() {
        String version = org.bukkit.Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
        String[] versionParts = version.split("_");
        return Integer.parseInt(versionParts[1]);
    }

    private static String getServerVersionString() {
        return org.bukkit.Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
    }
}