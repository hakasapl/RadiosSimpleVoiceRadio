package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsDisc;

public class CLIDisc {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_DISK = Commands.literal("disc");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_BURNDISK = Commands.literal("burn");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_RESETDISK = Commands.literal("reset");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: radio disc burn <callsign>
        var cmdTuneIn = CLICommon.CMD_TOP.then(CMD_DISK
                .then(CMD_BURNDISK.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var callsign = StringArgumentType.getString(context, "callsign");
                    return ActionsDisc.burnDisc(player, callsign).printToConsole(context.getSource());
                }))));
        dispatcher.register(cmdTuneIn);

        // CMD: radio disc reset
        var cmdTuneOut = CLICommon.CMD_TOP.then(CMD_DISK
                .then(CMD_RESETDISK.executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    return ActionsDisc.resetDisc(player).printToConsole(context.getSource());
                })));
        dispatcher.register(cmdTuneOut);
    }
}
