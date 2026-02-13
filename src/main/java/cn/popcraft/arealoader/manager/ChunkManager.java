package cn.popcraft.arealoader.manager;

import cn.popcraft.arealoader.config.ConfigManager;
import cn.popcraft.arealoader.model.LoadedChunk;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ChunkManager {
    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final Map<String, LoadedChunk> loadedChunks = new ConcurrentHashMap<>();
    private final Map<UUID, List<LoadedChunk>> playerChunks = new ConcurrentHashMap<>();

    public ChunkManager(JavaPlugin plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        loadPersistedChunks();
    }

    public LoadResult loadChunk(Player player, Chunk chunk) {
        String chunkKey = getChunkKey(chunk);
        
        if (loadedChunks.containsKey(chunkKey)) {
            return LoadResult.ALREADY_LOADED;
        }

        int currentCount = getPlayerChunkCount(player.getUniqueId());
        int quota = configManager.getChunkQuotaForPlayer(player);
        
        if (!player.hasPermission("arealoader.bypass") && currentCount >= quota) {
            return new LoadResult(false, LoadResult.Type.QUOTA_EXCEEDED, quota);
        }

        LoadedChunk loadedChunk = new LoadedChunk(chunk, player.getUniqueId());
        loadedChunks.put(chunkKey, loadedChunk);
        
        playerChunks.computeIfAbsent(player.getUniqueId(), k -> new ArrayList<>())
            .add(loadedChunk);

        chunk.setForceLoaded(true);
        
        if (configManager.isPersistAcrossRestarts()) {
            saveChunkData(loadedChunk);
        }

        return LoadResult.SUCCESS;
    }

    public UnloadResult unloadChunk(Player player, Chunk chunk, boolean force) {
        String chunkKey = getChunkKey(chunk);
        LoadedChunk loadedChunk = loadedChunks.get(chunkKey);
        
        if (loadedChunk == null) {
            return UnloadResult.NOT_LOADED;
        }

        if (!force && !player.hasPermission("arealoader.unload.others") && 
            !loadedChunk.getOwner().equals(player.getUniqueId())) {
            return UnloadResult.NOT_OWNER;
        }

        loadedChunks.remove(chunkKey);
        
        List<LoadedChunk> chunks = playerChunks.get(loadedChunk.getOwner());
        if (chunks != null) {
            chunks.removeIf(c -> c.getKey().equals(chunkKey));
        }

        chunk.setForceLoaded(false);
        
        if (configManager.isPersistAcrossRestarts()) {
            removeChunkData(chunkKey);
        }

        return UnloadResult.SUCCESS;
    }

    public List<LoadedChunk> getPlayerChunks(UUID playerId) {
        return playerChunks.getOrDefault(playerId, Collections.emptyList());
    }

    public int getPlayerChunkCount(UUID playerId) {
        List<LoadedChunk> chunks = playerChunks.get(playerId);
        return chunks != null ? chunks.size() : 0;
    }

    public Collection<LoadedChunk> getAllLoadedChunks() {
        return loadedChunks.values();
    }

    public boolean isChunkLoaded(Chunk chunk) {
        return loadedChunks.containsKey(getChunkKey(chunk));
    }

    public LoadedChunk getLoadedChunk(Chunk chunk) {
        return loadedChunks.get(getChunkKey(chunk));
    }

    private String getChunkKey(Chunk chunk) {
        return chunk.getWorld().getName() + ":" + chunk.getX() + ":" + chunk.getZ();
    }

    private void saveChunkData(LoadedChunk chunk) {
        String path = "chunks." + chunk.getKey();
        plugin.getConfig().set(path + ".owner", chunk.getOwner().toString());
        plugin.getConfig().set(path + ".loadTime", chunk.getLoadTime());
        plugin.saveConfig();
    }

    private void removeChunkData(String chunkKey) {
        plugin.getConfig().set("chunks." + chunkKey, null);
        plugin.saveConfig();
    }

    private void loadPersistedChunks() {
        if (!configManager.isPersistAcrossRestarts()) {
            return;
        }

        org.bukkit.configuration.ConfigurationSection chunksSection = 
            plugin.getConfig().getConfigurationSection("chunks");
        
        if (chunksSection == null) {
            return;
        }

        for (String chunkKey : chunksSection.getKeys(false)) {
            try {
                String[] parts = chunkKey.split(":");
                if (parts.length != 3) continue;

                String worldName = parts[0];
                int x = Integer.parseInt(parts[1]);
                int z = Integer.parseInt(parts[2]);

                String ownerStr = chunksSection.getString(chunkKey + ".owner");
                long loadTime = chunksSection.getLong(chunkKey + ".loadTime", System.currentTimeMillis());

                if (ownerStr == null) continue;

                UUID owner = UUID.fromString(ownerStr);
                World world = Bukkit.getWorld(worldName);
                
                if (world == null) continue;

                LoadedChunk loadedChunk = new LoadedChunk(worldName, x, z, owner, loadTime);
                loadedChunks.put(chunkKey, loadedChunk);
                
                playerChunks.computeIfAbsent(owner, k -> new ArrayList<>())
                    .add(loadedChunk);

                world.setChunkForceLoaded(x, z, true);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load persisted chunk: " + chunkKey);
            }
        }
    }

    public void saveAll() {
        for (LoadedChunk chunk : loadedChunks.values()) {
            saveChunkData(chunk);
        }
    }

    public static class LoadResult {
        public static final LoadResult SUCCESS = new LoadResult(true, Type.SUCCESS, 0);
        public static final LoadResult ALREADY_LOADED = new LoadResult(false, Type.ALREADY_LOADED, 0);

        private final boolean success;
        private final Type type;
        private final int quota;

        public LoadResult(boolean success, Type type, int quota) {
            this.success = success;
            this.type = type;
            this.quota = quota;
        }

        public boolean isSuccess() { return success; }
        public Type getType() { return type; }
        public int getQuota() { return quota; }

        public enum Type {
            SUCCESS, ALREADY_LOADED, QUOTA_EXCEEDED
        }
    }

    public static class UnloadResult {
        public static final UnloadResult SUCCESS = new UnloadResult(true, Type.SUCCESS);
        public static final UnloadResult NOT_LOADED = new UnloadResult(false, Type.NOT_LOADED);
        public static final UnloadResult NOT_OWNER = new UnloadResult(false, Type.NOT_OWNER);

        private final boolean success;
        private final Type type;

        public UnloadResult(boolean success, Type type) {
            this.success = success;
            this.type = type;
        }

        public boolean isSuccess() { return success; }
        public Type getType() { return type; }

        public enum Type {
            SUCCESS, NOT_LOADED, NOT_OWNER
        }
    }
}
