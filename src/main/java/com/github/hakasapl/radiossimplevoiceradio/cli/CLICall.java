package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsCall;

public class CLICall {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLIN = Commands.literal("callin");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLSTATION = Commands.literal("callstation");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLOUT = Commands.literal("callout");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: rsvr callin
        var cmdCallIn = CLICommon.CMD_TOP
                .then(CMD_CALLIN.executes(context -> {
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsCall.callIn(ownerUUID).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdCallIn);

        // CMD: rsvr callstation <callsign>
        var cmdCallStation = CLICommon.CMD_TOP
                .then(CMD_CALLSTATION
                        .then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                            final var callsign = StringArgumentType.getString(context, "callsign");
                            final var ownerUUID = context.getSource().getPlayer().getUUID();
                            return ActionsCall.callIn(ownerUUID, callsign).printToConsole(context.getSource());
                        })));
        dispatcher.register(cmdCallStation);

        // CMD: rsvr callout
        var cmdCallOut = CLICommon.CMD_TOP
                .then(CMD_CALLOUT.executes(context -> {
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsCall.callOut(ownerUUID).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdCallOut);
    }
}
