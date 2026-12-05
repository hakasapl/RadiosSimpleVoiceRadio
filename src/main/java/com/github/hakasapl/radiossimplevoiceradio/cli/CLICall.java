package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsCall;

public class CLICall {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLIN = Commands.literal("callin");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLOUT = Commands.literal("callout");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: rsvr callin
        var cmdTuneIn = CLICommon.CMD_TOP
                .then(CMD_CALLIN.executes(context -> {
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsCall.callIn(ownerUUID).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdTuneIn);

        // CMD: rsvr callout
        var cmdTuneOut = CLICommon.CMD_TOP
                .then(CMD_CALLOUT.executes(context -> {
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsCall.callOut(ownerUUID).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdTuneOut);
    }
}
