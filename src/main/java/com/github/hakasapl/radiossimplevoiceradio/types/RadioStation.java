package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class RadioStation {
    private String callsign;
    private String owner;
    private UUID ownerUUID;
    private boolean isUp;

    public RadioStation(String callsign, String owner, UUID ownerUUID) {
        this.callsign = callsign;
        this.owner = owner;
        this.ownerUUID = ownerUUID;
    }

    public RadioStation(String callsign, String owner, String ownerUUID) {
        this.callsign = callsign;
        this.owner = owner;
        this.ownerUUID = UUID.fromString(ownerUUID);
    }

    public String getCallsign() {
        return callsign;
    }

    public void setCallsign(String newName) {
        callsign = newName;
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public String getOwnerUUIDStr() {
        return ownerUUID.toString();
    }

    public void setOwnerUUID(UUID newOwnerUUID) {
        ownerUUID = newOwnerUUID;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String newOwner) {
        owner = newOwner;
    }

    public boolean isUp() {
        return isUp;
    }

    public void setUp(boolean newIsUp) {
        isUp = newIsUp;
    }

    @Override
    public boolean equals(Object o) {
        // if itself, is equal
        if (o == this) {
            return true;
        }

        // if not a radio station object, not equal
        if (!(o instanceof RadioStation)) {
            return false;
        }

        // we consider radio stations equal on callsign only, other vars are irrelevant
        RadioStation rs = (RadioStation) o;
        if (rs.getCallsign() == getCallsign()) {
            return true;
        }

        // otherwise not equal
        return false;
    }

    public static final Codec<RadioStation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // MAX 16 fields here
            Codec.STRING.fieldOf("name").forGetter(RadioStation::getCallsign),
            Codec.STRING.fieldOf("owner").forGetter(RadioStation::getOwner),
            Codec.STRING.fieldOf("owneruuid").forGetter(RadioStation::getOwnerUUIDStr))
            .apply(instance, RadioStation::new));
}
