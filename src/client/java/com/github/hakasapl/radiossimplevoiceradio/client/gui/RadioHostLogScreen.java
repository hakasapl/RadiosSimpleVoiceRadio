package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.client.RadiosSimpleVoiceRadioClient;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState.CallLog;
import com.github.hakasapl.radiossimplevoiceradio.network.HostTextEntryPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioActionPayload.Action;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The callers (left), listeners (middle) and texts (right) of the station the
 * player hosts. A click on the title of a column hides or shows its list.
 */
public final class RadioHostLogScreen extends RadioScreen {
    /**
     * From left to right
     */
    private enum Column {
        CALLS("host_log.call_log"),
        LISTENERS("host_log.listeners"),
        TEXTS("host_log.text_log");

        private final Component title;

        Column(String titleKey) {
            this.title = text(titleKey);
        }
    }

    private static final int MARGIN = 8;
    private static final int BOTTOM_PAD = 8;
    private static final int GAP = 4;
    private static final int STOP_BUTTON_PADDING = 6;
    private static final int STOP_BUTTON_MIN_WIDTH = 48;
    // from the bottom of the screen to the top of the vanilla action bar message
    private static final int ACTION_BAR_TOP = 74;
    // half of the vanilla hotbar, which is centered
    private static final int HOTBAR_HALF_WIDTH = 91;

    // kept while the screen is closed, so it opens the way the host left it
    private static final Set<Column> OPEN_COLUMNS = EnumSet.of(Column.CALLS, Column.TEXTS);

    private final Map<Column, RadioList> lists = new EnumMap<>(Column.class);
    private int panelWidth;
    private int listHeight;

    // the state the lists were built from
    private @Nullable CallLog shownCallLog;
    private @Nullable List<String> shownListeners;
    private @Nullable List<HostTextEntryPayload> shownTextLog;

    public RadioHostLogScreen() {
        super(text("host_log.title"));
    }

    // like the chat screen, portals may be entered while the panel is open
    @Override
    public boolean isAllowedInPortal() {
        return true;
    }

    // do not dim the world, the host keeps an eye on it while the log is open
    @Override
    public void extractBackground(GuiGraphicsExtractor gui) {
        this.minecraft.gui.hud.extractDeferredSubtitles();

        for (final var column : Column.values()) {
            if (OPEN_COLUMNS.contains(column)) {
                this.drawListPanel(gui, this.columnX(column), MARGIN, this.panelWidth,
                        HEADER_HEIGHT + this.listHeight + BOTTOM_PAD, this.listHeight, column.title);
            } else {
                this.drawPanel(gui, this.columnX(column), MARGIN, this.panelWidth, HEADER_HEIGHT, column.title);
            }
        }
    }

    @Override
    public void onClose() {
        RadiosSimpleVoiceRadioClient.dismissHostLog();
        super.onClose();
    }

    @Override
    protected void init() {
        // all columns have to fit next to each other
        final int columns = Column.values().length;
        this.panelWidth = Math.min(PANEL_WIDTH, (this.width - 2 * MARGIN - (columns - 1) * GAP) / columns);

        // the action bar stays visible, it shows the replies to the buttons
        this.listHeight = Math.max(RadioList.ROW_HEIGHT,
                this.height - ACTION_BAR_TOP - GAP - BOTTOM_PAD - MARGIN - HEADER_HEIGHT);

        for (final var column : Column.values()) {
            final int x = this.columnX(column);
            final var header = new HeaderButton(column.title, button -> this.toggle(column));
            header.setRectangle(this.panelWidth, HEADER_HEIGHT, x, MARGIN);
            this.addRenderableWidget(header);

            final var list = new RadioList(this.minecraft, x + LIST_INSET, MARGIN + HEADER_HEIGHT,
                    this.panelWidth - 2 * LIST_INSET, this.listHeight);
            list.setVisible(OPEN_COLUMNS.contains(column));
            this.lists.put(column, this.addRenderableWidget(list));
        }

        final var stop = actionButton(text("host_log.go_off_air"), RadioButton.TINT_RED, Action.STATION_DOWN,
                RadioClientState.getPlayer().live());
        // between the hotbar and the HUD indicator; a label that does not fit
        // scrolls, like on any vanilla button
        final int stopRight = this.width - RadioHudIndicator.MARGIN - RadioHudIndicator.BOX_SIZE - GAP;
        final int freeWidth = stopRight - (this.width / 2 + HOTBAR_HALF_WIDTH + GAP);
        final int stopWidth = Math.min(this.font.width(stop.getMessage()) + 2 * STOP_BUTTON_PADDING,
                Math.max(STOP_BUTTON_MIN_WIDTH, freeWidth));
        stop.setRectangle(stopWidth, RadioHudIndicator.BOX_SIZE, stopRight - stopWidth,
                this.height - RadioHudIndicator.MARGIN - RadioHudIndicator.BOX_SIZE);
        this.addRenderableWidget(stop);

        this.shownCallLog = null;
        this.shownListeners = null;
        this.shownTextLog = null;
        this.tick();
    }

