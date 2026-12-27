package com.github.hakasapl.radiossimplevoiceradio.client;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class RadioClientState {
    private static volatile String tunedCallsign = "";
    private static volatile String hostCallsign = "";
    private static volatile String pendingCallsign = "";
    private static final CopyOnWriteArrayList<StationInfo> stations = new CopyOnWriteArrayList<>();

    /**
     * A single radio station entry as known to the client:
     * its callsign and whether it is currently on the air
     */
    public record StationInfo(String callsign, boolean isUp) {
    }

    public static void setTunedCallsign(String callsign) {
        tunedCallsign = callsign == null ? "" : callsign;
    }

    public static void setHostCallsign(String callsign) {
        hostCallsign = callsign == null ? "" : callsign;
    }

    public static void setPendingCallsign(String callsign) {
        pendingCallsign = callsign == null ? "" : callsign;
    }

    public static void setStations(List<StationInfo> newStations) {
        stations.clear();
        if (newStations != null) {
            for (final var station : newStations) {
                if (station != null && station.callsign() != null && !station.callsign().isEmpty()) {
                    stations.add(station);
                }
            }
        }
    }

    public static void reset() {
        tunedCallsign = "";
        hostCallsign = "";
        pendingCallsign = "";
        stations.clear();
    }

    public static String getTunedCallsign() {
        return tunedCallsign;
    }

    public static String getHostCallsign() {
        return hostCallsign;
    }

    public static String getPendingCallsign() {
        return pendingCallsign;
    }

    public static List<StationInfo> getStations() {
        return List.copyOf(stations);
    }

    public static boolean isTunedIn() {
        return !tunedCallsign.isEmpty();
    }

    public static boolean isHosting() {
        return !hostCallsign.isEmpty();
    }

    public static boolean isPending() {
        return !pendingCallsign.isEmpty();
    }
}
