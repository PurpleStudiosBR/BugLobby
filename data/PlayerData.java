package br.com.matrixdev.lionlobby.data;

import java.util.UUID;

public class PlayerData {

    private UUID uuid;
    private String name;
    private boolean doubleJump;
    private boolean chatEnabled;
    private boolean flyEnabled;
    private boolean joinFireworks;
    private long lastLogin;
    private int totalLogins;
    private int wins;
    private int losses;
    private int kills;
    private int deaths;
    private int rating;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        this.doubleJump = true;
        this.chatEnabled = true;
        this.flyEnabled = false;
        this.joinFireworks = true;
        this.lastLogin = System.currentTimeMillis();
        this.totalLogins = 0;
        this.wins = 0;
        this.losses = 0;
        this.kills = 0;
        this.deaths = 0;
        this.rating = 1000;
    }

    // Getters and Setters
    public UUID getUuid() { return uuid; }
    public void setUuid(UUID uuid) { this.uuid = uuid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public boolean isDoubleJump() { return doubleJump; }
    public void setDoubleJump(boolean doubleJump) { this.doubleJump = doubleJump; }

    public boolean isChatEnabled() { return chatEnabled; }
    public void setChatEnabled(boolean chatEnabled) { this.chatEnabled = chatEnabled; }

    public boolean isFlyEnabled() { return flyEnabled; }
    public void setFlyEnabled(boolean flyEnabled) { this.flyEnabled = flyEnabled; }

    public boolean isJoinFireworks() { return joinFireworks; }
    public void setJoinFireworks(boolean joinFireworks) { this.joinFireworks = joinFireworks; }

    public long getLastLogin() { return lastLogin; }
    public void setLastLogin(long lastLogin) { this.lastLogin = lastLogin; }

    public int getTotalLogins() { return totalLogins; }
    public void setTotalLogins(int totalLogins) { this.totalLogins = totalLogins; }

    public int getWins() { return wins; }
    public void setWins(int wins) { this.wins = wins; }

    public int getLosses() { return losses; }
    public void setLosses(int losses) { this.losses = losses; }

    public int getKills() { return kills; }
    public void setKills(int kills) { this.kills = kills; }

    public int getDeaths() { return deaths; }
    public void setDeaths(int deaths) { this.deaths = deaths; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public double getKDR() {
        return deaths == 0 ? kills : (double) kills / deaths;
    }

    public double getWinRate() {
        int totalGames = wins + losses;
        return totalGames == 0 ? 0 : (double) wins / totalGames * 100;
    }
}