package br.com.matrixdev.lionlobby.api;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.BattleData;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.data.ServerData;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * API pública do LionLobby para integração com outros plugins
 *
 * @author matrixdev
 * @version 1.0.0
 */
public class LionLobbyAPI {

    private final LionLobby plugin;
    private static LionLobbyAPI instance;

    public LionLobbyAPI(LionLobby plugin) {
        this.plugin = plugin;
        instance = this;
    }

    /**
     * Obtém a instância da API
     * @return Instância da API
     */
    public static LionLobbyAPI getInstance() {
        return instance;
    }

    // =================== PLAYER DATA ===================

    /**
     * Obtém os dados de um jogador de forma assíncrona
     * @param uuid UUID do jogador
     * @return CompletableFuture com os dados do jogador
     */
    public CompletableFuture<PlayerData> getPlayerData(UUID uuid) {
        PlayerData cached = plugin.getCacheManager().getPlayerData(uuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }
        return plugin.getDatabaseManager().getPlayerData(uuid);
    }

    /**
     * Obtém os dados de um jogador de forma síncrona (cache apenas)
     * @param uuid UUID do jogador
     * @return Dados do jogador ou null se não estiver em cache
     */
    public PlayerData getPlayerDataSync(UUID uuid) {
        return plugin.getCacheManager().getPlayerData(uuid);
    }

    /**
     * Atualiza os dados de um jogador
     * @param uuid UUID do jogador
     * @param data Novos dados do jogador
     */
    public void updatePlayerData(UUID uuid, PlayerData data) {
        plugin.getCacheManager().setPlayerData(uuid, data);
        plugin.getDatabaseManager().savePlayerData(data);
    }

    /**
     * Salva os dados de um jogador no banco de dados
     * @param data Dados do jogador
     * @return CompletableFuture da operação
     */
    public CompletableFuture<Void> savePlayerData(PlayerData data) {
        return plugin.getDatabaseManager().savePlayerData(data);
    }

    // =================== LOBBY MANAGEMENT ===================