    @Override
    public void tick() {
        final var callLog = RadioClientState.getCallLog();
        if (callLog != this.shownCallLog) {
            this.shownCallLog = callLog;
            this.lists.get(Column.CALLS).replaceEntries(callRows(callLog));
        }

        final var listeners = RadioClientState.getListeners();
        if (listeners != this.shownListeners) {
            this.shownListeners = listeners;
            this.lists.get(Column.LISTENERS).replaceEntries(listenerRows(listeners));
        }

        final var textLog = RadioClientState.getTextLog();
        if (textLog != this.shownTextLog) {
            this.shownTextLog = textLog;
            final var textList = this.lists.get(Column.TEXTS);
            // keep the newest message in view, unless the host scrolled up to read
            // older ones
            final boolean follow = textList.isScrolledToBottom();
            textList.replaceEntries(textRows(textLog));
            if (follow) {
                textList.scrollToBottom();
            }
        }
    }

    private void toggle(Column column) {
        final boolean isOpen = !OPEN_COLUMNS.remove(column);
        if (isOpen) {
            OPEN_COLUMNS.add(column);
        }
        this.lists.get(column).setVisible(isOpen);
    }

    /**
     * Spreads the columns from the left to the right edge of the screen
     */
    private int columnX(Column column) {
        return MARGIN + column.ordinal() * (this.width - 2 * MARGIN - this.panelWidth)
                / (Column.values().length - 1);
    }

    private static List<RadioList.Row> callRows(CallLog callLog) {
        final var rows = new ArrayList<RadioList.Row>();

        rows.add(grayRow(text("host_log.pending")));
        for (final var name : callLog.pending()) {
            rows.add(new RadioList.TextRow(Component.literal(name).withColor(COLOR_YELLOW),
                    actionButton(ChatUtil.tr("call.accept"), RadioButton.TINT_GREEN, Action.CALL_ACCEPT, name),
                    actionButton(ChatUtil.tr("call.deny"), RadioButton.TINT_RED, Action.CALL_DENY, name)));
        }
        if (callLog.pending().isEmpty()) {
            rows.add(grayRow(ChatUtil.tr("call.pending_empty")));
        }

        rows.add(grayRow(text("host_log.live")));
        for (final var caller : callLog.live()) {
            final var name = caller.username();
            rows.add(new RadioList.TimedRow(Component.literal(name), caller.since(),
                    actionButton(ChatUtil.tr("call.end"), RadioButton.TINT_RED, Action.CALL_END, name)));
        }
        if (callLog.live().isEmpty()) {
            rows.add(grayRow(ChatUtil.tr("call.list_empty")));
        }

        return rows;
    }

    private static List<RadioList.Row> listenerRows(List<String> listeners) {
        if (listeners.isEmpty()) {
            return List.of(grayRow(text("host_log.no_listeners")));
        }

        return listeners.stream()
                .<RadioList.Row>map(username -> new RadioList.TextRow(Component.literal(username)))
                .toList();
    }

    private static List<RadioList.Row> textRows(List<HostTextEntryPayload> textLog) {
        if (textLog.isEmpty()) {
            return List.of(grayRow(text("host_log.no_text")));
        }

        final var rows = new ArrayList<RadioList.Row>();
        for (final var entry : textLog) {
            rows.add(new RadioList.TextRow(Component.empty()
                    .append(Component.literal(entry.from() + ": ").withColor(COLOR_GREEN))
                    .append(entry.message())));
        }
        return rows;
    }

    private static RadioList.Row grayRow(MutableComponent text) {
        return new RadioList.TextRow(text.withColor(COLOR_GRAY));
    }

    /**
     * The clickable title of a column. The panel already draws the title, so this
     * only adds the highlight.
     */
    private static final class HeaderButton extends Button {
        private static final int HIGHLIGHT_INSET = 4;
        private static final int COLOR_HIGHLIGHT = 0xFFFFFFFF;

        HeaderButton(Component title, OnPress onPress) {
            super(0, 0, 0, 0, title, onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor gui) {
            if (this.isHighlighted()) {
                gui.outline(this.getX() + HIGHLIGHT_INSET, this.getY() + HIGHLIGHT_INSET,
                        this.getWidth() - 2 * HIGHLIGHT_INSET, this.getHeight() - 2 * HIGHLIGHT_INSET,
                        COLOR_HIGHLIGHT);
            }
        }
    }
}
