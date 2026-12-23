package com.github.hakasapl.radiossimplevoiceradio.util;

public class Validation {
    public static boolean validateCallsign(String callsign) {
        // check that length is 4
        if (callsign.length() != 4) {
            return false;
        }

        // check that all chars are ascii letters
        for (char c : callsign.toCharArray()) {
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'))) {
                return false;
            }
        }

        return true;
    }
}
