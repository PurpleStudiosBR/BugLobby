package br.com.matrixdev.lionlobby.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class ServerDataUpdateEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final String serverName;
    private final int onlinePlayers;
    private final boolean isOnline;

    public ServerDataUpdateEvent(String serverName, int onlinePlayers, boolean isOnline) {
        this.serverName = serverName;
        this.onlinePlayers = onlinePlayers;
        this.isOnline = isOnline;
    }

    public String getServerName() { return serverName; }
    public int getOnlinePlayers() { return onlinePlayers; }
    public boolean isOnline() { return isOnline; }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}