package com.github.hakasapl.radiossimplevoiceradio.cli;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public class CLICommon {
    public static final LiteralArgumentBuilder<CommandSourceStack> CMD_TOP = Commands.literal("rsvr");
}
