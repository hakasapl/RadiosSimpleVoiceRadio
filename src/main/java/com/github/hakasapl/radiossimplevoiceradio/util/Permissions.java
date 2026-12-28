package com.github.hakasapl.radiossimplevoiceradio.util;

import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionLevel;

public final class Permissions {
    private Permissions() {
    }

    /**
     * Whether a player may operate a station: its owner, anyone with op level 3
     * or higher, and (if allowed) its current host
     */
    public static boolean canOperateOnStation(RadioStation station, RSVRPlayer player, boolean allowHost) {
        if (station.getOwnerUUID().equals(player.getUUID()) || (allowHost && player.equals(station.getHost()))) {
            return true;
        }

        final var mcPlayer = player.getPlayer();
        return mcPlayer != null && mcPlayer.permissions() instanceof LevelBasedPermissionSet lps
                && lps.level().isEqualOrHigherThan(PermissionLevel.ADMINS);
    }
}
