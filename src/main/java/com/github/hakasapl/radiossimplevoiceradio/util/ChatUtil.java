package com.github.hakasapl.radiossimplevoiceradio.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

public class ChatUtil {
    public static MutableComponent clickableLink(String text, String command) {
        final String cmd = command.startsWith("/") ? command : "/" + command;
        return Component.literal(text)
                .withStyle(style -> style
                        .withColor(ChatFormatting.AQUA)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent.RunCommand(cmd))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal(cmd))));
    }
}
