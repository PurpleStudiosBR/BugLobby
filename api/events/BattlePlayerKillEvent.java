package br.com.matrixdev.lionlobby.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import java.util.UUID;

public class BattlePlayerKillEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player killer;
    private final Player victim;
    private final UUID battleId;
    private final String weapon;

    public BattlePlayerKillEvent(Player killer, Player victim, UUID battleId, String weapon) {
        this.killer = killer;
        this.victim = victim;
        this.battleId = battleId;
        this.weapon = weapon;
    }

    public Player getKiller() { return killer; }
    public Player getVictim() { return victim; }
    public UUID getBattleId() { return battleId; }
    public String getWeapon() { return weapon; }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}