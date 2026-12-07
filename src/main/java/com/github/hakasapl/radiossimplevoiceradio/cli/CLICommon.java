package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class CLICommon {
    public static final LiteralArgumentBuilder<CommandSourceStack> CMD_TOP = Commands.literal("radio");

    public static RSVRPlayer getRSVRPlayerOrFail(CommandContext<CommandSourceStack> context) {
        if (context == null || context.getSource() == null || context.getSource().getPlayer() == null) {
            return null;
        }

        final var player = context.getSource().getPlayer();
        final var rsvrPlayer = PlayerList.getPlayerByServerPlayer(player);
        if (rsvrPlayer == null) {
            context.getSource().sendFailure(
                    Component.literal(
                            "You cannot run this command without a SimpleVoiceChat connection or before RSVR has fully initialized"));
            return null;
        }

        return rsvrPlayer;
    }
}
