package com.github.hakasapl.radiossimplevoiceradio.types;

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
}
