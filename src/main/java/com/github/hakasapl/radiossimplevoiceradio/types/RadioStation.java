package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * A radio station. Stations are only changed on the server thread, and every
 * change also updates the players and clients it affects. The voice chat threads
 * only use {@link #broadcast}.
 */
public final class RadioStation {
    public static final Codec<RadioStation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // MAX 16 fields here
            Codec.STRING.fieldOf("name").forGetter(RadioStation::getCallsign),
            Codec.STRING.fieldOf("owner").forGetter(RadioStation::getOwner),
            Codec.STRING.fieldOf("owneruuid").forGetter(station -> station.ownerUUID.toString()))
            .apply(instance, RadioStation::decode));

    // for both the caller and the host
    private static final Holder<SoundEvent> CALL_ACCEPTED_NOTE = SoundEvents.NOTE_BLOCK_BELL;
    private static final Holder<SoundEvent> CALL_ENDED_NOTE = SoundEvents.NOTE_BLOCK_BASS;

    // STATIC VARS (they do not change across sessions)
    private final String callsign;
    private final @Nullable UUID ownerUUID;
    // the owner's last known name
    private String owner;

    // DYNAMIC VARS (they are reset and change on every session)
    // the station is up while it has a host
    private volatile @Nullable RSVRPlayer host;
    private final Set<RSVRPlayer> listeners = new LinkedHashSet<>();
    private final Set<RSVRPlayer> callers = new LinkedHashSet<>();
    private final Set<RSVRPlayer> pendingCallers = new LinkedHashSet<>();
    private final Set<RadioJukebox> jukeboxes = ConcurrentHashMap.newKeySet();
    // Every speaker gets their own channel, the same way voice chat groups do
    // it: a channel is a single audio stream, so two people talking at once
    // cannot share one.
    private final Map<UUID, StaticAudioChannel> speakerChannels = new ConcurrentHashMap<>();

    public RadioStation(String callsign, String owner, @Nullable UUID ownerUUID) {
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

    public String getCallsign() {
        return callsign;
    }

    public String getOwner() {
        return owner;
    }

    /**
     * The owner, or null if the saved data is corrupted
     */
    @Nullable
    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public boolean isOwner(UUID player) {
        return player.equals(ownerUUID);
    }

    @Nullable
    public RSVRPlayer getHost() {
        return host;
    }

    public boolean isUp() {
        return host != null;
    }

    public Collection<RSVRPlayer> getListeners() {
        return Collections.unmodifiableSet(listeners);
    }

    public Collection<RSVRPlayer> getCallers() {
        return Collections.unmodifiableSet(callers);
    }

    public Collection<RSVRPlayer> getPendingCallers() {
        return Collections.unmodifiableSet(pendingCallers);
    }

    /**
     * Starts broadcasting. A host does not listen to another station.
     */
    public boolean bringUp(RSVRPlayer newHost) {
        if (isUp() || !addSpeaker(newHost)) {
            return false;
        }

        host = newHost;
        // only the owner can host, and may have changed their name
        if (!owner.equals(newHost.getUsername())) {
            owner = newHost.getUsername();
            PersistentState.markChanged();
        }

        leaveTunedStation(newHost);
        RadioNetworking.syncPlayerState(newHost);
        RadioNetworking.syncStationList();
        return true;
    }

    public void bringDown() {
        if (!isUp()) {
            return;
        }

        if (!callers.isEmpty()) {
            host.playNote(CALL_ENDED_NOTE);
            callers.forEach(caller -> caller.playNote(CALL_ENDED_NOTE));
        }

        // callers are always listeners as well
        final var affected = new LinkedHashSet<>(listeners);
        affected.addAll(pendingCallers);
        affected.add(host);

        jukeboxes.forEach(RadioJukebox::turnOff);
        removeSpeaker(host);
        callers.forEach(this::removeSpeaker);
        listeners.forEach(player -> player.setTunedStation(null));
        pendingCallers.forEach(player -> player.setPendingStation(null));
        listeners.clear();
        callers.clear();
        pendingCallers.clear();
        host = null;

        affected.forEach(RadioNetworking::syncPlayerState);
        RadioNetworking.syncStationList();
    }

    /**
     * Tunes a player in, and out of the station they were tuned into before
     */
    public boolean addListener(RSVRPlayer player) {
        if (!isUp() || listeners.contains(player)) {
            return false;
        }

        leaveTunedStation(player);
        listeners.add(player);
        player.setTunedStation(this);

        speakerChannels.forEach((speaker, channel) -> {
            if (!speaker.equals(player.getUUID())) {
                channel.addTarget(player.getVoicechatConnection());
            }
        });
        RadioNetworking.syncPlayerState(player);
        RadioNetworking.syncListeners(this);
        return true;
    }

    public boolean removeListener(RSVRPlayer player) {
        if (!listeners.remove(player)) {
            return false;
        }

        player.setTunedStation(null);
        speakerChannels.values().forEach(channel -> channel.removeTarget(player.getVoicechatConnection()));
        RadioNetworking.syncPlayerState(player);
        RadioNetworking.syncListeners(this);
        return true;
    }

    public boolean addPendingCaller(RSVRPlayer player) {
        if (!isUp() || !pendingCallers.add(player)) {
            return false;
        }

        player.setPendingStation(this);
        syncCall(player);
        return true;
    }

    public boolean removePendingCaller(RSVRPlayer player) {
        if (!pendingCallers.remove(player)) {
            return false;
        }

        player.setPendingStation(null);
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
        player.setPendingStation(null);
        callers.add(player);
        addListener(player);
        syncCall(player);
        player.playNote(CALL_ACCEPTED_NOTE);
        host.playNote(CALL_ACCEPTED_NOTE);
        return true;
    }

    /**
     * Ends a live call. The caller stays tuned in.
     */
    public boolean removeCaller(RSVRPlayer player) {
        if (!callers.remove(player)) {
            return false;
        }

        removeSpeaker(player);
        syncCall(player);
        player.playNote(CALL_ENDED_NOTE);
        host.playNote(CALL_ENDED_NOTE);
        return true;
    }

    /**
     * Tells the host about something their host log panel also shows, so it is
     * only sent while the panel is hidden
     */
    public void notifyHost(Component message) {
        if (isUp() && !host.isHostPanelVisible()) {
            host.sendMessage(message);
        }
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
        final var serverApi = RadiosSimpleVoiceRadioVoicechatPlugin.getServerApi();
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
        speaker.setLiveStation(this);
        return true;
    }

    private void removeSpeaker(RSVRPlayer speaker) {
        speaker.setLiveStation(null);
        final var channel = speakerChannels.remove(speaker.getUUID());
        if (channel != null) {
            channel.flush();
        }
        jukeboxes.forEach(jukebox -> jukebox.removeSpeaker(speaker.getUUID()));
    }

    private static void leaveTunedStation(RSVRPlayer player) {
        final var station = player.getTunedStation();
        if (station != null) {
            station.removeListener(player);
        }
    }

    private void syncCall(RSVRPlayer caller) {
        RadioNetworking.syncPlayerState(caller);
        RadioNetworking.syncCallLog(this);
    }
}
