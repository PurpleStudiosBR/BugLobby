package br.com.matrixdev.lionlobby.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class PlayerJoinQueueEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final QueueType queueType;
    private boolean cancelled = false;

    public enum QueueType {
        NORMAL, VIP
    }

    public PlayerJoinQueueEvent(Player player, QueueType queueType) {
        this.player = player;
        this.queueType = queueType;
    }

    public Player getPlayer() { return player; }
    public QueueType getQueueType() { return queueType; }

    @Override
    public boolean isCancelled() { return cancelled; }
    @Override
    public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}