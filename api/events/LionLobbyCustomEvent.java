package br.com.matrixdev.lionlobby.api.events;

        import org.bukkit.entity.Player;
        import org.bukkit.event.Cancellable;
        import org.bukkit.event.Event;
        import org.bukkit.event.HandlerList;

        public class LionLobbyCustomEvent extends Event implements Cancellable {
            private static final HandlerList HANDLERS = new HandlerList();
            private final String eventName;
            private final Player player;
            private final Object data;
            private boolean cancelled = false;

            public LionLobbyCustomEvent(String eventName, Player player, Object data) {
                this.eventName = eventName;
                this.player = player;
                this.data = data;
            }

            public String getEventName() { return eventName; }
            public Player getPlayer() { return player; }
            public Object getData() { return data; }

            @Override
            public boolean isCancelled() { return cancelled; }
            @Override
            public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
            @Override
            public HandlerList getHandlers() { return HANDLERS; }
            public static HandlerList getHandlerList() { return HANDLERS; }
        }