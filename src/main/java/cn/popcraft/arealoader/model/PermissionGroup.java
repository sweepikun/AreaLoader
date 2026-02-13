package cn.popcraft.arealoader.model;

import java.util.ArrayList;
import java.util.List;

public class PermissionGroup {
    private final String name;
    private final List<String> permissionNodes;
    private final int chunkQuota;
    private final int priority;

    public PermissionGroup(String name, List<String> permissionNodes, int chunkQuota, int priority) {
        this.name = name;
        this.permissionNodes = new ArrayList<>(permissionNodes);
        this.chunkQuota = chunkQuota;
        this.priority = priority;
    }

    public String getName() {
        return name;
    }

    public List<String> getPermissionNodes() {
        return permissionNodes;
    }

    public int getChunkQuota() {
        return chunkQuota;
    }

    public int getPriority() {
        return priority;
    }

    public boolean hasPermission(String permission) {
        return permissionNodes.contains(permission);
    }
}
