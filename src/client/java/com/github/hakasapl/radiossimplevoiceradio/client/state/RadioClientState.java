package com.github.hakasapl.radiossimplevoiceradio.client.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.network.HostCallLogPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.HostTextEntryPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.PlayerStatePayload;
import com.github.hakasapl.radiossimplevoiceradio.network.StationListPayload;

/**
 * The latest state the server sent. Everything here is replaced as a whole and
 * never changed in place, so comparing references is enough to notice a change.
 * Only used on the client thread.
 */
public final class RadioClientState {
    // rolling text log for the host's text log panel
    private static final int MAX_TEXT_ENTRIES = 100;

    private static PlayerStatePayload player = PlayerStatePayload.EMPTY;
    private static StationListPayload stations = new StationListPayload(List.of());
    private static HostCallLogPayload callLog = HostCallLogPayload.EMPTY;
    private static List<HostTextEntryPayload> textLog = List.of();

    private RadioClientState() {
    }

    public static void setPlayer(PlayerStatePayload newPlayer) {
        if (!newPlayer.live().equals(player.live())) {
            // a different station (or none) starts with empty logs
            callLog = HostCallLogPayload.EMPTY;
            textLog = List.of();
        }
        player = newPlayer;
    }

    public static void setStations(StationListPayload newStations) {
        stations = newStations;
    }

    public static void setCallLog(HostCallLogPayload newCallLog) {
        callLog = newCallLog;
    }

    public static void addTextEntry(HostTextEntryPayload entry) {
        final var entries = new ArrayList<>(textLog);
        entries.add(entry);
        if (entries.size() > MAX_TEXT_ENTRIES) {
            entries.removeFirst();
        }
        textLog = Collections.unmodifiableList(entries);
    }

    public static void reset() {
        setPlayer(PlayerStatePayload.EMPTY);
        stations = new StationListPayload(List.of());
    }

    public static PlayerStatePayload getPlayer() {
        return player;
    }

    public static StationListPayload getStations() {
        return stations;
    }

    public static HostCallLogPayload getCallLog() {
        return callLog;
    }

    public static List<HostTextEntryPayload> getTextLog() {
        return textLog;
    }
}
