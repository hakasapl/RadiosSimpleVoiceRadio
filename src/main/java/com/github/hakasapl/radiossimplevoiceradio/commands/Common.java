package com.github.hakasapl.radiossimplevoiceradio.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public class Common {
    public static final LiteralArgumentBuilder<CommandSourceStack> CMD_TOP = Commands.literal("rsvr");
}
