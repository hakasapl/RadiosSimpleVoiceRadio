package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiGraphicsExtractor.HoveredTextEffects;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A vanilla button with a tinted background
 */
class RadioButton extends Button {
    // the tint is multiplied with the gray button texture, so these are lighter
    // than the color that ends up on screen
    static final int TINT_NONE = 0xFFFFFFFF;
    static final int TINT_RED = 0xFFFF7070;
    static final int TINT_YELLOW = 0xFFFFE060;
    static final int TINT_GREEN = 0xFF78F078;

    private static final int COLOR_OUTLINE = 0xFFFFFFFF;
    private static final WidgetSprites SPRITES = new WidgetSprites(
            Identifier.withDefaultNamespace("widget/button"),
            Identifier.withDefaultNamespace("widget/button_disabled"),
            Identifier.withDefaultNamespace("widget/button_highlighted"));

    private final int tint;

    RadioButton(Component message, int tint, OnPress onPress) {
        super(0, 0, DEFAULT_WIDTH, DEFAULT_HEIGHT, message, onPress, DEFAULT_NARRATION);
        this.tint = tint;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor gui) {
        if (this.active && this.tint != TINT_NONE) {
            gui.blitSprite(GuiPipeline.TEXTURED, SPRITES.get(true, this.isHighlighted()), this.getX(), this.getY(),
                    this.getWidth(), this.getHeight(), this.tint);
            // the outline is part of the texture, so the tint colored it too
            if (this.isHighlighted()) {
                gui.outline(this.getX(), this.getY(), this.getWidth(), this.getHeight(), COLOR_OUTLINE);
            }
        } else {
            this.extractDefaultSprite(gui);
        }
        this.extractDefaultLabel(gui.textRendererForWidget(this, HoveredTextEffects.NONE));
    }
}
