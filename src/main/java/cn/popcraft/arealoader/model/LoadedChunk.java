package cn.popcraft.arealoader.model;

import org.bukkit.Chunk;

import java.util.UUID;

public class LoadedChunk {
    private final String worldName;
    private final int x;
    private final int z;
    private final UUID owner;
    private final long loadTime;

    public LoadedChunk(Chunk chunk, UUID owner) {
        this.worldName = chunk.getWorld().getName();
        this.x = chunk.getX();
        this.z = chunk.getZ();
        this.owner = owner;
        this.loadTime = System.currentTimeMillis();
    }

    public LoadedChunk(String worldName, int x, int z, UUID owner, long loadTime) {
        this.worldName = worldName;
        this.x = x;
        this.z = z;
        this.owner = owner;
        this.loadTime = loadTime;
    }

    public String getWorldName() {
        return worldName;
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }

    public UUID getOwner() {
        return owner;
    }

    public long getLoadTime() {
        return loadTime;
    }

    public String getKey() {
        return worldName + ":" + x + ":" + z;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        LoadedChunk that = (LoadedChunk) obj;
        return x == that.x && z == that.z && worldName.equals(that.worldName);
    }

    @Override
    public int hashCode() {
        return getKey().hashCode();
    }
}
