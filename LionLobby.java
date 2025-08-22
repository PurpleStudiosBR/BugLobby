package br.com.matrixdev.lionlobby;

import br.com.matrixdev.lionlobby.api.LionLobbyAPI;
import br.com.matrixdev.lionlobby.managers.*;
import br.com.matrixdev.lionlobby.listeners.*;
import br.com.matrixdev.lionlobby.commands.*;
import br.com.matrixdev.lionlobby.tasks.*;
import br.com.matrixdev.lionlobby.hooks.*;
import br.com.matrixdev.lionlobby.security.LicenseManager;
import br.com.matrixdev.lionlobby.security.SecurityUtil;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.concurrent.CompletableFuture;

public class LionLobby extends JavaPlugin {

    private static LionLobby instance;
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private CacheManager cacheManager;
    private NPCManager npcManager;
    private HologramManager hologramManager;
    private BattleManager battleManager;
    private QueueManager queueManager;
    private LicenseManager licenseManager;
    private SecurityUtil securityUtil;
    private LionLobbyAPI api;

    @Override
    public void onEnable() {
        instance = this;

        if (!initializeLicense()) {
            getLogger().severe("Falha na verificação de licença!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        CompletableFuture.runAsync(() -> {
            loadManagers();
            registerCommands();
            registerListeners();
            registerTasks();
            setupHooks();

            getLogger().info("LionLobby v1.0.0 ativado com sucesso!");
        });
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) {
            databaseManager.closeConnection();
        }
        if (cacheManager != null) {
            cacheManager.clearAll();
        }
        if (securityUtil != null) {
            securityUtil.shutdown();
        }
        getLogger().info("LionLobby desativado!");
    }

    private boolean initializeLicense() {
        licenseManager = new LicenseManager(this);
        return licenseManager.validateLicense();
    }

    private void loadManagers() {
        configManager = new ConfigManager(this);
        databaseManager = new DatabaseManager(this);
        cacheManager = new CacheManager();
        npcManager = new NPCManager(this);
        hologramManager = new HologramManager(this);
        battleManager = new BattleManager(this);
        queueManager = new QueueManager(this);
        securityUtil = new SecurityUtil(this);
        api = new LionLobbyAPI(this);
    }

    private void registerCommands() {
        getCommand("lobby").setExecutor(new LobbyCommand(this));
        getCommand("staffchat").setExecutor(new StaffChatCommand(this));
        getCommand("preferences").setExecutor(new PreferencesCommand(this));
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerInteractListener(this), this);
        getServer().getPluginManager().registerEvents(new ProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new BattleListener(this), this);
    }

    private void registerTasks() {
        new ScoreboardTask(this).runTaskTimerAsynchronously(this, 0L, 20L);
        new TablistTask(this).runTaskTimerAsynchronously(this, 0L, 40L);
        new AnnouncementTask(this).runTaskTimerAsynchronously(this, 0L, 1200L);
    }

    private void setupHooks() {
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new PlaceholderHook(this).register();
        }
        if (getServer().getPluginManager().isPluginEnabled("Citizens")) {
            new CitizensHook(this).setup();
        }
        new BungeeHook(this).setup();
    }

    public static LionLobby getInstance() { return instance; }
    public ConfigManager getConfigManager() { return configManager; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public CacheManager getCacheManager() { return cacheManager; }
    public NPCManager getNPCManager() { return npcManager; }
    public HologramManager getHologramManager() { return hologramManager; }
    public BattleManager getBattleManager() { return battleManager; }
    public QueueManager getQueueManager() { return queueManager; }
    public SecurityUtil getSecurityUtil() { return securityUtil; }
    public LionLobbyAPI getAPI() { return api; }
}