package cn.popcraft.arealoader.config;

import cn.popcraft.arealoader.model.PermissionGroup;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfigManager {
    private final JavaPlugin plugin;
    private FileConfiguration config;
    private final Map<String, PermissionGroup> permissionGroups = new HashMap<>();
    private int defaultQuota;
    private boolean saveOnUnload;
    private boolean persistAcrossRestarts;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        config = plugin.getConfig();
        loadPermissionGroups();
        defaultQuota = config.getInt("default-quota", 1);
        saveOnUnload = config.getBoolean("save-on-unload", true);
        persistAcrossRestarts = config.getBoolean("persist-across-restarts", true);
    }

    private void loadPermissionGroups() {
        permissionGroups.clear();
        ConfigurationSection groupsSection = config.getConfigurationSection("permission-groups");
        if (groupsSection == null) {
            loadDefaultPermissionGroups();
            return;
        }

        for (String groupName : groupsSection.getKeys(false)) {
            ConfigurationSection groupSection = groupsSection.getConfigurationSection(groupName);
            if (groupSection == null) continue;

            List<String> permissions = groupSection.getStringList("permissions");
            int quota = groupSection.getInt("quota", 1);
            int priority = groupSection.getInt("priority", 0);

            PermissionGroup group = new PermissionGroup(groupName, permissions, quota, priority);
            permissionGroups.put(groupName, group);
        }

        if (permissionGroups.isEmpty()) {
            loadDefaultPermissionGroups();
        }
    }

    private void loadDefaultPermissionGroups() {
        PermissionGroup defaultGroup = new PermissionGroup("default", 
            List.of("arealoader.group.default"), 1, 0);
        PermissionGroup vipGroup = new PermissionGroup("vip", 
            List.of("arealoader.group.vip"), 3, 10);
        PermissionGroup premiumGroup = new PermissionGroup("premium", 
            List.of("arealoader.group.premium"), 5, 20);
        PermissionGroup adminGroup = new PermissionGroup("admin", 
            List.of("arealoader.group.admin"), 10, 30);

        permissionGroups.put("default", defaultGroup);
        permissionGroups.put("vip", vipGroup);
        permissionGroups.put("premium", premiumGroup);
        permissionGroups.put("admin", adminGroup);
    }

    public PermissionGroup getPermissionGroup(String name) {
        return permissionGroups.get(name);
    }

    public PermissionGroup getHighestGroupForPlayer(org.bukkit.entity.Player player) {
        PermissionGroup highestGroup = null;
        for (PermissionGroup group : permissionGroups.values()) {
            for (String permission : group.getPermissionNodes()) {
                if (player.hasPermission(permission)) {
                    if (highestGroup == null || group.getPriority() > highestGroup.getPriority()) {
                        highestGroup = group;
                    }
                    break;
                }
            }
        }
        return highestGroup;
    }

    public int getChunkQuotaForPlayer(org.bukkit.entity.Player player) {
        PermissionGroup group = getHighestGroupForPlayer(player);
        if (group != null) {
            return group.getChunkQuota();
        }
        return defaultQuota;
    }

    public int getDefaultQuota() {
        return defaultQuota;
    }

    public boolean isSaveOnUnload() {
        return saveOnUnload;
    }

    public boolean isPersistAcrossRestarts() {
        return persistAcrossRestarts;
    }

    public Map<String, PermissionGroup> getPermissionGroups() {
        return permissionGroups;
    }

    public void save() {
        plugin.saveConfig();
    }
}
