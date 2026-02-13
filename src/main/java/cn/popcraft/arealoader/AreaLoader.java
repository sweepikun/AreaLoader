package cn.popcraft.arealoader;

import cn.popcraft.arealoader.command.AreaLoaderCommand;
import cn.popcraft.arealoader.config.ConfigManager;
import cn.popcraft.arealoader.config.MessageManager;
import cn.popcraft.arealoader.manager.ChunkManager;
import org.bukkit.plugin.java.JavaPlugin;

public class AreaLoader extends JavaPlugin {
    private ConfigManager configManager;
    private MessageManager messageManager;
    private ChunkManager chunkManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        
        configManager = new ConfigManager(this);
        messageManager = new MessageManager(this);
        chunkManager = new ChunkManager(this, configManager);

        AreaLoaderCommand commandExecutor = new AreaLoaderCommand(this);
        getCommand("arealoader").setExecutor(commandExecutor);
        getCommand("arealoader").setTabCompleter(commandExecutor);
        getCommand("chunkload").setExecutor((sender, cmd, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player) {
                org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;
                return player.performCommand("arealoader load");
            }
            sender.sendMessage(messageManager.prefixed("only-player"));
            return true;
        });
        getCommand("chunkunload").setExecutor((sender, cmd, label, args) -> {
            if (sender instanceof org.bukkit.entity.Player) {
                org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;
                return player.performCommand("arealoader unload");
            }
            sender.sendMessage(messageManager.prefixed("only-player"));
            return true;
        });

        getLogger().info(messageManager.get("plugin-enabled"));
        getLogger().info(String.format(messageManager.get("chunks-loaded"), 
            chunkManager.getAllLoadedChunks().size()));
    }

    @Override
    public void onDisable() {
        if (configManager.isSaveOnUnload()) {
            chunkManager.saveAll();
            getLogger().info(messageManager.get("chunks-saved"));
        }
        
        for (cn.popcraft.arealoader.model.LoadedChunk chunk : chunkManager.getAllLoadedChunks()) {
            org.bukkit.World world = getServer().getWorld(chunk.getWorldName());
            if (world != null) {
                world.setChunkForceLoaded(chunk.getX(), chunk.getZ(), false);
            }
        }

        getLogger().info(messageManager.get("plugin-disabled"));
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public ChunkManager getChunkManager() {
        return chunkManager;
    }
}
