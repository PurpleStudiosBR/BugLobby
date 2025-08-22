package br.com.matrixdev.lionlobby.commands;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import java.io.File;

public class LobbyCommand implements CommandExecutor {

    private final LionLobby plugin;

    public LobbyCommand(LionLobby plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(ColorUtil.translate("&cApenas jogadores podem usar este comando!"));
                return true;
            }

            Player player = (Player) sender;
            teleportToLobby(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "reload":
                if (!sender.hasPermission("lionlobby.admin")) {
                    sender.sendMessage(ColorUtil.translate("&cVocê não tem permissão!"));
                    return true;
                }

                plugin.getConfigManager().reloadConfigs();
                sender.sendMessage(ColorUtil.translate("&aConfiguração recarregada com sucesso!"));
                break;

            case "setspawn":
                if (!(sender instanceof Player)) {
                    sender.sendMessage(ColorUtil.translate("&cApenas jogadores podem usar este comando!"));
                    return true;
                }

                if (!sender.hasPermission("lionlobby.admin")) {
                    sender.sendMessage(ColorUtil.translate("&cVocê não tem permissão!"));
                    return true;
                }

                Player player = (Player) sender;
                setSpawn(player);
                break;

            case "stats":
                if (!(sender instanceof Player)) {
                    sender.sendMessage(ColorUtil.translate("&cApenas jogadores podem usar este comando!"));
                    return true;
                }

                Player player2 = (Player) sender;
                String targetName = args.length > 1 ? args[1] : player2.getName();
                showStats(player2, targetName);
                break;

            case "help":
                showHelp(sender);
                break;

            default:
                sender.sendMessage(ColorUtil.translate("&cUso: /lobby [reload|setspawn|stats|help]"));
                break;
        }

        return true;
    }

    private void teleportToLobby(Player player) {
        Location spawn = plugin.getConfigManager().getSpawnLocation();
        if (spawn != null) {
            player.teleport(spawn);
            player.sendMessage(ColorUtil.translate("&aVocê foi teleportado para o lobby!"));
        } else {
            player.sendMessage(ColorUtil.translate("&cSpawn não definido! Use /lobby setspawn"));
        }
    }

    private void setSpawn(Player player) {
        Location loc = player.getLocation();
        FileConfiguration config = plugin.getConfigManager().getConfig("config.yml");

        config.set("spawn.world", loc.getWorld().getName());
        config.set("spawn.x", loc.getX());
        config.set("spawn.y", loc.getY());
        config.set("spawn.z", loc.getZ());
        config.set("spawn.yaw", loc.getYaw());
        config.set("spawn.pitch", loc.getPitch());

        try {
            config.save(new File(plugin.getDataFolder(), "config.yml"));
            player.sendMessage(ColorUtil.translate("&aSpawn definido com sucesso!"));
        } catch (Exception e) {
            player.sendMessage(ColorUtil.translate("&cErro ao salvar spawn!"));
            plugin.getLogger().severe("Erro ao salvar spawn: " + e.getMessage());
        }
    }

    private void showStats(Player player, String targetName) {
        Player target = plugin.getServer().getPlayer(targetName);
        if (target == null) {
            player.sendMessage(ColorUtil.translate("&cJogador não encontrado!"));
            return;
        }

        plugin.getDatabaseManager().getPlayerData(target.getUniqueId()).thenAccept(data -> {
            if (data == null) {
                player.sendMessage(ColorUtil.translate("&cDados do jogador não encontrados!"));
                return;
            }

            player.sendMessage(ColorUtil.translate("&7&m----------&r &a" + data.getName() + " &7&m----------"));
            player.sendMessage(ColorUtil.translate("&7Vitórias: &a" + data.getWins()));
            player.sendMessage(ColorUtil.translate("&7Derrotas: &c" + data.getLosses()));
            player.sendMessage(ColorUtil.translate("&7Kills: &e" + data.getKills()));
            player.sendMessage(ColorUtil.translate("&7Deaths: &e" + data.getDeaths()));
            player.sendMessage(ColorUtil.translate("&7K/D: &b" + String.format("%.2f", data.getKDR())));
            player.sendMessage(ColorUtil.translate("&7Taxa de Vitória: &6" + String.format("%.1f%%", data.getWinRate())));
            player.sendMessage(ColorUtil.translate("&7Rating: &d" + data.getRating()));
            player.sendMessage(ColorUtil.translate("&7Total de Logins: &f" + data.getTotalLogins()));
            player.sendMessage(ColorUtil.translate("&7&m------------------------------"));
        });
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage(ColorUtil.translate("&a&l=== LionLobby Comandos ==="));
        sender.sendMessage(ColorUtil.translate("&a/lobby &7- Teleporta para o lobby"));

        if (sender.hasPermission("lionlobby.admin")) {
            sender.sendMessage(ColorUtil.translate("&a/lobby reload &7- Recarrega as configurações"));
            sender.sendMessage(ColorUtil.translate("&a/lobby setspawn &7- Define o spawn do lobby"));
        }

        sender.sendMessage(ColorUtil.translate("&a/lobby stats [jogador] &7- Mostra estatísticas"));
        sender.sendMessage(ColorUtil.translate("&a/lobby help &7- Mostra esta ajuda"));
    }
}