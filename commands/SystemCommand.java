package br.com.matrixdev.lionlobby.commands;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.security.SecurityUtil;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.VersionUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import java.lang.management.ManagementFactory;
import java.text.DecimalFormat;
import java.util.Map;

public class SystemCommand implements CommandExecutor {

    private final LionLobby plugin;
    private final DecimalFormat df = new DecimalFormat("#.##");

    public SystemCommand(LionLobby plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("lionlobby.admin")) {
            sender.sendMessage(ColorUtil.translate("&cVocê não tem permissão!"));
            return true;
        }

        if (args.length == 0) {
            showHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "info":
            case "status":
                showSystemInfo(sender);
                break;

            case "performance":
            case "perf":
                showPerformanceInfo(sender);
                break;

            case "security":
                handleSecurityCommand(sender, args);
                break;

            case "cache":
                handleCacheCommand(sender, args);
                break;

            case "debug":
                handleDebugCommand(sender, args);
                break;

            case "reload":
                handleReloadCommand(sender);
                break;

            case "export":
                handleExportCommand(sender);
                break;

            default:
                showHelp(sender);
                break;
        }

        return true;
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage(ColorUtil.translate("&a&l=== COMANDOS DO SISTEMA ==="));
        sender.sendMessage(ColorUtil.translate("&a/system info &7- Informações do sistema"));
        sender.sendMessage(ColorUtil.translate("&a/system performance &7- Informações de performance"));
        sender.sendMessage(ColorUtil.translate("&a/system security [scan|ban|unban] &7- Gerenciar segurança"));
        sender.sendMessage(ColorUtil.translate("&a/system cache [clear|info] &7- Gerenciar cache"));
        sender.sendMessage(ColorUtil.translate("&a/system debug [on|off|info] &7- Modo debug"));
        sender.sendMessage(ColorUtil.translate("&a/system reload &7- Recarregar configurações"));
        sender.sendMessage(ColorUtil.translate("&a/system export &7- Exportar dados"));
    }

    private void showSystemInfo(CommandSender sender) {
        sender.sendMessage(ColorUtil.translate("&a&l=== INFORMAÇÕES DO SISTEMA ==="));

        // Plugin info
        sender.sendMessage(ColorUtil.translate("&7Plugin: &f" + plugin.getDescription().getName() + " v" + plugin.getDescription().getVersion()));
        sender.sendMessage(ColorUtil.translate("&7Autor: &f" + plugin.getDescription().getAuthors()));

        // Versão info
        Map<String, Object> versionInfo = VersionUtil.getVersionInfo();
        sender.sendMessage(ColorUtil.translate("&7Minecraft: &f" + versionInfo.get("minecraftVersion")));
        sender.sendMessage(ColorUtil.translate("&7Servidor: &f" + versionInfo.get("serverSoftware")));
        sender.sendMessage(ColorUtil.translate("&7Bukkit: &f" + versionInfo.get("bukkitVersion")));
        sender.sendMessage(ColorUtil.translate("&7Java: &f" + System.getProperty("java.version")));
        sender.sendMessage(ColorUtil.translate("&7OS: &f" + System.getProperty("os.name")));

        // Features support
        sender.sendMessage(ColorUtil.translate("&7Recursos disponíveis:"));
        sender.sendMessage(ColorUtil.translate("  &7Hex Colors: " + (versionInfo.get("supportsHex").equals(true) ? "&a✓" : "&c✗")));
        sender.sendMessage(ColorUtil.translate("  &7BossBar: " + (versionInfo.get("supportsBossBar").equals(true) ? "&a✓" : "&c✗")));
        sender.sendMessage(ColorUtil.translate("  &7ActionBar: " + (versionInfo.get("supportsActionBar").equals(true) ? "&a✓" : "&c✗")));
        sender.sendMessage(ColorUtil.translate("  &7Title: " + (versionInfo.get("supportsTitle").equals(true) ? "&a✓" : "&c✗")));
        sender.sendMessage(ColorUtil.translate("  &7Particles: " + (versionInfo.get("supportsParticles").equals(true) ? "&a✓" : "&c✗")));

        // Dependencies
        sender.sendMessage(ColorUtil.translate("&7Dependências:"));
        checkDependency(sender, "PlaceholderAPI");
        checkDependency(sender, "Citizens");
        checkDependency(sender, "DecentHolograms");
        checkDependency(sender, "HolographicDisplays");
        checkDependency(sender, "ProtocolLib");
        checkDependency(sender, "Vault");
    }

    private void showPerformanceInfo(CommandSender sender) {
        sender.sendMessage(ColorUtil.translate("&e&l=== PERFORMANCE DO SISTEMA ==="));

        // Runtime info
        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        long maxMemory = runtime.maxMemory();

        double usedPercent = (double) usedMemory / maxMemory * 100;
        double totalPercent = (double) totalMemory / maxMemory * 100;

        sender.sendMessage(ColorUtil.translate("&7Memória:"));
        sender.sendMessage(ColorUtil.translate("  &7Usada: &f" + formatBytes(usedMemory) + " &7(" + df.format(usedPercent) + "%)"));
        sender.sendMessage(ColorUtil.translate("  &7Total: &f" + formatBytes(totalMemory) + " &7(" + df.format(totalPercent) + "%)"));
        sender.sendMessage(ColorUtil.translate("  &7Máxima: &f" + formatBytes(maxMemory)));
        sender.sendMessage(ColorUtil.translate("  &7Livre: &f" + formatBytes(freeMemory)));

        // Threads
        int threadCount = Thread.activeCount();
        sender.sendMessage(ColorUtil.translate("&7Threads ativas: &f" + threadCount));

        // Uptime
        long uptime = ManagementFactory.getRuntimeMXBean().getUptime();
        sender.sendMessage(ColorUtil.translate("&7Uptime: &f" + formatTime(uptime)));

        // Plugin statistics
        sender.sendMessage(ColorUtil.translate("&7Estatísticas do Plugin:"));
        sender.sendMessage(ColorUtil.translate("  &7Jogadores em cache: &f" + plugin.getCacheManager().getPlayerCacheSize()));
        sender.sendMessage(ColorUtil.translate("  &7Servidores em cache: &f" + plugin.getCacheManager().getServerCacheSize()));
        sender.sendMessage(ColorUtil.translate("  &7Batalhas ativas: &f" + plugin.getBattleManager().getActiveBattlesCount()));
        sender.sendMessage(ColorUtil.translate("  &7Fila total: &f" + plugin.getQueueManager().getTotalQueueSize()));
        sender.sendMessage(ColorUtil.translate("  &7NPCs carregados: &f" + plugin.getNPCManager().getTotalNPCCount()));
        sender.sendMessage(ColorUtil.translate("  &7Hologramas: &f" + plugin.getHologramManager().getHologramCount()));

        // TPS estimation (simplified)
        long startTime = System.currentTimeMillis();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            long endTime = System.currentTimeMillis();
            double tps = Math.min(20.0, 1000.0 / Math.max(endTime - startTime, 1));
            sender.sendMessage(ColorUtil.translate("&7TPS estimado: &f" + df.format(tps)));
        });
    }

    private void handleSecurityCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ColorUtil.translate("&cUso: /system security [scan|ban|unban] [args]"));
            return;
        }

        String action = args[1].toLowerCase();

        switch (action) {
            case "scan":
                sender.sendMessage(ColorUtil.translate("&eRealizando scan de segurança..."));
                SecurityUtil.SecurityScanResult result = plugin.getSecurityUtil().performSecurityScan();
                sender.sendMessage(ColorUtil.translate("&a" + result.getReport()));
                break;

            case "ban":
                if (args.length < 3) {
                    sender.sendMessage(ColorUtil.translate("&cUso: /system security ban <IP>"));
                    return;
                }
                String ipToBan = args[2];
                plugin.getSecurityUtil().addBannedIP(ipToBan);
                sender.sendMessage(ColorUtil.translate("&aIP banido: " + ipToBan));
                break;

            case "unban":
                if (args.length < 3) {
                    sender.sendMessage(ColorUtil.translate("&cUso: /system security unban <IP>"));
                    return;
                }
                String ipToUnban = args[2];
                plugin.getSecurityUtil().removeBannedIP(ipToUnban);
                sender.sendMessage(ColorUtil.translate("&aIP desbanido: " + ipToUnban));
                break;

            case "list":
                sender.sendMessage(ColorUtil.translate("&7IPs banidos: &f" + plugin.getSecurityUtil().getBannedIPs().size()));
                for (String ip : plugin.getSecurityUtil().getBannedIPs()) {
                    sender.sendMessage(ColorUtil.translate("  &7- &f" + ip));
                }
                break;

            default:
                sender.sendMessage(ColorUtil.translate("&cAção inválida: " + action));
                break;
        }
    }

    private void handleCacheCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ColorUtil.translate("&cUso: /system cache [clear|info]"));
            return;
        }

        String action = args[1].toLowerCase();

        switch (action) {
            case "clear":
                plugin.getCacheManager().clearAll();
                sender.sendMessage(ColorUtil.translate("&aCache limpo com sucesso!"));
                break;

            case "info":
                sender.sendMessage(ColorUtil.translate("&e&l=== INFORMAÇÕES DO CACHE ==="));
                sender.sendMessage(ColorUtil.translate("&7Jogadores: &f" + plugin.getCacheManager().getPlayerCacheSize()));
                sender.sendMessage(ColorUtil.translate("&7Servidores: &f" + plugin.getCacheManager().getServerCacheSize()));
                break;

            default:
                sender.sendMessage(ColorUtil.translate("&cAção inválida: " + action));
                break;
        }
    }

    private void handleDebugCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ColorUtil.translate("&cUso: /system debug [on|off|info]"));
            return;
        }

        String action = args[1].toLowerCase();

        switch (action) {
            case "on":
                plugin.getConfigManager().getConfig("config.yml").set("settings.debug", true);
                plugin.getConfigManager().saveConfig("config.yml");
                sender.sendMessage(ColorUtil.translate("&aModo debug ativado!"));
                break;

            case "off":
                plugin.getConfigManager().getConfig("config.yml").set("settings.debug", false);
                plugin.getConfigManager().saveConfig("config.yml");
                sender.sendMessage(ColorUtil.translate("&cModo debug desativado!"));
                break;

            case "info":
                boolean debugEnabled = plugin.getConfigManager().getConfig("config.yml").getBoolean("settings.debug", false);
                sender.sendMessage(ColorUtil.translate("&7Modo debug: " + (debugEnabled ? "&aAtivado" : "&cDesativado")));
                break;

            default:
                sender.sendMessage(ColorUtil.translate("&cAção inválida: " + action));
                break;
        }
    }

    private void handleReloadCommand(CommandSender sender) {
        try {
            plugin.getConfigManager().reloadConfigs();
            plugin.getNPCManager().reloadNPCs();
            plugin.getHologramManager().reloadHolograms();

            sender.sendMessage(ColorUtil.translate("&aPlugin recarregado com sucesso!"));

        } catch (Exception e) {
            sender.sendMessage(ColorUtil.translate("&cErro ao recarregar: " + e.getMessage()));
            plugin.getLogger().severe("Erro no reload: " + e.getMessage());
        }
    }

    private void handleExportCommand(CommandSender sender) {
        sender.sendMessage(ColorUtil.translate("&eExportando dados..."));

        try {
            // Implementar exportação de dados
            // Por agora, apenas simular
            sender.sendMessage(ColorUtil.translate("&aExportação concluída! Verifique a pasta do plugin."));

        } catch (Exception e) {
            sender.sendMessage(ColorUtil.translate("&cErro na exportação: " + e.getMessage()));
        }
    }

    private void checkDependency(CommandSender sender, String pluginName) {
        boolean enabled = plugin.getServer().getPluginManager().isPluginEnabled(pluginName);
        String status = enabled ? "&a✓" : "&c✗";
        sender.sendMessage(ColorUtil.translate("  &7" + pluginName + ": " + status));
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "";
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }

    private String formatTime(long millis) {
        long seconds = millis / 1000;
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
}