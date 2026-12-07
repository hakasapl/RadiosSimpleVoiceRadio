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
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLACCEPT = Commands.literal("callaccept");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLDENY = Commands.literal("calldeny");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLLIST = Commands.literal("calllist");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLPENDINGLIST = Commands
            .literal("callpendinglist");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: radio callin
        var cmdCallIn = CLICommon.CMD_TOP
                .then(CMD_CALLIN.executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    return ActionsCall.callIn(player).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdCallIn);

        // CMD: radio callstation <callsign>
        var cmdCallStation = CLICommon.CMD_TOP
                .then(CMD_CALLSTATION
                        .then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callsign = StringArgumentType.getString(context, "callsign");
                            return ActionsCall.callIn(player, callsign).printToConsole(context.getSource());
                        })));
        dispatcher.register(cmdCallStation);

        // CMD: radio callout
        var cmdCallOut = CLICommon.CMD_TOP
                .then(CMD_CALLOUT.executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    return ActionsCall.callOut(player).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdCallOut);

        // CMD: radio callaccept <player>
        var cmdCallAccept = CLICommon.CMD_TOP
                .then(CMD_CALLACCEPT
                        .then(Commands.argument("player", StringArgumentType.string()).executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callPlayer = StringArgumentType.getString(context, "player");
                            return ActionsCall.callAccept(player, callPlayer).printToConsole(context.getSource());
                        })));
        dispatcher.register(cmdCallAccept);

        // CMD: radio calldeny <player>
        var cmdCallDeny = CLICommon.CMD_TOP
                .then(CMD_CALLDENY
                        .then(Commands.argument("player", StringArgumentType.string()).executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callPlayer = StringArgumentType.getString(context, "player");
                            return ActionsCall.callDeny(player, callPlayer).printToConsole(context.getSource());
                        })));
        dispatcher.register(cmdCallDeny);

        // CMD: radio calllist
        var cmdCallList = CLICommon.CMD_TOP
                .then(CMD_CALLLIST.executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    return ActionsCall.callList(player).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdCallList);

        // CMD: radio callpendinglist
        var cmdCallPendingList = CLICommon.CMD_TOP
                .then(CMD_CALLPENDINGLIST.executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    return ActionsCall.callPendingList(player).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdCallPendingList);

    }
}
