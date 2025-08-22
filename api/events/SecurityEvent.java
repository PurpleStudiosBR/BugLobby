package br.com.matrixdev.lionlobby.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class SecurityEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final String eventType;
    private final Player player;
    private final String details;
    private final SecurityLevel level;

    public enum SecurityLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public SecurityEvent(String eventType, Player player, String details, SecurityLevel level) {
        this.eventType = eventType;
        this.player = player;
        this.details = details;
        this.level = level;
    }

    public String getEventType() { return eventType; }
    public Player getPlayer() { return player; }
    public String getDetails() { return details; }
    public SecurityLevel getLevel() { return level; }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}