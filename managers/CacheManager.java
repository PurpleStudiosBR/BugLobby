package br.com.matrixdev.lionlobby.managers;

import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.data.ServerData;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class CacheManager {

    private final ConcurrentHashMap<UUID, PlayerData> playerCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ServerData> serverCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Object> genericCache = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    public CacheManager() {
        startCleanupTask();
    }

    public PlayerData getPlayerData(UUID uuid) {
        return playerCache.get(uuid);
    }

    public void setPlayerData(UUID uuid, PlayerData data) {
        playerCache.put(uuid, data);
    }

    public void removePlayerData(UUID uuid) {
        playerCache.remove(uuid);
    }

    public ServerData getServerData(String serverName) {
        return serverCache.get(serverName);
    }

    public void setServerData(String serverName, ServerData data) {
        serverCache.put(serverName, data);
    }

    public void cacheObject(String key, Object object, long timeoutMinutes) {
        genericCache.put(key, object);

        scheduler.schedule(() -> {
            genericCache.remove(key);
        }, timeoutMinutes, TimeUnit.MINUTES);
    }

    public Object getCachedObject(String key) {
        return genericCache.get(key);
    }

    public void clearPlayerCache() {
        playerCache.clear();
    }

    public void clearServerCache() {
        serverCache.clear();
    }

    public void clearAll() {
        playerCache.clear();
        serverCache.clear();
        genericCache.clear();
        scheduler.shutdown();
    }

    private void startCleanupTask() {
        scheduler.scheduleAtFixedRate(() -> {
            long now = System.currentTimeMillis();
            playerCache.entrySet().removeIf(entry -> {
                PlayerData data = entry.getValue();
                return (now - data.getLastLogin()) > TimeUnit.HOURS.toMillis(1);
            });
        }, 30, 30, TimeUnit.MINUTES);
    }

    public int getPlayerCacheSize() {
        return playerCache.size();
    }

    public int getServerCacheSize() {
        return serverCache.size();
    }
}