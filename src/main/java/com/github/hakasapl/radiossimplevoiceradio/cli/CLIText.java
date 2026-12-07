package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsText;

public class CLIText {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TEXTIN = Commands.literal("textin");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TEXTSTATION = Commands
            .literal("textstation");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: radio textin <message>
        var cmdTextIn = CLICommon.CMD_TOP
                .then(CMD_TEXTIN.then(Commands.argument("message", StringArgumentType.string()).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var message = StringArgumentType.getString(context, "message");
                    return ActionsText.textIn(player, message).printToConsole(context.getSource());
                })));
        dispatcher.register(cmdTextIn);

        // CMD: radio textstation <callsign> <message>
        var cmdTextStation = CLICommon.CMD_TOP
                .then(CMD_TEXTSTATION.then(Commands.argument("callsign", StringArgumentType.string())
                        .then(Commands.argument("message", StringArgumentType.string()).executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callsign = StringArgumentType.getString(context, "callsign");
                            final var message = StringArgumentType.getString(context, "message");
                            return ActionsText.textIn(player, message, callsign)
                                    .printToConsole(context.getSource());
                        }))));
        dispatcher.register(cmdTextStation);
    }
}
