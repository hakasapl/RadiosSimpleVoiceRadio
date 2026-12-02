package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.ArrayList;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.audiochannel.AudioChannel;
import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;

public class RadioStation {
    private String callsign;
    private String owner;
    private UUID ownerUUID;
    private boolean isUp;
    private ArrayList<AudioChannel> channels;
    private ArrayList<VoicechatConnection> staticListeners;

    public RadioStation(String callsign, String owner, UUID ownerUUID) {
        this.callsign = callsign;
        this.owner = owner;
        this.ownerUUID = ownerUUID;
        this.channels = new ArrayList<>();
        this.staticListeners = new ArrayList<>();
    }

    public RadioStation(String callsign, String owner, String ownerUUID) {
        this.callsign = callsign;
        this.owner = owner;
        this.ownerUUID = UUID.fromString(ownerUUID);
        this.channels = new ArrayList<>();
        this.staticListeners = new ArrayList<>();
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

    public ArrayList<AudioChannel> getAudioChannels() {
        return channels;
    }

    public boolean addAudioChannel(AudioChannel newChannel) {
        if (newChannel instanceof StaticAudioChannel && getStaticChannel() != null) {
            // 2 static audio channels are not allowed - 1 per station
            return false;
        }

        return channels.add(newChannel);
    }

    public boolean delAudioChannel(AudioChannel oldChannel) {
        if (oldChannel instanceof StaticAudioChannel) {
            // deleting the static audio channel, clear listeners too
            staticListeners.clear();
        }

        return channels.remove(oldChannel);
    }

    public ArrayList<VoicechatConnection> getStaticListeners() {
        return staticListeners;
    }

    public boolean addStaticListener(VoicechatConnection newVc) {
        final var staticAudioChannel = getStaticChannel();
        if (staticAudioChannel == null) {
            return false;
        }

        for (final var vc : getStaticListeners()) {
            if (vc.getPlayer().equals(newVc.getPlayer())) {
                // already exists
                return false;
            }
        }

        staticAudioChannel.addTarget(newVc);
        return staticListeners.add(newVc);
    }

    public boolean delStaticListener(VoicechatConnection oldVc) {
        final var staticAudioChannel = getStaticChannel();
        if (staticAudioChannel == null) {
            return false;
        }

        for (final var vc : getStaticListeners()) {
            if (vc.getPlayer().equals(oldVc.getPlayer())) {
                // found it
                staticAudioChannel.removeTarget(vc);
                return staticListeners.remove(vc);
            }
        }

        return false;
    }

    public StaticAudioChannel getStaticChannel() {
        for (final var c : getAudioChannels()) {
            if (!(c instanceof StaticAudioChannel)) {
                continue;
            }

            return (StaticAudioChannel) c;
        }

        return null;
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
