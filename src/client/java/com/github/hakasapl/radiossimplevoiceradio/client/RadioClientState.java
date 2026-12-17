package com.github.hakasapl.radiossimplevoiceradio.client;

public class RadioClientState {
    private static volatile String tunedCallsign = "";

    public static void setTunedCallsign(String callsign) {
        tunedCallsign = callsign == null ? "" : callsign;
    }

    public static String getTunedCallsign() {
        return tunedCallsign;
    }

    public static boolean isTunedIn() {
        return !tunedCallsign.isEmpty();
    }
}