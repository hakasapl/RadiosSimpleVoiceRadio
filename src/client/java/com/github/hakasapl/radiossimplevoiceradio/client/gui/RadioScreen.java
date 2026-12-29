package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import com.github.hakasapl.radiossimplevoiceradio.client.RadiosSimpleVoiceRadioClient;
import com.github.hakasapl.radiossimplevoiceradio.client.cfg.RadioKeybinds;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioActionPayload;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/**
 * What the radio screens have in common: they are in-game panels drawn with the
 * vanilla sprites, and the radio hotkey closes them again
 */
public abstract class RadioScreen extends Screen {
    protected static final int PANEL_WIDTH = 236;
    protected static final int HEADER_HEIGHT = 24;
    protected static final int LIST_INSET = 8;

    protected static final int COLOR_YELLOW = 0xFFFF55;
    protected static final int COLOR_GREEN = 0x55FF55;
    protected static final int COLOR_GRAY = 0xA0A0A0;

    private static final int COLOR_TITLE = 0xFF404040;
    private static final Identifier PANEL_SPRITE = Identifier.withDefaultNamespace("recipe_book/overlay_recipe");
    // a whole panel, of which only the inset is drawn
    private static final Identifier INSET_SPRITE = Identifier.withDefaultNamespace("social_interactions/background");
    private static final int INSET_SPRITE_BORDER = 8;

    protected RadioScreen(Component title) {
        super(title);
    }

    protected static MutableComponent text(String key, Object... args) {
        return ChatUtil.tr("screen." + key, args);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // a plain dim instead of the blurred menu background
    @Override
    public boolean isInGameUi() {
        return true;
    }

    // key mappings only register clicks while no screen is open, so the hotkey
    // is checked here, unless it is a letter that is being typed
    @Override
    public boolean keyPressed(KeyEvent key) {
        final boolean isTyping = this.getFocused() != null && this.getFocused().capturesInput();
        if (!isTyping && (RadioKeybinds.OPEN_STATION_SCREEN.matches(key)
                || this.minecraft.options.keyToggleGui.matches(key))) {
            this.onClose();
            return true;
        }
        return super.keyPressed(key);
    }

    /**
     * Draws a panel with a title and an inset for a list
     */
    protected void drawListPanel(GuiGraphicsExtractor gui, int x, int y, int width, int height, int listHeight,
            Component title) {
        this.drawPanel(gui, x, y, width, height, title);
        this.drawInset(gui, x + LIST_INSET, y + HEADER_HEIGHT, width - 2 * LIST_INSET, listHeight);
    }

    /**
     * Draws a sunken area, with an edge around it that is one pixel wide
     */
    protected void drawInset(GuiGraphicsExtractor gui, int x, int y, int width, int height) {
        // some resource packs start the edge one pixel higher
        gui.enableScissor(x - 1, y - 2, x + width + 1, y + height + 1);
        gui.blitSprite(GuiPipeline.TEXTURED, INSET_SPRITE, x - INSET_SPRITE_BORDER, y - INSET_SPRITE_BORDER,
                width + 2 * INSET_SPRITE_BORDER, height + 2 * INSET_SPRITE_BORDER);
        gui.disableScissor();
    }

    protected void drawPanel(GuiGraphicsExtractor gui, int x, int y, int width, int height, Component title) {
        gui.blitSprite(GuiPipeline.TEXTURED, PANEL_SPRITE, x, y, width, height);
        gui.text(this.font, title, x + (width - this.font.width(title)) / 2,
                y + (HEADER_HEIGHT - this.font.lineHeight) / 2 + 1, COLOR_TITLE, false);
    }

    /**
     * A button that sends an action to the server
     */
    protected static Button actionButton(Component label, int tint, RadioActionPayload.Action action,
            String target) {
        return new RadioButton(label, tint,
                button -> RadiosSimpleVoiceRadioClient.send(new RadioActionPayload(action, target)));
    }
}
