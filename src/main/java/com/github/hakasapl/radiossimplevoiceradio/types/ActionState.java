package com.github.hakasapl.radiossimplevoiceradio.types;

import com.mojang.brigadier.Command;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

import com.github.hakasapl.radiossimplevoiceradio.RadiosSimpleVoiceRadio;

public class ActionState {
    private String message;
    private int result;

    public ActionState() {
        message = "";
        result = 0;
    }

    public ActionState(String message, int result) {
        this.message = message;
        this.result = result;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String newMessage) {
        message = newMessage;
    }

    public int getResult() {
        return result;
    }

    public void setResult(int newResult) {
        result = newResult;
    }

    public ActionState logMessage() {
        if (result > 0) {
            RadiosSimpleVoiceRadio.LOGGER.error(message);
        } else {
            RadiosSimpleVoiceRadio.LOGGER.info(message);
        }

        return this;
    }

    public int printToConsole(CommandSourceStack source) {
        if (getResult() == 0) {
            // success
            source.sendSuccess(() -> Component.literal(getMessage()), false);
            return Command.SINGLE_SUCCESS;
        } else {
            source.sendFailure(Component.literal(getMessage()));
            return -1;
        }
    }
}
