package com.github.hakasapl.radiossimplevoiceradio.client.state;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class RadioClientState {
    // rolling text log for the host's text log panel
    public static final int MAX_TEXT_ENTRIES = 100;

    private static volatile String tunedCallsign = "";
    private static volatile String hostCallsign = "";
    private static volatile boolean stationHost = false;
    private static volatile String pendingCallsign = "";
    private static final CopyOnWriteArrayList<StationInfo> stations = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<String> pendingCallers = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<String> liveCallers = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<TextEntry> textLog = new CopyOnWriteArrayList<>();

    // canOperate: whether the player may bring the station up (owner or op)
    public record StationInfo(String callsign, boolean isUp, boolean canOperate) {
    }

    public record TextEntry(String from, String message) {
    }

    public static void setTunedCallsign(String callsign) {
        tunedCallsign = callsign == null ? "" : callsign;
    }

    public static void setHostState(String callsign, boolean isStationHost) {
        final var cs = callsign == null ? "" : callsign;
        if (!hostCallsign.equals(cs)) {
            // hosting a different station (or nothing) starts with an empty
            // call log and text log
            hostCallsign = cs;
            clearHostLogs();
        }
        // the host state is also set for callers on a live call, and a clear
        // never carries the flag: it only applies while in the host state
        stationHost = isStationHost && !cs.isEmpty();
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

    /**
     * Replaces the call log of the hosted station (pending + live callers)
     */
    public static void setCallLog(List<String> pending, List<String> live) {
        pendingCallers.clear();
        liveCallers.clear();
        if (pending != null) {
            pendingCallers.addAll(pending);
        }
        if (live != null) {
            liveCallers.addAll(live);
        }
    }

    /**
     * Appends one entry to the host's rolling text log, keeping only the most
     * recent MAX_TEXT_ENTRIES entries
     */
    public static void addTextEntry(String from, String message) {
        textLog.add(new TextEntry(from == null ? "" : from, message == null ? "" : message));
        while (textLog.size() > MAX_TEXT_ENTRIES) {
            textLog.remove(0);
        }
    }

    public static void clearHostLogs() {
        pendingCallers.clear();
        liveCallers.clear();
        textLog.clear();
    }

    public static void reset() {
        tunedCallsign = "";
        hostCallsign = "";
        stationHost = false;
        pendingCallsign = "";
        stations.clear();
        clearHostLogs();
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

    public static List<String> getPendingCallers() {
        return List.copyOf(pendingCallers);
    }

    public static List<String> getLiveCallers() {
        return List.copyOf(liveCallers);
    }

    public static List<TextEntry> getTextLog() {
        return List.copyOf(textLog);
    }

    public static boolean isTunedIn() {
        return !tunedCallsign.isEmpty();
    }

    public static boolean isHosting() {
        // true while actually hosting a station AND while being a caller on a
        // live call of one (the caller sees the same host state)
        return !hostCallsign.isEmpty();
    }

    public static boolean isStationHost() {
        // true only while actually hosting a station, not for callers on a
        // live call; the host log panel is shown for this state
        return isHosting() && stationHost;
    }

    public static boolean isPending() {
        return !pendingCallsign.isEmpty();
    }
}
