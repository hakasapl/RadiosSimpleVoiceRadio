package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Whether each player's client is currently showing the host log panel (call
 * log + text log). While the panel is shown, the host chat messages it
 * already displays are suppressed; while it is hidden, they fall back to chat
 * so nothing is lost to the host.
 */
public final class HostLogPanelState {

    private static final ConcurrentHashMap<UUID, Boolean> VISIBLE = new ConcurrentHashMap<>();

    private HostLogPanelState() {
    }

    public static void setVisible(UUID player, boolean visible) {
        if (visible) {
            VISIBLE.put(player, true);
        } else {
            VISIBLE.remove(player);
        }
    }

    public static boolean isVisible(UUID player) {
        return player != null && VISIBLE.getOrDefault(player, false);
    }

    public static void remove(UUID player) {
        VISIBLE.remove(player);
    }

    public static void clear() {
        VISIBLE.clear();
    }
}
