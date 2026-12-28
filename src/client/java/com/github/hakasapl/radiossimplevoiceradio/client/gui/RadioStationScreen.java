package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.ArrayList;
import java.util.List;

import com.github.hakasapl.radiossimplevoiceradio.client.cfg.RadioKeybinds;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioActionPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.StationListRequestPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class RadioStationScreen extends Screen {

    // layout
    private static final int PANEL_WIDTH = 236;
    private static final int HEADER_HEIGHT = 24;
    private static final int ROW_HEIGHT = 18;
    private static final int FOOTER_HEIGHT = 32;
    private static final int TOP_MARGIN = 32;
    private static final int ROW_WIDTH = 204;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 4;
    private static final int PANEL_PADDING = 8;
    private static final int LIST_INSET = 8;

    private StationList list;
    private final List<Button> footerButtons = new ArrayList<>();

    // panel geometry, recomputed on (re)init
    private int panelX;
    private int panelY;
    private int listHeight;

    // the station picked in the list; the Tune In button confirms it
    private String selectedCallsign = "";

    // fingerprint of the client state the widgets were last built from
    private String lastFingerprint = "";

    public RadioStationScreen() {
        super(Component.translatable("radios_simple_voice_radio.screen.station_list.title"));
        // ask for the current station list; the cached copy (kept up to date
        // by the change broadcasts) is shown right away and replaced as soon
        // as the fresh list arrives
        ClientPlayNetworking.send(new StationListRequestPayload());
    }

    // this is an in-game utility screen, it should not pause the game
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // mark this as in-game UI so the background is a plain dim instead of the
    // blurred menu background
    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        // the station screen hotkey and the menu (GUI) key close the screen too,
        // not just escape; the hotkey is checked here instead of in the tick
        // handler because keybind clicks are only registered while no screen
        // is open
        if (RadioKeybinds.OPEN_STATION_SCREEN.matches(key)
                || this.minecraft.options.keyToggleGui.matches(key)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    protected void init() {
        this.panelX = (this.width - PANEL_WIDTH) / 2;
        this.panelY = TOP_MARGIN;
        // the panel is about 2/3 of the height it used to take, the list shrinks
        // accordingly
        final int fullListRows = Math.max(1, (this.height - 16 - 32 - 2 * 32 - ROW_HEIGHT) / ROW_HEIGHT);
        final int fullPanelHeight = 16 + fullListRows * ROW_HEIGHT + FOOTER_HEIGHT;
        this.listHeight = Math.max(ROW_HEIGHT,
                (fullPanelHeight * 2 / 3 - HEADER_HEIGHT - FOOTER_HEIGHT) / ROW_HEIGHT * ROW_HEIGHT);

        // the list sits inside the dark inset, leaving the panel's side margins
        // free (the list constructor scrambles the widget geometry internally,
        // so the real geometry is applied right after construction)
        this.list = new StationList(this.minecraft, this.panelX + LIST_INSET, this.panelY + HEADER_HEIGHT,
                PANEL_WIDTH - 2 * LIST_INSET, this.listHeight, ROW_HEIGHT);
        this.addRenderableWidget(this.list);

        this.rebuildFooter();
        this.refreshEntries();
        this.lastFingerprint = currentFingerprint();
    }

    @Override
    public void tick() {
        // refresh the widgets whenever the synced client state changed
        final var fingerprint = currentFingerprint();
        if (!fingerprint.equals(this.lastFingerprint)) {
            this.lastFingerprint = fingerprint;
            this.refreshEntries();
            this.rebuildFooter();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui) {
        // 1. the panel frame, drawn first so its edges sit over the list background
        drawPanel(gui);

        // 2. the station list (rows, hover highlight, scrollbar)
        this.list.extractRenderState(gui);

        // 3. the footer buttons, over the footer fill
        for (final var button : this.footerButtons) {
            button.extractRenderState(gui);
        }

        // 4. the header title,
        // centered in the header's gray area below the bevel (y is the top of
        // the text)
        RadioPanelKit.drawTitle(gui, this.font, this.title, this.panelX, this.panelY, PANEL_WIDTH, HEADER_HEIGHT);

        // 5. a hint when there is nothing to list
        if (RadioClientState.getStations().isEmpty()) {
            gui.centeredText(this.font,
                    Component.translatable("radios_simple_voice_radio.station.list_empty"),
                    this.panelX + PANEL_WIDTH / 2,
                    this.panelY + HEADER_HEIGHT + (this.listHeight - this.font.lineHeight) / 2,
                    RadioPanelKit.COLOR_EMPTY_TEXT);
        }
    }

    /**
     * Draws the panel: the nine-sliced frame texture (border, bevels, rounded
     * corners) plus the dark inset the station list sits in.
     */
    private void drawPanel(GuiGraphicsExtractor gui) {
        final int x = this.panelX;
        final int y = this.panelY;
        final int w = PANEL_WIDTH;
        final int h = HEADER_HEIGHT + this.listHeight + FOOTER_HEIGHT;

        RadioPanelKit.drawFrame(gui, x, y, w, h);
        RadioPanelKit.drawListInset(gui, x + LIST_INSET, y + HEADER_HEIGHT,
                x + w - LIST_INSET, y + HEADER_HEIGHT + this.listHeight);
    }

    /**
     * Replaces the list entries from the synced station list
     */
    private void refreshEntries() {
        if (this.list != null) {
            this.list.setStations(RadioClientState.getStations());
        }
    }

    /**
     * Marks the given station as picked in the list; the Tune In button then
     * confirms it
     */
    private void selectStation(String callsign) {
        this.selectedCallsign = callsign;
        this.rebuildFooter();
    }

    /**
     * Rebuilds the footer buttons for the current tuned/hosting/picked state
     */
    private void rebuildFooter() {
        for (final var button : this.footerButtons) {
            this.removeWidget(button);
        }
        this.footerButtons.clear();

        final int buttonY = this.panelY + HEADER_HEIGHT + this.listHeight + (FOOTER_HEIGHT - BUTTON_HEIGHT) / 2;
        final int buttonWidth = (PANEL_WIDTH - 2 * PANEL_PADDING - BUTTON_GAP) / 2;
        final int firstX = this.panelX + PANEL_PADDING;
        final int secondX = firstX + buttonWidth + BUTTON_GAP;

        if (RadioClientState.isTunedIn()) {
            this.footerButtons.add(this.addRenderableWidget(new RadioFlatButton(
                    firstX, buttonY, buttonWidth, BUTTON_HEIGHT,
                    Component.translatable("radios_simple_voice_radio.screen.station_list.tune_out"),
                    button -> sendAction(RadioActionPayload.TUNE_OUT, ""),
                    RadioPanelKit.COLOR_RED, RadioPanelKit.COLOR_RED_HOVER, RadioPanelKit.COLOR_RED_BORDER)));

            if (RadioClientState.isPending()) {
                // a call is waiting for the host to accept: offer to cancel it
                this.footerButtons.add(this.addRenderableWidget(new RadioFlatButton(
                        secondX, buttonY, buttonWidth, BUTTON_HEIGHT,
                        Component.translatable("radios_simple_voice_radio.screen.station_list.cancel_pending_call"),
                        button -> sendAction(RadioActionPayload.CALL_OUT, ""),
                        RadioPanelKit.COLOR_YELLOW, RadioPanelKit.COLOR_YELLOW_HOVER,
                        RadioPanelKit.COLOR_YELLOW_BORDER)));
            } else if (RadioClientState.isHosting()) {
                // on a call: offer to end it
                this.footerButtons.add(this.addRenderableWidget(new RadioFlatButton(
                        secondX, buttonY, buttonWidth, BUTTON_HEIGHT,
                        Component.translatable("radios_simple_voice_radio.screen.station_list.end_call"),
                        button -> sendAction(RadioActionPayload.CALL_OUT, ""),
                        RadioPanelKit.COLOR_RED, RadioPanelKit.COLOR_RED_HOVER, RadioPanelKit.COLOR_RED_BORDER)));
            } else {
                // tuned in but not on a call: offer to call in
                this.footerButtons.add(this.addRenderableWidget(Button.builder(
                        Component.translatable("radios_simple_voice_radio.screen.station_list.call_in"),
                        button -> sendAction(RadioActionPayload.CALL_IN, ""))
                        .pos(secondX, buttonY)
                        .width(buttonWidth)
                        .build()));
            }
        } else if (!this.selectedCallsign.isEmpty()) {
            // a station is picked: offer to tune in (offline stations cannot be picked up)
            final var tuneIn = Button.builder(
                    Component.translatable("radios_simple_voice_radio.screen.station_list.tune_in"),
                    button -> sendAction(RadioActionPayload.TUNE_IN, this.selectedCallsign))
                    .pos(firstX, buttonY)
                    .width(buttonWidth)
                    .build();
            tuneIn.active = isStationUp(this.selectedCallsign);
            this.footerButtons.add(this.addRenderableWidget(tuneIn));

            // an offline station the player may operate on: offer to bring it
            // up, which starts hosting and takes over with the host log panel
            final var start = Button.builder(
                    Component.translatable("radios_simple_voice_radio.screen.station_list.start_broadcasting"),
                    button -> this.startBroadcasting(this.selectedCallsign))
                    .pos(secondX, buttonY)
                    .width(buttonWidth)
                    .build();
            start.active = canStartBroadcasting(this.selectedCallsign);
            this.footerButtons.add(this.addRenderableWidget(start));
        }
    }

    /**
     * The station with the given callsign from the synced list (or null)
     */
    private static RadioClientState.StationInfo getStation(String callsign) {
        for (final var station : RadioClientState.getStations()) {
            if (station.callsign().equalsIgnoreCase(callsign)) {
                return station;
            }
        }
        return null;
    }

    /**
     * Whether the given station is currently on the air
     */
    private static boolean isStationUp(String callsign) {
        final var station = getStation(callsign);
        return station != null && station.isUp();
    }

    /**
     * Whether the given station is down and the player may bring it up
     */
    private static boolean canStartBroadcasting(String callsign) {
        final var station = getStation(callsign);
        return station != null && !station.isUp() && station.canOperate();
    }

    /**
     * Brings up the picked station: the server starts it and syncs the host
     * state, which brings up the host log panel in place of this screen
     */
    private void startBroadcasting(String callsign) {
        sendAction(RadioActionPayload.STATION_UP, callsign);
        this.onClose();
    }

    /**
     * Fingerprint of the client state the widgets depend on
     */
    private static String currentFingerprint() {
        final var sb = new StringBuilder();
        for (final var station : RadioClientState.getStations()) {
            sb.append(station.callsign())
                    .append(station.isUp() ? '#' : '~')
                    .append(station.canOperate() ? '+' : '-')
                    .append('|');
        }
        sb.append(RadioClientState.getTunedCallsign()).append(':')
                .append(RadioClientState.getHostCallsign()).append(':')
                .append(RadioClientState.getPendingCallsign());
        return sb.toString();
    }

    /**
     * Sends a GUI action request to the server
     */
    private static void sendAction(int action, String callsign) {
        ClientPlayNetworking.send(new RadioActionPayload(action, callsign));
    }

    /**
     * The station list widget
     */
    private class StationList extends ObjectSelectionList<StationList.StationEntry> {

        StationList(Minecraft mc, int x, int y, int width, int height, int entryHeight) {
            super(mc, width, height, y, entryHeight);
            // fix the geometry the super constructor scrambled
            this.updateSizeAndPosition(width, height, x, y);
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        // the default would draw the scrollbar just right of the rows, over the
        // panel frame; keep it inside the dark inset instead
        @Override
        protected int scrollBarX() {
            return this.getRight() - this.scrollbarWidth() - 1;
        }

        @Override
        protected void extractListBackground(GuiGraphicsExtractor gui) {
            // the panel frame already paints the list region, so do nothing here
            // (the default would blit a vanilla list background texture)
        }

        // suppress the list's built-in hover/selection highlight (a gray frame
        // with a black interior); nothing should happen on a plain hover - the
        // picked entry draws that same style itself in extractContent
        @Override
        protected boolean entriesCanBeSelected() {
            return false;
        }

        public void setStations(List<RadioClientState.StationInfo> stations) {
            final var entries = new ArrayList<StationEntry>();
            for (final var station : stations) {
                entries.add(new StationEntry(station));
            }
            this.replaceEntries(entries);
        }

        /**
         * A single station row: callsign on the left, on-air status on the right.
         * Single-clicking a station picks it (the Tune In button in the footer
         * confirms), double-clicking tunes in right away.
         */
        class StationEntry extends ObjectSelectionList.Entry<StationEntry> {
            private final String callsign;
            private final boolean isUp;

            StationEntry(RadioClientState.StationInfo info) {
                this.callsign = info.callsign();
                this.isUp = info.isUp();
            }

            @Override
            public void extractContent(GuiGraphicsExtractor gui, boolean hovered) {
                final var font = Minecraft.getInstance().font;
                final int x = this.getX();
                final int y = this.getY();
                final int right = x + this.getWidth();
                final int bottom = y + this.getHeight();

                final boolean tuned = RadioClientState.getTunedCallsign().equalsIgnoreCase(this.callsign);
                final boolean selected = RadioStationScreen.this.selectedCallsign.equalsIgnoreCase(this.callsign);

                // the picked row keeps a highlight even without the mouse over it
                // (a plain hover draws nothing): a 1px gray frame with a black
                // interior, the style the list's hover highlight used to show
                if (selected) {
                    gui.fill(x, y, right, bottom, RadioPanelKit.COLOR_SELECTED_FRAME);
                    gui.fill(x + 1, y + 1, right - 1, bottom - 1, RadioPanelKit.COLOR_SELECTED_BG);
                }

                final int textY = y + (this.getHeight() - font.lineHeight) / 2;

                // callsign on the left; green when this is the station we are tuned into
                final var callsignColor = tuned ? RadioPanelKit.COLOR_TUNED
                        : (this.isUp ? RadioPanelKit.COLOR_CALLSIGN_UP : RadioPanelKit.COLOR_CALLSIGN_DOWN);
                gui.text(font, this.callsign, this.getContentX() + 2, textY, callsignColor);

                // status on the right
                final var status = this.isUp
                        ? Component.translatable("radios_simple_voice_radio.screen.station_list.on_air")
                        : Component.translatable("radios_simple_voice_radio.screen.station_list.offline");
                gui.text(font, status, this.getContentRight() - font.width(status) - 2, textY,
                        this.isUp ? RadioPanelKit.COLOR_CALLSIGN_UP : RadioPanelKit.COLOR_CALLSIGN_DOWN);
            }

            @Override
            public Component getNarration() {
                return Component.translatable(this.callsign).append(" ").append(Component.translatable(
                        this.isUp
                                ? "radios_simple_voice_radio.screen.station_list.on_air"
                                : "radios_simple_voice_radio.screen.station_list.offline"));
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
                // the second parameter is the double-click flag the MouseHandler
                // computes (same button within 250ms), not a press/release state
                if (event.isLeftMouse()) {
                    if (isDoubleClick && this.isUp) {
                        // a double-click tunes in right away
                        sendAction(RadioActionPayload.TUNE_IN, this.callsign);
                    }
                    // a single click (and the first half of a double-click) picks
                    // the station; the Tune In button in the footer confirms it
                    RadioStationScreen.this.selectStation(this.callsign);
                    // always consume the click so it does not fall through
                    return true;
                }
                return super.mouseClicked(event, isDoubleClick);
            }
        }
    }
}
