package com.github.hakasapl.radiossimplevoiceradio.client;

public class RadioClientState {
    private static volatile String tunedCallsign = "";
    private static volatile String hostCallsign = "";

    public static void setTunedCallsign(String callsign) {
        tunedCallsign = callsign == null ? "" : callsign;
    }

    public static void setHostCallsign(String callsign) {
        hostCallsign = callsign == null ? "" : callsign;
    }

    public static void reset() {
        tunedCallsign = "";
        hostCallsign = "";
    }

    public static String getTunedCallsign() {
        return tunedCallsign;
    }

    public static String getHostCallsign() {
        return hostCallsign;
    }

    public static boolean isTunedIn() {
        return !tunedCallsign.isEmpty();
    }

    public static boolean isHosting() {
        return !hostCallsign.isEmpty();
    }
}