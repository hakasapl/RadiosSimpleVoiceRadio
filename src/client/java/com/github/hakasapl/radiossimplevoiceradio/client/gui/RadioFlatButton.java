package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * A button with a flat fill instead of the vanilla sprite, used for the
 * colored panel actions (red end call / deny, green accept, yellow cancel
 * pending call). The label always uses the default (white) color.
 */
public class RadioFlatButton extends Button {
    private final int baseColor;
    private final int hoverColor;
    private final int borderColor;

    public RadioFlatButton(int x, int y, int width, int height, Component message, OnPress onPress,
            int baseColor, int hoverColor, int borderColor) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.baseColor = baseColor;
        this.hoverColor = hoverColor;
        this.borderColor = borderColor;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor gui) {
        final int x = this.getX();
        final int y = this.getY();
        final int right = x + this.getWidth();
        final int bottom = y + this.getHeight();
        final int color = !this.active
                ? RadioPanelKit.COLOR_DISABLED
                : (this.isHovered() ? this.hoverColor : this.baseColor);

        gui.fill(x, y, right, bottom, color);
        gui.fill(x, y, right, y + 1, this.borderColor);
        gui.fill(x, bottom - 1, right, bottom, this.borderColor);
        gui.fill(x, y, x + 1, bottom, this.borderColor);
        gui.fill(right - 1, y, right, bottom, this.borderColor);
        this.extractDefaultLabel(gui.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    }
}
