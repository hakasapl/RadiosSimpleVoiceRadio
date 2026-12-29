package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * A dialog that asks for one line of text and then goes back to the screen it
 * was opened from
 */
public final class RadioInputScreen extends RadioScreen {
    private static final int ROW_HEIGHT = 20;
    private static final int GAP = 4;
    // of the text in a vanilla text box
    private static final int TEXT_INSET = 4;
    private static final int PANEL_HEIGHT = HEADER_HEIGHT + 2 * ROW_HEIGHT + GAP + LIST_INSET;

    private final Screen parent;
    private final Component hint;
    private final Component submitLabel;
    private final int maxLength;
    private final Predicate<String> isValid;
    private final Consumer<String> onSubmit;

    private EditBox input;
    private Button submitButton;
    private int panelX;
    private int panelY;
    // kept when the window is resized
    private String value = "";

    /**
     * @param isValid  whether a text can be submitted
     * @param onSubmit gets the text, unless the player cancels
     */
    RadioInputScreen(Screen parent, Component title, Component hint, Component submitLabel, int maxLength,
            Predicate<String> isValid, Consumer<String> onSubmit) {
        super(title);
        this.parent = parent;
        this.hint = hint;
        this.submitLabel = submitLabel;
        this.maxLength = maxLength;
        this.isValid = isValid;
        this.onSubmit = onSubmit;
    }

    @Override
    protected void init() {
        this.panelX = (this.width - PANEL_WIDTH) / 2;
        this.panelY = (this.height - PANEL_HEIGHT) / 3;
        final int left = this.panelX + LIST_INSET;
        final int top = this.panelY + HEADER_HEIGHT;
        final int innerWidth = PANEL_WIDTH - 2 * LIST_INSET;

        // without the vanilla border, the background draws an inset instead
        this.input = new EditBox(this.font, left + TEXT_INSET, top + (ROW_HEIGHT - this.font.lineHeight + 1) / 2,
                innerWidth - 2 * TEXT_INSET, this.font.lineHeight, this.hint);
        this.input.setBordered(false);
        this.input.setMaxLength(this.maxLength);
        this.input.setValue(this.value);
        this.input.setResponder(this::onChanged);
        this.addRenderableWidget(this.input);

        final int buttonWidth = (innerWidth - GAP) / 2;
        final int buttonY = top + ROW_HEIGHT + GAP;
        this.submitButton = this.addRenderableWidget(
                new RadioButton(this.submitLabel, RadioButton.TINT_NONE, button -> this.submit()));
        this.submitButton.setRectangle(buttonWidth, ROW_HEIGHT, left, buttonY);
        final var cancel = this.addRenderableWidget(
                new RadioButton(CommonComponents.GUI_CANCEL, RadioButton.TINT_NONE, button -> this.onClose()));
        cancel.setRectangle(buttonWidth, ROW_HEIGHT, left + buttonWidth + GAP, buttonY);

        this.onChanged(this.value);
    }

    @Override
    protected void setInitialFocus() {
        this.setInitialFocus(this.input);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor gui) {
        super.extractBackground(gui);
        this.drawPanel(gui, this.panelX, this.panelY, PANEL_WIDTH, PANEL_HEIGHT, this.title);
        // its edge is part of the row
        this.drawInset(gui, this.panelX + LIST_INSET + 1, this.panelY + HEADER_HEIGHT + 1,
                PANEL_WIDTH - 2 * LIST_INSET - 2, ROW_HEIGHT - 2);
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        if (key.isConfirmation() && this.getFocused() == this.input) {
            this.submit();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreenAndShow(this.parent);
    }

    private void onChanged(String newValue) {
        this.value = newValue;
        this.submitButton.active = this.isValid.test(newValue);
        // the hint of a text box would only show while it is not focused
        this.input.setSuggestion(newValue.isEmpty() ? this.hint.getString() : null);
    }

    private void submit() {
        if (this.isValid.test(this.value)) {
            this.onSubmit.accept(this.value);
            this.onClose();
        }
    }
}
