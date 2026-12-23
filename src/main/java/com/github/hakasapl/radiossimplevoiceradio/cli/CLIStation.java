package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsStation;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;

public class CLIStation {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION = Commands.literal("station");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_LIST = Commands.literal("list");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_ADD = Commands.literal("add");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_DEL = Commands.literal("del");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_UP = Commands.literal("up");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_DOWN = Commands.literal("down");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_UP_BROADCAST = Commands
            .literal("broadcast");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_LIST_UP = Commands
            .literal("up");

    // tab completion for callsign arguments: suggest existing stations
    private static final SuggestionProvider<CommandSourceStack> CALLSIGN_SUGGESTIONS = (context, builder) -> {
        final var pState = PersistentState.getSingleton();
        if (pState != null) {
            for (final var station : pState.getStations()) {
                builder.suggest(station.getCallsign());
            }
        }

        return builder.buildFuture();
    };

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: radio station list [up]
        var cmdStationList = CLICommon.CMD_TOP.then(CMD_STATION.then(CMD_STATION_LIST.executes(context -> {
            final var player = CLICommon.getRSVRPlayerOrFail(context);
            if (player == null) {
                return -1;
            }

            return ActionsStation.stationList(false).printToConsole(context.getSource());
        }).then(CMD_STATION_LIST_UP.executes(context -> {
            final var player = CLICommon.getRSVRPlayerOrFail(context);
            if (player == null) {
                return -1;
            }

            return ActionsStation.stationList(true).printToConsole(context.getSource());
        }))));
        dispatcher.register(cmdStationList);

        // CMD: radio station add <callsign>
        var cmdStationAdd = CLICommon.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_ADD.then(Commands.argument("callsign", StringArgument.string())
                        .suggests(CALLSIGN_SUGGESTIONS).executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callsign = StringArgument.getString(context, "callsign");
                            return ActionsStation.stationAdd(player, callsign).printToConsole(context.getSource());
                        }))));
        dispatcher.register(cmdStationAdd);

        // CMD: radio station del <callsign>
        var cmdStationDel = CLICommon.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_DEL.then(Commands.argument("callsign", StringArgument.string())
                        .suggests(CALLSIGN_SUGGESTIONS).executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callsign = StringArgument.getString(context, "callsign");
                            return ActionsStation.stationDel(player, callsign).printToConsole(context.getSource());
                        }))));
        dispatcher.register(cmdStationDel);

        // CMD: radio station up <callsign> [broadcast]
        var cmdStationUp = CLICommon.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_UP.then(Commands.argument("callsign", StringArgument.string())
                        .suggests(CALLSIGN_SUGGESTIONS).executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callsign = StringArgument.getString(context, "callsign");
                            return ActionsStation.stationUp(player, callsign, false)
                                    .printToConsole(context.getSource());
                        }).then(CMD_STATION_UP_BROADCAST.executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callsign = StringArgument.getString(context, "callsign");
                            return ActionsStation.stationUp(player, callsign, true).printToConsole(context.getSource());
                        })))));
        dispatcher.register(cmdStationUp);

        // CMD: radio station down <callsign>
        var cmdStationDown = CLICommon.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_DOWN.then(Commands.argument("callsign", StringArgument.string())
                        .suggests(CALLSIGN_SUGGESTIONS).executes(context -> {
                            final var player = CLICommon.getRSVRPlayerOrFail(context);
                            if (player == null) {
                                return -1;
                            }

                            final var callsign = StringArgument.getString(context, "callsign");
                            return ActionsStation.stationDown(player, callsign).printToConsole(context.getSource());
                        }))));
        dispatcher.register(cmdStationDown);
    }
}
