package br.com.matrixdev.lionlobby.hooks;

import br.com.matrixdev.lionlobby.LionLobby;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class PlaceholderHook extends PlaceholderExpansion {

    private final LionLobby plugin;

    public PlaceholderHook(LionLobby plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "lionlobby";
    }

    @Override
    public String getAuthor() {
        return "matrixdev";
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        // %lionlobby_player_wins%
        if (params.equals("player_wins")) {
            // Retornar vitórias do jogador
        }

        // %lionlobby_player_losses%
        if (params.equals("player_losses")) {
            // Retornar derrotas do jogador
        }

        // %lionlobby_server_online_<server>%
        if (params.startsWith("server_online_")) {
            String serverName = params.replace("server_online_", "");
            // Retornar players online do servidor
        }

        return null;
    }
}