package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsText;

public class CLIText {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TEXT = Commands.literal("text");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TEXTSTATION = Commands.literal("textstation");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: radio text <message...>
        var cmdTextIn = CLICommon.CMD_TOP
                .then(CMD_TEXT.then(Commands.argument("message", StringArgument.greedyString()).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var message = StringArgument.getString(context, "message");
                    return ActionsText.textIn(player, message).printToConsole(context.getSource());
                })));
        dispatcher.register(cmdTextIn);

        // CMD: radio textstation <callsign> <message...>
        var cmdTextStation = CLICommon.CMD_TOP
                .then(CMD_TEXTSTATION.then(Commands.argument("callsign", StringArgument.string())
                        .suggests(CLICommon.CALLSIGN_SUGGESTIONS_UP)
                        .then(Commands.argument("message", StringArgument.greedyString()).executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callsign = StringArgument.getString(context, "callsign");
                            final var message = StringArgument.getString(context, "message");
                            return ActionsText.textIn(player, message, callsign)
                                    .printToConsole(context.getSource());
                        }))));
        dispatcher.register(cmdTextStation);
    }
}
