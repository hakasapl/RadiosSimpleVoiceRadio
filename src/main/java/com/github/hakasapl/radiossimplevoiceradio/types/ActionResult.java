package com.github.hakasapl.radiossimplevoiceradio.types;

import com.mojang.brigadier.Command;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class ActionResult {
    private MutableComponent message;
    private int result;

    public ActionResult() {
        message = Component.literal("");
        result = 0;
    }

    public ActionResult(int result) {
        message = Component.literal("");
        this.result = result;
    }

    public ActionResult(String message, int result) {
        this.message = Component.literal(message);
        this.result = result;
    }

    public ActionResult(Component message, int result) {
        this.message = message.copy();
        this.result = result;
    }

    public Component getMessage() {
        return message;
    }

    public void setMessage(Component newMessage) {
        message = newMessage.copy();
    }

    public void setMessage(String newMessage) {
        message = Component.literal(newMessage);
    }

    public void appendMessage(Component appendMsg) {
        message.append(appendMsg);
    }

    public void appendMessage(String appendMsg) {
        message.append(Component.literal(appendMsg));
    }

    public int getResult() {
        return result;
    }

    public void setResult(int newResult) {
        result = newResult;
    }

    public int printToConsole(CommandSourceStack source) {
        if (getResult() == 0) {
            // success
            if (!getMessage().getString().isEmpty()) {
                source.sendSuccess(() -> getMessage(), false);
            }
            return Command.SINGLE_SUCCESS;
        } else {
            if (!getMessage().getString().isEmpty()) {
                source.sendFailure(getMessage());
            }
            return -1;
        }
    }
}
