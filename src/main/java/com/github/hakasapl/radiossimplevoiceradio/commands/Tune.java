package com.github.hakasapl.radiossimplevoiceradio.commands;

import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import com.mojang.brigadier.Command;
import net.minecraft.network.chat.Component;

import com.github.hakasapl.radiossimplevoiceradio.state.Actions;

public class Tune {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TUNEIN = Commands.literal("tunein");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TUNEOUT = Commands.literal("tuneout");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: rsvr tunein <callsign>
        var cmdTuneIn = Common.CMD_TOP
                .then(CMD_TUNEIN.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return cmdTuneIn(context.getSource(), callsign, ownerUUID);
                })));
        dispatcher.register(cmdTuneIn);

        // CMD: rsvr tuneout <callsign>
        var cmdTuneOut = Common.CMD_TOP
                .then(CMD_TUNEOUT.executes(context -> {
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return cmdTuneOut(context.getSource(), ownerUUID);
                }));
        dispatcher.register(cmdTuneOut);
    }

    public static int cmdTuneIn(CommandSourceStack source, String callsign, UUID ownerUUID) {
        final var result = Actions.tuneIn(callsign, ownerUUID);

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

    public static int cmdTuneOut(CommandSourceStack source, UUID ownerUUID) {
        final var result = Actions.tuneOut(ownerUUID);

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
