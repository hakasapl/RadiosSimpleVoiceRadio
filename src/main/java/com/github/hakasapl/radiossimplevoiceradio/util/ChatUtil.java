package com.github.hakasapl.radiossimplevoiceradio.util;

import java.util.Arrays;
import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

public final class ChatUtil {
    /**
     * What the key of every text of this mod starts with
     */
    public static final String KEY_PREFIX = "radios_simple_voice_radio.";

    // What each color of a message means. Names and what players wrote are white,
    // like all text without a color.
    /** What the player asked for was done */
    public static final ChatFormatting COLOR_SUCCESS = ChatFormatting.GREEN;
    /** It was not possible, or was refused */
    public static final ChatFormatting COLOR_ERROR = ChatFormatting.RED;
    /** Another player wants something from the host */
    public static final ChatFormatting COLOR_INCOMING = ChatFormatting.YELLOW;
    /** Something is over, off air or empty */
    public static final ChatFormatting COLOR_INACTIVE = ChatFormatting.GRAY;
    private static final ChatFormatting COLOR_HEADER = ChatFormatting.GOLD;
    private static final ChatFormatting COLOR_LINK = ChatFormatting.AQUA;

    private ChatUtil() {
    }

    /**
     * A translated text of this mod
     */
    public static MutableComponent tr(String key, Object... args) {
        return Component.translatable(KEY_PREFIX + key, args);
    }

    /**
     * A notice for the host about another player, with the names and texts from
     * that player in white
     */
    public static MutableComponent incoming(String key, String... args) {
        final var whiteArgs = Arrays.stream(args)
                .map(arg -> Component.literal(arg).withStyle(ChatFormatting.WHITE))
                .toArray();
        return Component.empty().append(tr(key, whiteArgs).withStyle(COLOR_INCOMING));
    }

    /**
     * A clickable text that runs a command with one argument
     */
    public static MutableComponent commandLink(MutableComponent text, String command, String arg) {
        final var fullCommand = command + " " + StringArgumentType.escapeIfRequired(arg);
        return text.withStyle(style -> style
                .withColor(COLOR_LINK)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand(fullCommand))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(fullCommand))));
    }

    /**
     * A header followed by one line per entry, or another text if there are none
     */
    public static ActionResult list(String headerKey, List<? extends Component> lines, String emptyKey) {
        if (lines.isEmpty()) {
            return ActionResult.info(tr(emptyKey).withStyle(COLOR_INACTIVE));
        }

        // the lines are not part of the header, so they do not take on its color
        final var message = Component.empty().append(tr(headerKey).withStyle(COLOR_HEADER));
        lines.forEach(line -> message.append("\n").append(line));
        return ActionResult.info(message);
    }
}
