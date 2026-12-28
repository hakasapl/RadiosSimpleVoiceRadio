package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.state.DiscChannelManager;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;

public class RadioStation {
    // STATIC VARS (they do not change across sessions)
    private String callsign;
    private String owner;
    private UUID ownerUUID;

    // DYNAMIC VARS (they are reset and change on every session)
    private RSVRPlayer host;
    private boolean isUp;
    private StaticAudioChannel staticChannel;
    private CopyOnWriteArrayList<RSVRPlayer> staticListeners;
    private CopyOnWriteArrayList<LocationalAudioChannel> discChannels;
    private CopyOnWriteArrayList<RSVRPlayer> callers;
    private CopyOnWriteArrayList<RSVRPlayer> pendingCallers;

    public RadioStation(String callsign, String owner, UUID ownerUUID) {
        this.callsign = callsign;
        this.owner = owner;
        this.ownerUUID = ownerUUID;
        this.host = null;
        this.isUp = false;
        this.staticChannel = null;
        this.staticListeners = new CopyOnWriteArrayList<>();
        this.discChannels = new CopyOnWriteArrayList<>();
        this.callers = new CopyOnWriteArrayList<>();
        this.pendingCallers = new CopyOnWriteArrayList<>();
    }

    public String getCallsign() {
        return callsign;
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public String getOwnerUUIDStr() {
        // a null ownerUUID means the station is corrupt
        return (ownerUUID == null) ? "" : ownerUUID.toString();
    }

    public String getOwner() {
        return owner;
    }

    public RSVRPlayer getHost() {
        return host;
    }

    public boolean isUp() {
        return isUp;
    }

    public StaticAudioChannel getStaticChannel() {
        return staticChannel;
    }

    public List<RSVRPlayer> getStaticListeners() {
        return staticListeners;
    }

    public CopyOnWriteArrayList<LocationalAudioChannel> getDiscChannels() {
        return discChannels;
    }

    public List<RSVRPlayer> getCallers() {
        return callers;
    }

    public List<RSVRPlayer> getPendingCallers() {
        return pendingCallers;
    }

    public boolean bringUp(RSVRPlayer host) {
        if (isUp()) {
            return false;
        }

        final var serverAPI = RadiosSimpleVoiceRadioVoicechatPlugin.voicechatServerApi;
        if (serverAPI == null) {
            return false;
        }

        this.host = host;

        final var channelUUID = UUID.randomUUID();
        final var channel = serverAPI.createStaticAudioChannel(channelUUID);
        channel.setBypassGroupIsolation(true);
        channel.setCategory(RadiosSimpleVoiceRadioVoicechatPlugin.RADIO_STATIC_CATEGORY);
        channel.addTarget(host.getVoicechatConnection());
        staticChannel = channel;

        RadioNetworking.syncHostState(host, getCallsign(), true);

        // the host's call log starts empty with the new station
        RadioNetworking.syncCallLog(host);

        isUp = true;

        // the station is on the air now, let every client update its station list
        RadioNetworking.broadcastStationList();

        return true;
    }

    public boolean bringDown() {
        if (!isUp()) {
            // already down
            return false;
        }

        // tell everyone who was listening we are going down
        for (final var listener : this.staticListeners) {
            RadioNetworking.syncTunedState(listener, null);
        }

        // tell everyone who was called in they are no longer hosting
        for (final var caller : this.callers) {
            RadioNetworking.syncHostState(caller, null, false);
        }

        // tell everyone with a pending call it is gone
        for (final var pendingCaller : this.pendingCallers) {
            RadioNetworking.syncPendingCall(pendingCaller, null);
        }

        this.callers.clear();
        this.pendingCallers.clear();

        this.staticChannel.clearTargets();
        this.staticListeners.clear();
        this.staticChannel.flush();
        this.staticChannel = null;

        DiscChannelManager.clearStationChannels(this);
        for (final var c : getDiscChannels()) {
            c.flush();
        }
        discChannels.clear();

        // must notify the host before nulling it out, since the sync
        // method is a no-op for a null player
        RadioNetworking.syncHostState(host, null, false);
        this.host = null;

        isUp = false;

        // the station is off the air now, let every client update its station list
        RadioNetworking.broadcastStationList();

        return true;
    }

    public boolean addStaticListener(RSVRPlayer newListener) {
        if (!isUp()) {
            // station is down
            return false;
        }

        if (staticListeners.contains(newListener)) {
            // already tuned in
            return false;
        }

        if (staticListeners.add(newListener)) {
            getStaticChannel().addTarget(newListener.getVoicechatConnection());
            RadioNetworking.syncTunedState(newListener, callsign);
            return true;
        }

        return false;
    }

    public boolean delStaticListener(RSVRPlayer oldListener) {
        if (!isUp()) {
            // station is down
            return false;
        }

        if (staticListeners.remove(oldListener)) {
            getStaticChannel().removeTarget(oldListener.getVoicechatConnection());
            RadioNetworking.syncTunedState(oldListener, null);
            return true;
        }

        return false;
    }

    public boolean isStaticListener(RSVRPlayer listener) {
        if (!isUp()) {
            // station is down
            return false;
        }

        return staticListeners.contains(listener);
    }

    public boolean refreshPlayerConnection(RSVRPlayer oldPlayer, RSVRPlayer newPlayer) {
        if (!isUp() || oldPlayer == null || newPlayer == null) {
            return false;
        }

        final boolean present = host.equals(oldPlayer)
                || callers.contains(oldPlayer)
                || pendingCallers.contains(oldPlayer)
                || staticListeners.contains(oldPlayer);
        if (!present) {
            return false;
        }

        // the static channel targets the host and every listener's connection
        if (host.equals(oldPlayer) || staticListeners.contains(oldPlayer)) {
            staticChannel.removeTarget(oldPlayer.getVoicechatConnection());
            staticChannel.addTarget(newPlayer.getVoicechatConnection());
        }

        if (host.equals(oldPlayer)) {
            host = newPlayer;
        }

        if (callers.remove(oldPlayer)) {
            callers.add(newPlayer);
        }

        if (pendingCallers.remove(oldPlayer)) {
            pendingCallers.add(newPlayer);
        }

        if (staticListeners.remove(oldPlayer)) {
            staticListeners.add(newPlayer);
        }

        return true;
    }

    private boolean addCaller(RSVRPlayer newCaller) {
        if (!isUp()) {
            return false;
        }

        // if result is false that's fine, they were already tuned in
        addStaticListener(newCaller);
        if (callers.add(newCaller)) {
            // the caller is in the host state (they can see the station screen
            // actions and the host indicator), but is not the station host
            RadioNetworking.syncHostState(newCaller, getCallsign(), false);
            return true;
        }

        return false;
    }

    public boolean delCaller(RSVRPlayer oldCaller) {
        if (!isUp()) {
            return false;
        }

        // we DO NOT remove their static listener here since they should stay as a tuner
        // after hanging up
        // delStaticListener(oldCaller);
        if (callers.remove(oldCaller)) {
            RadioNetworking.syncHostState(oldCaller, null, false);
            return true;
        }

        return false;
    }

    public boolean isCaller(RSVRPlayer caller) {
        if (!isUp()) {
            return false;
        }

        return callers.contains(caller);
    }

    public boolean addPendingCaller(RSVRPlayer newPendingCaller) {
        if (!isUp()) {
            return false;
        }

        return pendingCallers.add(newPendingCaller);
    }

    public boolean delPendingCaller(RSVRPlayer oldPendingCaller) {
        if (!isUp()) {
            return false;
        }

        return pendingCallers.remove(oldPendingCaller);
    }

    public boolean isPendingCaller(RSVRPlayer pendingCaller) {
        if (!isUp()) {
            return false;
        }

        return pendingCallers.contains(pendingCaller);
    }

    public boolean acceptPendingCaller(RSVRPlayer pendingCaller) {
        delPendingCaller(pendingCaller);
        return addCaller(pendingCaller);
    }

    public boolean addDiscChannel(LocationalAudioChannel discChannel) {
        if (discChannel == null || discChannels.contains(discChannel)) {
            return false;
        }

        return discChannels.add(discChannel);
    }

    public boolean delDiscChannel(LocationalAudioChannel discChannel) {
        if (discChannel == null) {
            return false;
        }

        return discChannels.remove(discChannel);
    }

    public boolean isDiscChannel(LocationalAudioChannel discChannel) {
        return discChannel != null && discChannels.contains(discChannel);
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

        // we consider radio stations equal on callsign only (case-insensitive),
        // other vars are irrelevant
        RadioStation rs = (RadioStation) o;
        if (rs.getCallsign().equalsIgnoreCase(getCallsign())) {
            return true;
        }

        // otherwise not equal
        return false;
    }

    @Override
    public int hashCode() {
        return getCallsign().toLowerCase(Locale.ROOT).hashCode();
    }

    public static final Codec<RadioStation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // MAX 16 fields here
            Codec.STRING.fieldOf("name").forGetter(RadioStation::getCallsign),
            Codec.STRING.fieldOf("owner").forGetter(RadioStation::getOwner),
            Codec.STRING.fieldOf("owneruuid").forGetter(RadioStation::getOwnerUUIDStr))
            .apply(instance, RadioStation::decode));

    private static RadioStation decode(String callsign, String owner, String ownerUUID) {
        UUID parsed;
        try {
            parsed = UUID.fromString(ownerUUID);
        } catch (IllegalArgumentException e) {
            RadiosSimpleVoiceRadio.LOGGER.warn(
                    "Station {} has a corrupted owneruuid in saved data ('{}'), it will not load",
                    callsign, ownerUUID);
            parsed = null;
        }
        return new RadioStation(callsign, owner, parsed);
    }
}
