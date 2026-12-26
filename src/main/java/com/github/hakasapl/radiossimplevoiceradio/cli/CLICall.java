package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsCall;
import com.github.hakasapl.radiossimplevoiceradio.state.PlayerList;
import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;

public class CLICall {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALL = Commands.literal("call");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLIN = Commands.literal("start");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLOUT = Commands.literal("end");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLACCEPT = Commands.literal("accept");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLDENY = Commands.literal("deny");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLLIST = Commands.literal("list");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_CALLPENDINGLIST = Commands
            .literal("pending");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: radio call start [<callsign>]
        var cmdCallIn = CLICommon.CMD_TOP.then(CMD_CALL.then(CMD_CALLIN.executes(context -> {
            final var player = CLICommon.getRSVRPlayerOrFail(context);
            if (player == null) {
                return -1;
            }

            return ActionsCall.callIn(player).printToConsole(context.getSource());
        }).then(Commands.argument("callsign", StringArgument.string())
                .suggests(CLICommon.CALLSIGN_SUGGESTIONS_UP).executes(context -> {
            final var player = CLICommon.getRSVRPlayerOrFail(context);
            if (player == null) {
                return -1;
            }

            final var callsign = StringArgument.getString(context, "callsign");
            return ActionsCall.callIn(player, callsign).printToConsole(context.getSource());
        }))));
        dispatcher.register(cmdCallIn);

        // CMD: radio call end [<player>]
        var cmdCallOut = CLICommon.CMD_TOP.then(CMD_CALL.then(CMD_CALLOUT.executes(context -> {
            final var player = CLICommon.getRSVRPlayerOrFail(context);
            if (player == null) {
                return -1;
            }

            return ActionsCall.callOut(player).printToConsole(context.getSource());
        }).then(Commands.argument("player", EntityArgument.players()).executes(context -> {
            final var player = CLICommon.getRSVRPlayerOrFail(context);
            if (player == null) {
                return -1;
            }

            final var callPlayerCLI = EntityArgument.getPlayer(context, "player");
            RSVRPlayer callPlayer = null;
            if (callPlayerCLI != null) {
                callPlayer = PlayerList.getPlayerByServerPlayer(callPlayerCLI);
            }

            return ActionsCall.callOut(player, callPlayer).printToConsole(context.getSource());
        }))));
        dispatcher.register(cmdCallOut);

        // CMD: radio call accept <player>
        var cmdCallAccept = CLICommon.CMD_TOP.then(CMD_CALL.then(CMD_CALLACCEPT
                .then(Commands.argument("player", EntityArgument.players()).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var callPlayerCLI = EntityArgument.getPlayer(context, "player");
                    RSVRPlayer callPlayer = null;
                    if (callPlayerCLI != null) {
                        callPlayer = PlayerList.getPlayerByServerPlayer(callPlayerCLI);
                    }

                    return ActionsCall.callAccept(player, callPlayer).printToConsole(context.getSource());
                }))));
        dispatcher.register(cmdCallAccept);

        // CMD: radio call deny <player>
        var cmdCallDeny = CLICommon.CMD_TOP.then(CMD_CALL.then(CMD_CALLDENY
                .then(Commands.argument("player", EntityArgument.players()).executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    final var callPlayerCLI = EntityArgument.getPlayer(context, "player");
                    RSVRPlayer callPlayer = null;
                    if (callPlayerCLI != null) {
                        callPlayer = PlayerList.getPlayerByServerPlayer(callPlayerCLI);
                    }

                    return ActionsCall.callDeny(player, callPlayer).printToConsole(context.getSource());
                }))));
        dispatcher.register(cmdCallDeny);

        // CMD: radio call list
        var cmdCallList = CLICommon.CMD_TOP.then(CMD_CALL
                .then(CMD_CALLLIST.executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    return ActionsCall.callList(player).printToConsole(context.getSource());
                })));
        dispatcher.register(cmdCallList);

        // CMD: radio call pending
        var cmdCallPendingList = CLICommon.CMD_TOP.then(CMD_CALL
                .then(CMD_CALLPENDINGLIST.executes(context -> {
                    final var player = CLICommon.getRSVRPlayerOrFail(context);
                    if (player == null) {
                        return -1;
                    }

                    return ActionsCall.callPendingList(player).printToConsole(context.getSource());
                })));
        dispatcher.register(cmdCallPendingList);
    }
}
