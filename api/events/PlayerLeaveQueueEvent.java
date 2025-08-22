package br.com.matrixdev.lionlobby.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class PlayerLeaveQueueEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final LeaveReason reason;

    public enum LeaveReason {
        MANUAL, FOUND_MATCH, DISCONNECT, TIMEOUT
    }

    public PlayerLeaveQueueEvent(Player player, LeaveReason reason) {
        this.player = player;
        this.reason = reason;
    }

    public Player getPlayer() { return player; }
    public LeaveReason getReason() { return reason; }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}