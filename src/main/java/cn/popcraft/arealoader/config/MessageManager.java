package cn.popcraft.arealoader.config;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class MessageManager {
    private final JavaPlugin plugin;
    private final Map<String, String> messages = new HashMap<>();
    private FileConfiguration messageConfig;
    private String language;

    public MessageManager(JavaPlugin plugin) {
        this.plugin = plugin;
        loadMessages();
    }

    public void loadMessages() {
        File messageFile = new File(plugin.getDataFolder(), "messages.yml");
        
        plugin.saveResource("messages.yml", false);
        
        messageConfig = YamlConfiguration.loadConfiguration(messageFile);
        InputStreamReader defaultReader = new InputStreamReader(
            plugin.getResource("messages.yml"), StandardCharsets.UTF_8);
        YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(defaultReader);
        messageConfig.setDefaults(defaultConfig);

        language = messageConfig.getString("language", "zh_cn");
        messages.clear();

        for (String key : messageConfig.getKeys(true)) {
            if (messageConfig.isString(key)) {
                messages.put(key, ChatColor.translateAlternateColorCodes('&', 
                    messageConfig.getString(key)));
            }
        }
    }

    public String get(String key) {
        return messages.getOrDefault(key, "&cMissing message: " + key);
    }

    public String get(String key, Object... args) {
        String message = get(key);
        try {
            return String.format(message.replace("&", "\u00A7"), args);
        } catch (Exception e) {
            return message;
        }
    }

    public String getLanguage() {
        return language;
    }

    public String prefix() {
        return get("prefix");
    }

    public String prefixed(String key) {
        return prefix() + get(key);
    }

    public String prefixed(String key, Object... args) {
        return prefix() + get(key, args);
    }
}
