package br.com.matrixdev.lionlobby.hooks;

import br.com.matrixdev.lionlobby.LionLobby;
import br.com.matrixdev.lionlobby.data.ServerData;
import br.com.matrixdev.lionlobby.utils.ColorUtil;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.scheduler.BukkitRunnable;
import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BungeeHook implements PluginMessageListener {

    private final LionLobby plugin;
    private final Map<String, ServerData> serverData = new ConcurrentHashMap<>();
    private final Map<String, Long> lastPingTime = new HashMap<>();

    public BungeeHook(LionLobby plugin) {
        this.plugin = plugin;
    }

    public void setup() {
        // Registrar canais do BungeeCord
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, "BungeeCord");
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, "BungeeCord", this);

        // Iniciar task de ping dos servidores
        startServerPingTask();

        plugin.getLogger().info("BungeeCord hook configurado com sucesso!");
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!channel.equals("BungeeCord")) return;

        try {
            ByteArrayDataInput in = ByteStreams.newDataInput(message);
            String subchannel = in.readUTF();

            switch (subchannel) {
                case "PlayerCount":
                    handlePlayerCount(in);
                    break;

                case "ServerIP":
                    handleServerIP(in);
                    break;

                case "GetServers":
                    handleGetServers(in);
                    break;

                case "Forward":
                    handleForward(in, player);
                    break;

                default:
                    break;
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao processar mensagem do BungeeCord: " + e.getMessage());
        }
    }

    private void handlePlayerCount(ByteArrayDataInput in) {
        String server = in.readUTF();
        int playerCount = in.readInt();

        ServerData data = serverData.computeIfAbsent(server, k -> new ServerData(k, k));
        data.setOnlinePlayers(playerCount);
        data.setStatus(playerCount > 0 ? ServerData.ServerStatus.ONLINE : ServerData.ServerStatus.OFFLINE);
        data.setLastUpdate(System.currentTimeMillis());

        plugin.getCacheManager().setServerData(server, data);
    }

    private void handleServerIP(ByteArrayDataInput in) {
        String server = in.readUTF();
        String ip = in.readUTF();
        int port = in.readShort();

        // Armazenar informações do servidor se necessário
        plugin.getLogger().info("Servidor " + server + " está em " + ip + ":" + port);
    }

    private void handleGetServers(ByteArrayDataInput in) {
        String[] servers = in.readUTF().split(", ");

        for (String server : servers) {
            if (!serverData.containsKey(server)) {
                ServerData data = new ServerData(server, server);
                serverData.put(server, data);
            }
        }
    }

    private void handleForward(ByteArrayDataInput in, Player player) {
        String server = in.readUTF();
        String subchannel = in.readUTF();
        short len = in.readShort();
        byte[] msgbytes = new byte[len];
        in.readFully(msgbytes);

        // Processar mensagens customizadas se necessário
        if (subchannel.equals("LionLobbyMessage")) {
            try {
                ByteArrayDataInput msgIn = ByteStreams.newDataInput(msgbytes);
                String messageType = msgIn.readUTF();
                String content = msgIn.readUTF();

                handleCustomMessage(player, messageType, content);

            } catch (Exception e) {
                plugin.getLogger().warning("Erro ao processar mensagem customizada: " + e.getMessage());
            }
        }
    }

    private void handleCustomMessage(Player player, String messageType, String content) {
        switch (messageType) {
            case "STAFF_ANNOUNCEMENT":
                if (player.hasPermission("lionlobby.see.joinmessages")) {
                    player.sendMessage(ColorUtil.translate("&7[&cSTAFF&7] " + content));
                }
                break;

            case "SERVER_RESTART":
                player.sendMessage(ColorUtil.translate("&6&lAVISO: &fO servidor &e" + content + " &freiniciará em breve!"));
                break;

            case "PLAYER_JOIN_NETWORK":
                if (player.hasPermission("lionlobby.see.joinmessages")) {
                    player.sendMessage(ColorUtil.translate("&a[+] &f" + content + " &7entrou na rede!"));
                }
                break;

            case "PLAYER_LEAVE_NETWORK":
                if (player.hasPermission("lionlobby.see.joinmessages")) {
                    player.sendMessage(ColorUtil.translate("&c[-] &f" + content + " &7saiu da rede!"));
                }
                break;
        }
    }

    public void connectToServer(Player player, String serverName) {
        if (serverName == null || serverName.isEmpty()) {
            player.sendMessage(ColorUtil.translate("&cServidor inválido!"));
            return;
        }

        try {
            ByteArrayDataOutput out = ByteStreams.newDataOutput();
            out.writeUTF("Connect");
            out.writeUTF(serverName);

            player.sendPluginMessage(plugin, "BungeeCord", out.toByteArray());
            player.sendMessage(ColorUtil.translate("&aConectando ao servidor &f" + serverName + "&a..."));

        } catch (Exception e) {
            player.sendMessage(ColorUtil.translate("&cErro ao conectar ao servidor!"));
            plugin.getLogger().warning("Erro ao conectar jogador ao servidor: " + e.getMessage());
        }
    }

    public void requestPlayerCount(String serverName) {
        if (plugin.getServer().getOnlinePlayers().isEmpty()) return;

        try {
            ByteArrayDataOutput out = ByteStreams.newDataOutput();
            out.writeUTF("PlayerCount");
            out.writeUTF(serverName);

            Player player = plugin.getServer().getOnlinePlayers().iterator().next();
            player.sendPluginMessage(plugin, "BungeeCord", out.toByteArray());

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao solicitar contagem de jogadores: " + e.getMessage());
        }
    }

    public void requestServerList() {
        if (plugin.getServer().getOnlinePlayers().isEmpty()) return;

        try {
            ByteArrayDataOutput out = ByteStreams.newDataOutput();
            out.writeUTF("GetServers");

            Player player = plugin.getServer().getOnlinePlayers().iterator().next();
            player.sendPluginMessage(plugin, "BungeeCord", out.toByteArray());

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao solicitar lista de servidores: " + e.getMessage());
        }
    }

    public void sendStaffMessage(String message) {
        if (plugin.getServer().getOnlinePlayers().isEmpty()) return;

        try {
            ByteArrayDataOutput out = ByteStreams.newDataOutput();
            out.writeUTF("Forward");
            out.writeUTF("ALL");
            out.writeUTF("LionLobbyMessage");

            ByteArrayDataOutput msgOut = ByteStreams.newDataOutput();
            msgOut.writeUTF("STAFF_ANNOUNCEMENT");
            msgOut.writeUTF(message);

            out.writeShort(msgOut.toByteArray().length);
            out.write(msgOut.toByteArray());

            Player player = plugin.getServer().getOnlinePlayers().iterator().next();
            player.sendPluginMessage(plugin, "BungeeCord", out.toByteArray());

        } catch (Exception e) {
            plugin.getLogger().warning("Erro ao enviar mensagem da staff: " + e.getMessage());
        }
    }

    private void startServerPingTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (plugin.getServer().getOnlinePlayers().isEmpty()) return;

                // Solicitar informações dos servidores configurados
                var serversConfig = plugin.getConfigManager().getConfig("servers.yml")
                        .getConfigurationSection("servers");

                if (serversConfig != null) {
                    for (String serverKey : serversConfig.getKeys(false)) {
                        var serverSection = serversConfig.getConfigurationSection(serverKey);
                        String serverName = serverSection.getString("server");

                        if (serverName != null) {
                            long currentTime = System.currentTimeMillis();
                            Long lastPing = lastPingTime.get(serverName);

                            // Ping a cada 30 segundos
                            if (lastPing == null || currentTime - lastPing > 30000) {
                                requestPlayerCount(serverName);
                                lastPingTime.put(serverName, currentTime);
                            }
                        }
                    }
                }
            }
        }.runTaskTimerAsynchronously(plugin, 20L, 200L); // A cada 10 segundos
    }

    public ServerData getServerData(String serverName) {
        return serverData.get(serverName);
    }

    public Map<String, ServerData> getAllServerData() {
        return new HashMap<>(serverData);
    }

    // Classe utilitária para ByteStreams (substituto do Guava)
    private static class ByteStreams {
        public static ByteArrayDataInput newDataInput(byte[] bytes) {
            return new ByteArrayDataInputStream(bytes);
        }

        public static ByteArrayDataOutput newDataOutput() {
            return new ByteArrayDataOutputStream();
        }

        private static class ByteArrayDataInputStream implements ByteArrayDataInput {
            private final DataInputStream input;

            public ByteArrayDataInputStream(byte[] bytes) {
                this.input = new DataInputStream(new ByteArrayInputStream(bytes));
            }

            @Override
            public void readFully(byte[] b) {
                try {
                    input.readFully(b);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void readFully(byte[] b, int off, int len) {
                try {
                    input.readFully(b, off, len);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public int skipBytes(int n) {
                try {
                    return input.skipBytes(n);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public boolean readBoolean() {
                try {
                    return input.readBoolean();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public byte readByte() {
                try {
                    return input.readByte();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public int readUnsignedByte() {
                try {
                    return input.readUnsignedByte();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public short readShort() {
                try {
                    return input.readShort();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public int readUnsignedShort() {
                try {
                    return input.readUnsignedShort();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public char readChar() {
                try {
                    return input.readChar();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public int readInt() {
                try {
                    return input.readInt();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public long readLong() {
                try {
                    return input.readLong();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public float readFloat() {
                try {
                    return input.readFloat();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public double readDouble() {
                try {
                    return input.readDouble();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public String readLine() {
                try {
                    return input.readLine();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public String readUTF() {
                try {
                    return input.readUTF();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }

        private static class ByteArrayDataOutputStream implements ByteArrayDataOutput {
            private final ByteArrayOutputStream byteArrayOutput = new ByteArrayOutputStream();
            private final DataOutputStream output = new DataOutputStream(byteArrayOutput);

            @Override
            public void write(int b) {
                try {
                    output.write(b);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void write(byte[] b) {
                try {
                    output.write(b);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void write(byte[] b, int off, int len) {
                try {
                    output.write(b, off, len);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeBoolean(boolean v) {
                try {
                    output.writeBoolean(v);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeByte(int v) {
                try {
                    output.writeByte(v);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeShort(int v) {
                try {
                    output.writeShort(v);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeChar(int v) {
                try {
                    output.writeChar(v);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeInt(int v) {
                try {
                    output.writeInt(v);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeLong(long v) {
                try {
                    output.writeLong(v);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeFloat(float v) {
                try {
                    output.writeFloat(v);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeDouble(double v) {
                try {
                    output.writeDouble(v);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeBytes(String s) {
                try {
                    output.writeBytes(s);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeChars(String s) {
                try {
                    output.writeChars(s);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void writeUTF(String s) {
                try {
                    output.writeUTF(s);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public byte[] toByteArray() {
                return byteArrayOutput.toByteArray();
            }
        }
    }

    // Interfaces necessárias
    private interface ByteArrayDataInput extends DataInput {}
    private interface ByteArrayDataOutput extends DataOutput {
        byte[] toByteArray();
    }
}