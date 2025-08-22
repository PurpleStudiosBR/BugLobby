package br.com.matrixdev.lionlobby.listeners;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.BattleData;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BattleListener implements Listener {

    private final LionLobby plugin;
    private final Map<UUID, UUID> lastDamager = new HashMap<>();
    private final Map<UUID, Long> combatTime = new HashMap<>();
    private final int COMBAT_TIMEOUT = 10000; // 10 segundos

    public BattleListener(LionLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();

        if (!plugin.getBattleManager().isInBattle(victim)) {
            return;
        }

        BattleData battle = plugin.getBattleManager().getBattle(victim);
        if (battle == null || !battle.isActive()) {
            return;
        }

        Player killer = getKiller(victim);
        if (killer == null) {
            // Morte por ambiente durante batalha
            killer = battle.getOpponent(victim);
        }

        // Customizar mensagem de morte
        event.setDeathMessage(null);

        // Clear drops in battle
        event.getDrops().clear();
        event.setDroppedExp(0);

        // Anunciar morte na batalha
        announceBattleDeath(victim, killer, battle);

        // Update combat stats
        updateCombatStats(killer, victim);

        // End battle após pequeno delay
        new BukkitRunnable() {
            @Override
            public void run() {
                if (battle.isActive()) {
                    plugin.getBattleManager().endBattle(battle.getBattleId(), killer);
                }
            }
        }.runTaskLater(plugin, 5L);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Remove from queue
        if (plugin.getQueueManager().isInQueue(player)) {
            plugin.getQueueManager().removeFromQueue(player);
        }

        // Handle battle quit
        if (plugin.getBattleManager().isInBattle(player)) {
            BattleData battle = plugin.getBattleManager().getBattle(player);
            if (battle != null && battle.isActive()) {
                Player opponent = battle.getOpponent(player);

                if (opponent != null && opponent.isOnline()) {
                    opponent.sendMessage(ColorUtil.translate("&c" + player.getName() + " desconectou durante a batalha!"));
                    opponent.sendMessage(ColorUtil.translate("&aVocê venceu por desistência!"));

                    // Update stats - opponent wins, player loses
                    updateBattleStats(opponent, player, "disconnect");

                    // End battle
                    battle.finish(opponent, "Oponente desconectou");
                    plugin.getBattleManager().endBattle(battle.getBattleId(), opponent);
                }
            }
        }

        // Cleanup tracking maps
        lastDamager.remove(playerId);
        combatTime.remove(playerId);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();

        // Se o jogador estava em batalha, será teleportado pelo BattleManager
        if (plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        // Respawn normal no lobby
        new BukkitRunnable() {
            @Override
            public void run() {
                player.teleport(plugin.getConfigManager().getSpawnLocation());
            }
        }.runTaskLater(plugin, 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player) || !(event.getDamager() instanceof Player)) {
            return;
        }

        Player victim = (Player) event.getEntity();
        Player attacker = (Player) event.getDamager();

        // Apenas rastrear em batalhas
        if (!plugin.getBattleManager().isInBattle(victim) || !plugin.getBattleManager().isInBattle(attacker)) {
            return;
        }

        BattleData battle = plugin.getBattleManager().getBattle(victim);
        if (battle == null || !battle.isActive()) {
            return;
        }

        // Verificar se são oponentes
        if (!battle.hasPlayer(victim) || !battle.hasPlayer(attacker)) {
            return;
        }

        // Rastrear último atacante
        lastDamager.put(victim.getUniqueId(), attacker.getUniqueId());
        combatTime.put(victim.getUniqueId(), System.currentTimeMillis());
        combatTime.put(attacker.getUniqueId(), System.currentTimeMillis());

        // Efeitos visuais de dano
        createDamageEffects(victim, attacker, event.getFinalDamage());
    }

    @EventHandler
    public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();

        if (!plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        String command = event.getMessage().toLowerCase();

        // Bloquear comandos durante batalha
        String[] blockedCommands = {
                "/spawn", "/lobby", "/hub", "/tp", "/teleport", "/home",
                "/warp", "/fly", "/gamemode", "/god", "/heal"
        };

        for (String blocked : blockedCommands) {
            if (command.startsWith(blocked)) {
                event.setCancelled(true);
                player.sendMessage(ColorUtil.translate("&cComando bloqueado durante a batalha!"));
                return;
            }
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();

        if (plugin.getBattleManager().isInBattle(player)) {
            // Permitir drop apenas de itens específicos durante batalha
            return;
        }
    }

    @EventHandler
    public void onPlayerPickupItem(PlayerPickupItemEvent event) {
        Player player = event.getPlayer();

        if (plugin.getBattleManager().isInBattle(player)) {
            // Controlar pickup de itens durante batalha
            return;
        }
    }

    @EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();

        if (!plugin.getBattleManager().isInBattle(player)) {
            return;
        }

        BattleData battle = plugin.getBattleManager().getBattle(player);
        if (battle == null) return;

        Player opponent = battle.getOpponent(player);
        if (opponent == null || !opponent.isOnline()) return;

        // Chat durante batalha - apenas entre os participantes
        String message = event.getMessage();
        String format = ColorUtil.translate("&7[&cBATALHA&7] &f" + player.getName() + "&7: &f" + message);

        event.setCancelled(true);

        player.sendMessage(format);
        opponent.sendMessage(format);

        // Log no console
        plugin.getLogger().info("[BATTLE CHAT] " + player.getName() + ": " + message);
    }

    private Player getKiller(Player victim) {
        UUID lastAttackerId = lastDamager.get(victim.getUniqueId());

        if (lastAttackerId == null) {
            return null;
        }

        Long lastCombatTime = combatTime.get(victim.getUniqueId());
        if (lastCombatTime == null ||
                System.currentTimeMillis() - lastCombatTime > COMBAT_TIMEOUT) {
            return null;
        }

        Player killer = plugin.getServer().getPlayer(lastAttackerId);
        return killer != null && killer.isOnline() ? killer : null;
    }

    private void announceBattleDeath(Player victim, Player killer, BattleData battle) {
        if (killer != null && killer.equals(battle.getOpponent(victim))) {
            String deathMessage = ColorUtil.translate("&c" + victim.getName() + " &7foi eliminado por &a" + killer.getName() + "&7!");

            victim.sendMessage(deathMessage);
            killer.sendMessage(deathMessage);

            // Anunciar para espectadores se houver
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                if (player.hasPermission("lionlobby.see.battle.deaths") &&
                        !player.equals(victim) && !player.equals(killer)) {
                    player.sendMessage(deathMessage);
                }
            }
        }
    }

    private void updateCombatStats(Player killer, Player victim) {
        if (killer == null || victim == null) return;

        // Update killer stats
        plugin.getDatabaseManager().getPlayerData(killer.getUniqueId()).thenAccept(killerData -> {
            if (killerData != null) {
                killerData.setKills(killerData.getKills() + 1);
                plugin.getDatabaseManager().savePlayerData(killerData);
            }
        });

        // Update victim stats
        plugin.getDatabaseManager().getPlayerData(victim.getUniqueId()).thenAccept(victimData -> {
            if (victimData != null) {
                victimData.setDeaths(victimData.getDeaths() + 1);
                plugin.getDatabaseManager().savePlayerData(victimData);
            }
        });
    }

    private void updateBattleStats(Player winner, Player loser, String reason) {
        // Update winner stats
        plugin.getDatabaseManager().getPlayerData(winner.getUniqueId()).thenAccept(winnerData -> {
            if (winnerData != null) {
                winnerData.setWins(winnerData.getWins() + 1);

                // ELO rating calculation
                PlayerData loserData = plugin.getCacheManager().getPlayerData(loser.getUniqueId());
                if (loserData != null) {
                    int[] newRatings = calculateEloRating(winnerData.getRating(), loserData.getRating(), true);
                    winnerData.setRating(newRatings[0]);
                    loserData.setRating(newRatings[1]);

                    plugin.getDatabaseManager().savePlayerData(winnerData);
                    plugin.getDatabaseManager().savePlayerData(loserData);

                    // Notify players of rating changes
                    int ratingGain = newRatings[0] - winnerData.getRating();
                    int ratingLoss = loserData.getRating() - newRatings[1];

                    winner.sendMessage(ColorUtil.translate("&a+" + ratingGain + " Rating (" + newRatings[0] + ")"));
                    loser.sendMessage(ColorUtil.translate("&c-" + ratingLoss + " Rating (" + newRatings[1] + ")"));
                }
            }
        });

        // Update loser stats
        plugin.getDatabaseManager().getPlayerData(loser.getUniqueId()).thenAccept(loserData -> {
            if (loserData != null) {
                loserData.setLosses(loserData.getLosses() + 1);
                plugin.getDatabaseManager().savePlayerData(loserData);
            }
        });
    }

    private int[] calculateEloRating(int rating1, int rating2, boolean player1Won) {
        double kFactor = 32.0;
        double expectedScore1 = 1.0 / (1.0 + Math.pow(10.0, (rating2 - rating1) / 400.0));
        double expectedScore2 = 1.0 - expectedScore1;

        double actualScore1 = player1Won ? 1.0 : 0.0;
        double actualScore2 = 1.0 - actualScore1;

        int newRating1 = (int) Math.round(rating1 + kFactor * (actualScore1 - expectedScore1));
        int newRating2 = (int) Math.round(rating2 + kFactor * (actualScore2 - expectedScore2));

        // Ensure ratings don't go below 0
        newRating1 = Math.max(0, newRating1);
        newRating2 = Math.max(0, newRating2);

        return new int[]{newRating1, newRating2};
    }

    private void createDamageEffects(Player victim, Player attacker, double damage) {
        try {
            // Particles de dano
            if (getServerVersion() >= 9) {
                victim.getWorld().spawnParticle(org.bukkit.Particle.DAMAGE_INDICATOR,
                        victim.getLocation().add(0, 1, 0), (int) damage);
            }

            // Som de dano
            SoundUtil.playErrorSound(victim);

            // ActionBar com informações de combate
            String combatInfo = ColorUtil.translate("&c❤ " + String.format("%.1f", victim.getHealth()) +
                    " &7| &eDano: " + String.format("%.1f", damage));
            SoundUtil.sendActionBar(victim, combatInfo);

            String attackerInfo = ColorUtil.translate("&aDano causado: " + String.format("%.1f", damage) +
                    " &7| &eVida do oponente: " + String.format("%.1f", victim.getHealth()));
            SoundUtil.sendActionBar(attacker, attackerInfo);

        } catch (Exception e) {
            // Ignorar erros de efeitos
        }
    }

    private int getServerVersion() {
        String version = plugin.getServer().getClass().getPackage().getName().split("\\.")[3];
        String[] versionParts = version.split("_");
        return Integer.parseInt(versionParts[1]);
    }

    public void cleanup() {
        lastDamager.clear();
        combatTime.clear();
    }
}