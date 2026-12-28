package com.github.hakasapl.radiossimplevoiceradio;

import java.util.UUID;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsTune;
import com.github.hakasapl.radiossimplevoiceradio.cli.RadioCommands;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioNetworking;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

public final class RadiosSimpleVoiceRadio implements ModInitializer {

    public static final String MOD_ID = "radios-simple-voice-radio";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    // also read by the voice chat threads
    private static volatile @Nullable MinecraftServer server;

    @Override
    public void onInitialize() {
        // after the worlds are loaded, but before the first tick
        ServerLifecycleEvents.SERVER_STARTED.register(startedServer -> {
            server = startedServer;
            PersistentState.load(startedServer);
        });

        // Clear all per-session state on server stop
        ServerLifecycleEvents.SERVER_STOPPED.register(stoppedServer -> {
            server = null;
            PersistentState.unload();
            PlayerList.clear();
        });

        CommandRegistrationCallback.EVENT
                .register((dispatcher, registryAccess, environment) -> RadioCommands.register(dispatcher));

        RadioNetworking.register();

        ServerPlayConnectionEvents.DISCONNECT.register((listener, currentServer) -> {
            final var uuid = listener.player.getUUID();
            removePlayer(uuid);
            RadioNetworking.forgetPlayer(uuid);
        });

        LOGGER.info("Radio's Simple Voice Radio mod initialized!");
    }

    /**
     * Takes a player who left the server or the voice chat out of every station
     */
    public static void removePlayer(UUID uuid) {
        final var player = PlayerList.remove(uuid);
        if (player == null) {
            return;
        }

        final var hostedStation = player.getHostedStation();
        if (hostedStation != null) {
            hostedStation.bringDown();
        }
        // this also ends a call and tells the host about it
        ActionsTune.tuneOut(player);
    }

    /**
     * The running server, or null while there is none
     */
    @Nullable
    public static MinecraftServer getServer() {
        return server;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