    /**
     * Teleporta um jogador para o spawn do lobby
     * @param player Jogador a ser teleportado
     * @return true se o teleporte foi bem-sucedido
     */
    public boolean teleportToSpawn(Player player) {
        try {
            Location spawn = plugin.getConfigManager().getSpawnLocation();
            if (spawn != null) {
                player.teleport(spawn);
                return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Obtém a localização do spawn do lobby
     * @return Localização do spawn
     */
    public Location getSpawnLocation() {
        return plugin.getConfigManager().getSpawnLocation();
    }

    /**
     * Define uma nova localização para o spawn do lobby
     * @param location Nova localização do spawn
     * @return true se foi definido com sucesso
     */
    public boolean setSpawnLocation(Location location) {
        try {
            var config = plugin.getConfigManager().getConfig("config.yml");
            config.set("spawn.world", location.getWorld().getName());
            config.set("spawn.x", location.getX());
            config.set("spawn.y", location.getY());
            config.set("spawn.z", location.getZ());
            config.set("spawn.yaw", location.getYaw());
            config.set("spawn.pitch", location.getPitch());

            plugin.getConfigManager().saveConfig("config.yml");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // =================== BATTLE SYSTEM ===================

    /**
     * Verifica se um jogador está em batalha
     * @param player Jogador a verificar
     * @return true se o jogador está em batalha
     */
    public boolean isInBattle(Player player) {
        return plugin.getBattleManager().isInBattle(player);
    }

    /**
     * Obtém a batalha de um jogador
     * @param player Jogador
     * @return Dados da batalha ou null se não estiver em batalha
     */
    public BattleData getBattle(Player player) {
        return plugin.getBattleManager().getBattle(player);
    }

    /**
     * Inicia uma batalha entre dois jogadores
     * @param player1 Primeiro jogador
     * @param player2 Segundo jogador
     * @return true se a batalha foi iniciada com sucesso
     */
    public boolean startBattle(Player player1, Player player2) {
        try {
            plugin.getBattleManager().startBattle(player1, player2);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Termina uma batalha
     * @param battleId ID da batalha
     * @param winner Jogador vencedor (null para empate)
     * @return true se a batalha foi terminada com sucesso
     */
    public boolean endBattle(UUID battleId, Player winner) {
        try {
            plugin.getBattleManager().endBattle(battleId, winner);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Obtém o número de batalhas ativas
     * @return Número de batalhas ativas
     */
    public int getActiveBattlesCount() {
        return plugin.getBattleManager().getActiveBattlesCount();
    }

    // =================== QUEUE SYSTEM ===================

    /**
     * Adiciona um jogador à fila de batalha
     * @param player Jogador a adicionar
     * @return true se foi adicionado com sucesso
     */
    public boolean addToQueue(Player player) {
        return plugin.getQueueManager().addToQueue(player);
    }

    /**
     * Remove um jogador da fila de batalha
     * @param player Jogador a remover
     * @return true se foi removido com sucesso
     */
    public boolean removeFromQueue(Player player) {
        return plugin.getQueueManager().removeFromQueue(player);
    }

    /**
     * Verifica se um jogador está na fila
     * @param player Jogador a verificar
     * @return true se o jogador está na fila
     */
    public boolean isInQueue(Player player) {
        return plugin.getQueueManager().isInQueue(player);
    }

    /**
     * Obtém a posição de um jogador na fila
     * @param player Jogador
     * @return Posição na fila (1 = primeiro)
     */
    public int getQueuePosition(Player player) {
        return plugin.getQueueManager().getQueuePosition(player);
    }

    /**
     * Obtém o tamanho total da fila
     * @return Número total de jogadores na fila
     */
    public int getQueueSize() {
        return plugin.getQueueManager().getTotalQueueSize();
    }

    /**
     * Obtém todos os jogadores na fila
     * @return Lista de jogadores na fila
     */
    public List<Player> getQueuedPlayers() {
        return plugin.getQueueManager().getQueuedPlayers();
    }

    // =================== SERVER DATA ===================

    /**
     * Obtém dados de um servidor
     * @param serverName Nome do servidor
     * @return Dados do servidor ou null se não encontrado
     */
    public ServerData getServerData(String serverName) {
        return plugin.getCacheManager().getServerData(serverName);
    }

    /**
     * Conecta um jogador a um servidor específico
     * @param player Jogador a conectar
     * @param serverName Nome do servidor
     * @return true se a conexão foi iniciada
     */
    public boolean connectToServer(Player player, String serverName) {
        try {
            // Usar BungeeHook para conectar
            // Implementação depende da integração com BungeeCord
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // =================== MESSAGING ===================

    /**
     * Envia uma mensagem personalizada para um jogador
     * @param player Jogador
     * @param messageKey Chave da mensagem no arquivo de configuração
     */
    public void sendMessage(Player player, String messageKey) {
        // Implementar usando MessageUtil quando disponível
        var config = plugin.getConfigManager().getConfig("messages.yml");
        String message = config.getString(messageKey);
        if (message != null && !message.isEmpty()) {
            player.sendMessage(message);
        }
    }

    /**
     * Envia uma mensagem personalizada com substituições
     * @param player Jogador
     * @param messageKey Chave da mensagem
     * @param replacements Pares de substituição (chave, valor)
     */
    public void sendMessage(Player player, String messageKey, String... replacements) {
        var config = plugin.getConfigManager().getConfig("messages.yml");
        String message = config.getString(messageKey);

        if (message != null && !message.isEmpty()) {
            for (int i = 0; i < replacements.length - 1; i += 2) {
                message = message.replace(replacements[i], replacements[i + 1]);
            }
            player.sendMessage(message);
        }
    }

    // =================== CACHE MANAGEMENT ===================

    /**
     * Limpa o cache de um jogador específico
     * @param uuid UUID do jogador
     */
    public void clearPlayerCache(UUID uuid) {
        plugin.getCacheManager().removePlayerData(uuid);
    }

    /**
     * Limpa todo o cache de jogadores
     */
    public void clearAllPlayerCache() {
        plugin.getCacheManager().clearPlayerCache();
    }

    /**
     * Obtém o tamanho atual do cache de jogadores
     * @return Número de jogadores em cache
     */
    public int getPlayerCacheSize() {
        return plugin.getCacheManager().getPlayerCacheSize();
    }

    // =================== PLUGIN INFO ===================

    /**
     * Obtém a versão do plugin
     * @return Versão do plugin
     */
    public String getPluginVersion() {
        return plugin.getDescription().getVersion();
    }

    /**
     * Verifica se o plugin está habilitado
     * @return true se o plugin está habilitado
     */
    public boolean isEnabled() {
        return plugin.isEnabled();
    }

    /**
     * Recarrega as configurações do plugin
     * @return true se recarregado com sucesso
     */
    public boolean reloadConfigs() {
        try {
            plugin.getConfigManager().reloadConfigs();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // =================== EVENTS ===================

    /**
     * Registra um listener de eventos da API
     * @param listener Listener a registrar
     */
    public void registerEventListener(Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    // =================== UTILITIES ===================

    /**
     * Verifica se um jogador tem uma permissão específica
     * @param player Jogador
     * @param permission Permissão a verificar
     * @return true se o jogador tem a permissão
     */
    public boolean hasPermission(Player player, String permission) {
        return player.hasPermission(permission);
    }

    /**
     * Verifica se um jogador é VIP
     * @param player Jogador
     * @return true se o jogador é VIP
     */
    public boolean isVIP(Player player) {
        return player.hasPermission("lionlobby.vip");
    }

    /**
     * Verifica se um jogador é staff
     * @param player Jogador
     * @return true se o jogador é staff
     */
    public boolean isStaff(Player player) {
        return player.hasPermission("lionlobby.staff");
    }

    /**
     * Verifica se um jogador é admin
     * @param player Jogador
     * @return true se o jogador é admin
     */
    public boolean isAdmin(Player player) {
        return player.hasPermission("lionlobby.admin");
    }
}