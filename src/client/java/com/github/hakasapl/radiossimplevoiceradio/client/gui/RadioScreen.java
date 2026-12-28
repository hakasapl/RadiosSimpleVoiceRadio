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
    private static final int COLOR_LIST = 0xFF373737;
    private static final int COLOR_LIST_SHADOW = 0xFF000000;
    private static final int COLOR_LIST_HIGHLIGHT = 0xFFFFFFFF;
    private static final Identifier PANEL_SPRITE = Identifier.withDefaultNamespace("recipe_book/overlay_recipe");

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

        // sunken like an inventory slot: dark top and left edge, light bottom and
        // right edge
        final int left = x + LIST_INSET;
        final int top = y + HEADER_HEIGHT;
        final int right = x + width - LIST_INSET;
        final int bottom = top + listHeight;
        gui.fill(left - 1, top - 1, right + 1, bottom + 1, COLOR_LIST_HIGHLIGHT);
        gui.fill(left - 1, top - 1, right, bottom, COLOR_LIST_SHADOW);
        gui.fill(left, top, right, bottom, COLOR_LIST);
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
