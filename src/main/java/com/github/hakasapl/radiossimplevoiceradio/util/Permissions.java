package com.github.hakasapl.radiossimplevoiceradio.util;

import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

public class Permissions {
    public static boolean canOperateOnStation(RadioStation station, RSVRPlayer player) {
        // TODO flesh this out to include OPs
        if (station == null) {
            return false;
        }

        if (station.getOwnerUUID() != player.getUUID()) {
            // Only those with permissions or the station owner can delete
            return false;
        }

        return true;
    }
}
