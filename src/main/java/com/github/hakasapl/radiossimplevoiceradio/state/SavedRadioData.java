package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;

public class SavedRadioData extends SavedData {
    //
    // SINGLETON
    //
    private static SavedRadioData INSTANCE;

    public static SavedRadioData getSingleton() {
        if (INSTANCE == null) {
            INSTANCE = new SavedRadioData();
        }

        return INSTANCE;
    }

    public static void updateServer() {
        var server = RadiosSimpleVoiceRadio.SERVER;
        if (server == null) {
            RadiosSimpleVoiceRadio.LOGGER.error("Unable to restore RSVR state!");
            return;
        }

        var savedState = server.getDataStorage().computeIfAbsent(TYPE);
        getSingleton().setStations(savedState.getStations());
    }

    //
    // INSTANCE VARS
    //
    private List<RadioStation> stations;

    //
    // CODEC and TYPE
    //
    private static final Codec<SavedRadioData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // MAX 16 fields here
            RadioStation.CODEC.listOf().fieldOf("stations").forGetter(SavedRadioData::getStations))
            .apply(instance, SavedRadioData::new));

    private static final SavedDataType<SavedRadioData> TYPE = new SavedDataType<>(
            RadiosSimpleVoiceRadio.id("radio-data"),
            SavedRadioData::new,
            CODEC,
            null);

    public SavedRadioData() {
        this.stations = new ArrayList<>();
    }

    public SavedRadioData(List<RadioStation> stations) {
        this.stations = stations;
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
            return true;
        }

        return false;

    }

    public boolean removeStation(RadioStation delStation) {
        if (stations.remove(delStation)) {
            setDirty();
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

    public void setStations(List<RadioStation> newStations) {
        stations = newStations;
    }
}
