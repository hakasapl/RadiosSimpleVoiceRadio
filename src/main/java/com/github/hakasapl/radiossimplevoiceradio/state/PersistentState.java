package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

public class PersistentState extends SavedData {
    //
    // SINGLETON
    //
    public static PersistentState getSingleton() {
        var server = RadiosSimpleVoiceRadio.SERVER;
        if (server == null) {
            RadiosSimpleVoiceRadio.LOGGER.debug("RSVR state requested before the server reference was set");
            return null;
        }

        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    //
    // INSTANCE VARS
    //
    private CopyOnWriteArrayList<RadioStation> stations = new CopyOnWriteArrayList<>();

    //
    // CODEC and TYPE
    //
    private static final Codec<PersistentState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // MAX 16 fields here
            RadioStation.CODEC.listOf().fieldOf("stations").forGetter(PersistentState::getStations))
            .apply(instance, PersistentState::new));

    private static final SavedDataType<PersistentState> TYPE = new SavedDataType<>(
            RadiosSimpleVoiceRadio.id("radio-data"),
            PersistentState::new,
            CODEC,
            null);

    public PersistentState() {
        this.stations.clear();
    }

    public PersistentState(List<RadioStation> stations) {
        this.stations.clear();
        for (final var station : stations) {
            // ignore corrupt stations (no UUID)
            if (station.getOwnerUUID() == null) {
                continue;
            }
            this.stations.add(station);
        }
    }

    public List<RadioStation> getStations() {
        return stations;
    }

    public boolean addStation(RadioStation newStation) {
        // check if station already exists
        for (var s : getStations()) {
            if (s.getCallsign().equalsIgnoreCase(newStation.getCallsign())) {
                // already in the list, return false
                return false;
            }
        }

        if (stations.add(newStation)) {
            setDirty();

            // a new station exists, let every client update its station list
            RadioNetworking.broadcastStationList();

            return true;
        }

        return false;

    }

    public boolean removeStation(RadioStation delStation) {
        if (stations.remove(delStation)) {
            setDirty();

            // a station went away, let every client update its station list
            RadioNetworking.broadcastStationList();

            return true;
        }

        return false;
    }

    public RadioStation getStation(String callsign) {
        for (var s : getStations()) {
            if (s.getCallsign().equalsIgnoreCase(callsign)) {
                return s;
            }
        }

        return null;
    }
}
