package br.com.matrixdev.lionlobby.managers;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import br.com.matrixdev.lionlobby.utils.SoundUtil;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class QueueManager {

    private final LionLobby plugin;
    private final Queue<QueueEntry> normalQueue = new ConcurrentLinkedQueue<>();
    private final Queue<QueueEntry> vipQueue = new ConcurrentLinkedQueue<>();
    private final Map<UUID, QueueEntry> playersInQueue = new ConcurrentHashMap<>();
    private final Map<UUID, Long> queueJoinTime = new ConcurrentHashMap<>();

    public QueueManager(LionLobby plugin) {
        this.plugin = plugin;
        startMatchmaking();
        startQueueUpdater();
    }

    public boolean addToQueue(Player player) {
        if (playersInQueue.containsKey(player.getUniqueId())) {
            player.sendMessage(ColorUtil.translate("&cVocê já está na fila!"));
            return false;
        }

        if (plugin.getBattleManager().isInBattle(player)) {
            player.sendMessage(ColorUtil.translate("&cVocê já está em uma batalha!"));
            return false;
        }

        QueueEntry entry = new QueueEntry(player, System.currentTimeMillis());

        if (player.hasPermission("lionlobby.queue.priority")) {
            vipQueue.offer(entry);
        } else {
            normalQueue.offer(entry);
        }

        playersInQueue.put(player.getUniqueId(), entry);
        queueJoinTime.put(player.getUniqueId(), System.currentTimeMillis());

        int position = getQueuePosition(player);
        String estimatedTime = getEstimatedWaitTime(position);

        player.sendMessage(ColorUtil.translate("&a&lFILA DE BATALHA"));
        player.sendMessage(ColorUtil.translate("&7Você entrou na fila de batalha!"));
        player.sendMessage(ColorUtil.translate("&7Posição na fila: &e#" + position));
        player.sendMessage(ColorUtil.translate("&7Tempo estimado: &e" + estimatedTime));

        SoundUtil.playSuccessSound(player);

        return true;
    }

    public boolean removeFromQueue(Player player) {
        QueueEntry entry = playersInQueue.remove(player.getUniqueId());
        if (entry == null) {
            player.sendMessage(ColorUtil.translate("&cVocê não está na fila!"));
            return false;
        }

        normalQueue.remove(entry);
        vipQueue.remove(entry);
        queueJoinTime.remove(player.getUniqueId());

        player.sendMessage(ColorUtil.translate("&cVocê saiu da fila de batalha!"));
        SoundUtil.playErrorSound(player);

        return true;
    }

    public boolean isInQueue(Player player) {
        return playersInQueue.containsKey(player.getUniqueId());
    }

    public int getQueuePosition(Player player) {
        QueueEntry playerEntry = playersInQueue.get(player.getUniqueId());
        if (playerEntry == null) return -1;

        int position = 1;

        // Contar posições na fila VIP (sempre tem prioridade)
        for (QueueEntry entry : vipQueue) {
            if (entry.equals(playerEntry)) {
                return position;
            }
            position++;
        }

        // Se não está na fila VIP, contar na fila normal
        for (QueueEntry entry : normalQueue) {
            if (entry.equals(playerEntry)) {
                return position;
            }
            position++;
        }

        return -1;
    }

    public String getEstimatedWaitTime(int position) {
        // Estimativa baseada na posição (assumindo 1 partida a cada 2 minutos)
        int estimatedMinutes = position * 2;

        if (estimatedMinutes < 1) {
            return "< 1 minuto";
        } else if (estimatedMinutes == 1) {
            return "1 minuto";
        } else if (estimatedMinutes < 60) {
            return estimatedMinutes + " minutos";
        } else {
            int hours = estimatedMinutes / 60;
            int minutes = estimatedMinutes % 60;
            return hours + "h " + minutes + "m";
        }
    }

    private void startMatchmaking() {
        new BukkitRunnable() {
            @Override
            public void run() {
                tryMatchPlayers();
            }
        }.runTaskTimer(plugin, 20L, 40L); // A cada 2 segundos
    }

    private void startQueueUpdater() {
        new BukkitRunnable() {
            @Override
            public void run() {
                updateQueueMessages();
                removeOfflinePlayers();
            }
        }.runTaskTimer(plugin, 200L, 200L); // A cada 10 segundos
    }

    private void tryMatchPlayers() {
        QueueEntry player1Entry = getNextPlayer();
        QueueEntry player2Entry = getNextPlayer();

        if (player1Entry != null && player2Entry != null) {
            Player player1 = player1Entry.getPlayer();
            Player player2 = player2Entry.getPlayer();

            // Verificar se ambos ainda estão online
            if (!player1.isOnline() || !player2.isOnline()) {
                if (!player1.isOnline()) removeFromQueue(player1);
                if (!player2.isOnline()) removeFromQueue(player2);
                return;
            }

            // Remover da fila
            playersInQueue.remove(player1.getUniqueId());
            playersInQueue.remove(player2.getUniqueId());
            queueJoinTime.remove(player1.getUniqueId());
            queueJoinTime.remove(player2.getUniqueId());

            // Notificar jogadores
            player1.sendMessage(ColorUtil.translate("&a&lPARTIDA ENCONTRADA!"));
            player1.sendMessage(ColorUtil.translate("&7Oponente: &f" + player2.getName()));
            player1.sendMessage(ColorUtil.translate("&7Preparando arena..."));

            player2.sendMessage(ColorUtil.translate("&a&lPARTIDA ENCONTRADA!"));
            player2.sendMessage(ColorUtil.translate("&7Oponente: &f" + player1.getName()));
            player2.sendMessage(ColorUtil.translate("&7Preparando arena..."));

            SoundUtil.playBattleStartSound(player1);
            SoundUtil.playBattleStartSound(player2);

            // Iniciar batalha
            plugin.getBattleManager().startBattle(player1, player2);
        }
    }

    private QueueEntry getNextPlayer() {
        // Prioridade para VIP
        QueueEntry entry = vipQueue.poll();
        if (entry == null) {
            entry = normalQueue.poll();
        }

        // Verificar se o jogador ainda está online e disponível
        if (entry != null) {
            Player player = entry.getPlayer();
            if (!player.isOnline() || plugin.getBattleManager().isInBattle(player)) {
                playersInQueue.remove(player.getUniqueId());
                queueJoinTime.remove(player.getUniqueId());
                return getNextPlayer(); // Tentar próximo jogador
            }
        }

        return entry;
    }

    private void updateQueueMessages() {
        for (Map.Entry<UUID, QueueEntry> entry : playersInQueue.entrySet()) {
            Player player = entry.getValue().getPlayer();
            if (player.isOnline()) {
                int position = getQueuePosition(player);
                long waitTime = (System.currentTimeMillis() - queueJoinTime.get(player.getUniqueId())) / 1000;

                String message = "&eFila: &f#" + position + " &7| &eAguardando: &f" + formatTime(waitTime);
                SoundUtil.sendActionBar(player, ColorUtil.translate(message));
            }
        }
    }

    private void removeOfflinePlayers() {
        List<UUID> toRemove = new ArrayList<>();

        for (Map.Entry<UUID, QueueEntry> entry : playersInQueue.entrySet()) {
            Player player = entry.getValue().getPlayer();
            if (!player.isOnline()) {
                toRemove.add(entry.getKey());
            }
        }

        for (UUID uuid : toRemove) {
            QueueEntry entry = playersInQueue.remove(uuid);
            if (entry != null) {
                normalQueue.remove(entry);
                vipQueue.remove(entry);
                queueJoinTime.remove(uuid);
            }
        }
    }

    private String formatTime(long seconds) {
        if (seconds < 60) {
            return seconds + "s";
        } else {
            long minutes = seconds / 60;
            long remainingSeconds = seconds % 60;
            return minutes + "m " + remainingSeconds + "s";
        }
    }

    public int getTotalQueueSize() {
        return normalQueue.size() + vipQueue.size();
    }

    public int getVipQueueSize() {
        return vipQueue.size();
    }

    public int getNormalQueueSize() {
        return normalQueue.size();
    }

    public List<Player> getQueuedPlayers() {
        List<Player> players = new ArrayList<>();

        // Adicionar VIPs primeiro
        for (QueueEntry entry : vipQueue) {
            players.add(entry.getPlayer());
        }

        // Adicionar jogadores normais
        for (QueueEntry entry : normalQueue) {
            players.add(entry.getPlayer());
        }

        return players;
    }

    public long getAverageWaitTime() {
        if (queueJoinTime.isEmpty()) return 0;

        long totalWaitTime = 0;
        long currentTime = System.currentTimeMillis();

        for (long joinTime : queueJoinTime.values()) {
            totalWaitTime += (currentTime - joinTime);
        }

        return totalWaitTime / queueJoinTime.size();
    }

    // Queue entry class
    private static class QueueEntry {
        private final Player player;
        private final long joinTime;

        public QueueEntry(Player player, long joinTime) {
            this.player = player;
            this.joinTime = joinTime;
        }

        public Player getPlayer() { return player; }
        public long getJoinTime() { return joinTime; }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof QueueEntry)) return false;
            QueueEntry that = (QueueEntry) obj;
            return player.getUniqueId().equals(that.player.getUniqueId());
        }

        @Override
        public int hashCode() {
            return player.getUniqueId().hashCode();
        }
    }
}