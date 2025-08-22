package br.com.matrixdev.lionlobby.tasks;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.PlayerData;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ScoreboardTask extends BukkitRunnable {

    private final LionLobby plugin;
    private final Map<UUID, Scoreboard> playerScoreboards = new HashMap<>();
    private int animationFrame = 0;
    private final String[] titleFrames = {
            "&a&lLION&f&lLOBBY",
            "&a&lLION&e&lLOBBY",
            "&e&lLION&f&lLOBBY",
            "&e&lLION&a&lLOBBY"
    };

    public ScoreboardTask(LionLobby plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        if (!plugin.getConfigManager().getConfig("config.yml")
                .getBoolean("scoreboard.enabled", true)) {
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            updateScoreboard(player);
        }

        animationFrame = (animationFrame + 1) % titleFrames.length;
    }

    private void updateScoreboard(Player player) {
        try {
            Scoreboard scoreboard = getOrCreateScoreboard(player);

            // Remove objective anterior se existir
            Objective oldObjective = scoreboard.getObjective("lobby");
            if (oldObjective != null) {
                oldObjective.unregister();
            }

            // Criar novo objective
            Objective objective = scoreboard.registerNewObjective("lobby", "dummy");
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            objective.setDisplayName(ColorUtil.translate(titleFrames[animationFrame]));

            // Obter dados do jogador
            PlayerData data = plugin.getCacheManager().getPlayerData(player.getUniqueId());

            // Datas e horários
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
            String date = dateFormat.format(new Date());
            String time = timeFormat.format(new Date());

            // Informações do servidor
            int onlinePlayers = Bukkit.getOnlinePlayers().size();
            int queueSize = plugin.getQueueManager().getTotalQueueSize();
            int activeBattles = plugin.getBattleManager().getActiveBattlesCount();

            // Linha de separação
            String separator = "&7&m                    ";

            // Configurar linhas do scoreboard (de baixo para cima)
            int lineCount = 15;

            setScore(objective, separator, lineCount--);
            setScore(objective, "&fSite: &alionlobby.com", lineCount--);
            setScore(objective, "", lineCount--);

            // Informações do jogador
            if (data != null) {
                setScore(objective, "&fRating: &6" + data.getRating(), lineCount--);
                setScore(objective, "&fVitórias: &a" + data.getWins(), lineCount--);
                setScore(objective, "", lineCount--);
            }

            // Informações do servidor
            setScore(objective, "&fBatalhas: &c" + activeBattles, lineCount--);
            setScore(objective, "&fFila: &e" + queueSize, lineCount--);
            setScore(objective, "&fOnline: &b" + onlinePlayers, lineCount--);
            setScore(objective, "", lineCount--);

            // Horário e data
            setScore(objective, "&fHorário: &e" + time, lineCount--);
            setScore(objective, "&fData: &e" + date, lineCount--);
            setScore(objective, "", lineCount--);

            // Status do jogador
            String playerStatus = getPlayerStatus(player);
            setScore(objective, playerStatus, lineCount--);
            setScore(objective, separator, lineCount--);

            player.setScoreboard(scoreboard);

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao atualizar scoreboard para " + player.getName() + ": " + e.getMessage());
        }
    }

    private Scoreboard getOrCreateScoreboard(Player player) {
        Scoreboard scoreboard = playerScoreboards.get(player.getUniqueId());
        if (scoreboard == null) {
            ScoreboardManager manager = Bukkit.getScoreboardManager();
            scoreboard = manager.getNewScoreboard();
            playerScoreboards.put(player.getUniqueId(), scoreboard);
        }
        return scoreboard;
    }

    private void setScore(Objective objective, String text, int score) {
        String translatedText = ColorUtil.translate(text);

        // Limitar o tamanho do texto para evitar problemas
        if (translatedText.length() > 40) {
            translatedText = translatedText.substring(0, 37) + "...";
        }

        Score scoreEntry = objective.getScore(translatedText);
        scoreEntry.setScore(score);
    }

    private String getPlayerStatus(Player player) {
        if (plugin.getBattleManager().isInBattle(player)) {
            return "&c⚔ Em Batalha";
        } else if (plugin.getQueueManager().isInQueue(player)) {
            int position = plugin.getQueueManager().getQueuePosition(player);
            return "&e⏳ Fila #" + position;
        } else {
            return "&a✓ Lobby Principal";
        }
    }

    public void removePlayer(Player player) {
        Scoreboard scoreboard = playerScoreboards.remove(player.getUniqueId());
        if (scoreboard != null) {
            // Limpar objectives do scoreboard
            for (Objective objective : scoreboard.getObjectives()) {
                objective.unregister();
            }
        }
    }

    public void clearAll() {
        for (UUID uuid : playerScoreboards.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                removePlayer(player);
            }
        }
        playerScoreboards.clear();
    }

    @Override
    public void cancel() {
        clearAll();
        super.cancel();
    }
}