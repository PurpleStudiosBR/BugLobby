package br.com.matrixdev.lionlobby.security;

    import br.com.matrixdev.lionlobby.LionLobby;
    import org.bukkit.configuration.file.FileConfiguration;
    import org.bukkit.configuration.file.YamlConfiguration;
    import java.io.*;
    import java.net.InetAddress;
    import java.security.MessageDigest;
    import java.text.SimpleDateFormat;
    import java.util.Base64;
    import java.util.Date;
    import java.util.List;
    import java.util.Properties;

    public class LicenseManager {

        private final LionLobby plugin;
        private String serverIp;
        private int serverPort;
        private String licenseKey;
        private String hardwareId;
        private boolean isValid = false;
        private FileConfiguration licensesConfig;

        public LicenseManager(LionLobby plugin) {
            this.plugin = plugin;
            this.serverPort = plugin.getServer().getPort();

            try {
                this.serverIp = InetAddress.getLocalHost().getHostAddress();
            } catch (Exception e) {
                this.serverIp = "localhost";
            }

            generateHardwareId();
            loadLicensesConfig();
            loadLicenseFromFile();
        }

        private void loadLicensesConfig() {
            File licensesFile = new File(plugin.getDataFolder(), "licenses.yml");

            if (!licensesFile.exists()) {
                plugin.saveResource("licenses.yml", false);
            }

            licensesConfig = YamlConfiguration.loadConfiguration(licensesFile);
        }

        public boolean validateLicense() {
            if (!licensesConfig.getBoolean("settings.enabled", true)) {
                plugin.getLogger().info("Sistema de licenciamento desabilitado");
                return true;
            }

            if (isAuthorizedUser()) {
                String userLicense = getUserLicenseFromConfig();
                if (userLicense != null) {
                    this.licenseKey = userLicense;
                    this.isValid = true;
                    plugin.getLogger().info("Licença autorizada encontrada para usuário: " + getCurrentUser());
                    createLicenseFile();
                    return true;
                }
            }

            if (isDevEnvironment()) {
                plugin.getLogger().info("Ambiente de desenvolvimento detectado - acesso liberado");
                this.isValid = true;
                return true;
            }

            plugin.getLogger().severe("ACESSO NEGADO - Licença não encontrada ou inválida!");
            plugin.getLogger().severe("Usuário atual: " + getCurrentUser());
            plugin.getLogger().severe("Para obter uma licença, entre em contato com nyx-matrix");
            return false;
        }

        private boolean isAuthorizedUser() {
            String currentUser = getCurrentUser();
            List<String> authorizedUsers = licensesConfig.getStringList("authorized_users");

            return authorizedUsers.stream()
                .anyMatch(user -> currentUser.toLowerCase().contains(user.toLowerCase()));
        }

        private String getCurrentUser() {
            return System.getProperty("user.name");
        }

        private String getUserLicenseFromConfig() {
            String currentUser = getCurrentUser().toLowerCase();

            if (licensesConfig.contains("licenses")) {
                for (String licenseKey : licensesConfig.getConfigurationSection("licenses").getKeys(false)) {
                    String configUser = licensesConfig.getString("licenses." + licenseKey + ".user", "").toLowerCase();

                    if (currentUser.contains(configUser) || configUser.contains(currentUser)) {
                        String expiryDate = licensesConfig.getString("licenses." + licenseKey + ".expires");
                        if (isLicenseValid(expiryDate)) {
                            return licensesConfig.getString("licenses." + licenseKey + ".key");
                        } else {
                            plugin.getLogger().warning("Licença para " + licenseKey + " expirou em " + expiryDate);
                        }
                    }
                }
            }

            return null;
        }

        private boolean isLicenseValid(String expiryDateStr) {
            if (expiryDateStr == null || expiryDateStr.isEmpty()) {
                return true;
            }

            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Date expiryDate = sdf.parse(expiryDateStr);
                Date currentDate = new Date();

                return currentDate.before(expiryDate);
            } catch (Exception e) {
                plugin.getLogger().warning("Formato de data inválido: " + expiryDateStr);
                return false;
            }
        }

        private boolean isDevEnvironment() {
            List<String> devEnvironments = licensesConfig.getStringList("dev_environments");
            String userDir = System.getProperty("user.dir").toLowerCase();

            return devEnvironments.stream()
                .anyMatch(env -> serverIp.contains(env) || userDir.contains(env));
        }

        private void generateHardwareId() {
            try {
                String systemInfo = System.getProperty("os.name") +
                                  System.getProperty("os.version") +
                                  System.getProperty("user.name") +
                                  serverIp + ":" + serverPort;

                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] hash = md.digest(systemInfo.getBytes());
                this.hardwareId = Base64.getEncoder().encodeToString(hash).substring(0, 16);

            } catch (Exception e) {
                this.hardwareId = "DEFAULT_HWID";
            }
        }

        private void loadLicenseFromFile() {
            File licenseFile = new File(plugin.getDataFolder(), "license.key");

            if (!licenseFile.exists()) {
                plugin.getLogger().info("Arquivo de licença não encontrado. Criando arquivo de trial...");
                return;
            }

            try (BufferedReader reader = new BufferedReader(new FileReader(licenseFile))) {
                Properties props = new Properties();
                props.load(reader);

                this.licenseKey = props.getProperty("key");
                String savedHwid = props.getProperty("hwid");

                if (!hardwareId.equals(savedHwid)) {
                    plugin.getLogger().warning("Hardware ID não corresponde! Licença pode ter sido transferida ilegalmente.");
                }

            } catch (Exception e) {
                plugin.getLogger().severe("Erro ao carregar licença: " + e.getMessage());
            }
        }

        private void createLicenseFile() {
            try {
                File licenseFile = new File(plugin.getDataFolder(), "license.key");

                if (!plugin.getDataFolder().exists()) {
                    plugin.getDataFolder().mkdirs();
                }

                Properties props = new Properties();
                props.setProperty("key", licenseKey);
                props.setProperty("hwid", hardwareId);
                props.setProperty("user", getCurrentUser());
                props.setProperty("created", String.valueOf(System.currentTimeMillis()));
                props.setProperty("type", "authorized");

                try (FileWriter writer = new FileWriter(licenseFile)) {
                    props.store(writer, "LionLobby - Licença Autorizada");
                }

                plugin.getLogger().info("Arquivo de licença criado: " + licenseKey);

            } catch (Exception e) {
                plugin.getLogger().severe("Erro ao criar arquivo de licença: " + e.getMessage());
            }
        }

        private boolean isValidFormat(String key) {
            if (key == null || key.isEmpty()) return false;

            if (licensesConfig.contains("licenses")) {
                for (String licenseKey : licensesConfig.getConfigurationSection("licenses").getKeys(false)) {
                    String configKey = licensesConfig.getString("licenses." + licenseKey + ".key");
                    if (key.equals(configKey)) {
                        String expiryDate = licensesConfig.getString("licenses." + licenseKey + ".expires");
                        return isLicenseValid(expiryDate);
                    }
                }
            }

            return false;
        }

        public String getLicenseInfo() {
            if (licenseKey == null) return "Sem licença";

            if (licensesConfig.contains("licenses")) {
                for (String licenseKeyName : licensesConfig.getConfigurationSection("licenses").getKeys(false)) {
                    String configKey = licensesConfig.getString("licenses." + licenseKeyName + ".key");
                    if (licenseKey.equals(configKey)) {
                        String type = licensesConfig.getString("licenses." + licenseKeyName + ".type", "unknown");
                        String user = licensesConfig.getString("licenses." + licenseKeyName + ".user", "unknown");
                        return "Licença " + type + " - " + user;
                    }
                }
            }

            return "Licença válida";
        }

        public boolean isValid() {
            return isValid;
        }

        public String getLicenseKey() {
            return licenseKey;
        }

        public String getHardwareId() {
            return hardwareId;
        }
    }