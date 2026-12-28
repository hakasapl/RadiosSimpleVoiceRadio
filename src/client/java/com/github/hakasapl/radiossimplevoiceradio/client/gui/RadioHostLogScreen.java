package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.ArrayList;
import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.client.RadiosSimpleVoiceRadioClient;
import com.github.hakasapl.radiossimplevoiceradio.client.cfg.RadioKeybinds;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioActionPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class RadioHostLogScreen extends Screen {

    // layout (the same panel window as the station screen)
    private static final int PANEL_WIDTH = 236;
    private static final int HEADER_HEIGHT = 24;
    private static final int ROW_HEIGHT = 18;
    private static final int TOP_MARGIN = 8;
    private static final int SIDE_MARGIN = 8;
    private static final int BOTTOM_PAD = 8;
    private static final int LIST_INSET = 8;
    private static final int BUTTON_GAP = 4;
    private static final int BUTTON_HEIGHT = ROW_HEIGHT - 4;

    // the stop broadcasting button sits just left of the HUD's broadcast
    // indicator, which is a 32x32 box 4px from the screen edge (see
    // RadioHudIndicator)
    private static final int INDICATOR_BOX = 32;
    private static final int INDICATOR_MARGIN = 4;
    private static final int STOP_BUTTON_GAP = 4;
    private static final int STOP_BUTTON_PAD = 6;

    private static final Component CALL_LOG_TITLE = Component
            .translatable("radios_simple_voice_radio.screen.host_log.call_log");
    private static final Component TEXT_LOG_TITLE = Component
            .translatable("radios_simple_voice_radio.screen.host_log.text_log");
    private static final Component STOP_TEXT = Component
            .translatable("radios_simple_voice_radio.screen.host_log.stop_broadcasting");

    /**
     * A flat action button drawn in a call log row (a plain fill with a label,
     * not a widget, so it scrolls with the list without extra bookkeeping)
     */
    record RowButton(int x, int width, Component text, int baseColor, int hoverColor,
            int borderColor, int action) {
    }

    private CallLogList callList;
    private TextLogList textList;
    private int listHeight;

    // fingerprint of the client state the lists were last built from
    private String lastFingerprint = "";
    private int lastTextCount = -1;

    public RadioHostLogScreen() {
        super(Component.translatable("radios_simple_voice_radio.screen.host_log.title"));
    }

    // this is an in-game utility panel, it should not pause the game
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // mark this as in-game UI, like the station screen: subtitles keep
    // rendering over the panels. (The default in-game-UI background is a dim
    // gradient, which the extractBackground override below removes.)
    @Override
    public boolean isInGameUi() {
        return true;
    }

    // like the chat screen, portals may be entered while the panel is open
    @Override
    public boolean isAllowedInPortal() {
        return true;
    }

    // unlike the station screen, do not dim or blur the world behind the
    // panels: the host keeps moving around while the log is open. The deferred
    // subtitles the default background would have flushed are still rendered.
    @Override
    public void extractBackground(GuiGraphicsExtractor gui) {
        if (this.minecraft.gui != null) {
            this.minecraft.gui.hud.extractDeferredSubtitles();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        // the station screen hotkey toggles this panel (closing it here, the
        // hotkey brings it back while no screen is open) and the menu key
        // closes it; keybind clicks are only registered while no screen is
        // open, so both are checked here
        if (RadioKeybinds.OPEN_STATION_SCREEN.matches(key)
                || this.minecraft.options.keyToggleGui.matches(key)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.isLeftMouse() && this.isOverStopButton(event)) {
            // the stop button is not a widget, so play the vanilla click sound
            // the widget press path would have played
            AbstractWidget.playButtonClickSound(this.minecraft.getSoundManager());
            sendAction(RadioActionPayload.STATION_DOWN, RadioClientState.getHostCallsign());
            return true;
        }
        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public void onClose() {
        if (RadioClientState.isStationHost()) {
            // closed while still hosting (escape): do not auto-reopen until
            // the host state changes, so a second escape can open the pause
            // menu
            RadiosSimpleVoiceRadioClient.markHostLogDismissed();
        }
        super.onClose();
    }

    @Override
    protected void init() {
        // the panels stretch down to just above the hotbar, leaving the
        // bottom row free for the stop broadcasting button next to the HUD
        // indicator
        this.listHeight = Math.max(ROW_HEIGHT,
                this.height - TOP_MARGIN - BOTTOM_PAD - HEADER_HEIGHT
                        - INDICATOR_MARGIN - INDICATOR_BOX - STOP_BUTTON_GAP);

        // the call log panel, top-left
        final int callX = SIDE_MARGIN;
        this.callList = new CallLogList(this.minecraft, callX + LIST_INSET, TOP_MARGIN + HEADER_HEIGHT,
                PANEL_WIDTH - 2 * LIST_INSET, this.listHeight, ROW_HEIGHT);
        this.addRenderableWidget(this.callList);

        // the text log panel, top-right
        final int textX = this.width - SIDE_MARGIN - PANEL_WIDTH;
        this.textList = new TextLogList(this.minecraft, textX + LIST_INSET, TOP_MARGIN + HEADER_HEIGHT,
                PANEL_WIDTH - 2 * LIST_INSET, this.listHeight, ROW_HEIGHT);
        this.addRenderableWidget(this.textList);

        this.refreshLists();
        this.lastFingerprint = currentFingerprint();
        this.lastTextCount = RadioClientState.getTextLog().size();
    }

    @Override
    public void tick() {
        // refresh the lists whenever the synced client state changed
        final var fingerprint = currentFingerprint();
        if (!fingerprint.equals(this.lastFingerprint)) {
            this.lastFingerprint = fingerprint;
            final var textCount = RadioClientState.getTextLog().size();
            this.refreshLists();
            if (textCount > this.lastTextCount) {
                // a new text entry arrived: keep the newest one in view
                this.textList.scrollToBottom();
            }
            this.lastTextCount = textCount;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui) {
        final int panelHeight = HEADER_HEIGHT + this.listHeight + BOTTOM_PAD;

        // 1. the call log panel (left)
        RadioPanelKit.drawFrame(gui, SIDE_MARGIN, TOP_MARGIN, PANEL_WIDTH, panelHeight);
        RadioPanelKit.drawListInset(gui, SIDE_MARGIN + LIST_INSET, TOP_MARGIN + HEADER_HEIGHT,
                SIDE_MARGIN + PANEL_WIDTH - LIST_INSET, TOP_MARGIN + HEADER_HEIGHT + this.listHeight);
        this.callList.extractRenderState(gui);

        // 2. the text log panel (right)
        final int textX = this.width - SIDE_MARGIN - PANEL_WIDTH;
        RadioPanelKit.drawFrame(gui, textX, TOP_MARGIN, PANEL_WIDTH, panelHeight);
        RadioPanelKit.drawListInset(gui, textX + LIST_INSET, TOP_MARGIN + HEADER_HEIGHT,
                textX + PANEL_WIDTH - LIST_INSET, TOP_MARGIN + HEADER_HEIGHT + this.listHeight);
        this.textList.extractRenderState(gui);

        // 3. the panel titles, centered in the header's gray area
        RadioPanelKit.drawTitle(gui, this.font, CALL_LOG_TITLE, SIDE_MARGIN, TOP_MARGIN, PANEL_WIDTH, HEADER_HEIGHT);
        RadioPanelKit.drawTitle(gui, this.font, TEXT_LOG_TITLE, textX, TOP_MARGIN, PANEL_WIDTH, HEADER_HEIGHT);

        // 4. a hint when there is no text to list yet
        if (RadioClientState.getTextLog().isEmpty()) {
            gui.centeredText(this.font,
                    Component.translatable("radios_simple_voice_radio.screen.host_log.no_text"),
                    textX + PANEL_WIDTH / 2,
                    TOP_MARGIN + HEADER_HEIGHT + (this.listHeight - this.font.lineHeight) / 2,
                    RadioPanelKit.COLOR_EMPTY_TEXT);
        }

        // 5. the stop broadcasting button, just left of the HUD indicator
        final int x = this.stopButtonX();
        final int y = this.stopButtonY();
        final int right = x + this.stopButtonWidth();
        final int bottom = y + INDICATOR_BOX;
        final boolean hovered = gui.mouseX() >= x && gui.mouseX() < right
                && gui.mouseY() >= y && gui.mouseY() < bottom;

        gui.fill(x, y, right, bottom, hovered ? RadioPanelKit.COLOR_RED_HOVER : RadioPanelKit.COLOR_RED);
        gui.fill(x, y, right, y + 1, RadioPanelKit.COLOR_RED_BORDER);
        gui.fill(x, bottom - 1, right, bottom, RadioPanelKit.COLOR_RED_BORDER);
        gui.fill(x, y, x + 1, bottom, RadioPanelKit.COLOR_RED_BORDER);
        gui.fill(right - 1, y, right, bottom, RadioPanelKit.COLOR_RED_BORDER);
        // +1: the font sits one pixel high in its line box
        gui.centeredText(this.font, STOP_TEXT, x + this.stopButtonWidth() / 2,
                y + (INDICATOR_BOX - this.font.lineHeight) / 2 + 1, RadioPanelKit.COLOR_WHITE);
    }

    /**
     * The left edge of the stop broadcasting button: just left of the HUD's
     * broadcast indicator in the bottom right corner
     */
    private int stopButtonX() {
        return this.width - INDICATOR_MARGIN - INDICATOR_BOX - STOP_BUTTON_GAP - this.stopButtonWidth();
    }

    /**
     * The top edge of the stop broadcasting button, aligned with the HUD
     * indicator box
     */
    private int stopButtonY() {
        return this.height - INDICATOR_MARGIN - INDICATOR_BOX;
    }

    private int stopButtonWidth() {
        return this.font.width(STOP_TEXT) + 2 * STOP_BUTTON_PAD;
    }

    /**
     * Whether the click lands on the stop broadcasting button
     */
    private boolean isOverStopButton(MouseButtonEvent event) {
        final int x = this.stopButtonX();
        final int y = this.stopButtonY();
        return (int) event.x() >= x && (int) event.x() < x + this.stopButtonWidth()
                && (int) event.y() >= y && (int) event.y() < y + INDICATOR_BOX;
    }

    /**
     * Rebuilds both lists from the synced client state
     */
    private void refreshLists() {
        this.callList.setCalls(RadioClientState.getPendingCallers(), RadioClientState.getLiveCallers());
        this.textList.setEntries(RadioClientState.getTextLog());
    }

    /**
     * Fingerprint of the client state the lists depend on
     */
    private static String currentFingerprint() {
        final var sb = new StringBuilder();
        for (final var name : RadioClientState.getPendingCallers()) {
            sb.append('p').append(name).append('|');
        }
        for (final var name : RadioClientState.getLiveCallers()) {
            sb.append('l').append(name).append('|');
        }
        for (final var entry : RadioClientState.getTextLog()) {
            sb.append('t').append(entry.from()).append(':').append(entry.message()).append('|');
        }
        return sb.toString();
    }

    /**
     * Sends a GUI action request to the server (the target player's username)
     */
    private static void sendAction(int action, String targetName) {
        ClientPlayNetworking.send(new RadioActionPayload(action, targetName));
    }

    /**
     * A row of the call log list. Call rows draw flat action buttons on the
     * right and hit-test them in mouseClicked.
     */
    private abstract class CallRow extends ObjectSelectionList.Entry<CallRow> {

        protected final Font font() {
            return RadioHostLogScreen.this.font;
        }

        /**
         * The x the right edge of the row's buttons sits on
         */
        protected final int buttonRight() {
            return this.getContentRight() - 2;
        }

        /**
         * Plays the vanilla button click sound (the row buttons are not
         * widgets, so they do not get it from the vanilla press path)
         */
        protected final void playClickSound() {
            AbstractWidget.playButtonClickSound(RadioHostLogScreen.this.minecraft.getSoundManager());
        }

        protected final void drawButtons(GuiGraphicsExtractor gui, List<RowButton> buttons) {
            for (final var button : buttons) {
                final var font = this.font();
                final int x = button.x();
                final int y = this.getY() + (ROW_HEIGHT - BUTTON_HEIGHT) / 2;
                final int right = x + button.width();
                final int bottom = y + BUTTON_HEIGHT;
                final boolean hovered = gui.mouseX() >= x && gui.mouseX() < right
                        && gui.mouseY() >= y && gui.mouseY() < bottom;

                gui.fill(x, y, right, bottom, hovered ? button.hoverColor() : button.baseColor());
                gui.fill(x, y, right, y + 1, button.borderColor());
                gui.fill(x, bottom - 1, right, bottom, button.borderColor());
                gui.fill(x, y, x + 1, bottom, button.borderColor());
                gui.fill(right - 1, y, right, bottom, button.borderColor());
                // +1: the font sits one pixel high in its line box
                gui.centeredText(font, button.text(), x + button.width() / 2,
                        y + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1, RadioPanelKit.COLOR_WHITE);
            }
        }

        protected boolean overButton(MouseButtonEvent event, RowButton button) {
            final int y = this.getY() + (ROW_HEIGHT - BUTTON_HEIGHT) / 2;
            return (int) event.x() >= button.x() && (int) event.x() < button.x() + button.width()
                    && (int) event.y() >= y && (int) event.y() < y + BUTTON_HEIGHT;
        }
    }

    /**
     * The call log list widget: a pending section (accept/deny per row) and a
     * live section (end call per row)
     */
    private class CallLogList extends ObjectSelectionList<CallRow> {

        CallLogList(Minecraft mc, int x, int y, int width, int height, int entryHeight) {
            super(mc, width, height, y, entryHeight);
            // fix the geometry the super constructor scrambled
            this.updateSizeAndPosition(width, height, x, y);
        }

        @Override
        public int getRowWidth() {
            return PANEL_WIDTH - 2 * LIST_INSET;
        }

        // keep the scrollbar inside the dark inset, like the station list
        @Override
        protected int scrollBarX() {
            return this.getRight() - this.scrollbarWidth() - 1;
        }

        @Override
        protected void extractListBackground(GuiGraphicsExtractor gui) {
            // the panel frame already paints the list region, so do nothing here
            // (the default would blit a vanilla list background texture)
        }

        // nothing is ever selected in the call log
        @Override
        protected boolean entriesCanBeSelected() {
            return false;
        }

        public void setCalls(List<String> pending, List<String> live) {
            final var rows = new ArrayList<CallRow>();

            rows.add(new SectionRow(Component.translatable("radios_simple_voice_radio.screen.host_log.pending")));
            if (pending.isEmpty()) {
                rows.add(new EmptyRow(Component.translatable("radios_simple_voice_radio.screen.host_log.no_pending")));
            } else {
                for (final var name : pending) {
                    rows.add(new PendingRow(name));
                }
            }

            rows.add(new SectionRow(Component.translatable("radios_simple_voice_radio.screen.host_log.live")));
            if (live.isEmpty()) {
                rows.add(new EmptyRow(Component.translatable("radios_simple_voice_radio.screen.host_log.no_live")));
            } else {
                for (final var name : live) {
                    rows.add(new LiveRow(name));
                }
            }

            this.replaceEntries(rows);
        }
    }

    /**
     * A pending caller row: the caller's name and Accept / Deny buttons
     */
    class PendingRow extends CallRow {
        private final String name;

        PendingRow(String name) {
            this.name = name;
        }

        private List<RowButton> rowButtons() {
            final var font = this.font();
            final var acceptText = Component
                    .translatable("radios_simple_voice_radio.screen.host_log.accept");
            final var denyText = Component
                    .translatable("radios_simple_voice_radio.screen.host_log.deny");
            final int denyWidth = font.width(denyText) + 10;
            final int acceptWidth = font.width(acceptText) + 10;
            final int denyX = this.buttonRight() - denyWidth;
            final int acceptX = denyX - BUTTON_GAP - acceptWidth;

            return List.of(
                    new RowButton(acceptX, acceptWidth, acceptText, RadioPanelKit.COLOR_GREEN,
                            RadioPanelKit.COLOR_GREEN_HOVER, RadioPanelKit.COLOR_GREEN_BORDER,
                            RadioActionPayload.CALL_ACCEPT),
                    new RowButton(denyX, denyWidth, denyText, RadioPanelKit.COLOR_RED,
                            RadioPanelKit.COLOR_RED_HOVER, RadioPanelKit.COLOR_RED_BORDER,
                            RadioActionPayload.CALL_DENY));
        }

        @Override
        public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
            final var font = this.font();
            final int textY = this.getY() + (ROW_HEIGHT - font.lineHeight) / 2;

            // the caller's name, in the "pending" yellow
            gui.text(font, this.name, this.getContentX() + 2, textY, RadioPanelKit.COLOR_YELLOW);
            this.drawButtons(gui, this.rowButtons());
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
            if (event.isLeftMouse()) {
                for (final var button : this.rowButtons()) {
                    if (this.overButton(event, button)) {
                        this.playClickSound();
                        sendAction(button.action(), this.name);
                        return true;
                    }
                }
                // always consume the click so it does not fall through
                return true;
            }
            return super.mouseClicked(event, isDoubleClick);
        }

        @Override
        public Component getNarration() {
            return Component.translatable(this.name)
                    .append(" ")
                    .append(Component.translatable("radios_simple_voice_radio.screen.host_log.pending"));
        }
    }

    /**
     * A live caller row: the caller's name and an End Call button
     */
    class LiveRow extends CallRow {
        private final String name;

        LiveRow(String name) {
            this.name = name;
        }

        private List<RowButton> rowButtons() {
            final var font = this.font();
            final var endText = Component
                    .translatable("radios_simple_voice_radio.screen.station_list.end_call");
            final int endWidth = font.width(endText) + 10;
            final int endX = this.buttonRight() - endWidth;

            return List.of(new RowButton(endX, endWidth, endText, RadioPanelKit.COLOR_RED,
                    RadioPanelKit.COLOR_RED_HOVER, RadioPanelKit.COLOR_RED_BORDER,
                    RadioActionPayload.CALL_END));
        }

        @Override
        public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
            final var font = this.font();
            final int textY = this.getY() + (ROW_HEIGHT - font.lineHeight) / 2;

            gui.text(font, this.name, this.getContentX() + 2, textY, RadioPanelKit.COLOR_CALLSIGN_UP);
            this.drawButtons(gui, this.rowButtons());
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
            if (event.isLeftMouse()) {
                for (final var button : this.rowButtons()) {
                    if (this.overButton(event, button)) {
                        this.playClickSound();
                        sendAction(button.action(), this.name);
                        return true;
                    }
                }
                // always consume the click so it does not fall through
                return true;
            }
            return super.mouseClicked(event, isDoubleClick);
        }

        @Override
        public Component getNarration() {
            return Component.translatable(this.name)
                    .append(" ")
                    .append(Component.translatable("radios_simple_voice_radio.screen.host_log.live"));
        }
    }

    /**
     * A section header row ("Pending" / "Live")
     */
    class SectionRow extends CallRow {
        private final Component label;

        SectionRow(Component label) {
            this.label = label;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
            final var font = this.font();
            final int textY = this.getY() + (ROW_HEIGHT - font.lineHeight) / 2;
            gui.text(font, this.label, this.getContentX() + 2, textY, RadioPanelKit.COLOR_CALLSIGN_DOWN);
        }

        @Override
        public Component getNarration() {
            return this.label;
        }
    }

    /**
     * A gray placeholder row for an empty section
     */
    class EmptyRow extends CallRow {
        private final Component label;

        EmptyRow(Component label) {
            this.label = label;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
            final var font = this.font();
            final int textY = this.getY() + (ROW_HEIGHT - font.lineHeight) / 2;
            gui.text(font, this.label, this.getContentX() + 6, textY, RadioPanelKit.COLOR_EMPTY_TEXT);
        }

        @Override
        public Component getNarration() {
            return this.label;
        }
    }

    /**
     * The text log list widget: a rolling list of the text messages callers
     * send into the hosted station
     */
    private class TextLogList extends ObjectSelectionList<TextRow> {

        TextLogList(Minecraft mc, int x, int y, int width, int height, int entryHeight) {
            super(mc, width, height, y, entryHeight);
            // fix the geometry the super constructor scrambled
            this.updateSizeAndPosition(width, height, x, y);
        }

        @Override
        public int getRowWidth() {
            return PANEL_WIDTH - 2 * LIST_INSET;
        }

        // keep the scrollbar inside the dark inset, like the station list
        @Override
        protected int scrollBarX() {
            return this.getRight() - this.scrollbarWidth() - 1;
        }

        @Override
        protected void extractListBackground(GuiGraphicsExtractor gui) {
            // the panel frame already paints the list region, so do nothing here
            // (the default would blit a vanilla list background texture)
        }

        // nothing is ever selected in the text log
        @Override
        protected boolean entriesCanBeSelected() {
            return false;
        }

        public void setEntries(List<RadioClientState.TextEntry> entries) {
            final var rows = new ArrayList<TextRow>();
            for (final var entry : entries) {
                rows.add(new TextRow(entry.from(), entry.message()));
            }
            this.replaceEntries(rows);
        }

        // scrollToEntry is protected in the vanilla list, so wrap it here
        public void scrollToBottom() {
            final var entries = this.children();
            if (!entries.isEmpty()) {
                this.scrollToEntry(entries.get(entries.size() - 1));
            }
        }
    }

    /**
     * A single text log row: the sender's name in green and the message in
     * white, truncated to fit the row
     */
    class TextRow extends ObjectSelectionList.Entry<TextRow> {
        private final String from;
        private final String message;

        TextRow(String from, String message) {
            this.from = from;
            this.message = message;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
            final var font = RadioHostLogScreen.this.font;
            final int x = this.getContentX() + 2;
            final int y = this.getY() + (ROW_HEIGHT - font.lineHeight) / 2;
            final int maxWidth = this.getContentWidth() - 4;

            final String fromText = this.from + ": ";
            final int fromWidth = font.width(fromText);
            if (fromWidth >= maxWidth) {
                // the sender name alone overflows the row
                gui.text(font, font.plainSubstrByWidth(this.from, maxWidth - 4, true), x, y,
                        RadioPanelKit.COLOR_TUNED);
            } else {
                gui.text(font, fromText, x, y, RadioPanelKit.COLOR_TUNED);
                gui.text(font, font.plainSubstrByWidth(this.message, maxWidth - fromWidth, true),
                        x + fromWidth, y, RadioPanelKit.COLOR_WHITE);
            }
        }

        @Override
        public Component getNarration() {
            return Component.translatable(this.from).append(Component.literal(": ")).append(this.message);
        }
    }
}
