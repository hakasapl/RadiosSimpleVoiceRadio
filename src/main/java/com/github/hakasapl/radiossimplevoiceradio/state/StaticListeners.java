package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.HashMap;

import de.maxhenkel.voicechat.api.VoicechatConnection;

import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

public class StaticListeners {
    private static HashMap<VoicechatConnection, RadioStation> listeners = new HashMap<>();

    /**
     * Add listener
     * 
     * @param vc new voicechatconnection
     * @param s  RadioStation being listened to by vc
     * @return true when vc was tuned into the station
     */
    public static boolean tuneInListener(VoicechatConnection vc, RadioStation s) {
        // cleanup current tune state
        tuneOutListener(vc);

        if (s == null) {
            return false;
        }

        final var ac = s.getStaticChannel();
        if (ac == null) {
            return false;
        }

        ac.addTarget(vc);
        listeners.put(vc, s);
        return true;
    }

    /**
     * Delete listener
     * 
     * @param vc voicechatconnection being removed
     * @return true if vc was disconnected from a station
     */
    public static boolean tuneOutListener(VoicechatConnection vc) {
        final var s = getListeningTo(vc);
        if (s == null) {
            return false;
        }

        final var ac = s.getStaticChannel();
        if (ac == null) {
            return false;
        }

        ac.removeTarget(vc);
        listeners.remove(vc);
        return true;
    }

    /**
     * Get station the listener is listening to, or null
     * 
     * @param vc voicechatconnection to query
     * @return RadioStation that vc is listening to, or null
     */
    public static RadioStation getListeningTo(VoicechatConnection vc) {
        if (listeners.containsKey(vc)) {
            return listeners.get(vc);
        }

        return null;
    }

    public static HashMap<VoicechatConnection, RadioStation> getAllListeners() {
        return listeners;
    }

    /**
     * Clear all listeners
     */
    public static void clearAllListeners() {
        for (final var l : getAllListeners().keySet()) {
            tuneOutListener(l);
        }
    }
}
