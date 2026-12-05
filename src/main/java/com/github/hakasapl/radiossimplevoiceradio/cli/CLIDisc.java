package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsDisc;

public class CLIDisc {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_BURNDISK = Commands.literal("burndisc");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_RESETDISK = Commands.literal("resetdisc");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: rsvr discburn <callsign>
        var cmdTuneIn = CLICommon.CMD_TOP
                .then(CMD_BURNDISK.then(Commands.argument("callsign", StringArgumentType.string()).executes(context -> {
                    final var callsign = StringArgumentType.getString(context, "callsign");
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsDisc.burnDisc(callsign, ownerUUID).printToConsole(context.getSource());
                })));
        dispatcher.register(cmdTuneIn);

        // CMD: rsvr resetdisc
        var cmdTuneOut = CLICommon.CMD_TOP
                .then(CMD_RESETDISK.executes(context -> {
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsDisc.resetDisc(ownerUUID).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdTuneOut);
    }
}
