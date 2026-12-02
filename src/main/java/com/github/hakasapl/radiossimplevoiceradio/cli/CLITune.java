package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsTune;

public class CLITune {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TUNEIN = Commands.literal("tunein");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TUNEOUT = Commands.literal("tuneout");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: rsvr tunein <callsign>
        var cmdTuneIn = CLICommon.CMD_TOP
                .then(CMD_TUNEIN.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsTune.tuneIn(callsign, ownerUUID).printToConsole(context.getSource());
                })));
        dispatcher.register(cmdTuneIn);

        // CMD: rsvr tuneout <callsign>
        var cmdTuneOut = CLICommon.CMD_TOP
                .then(CMD_TUNEOUT.executes(context -> {
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsTune.tuneOut(ownerUUID).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdTuneOut);
    }
}
