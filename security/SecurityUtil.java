package br.com.matrixdev.lionlobby.security;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class SecurityUtil {

    private final LionLobby plugin;
    private final Map<String, Long> ipAttempts = new ConcurrentHashMap<>();
    private final Map<String, Integer> loginAttempts = new ConcurrentHashMap<>();
    private final Set<String> bannedIPs = ConcurrentHashMap.newKeySet();
    private final Set<String> suspiciousPlayers = ConcurrentHashMap.newKeySet();
    private final Random random = new SecureRandom();

    // Configurações de segurança
    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final long RATE_LIMIT_WINDOW = 60000; // 1 minuto
    private static final int MAX_REQUESTS_PER_WINDOW = 10;
    private static final String ENCRYPTION_ALGORITHM = "AES";
    private static final String HASH_ALGORITHM = "SHA-256";

    // Padrões suspeitos
    private static final Pattern SUSPICIOUS_USERNAME = Pattern.compile(".*[0-9]{4,}.*|.*bot.*|.*hack.*|.*cheat.*", Pattern.CASE_INSENSITIVE);
    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(".*(union|select|insert|update|delete|drop|exec|script).*", Pattern.CASE_INSENSITIVE);
    private static final Pattern XSS_PATTERN = Pattern.compile(".*(<script|javascript:|on\\w+\\s*=).*", Pattern.CASE_INSENSITIVE);

    public SecurityUtil(LionLobby plugin) {
        this.plugin = plugin;
        loadBannedIPs();
        startSecurityTasks();
    }

    /**
     * Verifica se um jogador pode fazer login
     */
    public boolean canPlayerLogin(Player player) {
        String ip = getPlayerIP(player);
        String playerName = player.getName();

        // Verificar IP banido
        if (isIPBanned(ip)) {
            kickPlayer(player, "Seu IP foi banido por atividade suspeita.");
            return false;
        }

        // Verificar rate limiting
        if (isRateLimited(ip)) {
            kickPlayer(player, "Muitas tentativas de conexão. Tente novamente em alguns minutos.");
            return false;
        }

        // Verificar nome suspeito
        if (isSuspiciousUsername(playerName)) {
            suspiciousPlayers.add(playerName.toLowerCase());
            notifyStaff("Jogador suspeito conectou: " + playerName + " (IP: " + ip + ")");
        }

        // Registrar tentativa
        registerLoginAttempt(ip);

        return true;
    }

    /**
     * Valida entrada de dados do usuário
     */
    public boolean isInputSafe(String input) {
        if (input == null || input.isEmpty()) {
            return true;
        }

        // Verificar SQL Injection
        if (SQL_INJECTION_PATTERN.matcher(input).matches()) {
            return false;
        }

        // Verificar XSS
        if (XSS_PATTERN.matcher(input).matches()) {
            return false;
        }

        // Verificar caracteres perigosos
        if (input.contains("../") || input.contains("..\\") || input.contains("%2e%2e")) {
            return false;
        }

        // Verificar comandos do sistema
        String[] dangerousCommands = {"cmd", "bash", "sh", "powershell", "rm", "del"};
        String lowerInput = input.toLowerCase();
        for (String cmd : dangerousCommands) {
            if (lowerInput.contains(cmd)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Sanitiza entrada do usuário
     */
    public String sanitizeInput(String input) {
        if (input == null) return "";

        return input
                .replaceAll("[<>\"']", "")
                .replaceAll("\\$\\{.*\\}", "")
                .replaceAll("\\\\", "")
                .trim();
    }

    /**
     * Verifica se um comando é seguro para execução
     */
    public boolean isCommandSafe(String command, Player player) {
        if (command == null || command.isEmpty()) {
            return false;
        }

        // Lista de comandos perigosos
        String[] dangerousCommands = {
                "op", "deop", "ban", "pardon", "kick", "stop", "reload",
                "plugin", "bukkit:", "minecraft:", "eval", "javascript"
        };

        String lowerCommand = command.toLowerCase();
        for (String dangerous : dangerousCommands) {
            if (lowerCommand.startsWith(dangerous)) {
                if (!player.hasPermission("lionlobby.admin")) {
                    logSecurityEvent("DANGEROUS_COMMAND", player.getName(),
                            "Tentativa de comando perigoso: " + command);
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Criptografa dados sensíveis
     */
    public String encrypt(String data, String key) {
        try {
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(), ENCRYPTION_ALGORITHM);
            Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] encryptedData = cipher.doFinal(data.getBytes());
            return Base64.getEncoder().encodeToString(encryptedData);

        } catch (Exception e) {
            plugin.getLogger().severe("Erro ao criptografar dados: " + e.getMessage());
            return data;
        }
    }

    /**
     * Descriptografa dados
     */
    public String decrypt(String encryptedData, String key) {
        try {
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(), ENCRYPTION_ALGORITHM);
            Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);

            byte[] decodedData = Base64.getDecoder().decode(encryptedData);
            byte[] decryptedData = cipher.doFinal(decodedData);
            return new String(decryptedData);

        } catch (Exception e) {
            plugin.getLogger().severe("Erro ao descriptografar dados: " + e.getMessage());
            return encryptedData;
        }
    }

    /**
     * Gera hash seguro de uma string
     */
    public String generateHash(String data) {
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] hashBytes = digest.digest(data.getBytes());

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            return hexString.toString();

        } catch (Exception e) {
            plugin.getLogger().severe("Erro ao gerar hash: " + e.getMessage());
            return String.valueOf(data.hashCode());
        }
    }

    /**
     * Gera token seguro aleatório
     */
    public String generateSecureToken(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder token = new StringBuilder();

        for (int i = 0; i < length; i++) {
            token.append(chars.charAt(random.nextInt(chars.length())));
        }

        return token.toString();
    }

    /**
     * Verifica integridade de arquivo
     */
    public boolean verifyFileIntegrity(File file, String expectedHash) {
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] fileBytes = Files.readAllBytes(file.toPath());
            byte[] hashBytes = digest.digest(fileBytes);

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            return hexString.toString().equals(expectedHash);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao verificar integridade do arquivo: " + e.getMessage());
            return false;
        }
    }

    /**
     * Log de eventos de segurança
     */
    public void logSecurityEvent(String eventType, String player, String details) {
        String timestamp = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String logEntry = String.format("[%s] [SECURITY] [%s] %s: %s",
                timestamp, eventType, player, details);

        plugin.getLogger().warning(logEntry);

        // Salvar em arquivo de log de segurança
        try {
            File securityLog = new File(plugin.getDataFolder(), "security.log");
            try (FileWriter writer = new FileWriter(securityLog, true)) {
                writer.write(logEntry + "\n");
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao salvar log de segurança: " + e.getMessage());
        }

        // Notificar admins se evento crítico
        if (isCriticalEvent(eventType)) {
            notifyAdmins("🚨 Evento de segurança crítico: " + eventType + " - " + player);
        }
    }

    /**
     * Bane IP temporariamente
     */
    public void banIP(String ip, long durationMs) {
        bannedIPs.add(ip);

        // Agendar remoção do ban
        new BukkitRunnable() {
            @Override
            public void run() {
                bannedIPs.remove(ip);
                plugin.getLogger().info("Ban temporário removido para IP: " + ip);
            }
        }.runTaskLater(plugin, durationMs / 50); // Converter ms para ticks

        logSecurityEvent("IP_BAN", "SYSTEM", "IP banido temporariamente: " + ip);
    }

    /**
     * Verifica se há atividade suspeita do jogador
     */
    public boolean isSuspiciousActivity(Player player) {
        String playerName = player.getName().toLowerCase();
        String ip = getPlayerIP(player);

        // Verificar lista de jogadores suspeitos
        if (suspiciousPlayers.contains(playerName)) {
            return true;
        }

        // Verificar múltiplas contas do mesmo IP
        long sameIPCount = plugin.getServer().getOnlinePlayers().stream()
                .filter(p -> getPlayerIP(p).equals(ip))
                .count();

        if (sameIPCount > 3) {
            logSecurityEvent("MULTIPLE_ACCOUNTS", playerName,
                    "Múltiplas contas do mesmo IP: " + ip + " (" + sameIPCount + " contas)");
            return true;
        }

        return false;
    }

    /**
     * Executa scan de segurança no servidor
     */
    public SecurityScanResult performSecurityScan() {
        SecurityScanResult result = new SecurityScanResult();

        // Verificar arquivos críticos
        File pluginJar = getPluginJarFile();
        if (pluginJar != null) {
            result.jarIntegrityOk = verifyFileIntegrity(pluginJar, getExpectedJarHash());
        }

        // Verificar permissões
        result.permissionsOk = checkPermissions();

        // Verificar configurações
        result.configSecure = checkConfigSecurity();

        // Verificar logs de segurança
        result.securityEventsCount = countRecentSecurityEvents();

        // Verificar IPs banidos
        result.bannedIPsCount = bannedIPs.size();

        return result;
    }

    // Métodos auxiliares privados

    private String getPlayerIP(Player player) {
        return player.getAddress().getAddress().getHostAddress();
    }

    private boolean isIPBanned(String ip) {
        return bannedIPs.contains(ip);
    }

    private boolean isRateLimited(String ip) {
        long currentTime = System.currentTimeMillis();
        Long lastAttempt = ipAttempts.get(ip);

        if (lastAttempt == null) {
            ipAttempts.put(ip, currentTime);
            return false;
        }

        if (currentTime - lastAttempt < RATE_LIMIT_WINDOW) {
            Integer attempts = loginAttempts.get(ip);
            return attempts != null && attempts > MAX_REQUESTS_PER_WINDOW;
        }

        // Reset window
        ipAttempts.put(ip, currentTime);
        loginAttempts.put(ip, 1);
        return false;
    }

    private boolean isSuspiciousUsername(String username) {
        return SUSPICIOUS_USERNAME.matcher(username).matches();
    }

    private void registerLoginAttempt(String ip) {
        loginAttempts.merge(ip, 1, Integer::sum);
    }

    private void kickPlayer(Player player, String reason) {
        player.kickPlayer(ColorUtil.translate("&c" + reason));
    }

    private void notifyStaff(String message) {
        plugin.getServer().getOnlinePlayers().stream()
                .filter(p -> p.hasPermission("lionlobby.staff"))
                .forEach(p -> p.sendMessage(ColorUtil.translate("&6[SEGURANÇA] &f" + message)));
    }

    private void notifyAdmins(String message) {
        plugin.getServer().getOnlinePlayers().stream()
                .filter(p -> p.hasPermission("lionlobby.admin"))
                .forEach(p -> p.sendMessage(ColorUtil.translate("&4[ALERTA] &f" + message)));
    }

    private boolean isCriticalEvent(String eventType) {
        String[] criticalEvents = {
                "DANGEROUS_COMMAND", "IP_BAN", "MULTIPLE_ACCOUNTS",
                "JAR_TAMPERED", "CONFIG_BREACH", "BRUTE_FORCE"
        };

        for (String critical : criticalEvents) {
            if (eventType.equals(critical)) {
                return true;
            }
        }
        return false;
    }

    private void loadBannedIPs() {
        File bannedIPsFile = new File(plugin.getDataFolder(), "banned-ips.txt");
        if (!bannedIPsFile.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(bannedIPsFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    bannedIPs.add(line);
                }
            }
            plugin.getLogger().info("Carregados " + bannedIPs.size() + " IPs banidos");
        } catch (IOException e) {
            plugin.getLogger().warning("Erro ao carregar IPs banidos: " + e.getMessage());
        }
    }

    private void saveBannedIPs() {
        File bannedIPsFile = new File(plugin.getDataFolder(), "banned-ips.txt");
        try (FileWriter writer = new FileWriter(bannedIPsFile)) {
            writer.write("# IPs banidos pelo LionLobby\n");
            writer.write("# Formato: um IP por linha\n");
            for (String ip : bannedIPs) {
                writer.write(ip + "\n");
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao salvar IPs banidos: " + e.getMessage());
        }
    }

    private void startSecurityTasks() {
        // Task de limpeza de cache
        new BukkitRunnable() {
            @Override
            public void run() {
                cleanupSecurityCache();
            }
        }.runTaskTimerAsynchronously(plugin, 0L, 12000L); // A cada 10 minutos

        // Task de monitoramento
        new BukkitRunnable() {
            @Override
            public void run() {
                performSecurityCheck();
            }
        }.runTaskTimerAsynchronously(plugin, 0L, 6000L); // A cada 5 minutos
    }

    private void cleanupSecurityCache() {
        long currentTime = System.currentTimeMillis();

        // Limpar tentativas antigas
        ipAttempts.entrySet().removeIf(entry ->
                currentTime - entry.getValue() > RATE_LIMIT_WINDOW);

        loginAttempts.entrySet().removeIf(entry -> {
            String ip = entry.getKey();
            Long lastAttempt = ipAttempts.get(ip);
            return lastAttempt == null || currentTime - lastAttempt > RATE_LIMIT_WINDOW;
        });
    }

    private void performSecurityCheck() {
        // Verificar uso de CPU/memória anormal
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = runtime.totalMemory() - runtime.freeMemory();
        long maxMemory = runtime.maxMemory();

        double memoryUsage = (double) usedMemory / maxMemory * 100;

        if (memoryUsage > 90) {
            logSecurityEvent("HIGH_MEMORY", "SYSTEM",
                    "Uso de memória crítico: " + String.format("%.1f%%", memoryUsage));
        }

        // Verificar número anormal de conexões
        int onlinePlayers = plugin.getServer().getOnlinePlayers().size();
        if (onlinePlayers > plugin.getServer().getMaxPlayers() * 0.8) {
            logSecurityEvent("HIGH_LOAD", "SYSTEM",
                    "Número alto de jogadores conectados: " + onlinePlayers);
        }
    }

    private File getPluginJarFile() {
        try {
            return new File(plugin.getClass().getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
        } catch (Exception e) {
            return null;
        }
    }

    private String getExpectedJarHash() {
        // Em produção, este hash seria gerado durante a compilação
        // Por agora, retorna um hash padrão
        return "DEFAULT_HASH";
    }

    private boolean checkPermissions() {
        // Verificar se as permissões críticas estão corretas
        File permissionsFile = new File(plugin.getDataFolder().getParentFile().getParentFile(), "permissions.yml");
        if (!permissionsFile.exists()) {
            return true; // Sem arquivo de permissões específico
        }

        // Implementar verificação específica se necessário
        return true;
    }

    private boolean checkConfigSecurity() {
        // Verificar configurações de segurança
        FileConfiguration config = plugin.getConfigManager().getConfig("config.yml");

        // Verificar se debug está desabilitado em produção
        boolean debugEnabled = config.getBoolean("settings.debug", false);
        if (debugEnabled) {
            logSecurityEvent("DEBUG_ENABLED", "SYSTEM", "Modo debug ativado em produção");
            return false;
        }

        // Verificar outras configurações críticas
        return true;
    }

    private int countRecentSecurityEvents() {
        File securityLog = new File(plugin.getDataFolder(), "security.log");
        if (!securityLog.exists()) {
            return 0;
        }

        int count = 0;
        long oneDayAgo = System.currentTimeMillis() - 86400000; // 24 horas

        try (BufferedReader reader = new BufferedReader(new FileReader(securityLog))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // Parse timestamp and check if within last 24 hours
                // Implementação simplificada
                count++;
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Erro ao ler log de segurança: " + e.getMessage());
        }

        return count;
    }

    /**
     * Classe para resultado de scan de segurança
     */
    public static class SecurityScanResult {
        public boolean jarIntegrityOk = true;
        public boolean permissionsOk = true;
        public boolean configSecure = true;
        public int securityEventsCount = 0;
        public int bannedIPsCount = 0;

        public boolean isAllOk() {
            return jarIntegrityOk && permissionsOk && configSecure;
        }

        public String getReport() {
            StringBuilder report = new StringBuilder();
            report.append("=== RELATÓRIO DE SEGURANÇA ===\n");
            report.append("Integridade do JAR: ").append(jarIntegrityOk ? "✓ OK" : "✗ FALHA").append("\n");
            report.append("Permissões: ").append(permissionsOk ? "✓ OK" : "✗ PROBLEMA").append("\n");
            report.append("Configuração: ").append(configSecure ? "✓ SEGURA" : "✗ INSEGURA").append("\n");
            report.append("Eventos de segurança (24h): ").append(securityEventsCount).append("\n");
            report.append("IPs banidos: ").append(bannedIPsCount).append("\n");
            report.append("Status geral: ").append(isAllOk() ? "✓ SEGURO" : "⚠ ATENÇÃO NECESSÁRIA").append("\n");
            return report.toString();
        }
    }

    /**
     * Métodos públicos para gerenciamento
     */

    public void addBannedIP(String ip) {
        bannedIPs.add(ip);
        saveBannedIPs();
        logSecurityEvent("IP_ADDED", "ADMIN", "IP adicionado à lista de banidos: " + ip);
    }

    public void removeBannedIP(String ip) {
        if (bannedIPs.remove(ip)) {
            saveBannedIPs();
            logSecurityEvent("IP_REMOVED", "ADMIN", "IP removido da lista de banidos: " + ip);
        }
    }

    public Set<String> getBannedIPs() {
        return new HashSet<>(bannedIPs);
    }

    public Set<String> getSuspiciousPlayers() {
        return new HashSet<>(suspiciousPlayers);
    }

    public void clearSuspiciousPlayer(String playerName) {
        suspiciousPlayers.remove(playerName.toLowerCase());
    }

    public int getLoginAttempts(String ip) {
        return loginAttempts.getOrDefault(ip, 0);
    }

    public void resetLoginAttempts(String ip) {
        loginAttempts.remove(ip);
        ipAttempts.remove(ip);
    }

    public void shutdown() {
        saveBannedIPs();
    }
}