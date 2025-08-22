package br.com.matrixdev.lionlobby.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import java.util.UUID;

public class PlayerDataLoadEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final UUID playerId;
    private final boolean isFirstTime;

    public PlayerDataLoadEvent(Player player, UUID playerId, boolean isFirstTime) {
        this.player = player;
        this.playerId = playerId;
        this.isFirstTime = isFirstTime;
    }

    public Player getPlayer() { return player; }
    public UUID getPlayerId() { return playerId; }
    public boolean isFirstTime() { return isFirstTime; }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}