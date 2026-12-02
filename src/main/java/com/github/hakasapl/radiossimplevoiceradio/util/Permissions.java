package com.github.hakasapl.radiossimplevoiceradio.util;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

public class Permissions {
    public static boolean canOperateOnStation(RadioStation station, UUID callerUUID) {
        // TODO flesh this out to include OPs
        if (station == null) {
            return false;
        }

        if (station.getOwnerUUID() != callerUUID) {
            // Only those with permissions or the station owner can delete
            return false;
        }

        return true;
    }
}
