package com.github.hakasapl.radiossimplevoiceradio.util;

import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionLevel;

public class Permissions {
    public static boolean canOperateOnStation(RadioStation station, RSVRPlayer player) {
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
        if (station.getOwnerUUID().equals(player.getUUID())) {
            // Only those with permissions or the station owner can delete
            return true;
        }

        return false;
    }
}
