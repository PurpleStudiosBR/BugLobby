package br.com.matrixdev.lionlobby.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class PlayerPreferencesChangeEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final String preference;
    private final Object oldValue;
    private final Object newValue;

    public PlayerPreferencesChangeEvent(Player player, String preference, Object oldValue, Object newValue) {
        this.player = player;
        this.preference = preference;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    public Player getPlayer() { return player; }
    public String getPreference() { return preference; }
    public Object getOldValue() { return oldValue; }
    public Object getNewValue() { return newValue; }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}