package com.abytzu.arcanebackpacks.upgrade;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side store tracking which players have their magnet upgrade DISABLED.
 * Default state = enabled; add UUID to disable.
 * @author Abytzu
 */
public class MagnetState {

    private static final Set<UUID> disabled = Collections.synchronizedSet(new HashSet<>());

    /** Returns true if magnet is currently enabled for this player. */
    public static boolean isEnabled(UUID playerId) {
        return !disabled.contains(playerId);
    }

    /**
     * Toggles magnet for a player.
     * @return true if magnet is now ENABLED, false if now DISABLED
     */
    public static boolean toggle(UUID playerId) {
        if (disabled.remove(playerId)) {
            return true;  // was disabled, now enabled
        } else {
            disabled.add(playerId);
            return false; // was enabled, now disabled
        }
    }

    /** Clear all state on world unload. */
    public static void clear() {
        disabled.clear();
    }
}
