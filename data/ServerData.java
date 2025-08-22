package br.com.matrixdev.lionlobby.data;

import java.util.ArrayList;
import java.util.List;

public class ServerData {

    private String name;
    private String displayName;
    private String description;
    private int onlinePlayers;
    private int maxPlayers;
    private ServerStatus status;
    private long lastUpdate;
    private String motd;
    private String version;
    private String ip;
    private int port;
    private long responseTime; // ping em ms
    private List<String> playerList;
    private ServerType type;
    private boolean restricted;
    private String restrictionReason;
    private double tps;
    private long uptime;

    public ServerData(String name, String displayName) {
        this.name = name;
        this.displayName = displayName;
        this.description = "";
        this.onlinePlayers = 0;
        this.maxPlayers = 0;
        this.status = ServerStatus.OFFLINE;
        this.lastUpdate = System.currentTimeMillis();
        this.motd = "";
        this.version = "";
        this.ip = "";
        this.port = 25565;
        this.responseTime = -1;
        this.playerList = new ArrayList<>();
        this.type = ServerType.GAME;
        this.restricted = false;
        this.restrictionReason = "";
        this.tps = 20.0;
        this.uptime = 0;
    }

    public enum ServerStatus {
        ONLINE("&aOnline", "&a✓"),
        OFFLINE("&cOffline", "&c✗"),
        MAINTENANCE("&6Manutenção", "&6⚠"),
        BETA("&9Beta VIP", "&9β"),
        DEVELOPMENT("&7Desenvolvimento", "&7⚙"),
        STARTING("&eIniciando", "&e⟳"),
        RESTARTING("&6Reiniciando", "&6⟳"),
        WHITELISTED("&eWhitelist", "&e⊘");

        private final String displayName;
        private final String symbol;

        ServerStatus(String displayName, String symbol) {
            this.displayName = displayName;
            this.symbol = symbol;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getSymbol() {
            return symbol;
        }
    }

    public enum ServerType {
        LOBBY("Lobby"),
        GAME("Game"),
        CREATIVE("Creative"),
        SURVIVAL("Survival"),
        SKYBLOCK("SkyBlock"),
        PVP("PvP"),
        FACTIONS("Factions"),
        MINIGAMES("MiniGames"),
        EVENT("Event"),
        TEST("Test");

        private final String displayName;

        ServerType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getOnlinePlayers() { return onlinePlayers; }
    public void setOnlinePlayers(int onlinePlayers) {
        this.onlinePlayers = Math.max(0, onlinePlayers);
        this.lastUpdate = System.currentTimeMillis();
    }

    public int getMaxPlayers() { return maxPlayers; }
    public void setMaxPlayers(int maxPlayers) { this.maxPlayers = Math.max(0, maxPlayers); }

    public ServerStatus getStatus() { return status; }
    public void setStatus(ServerStatus status) {
        this.status = status;
        this.lastUpdate = System.currentTimeMillis();
    }

    public long getLastUpdate() { return lastUpdate; }
    public void setLastUpdate(long lastUpdate) { this.lastUpdate = lastUpdate; }

    public String getMotd() { return motd; }
    public void setMotd(String motd) { this.motd = motd != null ? motd : ""; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version != null ? version : ""; }

    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip != null ? ip : ""; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port > 0 ? port : 25565; }

    public long getResponseTime() { return responseTime; }
    public void setResponseTime(long responseTime) { this.responseTime = responseTime; }

    public List<String> getPlayerList() { return new ArrayList<>(playerList); }
    public void setPlayerList(List<String> playerList) {
        this.playerList = playerList != null ? new ArrayList<>(playerList) : new ArrayList<>();
    }

    public ServerType getType() { return type; }
    public void setType(ServerType type) { this.type = type; }

    public boolean isRestricted() { return restricted; }
    public void setRestricted(boolean restricted) { this.restricted = restricted; }

    public String getRestrictionReason() { return restrictionReason; }
    public void setRestrictionReason(String restrictionReason) {
        this.restrictionReason = restrictionReason != null ? restrictionReason : "";
    }

    public double getTps() { return tps; }
    public void setTps(double tps) { this.tps = Math.max(0.0, Math.min(20.0, tps)); }

    public long getUptime() { return uptime; }
    public void setUptime(long uptime) { this.uptime = Math.max(0, uptime); }

    // Utility methods
    public boolean isOnline() {
        return status == ServerStatus.ONLINE;
    }

    public boolean isAccessible() {
        return isOnline() && !restricted;
    }

    public String getStatusDisplay() {
        return status.getDisplayName();
    }

