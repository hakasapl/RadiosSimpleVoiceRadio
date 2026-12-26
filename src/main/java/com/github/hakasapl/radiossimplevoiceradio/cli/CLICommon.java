package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.github.hakasapl.radiossimplevoiceradio.util.VoiceChatUtil;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class CLICommon {
    public static final LiteralArgumentBuilder<CommandSourceStack> CMD_TOP = Commands.literal("radio");

    // tab completion for callsign arguments: suggest existing stations
    public static final SuggestionProvider<CommandSourceStack> CALLSIGN_SUGGESTIONS = (context, builder) -> {
        final var pState = PersistentState.getSingleton();
        if (pState != null) {
            for (final var station : pState.getStations()) {
                builder.suggest(station.getCallsign());
            }
        }

        return builder.buildFuture();
    };

    public static final SuggestionProvider<CommandSourceStack> CALLSIGN_SUGGESTIONS_UP = (context, builder) -> {
        final var pState = PersistentState.getSingleton();
        if (pState != null) {
            for (final var station : pState.getStations()) {
                if (station.isUp()) {
                    builder.suggest(station.getCallsign());
                }
            }
        }

        return builder.buildFuture();
    };

    public static RSVRPlayer getRSVRPlayerOrFail(CommandContext<CommandSourceStack> context) {
        if (context == null || context.getSource() == null) {
            return null;
        }

        final var player = context.getSource().getPlayer();
        if (player == null) {
            context.getSource().sendFailure(
                    Component.translatable("radios_simple_voice_radio.error.player_only"));
            return null;
        }

        var rsvrPlayer = PlayerList.getPlayerByServerPlayer(player);

        // if for some reason the original player never made it in due to some race
        // condition BS we catch up here.
        if (rsvrPlayer == null || rsvrPlayer.getPlayer() != player) {
            rsvrPlayer = null;
            final var connection = VoiceChatUtil.getVCFromServerPlayer(player);
            if (connection != null && PlayerList.addPlayer(connection)) {
                rsvrPlayer = PlayerList.getPlayerByServerPlayer(player);
            }
        }

        if (rsvrPlayer == null) {
            context.getSource().sendFailure(
                    Component.translatable("radios_simple_voice_radio.error.no_voicechat"));
            return null;
        }

        return rsvrPlayer;
    }
}
