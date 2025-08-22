package br.com.matrixdev.lionlobby.security;

import br.com.matrixdev.lionlobby.LionLobby;
import java.net.InetAddress;
import java.security.MessageDigest;
import java.util.Base64;

public class LicenseManager {

    private final LionLobby plugin;
    private String serverIp;
    private int serverPort;

    public LicenseManager(LionLobby plugin) {
        this.plugin = plugin;
        this.serverPort = plugin.getServer().getPort();

        try {
            this.serverIp = InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            this.serverIp = "localhost";
        }
    }

    public boolean validateLicense() {
        // Implementar validação de licença
        // Por enquanto retorna true para desenvolvimento
        return true;
    }

    private String generateFingerprint() {
        try {
            String data = serverIp + ":" + serverPort + ":" + System.getProperty("user.name");
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            return "unknown";
        }
    }

    public void protectJar() {
        // Implementar proteção do JAR
    }

    public boolean checkRemoteActivation() {
        // Implementar ativação remota
        return true;
    }
}