    public String getStatusSymbol() {
        return status.getSymbol();
    }

    public double getPlayerPercentage() {
        if (maxPlayers <= 0) return 0.0;
        return ((double) onlinePlayers / maxPlayers) * 100.0;
    }

    public String getPlayerRatio() {
        return onlinePlayers + "/" + maxPlayers;
    }

    public boolean isFull() {
        return maxPlayers > 0 && onlinePlayers >= maxPlayers;
    }

    public boolean isEmpty() {
        return onlinePlayers == 0;
    }

    public boolean isLowPopulation() {
        return getPlayerPercentage() < 25.0;
    }

    public boolean isHighPopulation() {
        return getPlayerPercentage() > 75.0;
    }

    public String getPingDisplay() {
        if (responseTime < 0) return "&7?ms";

        if (responseTime < 50) return "&a" + responseTime + "ms";
        else if (responseTime < 100) return "&e" + responseTime + "ms";
        else if (responseTime < 200) return "&6" + responseTime + "ms";
        else return "&c" + responseTime + "ms";
    }

    public String getTpsDisplay() {
        if (tps >= 19.0) return "&a" + String.format("%.1f", tps);
        else if (tps >= 17.0) return "&e" + String.format("%.1f", tps);
        else if (tps >= 15.0) return "&6" + String.format("%.1f", tps);
        else return "&c" + String.format("%.1f", tps);
    }

    public String getUptimeDisplay() {
        if (uptime <= 0) return "&7Desconhecido";

        long seconds = uptime / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return "&a" + days + "d " + (hours % 24) + "h";
        } else if (hours > 0) {
            return "&e" + hours + "h " + (minutes % 60) + "m";
        } else if (minutes > 0) {
            return "&6" + minutes + "m " + (seconds % 60) + "s";
        } else {
            return "&c" + seconds + "s";
        }
    }

    public boolean isStale() {
        // Considera dados obsoletos se não foram atualizados em 5 minutos
        return System.currentTimeMillis() - lastUpdate > 300000;
    }

    public void addPlayer(String playerName) {
        if (playerName != null && !playerList.contains(playerName)) {
            playerList.add(playerName);
            onlinePlayers = playerList.size();
            lastUpdate = System.currentTimeMillis();
        }
    }

    public void removePlayer(String playerName) {
        if (playerName != null && playerList.remove(playerName)) {
            onlinePlayers = playerList.size();
            lastUpdate = System.currentTimeMillis();
        }
    }

    public void clearPlayers() {
        playerList.clear();
        onlinePlayers = 0;
        lastUpdate = System.currentTimeMillis();
    }

    public boolean hasPlayer(String playerName) {
        return playerName != null && playerList.contains(playerName);
    }

    public String getFormattedPlayerList() {
        if (playerList.isEmpty()) {
            return "&7Nenhum jogador online";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < playerList.size(); i++) {
            if (i > 0) sb.append("&7, ");
            sb.append("&f").append(playerList.get(i));

            // Limitar exibição para evitar spam
            if (i >= 9) {
                int remaining = playerList.size() - 10;
                if (remaining > 0) {
                    sb.append("&7, e mais ").append(remaining).append(" jogador");
                    if (remaining > 1) sb.append("es");
                }
                break;
            }
        }

        return sb.toString();
    }

    @Override
    public String toString() {
        return "ServerData{" +
                "name='" + name + '\'' +
                ", displayName='" + displayName + '\'' +
                ", onlinePlayers=" + onlinePlayers +
                ", maxPlayers=" + maxPlayers +
                ", status=" + status +
                ", responseTime=" + responseTime +
                ", type=" + type +
                ", restricted=" + restricted +
                '}';
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        ServerData that = (ServerData) obj;
        return name.equals(that.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    // Factory methods
    public static ServerData createOfflineServer(String name, String displayName) {
        ServerData server = new ServerData(name, displayName);
        server.setStatus(ServerStatus.OFFLINE);
        return server;
    }

    public static ServerData createMaintenanceServer(String name, String displayName, String reason) {
        ServerData server = new ServerData(name, displayName);
        server.setStatus(ServerStatus.MAINTENANCE);
        server.setRestricted(true);
        server.setRestrictionReason(reason);
        return server;
    }

    public static ServerData createBetaServer(String name, String displayName) {
        ServerData server = new ServerData(name, displayName);
        server.setStatus(ServerStatus.BETA);
        server.setRestricted(true);
        server.setRestrictionReason("Acesso apenas para VIPs");
        return server;
    }
}