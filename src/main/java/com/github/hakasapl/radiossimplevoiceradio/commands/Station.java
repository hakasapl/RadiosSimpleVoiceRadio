package com.github.hakasapl.radiossimplevoiceradio.commands;

import java.util.UUID;

import com.github.hakasapl.radiossimplevoiceradio.state.Actions;
import com.github.hakasapl.radiossimplevoiceradio.state.PersistentState;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.github.hakasapl.radiossimplevoiceradio.util.Validation;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

public class Station {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION = Commands.literal("station");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_LIST = Commands.literal("list");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_ADD = Commands.literal("add");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_DEL = Commands.literal("del");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_UP = Commands.literal("up");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_STATION_DOWN = Commands.literal("down");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: rsvr station list
        var cmdStationList = Common.CMD_TOP.then(CMD_STATION.then(CMD_STATION_LIST.executes(context -> {
            return cmdStationList(context.getSource());
        })));
        dispatcher.register(cmdStationList);

        // CMD: rsvr station add <callsign>
        var cmdStationAdd = Common.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_ADD.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerName = context.getSource().getPlayer().getName().getString();
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return cmdStationAdd(context.getSource(), callsign, ownerName, ownerUUID);
                }))));
        dispatcher.register(cmdStationAdd);

        // CMD: rsvr station del <callsign>
        var cmdStationDel = Common.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_DEL.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return cmdStationDel(context.getSource(), callsign, ownerUUID);
                }))));
        dispatcher.register(cmdStationDel);

        // CMD: rsvr station up <callsign>
        var cmdStationUp = Common.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_UP.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return cmdStationUp(context.getSource(), callsign, ownerUUID);
                }))));
        dispatcher.register(cmdStationUp);

        // CMD: rsvr station down <callsign>
        var cmdStationDown = Common.CMD_TOP.then(CMD_STATION.then(
                CMD_STATION_DOWN.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return cmdStationDown(context.getSource(), callsign, ownerUUID);
                }))));
        dispatcher.register(cmdStationDown);
    }

    public static int cmdStationList(CommandSourceStack source) {
        // Construct station list string
        var stations = PersistentState.getSingleton().getStations();
        String outList = String.format("There are %o radio stations\n", stations.size());
        for (var s : stations) {
            outList += String.format("%s (%s)\n", s.getCallsign(), s.getOwner());
        }
        // remove the last newline
        outList = outList.substring(0, outList.length() - 1);

        // Push to user console
        final String finalList = outList;
        source.sendSuccess(() -> Component.literal(finalList), false);
        return Command.SINGLE_SUCCESS;
    }

    public static int cmdStationAdd(CommandSourceStack source, String callsign, String owner, UUID ownerUUID) {
        if (!Validation.validateCallsign(callsign)) {
            source.sendFailure(
                    Component.literal(String.format("Callsign must be 4 characters and all letters", callsign)));
            return -1;
        }

        final var newStation = new RadioStation(callsign, owner, ownerUUID);
        if (PersistentState.getSingleton().addStation(newStation)) {
            source.sendSuccess(() -> Component.literal(String.format("Added station %s", callsign)), false);
            return Command.SINGLE_SUCCESS;
        } else {
            source.sendFailure(Component.literal(String.format("Station %s already exists", callsign)));
            return -1;
        }
    }

    public static int cmdStationDel(CommandSourceStack source, String callsign, UUID ownerUUID) {
        // get radio station
        var srd = PersistentState.getSingleton();
        var station = srd.getStation(callsign);
        if (station == null) {
            source.sendFailure(Component.literal(String.format("Station %s does not exist", callsign)));
            return -1;
        }

        // check owner
        // TODO put a real permission node here
        if (!source.permissions().hasPermission(Permissions.COMMANDS_ADMIN) && station.getOwnerUUID() != ownerUUID) {
            // Only those with permissions or the station owner can delete
            source.sendFailure(
                    Component.literal(String.format("You do not have permission to delete station %s", callsign)));
            return -1;
        }

        if (srd.removeStation(station)) {
            source.sendSuccess(() -> Component.literal(String.format("Removed station %s", callsign)), false);
            return Command.SINGLE_SUCCESS;
        }

        source.sendFailure(
                Component.literal(String.format("Unable to remove station %s", callsign)));
        return -1;
    }

    public static int cmdStationUp(CommandSourceStack source, String callsign, UUID ownerUUID) {
        final var result = Actions.stationUp(callsign, ownerUUID);

        if (result.getResult() == 0) {
            // success
            source.sendSuccess(() -> Component.literal(result.getMessage()), false);
            return Command.SINGLE_SUCCESS;
        } else {
            source.sendFailure(
                    Component.literal(result.getMessage()));
            return -1;
        }
    }

    public static int cmdStationDown(CommandSourceStack source, String callsign, UUID ownerUUID) {
        final var result = Actions.stationDown(callsign, ownerUUID);

        if (result.getResult() == 0) {
            // success
            source.sendSuccess(() -> Component.literal(result.getMessage()), false);
            return Command.SINGLE_SUCCESS;
        } else {
            source.sendFailure(
                    Component.literal(result.getMessage()));
            return -1;
        }
    }
}
