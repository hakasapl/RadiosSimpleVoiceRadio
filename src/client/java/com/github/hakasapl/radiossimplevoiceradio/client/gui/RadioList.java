package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationTrigger;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;

/**
 * The scrolling list inside a radio panel
 */
class RadioList extends ContainerObjectSelectionList<RadioList.Row> {
    static final int ROW_HEIGHT = 18;

    private static final int BUTTON_HEIGHT = 14;
    private static final int BUTTON_GAP = 4;
    // below buttons that are under the text
    private static final int BUTTON_MARGIN = 2;
    private static final int BUTTON_PADDING = 5;
    // of vanilla list entries, on every side
    private static final int TIME_GAP = 6;
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_TIME = 0xFFA0A0A0;
    private static final int COLOR_SELECTION = 0xFF808080;
    private static final int COLOR_SELECTION_FILL = 0xFF000000;

    RadioList(Minecraft minecraft, int x, int y, int width, int height) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        this.setX(x);
        this.centerListVertically = false;
    }

    // rows can be taller than the default, for texts with several lines
    @Override
    protected int addEntry(Row row) {
        return this.addEntry(row, row.layOut(this.getRowWidth()));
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

    // vanilla lets the arrow keys into a hidden list
    @Override
    public @Nullable ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return this.isActive() ? super.nextFocusPath(event) : null;
    }

    // vanilla would leave the focus on a removed row, where the keyboard still
    // presses its buttons
    @Override
    public void replaceEntries(Collection<Row> rows) {
        final var focusedId = this.getFocused() instanceof SelectRow row && row.button.isFocused() ? row.id : null;
        final double scroll = this.scrollAmount();
        this.setFocused(null);
        super.replaceEntries(rows);

        for (final var row : rows) {
            if (row instanceof SelectRow selectRow && selectRow.id.equals(focusedId)) {
                selectRow.setFocused(selectRow.button);
                this.setFocused(selectRow);
            }
        }

        // focusing a row can scroll to it
        this.setScrollAmount(scroll);
    }

    /**
     * Brings the row with this id into view
     */
    void scrollToRow(String id) {
        for (final var row : this.children()) {
            if (row instanceof SelectRow selectRow && selectRow.id.equals(id)) {
                this.centerScrollOn(row);
            }
        }
    }

    boolean isScrolledToBottom() {
        return this.scrollAmount() >= this.maxScrollAmount();
    }

    void scrollToBottom() {
        this.setScrollAmount(this.maxScrollAmount());
    }

    abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {
        protected static final Font FONT = Minecraft.getInstance().font;

        /**
         * @return the height the row needs at this width
         */
        protected int layOut(int width) {
            return ROW_HEIGHT;
        }

        protected final int textY() {
            return this.getY() + (this.getHeight() - FONT.lineHeight) / 2 + 1;
        }
    }

    /**
     * A text that wraps, with buttons on the right, or below it if they do not
     * leave enough room for it
     */
    static class TextRow extends Row {
        private final Component text;
        private final List<Button> buttons;
        private List<FormattedCharSequence> lines = List.of();
        private boolean areButtonsBelow;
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
        protected int layOut(int width) {
            this.areButtonsBelow = false;
            this.areButtonsBelow = !this.buttons.isEmpty() && FONT.width(this.text) > this.textWidth(width);
            if (this.areButtonsBelow) {
                // in a very narrow list they also have to share the row; a label
                // that does not fit scrolls
                final int count = this.buttons.size();
                final int maxWidth = (this.textWidth(width) - (count - 1) * BUTTON_GAP) / count;
                for (final var button : this.buttons) {
                    button.setWidth(Math.min(button.getWidth(), maxWidth));
                }
            }

            this.lines = FONT.split(this.text, this.textWidth(width));
            return ROW_HEIGHT + (this.lines.size() - 1) * FONT.lineHeight
                    + (this.areButtonsBelow ? BUTTON_HEIGHT + BUTTON_MARGIN : 0);
        }

        /**
         * @return the width that the buttons leave for the text
         */
        protected final int textWidth(int width) {
            int textWidth = width - 2 * CONTENT_PADDING;
            if (this.areButtonsBelow) {
                return textWidth;
            }
            for (final var button : this.buttons) {
                textWidth -= button.getWidth() + BUTTON_GAP;
            }
            return textWidth;
        }

        protected final int firstLineY() {
            return this.getY() + (ROW_HEIGHT - FONT.lineHeight) / 2 + 1;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
            final int buttonY = this.areButtonsBelow
                    ? this.getY() + this.getHeight() - BUTTON_HEIGHT - BUTTON_MARGIN
                    : this.getY() + (this.getHeight() - BUTTON_HEIGHT) / 2;
            int right = this.getContentRight();
            for (final var button : this.buttons.reversed()) {
                right -= button.getWidth();
                button.setPosition(right, buttonY);
                button.extractRenderState(gui);
                right -= BUTTON_GAP;
            }

            int lineY = this.firstLineY();
            for (final var line : this.lines) {
                gui.text(FONT, line, this.getContentX(), lineY, COLOR_TEXT);
                lineY += FONT.lineHeight;
            }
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
     * A text with the time since then next to it, or below it if there is no
     * room
     */
    static class TimedRow extends TextRow {
        private final long since;
        private final int textEnd;
        private boolean isTimeBelow;

        TimedRow(Component text, long since, Button... buttons) {
            super(text, buttons);
            this.since = since;
            this.textEnd = FONT.width(text) + TIME_GAP;
        }

        @Override
        protected int layOut(int width) {
            final int height = super.layOut(width);
            this.isTimeBelow = this.textEnd + FONT.width(this.time()) > this.textWidth(width);
            return height + (this.isTimeBelow ? FONT.lineHeight : 0);
        }

        @Override
        public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
            super.extractContent(gui, hovered);
            gui.text(FONT, this.time(),
                    this.getContentX() + (this.isTimeBelow ? 0 : this.textEnd),
                    this.firstLineY() + (this.isTimeBelow ? super.lines.size() * FONT.lineHeight : 0), COLOR_TIME);
        }

        private String time() {
            final var time = Duration.ofMillis(Util.getMillis() - this.since);
            return String.format(Locale.ROOT, "%02d:%02d:%02d", time.toHours(), time.toMinutesPart(),
                    time.toSecondsPart());
        }
    }

    /**
     * A row that can be picked, with a text on the left and one on the right.
     * The whole row is one button, so it also works with the keyboard and the
     * narrator.
     */
    static class SelectRow extends Row {
        // the row with the same id keeps the focus when the list is replaced
        private final String id;
        private final Button button;

        SelectRow(String id, Component left, Component right, BooleanSupplier selected, Runnable onSelect,
                Runnable onDoubleClick) {
            this.id = id;
            this.button = new Button(0, 0, 0, 0, left.copy().append(" ").append(right), pressed -> onSelect.run(),
                    Supplier::get) {
                @Override
                public void onClick(MouseButtonEvent event, boolean isDoubleClick) {
                    if (isDoubleClick) {
                        onDoubleClick.run();
                    } else {
                        super.onClick(event, isDoubleClick);
                    }
                }

                @Override
                public void playDownSound(SoundManager soundManager) {
                    // picking a list entry makes no sound in vanilla either
                }

                @Override
                protected void extractContents(GuiGraphicsExtractor gui) {
                    // a click also leaves the focus here, but only the keyboard needs to see it
                    if (selected.getAsBoolean() || this.isFocused()
                            && Minecraft.getInstance().getLastInputType().isKeyboard()) {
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
