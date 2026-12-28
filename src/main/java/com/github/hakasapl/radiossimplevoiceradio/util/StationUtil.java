package com.github.hakasapl.radiossimplevoiceradio.util;

import java.util.function.Predicate;

import javax.annotation.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

public final class StationUtil {
    private StationUtil() {
    }

    /**
     * The station a player is tuned into, or null
     */
    @Nullable
    public static RadioStation getTunedInStation(RSVRPlayer player) {
        return findFirst(station -> station.isListener(player));
    }

    /**
     * The station a player is waiting to be accepted by, or null
     */
    @Nullable
    public static RadioStation getPendingStation(RSVRPlayer player) {
        return findFirst(station -> station.isPendingCaller(player));
    }

    public static long countOwnedStations(RSVRPlayer owner) {
        return PersistentState.getStations().stream()
                .filter(station -> station.getOwnerUUID().equals(owner.getUUID()))
                .count();
    }

    @Nullable
    private static RadioStation findFirst(Predicate<RadioStation> condition) {
        for (final var station : PersistentState.getStations()) {
            if (condition.test(station)) {
                return station;
            }
        }

        return null;
    }
}
