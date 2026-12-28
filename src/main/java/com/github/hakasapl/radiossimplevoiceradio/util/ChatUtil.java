package com.github.hakasapl.radiossimplevoiceradio.util;

import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.types.ActionResult;
import com.github.hakasapl.radiossimplevoiceradio.types.RadioStation;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

public final class ChatUtil {
    private ChatUtil() {
    }

    /**
     * A translated text of this mod
     */
    public static MutableComponent tr(String key, Object... args) {
        return Component.translatable("radios_simple_voice_radio." + key, args);
    }

    /**
     * A clickable text that runs a command with one argument
     */
    public static MutableComponent commandLink(MutableComponent text, String command, String arg) {
        final var fullCommand = command + " " + StringArgumentType.escapeIfRequired(arg);
        return text.withStyle(style -> style
                .withColor(ChatFormatting.AQUA)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand(fullCommand))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(fullCommand))));
    }

    /**
     * A header followed by one line per entry, or another text if there are none
     */
    public static ActionResult list(MutableComponent header, List<? extends Component> lines, String emptyKey) {
        if (lines.isEmpty()) {
            return ActionResult.ok(emptyKey);
        }

        lines.forEach(line -> header.append("\n").append(line));
        return ActionResult.ok(header);
    }

    /**
     * Tells the host of a station about something their host log panel also
     * shows, so it is only sent while the panel is hidden
     */
    public static void notifyHost(RadioStation station, Component message) {
        final var host = station.getHost();
        if (host != null && !host.isHostPanelVisible()) {
            host.sendMessage(message);
        }
    }
}
