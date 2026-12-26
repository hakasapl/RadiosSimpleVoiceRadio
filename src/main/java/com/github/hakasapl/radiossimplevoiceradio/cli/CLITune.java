package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsTune;

public class CLITune {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TUNE = Commands.literal("tune");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TUNEIN = Commands.literal("start");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TUNEOUT = Commands.literal("end");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: radio tune start <callsign>
        var cmdTuneIn = CLICommon.CMD_TOP.then(CMD_TUNE
                .then(CMD_TUNEIN.then(Commands.argument("callsign", StringArgument.string())
                        .suggests(CLICommon.CALLSIGN_SUGGESTIONS_UP).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var callsign = StringArgument.getString(context, "callsign");
                    return ActionsTune.tuneIn(player, callsign).printToConsole(context.getSource());
                }))));
        dispatcher.register(cmdTuneIn);

        // CMD: radio tune end
        var cmdTuneOut = CLICommon.CMD_TOP.then(CMD_TUNE
                .then(CMD_TUNEOUT.executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    return ActionsTune.tuneOut(player).printToConsole(context.getSource());
                })));
        dispatcher.register(cmdTuneOut);
    }
}
