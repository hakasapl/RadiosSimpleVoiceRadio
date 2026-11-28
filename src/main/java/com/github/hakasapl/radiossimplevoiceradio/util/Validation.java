package com.github.hakasapl.radiossimplevoiceradio.util;

public class Validation {
    public static boolean validateCallsign(String callsign) {
        // check that length is 4
        if (callsign.length() != 4) {
            return false;
        }

        // check that all chars are letters
        for (char c : callsign.toCharArray()) {
            if (!(Character.isLetter(c))) {
                return false;
            }
        }

        return true;
    }
}
