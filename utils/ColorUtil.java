package br.com.matrixdev.lionlobby.utils;

import org.bukkit.ChatColor;
import java.util.List;
import java.util.stream.Collectors;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

public class ColorUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    public static String translate(String text) {
        if (text == null) return "";

        // Hex colors (1.16+)
        Matcher matcher = HEX_PATTERN.matcher(text);
        while (matcher.find()) {
            String hexCode = matcher.group(1);
            try {
                String replacement = net.md_5.bungee.api.ChatColor.of("#" + hexCode).toString();
                text = text.replace("&#" + hexCode, replacement);
            } catch (Exception e) {
                // Fallback for versions without hex support
                text = text.replace("&#" + hexCode, "");
            }
        }

        // Traditional color codes
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public static List<String> translate(List<String> texts) {
        return texts.stream().map(ColorUtil::translate).collect(Collectors.toList());
    }

    public static String[] translate(String[] texts) {
        String[] translated = new String[texts.length];
        for (int i = 0; i < texts.length; i++) {
            translated[i] = translate(texts[i]);
        }
        return translated;
    }

    public static String strip(String text) {
        return ChatColor.stripColor(translate(text));
    }

    public static String getProgressBar(double percentage, int length, char progressChar, char emptyChar, String progressColor, String emptyColor) {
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

        return translate(bar.toString());
    }
}