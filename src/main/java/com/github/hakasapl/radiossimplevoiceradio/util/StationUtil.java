package com.github.hakasapl.radiossimplevoiceradio.util;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

public class StationUtil {
    /**
     * Counts how many stations a player owns
     * 
     * @param owner Player whose stations to count
     * @return Number of stations owned by the player
     */
    public static int countOwnedStations(RSVRPlayer owner) {
        // get radiostation
        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return 0;
        }

        int count = 0;
        for (final var s : saveState.getStations()) {
            if (s.getOwnerUUID() != null && s.getOwnerUUID().equals(owner.getUUID())) {
                count++;
            }
        }

        return count;
    }

    /**
     * Helper that checks if a certain UUID is hosting any station
     * 
     * @param owner UUID of owner
     * @return true if owner is hosting any radio station, false otherwise
     */
    public static boolean isHostingStation(RSVRPlayer owner, boolean checkCallers) {
        // get radiostation
        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return false;
        }

        for (final var s : saveState.getStations()) {
            if (!s.isUp()) {
                continue;
            }

            if (s.getHost().equals(owner)) {
                return true;
            }

            if (checkCallers && s.getCallers().contains(owner)) {
                return true;
            }
        }

        return false;
    }

    public static boolean isCallPendingAnywhere(RSVRPlayer player) {
        return isCallPendingAnywhere(player, null);
    }

    public static boolean isCallPendingAnywhere(RSVRPlayer player, RadioStation except) {
        // get radiostation
        final var saveState = PersistentState.getSingleton();
        if (saveState == null) {
            return false;
        }

        for (final var s : saveState.getStations()) {
            if (s == null) {
                continue;
            }

            if (except != null && s.equals(except)) {
                continue;
            }

            if (s.isPendingCaller(player)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Gets the tuned in radio of the current player, or null
     * 
     * @param player player to check
     * @return RadioStation that the player is tuned into, or null
     */
    public static RadioStation getTunedInStation(RSVRPlayer player) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return null;
        }

        for (var s : pState.getStations()) {
            if (s.isStaticListener(player)) {
                return s;
            }
        }

        return null;
    }

    public static RadioStation getLiveStationByHosts(RSVRPlayer player, boolean checkCallers) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return null;
        }

        for (var s : pState.getStations()) {
            if (!s.isUp()) {
                continue;
            }

            if (s.getHost() != null && s.getHost().equals(player)) {
                return s;
            }

            if (checkCallers && s.isCaller(player)) {
                return s;
            }
        }

        return null;
    }

    /**
     * Gets the station that a player has a pending call on, or null
     * 
     * @param player player to check
     * @return RadioStation that the player has a pending call on, or null
     */
    public static RadioStation getPendingStationByCaller(RSVRPlayer player) {
        final var pState = PersistentState.getSingleton();
        if (pState == null) {
            return null;
        }

        for (var s : pState.getStations()) {
            if (s.isPendingCaller(player)) {
                return s;
            }
        }

        return null;
    }
}
