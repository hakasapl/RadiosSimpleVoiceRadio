package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsText;

public class CLIText {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TEXT = Commands.literal("text");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: radio text <message> [callsign]
        var cmdTextIn = CLICommon.CMD_TOP
                .then(CMD_TEXT.then(Commands.argument("message", StringArgumentType.string()).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var message = StringArgumentType.getString(context, "message");
                    return ActionsText.textIn(player, message).printToConsole(context.getSource());
                }).then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var message = StringArgumentType.getString(context, "message");
                    return ActionsText.textIn(player, message, callsign)
                            .printToConsole(context.getSource());
                }))));
        dispatcher.register(cmdTextIn);
    }
}
