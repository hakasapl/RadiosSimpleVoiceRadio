package com.github.hakasapl.radiossimplevoiceradio.types;

import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;
import com.mojang.brigadier.Command;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

/**
 * The outcome of an action, with the message to show to whoever requested it
 */
public record ActionResult(Component message, boolean success) {
    public static ActionResult ok(String key, Object... args) {
        return new ActionResult(ChatUtil.tr(key, args).withStyle(ChatUtil.COLOR_SUCCESS), true);
    }

    /**
     * An answer to a question, which has its own colors
     */
    public static ActionResult info(Component message) {
        return new ActionResult(message, true);
    }

    public static ActionResult fail(String key, Object... args) {
        return new ActionResult(ChatUtil.tr(key, args).withStyle(ChatUtil.COLOR_ERROR), false);
    }

    public int sendTo(CommandSourceStack source) {
        if (success) {
            source.sendSuccess(() -> message, false);
            return Command.SINGLE_SUCCESS;
        }

        source.sendFailure(message);
        return 0;
    }
}
