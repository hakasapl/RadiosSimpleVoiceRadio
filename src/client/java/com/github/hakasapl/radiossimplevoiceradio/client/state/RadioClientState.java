package com.github.hakasapl.radiossimplevoiceradio.client.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.network.HostCallLogPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.HostTextEntryPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.PlayerStatePayload;
import com.github.hakasapl.radiossimplevoiceradio.network.StationListPayload;

import net.minecraft.util.Util;

/**
 * The latest state the server sent. Everything here is replaced as a whole and
 * never changed in place, so comparing references is enough to notice a change.
 * Only used on the client thread.
 */
public final class RadioClientState {
    /**
     * The callers of the station the player is hosting
     */
    public record CallLog(List<String> pending, List<LiveCaller> live) {
        private static final CallLog EMPTY = new CallLog(List.of(), List.of());
    }

    /**
     * @param since when they went on the air
     */
    public record LiveCaller(String username, long since) {
    }

    // rolling text log for the host's text log panel
    private static final int MAX_TEXT_ENTRIES = 100;

    // until the server sends the list, which it does when the screen opens
    public static final StationListPayload UNKNOWN_STATIONS = new StationListPayload(List.of(), false);

    private static PlayerStatePayload player = PlayerStatePayload.EMPTY;
    private static StationListPayload stations = UNKNOWN_STATIONS;
    private static CallLog callLog = CallLog.EMPTY;
    private static List<HostTextEntryPayload> textLog = List.of();
    // everyone tuned into the station the player is hosting
    private static List<String> listeners = List.of();

    private RadioClientState() {
    }

    public static void setPlayer(PlayerStatePayload newPlayer) {
        if (!newPlayer.live().equals(player.live())) {
            // a different station (or none) starts empty
            callLog = CallLog.EMPTY;
            textLog = List.of();
            listeners = List.of();
        }
        player = newPlayer;
    }

    public static void setStations(StationListPayload newStations) {
        stations = newStations;
    }

    public static void setCallLog(HostCallLogPayload newCallLog) {
        // the server sends every change right away, so who is new went live now
        final long now = Util.getMillis();
        final var live = newCallLog.live().stream()
                .map(username -> callLog.live().stream()
                        .filter(caller -> caller.username().equals(username))
                        .findFirst()
                        .orElseGet(() -> new LiveCaller(username, now)))
                .toList();
        callLog = new CallLog(newCallLog.pending(), live);
    }

    public static void addTextEntry(HostTextEntryPayload entry) {
        final var entries = new ArrayList<>(textLog);
        entries.add(entry);
        if (entries.size() > MAX_TEXT_ENTRIES) {
            entries.removeFirst();
        }
        textLog = Collections.unmodifiableList(entries);
    }

    public static void setListeners(List<String> usernames) {
        listeners = usernames;
    }

    public static void reset() {
        setPlayer(PlayerStatePayload.EMPTY);
        stations = UNKNOWN_STATIONS;
    }

    public static PlayerStatePayload getPlayer() {
        return player;
    }

    public static StationListPayload getStations() {
        return stations;
    }

    public static CallLog getCallLog() {
        return callLog;
    }

    public static List<HostTextEntryPayload> getTextLog() {
        return textLog;
    }

    public static List<String> getListeners() {
        return listeners;
    }
}
