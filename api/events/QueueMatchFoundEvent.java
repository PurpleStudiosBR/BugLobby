package br.com.matrixdev.lionlobby.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class QueueMatchFoundEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player1;
    private final Player player2;
    private final String selectedArena;
    private boolean cancelled = false;

    public QueueMatchFoundEvent(Player player1, Player player2, String selectedArena) {
        this.player1 = player1;
        this.player2 = player2;
        this.selectedArena = selectedArena;
    }

    public Player getPlayer1() { return player1; }
    public Player getPlayer2() { return player2; }
    public String getSelectedArena() { return selectedArena; }

    @Override
    public boolean isCancelled() { return cancelled; }
    @Override
    public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}