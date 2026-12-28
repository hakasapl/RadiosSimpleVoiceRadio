package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

/**
 * A panel with a list and a row of buttons below it
 */
public abstract class RadioListScreen extends RadioScreen {
    private static final int TOP_MARGIN = 32;
    // four buttons fit next to each other without cutting off a label
    private static final int LIST_PANEL_WIDTH = 296;
    private static final int LIST_WIDTH = LIST_PANEL_WIDTH - 2 * LIST_INSET;
    private static final int FOOTER_HEIGHT = 32;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 4;

    protected RadioList list;
    protected final List<Button> footerButtons = new ArrayList<>();
    private int panelX;
    private int listHeight;

    protected RadioListScreen(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        this.panelX = (this.width - LIST_PANEL_WIDTH) / 2;

        // about two thirds of the space between the margins, in whole rows
        final int available = (this.height - 2 * TOP_MARGIN) * 2 / 3 - HEADER_HEIGHT - FOOTER_HEIGHT;
        this.listHeight = Math.max(1, available / RadioList.ROW_HEIGHT) * RadioList.ROW_HEIGHT;

        this.list = this.addRenderableWidget(new RadioList(this.minecraft, this.panelX + LIST_INSET,
                TOP_MARGIN + HEADER_HEIGHT, LIST_WIDTH, this.listHeight));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor gui) {
        super.extractBackground(gui);
        final var panel = this.panel();
        this.drawListPanel(gui, panel.left(), panel.top(), panel.width(), panel.height(), this.listHeight,
                this.title);
    }

    protected final ScreenRectangle panel() {
        return new ScreenRectangle(this.panelX, TOP_MARGIN, LIST_PANEL_WIDTH,
                HEADER_HEIGHT + this.listHeight + FOOTER_HEIGHT);
    }

    /**
     * Replaces the buttons, which share the width of the panel
     */
    protected final void setFooterButtons(List<Button> buttons) {
        this.footerButtons.forEach(this::removeWidget);
        this.footerButtons.clear();

        final int y = TOP_MARGIN + HEADER_HEIGHT + this.listHeight + (FOOTER_HEIGHT - BUTTON_HEIGHT) / 2;
        for (int i = 0; i < buttons.size(); i++) {
            // from the total, so that the last one ends exactly at the edge
            final int left = i * (LIST_WIDTH + BUTTON_GAP) / buttons.size();
            final int right = (i + 1) * (LIST_WIDTH + BUTTON_GAP) / buttons.size() - BUTTON_GAP;
            final var button = buttons.get(i);
            button.setRectangle(right - left, BUTTON_HEIGHT, this.panelX + LIST_INSET + left, y);
            this.footerButtons.add(this.addRenderableWidget(button));
        }
    }
}
