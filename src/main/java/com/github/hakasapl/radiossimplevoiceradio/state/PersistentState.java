package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class PersistentState extends SavedData {
    private static final Codec<PersistentState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // MAX 16 fields here
            RadioStation.CODEC.listOf().fieldOf("stations").forGetter(state -> state.stations))
            .apply(instance, PersistentState::new));

    private static final SavedDataType<PersistentState> TYPE = new SavedDataType<>(
            RadiosSimpleVoiceRadio.id("radio-data"),
            PersistentState::new,
            CODEC,
            null);

    // set while a server is running
    private static volatile @Nullable PersistentState instance;

    // in singleplayer the jukebox menu also reads this from the client thread
    private final List<RadioStation> stations = new CopyOnWriteArrayList<>();

    public PersistentState() {
    }

    private PersistentState(List<RadioStation> stations) {
        for (final var station : stations) {
            // ignore corrupt stations (no UUID)
            if (station.getOwnerUUID() != null) {
                this.stations.add(station);
            }
        }
    }

    public static void load(MinecraftServer server) {
        instance = server.getDataStorage().computeIfAbsent(TYPE);
    }

    public static void unload() {
        instance = null;
    }

    /**
     * Whether a server is running, which on a client is only in singleplayer
     */
    public static boolean isLoaded() {
        return instance != null;
    }

    /**
     * All stations, or none while no server is running
     */
    public static List<RadioStation> getStations() {
        final var state = instance;
        return state == null ? List.of() : state.stations;
    }

    @Nullable
    public static RadioStation findStation(String callsign) {
        for (final var station : getStations()) {
            if (station.getCallsign().equalsIgnoreCase(callsign)) {
                return station;
            }
        }

        return null;
    }

    /**
     * @return false if the callsign is taken
     */
    public static boolean addStation(RadioStation station) {
        final var state = instance;
        if (state == null || findStation(station.getCallsign()) != null) {
            return false;
        }

        state.stations.add(station);
        state.setDirty();
        RadioNetworking.syncStationList();
        return true;
    }

    public static void removeStation(RadioStation station) {
        final var state = instance;
        if (state != null && state.stations.remove(station)) {
            state.setDirty();
            RadioNetworking.syncStationList();
        }
    }

    /**
     * Saves the stations with the next world save
     */
    public static void markChanged() {
        final var state = instance;
        if (state != null) {
            state.setDirty();
        }
    }
}
