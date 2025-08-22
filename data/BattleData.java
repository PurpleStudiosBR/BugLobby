package br.com.matrixdev.lionlobby.data;

import org.bukkit.entity.Player;
import java.util.UUID;

public class BattleData {

    private UUID battleId;
    private Player player1;
    private Player player2;
    private BattleStatus status;
    private BattleType type;
    private long startTime;
    private long endTime;
    private String arenaName;
    private Player winner;
    private String endReason;

    public enum BattleStatus {
        PREPARING,
        COUNTDOWN,
        ACTIVE,
        FINISHED,
        CANCELLED
    }

    public enum BattleType {
        DUEL_1V1,
        FFA,
        TOURNAMENT,
        RANKED,
        CASUAL
    }

    public BattleData(UUID battleId, Player player1, Player player2) {
        this.battleId = battleId;
        this.player1 = player1;
        this.player2 = player2;
        this.status = BattleStatus.PREPARING;
        this.type = BattleType.DUEL_1V1;
        this.startTime = System.currentTimeMillis();
        this.endTime = 0;
        this.arenaName = null;
        this.winner = null;
        this.endReason = null;
    }

    public BattleData(UUID battleId, Player player1, Player player2, BattleType type) {
        this(battleId, player1, player2);
        this.type = type;
    }

    // Getters
    public UUID getBattleId() { return battleId; }
    public Player getPlayer1() { return player1; }
    public Player getPlayer2() { return player2; }
    public BattleStatus getStatus() { return status; }
    public BattleType getType() { return type; }
    public long getStartTime() { return startTime; }
    public long getEndTime() { return endTime; }
    public String getArenaName() { return arenaName; }
    public Player getWinner() { return winner; }
    public String getEndReason() { return endReason; }

    // Setters
    public void setStatus(BattleStatus status) {
        this.status = status;
        if (status == BattleStatus.ACTIVE && startTime == 0) {
            startTime = System.currentTimeMillis();
        }
    }

    public void setType(BattleType type) { this.type = type; }
    public void setArenaName(String arenaName) { this.arenaName = arenaName; }
    public void setWinner(Player winner) {
        this.winner = winner;
        if (winner != null) {
            this.status = BattleStatus.FINISHED;
            this.endTime = System.currentTimeMillis();
        }
    }
    public void setEndReason(String endReason) { this.endReason = endReason; }

    // Utility methods
    public long getDuration() {
        if (endTime > 0) {
            return endTime - startTime;
        }
        return System.currentTimeMillis() - startTime;
    }

    public String getFormattedDuration() {
        long duration = getDuration() / 1000; // Convert to seconds
        long minutes = duration / 60;
        long seconds = duration % 60;

        if (minutes > 0) {
            return String.format("%d:%02d", minutes, seconds);
        } else {
            return String.format("%ds", seconds);
        }
    }

    public boolean hasPlayer(Player player) {
        return player1.equals(player) || player2.equals(player);
    }

    public Player getOpponent(Player player) {
        if (player1.equals(player)) {
            return player2;
        } else if (player2.equals(player)) {
            return player1;
        }
        return null;
    }

    public boolean isActive() {
        return status == BattleStatus.ACTIVE;
    }

    public boolean isFinished() {
        return status == BattleStatus.FINISHED || status == BattleStatus.CANCELLED;
    }

    public boolean isPreparing() {
        return status == BattleStatus.PREPARING || status == BattleStatus.COUNTDOWN;
    }

    public void finish(Player winner, String reason) {
        this.winner = winner;
        this.endReason = reason;
        this.status = BattleStatus.FINISHED;
        this.endTime = System.currentTimeMillis();
    }

    public void cancel(String reason) {
        this.endReason = reason;
        this.status = BattleStatus.CANCELLED;
        this.endTime = System.currentTimeMillis();
    }

    public String getStatusDisplay() {
        switch (status) {
            case PREPARING:
                return "§ePreparing";
            case COUNTDOWN:
                return "§6Starting";
            case ACTIVE:
                return "§aActive";
            case FINISHED:
                return "§2Finished";
            case CANCELLED:
                return "§cCancelled";
            default:
                return "§7Unknown";
        }
    }

    public String getTypeDisplay() {
        switch (type) {
            case DUEL_1V1:
                return "§c1v1 Duel";
            case FFA:
                return "§6FFA";
            case TOURNAMENT:
                return "§eTournament";
            case RANKED:
                return "§bRanked";
            case CASUAL:
                return "§aCasual";
            default:
                return "§7Unknown";
        }
    }

    @Override
    public String toString() {
        return "BattleData{" +
                "battleId=" + battleId +
                ", player1=" + (player1 != null ? player1.getName() : "null") +
                ", player2=" + (player2 != null ? player2.getName() : "null") +
                ", status=" + status +
                ", type=" + type +
                ", duration=" + getFormattedDuration() +
                ", arena='" + arenaName + '\'' +
                ", winner=" + (winner != null ? winner.getName() : "none") +
                '}';
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        BattleData that = (BattleData) obj;
        return battleId.equals(that.battleId);
    }

    @Override
    public int hashCode() {
        return battleId.hashCode();
    }
}