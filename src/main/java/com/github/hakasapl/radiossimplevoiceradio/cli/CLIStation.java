package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsStation;

public class CLIStation {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION = Commands.literal("station");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_LIST = Commands.literal("list");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_ADD = Commands.literal("add");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_DEL = Commands.literal("del");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_UP = Commands.literal("up");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_DOWN = Commands.literal("down");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: rsvr station list
        var cmdStationList = CLICommon.CMD_TOP.then(CMD_STATION.then(CMD_STATION_LIST.executes(context -> {
            return ActionsStation.stationList().printToConsole(context.getSource());
        })));
        dispatcher.register(cmdStationList);

        // CMD: rsvr station add <callsign>
        var cmdStationAdd = CLICommon.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_ADD.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerName = context.getSource().getPlayer().getName().getString();
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsStation.stationAdd(callsign, ownerName, ownerUUID)
                            .printToConsole(context.getSource());
                }))));
        dispatcher.register(cmdStationAdd);

        // CMD: rsvr station del <callsign>
        var cmdStationDel = CLICommon.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_DEL.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsStation.stationDel(callsign, ownerUUID).printToConsole(context.getSource());
                }))));
        dispatcher.register(cmdStationDel);

        // CMD: rsvr station up <callsign>
        var cmdStationUp = CLICommon.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_UP.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsStation.stationUp(callsign, ownerUUID).printToConsole(context.getSource());
                }))));
        dispatcher.register(cmdStationUp);

        // CMD: rsvr station down <callsign>
        var cmdStationDown = CLICommon.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_DOWN.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsStation.stationDown(callsign, ownerUUID).printToConsole(context.getSource());
                }))));
        dispatcher.register(cmdStationDown);
    }
}
