package com.github.hakasapl.radiossimplevoiceradio.util;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;

public class StationUtil {
    /**
     * Helper that checks if a certain UUID is hosting any station
     * 
     * @param owner UUID of owner
     * @return true if owner is hosting any radio station, false otherwise
     */
    public static boolean isHostingStation(UUID owner) {
        // get radiostation
        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return false;
        }

        for (final var s : saveState.getStations()) {
            if (s.getOwnerUUID().equals(owner)) {
                return true;
            }
        }

        return false;
    }
}
