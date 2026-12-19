package com.github.hakasapl.radiossimplevoiceradio.util;

import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionLevel;

public class Permissions {
    public static boolean canOperateOnStation(RadioStation station, RSVRPlayer player, boolean allowHost) {
        if (station == null || player == null) {
            return false;
        }

        // allow op level 3 or higher
        final var mcPlayer = player.getPlayer();
        if (mcPlayer != null && mcPlayer.permissions() instanceof LevelBasedPermissionSet lps
                && lps.level().isEqualOrHigherThan(PermissionLevel.ADMINS)) {
            return true;
        }

        // allow station owner
        final boolean isOwner = station.getOwnerUUID().equals(player.getUUID());
        final boolean isHost = station.isUp() && station.getHost().getUUID().equals(player.getUUID());
        if (isOwner || (allowHost && isHost)) {
            // Only those with permissions or the station owner can delete
            return true;
        }

        return false;
    }
}
