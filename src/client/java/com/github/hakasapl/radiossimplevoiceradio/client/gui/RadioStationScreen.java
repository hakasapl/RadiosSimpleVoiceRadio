package com.github.hakasapl.radiossimplevoiceradio.client.gui;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.github.hakasapl.radiossimplevoiceradio.client.RadiosSimpleVoiceRadioClient;
import com.github.hakasapl.radiossimplevoiceradio.client.state.RadioClientState;
import com.github.hakasapl.radiossimplevoiceradio.network.PlayerStatePayload;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioActionPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.RadioActionPayload.Action;
import com.github.hakasapl.radiossimplevoiceradio.network.StationListPayload;
import com.github.hakasapl.radiossimplevoiceradio.network.StationListPayload.StationInfo;
import com.github.hakasapl.radiossimplevoiceradio.util.ChatUtil;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The list of all stations, with buttons to tune into or call the picked one.
 * The server keeps the list up to date while this is open.
 */
public final class RadioStationScreen extends RadioScreen {
    private static final int TOP_MARGIN = 32;
    private static final int FOOTER_HEIGHT = 32;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 4;
    private static final int LIST_WIDTH = PANEL_WIDTH - 2 * LIST_INSET;
    private static final int COLOR_WHITE = 0xFFFFFF;

    private RadioList list;
    private final List<Button> footerButtons = new ArrayList<>();
    private int panelX;
    private int listHeight;

    // the station picked in the list, or empty
    private String selected = "";

    // the state the widgets were built from
    private StationListPayload shownStations;
    private PlayerStatePayload shownPlayer;

    public RadioStationScreen() {
        super(text("station_list.title"));
    }

    @Override
    protected void init() {
        this.panelX = (this.width - PANEL_WIDTH) / 2;

        // about two thirds of the space between the margins, in whole rows
        final int available = (this.height - 2 * TOP_MARGIN) * 2 / 3 - HEADER_HEIGHT - FOOTER_HEIGHT;
        this.listHeight = Math.max(1, available / RadioList.ROW_HEIGHT) * RadioList.ROW_HEIGHT;

        this.list = this.addRenderableWidget(new RadioList(this.minecraft, this.panelX + LIST_INSET,
                TOP_MARGIN + HEADER_HEIGHT, LIST_WIDTH, this.listHeight));
        this.refresh();
    }

    @Override
    public void tick() {
        if (this.shownStations != RadioClientState.getStations() || this.shownPlayer != RadioClientState.getPlayer()) {
            this.refresh();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor gui) {
        super.extractBackground(gui);
        this.drawPanel(gui, this.panelX, TOP_MARGIN, PANEL_WIDTH, HEADER_HEIGHT + this.listHeight + FOOTER_HEIGHT,
                this.listHeight, this.title);
    }

    private void refresh() {
        this.shownStations = RadioClientState.getStations();
        this.shownPlayer = RadioClientState.getPlayer();
        this.refreshList();
        this.refreshFooter();
    }

    private void refreshList() {
        final var rows = new ArrayList<RadioList.Row>();
        for (final var station : this.shownStations.stations()) {
            final var callsign = station.callsign();
            final int color = station.isUp() ? COLOR_WHITE : COLOR_GRAY;
            rows.add(new RadioList.SelectRow(callsign,
                    Component.literal(callsign)
                            .withColor(callsign.equals(this.shownPlayer.tuned()) ? COLOR_GREEN : color),
                    text(station.isUp() ? "station_list.on_air" : "station_list.off_air").withColor(color),
                    () -> callsign.equals(this.selected),
                    () -> this.select(callsign),
                    () -> this.tuneIn(station)));
        }
        if (rows.isEmpty()) {
            rows.add(new RadioList.TextRow(this.emptyMessage().withColor(COLOR_GRAY)));
        }
        this.list.replaceEntries(rows);
    }

    private MutableComponent emptyMessage() {
        if (!RadiosSimpleVoiceRadioClient.isOnServer()) {
            return text("station_list.not_on_server");
        }

        return this.shownStations == RadioClientState.UNKNOWN_STATIONS ? text("station_list.loading")
                : ChatUtil.tr("station.list_empty");
    }

    private void select(String callsign) {
        this.selected = callsign;
        this.refreshFooter();
    }

    private void tuneIn(StationInfo station) {
        if (station.isUp()) {
            RadiosSimpleVoiceRadioClient.send(new RadioActionPayload(Action.TUNE_IN, station.callsign()));
        }
    }

    private void refreshFooter() {
        this.footerButtons.forEach(this::removeWidget);
        this.footerButtons.clear();

        final var player = this.shownPlayer;
        final boolean isTuned = !player.tuned().isEmpty();
        final boolean isOnCall = !player.live().isEmpty();
        // a station other than the current one is picked; a call has to end
        // before the player can switch
        final var other = isOnCall || this.selected.equals(player.tuned()) ? null : this.findSelected();

        if (other != null) {
            this.addFooterButton(0, text("station_list.tune_in"), RadioButton.TINT_NONE, Action.TUNE_IN, this.selected)
                    .active = other.isUp();
        } else if (isTuned) {
            this.addFooterButton(0, text("station_list.tune_out"), RadioButton.TINT_RED, Action.TUNE_OUT, "");
        }

        if (!player.pending().isEmpty()) {
            this.addFooterButton(1, text("station_list.cancel_pending_call"), RadioButton.TINT_YELLOW,
                    Action.CALL_OUT, "");
        } else if (isOnCall) {
            this.addFooterButton(1, ChatUtil.tr("call.end"), RadioButton.TINT_RED, Action.CALL_OUT, "");
        } else if (other != null) {
            // once it is up, the host log replaces this screen
            this.addFooterButton(1, text("station_list.go_on_air"), RadioButton.TINT_NONE, Action.STATION_UP,
                    this.selected).active = !other.isUp() && other.canOperate();
        } else if (isTuned) {
            this.addFooterButton(1, text("station_list.call_in"), RadioButton.TINT_NONE, Action.CALL_IN, "");
        }
    }

    private Button addFooterButton(int column, Component label, int tint, Action action, String target) {
        final int width = (LIST_WIDTH - BUTTON_GAP) / 2;
        final var button = actionButton(label, tint, action, target);
        button.setRectangle(width, BUTTON_HEIGHT,
                this.panelX + LIST_INSET + column * (width + BUTTON_GAP),
                TOP_MARGIN + HEADER_HEIGHT + this.listHeight + (FOOTER_HEIGHT - BUTTON_HEIGHT) / 2);
        this.footerButtons.add(button);
        return this.addRenderableWidget(button);
    }

    private @Nullable StationInfo findSelected() {
        for (final var station : this.shownStations.stations()) {
            if (station.callsign().equals(this.selected)) {
                return station;
            }
        }
        return null;
    }
}
