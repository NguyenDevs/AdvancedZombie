package org.nguyendevs.advancedZombie.config;

import java.util.HashMap;
import java.util.Map;

public final class ConfigLockManager {

    private final Map<String, String> owners = new HashMap<>();

    public boolean tryLock(String path, String owner) {
        String current = owners.get(path);
        if (current == null) {
            owners.put(path, owner);
            return true;
        }
        return current.equals(owner);
    }

    public boolean isLockedByOther(String path, String owner) {
        String current = owners.get(path);
        return current != null && !current.equals(owner);
    }

    public void release(String path, String owner) {
        String current = owners.get(path);
        if (current != null && current.equals(owner)) {
            owners.remove(path);
        }
    }

    public void releaseAll(String owner) {
        owners.entrySet().removeIf(entry -> entry.getValue().equals(owner));
    }

    public void clear() {
        owners.clear();
    }
}
