package com.github.hakasapl.radiossimplevoiceradio.types;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.util.RadioDisc;

import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;

/**
 * The radio side of a jukebox: which station its disc plays, and the audio
 * channels that play it. Every jukebox block entity owns one.
 */
public final class RadioJukebox {
    /**
     * Implemented by the jukebox block entity through a mixin
     */
    public interface Holder {
        RadioJukebox rsvr$getRadio();
    }

    private final JukeboxBlockEntity jukebox;

    // the disc in the jukebox (null if it is not a radio disc), and the item
    // data it was read from, so it is only read again when that changes
    private @Nullable CustomData discData;
    private @Nullable RadioDisc disc;

    // the station that is playing right now, null while off the air
    private @Nullable RadioStation station;

    // used by the voice chat thread; one channel per speaker, like the station
    private final Map<UUID, LocationalAudioChannel> channels = new ConcurrentHashMap<>();
    private volatile int range;

    public RadioJukebox(JukeboxBlockEntity jukebox) {
        this.jukebox = jukebox;
    }

    public boolean hasRadioDisc() {
        return disc != null;
    }

    /**
     * Brings this in line with the disc in the jukebox and the state of its
     * station. Called every tick while the jukebox has a disc.
     *
     * @return true if a station is playing
     */
    public boolean update() {
        final var newData = RadioDisc.getData(jukebox.getTheItem());
        if (newData != discData) {
            turnOff();
            discData = newData;
            disc = RadioDisc.of(jukebox.getTheItem());
        }

        if (station == null && disc != null && jukebox.getLevel() instanceof ServerLevel) {
            final var found = PersistentState.findStation(disc.callsign());
            if (found != null && found.isUp()) {
                range = disc.range();
                station = found;
                station.addJukebox(this);
            }
        }

        return station != null;
    }

    public void turnOff() {
        if (station == null) {
            return;
        }

        station.removeJukebox(this);
        station = null;
        channels.keySet().forEach(this::removeSpeaker);
    }

    void removeSpeaker(UUID speaker) {
        final var channel = channels.remove(speaker);
        if (channel != null) {
            channel.flush();
        }
    }

    void send(UUID speaker, MicrophonePacket packet) {
        final var channel = channels.computeIfAbsent(speaker, id -> createChannel());
        if (channel != null) {
            channel.setDistance(range);
            channel.send(packet);
        }
    }

    private @Nullable LocationalAudioChannel createChannel() {
        final var serverApi = RadiosSimpleVoiceRadioVoicechatPlugin.getServerApi();
        final var pos = jukebox.getBlockPos();
        final var channel = serverApi.createLocationalAudioChannel(
                UUID.randomUUID(),
                serverApi.fromServerLevel(jukebox.getLevel()),
                serverApi.createPosition(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
        if (channel != null) {
            channel.setCategory(RadiosSimpleVoiceRadioVoicechatPlugin.RADIO_DISC_CATEGORY);
        }
        return channel;
    }
}
