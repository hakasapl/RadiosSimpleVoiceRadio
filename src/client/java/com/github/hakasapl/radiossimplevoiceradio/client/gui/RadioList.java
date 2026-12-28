package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationTrigger;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

/**
 * The scrolling list inside a radio panel
 */
class RadioList extends ContainerObjectSelectionList<RadioList.Row> {
    static final int ROW_HEIGHT = 18;

    private static final int BUTTON_HEIGHT = 14;
    private static final int BUTTON_GAP = 4;
    private static final int BUTTON_PADDING = 5;
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_SELECTION = 0xFF808080;
    private static final int COLOR_SELECTION_FILL = 0xFF000000;

    RadioList(Minecraft minecraft, int x, int y, int height) {
        super(minecraft, RadioScreen.LIST_WIDTH, height, y, ROW_HEIGHT);
        this.setX(x);
        this.centerListVertically = false;
    }

    // leaves room for the scrollbar
    @Override
    public int getRowWidth() {
        return this.getWidth() - 2 * (this.scrollbarWidth() + 2);
    }

    @Override
    protected int scrollBarX() {
        return this.getRight() - this.scrollbarWidth();
    }

    // the panel already draws both
    @Override
    protected void extractListBackground(GuiGraphicsExtractor gui) {
    }

    @Override
    protected void extractListSeparators(GuiGraphicsExtractor gui) {
    }

    void scrollToBottom() {
        this.setScrollAmount(this.maxScrollAmount());
    }

    abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {
        protected static final Font FONT = Minecraft.getInstance().font;

        protected final int textY() {
            return this.getY() + (this.getHeight() - FONT.lineHeight) / 2 + 1;
        }
    }

    /**
     * A line of text, cut off where it does not fit, with buttons on the right
     */
    static class TextRow extends Row {
        private final Component text;
        private final List<Button> buttons;
        private final NarratableEntry narration = new NarratableEntry() {
            @Override
            public NarrationPriority narrationPriority(NarrationTrigger trigger) {
                return NarrationPriority.HOVERED;
            }

            @Override
            public void updateNarration(NarrationElementOutput output) {
                output.add(NarratedElementType.TITLE, TextRow.this.text);
            }
        };

        TextRow(Component text, Button... buttons) {
            this.text = text;
            this.buttons = List.of(buttons);
            for (final var button : buttons) {
                button.setSize(FONT.width(button.getMessage()) + 2 * BUTTON_PADDING, BUTTON_HEIGHT);
            }
        }

        @Override
        public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
            int right = this.getContentRight();
            for (final var button : this.buttons.reversed()) {
                right -= button.getWidth();
                button.setPosition(right, this.getY() + (this.getHeight() - BUTTON_HEIGHT) / 2);
                button.extractRenderState(gui);
                right -= BUTTON_GAP;
            }

            final int maxWidth = right - this.getContentX();
            // clipText adds the dots even to a text that fits
            final var line = FONT.width(this.text) <= maxWidth
                    ? this.text.getVisualOrderText()
                    : ComponentRenderUtils.clipText(this.text, FONT, maxWidth);
            gui.text(FONT, line, this.getContentX(), this.textY(), COLOR_TEXT);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return this.buttons;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return this.buttons.isEmpty() ? List.of(this.narration) : this.buttons;
        }
    }

    /**
     * A row that can be picked, with a text on the left and one on the right.
     * The whole row is one button, so it also works with the keyboard and the
     * narrator.
     */
    static class SelectRow extends Row {
        private final Button button;

        SelectRow(Component left, Component right, BooleanSupplier selected, Runnable onSelect,
                Runnable onDoubleClick) {
            this.button = new Button(0, 0, 0, 0, left.copy().append(" ").append(right), pressed -> onSelect.run(),
                    Supplier::get) {
                @Override
                public void onClick(MouseButtonEvent event, boolean isDoubleClick) {
                    super.onClick(event, isDoubleClick);
                    if (isDoubleClick) {
                        onDoubleClick.run();
                    }
                }

                @Override
                public void playDownSound(SoundManager soundManager) {
                    // picking a list entry makes no sound in vanilla either
                }

                @Override
                protected void extractContents(GuiGraphicsExtractor gui) {
                    if (selected.getAsBoolean() || this.isFocused()) {
                        // the same highlight vanilla lists use
                        gui.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(),
                                this.isFocused() ? COLOR_TEXT : COLOR_SELECTION);
                        gui.fill(this.getX() + 1, this.getY() + 1, this.getRight() - 1, this.getBottom() - 1,
                                COLOR_SELECTION_FILL);
                    }

                    final int textY = SelectRow.this.textY();
                    gui.text(FONT, left, SelectRow.this.getContentX() + 2, textY, COLOR_TEXT);
                    gui.text(FONT, right, SelectRow.this.getContentRight() - 2 - FONT.width(right), textY, COLOR_TEXT);
                }
            };
        }

        @Override
        public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
            this.button.setRectangle(this.getWidth(), this.getHeight(), this.getX(), this.getY());
            this.button.extractRenderState(gui);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(this.button);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(this.button);
        }
    }
}
