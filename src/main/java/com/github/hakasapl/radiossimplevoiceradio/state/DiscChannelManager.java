package com.github.hakasapl.radiossimplevoiceradio.state;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;
import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadioVoicechatPlugin;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.RadioDisc;

import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;

public class DiscChannelManager {
    // map of ALL disc channels locationally
    private static final Map<ResourceKey<Level>, Map<BlockPos, LocationalAudioChannel>> CHANNELS = new HashMap<>();

    // jukebox positions that are already warned about a channel creation
    private static final Map<ResourceKey<Level>, Set<BlockPos>> WARNED_CREATION_FAILURES = new HashMap<>();

    public static synchronized void syncJukebox(ServerLevel level, BlockPos pos, JukeboxBlockEntity jukebox) {
        final ResourceKey<Level> dim = level.dimension();
        final ItemStack disc = jukebox.getTheItem();

        if (!RadioDisc.isRadioDisc(disc)) {
            // the disc is not a radio disc
            removeChannel(dim, pos);
            return;
        }

        final var state = PersistentState.getSingleton();
        if (state == null) {
            // server not ready; retry next tick
            return;
        }

        final var serverApi = RadiosSimpleVoiceRadioVoicechatPlugin.voicechatServerApi;
        if (serverApi == null) {
            // SVC not (re)started yet; retry next tick
            return;
        }

        final RadioStation station = state.getStation(RadioDisc.getCallsign(disc));
        if (station == null || !station.isUp()) {
            // no station or station is down
            removeChannel(dim, pos);
            return;
        }

        final int range = RadioDisc.getRange(disc);
        final LocationalAudioChannel channel = channelAt(dim, pos);

        if (channel != null) {
            // channel is live, verify range and state
            if (channel.getDistance() != range) {
                channel.setDistance(range);
            }
            for (final var s : state.getStations()) {
                // remove any station it doesn't belong in (can happen with fast disc swaps in
                // the same tick)
                if (s != station) {
                    s.delDiscChannel(channel);
                }
            }
            station.addDiscChannel(channel);
            return;
        }

        // create channel if it doesn't already exist
        final var location = serverApi.fromServerLevel(level);
        final LocationalAudioChannel newChannel = (location == null) ? null
                : serverApi.createLocationalAudioChannel(
                        UUID.randomUUID(),
                        location,
                        serverApi.createPosition(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
        if (newChannel == null) {
            // unable to create channel for some reason; log once per jukebox
            // so a broken one does not spam every tick
            final var warned = WARNED_CREATION_FAILURES.computeIfAbsent(dim, d -> new HashSet<>());
            if (warned.add(pos)) {
                RadiosSimpleVoiceRadio.LOGGER.warn(
                        "Unable to create the disc audio channel at {} in {}", pos, dim);
            }
            return;
        }

        newChannel.setCategory(RadiosSimpleVoiceRadioVoicechatPlugin.RADIO_DISC_CATEGORY);
        newChannel.setDistance(range);

        CHANNELS.computeIfAbsent(dim, d -> new HashMap<>()).put(pos, newChannel);
        station.addDiscChannel(newChannel);

        // channel created, allow warning again if creation fails in the future
        final var warned = WARNED_CREATION_FAILURES.get(dim);
        if (warned != null) {
            warned.remove(pos);
            if (warned.isEmpty()) {
                WARNED_CREATION_FAILURES.remove(dim);
            }
        }
    }

    public static synchronized void removeChannel(ResourceKey<Level> dim, BlockPos pos) {
        final var byDim = CHANNELS.get(dim);
        if (byDim == null) {
            return;
        }

        final LocationalAudioChannel channel = byDim.remove(pos);
        if (byDim.isEmpty()) {
            CHANNELS.remove(dim);
        }
        if (channel == null) {
            return;
        }

        final var state = PersistentState.getSingleton();
        if (state != null) {
            for (final var s : state.getStations()) {
                s.delDiscChannel(channel);
            }
        }
        channel.flush();
    }

    public static synchronized void clearStationChannels(RadioStation station) {
        for (final var byDim : CHANNELS.values()) {
            byDim.entrySet().removeIf(e -> station.getDiscChannels().contains(e.getValue()));
        }
        CHANNELS.values().removeIf(Map::isEmpty);
    }

    // Drop all state when the server stops
    public static synchronized void clearAll() {
        CHANNELS.clear();
        WARNED_CREATION_FAILURES.clear();
    }

    public static synchronized boolean isOnAir(ResourceKey<Level> dim, BlockPos pos) {
        final var byDim = CHANNELS.get(dim);
        return byDim != null && byDim.containsKey(pos);
    }

    private static synchronized LocationalAudioChannel channelAt(ResourceKey<Level> dim, BlockPos pos) {
        final var byDim = CHANNELS.get(dim);
        return (byDim == null) ? null : byDim.get(pos);
    }
}
