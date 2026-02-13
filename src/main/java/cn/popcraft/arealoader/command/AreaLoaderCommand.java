package cn.popcraft.arealoader.command;

import cn.popcraft.arealoader.AreaLoader;
import cn.popcraft.arealoader.config.ConfigManager;
import cn.popcraft.arealoader.config.MessageManager;
import cn.popcraft.arealoader.manager.ChunkManager;
import cn.popcraft.arealoader.model.LoadedChunk;
import cn.popcraft.arealoader.model.PermissionGroup;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AreaLoaderCommand implements CommandExecutor, TabExecutor {
    private final AreaLoader plugin;
    private final ChunkManager chunkManager;
    private final ConfigManager configManager;
    private final MessageManager msg;

    public AreaLoaderCommand(AreaLoader plugin) {
        this.plugin = plugin;
        this.chunkManager = plugin.getChunkManager();
        this.configManager = plugin.getConfigManager();
        this.msg = plugin.getMessageManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "add":
            case "load":
                return handleLoad(sender);
            case "remove":
            case "unload":
                return handleUnload(sender, args);
            case "list":
                return handleList(sender, args);
            case "info":
                return handleInfo(sender);
            case "reload":
                return handleReload(sender);
            case "groups":
                return handleGroups(sender);
            case "help":
            default:
                sendHelp(sender);
                return true;
        }
    }

    private boolean handleLoad(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(msg.prefixed("only-player"));
            return true;
        }

        Player player = (Player) sender;
        if (!player.hasPermission("arealoader.load")) {
            player.sendMessage(msg.prefixed("no-permission"));
            return true;
        }

        Chunk chunk = player.getLocation().getChunk();
        ChunkManager.LoadResult result = chunkManager.loadChunk(player, chunk);

        switch (result.getType()) {
            case SUCCESS:
                int current = chunkManager.getPlayerChunkCount(player.getUniqueId());
                int quota = configManager.getChunkQuotaForPlayer(player);
                player.sendMessage(msg.prefix() + String.format(msg.get("chunk-loaded"), current, quota));
                break;
            case ALREADY_LOADED:
                player.sendMessage(msg.prefixed("chunk-already-loaded"));
                break;
            case QUOTA_EXCEEDED:
                player.sendMessage(msg.prefix() + String.format(msg.get("chunk-quota-exceeded"), result.getQuota()));
                break;
        }

        return true;
    }

    private boolean handleUnload(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(msg.prefixed("only-player"));
            return true;
        }

        Player player = (Player) sender;
        if (!player.hasPermission("arealoader.unload")) {
            player.sendMessage(msg.prefixed("no-permission"));
            return true;
        }

        Chunk chunk = player.getLocation().getChunk();
        boolean force = args.length > 1 && args[1].equalsIgnoreCase("force") && 
                        player.hasPermission("arealoader.unload.others");

        ChunkManager.UnloadResult result = chunkManager.unloadChunk(player, chunk, force);

        switch (result.getType()) {
            case SUCCESS:
                player.sendMessage(msg.prefixed("chunk-unloaded"));
                break;
            case NOT_LOADED:
                player.sendMessage(msg.prefixed("chunk-not-loaded"));
                break;
            case NOT_OWNER:
                player.sendMessage(msg.prefixed("chunk-not-owner"));
                break;
        }

        return true;
    }

    private boolean handleList(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(msg.prefixed("only-player"));
            return true;
        }

        Player player = (Player) sender;
        List<LoadedChunk> chunks = chunkManager.getPlayerChunks(player.getUniqueId());

        if (chunks.isEmpty()) {
            player.sendMessage(msg.prefixed("chunk-list-empty"));
            return true;
        }

        int quota = configManager.getChunkQuotaForPlayer(player);
        player.sendMessage(msg.prefix() + String.format(msg.get("chunk-list-header"), chunks.size(), quota));
        
        for (LoadedChunk chunk : chunks) {
            player.sendMessage(String.format(msg.get("chunk-list-item"), 
                chunk.getWorldName(), chunk.getX(), chunk.getZ()));
        }

        return true;
    }

    private boolean handleInfo(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(msg.prefixed("only-player"));
            return true;
        }

        Player player = (Player) sender;
        Chunk chunk = player.getLocation().getChunk();

        player.sendMessage(msg.get("chunk-info-header"));
        player.sendMessage(String.format(msg.get("chunk-info-world"), chunk.getWorld().getName()));
        player.sendMessage(String.format(msg.get("chunk-info-position"), chunk.getX(), chunk.getZ()));

        LoadedChunk loadedChunk = chunkManager.getLoadedChunk(chunk);
        if (loadedChunk != null) {
            player.sendMessage(msg.get("chunk-info-status-loaded"));
            String ownerName = Bukkit.getOfflinePlayer(loadedChunk.getOwner()).getName();
            player.sendMessage(String.format(msg.get("chunk-info-owner"), ownerName != null ? ownerName : "Unknown"));
        } else {
            player.sendMessage(msg.get("chunk-info-status-unloaded"));
        }

        int quota = configManager.getChunkQuotaForPlayer(player);
        int used = chunkManager.getPlayerChunkCount(player.getUniqueId());
        player.sendMessage(String.format(msg.get("chunk-info-quota"), used, quota));

        return true;
    }

    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("arealoader.reload")) {
            sender.sendMessage(msg.prefixed("no-permission"));
            return true;
        }

        configManager.loadConfig();
        msg.loadMessages();
        sender.sendMessage(msg.prefixed("config-reloaded"));
        return true;
    }

    private boolean handleGroups(CommandSender sender) {
        if (!sender.hasPermission("arealoader.admin")) {
            sender.sendMessage(msg.prefixed("no-permission"));
            return true;
        }

        Map<String, PermissionGroup> groups = configManager.getPermissionGroups();
        sender.sendMessage(msg.get("groups-header"));

        for (PermissionGroup group : groups.values()) {
            sender.sendMessage(String.format(msg.get("groups-item"), 
                group.getName(), group.getChunkQuota(), group.getPriority()));
            sender.sendMessage(String.format(msg.get("groups-permissions"), 
                String.join(", ", group.getPermissionNodes())));
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(msg.get("help-header"));
        sender.sendMessage(msg.get("help-load"));
        sender.sendMessage(msg.get("help-unload"));
        sender.sendMessage(msg.get("help-list"));
        sender.sendMessage(msg.get("help-info"));
        if (sender.hasPermission("arealoader.reload")) {
            sender.sendMessage(msg.get("help-reload"));
        }
        if (sender.hasPermission("arealoader.admin")) {
            sender.sendMessage(msg.get("help-groups"));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>(Arrays.asList("load", "unload", "list", "info", "help"));
            if (sender.hasPermission("arealoader.reload")) {
                completions.add("reload");
            }
            if (sender.hasPermission("arealoader.admin")) {
                completions.add("groups");
            }
            return completions.stream()
                .filter(s -> s.startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }
        
        if (args.length == 2 && args[0].equalsIgnoreCase("unload") && 
            sender.hasPermission("arealoader.unload.others")) {
            return Arrays.asList("force");
        }

        return new ArrayList<>();
    }
}
