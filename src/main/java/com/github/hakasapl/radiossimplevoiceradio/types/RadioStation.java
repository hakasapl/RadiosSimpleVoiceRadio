package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;

/**
 * A radio station. Stations are only changed on the server thread, and every
 * change also updates the clients it affects. The voice chat thread only uses
 * {@link #getLive(UUID)} and {@link #broadcast}, which are safe to call from it.
 */
public class RadioStation {
    public static final Codec<RadioStation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // MAX 16 fields here
            Codec.STRING.fieldOf("name").forGetter(RadioStation::getCallsign),
            Codec.STRING.fieldOf("owner").forGetter(RadioStation::getOwner),
            Codec.STRING.fieldOf("owneruuid").forGetter(station -> station.ownerUUID.toString()))
            .apply(instance, RadioStation::decode));

    // the station each player is currently on the air with, as host or caller
    private static final Map<UUID, RadioStation> LIVE = new ConcurrentHashMap<>();

    // STATIC VARS (they do not change across sessions)
    private final String callsign;
    private final String owner;
    private final UUID ownerUUID;

    // DYNAMIC VARS (they are reset and change on every session)
    // the station is up while it has a host
    private volatile RSVRPlayer host;
    private final Set<RSVRPlayer> listeners = new LinkedHashSet<>();
    private final Set<RSVRPlayer> callers = new LinkedHashSet<>();
    private final Set<RSVRPlayer> pendingCallers = new LinkedHashSet<>();
    private final Set<RadioJukebox> jukeboxes = ConcurrentHashMap.newKeySet();
    // Every speaker gets their own channel, the same way voice chat groups do
    // it: a channel is a single audio stream, so two people talking at once
    // cannot share one.
    private final Map<UUID, StaticAudioChannel> speakerChannels = new ConcurrentHashMap<>();

    public RadioStation(String callsign, String owner, UUID ownerUUID) {
        this.callsign = callsign;
        this.owner = owner;
        this.ownerUUID = ownerUUID;
    }

    private static RadioStation decode(String callsign, String owner, String ownerUUID) {
        UUID parsed = null;
        try {
            parsed = UUID.fromString(ownerUUID);
        } catch (IllegalArgumentException e) {
            RadiosSimpleVoiceRadio.LOGGER.warn(
                    "Station {} has a corrupted owneruuid in saved data ('{}'), it will not load",
                    callsign, ownerUUID);
        }
        return new RadioStation(callsign, owner, parsed);
    }

    /**
     * The station a player is on the air with, either as host or as caller
     */
    @Nullable
    public static RadioStation getLive(UUID player) {
        return LIVE.get(player);
    }

    @Nullable
    public static RadioStation getLive(RSVRPlayer player) {
        return LIVE.get(player.getUUID());
    }

    /**
     * The station a player is hosting
     */
    @Nullable
    public static RadioStation getHosted(RSVRPlayer player) {
        final var station = getLive(player);
        return station != null && player.equals(station.host) ? station : null;
    }

    public static void clearLive() {
        LIVE.clear();
    }

    public String getCallsign() {
        return callsign;
    }

    public String getOwner() {
        return owner;
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    @Nullable
    public RSVRPlayer getHost() {
        return host;
    }

    public boolean isUp() {
        return host != null;
    }

    public Collection<RSVRPlayer> getCallers() {
        return Collections.unmodifiableSet(callers);
    }

    public Collection<RSVRPlayer> getPendingCallers() {
        return Collections.unmodifiableSet(pendingCallers);
    }

    public boolean isListener(RSVRPlayer player) {
        return listeners.contains(player);
    }

    public boolean isPendingCaller(RSVRPlayer player) {
        return pendingCallers.contains(player);
    }

    public boolean bringUp(RSVRPlayer newHost) {
        if (isUp() || !addSpeaker(newHost)) {
            return false;
        }

        host = newHost;
        RadioNetworking.syncPlayerState(newHost);
        RadioNetworking.broadcastStationList();
        return true;
    }

    public void bringDown() {
        if (!isUp()) {
            return;
        }

        // callers are always listeners as well
        final var affected = new LinkedHashSet<>(listeners);
        affected.addAll(pendingCallers);
        affected.add(host);

        jukeboxes.forEach(RadioJukebox::turnOff);
        speakerChannels.keySet().forEach(this::removeSpeaker);
        listeners.clear();
        callers.clear();
        pendingCallers.clear();
        host = null;

        affected.forEach(RadioNetworking::syncPlayerState);
        RadioNetworking.broadcastStationList();
    }

    public boolean addListener(RSVRPlayer player) {
        if (!isUp() || !listeners.add(player)) {
            return false;
        }

        speakerChannels.forEach((speaker, channel) -> {
            if (!speaker.equals(player.getUUID())) {
                channel.addTarget(player.getVoicechatConnection());
            }
        });
        RadioNetworking.syncPlayerState(player);
        return true;
    }

    public boolean removeListener(RSVRPlayer player) {
        if (!listeners.remove(player)) {
            return false;
        }

        speakerChannels.values().forEach(channel -> channel.removeTarget(player.getVoicechatConnection()));
        RadioNetworking.syncPlayerState(player);
        return true;
    }

    public boolean addPendingCaller(RSVRPlayer player) {
        if (!isUp() || !pendingCallers.add(player)) {
            return false;
        }

        syncCall(player);
        return true;
    }

    public boolean removePendingCaller(RSVRPlayer player) {
        if (!pendingCallers.remove(player)) {
            return false;
        }

        syncCall(player);
        return true;
    }

    /**
     * Puts a pending caller on the air, which also tunes them in
     */
    public boolean acceptPendingCaller(RSVRPlayer player) {
        if (!pendingCallers.contains(player) || !addSpeaker(player)) {
            return false;
        }

        pendingCallers.remove(player);
        callers.add(player);
        addListener(player);
        syncCall(player);
        return true;
    }

    /**
     * Ends a live call. The caller stays tuned in.
     */
    public boolean removeCaller(RSVRPlayer player) {
        if (!callers.remove(player)) {
            return false;
        }

        removeSpeaker(player.getUUID());
        syncCall(player);
        return true;
    }

    /**
     * Removes a player who left from everything they were doing on this station
     */
    public void removePlayer(RSVRPlayer player) {
        if (player.equals(host)) {
            bringDown();
            return;
        }

        removeCaller(player);
        removePendingCaller(player);
        removeListener(player);
    }

    void addJukebox(RadioJukebox jukebox) {
        jukeboxes.add(jukebox);
    }

    void removeJukebox(RadioJukebox jukebox) {
        jukeboxes.remove(jukebox);
    }

    /**
     * Sends a speaker's voice to every listener and radio jukebox
     */
    public void broadcast(UUID speaker, MicrophonePacket packet) {
        final var channel = speakerChannels.get(speaker);
        if (channel == null) {
            return;
        }

        channel.send(packet);
        for (final var jukebox : jukeboxes) {
            jukebox.send(speaker, packet);
        }
    }

    private boolean addSpeaker(RSVRPlayer speaker) {
        final var serverApi = RadiosSimpleVoiceRadioVoicechatPlugin.voicechatServerApi;
        final var channel = serverApi == null ? null : serverApi.createStaticAudioChannel(UUID.randomUUID());
        if (channel == null) {
            return false;
        }

        channel.setBypassGroupIsolation(true);
        channel.setCategory(RadiosSimpleVoiceRadioVoicechatPlugin.RADIO_STATIC_CATEGORY);

        // everyone but the speaker hears them
        final var audience = new LinkedHashSet<>(listeners);
        if (host != null) {
            audience.add(host);
        }
        audience.remove(speaker);
        audience.forEach(player -> channel.addTarget(player.getVoicechatConnection()));

        speakerChannels.put(speaker.getUUID(), channel);
        LIVE.put(speaker.getUUID(), this);
        return true;
    }

    private void removeSpeaker(UUID speaker) {
        LIVE.remove(speaker);
        final var channel = speakerChannels.remove(speaker);
        if (channel != null) {
            channel.flush();
        }
        jukeboxes.forEach(jukebox -> jukebox.removeSpeaker(speaker));
    }

    private void syncCall(RSVRPlayer caller) {
        RadioNetworking.syncPlayerState(caller);
        RadioNetworking.syncCallLog(this);
    }
}
