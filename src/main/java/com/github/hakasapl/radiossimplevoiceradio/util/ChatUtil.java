package com.github.hakasapl.radiossimplevoiceradio.util;

import java.util.HashSet;
import java.util.List;

import com.mojang.brigadier.arguments.StringArgumentType;

import com.github.hakasapl.radiossimplevoiceradio.types.RSVRPlayer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

public class ChatUtil {
    public static MutableComponent clickableLink(String text, String command) {
        return clickableLink(Component.literal(text), command);
    }

    public static MutableComponent clickableLink(Component text, String command) {
        final String cmd = command.startsWith("/") ? command : "/" + command;
        return text.copy()
                .withStyle(style -> style
                        .withColor(ChatFormatting.AQUA)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent.RunCommand(cmd))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal(cmd))));
    }

    public static void sendMessage(RSVRPlayer player, MutableComponent message) {
        if (player == null || message == null) {
            return;
        }

        player.getPlayer().sendSystemMessage(message);
    }

    public static String escapeCommandArg(String value) {
        return StringArgumentType.escapeIfRequired(value);
    }

    public static void sendMessageToList(List<RSVRPlayer> players, MutableComponent message) {
        if (players == null || message == null) {
            return;
        }

        HashSet<RSVRPlayer> sentPlayers = new HashSet<>();
        for (final var p : players) {
            if (!sentPlayers.add(p)) {
                continue;
            }

            sendMessage(p, message);
        }
    }

    public static MutableComponent getErrorCmp(String msg) {
        return Component.literal(msg).withStyle(ChatFormatting.RED);
    }

    public static MutableComponent getSuccessCmp(String msg) {
        return Component.literal(msg).withStyle(ChatFormatting.GREEN);
    }
}
