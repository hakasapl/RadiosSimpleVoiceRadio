package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import com.github.hakasapl.radiossimplevoiceradio.actions.ActionsText;

public class CLIText {
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TEXTIN = Commands.literal("textin");
    private static final LiteralArgumentBuilder<CommandSourceStack> CMD_TEXTOUT = Commands.literal("textout");

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        // CMD: rsvr textin
        var cmdTuneIn = CLICommon.CMD_TOP
                .then(CMD_TEXTIN.executes(context -> {
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsText.textIn(ownerUUID).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdTuneIn);

        // CMD: rsvr textout
        var cmdTuneOut = CLICommon.CMD_TOP
                .then(CMD_TEXTOUT.executes(context -> {
                    final var ownerUUID = context.getSource().getPlayer().getUUID();
                    return ActionsText.textOut(ownerUUID).printToConsole(context.getSource());
                }));
        dispatcher.register(cmdTuneOut);
    }
}
