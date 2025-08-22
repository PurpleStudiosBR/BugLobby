package br.com.matrixdev.lionlobby.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import java.util.UUID;

public class BattleEndEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player winner;
    private final Player loser;
    private final String arenaName;
    private final UUID battleId;
    private final EndReason endReason;
    private final long duration;

    public enum EndReason {
        DEATH, DISCONNECT, TIMEOUT, FORFEIT, ADMIN_STOP
    }

    public BattleEndEvent(Player winner, Player loser, String arenaName, UUID battleId, EndReason endReason, long duration) {
        this.winner = winner;
        this.loser = loser;
        this.arenaName = arenaName;
        this.battleId = battleId;
        this.endReason = endReason;
        this.duration = duration;
    }

    public Player getWinner() { return winner; }
    public Player getLoser() { return loser; }
    public String getArenaName() { return arenaName; }
    public UUID getBattleId() { return battleId; }
    public EndReason getEndReason() { return endReason; }
    public long getDuration() { return duration; }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}